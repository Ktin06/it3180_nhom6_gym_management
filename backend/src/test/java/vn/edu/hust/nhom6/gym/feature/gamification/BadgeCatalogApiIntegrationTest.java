package vn.edu.hust.nhom6.gym.feature.gamification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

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
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;

import vn.edu.hust.nhom6.gym.TestcontainersConfiguration;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.auth.service.JwtTokenService;
import vn.edu.hust.nhom6.gym.feature.gamification.GamificationFixtures.MemberAccount;

/**
 * Kiểm thử tích hợp 5 API quản lý danh mục huy hiệu {@code /api/v1/badges}
 * (T025, US-F19.4.1, AC-F19.4.1-01 đến -08).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class BadgeCatalogApiIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired JwtTokenService tokens;

    GamificationFixtures f;

    @BeforeEach
    void setUp() {
        f = new GamificationFixtures(jdbc, tokens);
        f.reset();
    }

    @AfterEach
    void tearDown() {
        f.restoreDefaultBadges();
    }

    @Test
    @DisplayName("TC-F19.4.1-01a: Chủ chuỗi thêm huy hiệu hợp lệ trả 201 ACTIVE và hiển thị trong GET /api/v1/badges")
    void superAdminCreatesBadgeAndListsCatalog() throws Exception {
        mvc.perform(post("/api/v1/badges")
                .with(f.bearer(f.superAdmin, UserRole.SUPER_ADMIN))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "code": "BADGE_STREAK_14",
                      "name": "Chuỗi 14 ngày tập",
                      "description": "Giữ chuỗi 14 ngày tập",
                      "icon": "fire",
                      "ruleType": "STREAK",
                      "threshold": 14
                    }"""))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.code").value("BADGE_STREAK_14"))
            .andExpect(jsonPath("$.name").value("Chuỗi 14 ngày tập"))
            .andExpect(jsonPath("$.ruleType").value("STREAK"))
            .andExpect(jsonPath("$.threshold").value(14))
            .andExpect(jsonPath("$.status").value("ACTIVE"))
            .andExpect(jsonPath("$.earnedCount").value(0));

        mvc.perform(get("/api/v1/badges?status=ACTIVE")
                .with(f.bearer(f.superAdmin, UserRole.SUPER_ADMIN)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(8))
            .andExpect(jsonPath("$[?(@.code == 'BADGE_STREAK_14')]").isNotEmpty());
    }

    @Test
    @DisplayName("TC-F19.4.1-02a: Kiểm biên mốc huy hiệu: 1 và 365 trả 201; 0 và 366 trả 422")
    void enforcesThresholdBounds() throws Exception {
        mvc.perform(post("/api/v1/badges")
                .with(f.bearer(f.superAdmin, UserRole.SUPER_ADMIN))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"code":"BADGE_STREAK_01","name":"Mốc 1","ruleType":"STREAK","threshold":1}"""))
            .andExpect(status().isCreated());

        mvc.perform(post("/api/v1/badges")
                .with(f.bearer(f.superAdmin, UserRole.SUPER_ADMIN))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"code":"BADGE_DAYS_365","name":"Mốc 365","ruleType":"CHECKIN_COUNT","threshold":365}"""))
            .andExpect(status().isCreated());

        mvc.perform(post("/api/v1/badges")
                .with(f.bearer(f.superAdmin, UserRole.SUPER_ADMIN))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"code":"BADGE_ZERO","name":"Mốc 0","ruleType":"STREAK","threshold":0}"""))
            .andExpect(status().isUnprocessableContent())
            .andExpect(jsonPath("$.detail").value("Mốc của huy hiệu phải từ 1 đến 365 ngày."));

        mvc.perform(post("/api/v1/badges")
                .with(f.bearer(f.superAdmin, UserRole.SUPER_ADMIN))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"code":"BADGE_OVER","name":"Mốc 366","ruleType":"CHECKIN_COUNT","threshold":366}"""))
            .andExpect(status().isUnprocessableContent())
            .andExpect(jsonPath("$.detail").value("Mốc của huy hiệu phải từ 1 đến 365 ngày."));
    }

    @Test
    @DisplayName("TC-F19.4.1-03a: Thêm huy hiệu trùng mã đã tồn tại trả 409 với thông báo chuẩn")
    void rejectsDuplicateBadgeCode() throws Exception {
        mvc.perform(post("/api/v1/badges")
                .with(f.bearer(f.superAdmin, UserRole.SUPER_ADMIN))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"code":"BADGE_STREAK_07","name":"Trùng mã","ruleType":"STREAK","threshold":15}"""))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.detail").value("Mã huy hiệu đã tồn tại."));
    }

    @Test
    @DisplayName("TC-F19.4.1-04a: Trùng điều kiện với huy hiệu ACTIVE trả 422; tạo được sau khi ngừng dùng huy hiệu cũ và chặn dùng lại khi trùng")
    void rejectsDuplicateActiveRuleOnCreateAndActivate() throws Exception {
        mvc.perform(post("/api/v1/badges")
                .with(f.bearer(f.superAdmin, UserRole.SUPER_ADMIN))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"code":"BADGE_TUAN_VANG","name":"Tuần vàng","ruleType":"STREAK","threshold":7}"""))
            .andExpect(status().isUnprocessableContent())
            .andExpect(jsonPath("$.detail").value("Đã có huy hiệu đang dùng với cùng điều kiện."));

        Long oldId = f.badgeId("BADGE_STREAK_07");
        mvc.perform(post("/api/v1/badges/" + oldId + "/deactivate")
                .with(f.bearer(f.superAdmin, UserRole.SUPER_ADMIN)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("INACTIVE"));

        mvc.perform(post("/api/v1/badges")
                .with(f.bearer(f.superAdmin, UserRole.SUPER_ADMIN))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"code":"BADGE_TUAN_VANG","name":"Tuần vàng","ruleType":"STREAK","threshold":7}"""))
            .andExpect(status().isCreated());

        // Dùng lại huy hiệu cũ khi BADGE_TUAN_VANG đang ACTIVE cùng điều kiện -> 422
        mvc.perform(post("/api/v1/badges/" + oldId + "/activate")
                .with(f.bearer(f.superAdmin, UserRole.SUPER_ADMIN)))
            .andExpect(status().isUnprocessableContent())
            .andExpect(jsonPath("$.detail").value("Đã có huy hiệu đang dùng với cùng điều kiện."));
    }

    @Test
    @DisplayName("TC-F19.4.1-05a: Huy hiệu đã có người đạt không cho đổi điều kiện (422) nhưng cho sửa tên, mô tả, biểu tượng (200)")
    void locksRuleWhenEarnedAllowsMetadataUpdate() throws Exception {
        Long badgeId = f.badgeId("BADGE_STREAK_07");
        for (int i = 1; i <= 3; i++) {
            MemberAccount m = f.member(f.cn01, "Hội viên " + i, false);
            f.insertMemberBadge(m.memberId(), "BADGE_STREAK_07",
                GamificationFixtures.vnUtc(LocalDate.of(2026, 12, i), LocalTime.of(9, 0)));
        }

        mvc.perform(put("/api/v1/badges/" + badgeId)
                .with(f.bearer(f.superAdmin, UserRole.SUPER_ADMIN))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"Chuỗi 7 ngày tập","description":"Mới","icon":"fire","ruleType":"STREAK","threshold":10}"""))
            .andExpect(status().isUnprocessableContent())
            .andExpect(jsonPath("$.detail")
                .value("Huy hiệu đã có hội viên đạt, không thể đổi điều kiện. Hãy ngừng dùng và tạo huy hiệu mới."));

        mvc.perform(put("/api/v1/badges/" + badgeId)
                .with(f.bearer(f.superAdmin, UserRole.SUPER_ADMIN))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"Tuần vàng","description":"7 ngày kiên trì","icon":"trophy","ruleType":"STREAK","threshold":7}"""))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value("BADGE_STREAK_07"))
            .andExpect(jsonPath("$.name").value("Tuần vàng"))
            .andExpect(jsonPath("$.icon").value("trophy"))
            .andExpect(jsonPath("$.earnedCount").value(3));
    }

    @Test
    @DisplayName("TC-F19.4.1-06a: Ngừng dùng chuyển INACTIVE, giữ nguyên member_badges, gọi lặp deactivate/activate đều trả 200")
    void deactivatePreservesEarnedBadgesAndIsIdempotent() throws Exception {
        Long badgeId = f.badgeId("BADGE_STREAK_30");
        MemberAccount m1 = f.member(f.cn01, "Nguyễn Văn Một", false);
        MemberAccount m2 = f.member(f.cn01, "Nguyễn Văn Hai", false);
        f.insertMemberBadge(m1.memberId(), "BADGE_STREAK_30",
            GamificationFixtures.vnUtc(LocalDate.of(2026, 12, 1), LocalTime.of(9, 0)));
        f.insertMemberBadge(m2.memberId(), "BADGE_STREAK_30",
            GamificationFixtures.vnUtc(LocalDate.of(2026, 12, 2), LocalTime.of(9, 0)));

        mvc.perform(post("/api/v1/badges/" + badgeId + "/deactivate")
                .with(f.bearer(f.superAdmin, UserRole.SUPER_ADMIN)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("INACTIVE"))
            .andExpect(jsonPath("$.earnedCount").value(2));

        // Gọi lặp deactivate vẫn 200
        mvc.perform(post("/api/v1/badges/" + badgeId + "/deactivate")
                .with(f.bearer(f.superAdmin, UserRole.SUPER_ADMIN)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("INACTIVE"));

        assertThat(f.count("SELECT count(*) FROM member_badges WHERE badge_id = ?", badgeId)).isEqualTo(2L);

        // Dùng lại và gọi lặp activate đều 200
        mvc.perform(post("/api/v1/badges/" + badgeId + "/activate")
                .with(f.bearer(f.superAdmin, UserRole.SUPER_ADMIN)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("ACTIVE"));

        mvc.perform(post("/api/v1/badges/" + badgeId + "/activate")
                .with(f.bearer(f.superAdmin, UserRole.SUPER_ADMIN)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    @DisplayName("TC-F19.4.1-07a: Phân quyền chỉ SUPER_ADMIN được gọi API danh mục (403 cho vai trò khác, 401 không token, 404 không tồn tại)")
    void enforcesSuperAdminAuthorizationAndNotFound() throws Exception {
        MemberAccount hv = f.member(f.cn01, "Hội viên", true);

        mvc.perform(get("/api/v1/badges")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/badges")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"code":"BADGE_X","name":"X","ruleType":"STREAK","threshold":3}"""))
            .andExpect(status().isUnauthorized());

        for (var auth : new org.springframework.test.web.servlet.request.RequestPostProcessor[] {
                f.bearer(f.managerCn01, UserRole.BRANCH_MANAGER),
                f.bearer(f.receptionistCn01, UserRole.RECEPTIONIST),
                f.bearer(f.trainerCn01, UserRole.TRAINER),
                f.bearer(hv.userId(), UserRole.MEMBER)
            }) {
            mvc.perform(get("/api/v1/badges").with(auth)).andExpect(status().isForbidden());
            mvc.perform(post("/api/v1/badges").with(auth)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                        {"code":"BADGE_X","name":"X","ruleType":"STREAK","threshold":3}"""))
                .andExpect(status().isForbidden());
        }

        mvc.perform(put("/api/v1/badges/999999")
                .with(f.bearer(f.superAdmin, UserRole.SUPER_ADMIN))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"Không tồn tại","ruleType":"STREAK","threshold":5}"""))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.detail").value("Huy hiệu không tồn tại trên hệ thống."));

        mvc.perform(post("/api/v1/badges/999999/deactivate")
                .with(f.bearer(f.superAdmin, UserRole.SUPER_ADMIN)))
            .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("TC-F19.4.1-08a: Dữ liệu sai định dạng (thiếu tên, mã chữ thường/khoảng trắng, ruleType LEVEL, icon lạ) trả 400 kèm errors")
    void validatesBadgeRequestFields() throws Exception {
        mvc.perform(post("/api/v1/badges")
                .with(f.bearer(f.superAdmin, UserRole.SUPER_ADMIN))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"code":"badge streak","name":"","icon":"unknown","ruleType":"STREAK","threshold":5}"""))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors.code").exists())
            .andExpect(jsonPath("$.errors.name").exists())
            .andExpect(jsonPath("$.errors.icon").exists());

        mvc.perform(post("/api/v1/badges")
                .with(f.bearer(f.superAdmin, UserRole.SUPER_ADMIN))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"code":"BADGE_LEVEL","name":"Sai loại","ruleType":"LEVEL","threshold":5}"""))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors.ruleType").exists());

        // Mốc số thực (7.9) bị từ chối 400 ở cả POST và PUT
        mvc.perform(post("/api/v1/badges")
                .with(f.bearer(f.superAdmin, UserRole.SUPER_ADMIN))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"code":"BADGE_FLOAT","name":"Số lẻ","ruleType":"STREAK","threshold":7.9}"""))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors.threshold").exists());

        Long existingId = f.badgeId("BADGE_STREAK_07");
        mvc.perform(put("/api/v1/badges/" + existingId)
                .with(f.bearer(f.superAdmin, UserRole.SUPER_ADMIN))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"Số lẻ","ruleType":"STREAK","threshold":7.9}"""))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors.threshold").exists());
    }

    @Test
    @DisplayName("TC-F19.4.1-04b: Hai yêu cầu tạo huy hiệu đồng thời cùng điều kiện ACTIVE: một 201, một 422 nhờ uq_badges_active_rule")
    void concurrentCreateWithSameActiveRuleAllowsOnlyOne() throws Exception {
        CyclicBarrier barrier = new CyclicBarrier(2);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Callable<MockHttpServletResponse> first = () -> {
                barrier.await(10, TimeUnit.SECONDS);
                return mvc.perform(post("/api/v1/badges")
                        .with(f.bearer(f.superAdmin, UserRole.SUPER_ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"code":"BADGE_CONC_A","name":"Đồng thời A","ruleType":"STREAK","threshold":14}"""))
                    .andReturn().getResponse();
            };
            Callable<MockHttpServletResponse> second = () -> {
                barrier.await(10, TimeUnit.SECONDS);
                return mvc.perform(post("/api/v1/badges")
                        .with(f.bearer(f.superAdmin, UserRole.SUPER_ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"code":"BADGE_CONC_B","name":"Đồng thời B","ruleType":"STREAK","threshold":14}"""))
                    .andReturn().getResponse();
            };

            Future<MockHttpServletResponse> f1 = pool.submit(first);
            Future<MockHttpServletResponse> f2 = pool.submit(second);
            List<MockHttpServletResponse> responses = List.of(
                f1.get(20, TimeUnit.SECONDS), f2.get(20, TimeUnit.SECONDS));

            assertThat(responses).extracting(MockHttpServletResponse::getStatus)
                .containsExactlyInAnyOrder(201, 422);
            MockHttpServletResponse rejected = responses.stream()
                .filter(r -> r.getStatus() == 422).findFirst().orElseThrow();
            assertThat(rejected.getContentAsString())
                .contains("Đã có huy hiệu đang dùng với cùng điều kiện.");
            assertThat(f.count("""
                SELECT count(*) FROM badges
                WHERE status = 'ACTIVE' AND rule ->> 'type' = 'STREAK' AND (rule ->> 'days')::int = 14"""))
                .isEqualTo(1L);
        } finally {
            pool.shutdownNow();
        }
    }
}
