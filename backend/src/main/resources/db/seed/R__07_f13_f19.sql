-- F13: ca mẫu đã bỏ trước giờ bắt đầu, dùng để kiểm tra bộ lọc xóa mềm.
INSERT INTO shifts (staff_id, branch_id, start_at, end_at, created_by, deleted_at, created_at, updated_at)
SELECT s.id, b.id, TIMESTAMPTZ '2026-11-18 08:00+07', TIMESTAMPTZ '2026-11-18 16:00+07',
       u.id, TIMESTAMPTZ '2026-11-17 17:00+07', TIMESTAMPTZ '2026-11-17 09:00+07',
       TIMESTAMPTZ '2026-11-17 17:00+07'
FROM staff s
JOIN branches b ON b.id = s.branch_id AND b.code = 'CN01'
JOIN users u ON u.email = 'manager@example.com'
WHERE s.staff_code = 'NV999002'
  AND NOT EXISTS (
      SELECT 1 FROM shifts sh
      WHERE sh.staff_id = s.id AND sh.start_at = TIMESTAMPTZ '2026-11-18 08:00+07'
  );

-- F19: mẫu từng được cấp để đối chiếu mục Đã đạt sau khi huy hiệu ngừng dùng.
INSERT INTO badges (code, name, description, icon_url, rule, status)
VALUES ('BADGE_DEMO_DAYS_014', '14 ngày tập (mẫu)', 'Tổng cộng 14 ngày có tập',
        'star', '{"type":"CHECKIN_COUNT","count":14}'::jsonb, 'INACTIVE')
ON CONFLICT (code) DO NOTHING;

INSERT INTO member_badges (member_id, badge_id, earned_at)
SELECT m.id, b.id, earned.checked_in_at
FROM members m
JOIN badges b ON b.code = 'BADGE_DEMO_DAYS_014'
CROSS JOIN LATERAL (
    SELECT MIN(c.checked_in_at) AS checked_in_at
    FROM checkins c
    WHERE c.member_id = m.id
    GROUP BY c.checkin_date
    ORDER BY c.checkin_date
    OFFSET 13 LIMIT 1
) earned
WHERE m.member_code = 'HV998001'
ON CONFLICT (member_id, badge_id) DO NOTHING;
