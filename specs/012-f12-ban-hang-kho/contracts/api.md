# API contract: F12 – Bán hàng tại quầy (POS) và kho

File này là **mục G** của SRS. Mọi API có `Authorization: Bearer <access_token>`, lỗi trả `ProblemDetail` tiếng Việt.

Vai trò viết tắt: LT = Lễ tân, QL = Quản lý chi nhánh, CC = Chủ chuỗi.

| # | Phương thức và đường dẫn | Vai trò | UC | Issue |
| --- | --- | --- | --- | --- |
| 1 | `POST /api/v1/products` | CC | UC-F12.1 | S3-35 |
| 2 | `PUT /api/v1/products/{id}` | CC | UC-F12.1 | S3-35 |
| 3 | `PUT /api/v1/products/{id}/deactivate` | CC | UC-F12.1 | S3-35 |
| 4 | `PUT /api/v1/products/{id}/activate` | CC | UC-F12.1 | S3-35 |
| 5 | `GET /api/v1/inventories` | QL, CC | UC-F12.1, 4 | S3-35 |
| 6 | `GET /api/v1/inventories/summary` | QL, CC | UC-F12.4 | S3-35 |
| 7 | `POST /api/v1/inventories/imports` | QL, CC | UC-F12.2 | S3-35 |
| 8 | `POST /api/v1/inventories/adjustments` | QL, CC | UC-F12.3 | S3-35 |
| 9 | `PUT /api/v1/inventories/min-quantity` | QL, CC | UC-F12.3 | S3-35 |
| 10 | `GET /api/v1/inventories/movements` | QL, CC | UC-F12.4 | S3-35 |
| 11 | `GET /api/v1/pos/products` | LT, QL | UC-F12.5 | S3-36 |
| 12 | `POST /api/v1/pos/invoices` | LT, QL | UC-F12.5 | S3-36 |
| — | `POST /api/v1/invoices/{id}/promotion`, `DELETE …/promotion` (F14) | LT, QL, CC | UC-F12.5 A1 | S3-33 |
| — | `GET /api/v1/invoices/{id}/vietqr` (F5, có sẵn) | LT, QL | UC-F12.6 | — |
| — | `POST /api/v1/invoices/{id}/payments` (F5, có sẵn; gọi trừ kho) | LT, QL | UC-F12.6 | việc của Hùng Lân |
| — | `PUT /api/v1/invoices/{id}/cancel` (F5, có sẵn; không đổi kho) | LT, QL, CC | UC-F12.5 A2 | — |

Hàm nội bộ (không phải API): `InventoryService.deductForPaidInvoice(invoiceId, branchId, lines, userId)` (research R4), gọi từ `InvoiceService.pay()`.

## 1. Tạo sản phẩm

`POST /api/v1/products`

```json
{ "sku": "nuoc-suoi-500", "name": "Nước suối 500ml", "unit": "chai", "price": 10000 }
```

`201 Created`: `ProductDto`

```json
{ "id": 12, "sku": "NUOC-SUOI-500", "name": "Nước suối 500ml", "unit": "chai", "price": 10000,
  "status": "ACTIVE", "createdAt": "2026-12-03T02:00:00Z", "updatedAt": "2026-12-03T02:00:00Z" }
```

Lỗi: `400` (E1), `401`, `403` (E2), `409` mã hàng đã tồn tại (E4), `422` giá ngoài 0–100.000.000 (E5).

## 2. Sửa sản phẩm

`PUT /api/v1/products/{id}`

```json
{ "name": "Nước suối 500ml", "unit": "chai", "price": 12000 }
```

Gửi đủ ba trường (thay toàn bộ). Không có `sku`, `status`; gửi kèm thì bị bỏ qua.

`200 OK`: `ProductDto`. Lỗi: `400`, `403`, `404`, `422`.

## 3, 4. Ngừng bán, mở bán

`PUT /api/v1/products/{id}/deactivate`, `PUT /api/v1/products/{id}/activate` – không có body.

`200 OK`: `ProductDto`. Lỗi: `403`, `404`; `422` *"Sản phẩm đã ở trạng thái này."*

## 5. Bảng tồn kho

`GET /api/v1/inventories?branchId=1&q=nuoc&stockStatus=LOW,OUT&productStatus=ACTIVE&page=0&size=20`

- `branchId`: CC bắt buộc; QL bị bỏ qua.
- `q`: một phần mã hàng hoặc tên, không phân biệt hoa thường.
- `stockStatus` (không bắt buộc, nhiều giá trị): `OK`, `LOW`, `OUT`.
- `productStatus` (không bắt buộc): `ACTIVE`, `INACTIVE`; bỏ trống = cả hai.
- Sắp: `OUT`, `LOW`, `OK`, rồi tên (research R6).

`200 OK`: `PageResponse<InventoryRowDto>`

```json
{ "content": [
    { "productId": 12, "sku": "NUOC-SUOI-500", "name": "Nước suối 500ml", "unit": "chai", "price": 10000,
      "productStatus": "ACTIVE", "branchId": 1, "quantity": 18, "minQuantity": 24, "stockStatus": "LOW" }
  ], "page": 0, "size": 20, "totalElements": 1, "totalPages": 1 }
```

Sản phẩm chưa có dòng tồn ở chi nhánh: `quantity = 0`, `minQuantity = 0`, `stockStatus = OUT`.

