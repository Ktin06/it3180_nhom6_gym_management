# Data model: F11 – Thiết bị

Nguồn: `erd-v2.dbml`, migration `V2_02`, `V2_03`, `V2_04`, `V8_03`. **Không có migration mới** (research R1).
File này là **mục F** của SRS; khi xuất SRS, mỗi bảng dưới đây đặt vào mục F của UC ghi ở cột "Dùng ở".

## 1. Bảng và cột

### `equipment` (V2_03)

| Tên cột | Kiểu dữ liệu | Ràng buộc | Ý nghĩa / Ghi chú | Dùng ở |
| --- | --- | --- | --- | --- |
| `id` | `bigint` | PK, Generated Always | | UC-F11.1–5 |
| `branch_id` | `bigint` | NOT NULL, FK `branches.id` | Chi nhánh sở hữu; không đổi sau khi tạo | UC-F11.1, 2 |
| `room_id` | `bigint` | FK `rooms.id` | Phòng đặt máy; không bắt buộc; cùng chi nhánh, `ACTIVE` khi gắn (BR-F11-04) | UC-F11.1, 2 |
| `code` | `varchar(50)` | UNIQUE `uq_equipment_code` | Mã tài sản dán trên máy; rỗng lưu `NULL` (R5) | UC-F11.1, 2 |
| `name` | `varchar(255)` | NOT NULL | Tên thiết bị | UC-F11.1, 2 |
| `type` | `varchar(50)` | | Loại máy, chữ tự do (ví dụ "Cardio", "Tạ") | UC-F11.1, 2 |
| `status` | `varchar(20)` | NOT NULL, CHECK IN (`GOOD`,`BROKEN`,`MAINTENANCE`,`RETIRED`), mặc định `GOOD` | Chỉ đổi theo phiếu hoặc thanh lý (BR-F11-05) | UC-F11.1–4 |
| `purchased_at` | `date` | | Ngày mua, không sau hôm nay (BR-F11-03) | UC-F11.2 |
| `created_at`, `updated_at` | `timestamptz` | NOT NULL | UTC | |

### `maintenance_logs` (V2_04)

| Tên cột | Kiểu dữ liệu | Ràng buộc | Ý nghĩa / Ghi chú | Dùng ở |
| --- | --- | --- | --- | --- |
| `id` | `bigint` | PK | Mã phiếu | UC-F11.3–5 |
| `equipment_id` | `bigint` | NOT NULL, FK `equipment.id`; chỉ mục `ix_maintenance_logs_equipment_id` | Chi nhánh của phiếu lấy qua thiết bị (quy tắc mã số 9) | UC-F11.3–5 |
| `reported_by` | `bigint` | NOT NULL, FK `users.id` | Người báo hỏng, hoặc quản lý tạo lịch (BR-F11-14) | UC-F11.3, 4 |
| `issue` | `text` | NOT NULL | Mô tả lỗi hoặc nội dung bảo trì, tối đa 1.000 ký tự (kiểm ở DTO) | UC-F11.3, 4 |
| `status` | `varchar(20)` | NOT NULL, CHECK IN (`REPORTED`,`SCHEDULED`,`IN_PROGRESS`,`DONE`), mặc định `REPORTED` | Xem mục 2 | UC-F11.3–5 |
| `scheduled_date` | `date` | | Ngày hẹn (giờ Việt Nam); bắt buộc khi `SCHEDULED` | UC-F11.4, 5 |
| `completed_date` | `date` | | Ngày hoàn tất; bắt buộc khi `DONE` | UC-F11.4 |
| `cost` | `integer` | CHECK `cost IS NULL OR cost >= 0` | Chi phí VND, không bắt buộc | UC-F11.4 |
| `created_at`, `updated_at` | `timestamptz` | NOT NULL | `created_at` đổi ra ngày Việt Nam = "ngày báo hỏng" (R8) | UC-F11.4, 5 |

### `rooms` (V2_02) – chỉ đọc

| Tên cột | Kiểu dữ liệu | Ràng buộc | Ý nghĩa / Ghi chú | Dùng ở |
| --- | --- | --- | --- | --- |
| `id` | `bigint` | PK | | UC-F11.6 |
| `branch_id` | `bigint` | NOT NULL, FK | | UC-F11.6 |
| `name` | `varchar(100)` | NOT NULL, UNIQUE (`branch_id`, `name`) | | UC-F11.6 |
| `type` | `varchar(50)` | | `GYM_FLOOR`, `STUDIO`, `PT_ROOM` | UC-F11.6 |
| `capacity` | `integer` | NOT NULL, CHECK `> 0` | F8 dùng để kiểm sức chứa lớp | UC-F11.6 |
| `status` | `varchar(20)` | NOT NULL, CHECK IN (`ACTIVE`,`INACTIVE`) | | UC-F11.6 |

