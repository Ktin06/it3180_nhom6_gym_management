-- Sprint 3 (2026): dùng mốc cố định để lần chạy sau vẫn tái hiện cùng kỳ báo cáo.
SET LOCAL TIME ZONE 'Asia/Ho_Chi_Minh';

INSERT INTO members (home_branch_id, member_code, full_name, phone)
SELECT b.id, v.code, v.name, v.phone
FROM (VALUES ('CN01','HV998001','Hội viên mẫu An','0909980001'),
             ('CN02','HV998002','Hội viên mẫu Bình','0909980002')) v(branch,code,name,phone)
JOIN branches b ON b.code = v.branch
ON CONFLICT (member_code) DO NOTHING;

-- Hai giao dịch mua gói tháng 10; tháng 11 và 12 có cả giao dịch khách lẻ.
INSERT INTO invoices (code, branch_id, member_id, created_by, source, subtotal, total, status, created_at, paid_at)
SELECT v.code, b.id, m.id, u.id, 'COUNTER', v.amount, v.amount, 'PAID', v.sold_at, v.sold_at
FROM (VALUES
    ('S3-CN01-10','CN01','HV998001',8000000, TIMESTAMPTZ '2026-10-01 07:00+07'),
    ('S3-CN02-10','CN02','HV998002',5000000, TIMESTAMPTZ '2026-10-01 07:00+07'),
    ('S3-CN01-11','CN01',NULL,10000, TIMESTAMPTZ '2026-11-15 09:00+07'),
    ('S3-CN02-11','CN02','HV998002',10000, TIMESTAMPTZ '2026-11-20 10:00+07'),
    ('S3-CN01-12','CN01','HV998001',10000, TIMESTAMPTZ '2026-12-01 09:00+07'),
    ('S3-CN02-12','CN02',NULL,10000, TIMESTAMPTZ '2026-12-01 10:00+07')
) v(code,branch,member_code,amount,sold_at)
JOIN branches b ON b.code = v.branch
JOIN users u ON u.email = CASE v.branch WHEN 'CN01' THEN 'receptionist@example.com' ELSE 'receptionist2@example.com' END
LEFT JOIN members m ON m.member_code = v.member_code
ON CONFLICT (code) DO NOTHING;

INSERT INTO invoice_items (invoice_id,item_type,package_id,description,unit_price,amount,created_at)
SELECT i.id,'PACKAGE',p.id,p.name,v.price,v.price,i.paid_at
FROM (VALUES ('S3-CN01-10','PT_10',3000000), ('S3-CN01-10','TIME_12M',5000000),
             ('S3-CN02-10','TIME_12M',5000000)) v(invoice,package,price)
JOIN invoices i ON i.code = v.invoice
JOIN packages p ON p.code = v.package
WHERE NOT EXISTS (SELECT FROM invoice_items x WHERE x.invoice_id=i.id AND x.package_id=p.id);

INSERT INTO invoice_items (invoice_id,item_type,product_id,description,unit_price,amount,created_at)
SELECT i.id,'PRODUCT',p.id,p.name,i.total,i.total,i.paid_at
FROM invoices i JOIN products p ON p.sku='SP01'
WHERE i.code IN ('S3-CN01-11','S3-CN01-12','S3-CN02-11','S3-CN02-12')
AND NOT EXISTS (SELECT FROM invoice_items x WHERE x.invoice_id=i.id AND x.product_id=p.id);

INSERT INTO payments (invoice_id,method,amount,status,received_by,paid_at,created_at)
SELECT i.id,'CASH',i.total,'CONFIRMED',i.created_by,i.paid_at,i.paid_at
FROM invoices i WHERE i.code IN ('S3-CN01-10','S3-CN01-11','S3-CN01-12','S3-CN02-10','S3-CN02-11','S3-CN02-12')
AND NOT EXISTS (SELECT FROM payments x WHERE x.invoice_id=i.id);

-- Gói PT đã trừ ba buổi (2 DONE + 1 NO_SHOW); các buổi BOOKED chưa trừ.
INSERT INTO memberships (member_id,package_id,package_type,branch_id,sold_branch_id,invoice_item_id,
                         start_date,end_date,total_sessions,remaining_sessions,status)
SELECT i.member_id,p.id,p.type,p.branch_id,i.branch_id,it.id,i.paid_at::date,
       i.paid_at::date+p.duration_days-1,p.session_count,p.session_count-3,'ACTIVE'
FROM invoices i JOIN invoice_items it ON it.invoice_id=i.id
JOIN packages p ON p.id=it.package_id
WHERE i.code IN ('S3-CN01-10','S3-CN02-10')
AND NOT EXISTS (SELECT FROM memberships x WHERE x.invoice_item_id=it.id);

