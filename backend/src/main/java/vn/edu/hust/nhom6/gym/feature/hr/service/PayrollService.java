package vn.edu.hust.nhom6.gym.feature.hr.service;

import java.text.Collator;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import vn.edu.hust.nhom6.gym.common.exception.BusinessRuleException;
import vn.edu.hust.nhom6.gym.common.exception.ForbiddenException;
import vn.edu.hust.nhom6.gym.common.exception.InvalidRequestException;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.common.time.VnTime;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.branch.repository.BranchLookupRepository.BranchOptionRow;
import vn.edu.hust.nhom6.gym.feature.hr.dto.PayrollRowDto;
import vn.edu.hust.nhom6.gym.feature.hr.dto.PayrollSheetDto;
import vn.edu.hust.nhom6.gym.feature.hr.dto.PayrollTotalsDto;
import vn.edu.hust.nhom6.gym.feature.hr.entity.Payroll;
import vn.edu.hust.nhom6.gym.feature.hr.entity.PayrollStatus;
import vn.edu.hust.nhom6.gym.feature.hr.repository.HrPayrollLockRepository;
import vn.edu.hust.nhom6.gym.feature.hr.repository.HrPayrollLockRepository.ShiftAttendanceSummary;
import vn.edu.hust.nhom6.gym.feature.hr.repository.HrPtSessionRepository;
import vn.edu.hust.nhom6.gym.feature.hr.repository.HrPtSessionRepository.PtCommissionSummary;
import vn.edu.hust.nhom6.gym.feature.hr.repository.HrStaffRepository;
import vn.edu.hust.nhom6.gym.feature.hr.repository.HrStaffRepository.StaffRow;
import vn.edu.hust.nhom6.gym.feature.hr.repository.PayrollRepository;

/**
 * Nghiệp vụ xem, tính, chốt và đánh dấu đã trả bảng lương tháng (F13 T048, T052, UC-F13.5).
 */
@Service
public class PayrollService {

    private static final Pattern MONTH_PATTERN = Pattern.compile("^[0-9]{4}-(0[1-9]|1[0-2])$");
    private static final DateTimeFormatter MONTH_DISPLAY_FMT = DateTimeFormatter.ofPattern("MM/yyyy");
    private static final Collator VI_COLLATOR = Collator.getInstance(Locale.forLanguageTag("vi-VN"));

    private final PayrollRepository payrollRepository;
    private final HrStaffRepository hrStaffRepository;
    private final HrPtSessionRepository hrPtSessionRepository;
    private final HrPayrollLockRepository hrPayrollLockRepository;
    private final HrScope hrScope;
    private final VnTime vnTime;

    public PayrollService(
            PayrollRepository payrollRepository,
            HrStaffRepository hrStaffRepository,
            HrPtSessionRepository hrPtSessionRepository,
            HrPayrollLockRepository hrPayrollLockRepository,
            HrScope hrScope,
            VnTime vnTime) {
        this.payrollRepository = payrollRepository;
        this.hrStaffRepository = hrStaffRepository;
        this.hrPtSessionRepository = hrPtSessionRepository;
        this.hrPayrollLockRepository = hrPayrollLockRepository;
        this.hrScope = hrScope;
        this.vnTime = vnTime;
    }

    /**
     * Xem bảng lương tháng của chi nhánh (API 9, BR-F13-01, BR-F13-14).
     * Tháng chưa tính trả danh sách rỗng và {@code status = null}.
     */
    @Transactional(readOnly = true)
    public PayrollSheetDto get(CurrentUser user, String month, Long requestedBranchId) {
        YearMonth ym = parseMonth(month);
        BranchOptionRow branch = hrScope.resolveBranch(user, requestedBranchId);
        List<Payroll> payrolls = payrollRepository.findByBranchIdAndMonth(branch.id(), month);
        return buildSheet(branch, month, ym, payrolls);
    }

