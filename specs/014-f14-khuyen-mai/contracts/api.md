# API contract: F14 – Khuyến mãi

File này là **mục G** của SRS. Mọi API có `Authorization: Bearer <access_token>`, lỗi trả `ProblemDetail` tiếng Việt.

Vai trò viết tắt: LT = Lễ tân, QL = Quản lý chi nhánh, CC = Chủ chuỗi.

| # | Phương thức và đường dẫn | Vai trò | UC |
| --- | --- | --- | --- |
| 1 | `POST /api/v1/promotions` | QL, CC | UC-F14.1 |
| 2 | `PUT /api/v1/promotions/{id}` | QL (mã chi nhánh mình), CC | UC-F14.2 |
| 3 | `PUT /api/v1/promotions/{id}/deactivate` | QL (mã chi nhánh mình), CC | UC-F14.2 |
| 4 | `PUT /api/v1/promotions/{id}/activate` | QL (mã chi nhánh mình), CC | UC-F14.2 |
| 5 | `GET /api/v1/promotions` | QL, CC | UC-F14.3 |
| 6 | `GET /api/v1/promotions/{id}` | QL, CC | UC-F14.2, 3 |
| 7 | `POST /api/v1/invoices/{invoiceId}/promotion` | LT, QL, CC | UC-F14.4 |
| 8 | `DELETE /api/v1/invoices/{invoiceId}/promotion` | LT, QL, CC | UC-F14.5 |
| — | `PUT /api/v1/invoices/{id}/cancel` (có sẵn, F5) | LT, QL, CC | UC-F14.5 A1 |

## 1. Tạo mã

`POST /api/v1/promotions`

```json
{
  "code": "he2026", "type": "PERCENT", "value": 10, "maxDiscount": 150000, "minAmount": 500000,
  "startAt": "2026-12-01T00:00:00+07:00", "endAt": "2026-12-31T23:59:00+07:00",
  "usageLimit": 100, "branchId": null
}
```

`branchId` chỉ có tác dụng với CC (rỗng = toàn chuỗi); QL gửi thì bị bỏ qua.

`201 Created`: `PromotionDto`

```json
{
  "id": 7, "code": "HE2026", "type": "PERCENT", "value": 10, "maxDiscount": 150000, "minAmount": 500000,
  "startAt": "2026-12-01T00:00:00+07:00", "endAt": "2026-12-31T23:59:00+07:00",
  "usageLimit": 100, "usedCount": 0, "remainingUses": 100,
  "branchId": 1, "branchName": "Chi nhánh Bách Khoa",
  "status": "ACTIVE", "displayStatus": "RUNNING", "version": 0,
  "createdAt": "2026-12-02T03:00:00Z", "updatedAt": "2026-12-02T03:00:00Z"
}
```

`remainingUses` rỗng khi `usageLimit` rỗng. `displayStatus` theo BR-F14-13.

Lỗi: `400` (E1), `401`, `403` (E2), `409` mã đã tồn tại (E4), `422` (E5, xem spec UC-F14.1).

## 2. Sửa mã

`PUT /api/v1/promotions/{id}`

```json
{
  "type": "PERCENT", "value": 10, "maxDiscount": 150000, "minAmount": 500000,
  "startAt": "2026-12-01T00:00:00+07:00", "endAt": "2027-01-15T23:59:00+07:00",
  "usageLimit": 150, "version": 3
}
```

Gửi đủ các trường sửa được (thay toàn bộ). Không có `code`, `branchId`, `usedCount`, `status`.

`200 OK`: `PromotionDto` sau khi sửa.

Lỗi: `400`; `403` QL sửa mã toàn chuỗi; `404` mã không có hoặc của chi nhánh khác; `409` `version` cũ; `422` (E5, xem spec UC-F14.2).

## 3, 4. Ngừng, mở lại

`PUT /api/v1/promotions/{id}/deactivate`, `PUT /api/v1/promotions/{id}/activate` – không có body.

`200 OK`: `PromotionDto` với `status` mới.