Lỗi: `400` (CC thiếu `branchId`, tham số sai), `403`, `404` chi nhánh không tồn tại.

## 6. Số sản phẩm cần nhập

`GET /api/v1/inventories/summary?branchId=1`

`200 OK`

```json
{ "branchId": 1, "lowCount": 1, "outCount": 2, "needRestockCount": 3 }
```

Chỉ đếm sản phẩm `ACTIVE` (BR-F12-07).

## 7. Nhập hàng

`POST /api/v1/inventories/imports`

```json
{ "branchId": null, "productId": 12, "quantity": 48, "unitCost": 6000, "note": "Nhập lô đầu tháng" }
```

`201 Created`: `StockMovementDto` kèm tồn mới

```json
{ "id": 301, "branchId": 1, "productId": 12, "productName": "Nước suối 500ml", "type": "IN", "quantity": 48,
  "signedQuantity": 48, "unitCost": 6000, "invoiceId": null, "invoiceCode": null, "note": "Nhập lô đầu tháng",
  "createdBy": 5, "createdByName": "Nguyễn Văn Quản", "createdAt": "2026-12-03T02:10:00Z", "quantityAfter": 48 }
```

Lỗi: `400`, `403`, `404` sản phẩm hoặc chi nhánh không tồn tại, `422` (E5 UC-F12.2).

## 8. Điều chỉnh kho

`POST /api/v1/inventories/adjustments`

```json
{ "branchId": null, "productId": 12, "change": -2, "note": "Vỡ 2 chai" }
```

`change` là số chênh lệch có dấu; giao diện tính từ số đếm thực tế (BR-F12-05).

`201 Created`: `StockMovementDto` với `type = ADJUST`, `quantity = -2`, `signedQuantity = -2`, `quantityAfter`.

Lỗi: `400` (thiếu lý do), `403`, `404`, `422` (bằng 0, vượt giới hạn, tồn sau âm).

## 9. Đặt mức cảnh báo

`PUT /api/v1/inventories/min-quantity`

```json
{ "branchId": null, "productId": 12, "minQuantity": 24 }
```

`200 OK`: `InventoryRowDto` của sản phẩm đó. Lỗi: `400`, `403`, `404`, `422` ngoài 0–100.000.

## 10. Lịch sử kho

`GET /api/v1/inventories/movements?branchId=1&productId=12&type=OUT&fromDate=2026-12-01&toDate=2026-12-03&page=0&size=20`

- `productId` bắt buộc; `type` (`IN`, `OUT`, `ADJUST`), `fromDate`, `toDate` (ngày Việt Nam, tính cả hai đầu) không bắt buộc.
- Sắp `createdAt` giảm dần, rồi `id` giảm dần.

`200 OK`: `PageResponse<StockMovementDto>` (không có `quantityAfter`).

Lỗi: `400` (`fromDate` sau `toDate`, `size` ngoài 1–100), `403`, `404` sản phẩm không tồn tại.

## 11. Hàng đang bán kèm tồn (màn M-12b)

`GET /api/v1/pos/products?q=nuoc`

Chi nhánh luôn là chi nhánh của người gọi. Chỉ sản phẩm `ACTIVE`, sắp theo tên, không phân trang (vài trăm món).

`200 OK`

```json
[ { "productId": 12, "sku": "NUOC-SUOI-500", "name": "Nước suối 500ml", "unit": "chai", "price": 10000, "quantity": 20 },
  { "productId": 15, "sku": "KHAN", "name": "Khăn tập", "unit": "cái", "price": 50000, "quantity": 0 } ]
```

Lỗi: `401`, `403` (CC, huấn luyện viên, hội viên).

## 12. Lập hóa đơn bán hàng

`POST /api/v1/pos/invoices`

```json
{ "items": [ { "productId": 12, "quantity": 2 }, { "productId": 20, "quantity": 1 } ] }
```

Không có trường giá, tổng tiền, mã giảm giá (S7, BR-F14-14). Gửi kèm thì bị bỏ qua.

`201 Created`: `PosInvoiceDto`

```json
{ "invoiceId": 120, "invoiceCode": "HD000120", "status": "PENDING", 
  "items": [
    { "invoiceItemId": 501, "productId": 12, "description": "Nước suối 500ml", "quantity": 2, "unitPrice": 10000, "amount": 20000, "discountAmount": 0 },
    { "invoiceItemId": 502, "productId": 20, "description": "Găng tay", "quantity": 1, "unitPrice": 150000, "amount": 150000, "discountAmount": 0 } ],
  "subtotal": 170000, "discount": 0, "total": 170000 }
```

Lỗi: `400` (giỏ rỗng, quá 30 dòng, trùng sản phẩm, số lượng ngoài 1–999), `401`, `403`, `404` sản phẩm không tồn tại, `422` (ngừng bán, không đủ hàng).

Hóa đơn luôn có `member_id` rỗng (BR-F12-16).

## Thu tiền (F5, có sẵn) – thêm hành vi

`POST /api/v1/invoices/{id}/payments` giữ nguyên request, response của F5. Thêm:

- Hóa đơn có dòng `PRODUCT`: trừ kho trong cùng giao dịch (BR-F12-09).
- Lỗi mới `422`: *"Không đủ hàng: {tên} chỉ còn {tồn} {đơn vị}. Hủy hóa đơn này và lập hóa đơn mới."*
