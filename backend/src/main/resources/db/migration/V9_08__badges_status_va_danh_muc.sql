-- F19 Gamification: thêm cột trạng thái, ràng buộc điều kiện, chỉ mục duy nhất điều kiện ACTIVE và nạp 7 huy hiệu ban đầu

ALTER TABLE badges
    ADD COLUMN status varchar(20) NOT NULL DEFAULT 'ACTIVE',
    ADD CONSTRAINT ck_badges_status CHECK (status IN ('ACTIVE', 'INACTIVE')),
    ADD CONSTRAINT ck_badges_rule CHECK (
        (rule ->> 'type' = 'STREAK'
            AND jsonb_typeof(rule -> 'days') = 'number'
            AND (rule ->> 'days') ~ '^[0-9]{1,4}$'
            AND (rule ->> 'days')::int BETWEEN 1 AND 365)
        OR
        (rule ->> 'type' = 'CHECKIN_COUNT'
            AND jsonb_typeof(rule -> 'count') = 'number'
            AND (rule ->> 'count') ~ '^[0-9]{1,4}$'
            AND (rule ->> 'count')::int BETWEEN 1 AND 365)
    );

CREATE UNIQUE INDEX uq_badges_active_rule
    ON badges ((rule ->> 'type'), (coalesce(rule ->> 'days', rule ->> 'count')))
    WHERE status = 'ACTIVE';

INSERT INTO badges (code, name, description, icon_url, rule, status) VALUES
    ('BADGE_CHECKIN_FIRST', 'Lần đầu đi tập', 'Có ngày tập đầu tiên',
        'rocket', '{"type":"CHECKIN_COUNT","count":1}'::jsonb, 'ACTIVE'),
    ('BADGE_DAYS_010', '10 ngày tập', 'Tổng cộng 10 ngày có tập',
        'star', '{"type":"CHECKIN_COUNT","count":10}'::jsonb, 'ACTIVE'),
    ('BADGE_DAYS_050', '50 ngày tập', 'Tổng cộng 50 ngày có tập',
        'trophy', '{"type":"CHECKIN_COUNT","count":50}'::jsonb, 'ACTIVE'),
    ('BADGE_DAYS_100', '100 ngày tập', 'Tổng cộng 100 ngày có tập',
        'crown', '{"type":"CHECKIN_COUNT","count":100}'::jsonb, 'ACTIVE'),
    ('BADGE_STREAK_07', 'Chuỗi 7 ngày tập', 'Có 7 ngày tập liên tiếp, nghỉ tối đa 1 ngày giữa hai ngày tập',
        'fire', '{"type":"STREAK","days":7}'::jsonb, 'ACTIVE'),
    ('BADGE_STREAK_30', 'Chuỗi 30 ngày tập', 'Có 30 ngày tập liên tiếp, nghỉ tối đa 1 ngày giữa hai ngày tập',
        'thunderbolt', '{"type":"STREAK","days":30}'::jsonb, 'ACTIVE'),
    ('BADGE_STREAK_90', 'Chuỗi 90 ngày tập', 'Có 90 ngày tập liên tiếp, nghỉ tối đa 1 ngày giữa hai ngày tập',
        'heart', '{"type":"STREAK","days":90}'::jsonb, 'ACTIVE')
ON CONFLICT (code) DO UPDATE SET
    name = EXCLUDED.name,
    description = EXCLUDED.description,
    icon_url = EXCLUDED.icon_url,
    rule = EXCLUDED.rule,
    updated_at = now();
