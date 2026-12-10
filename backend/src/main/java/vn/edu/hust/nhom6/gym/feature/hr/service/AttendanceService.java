package vn.edu.hust.nhom6.gym.feature.hr.service;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.nhom6.gym.common.exception.BusinessRuleException;
import vn.edu.hust.nhom6.gym.common.exception.ForbiddenException;
import vn.edu.hust.nhom6.gym.common.exception.NotFoundException;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.common.time.VnTime;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.hr.dto.AttendanceRequest;
import vn.edu.hust.nhom6.gym.feature.hr.dto.ShiftDto;
import vn.edu.hust.nhom6.gym.feature.hr.entity.Attendance;
import vn.edu.hust.nhom6.gym.feature.hr.entity.AttendanceStatus;
import vn.edu.hust.nhom6.gym.feature.hr.entity.Payroll;
import vn.edu.hust.nhom6.gym.feature.hr.entity.PayrollStatus;
import vn.edu.hust.nhom6.gym.feature.hr.entity.Shift;
import vn.edu.hust.nhom6.gym.feature.hr.repository.AttendanceRepository;
import vn.edu.hust.nhom6.gym.feature.hr.repository.HrPayrollLockRepository;
import vn.edu.hust.nhom6.gym.feature.hr.repository.HrStaffRepository;
import vn.edu.hust.nhom6.gym.feature.hr.repository.HrStaffRepository.StaffRow;
import vn.edu.hust.nhom6.gym.feature.hr.repository.PayrollRepository;
import vn.edu.hust.nhom6.gym.feature.hr.repository.ShiftRepository;
import vn.edu.hust.nhom6.gym.feature.staff.service.StaffService;

/**
 * Nghiệp vụ chấm công ca làm (F13).
 */
@Service
public class AttendanceService {

    private static final DateTimeFormatter MONTH_KEY_FMT = DateTimeFormatter.ofPattern("yyyy-MM");
    private static final DateTimeFormatter MONTH_DISPLAY_FMT = DateTimeFormatter.ofPattern("MM/yyyy");

    private final ShiftRepository shiftRepository;
    private final AttendanceRepository attendanceRepository;
    private final PayrollRepository payrollRepository;
    private final HrStaffRepository hrStaffRepository;
    private final HrPayrollLockRepository hrPayrollLockRepository;
    private final HrScope hrScope;
    private final StaffService staffService;
    private final VnTime vnTime;

    public AttendanceService(
            ShiftRepository shiftRepository,
            AttendanceRepository attendanceRepository,
            PayrollRepository payrollRepository,
            HrStaffRepository hrStaffRepository,
            HrPayrollLockRepository hrPayrollLockRepository,
            HrScope hrScope,
            StaffService staffService,
            VnTime vnTime) {
        this.shiftRepository = shiftRepository;
        this.attendanceRepository = attendanceRepository;
        this.payrollRepository = payrollRepository;
        this.hrStaffRepository = hrStaffRepository;
        this.hrPayrollLockRepository = hrPayrollLockRepository;
        this.hrScope = hrScope;
        this.staffService = staffService;
        this.vnTime = vnTime;
    }

    /**
     * Ghi nhận hoặc cập nhật trạng thái chấm công cho ca làm đã bắt đầu.
     */
    @Transactional
    public ShiftDto record(CurrentUser user, Long shiftId, AttendanceRequest request) {
        if (user.role() != UserRole.BRANCH_MANAGER) {
            throw new ForbiddenException("Bạn không có quyền thực hiện thao tác này.");
        }
        Shift shift = shiftRepository.findByIdForUpdate(shiftId)
                .filter(s -> !s.isDeleted())
                .orElseThrow(() -> new NotFoundException("Không tìm thấy ca làm."));

        Long managerBranchId = staffService.requireBranchId(user.userId());
        hrScope.requireSameBranch(managerBranchId, shift.getBranchId());

        OffsetDateTime now = vnTime.now();
        if (now.isBefore(shift.getStartAt())) {
            throw new BusinessRuleException("Ca chưa bắt đầu, chưa chấm công được.");
        }

        // Khóa trước khi đọc trạng thái bảng lương, để không ghi chấm công chen vào giữa một lượt chốt.
        hrPayrollLockRepository.shareLockBranch(shift.getBranchId());

        LocalDate shiftDate = vnTime.toVnDate(shift.getStartAt());
        String monthKey = shiftDate.format(MONTH_KEY_FMT);
        Optional<Payroll> payroll = payrollRepository.findByStaffIdAndMonth(shift.getStaffId(), monthKey);
        if (payroll.isPresent()
                && (payroll.get().getStatus() == PayrollStatus.CONFIRMED
                        || payroll.get().getStatus() == PayrollStatus.PAID)) {
            throw new BusinessRuleException(String.format(
                    "Bảng lương tháng %s của nhân viên đã chốt, không sửa chấm công được.",
                    shiftDate.format(MONTH_DISPLAY_FMT)));
        }

        OffsetDateTime checkInAt = null;
        OffsetDateTime checkOutAt = null;
        AttendanceStatus status = request.status();

        if (status == AttendanceStatus.LATE) {
            if (request.checkInTime() == null) {
                throw new BusinessRuleException("Giờ vào thực tế phải sau giờ bắt đầu và trước giờ kết thúc ca.");
            }
            OffsetDateTime candidate = vnTime.at(shiftDate, request.checkInTime());
            if (!candidate.isAfter(shift.getStartAt()) || !candidate.isBefore(shift.getEndAt())) {
                throw new BusinessRuleException("Giờ vào thực tế phải sau giờ bắt đầu và trước giờ kết thúc ca.");
            }
            checkInAt = candidate;
        } else if (status == AttendanceStatus.EARLY_LEAVE) {
            if (request.checkOutTime() == null) {
                throw new BusinessRuleException("Giờ ra thực tế phải sau giờ bắt đầu và trước giờ kết thúc ca.");
            }
            OffsetDateTime candidate = vnTime.at(shiftDate, request.checkOutTime());
            if (!candidate.isAfter(shift.getStartAt()) || !candidate.isBefore(shift.getEndAt())) {
                throw new BusinessRuleException("Giờ ra thực tế phải sau giờ bắt đầu và trước giờ kết thúc ca.");
            }
            checkOutAt = candidate;
        }

        final OffsetDateTime resolvedCheckIn = checkInAt;
        final OffsetDateTime resolvedCheckOut = checkOutAt;

        Attendance attendance = attendanceRepository.findByShiftId(shift.getId())
                .map(existing -> {
                    existing.update(status, resolvedCheckIn, resolvedCheckOut);
                    return existing;
                })
                .orElseGet(() -> Attendance.create(
                        shift.getStaffId(), shift.getId(), status, resolvedCheckIn, resolvedCheckOut));

        Attendance saved = attendanceRepository.save(attendance);
        StaffRow staff = hrStaffRepository.findById(shift.getStaffId())
                .orElseThrow(() -> new NotFoundException("Không tìm thấy nhân viên."));

        return ShiftDto.of(shift, staff, saved, now);
    }
}
