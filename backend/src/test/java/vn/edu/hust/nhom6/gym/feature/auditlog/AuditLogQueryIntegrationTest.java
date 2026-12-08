package vn.edu.hust.nhom6.gym.feature.auditlog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import vn.edu.hust.nhom6.gym.DatabaseCleaner;
import vn.edu.hust.nhom6.gym.TestcontainersConfiguration;
import vn.edu.hust.nhom6.gym.common.time.MutableClock;
import vn.edu.hust.nhom6.gym.common.time.MutableClockConfiguration;
import vn.edu.hust.nhom6.gym.feature.auth.JwtTestSupport;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;

/**
 * Kiểm thử tích hợp các API xem, lọc, người thao tác và chi tiết nhật ký hoạt động F17 (T014, T021, T025, T045).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
class AuditLogQueryIntegrationTest {

    private static final LocalDateTime NOW_VN = LocalDateTime.of(2026, 12, 3, 14, 0);

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private MutableClock clock;

    private Long branchA;
    private Long branchB;
    private Long ownerId;
    private Long managerAId;
    private Long managerBId;
    private Long receptionistBId;

    @BeforeEach
    void chuanBiDuLieu() {
        clock.setVn(NOW_VN);
        DatabaseCleaner.truncate(jdbc, "audit_logs", "staff", "members", "users");

        branchA = taoHoacLayChiNhanh("AUD_CNA", "Cầu Giấy");
        branchB = taoHoacLayChiNhanh("AUD_CNB", "Hai Bà Trưng");

        ownerId = taoTaiKhoan("owner@gym.vn", UserRole.SUPER_ADMIN);
        managerAId = taoTaiKhoan("ql.a@gym.vn", UserRole.BRANCH_MANAGER);
        managerBId = taoTaiKhoan("ql.b@gym.vn", UserRole.BRANCH_MANAGER);
        receptionistBId = taoTaiKhoan("lt.b@gym.vn", UserRole.RECEPTIONIST);

        taoNhanVien(managerAId, branchA, "Nguyễn Văn A");
        taoNhanVien(managerBId, branchB, "Trần Văn B");
        taoNhanVien(receptionistBId, branchB, "Lê Thị B");
    }

    @AfterEach
    void donDuLieuChiNhanhTam() {
        DatabaseCleaner.truncate(jdbc, "audit_logs", "staff", "members", "users");
        jdbc.update("DELETE FROM branches WHERE code IN ('AUD_CNA', 'AUD_CNB')");
    }

    @Test
    @DisplayName("TC-F17.2.1-01a: Chủ chuỗi xem đủ 6 dòng mọi chi nhánh, mới nhất trước, dòng tác vụ nền có actorName rỗng")
    void chuChuoiXemDu6DongMoiNhatTruocVaTacVuNenRongTen() throws Exception {
        OffsetDateTime base = OffsetDateTime.of(2026, 12, 3, 2, 0, 0, 0, ZoneOffset.UTC);
        // 3 dòng chi nhánh A
        Long id1 = chenNhatKy(managerAId, branchA, "UPDATE", "packages", 11L,
            "{\"price\":1500000}", "{\"price\":1200000}", "203.0.113.5", base.plusMinutes(1));
        Long id2 = chenNhatKy(managerAId, branchA, "DEACTIVATE", "packages", 12L,
            "{\"status\":\"ACTIVE\"}", "{\"status\":\"INACTIVE\"}", "203.0.113.5", base.plusMinutes(2));
        Long id3 = chenNhatKy(managerAId, branchA, "REFUND", "invoices", 20L,
            "{\"status\":\"PAID\"}", "{\"status\":\"REFUNDED\"}", "203.0.113.5", base.plusMinutes(3));
        // 2 dòng chi nhánh B
        Long id4 = chenNhatKy(managerBId, branchB, "CANCEL", "invoices", 21L,
            "{\"status\":\"PENDING\"}", "{\"status\":\"CANCELLED\"}", "203.0.113.6", base.plusMinutes(4));
        Long id5 = chenNhatKy(receptionistBId, branchB, "CREATE", "members", 30L,
            null, "{\"fullName\":\"Hội viên mới\"}", "203.0.113.7", base.plusMinutes(5));
        // 1 dòng tác vụ nền (user_id và branch_id đều rỗng)
        Long id6 = chenNhatKy(null, null, "UPDATE", "memberships", 40L,
            "{\"status\":\"ACTIVE\"}", "{\"status\":\"EXPIRED\"}", null, base.plusMinutes(6));

        mvc.perform(get("/api/v1/audit-logs")
                .header(HttpHeaders.AUTHORIZATION, bearer(ownerId, "owner@gym.vn", UserRole.SUPER_ADMIN)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(6))
            .andExpect(jsonPath("$.content", hasSize(6)))
            .andExpect(jsonPath("$.content[0].id").value(id6))
            .andExpect(jsonPath("$.content[0].userId").value(nullValue()))
            .andExpect(jsonPath("$.content[0].actorName").value(nullValue()))
            .andExpect(jsonPath("$.content[0].actorRole").value(nullValue()))
            .andExpect(jsonPath("$.content[0].branchId").value(nullValue()))
            .andExpect(jsonPath("$.content[1].id").value(id5))
            .andExpect(jsonPath("$.content[2].id").value(id4))
            .andExpect(jsonPath("$.content[3].id").value(id3))
            .andExpect(jsonPath("$.content[4].id").value(id2))
            .andExpect(jsonPath("$.content[5].id").value(id1));
    }

    @Test
    @DisplayName("TC-F17.2.1-02a: Chủ chuỗi lọc theo userId và entity trả đúng các dòng khớp")
    void chuChuoiLocTheoUserIdVaEntity() throws Exception {
        OffsetDateTime at = OffsetDateTime.of(2026, 12, 3, 3, 0, 0, 0, ZoneOffset.UTC);
        Long pkg1 = chenNhatKy(managerAId, branchA, "UPDATE", "packages", 11L,
            "{\"price\":1500000}", "{\"price\":1200000}", null, at.plusMinutes(1));
        Long pkg2 = chenNhatKy(managerAId, branchA, "DEACTIVATE", "packages", 12L,
            "{\"status\":\"ACTIVE\"}", "{\"status\":\"INACTIVE\"}", null, at.plusMinutes(2));
        chenNhatKy(managerAId, branchA, "REFUND", "invoices", 20L,
            "{\"status\":\"PAID\"}", "{\"status\":\"REFUNDED\"}", null, at.plusMinutes(3));
        chenNhatKy(managerBId, branchB, "UPDATE", "packages", 13L,
            "{\"price\":900000}", "{\"price\":800000}", null, at.plusMinutes(4));

        mvc.perform(get("/api/v1/audit-logs")
                .header(HttpHeaders.AUTHORIZATION, bearer(ownerId, "owner@gym.vn", UserRole.SUPER_ADMIN))
                .param("userId", String.valueOf(managerAId))
                .param("entity", "packages"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(2))
            .andExpect(jsonPath("$.content", hasSize(2)))
            .andExpect(jsonPath("$.content[0].id").value(pkg2))
            .andExpect(jsonPath("$.content[1].id").value(pkg1));
    }

    @Test
    @DisplayName("TC-F17.2.1-03a: Lọc theo ngày Việt Nam, dòng 17:30Z ngày 02/12 thuộc ngày 03/12 giờ Việt Nam")
    void locTheoNgayVietNamTinhCaHaiDau() throws Exception {
        // 2026-12-02T16:59:00Z = 23:59 ngày 02/12 VN -> ngoài ngày 03/12
        chenNhatKy(managerAId, branchA, "UPDATE", "packages", 1L,
            "{\"price\":100}", "{\"price\":200}", null,
            OffsetDateTime.of(2026, 12, 2, 16, 59, 0, 0, ZoneOffset.UTC));
        // 2026-12-02T17:30:00Z = 00:30 ngày 03/12 VN -> thuộc ngày 03/12
        Long inRangeId = chenNhatKy(managerAId, branchA, "UPDATE", "packages", 2L,
            "{\"price\":200}", "{\"price\":300}", null,
            OffsetDateTime.of(2026, 12, 2, 17, 30, 0, 0, ZoneOffset.UTC));

        mvc.perform(get("/api/v1/audit-logs")
                .header(HttpHeaders.AUTHORIZATION, bearer(ownerId, "owner@gym.vn", UserRole.SUPER_ADMIN))
                .param("fromDate", "2026-12-03")
                .param("toDate", "2026-12-03"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(1))
            .andExpect(jsonPath("$.content", hasSize(1)))
            .andExpect(jsonPath("$.content[0].id").value(inRangeId));
    }

    @Test
    @DisplayName("TC-F17.2.1-05a: Phân trang 45 dòng, page=2 size=20 trả 5 dòng và totalElements=45")
    void phanTrang45DongTrangThuBaTra5Dong() throws Exception {
        OffsetDateTime base = OffsetDateTime.of(2026, 12, 3, 1, 0, 0, 0, ZoneOffset.UTC);
        for (int i = 1; i <= 45; i++) {
            chenNhatKy(managerAId, branchA, "UPDATE", "packages", (long) i,
                "{\"price\":100}", "{\"price\":" + (100 + i) + "}", null, base.plusSeconds(i));
        }

        mvc.perform(get("/api/v1/audit-logs")
                .header(HttpHeaders.AUTHORIZATION, bearer(ownerId, "owner@gym.vn", UserRole.SUPER_ADMIN))
                .param("page", "2")
                .param("size", "20"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.page").value(2))
            .andExpect(jsonPath("$.size").value(20))
            .andExpect(jsonPath("$.totalElements").value(45))
            .andExpect(jsonPath("$.totalPages").value(3))
            .andExpect(jsonPath("$.content", hasSize(5)));
    }

    @Test
    @DisplayName("TC-F17.2.2-01a: Quản lý chi nhánh A chỉ thấy đúng 3 dòng của A, không thấy B và dòng branch_id rỗng")
    void quanLyChiNhanhAChiThayDongCuaA() throws Exception {
        OffsetDateTime at = OffsetDateTime.of(2026, 12, 3, 4, 0, 0, 0, ZoneOffset.UTC);
        chenNhatKy(managerAId, branchA, "UPDATE", "packages", 1L, "{\"p\":1}", "{\"p\":2}", null, at.plusMinutes(1));
        chenNhatKy(managerAId, branchA, "UPDATE", "packages", 2L, "{\"p\":1}", "{\"p\":2}", null, at.plusMinutes(2));
        chenNhatKy(managerAId, branchA, "UPDATE", "packages", 3L, "{\"p\":1}", "{\"p\":2}", null, at.plusMinutes(3));
        chenNhatKy(managerBId, branchB, "UPDATE", "packages", 4L, "{\"p\":1}", "{\"p\":2}", null, at.plusMinutes(4));
        chenNhatKy(null, null, "UPDATE", "memberships", 5L, "{\"s\":\"A\"}", "{\"s\":\"E\"}", null, at.plusMinutes(5));

        mvc.perform(get("/api/v1/audit-logs")
                .header(HttpHeaders.AUTHORIZATION, bearer(managerAId, "ql.a@gym.vn", UserRole.BRANCH_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(3))
            .andExpect(jsonPath("$.content", hasSize(3)))
            .andExpect(jsonPath("$.content[0].branchId").value(branchA))
            .andExpect(jsonPath("$.content[1].branchId").value(branchA))
            .andExpect(jsonPath("$.content[2].branchId").value(branchA));
    }

    @Test
    @DisplayName("TC-F17.2.2-02a: Quản lý chi nhánh A gửi branchId của B bị bỏ qua, vẫn chỉ trả 3 dòng của A")
    void quanLyAGuiBranchIdBVanChiTraDongCuaA() throws Exception {
        OffsetDateTime at = OffsetDateTime.of(2026, 12, 3, 4, 0, 0, 0, ZoneOffset.UTC);
        chenNhatKy(managerAId, branchA, "UPDATE", "packages", 1L, "{\"p\":1}", "{\"p\":2}", null, at.plusMinutes(1));
        chenNhatKy(managerAId, branchA, "UPDATE", "packages", 2L, "{\"p\":1}", "{\"p\":2}", null, at.plusMinutes(2));
        chenNhatKy(managerAId, branchA, "UPDATE", "packages", 3L, "{\"p\":1}", "{\"p\":2}", null, at.plusMinutes(3));
        chenNhatKy(managerBId, branchB, "UPDATE", "packages", 4L, "{\"p\":1}", "{\"p\":2}", null, at.plusMinutes(4));

        mvc.perform(get("/api/v1/audit-logs")
                .header(HttpHeaders.AUTHORIZATION, bearer(managerAId, "ql.a@gym.vn", UserRole.BRANCH_MANAGER))
                .param("branchId", String.valueOf(branchB)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(3))
            .andExpect(jsonPath("$.content", hasSize(3)))
            .andExpect(jsonPath("$.content[*].branchId", containsInAnyOrder(
                branchA.intValue(), branchA.intValue(), branchA.intValue())));
    }

    @Test
    @DisplayName("TC-F17.2.2-01b: /actors của quản lý A không có người chỉ thao tác ở B và không có tác vụ nền")
    void actorsCuaQuanLyAKhongCoNguoiOB() throws Exception {
        OffsetDateTime at = OffsetDateTime.of(2026, 12, 3, 5, 0, 0, 0, ZoneOffset.UTC);
        chenNhatKy(managerAId, branchA, "UPDATE", "packages", 1L, "{\"p\":1}", "{\"p\":2}", null, at);
        chenNhatKy(null, branchA, "UPDATE", "memberships", 2L, "{\"s\":\"A\"}", "{\"s\":\"E\"}", null, at);
        chenNhatKy(managerBId, branchB, "UPDATE", "packages", 3L, "{\"p\":1}", "{\"p\":2}", null, at);
        chenNhatKy(receptionistBId, branchB, "CANCEL", "invoices", 4L, "{\"s\":\"P\"}", "{\"s\":\"C\"}", null, at);

        mvc.perform(get("/api/v1/audit-logs/actors")
                .header(HttpHeaders.AUTHORIZATION, bearer(managerAId, "ql.a@gym.vn", UserRole.BRANCH_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].userId").value(managerAId))
            .andExpect(jsonPath("$[0].name").value("Nguyễn Văn A"))
            .andExpect(jsonPath("$[0].role").value("BRANCH_MANAGER"));
    }

    @Test
    @DisplayName("TC-F17.3.1-01a: Chi tiết trả đủ oldValue, newValue và ip")
    void chiTietTraDuOldValueNewValueVaIp() throws Exception {
        OffsetDateTime at = OffsetDateTime.of(2026, 12, 3, 6, 0, 0, 0, ZoneOffset.UTC);
        Long id = chenNhatKy(managerAId, branchA, "UPDATE", "packages", 12L,
            "{\"price\":1500000,\"name\":\"3 tháng\"}",
            "{\"price\":1200000,\"name\":\"3 tháng\"}",
            "203.0.113.5", at);

        mvc.perform(get("/api/v1/audit-logs/{id}", id)
                .header(HttpHeaders.AUTHORIZATION, bearer(ownerId, "owner@gym.vn", UserRole.SUPER_ADMIN)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(id))
            .andExpect(jsonPath("$.userId").value(managerAId))
            .andExpect(jsonPath("$.actorName").value("Nguyễn Văn A"))
            .andExpect(jsonPath("$.actorRole").value("BRANCH_MANAGER"))
            .andExpect(jsonPath("$.branchId").value(branchA))
            .andExpect(jsonPath("$.branchName").value("Cầu Giấy"))
            .andExpect(jsonPath("$.action").value("UPDATE"))
            .andExpect(jsonPath("$.entity").value("packages"))
            .andExpect(jsonPath("$.entityId").value(12))
            .andExpect(jsonPath("$.oldValue.price").value(1500000))
            .andExpect(jsonPath("$.oldValue.name").value("3 tháng"))
            .andExpect(jsonPath("$.newValue.price").value(1200000))
            .andExpect(jsonPath("$.newValue.name").value("3 tháng"))
            .andExpect(jsonPath("$.ip").value("203.0.113.5"));
    }

    @Test
    @DisplayName("TC-F17.3.1-02a: Quản lý A xem chi tiết dòng của B, dòng branch_id rỗng hoặc id không tồn tại đều trả 404")
    void quanLyAXemNgoaiPhamViHoacKhongTonTaiTra404() throws Exception {
        OffsetDateTime at = OffsetDateTime.of(2026, 12, 3, 6, 0, 0, 0, ZoneOffset.UTC);
        Long idBranchB = chenNhatKy(managerBId, branchB, "UPDATE", "packages", 13L,
            "{\"price\":100}", "{\"price\":200}", null, at);
        Long idGlobal = chenNhatKy(ownerId, null, "UPDATE", "system_configs", 1L,
            "{\"value\":\"2\"}", "{\"value\":\"3\"}", null, at);

        String tokenA = bearer(managerAId, "ql.a@gym.vn", UserRole.BRANCH_MANAGER);

        mvc.perform(get("/api/v1/audit-logs/{id}", idBranchB)
                .header(HttpHeaders.AUTHORIZATION, tokenA))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.detail").value("Nhật ký không tồn tại trên hệ thống."));

        mvc.perform(get("/api/v1/audit-logs/{id}", idGlobal)
                .header(HttpHeaders.AUTHORIZATION, tokenA))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.detail").value("Nhật ký không tồn tại trên hệ thống."));

        mvc.perform(get("/api/v1/audit-logs/{id}", 999999L)
                .header(HttpHeaders.AUTHORIZATION, tokenA))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.detail").value("Nhật ký không tồn tại trên hệ thống."));
    }

    @Test
    @DisplayName("TC-F17.3.1-03a: Dòng DELETE có newValue rỗng (null) và giữ nguyên oldValue")
    void dongDeleteCoNewValueRong() throws Exception {
        OffsetDateTime at = OffsetDateTime.of(2026, 12, 3, 6, 30, 0, 0, ZoneOffset.UTC);
        Long id = chenNhatKy(managerAId, branchA, "DELETE", "trainer_availabilities", 55L,
            "{\"dayOfWeek\":2,\"startTime\":\"09:00\"}", null, "203.0.113.9", at);

        mvc.perform(get("/api/v1/audit-logs/{id}", id)
                .header(HttpHeaders.AUTHORIZATION, bearer(ownerId, "owner@gym.vn", UserRole.SUPER_ADMIN)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.action").value("DELETE"))
            .andExpect(jsonPath("$.entity").value("trainer_availabilities"))
            .andExpect(jsonPath("$.oldValue.dayOfWeek").value(2))
            .andExpect(jsonPath("$.oldValue.startTime").value("09:00"))
            .andExpect(jsonPath("$.newValue").value(nullValue()));

        assertThat(id).isPositive();
    }

    @Test
    @DisplayName("TC-F17.1.2-05a: Dòng chèn theo định dạng cũ (REFUND, CLASS_BOOKING_LOCK, CREATE workout_logs) vẫn hiện trong danh sách và chi tiết")
    void dongChenTheoDinhDangCuVanHienTrongDanhSachVaChiTiet() throws Exception {
        OffsetDateTime base = OffsetDateTime.of(2026, 12, 3, 7, 0, 0, 0, ZoneOffset.UTC);
        // 1. Định dạng cũ của RefundAuditRepository (F5)
        Long refundId = chenNhatKy(managerAId, branchA, "REFUND", "invoices", 301L,
            "{\"status\":\"PAID\",\"total\":1500000}",
            "{\"status\":\"CANCELLED\",\"refundAmount\":1500000,\"reason\":\"Hoàn theo yêu cầu\"}",
            "127.0.0.1", base.plusMinutes(1));
        // 2. Định dạng cũ của ClassRepository.lockBooking (F8) — old_value và ip rỗng
        Long lockId = chenNhatKy(managerAId, branchA, "CLASS_BOOKING_LOCK", "members", 88L,
            null, "{\"lockedUntil\":\"2026-12-10T10:00:00Z\"}", null, base.plusMinutes(2));
        // 3. Định dạng cũ của WorkoutLogAuditRepository (F9) — old_value và ip rỗng
        Long workoutId = chenNhatKy(receptionistBId, branchB, "CREATE", "workout_logs", 502L,
            null, "{\"memberId\":88,\"exercise\":\"Squat\",\"sets\":4,\"reps\":10}", null, base.plusMinutes(3));

        String ownerToken = bearer(ownerId, "owner@gym.vn", UserRole.SUPER_ADMIN);

        // Kiểm tra hiển thị đủ 3 dòng trong danh sách (mới nhất trước)
        mvc.perform(get("/api/v1/audit-logs")
                .header(HttpHeaders.AUTHORIZATION, ownerToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(3))
            .andExpect(jsonPath("$.content", hasSize(3)))
            .andExpect(jsonPath("$.content[0].id").value(workoutId))
            .andExpect(jsonPath("$.content[0].action").value("CREATE"))
            .andExpect(jsonPath("$.content[0].entity").value("workout_logs"))
            .andExpect(jsonPath("$.content[0].changedFields", containsInAnyOrder("memberId", "exercise", "sets", "reps")))
            .andExpect(jsonPath("$.content[1].id").value(lockId))
            .andExpect(jsonPath("$.content[1].action").value("CLASS_BOOKING_LOCK"))
            .andExpect(jsonPath("$.content[1].entity").value("members"))
            .andExpect(jsonPath("$.content[1].changedFields", containsInAnyOrder("lockedUntil")))
            .andExpect(jsonPath("$.content[2].id").value(refundId))
            .andExpect(jsonPath("$.content[2].action").value("REFUND"))
            .andExpect(jsonPath("$.content[2].entity").value("invoices"));

        // Kiểm tra xem chi tiết từng dòng định dạng cũ
        mvc.perform(get("/api/v1/audit-logs/{id}", refundId)
                .header(HttpHeaders.AUTHORIZATION, ownerToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.action").value("REFUND"))
            .andExpect(jsonPath("$.entity").value("invoices"))
            .andExpect(jsonPath("$.oldValue.status").value("PAID"))
            .andExpect(jsonPath("$.oldValue.total").value(1500000))
            .andExpect(jsonPath("$.newValue.status").value("CANCELLED"))
            .andExpect(jsonPath("$.newValue.refundAmount").value(1500000))
            .andExpect(jsonPath("$.ip").value("127.0.0.1"));

        mvc.perform(get("/api/v1/audit-logs/{id}", lockId)
                .header(HttpHeaders.AUTHORIZATION, ownerToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.action").value("CLASS_BOOKING_LOCK"))
            .andExpect(jsonPath("$.entity").value("members"))
            .andExpect(jsonPath("$.oldValue").value(nullValue()))
            .andExpect(jsonPath("$.newValue.lockedUntil").value("2026-12-10T10:00:00Z"))
            .andExpect(jsonPath("$.ip").value(nullValue()));

        mvc.perform(get("/api/v1/audit-logs/{id}", workoutId)
                .header(HttpHeaders.AUTHORIZATION, ownerToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.action").value("CREATE"))
            .andExpect(jsonPath("$.entity").value("workout_logs"))
            .andExpect(jsonPath("$.oldValue").value(nullValue()))
            .andExpect(jsonPath("$.newValue.exercise").value("Squat"))
            .andExpect(jsonPath("$.newValue.sets").value(4))
            .andExpect(jsonPath("$.ip").value(nullValue()));
    }

    private Long taoHoacLayChiNhanh(String code, String name) {
        return jdbc.queryForObject("""
            INSERT INTO branches (code, name, open_time, close_time, status)
            VALUES (?, ?, '06:00', '22:00', 'ACTIVE')
            ON CONFLICT (code) DO UPDATE SET name = EXCLUDED.name, status = 'ACTIVE'
            RETURNING id""",
            Long.class, code, name);
    }

    private Long taoTaiKhoan(String email, UserRole role) {
        return jdbc.queryForObject(
            "INSERT INTO users (email, password_hash, role) VALUES (?, 'hash', ?) RETURNING id",
            Long.class, email, role.name());
    }

    private void taoNhanVien(Long userId, Long branchId, String fullName) {
        jdbc.update("""
            INSERT INTO staff (user_id, branch_id, staff_code, full_name, phone, status)
            VALUES (?, ?, ?, ?, ?, 'ACTIVE')""",
            userId, branchId, "NV" + String.format("%06d", userId), fullName,
            "0900000" + String.format("%03d", userId % 1000));
    }

    private Long chenNhatKy(Long userId, Long branchId, String action, String entity, Long entityId,
            String oldJson, String newJson, String ip, OffsetDateTime createdAt) {
        return jdbc.queryForObject("""
            INSERT INTO audit_logs (user_id, branch_id, action, entity, entity_id, old_value, new_value, ip, created_at, updated_at)
            VALUES (?, ?, ?, ?, ?, CAST(? AS jsonb), CAST(? AS jsonb), ?, ?, ?)
            RETURNING id""",
            Long.class, userId, branchId, action, entity, entityId, oldJson, newJson, ip, createdAt, createdAt);
    }

    private static String bearer(Long userId, String email, UserRole role) {
        return JwtTestSupport.bearerToken(userId, email, role);
    }
}
