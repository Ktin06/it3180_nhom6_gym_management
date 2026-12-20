package vn.edu.hust.nhom6.gym.feature.report.service;

import java.math.BigDecimal;
import java.text.Collator;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.feature.packagecatalog.entity.PackageType;
import vn.edu.hust.nhom6.gym.feature.report.dto.ClassReportDto;
import vn.edu.hust.nhom6.gym.feature.report.dto.ClassReportRow;
import vn.edu.hust.nhom6.gym.feature.report.dto.PackageReportDto;
import vn.edu.hust.nhom6.gym.feature.report.dto.PackageReportRow;
import vn.edu.hust.nhom6.gym.feature.report.dto.RetentionReportDto;
import vn.edu.hust.nhom6.gym.feature.report.dto.RetentionRow;
import vn.edu.hust.nhom6.gym.feature.report.dto.RevenueTotals;
import vn.edu.hust.nhom6.gym.feature.report.dto.TrainerReportDto;
import vn.edu.hust.nhom6.gym.feature.report.dto.TrainerReportRow;
import vn.edu.hust.nhom6.gym.feature.report.repository.ReportQueryRepository;
import vn.edu.hust.nhom6.gym.feature.report.repository.ReportQueryRepository.ClassStatsRow;
import vn.edu.hust.nhom6.gym.feature.report.repository.ReportQueryRepository.RetentionStatsRow;
import vn.edu.hust.nhom6.gym.feature.report.repository.ReportQueryRepository.StaffBriefRow;
import vn.edu.hust.nhom6.gym.feature.report.repository.ReportQueryRepository.TrainerClassStatsRow;
import vn.edu.hust.nhom6.gym.feature.report.repository.ReportQueryRepository.TrainerPtStatsRow;
import vn.edu.hust.nhom6.gym.feature.report.service.ReportScopeResolver.ReportScope;