INSERT INTO pt_sessions (trainer_id,member_id,membership_id,branch_id,start_at,end_at,status,
                         confirmed_at,commission_amount,created_by)
SELECT s.id,ms.member_id,ms.id,i.branch_id,v.starts,v.starts+interval '1 hour',v.status,
       CASE WHEN v.status <> 'BOOKED' THEN v.starts+interval '1 hour' END,
       CASE WHEN v.status='DONE' THEN 30000 END,i.created_by
FROM (VALUES (TIMESTAMPTZ '2026-11-03 09:00+07','DONE'), (TIMESTAMPTZ '2026-11-10 09:00+07','DONE'),
             (TIMESTAMPTZ '2026-11-17 09:00+07','NO_SHOW'), (TIMESTAMPTZ '2026-11-24 09:00+07','BOOKED'),
             (TIMESTAMPTZ '2026-12-01 09:00+07','BOOKED'), (TIMESTAMPTZ '2026-12-08 09:00+07','BOOKED')) v(starts,status)
JOIN invoices i ON i.code='S3-CN01-10'
JOIN invoice_items it ON it.invoice_id=i.id
JOIN memberships ms ON ms.invoice_item_id=it.id AND ms.package_type='PT'
JOIN staff s ON s.staff_code='PT999001'
WHERE NOT EXISTS (SELECT FROM pt_sessions x WHERE x.membership_id=ms.id AND x.start_at=v.starts);

INSERT INTO workout_logs (member_id,pt_session_id,logged_at,exercise,sets,reps)
SELECT ps.member_id,ps.id,ps.start_at::date,'Squat',3,12
FROM pt_sessions ps JOIN members m ON m.id=ps.member_id
WHERE m.member_code='HV998001' AND ps.start_at IN ('2026-11-03 09:00+07','2026-11-10 09:00+07')
AND ps.status='DONE' AND NOT EXISTS (SELECT FROM workout_logs x WHERE x.pt_session_id=ps.id AND x.exercise='Squat');

-- Chuyển dữ liệu R__06 cũ sang lịch tương đối của F19. Chỉ nhận diện các lượt
-- mẫu 08:00–08:50, đúng hội viên, gói, chi nhánh, người tạo và lịch cũ.
DELETE FROM checkins c USING memberships ms, invoice_items it, invoices i, generate_series(0,62) n
WHERE i.id=it.invoice_id AND ms.invoice_item_id=it.id AND ms.package_type='TIME'
  AND (i.code='S3-CN01-10' OR (i.code='S3-CN02-10' AND n%2=0))
  AND c.membership_id=ms.id AND c.member_id=i.member_id AND c.branch_id=i.branch_id
  AND c.created_by=i.created_by AND c.method='MANUAL' AND NOT c.session_deducted
  AND c.checkin_date=DATE '2026-10-01'+n
  AND c.checked_in_at=c.checkin_date+time '08:00' AND c.checked_out_at=c.checkin_date+time '08:50';

INSERT INTO users (email,password_hash,role,status)
VALUES ('an.f19@example.com','${seed_password_hash}','MEMBER','ACTIVE')
ON CONFLICT (email) DO NOTHING;

UPDATE members m SET user_id=u.id FROM users u
WHERE m.member_code='HV998001' AND m.user_id IS NULL AND u.email='an.f19@example.com' AND u.role='MEMBER';

