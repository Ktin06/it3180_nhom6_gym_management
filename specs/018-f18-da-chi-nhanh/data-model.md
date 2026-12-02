# Data model: F18 – Đa chi nhánh

Nguồn: `erd-v2.dbml`, migration `V2_01`, `V3_04` (`packages`), `V3_05` (`memberships`), `V7_01` (`staff`). **Không có migration mới** (research R1).
File này là **mục F** của SRS; khi xuất SRS, mỗi bảng dưới đây đặt vào mục F của UC ghi ở cột "Dùng ở".

## 1. Bảng và cột

### `branches` (V2_01) – F18 ghi

| Tên cột | Kiểu dữ liệu | Ràng buộc | Ý nghĩa / Ghi chú | Dùng ở |
| --- | --- | --- | --- | --- |
| `id` | `bigint` | PK, Generated Always | | UC-F18.1–4 |
| `code` | `varchar(20)` | NOT NULL, UNIQUE (`uq_branches_code`) | Ví dụ `CN01`. Dạng `^[A-Z0-9]{2,20}$` kiểm ở DTO. Không đổi sau khi tạo (BR-F18-01). `CN01` là chi nhánh mặc định (giả định A2) | UC-F18.2, 3 |
| `name` | `varchar(255)` | NOT NULL | | UC-F18.2 |
| `address` | `varchar(255)` | | | UC-F18.2 |
| `phone` | `varchar(20)` | | Kiểm bằng `@ValidPhone` của nhóm, lưu dạng `0xxxxxxxxx` | UC-F18.2 |
| `open_time`, `close_time` | `time` | NOT NULL, CHECK `close_time > open_time` | Giờ Việt Nam. Đọc qua `to_char` như `BranchLookupRepository` (lỗi VD-13 múi giờ) | UC-F18.2; F4 |
| `capacity` | `integer` | CHECK `capacity IS NULL OR capacity > 0` | Sức chứa, chỉ để hiển thị | UC-F18.2 |
| `status` | `varchar(20)` | NOT NULL, CHECK IN (`ACTIVE`,`INACTIVE`), mặc định `ACTIVE` | `INACTIVE` = ngừng hoạt động, không xóa | UC-F18.3 |
| `created_at`, `updated_at` | `timestamptz` | NOT NULL | UTC | |

Không có cột `version`: chống trùng bằng khóa dòng (research R3).

### Cột của bảng khác F18 dùng (không đổi cấu trúc)

| Bảng | Cột | F18 dùng thế nào | Dùng ở |
| --- | --- | --- | --- |
| `packages` | `branch_id` (FK, rỗng được) | Rỗng = gói toàn chuỗi; chủ chuỗi được tạo, sửa (BR-F18-08) | UC-F18.6 |
| `memberships` | `branch_id` (FK, rỗng được; chép từ `packages.branch_id` lúc bán) | Rỗng = dùng được mọi chi nhánh (BR-F18-11); thuộc chi nhánh gốc của hội viên khi phân quyền (BR-F18-06) | UC-F18.5, 7 |
| `memberships` | `sold_branch_id` (NOT NULL, FK) | Chi nhánh bán (BR-F18-09); báo cáo F16 dùng | UC-F18.7, 8 |
| `memberships` | chỉ mục `uq_one_active_per_type`: UNIQUE (`member_id`, `package_type`, `branch_id`) NULLS NOT DISTINCT WHERE `status IN ('ACTIVE','FROZEN')` | Một gói mỗi loại trong mỗi phạm vi (BR-F18-10) | UC-F18.7 |
| `members` | `home_branch_id` (NOT NULL, FK) | Phạm vi hồ sơ và gói toàn chuỗi (BR-F18-06, BR-F18-07) | UC-F18.5, 7 |
| `staff` | `branch_id` (NOT NULL, FK) | Phạm vi của nhân viên (BR-F18-04); đếm nhân viên khi ngừng chi nhánh | UC-F18.1, 3, 5 |
| `checkins` | `branch_id` (NOT NULL) | Chi nhánh nơi hội viên đến (kể cả hội viên chi nhánh khác) | UC-F18.7 |
| `invoices` | `branch_id` (NOT NULL) | Chi nhánh bán; doanh thu toàn chuỗi cộng theo cột này (BR-F18-12) | UC-F18.8 |
| `audit_logs` | `branch_id` (FK, rỗng được) | Id chi nhánh cho thao tác trên `branches`; rỗng cho gói toàn chuỗi (BR-F18-13) | UC-F18.2, 3, 6 |

## 2. Trạng thái chi nhánh

```text
ACTIVE --(chủ chuỗi ngừng; không áp dụng CN01)--> INACTIVE
INACTIVE --(chủ chuỗi mở lại)--> ACTIVE
```

Ngừng không đổi trạng thái của bất kỳ bảng nào khác (BR-F18-03).

## 3. Năm con số việc dở (research R4)

| Con số | Bảng | Điều kiện |
| --- | --- | --- |
| `activeStaff` | `staff` JOIN `users` | `staff.branch_id = :id`, `users.status = 'ACTIVE'` |
| `openMemberships` | `memberships` | `branch_id = :id`, `status IN ('PENDING','UPCOMING','ACTIVE','FROZEN')` |
| `upcomingClassSessions` | `class_sessions` JOIN `class_bookings` | `class_sessions.branch_id = :id`, `start_at > now()`, `status <> 'CANCELLED'`, có `class_bookings.status = 'BOOKED'` (đếm buổi, không đếm chỗ) |
| `upcomingPtSessions` | `pt_sessions` | `branch_id = :id`, `start_at > now()`, `status = 'BOOKED'` |
| `pendingInvoices` | `invoices` | `branch_id = :id`, `status = 'PENDING'` |

## 4. Kiểm thử ràng buộc

| Ràng buộc | Cách kiểm | AC |
| --- | --- | --- |
| `uq_branches_code` | Thêm trùng mã, kể cả mã của chi nhánh `INACTIVE` → `409` | AC-F18.2.1-02 |
| `ck_branches_open_close_time`, `ck_branches_capacity` | Kiểm ở DTO trước (400); kiểm thử biên | AC-F18.2.1-03 |
| `uq_one_active_per_type` với `branch_id` rỗng | Gói riêng và gói toàn chuỗi cùng loại cùng `ACTIVE` được; hai gói toàn chuỗi cùng loại thì gói sau `UPCOMING` | AC-F18.7.1-03, -04 |
