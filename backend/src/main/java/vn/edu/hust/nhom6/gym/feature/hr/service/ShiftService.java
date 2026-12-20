package vn.edu.hust.nhom6.gym.feature.hr.service;

import java.text.Collator;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.nhom6.gym.common.exception.BusinessRuleException;
import vn.edu.hust.nhom6.gym.common.exception.ForbiddenException;
import vn.edu.hust.nhom6.gym.common.exception.NotFoundException;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.common.time.VnTime;
import vn.edu.hust.nhom6.gym.feature.auditlog.service.AuditLogService;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.branch.repository.BranchLookupRepository.BranchOptionRow;
import vn.edu.hust.nhom6.gym.feature.hr.dto.DeletedShiftDto;
import vn.edu.hust.nhom6.gym.feature.hr.dto.MyShiftListDto;
import vn.edu.hust.nhom6.gym.feature.hr.dto.ShiftDto;
import vn.edu.hust.nhom6.gym.feature.hr.dto.ShiftListDto;
import vn.edu.hust.nhom6.gym.feature.hr.dto.ShiftRequest;
import vn.edu.hust.nhom6.gym.feature.hr.entity.Attendance;
import vn.edu.hust.nhom6.gym.feature.hr.entity.Shift;
import vn.edu.hust.nhom6.gym.feature.hr.repository.AttendanceRepository;
import vn.edu.hust.nhom6.gym.feature.hr.repository.HrStaffRepository;
import vn.edu.hust.nhom6.gym.feature.hr.repository.HrStaffRepository.StaffRow;
import vn.edu.hust.nhom6.gym.feature.hr.repository.ShiftRepository;
import vn.edu.hust.nhom6.gym.feature.staff.service.StaffService;

/**
 * Nghiệp vụ quản lý ca làm việc và xem ca cá nhân (F13).
 */
@Service
public class ShiftService {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final int MAX_RANGE_DAYS = 31;
    private static final Collator VI_COLLATOR = Collator.getInstance(Locale.forLanguageTag("vi-VN"));

    private final ShiftRepository shiftRepository;
    private final AttendanceRepository attendanceRepository;
    private final HrStaffRepository hrStaffRepository;
    private final HrScope hrScope;
    private final StaffService staffService;
    private final AuditLogService auditLogService;
    private final VnTime vnTime;

    public ShiftService(
            ShiftRepository shiftRepository,
            AttendanceRepository attendanceRepository,
            HrStaffRepository hrStaffRepository,
            HrScope hrScope,
            StaffService staffService,
            AuditLogService auditLogService,
            VnTime vnTime) {
        this.shiftRepository = shiftRepository;
        this.attendanceRepository = attendanceRepository;
        this.hrStaffRepository = hrStaffRepository;
        this.hrScope = hrScope;
        this.staffService = staffService;
        this.auditLogService = auditLogService;
        this.vnTime = vnTime;
    }

    /**
     * Lấy danh sách ca làm của chi nhánh trong khoảng ngày [from, to].
     */
    @Transactional(readOnly = true)
    public ShiftListDto list(
            CurrentUser user, Long requestedBranchId, LocalDate from, LocalDate to, Long staffId) {
        BranchOptionRow branch = hrScope.resolveBranch(user, requestedBranchId);
        DateRange range = resolveDateRange(from, to);

        List<Shift> shifts = shiftRepository.findBranchShifts(
                branch.id(),
                staffId,
                vnTime.dayStart(range.from()),
                vnTime.dayStart(range.to().plusDays(1)));

        List<ShiftDto> items = mapShifts(shifts);
        return new ShiftListDto(hrScope.toDto(branch), range.from(), range.to(), items);
    }

    /**
     * Lấy danh sách ca làm của chính nhân viên đang đăng nhập.
     */
    @Transactional(readOnly = true)
    public MyShiftListDto listMine(CurrentUser user, LocalDate from, LocalDate to) {
        Long staffId = staffService.requireStaffId(user.userId());
        DateRange range = resolveDateRange(from, to);

        List<Shift> shifts = shiftRepository.findStaffShifts(
                staffId,
                vnTime.dayStart(range.from()),
                vnTime.dayStart(range.to().plusDays(1)));

        return new MyShiftListDto(range.from(), range.to(), mapShifts(shifts));
    }

