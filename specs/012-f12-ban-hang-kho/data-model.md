# Data model: F12 – Bán hàng tại quầy (POS) và kho

Nguồn: `erd-v2.dbml`, migration `V6_01`, `V6_02`, `V6_03`, `V6_05`, `V6_06`, `V8_03`. **Không có migration mới** (research R1).
File này là **mục F** của SRS; khi xuất SRS, mỗi bảng dưới đây đặt vào mục F của UC ghi ở cột "Dùng ở".

## 1. Bảng và cột

### `products` (V6_01) – danh mục chung toàn chuỗi

| Tên cột | Kiểu dữ liệu | Ràng buộc | Ý nghĩa / Ghi chú | Dùng ở |
| --- | --- | --- | --- | --- |
| `id` | `bigint` | PK, Generated Always | | UC-F12.1–6 |
| `sku` | `varchar(50)` | NOT NULL, UNIQUE | Mã hàng, lưu chữ in hoa, `^[A-Z0-9-]{1,50}$` (kiểm ở service, BR-F12-01). Không sửa | UC-F12.1, 4, 5 |
| `name` | `varchar(255)` | NOT NULL | Chép vào `invoice_items.description` lúc lập hóa đơn | UC-F12.1, 4, 5 |
| `price` | `integer` | NOT NULL, CHECK `price >= 0` | Giá bán, VND. Service đòi ≤ 100.000.000 (BR-F12-02) | UC-F12.1, 5 |
| `unit` | `varchar(20)` | | Đơn vị tính ("chai", "đôi"); hiện trong câu lỗi thiếu hàng | UC-F12.1, 5, 6 |
| `status` | `varchar(20)` | NOT NULL, mặc định `ACTIVE`, CHECK IN (`ACTIVE`,`INACTIVE`) | `INACTIVE` = ngừng bán, không xóa (BR-F12-15) | UC-F12.1, 2, 4, 5 |
| `created_at`, `updated_at` | `timestamptz` | NOT NULL | UTC | |

Không có `branch_id` (danh mục chung, quy tắc mã số 9 áp cho `inventories`, `stock_movements`). Không có `version` (research R1).

### `inventories` (V6_02) – tồn theo chi nhánh

| Tên cột | Kiểu dữ liệu | Ràng buộc | Ý nghĩa / Ghi chú | Dùng ở |
| --- | --- | --- | --- | --- |
| `id` | `bigint` | PK | `entity_id` của nhật ký `ADJUST_STOCK` | UC-F12.3 |
| `branch_id` | `bigint` | NOT NULL, FK `branches.id` (V8_03) | | UC-F12.2–6 |
| `product_id` | `bigint` | NOT NULL, FK `products.id`; UNIQUE (`branch_id`, `product_id`) | Mỗi (chi nhánh, sản phẩm) một dòng; tạo lúc nhập hoặc đặt mức cảnh báo lần đầu | UC-F12.2–6 |
| `quantity` | `integer` | NOT NULL, mặc định 0, CHECK `quantity >= 0` | Tồn hiện tại. Tăng khi `IN`, giảm khi `OUT`, cộng có dấu khi `ADJUST` | UC-F12.2–6 |
| `min_quantity` | `integer` | NOT NULL, mặc định 0, CHECK `min_quantity >= 0` | Mức cảnh báo (BR-F12-06, BR-F12-07). Service đòi ≤ 100.000 | UC-F12.3, 4 |
| `version` | `integer` | NOT NULL, mặc định 0 | `@Version`; thay đổi tồn đi qua khóa bi quan (research R5) | UC-F12.2, 3, 6 |
| `created_at`, `updated_at` | `timestamptz` | NOT NULL | UTC | |

### `stock_movements` (V6_03) – lịch sử kho, chỉ thêm

| Tên cột | Kiểu dữ liệu | Ràng buộc | Ý nghĩa / Ghi chú | Dùng ở |
| --- | --- | --- | --- | --- |
| `id` | `bigint` | PK | | UC-F12.2, 3, 4, 6 |
| `branch_id` | `bigint` | NOT NULL, FK `branches.id` | | UC-F12.2, 3, 4, 6 |
| `product_id` | `bigint` | NOT NULL, FK `products.id` | | UC-F12.2, 3, 4, 6 |
| `invoice_id` | `bigint` | FK `invoices.id` | Chỉ có với `OUT` (bán hàng) | UC-F12.4, 6 |
| `created_by` | `bigint` | NOT NULL, FK `users.id` | Người nhập, điều chỉnh, hoặc người thu tiền (`OUT`) | UC-F12.2, 3, 4, 6 |
| `type` | `varchar(20)` | NOT NULL, CHECK IN (`IN`,`OUT`,`ADJUST`) | | UC-F12.2, 3, 4, 6 |
| `quantity` | `integer` | NOT NULL, CHECK `(type = 'ADJUST' AND quantity <> 0) OR quantity > 0` | `IN`, `OUT` số dương; `ADJUST` có dấu (BR-F12-05) | UC-F12.2, 3, 4, 6 |
| `unit_cost` | `integer` | CHECK `unit_cost IS NULL OR (type = 'IN' AND unit_cost >= 0)` | Giá nhập, chỉ `IN`, không bắt buộc | UC-F12.2, 4 |
| `note` | `text` | | Ghi chú nhập (≤ 500); lý do điều chỉnh (bắt buộc, ≤ 500) | UC-F12.2, 3, 4 |
| `created_at`, `updated_at` | `timestamptz` | NOT NULL | UTC; lọc theo ngày Việt Nam | UC-F12.4 |

