-- Dữ liệu local/staging riêng cho nghiệm thu #374. Giữ nguyên kết quả của các lần chạy trước.
INSERT INTO users (email, password_hash, role, status)
SELECT email, '${seed_password_hash}', role, status FROM (VALUES
    ('manager.qa374@example.com', 'BRANCH_MANAGER', 'ACTIVE'),
    ('pt.qa374@example.com', 'TRAINER', 'ACTIVE'),
    ('pt.off.qa374@example.com', 'TRAINER', 'DISABLED'),
    ('pt.cn02.qa374@example.com', 'TRAINER', 'ACTIVE'),
    ('cross.qa374@example.com', 'MEMBER', 'ACTIVE'),
    ('local.qa374@example.com', 'MEMBER', 'ACTIVE'),
    ('pt.member.qa374@example.com', 'MEMBER', 'ACTIVE'),
    ('refund.qa374@example.com', 'MEMBER', 'ACTIVE')
) AS qa(email, role, status)
ON CONFLICT (email) DO NOTHING;

INSERT INTO staff (user_id, branch_id, staff_code, full_name, hourly_rate, commission_rate, status)
SELECT u.id, b.id, qa.code, qa.name, qa.rate, qa.commission,
       CASE WHEN qa.code='PT997372' THEN 'INACTIVE' ELSE 'ACTIVE' END FROM (VALUES
    ('manager.qa374@example.com','CN01','NV997374','Quản lý QA 374 CN01',NULL::integer,NULL::numeric),
    ('pt.qa374@example.com','CN01','PT997371','HLV QA 374 CN01',100000,0.10),
    ('pt.off.qa374@example.com','CN01','PT997372','HLV QA 374 đã nghỉ',100000,0.10),
    ('pt.cn02.qa374@example.com','CN02','PT997373','HLV QA 374 CN02',100000,0.10)
) AS qa(email, branch, code, name, rate, commission)
JOIN users u ON u.email = qa.email
JOIN branches b ON b.code = qa.branch
ON CONFLICT (user_id) DO NOTHING;

INSERT INTO trainer_availabilities (trainer_id, branch_id, day_of_week, start_time, end_time)
SELECT s.id, s.branch_id, d, TIME '08:00', TIME '15:00'
FROM staff s CROSS JOIN generate_series(1,7) AS days(d)
WHERE s.staff_code = 'PT997371' AND NOT EXISTS (
    SELECT 1 FROM trainer_availabilities a WHERE a.trainer_id=s.id AND a.day_of_week=d
);

INSERT INTO members (user_id, home_branch_id, member_code, full_name, phone)
SELECT u.id, b.id, qa.code, qa.name, qa.phone FROM (VALUES
    ('cross.qa374@example.com','HV997371','Hội viên QA 374 toàn chuỗi','0909374001'),
    ('local.qa374@example.com','HV997372','Hội viên QA 374 riêng CN01','0909374002'),
    ('pt.member.qa374@example.com','HV997373','Học viên PT QA 374','0909374003'),
    ('refund.qa374@example.com','HV997374','Hội viên QA 374 hoàn tiền','0909374004')
) AS qa(email, code, name, phone)
JOIN users u ON u.email=qa.email JOIN branches b ON b.code='CN01'
ON CONFLICT (member_code) DO NOTHING;

-- Cùng giao dịch Flyway. Chỉ tạo chi tiết, thanh toán và gói cho hóa đơn vừa thêm.
WITH sale_times AS (
    SELECT now() AS loaded_at,
           (((now() AT TIME ZONE 'Asia/Ho_Chi_Minh')::date-1) + TIME '07:00')
               AT TIME ZONE 'Asia/Ho_Chi_Minh' AS pt_paid_at
), sales AS (
    SELECT qa.invoice, m.id AS member_id, m.home_branch_id AS branch_id, u.id AS cashier,
           p.id AS package_id, p.name, p.type, p.branch_id AS scope, p.duration_days, p.session_count, p.price,
           CASE WHEN p.type='PT' THEN t.pt_paid_at ELSE t.loaded_at END AS sale_at
    FROM (VALUES
        ('HD997371','HV997371','TIME_1M'), ('HD997372','HV997372','CN01-TIME-30'),
        ('HD997373','HV997373','PT_10'),   ('HD997374','HV997374','TIME_1M')
    ) AS qa(invoice, member, package)
    JOIN members m ON m.member_code=qa.member JOIN packages p ON p.code=qa.package
    JOIN users u ON u.email='receptionist@example.com'
    CROSS JOIN sale_times t
), sold AS (
    INSERT INTO invoices (code,branch_id,member_id,created_by,source,subtotal,discount,total,status,paid_at,created_at)
    SELECT invoice,branch_id,member_id,cashier,'COUNTER',price,0,price,'PAID',sale_at,sale_at
    FROM sales
    ON CONFLICT (code) DO NOTHING
    RETURNING id, code, total, created_by, paid_at
), receipts AS (
    INSERT INTO payments (invoice_id,method,amount,status,received_by,paid_at)
    SELECT id,'CASH',total,'CONFIRMED',created_by,paid_at FROM sold
), items AS (
    INSERT INTO invoice_items (invoice_id,item_type,package_id,description,quantity,unit_price,amount,discount_amount)
    SELECT i.id,'PACKAGE',s.package_id,s.name,1,s.price,s.price,0
    FROM sold i JOIN sales s ON s.invoice=i.code RETURNING id, invoice_id
)
INSERT INTO memberships (member_id,package_id,package_type,branch_id,sold_branch_id,invoice_item_id,
                         start_date,end_date,total_sessions,remaining_sessions,status)