/**
 * Nghiệp vụ đọc bốn báo cáo nâng cao F16 (UC-F16.1 đến UC-F16.4, BR-F16-01 đến BR-F16-10).
 * Chỉ đọc, không sửa dữ liệu, không ghi {@code audit_logs}.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReportService {
    public static final int RENEWAL_WINDOW_DAYS = 30;
    private static final Collator VI_COLLATOR = Collator.getInstance(Locale.forLanguageTag("vi-VN"));
    private static final List<PackageType> RETENTION_TYPE_ORDER = List.of(
        PackageType.TIME, PackageType.SESSION, PackageType.PT);

    private final ReportScopeResolver scopeResolver;
    private final ReportQueryRepository queries;

    /** Báo cáo doanh thu theo gói và tổng theo ba loại dòng hóa đơn (UC-F16.1, BR-F16-03–05). */
    public PackageReportDto packages(CurrentUser me, Long branchId, LocalDate from, LocalDate to) {
        ReportScope scope = scopeResolver.resolve(me, branchId, from, to);

        List<PackageReportRow> rows = queries.findPackageRevenue(
            scope.branchId(), scope.fromInstant(), scope.toInstantExclusive()).stream()
            .sorted(Comparator.comparingLong(PackageReportRow::revenue).reversed()
                .thenComparing(PackageReportRow::packageCode))
            .toList();

        Map<String, Long> totalsByType = queries.sumRevenueByItemType(
            scope.branchId(), scope.fromInstant(), scope.toInstantExclusive());
        long packageRevenue = totalsByType.getOrDefault("PACKAGE", 0L);
        long productRevenue = totalsByType.getOrDefault("PRODUCT", 0L);
        long transferFeeRevenue = totalsByType.getOrDefault("TRANSFER_FEE", 0L);
        RevenueTotals totals = new RevenueTotals(
            packageRevenue,
            productRevenue,
            transferFeeRevenue,
            packageRevenue + productRevenue + transferFeeRevenue);

        return PackageReportDto.of(scope.header(), rows, totals);
    }

    /** Báo cáo hoạt động và hoa hồng huấn luyện viên (UC-F16.2, BR-F16-06, BR-F16-07). */
    public TrainerReportDto trainers(CurrentUser me, Long branchId, LocalDate from, LocalDate to) {
        ReportScope scope = scopeResolver.resolve(me, branchId, from, to);

        Map<Long, TrainerPtStatsRow> ptStats = queries.findTrainerPtStats(
            scope.branchId(), scope.fromInstant(), scope.toInstantExclusive(), scope.now());
        Map<Long, TrainerClassStatsRow> classStats = queries.findTrainerClassStats(
            scope.branchId(), scope.fromInstant(), scope.toInstantExclusive(), scope.now());

        Map<Long, StaffBriefRow> staffById = new LinkedHashMap<>();
        for (StaffBriefRow trainer : queries.findBranchTrainers(scope.branchId())) {
            staffById.put(trainer.staffId(), trainer);
        }

        Set<Long> extraIds = new LinkedHashSet<>();
        for (Long id : ptStats.keySet()) {
            if (!staffById.containsKey(id)) {
                extraIds.add(id);
            }
        }
        for (Long id : classStats.keySet()) {
            if (!staffById.containsKey(id)) {
                extraIds.add(id);
            }
        }
        for (StaffBriefRow extra : queries.findStaffByIds(extraIds)) {
            staffById.put(extra.staffId(), extra);
        }

        List<TrainerReportRow> rows = staffById.values().stream()
            .map(staff -> {
                TrainerPtStatsRow pt = ptStats.get(staff.staffId());
                TrainerClassStatsRow cls = classStats.get(staff.staffId());
                return new TrainerReportRow(
                    staff.staffId(),
                    staff.staffCode(),
                    staff.fullName(),
                    pt == null ? 0L : pt.ptDone(),
                    pt == null ? 0L : pt.ptNoShow(),
                    pt == null ? 0L : pt.ptUnconfirmed(),
                    pt == null ? 0L : pt.commission(),
                    cls == null ? 0L : cls.classSessions(),
                    cls == null ? 0L : cls.classAttendances());
            })
            .sorted(Comparator.comparingLong(TrainerReportRow::ptDone).reversed()
                .thenComparing(TrainerReportRow::fullName, VI_COLLATOR))
            .toList();

        return TrainerReportDto.of(scope.header(), rows);
    }

    /** Báo cáo mức lấp đầy và có mặt theo loại lớp (UC-F16.3, BR-F16-08). */
    public ClassReportDto classes(CurrentUser me, Long branchId, LocalDate from, LocalDate to) {
        ReportScope scope = scopeResolver.resolve(me, branchId, from, to);

        List<ClassStatsRow> stats = queries.findClassStats(
            scope.branchId(), scope.fromInstant(), scope.toInstantExclusive(), scope.now());

        List<ClassReportRow> rows = stats.stream()
            .map(s -> new ClassReportRow(
                s.classTypeId(),
                s.classTypeName(),
                s.sessions(),
                s.cancelledSessions(),
                s.capacity(),
                s.bookings(),
                s.attended(),
                s.noShow(),
                ReportRates.percent(s.bookings(), s.capacity()),
                ReportRates.percent(s.attended(), s.attended() + s.noShow())))
            .sorted(Comparator.comparing(ClassReportRow::fillRate,
                    Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(ClassReportRow::classTypeName, VI_COLLATOR))
            .toList();

        return ClassReportDto.of(scope.header(), rows);
    }

    /** Báo cáo tỷ lệ giữ chân / tỷ lệ gia hạn theo loại gói (UC-F16.4, BR-F16-09). */
    public RetentionReportDto retention(CurrentUser me, Long branchId, LocalDate from, LocalDate to) {
        ReportScope scope = scopeResolver.resolve(me, branchId, from, to);

        Map<PackageType, RetentionStatsRow> stats = queries.findRetentionStats(
            scope.branchId(), scope.from(), scope.to(), RENEWAL_WINDOW_DAYS);

        List<RetentionRow> rows = new ArrayList<>(RETENTION_TYPE_ORDER.size());
        long totalExpired = 0L;
        long totalRenewed = 0L;
        for (PackageType type : RETENTION_TYPE_ORDER) {
            RetentionStatsRow stat = stats.get(type);
            long expired = stat == null ? 0L : stat.expired();
            long renewed = stat == null ? 0L : stat.renewed();
            totalExpired += expired;
            totalRenewed += renewed;
            rows.add(new RetentionRow(type, expired, renewed, ReportRates.percent(renewed, expired)));
        }

        RetentionRow total = new RetentionRow(null, totalExpired, totalRenewed,
            ReportRates.percent(totalRenewed, totalExpired));
        boolean pendingWindow = scope.to().plusDays(RENEWAL_WINDOW_DAYS).isAfter(scope.today());

        return RetentionReportDto.of(scope.header(), RENEWAL_WINDOW_DAYS, pendingWindow, rows, total);
    }
}
