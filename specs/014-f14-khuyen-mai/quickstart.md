# Quickstart: chạy thử F14

Kịch bản chứng minh F14 chạy đúng từ đầu đến cuối. Dùng làm khung cho collection Postman `postman/f14-khuyen-mai.postman_collection.json` và nghiệm thu chéo (S3-50).

## Chuẩn bị

- Backend chạy profile `local` (`docker compose up -d`, `./mvnw spring-boot:run -Dspring-boot.run.profiles=local`).
- Dữ liệu mẫu (S3-13) có:
  - Mã `HE2026` chi nhánh 1: 10%, tối đa 150.000, tối thiểu 500.000, đang chạy, `usage_limit = 100`.
  - Mã `GIAM50K` toàn chuỗi: 50.000, đang chạy, không giới hạn lượt.
  - Mã `CUOIDONG` chi nhánh 1: `usage_limit = 1`, `used_count = 0`.
  - Mã `HETHAN` (đã hết hạn), `NGUNG` (`INACTIVE`), `CN2` (chi nhánh 2).
  - Một gói PT 10 buổi giá 2.000.000; một hội viên `ACTIVE` ở chi nhánh 1.
- Token của lễ tân, quản lý chi nhánh 1, quản lý chi nhánh 2, chủ chuỗi, huấn luyện viên.

## Kịch bản quản lý mã

| # | Thao tác | Kết quả mong đợi | Chứng minh |
| --- | --- | --- | --- |
| 1 | QL chi nhánh 1 `POST /promotions` mã `thu2026` 15% | `201`, `code = THU2026`, `branchId = 1` | AC-F14.1.1-01, -08 |
| 2 | Gửi lại `THU2026` | `409` | AC-F14.1.1-03 |
| 3 | Lễ tân `POST /promotions` | `403` | AC-F14.1.1-09 |
| 4 | QL chi nhánh 1 `PUT /promotions/{GIAM50K}` | `403` | AC-F14.2.1-05 |
| 5 | QL chi nhánh 2 `PUT /promotions/{THU2026}` | `404` | AC-F14.2.1-05 |
| 6 | QL chi nhánh 1 `GET /promotions?status=RUNNING` | Có `HE2026`, `GIAM50K`, `THU2026`; không có `CN2`, `HETHAN` | AC-F14.3.1-01, -02 |

## Kịch bản áp, gỡ mã

| # | Thao tác | Kết quả mong đợi | Chứng minh |
| --- | --- | --- | --- |
| 1 | Lễ tân bán gói PT 2.000.000 ở `/ban-goi` (F3) | Hóa đơn `PENDING` | — |
| 2 | `POST /invoices/{id}/promotion` mã ` he2026 ` | `200`; `discount = 150000`, `total = 1850000`; `HE2026` `usedCount` +1 | AC-F14.4.1-01, -16 |
| 3 | Áp thêm `GIAM50K` | `422` "đã áp một mã" | AC-F14.4.1-10 |
| 4 | `DELETE /invoices/{id}/promotion` | `200`; `total = 2000000`; `usedCount` −1 | AC-F14.5.1-01 |
| 5 | Áp `HETHAN`, `NGUNG`, `CN2` lần lượt | `422` với ba câu khác nhau | AC-F14.4.1-06, -09, AC-F14.2.1-04 |
| 6 | Áp `GIAM50K`, rồi thu tiền ở F5 | Hóa đơn `PAID`, phiếu thu 1.950.000 | AC-F14.4.1-17 |
| 7 | Gỡ mã trên hóa đơn vừa `PAID` | `422` | AC-F14.5.1-03 |
| 8 | Lập hóa đơn khác, áp `CUOIDONG`, rồi hủy hóa đơn ở F5 | `CUOIDONG` `usedCount` về 0; áp lại vào hóa đơn mới được | AC-F14.5.1-04 |
| 9 | Huấn luyện viên `POST /invoices/{id}/promotion` | `403` | AC-F14.4.1-14 |

## Kiểm thử tự động

```bash
cd backend
JAVA_TOOL_OPTIONS=-Duser.timezone=Asia/Ho_Chi_Minh ./mvnw test -Dtest='Promotion*Test,InvoicePromotion*Test'
```

Kiểm thử mang mã TC ở đầu `@DisplayName`, ví dụ `TC-F14.4.1-01a`.
