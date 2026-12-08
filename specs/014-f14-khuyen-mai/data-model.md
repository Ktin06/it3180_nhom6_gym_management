# Data model: F14 – Khuyến mãi

Nguồn: `erd-v2.dbml`, migration `V6_04`, `V6_05`, `V6_06`, `V8_03`. **Không có migration mới** (research R1).
File này là **mục F** của SRS; khi xuất SRS, mỗi bảng dưới đây đặt vào mục F của UC ghi ở cột "Dùng ở".

## 1. Bảng và cột

### `promotions` (V6_04)

| Tên cột | Kiểu dữ liệu | Ràng buộc | Ý nghĩa / Ghi chú | Dùng ở |
| --- | --- | --- | --- | --- |
| `id` | `bigint` | PK, Generated Always | | UC-F14.1–5 |
| `branch_id` | `bigint` | FK `branches.id` (V8_03) | Rỗng = toàn chuỗi. Quản lý tạo thì = chi nhánh của quản lý | UC-F14.1, 3, 4 |
| `code` | `varchar(50)` | NOT NULL, UNIQUE | Lưu chữ in hoa, `^[A-Z0-9-]{3,50}$` (kiểm ở service, BR-F14-01). Không sửa | UC-F14.1, 4 |
| `type` | `varchar(20)` | NOT NULL, CHECK IN (`PERCENT`,`FIXED`) | | UC-F14.1, 2 |
| `value` | `integer` | NOT NULL, CHECK `PERCENT` 1–100, `FIXED` ≥ 0 | Phần trăm, hoặc số tiền VND. Service đòi `FIXED` ≥ 1.000 (BR-F14-02) | UC-F14.1, 2, 4 |
| `max_discount` | `integer` | CHECK ≥ 0; CHECK `type = PERCENT OR max_discount IS NULL` | Mức giảm tối đa, VND. Service đòi ≥ 1.000 nếu có | UC-F14.1, 2, 4 |
| `min_amount` | `integer` | CHECK ≥ 0 | Tạm tính tối thiểu của hóa đơn, VND | UC-F14.1, 2, 4 |
| `start_at` | `timestamptz` | NOT NULL | Lưu UTC; nhập, hiển thị giờ Việt Nam | UC-F14.1, 2, 4 |
| `end_at` | `timestamptz` | NOT NULL, CHECK `end_at > start_at` | | UC-F14.1, 2, 4 |
| `usage_limit` | `integer` | CHECK rỗng hoặc > 0 | Rỗng = không giới hạn | UC-F14.1, 2, 4 |
| `used_count` | `integer` | NOT NULL, mặc định 0, CHECK `0 ≤ used_count ≤ usage_limit` | `+1` khi áp, `−1` khi gỡ hoặc hủy hóa đơn (BR-F14-07) | UC-F14.4, 5 |
| `status` | `varchar(20)` | NOT NULL, mặc định `ACTIVE`, CHECK IN (`ACTIVE`,`INACTIVE`) | Ngừng = `INACTIVE` | UC-F14.2 |
| `version` | `integer` | NOT NULL, mặc định 0 | Khóa lạc quan (`@Version`) khi sửa | UC-F14.2, 4 |
| `created_at`, `updated_at` | `timestamptz` | NOT NULL | UTC | |

Chỉ mục: ràng buộc `UNIQUE (code)`. Không thêm chỉ mục (vài chục mã mỗi chi nhánh).

### Cột của bảng khác bị F14 đổi (qua hàm của N2)

| Bảng | Cột | F14 làm gì | Dùng ở |
| --- | --- | --- | --- |
| `invoices` | `promotion_id` | Gán khi áp; rỗng khi gỡ. Giữ nguyên khi hủy hóa đơn | UC-F14.4, 5 |
| `invoices` | `discount` | Số tiền giảm theo BR-F14-03; `0` khi gỡ | UC-F14.4, 5 |
| `invoices` | `total` | `subtotal − discount` (CHECK `ck_invoices_amounts`) | UC-F14.4, 5 |
| `invoices` | `version` | Khóa lạc quan; xung đột trả `409` | UC-F14.4, 5 |
| `invoice_items` | `discount_amount` | Chia theo BR-F14-05; `0` khi gỡ. CHECK `0 ≤ discount_amount ≤ amount` | UC-F14.4, 5 |
| `audit_logs` | `action`, `entity`, `entity_id`, `branch_id`, `old_value`, `new_value` | Ghi qua N3 (research R10) | UC-F14.1, 2, 4, 5 |

