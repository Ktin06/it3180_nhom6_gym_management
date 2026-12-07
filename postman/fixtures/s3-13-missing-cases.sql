\set ON_ERROR_STOP on
\encoding UTF8

-- Nạp sau Flyway trên database local dành riêng cho QA. Mỗi lần tạo bộ dữ liệu mới.
BEGIN;
SET LOCAL TIME ZONE 'Asia/Ho_Chi_Minh';

WITH clock AS (
    SELECT CURRENT_DATE::timestamptz AS day_start,
           CURRENT_DATE::timestamptz + LEAST(interval '6 hours', (now() - CURRENT_DATE::timestamptz) / 2) AS starts
), fixture AS (
    SELECT b.id AS branch_id, l.id AS receptionist_id, s.id AS trainer_id,
           r.id AS room_id, c.id AS class_type_id, u.password_hash,
           t.day_start, t.starts,
           LEAST(interval '1 hour', (now() - t.starts) / 7) AS slot
    FROM branches b
    JOIN users l ON l.email = 'receptionist@example.com'
    JOIN users u ON u.email = 'member1@example.com'
    JOIN staff s ON s.branch_id = b.id AND s.staff_code = 'PT999001'
    JOIN rooms r ON r.branch_id = b.id AND r.name = 'Studio Yoga'
    JOIN class_types c ON c.name = 'Yoga Cơ bản'
    CROSS JOIN clock t
    WHERE b.code = 'CN01'
), reset_account AS (
    INSERT INTO users (email, password_hash, role)
    SELECT 's313-reset-' || gen_random_uuid() || '@example.com', password_hash, 'MEMBER'
    FROM fixture
    RETURNING email
), member_codes AS (
    SELECT name, lpad(nextval('member_code_seq')::text, 6, '0') AS serial
    FROM (VALUES ('QA S3-13 điểm danh'), ('QA S3-13 bị khóa đặt lớp'), ('QA S3-13 buổi PT')) v(name)
), qa_members AS (
    INSERT INTO members (home_branch_id, member_code, full_name, phone, booking_locked_until, created_by)
    SELECT f.branch_id, 'HV' || mc.serial, mc.name, '0907' || mc.serial,
           CASE WHEN mc.name = 'QA S3-13 bị khóa đặt lớp' THEN now() + interval '2 days' END,
           f.receptionist_id
    FROM fixture f CROSS JOIN member_codes mc
    RETURNING id, full_name, booking_locked_until
), time_memberships AS (
    INSERT INTO memberships (member_id, package_id, package_type, branch_id, sold_branch_id, start_date, end_date, status)
    SELECT m.id, p.id, p.type, p.branch_id, f.branch_id, CURRENT_DATE - 1, CURRENT_DATE + p.duration_days - 2, 'ACTIVE'
    FROM qa_members m
    CROSS JOIN fixture f
    JOIN packages p ON p.code = 'TIME_1M'
    WHERE m.full_name IN ('QA S3-13 điểm danh', 'QA S3-13 bị khóa đặt lớp')
    RETURNING member_id
), qa_schedule AS (
    INSERT INTO class_schedules (branch_id, class_type_id, trainer_id, room_id, day_of_week,
                                 start_time, end_time, capacity, valid_from, valid_to, status)
    SELECT branch_id, class_type_id, trainer_id, room_id, extract(isodow FROM CURRENT_DATE),
           starts::time, (starts + slot)::time, 10, CURRENT_DATE, CURRENT_DATE, 'INACTIVE'
    FROM fixture
    RETURNING id, branch_id, class_type_id, trainer_id, room_id, capacity
), qa_class AS (
    INSERT INTO class_sessions (class_schedule_id, branch_id, class_type_id, trainer_id, room_id,
                                occurrence_date, start_at, end_at, capacity)
    SELECT q.id, q.branch_id, q.class_type_id, q.trainer_id, q.room_id,
           CURRENT_DATE, f.starts, f.starts + f.slot, q.capacity
    FROM qa_schedule q CROSS JOIN fixture f
    RETURNING id
), qa_booking AS (
    INSERT INTO class_bookings (class_session_id, member_id, created_by, status, booked_at, created_at)
    SELECT c.id, m.id, f.receptionist_id, 'BOOKED', f.day_start - interval '1 day', f.day_start - interval '1 day'
    FROM qa_class c CROSS JOIN fixture f
    JOIN qa_members m ON m.full_name = 'QA S3-13 điểm danh'
    JOIN time_memberships ms ON ms.member_id = m.id
    RETURNING id, class_session_id, updated_at
), pt_invoice AS (
    INSERT INTO invoices (code, branch_id, member_id, created_by, source, subtotal, total, status, paid_at, created_at)
    SELECT 'HD' || lpad(nextval('invoice_code_seq')::text, 6, '0'),
           f.branch_id, m.id, f.receptionist_id, 'COUNTER', p.price, p.price, 'PAID',
           f.day_start - interval '2 days', f.day_start - interval '2 days'
    FROM fixture f
    JOIN qa_members m ON m.full_name = 'QA S3-13 buổi PT'
    JOIN packages p ON p.code = 'PT_10'
    RETURNING id, member_id, branch_id, total, paid_at, created_by
), pt_payment AS (
    INSERT INTO payments (invoice_id, method, amount, status, received_by, paid_at)
    SELECT id, 'CASH', total, 'CONFIRMED', created_by, paid_at FROM pt_invoice
), pt_item AS (
    INSERT INTO invoice_items (invoice_id, item_type, package_id, description, unit_price, amount)
    SELECT i.id, 'PACKAGE', p.id, p.name, i.total, i.total
    FROM pt_invoice i JOIN packages p ON p.code = 'PT_10'
    RETURNING id, invoice_id, package_id
), pt_membership AS (
    INSERT INTO memberships (member_id, package_id, package_type, branch_id, sold_branch_id, invoice_item_id,
                             start_date, end_date, total_sessions, remaining_sessions, status)
    SELECT i.member_id, p.id, p.type, p.branch_id, i.branch_id, it.id,
           i.paid_at::date, i.paid_at::date + p.duration_days - 1, p.session_count, p.session_count, 'ACTIVE'
    FROM pt_invoice i
    JOIN pt_item it ON it.invoice_id = i.id
    JOIN packages p ON p.id = it.package_id
    RETURNING id, member_id, sold_branch_id
), qa_pt_sessions AS (
    INSERT INTO pt_sessions (trainer_id, member_id, membership_id, branch_id, start_at, end_at, status, created_by, note)
    SELECT f.trainer_id, m.member_id, m.id, m.sold_branch_id, v.starts, v.ends, 'BOOKED', f.receptionist_id, v.note
    FROM pt_membership m CROSS JOIN fixture f
    CROSS JOIN LATERAL (VALUES
        ('S3-13 confirm', f.starts + f.slot * 2, f.starts + f.slot * 3),
        ('S3-13 no-show', f.starts + f.slot * 4, f.starts + f.slot * 5),
        ('S3-13 late', f.day_start - interval '14 hours', f.day_start - interval '13 hours')
    ) v(note, starts, ends)
    RETURNING id, note
)
SELECT jsonb_build_object(
    'resetEmail', a.email,
    'attendanceSessionId', cb.class_session_id,
    'attendanceBookingId', cb.id,
    'attendanceUpdatedAt', cb.updated_at,
    'lockedMemberId', m.id,
    'pastPtSessionId', done.id,
    'noShowPtSessionId', noshow.id,
    'lateSessionId', late.id
) AS fixture_json
FROM reset_account a
CROSS JOIN qa_booking cb
JOIN qa_members m ON m.booking_locked_until IS NOT NULL
JOIN qa_pt_sessions done ON done.note = 'S3-13 confirm'
JOIN qa_pt_sessions noshow ON noshow.note = 'S3-13 no-show'
JOIN qa_pt_sessions late ON late.note = 'S3-13 late'
\gset

COMMIT;
\echo :fixture_json
