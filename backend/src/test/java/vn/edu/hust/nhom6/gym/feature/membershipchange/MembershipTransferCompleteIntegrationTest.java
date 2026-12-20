package vn.edu.hust.nhom6.gym.feature.membershipchange;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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

import tools.jackson.databind.json.JsonMapper;
import vn.edu.hust.nhom6.gym.DatabaseCleaner;
import vn.edu.hust.nhom6.gym.TestcontainersConfiguration;
import vn.edu.hust.nhom6.gym.common.time.MutableClock;
import vn.edu.hust.nhom6.gym.common.time.MutableClockConfiguration;
import vn.edu.hust.nhom6.gym.feature.auth.JwtTestSupport;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.invoice.service.PortalInvoiceService;

/**
 * Kiểm thử tích hợp US-F15.5.1 — Hoàn tất hoặc hủy chuyển nhượng theo hóa đơn phí F5
 * (T031: TC-F15.5.1-01a, -02a, -03a, -05a, -06a).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
class MembershipTransferCompleteIntegrationTest {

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
    private PortalInvoiceService portalInvoiceService;

    private Long cn01;
    private Long receptionistId;
    private Long trainerStaffId;
    private Long fromMemberId;
    private Long toMemberId;
    private Long sessionPkgId;
    private Long timePkgId;
    private Long ptPkgId;

    @BeforeEach
    void setUp() {
        clock.setVn(NOW_VN);
        truncateAll();

        jdbc.update("UPDATE branches SET status = 'ACTIVE' WHERE code = 'CN01'");
        cn01 = jdbc.queryForObject("SELECT id FROM branches WHERE code = 'CN01'", Long.class);

        receptionistId = createUser("lt.f15p@gym.vn", UserRole.RECEPTIONIST);
        createStaff(receptionistId, cn01, "Lễ tân Pay");
        Long trainerUserId = createUser("hlv.f15p@gym.vn", UserRole.TRAINER);
        trainerStaffId = jdbc.queryForObject(
            "INSERT INTO staff (user_id, branch_id, staff_code, full_name) VALUES (?, ?, ?, ?) RETURNING id",
            Long.class, trainerUserId, cn01, "NV" + trainerUserId, "HLV Pay");

        fromMemberId = createMember("HV015050", "0915000050", cn01, "Nguyễn Văn A", "ACTIVE");
        toMemberId = createMember("HV015051", "0915000051", cn01, "Trần Thị B", "ACTIVE");
        sessionPkgId = createPackage("F15P_SES", "SESSION", 90, 10, cn01);
        timePkgId = createPackage("F15P_TIME", "TIME", 90, null, cn01);
        ptPkgId = createPackage("F15P_PT", "PT", 90, 10, cn01);
    }

    @AfterEach
    void tearDown() {
        truncateAll();
    }

    @Test
    @DisplayName("TC-F15.5.1-01a: Thu phí xong hóa đơn PAID, gói cũ TRANSFERRED, người nhận có gói ACTIVE, chuyển nhượng COMPLETED, ghi audit_logs")
    void completesTransferWhenInvoicePaid() throws Exception {
        LocalDate end = TODAY.plusDays(45);
        Long mId = createMembership(fromMemberId, sessionPkgId, "SESSION", cn01, "ACTIVE",
            TODAY.minusDays(10), end, 6, 1);

        Long transferId = createTransferViaApi(mId, toMemberId);
        Long invoiceId = jdbc.queryForObject("SELECT invoice_id FROM membership_transfers WHERE id = ?", Long.class, transferId);

        mvc.perform(post("/api/v1/invoices/{id}/payments", invoiceId)
                .header(HttpHeaders.AUTHORIZATION, ltAuth())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"method": "CASH"}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("PAID"))
            .andExpect(jsonPath("$.completedTransfer.transferId").value(transferId))
            .andExpect(jsonPath("$.completedTransfer.toMembershipId").isNumber());

        String oldStatus = jdbc.queryForObject("SELECT status FROM memberships WHERE id = ?", String.class, mId);
        assertThat(oldStatus).isEqualTo("TRANSFERRED");

        var tr = jdbc.queryForMap("SELECT status, to_membership_id FROM membership_transfers WHERE id = ?", transferId);
        assertThat(tr.get("status")).isEqualTo("COMPLETED");
        Long toMembershipId = (Long) tr.get("to_membership_id");
        assertThat(toMembershipId).isNotNull();

        var newM = jdbc.queryForMap("""
            SELECT member_id, status, start_date, end_date, remaining_sessions, freeze_count, invoice_item_id
            FROM memberships WHERE id = ?
            """, toMembershipId);
        assertThat(newM.get("member_id")).isEqualTo(toMemberId);
        assertThat(newM.get("status")).isEqualTo("ACTIVE");
        assertThat(((java.sql.Date) newM.get("start_date")).toLocalDate()).isEqualTo(TODAY);
        assertThat(((java.sql.Date) newM.get("end_date")).toLocalDate()).isEqualTo(end);
        assertThat(newM.get("remaining_sessions")).isEqualTo(6);
        assertThat(newM.get("freeze_count")).isEqualTo(1);
        assertThat(newM.get("invoice_item_id")).isNull();

        var completeAudit = jdbc.queryForMap("""
            SELECT old_value::text AS old_val, new_value::text AS new_val FROM audit_logs
            WHERE entity = 'membership_transfers' AND entity_id = ? AND action = 'COMPLETE'
            """, transferId);
        assertThat(completeAudit.get("old_val").toString()).contains(end.toString());
        assertThat(completeAudit.get("new_val").toString()).contains(end.toString());
    }

    @Test
    @DisplayName("TC-F15.5.1-02a: Gói hết buổi giữa chừng trước khi thu phí -> trả 422, không có phiếu thu, hóa đơn và chuyển nhượng thật sự CANCELLED trong CSDL")
    void abortsTransferAndCancelsInvoiceInNewTransactionWhenSourceUsedUp() throws Exception {
        Long mId = createMembership(fromMemberId, sessionPkgId, "SESSION", cn01, "ACTIVE",
            TODAY.minusDays(10), TODAY.plusDays(45), 1, 0);

        Long transferId = createTransferViaApi(mId, toMemberId);
        Long invoiceId = jdbc.queryForObject("SELECT invoice_id FROM membership_transfers WHERE id = ?", Long.class, transferId);

        // Người chuyển check-in dùng hết buổi cuối
        mvc.perform(post("/api/v1/checkins")
                .header(HttpHeaders.AUTHORIZATION, ltAuth())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("memberId", fromMemberId))))
            .andExpect(status().isCreated());

        // Thu phí -> 422
        mvc.perform(post("/api/v1/invoices/{id}/payments", invoiceId)
                .header(HttpHeaders.AUTHORIZATION, ltAuth())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"method": "CASH"}
                    """))
            .andExpect(status().isUnprocessableEntity());

        Integer paymentCount = jdbc.queryForObject("SELECT COUNT(*) FROM payments WHERE invoice_id = ?", Integer.class, invoiceId);
        assertThat(paymentCount).isZero();

        // Giao dịch REQUIRES_NEW phải giữ được trạng thái CANCELLED cho cả hóa đơn và chuyển nhượng
        String invStatus = jdbc.queryForObject("SELECT status FROM invoices WHERE id = ?", String.class, invoiceId);
        String trStatus = jdbc.queryForObject("SELECT status FROM membership_transfers WHERE id = ?", String.class, transferId);
        String mStatus = jdbc.queryForObject("SELECT status FROM memberships WHERE id = ?", String.class, mId);
        assertThat(invStatus).isEqualTo("CANCELLED");
        assertThat(trStatus).isEqualTo("CANCELLED");
        assertThat(mStatus).isEqualTo("ACTIVE");

        Integer cancelAuditCount = jdbc.queryForObject("""
            SELECT COUNT(*) FROM audit_logs
            WHERE entity = 'invoices' AND entity_id = ? AND action = 'CANCEL' AND user_id = ?
            """, Integer.class, invoiceId, receptionistId);
        assertThat(cancelAuditCount).isEqualTo(1);
    }

    @Test
    @DisplayName("TC-F15.5.1-03a: Hủy hóa đơn phí ở F5 -> chuyển nhượng CANCELLED, gói cũ giữ nguyên ACTIVE")
    void cancellingInvoiceCancelsTransfer() throws Exception {
        Long mId = createMembership(fromMemberId, sessionPkgId, "SESSION", cn01, "ACTIVE",
            TODAY.minusDays(10), TODAY.plusDays(45), 5, 0);

        Long transferId = createTransferViaApi(mId, toMemberId);
        Long invoiceId = jdbc.queryForObject("SELECT invoice_id FROM membership_transfers WHERE id = ?", Long.class, transferId);

        mvc.perform(put("/api/v1/invoices/{id}/cancel", invoiceId)
                .header(HttpHeaders.AUTHORIZATION, ltAuth()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("CANCELLED"));

        String trStatus = jdbc.queryForObject("SELECT status FROM membership_transfers WHERE id = ?", String.class, transferId);
        String mStatus = jdbc.queryForObject("SELECT status FROM memberships WHERE id = ?", String.class, mId);
        assertThat(trStatus).isEqualTo("CANCELLED");
        assertThat(mStatus).isEqualTo("ACTIVE");
    }

    @Test
    @DisplayName("TC-F15.5.1-05a: Hóa đơn phí source=COUNTER quá PENDING_INVOICE_TTL_DAYS không bị tác vụ tự hủy hóa đơn cổng (F7) hủy")
    void counterTransferInvoiceIsNotExpiredByPortalJob() throws Exception {
        Long mId = createMembership(fromMemberId, sessionPkgId, "SESSION", cn01, "ACTIVE",
            TODAY.minusDays(10), TODAY.plusDays(45), 5, 0);

        Long transferId = createTransferViaApi(mId, toMemberId);
        Long invoiceId = jdbc.queryForObject("SELECT invoice_id FROM membership_transfers WHERE id = ?", Long.class, transferId);

        // Tua đồng hồ qua 10 ngày (vượt PENDING_INVOICE_TTL_DAYS mặc định)
        clock.setVn(NOW_VN.plusDays(10));
        portalInvoiceService.cancelExpired();

        String invStatus = jdbc.queryForObject("SELECT status FROM invoices WHERE id = ?", String.class, invoiceId);
        String trStatus = jdbc.queryForObject("SELECT status FROM membership_transfers WHERE id = ?", String.class, transferId);
        assertThat(invStatus).isEqualTo("PENDING");
        assertThat(trStatus).isEqualTo("PENDING");
    }

    @Test
    @DisplayName("TC-F15.5.1-06a: Người nhận ngừng hoạt động (INACTIVE) trước khi thu phí -> thu phí 422, sau đó hủy hóa đơn -> chuyển nhượng CANCELLED")
    void inactiveRecipientBlocksPayThenCancelInvoiceClearsTransfer() throws Exception {
        Long mId = createMembership(fromMemberId, sessionPkgId, "SESSION", cn01, "ACTIVE",
            TODAY.minusDays(10), TODAY.plusDays(45), 5, 0);

        Long transferId = createTransferViaApi(mId, toMemberId);
        Long invoiceId = jdbc.queryForObject("SELECT invoice_id FROM membership_transfers WHERE id = ?", Long.class, transferId);

        jdbc.update("UPDATE members SET status = 'INACTIVE' WHERE id = ?", toMemberId);

        mvc.perform(post("/api/v1/invoices/{id}/payments", invoiceId)
                .header(HttpHeaders.AUTHORIZATION, ltAuth())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"method": "CASH"}
                    """))
            .andExpect(status().isUnprocessableEntity());

        mvc.perform(put("/api/v1/invoices/{id}/cancel", invoiceId)
                .header(HttpHeaders.AUTHORIZATION, ltAuth()))
            .andExpect(status().isOk());

        String trStatus = jdbc.queryForObject("SELECT status FROM membership_transfers WHERE id = ?", String.class, transferId);
        String mStatus = jdbc.queryForObject("SELECT status FROM memberships WHERE id = ?", String.class, mId);
        assertThat(trStatus).isEqualTo("CANCELLED");
        assertThat(mStatus).isEqualTo("ACTIVE");
    }

    @Test
    @DisplayName("TC-F15.5.1-06b: Người nhận có gói cùng loại trong lúc chờ thu phí -> trả 422, giữ hóa đơn để hủy")
    void recipientAcquiredSameTypeBeforePayReturns422() throws Exception {
        Long mId = createMembership(fromMemberId, sessionPkgId, "SESSION", cn01, "ACTIVE",
            TODAY.minusDays(10), TODAY.plusDays(45), 5, 0);
        Long transferId = createTransferViaApi(mId, toMemberId);
        Long invoiceId = jdbc.queryForObject("SELECT invoice_id FROM membership_transfers WHERE id = ?", Long.class, transferId);

        // Người nhận mua thêm gói SESSION ACTIVE trong lúc chờ thu phí
        createMembership(toMemberId, sessionPkgId, "SESSION", cn01, "ACTIVE",
            TODAY, TODAY.plusDays(30), 10, 0);

        mvc.perform(post("/api/v1/invoices/{id}/payments", invoiceId)
                .header(HttpHeaders.AUTHORIZATION, ltAuth())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"method": "CASH"}
                    """))
            .andExpect(status().isUnprocessableEntity())
            .andExpect(jsonPath("$.detail").value("Người nhận đã có gói cùng loại."));

        String trStatus = jdbc.queryForObject("SELECT status FROM membership_transfers WHERE id = ?", String.class, transferId);
        assertThat(trStatus).isEqualTo("PENDING");
    }

    @Test
    @DisplayName("TC-F15.5.1-02b: Gói nguồn quá end_date trước khi tác vụ nền chạy EXPIRED -> thu phí 422 và hủy hóa đơn + chuyển nhượng")
    void expiredSourceEndDateAbortsTransferOnPay() throws Exception {
        Long mId = createMembership(fromMemberId, sessionPkgId, "SESSION", cn01, "ACTIVE",
            TODAY.minusDays(10), TODAY.plusDays(30), 5, 0);
        Long transferId = createTransferViaApi(mId, toMemberId);
        Long invoiceId = jdbc.queryForObject("SELECT invoice_id FROM membership_transfers WHERE id = ?", Long.class, transferId);

        // Đẩy thời gian vượt quá end_date của gói nguồn (mà job EXPIRED chưa chạy)
        clock.setVn(NOW_VN.plusDays(31));

        mvc.perform(post("/api/v1/invoices/{id}/payments", invoiceId)
                .header(HttpHeaders.AUTHORIZATION, ltAuth())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"method": "CASH"}
                    """))
            .andExpect(status().isUnprocessableEntity());

        String invStatus = jdbc.queryForObject("SELECT status FROM invoices WHERE id = ?", String.class, invoiceId);
        String trStatus = jdbc.queryForObject("SELECT status FROM membership_transfers WHERE id = ?", String.class, transferId);
        assertThat(invStatus).isEqualTo("CANCELLED");
        assertThat(trStatus).isEqualTo("CANCELLED");
    }

    @Test
    @DisplayName("TC-F15.5.1-07a: Đặt thêm buổi lớp sắp tới sau khi tạo chuyển nhượng -> thu phí trả 422 và giữ hóa đơn PENDING")
    void upcomingClassBookedAfterTransferCreationBlocksPayment() throws Exception {
        Long mId = createMembership(fromMemberId, timePkgId, "TIME", cn01, "ACTIVE",
            TODAY.minusDays(10), TODAY.plusDays(45), null, 0);
        Long transferId = createTransferViaApi(mId, toMemberId);
        Long invoiceId = jdbc.queryForObject("SELECT invoice_id FROM membership_transfers WHERE id = ?", Long.class, transferId);

        // Người chuyển đặt thêm buổi lớp sắp tới trong lúc chờ thu phí
        Long roomId = jdbc.queryForObject(
            "INSERT INTO rooms (branch_id, name, capacity) VALUES (?, 'Phòng F15P', 20) RETURNING id", Long.class, cn01);
        Long classTypeId = jdbc.queryForObject(
            "INSERT INTO class_types (name) VALUES ('Yoga F15P') RETURNING id", Long.class);
        LocalDate clsDate = TODAY.plusDays(2);
        Long scheduleId = jdbc.queryForObject("""
            INSERT INTO class_schedules (branch_id, class_type_id, trainer_id, room_id, day_of_week, start_time, end_time, capacity, valid_from)
            VALUES (?, ?, ?, ?, ?, '08:00', '09:00', 20, ?) RETURNING id
            """, Long.class, cn01, classTypeId, trainerStaffId, roomId, clsDate.getDayOfWeek().getValue(), clsDate);
        OffsetDateTime startAt = clsDate.atTime(8, 0).atZone(ZoneOffset.ofHours(7)).toOffsetDateTime().withOffsetSameInstant(ZoneOffset.UTC);
        Long sessionId = jdbc.queryForObject("""
            INSERT INTO class_sessions (class_schedule_id, branch_id, trainer_id, room_id, class_type_id, occurrence_date, start_at, end_at, capacity, status)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, 20, 'SCHEDULED') RETURNING id
            """, Long.class, scheduleId, cn01, trainerStaffId, roomId, classTypeId, clsDate, startAt, startAt.plusHours(1));
        jdbc.update("INSERT INTO class_bookings (class_session_id, member_id, created_by, status) VALUES (?, ?, ?, 'BOOKED')",
            sessionId, fromMemberId, receptionistId);

        mvc.perform(post("/api/v1/invoices/{id}/payments", invoiceId)
                .header(HttpHeaders.AUTHORIZATION, ltAuth())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"method": "CASH"}
                    """))
            .andExpect(status().isUnprocessableEntity())
            .andExpect(jsonPath("$.detail").value("Vui lòng hủy các lịch đã đặt của gói trước khi chuyển nhượng."));

        assertThat(jdbc.queryForObject("SELECT status FROM invoices WHERE id = ?", String.class, invoiceId)).isEqualTo("PENDING");
        assertThat(jdbc.queryForObject("SELECT status FROM membership_transfers WHERE id = ?", String.class, transferId)).isEqualTo("PENDING");
    }

    @Test
    @DisplayName("TC-F15.5.1-07b: Đặt thêm buổi PT sau khi tạo chuyển nhượng -> thu phí trả 422 và giữ hóa đơn PENDING")
    void ptSessionBookedAfterTransferCreationBlocksPayment() throws Exception {
        Long mId = createMembership(fromMemberId, ptPkgId, "PT", cn01, "ACTIVE",
            TODAY.minusDays(10), TODAY.plusDays(45), 5, 0);
        Long transferId = createTransferViaApi(mId, toMemberId);
        Long invoiceId = jdbc.queryForObject("SELECT invoice_id FROM membership_transfers WHERE id = ?", Long.class, transferId);

        // Người chuyển đặt thêm buổi PT trong lúc chờ thu phí
        OffsetDateTime startAt = TODAY.plusDays(2).atTime(10, 0)
            .atZone(ZoneOffset.ofHours(7)).toOffsetDateTime().withOffsetSameInstant(ZoneOffset.UTC);
        jdbc.update("""
            INSERT INTO pt_sessions (trainer_id, member_id, membership_id, branch_id, start_at, end_at, status)
            VALUES (?, ?, ?, ?, ?, ?, 'BOOKED')
            """, trainerStaffId, fromMemberId, mId, cn01, startAt, startAt.plusHours(1));

        mvc.perform(post("/api/v1/invoices/{id}/payments", invoiceId)
                .header(HttpHeaders.AUTHORIZATION, ltAuth())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"method": "CASH"}
                    """))
            .andExpect(status().isUnprocessableEntity())
            .andExpect(jsonPath("$.detail").value("Vui lòng hủy các lịch đã đặt của gói trước khi chuyển nhượng."));

        assertThat(jdbc.queryForObject("SELECT status FROM invoices WHERE id = ?", String.class, invoiceId)).isEqualTo("PENDING");
        assertThat(jdbc.queryForObject("SELECT status FROM membership_transfers WHERE id = ?", String.class, transferId)).isEqualTo("PENDING");
    }

    @Test
    @DisplayName("TC-F15.5.1-08a: Không cho hoàn tiền hóa đơn phí chuyển nhượng đã PAID (trả 422, giữ nguyên PAID và gói người nhận)")
    void rejectsRefundOnPaidTransferFeeInvoice() throws Exception {
        Long mId = createMembership(fromMemberId, sessionPkgId, "SESSION", cn01, "ACTIVE",
            TODAY.minusDays(10), TODAY.plusDays(45), 6, 0);
        Long transferId = createTransferViaApi(mId, toMemberId);
        Long invoiceId = jdbc.queryForObject("SELECT invoice_id FROM membership_transfers WHERE id = ?", Long.class, transferId);

        mvc.perform(post("/api/v1/invoices/{id}/payments", invoiceId)
                .header(HttpHeaders.AUTHORIZATION, ltAuth())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"method": "CASH"}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("PAID"));

        Long toMembershipId = jdbc.queryForObject(
            "SELECT to_membership_id FROM membership_transfers WHERE id = ?", Long.class, transferId);

        Long managerId = createUser("ql.f15p@gym.vn", UserRole.BRANCH_MANAGER);
        createStaff(managerId, cn01, "Quản lý CN01");
        String managerAuth = JwtTestSupport.bearerToken(managerId, "ql.f15p@gym.vn", UserRole.BRANCH_MANAGER);

        mvc.perform(post("/api/v1/invoices/{id}/refund", invoiceId)
                .header(HttpHeaders.AUTHORIZATION, managerAuth)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"refundReason": "Thử hoàn tiền hóa đơn phí chuyển nhượng"}
                    """))
            .andExpect(status().isUnprocessableEntity())
            .andExpect(jsonPath("$.detail").value("Không thể hoàn tiền hóa đơn phí chuyển nhượng gói tập."));

        assertThat(jdbc.queryForObject("SELECT status FROM invoices WHERE id = ?", String.class, invoiceId)).isEqualTo("PAID");
        assertThat(jdbc.queryForObject("SELECT status FROM memberships WHERE id = ?", String.class, toMembershipId)).isEqualTo("ACTIVE");
        Integer refundAuditCount = jdbc.queryForObject("""
            SELECT COUNT(*) FROM audit_logs
            WHERE entity = 'invoices' AND entity_id = ? AND action = 'REFUND'
            """, Integer.class, invoiceId);
        assertThat(refundAuditCount).isZero();
    }

    // ---------------------------------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------------------------------

    private Long createTransferViaApi(Long fromMembershipId, Long recipientMemberId) throws Exception {
        mvc.perform(post("/api/v1/membership-transfers")
                .header(HttpHeaders.AUTHORIZATION, ltAuth())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of(
                    "fromMembershipId", fromMembershipId,
                    "toMemberId", recipientMemberId
                ))))
            .andExpect(status().isCreated());
        return jdbc.queryForObject("SELECT id FROM membership_transfers ORDER BY id DESC LIMIT 1", Long.class);
    }

    private String ltAuth() {
        return JwtTestSupport.bearerToken(receptionistId, "lt.f15p@gym.vn", UserRole.RECEPTIONIST);
    }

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
            "checkins",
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

    private void createStaff(Long userId, Long branchId, String fullName) {
        jdbc.update("INSERT INTO staff (user_id, branch_id, staff_code, full_name) VALUES (?, ?, ?, ?)",
            userId, branchId, "NV" + userId, fullName);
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
            LocalDate start, LocalDate end, Integer remaining, int freezeCount) {
        Integer total = remaining == null ? null : Math.max(remaining, 10);
        return jdbc.queryForObject("""
            INSERT INTO memberships (member_id, package_id, package_type, branch_id, sold_branch_id, start_date,
                                     end_date, total_sessions, remaining_sessions, freeze_count, status)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id
            """, Long.class, memberId, packageId, type, branchId, cn01, start, end, total, remaining, freezeCount, status);
    }
}
