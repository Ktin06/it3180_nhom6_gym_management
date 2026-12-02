# Data model: F13 – Nhân sự và lương

Nguồn: `erd-v2.dbml` nhóm 7 (Nhân sự), migration `V7_01`–`V7_04`. **Một migration mới**: thêm `shifts.deleted_at` (research R1).
File này là **mục F** của SRS; khi xuất SRS, mỗi bảng đặt vào mục F của UC ghi ở cột "Dùng ở".

## 1. Bảng F13 ghi

### `shifts` (entity `Shift`; ca làm)

| Tên cột | Kiểu dữ liệu | Ràng buộc | F13 dùng thế nào | Dùng ở |
| --- | --- | --- | --- | --- |
| `id` | `bigint` | PK | | UC-F13.1, UC-F13.2, UC-F13.3 |
| `staff_id` | `bigint` | NOT NULL, FK `staff.id` | Người làm ca; đổi được khi ca chưa bắt đầu | UC-F13.1 |
| `branch_id` | `bigint` | NOT NULL, FK `branches.id` | = `staff.branch_id` lúc xếp, sửa (BR-F13-02); lọc chi nhánh | UC-F13.1, UC-F13.2 |
| `start_at` | `timestamptz` | NOT NULL | Sau thời điểm xếp; ngày Việt Nam của cột này quyết định ngày, tháng của ca | UC-F13.1 – UC-F13.5 |
| `end_at` | `timestamptz` | NOT NULL, CHECK `end_at > start_at` | Cùng ngày Việt Nam với `start_at` (kiểm ở mã) | UC-F13.1 |
| `created_by` | `bigint` | FK `users.id` | Quản lý xếp ca | UC-F13.1 |
| `deleted_at` | `timestamptz` | **MỚI**, rỗng | Có giá trị = ca đã bỏ (xóa mềm, BR-F13-04). Mọi truy vấn F13 lọc `deleted_at IS NULL` | UC-F13.1 – UC-F13.5 |
| `created_at`, `updated_at` | `timestamptz` | NOT NULL | | |

Chỉ mục có sẵn: `ix_shifts_staff_start (staff_id, start_at)` – kiểm trùng ca, lọc theo nhân viên.

### `attendances` (entity `Attendance`; chấm công theo ca)

| Tên cột | Kiểu dữ liệu | Ràng buộc | F13 dùng thế nào | Dùng ở |
| --- | --- | --- | --- | --- |
| `id` | `bigint` | PK | | UC-F13.2 |
| `staff_id` | `bigint` | NOT NULL, FK | = `shifts.staff_id` | UC-F13.2 |
| `shift_id` | `bigint` | NOT NULL, FK, **duy nhất** (`uq_attendances_shift`) | Mỗi ca tối đa một dòng; ca không có dòng = có mặt đúng giờ (BR-F13-05) | UC-F13.2, UC-F13.3, UC-F13.5 |
| `check_in_at` | `timestamptz` | | Chỉ có với `LATE`; `start_at < check_in_at < end_at` | UC-F13.2 |
| `check_out_at` | `timestamptz` | | Chỉ có với `EARLY_LEAVE`; `start_at < check_out_at < end_at` | UC-F13.2 |
| `status` | `varchar(20)` | NOT NULL, CHECK IN (`ON_TIME`,`LATE`,`EARLY_LEAVE`,`ABSENT`) | `ABSENT` dùng để khấu trừ (BR-F13-13) | UC-F13.2, UC-F13.5 |
| `created_at`, `updated_at` | `timestamptz` | NOT NULL | | |

Ca đã sửa thành `ON_TIME` vẫn giữ dòng (không xóa cứng).

### `payrolls` (entity `Payroll`; bảng lương tháng)

| Tên cột | Kiểu dữ liệu | Ràng buộc | F13 dùng thế nào | Dùng ở |
| --- | --- | --- | --- | --- |
| `id` | `bigint` | PK | | UC-F13.5 |
| `staff_id` | `bigint` | NOT NULL, FK | | UC-F13.5 |
| `branch_id` | `bigint` | NOT NULL | Chép `staff.branch_id` lúc tính; lọc bảng lương theo chi nhánh | UC-F13.5 |
| `month` | `varchar(7)` | NOT NULL, CHECK `ck_payrolls_month` (dạng `YYYY-MM`, tháng 01–12); duy nhất cùng `staff_id` (`uq_payrolls_staff_month`) | Tháng trước tháng hiện tại | UC-F13.5 |
| `base_amount` | `integer` | NOT NULL, ≥ 0 | = `staff.base_salary` lúc tính | UC-F13.5 |
| `commission_amount` | `integer` | NOT NULL, ≥ 0 | Tổng `pt_sessions.commission_amount` `DONE` theo ngày tập (R6) | UC-F13.5 |
| `deduction` | `integer` | NOT NULL, ≥ 0 | Khấu trừ ca vắng (R5) | UC-F13.5 |
| `total` | `integer` | NOT NULL, CHECK `total = base_amount + commission_amount - deduction` | | UC-F13.5 |
| `status` | `varchar(20)` | NOT NULL, CHECK IN (`DRAFT`,`CONFIRMED`,`PAID`), mặc định `DRAFT` | Chuyển một chiều | UC-F13.5 |
| `created_at`, `updated_at` | `timestamptz` | NOT NULL | | |

