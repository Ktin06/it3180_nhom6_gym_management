# Fixture cho sáu ca Postman của S3-37

Khởi động backend profile `local` với một cơ sở dữ liệu QA riêng và để Flyway nạp seed demo. Chạy từ gốc repo, thay tên database nếu cần.

```sh
psql -X -qAt -h localhost -U gym -d gym_management -f postman/fixtures/s3-13-missing-cases.sql
```

Lệnh in một đối tượng JSON. Chép các biến ứng với ca cần chạy vào Postman Environment; giữ `baseUrl` trỏ vào backend local. Mỗi lần nạp tạo tài khoản và bản ghi mới, nên có thể chạy lại sau khi ca trước đã đổi trạng thái hoặc đã dùng token. Các ca điểm danh và HLV xác nhận cần chạy trong ngày nạp theo giờ Việt Nam. Nạp lại fixture nếu đã qua ngày.

| Ca theo báo cáo 06/12 | Request trong collection | Biến và kết quả cần kiểm tra |
| --- | --- | --- |
| F1 #10 | Đặt lại mật khẩu bằng token | Gửi `POST /api/v1/auth/forgot-password` với `email` là `resetEmail` vừa sinh. Khi `BREVO_API_KEY` trống, lấy token của đúng email trong log backend local vào `resetToken`. Request trả `204`. |
| F8 #15 | Điểm danh có mặt | Đăng nhập `trainer1@example.com` lấy `trainerAccessToken`. Dùng `attendanceSessionId`, `attendanceBookingId` và `attendanceUpdatedAt`. Chỗ đặt chuyển sang `ATTENDED`. |
| F8 #16 | Gỡ khóa đặt lớp | Đăng nhập `manager@example.com` lấy `managerAccessToken`. Dùng `lockedMemberId`; request trả `204` và `booking_locked_until` về `NULL`. |
| F9 #26 | PT xác nhận buổi đã diễn ra | Dùng cùng token HLV ở biến `trainer1Token` với `pastPtSessionId`. Buổi chuyển `DONE`, có hoa hồng và trừ một buổi PT. |
| F9 #29 | PT ghi vắng | Dùng `trainer1Token` và `noShowPtSessionId`. Buổi chuyển `NO_SHOW`, hoa hồng rỗng và trừ một buổi PT. |
| F9 #30 | Quản lý xác nhận buổi quá hạn | Dùng cùng token quản lý ở biến `managerToken` với `lateSessionId`. Buổi hôm trước chuyển `DONE`, trừ một buổi PT và có nhật ký `CONFIRM`. |

Mật khẩu của HLV và quản lý là mật khẩu seed của môi trường. Các số ca ở bảng bám theo báo cáo cũ. Chọn request theo tên trong Postman, hoặc dùng tên đó với tham số `-Folder` của [`scripts/test-postman.ps1`](../../scripts/test-postman.ps1). Dùng bản sao local của environment để giữ token ngoài Git.
