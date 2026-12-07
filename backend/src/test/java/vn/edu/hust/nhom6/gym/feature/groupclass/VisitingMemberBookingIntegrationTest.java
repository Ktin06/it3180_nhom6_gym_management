package vn.edu.hust.nhom6.gym.feature.groupclass;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import tools.jackson.databind.json.JsonMapper;
import vn.edu.hust.nhom6.gym.TestcontainersConfiguration;
import vn.edu.hust.nhom6.gym.common.time.MutableClock;
import vn.edu.hust.nhom6.gym.common.time.MutableClockConfiguration;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.auth.service.JwtTokenService;
import vn.edu.hust.nhom6.gym.feature.groupclass.BookingFixtures.Account;

/**
 * Kiểm thử tích hợp đặt, xem và hủy chỗ lớp nhóm cho hội viên chi nhánh khác có gói toàn chuỗi
 * (F18 T048, US-F18.7.2, BR-F18-07, BR-F18-11).
 */
@SpringBootTest(properties = "app.classes.generation.enabled=false")
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
class VisitingMemberBookingIntegrationTest {
    static final LocalDateTime NOW = LocalDateTime.of(2026, 11, 20, 9, 0);

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired JwtTokenService tokens;
    @Autowired MutableClock clock;
    @Autowired JsonMapper json;

    BookingFixtures b;

    @BeforeEach
    void setUp() {
        clock.setVn(NOW);
        b = new BookingFixtures(jdbc, tokens);
        b.reset();
    }

    @Test
    @DisplayName("TC-F18.7.2-06a: Hội viên CN01 có gói TIME toàn chuỗi tự đặt buổi CN02 (201), lễ tân CN02 đặt hộ (201), xem và hủy hộ (200); gói TIME riêng CN01 bị từ chối")
    void visitingMemberBookViewAndCancelAtOtherBranch() throws Exception {
        Account chainMember = b.account(b.cn01);
        b.membership(chainMember.memberId(), "TIME", null, "ACTIVE",
            LocalDate.of(2026, 10, 1), LocalDate.of(2026, 12, 31));

        Long cn02Session1 = b.session(b.cn02, NOW.plusDays(1).withHour(8), 10);
        Long cn02Session2 = b.session(b.cn02, NOW.plusDays(1).withHour(10), 10);

        // 1. Hội viên CN01 có gói TIME toàn chuỗi tự đặt buổi CN02 → 201
        mvc.perform(post("/api/v1/class-sessions/{id}/bookings", cn02Session1)
                .with(b.member(chainMember))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"memberId\": " + chainMember.memberId() + "}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("BOOKED"))
            .andExpect(jsonPath("$.createdBy").value(chainMember.userId()));

        // 2. Lễ tân CN02 đặt hộ buổi CN02 → 201, xem → 200, hủy hộ → 200
        var ltCn02 = b.bearer(b.receptionistCn02, UserRole.RECEPTIONIST);
        String booked = mvc.perform(post("/api/v1/class-sessions/{id}/bookings", cn02Session2)
                .with(ltCn02)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"memberId\": " + chainMember.memberId() + "}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("BOOKED"))
            .andExpect(jsonPath("$.createdBy").value(b.receptionistCn02))
            .andReturn().getResponse().getContentAsString();
        long bookingId = json.readTree(booked).get("id").asLong();

        mvc.perform(get("/api/v1/class-bookings/{id}", bookingId).with(ltCn02))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(bookingId))
            .andExpect(jsonPath("$.memberId").value(chainMember.memberId()));

        mvc.perform(put("/api/v1/class-bookings/{id}/cancel", bookingId).with(ltCn02))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("CANCELLED"))
            .andExpect(jsonPath("$.cancelReason").value("BY_STAFF"));
        assertThat(b.status(bookingId)).isEqualTo("CANCELLED");

        // 3. Hội viên CN01 chỉ có gói TIME riêng CN01 → tự đặt buổi CN02 bị 422, lễ tân CN02 đặt hộ bị 403
        Account localOnly = b.timeMember();
        mvc.perform(post("/api/v1/class-sessions/{id}/bookings", cn02Session2)
                .with(b.member(localOnly))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"memberId\": " + localOnly.memberId() + "}"))
            .andExpect(status().isUnprocessableEntity());

        mvc.perform(post("/api/v1/class-sessions/{id}/bookings", cn02Session2)
                .with(ltCn02)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"memberId\": " + localOnly.memberId() + "}"))
            .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("TC-F18.7.2-06b: Lễ tân CN02 không đặt hộ buổi của CN01 (403); hội viên CN01 chỉ có gói SESSION toàn chuỗi bị từ chối 422 vì thiếu gói TIME")
    void receptionistCannotBookOtherBranchSessionAndSessionOnlyMemberRejected() throws Exception {
        Account chainTimeMember = b.account(b.cn01);
        b.membership(chainTimeMember.memberId(), "TIME", null, "ACTIVE",
            LocalDate.of(2026, 10, 1), LocalDate.of(2026, 12, 31));
        Long cn01Session = b.session(b.cn01, NOW.plusDays(1).withHour(14), 10);

        var ltCn02 = b.bearer(b.receptionistCn02, UserRole.RECEPTIONIST);
        mvc.perform(post("/api/v1/class-sessions/{id}/bookings", cn01Session)
                .with(ltCn02)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"memberId\": " + chainTimeMember.memberId() + "}"))
            .andExpect(status().isForbidden());

        Account chainSessionOnly = b.account(b.cn01);
        b.membership(chainSessionOnly.memberId(), "SESSION", null, "ACTIVE",
            LocalDate.of(2026, 10, 1), LocalDate.of(2026, 12, 31));
        Long cn02Session = b.session(b.cn02, NOW.plusDays(1).withHour(16), 10);

        mvc.perform(post("/api/v1/class-sessions/{id}/bookings", cn02Session)
                .with(ltCn02)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"memberId\": " + chainSessionOnly.memberId() + "}"))
            .andExpect(status().isUnprocessableEntity());
    }
}
