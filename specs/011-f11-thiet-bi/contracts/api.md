# API contract: F11 – Thiết bị

File này là **mục G** của SRS. Mọi API có `Authorization: Bearer <access_token>`, lỗi trả `ProblemDetail` tiếng Việt.

Vai trò viết tắt: LT = Lễ tân, HLV = Huấn luyện viên, QL = Quản lý chi nhánh, CC = Chủ chuỗi. Hội viên gọi mọi API dưới đây nhận `403`.

| # | Phương thức và đường dẫn | Vai trò | UC |
| --- | --- | --- | --- |
| 1 | `GET /api/v1/rooms` | LT, HLV, QL, CC | UC-F11.6 |
| 2 | `GET /api/v1/equipment` | LT, HLV, QL, CC | UC-F11.1 |
| 3 | `POST /api/v1/equipment` | QL, CC | UC-F11.2 |
| 4 | `PUT /api/v1/equipment/{id}` | QL, CC | UC-F11.2 |
| 5 | `POST /api/v1/equipment/{id}/retire` | QL, CC | UC-F11.2 A1 |
| 6 | `POST /api/v1/equipment/{id}/breakdowns` | LT, HLV, QL, CC | UC-F11.3 |
| 7 | `POST /api/v1/equipment/{id}/maintenance-logs` | QL, CC | UC-F11.4 A2 |
| 8 | `GET /api/v1/equipment/{id}/maintenance-logs` | LT, HLV, QL, CC | UC-F11.5 (lịch sử) |
| 9 | `GET /api/v1/maintenance-logs` | LT, HLV, QL, CC | UC-F11.5 (lịch bảo trì) |
| 10 | `POST /api/v1/maintenance-logs/{id}/schedule` | QL, CC | UC-F11.4 |
| 11 | `POST /api/v1/maintenance-logs/{id}/start` | QL, CC | UC-F11.4 |
| 12 | `POST /api/v1/maintenance-logs/{id}/complete` | QL, CC | UC-F11.4 |

## 1. Danh sách phòng

`GET /api/v1/rooms?branchId=1&includeInactive=false`

- `branchId`: chỉ chủ chuỗi dùng; nhân viên khác bị bỏ qua, luôn nhận phòng chi nhánh mình (BR-F11-13). Chủ chuỗi không truyền thì nhận mọi chi nhánh.
- `includeInactive`: mặc định `false`.

`200 OK` (mảng, không phân trang; xếp theo `branchId`, rồi `name`):

```json
[
  { "id": 2, "branchId": 1, "name": "Khu Gym", "type": "GYM_FLOOR", "capacity": 100, "status": "ACTIVE" },
  { "id": 1, "branchId": 1, "name": "Studio Yoga", "type": "STUDIO", "capacity": 30, "status": "ACTIVE" }
]
```

Lỗi: `401`, `403`.

## 2. Danh sách thiết bị

`GET /api/v1/equipment?roomId=2&status=BROKEN&q=chạy&branchId=1&page=0&size=20`

- Không truyền `status` thì trả mọi trạng thái trừ `RETIRED` (BR-F11-06).
- `q`: tìm trong tên và mã tài sản, không phân biệt hoa thường.

`200 OK`: `PageResponse`, mỗi phần tử:

```json
{
  "id": 11, "branchId": 1, "code": "TB-001", "name": "Máy chạy bộ T1", "type": "Cardio",
  "roomId": 2, "roomName": "Khu Gym", "status": "BROKEN", "purchasedAt": "2025-06-01",
  "openLog": { "id": 40, "status": "SCHEDULED", "scheduledDate": "2026-12-07", "issue": "Băng chạy bị trượt" }
}
```

`openLog` là `null` khi không có phiếu mở. Lỗi: `400` (bộ lọc sai), `401`, `403`.

## 3. Thêm thiết bị

`POST /api/v1/equipment`

```json
{ "name": "Máy chạy bộ T1", "code": "TB-001", "type": "Cardio", "roomId": 2, "purchasedAt": "2025-06-01", "branchId": 1 }
```

`branchId` bắt buộc với chủ chuỗi, bỏ qua với quản lý. `201 Created`: phần tử như mục 2, `status = "GOOD"`, `openLog = null`.

Lỗi: `400`; `401`; `403`; `409` mã tài sản trùng; `422` phòng không hợp lệ, ngày mua sau hôm nay, chi nhánh không hoạt động.

## 4. Sửa thiết bị

`PUT /api/v1/equipment/{id}` – body như mục 3, không có `branchId`. Gửi `status` thì bị bỏ qua.

`200 OK`: phần tử như mục 2. Lỗi: `400`; `403`; `404`; `409`; `422` (thêm: thiết bị đã thanh lý).

## 5. Thanh lý

`POST /api/v1/equipment/{id}/retire` – không có body.

`200 OK`: phần tử như mục 2, `status = "RETIRED"`. Lỗi: `403`; `404`; `422` đã thanh lý, hoặc còn phiếu mở.

## 6. Báo hỏng

