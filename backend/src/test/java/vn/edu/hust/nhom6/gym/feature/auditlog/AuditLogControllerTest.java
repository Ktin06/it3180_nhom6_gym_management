package vn.edu.hust.nhom6.gym.feature.auditlog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import vn.edu.hust.nhom6.gym.DatabaseCleaner;
import vn.edu.hust.nhom6.gym.TestcontainersConfiguration;
import vn.edu.hust.nhom6.gym.common.time.MutableClock;
import vn.edu.hust.nhom6.gym.common.time.MutableClockConfiguration;
import vn.edu.hust.nhom6.gym.feature.auth.JwtTestSupport;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;

/**
 * Kiểm thử controller cho API nhật ký hoạt động F17: validation, phân quyền, 405, tên hiển thị và changedFields
 * (T015, T022).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
class AuditLogControllerTest {

    private static final LocalDateTime NOW_VN = LocalDateTime.of(2026, 12, 3, 14, 0);

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private MutableClock clock;

    private Long branchA;
    private Long ownerId;
    private Long managerAId;
    private Long receptionistId;
    private Long trainerId;
    private Long memberId;

    @BeforeEach
    void chuanBiDuLieu() {
        clock.setVn(NOW_VN);
        DatabaseCleaner.truncate(jdbc, "audit_logs", "staff", "members", "users");

        branchA = jdbc.queryForObject("""
            INSERT INTO branches (code, name, open_time, close_time, status)
            VALUES ('AUD_CNA', 'Cầu Giấy', '06:00', '22:00', 'ACTIVE')
            ON CONFLICT (code) DO UPDATE SET name = EXCLUDED.name, status = 'ACTIVE'
            RETURNING id""",
            Long.class);
        ownerId = taoTaiKhoan("owner@gym.vn", UserRole.SUPER_ADMIN);
        managerAId = taoTaiKhoan("ql.a@gym.vn", UserRole.BRANCH_MANAGER);
        receptionistId = taoTaiKhoan("lt.a@gym.vn", UserRole.RECEPTIONIST);
        trainerId = taoTaiKhoan("pt.a@gym.vn", UserRole.TRAINER);
        memberId = taoTaiKhoan("hv.a@gym.vn", UserRole.MEMBER);

        jdbc.update("""
            INSERT INTO staff (user_id, branch_id, staff_code, full_name, phone, status)
            VALUES (?, ?, 'NV000001', 'Nguyễn Văn A', '0901234567', 'ACTIVE')""",
            managerAId, branchA);
    }

    @AfterEach
    void donDuLieuChiNhanhTam() {
        DatabaseCleaner.truncate(jdbc, "audit_logs", "staff", "members", "users");
        jdbc.update("DELETE FROM branches WHERE code = 'AUD_CNA'");
    }

    @Test
    @DisplayName("TC-F17.2.1-04a: Từ ngày sau đến ngày trả 400; khoảng 32 ngày trả 400; đúng 31 ngày trả 200")
    void khoangNgaySaiTra400Dung31NgayTra200() throws Exception {
        String ownerToken = JwtTestSupport.bearerToken(ownerId, "owner@gym.vn", UserRole.SUPER_ADMIN);

        // Từ ngày sau đến ngày -> 400
        mvc.perform(get("/api/v1/audit-logs")
                .header(HttpHeaders.AUTHORIZATION, ownerToken)
                .param("fromDate", "2026-12-10")
                .param("toDate", "2026-12-01"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.detail").value("Khoảng thời gian không hợp lệ."));

        // 32 ngày (01/12 đến 01/01) -> 400
        mvc.perform(get("/api/v1/audit-logs")
                .header(HttpHeaders.AUTHORIZATION, ownerToken)
                .param("fromDate", "2026-12-01")
                .param("toDate", "2027-01-01"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.detail").value("Khoảng thời gian không hợp lệ."));

        // Đúng 31 ngày (01/12 đến 31/12) -> 200
        mvc.perform(get("/api/v1/audit-logs")
                .header(HttpHeaders.AUTHORIZATION, ownerToken)
                .param("fromDate", "2026-12-01")
                .param("toDate", "2026-12-31"))
            .andExpect(status().isOk());
    }

    @Test
    @DisplayName("TC-F17.2.1-05b: size=101, size=0, page=-1 hoặc id<=0 trả 400")
    void thamSoPhanTrangHoacIdKhongHopLeTra400() throws Exception {
        String ownerToken = JwtTestSupport.bearerToken(ownerId, "owner@gym.vn", UserRole.SUPER_ADMIN);

        mvc.perform(get("/api/v1/audit-logs")
                .header(HttpHeaders.AUTHORIZATION, ownerToken)
                .param("size", "101"))
            .andExpect(status().isBadRequest());

        mvc.perform(get("/api/v1/audit-logs")
                .header(HttpHeaders.AUTHORIZATION, ownerToken)
                .param("size", "0"))
            .andExpect(status().isBadRequest());

        mvc.perform(get("/api/v1/audit-logs")
                .header(HttpHeaders.AUTHORIZATION, ownerToken)
                .param("page", "-1"))
            .andExpect(status().isBadRequest());

        mvc.perform(get("/api/v1/audit-logs/{id}", 0)
                .header(HttpHeaders.AUTHORIZATION, ownerToken))
            .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("TC-F17.2.1-06a: actorName lấy staff.full_name; chủ chuỗi dùng users.email; changedFields đúng các trường đổi")
    void actorNameVaChangedFieldsDung() throws Exception {
        OffsetDateTime at = OffsetDateTime.of(2026, 12, 3, 5, 0, 0, 0, ZoneOffset.UTC);

        // Dòng của quản lý (có staff.full_name)
        Long managerLogId = chenNhatKy(managerAId, branchA, "UPDATE", "packages", 12L,
            "{\"price\":1500000,\"name\":\"Gói 3 tháng\"}",
            "{\"price\":1200000,\"name\":\"Gói 3 tháng\"}",
            at.plusMinutes(1));

        // Dòng của chủ chuỗi (không có dòng staff -> dùng users.email)
        Long ownerLogId = chenNhatKy(ownerId, null, "UPDATE", "system_configs", 1L,
            "{\"value\":\"2\",\"note\":\"cũ\"}",
            "{\"value\":\"3\",\"note\":\"cũ\"}",
            at.plusMinutes(2));

        String ownerToken = JwtTestSupport.bearerToken(ownerId, "owner@gym.vn", UserRole.SUPER_ADMIN);

        mvc.perform(get("/api/v1/audit-logs")
                .header(HttpHeaders.AUTHORIZATION, ownerToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[0].id").value(ownerLogId))
            .andExpect(jsonPath("$.content[0].actorName").value("owner@gym.vn"))
            .andExpect(jsonPath("$.content[0].actorRole").value("SUPER_ADMIN"))
            .andExpect(jsonPath("$.content[0].changedFields", contains("value")))
            .andExpect(jsonPath("$.content[1].id").value(managerLogId))
            .andExpect(jsonPath("$.content[1].actorName").value("Nguyễn Văn A"))
            .andExpect(jsonPath("$.content[1].actorRole").value("BRANCH_MANAGER"))
            .andExpect(jsonPath("$.content[1].branchName").value("Cầu Giấy"))
            .andExpect(jsonPath("$.content[1].changedFields", contains("price")));
    }

    @Test
    @DisplayName("TC-F17.2.2-03a: Lễ tân, huấn luyện viên, hội viên bị 403; không có token bị 401")
    void vaiTroKhacBi403KhongTokenBi401() throws Exception {
        // Không token -> 401
        mvc.perform(get("/api/v1/audit-logs"))
            .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/audit-logs/actors"))
            .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/audit-logs/1"))
            .andExpect(status().isUnauthorized());

        // Lễ tân, PT, hội viên -> 403
        String[] forbiddenTokens = {
            JwtTestSupport.bearerToken(receptionistId, "lt.a@gym.vn", UserRole.RECEPTIONIST),
            JwtTestSupport.bearerToken(trainerId, "pt.a@gym.vn", UserRole.TRAINER),
            JwtTestSupport.bearerToken(memberId, "hv.a@gym.vn", UserRole.MEMBER)
        };
        for (String token : forbiddenTokens) {
            mvc.perform(get("/api/v1/audit-logs").header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isForbidden());
            mvc.perform(get("/api/v1/audit-logs/actors").header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isForbidden());
            mvc.perform(get("/api/v1/audit-logs/1").header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isForbidden());
        }
    }

    @Test
    @DisplayName("TC-F17.2.2-04a: PUT và DELETE /api/v1/audit-logs/{id} trả 405 và dòng nhật ký không đổi")
    void putVaDeleteTra405VaDongKhongDoi() throws Exception {
        OffsetDateTime at = OffsetDateTime.of(2026, 12, 3, 5, 0, 0, 0, ZoneOffset.UTC);
        Long id = chenNhatKy(ownerId, branchA, "UPDATE", "packages", 12L,
            "{\"price\":1500000}", "{\"price\":1200000}", at);

        String ownerToken = JwtTestSupport.bearerToken(ownerId, "owner@gym.vn", UserRole.SUPER_ADMIN);

        mvc.perform(put("/api/v1/audit-logs/{id}", id)
                .header(HttpHeaders.AUTHORIZATION, ownerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"action\":\"HACK\"}"))
            .andExpect(status().isMethodNotAllowed());

        mvc.perform(delete("/api/v1/audit-logs/{id}", id)
                .header(HttpHeaders.AUTHORIZATION, ownerToken))
            .andExpect(status().isMethodNotAllowed());

        String action = jdbc.queryForObject("SELECT action FROM audit_logs WHERE id = ?", String.class, id);
        assertThat(action).isEqualTo("UPDATE");
    }

    private Long taoTaiKhoan(String email, UserRole role) {
        return jdbc.queryForObject(
            "INSERT INTO users (email, password_hash, role) VALUES (?, 'hash', ?) RETURNING id",
            Long.class, email, role.name());
    }

    private Long chenNhatKy(Long userId, Long branchId, String action, String entity, Long entityId,
            String oldJson, String newJson, OffsetDateTime createdAt) {
        return jdbc.queryForObject("""
            INSERT INTO audit_logs (user_id, branch_id, action, entity, entity_id, old_value, new_value, created_at, updated_at)
            VALUES (?, ?, ?, ?, ?, CAST(? AS jsonb), CAST(? AS jsonb), ?, ?)
            RETURNING id""",
            Long.class, userId, branchId, action, entity, entityId, oldJson, newJson, createdAt, createdAt);
    }
}
