package vn.edu.hust.nhom6.gym.feature.checkin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import tools.jackson.databind.json.JsonMapper;
import vn.edu.hust.nhom6.gym.TestcontainersConfiguration;
import vn.edu.hust.nhom6.gym.common.time.MutableClock;
import vn.edu.hust.nhom6.gym.common.time.MutableClockConfiguration;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.auth.service.JwtTokenService;
import vn.edu.hust.nhom6.gym.feature.groupclass.BookingFixtures.Account;

/**
 * Kiểm thử tích hợp hội viên chi nhánh khác có gói toàn chuỗi ở màn check-in F4 (F18 T040, US-F18.7.2, BR-F18-07).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
class VisitingMemberCheckinIntegrationTest {
    static final LocalDateTime NOW = LocalDateTime.of(2026, 11, 20, 9, 0);

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired JwtTokenService tokens;
    @Autowired MutableClock clock;
    @Autowired JsonMapper json;

    CheckinFixtures c;
    Long managerCn02;

    @BeforeEach
    void setUp() {
        clock.setVn(NOW);
        c = new CheckinFixtures(jdbc, tokens);
        c.reset();
        managerCn02 = c.b.f.user("quan-ly-cn02@example.com", UserRole.BRANCH_MANAGER, c.cn02);
    }

    private RequestPostProcessor receptionCn02() {
        return c.as(c.receptionistCn02, UserRole.RECEPTIONIST);
    }

    private ResultActions search(RequestPostProcessor auth, String keyword) throws Exception {
        return mvc.perform(get("/api/v1/checkins/search-member").with(auth).param("keyword", keyword));
    }

    private ResultActions checkin(RequestPostProcessor auth, Long memberId) throws Exception {
        return mvc.perform(post("/api/v1/checkins").with(auth).contentType(MediaType.APPLICATION_JSON)
            .content("{\"memberId\": " + memberId + "}"));
    }

    private String code(Long memberId) {
        return jdbc.queryForObject("SELECT member_code FROM members WHERE id = ?", String.class, memberId);
    }

    private String phone(Long memberId) {
        return jdbc.queryForObject("SELECT phone FROM members WHERE id = ?", String.class, memberId);
    }

    @Test
    @DisplayName("TC-F18.7.2-01b: Lễ tân CN02 tìm hội viên CN01 có gói toàn chuỗi theo mã và SĐT đầy đủ; kết quả chỉ có gói toàn chuỗi và có homeBranchName")
    void searchVisitingMemberReturnsOnlyChainPackages() throws Exception {
        Account hv = c.member();
        Long chainTime = c.membership(hv.memberId(), "TIME", null, "ACTIVE", null);
        c.pt(hv.memberId());
        c.membership(hv.memberId(), "TIME", c.cn01, "EXPIRED",
            LocalDate.of(2026, 8, 1), LocalDate.of(2026, 8, 31), null);
        String homeBranchName = jdbc.queryForObject("SELECT name FROM branches WHERE id = ?", String.class, c.cn01);

        // Tìm theo mã hội viên
        search(receptionCn02(), code(hv.memberId()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.memberId").value(hv.memberId()))
            .andExpect(jsonPath("$.memberCode").value(code(hv.memberId())))
            .andExpect(jsonPath("$.homeBranchName").value(homeBranchName))
            .andExpect(jsonPath("$.memberships", hasSize(1)))
            .andExpect(jsonPath("$.memberships[0].id").value(chainTime))
            .andExpect(jsonPath("$.memberships[0].packageType").value("TIME"))
            .andExpect(jsonPath("$.memberships[0].branchId").value(nullValue()));

        // Tìm theo số điện thoại đầy đủ
        search(receptionCn02(), phone(hv.memberId()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.memberId").value(hv.memberId()))
            .andExpect(jsonPath("$.homeBranchName").value(homeBranchName))
            .andExpect(jsonPath("$.memberships", hasSize(1)))
            .andExpect(jsonPath("$.memberships[0].id").value(chainTime));

        // Lễ tân chi nhánh gốc CN01 vẫn thấy đủ mọi gói (gồm cả gói riêng CN01) và không kèm homeBranchName
        search(c.reception(), code(hv.memberId()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.memberships", hasSize(3)))
            .andExpect(jsonPath("$.homeBranchName").doesNotExist());
    }

    @Test
    @DisplayName("TC-F18.7.2-02a: Lễ tân CN02 check-in, check-out cho hội viên CN01 có gói toàn chuỗi; lượt ghi branch_id = CN02, lịch sử CN01 không có")
    void checkinAndCheckoutVisitingMemberAtOtherBranch() throws Exception {
        Account hv = c.member();
        Long chainTime = c.membership(hv.memberId(), "TIME", null, "ACTIVE", null);

        String body = checkin(receptionCn02(), hv.memberId())
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.checkinId").isNumber())
            .andExpect(jsonPath("$.memberId").value(hv.memberId()))
            .andExpect(jsonPath("$.appliedMembership.id").value(chainTime))
            .andExpect(jsonPath("$.appliedMembership.packageType").value("TIME"))
            .andExpect(jsonPath("$.appliedMembership.sessionDeducted").value(false))
            .andReturn().getResponse().getContentAsString();
        long checkinId = json.readTree(body).get("checkinId").asLong();

        Long recordedBranch = jdbc.queryForObject(
            "SELECT branch_id FROM checkins WHERE id = ?", Long.class, checkinId);
        assertThat(recordedBranch).isEqualTo(c.cn02);

        // Lịch sử CN02 có lượt này; lịch sử CN01 không có
        mvc.perform(get("/api/v1/checkins").with(receptionCn02()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(1))
            .andExpect(jsonPath("$.content[0].checkinId").value(checkinId));

        mvc.perform(get("/api/v1/checkins").with(c.reception()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(0));

        // Check-out thành công tại CN02; CN01 không check-out được lượt của CN02
        clock.setVn(NOW.plusMinutes(45));
        mvc.perform(post("/api/v1/checkins/{id}/checkout", checkinId).with(c.reception()))
            .andExpect(status().isNotFound());
        mvc.perform(post("/api/v1/checkins/{id}/checkout", checkinId).with(receptionCn02()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.checkinId").value(checkinId))
            .andExpect(jsonPath("$.durationMinutes").value(45));

        // Quản lý CN02 cũng tìm và check-in được hội viên chi nhánh khác có gói toàn chuỗi
        search(c.as(managerCn02, UserRole.BRANCH_MANAGER), code(hv.memberId()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.memberships", hasSize(1)));
    }

    @Test
    @DisplayName("TC-F18.7.2-03b: Hội viên CN01 chỉ có gói riêng, gói toàn chuỗi EXPIRED hoặc gói PT toàn chuỗi không có buổi hôm nay tại CN02 → tìm và check-in ở CN02 đều trả 404")
    void visitingMemberWithoutActiveOrFrozenChainTimeOrSessionGets404() throws Exception {
        Account localOnly = c.member();
        c.time(localOnly.memberId());

        Account expiredChain = c.member();
        c.membership(expiredChain.memberId(), "TIME", null, "EXPIRED",
            LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30), null);

        Account ptChainOnly = c.member();
        Long ptPkg = c.membership(ptChainOnly.memberId(), "PT", null, "ACTIVE", 10);
        // Buổi PT ngày mai tại CN02, buổi đã hủy hôm nay tại CN02, buổi hôm nay tại CN01 đều không mở check-in ở CN02
        Long trainerCn02 = jdbc.queryForObject(
            "SELECT id FROM staff WHERE branch_id = ? LIMIT 1", Long.class, c.cn02);
        Long trainerCn01 = jdbc.queryForObject(
            "SELECT id FROM staff WHERE branch_id = ? LIMIT 1", Long.class, c.cn01);
        jdbc.update("""
            INSERT INTO pt_sessions (trainer_id, member_id, membership_id, branch_id, start_at, end_at, status)
            VALUES (?, ?, ?, ?, '2026-11-21 10:00:00+07', '2026-11-21 11:00:00+07', 'BOOKED'),
                   (?, ?, ?, ?, '2026-11-20 14:00:00+07', '2026-11-20 15:00:00+07', 'CANCELLED'),
                   (?, ?, ?, ?, '2026-11-20 15:00:00+07', '2026-11-20 16:00:00+07', 'BOOKED')
            """,
            trainerCn02, ptChainOnly.memberId(), ptPkg, c.cn02,
            trainerCn02, ptChainOnly.memberId(), ptPkg, c.cn02,
            trainerCn01, ptChainOnly.memberId(), ptPkg, c.cn01);

        for (Account denied : new Account[] { localOnly, expiredChain, ptChainOnly }) {
            search(receptionCn02(), code(denied.memberId()))
                .andExpect(status().isNotFound());
            checkin(receptionCn02(), denied.memberId())
                .andExpect(status().isNotFound());
            assertThat(c.checkins(denied.memberId())).isZero();
        }
    }

    @Test
    @DisplayName("TC-F18.7.2-02b: Hội viên CN01 chỉ có gói PT toàn chuỗi và hôm nay có buổi PT BOOKED tại CN02 → tìm và check-in tại CN02 thành công, không trừ buổi")
    void visitingMemberWithChainPtBookedTodayAtOtherBranchCanCheckinWithoutDeduction() throws Exception {
        Account hv = c.member();
        Long ptPkg = c.membership(hv.memberId(), "PT", null, "ACTIVE", 10);
        Long trainerCn02 = jdbc.queryForObject(
            "SELECT id FROM staff WHERE branch_id = ? LIMIT 1", Long.class, c.cn02);
        jdbc.update("""
            INSERT INTO pt_sessions (trainer_id, member_id, membership_id, branch_id, start_at, end_at, status)
            VALUES (?, ?, ?, ?, '2026-11-20 15:00:00+07', '2026-11-20 16:00:00+07', 'BOOKED')
            """, trainerCn02, hv.memberId(), ptPkg, c.cn02);

        search(receptionCn02(), code(hv.memberId()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.memberId").value(hv.memberId()))
            .andExpect(jsonPath("$.memberships", hasSize(1)))
            .andExpect(jsonPath("$.memberships[0].id").value(ptPkg))
            .andExpect(jsonPath("$.memberships[0].packageType").value("PT"));

        checkin(receptionCn02(), hv.memberId())
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.appliedMembership.id").value(ptPkg))
            .andExpect(jsonPath("$.appliedMembership.packageType").value("PT"))
            .andExpect(jsonPath("$.appliedMembership.sessionDeducted").value(false));

        Integer remaining = jdbc.queryForObject(
            "SELECT remaining_sessions FROM memberships WHERE id = ?", Integer.class, ptPkg);
        assertThat(remaining).isEqualTo(10);
    }

    @Test
    @DisplayName("TC-F18.7.2-07b: Gói toàn chuỗi duy nhất đang FROZEN → lễ tân CN02 tìm thấy (chỉ gói toàn chuỗi), check-in trả 422 câu bảo lưu của F4")
    void frozenChainPackageFoundAndRejectedWithFreezeMessage() throws Exception {
        Account hv = c.member();
        Long frozenChain = c.membership(hv.memberId(), "TIME", null, "FROZEN", null);
        c.pt(hv.memberId());
        jdbc.update("""
            INSERT INTO membership_freezes (membership_id, requested_by, approved_by, from_date, to_date, status, decided_at)
            VALUES (?, ?, ?, '2026-11-15', '2026-11-25', 'APPROVED', now())
            """, frozenChain, c.receptionist, c.manager);

        search(receptionCn02(), code(hv.memberId()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.memberId").value(hv.memberId()))
            .andExpect(jsonPath("$.memberships", hasSize(1)))
            .andExpect(jsonPath("$.memberships[0].id").value(frozenChain))
            .andExpect(jsonPath("$.memberships[0].status").value("FROZEN"));

        checkin(receptionCn02(), hv.memberId())
            .andExpect(status().isUnprocessableEntity())
            .andExpect(jsonPath("$.detail").value(containsString("đang trong thời gian bảo lưu")))
            .andExpect(jsonPath("$.detail").value(containsString("15/11/2026")))
            .andExpect(jsonPath("$.detail").value(containsString("25/11/2026")));
        assertThat(c.checkins(hv.memberId())).isZero();
    }
}
