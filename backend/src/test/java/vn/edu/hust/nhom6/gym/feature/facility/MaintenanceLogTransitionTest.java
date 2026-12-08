package vn.edu.hust.nhom6.gym.feature.facility;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.edu.hust.nhom6.gym.common.exception.ConflictException;
import vn.edu.hust.nhom6.gym.feature.facility.entity.MaintenanceLog;
import vn.edu.hust.nhom6.gym.feature.facility.entity.MaintenanceStatus;

/**
 * Kiểm thử đơn vị mọi bước chuyển trạng thái của {@link MaintenanceLog} (F11 T013, BR-F11-08, UC-F11.3 A1).
 */
class MaintenanceLogTransitionTest {

    @Test
    @DisplayName("BR-F11-08: REPORTED chuyển hợp lệ sang SCHEDULED, IN_PROGRESS, hoặc DONE")
    void transitionsFromReported() {
        MaintenanceLog toScheduled = MaintenanceLog.report(1L, 10L, "Trượt băng");
        toScheduled.schedule(LocalDate.of(2026, 12, 7));
        assertThat(toScheduled.getStatus()).isEqualTo(MaintenanceStatus.SCHEDULED);
        assertThat(toScheduled.getScheduledDate()).isEqualTo(LocalDate.of(2026, 12, 7));

        MaintenanceLog toInProgress = MaintenanceLog.report(1L, 10L, "Trượt băng");
        toInProgress.start();
        assertThat(toInProgress.getStatus()).isEqualTo(MaintenanceStatus.IN_PROGRESS);

        MaintenanceLog toDone = MaintenanceLog.report(1L, 10L, "Báo nhầm");
        toDone.complete(LocalDate.of(2026, 12, 5), 0);
        assertThat(toDone.getStatus()).isEqualTo(MaintenanceStatus.DONE);
        assertThat(toDone.getCompletedDate()).isEqualTo(LocalDate.of(2026, 12, 5));
        assertThat(toDone.getCost()).isZero();
    }

    @Test
    @DisplayName("BR-F11-08: SCHEDULED chuyển hợp lệ sang SCHEDULED (dời ngày), IN_PROGRESS, DONE và gộp báo hỏng A1")
    void transitionsFromScheduled() {
        MaintenanceLog log = MaintenanceLog.plan(1L, 10L, "Tra dầu băng chạy", LocalDate.of(2026, 12, 7));
        log.schedule(LocalDate.of(2026, 12, 10));
        assertThat(log.getStatus()).isEqualTo(MaintenanceStatus.SCHEDULED);
        assertThat(log.getScheduledDate()).isEqualTo(LocalDate.of(2026, 12, 10));

        log.appendBreakdown(LocalDate.of(2026, 12, 10), "Lễ tân An", "Băng chạy kêu to");
        assertThat(log.getStatus()).isEqualTo(MaintenanceStatus.SCHEDULED);
        assertThat(log.getScheduledDate()).isEqualTo(LocalDate.of(2026, 12, 10));
        assertThat(log.getReportedBy()).isEqualTo(10L);
        assertThat(log.getIssue()).isEqualTo("Tra dầu băng chạy\n[Báo hỏng 10/12/2026 – Lễ tân An] Băng chạy kêu to");

        MaintenanceLog toStart = MaintenanceLog.plan(1L, 10L, "Tra dầu", LocalDate.of(2026, 12, 7));
        toStart.start();
        assertThat(toStart.getStatus()).isEqualTo(MaintenanceStatus.IN_PROGRESS);

        MaintenanceLog toDone = MaintenanceLog.plan(1L, 10L, "Tra dầu", LocalDate.of(2026, 12, 7));
        toDone.complete(LocalDate.of(2026, 12, 7), null);
        assertThat(toDone.getStatus()).isEqualTo(MaintenanceStatus.DONE);
        assertThat(toDone.getCost()).isNull();
    }

    @Test
    @DisplayName("BR-F11-08: IN_PROGRESS chỉ chuyển sang DONE; schedule/start/appendBreakdown ném 409")
    void transitionsFromInProgress() {
        MaintenanceLog log = MaintenanceLog.report(1L, 10L, "Hỏng motor");
        log.start();

        assertThatThrownBy(() -> log.schedule(LocalDate.of(2026, 12, 8)))
            .isInstanceOf(ConflictException.class);
        assertThatThrownBy(log::start)
            .isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> log.appendBreakdown(LocalDate.of(2026, 12, 5), "NV", "Lỗi khác"))
            .isInstanceOf(ConflictException.class);

        log.complete(LocalDate.of(2026, 12, 5), 350_000);
        assertThat(log.getStatus()).isEqualTo(MaintenanceStatus.DONE);
        assertThat(log.getCost()).isEqualTo(350_000);
    }

    @Test
    @DisplayName("BR-F11-08: DONE là trạng thái cuối; mọi thao tác tiếp theo ném 409")
    void doneIsTerminal() {
        MaintenanceLog log = MaintenanceLog.report(1L, 10L, "Hỏng dây cáp");
        log.complete(LocalDate.of(2026, 12, 5), 100_000);

        assertThatThrownBy(() -> log.schedule(LocalDate.of(2026, 12, 9)))
            .isInstanceOf(ConflictException.class);
        assertThatThrownBy(log::start)
            .isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> log.complete(LocalDate.of(2026, 12, 6), 200_000))
            .isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> log.appendBreakdown(LocalDate.of(2026, 12, 6), "NV", "Lỗi"))
            .isInstanceOf(ConflictException.class);
    }

    @Test
    @DisplayName("S3-58: hoàn tất báo nhầm thêm tiền tố 'Báo nhầm: ' và không thêm lặp nếu đã bắt đầu bằng 'Báo nhầm'")
    void completeWithFalseAlarmPrefixesOnce() {
        MaintenanceLog normal = MaintenanceLog.report(1L, 10L, "Băng chạy trượt");
        normal.complete(LocalDate.of(2026, 12, 5), 0, true);
        assertThat(normal.getStatus()).isEqualTo(MaintenanceStatus.DONE);
        assertThat(normal.getCost()).isZero();
        assertThat(normal.getIssue()).isEqualTo("Báo nhầm: Băng chạy trượt");

        MaintenanceLog alreadyPrefixed = MaintenanceLog.report(1L, 10L, "Báo nhầm: máy không hỏng");
        alreadyPrefixed.complete(LocalDate.of(2026, 12, 5), 0, true);
        assertThat(alreadyPrefixed.getIssue()).isEqualTo("Báo nhầm: máy không hỏng");

        MaintenanceLog alreadyShort = MaintenanceLog.report(1L, 10L, "Báo nhầm - bấm nhầm");
        alreadyShort.complete(LocalDate.of(2026, 12, 5), 0, true);
        assertThat(alreadyShort.getIssue()).isEqualTo("Báo nhầm - bấm nhầm");

        MaintenanceLog alreadyLower = MaintenanceLog.report(1L, 10L, "báo nhầm: nhấn nhầm nút");
        alreadyLower.complete(LocalDate.of(2026, 12, 5), 0, true);
        assertThat(alreadyLower.getIssue()).isEqualTo("báo nhầm: nhấn nhầm nút");

        MaintenanceLog regular = MaintenanceLog.report(1L, 10L, "Hỏng cảm biến");
        regular.complete(LocalDate.of(2026, 12, 5), 150_000, false);
        assertThat(regular.getIssue()).isEqualTo("Hỏng cảm biến");
        assertThat(regular.getCost()).isEqualTo(150_000);
    }
}