### Cột chỉ đọc

| Bảng | Cột | Vì sao | Dùng ở |
| --- | --- | --- | --- |
| `invoices` | `status`, `source`, `branch_id`, `subtotal`, `created_at` | Điều kiện áp (BR-F14-04 a), hạn hóa đơn F7 | UC-F14.4 |
| `invoice_items` | `item_type`, `amount` | Từ chối `TRANSFER_FEE`; tỷ lệ chia | UC-F14.4 |
| `staff` | `branch_id` | Phạm vi chi nhánh | UC-F14.1–5 |
| `pt_sessions` | `commission_amount` | Không ghi; F9 đọc `amount − discount_amount` (research R11) | UC-F14.4 |

## 2. Chuyển trạng thái

**Mã (`promotions.status`):**

```
ACTIVE ──ngừng──▶ INACTIVE
INACTIVE ──mở lại──▶ ACTIVE
```

**Tình trạng hiển thị (tính lúc xem, BR-F14-13), theo thứ tự ưu tiên:**

```
status = INACTIVE                       → INACTIVE  "Đã ngừng"
now < start_at                          → SCHEDULED "Chưa bắt đầu"
now > end_at                            → EXPIRED   "Hết hạn"
usage_limit có giá trị và used_count = usage_limit → USED_UP "Hết lượt"
còn lại                                 → RUNNING   "Đang chạy"
```

**Mã trên hóa đơn và lượt dùng:**

```
Hóa đơn PENDING, chưa mã ──áp──▶ PENDING có mã (used_count + 1)
PENDING có mã ──gỡ──▶ PENDING chưa mã (used_count − 1)
PENDING có mã ──F5 hủy / F7 tự hủy──▶ CANCELLED, giữ promotion_id (used_count − 1)
PENDING có mã ──thu tiền──▶ PAID (used_count giữ nguyên; discount_amount không đổi nữa)
PAID có mã ──hoàn tiền──▶ REFUNDED (used_count giữ nguyên)
```

## 3. Cách tính và chia số tiền giảm

| Bước | Công thức | Ví dụ (tạm tính 2.000.000; 10%, tối đa 150.000) |
| --- | --- | --- |
| 1. Theo loại | `PERCENT`: `floor(subtotal × value ÷ 100)`; `FIXED`: `value` | 200.000 |
| 2. Trần | `PERCENT` có `max_discount`: `min(bước 1, max_discount)` | 150.000 |
| 3. Không vượt tạm tính | `min(bước 2, subtotal)` | 150.000 |
| 4. Chia dòng | mỗi dòng `floor(discount × amount ÷ subtotal)`; phần lẻ chia lần lượt theo `amount` giảm dần, bằng nhau thì `id` nhỏ nhất; mỗi dòng nhận thêm tối đa `amount` trừ số đã nhận, thừa thì sang dòng kế (PR #297) | một dòng: 150.000 |

Tính bằng `long` để tránh tràn (`subtotal × value` có thể vượt `int`).

## 4. Kiểm tra dữ liệu (validation)

| Trường | Quy tắc | Lỗi |
| --- | --- | --- |
| `code` (tạo) | Bắt buộc; sau khi `trim` và in hoa khớp `^[A-Z0-9-]{3,50}$` | 400 |
| `code` (áp) | Bắt buộc, tối đa 50 ký tự | 400 |
| `type` | Bắt buộc, `PERCENT` hoặc `FIXED` | 400 |
| `value` | Bắt buộc, số nguyên; `PERCENT` 1–100, `FIXED` ≥ 1.000 | 400 nếu thiếu hoặc âm; 422 nếu ngoài khoảng |
| `maxDiscount` | Không bắt buộc; ≥ 1.000; chỉ với `PERCENT` | 422 |
| `minAmount` | Không bắt buộc; ≥ 0 | 400 nếu âm |
| `startAt`, `endAt` | Bắt buộc, ISO 8601 có múi giờ; `endAt > startAt`, `endAt > now` | 400 sai định dạng; 422 sai thứ tự |
| `usageLimit` | Không bắt buộc; ≥ 1; khi sửa ≥ `used_count` | 422 |
| `branchId` | Chỉ chủ chuỗi dùng; rỗng = toàn chuỗi; phải tồn tại | 422 |
| `version` (sửa) | Bắt buộc; khác bản hiện tại thì `409` | 400 / 409 |
| Trường số tiền giảm, tổng tiền trong request áp mã | Bỏ qua (không có trong DTO) | — |
