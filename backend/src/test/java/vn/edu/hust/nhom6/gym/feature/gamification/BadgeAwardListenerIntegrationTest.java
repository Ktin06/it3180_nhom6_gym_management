package vn.edu.hust.nhom6.gym.feature.gamification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;

import vn.edu.hust.nhom6.gym.TestcontainersConfiguration;
import vn.edu.hust.nhom6.gym.common.time.MutableClock;
import vn.edu.hust.nhom6.gym.common.time.MutableClockConfiguration;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.auth.service.JwtTokenService;
import vn.edu.hust.nhom6.gym.feature.gamification.GamificationFixtures.MemberAccount;
import vn.edu.hust.nhom6.gym.feature.gamification.service.BadgeAwardService;

/**
 * Kiểm thử tích hợp {@code BadgeAwardListener} qua luồng check-in thật {@code POST /api/v1/checkins}
 * (T012, AC-F19.1.1-08, AC-F19.1.1-09, cần sự kiện N5 {@code CheckinRecordedEvent}).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
class BadgeAwardListenerIntegrationTest {
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 10, 9, 0);

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired JwtTokenService tokens;
    @Autowired MutableClock clock;
    @MockitoSpyBean BadgeAwardService badgeAwardService;

    GamificationFixtures f;

    @BeforeEach
    void setUp() {
        clock.setVn(NOW);
        f = new GamificationFixtures(jdbc, tokens);
        f.reset();
        reset(badgeAwardService);
    }

    @AfterEach
    void tearDown() {
        reset(badgeAwardService);
        f.restoreDefaultBadges();
    }

    @Test
    @DisplayName("TC-F19.1.1-01b: Check-in thành công qua CheckinService tự động cấp BADGE_CHECKIN_FIRST sau commit")
    void successfulCheckinAutomaticallyAwardsFirstBadge() throws Exception {
        MemberAccount hv = f.member(f.cn01, "Nguyễn Thành Đạt", true);
        f.timeMembership(hv.memberId());

        mvc.perform(post("/api/v1/checkins")
                .with(f.bearer(f.receptionistCn01, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"memberId\":" + hv.memberId() + "}"))
            .andExpect(status().isCreated());

        assertThat(f.count("SELECT count(*) FROM checkins WHERE member_id = ?", hv.memberId())).isEqualTo(1L);
        assertThat(f.earnedBadgeCodes(hv.memberId())).containsExactly("BADGE_CHECKIN_FIRST");
        assertThat(f.earnedAt(hv.memberId(), "BADGE_CHECKIN_FIRST"))
            .isEqualTo(GamificationFixtures.vnUtc(NOW));
    }

    @Test
    @DisplayName("TC-F19.1.1-08a: Lỗi xét huy hiệu trong listener không làm hỏng API check-in và dòng checkins vẫn còn")
    void listenerExceptionDoesNotBreakCheckin() throws Exception {
        MemberAccount hv = f.member(f.cn01, "Phạm Thu Giang", true);
        f.timeMembership(hv.memberId());
        doThrow(new RuntimeException("Giả lập lỗi F19"))
            .when(badgeAwardService).awardAfterCheckin(eq(hv.memberId()), any());

        mvc.perform(post("/api/v1/checkins")
                .with(f.bearer(f.receptionistCn01, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"memberId\":" + hv.memberId() + "}"))
            .andExpect(status().isCreated());

        assertThat(f.count("SELECT count(*) FROM checkins WHERE member_id = ?", hv.memberId())).isEqualTo(1L);
        assertThat(f.count("SELECT count(*) FROM member_badges WHERE member_id = ?", hv.memberId())).isZero();
    }

    @Test
    @DisplayName("TC-F19.1.1-09a: Check-in bị từ chối (422 không có gói) không tạo dòng checkins và không cấp huy hiệu")
    void rejectedCheckinDoesNotAwardAnyBadge() throws Exception {
        MemberAccount hv = f.member(f.cn01, "Bùi Minh Hải", true);

        mvc.perform(post("/api/v1/checkins")
                .with(f.bearer(f.receptionistCn01, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"memberId\":" + hv.memberId() + "}"))
            .andExpect(status().isUnprocessableContent());

        assertThat(f.count("SELECT count(*) FROM checkins WHERE member_id = ?", hv.memberId())).isZero();
        assertThat(f.count("SELECT count(*) FROM member_badges WHERE member_id = ?", hv.memberId())).isZero();
    }
}