### `staff` – chỉ hai cột được F13 ghi

| Tên cột | Kiểu dữ liệu | Ràng buộc | F13 dùng thế nào | Dùng ở |
| --- | --- | --- | --- | --- |
| `base_salary` | `integer` | NOT NULL, mặc định 0, CHECK ≥ 0 | Sửa (0 – 1.000.000.000); đọc khi tính lương | UC-F13.4, UC-F13.5 |
| `commission_rate` | `decimal(5,4)` | CHECK rỗng hoặc 0..1 | Sửa, chỉ với `TRAINER`; F13 không dùng để tính tiền (hoa hồng đã chốt ở `pt_sessions`) | UC-F13.4 |
| `updated_at` | `timestamptz` | NOT NULL | Cập nhật khi sửa lương | UC-F13.4 |

## 2. Bảng F13 chỉ đọc

| Bảng | Cột | F13 dùng thế nào | Dùng ở |
| --- | --- | --- | --- |
| `staff` | `id`, `user_id`, `branch_id`, `staff_code`, `full_name`, `phone`, `status` | Danh sách nhân viên ACTIVE của chi nhánh; kiểm nhân viên xếp ca; khóa dòng khi xếp ca (R7) | UC-F13.1, UC-F13.4, UC-F13.5 |
| `users` | `id`, `role` | Vai trò nhân viên (BR-F13-02, BR-F13-10, BR-F13-11) | UC-F13.1, UC-F13.4 |
| `pt_sessions` | `trainer_id`, `status`, `start_at`, `commission_amount` | Tổng hoa hồng, đếm `DONE`, đếm `BOOKED` khi chốt | UC-F13.5 |
| `branches` | `id` | Khóa dòng khi tính, chốt (R7); kiểm chi nhánh tồn tại cho chủ chuỗi | UC-F13.5 |
| `audit_logs` | (ghi qua `AuditLogService`) | Sửa lương, bỏ ca | UC-F13.1, UC-F13.4 |

## 3. Migration mới

`backend/src/main/resources/db/migration/V9_xx__shifts_deleted_at.sql` (số giữ ở issue #110):

| Thay đổi | Nội dung |
| --- | --- |
| Thêm cột | `ALTER TABLE shifts ADD COLUMN deleted_at timestamptz;` – rỗng với mọi dòng cũ |
| ERD | `erd-v2.dbml` bảng `shifts`: thêm `deleted_at timestamptz [note: 'xóa mềm: ca đã bỏ (F13 BR-F13-04); chỉ bỏ được ca chưa bắt đầu']` |
| Thiết kế dữ liệu | `thiet-ke-du-lieu.md` dòng `shifts` thêm `deleted_at`; thêm một dòng lịch sử thay đổi |

Không thêm khóa `system_configs`: F13 không có tham số có dấu `*` (giới hạn 1 tỷ đồng và 31 ngày là hằng số trong mã).

## 4. Chuyển trạng thái

**Ca (`shifts`):** đang hiệu lực (`deleted_at` rỗng) → đã bỏ (`deleted_at` có giá trị), chỉ khi `start_at` sau thời điểm bỏ. Không có chiều ngược lại.

**Chấm công của một ca** (không có dòng = `ON_TIME`):

| Từ \ sang | `ON_TIME` | `LATE` | `EARLY_LEAVE` | `ABSENT` |
| --- | --- | --- | --- | --- |
| Mọi trạng thái | Được | Được | Được | Được |

Điều kiện chung: ca đã bắt đầu, chưa bỏ, bảng lương tháng của nhân viên chưa `CONFIRMED`/`PAID`.

**Bảng lương:** `DRAFT` → `CONFIRMED` (chốt, cả chi nhánh) → `PAID` (đánh dấu đã trả, cả chi nhánh). `DRAFT` tính lại được nhiều lần. Không quay lui.

## 5. Quy tắc kiểm ở mã (không có CHECK)

| Quy tắc | Nơi kiểm |
| --- | --- |
| Ca cùng ngày Việt Nam, bắt đầu sau hiện tại, không trùng ca khác của cùng nhân viên | `ShiftService` (BR-F13-02 – 04) |
| `attendances.staff_id = shifts.staff_id`; giờ vào, giờ ra khớp trạng thái | `AttendanceService` (BR-F13-06) |
| Chỉ `TRAINER` có `commission_rate` | `StaffSalaryService` (BR-F13-11) |
| `payrolls.branch_id = staff.branch_id` lúc tính | `PayrollService` (BR-F13-12) |