`POST /api/v1/equipment/{id}/breakdowns`

```json
{ "issue": "Băng chạy bị trượt khi chạy trên 10 km/h" }
```

`201 Created`: phiếu như mục 8, `status = "REPORTED"`; kèm `equipmentStatus = "BROKEN"`.

Thiết bị `GOOD` đang có phiếu `SCHEDULED` hẹn trước (UC-F11.3 A1): `200 OK`, trả phiếu đã hẹn với `issue` đã nối thêm dòng báo hỏng, `equipmentStatus = "BROKEN"`.

Lỗi: `400`; `401`; `403`; `404`; `409` thiết bị đã `BROKEN` hoặc `MAINTENANCE`; `422` thiết bị đã thanh lý.

## 7. Quản lý tạo lịch bảo trì

`POST /api/v1/equipment/{id}/maintenance-logs`

```json
{ "issue": "Tra dầu băng chạy định kỳ", "scheduledDate": "2026-12-15" }
```

`201 Created`: phiếu như mục 8, `status = "SCHEDULED"`; `equipmentStatus` giữ nguyên (`GOOD`).

Lỗi: `400`; `403`; `404`; `409` đã có phiếu mở; `422` ngày hẹn trước hôm nay, thiết bị đã thanh lý.

## 8. Lịch sử bảo trì của một thiết bị

`GET /api/v1/equipment/{id}/maintenance-logs?page=0&size=20`

`200 OK`: `PageResponse`, sắp `createdAt` giảm dần, mỗi phần tử:

```json
{
  "id": 40, "equipmentId": 11, "equipmentName": "Máy chạy bộ T1", "equipmentCode": "TB-001", "roomName": "Khu Gym",
  "issue": "Băng chạy bị trượt", "status": "DONE",
  "reportedBy": 7, "reportedByName": "Trần Văn HLV", "reportedDate": "2026-12-03",
  "scheduledDate": "2026-12-04", "completedDate": "2026-12-05", "cost": 350000,
  "createdAt": "2026-12-03T02:15:00Z"
}
```

`cost` là `null` khi người gọi là lễ tân hoặc huấn luyện viên (BR-F11-15), ở cả mục 8, 9 và các phản hồi phiếu khác.

Lỗi: `401`, `403`, `404`.

## 9. Lịch bảo trì của chi nhánh

`GET /api/v1/maintenance-logs?status=SCHEDULED&from=2026-12-01&to=2026-12-31&branchId=1&page=0&size=20`

- Không truyền `status` thì trả mọi phiếu mở (`REPORTED`, `SCHEDULED`, `IN_PROGRESS`); truyền `DONE` để xem phiếu đã xong.
- `from`, `to` lọc theo `scheduledDate`; có lọc ngày thì phiếu chưa hẹn bị loại.
- Sắp: `scheduledDate` tăng dần, phiếu chưa hẹn cuối cùng, rồi `createdAt` (BR-F11-10).

`200 OK`: `PageResponse` phần tử như mục 8. Lỗi: `400` (`from` sau `to`, trạng thái sai), `401`, `403`.

## 10. Hẹn ngày, hẹn lại

`POST /api/v1/maintenance-logs/{id}/schedule`

```json
{ "scheduledDate": "2026-12-07" }
```

`200 OK`: phiếu như mục 8, kèm `equipmentStatus`. Lỗi: `400`; `403`; `404`; `409` phiếu `IN_PROGRESS`, `DONE` hoặc cập nhật đồng thời; `422` ngày trước hôm nay.

## 11. Bắt đầu sửa

`POST /api/v1/maintenance-logs/{id}/start` – không có body.

`200 OK`: phiếu `IN_PROGRESS`, `equipmentStatus = "MAINTENANCE"`. Lỗi: `403`; `404`; `409` phiếu đã `IN_PROGRESS` hoặc `DONE`.

## 12. Hoàn tất

`POST /api/v1/maintenance-logs/{id}/complete`

```json
{ "completedDate": "2026-12-05", "cost": 350000, "falseAlarm": false }
```

- `falseAlarm` (`boolean`, không bắt buộc, mặc định `false`): đánh dấu phiếu báo nhầm (máy thật ra không hỏng, spec mục 6 giả định 5). Gửi thiếu trường này thì API chạy như hoàn tất thường.
- Khi `falseAlarm = true`: chi phí bắt buộc bằng `0` (bỏ trống `cost` được tự đặt về `0`; gửi `cost > 0` trả `422` *"Phiếu báo nhầm phải có chi phí bằng 0."*). Server tự thêm tiền tố `"Báo nhầm: "` vào đầu `issue` nếu `issue` chưa bắt đầu bằng `"Báo nhầm"`.

`200 OK`: phiếu `DONE`, `equipmentStatus = "GOOD"`. Lỗi: `400` thiếu ngày, chi phí âm; `403`; `404`; `409` phiếu đã `DONE`; `422` ngày ngoài khoảng [ngày báo hỏng, hôm nay], hoặc `falseAlarm = true` với `cost > 0`.
