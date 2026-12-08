-- NF1: chạy thủ công trên database đo hiệu năng sau khi đã nạp schema và seed.
-- psql -h localhost -U <user> -d <database> -f scripts/seed-nf1-members.sql
\set ON_ERROR_STOP on
BEGIN;
DO $$
DECLARE
    branch_record branches%ROWTYPE;
BEGIN
    SELECT * INTO STRICT branch_record FROM branches WHERE code='CN01';

    -- Dải mã HV970000..HV979999, độc lập với member_code_seq và các hồ sơ demo.
    INSERT INTO members (home_branch_id,member_code,full_name,phone)
    SELECT branch_record.id,'HV'||(970000+n),'Hội viên NF1 '||n,'097000'||lpad(n::text,4,'0')
    FROM generate_series(0,9999) n
    ON CONFLICT (member_code) DO NOTHING;

    IF (SELECT count(*) FROM members
        WHERE member_code BETWEEN 'HV970000' AND 'HV979999'
          AND phone='097000'||right(member_code,4) AND home_branch_id=branch_record.id
          AND full_name='Hội viên NF1 '||(right(member_code,4)::integer)::text AND deleted_at IS NULL) <> 10000 THEN
        RAISE EXCEPTION 'Dải dữ liệu NF1 xung đột với hồ sơ hiện có';
    END IF;
END $$;
COMMIT;
