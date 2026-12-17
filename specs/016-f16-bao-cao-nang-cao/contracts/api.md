# API contract: F16 – Báo cáo nâng cao

File này là **mục G** của SRS. Mọi API có `Authorization: Bearer <access_token>`, lỗi trả `ProblemDetail` tiếng Việt.

Vai trò viết tắt: QL = Quản lý chi nhánh, CC = Chủ chuỗi. Lễ tân, huấn luyện viên, hội viên nhận `403` trên mọi API dưới đây.

| # | Phương thức và đường dẫn | Vai trò | UC |
| --- | --- | --- | --- |
| 1 | `GET /api/v1/reports/packages` | QL, CC | UC-F16.1 |
| 2 | `GET /api/v1/reports/trainers` | QL, CC | UC-F16.2 |
| 3 | `GET /api/v1/reports/classes` | QL, CC | UC-F16.3 |
| 4 | `GET /api/v1/reports/retention` | QL, CC | UC-F16.4 |
| 5 | `GET /api/v1/reports/{type}/export` | QL, CC | UC-F16.5 |
| — | `GET /api/v1/dashboard/branches` (có sẵn, F6) | CC | Chọn chi nhánh trên M-16 |

## Tham số chung (API 1–5)

| Tham số | Bắt buộc | Kiểu | Kiểm |
| --- | --- | --- | --- |
| `from` | Có | `YYYY-MM-DD` (ngày Việt Nam) | Thiếu, sai định dạng: `400` |
| `to` | Có | `YYYY-MM-DD` | Thiếu, sai định dạng: `400`; `from > to`, `to > hôm nay`, kỳ > 366 ngày: `422` (BR-F16-02) |
| `branchId` | CC không bắt buộc (bỏ trống là toàn chuỗi, BR-F18-12); QL bỏ qua | số dương | Không dương: `400`; không tồn tại: `404` (BR-F16-01) |

Phần đầu chung của mọi phản hồi xem (API 1–4):

```json
{
  "branch": { "id": 1, "code": "CN01", "name": "Chi nhánh Bách Khoa" },
  "from": "2026-11-01",
  "to": "2026-11-30",
  "generatedAt": "2026-12-02T03:15:00Z"
}
```

F18 thêm trường `scope` vào phần đầu: `BRANCH` khi xem một chi nhánh, `CHAIN` khi chủ chuỗi bỏ trống `branchId`; với `CHAIN` thì `branch` rỗng (BR-F18-12).

Tiền là số nguyên VND (kiểu `long` cho tổng, R4). Tỷ lệ là phần trăm 1 chữ số thập phân hoặc `null` (R5).

## 1. Doanh thu theo gói

`GET /api/v1/reports/packages?from=2026-11-01&to=2026-11-30`

`200 OK` (phần đầu chung, thêm):

```json
{
  "rows": [
    { "packageId": 7, "packageCode": "PT10", "packageName": "PT 10 buổi", "packageType": "PT",
      "quantity": 1, "grossAmount": 3000000, "discountAmount": 0, "revenue": 3000000 },
    { "packageId": 1, "packageCode": "GYM1M", "packageName": "Gym 1 tháng", "packageType": "TIME",
      "quantity": 2, "grossAmount": 1000000, "discountAmount": 50000, "revenue": 950000 }
  ],
  "totals": { "packageRevenue": 3950000, "productRevenue": 60000, "transferFeeRevenue": 200000, "total": 4210000 }
}
```

## 2. Theo huấn luyện viên

`GET /api/v1/reports/trainers?from=…&to=…`

```json
{
  "rows": [
    { "trainerId": 4, "staffCode": "NV004", "fullName": "Trần Văn An",
      "ptDone": 5, "ptNoShow": 1, "ptUnconfirmed": 1, "commission": 150000,
      "classSessions": 3, "classAttendances": 20 }
  ]
}
```

## 3. Theo lớp

`GET /api/v1/reports/classes?from=…&to=…`

```json
{
  "rows": [
    { "classTypeId": 2, "classTypeName": "Yoga", "sessions": 4, "cancelledSessions": 1, "capacity": 80,
      "bookings": 60, "attended": 45, "noShow": 5, "fillRate": 75.0, "attendanceRate": 90.0 }
  ]
}
```

## 4. Tỷ lệ giữ chân

`GET /api/v1/reports/retention?from=…&to=…`

```json
{
  "renewalWindowDays": 30,
  "pendingWindow": false,
  "rows": [
    { "packageType": "TIME", "expired": 4, "renewed": 3, "rate": 75.0 },
    { "packageType": "SESSION", "expired": 0, "renewed": 0, "rate": null },
    { "packageType": "PT", "expired": 2, "renewed": 1, "rate": 50.0 }
  ],
  "total": { "expired": 6, "renewed": 4, "rate": 66.7 }
}
```

Luôn trả đủ ba dòng `TIME`, `SESSION`, `PT` theo thứ tự này, kể cả dòng bằng 0. `pendingWindow = true` khi `to + 30` ngày sau hôm nay (BR-F16-09): giao diện và file xuất in ghi chú "tỷ lệ có thể còn tăng".

## 5. Xuất file

`GET /api/v1/reports/{type}/export?format=xlsx&from=…&to=…&branchId=…`

| Tham số | Giá trị | Lỗi |
| --- | --- | --- |
| `type` (đường dẫn) | `packages`, `trainers`, `classes`, `retention` | Khác: `400` *"Loại báo cáo không hợp lệ."* |
| `format` | `xlsx`, `pdf` | Thiếu hoặc khác: `400` *"Định dạng file phải là xlsx hoặc pdf."* |

`200 OK`, thân là nội dung file:

| `format` | `Content-Type` |
| --- | --- |
| `xlsx` | `application/vnd.openxmlformats-officedocument.spreadsheetml.sheet` |
| `pdf` | `application/pdf` |

`Content-Disposition: attachment; filename="bao-cao-theo-goi-CN01-2026-11-01-2026-11-30.xlsx"` (BR-F16-11).

Lỗi trả `ProblemDetail` JSON như API xem (giao diện đọc lỗi từ blob như F5, research R8).

## Mã lỗi

| Mã | Khi nào | Thông báo |
| --- | --- | --- |
| `400` | Thiếu, sai định dạng `from`, `to`, `branchId`, `type`, `format` | Theo trường, hoặc như bảng trên |
| `401` | Không có token, token hết hạn | |
| `403` | Không phải QL, CC | *"Bạn không có quyền thực hiện thao tác này."* |
| `404` | `branchId` không tồn tại | *"Không tìm thấy chi nhánh."* |
| `422` | `from > to` | *"Ngày bắt đầu phải trước hoặc bằng ngày kết thúc."* |
| `422` | `to` sau hôm nay | *"Ngày kết thúc không được sau hôm nay."* |
| `422` | Kỳ dài hơn 366 ngày | *"Kỳ báo cáo tối đa 366 ngày."* |
