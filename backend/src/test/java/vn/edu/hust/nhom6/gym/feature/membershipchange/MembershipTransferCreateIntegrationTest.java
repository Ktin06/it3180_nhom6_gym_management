package vn.edu.hust.nhom6.gym.feature.membershipchange;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Map;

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
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.databind.json.JsonMapper;
import vn.edu.hust.nhom6.gym.DatabaseCleaner;
import vn.edu.hust.nhom6.gym.TestcontainersConfiguration;
import vn.edu.hust.nhom6.gym.common.exception.BusinessRuleException;
import vn.edu.hust.nhom6.gym.common.time.MutableClock;
import vn.edu.hust.nhom6.gym.common.time.MutableClockConfiguration;
import vn.edu.hust.nhom6.gym.feature.auth.JwtTestSupport;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.invoice.entity.Invoice;
import vn.edu.hust.nhom6.gym.feature.invoice.repository.InvoiceRepository;

/**
 * Kiểm thử tích hợp US-F15.4.1 — Tạo yêu cầu chuyển nhượng và hóa đơn phí
 * (T025, T028, T029: TC-F15.4.1-01a … 09a).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
class MembershipTransferCreateIntegrationTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 5);
    private static final LocalDateTime NOW_VN = TODAY.atTime(9, 0);

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private MutableClock clock;

    @Autowired
    private JsonMapper json;

    @Autowired
    private InvoiceRepository invoiceRepository;

    private Long cn01;
    private Long cn02;
    private Long ownerId;
    private Long managerCn1Id;
    private Long receptionistCn1Id;
    private Long trainerStaffId;
    private Long fromMemberId;
    private Long toMemberId;
    private Long inactiveMemberId;
    private Long timePkgId;
    private Long ptPkgId;

    @BeforeEach
    void setUp() {
        clock.setVn(NOW_VN);
        truncateAll();

        jdbc.update("UPDATE branches SET status = 'ACTIVE' WHERE code = 'CN01'");
        jdbc.update("""
            INSERT INTO branches (code, name, open_time, close_time)
            VALUES ('CN02', 'Chi nhánh 2', '06:00', '22:00')
            ON CONFLICT (code) DO NOTHING
            """);
        cn01 = jdbc.queryForObject("SELECT id FROM branches WHERE code = 'CN01'", Long.class);
        cn02 = jdbc.queryForObject("SELECT id FROM branches WHERE code = 'CN02'", Long.class);

        ownerId = createUser("owner.f15t@gym.vn", UserRole.SUPER_ADMIN);
        managerCn1Id = createUser("ql1.f15t@gym.vn", UserRole.BRANCH_MANAGER);
        receptionistCn1Id = createUser("lt1.f15t@gym.vn", UserRole.RECEPTIONIST);
        Long trainerUserId = createUser("hlv1.f15t@gym.vn", UserRole.TRAINER);

        createStaff(managerCn1Id, cn01, "Quản lý 1");
        createStaff(receptionistCn1Id, cn01, "Lễ tân 1");
        trainerStaffId = createStaff(trainerUserId, cn01, "HLV 1");

        fromMemberId = createMember("HV015040", "0915000040", cn01, "Nguyễn Văn A", "ACTIVE");
        toMemberId = createMember("HV015041", "0915000041", cn01, "Trần Thị C", "ACTIVE");
        inactiveMemberId = createMember("HV015042", "0915000042", cn01, "Lê Văn D", "INACTIVE");

        timePkgId = createPackage("F15T_TIME", "TIME", 90, null, cn01);
        ptPkgId = createPackage("F15T_PT", "PT", 90, 10, cn01);
    }

    @AfterEach
    void tearDown() {
        truncateAll();
    }

    @Test
    @DisplayName("TC-F15.4.1-01a: Tạo chuyển nhượng hợp lệ trả 201, tạo hóa đơn PENDING TRANSFER_FEE gắn người nhận, gói cũ giữ ACTIVE")
    void createValidTransfer() throws Exception {
        LocalDate end = TODAY.plusDays(44); // 45 ngày tính cả hôm nay
        Long mId = createMembership(fromMemberId, timePkgId, "TIME", cn01, "ACTIVE",
            TODAY.minusDays(45), end, null);

        mvc.perform(post("/api/v1/membership-transfers")
                .header(HttpHeaders.AUTHORIZATION, JwtTestSupport.bearerToken(receptionistCn1Id, "lt1.f15t@gym.vn", UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of(
                    "fromMembershipId", mId,
                    "toMemberId", toMemberId
                ))))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").isNumber())
            .andExpect(jsonPath("$.fromMembershipId").value(mId))
            .andExpect(jsonPath("$.fromMemberId").value(fromMemberId))
            .andExpect(jsonPath("$.fromMemberName").value("Nguyễn Văn A"))
            .andExpect(jsonPath("$.toMemberId").value(toMemberId))
            .andExpect(jsonPath("$.toMemberName").value("Trần Thị C"))
            .andExpect(jsonPath("$.fee").value(200000))
            .andExpect(jsonPath("$.invoiceId").isNumber())
            .andExpect(jsonPath("$.invoiceCode").isString())
            .andExpect(jsonPath("$.status").value("PENDING"));

        // Kiểm tra hóa đơn trong CSDL
        var inv = jdbc.queryForMap("SELECT member_id, source, status, subtotal, discount, total FROM invoices LIMIT 1");
        assertThat(inv.get("member_id")).isEqualTo(toMemberId);
        assertThat(inv.get("source")).isEqualTo("COUNTER");
        assertThat(inv.get("status")).isEqualTo("PENDING");
        assertThat(inv.get("subtotal")).isEqualTo(200000);
        assertThat(inv.get("discount")).isEqualTo(0);
        assertThat(inv.get("total")).isEqualTo(200000);

        String itemType = jdbc.queryForObject("SELECT item_type FROM invoice_items LIMIT 1", String.class);
        assertThat(itemType).isEqualTo("TRANSFER_FEE");

        String mStatus = jdbc.queryForObject("SELECT status FROM memberships WHERE id = ?", String.class, mId);
        assertThat(mStatus).isEqualTo("ACTIVE");
    }

    @Test
    @DisplayName("TC-F15.4.1-02a: Biên TRANSFER_MIN_DAYS (30): còn đúng 30 ngày trả 201; còn 29 ngày trả 422")
    void minDaysBoundary() throws Exception {
        // 29 ngày tính cả hôm nay -> end_date = today + 28
        Long m29 = createMembership(fromMemberId, timePkgId, "TIME", cn01, "ACTIVE",
            TODAY.minusDays(60), TODAY.plusDays(28), null);
        // 30 ngày tính cả hôm nay -> end_date = today + 29
        Long m30 = createMembership(fromMemberId, ptPkgId, "PT", cn01, "ACTIVE",
            TODAY.minusDays(60), TODAY.plusDays(29), 5);

        String auth = JwtTestSupport.bearerToken(receptionistCn1Id, "lt1.f15t@gym.vn", UserRole.RECEPTIONIST);

        mvc.perform(post("/api/v1/membership-transfers")
                .header(HttpHeaders.AUTHORIZATION, auth)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("fromMembershipId", m29, "toMemberId", toMemberId))))
            .andExpect(status().isUnprocessableEntity());

        mvc.perform(post("/api/v1/membership-transfers")
                .header(HttpHeaders.AUTHORIZATION, auth)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("fromMembershipId", m30, "toMemberId", toMemberId))))
            .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("TC-F15.4.1-03a: Gói PT hết buổi (remaining_sessions = 0) bị từ chối 422")
    void rejectZeroRemainingSessions() throws Exception {
        Long mId = createMembership(fromMemberId, ptPkgId, "PT", cn01, "ACTIVE",
            TODAY.minusDays(10), TODAY.plusDays(60), 0);

        mvc.perform(post("/api/v1/membership-transfers")
                .header(HttpHeaders.AUTHORIZATION, JwtTestSupport.bearerToken(receptionistCn1Id, "lt1.f15t@gym.vn", UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("fromMembershipId", mId, "toMemberId", toMemberId))))
            .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @DisplayName("TC-F15.4.1-04a: Gói FROZEN, có bảo lưu PENDING, hoặc còn buổi PT BOOKED bị từ chối 422")
    void rejectFrozenOrPendingFreezeOrBookedSchedule() throws Exception {
        String auth = JwtTestSupport.bearerToken(receptionistCn1Id, "lt1.f15t@gym.vn", UserRole.RECEPTIONIST);

        Long frozenM = createMembership(fromMemberId, timePkgId, "TIME", cn01, "FROZEN",
            TODAY.minusDays(10), TODAY.plusDays(60), null);
        mvc.perform(post("/api/v1/membership-transfers")
                .header(HttpHeaders.AUTHORIZATION, auth)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("fromMembershipId", frozenM, "toMemberId", toMemberId))))
            .andExpect(status().isUnprocessableEntity());

        Long pendingFreezeM = createMembership(fromMemberId, createPackage("F15T_SES2", "SESSION", 90, 10, cn01),
            "SESSION", cn01, "ACTIVE", TODAY.minusDays(10), TODAY.plusDays(60), 5);
        jdbc.update("""
            INSERT INTO membership_freezes (membership_id, requested_by, from_date, to_date, status)
            VALUES (?, ?, ?, ?, 'PENDING')
            """, pendingFreezeM, receptionistCn1Id, TODAY.plusDays(1), TODAY.plusDays(10));
        mvc.perform(post("/api/v1/membership-transfers")
                .header(HttpHeaders.AUTHORIZATION, auth)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("fromMembershipId", pendingFreezeM, "toMemberId", toMemberId))))
            .andExpect(status().isUnprocessableEntity());

        Long ptBookedM = createMembership(fromMemberId, ptPkgId, "PT", cn01, "ACTIVE",
            TODAY.minusDays(10), TODAY.plusDays(60), 5);
        OffsetDateTime ptStart = TODAY.plusDays(2).atTime(10, 0).atZone(ZoneOffset.ofHours(7))
            .toOffsetDateTime().withOffsetSameInstant(ZoneOffset.UTC);
        jdbc.update("""
            INSERT INTO pt_sessions (trainer_id, member_id, membership_id, branch_id, start_at, end_at, status, created_by)
            VALUES (?, ?, ?, ?, ?, ?, 'BOOKED', ?)
            """, trainerStaffId, fromMemberId, ptBookedM, cn01, ptStart, ptStart.plusHours(1), receptionistCn1Id);
        mvc.perform(post("/api/v1/membership-transfers")
                .header(HttpHeaders.AUTHORIZATION, auth)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("fromMembershipId", ptBookedM, "toMemberId", toMemberId))))
            .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @DisplayName("TC-F15.4.1-05a: Người nhận trùng người chuyển, INACTIVE, hoặc đã có gói cùng loại bị từ chối 422")
    void rejectInvalidRecipient() throws Exception {
        Long mId = createMembership(fromMemberId, timePkgId, "TIME", cn01, "ACTIVE",
            TODAY.minusDays(10), TODAY.plusDays(60), null);
        String auth = JwtTestSupport.bearerToken(receptionistCn1Id, "lt1.f15t@gym.vn", UserRole.RECEPTIONIST);

        // Trùng người chuyển
        mvc.perform(post("/api/v1/membership-transfers")
                .header(HttpHeaders.AUTHORIZATION, auth)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("fromMembershipId", mId, "toMemberId", fromMemberId))))
            .andExpect(status().isUnprocessableEntity());

        // INACTIVE
        mvc.perform(post("/api/v1/membership-transfers")
                .header(HttpHeaders.AUTHORIZATION, auth)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("fromMembershipId", mId, "toMemberId", inactiveMemberId))))
            .andExpect(status().isUnprocessableEntity());

        // Người nhận đã có gói TIME cùng phạm vi chi nhánh
        createMembership(toMemberId, timePkgId, "TIME", cn01, "ACTIVE", TODAY.minusDays(5), TODAY.plusDays(20), null);
        mvc.perform(post("/api/v1/membership-transfers")
                .header(HttpHeaders.AUTHORIZATION, auth)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("fromMembershipId", mId, "toMemberId", toMemberId))))
            .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @DisplayName("TC-F15.4.1-06a: Request gửi kèm fee=0 bị bỏ qua, hóa đơn vẫn tính theo TRANSFER_FEE ở server")
    void serverComputesFeeIgnoringClientFee() throws Exception {
        Long mId = createMembership(fromMemberId, timePkgId, "TIME", cn01, "ACTIVE",
            TODAY.minusDays(10), TODAY.plusDays(60), null);

        mvc.perform(post("/api/v1/membership-transfers")
                .header(HttpHeaders.AUTHORIZATION, JwtTestSupport.bearerToken(receptionistCn1Id, "lt1.f15t@gym.vn", UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"fromMembershipId": %d, "toMemberId": %d, "fee": 0}
                    """.formatted(mId, toMemberId)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.fee").value(200000));

        Integer total = jdbc.queryForObject("SELECT total FROM invoices LIMIT 1", Integer.class);
        assertThat(total).isEqualTo(200000);
    }

    @Test
    @DisplayName("TC-F15.4.1-07a: Gói đã có chuyển nhượng PENDING trả 409")
    void rejectDuplicatePendingTransfer() throws Exception {
        Long mId = createMembership(fromMemberId, timePkgId, "TIME", cn01, "ACTIVE",
            TODAY.minusDays(10), TODAY.plusDays(60), null);
        String auth = JwtTestSupport.bearerToken(receptionistCn1Id, "lt1.f15t@gym.vn", UserRole.RECEPTIONIST);

        mvc.perform(post("/api/v1/membership-transfers")
                .header(HttpHeaders.AUTHORIZATION, auth)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("fromMembershipId", mId, "toMemberId", toMemberId))))
            .andExpect(status().isCreated());

        mvc.perform(post("/api/v1/membership-transfers")
                .header(HttpHeaders.AUTHORIZATION, auth)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("fromMembershipId", mId, "toMemberId", toMemberId))))
            .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("TC-F15.4.1-05b: Chặn tạo hai chuyển nhượng PENDING cùng loại trỏ tới cùng một người nhận (422)")
    void rejectSecondPendingTransferToSameRecipient() throws Exception {
        Long m1 = createMembership(fromMemberId, timePkgId, "TIME", cn01, "ACTIVE",
            TODAY.minusDays(10), TODAY.plusDays(60), null);
        Long otherFrom = createMember("HV015044", "0915000044", cn01, "Người chuyển 2", "ACTIVE");
        Long m2 = createMembership(otherFrom, timePkgId, "TIME", cn01, "ACTIVE",
            TODAY.minusDays(10), TODAY.plusDays(60), null);
        String auth = JwtTestSupport.bearerToken(receptionistCn1Id, "lt1.f15t@gym.vn", UserRole.RECEPTIONIST);

        mvc.perform(post("/api/v1/membership-transfers")
                .header(HttpHeaders.AUTHORIZATION, auth)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("fromMembershipId", m1, "toMemberId", toMemberId))))
            .andExpect(status().isCreated());

        mvc.perform(post("/api/v1/membership-transfers")
                .header(HttpHeaders.AUTHORIZATION, auth)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("fromMembershipId", m2, "toMemberId", toMemberId))))
            .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @Transactional
    @DisplayName("TC-F15.4.1-08a: Hóa đơn phí chuyển nhượng không nhận giảm giá (Invoice.applyDiscount từ chối 422)")
    void transferFeeInvoiceRejectsDiscount() throws Exception {
        Long mId = createMembership(fromMemberId, timePkgId, "TIME", cn01, "ACTIVE",
            TODAY.minusDays(10), TODAY.plusDays(60), null);

        mvc.perform(post("/api/v1/membership-transfers")
                .header(HttpHeaders.AUTHORIZATION, JwtTestSupport.bearerToken(receptionistCn1Id, "lt1.f15t@gym.vn", UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("fromMembershipId", mId, "toMemberId", toMemberId))))
            .andExpect(status().isCreated());

        Long invoiceId = jdbc.queryForObject("SELECT id FROM invoices LIMIT 1", Long.class);
        Invoice invoice = invoiceRepository.findById(invoiceId).orElseThrow();
        assertThatThrownBy(() -> invoice.applyDiscount(1L, 10000))
            .isInstanceOf(BusinessRuleException.class);
        assertThat(invoice.getTotal()).isEqualTo(200000);
    }

    @Test
    @DisplayName("TC-F15.4.1-09a: Chủ chuỗi không tạo chuyển nhượng (403) và không thu phí (403); gói chi nhánh khác trả 404")
    void ownerForbiddenAndOutOfScopeNotFound() throws Exception {
        Long mCn1 = createMembership(fromMemberId, timePkgId, "TIME", cn01, "ACTIVE",
            TODAY.minusDays(10), TODAY.plusDays(60), null);

        // Chủ chuỗi tạo chuyển nhượng -> 403
        String ownerAuth = JwtTestSupport.bearerToken(ownerId, "owner.f15t@gym.vn", UserRole.SUPER_ADMIN);
        mvc.perform(post("/api/v1/membership-transfers")
                .header(HttpHeaders.AUTHORIZATION, ownerAuth)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("fromMembershipId", mCn1, "toMemberId", toMemberId))))
            .andExpect(status().isForbidden());

        // Lễ tân tạo hợp lệ -> sau đó chủ chuỗi thu phí -> 403
        mvc.perform(post("/api/v1/membership-transfers")
                .header(HttpHeaders.AUTHORIZATION, JwtTestSupport.bearerToken(receptionistCn1Id, "lt1.f15t@gym.vn", UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("fromMembershipId", mCn1, "toMemberId", toMemberId))))
            .andExpect(status().isCreated());

        Long invoiceId = jdbc.queryForObject("SELECT id FROM invoices LIMIT 1", Long.class);
        mvc.perform(post("/api/v1/invoices/{id}/payments", invoiceId)
                .header(HttpHeaders.AUTHORIZATION, ownerAuth)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"method": "CASH"}
                    """))
            .andExpect(status().isForbidden());

        // Gói chi nhánh khác -> 404
        Long mCn2Owner = createMember("HV015043", "0915000043", cn02, "Hội viên CN2", "ACTIVE");
        Long pkgCn2 = createPackage("F15T_CN2", "TIME", 90, null, cn02);
        Long mCn2 = createMembership(mCn2Owner, pkgCn2, "TIME", cn02, "ACTIVE",
            TODAY.minusDays(10), TODAY.plusDays(60), null);

        mvc.perform(post("/api/v1/membership-transfers")
                .header(HttpHeaders.AUTHORIZATION, JwtTestSupport.bearerToken(managerCn1Id, "ql1.f15t@gym.vn", UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("fromMembershipId", mCn2, "toMemberId", toMemberId))))
            .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("TC-F15.4.1-04b: Buổi lớp hôm qua còn BOOKED không chặn chuyển nhượng; buổi sắp tới cùng chi nhánh chặn 422")
    void pastBookedClassDoesNotBlockButUpcomingSameBranchClassBlocks() throws Exception {
        Long mId = createMembership(fromMemberId, timePkgId, "TIME", cn01, "ACTIVE",
            TODAY.minusDays(10), TODAY.plusDays(60), null);
        String auth = JwtTestSupport.bearerToken(receptionistCn1Id, "lt1.f15t@gym.vn", UserRole.RECEPTIONIST);

        // Buổi lớp hôm qua (đã kết thúc) còn BOOKED ở CN01 + buổi sắp tới ở CN02 (khác chi nhánh gói)
        createClassBooking(fromMemberId, cn01, TODAY.minusDays(1), 8, 9);
        createClassBooking(fromMemberId, cn02, TODAY.plusDays(2), 8, 9);

        // Không chặn chuyển nhượng gói riêng CN01 -> 201
        mvc.perform(post("/api/v1/membership-transfers")
                .header(HttpHeaders.AUTHORIZATION, auth)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("fromMembershipId", mId, "toMemberId", toMemberId))))
            .andExpect(status().isCreated());

        // Tạo gói TIME mới khác cho người chuyển khác và có buổi lớp sắp tới ở CN01 -> 422
        Long member2 = createMember("HV015046", "0915000046", cn01, "Hội viên Lớp Sắp Tới", "ACTIVE");
        Long m2 = createMembership(member2, timePkgId, "TIME", cn01, "ACTIVE",
            TODAY.minusDays(10), TODAY.plusDays(60), null);
        createClassBooking(member2, cn01, TODAY.plusDays(1), 10, 11);

        mvc.perform(post("/api/v1/membership-transfers")
                .header(HttpHeaders.AUTHORIZATION, auth)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("fromMembershipId", m2, "toMemberId", toMemberId))))
            .andExpect(status().isUnprocessableEntity())
            .andExpect(jsonPath("$.detail").value("Vui lòng hủy các lịch đã đặt của gói trước khi chuyển nhượng."));
    }

    @Test
    @DisplayName("TC-F15.4.1-10a: Gói riêng CN01 từ chối người nhận CN02 (422); gói toàn chuỗi chuyển cho người nhận CN02 thành công (201)")
    void branchPackageRejectsOtherBranchRecipientButChainPackageAllows() throws Exception {
        Long recipientCn2 = createMember("HV015047", "0915000047", cn02, "Hội viên nhận CN2", "ACTIVE");
        Long branchMembership = createMembership(fromMemberId, timePkgId, "TIME", cn01, "ACTIVE",
            TODAY.minusDays(10), TODAY.plusDays(60), null);
        Long chainPkgId = createPackage("F15T_CHAIN", "TIME", 90, null, null);
        Long chainMembership = createMembership(fromMemberId, chainPkgId, "TIME", null, "ACTIVE",
            TODAY.minusDays(10), TODAY.plusDays(60), null);

        String auth = JwtTestSupport.bearerToken(receptionistCn1Id, "lt1.f15t@gym.vn", UserRole.RECEPTIONIST);

        // Gói riêng CN01 -> hội viên CN02 => 422
        mvc.perform(post("/api/v1/membership-transfers")
                .header(HttpHeaders.AUTHORIZATION, auth)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("fromMembershipId", branchMembership, "toMemberId", recipientCn2))))
            .andExpect(status().isUnprocessableEntity())
            .andExpect(jsonPath("$.detail").value("Người nhận phải thuộc cùng chi nhánh với gói tập."));

        // Gói toàn chuỗi -> hội viên CN02 => 201
        mvc.perform(post("/api/v1/membership-transfers")
                .header(HttpHeaders.AUTHORIZATION, auth)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("fromMembershipId", chainMembership, "toMemberId", recipientCn2))))
            .andExpect(status().isCreated());
    }

    // ---------------------------------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------------------------------

    private void truncateAll() {
        DatabaseCleaner.truncate(jdbc,
            "membership_transfers",
            "membership_freezes",
            "payments",
            "invoice_items",
            "invoices",
            "pt_sessions",
            "class_bookings",
            "class_sessions",
            "class_schedules",
            "class_types",
            "rooms",
            "memberships",
            "packages",
            "audit_logs",
            "staff",
            "members",
            "users");
    }

    private Long createUser(String email, UserRole role) {
        return jdbc.queryForObject(
            "INSERT INTO users (email, password_hash, role) VALUES (?, 'test-only', ?) RETURNING id",
            Long.class, email, role.name());
    }

    private Long createStaff(Long userId, Long branchId, String fullName) {
        return jdbc.queryForObject(
            "INSERT INTO staff (user_id, branch_id, staff_code, full_name) VALUES (?, ?, ?, ?) RETURNING id",
            Long.class, userId, branchId, "NV" + userId, fullName);
    }

    private Long createMember(String code, String phone, Long branchId, String fullName, String status) {
        return jdbc.queryForObject("""
            INSERT INTO members (home_branch_id, member_code, full_name, phone, status)
            VALUES (?, ?, ?, ?, ?) RETURNING id
            """, Long.class, branchId, code, fullName, phone, status);
    }

    private Long createPackage(String code, String type, int durationDays, Integer sessionCount, Long branchId) {
        return jdbc.queryForObject("""
            INSERT INTO packages (branch_id, code, name, type, duration_days, session_count, price, status)
            VALUES (?, ?, ?, ?, ?, ?, 500000, 'ACTIVE') RETURNING id
            """, Long.class, branchId, code, "Gói " + code, type, durationDays, sessionCount);
    }

    private Long createMembership(Long memberId, Long packageId, String type, Long branchId, String status,
            LocalDate start, LocalDate end, Integer remaining) {
        Integer total = remaining == null ? null : Math.max(remaining, 10);
        return jdbc.queryForObject("""
            INSERT INTO memberships (member_id, package_id, package_type, branch_id, sold_branch_id, start_date,
                                     end_date, total_sessions, remaining_sessions, freeze_count, status)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 0, ?) RETURNING id
            """, Long.class, memberId, packageId, type, branchId, cn01, start, end, total, remaining, status);
    }

    private void createClassBooking(Long memberId, Long branchId, LocalDate occurrenceDate, int startHour, int endHour) {
        Long roomId = jdbc.queryForObject(
            "INSERT INTO rooms (branch_id, name, capacity) VALUES (?, ?, 20) RETURNING id",
            Long.class, branchId, "Phòng " + branchId + "-" + occurrenceDate + "-" + startHour);
        Long classTypeId = jdbc.queryForObject(
            "INSERT INTO class_types (name) VALUES (?) RETURNING id",
            Long.class, "Yoga " + branchId + "-" + occurrenceDate + "-" + startHour);
        Long scheduleId = jdbc.queryForObject("""
            INSERT INTO class_schedules (branch_id, class_type_id, trainer_id, room_id, day_of_week, start_time, end_time, capacity, valid_from)
            VALUES (?, ?, ?, ?, ?, '08:00', '09:00', 20, ?) RETURNING id
            """, Long.class, branchId, classTypeId, trainerStaffId, roomId, occurrenceDate.getDayOfWeek().getValue(), occurrenceDate);
        OffsetDateTime startAt = occurrenceDate.atTime(startHour, 0)
            .atZone(ZoneOffset.ofHours(7)).toOffsetDateTime().withOffsetSameInstant(ZoneOffset.UTC);
        OffsetDateTime endAt = occurrenceDate.atTime(endHour, 0)
            .atZone(ZoneOffset.ofHours(7)).toOffsetDateTime().withOffsetSameInstant(ZoneOffset.UTC);
        Long sessionId = jdbc.queryForObject("""
            INSERT INTO class_sessions (class_schedule_id, branch_id, trainer_id, room_id, class_type_id, occurrence_date, start_at, end_at, capacity, status)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, 20, 'SCHEDULED') RETURNING id
            """, Long.class, scheduleId, branchId, trainerStaffId, roomId, classTypeId, occurrenceDate, startAt, endAt);
        jdbc.update("INSERT INTO class_bookings (class_session_id, member_id, created_by, status) VALUES (?, ?, ?, 'BOOKED')",
            sessionId, memberId, receptionistCn1Id);
    }
}
