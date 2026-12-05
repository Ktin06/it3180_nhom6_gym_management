package vn.edu.hust.nhom6.gym.feature.report;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import vn.edu.hust.nhom6.gym.DatabaseCleaner;
import vn.edu.hust.nhom6.gym.common.time.VnTime;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.auth.service.JwtTokenService;
import vn.edu.hust.nhom6.gym.feature.invoice.SaleFixtures;

/**
 * Dữ liệu dựng bằng SQL cho kiểm thử tích hợp báo cáo nâng cao F16 (S3-26).
 * Tự tạo dữ liệu độc lập, không dựa vào dữ liệu mẫu N4.
 */
final class ReportFixtures {
    final JdbcTemplate jdbc;
    final SaleFixtures sale;
    Long cn01;
    Long cn02;
    Long managerCn01User;
    Long receptionistCn01User;
    Long ownerUser;
    Long trainerUser;
    Long memberUser;
    private int seq;

    ReportFixtures(JdbcTemplate jdbc, JwtTokenService tokens) {
        this.jdbc = jdbc;
        this.sale = new SaleFixtures(jdbc, tokens);
    }

    void reset() {
        DatabaseCleaner.truncate(
            jdbc,
            "users",
            "staff",
            "members",
            "packages",
            "memberships",
            "products",
            "invoices",
            "invoice_items",
            "payments",
            "pt_sessions",
            "class_types",
            "class_schedules",
            "class_sessions",
            "class_bookings",
            "rooms",
            "audit_logs");
        jdbc.update("UPDATE branches SET status = 'ACTIVE' WHERE code = 'CN01'");
        jdbc.update("""
            INSERT INTO branches (code, name, open_time, close_time) VALUES ('CN02', 'Chi nhánh 2', '06:00', '22:00')
            ON CONFLICT (code) DO NOTHING""");
        cn01 = jdbc.queryForObject("SELECT id FROM branches WHERE code = 'CN01'", Long.class);
        cn02 = jdbc.queryForObject("SELECT id FROM branches WHERE code = 'CN02'", Long.class);
        seq = 0;

        managerCn01User = sale.staff("ql-f16@example.com", UserRole.BRANCH_MANAGER, cn01);
        receptionistCn01User = sale.staff("lt-f16@example.com", UserRole.RECEPTIONIST, cn01);
        ownerUser = sale.staff("cc-f16@example.com", UserRole.SUPER_ADMIN, null);
        trainerUser = sale.staff("hlv-f16@example.com", UserRole.TRAINER, cn01);
        memberUser = jdbc.queryForObject(
            "INSERT INTO users (email, password_hash, role) VALUES ('hv-f16@example.com', 'test-only', 'MEMBER') RETURNING id",
            Long.class);
    }

    Long trainerStaff(Long branchId, String staffCode, String fullName, String status) {
        int n = ++seq;
        Long userId = jdbc.queryForObject(
            "INSERT INTO users (email, password_hash, role) VALUES (?, 'test-only', 'TRAINER') RETURNING id",
            Long.class, "pt" + n + "@example.com");
        return jdbc.queryForObject("""
            INSERT INTO staff (user_id, branch_id, staff_code, full_name, status, commission_rate)
            VALUES (?, ?, ?, ?, ?, 0.1000) RETURNING id""",
            Long.class, userId, branchId, staffCode, fullName, status);
    }

    Long member(Long homeBranchId, String fullName) {
        int n = ++seq;
        return jdbc.queryForObject("""
            INSERT INTO members (home_branch_id, member_code, full_name, phone, status)
            VALUES (?, ?, ?, ?, 'ACTIVE') RETURNING id""",
            Long.class, homeBranchId, String.format("HV16%04d", n), fullName, String.format("0966%06d", n));
    }

    Long pkg(String code, String name, String type, Integer sessions, int price, Long branchId, String status) {
        return jdbc.queryForObject("""
            INSERT INTO packages (branch_id, code, name, type, duration_days, session_count, price, status)
            VALUES (?, ?, ?, ?, 30, ?, ?, ?) RETURNING id""",
            Long.class, branchId, code, name, type, sessions, price, status);
    }

    Long product(String sku, String name, int price) {
        return jdbc.queryForObject("""
            INSERT INTO products (sku, name, price, unit, status)
            VALUES (?, ?, ?, 'chai', 'ACTIVE') RETURNING id""",
            Long.class, sku, name, price);
    }

    Long invoice(Long branchId, Long memberId, String status, int subtotal, int discount, LocalDateTime paidAtVn) {
        int n = ++seq;
        OffsetDateTime paidUtc = paidAtVn == null ? null : utc(paidAtVn);
        return jdbc.queryForObject("""
            INSERT INTO invoices (code, branch_id, member_id, created_by, source, subtotal, discount, total, status, paid_at)
            VALUES (?, ?, ?, ?, 'COUNTER', ?, ?, ?, ?, ?) RETURNING id""",
            Long.class, String.format("HD16%04d", n), branchId, memberId, receptionistCn01User,
            subtotal, discount, subtotal - discount, status, paidUtc);
    }

    Long packageInvoiceItem(Long invoiceId, Long packageId, String description, int quantity, int unitPrice, int discount) {
        return jdbc.queryForObject("""
            INSERT INTO invoice_items (invoice_id, item_type, package_id, description, quantity, unit_price, amount, discount_amount)
            VALUES (?, 'PACKAGE', ?, ?, ?, ?, ?, ?) RETURNING id""",
            Long.class, invoiceId, packageId, description, quantity, unitPrice, quantity * unitPrice, discount);
    }