    /**
     * Xếp ca làm mới cho nhân viên thuộc chi nhánh.
     */
    @Transactional
    public ShiftDto create(CurrentUser user, Long requestedBranchId, ShiftRequest request) {
        requireBranchManager(user);
        BranchOptionRow branch = hrScope.resolveBranch(user, requestedBranchId);
        TimeWindow window = parseAndValidateFutureWindow(request.date(), request.startTime(), request.endTime());

        StaffRow staff = hrStaffRepository.lockById(request.staffId())
                .orElseThrow(() -> new NotFoundException("Không tìm thấy nhân viên."));
        validateAssignableStaff(staff, branch.id());
        ensureNoOverlap(staff.id(), window.startAt(), window.endAt(), null);

        Shift saved = shiftRepository.save(Shift.create(
                staff.id(), branch.id(), window.startAt(), window.endAt(), user.userId()));
        return ShiftDto.of(saved, staff, null, vnTime.now());
    }

    /**
     * Sửa ca làm chưa bắt đầu.
     */
    @Transactional
    public ShiftDto update(CurrentUser user, Long shiftId, ShiftRequest request) {
        requireBranchManager(user);
        Shift shift = shiftRepository.findByIdForUpdate(shiftId)
                .filter(s -> !s.isDeleted())
                .orElseThrow(() -> new NotFoundException("Không tìm thấy ca làm."));

        Long managerBranchId = staffService.requireBranchId(user.userId());
        hrScope.requireSameBranch(managerBranchId, shift.getBranchId());

        OffsetDateTime now = vnTime.now();
        if (!shift.getStartAt().isAfter(now)) {
            throw new BusinessRuleException("Ca đã bắt đầu, không sửa hoặc bỏ được.");
        }

        TimeWindow window = parseAndValidateFutureWindow(request.date(), request.startTime(), request.endTime());

        // Khóa theo thứ tự staffId tăng dần để tránh deadlock khi đổi nhân viên
        Long firstId = Math.min(shift.getStaffId(), request.staffId());
        Long secondId = Math.max(shift.getStaffId(), request.staffId());
        Optional<StaffRow> firstLocked = hrStaffRepository.lockById(firstId);
        Optional<StaffRow> secondLocked = Objects.equals(firstId, secondId)
                ? firstLocked
                : hrStaffRepository.lockById(secondId);

        StaffRow targetStaff = (Objects.equals(request.staffId(), firstId) ? firstLocked : secondLocked)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy nhân viên."));
        validateAssignableStaff(targetStaff, shift.getBranchId());
        ensureNoOverlap(targetStaff.id(), window.startAt(), window.endAt(), shift.getId());

        shift.reschedule(targetStaff.id(), shift.getBranchId(), window.startAt(), window.endAt());
        Shift saved = shiftRepository.save(shift);
        return ShiftDto.of(saved, targetStaff, null, now);
    }

    /**
     * Xóa mềm ca làm chưa bắt đầu và ghi audit log.
     */
    @Transactional
    public DeletedShiftDto delete(CurrentUser user, Long shiftId) {
        requireBranchManager(user);
        Shift shift = shiftRepository.findByIdForUpdate(shiftId)
                .filter(s -> !s.isDeleted())
                .orElseThrow(() -> new NotFoundException("Không tìm thấy ca làm."));

        Long managerBranchId = staffService.requireBranchId(user.userId());
        hrScope.requireSameBranch(managerBranchId, shift.getBranchId());

        OffsetDateTime now = vnTime.now();
        if (!shift.getStartAt().isAfter(now)) {
            throw new BusinessRuleException("Ca đã bắt đầu, không sửa hoặc bỏ được.");
        }

        Map<String, Object> oldValue = Map.of(
                "staffId", shift.getStaffId(),
                "startAt", shift.getStartAt().toInstant().toString(),
                "endAt", shift.getEndAt().toInstant().toString());

        shift.softDelete(now);
        shiftRepository.save(shift);
        auditLogService.record(
                AuditLogService.DELETE, "shifts", shift.getId(), shift.getBranchId(), oldValue, null);

        return new DeletedShiftDto(shift.getId(), shift.getDeletedAt());
    }