-- Lịch check-in F19 được tạo khi nạp seed và có thể làm mới riêng trước buổi demo.
CREATE OR REPLACE PROCEDURE refresh_f19_demo_checkins()
LANGUAGE plpgsql
SET timezone TO 'Asia/Ho_Chi_Minh'
AS $f19$
BEGIN
    -- Tuần tự hóa các lần làm mới thủ công và Flyway trên cùng database.
    PERFORM pg_advisory_xact_lock(hashtext('gym-demo-f19-checkins'));

    INSERT INTO members (home_branch_id,member_code,full_name,phone)
    SELECT b.id,v.code,v.name,v.phone
    FROM branches b CROSS JOIN (VALUES
        ('HV998003','Hội viên mẫu Chi','0909980003'),
        ('HV998004','Hội viên mẫu Dũng','0909980004'),
        ('HV998005','Hội viên mẫu Hà','0909980005'),
        ('HV998006','Hội viên mẫu Lan','0909980006')
    ) v(code,name,phone)
    WHERE b.code='CN01'
    ON CONFLICT (member_code) DO NOTHING;

    -- Bốn hồ sơ CN01 dùng gói TIME mẫu riêng; An và Bình dùng gói từ R__06.
    INSERT INTO memberships (member_id, package_id, package_type, branch_id, sold_branch_id, start_date, end_date, status)
    SELECT m.id,p.id,p.type,p.branch_id,m.home_branch_id,CURRENT_DATE-63,CURRENT_DATE-63+p.duration_days-1,'ACTIVE'
    FROM members m JOIN packages p ON p.code='TIME_12M'
    WHERE m.member_code IN ('HV998003','HV998004','HV998005','HV998006')
    AND NOT EXISTS (SELECT FROM memberships ms WHERE ms.member_id=m.id AND ms.package_id=p.id AND ms.invoice_item_id IS NULL);

    CREATE TEMP TABLE f19_demo_memberships ON COMMIT DROP AS
    SELECT m.member_code, ms.id AS membership_id, ms.member_id, ms.sold_branch_id AS branch_id,
           u.id AS receptionist_id, p.duration_days
    FROM memberships ms JOIN members m ON m.id=ms.member_id
    JOIN packages p ON p.id=ms.package_id AND p.code='TIME_12M'
    JOIN branches b ON b.id=ms.sold_branch_id
    JOIN users u ON u.email=CASE b.code WHEN 'CN01' THEN 'receptionist@example.com' ELSE 'receptionist2@example.com' END
    LEFT JOIN invoice_items it ON it.id=ms.invoice_item_id
    LEFT JOIN invoices i ON i.id=it.invoice_id
    WHERE (m.member_code='HV998001' AND i.code='S3-CN01-10')
       OR (m.member_code='HV998002' AND i.code='S3-CN02-10')
       OR (m.member_code IN ('HV998003','HV998004','HV998005','HV998006') AND ms.invoice_item_id IS NULL);

    UPDATE memberships ms SET start_date=CURRENT_DATE-63, end_date=CURRENT_DATE-63+d.duration_days-1
    FROM f19_demo_memberships d WHERE ms.id=d.membership_id
    AND (ms.start_date>CURRENT_DATE-63 OR ms.end_date<CURRENT_DATE-1);

    CREATE TEMP TABLE f19_demo_days ON COMMIT DROP AS
    SELECT d.*, CURRENT_DATE-n AS day
    FROM f19_demo_memberships d CROSS JOIN generate_series(1,63) n
    WHERE CASE d.member_code
        WHEN 'HV998001' THEN true                         -- An và Chi đồng hạng.
        WHEN 'HV998003' THEN true
        WHEN 'HV998002' THEN n%2=1                        -- Bình ở CN02.
        WHEN 'HV998004' THEN extract(day FROM CURRENT_DATE-n) NOT IN (1,14,15)
        WHEN 'HV998005' THEN extract(day FROM CURRENT_DATE-n)::int%2=0
        WHEN 'HV998006' THEN extract(day FROM CURRENT_DATE-n)::int%3=0
    END;

    -- Chỉ làm mới các lượt do file này sinh: cặp giờ cố định và created_at bằng giờ vào.
    DELETE FROM checkins c USING f19_demo_memberships d
    WHERE c.membership_id=d.membership_id AND c.member_id=d.member_id AND c.branch_id=d.branch_id
      AND c.created_by=d.receptionist_id AND c.method='MANUAL' AND NOT c.session_deducted
      AND c.checked_in_at=c.checkin_date+time '08:15' AND c.checked_out_at=c.checkin_date+time '09:05'
      AND c.created_at=c.checked_in_at
      AND NOT EXISTS (SELECT FROM f19_demo_days w WHERE w.membership_id=c.membership_id AND w.day=c.checkin_date);

    INSERT INTO checkins (member_id,membership_id,branch_id,created_by,checkin_date,checked_in_at,checked_out_at,created_at)
    SELECT w.member_id,w.membership_id,w.branch_id,w.receptionist_id,w.day,
           w.day+time '08:15',w.day+time '09:05',w.day+time '08:15'
    FROM f19_demo_days w
    WHERE NOT EXISTS (SELECT FROM checkins c WHERE c.membership_id=w.membership_id AND c.checkin_date=w.day);

    DROP TABLE pg_temp.f19_demo_days, pg_temp.f19_demo_memberships;
END;
$f19$;

CALL refresh_f19_demo_checkins();

-- Ca thứ Ba tháng 11 ở CN01; chấm công dùng đúng ca, người và chi nhánh.
WITH roster AS (
    SELECT s.id AS staff_id,s.branch_id,u.id AS manager_id,d.starts
    FROM staff s JOIN users u ON u.email='manager@example.com'
    CROSS JOIN generate_series(TIMESTAMPTZ '2026-11-03 08:00+07', TIMESTAMPTZ '2026-11-24 08:00+07', interval '7 days') d(starts)
    WHERE s.staff_code IN ('PT999001','NV999002')
)
INSERT INTO shifts (staff_id,branch_id,start_at,end_at,created_by)
SELECT staff_id,branch_id,starts,starts+interval '8 hours',manager_id FROM roster r
WHERE NOT EXISTS (SELECT FROM shifts x WHERE x.staff_id=r.staff_id AND x.start_at=r.starts);