    /**
     * Tính hoặc tính lại bảng lương nháp cho mọi nhân viên ACTIVE của chi nhánh (API 10, BR-F13-12..14, R7).
     * Các dòng đã {@code CONFIRMED} hoặc {@code PAID} được giữ nguyên.
     */
    @Transactional
    public PayrollSheetDto calculate(CurrentUser user, String month) {
        requireBranchManager(user);
        YearMonth ym = parseMonth(month);
        YearMonth currentMonth = YearMonth.from(vnTime.today());
        if (!ym.isBefore(currentMonth)) {
            throw new BusinessRuleException("Chỉ tính lương cho tháng đã kết thúc.");
        }

        BranchOptionRow branch = hrScope.resolveBranch(user, null);
        hrPayrollLockRepository.lockBranch(branch.id());

        List<StaffRow> activeStaff = hrStaffRepository.listActiveByBranch(branch.id()).stream()
                .filter(s -> s.role() != UserRole.SUPER_ADMIN)
                .toList();

        if (!activeStaff.isEmpty()) {
            OffsetDateTime from = vnTime.dayStart(ym.atDay(1));
            OffsetDateTime to = vnTime.dayStart(ym.plusMonths(1).atDay(1));

            List<Long> staffIds = activeStaff.stream().map(StaffRow::id).toList();
            Map<Long, Payroll> existingByStaff = new LinkedHashMap<>();
            for (Payroll existing : payrollRepository.findByStaffIdInAndMonth(staffIds, month)) {
                existingByStaff.put(existing.getStaffId(), existing);
            }

            Map<Long, ShiftAttendanceSummary> shiftMap =
                    hrPayrollLockRepository.summarizeShiftsByStaffIds(staffIds, from, to);
            Map<Long, PtCommissionSummary> ptMap =
                    hrPtSessionRepository.sumDoneByTrainerIds(staffIds, from, to);

            for (StaffRow staff : activeStaff) {
                Payroll existing = existingByStaff.get(staff.id());
                if (existing != null && (existing.getStatus() != PayrollStatus.DRAFT
                        || !Objects.equals(existing.getBranchId(), branch.id()))) {
                    continue;
                }

                ShiftAttendanceSummary shifts = shiftMap.getOrDefault(staff.id(), ShiftAttendanceSummary.EMPTY);
                PtCommissionSummary pt = ptMap.getOrDefault(staff.id(), PtCommissionSummary.EMPTY);
                PayrollCalculator.Result calc = PayrollCalculator.calculate(
                        staff.baseSalary(), pt.commissionAmount(), shifts.scheduledShifts(), shifts.absentShifts());

                if (existing != null) {
                    existing.updateAmounts(calc.baseAmount(), calc.commissionAmount(), calc.deduction(), calc.total());
                    payrollRepository.save(existing);
                } else {
                    Payroll created = Payroll.createDraft(
                            staff.id(),
                            staff.branchId(),
                            month,
                            calc.baseAmount(),
                            calc.commissionAmount(),
                            calc.deduction(),
                            calc.total());
                    payrollRepository.save(created);
                }
            }
            payrollRepository.flush();
        }

        List<Payroll> payrolls = payrollRepository.findByBranchIdAndMonth(branch.id(), month);
        return buildSheet(branch, month, ym, payrolls);
    }