### Bảng khác F11 đọc hoặc ghi

| Bảng | Cột | F11 làm gì | Dùng ở |
| --- | --- | --- | --- |
| `staff` | `user_id`, `branch_id`, `full_name` | Đọc chi nhánh người gọi (qua `StaffService`); tên người báo (R7) | Mọi UC |
| `users` | `email` | Tên người báo khi là chủ chuỗi (R7) | UC-F11.5 |
| `branches` | `status` | Chủ chuỗi thêm thiết bị vào chi nhánh `ACTIVE` | UC-F11.2 |
| `audit_logs` | `action`, `entity`, `entity_id`, `old_value`, `new_value` | Ghi khi thanh lý, qua N3 (R9) | UC-F11.2 A1 |

## 2. Chuyển trạng thái

**Phiếu bảo trì (`maintenance_logs.status`, BR-F11-08):**

```
(báo hỏng) ─▶ REPORTED ──hẹn ngày──▶ SCHEDULED ──hẹn lại──▶ SCHEDULED
                 │                      │
(tạo lịch, BR-F11-14) ──────────────────┘
                 │                      │
                 ├──bắt đầu sửa─────────┴──▶ IN_PROGRESS ──hoàn tất──▶ DONE
                 └──hoàn tất (REPORTED, SCHEDULED cũng được)────────▶ DONE
```

**Thiết bị (`equipment.status`, BR-F11-05) theo phiếu:**

| Sự kiện | Trạng thái thiết bị sau |
| --- | --- |
| Báo hỏng (tạo phiếu `REPORTED`, hoặc gộp vào phiếu `SCHEDULED` hẹn trước khi máy đang `GOOD`) | `BROKEN` |
| Quản lý tạo lịch cho máy tốt | giữ `GOOD` |
| Hẹn ngày, hẹn lại | giữ nguyên |
| Bắt đầu sửa | `MAINTENANCE` |
| Hoàn tất | `GOOD` |
| Thanh lý (không còn phiếu mở) | `RETIRED` (cuối) |

**Gộp báo hỏng** (UC-F11.3 A1): nối vào `issue` dòng `"
[Báo hỏng dd/MM/yyyy – <tên>] <mô tả>"`; `status`, `scheduled_date`, `reported_by` của phiếu giữ nguyên.

**Ẩn chi phí** (BR-F11-15): DTO trả `cost = null` khi người gọi là `RECEPTIONIST` hoặc `TRAINER`.

**Bất biến** (kiểm thử dùng): thiết bị có tối đa một phiếu mở; `BROKEN` ⇒ có phiếu `REPORTED` hoặc `SCHEDULED`; `MAINTENANCE` ⇔ có phiếu `IN_PROGRESS`; `RETIRED` ⇒ không có phiếu mở.

## 3. Kiểm tra dữ liệu (validation)

| Trường | Quy tắc | Lỗi |
| --- | --- | --- |
| `name` | Bắt buộc, không rỗng, tối đa 255 ký tự | 400 |
| `code`, `type` | Tối đa 50 ký tự; `code` cắt khoảng trắng, rỗng thành `NULL` | 400 |
| `code` | Không trùng thiết bị khác (toàn hệ thống) | 409 |
| `roomId` | Số dương; phòng cùng chi nhánh, `ACTIVE` | 400 / 422 |
| `purchasedAt` | `yyyy-MM-dd`; `≤ hôm nay` | 400 / 422 |
| `branchId` (chủ chuỗi thêm thiết bị) | Bắt buộc với chủ chuỗi; chi nhánh `ACTIVE` | 400 / 422 |
| `issue` | Bắt buộc, không rỗng, tối đa 1.000 ký tự | 400 |
| `scheduledDate` | Bắt buộc khi hẹn, tạo lịch; `≥ hôm nay` | 400 / 422 |
| `completedDate` | Bắt buộc khi hoàn tất; `ngày báo hỏng ≤ completedDate ≤ hôm nay` | 400 / 422 |
| `cost` | Số nguyên `≥ 0`, không bắt buộc; khi `falseAlarm = true` bắt buộc `0` (bỏ trống đặt về `0`) | 400 / 422 |
| `falseAlarm` | `boolean`, không bắt buộc, mặc định `false`; khi `true` server thêm tiền tố `"Báo nhầm: "` vào đầu `issue` nếu chưa có | — |
| `status` (bộ lọc) | Thuộc enum tương ứng | 400 |
| `from`, `to` (bộ lọc lịch) | `from ≤ to` | 400 |
| Trường `status`, `branchId` khi sửa thiết bị | Bỏ qua (không có trong DTO sửa) | — |
