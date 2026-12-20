package vn.edu.hust.nhom6.gym.feature.report;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.report.dto.ClassReportDto;
import vn.edu.hust.nhom6.gym.feature.report.dto.ClassReportRow;
import vn.edu.hust.nhom6.gym.feature.report.dto.ReportBranchDto;
import vn.edu.hust.nhom6.gym.feature.report.dto.ReportScopeType;
import vn.edu.hust.nhom6.gym.feature.report.dto.TrainerReportDto;
import vn.edu.hust.nhom6.gym.feature.report.dto.TrainerReportRow;
import vn.edu.hust.nhom6.gym.feature.report.repository.ReportQueryRepository;
import vn.edu.hust.nhom6.gym.feature.report.repository.ReportQueryRepository.ClassStatsRow;
import vn.edu.hust.nhom6.gym.feature.report.repository.ReportQueryRepository.StaffBriefRow;
import vn.edu.hust.nhom6.gym.feature.report.repository.ReportQueryRepository.TrainerPtStatsRow;
import vn.edu.hust.nhom6.gym.feature.report.service.ReportScopeResolver;
import vn.edu.hust.nhom6.gym.feature.report.service.ReportScopeResolver.ReportScope;
import vn.edu.hust.nhom6.gym.feature.report.service.ReportService;

/** Kiểm thử đơn vị thứ tự sắp xếp tiếng Việt trên báo cáo HLV và lớp (BR-F16-06, BR-F16-08). */
class ReportServiceSortingTest {
    private ReportScopeResolver scopeResolver;
    private ReportQueryRepository queries;
    private ReportService service;
    private CurrentUser manager;

    @BeforeEach
    void setUp() {
        scopeResolver = mock(ReportScopeResolver.class);
        queries = mock(ReportQueryRepository.class);
        service = new ReportService(scopeResolver, queries);
        manager = new CurrentUser(10L, UserRole.BRANCH_MANAGER);

        LocalDate from = LocalDate.of(2026, 11, 1);
        LocalDate to = LocalDate.of(2026, 11, 30);
        OffsetDateTime fromInstant = OffsetDateTime.parse("2026-10-31T17:00:00Z");
        OffsetDateTime toExclusive = OffsetDateTime.parse("2026-11-30T17:00:00Z");
        OffsetDateTime now = OffsetDateTime.parse("2026-12-02T03:00:00Z");

        when(scopeResolver.resolve(eq(manager), eq(null), eq(from), eq(to)))
            .thenReturn(new ReportScope(
                ReportScopeType.BRANCH,
                new ReportBranchDto(1L, "CN01", "Cơ sở 1"),
                from,
                to,
                fromInstant,
                toExclusive,
                LocalDate.of(2026, 12, 2),
                now));
    }

    @Test
    @DisplayName("TC-F16.2.1-01d: bằng số buổi PT thì xếp họ tên theo bảng chữ cái tiếng Việt, Đỗ An đứng trước Vũ Hà")
    void trainersWithEqualPtDoneSortByVietnameseCollation() {
        when(queries.findBranchTrainers(1L)).thenReturn(List.of(
            new StaffBriefRow(1L, "PT01", "Vũ Hà"),
            new StaffBriefRow(2L, "PT02", "Đỗ An"),
            new StaffBriefRow(3L, "PT03", "Bùi Bình"),
            new StaffBriefRow(4L, "PT04", "Trần Cao")));
        when(queries.findTrainerPtStats(eq(1L), any(), any(), any())).thenReturn(Map.of(
            1L, new TrainerPtStatsRow(1L, 2L, 0L, 0L, 60_000L),
            2L, new TrainerPtStatsRow(2L, 2L, 0L, 0L, 60_000L),
            3L, new TrainerPtStatsRow(3L, 2L, 0L, 0L, 60_000L),
            4L, new TrainerPtStatsRow(4L, 5L, 0L, 0L, 150_000L)));
        when(queries.findTrainerClassStats(eq(1L), any(), any(), any())).thenReturn(Map.of());

        TrainerReportDto dto = service.trainers(manager, null, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30));
        assertThat(dto.rows()).extracting(TrainerReportRow::fullName)
            .containsExactly("Trần Cao", "Bùi Bình", "Đỗ An", "Vũ Hà");
    }

    @Test
    @DisplayName("TC-F16.3.1-01d: bằng tỷ lệ lấp đầy thì xếp tên loại lớp theo bảng chữ cái tiếng Việt, Đạp xe đứng trước Yoga và Zumba")
    void classesWithEqualFillRateSortByVietnameseCollation() {
        when(queries.findClassStats(eq(1L), any(), any(), any())).thenReturn(List.of(
            new ClassStatsRow(1L, "Zumba", 2L, 0L, 20L, 10L, 10L, 0L),
            new ClassStatsRow(2L, "Đạp xe", 2L, 0L, 20L, 10L, 10L, 0L),
            new ClassStatsRow(3L, "Boxing", 2L, 0L, 20L, 16L, 16L, 0L),
            new ClassStatsRow(4L, "Yoga", 2L, 0L, 20L, 10L, 10L, 0L)));

        ClassReportDto dto = service.classes(manager, null, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30));
        assertThat(dto.rows()).extracting(ClassReportRow::classTypeName)
            .containsExactly("Boxing", "Đạp xe", "Yoga", "Zumba");
    }
}