    private List<ShiftDto> mapShifts(List<Shift> shifts) {
        if (shifts.isEmpty()) {
            return List.of();
        }
        Set<Long> staffIds = shifts.stream().map(Shift::getStaffId).collect(Collectors.toSet());
        List<Long> shiftIds = shifts.stream().map(Shift::getId).toList();

        Map<Long, StaffRow> staffById = hrStaffRepository.findMapByIds(staffIds);
        Map<Long, Attendance> attendanceByShiftId = attendanceRepository.findByShiftIdIn(shiftIds).stream()
                .collect(Collectors.toMap(Attendance::getShiftId, a -> a));
        OffsetDateTime now = vnTime.now();

        return shifts.stream()
                .map(s -> ShiftDto.of(s, staffById.get(s.getStaffId()), attendanceByShiftId.get(s.getId()), now))
                .sorted(Comparator
                        .comparing(ShiftDto::date)
                        .thenComparing(ShiftDto::startTime)
                        .thenComparing(ShiftDto::endTime)
                        .thenComparing(ShiftDto::staffName, Comparator.nullsLast(VI_COLLATOR))
                        .thenComparingLong(ShiftDto::id))
                .toList();
    }

    private DateRange resolveDateRange(LocalDate from, LocalDate to) {
        LocalDate today = vnTime.today();
        LocalDate effectiveFrom = from != null ? from : today;
        LocalDate effectiveTo = to != null ? to : effectiveFrom.plusDays(6);

        long daysBetween = ChronoUnit.DAYS.between(effectiveFrom, effectiveTo);
        if (daysBetween < 0 || daysBetween + 1 > MAX_RANGE_DAYS) {
            throw new BusinessRuleException("Khoảng ngày không hợp lệ (tối đa 31 ngày).");
        }
        return new DateRange(effectiveFrom, effectiveTo);
    }

    private TimeWindow parseAndValidateFutureWindow(LocalDate date, LocalTime startTime, LocalTime endTime) {
        if (!endTime.isAfter(startTime)) {
            throw new BusinessRuleException("Ca làm phải kết thúc sau giờ bắt đầu và trong cùng một ngày.");
        }
        OffsetDateTime startAt = vnTime.at(date, startTime);
        OffsetDateTime endAt = vnTime.at(date, endTime);
        if (!startAt.isAfter(vnTime.now())) {
            throw new BusinessRuleException("Chỉ xếp ca chưa bắt đầu.");
        }
        return new TimeWindow(startAt, endAt);
    }

    private void validateAssignableStaff(StaffRow staff, Long branchId) {
        if (!staff.isActive()
                || !Objects.equals(staff.branchId(), branchId)
                || staff.role() == UserRole.SUPER_ADMIN) {
            throw new BusinessRuleException("Nhân viên không thuộc chi nhánh hoặc đã ngừng làm việc.");
        }
    }

    private void ensureNoOverlap(Long staffId, OffsetDateTime startAt, OffsetDateTime endAt, Long excludeShiftId) {
        List<Shift> overlaps = shiftRepository.findOverlapping(staffId, startAt, endAt, excludeShiftId);
        if (!overlaps.isEmpty()) {
            Shift first = overlaps.get(0);
            OffsetDateTime vnStart = first.getStartAt().atZoneSameInstant(VnTime.ZONE).toOffsetDateTime();
            OffsetDateTime vnEnd = first.getEndAt().atZoneSameInstant(VnTime.ZONE).toOffsetDateTime();
            throw new BusinessRuleException(String.format(
                    "Nhân viên đã có ca từ %s đến %s ngày %s.",
                    vnStart.format(TIME_FMT), vnEnd.format(TIME_FMT), vnStart.format(DATE_FMT)));
        }
    }

    private void requireBranchManager(CurrentUser user) {
        if (user.role() != UserRole.BRANCH_MANAGER) {
            throw new ForbiddenException("Bạn không có quyền thực hiện thao tác này.");
        }
    }

    private record DateRange(LocalDate from, LocalDate to) {}

    private record TimeWindow(OffsetDateTime startAt, OffsetDateTime endAt) {}
}