Chỉ mục có sẵn: `ix_stock_movements_branch_product_created_at` (lịch sử kho), `ix_stock_movements_invoice_id`.

### Cột của bảng khác (qua hàm của N2, F5, N3)

| Bảng | Cột | F12 làm gì | Dùng ở |
| --- | --- | --- | --- |
| `invoices` | `branch_id`, `member_id`, `created_by`, `source = COUNTER`, `status = PENDING`, `subtotal`, `discount = 0`, `total` | Tạo qua hàm N2 (research R3). `member_id` luôn rỗng (BR-F12-16) | UC-F12.5 |
| `invoice_items` | `item_type = PRODUCT`, `product_id`, `description`, `quantity`, `unit_price`, `amount` | Tạo qua hàm N2; `description`, `unit_price` chép từ `products` lúc lập (BR-F12-03) | UC-F12.5 |
| `invoice_items` | `discount_amount` | F12 không ghi; F14 chia khi áp mã | UC-F12.5 A1 |
| `invoices` | `status`, `paid_at`; `payments` | F12 không ghi; F5 `pay()` ghi, cùng giao dịch với trừ kho | UC-F12.6 |
| `audit_logs` | `action`, `entity`, `entity_id`, `branch_id`, `old_value`, `new_value` | Ghi qua N3 (research R9) | UC-F12.1, 3 |

### Cột chỉ đọc

| Bảng | Cột | Vì sao | Dùng ở |
| --- | --- | --- | --- |
| `staff` | `branch_id` | Phạm vi chi nhánh của QL, LT | UC-F12.2–6 |
| `branches` | `id` | Kiểm chi nhánh chủ chuỗi chọn | UC-F12.2–4 |
| `users` | tên qua `staff.full_name` | Tên người thao tác trong lịch sử kho | UC-F12.4 |

## 2. Chuyển trạng thái

**Sản phẩm (`products.status`):**

```
ACTIVE ──ngừng bán──▶ INACTIVE
INACTIVE ──mở bán──▶ ACTIVE
```

**Tình trạng tồn (tính lúc xem, BR-F12-07), theo thứ tự:**

```
COALESCE(quantity, 0) = 0                     → OUT "Hết hàng"
COALESCE(quantity, 0) < COALESCE(min_quantity, 0) → LOW "Sắp hết"
còn lại                                        → OK  "Còn hàng"
```

**Hóa đơn bán hàng và kho:**

```
(lập)            ──▶ PENDING        tồn không đổi; chỉ kiểm đủ hàng
PENDING ──áp/gỡ mã (F14)──▶ PENDING  tồn không đổi
PENDING ──hủy (F5)──▶ CANCELLED      tồn không đổi, không có stock_movements
PENDING ──thu tiền (F5 pay)──▶ PAID  mỗi dòng PRODUCT: quantity −= n, thêm OUT(n, invoice_id); thiếu hàng thì 422, rollback
PAID ──hoàn tiền (F5)──▶ REFUNDED    tồn không đổi; QL tự ADJUST nếu hàng về lại
```

## 3. Thay đổi tồn theo loại

| Thao tác | `stock_movements` | `inventories.quantity` | Ví dụ (tồn 20) |
| --- | --- | --- | --- |
| Nhập 24, giá 6.000 | `IN`, `quantity = 24`, `unit_cost = 6000` | `+24` | 44 |
| Bán 2 (thu tiền HD000120) | `OUT`, `quantity = 2`, `invoice_id` = HD000120 | `−2` | 18 |
| Kiểm kê thiếu 2 | `ADJUST`, `quantity = -2`, `note` = lý do | `+(−2)` | 18 |
| Kiểm kê thừa 3 | `ADJUST`, `quantity = 3` | `+3` | 23 |

Lịch sử kho hiển thị số có dấu theo chiều: `IN` +, `OUT` −, `ADJUST` giữ dấu.

## 4. Kiểm tra dữ liệu (validation)

| Trường | Quy tắc | Lỗi |
| --- | --- | --- |
| `sku` (tạo) | Bắt buộc; sau `trim` và in hoa khớp `^[A-Z0-9-]{1,50}$` | 400 |
| `name` | Bắt buộc, 1–255 ký tự sau `trim` | 400 |
| `unit` | Không bắt buộc, ≤ 20 ký tự | 400 |
| `price` | Bắt buộc, số nguyên; 0–100.000.000 | 400 nếu thiếu, không phải số nguyên; 422 ngoài khoảng |
| `quantity` (nhập) | Bắt buộc, số nguyên; 1–100.000 | 400 / 422 |
| `unitCost` | Không bắt buộc; số nguyên ≥ 0 | 400 / 422 |
| `note` (nhập) | Không bắt buộc; ≤ 500 ký tự | 400 |
| `change` (điều chỉnh) | Bắt buộc, số nguyên; khác 0; −100.000 đến 100.000; tồn sau ≥ 0 | 400 / 422 |
| `note` (điều chỉnh) | Bắt buộc, 1–500 ký tự sau `trim` | 400 |
| `minQuantity` | Bắt buộc, số nguyên; 0–100.000 | 400 / 422 |
| `branchId` (kho) | QL: bỏ qua; CC: bắt buộc, phải tồn tại | 400 / 404 |
| `items` (lập hóa đơn) | 1–30 phần tử; `productId` không trùng | 400 |
| `items[].quantity` | Số nguyên 1–999 | 400 |
| Giá, thành tiền, tổng tiền trong request lập hóa đơn | Bỏ qua (không có trong DTO) | — |
