# Data model: F15 – Bảo lưu và chuyển nhượng gói

Nguồn: `erd-v2.dbml`, migration `V3_05`, `V3_06`, `V3_07`, `V6_06`. **Không có migration mới** (research R1).
File này là **mục F** của SRS; khi xuất SRS, mỗi bảng dưới đây đặt vào mục F của UC ghi ở cột "Dùng ở".

## 1. Bảng và cột

### `membership_freezes` (V3_06)

| Tên cột | Kiểu dữ liệu | Ràng buộc | Ý nghĩa / Ghi chú | Dùng ở |
| --- | --- | --- | --- | --- |
| `id` | `bigint` | PK, Generated Always | | UC-F15.1–3, 6 |
| `membership_id` | `bigint` | NOT NULL, FK `memberships.id` | Gói được bảo lưu | UC-F15.1 |
| `requested_by` | `bigint` | NOT NULL, FK `users.id` | Lễ tân hoặc quản lý tạo yêu cầu | UC-F15.1 |
| `approved_by` | `bigint` | FK `users.id` | Người duyệt, từ chối hoặc kết thúc sớm | UC-F15.2, 3 |
| `from_date` | `date` | NOT NULL | Ngày Việt Nam bắt đầu bảo lưu | UC-F15.1 |
| `to_date` | `date` | NOT NULL, CHECK `to_date >= from_date` | Ngày cuối bảo lưu; sửa thành hôm qua khi kết thúc sớm | UC-F15.1, 3 |
| `reason` | `text` | | Lý do hội viên nêu, tối đa 500 ký tự (kiểm ở DTO) | UC-F15.1 |
| `status` | `varchar(20)` | NOT NULL, CHECK IN (`PENDING`,`APPROVED`,`REJECTED`,`CANCELLED`), mặc định `PENDING` | | UC-F15.1–3 |
| `decided_at` | `timestamptz` | | Lúc duyệt, từ chối, kết thúc sớm (UTC) | UC-F15.2, 3 |
| `created_at`, `updated_at` | `timestamptz` | NOT NULL | UTC | |

Chỉ mục: `ix_membership_freezes_membership_id`.

### `membership_transfers` (V3_07)

| Tên cột | Kiểu dữ liệu | Ràng buộc | Ý nghĩa / Ghi chú | Dùng ở |
| --- | --- | --- | --- | --- |
| `id` | `bigint` | PK | | UC-F15.4–6 |
| `from_membership_id` | `bigint` | NOT NULL, FK | Gói của người chuyển | UC-F15.4 |
| `to_membership_id` | `bigint` | FK; CHECK có giá trị khi và chỉ khi `status = COMPLETED` | Gói mới của người nhận | UC-F15.5 |
| `from_member_id`, `to_member_id` | `bigint` | NOT NULL, FK `members.id`, CHECK khác nhau | | UC-F15.4 |
| `invoice_id` | `bigint` | FK `invoices.id` | Hóa đơn phí | UC-F15.4, 5 |
| `fee` | `integer` | NOT NULL, CHECK `fee >= 0` | VND, chụp `TRANSFER_FEE` lúc tạo | UC-F15.4 |
| `status` | `varchar(20)` | NOT NULL, CHECK IN (`PENDING`,`COMPLETED`,`CANCELLED`) | | UC-F15.4, 5 |
| `approved_by` | `bigint` | FK `users.id` | Người tạo yêu cầu (BR-F15-08) | UC-F15.4 |
| `created_at`, `updated_at` | `timestamptz` | NOT NULL | | |

### Cột của bảng khác bị F15 đổi

