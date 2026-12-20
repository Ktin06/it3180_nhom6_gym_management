package vn.edu.hust.nhom6.gym.feature.report;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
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

/** Kiểm thử tích hợp API báo cáo theo lớp (T024, US-F16.3.1). */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
class ClassReportIntegrationTest {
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
    @DisplayName("TC-F16.3.1-01a: gộp theo loại lớp và tính đúng tỷ lệ lấp đầy 75.0%, tỷ lệ có mặt 90.0%")
    void aggregatesByClassTypeAndComputesRates() throws Exception {
        Long trainer = f.trainerStaff(f.cn01, "PT01", "Trần Văn An", "ACTIVE");
        Long room = f.room(f.cn01, "Studio A", 20);
        Long yoga = f.classType("Yoga");
        Long schedule = f.classSchedule(f.cn01, yoga, trainer, room, 20);

        // 4 buổi, mỗi buổi 20 chỗ = 80 chỗ. Tổng 60 đặt: 45 ATTENDED, 5 NO_SHOW, 10 BOOKED
        int[] attendedPerSession = {12, 11, 11, 11};
        int[] noShowPerSession = {2, 1, 1, 1};
        int[] bookedPerSession = {1, 3, 3, 3};

        for (int s = 0; s < 4; s++) {
            LocalDate day = LocalDate.of(2026, 11, s + 1);
            Long sessionId = f.classSession(schedule, yoga, f.cn01, trainer, room, day,
                day.atTime(8, 0), day.atTime(9, 0), 20, "SCHEDULED");
            for (int i = 0; i < attendedPerSession[s]; i++) {
                f.classBooking(sessionId, f.member(f.cn01, "A" + s + "_" + i), "ATTENDED");
            }
            for (int i = 0; i < noShowPerSession[s]; i++) {
                f.classBooking(sessionId, f.member(f.cn01, "N" + s + "_" + i), "NO_SHOW");
            }
            for (int i = 0; i < bookedPerSession[s]; i++) {
                f.classBooking(sessionId, f.member(f.cn01, "B" + s + "_" + i), "BOOKED");
            }
        }

        mvc.perform(get("/api/v1/reports/classes").with(f.managerCn01())
                .param("from", "2026-11-01")
                .param("to", "2026-11-30"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.rows", hasSize(1)))
            .andExpect(jsonPath("$.rows[0].classTypeName").value("Yoga"))
            .andExpect(jsonPath("$.rows[0].sessions").value(4))
            .andExpect(jsonPath("$.rows[0].cancelledSessions").value(0))
            .andExpect(jsonPath("$.rows[0].capacity").value(80))
            .andExpect(jsonPath("$.rows[0].bookings").value(60))
            .andExpect(jsonPath("$.rows[0].attended").value(45))
            .andExpect(jsonPath("$.rows[0].noShow").value(5))
            .andExpect(jsonPath("$.rows[0].fillRate").value(75.0))
            .andExpect(jsonPath("$.rows[0].attendanceRate").value(90.0));
    }

    @Test
    @DisplayName("TC-F16.3.1-02a: buổi bị hủy đếm riêng, chỗ đã hủy không tính; loại lớp chỉ có buổi hủy đứng cuối với tỷ lệ null")
    void cancelledSessionsAndCancelledBookingsHandled() throws Exception {
        Long trainer = f.trainerStaff(f.cn01, "PT01", "Trần Văn An", "ACTIVE");
        Long room = f.room(f.cn01, "Studio A", 20);
        Long yoga = f.classType("Yoga");
        Long pilates = f.classType("Pilates");
        Long yogaSch = f.classSchedule(f.cn01, yoga, trainer, room, 10);
        Long pilatesSch = f.classSchedule(f.cn01, pilates, trainer, room, 10);

        Long yogaSession = f.classSession(yogaSch, yoga, f.cn01, trainer, room, LocalDate.of(2026, 11, 5),
            LocalDateTime.of(2026, 11, 5, 8, 0), LocalDateTime.of(2026, 11, 5, 9, 0), 10, "SCHEDULED");
        f.classBooking(yogaSession, f.member(f.cn01, "HV1"), "ATTENDED");
        f.classBooking(yogaSession, f.member(f.cn01, "HV2"), "CANCELLED");

        Long cancelledYoga = f.classSession(yogaSch, yoga, f.cn01, trainer, room, LocalDate.of(2026, 11, 6),
            LocalDateTime.of(2026, 11, 6, 8, 0), LocalDateTime.of(2026, 11, 6, 9, 0), 10, "CANCELLED");
        f.classBooking(cancelledYoga, f.member(f.cn01, "HV3"), "CANCELLED");

        f.classSession(pilatesSch, pilates, f.cn01, trainer, room, LocalDate.of(2026, 11, 7),
            LocalDateTime.of(2026, 11, 7, 8, 0), LocalDateTime.of(2026, 11, 7, 9, 0), 10, "CANCELLED");

        mvc.perform(get("/api/v1/reports/classes").with(f.managerCn01())
                .param("from", "2026-11-01")
                .param("to", "2026-11-30"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.rows", hasSize(2)))
            .andExpect(jsonPath("$.rows[0].classTypeName").value("Yoga"))
            .andExpect(jsonPath("$.rows[0].sessions").value(1))
            .andExpect(jsonPath("$.rows[0].cancelledSessions").value(1))
            .andExpect(jsonPath("$.rows[0].capacity").value(10))
            .andExpect(jsonPath("$.rows[0].bookings").value(1))
            .andExpect(jsonPath("$.rows[0].fillRate").value(10.0))
            .andExpect(jsonPath("$.rows[1].classTypeName").value("Pilates"))
            .andExpect(jsonPath("$.rows[1].sessions").value(0))
            .andExpect(jsonPath("$.rows[1].cancelledSessions").value(1))
            .andExpect(jsonPath("$.rows[1].capacity").value(0))
            .andExpect(jsonPath("$.rows[1].fillRate").value(nullValue()))
            .andExpect(jsonPath("$.rows[1].attendanceRate").value(nullValue()));
    }

    @Test
    @DisplayName("TC-F16.3.1-03a: buổi chưa kết thúc (end_at >= now) không được tính")
    void excludesOngoingOrFutureSessions() throws Exception {
        clock.setVn(LocalDateTime.of(2026, 11, 30, 17, 0));
        Long trainer = f.trainerStaff(f.cn01, "PT01", "Trần Văn An", "ACTIVE");
        Long room = f.room(f.cn01, "Studio A", 20);
        Long zumba = f.classType("Zumba");
        Long sch = f.classSchedule(f.cn01, zumba, trainer, room, 20);

        f.classSession(sch, zumba, f.cn01, trainer, room, LocalDate.of(2026, 11, 30),
            LocalDateTime.of(2026, 11, 30, 18, 0), LocalDateTime.of(2026, 11, 30, 19, 0), 20, "SCHEDULED");

        mvc.perform(get("/api/v1/reports/classes").with(f.managerCn01())
                .param("from", "2026-11-01")
                .param("to", "2026-11-30"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.rows", hasSize(0)));
    }

    @Test
    @DisplayName("TC-F16.3.1-04a: không chia cho 0 khi không có lượt đặt (fillRate 0.0, attendanceRate null)")
    void zeroBookingsDoesNotDivideByZero() throws Exception {
        Long trainer = f.trainerStaff(f.cn01, "PT01", "Trần Văn An", "ACTIVE");
        Long room = f.room(f.cn01, "Studio A", 20);
        Long boxing = f.classType("Boxing");
        Long sch = f.classSchedule(f.cn01, boxing, trainer, room, 15);

        f.classSession(sch, boxing, f.cn01, trainer, room, LocalDate.of(2026, 11, 10),
            LocalDateTime.of(2026, 11, 10, 8, 0), LocalDateTime.of(2026, 11, 10, 9, 0), 15, "SCHEDULED");
        f.classSession(sch, boxing, f.cn01, trainer, room, LocalDate.of(2026, 11, 11),
            LocalDateTime.of(2026, 11, 11, 8, 0), LocalDateTime.of(2026, 11, 11, 9, 0), 15, "SCHEDULED");

        mvc.perform(get("/api/v1/reports/classes").with(f.managerCn01())
                .param("from", "2026-11-01")
                .param("to", "2026-11-30"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.rows", hasSize(1)))
            .andExpect(jsonPath("$.rows[0].fillRate").value(0.0))
            .andExpect(jsonPath("$.rows[0].attendanceRate").value(nullValue()));
    }

    @Test
    @DisplayName("TC-F16.3.1-05a: buổi đổi giờ sang 01/12 (RESCHEDULED) không tính trong kỳ tháng 11")
    void rescheduledSessionUsesActualStartAt() throws Exception {
        Long trainer = f.trainerStaff(f.cn01, "PT01", "Trần Văn An", "ACTIVE");
        Long room = f.room(f.cn01, "Studio A", 20);
        Long yoga = f.classType("Yoga");
        Long sch = f.classSchedule(f.cn01, yoga, trainer, room, 15);

        // occurrence_date vẫn 30/11 nhưng start_at đã đổi sang 01/12
        f.classSession(sch, yoga, f.cn01, trainer, room, LocalDate.of(2026, 11, 30),
            LocalDateTime.of(2026, 12, 1, 8, 0), LocalDateTime.of(2026, 12, 1, 9, 0), 15, "RESCHEDULED");

        mvc.perform(get("/api/v1/reports/classes").with(f.managerCn01())
                .param("from", "2026-11-01")
                .param("to", "2026-11-30"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.rows", hasSize(0)));

        mvc.perform(get("/api/v1/reports/classes").with(f.managerCn01())
                .param("from", "2026-12-01")
                .param("to", "2026-12-02"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.rows", hasSize(1)))
            .andExpect(jsonPath("$.rows[0].sessions").value(1));
    }

    @Test
    @DisplayName("TC-F16.3.1-01c: khi bằng tỷ lệ lấp đầy thì xếp tên loại lớp theo tiếng Việt")
    void sortsClassesWithEqualFillRateByVietnameseName() throws Exception {
        Long trainer = f.trainerStaff(f.cn01, "PT01", "Trần Văn An", "ACTIVE");
        Long room = f.room(f.cn01, "Studio A", 20);
        Long yoga = f.classType("Yoga");
        Long dapXe = f.classType("Đạp xe");
        Long yogaSch = f.classSchedule(f.cn01, yoga, trainer, room, 10);
        Long dapXeSch = f.classSchedule(f.cn01, dapXe, trainer, room, 10);

        f.classSession(yogaSch, yoga, f.cn01, trainer, room, LocalDate.of(2026, 11, 5),
            LocalDateTime.of(2026, 11, 5, 8, 0), LocalDateTime.of(2026, 11, 5, 9, 0), 10, "SCHEDULED");
        f.classSession(dapXeSch, dapXe, f.cn01, trainer, room, LocalDate.of(2026, 11, 6),
            LocalDateTime.of(2026, 11, 6, 8, 0), LocalDateTime.of(2026, 11, 6, 9, 0), 10, "SCHEDULED");

        mvc.perform(get("/api/v1/reports/classes").with(f.managerCn01())
                .param("from", "2026-11-01")
                .param("to", "2026-11-30"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.rows", hasSize(2)))
            .andExpect(jsonPath("$.rows[0].classTypeName").value("Đạp xe"))
            .andExpect(jsonPath("$.rows[1].classTypeName").value("Yoga"));
    }
}
