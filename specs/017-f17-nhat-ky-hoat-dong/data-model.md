# Data model: F17 – Nhật ký hoạt động

Nguồn: `erd-v2.dbml` (bảng `audit_logs`), migration `V1_04__create_audit_logs.sql`, `V8_03__add_all_foreign_keys.sql`. **Không có migration mới** (research R1).
File này là **mục F** của SRS; khi xuất SRS, mỗi bảng dưới đây đặt vào mục F của UC ghi ở cột "Dùng ở".

## 1. Bảng và cột

### `audit_logs` (V1_04)

| Tên cột | Kiểu dữ liệu | Ràng buộc | Ý nghĩa / Ghi chú | Dùng ở |
| --- | --- | --- | --- | --- |
| `id` | `bigint` | PK, Generated Always | Dùng để sắp khi trùng `created_at` | UC-F17.1–3 |
| `user_id` | `bigint` | FK `users.id`, có thể rỗng | Người thao tác; rỗng nếu tác vụ nền (BR-F17-03) | UC-F17.1, 2 |
| `branch_id` | `bigint` | FK `branches.id` (V8_03), có thể rỗng | Chi nhánh **của dữ liệu bị đổi**; quản lý chỉ thấy dòng có cột này = chi nhánh mình (BR-F17-06) | UC-F17.1–3 |
| `action` | `varchar(50)` | NOT NULL | Chữ in hoa (BR-F17-08). Không có `CHECK` vì danh sách mở rộng theo chức năng (research R1) | UC-F17.1, 2 |
| `entity` | `varchar(50)` | NOT NULL | Tên bảng, ví dụ `packages` | UC-F17.1, 2 |
| `entity_id` | `bigint` | có thể rỗng | Khóa chính dòng bị đổi | UC-F17.1, 3 |
| `old_value` | `jsonb` | có thể rỗng | Trường đã đổi, giá trị trước; rỗng khi tạo mới | UC-F17.1, 3 |
| `new_value` | `jsonb` | có thể rỗng | Trường đã đổi, giá trị sau; rỗng khi xóa | UC-F17.1, 3 |
| `ip` | `varchar(45)` | có thể rỗng | Phần tử đầu của `X-Forwarded-For`, không có thì địa chỉ nguồn; rỗng với tác vụ nền (research R4) | UC-F17.1, 3 |
| `created_at` | `timestamptz` | NOT NULL, mặc định `now()` | UTC; lọc theo ngày Việt Nam bằng `VnTime.dayStart` (research R8) | UC-F17.1, 2 |
| `updated_at` | `timestamptz` | NOT NULL | Bằng `created_at`; dòng không bao giờ được sửa (BR-F17-01) | — |

Chỉ mục có sẵn: `ix_audit_logs_entity (entity, entity_id)`, `ix_audit_logs_created_at (created_at)`, `ix_audit_logs_branch_created_at (branch_id, created_at)`.

### Bảng chỉ đọc để hiển thị (UC-F17.2, 3)

| Bảng | Cột | Dùng để |
| --- | --- | --- |
| `users` | `id`, `email`, `role` | Vai trò người thao tác; email làm tên dự phòng cho chủ chuỗi |
| `staff` | `user_id`, `full_name`, `branch_id` | Tên nhân viên; `branch_id` của quản lý đang xem (qua `StaffService.requireBranchId`) |
| `members` | `user_id`, `full_name` | Tên hội viên khi hội viên là người thao tác |
| `branches` | `id`, `name` | Tên chi nhánh trên mỗi dòng |

F17 không ghi vào các bảng này.

## 2. Bảng nhận dòng nhật ký (sau Sprint 3)

Danh sách `entity` sẽ xuất hiện, để giao diện có nhãn (research R10). Nguồn: BR-F17-04.

| `entity` | `action` | Chức năng | Nhãn hiển thị đề xuất |
| --- | --- | --- | --- |
| `invoices` | `REFUND`, `CANCEL` | F5 | Hóa đơn: Hoàn tiền, Hủy |
| `packages` | `UPDATE`, `DEACTIVATE` | F3 | Gói tập: Sửa, Ngừng bán |
| `members` | `CLASS_BOOKING_LOCK`, `CLASS_BOOKING_UNLOCK` | F8 | Hội viên: Khóa đặt lớp, Gỡ khóa đặt lớp |
| `class_bookings` | `CLASS_ATTENDANCE_CORRECT` | F8 | Chỗ đặt lớp: Sửa điểm danh |
| `pt_sessions` | `CANCEL`, `CONFIRM`, `NO_SHOW` | F9 | Buổi PT: Hủy, Xác nhận, Ghi vắng |
| `trainer_availabilities` | `DELETE` | F9 | Khung giờ rảnh: Xóa |
| `workout_logs` | `CREATE` | F9 | Nhật ký tập: Tạo |
| `equipment` | do F11 đặt (research F11 R9 chưa nêu tên `action`) | F11 | thêm nhãn khi Gia Bảo chốt tên |
| `memberships`, `membership_freezes`, `membership_transfers` | do F15 đặt theo BR-F17-08 (spec F15 chưa đặt tên) | F15 | thêm nhãn khi Hùng Lân chốt tên |
| `staff` | `UPDATE` (đề xuất) | F13 | Nhân viên: Sửa |
| `products`, `inventories`, `promotions`, `branches` | theo SRS F12, F14, F18 | F12, F14, F18 | thêm khi các SRS đó xong |

Tên `action` của F11, F13, F15 lấy theo spec/plan của các chức năng đó; bảng này chỉ để làm nhãn, không bắt buộc chức năng khác.

## 3. Đối tượng `AuditLog` (entity Java)

| Thuộc tính | Cột | Kiểu Java |
| --- | --- | --- |
| `id` | `id` | `Long` |
| `userId` | `user_id` | `Long` |
| `branchId` | `branch_id` | `Long` |
| `action` | `action` | `String` |
| `entity` | `entity` | `String` |
| `entityId` | `entity_id` | `Long` |
| `oldValue` | `old_value` | `Map<String, Object>`, `@JdbcTypeCode(SqlTypes.JSON)` |
| `newValue` | `new_value` | `Map<String, Object>`, `@JdbcTypeCode(SqlTypes.JSON)` |
| `ip` | `ip` | `String` |
| `createdAt`, `updatedAt` | | kế thừa `BaseEntity` |

Không có setter công khai sau khi tạo (BR-F17-01): chỉ một hàm tạo tĩnh `AuditLog.of(...)`.

## 4. Kiểm tra dữ liệu (validation)

| Trường | Quy tắc | Lỗi |
| --- | --- | --- |
| `record(action, …)` | `action`, `entity` khác rỗng, tối đa 50 ký tự | Lỗi lập trình `IllegalArgumentException`, thao tác chính bị hủy (spec E1) |
| `fromDate`, `toDate` (API) | Định dạng `yyyy-MM-dd`; `fromDate ≤ toDate`; `toDate − fromDate + 1 ≤ 31` | 400 *"Khoảng thời gian không hợp lệ."* |
| Chỉ gửi một trong hai ngày | Thiếu `fromDate` thì `fromDate = toDate − 6`; thiếu `toDate` thì `toDate = hôm nay` | — |
| `userId`, `branchId` | Số dương | 400 |
| `entity`, `action` | Tối đa 50 ký tự | 400 |
| `page` | ≥ 0, mặc định 0 | 400 |
| `size` | 1–100, mặc định 20 | 400 |
| `id` (chi tiết) | Số dương | 400 |
