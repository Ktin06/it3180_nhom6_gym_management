package vn.edu.hust.nhom6.gym.feature.report.service;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;

import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import vn.edu.hust.nhom6.gym.common.exception.BusinessRuleException;
import vn.edu.hust.nhom6.gym.common.exception.InvalidRequestException;
import vn.edu.hust.nhom6.gym.common.exception.NotFoundException;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.common.time.VnTime;
import vn.edu.hust.nhom6.gym.feature.branch.repository.BranchLookupRepository.BranchOptionRow;
import vn.edu.hust.nhom6.gym.feature.branch.service.BranchLookupService;
import vn.edu.hust.nhom6.gym.feature.report.dto.ReportBranchDto;
import vn.edu.hust.nhom6.gym.feature.report.dto.ReportHeader;
import vn.edu.hust.nhom6.gym.feature.staff.service.StaffService;

/**
 * Xác định phạm vi chi nhánh và kiểm tra kỳ báo cáo dùng chung cho mọi API F16 (BR-F16-01, BR-F16-02, R3, R6).
 */
@Service
@RequiredArgsConstructor
public class ReportScopeResolver {
    public static final int MAX_PERIOD_DAYS = 366;

    static final String OWNER_BRANCH_REQUIRED = "Chủ chuỗi cần chọn chi nhánh để xem báo cáo.";
    static final String BRANCH_NOT_FOUND = "Không tìm thấy chi nhánh.";
    static final String FROM_AFTER_TO = "Ngày bắt đầu phải trước hoặc bằng ngày kết thúc.";
    static final String TO_AFTER_TODAY = "Ngày kết thúc không được sau hôm nay.";
    static final String PERIOD_TOO_LONG = "Kỳ báo cáo tối đa 366 ngày.";

    private final StaffService staff;
    private final BranchLookupService branches;
    private final VnTime time;

    /** Phạm vi đã xác thực để chạy truy vấn và tạo phần đầu báo cáo. */
    public record ReportScope(
            ReportBranchDto branch,
            LocalDate from,
            LocalDate to,
            OffsetDateTime fromInstant,
            OffsetDateTime toInstantExclusive,
            LocalDate today,
            OffsetDateTime now) {

        public Long branchId() {
            return branch.id();
        }

        public ReportHeader header() {
            return new ReportHeader(branch, from, to, now);
        }
    }

    /**
     * Xác thực chi nhánh và kỳ báo cáo (BR-F16-01, BR-F16-02).
     * Thứ tự kiểm kỳ cố định: (1) {@code from <= to}, (2) {@code to <= hôm nay}, (3) độ dài {@code <= 366} ngày.
     */
    public ReportScope resolve(CurrentUser me, Long requestedBranchId, LocalDate from, LocalDate to) {
        ReportBranchDto branch = resolveBranch(me, requestedBranchId);
        LocalDate today = time.today();
        validatePeriod(from, to, today);

        return new ReportScope(
            branch,
            from,
            to,
            time.dayStart(from),
            time.dayStart(to.plusDays(1)),
            today,
            time.now());
    }

    private ReportBranchDto resolveBranch(CurrentUser me, Long requestedBranchId) {
        Long branchId;
        if (me.isOwner()) {
            if (requestedBranchId == null) {
                throw new InvalidRequestException(OWNER_BRANCH_REQUIRED);
            }
            branchId = requestedBranchId;
        } else {
            branchId = staff.requireBranchId(me.userId());
        }

        BranchOptionRow found = branches.listAll().stream()
            .filter(row -> branchId.equals(row.id()))
            .findFirst()
            .orElseThrow(() -> new NotFoundException(BRANCH_NOT_FOUND));
        return new ReportBranchDto(found.id(), found.code(), found.name());
    }

    private static void validatePeriod(LocalDate from, LocalDate to, LocalDate today) {
        if (from.isAfter(to)) {
            throw new BusinessRuleException(FROM_AFTER_TO);
        }
        if (to.isAfter(today)) {
            throw new BusinessRuleException(TO_AFTER_TODAY);
        }
        long periodDays = ChronoUnit.DAYS.between(from, to) + 1;
        if (periodDays > MAX_PERIOD_DAYS) {
            throw new BusinessRuleException(PERIOD_TOO_LONG);
        }
    }
}