    Long productInvoiceItem(Long invoiceId, Long productId, String description, int quantity, int unitPrice, int discount) {
        return jdbc.queryForObject("""
            INSERT INTO invoice_items (invoice_id, item_type, product_id, description, quantity, unit_price, amount, discount_amount)
            VALUES (?, 'PRODUCT', ?, ?, ?, ?, ?, ?) RETURNING id""",
            Long.class, invoiceId, productId, description, quantity, unitPrice, quantity * unitPrice, discount);
    }

    Long transferFeeInvoiceItem(Long invoiceId, String description, int amount, int discount) {
        return jdbc.queryForObject("""
            INSERT INTO invoice_items (invoice_id, item_type, description, quantity, unit_price, amount, discount_amount)
            VALUES (?, 'TRANSFER_FEE', ?, 1, ?, ?, ?) RETURNING id""",
            Long.class, invoiceId, description, amount, amount, discount);
    }

    Long membership(Long memberId, Long packageId, String packageType, Long branchId, Long soldBranchId,
            Long invoiceItemId, LocalDate startDate, LocalDate endDate, String status) {
        Integer sessions = "TIME".equals(packageType) ? null : 10;
        return jdbc.queryForObject("""
            INSERT INTO memberships (member_id, package_id, package_type, branch_id, sold_branch_id, invoice_item_id,
                                     start_date, end_date, total_sessions, remaining_sessions, status)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id""",
            Long.class, memberId, packageId, packageType, branchId, soldBranchId, invoiceItemId,
            startDate, endDate, sessions, sessions, status);
    }

    Long ptSession(Long trainerStaffId, Long memberId, Long membershipId, Long branchId,
            LocalDateTime startVn, LocalDateTime endVn, String status, Integer commission,
            LocalDateTime confirmedAtVn) {
        return jdbc.queryForObject("""
            INSERT INTO pt_sessions (trainer_id, member_id, membership_id, branch_id, start_at, end_at, status,
                                     confirmed_at, commission_amount, created_by)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id""",
            Long.class, trainerStaffId, memberId, membershipId, branchId, utc(startVn), utc(endVn), status,
            confirmedAtVn == null ? null : utc(confirmedAtVn), commission, managerCn01User);
    }

    Long room(Long branchId, String name, int capacity) {
        return jdbc.queryForObject("""
            INSERT INTO rooms (branch_id, name, type, capacity, status)
            VALUES (?, ?, 'STUDIO', ?, 'ACTIVE') RETURNING id""",
            Long.class, branchId, name, capacity);
    }

    Long classType(String name) {
        return jdbc.queryForObject("""
            INSERT INTO class_types (name, status) VALUES (?, 'ACTIVE') RETURNING id""",
            Long.class, name);
    }

    Long classSchedule(Long branchId, Long classTypeId, Long trainerStaffId, Long roomId, int capacity) {
        return jdbc.queryForObject("""
            INSERT INTO class_schedules (branch_id, class_type_id, trainer_id, room_id, day_of_week,
                                         start_time, end_time, capacity, valid_from, status)
            VALUES (?, ?, ?, ?, 1, '08:00', '09:00', ?, '2026-01-01', 'ACTIVE') RETURNING id""",
            Long.class, branchId, classTypeId, trainerStaffId, roomId, capacity);
    }

    Long classSession(Long scheduleId, Long classTypeId, Long branchId, Long trainerStaffId, Long roomId,
            LocalDate occurrenceDate, LocalDateTime startVn, LocalDateTime endVn, int capacity, String status) {
        return jdbc.queryForObject("""
            INSERT INTO class_sessions (class_schedule_id, class_type_id, branch_id, trainer_id, room_id,
                                        occurrence_date, start_at, end_at, capacity, status)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id""",
            Long.class, scheduleId, classTypeId, branchId, trainerStaffId, roomId,
            occurrenceDate, utc(startVn), utc(endVn), capacity, status);
    }

    void classBooking(Long sessionId, Long memberId, String status) {
        if ("CANCELLED".equals(status)) {
            jdbc.update("""
                INSERT INTO class_bookings (class_session_id, member_id, created_by, status, cancelled_at, cancel_reason)
                VALUES (?, ?, ?, 'CANCELLED', now(), 'BY_MEMBER')""",
                sessionId, memberId, receptionistCn01User);
        } else {
            jdbc.update("""
                INSERT INTO class_bookings (class_session_id, member_id, created_by, status, booked_at)
                VALUES (?, ?, ?, ?, now())""",
                sessionId, memberId, receptionistCn01User, status);
        }
    }

    RequestPostProcessor managerCn01() {
        return sale.bearer(managerCn01User, UserRole.BRANCH_MANAGER);
    }

    RequestPostProcessor owner() {
        return sale.bearer(ownerUser, UserRole.SUPER_ADMIN);
    }

    RequestPostProcessor receptionist() {
        return sale.bearer(receptionistCn01User, UserRole.RECEPTIONIST);
    }

    RequestPostProcessor trainer() {
        return sale.bearer(trainerUser, UserRole.TRAINER);
    }

    RequestPostProcessor memberRole() {
        return sale.bearer(memberUser, UserRole.MEMBER);
    }

    static OffsetDateTime utc(LocalDateTime vn) {
        return vn.atZone(VnTime.ZONE).toOffsetDateTime().withOffsetSameInstant(ZoneOffset.UTC);
    }
}