Lỗi: `403`, `404` như mục 2; `422` *"Mã khuyến mãi đã ở trạng thái này."*

## 5. Danh sách mã

`GET /api/v1/promotions?status=RUNNING&q=he&branchId=1&page=0&size=20`

- `status` (không bắt buộc): `RUNNING`, `SCHEDULED`, `EXPIRED`, `USED_UP`, `INACTIVE`.
- `q` (không bắt buộc): một phần mã, không phân biệt hoa thường.
- `branchId` (chỉ CC): lọc theo chi nhánh; QL gửi thì bị bỏ qua.
- `size` 1–100, mặc định 20.

`200 OK`: `PageResponse<PromotionDto>`, sắp `createdAt` giảm dần. QL thấy mã chi nhánh mình và mã toàn chuỗi; CC thấy mọi mã.

Lỗi: `400` `status` sai; `401`; `403`.

## 6. Xem một mã

`GET /api/v1/promotions/{id}` → `200 OK`: `PromotionDto`. Lỗi: `403`; `404` mã không có hoặc của chi nhánh khác.

## 7. Áp mã vào hóa đơn chờ

`POST /api/v1/invoices/{invoiceId}/promotion`

```json
{ "code": " he2026 " }
```

`200 OK`: `InvoiceDiscountDto`

```json
{
  "invoiceId": 88, "invoiceCode": "HD000088", "status": "PENDING",
  "promotionId": 7, "promotionCode": "HE2026",
  "subtotal": 2000000, "discount": 150000, "total": 1850000,
  "items": [
    { "id": 120, "itemType": "PACKAGE", "description": "Gói PT 10 buổi", "amount": 2000000, "discountAmount": 150000 }
  ]
}
```

Lỗi: `400` mã rỗng hoặc quá 50 ký tự; `401`; `403` HLV, hội viên; `404` hóa đơn không có hoặc ngoài chi nhánh; `409` hóa đơn vừa bị người khác cập nhật; `422` (E5, mỗi trường hợp một câu, xem spec UC-F14.4).

## 8. Gỡ mã

`DELETE /api/v1/invoices/{invoiceId}/promotion` – không có body.

`200 OK`: `InvoiceDiscountDto` với `promotionId`, `promotionCode` rỗng, `discount = 0`, `total = subtotal`, mọi `discountAmount = 0`.

Lỗi: `401`; `403`; `404`; `409`; `422` *"Chỉ gỡ mã khỏi hóa đơn đang chờ thanh toán."* hoặc *"Hóa đơn chưa áp mã khuyến mãi."*

## 9. Thay đổi ở API có sẵn (Hùng Lân)

- `PUT /api/v1/invoices/{id}/cancel` (F5) và tác vụ tự hủy hóa đơn F7: không đổi đầu ra; hóa đơn có mã thì `promotions.used_count` giảm 1 trong cùng giao dịch (research R4).
- `GET /api/v1/invoices/{id}` (F5): `InvoiceDetailDto` đã có `discount` và `discountAmount` từng dòng; **thêm** `promotionCode` (rỗng nếu chưa áp) để M-14b biết hóa đơn đang có mã nào khi mở lại trang (BR-F14-15).
- `GET /api/v1/invoices/{id}/pdf` (F5): dòng tổng in "Giảm giá (HE2026): 150.000 đ" khi có mã (BR-F14-15).

## 10. Hàm nội bộ (không phải API)

```java
// vn.edu.hust.nhom6.gym.feature.promotion.service.PromotionUsageService – Gia Bảo
@Transactional(propagation = Propagation.MANDATORY)
public void release(Long promotionId)   // InvoiceService.cancel, PortalInvoiceService.cancelIfPending gọi khi promotionId != null

// vn.edu.hust.nhom6.gym.feature.invoice.entity.Invoice – Hùng Lân (N2)
public void applyDiscount(Long promotionId, int discount)  // chia discount_amount theo BR-F14-05
public void clearDiscount()
```
