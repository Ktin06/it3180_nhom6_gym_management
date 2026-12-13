package vn.edu.hust.nhom6.gym.feature.checkin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;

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
import org.springframework.test.web.servlet.ResultActions;

import tools.jackson.databind.json.JsonMapper;

import vn.edu.hust.nhom6.gym.TestcontainersConfiguration;
import vn.edu.hust.nhom6.gym.common.time.MutableClock;
import vn.edu.hust.nhom6.gym.common.time.MutableClockConfiguration;
import vn.edu.hust.nhom6.gym.feature.auth.service.JwtTokenService;
import vn.edu.hust.nhom6.gym.feature.checkin.CheckinEventProbe.Recorder;
import vn.edu.hust.nhom6.gym.feature.checkin.event.CheckinRecordedEvent;
import vn.edu.hust.nhom6.gym.feature.groupclass.BookingFixtures;
import vn.edu.hust.nhom6.gym.feature.groupclass.BookingFixtures.Account;

/**
 * Kiểm thử tích hợp phát sự kiện {@link CheckinRecordedEvent} sau khi check-in tại quầy thành công (S3-14).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class, CheckinEventProbe.class})
class CheckinRecordedEventIntegrationTest {
    static final LocalDateTime NOW = LocalDateTime.of(2026, 11, 20, 9, 0);
    static final LocalDate TODAY = NOW.toLocalDate();

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired JwtTokenService tokens;
    @Autowired MutableClock clock;
    @Autowired Recorder probe;

    final JsonMapper json = JsonMapper.builder().build();
    CheckinFixtures c;
    Account hv;

    @BeforeEach
    void setUp() {
        clock.setVn(NOW);
        c = new CheckinFixtures(jdbc, tokens);
        c.reset();
        hv = c.member();
        probe.reset();
    }

    ResultActions checkin(Long memberId) throws Exception {
        return mvc.perform(post("/api/v1/checkins").with(c.reception()).contentType(MediaType.APPLICATION_JSON)
            .content("{\"memberId\": " + memberId + "}"));
    }

    @Test
    @DisplayName("Check-in thành công phát đúng 1 CheckinRecordedEvent cho listener AFTER_COMMIT với đầy đủ trường")
    void successfulCheckinPublishesEventAfterCommit() throws Exception {
        c.time(hv.memberId());

        String body = checkin(hv.memberId())
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.checkinId").isNumber())
            .andReturn().getResponse().getContentAsString();
        long checkinId = json.readTree(body).get("checkinId").asLong();

        OffsetDateTime persistedAt = jdbc.queryForObject(
            "SELECT checked_in_at FROM checkins WHERE id = ?", OffsetDateTime.class, checkinId);

        assertThat(probe.events()).hasSize(1);
        CheckinRecordedEvent event = probe.events().getFirst();
        assertThat(event.checkinId()).isEqualTo(checkinId);
        assertThat(event.memberId()).isEqualTo(hv.memberId());
        assertThat(event.branchId()).isEqualTo(c.cn01);
        assertThat(event.checkinDate()).isEqualTo(TODAY);
        assertThat(event.checkedInAt()).isEqualTo(BookingFixtures.utc(NOW));
        assertThat(event.checkedInAt()).isEqualTo(persistedAt);
    }

    @Test
    @DisplayName("Check-in bị từ chối (422 hết gói/chỉ có gói PT không có buổi, 404 không tìm thấy) không phát event nào")
    void rejectedCheckinDoesNotPublishEvent() throws Exception {
        checkin(hv.memberId()).andExpect(status().isUnprocessableContent());
        checkin(999_999L).andExpect(status().isNotFound());

        c.pt(hv.memberId());
        checkin(hv.memberId()).andExpect(status().isUnprocessableContent());

        assertThat(probe.events()).isEmpty();
    }

    @Test
    @DisplayName("Hội viên chỉ có gói PT có buổi PT BOOKED hôm nay (BR-F4.8) check-in thành công vẫn phát đúng 1 event")
    void ptOnlyMemberWithBookedSessionTodayPublishesOneEvent() throws Exception {
        Long pt = c.pt(hv.memberId());
        c.ptSession(hv.memberId(), pt, c.cn01, TODAY.atTime(10, 0), "BOOKED");

        String body = checkin(hv.memberId())
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.appliedMembership.id").value(pt))
            .andExpect(jsonPath("$.appliedMembership.sessionDeducted").value(false))
            .andReturn().getResponse().getContentAsString();
        long checkinId = json.readTree(body).get("checkinId").asLong();

        assertThat(probe.events()).hasSize(1);
        CheckinRecordedEvent event = probe.events().getFirst();
        assertThat(event).isEqualTo(new CheckinRecordedEvent(
            checkinId, hv.memberId(), c.cn01, TODAY, BookingFixtures.utc(NOW)));
    }

    @Test
    @DisplayName("Check-out không phát CheckinRecordedEvent")
    void checkoutDoesNotPublishEvent() throws Exception {
        c.time(hv.memberId());
        String body = checkin(hv.memberId())
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        long checkinId = json.readTree(body).get("checkinId").asLong();
        assertThat(probe.events()).hasSize(1);

        probe.reset();
        clock.setVn(NOW.plusMinutes(45));
        mvc.perform(post("/api/v1/checkins/" + checkinId + "/checkout").with(c.reception()))
            .andExpect(status().isOk());

        assertThat(probe.events()).isEmpty();
    }
}