    /**
     * Chốt bảng lương tháng của chi nhánh: kiểm tra buổi PT {@code BOOKED}, tính lại lần cuối các dòng
     * {@code DRAFT} rồi chuyển sang {@code CONFIRMED} trong một giao dịch (API 11, BR-F13-15, R7, R8).
     */
    @Transactional
    public PayrollSheetDto confirm(CurrentUser user, String month) {
        requireBranchManager(user);
        YearMonth ym = parseMonth(month);
        BranchOptionRow branch = hrScope.resolveBranch(user, null);
        hrPayrollLockRepository.lockBranch(branch.id());

        List<Payroll> payrolls = payrollRepository.findByBranchIdAndMonth(branch.id(), month);
        String displayMonth = ym.format(MONTH_DISPLAY_FMT);
        if (payrolls.isEmpty()) {
            throw new BusinessRuleException(String.format("Chưa tính lương tháng %s.", displayMonth));
        }

        List<Payroll> drafts = payrolls.stream()
                .filter(p -> p.getStatus() == PayrollStatus.DRAFT)
                .toList();
        if (drafts.isEmpty()) {
            throw new BusinessRuleException(String.format("Bảng lương tháng %s đã chốt.", displayMonth));
        }

        OffsetDateTime from = vnTime.dayStart(ym.atDay(1));
        OffsetDateTime to = vnTime.dayStart(ym.plusMonths(1).atDay(1));
        List<Long> draftStaffIds = drafts.stream().map(Payroll::getStaffId).toList();

        long bookedCount = hrPtSessionRepository.countBookedByTrainerIds(draftStaffIds, from, to);
        if (bookedCount > 0) {
            throw new BusinessRuleException(String.format(
                    "Còn %d buổi PT trong tháng %s chưa xác nhận hoặc ghi vắng. Xác nhận hết trước khi chốt lương.",
                    bookedCount, displayMonth));
        }

        Map<Long, StaffRow> staffMap = hrStaffRepository.findMapByIds(draftStaffIds);
        Map<Long, ShiftAttendanceSummary> shiftMap =
                hrPayrollLockRepository.summarizeShiftsByStaffIds(draftStaffIds, from, to);
        Map<Long, PtCommissionSummary> ptMap =
                hrPtSessionRepository.sumDoneByTrainerIds(draftStaffIds, from, to);

        for (Payroll draft : drafts) {
            StaffRow staff = staffMap.get(draft.getStaffId());
            int baseSalary = staff != null ? staff.baseSalary() : draft.getBaseAmount();
            ShiftAttendanceSummary shifts = shiftMap.getOrDefault(draft.getStaffId(), ShiftAttendanceSummary.EMPTY);
            PtCommissionSummary pt = ptMap.getOrDefault(draft.getStaffId(), PtCommissionSummary.EMPTY);
            PayrollCalculator.Result calc = PayrollCalculator.calculate(
                    baseSalary, pt.commissionAmount(), shifts.scheduledShifts(), shifts.absentShifts());
            draft.updateAmounts(calc.baseAmount(), calc.commissionAmount(), calc.deduction(), calc.total());
            draft.confirm();
        }
        payrollRepository.saveAllAndFlush(drafts);

        return buildSheet(branch, month, ym, payrolls);
    }

    /**
     * Đánh dấu đã trả cho mọi dòng {@code CONFIRMED} trong tháng của chi nhánh (API 12, BR-F13-14, R7, R8).
     * {@code seenPayrollIds} phải đúng bằng tập dòng đó, để không trả cho người mà bảng của người bấm chưa hiện.
     */
    @Transactional
    public PayrollSheetDto markPaid(CurrentUser user, String month, List<Long> seenPayrollIds) {
        requireBranchManager(user);
        YearMonth ym = parseMonth(month);
        BranchOptionRow branch = hrScope.resolveBranch(user, null);
        hrPayrollLockRepository.lockBranch(branch.id());

        List<Payroll> payrolls = payrollRepository.findByBranchIdAndMonth(branch.id(), month);
        List<Payroll> confirmed = payrolls.stream()
                .filter(p -> p.getStatus() == PayrollStatus.CONFIRMED)
                .toList();
        if (confirmed.isEmpty()) {
            throw new BusinessRuleException(String.format(
                    "Bảng lương tháng %s chưa chốt.", ym.format(MONTH_DISPLAY_FMT)));
        }

        Set<Long> confirmedIds = confirmed.stream().map(Payroll::getId).collect(Collectors.toSet());
        if (!confirmedIds.equals(new HashSet<>(seenPayrollIds))) {
            throw new BusinessRuleException(String.format(
                    "Bảng lương tháng %s đã thay đổi. Kiểm tra lại bảng rồi đánh dấu đã trả.",
                    ym.format(MONTH_DISPLAY_FMT)));
        }

        for (Payroll payroll : confirmed) {
            payroll.markPaid();
        }
        payrollRepository.saveAllAndFlush(confirmed);

        return buildSheet(branch, month, ym, payrolls);
    }

