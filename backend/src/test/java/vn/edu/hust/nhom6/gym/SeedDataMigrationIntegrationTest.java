package vn.edu.hust.nhom6.gym;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * Kiểm thử tích hợp chạy Flyway với cả {@code db/migration} và {@code db/seed} trên một
 * {@link PostgreSQLContainer} riêng biệt (S2-29.1, Issue #209; quy tắc 5 của {@code db/seed/README.md}).
 */
class SeedDataMigrationIntegrationTest {

    private static final String DUMMY_BCRYPT_HASH =
        "$2y$10$7EqJtq98hPqEX7fNZaFWoOHi6rS8nY7bK5vX1pZ3qW9mL2cR4tY6u";

    @Test
    @DisplayName("Chạy Flyway với db/migration và db/seed trên database riêng thành công, chạy lần hai số dòng không đổi")
    void chayFlywayKemSeedHaiLanKhongLoiVaKhongSinhDongTrung() {
        try (PostgreSQLContainer postgres = new PostgreSQLContainer(DockerImageName.parse("postgres:16"))) {
            postgres.start();

            DriverManagerDataSource dataSource = new DriverManagerDataSource(
                postgres.getJdbcUrl(),
                postgres.getUsername(),
                postgres.getPassword()
            );
            JdbcTemplate jdbc = new JdbcTemplate(dataSource);

            Flyway flyway = Flyway.configure()
                .dataSource(dataSource)
                .locations("classpath:db/migration", "classpath:db/seed")
                .placeholders(Map.of("seed_password_hash", DUMMY_BCRYPT_HASH))
                .load();

            flyway.migrate();

            assertAcceptanceFixtures(jdbc);
            assertSeedCounts(jdbc);

            var invoiceIds = jdbc.queryForList(
                "SELECT id FROM invoices WHERE code BETWEEN 'HD998001' AND 'HD998006' ORDER BY code", Long.class);
            assertThat(invoiceIds).hasSize(6);
            jdbc.update("""
                UPDATE invoices i SET code = v.old_code FROM (VALUES
                    ('HD998001','S3-CN01-10'), ('HD998002','S3-CN02-10'),
                    ('HD998003','S3-CN01-11'), ('HD998004','S3-CN02-11'),
                    ('HD998005','S3-CN01-12'), ('HD998006','S3-CN02-12')
                ) v(new_code,old_code) WHERE i.code=v.new_code
                """);
            // R__04 đã nạp trước R__06: gói còn hạn nhưng ngày bảo lưu cũ đã qua.
            jdbc.update("""
                UPDATE memberships ms SET start_date=ms.start_date-10, end_date=ms.end_date-10
                FROM invoice_items it JOIN invoices i ON i.id=it.invoice_id
                WHERE i.code='HD999002' AND ms.invoice_item_id=it.id
                """);
            jdbc.update("""
                UPDATE membership_freezes f SET requested_by=m.user_id,
                    from_date=ms.start_date+7, to_date=ms.start_date+13
                FROM memberships ms JOIN members m ON m.id=ms.member_id WHERE f.membership_id=ms.id
                """);
            // Tái tạo đúng dấu hiệu chấm công của R__06 cũ trên database staging.
            jdbc.update("""
                UPDATE attendances a SET status='ON_TIME', check_in_at=s.start_at, check_out_at=s.end_at,
                    updated_at=a.created_at FROM shifts s WHERE s.id=a.shift_id AND a.status='ABSENT'
                """);
            // Buộc Flyway chạy lại toàn bộ các file R__ bằng cách xóa lịch sử của các repeatable migration
            jdbc.update("DELETE FROM flyway_schema_history WHERE version IS NULL");
            flyway.migrate();

            assertSeedCounts(jdbc);
            assertThat(jdbc.queryForList(
                "SELECT id FROM invoices WHERE code BETWEEN 'HD998001' AND 'HD998006' ORDER BY code", Long.class))
                .isEqualTo(invoiceIds);
        }
    }

    private void assertAcceptanceFixtures(JdbcTemplate jdbc) {
        assertThat(count(jdbc, """
            SELECT count(*) FROM invoices
            WHERE code='HD997373' AND created_at=paid_at
              AND (paid_at AT TIME ZONE 'Asia/Ho_Chi_Minh') =
                  (now() AT TIME ZONE 'Asia/Ho_Chi_Minh')::date - 1 + TIME '07:00'
            """)).isOne();
        assertThat(count(jdbc, """
            SELECT count(*) FROM staff s JOIN branches b ON b.id=s.branch_id JOIN users u ON u.id=s.user_id
            WHERE b.code='CN01' AND u.role='BRANCH_MANAGER' AND u.status='ACTIVE'
              AND u.email IN ('manager@example.com','manager.qa374@example.com')
            """)).isEqualTo(2);
        assertThat(count(jdbc, """
            SELECT count(*) FROM class_sessions cs JOIN branches b ON b.id=cs.branch_id
            JOIN staff s ON s.id=cs.trainer_id JOIN rooms r ON r.id=cs.room_id
            WHERE b.code='CN02' AND s.staff_code='PT997373' AND r.name='Studio QA 374'
              AND cs.occurrence_date BETWEEN (now() AT TIME ZONE 'Asia/Ho_Chi_Minh')::date+1
                                         AND (now() AT TIME ZONE 'Asia/Ho_Chi_Minh')::date+7
            """)).isOne();
        assertThat(count(jdbc, """
            SELECT count(*) FROM memberships ms JOIN members m ON m.id=ms.member_id
            JOIN invoice_items it ON it.id=ms.invoice_item_id JOIN invoices i ON i.id=it.invoice_id
            WHERE ms.status='ACTIVE' AND i.status='PAID' AND ms.package_type='TIME' AND (
               (m.member_code='HV997371' AND ms.branch_id IS NULL) OR
               (m.member_code='HV997372' AND ms.branch_id=m.home_branch_id) OR
               (m.member_code='HV997374' AND i.code='HD997374' AND NOT EXISTS
                   (SELECT 1 FROM checkins c WHERE c.membership_id=ms.id)))
            """)).isEqualTo(3);

        jdbc.execute("CALL prepare_s3_50_pt()");
        assertThat(count(jdbc, """
            SELECT count(*) FROM pt_sessions ps JOIN memberships ms ON ms.id=ps.membership_id
            JOIN members m ON m.id=ms.member_id JOIN staff s ON s.id=ps.trainer_id
            WHERE ps.status='BOOKED' AND m.member_code='HV997373' AND s.staff_code='PT997371'
              AND (ps.start_at AT TIME ZONE 'Asia/Ho_Chi_Minh')::date BETWEEN ms.start_date AND ms.end_date
            """)).isEqualTo(5);
        jdbc.update("UPDATE pt_sessions SET status='NO_SHOW' WHERE note='QA374 Anh Tú - ghi vắng'");
        jdbc.execute("CALL prepare_s3_50_pt()");
        assertThat(count(jdbc, """
            SELECT count(*) FROM pt_sessions WHERE note='QA374 Anh Tú - ghi vắng' AND status='NO_SHOW'
            """)).isOne();
    }

    private void assertSeedCounts(JdbcTemplate jdbc) {
        assertThat(count(jdbc, "SELECT COUNT(*) FROM branches WHERE code IN ('CN01', 'CN02')"))
            .as("Đủ 2 chi nhánh CN01 và CN02")
            .isEqualTo(2);

        assertThat(count(jdbc, "SELECT COUNT(*) FROM users WHERE email IN ('manager2@example.com', 'receptionist2@example.com', 'member3@example.com')"))
            .as("Đủ tài khoản mẫu bổ sung cho CN02")
            .isEqualTo(3);

        assertThat(count(jdbc, "SELECT COUNT(*) FROM staff WHERE staff_code IN ('NV999001', 'NV999002', 'PT999001', 'PT999002', 'NV999003', 'NV999004')"))
            .as("Đủ 6 nhân viên mẫu ở CN01 và CN02")
            .isEqualTo(6);

        assertThat(count(jdbc, "SELECT COUNT(*) FROM members WHERE member_code BETWEEN 'HV999001' AND 'HV999012'"))
            .as("Đủ 12 hội viên mẫu HV999001..HV999012")
            .isEqualTo(12);

        assertThat(count(jdbc, "SELECT COUNT(*) FROM memberships"))
            .as("Gói tập mẫu, gồm 4 gói riêng cho #374")
            .isEqualTo(23);
        assertThat(count(jdbc, "SELECT COUNT(*) FROM memberships WHERE status = 'ACTIVE'"))
            .isEqualTo(21);
        assertThat(count(jdbc, "SELECT COUNT(*) FROM memberships WHERE status = 'UPCOMING'"))
            .isEqualTo(1);
        assertThat(count(jdbc, "SELECT COUNT(*) FROM memberships WHERE status = 'PENDING'"))
            .isEqualTo(1);
        // ERD: memberships.branch_id chép từ packages.branch_id (rỗng = gói toàn chuỗi). Lệch thì bán gói cùng
        // loại không thấy gói đang có: không nối tiếp ngày, không chặn gói chờ trùng (BR-F3-11), hai gói ACTIVE.
        assertThat(count(jdbc, "SELECT COUNT(*) FROM memberships ms JOIN packages p ON p.id = ms.package_id "
                + "WHERE ms.branch_id IS DISTINCT FROM p.branch_id"))
            .as("Phạm vi chi nhánh của gói mẫu khớp gói danh mục (memberships.branch_id = packages.branch_id)")
            .isZero();

        assertThat(count(jdbc, "SELECT COUNT(*) FROM invoices"))
            .as("Tổng số hóa đơn gồm 4 hóa đơn #374")
            .isEqualTo(22);
        assertThat(count(jdbc, "SELECT COUNT(*) FROM invoices WHERE status = 'PAID'"))
            .isEqualTo(21);
        assertThat(count(jdbc, "SELECT COUNT(*) FROM invoices WHERE status = 'PENDING' AND source = 'COUNTER'"))
            .isEqualTo(1);

        assertThat(count(jdbc, "SELECT COUNT(*) FROM invoice_items"))
            .isEqualTo(23);

        assertThat(count(jdbc, "SELECT COUNT(*) FROM payments WHERE status = 'CONFIRMED'"))
            .isEqualTo(21);

        assertThat(count(jdbc, "SELECT COUNT(DISTINCT day_of_week) FROM trainer_availabilities a JOIN staff s ON s.id = a.trainer_id WHERE s.staff_code = 'PT999001'"))
            .as("PT999001 có lịch rảnh đủ 7 ngày trong tuần")
            .isEqualTo(7);
        assertThat(count(jdbc, "SELECT COUNT(DISTINCT day_of_week) FROM trainer_availabilities a JOIN staff s ON s.id = a.trainer_id WHERE s.staff_code = 'PT999002'"))
            .as("PT999002 có lịch rảnh đủ 7 ngày trong tuần")
            .isEqualTo(7);
        assertThat(count(jdbc, "SELECT COUNT(*) FROM trainer_availabilities"))
            .as("Lịch rảnh của HLV mẫu và HLV QA 374")
            .isEqualTo(24);

        assertThat(count(jdbc, "SELECT COUNT(*) FROM pt_sessions")).isEqualTo(11);
        assertThat(count(jdbc, "SELECT COUNT(*) FROM workout_logs")).isEqualTo(2);
        assertThat(count(jdbc, """
            SELECT count(*) FROM users u JOIN members m ON m.user_id=u.id
            WHERE m.member_code='HV998001' AND u.email='an.f19@example.com' AND u.role='MEMBER' AND u.status='ACTIVE'
            """)).isOne();
        assertThat(count(jdbc, """
            SELECT count(*) FROM (
                SELECT m.member_code FROM members m JOIN checkins c ON c.member_id=m.id
                WHERE m.member_code IN ('HV998001','HV998003')
                GROUP BY m.member_code HAVING count(*)=63 AND count(DISTINCT c.checkin_date)=63
                  AND max(c.checkin_date)=(now() AT TIME ZONE 'Asia/Ho_Chi_Minh')::date-1
                  AND max(c.checkin_date)-min(c.checkin_date)=62
            ) daily
            """)).isEqualTo(2);
        assertThat(count(jdbc, """
            SELECT count(*) FROM checkins c JOIN members m ON m.id=c.member_id
            WHERE m.member_code='HV998004' AND extract(day FROM c.checkin_date) IN (1,14,15)
            """)).isZero();
        // Dùng tháng trước để kiểm tra đủ thứ hạng kể cả khi nạp seed ngày đầu tháng.
        assertThat(jdbc.queryForList("""
            SELECT rank() OVER (ORDER BY count(DISTINCT c.checkin_date) DESC)
            FROM members m JOIN checkins c ON c.member_id=m.id JOIN branches b ON b.id=c.branch_id
            WHERE b.code='CN01' AND m.member_code BETWEEN 'HV998001' AND 'HV998006'
              AND c.checkin_date >= date_trunc('month',now() AT TIME ZONE 'Asia/Ho_Chi_Minh')-interval '1 month'
              AND c.checkin_date < date_trunc('month',now() AT TIME ZONE 'Asia/Ho_Chi_Minh')
            GROUP BY m.id ORDER BY 1
            """, Long.class)).containsExactly(1L,1L,3L,4L,5L);
        assertThat(count(jdbc, """
            SELECT count(*) FROM checkins c JOIN members m ON m.id=c.member_id
            JOIN memberships ms ON ms.id=c.membership_id
            WHERE m.member_code BETWEEN 'HV998001' AND 'HV998006'
              AND c.checkin_date NOT BETWEEN ms.start_date AND ms.end_date
            """)).isZero();
        assertThat(count(jdbc, "SELECT COUNT(*) FROM shifts WHERE start_at >= '2026-12-01 00:00+07' AND start_at < '2027-01-01 00:00+07'")).isEqualTo(10);
        assertThat(count(jdbc, "SELECT COUNT(*) FROM attendances")).isEqualTo(8);
        assertThat(count(jdbc, """
            SELECT COUNT(*) FROM shifts sh JOIN staff s ON s.id = sh.staff_id
            WHERE s.staff_code = 'NV999002' AND sh.start_at = '2026-11-18 08:00+07'
              AND sh.deleted_at = '2026-11-17 17:00+07'
            """)).as("F13 có đúng một ca mẫu đã bỏ trước giờ bắt đầu").isEqualTo(1);
        assertThat(count(jdbc, "SELECT COUNT(*) FROM badges WHERE status = 'ACTIVE'"))
            .as("F19 giữ đủ bảy huy hiệu ACTIVE từ migration").isEqualTo(7);
        assertThat(count(jdbc, """
            SELECT COUNT(*) FROM member_badges mb
            JOIN badges b ON b.id = mb.badge_id
            JOIN members m ON m.id = mb.member_id
            WHERE b.code = 'BADGE_DEMO_DAYS_014' AND b.status = 'INACTIVE'
              AND m.member_code = 'HV998001'
            """)).as("F19 có đúng một lần cấp huy hiệu mẫu đã ngừng dùng cho An").isEqualTo(1);
        assertThat(jdbc.queryForList("""
            SELECT a.status FROM attendances a JOIN shifts s ON s.id=a.shift_id
            WHERE s.start_at >= '2026-11-01 00:00+07' AND s.start_at < '2026-12-01 00:00+07'
              AND ((a.status='ABSENT' AND a.check_in_at IS NULL AND a.check_out_at IS NULL)
                OR (a.status='LATE' AND a.check_in_at BETWEEN s.start_at+interval '1 minute' AND s.end_at AND a.check_out_at IS NULL)
                OR (a.status='EARLY_LEAVE' AND a.check_out_at BETWEEN s.start_at AND s.end_at-interval '1 minute' AND a.check_in_at IS NULL))
            """, String.class)).containsExactlyInAnyOrder("ABSENT", "LATE", "EARLY_LEAVE");
        assertThat(count(jdbc, """
            SELECT count(*) FROM stock_movements sm JOIN invoices i ON i.id=sm.invoice_id
            JOIN invoice_items it ON it.invoice_id=i.id AND it.product_id=sm.product_id
            WHERE sm.type='OUT' AND i.status='PAID' AND sm.quantity=it.quantity AND sm.branch_id=i.branch_id
            """)).isEqualTo(4);
        assertThat(count(jdbc, """
            SELECT count(*) FROM inventories inv JOIN products p ON p.id=inv.product_id
            WHERE p.sku='SP01' AND inv.quantity=(SELECT sum(CASE WHEN sm.type='OUT' THEN -sm.quantity ELSE sm.quantity END)
                FROM stock_movements sm WHERE sm.branch_id=inv.branch_id AND sm.product_id=inv.product_id)
            """)).isEqualTo(2);
        assertThat(count(jdbc, """
            SELECT count(*) FROM promotions p LEFT JOIN branches b ON b.id=p.branch_id
            WHERE (p.code='GIAM50K' AND p.branch_id IS NULL AND type='FIXED' AND value=50000)
               OR (p.code='CUOIDONG' AND usage_limit=1 AND used_count=0)
               OR (p.code='HETLUOT' AND used_count=usage_limit)
               OR (p.code='CN2' AND b.code='CN02') OR (p.code='NGUNG' AND p.status='INACTIVE')
               OR (p.code='HETHAN' AND end_at<now())
               OR (p.code='HE2026' AND value=10 AND max_discount=150000 AND min_amount=500000)
            """)).isEqualTo(7);
        assertBranchPackagesAndInventory(jdbc);
        assertThat(count(jdbc, "SELECT COUNT(*) FROM equipment")).isEqualTo(12);
        assertThat(count(jdbc, "SELECT COUNT(*) FROM maintenance_logs")).isEqualTo(5);
        assertThat(count(jdbc, "SELECT COUNT(*) FROM membership_freezes")).isEqualTo(1);
        assertThat(count(jdbc, """
            SELECT count(*) FROM membership_freezes f JOIN memberships ms ON ms.id=f.membership_id
            JOIN invoice_items it ON it.id=ms.invoice_item_id JOIN invoices i ON i.id=it.invoice_id
            JOIN users u ON u.id=f.requested_by
            WHERE i.code='HD999002' AND f.requested_by=i.created_by AND u.role='RECEPTIONIST'
              AND f.status='PENDING' AND f.to_date=f.from_date+6
              AND f.from_date BETWEEN (now() AT TIME ZONE 'Asia/Ho_Chi_Minh')::date AND ms.end_date
            """)).isOne();

        assertThat(count(jdbc, "SELECT COUNT(*) FROM class_sessions"))
            .as("Một buổi lớp QA ở CN02").isOne();
        assertThat(count(jdbc, "SELECT COUNT(*) FROM checkins c JOIN members m ON m.id = c.member_id "
                + "WHERE m.member_code = 'HV999001'"))
            .as("R__05 tạo 1 lượt check-in mẫu cho HV999001 (gói TIME toàn chuỗi)")
            .isEqualTo(1);
        assertThat(count(jdbc, "SELECT COUNT(*) FROM class_bookings"))
            .as("Không tạo class_bookings trong seed")
            .isZero();
        assertThat(count(jdbc, "SELECT COUNT(*) FROM system_configs WHERE branch_id IS NULL AND config_key IN ('BANK_ID', 'BANK_ACCOUNT_NO', 'BANK_ACCOUNT_NAME')"))
            .as("Đủ 3 khóa BANK_* toàn chuỗi trong seed R__04 (G2, S2-09.2)")
            .isEqualTo(3);
    }

    private void assertBranchPackagesAndInventory(JdbcTemplate jdbc) {
        assertThat(jdbc.queryForList("""
            SELECT p.code FROM packages p JOIN branches b ON b.id = p.branch_id
            WHERE p.code = b.code || '-TIME-30' AND p.type = 'TIME' AND p.status = 'ACTIVE'
              AND p.duration_days = 30 AND p.session_count IS NULL
            """, String.class)).containsExactlyInAnyOrder("CN01-TIME-30", "CN02-TIME-30");
        assertThat(count(jdbc, """
            SELECT count(*) FROM packages WHERE branch_id IS NULL
            AND code IN ('TIME_1M', 'TIME_12M', 'SES_10', 'PT_10')
            """)).isEqualTo(4);
        assertThat(count(jdbc, """
            SELECT count(*) FROM inventories i JOIN branches b ON b.id = i.branch_id WHERE b.code = 'CN01'
            """)).isEqualTo(10);
        assertThat(jdbc.queryForList("""
            SELECT p.sku FROM products p JOIN inventories i ON i.product_id = p.id
            JOIN branches b ON b.id = i.branch_id WHERE b.code = 'CN01'
            AND ((p.status = 'ACTIVE' AND (p.sku, i.quantity, i.min_quantity) IN
                    (('NUOC-SUOI-500', 20, 24), ('GANG-TAY', 5, 2), ('KHAN', 0, 5)))
                 OR (p.sku = 'BANH-PROTEIN' AND p.status = 'INACTIVE' AND i.quantity = 3))
            """, String.class)).containsExactlyInAnyOrder("NUOC-SUOI-500", "GANG-TAY", "KHAN", "BANH-PROTEIN");
        assertThat(count(jdbc, """
            SELECT count(*) FROM stock_movements sm JOIN inventories i
            ON i.branch_id = sm.branch_id AND i.product_id = sm.product_id
            JOIN branches b ON b.id = i.branch_id
            WHERE b.code = 'CN01' AND sm.note = 'Nhập hàng đầu kỳ CN01'
              AND sm.type = 'IN' AND sm.quantity = i.quantity
            """)).isEqualTo(7);
    }

    private int count(JdbcTemplate jdbc, String sql) {
        Integer result = jdbc.queryForObject(sql, Integer.class);
        return result != null ? result : 0;
    }
}
