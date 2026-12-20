package vn.edu.hust.nhom6.gym.feature.report;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import vn.edu.hust.nhom6.gym.TestcontainersConfiguration;
import vn.edu.hust.nhom6.gym.common.time.MutableClock;
import vn.edu.hust.nhom6.gym.common.time.MutableClockConfiguration;
import vn.edu.hust.nhom6.gym.feature.auth.service.JwtTokenService;

/** Kiểm thử tích hợp API báo cáo theo huấn luyện viên (T017, US-F16.2.1). */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
class TrainerReportIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired JwtTokenService tokens;
    @Autowired MutableClock clock;

    ReportFixtures f;

    @BeforeEach
    void setUp() {
        clock.setVn(LocalDateTime.of(2026, 12, 2, 10, 0));
        f = new ReportFixtures(jdbc, tokens);
        f.reset();
    }

    @Test
    @DisplayName("TC-F16.2.1-01a: đếm buổi PT theo trạng thái DONE/NO_SHOW/BOOKED quá giờ, bỏ CANCELLED, cộng hoa hồng")
    void countsPtSessionsAndCommission() throws Exception {
        Long an = f.trainerStaff(f.cn01, "PT01", "Trần Văn An", "ACTIVE");
        Long member = f.member(f.cn01, "Hội viên 1");
        Long ptPkg = f.pkg("PT10", "PT 10 buổi", "PT", 10, 3_000_000, f.cn01, "ACTIVE");
        Long ms = f.membership(member, ptPkg, "PT", f.cn01, f.cn01, null,
            LocalDate.of(2026, 11, 1), LocalDate.of(2026, 12, 31), "ACTIVE");

        for (int i = 1; i <= 5; i++) {
            f.ptSession(an, member, ms, f.cn01,
                LocalDateTime.of(2026, 11, i, 9, 0), LocalDateTime.of(2026, 11, i, 10, 0),
                "DONE", 30_000, LocalDateTime.of(2026, 11, i, 10, 5));
        }
        f.ptSession(an, member, ms, f.cn01,
            LocalDateTime.of(2026, 11, 10, 9, 0), LocalDateTime.of(2026, 11, 10, 10, 0),
            "NO_SHOW", null, null);
        f.ptSession(an, member, ms, f.cn01,
            LocalDateTime.of(2026, 11, 11, 9, 0), LocalDateTime.of(2026, 11, 11, 10, 0),
            "CANCELLED", null, null);
        f.ptSession(an, member, ms, f.cn01,
            LocalDateTime.of(2026, 11, 12, 9, 0), LocalDateTime.of(2026, 11, 12, 10, 0),
            "CANCELLED", null, null);
        f.ptSession(an, member, ms, f.cn01,
            LocalDateTime.of(2026, 11, 13, 9, 0), LocalDateTime.of(2026, 11, 13, 10, 0),
            "BOOKED", null, null);

        mvc.perform(get("/api/v1/reports/trainers").with(f.managerCn01())
                .param("from", "2026-11-01")
                .param("to", "2026-11-30"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.rows[0].trainerId").value(an))
            .andExpect(jsonPath("$.rows[0].staffCode").value("PT01"))
            .andExpect(jsonPath("$.rows[0].fullName").value("Trần Văn An"))
            .andExpect(jsonPath("$.rows[0].ptDone").value(5))
            .andExpect(jsonPath("$.rows[0].ptNoShow").value(1))
            .andExpect(jsonPath("$.rows[0].ptUnconfirmed").value(1))
            .andExpect(jsonPath("$.rows[0].commission").value(150_000));
    }

    @Test
    @DisplayName("TC-F16.2.1-02a: đổi tỷ lệ hoa hồng của huấn luyện viên sau xác nhận không đổi hoa hồng báo cáo")
    void commissionUsesSnapshottedAmount() throws Exception {
        Long an = f.trainerStaff(f.cn01, "PT01", "Trần Văn An", "ACTIVE");
        Long member = f.member(f.cn01, "Hội viên 2");
        Long ptPkg = f.pkg("PT10", "PT 10 buổi", "PT", 10, 3_000_000, f.cn01, "ACTIVE");
        Long ms = f.membership(member, ptPkg, "PT", f.cn01, f.cn01, null,
            LocalDate.of(2026, 11, 1), LocalDate.of(2026, 12, 31), "ACTIVE");

        f.ptSession(an, member, ms, f.cn01,
            LocalDateTime.of(2026, 11, 5, 9, 0), LocalDateTime.of(2026, 11, 5, 10, 0),
            "DONE", 30_000, LocalDateTime.of(2026, 11, 5, 10, 10));

        // Đổi commission_rate từ 10% lên 15%
        jdbc.update("UPDATE staff SET commission_rate = 0.1500 WHERE id = ?", an);

        mvc.perform(get("/api/v1/reports/trainers").with(f.managerCn01())
                .param("from", "2026-11-01")
                .param("to", "2026-11-30"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.rows[0].commission").value(30_000));
    }

    @Test
    @DisplayName("TC-F16.2.1-03a: đếm buổi lớp đã kết thúc và lượt ATTENDED, bỏ buổi CANCELLED và lượt NO_SHOW")
    void countsClassSessionsAndAttendances() throws Exception {
        Long an = f.trainerStaff(f.cn01, "PT01", "Trần Văn An", "ACTIVE");
        Long room = f.room(f.cn01, "Studio A", 20);
        Long yoga = f.classType("Yoga");
        Long schedule = f.classSchedule(f.cn01, yoga, an, room, 20);

        for (int i = 1; i <= 3; i++) {
            Long sessionId = f.classSession(schedule, yoga, f.cn01, an, room, LocalDate.of(2026, 11, i),
                LocalDateTime.of(2026, 11, i, 8, 0), LocalDateTime.of(2026, 11, i, 9, 0), 20, "SCHEDULED");
            Long m1 = f.member(f.cn01, "HV A" + i);
            Long m2 = f.member(f.cn01, "HV B" + i);
            Long m3 = f.member(f.cn01, "HV C" + i);
            f.classBooking(sessionId, m1, "ATTENDED");
            f.classBooking(sessionId, m2, "ATTENDED");
            f.classBooking(sessionId, m3, "NO_SHOW");
        }
        // 1 buổi bị hủy -> không tính
        f.classSession(schedule, yoga, f.cn01, an, room, LocalDate.of(2026, 11, 4),
            LocalDateTime.of(2026, 11, 4, 8, 0), LocalDateTime.of(2026, 11, 4, 9, 0), 20, "CANCELLED");

        mvc.perform(get("/api/v1/reports/trainers").with(f.managerCn01())
                .param("from", "2026-11-01")
                .param("to", "2026-11-30"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.rows[?(@.staffCode == 'PT01')].classSessions", hasItem(3)))
            .andExpect(jsonPath("$.rows[?(@.staffCode == 'PT01')].classAttendances", hasItem(6)));
    }

    @Test
    @DisplayName("TC-F16.2.1-04a: huấn luyện viên ACTIVE không có hoạt động trong kỳ vẫn hiện với mọi cột bằng 0")
    void activeTrainerWithoutActivityAppearsWithZeros() throws Exception {
        f.trainerStaff(f.cn01, "PT02", "Nguyễn Văn Bình", "ACTIVE");

        mvc.perform(get("/api/v1/reports/trainers").with(f.managerCn01())
                .param("from", "2026-11-01")
                .param("to", "2026-11-30"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.rows[?(@.staffCode == 'PT02')].ptDone", hasItem(0)))
            .andExpect(jsonPath("$.rows[?(@.staffCode == 'PT02')].commission", hasItem(0)))
            .andExpect(jsonPath("$.rows[?(@.staffCode == 'PT02')].classSessions", hasItem(0)));
    }

    @Test
    @DisplayName("TC-F16.2.1-05a: buổi dạy ở chi nhánh khác không cộng vào báo cáo chi nhánh 1")
    void excludesSessionsFromOtherBranches() throws Exception {
        Long an = f.trainerStaff(f.cn01, "PT01", "Trần Văn An", "ACTIVE");
        Long member = f.member(f.cn02, "Hội viên CN2");
        Long ptPkg = f.pkg("PT10", "PT 10 buổi", "PT", 10, 3_000_000, null, "ACTIVE");
        Long ms = f.membership(member, ptPkg, "PT", null, f.cn02, null,
            LocalDate.of(2026, 11, 1), LocalDate.of(2026, 12, 31), "ACTIVE");

        f.ptSession(an, member, ms, f.cn02,
            LocalDateTime.of(2026, 11, 10, 9, 0), LocalDateTime.of(2026, 11, 10, 10, 0),
            "DONE", 30_000, LocalDateTime.of(2026, 11, 10, 10, 5));

        mvc.perform(get("/api/v1/reports/trainers").with(f.managerCn01())
                .param("from", "2026-11-01")
                .param("to", "2026-11-30"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.rows[?(@.staffCode == 'PT01')].ptDone", hasItem(0)))
            .andExpect(jsonPath("$.rows[?(@.staffCode == 'PT01')].commission", hasItem(0)));
    }

    @Test
    @DisplayName("TC-F16.2.1-06a: buổi PT bắt đầu 06:00 ngày 01/12 giờ Việt Nam (23:00 30/11 UTC) không tính vào tháng 11")
    void respectsVietnamMidnightForPtStartAt() throws Exception {
        Long an = f.trainerStaff(f.cn01, "PT01", "Trần Văn An", "ACTIVE");
        Long member = f.member(f.cn01, "Hội viên 3");
        Long ptPkg = f.pkg("PT10", "PT 10 buổi", "PT", 10, 3_000_000, f.cn01, "ACTIVE");
        Long ms = f.membership(member, ptPkg, "PT", f.cn01, f.cn01, null,
            LocalDate.of(2026, 11, 1), LocalDate.of(2026, 12, 31), "ACTIVE");

        f.ptSession(an, member, ms, f.cn01,
            LocalDateTime.of(2026, 12, 1, 6, 0), LocalDateTime.of(2026, 12, 1, 7, 0),
            "DONE", 30_000, LocalDateTime.of(2026, 12, 1, 7, 5));

        mvc.perform(get("/api/v1/reports/trainers").with(f.managerCn01())
                .param("from", "2026-11-01")
                .param("to", "2026-11-30"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.rows[?(@.staffCode == 'PT01')].ptDone", hasItem(0)));
    }

    @Test
    @DisplayName("TC-F16.2.1-07a: buổi PT tập 30/11 xác nhận muộn ngày 01/12 vẫn thuộc kỳ tháng 11, không thuộc tháng 12")
    void lateConfirmationStillBelongsToSessionDate() throws Exception {
        Long an = f.trainerStaff(f.cn01, "PT01", "Trần Văn An", "ACTIVE");
        Long member = f.member(f.cn01, "Hội viên 4");
        Long ptPkg = f.pkg("PT10", "PT 10 buổi", "PT", 10, 3_000_000, f.cn01, "ACTIVE");
        Long ms = f.membership(member, ptPkg, "PT", f.cn01, f.cn01, null,
            LocalDate.of(2026, 11, 1), LocalDate.of(2026, 12, 31), "ACTIVE");

        f.ptSession(an, member, ms, f.cn01,
            LocalDateTime.of(2026, 11, 30, 18, 0), LocalDateTime.of(2026, 11, 30, 19, 0),
            "DONE", 30_000, LocalDateTime.of(2026, 12, 1, 9, 0));

        mvc.perform(get("/api/v1/reports/trainers").with(f.managerCn01())
                .param("from", "2026-11-01")
                .param("to", "2026-11-30"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.rows[?(@.staffCode == 'PT01')].ptDone", hasItem(1)))
            .andExpect(jsonPath("$.rows[?(@.staffCode == 'PT01')].commission", hasItem(30_000)));

        mvc.perform(get("/api/v1/reports/trainers").with(f.managerCn01())
                .param("from", "2026-12-01")
                .param("to", "2026-12-02"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.rows[?(@.staffCode == 'PT01')].ptDone", hasItem(0)))
            .andExpect(jsonPath("$.rows[?(@.staffCode == 'PT01')].commission", hasItem(0)));
    }

    @Test
    @DisplayName("TC-F16.2.1-01c: khi bằng số buổi PT đã dạy thì xếp họ tên theo tiếng Việt, Đỗ An đứng trước Vũ Hà")
    void sortsTrainersWithSamePtCountByVietnameseName() throws Exception {
        f.trainerStaff(f.cn01, "PT01", "Vũ Hà", "ACTIVE");
        f.trainerStaff(f.cn01, "PT02", "Đỗ An", "ACTIVE");
        f.trainerStaff(f.cn01, "PT03", "Bùi Bình", "ACTIVE");

        mvc.perform(get("/api/v1/reports/trainers").with(f.managerCn01())
                .param("from", "2026-11-01")
                .param("to", "2026-11-30"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.rows[0].fullName").value("Bùi Bình"))
            .andExpect(jsonPath("$.rows[1].fullName").value("Đỗ An"))
            // ReportFixtures.reset() tạo sẵn 1 HLV "Nhân viên test" ở CN01.
            .andExpect(jsonPath("$.rows[2].fullName").value("Nhân viên test"))
            .andExpect(jsonPath("$.rows[3].fullName").value("Vũ Hà"));
    }
}
