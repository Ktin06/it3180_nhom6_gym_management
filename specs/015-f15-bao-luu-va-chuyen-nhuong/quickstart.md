# Quickstart: chạy thử F15

Kịch bản chứng minh F15 chạy đúng từ đầu đến cuối. Dùng làm khung cho collection Postman `postman/f15-...` và nghiệm thu chéo (S3-50).

## Chuẩn bị

- Backend chạy profile `local` (`docker compose up -d`, `./mvnw spring-boot:run -Dspring-boot.run.profiles=local`).
- Dữ liệu mẫu (S3-13) có: một hội viên A có gói TIME `ACTIVE` còn trên 45 ngày ở chi nhánh 1; hội viên A có thêm một gói TIME `UPCOMING` nối tiếp; hội viên B có hồ sơ `ACTIVE`, chưa có gói TIME; một gói SESSION còn 1 buổi.
- Token của lễ tân và quản lý chi nhánh 1, quản lý chi nhánh 2.

## Kịch bản bảo lưu

| # | Thao tác | Kết quả mong đợi | Chứng minh |
| --- | --- | --- | --- |
| 1 | Lễ tân `POST /membership-freezes`, 15 ngày từ ngày mai | `201`, `PENDING` | AC-F15.1.1-01 |
| 2 | Lễ tân gửi lại lần nữa | `409` | AC-F15.1.1-06 |
| 3 | Lễ tân `approve` | `403` | AC-F15.2.1-08 |
| 4 | Quản lý chi nhánh 2 `approve` | `404` | BR-F15-12 |
| 5 | Quản lý chi nhánh 1 `approve` | `200`; `end_date` +15; gói `UPCOMING` dời 15 ngày | AC-F15.2.1-01, -02 |
| 6 | Gọi tác vụ ngày bắt đầu (kiểm thử: `runDaily(fromDate)`) | Gói `FROZEN`; check-in F4 trả `422` E5 | AC-F15.2.1-04 |
| 7 | Quản lý `cancel` khi đang bảo lưu | `200`; `returnedDays` đúng; gói `ACTIVE`; check-in được | AC-F15.3.1-02 |

## Kịch bản chuyển nhượng

| # | Thao tác | Kết quả mong đợi | Chứng minh |
| --- | --- | --- | --- |
| 1 | Lễ tân `POST /membership-transfers` gói TIME của A cho B | `201`; hóa đơn `PENDING` 200.000 đ, `member_id` = B | AC-F15.4.1-01 |
| 2 | Lễ tân thu tiền hóa đơn ở F5 | Hóa đơn `PAID`; gói A `TRANSFERRED`; B có gói `ACTIVE` cùng `end_date` | AC-F15.5.1-01 |
| 3 | Tạo chuyển nhượng gói SESSION còn 1 buổi; cho người chuyển check-in hết buổi; rồi thu tiền | `422`; hóa đơn và chuyển nhượng `CANCELLED` | AC-F15.5.1-02 |
| 4 | Tạo chuyển nhượng khác rồi hủy hóa đơn ở F5 | Chuyển nhượng `CANCELLED`; gói cũ `ACTIVE` | AC-F15.5.1-03 |

## Kiểm thử tự động

```bash
cd backend
./mvnw test -Dtest='Membership*Freeze*Test,Membership*Transfer*Test'
```

Kiểm thử mang mã TC ở đầu `@DisplayName`, ví dụ `TC-F15.2.1-01a`.