    private PayrollSheetDto buildSheet(BranchOptionRow branch, String month, YearMonth ym, List<Payroll> payrolls) {
        if (payrolls.isEmpty()) {
            return new PayrollSheetDto(hrScope.toDto(branch), month, null, List.of(), PayrollTotalsDto.ZERO);
        }

        OffsetDateTime from = vnTime.dayStart(ym.atDay(1));
        OffsetDateTime to = vnTime.dayStart(ym.plusMonths(1).atDay(1));
        List<Long> staffIds = payrolls.stream().map(Payroll::getStaffId).toList();

        Map<Long, StaffRow> staffMap = hrStaffRepository.findMapByIds(staffIds);
        Map<Long, ShiftAttendanceSummary> shiftMap =
                hrPayrollLockRepository.summarizeShiftsByStaffIds(staffIds, from, to);
        Map<Long, PtCommissionSummary> ptMap =
                hrPtSessionRepository.sumDoneByTrainerIds(staffIds, from, to);

        List<PayrollRowDto> rows = payrolls.stream()
                .map(p -> {
                    StaffRow staff = staffMap.get(p.getStaffId());
                    ShiftAttendanceSummary shifts = shiftMap.getOrDefault(p.getStaffId(), ShiftAttendanceSummary.EMPTY);
                    PtCommissionSummary pt = ptMap.getOrDefault(p.getStaffId(), PtCommissionSummary.EMPTY);
                    return new PayrollRowDto(
                            p.getId(),
                            p.getStaffId(),
                            staff != null ? staff.staffCode() : "",
                            staff != null ? staff.fullName() : "",
                            staff != null ? staff.role() : null,
                            shifts.scheduledShifts(),
                            shifts.absentShifts(),
                            shifts.lateShifts(),
                            shifts.earlyLeaveShifts(),
                            pt.doneCount(),
                            p.getBaseAmount(),
                            p.getCommissionAmount(),
                            p.getDeduction(),
                            p.getTotal(),
                            p.getStatus());
                })
                .sorted(Comparator
                        .<PayrollRowDto>comparingInt(r -> roleOrder(r.role()))
                        .thenComparing(PayrollRowDto::fullName, VI_COLLATOR)
                        .thenComparing(PayrollRowDto::staffId))
                .toList();

        long totalBase = 0L;
        long totalCommission = 0L;
        long totalDeduction = 0L;
        long totalNet = 0L;
        boolean hasDraft = false;
        boolean hasConfirmed = false;

        for (PayrollRowDto row : rows) {
            totalBase += row.baseAmount();
            totalCommission += row.commissionAmount();
            totalDeduction += row.deduction();
            totalNet += row.total();
            if (row.status() == PayrollStatus.DRAFT) {
                hasDraft = true;
            } else if (row.status() == PayrollStatus.CONFIRMED) {
                hasConfirmed = true;
            }
        }

        PayrollStatus sheetStatus;
        if (hasDraft) {
            sheetStatus = PayrollStatus.DRAFT;
        } else if (hasConfirmed) {
            sheetStatus = PayrollStatus.CONFIRMED;
        } else {
            sheetStatus = PayrollStatus.PAID;
        }

        PayrollTotalsDto totals = new PayrollTotalsDto(totalBase, totalCommission, totalDeduction, totalNet);
        return new PayrollSheetDto(hrScope.toDto(branch), month, sheetStatus, rows, totals);
    }

    private static void requireBranchManager(CurrentUser user) {
        if (user.role() != UserRole.BRANCH_MANAGER) {
            throw new ForbiddenException("Bạn không có quyền thực hiện thao tác này.");
        }
    }

    private static YearMonth parseMonth(String month) {
        if (month == null || !MONTH_PATTERN.matcher(month).matches()) {
            throw new InvalidRequestException("Tháng phải đúng định dạng YYYY-MM.");
        }
        return YearMonth.parse(month);
    }

    private static int roleOrder(UserRole role) {
        if (role == null) {
            return 3;
        }
        return switch (role) {
            case BRANCH_MANAGER -> 0;
            case RECEPTIONIST -> 1;
            case TRAINER -> 2;
            default -> 3;
        };
    }
}
