# Quickstart: chạy thử F16

Kịch bản chứng minh F16 chạy đúng từ đầu đến cuối. Dùng làm khung cho collection Postman `postman/f16-bao-cao-nang-cao.postman_collection.json` và nghiệm thu chéo.

## Chuẩn bị

- Backend chạy profile `local` (`docker compose up -d`, `./mvnw spring-boot:run -Dspring-boot.run.profiles=local`).
- Dữ liệu mẫu N4 (S3-13) theo spec mục 5: hóa đơn `PAID` tháng 10–11 ở hai chi nhánh, có khách lẻ, có giảm giá, có một `REFUNDED`; buổi PT `DONE`, `NO_SHOW`; buổi lớp có điểm danh; gói hết hạn tháng 10–11, có người gia hạn, có người không.
- Token của quản lý chi nhánh 1, chủ chuỗi, lễ tân.

## Kịch bản xem

| # | Thao tác | Kết quả mong đợi | Chứng minh |
| --- | --- | --- | --- |
| 1 | QL `GET /reports/packages?from=2026-11-01&to=2026-11-30` | `200`; `totals.total` bằng tổng `invoices.total` `PAID` chi nhánh 1 tháng 11 (đối chiếu bằng SQL) | AC-F16.1.1-01, -04 |
| 2 | Như 1, thêm `branchId=2` | Số liệu như bước 1 | AC-F16.1.1-05 |
| 3 | CC gọi như 1, không `branchId`; rồi `branchId=999`; rồi `branchId=2` | `200` với `scope = CHAIN`, số liệu cộng mọi chi nhánh (BR-F18-12); `404`; `200` số liệu chi nhánh 2 | AC-F16.1.2-01, -02 |
| 4 | Lễ tân gọi như 1 | `403` | AC-F16.1.2-03 |
| 5 | QL gọi với `to` = ngày mai; rồi kỳ 367 ngày | `422` với thông báo tương ứng | AC-F16.1.2-04 |
| 6 | QL `GET /reports/trainers` tháng 11 | `200`; `commission` của một huấn luyện viên bằng `SUM(commission_amount)` buổi `DONE` của người đó ở chi nhánh 1 | AC-F16.2.1-01 |
| 7 | QL `GET /reports/classes` tháng 11 | `200`; `fillRate`, `attendanceRate` đúng công thức BR-F16-08 | AC-F16.3.1-01 |
| 8 | QL `GET /reports/retention` tháng 10 | `200`; đủ 3 dòng; `total.expired` bằng tổng 3 dòng | AC-F16.4.1-01 |

## Kịch bản xuất file

| # | Thao tác | Kết quả mong đợi | Chứng minh |
| --- | --- | --- | --- |
| 1 | QL `GET /reports/packages/export?format=xlsx&…` | File `.xlsx` mở được bằng Excel, LibreOffice; số khớp bước xem 1 | AC-F16.5.1-01 |
| 2 | QL `GET /reports/classes/export?format=pdf&…` | File `.pdf` hiện đúng chữ tiếng Việt | AC-F16.5.1-02 |
| 3 | Gửi `format=csv` | `400` | AC-F16.5.1-04 |
| 4 | Trên M-16: đổi kỳ, đổi tab, bấm "Xuất Excel", "Xuất PDF" ở màn 360px | Trình duyệt tải file đúng tên | AC-F16.5.1-03 |

## Kiểm thử tự động

```bash
cd backend
JAVA_TOOL_OPTIONS=-Duser.timezone=Asia/Ho_Chi_Minh ./mvnw test -Dtest='Report*Test'
cd ../frontend
npm test -- --run src/features/reports
```

Kiểm thử mang mã TC ở đầu `@DisplayName`, ví dụ `TC-F16.1.1-01a`.