INSERT INTO attendances (shift_id,staff_id,check_in_at,check_out_at,status)
SELECT sh.id,s.id,sh.start_at,sh.end_at,'ON_TIME'
FROM shifts sh JOIN staff s ON s.id=sh.staff_id
WHERE s.staff_code IN ('PT999001','NV999002')
AND sh.start_at IN ('2026-11-03 08:00+07','2026-11-10 08:00+07','2026-11-17 08:00+07','2026-11-24 08:00+07')
ON CONFLICT (shift_id) DO NOTHING;

INSERT INTO equipment (code,name,branch_id,room_id,status)
SELECT v.code,v.name,b.id,r.id,v.status
FROM (VALUES
 ('S3-E01','Máy chạy bộ 1','CN01','Khu Gym','BROKEN'),
 ('S3-E02','Xe đạp tập 1','CN01','Khu Gym','BROKEN'),
 ('S3-E03','Máy kéo cáp','CN01','Khu Gym','MAINTENANCE'),
 ('S3-E04','Ghế đẩy tạ','CN01','Khu Gym','GOOD'),
 ('S3-E05','Máy chạy bộ 2','CN01','Khu Gym','RETIRED'),
 ('S3-E06','Bóng tập 1','CN01','Studio Yoga','GOOD'),
 ('S3-E07','Bóng tập 2','CN01','Studio Yoga','GOOD'),
 ('S3-E08','Thảm tập 1','CN01','Studio Yoga','GOOD'),
 ('S3-E09','Thảm tập 2','CN01','Studio Yoga','GOOD'),
 ('S3-E10','Con lăn','CN01','Studio Yoga','GOOD'),
 ('S3-E11','Xe đạp tập','CN02','Khu Gym CN02','GOOD'),
 ('S3-E12','Máy chạy bộ','CN02','Khu Gym CN02','GOOD')
) v(code,name,branch,room,status)
JOIN branches b ON b.code=v.branch JOIN rooms r ON r.branch_id=b.id AND r.name=v.room
ON CONFLICT (code) DO NOTHING;

INSERT INTO maintenance_logs (equipment_id,reported_by,issue,status,created_at,scheduled_date,completed_date,cost)
SELECT e.id,u.id,v.issue,v.status,TIMESTAMPTZ '2026-11-25 08:00+07',v.scheduled,v.completed,v.cost
FROM (VALUES
 ('S3-E01','Mòn băng tải','REPORTED',NULL::date,NULL::date,NULL::integer),
 ('S3-E02','Lỏng bàn đạp','SCHEDULED',DATE '2026-12-03',NULL,NULL),
 ('S3-E03','Thay dây cáp','IN_PROGRESS',DATE '2026-12-01',NULL,NULL),
 ('S3-E04','Thay đệm ghế','DONE',DATE '2026-11-26',DATE '2026-11-27',350000),
 ('S3-E11','Thay dây curoa','DONE',DATE '2026-11-28',DATE '2026-11-29',250000)
) v(code,issue,status,scheduled,completed,cost)
JOIN equipment e ON e.code=v.code JOIN branches b ON b.id=e.branch_id
JOIN users u ON u.email=CASE b.code WHEN 'CN01' THEN 'manager@example.com' ELSE 'manager2@example.com' END
WHERE NOT EXISTS (SELECT FROM maintenance_logs x WHERE x.equipment_id=e.id AND x.issue=v.issue);

INSERT INTO inventories (branch_id,product_id,quantity,min_quantity)
SELECT b.id,p.id,3,10 FROM branches b CROSS JOIN products p
WHERE b.code='CN02' AND p.sku IN ('SP01','SP02')
ON CONFLICT (branch_id,product_id) DO NOTHING;

-- Hội viên có tài khoản và gói TIME đang hoạt động từ R__04.
INSERT INTO membership_freezes (membership_id,requested_by,from_date,to_date,reason,status)
SELECT ms.id,m.user_id,ms.start_date+7,ms.start_date+13,'Nghỉ tập đi công tác','PENDING'
FROM invoices i JOIN invoice_items it ON it.invoice_id=i.id
JOIN memberships ms ON ms.invoice_item_id=it.id JOIN members m ON m.id=ms.member_id
WHERE i.code='HD999002' AND ms.status='ACTIVE'
AND NOT EXISTS (SELECT FROM membership_freezes x WHERE x.membership_id=ms.id AND x.from_date=ms.start_date+7);