SELECT s.member_id,s.package_id,s.type,s.scope,s.branch_id,it.id,
       (i.paid_at AT TIME ZONE 'Asia/Ho_Chi_Minh')::date,
       (i.paid_at AT TIME ZONE 'Asia/Ho_Chi_Minh')::date+s.duration_days-1,
       s.session_count,s.session_count,'ACTIVE'
FROM sold i JOIN items it ON it.invoice_id=i.id JOIN sales s ON s.invoice=i.code;

INSERT INTO rooms (branch_id,name,type,capacity)
SELECT id,'Studio QA 374','STUDIO',12 FROM branches WHERE code='CN02'
ON CONFLICT (branch_id,name) DO NOTHING;

INSERT INTO class_schedules (branch_id,class_type_id,trainer_id,room_id,day_of_week,start_time,end_time,
                             capacity,valid_from,status)
SELECT b.id,c.id,s.id,r.id,1,TIME '18:00',TIME '19:00',12,
       (now() AT TIME ZONE 'Asia/Ho_Chi_Minh')::date,'ACTIVE'
FROM branches b JOIN rooms r ON r.branch_id=b.id AND r.name='Studio QA 374'
JOIN staff s ON s.staff_code='PT997373' JOIN class_types c ON c.name='Yoga Cơ bản'
WHERE b.code='CN02' AND NOT EXISTS (
    SELECT 1 FROM class_schedules cs WHERE cs.room_id=r.id AND cs.trainer_id=s.id AND cs.day_of_week=1
);

-- Tạo buổi thứ Hai sắp tới ngay lần nạp đầu. Các tuần tiếp theo dùng tác vụ sinh buổi F8.
WITH next_monday AS (
    SELECT today + (8-extract(isodow FROM today)::integer) AS day
    FROM (SELECT (now() AT TIME ZONE 'Asia/Ho_Chi_Minh')::date AS today) vn
)
INSERT INTO class_sessions (class_schedule_id,class_type_id,branch_id,trainer_id,room_id,occurrence_date,start_at,end_at,capacity)
SELECT cs.id,cs.class_type_id,cs.branch_id,cs.trainer_id,cs.room_id,n.day,
       (n.day+cs.start_time) AT TIME ZONE 'Asia/Ho_Chi_Minh',
       (n.day+cs.end_time) AT TIME ZONE 'Asia/Ho_Chi_Minh',cs.capacity
FROM class_schedules cs JOIN rooms r ON r.id=cs.room_id JOIN staff s ON s.id=cs.trainer_id
CROSS JOIN next_monday n
WHERE r.name='Studio QA 374' AND s.staff_code='PT997373' AND cs.status='ACTIVE'
  AND cs.day_of_week=1 AND n.day BETWEEN cs.valid_from AND COALESCE(cs.valid_to,n.day)
ON CONFLICT (class_schedule_id,occurrence_date) DO NOTHING;

-- Chạy theo ngày nghiệm thu. Mỗi người có hai buổi riêng, giữ nguyên mọi kết quả đã ghi.
CREATE OR REPLACE PROCEDURE prepare_s3_50_pt()
LANGUAGE plpgsql AS $$
DECLARE
    today date := (now() AT TIME ZONE 'Asia/Ho_Chi_Minh')::date;
    trainer staff%ROWTYPE;
    member members%ROWTYPE;
    pack memberships%ROWTYPE;
BEGIN
    SELECT * INTO STRICT trainer FROM staff WHERE staff_code='PT997371' AND status='ACTIVE' FOR UPDATE;
    SELECT * INTO STRICT member FROM members WHERE member_code='HV997373';
    SELECT * INTO STRICT pack FROM memberships WHERE member_id=member.id AND package_type='PT'
        AND status='ACTIVE' AND today BETWEEN start_date AND end_date FOR UPDATE;

    INSERT INTO pt_sessions (trainer_id,member_id,membership_id,branch_id,start_at,end_at,created_by,note)
    SELECT trainer.id,member.id,pack.id,trainer.branch_id,slot,slot+interval '1 hour',member.user_id,label
    FROM (VALUES
        (today-1, TIME '13:00','QA374 Bảo - quá hạn'),
        (today, TIME '08:00','QA374 Đức Việt - xác nhận'), (today, TIME '09:00','QA374 Đức Việt - ghi vắng'),
        (today, TIME '10:00','QA374 Anh Tú - xác nhận'), (today, TIME '11:00','QA374 Anh Tú - ghi vắng')
    ) qa(day,starts,label)
    CROSS JOIN LATERAL (SELECT (qa.day+qa.starts) AT TIME ZONE 'Asia/Ho_Chi_Minh' AS slot) t
    WHERE qa.day BETWEEN pack.start_date AND pack.end_date AND NOT EXISTS (
        SELECT 1 FROM pt_sessions ps WHERE (ps.trainer_id=trainer.id OR ps.member_id=member.id)
          AND ps.start_at < slot+interval '1 hour' AND ps.end_at > slot
    );
    IF (SELECT count(*) FROM pt_sessions WHERE membership_id=pack.id AND status='BOOKED') > pack.remaining_sessions THEN
        RAISE EXCEPTION 'QA374: gói PT thiếu buổi trống. Xử lý các buổi cũ hoặc chuẩn bị gói PT đủ lượt.';
    END IF;
END;
$$;

-- Chuẩn bị lượt đầu khi nạp seed. Những ngày sau nhóm chủ động chọn lúc chạy lại.
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pt_sessions WHERE note LIKE 'QA374 %') THEN
        CALL prepare_s3_50_pt();
    END IF;
END;
$$;
