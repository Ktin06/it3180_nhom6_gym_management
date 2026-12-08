# Quickstart: chạy thử F17

Kịch bản chứng minh F17 chạy đúng từ đầu đến cuối. Dùng làm khung cho collection Postman `postman/f17-nhat-ky-hoat-dong.postman_collection.json` và nghiệm thu chéo (S3-50).

## Chuẩn bị

- Backend chạy profile `local` (`docker compose up -d`, `./mvnw spring-boot:run -Dspring-boot.run.profiles=local`).
- Dữ liệu mẫu có: chi nhánh 1 và 2; quản lý chi nhánh 1 và 2; lễ tân chi nhánh 1; chủ chuỗi; một gói `ACTIVE` của chi nhánh 1 giá 1.500.000 đ; một hóa đơn `PENDING` của chi nhánh 1; một hóa đơn `PAID` chưa dùng của chi nhánh 1 (để hoàn tiền).
- Token của bốn tài khoản trên.

## Kịch bản ghi nhật ký (sau khi các issue ở BR-F17-04 b và BR-F17-09 gộp)

| # | Thao tác | Kết quả mong đợi | Chứng minh |
| --- | --- | --- | --- |
| 1 | Quản lý chi nhánh 1 `PUT /packages/{id}` đổi giá sang 1.200.000, header `X-Forwarded-For: 203.0.113.5` | Có dòng `UPDATE` `packages`, `price` 1500000 → 1200000, `ip = 203.0.113.5` | AC-F17.1.1-01, AC-F17.1.2-01 |
| 2 | Gửi lại đúng body đó | Không có dòng mới | Spec UC-F17.1 A2 |
| 3 | Quản lý chi nhánh 1 ngừng bán gói | Dòng `DEACTIVATE`, `status` `ACTIVE` → `INACTIVE` | AC-F17.1.2-02 |
| 4 | Lễ tân chi nhánh 1 hủy hóa đơn `PENDING` | Dòng `CANCEL` `invoices`, `user_id` = lễ tân | AC-F17.1.2-03 |
| 5 | Quản lý chi nhánh 1 hoàn tiền hóa đơn `PAID` | Dòng `REFUND` như trước, nay có `ip` thật | AC-F17.1.2-04 |

## Kịch bản xem nhật ký

| # | Thao tác | Kết quả mong đợi | Chứng minh |
| --- | --- | --- | --- |
| 1 | Chủ chuỗi `GET /audit-logs` | `200`, thấy các dòng trên, mới nhất trước | AC-F17.2.1-01 |
| 2 | Chủ chuỗi lọc `entity=packages` | Chỉ dòng của gói | AC-F17.2.1-02 |
| 3 | Quản lý chi nhánh 2 `GET /audit-logs` | Không thấy dòng nào của chi nhánh 1 | AC-F17.2.2-01 |
| 4 | Quản lý chi nhánh 2 gửi `branchId=1` | Vẫn không thấy dòng của chi nhánh 1 | AC-F17.2.2-02 |
| 5 | Quản lý chi nhánh 2 `GET /audit-logs/{id}` của dòng bước 1 | `404` | AC-F17.3.1-02 |
| 6 | Lễ tân `GET /audit-logs` | `403` | AC-F17.2.2-03 |
| 7 | Chủ chuỗi lọc `fromDate=2026-12-10&toDate=2026-12-01` | `400` | AC-F17.2.1-04 |
| 8 | Chủ chuỗi `GET /audit-logs/actors` | Có quản lý chi nhánh 1 và lễ tân chi nhánh 1 | research R9 |
| 9 | Mở `/nhat-ky` bằng chủ chuỗi, bấm dòng bước 1 | Bảng cũ/mới, `price` tô nổi, tiền hiện `1.500.000` | AC-F17.3.1-01 |
| 10 | Mở `/nhat-ky` rộng 360px | Bảng cuộn ngang hoặc chuyển thẻ, không vỡ khung | Quy tắc giao diện |

## Kiểm thử tự động

```bash
cd backend
JAVA_TOOL_OPTIONS=-Duser.timezone=Asia/Ho_Chi_Minh ./mvnw test -Dtest='AuditLog*Test'
cd ../frontend && npm test -- --run src/features/audit-logs
```

Kiểm thử mang mã TC ở đầu `@DisplayName`, ví dụ `TC-F17.1.1-02a`. Sau khi các issue chuyển nơi cũ gộp, chạy lại toàn bộ `./mvnw -B verify` để chứng minh AC-F17.1.2-04.
