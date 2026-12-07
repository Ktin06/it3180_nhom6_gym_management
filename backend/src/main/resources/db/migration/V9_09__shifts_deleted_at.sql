-- F13 Nhân sự và lương: hỗ trợ xóa mềm ca làm chưa bắt đầu (BR-F13-04)
ALTER TABLE shifts ADD COLUMN deleted_at timestamptz;
