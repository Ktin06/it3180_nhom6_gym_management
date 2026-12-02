# API contract: F15 – Bảo lưu và chuyển nhượng gói

File này là **mục G** của SRS. Mọi API có `Authorization: Bearer <access_token>`, lỗi trả `ProblemDetail` tiếng Việt.

Vai trò viết tắt: LT = Lễ tân, QL = Quản lý chi nhánh, CC = Chủ chuỗi.

CC không làm việc tại quầy (BR-F18-05, chốt lại 02/12): API 1, 6 và thu tiền F5 trả `403` cho CC. CC chỉ xem, duyệt, từ chối, kết thúc sớm. Hủy hóa đơn phí theo quyền có sẵn của F5 (BR-F5-06).

| # | Phương thức và đường dẫn | Vai trò | UC |
| --- | --- | --- | --- |
| 1 | `POST /api/v1/membership-freezes` | LT, QL | UC-F15.1 |
| 2 | `POST /api/v1/membership-freezes/{id}/approve` | QL, CC | UC-F15.2 |
| 3 | `POST /api/v1/membership-freezes/{id}/reject` | QL, CC | UC-F15.2 A1 |
| 4 | `POST /api/v1/membership-freezes/{id}/cancel` | LT (chỉ `PENDING`), QL, CC | UC-F15.3 |
| 5 | `GET /api/v1/membership-freezes` | LT, QL, CC | UC-F15.6 |
| 6 | `POST /api/v1/membership-transfers` | LT, QL | UC-F15.4 |
| 7 | `GET /api/v1/membership-transfers` | LT, QL, CC | UC-F15.6 |
| — | `POST /api/v1/invoices/{id}/payments` (có sẵn, F5) | LT, QL | UC-F15.5 |
| — | `PUT /api/v1/invoices/{id}/cancel` (có sẵn, F5) | LT, QL, CC | UC-F15.5 A2 |

## 1. Tạo yêu cầu bảo lưu

`POST /api/v1/membership-freezes`

```json
{ "membershipId": 12, "fromDate": "2026-12-10", "toDate": "2026-12-24", "reason": "Đi công tác" }
```

`201 Created`

```json
{
  "id": 5, "membershipId": 12, "memberId": 30, "memberName": "Nguyễn Văn A", "packageName": "Gói 3 tháng",
  "fromDate": "2026-12-10", "toDate": "2026-12-24", "days": 15, "reason": "Đi công tác",
  "status": "PENDING", "requestedBy": 7, "requestedByName": "Lễ tân B", "createdAt": "2026-12-01T03:00:00Z"
}
```

Lỗi: `400` (E1), `401`, `403` (E2), `404` (E3), `409` (E4 đã có yêu cầu chờ), `422` (E5, xem spec UC-F15.1).

## 2. Duyệt

`POST /api/v1/membership-freezes/{id}/approve` – không có body.

`200 OK`

```json
{ "id": 5, "status": "APPROVED", "approvedBy": 3, "decidedAt": "2026-12-01T04:00:00Z",
  "membershipStatus": "ACTIVE", "membershipEndDate": "2027-01-29",
  "shiftedUpcoming": [ { "membershipId": 19, "startDate": "2027-01-30", "endDate": "2027-02-28" } ] }
```

Lỗi: `403` lễ tân; `404`; `409` không còn `PENDING` hoặc duyệt trùng; `422` kiểm lại không đạt.

## 3. Từ chối

`POST /api/v1/membership-freezes/{id}/reject` – không có body.

`200 OK`: `{ "id": 5, "status": "REJECTED", "approvedBy": 3, "decidedAt": "..." }`

Lỗi: `403`, `404`, `409`.

## 4. Hủy yêu cầu hoặc kết thúc bảo lưu sớm

`POST /api/v1/membership-freezes/{id}/cancel` – không có body.

`200 OK`, yêu cầu `PENDING`, hoặc `APPROVED` có `from_date ≥ hôm nay`:

```json
{ "id": 5, "status": "CANCELLED", "membershipStatus": "ACTIVE", "membershipEndDate": "2027-01-14" }
```

`200 OK`, kết thúc sớm khi đang bảo lưu:

```json
{ "id": 5, "status": "APPROVED", "toDate": "2026-12-14", "returnedDays": 10,
  "membershipStatus": "ACTIVE", "membershipEndDate": "2027-01-19" }
```

Lỗi: `403` lễ tân với yêu cầu `APPROVED`; `404`; `409` đã `REJECTED`, `CANCELLED` hoặc đã qua `to_date`.

## 5. Danh sách yêu cầu bảo lưu

`GET /api/v1/membership-freezes?status=PENDING&memberId=30&page=0&size=20`

`200 OK`: `PageResponse` gồm các phần tử như mục 1, sắp `createdAt` giảm dần. Lọc theo chi nhánh của người gọi (CC thấy mọi chi nhánh, có thêm `branchId`).

## 6. Tạo chuyển nhượng

`POST /api/v1/membership-transfers`

```json
{ "fromMembershipId": 12, "toMemberId": 40 }
```

`201 Created`

```json
{
  "id": 3, "fromMembershipId": 12, "fromMemberId": 30, "fromMemberName": "Nguyễn Văn A",
  "toMemberId": 40, "toMemberName": "Trần Thị C", "packageName": "Gói 3 tháng",
  "endDate": "2027-01-14", "remainingSessions": null,
  "fee": 200000, "invoiceId": 88, "invoiceCode": "HD000088", "status": "PENDING"
}
```

Lỗi: `400`; `401`; `403`; `404`; `409` đã có chuyển nhượng chờ; `422` (E5, xem spec UC-F15.4).

## 7. Danh sách chuyển nhượng

`GET /api/v1/membership-transfers?status=PENDING&page=0&size=20` → `PageResponse` như mục 6, thêm `toMembershipId` khi `COMPLETED`.

## 8. Thay đổi ở API F5 có sẵn

- `POST /api/v1/invoices/{id}/payments`: hóa đơn có dòng `TRANSFER_FEE` thì `PaymentConfirmationDto` có thêm `completedTransfer: { "transferId": 3, "toMembershipId": 51 }`. Gói hết buổi giữa chừng trả `422` *"Gói tập đã hết buổi hoặc không còn sử dụng được. Yêu cầu chuyển nhượng và hóa đơn phí đã bị hủy."* (research R4).
- `PUT /api/v1/invoices/{id}/cancel`: không đổi đầu ra; chuyển nhượng `PENDING` đi kèm chuyển `CANCELLED`.
