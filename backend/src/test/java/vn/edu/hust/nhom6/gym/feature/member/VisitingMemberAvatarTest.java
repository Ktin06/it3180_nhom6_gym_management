package vn.edu.hust.nhom6.gym.feature.member;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.util.List;
import javax.imageio.ImageIO;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import vn.edu.hust.nhom6.gym.DatabaseCleaner;
import vn.edu.hust.nhom6.gym.TestcontainersConfiguration;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;

/**
 * Kiểm thử tích hợp ảnh đại diện hội viên chi nhánh khác (BR-F18-07, T043, T044) và lọc chi nhánh trên
 * {@code GET /api/v1/members} (BR-F18-04, BR-F18-05, T045).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class VisitingMemberAvatarTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    Long cn01;
    Long cn02;
    Long ownerUser;
    Long receptionistCn01;
    Long receptionistCn02;
    Long memberWithChainPkg;
    Long memberLocalOnly;
    Long memberCn02;

    @BeforeEach
    void setUp() throws Exception {
        DatabaseCleaner.truncate(
            jdbc,
            "body_metrics",
            "member_avatars",
            "memberships",
            "packages",
            "members",
            "staff",
            "users");
        jdbc.update("UPDATE branches SET status = 'ACTIVE' WHERE code = 'CN01'");
        jdbc.update("""
            INSERT INTO branches (code, name, open_time, close_time)
            VALUES ('CN02', 'Chi nhánh 2', '06:00', '22:00')
            ON CONFLICT (code) DO UPDATE SET status = 'ACTIVE'""");
        cn01 = jdbc.queryForObject("SELECT id FROM branches WHERE code = 'CN01'", Long.class);
        cn02 = jdbc.queryForObject("SELECT id FROM branches WHERE code = 'CN02'", Long.class);

        ownerUser = user("owner-f18-f2@example.com", "SUPER_ADMIN");
        receptionistCn01 = user("lt-cn01-f18-f2@example.com", "RECEPTIONIST");
        receptionistCn02 = user("lt-cn02-f18-f2@example.com", "RECEPTIONIST");
        staff(receptionistCn01, cn01, "NVF201");
        staff(receptionistCn02, cn02, "NVF202");

        memberWithChainPkg = member("HV901001", "Nguyễn Toàn Chuỗi", "0911901001", cn01);
        memberLocalOnly = member("HV901002", "Trần Nội Bộ", "0911901002", cn01);
        memberCn02 = member("HV902001", "Lê Chi Nhánh Hai", "0911902001", cn02);

        Long chainTimePkg = pkg("TCT-F2", "Toàn chuỗi 30 ngày", "TIME", null, 900_000, null);
        Long localTimePkg = pkg("LCL-F2", "Riêng CN01 30 ngày", "TIME", null, 500_000, cn01);
        membership(memberWithChainPkg, chainTimePkg, "TIME", null, cn01, "ACTIVE");
        membership(memberLocalOnly, localTimePkg, "TIME", cn01, cn01, "ACTIVE");

        uploadAvatar(receptionistCn01, memberWithChainPkg, Color.RED);
        uploadAvatar(receptionistCn01, memberLocalOnly, Color.BLUE);
    }

    @Test
    @DisplayName("TC-F18.7.2-04a: LT CN02 xem được ảnh hội viên CN01 có gói toàn chuỗi; không có gói toàn chuỗi 404; xem/sửa hồ sơ và chỉ số cơ thể đều 404")
    void visitingMemberAvatarAllowedButProfileAndMetricsIsolated() throws Exception {
        RequestPostProcessor ltCn02 = identity(receptionistCn02, UserRole.RECEPTIONIST);

        byte[] stored = jdbc.queryForObject(
            "SELECT content FROM member_avatars WHERE member_id = ?", byte[].class, memberWithChainPkg);

        // Có gói toàn chuỗi -> xem ảnh 200
        mvc.perform(get("/api/v1/members/{id}/avatar", memberWithChainPkg).with(ltCn02))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.IMAGE_JPEG))
            .andExpect(content().bytes(stored));

        // Chỉ có gói riêng CN01 -> xem ảnh 404
        mvc.perform(get("/api/v1/members/{id}/avatar", memberLocalOnly).with(ltCn02))
            .andExpect(status().isNotFound());

        // Không mở rộng sang xem chi tiết, sửa hồ sơ, đổi ảnh, chỉ số cơ thể, tìm theo tên ở danh sách hội viên
        mvc.perform(get("/api/v1/members/{id}", memberWithChainPkg).with(ltCn02))
            .andExpect(status().isNotFound());

        mvc.perform(put("/api/v1/members/{id}", memberWithChainPkg).with(ltCn02)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"fullName":"Đổi tên trái phép","phone":"0911901001","status":"ACTIVE"}
                    """))
            .andExpect(status().isNotFound());

        mvc.perform(multipart(HttpMethod.PUT, "/api/v1/members/{id}/avatar", memberWithChainPkg)
                .file(new MockMultipartFile("file", "new.jpg", "image/jpeg", jpeg(Color.GREEN)))
                .with(ltCn02))
            .andExpect(status().isNotFound());

        mvc.perform(get("/api/v1/members/{id}/body-metrics", memberWithChainPkg).with(ltCn02))
            .andExpect(status().isNotFound());

        mvc.perform(post("/api/v1/members/{id}/body-metrics", memberWithChainPkg).with(ltCn02)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"measuredAt":"2026-12-01","weightKg":65.0}
                    """))
            .andExpect(status().isNotFound());

        mvc.perform(get("/api/v1/members").with(ltCn02).param("keyword", "Nguyễn Toàn"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    @DisplayName("TC-F18.5.1-03b: chủ chuỗi lọc GET /api/v1/members theo branchId, bỏ trống xem mọi chi nhánh, chi nhánh không tồn tại 404; nhân viên bị bỏ qua branchId")
    void ownerFiltersMembersByBranchIdAndStaffIgnored() throws Exception {
        RequestPostProcessor cc = identity(ownerUser, UserRole.SUPER_ADMIN);
        RequestPostProcessor ltCn02 = identity(receptionistCn02, UserRole.RECEPTIONIST);

        mvc.perform(get("/api/v1/members").with(cc).param("branchId", String.valueOf(cn02)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(1))
            .andExpect(jsonPath("$.content[0].id").value(memberCn02));

        mvc.perform(get("/api/v1/members").with(cc))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(3));

        mvc.perform(get("/api/v1/members").with(cc).param("branchId", "999999"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.detail").value("Không tìm thấy chi nhánh."));

        // Lễ tân CN02 gửi branchId=CN01 bị bỏ qua, chỉ thấy hội viên CN02
        mvc.perform(get("/api/v1/members").with(ltCn02).param("branchId", String.valueOf(cn01)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(1))
            .andExpect(jsonPath("$.content[0].id").value(memberCn02));
    }

    private void uploadAvatar(Long staffUserId, Long memberId, Color color) throws Exception {
        mvc.perform(multipart(HttpMethod.PUT, "/api/v1/members/{id}/avatar", memberId)
                .file(new MockMultipartFile("file", "avatar.jpg", "image/jpeg", jpeg(color)))
                .with(identity(staffUserId, UserRole.RECEPTIONIST)))
            .andExpect(status().isOk());
    }

    private static byte[] jpeg(Color color) throws Exception {
        BufferedImage image = new BufferedImage(40, 40, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        try {
            g.setColor(color);
            g.fillRect(0, 0, 40, 40);
        } finally {
            g.dispose();
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        assertThat(ImageIO.write(image, "jpg", out)).isTrue();
        image.flush();
        return out.toByteArray();
    }

    private Long user(String email, String role) {
        return jdbc.queryForObject(
            "INSERT INTO users (email, password_hash, role) VALUES (?, 'test-only', ?) RETURNING id",
            Long.class, email, role);
    }

    private void staff(Long userId, Long branchId, String code) {
        jdbc.update(
            "INSERT INTO staff (user_id, branch_id, staff_code, full_name) VALUES (?, ?, ?, 'Lễ tân kiểm thử')",
            userId, branchId, code);
    }

    private Long member(String code, String fullName, String phone, Long homeBranchId) {
        return jdbc.queryForObject("""
            INSERT INTO members (member_code, full_name, phone, home_branch_id, status)
            VALUES (?, ?, ?, ?, 'ACTIVE') RETURNING id""",
            Long.class, code, fullName, phone, homeBranchId);
    }

    private Long pkg(String code, String name, String type, Integer sessions, int price, Long branchId) {
        return jdbc.queryForObject("""
            INSERT INTO packages (branch_id, code, name, type, duration_days, session_count, price, status)
            VALUES (?, ?, ?, ?, 30, ?, ?, 'ACTIVE') RETURNING id""",
            Long.class, branchId, code, name, type, sessions, price);
    }

    private void membership(Long memberId, Long pkgId, String type, Long branchId, Long soldBranchId, String status) {
        jdbc.update("""
            INSERT INTO memberships (member_id, package_id, package_type, branch_id, sold_branch_id,
                                     start_date, end_date, status)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)""",
            memberId, pkgId, type, branchId, soldBranchId,
            LocalDate.of(2026, 11, 1), LocalDate.of(2026, 12, 31), status);
    }

    private static RequestPostProcessor identity(Long userId, UserRole role) {
        return authentication(new UsernamePasswordAuthenticationToken(
            userId.toString(),
            "test-only",
            List.of(new SimpleGrantedAuthority("ROLE_" + role.name()))));
    }
}
