# Quickstart: chạy thử F12

Kịch bản chứng minh F12 chạy đúng từ đầu đến cuối. Dùng làm khung cho collection Postman `postman/f12-ban-hang-kho.postman_collection.json` và nghiệm thu chéo (S3-50).

## Chuẩn bị

- Backend chạy profile `local` (`docker compose up -d`, `./mvnw spring-boot:run -Dspring-boot.run.profiles=local`).
- Dữ liệu mẫu (S3-13) có, ở chi nhánh 1:
  - `NUOC-SUOI-500` "Nước suối 500ml", chai, 10.000, tồn 20, mức 24 (Sắp hết).
  - `GANG-TAY` "Găng tay", đôi, 150.000, tồn 5, mức 2 (Còn hàng).
  - `KHAN` "Khăn tập", cái, 50.000, tồn 0 (Hết hàng).
  - `BANH-PROTEIN` đã ngừng bán, tồn 3.
  - Mã giảm giá `GIAM50K` (F14) đang chạy.
- Token của lễ tân, quản lý chi nhánh 1, chủ chuỗi, huấn luyện viên.

## Kịch bản kho (S3-35)

| # | Thao tác | Kết quả mong đợi | Chứng minh |
| --- | --- | --- | --- |
| 1 | CC `POST /products` mã `binh-nuoc`, giá 80.000 | `201`, `sku = BINH-NUOC` | AC-F12.1.1-01 |
| 2 | Gửi lại `Binh-Nuoc` | `409` | AC-F12.1.1-02 |
| 3 | Lễ tân `POST /products`; `GET /inventories`; QL `POST /products` | `403`, `403`, `403` | AC-F12.1.1-09, AC-F12.4.1-06 |
| 4 | QL `GET /inventories` | `BINH-NUOC` tồn 0 "Hết hàng"; `NUOC-SUOI-500` "Sắp hết"; `KHAN` "Hết hàng" | AC-F12.4.1-01 |
| 5 | QL `POST /inventories/imports` `BINH-NUOC` 10, giá nhập 50.000 | `201`, `quantityAfter = 10` | AC-F12.2.1-01 |
| 6 | QL `POST /inventories/adjustments` `NUOC-SUOI-500` −21 | `422` "Tồn hiện tại: 20" | AC-F12.3.1-03 |
| 7 | QL điều chỉnh −2, lý do "Vỡ 2 chai" | `201`, tồn 18; F17 có `ADJUST_STOCK` | AC-F12.3.1-01, -06 |
| 8 | QL `PUT /inventories/min-quantity` `GANG-TAY` 5 | `200`; `GANG-TAY` thành "Còn hàng" (5 = 5) | AC-F12.3.2-01, AC-F12.4.1-01 |
| 9 | CC `PUT /products/{NUOC}` giá 12.000 | `200`; F17 có `UPDATE` giá cũ, mới | AC-F12.1.1-10 |
| 10 | QL `GET /inventories/movements?productId={NUOC}` | Dòng `ADJUST −2` trước dòng nhập mẫu | AC-F12.4.1-04 |

## Kịch bản bán hàng (S3-36, cần N2, phần gọi trừ kho trong `pay()`, M-14b)

| # | Thao tác | Kết quả mong đợi | Chứng minh |
| --- | --- | --- | --- |
| 1 | Lễ tân `GET /pos/products` | Có nước (tồn 18), khăn (tồn 0); không có bánh protein | AC-F12.5.1-08 |
| 2 | `POST /pos/invoices` 2 nước + 1 găng, kèm `"unitPrice": 1` | `201`, hóa đơn có `member_id` rỗng, `total = 174000` (giá nước 12.000 sau bước 9); tồn không đổi | AC-F12.5.1-01, -02 |
| 3 | `POST /pos/invoices` 6 găng; 1 khăn; 1 bánh protein | `422` "chỉ còn 5 đôi"; `422` "đã hết hàng"; `422` "đã ngừng bán" | AC-F12.5.1-03, -06 |
| 4 | `POST /invoices/{id}/promotion` `GIAM50K` trên hóa đơn bước 2 | `200`, `total = 124000` | AC-F12.5.1-09 |
| 5 | `POST /invoices/{id}/payments` tiền mặt | `200`, `PAID`; tồn nước 16, găng 4; 2 dòng `OUT` có `invoiceId` | AC-F12.6.1-01 |
| 6 | Lập hai hóa đơn, mỗi hóa đơn 4 găng; thu tiền lần lượt | Hóa đơn đầu `PAID`, tồn 0; hóa đơn sau `422` "Không đủ hàng", vẫn `PENDING` | AC-F12.5.1-04, AC-F12.6.1-03 |
| 7 | `PUT /invoices/{id}/cancel` hóa đơn sau | `CANCELLED`; tồn vẫn 0; không có dòng kho mới | AC-F12.5.1-10 |
| 8 | QL hoàn tiền hóa đơn bước 5 | `REFUNDED`; tồn không đổi | AC-F12.3.1-07 |
| 9 | Huấn luyện viên, chủ chuỗi `POST /pos/invoices` | `403` | AC-F12.5.1-07 |

## Kiểm thử tự động

```bash
cd backend
JAVA_TOOL_OPTIONS=-Duser.timezone=Asia/Ho_Chi_Minh ./mvnw test -Dtest='Product*Test,Inventory*Test,Pos*Test'
```

Kiểm thử mang mã TC ở đầu `@DisplayName`, ví dụ `TC-F12.6.1-03a`.