| Bảng | Cột | F15 làm gì | Dùng ở |
| --- | --- | --- | --- |
| `memberships` | `end_date` | `+ N` khi duyệt; `− số ngày chưa dùng` khi kết thúc sớm | UC-F15.2, 3 |
| `memberships` | `start_date`, `end_date` (gói `UPCOMING` nối tiếp) | Dời cùng số ngày | UC-F15.2, 3 |
| `memberships` | `freeze_count` | `+ 1` khi duyệt; không giảm | UC-F15.2 |
| `memberships` | `status` | `ACTIVE` ↔ `FROZEN`; gói cũ → `TRANSFERRED`; gói mới `ACTIVE` | UC-F15.2, 3, 5 |
| `memberships` | `version` | Khóa lạc quan | UC-F15.2, 3, 5 |
| `memberships` (gói mới) | xem mục 3 | Tạo dòng mới | UC-F15.5 |
| `invoices` | `member_id` = `to_member_id`; `source = COUNTER`; `status` | Tạo `PENDING`; `PAID` hoặc `CANCELLED` qua F5 | UC-F15.4, 5 |
| `invoice_items` | `item_type = TRANSFER_FEE`, `package_id` và `product_id` rỗng, `quantity = 1`, `unit_price = amount = fee`, `discount_amount = 0` | Tạo qua N2 | UC-F15.4 |
| `audit_logs` | `action`, `entity`, `entity_id`, `old_value`, `new_value` | Ghi qua N3 | UC-F15.2, 3, 5 |

## 2. Chuyển trạng thái

**Yêu cầu bảo lưu (`membership_freezes.status`):**

```
PENDING ──duyệt──▶ APPROVED ──kết thúc khi from_date ≥ hôm nay──▶ CANCELLED (to_date giữ nguyên)
   │                   └──kết thúc khi from_date < hôm nay ≤ to_date──▶ APPROVED (to_date = hôm qua ≥ from_date)
   ├──từ chối──▶ REJECTED
   └──hủy──▶ CANCELLED
```

**Gói của người được bảo lưu (`memberships.status`):**

```
ACTIVE ──duyệt (from_date = hôm nay) hoặc tác vụ 00:00 ngày from_date──▶ FROZEN
FROZEN ──tác vụ 00:00 ngày to_date + 1, hoặc kết thúc sớm──▶ ACTIVE
```

**Chuyển nhượng (`membership_transfers.status`) và gói:**

```
PENDING ──hóa đơn PAID──▶ COMPLETED   (gói cũ ACTIVE → TRANSFERRED; gói mới ACTIVE)
   ├──hóa đơn CANCELLED──▶ CANCELLED (gói cũ giữ nguyên)
   └──thu phí mà gói hết buổi / không ACTIVE──▶ CANCELLED, hóa đơn CANCELLED (R4)
```

## 3. Gói mới của người nhận (UC-F15.5)

| Cột | Giá trị |
| --- | --- |
| `member_id` | `to_member_id` |
| `package_id`, `package_type`, `branch_id`, `sold_branch_id`, `total_sessions`, `freeze_count` | Chép từ gói cũ |
| `remaining_sessions` | Số buổi còn lại của gói cũ lúc hoàn tất |
| `start_date` | Hôm nay (giờ Việt Nam) |
| `end_date` | `end_date` của gói cũ |
| `invoice_item_id` | Rỗng |
| `status` | `ACTIVE` |

Thứ tự ghi: gói cũ `TRANSFERRED` và flush **trước**, rồi mới lưu gói mới (`uq_one_active_per_type` không bị chạm vì khác `member_id`, nhưng giữ thói quen của checklist-review).

## 4. Kiểm tra dữ liệu (validation)

| Trường | Quy tắc | Lỗi |
| --- | --- | --- |
| `membershipId`, `fromMembershipId`, `toMemberId` | Bắt buộc, số dương | 400 |
| `fromDate`, `toDate` | Bắt buộc, định dạng `yyyy-MM-dd` | 400 |
| `reason` | Tối đa 500 ký tự | 400 |
| `toDate − fromDate + 1` | Trong `FREEZE_MIN_DAYS`–`FREEZE_MAX_DAYS` | 422 |
| `fromDate` | `today ≤ fromDate ≤ end_date` của gói | 422 |
| Trường `fee` trong request | Bỏ qua (không có trong DTO) | — |
