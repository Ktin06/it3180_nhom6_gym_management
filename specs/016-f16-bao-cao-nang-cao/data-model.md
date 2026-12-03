# Data model: F16 – Báo cáo nâng cao

Nguồn: `erd-v2.dbml`. **Không có migration mới** (research R1). F16 **chỉ đọc** các bảng dưới đây.
File này là **mục F** của SRS; khi xuất SRS, mỗi bảng đặt vào mục F của UC ghi ở cột "Dùng ở".

## 1. Bảng và cột được đọc

### `invoices`

| Tên cột | Kiểu dữ liệu | Ràng buộc | F16 dùng thế nào | Dùng ở |
| --- | --- | --- | --- | --- |
| `id` | `bigint` | PK | Nối `invoice_items` | UC-F16.1 |
| `branch_id` | `bigint` | NOT NULL, FK | Lọc chi nhánh (BR-F16-03) | UC-F16.1 |
| `member_id` | `bigint` | FK, rỗng với khách lẻ | `LEFT JOIN members`, không lọc bỏ dòng rỗng | UC-F16.1 |
| `total` | `integer` | CHECK `total = subtotal - discount` | Đối chiếu "Tổng cộng" (BR-F16-05) | UC-F16.1 |
| `status` | `varchar` | CHECK IN (`PENDING`,`PAID`,`CANCELLED`,`REFUNDED`) | Chỉ `PAID` | UC-F16.1 |
| `paid_at` | `timestamptz` | | Ngày Việt Nam trong kỳ (R3) | UC-F16.1 |

### `invoice_items`

| Tên cột | Kiểu dữ liệu | Ràng buộc | F16 dùng thế nào | Dùng ở |
| --- | --- | --- | --- | --- |
| `invoice_id` | `bigint` | NOT NULL, FK | | UC-F16.1 |
| `item_type` | `varchar` | CHECK IN (`PACKAGE`,`PRODUCT`,`TRANSFER_FEE`) | Bảng theo gói chỉ `PACKAGE`; dòng tổng theo loại | UC-F16.1 |
| `package_id` | `bigint` | FK, bắt buộc với `PACKAGE` | Khóa gộp | UC-F16.1 |
| `quantity` | `integer` | CHECK > 0 | Số lượt bán | UC-F16.1 |
| `amount` | `integer` | `= quantity × unit_price` | Trước giảm | UC-F16.1 |
| `discount_amount` | `integer` | `0 ≤ discount_amount ≤ amount` | Giảm giá; doanh thu = `amount − discount_amount` | UC-F16.1 |

### `packages`

| Tên cột | Kiểu dữ liệu | F16 dùng thế nào | Dùng ở |
| --- | --- | --- | --- |
| `id`, `code`, `name`, `type` | `bigint`, `varchar`, `varchar`, `varchar` | Hiển thị dòng gói (tên hiện tại, giả định 1) | UC-F16.1 |

### `memberships`

| Tên cột | Kiểu dữ liệu | Ràng buộc | F16 dùng thế nào | Dùng ở |
| --- | --- | --- | --- | --- |
| `id`, `member_id` | `bigint` | | Ghép gói cũ với gói mới cùng hội viên | UC-F16.4 |
| `package_type` | `varchar` | `TIME`, `SESSION`, `PT` | Cùng loại mới tính gia hạn; tách dòng | UC-F16.4 |
| `sold_branch_id` | `bigint` | NOT NULL | Chi nhánh của gói xét (BR-F16-09) | UC-F16.4 |
| `invoice_item_id` | `bigint` | rỗng với gói nhận chuyển nhượng | Gói mới phải có giá trị | UC-F16.4 |
| `start_date`, `end_date` | `date` | `end_date ≥ start_date` | `end_date` trong kỳ; `m2.start_date ≤ m.end_date + 30` | UC-F16.4 |
| `status` | `varchar` | 7 trạng thái | Lọc mẫu số và tử số (BR-F16-09) | UC-F16.4 |

### `pt_sessions`

| Tên cột | Kiểu dữ liệu | Ràng buộc | F16 dùng thế nào | Dùng ở |
| --- | --- | --- | --- | --- |
| `trainer_id` | `bigint` | NOT NULL, FK `staff.id` | Khóa gộp | UC-F16.2 |
| `branch_id` | `bigint` | NOT NULL | Lọc chi nhánh | UC-F16.2 |
| `start_at`, `end_at` | `timestamptz` | | `start_at` trong kỳ; `BOOKED` có `end_at < now` là "chưa xác nhận" | UC-F16.2 |
| `status` | `varchar` | `BOOKED`,`DONE`,`CANCELLED`,`NO_SHOW` | Đếm theo trạng thái | UC-F16.2 |
| `commission_amount` | `integer` | có giá trị khi và chỉ khi `DONE` | Cộng hoa hồng (BR-F16-07) | UC-F16.2 |

### `class_sessions`, `class_bookings`, `class_types`

| Bảng | Cột | F16 dùng thế nào | Dùng ở |
| --- | --- | --- | --- |
| `class_sessions` | `branch_id`, `class_type_id`, `trainer_id`, `start_at`, `end_at`, `capacity`, `status` | Lọc chi nhánh, kỳ; khóa gộp theo loại lớp hoặc huấn luyện viên; `status <> CANCELLED` và `end_at < now` (R10) | UC-F16.2, 3 |
| `class_bookings` | `class_session_id`, `status` (`BOOKED`,`CANCELLED`,`ATTENDED`,`NO_SHOW`) | Lượt đặt, có mặt, vắng | UC-F16.2, 3 |
| `class_types` | `id`, `name` | Tên loại lớp | UC-F16.3 |

### `staff`, `users`, `branches`

| Bảng | Cột | F16 dùng thế nào | Dùng ở |
| --- | --- | --- | --- |
| `staff` | `id`, `user_id`, `branch_id`, `staff_code`, `full_name`, `status` | Danh sách huấn luyện viên, họ tên | UC-F16.2 |
| `users` | `role` | Chỉ `TRAINER` | UC-F16.2 |
| `branches` | `id`, `code`, `name` | Qua `BranchLookupService.listAll()` (R6); phần đầu file, tên file | UC-F16.1–5 |

## 2. Mô hình kết quả (không lưu, chỉ trả về)

### Dòng báo cáo theo gói – `PackageReportRow`

| Trường | Kiểu | Công thức |
| --- | --- | --- |
| `packageId`, `packageCode`, `packageName`, `packageType` | | `packages` |
| `quantity` | `long` | `SUM(ii.quantity)` |
| `grossAmount` | `long` | `SUM(ii.amount)` |
| `discountAmount` | `long` | `SUM(ii.discount_amount)` |
| `revenue` | `long` | `SUM(ii.amount - ii.discount_amount)` |

Dòng tổng `RevenueTotals`: `packageRevenue`, `productRevenue`, `transferFeeRevenue` (mỗi loại `SUM(amount - discount_amount)` theo `item_type`), `total` = tổng ba số.

### Dòng báo cáo theo huấn luyện viên – `TrainerReportRow`

| Trường | Kiểu | Công thức |
| --- | --- | --- |
| `trainerId`, `staffCode`, `fullName` | | `staff` |
| `ptDone` | `long` | `COUNT(*) FILTER (WHERE status = 'DONE')` |
| `ptNoShow` | `long` | `… 'NO_SHOW'` |
| `ptUnconfirmed` | `long` | `… status = 'BOOKED' AND end_at < :now` |
| `commission` | `long` | `COALESCE(SUM(commission_amount) FILTER (WHERE status = 'DONE'), 0)` |
| `classSessions` | `long` | số `class_sessions` đã diễn ra (R10) |
| `classAttendances` | `long` | số `class_bookings` `ATTENDED` của các buổi đó |

### Dòng báo cáo theo lớp – `ClassReportRow`

| Trường | Kiểu | Công thức |
| --- | --- | --- |
| `classTypeId`, `classTypeName` | | `class_types` |
| `sessions` | `long` | buổi đã diễn ra |
| `cancelledSessions` | `long` | buổi `CANCELLED` trong kỳ |
| `capacity` | `long` | `SUM(capacity)` các buổi đã diễn ra |
| `bookings`, `attended`, `noShow` | `long` | đếm `class_bookings` theo trạng thái |
| `fillRate` | `BigDecimal` hoặc `null` | `bookings ÷ capacity × 100`, 1 chữ số (R5) |
| `attendanceRate` | `BigDecimal` hoặc `null` | `attended ÷ (attended + noShow) × 100` |

### Dòng tỷ lệ giữ chân – `RetentionRow`

| Trường | Kiểu | Công thức |
| --- | --- | --- |
| `packageType` | `TIME`, `SESSION`, `PT`, hoặc `null` cho dòng tổng | |
| `expired` | `long` | số gói xét (BR-F16-09) |
| `renewed` | `long` | số gói xét có `EXISTS` gói mới thỏa điều kiện |
| `rate` | `BigDecimal` hoặc `null` | `renewed ÷ expired × 100` |

Phản hồi có thêm `pendingWindow` (`boolean`) = `to + 30 ngày > hôm nay` (BR-F16-09).

Phác thảo điều kiện gia hạn (chi tiết trong mã, có tham số):

```sql
SELECT m.package_type, count(*) AS expired,
       count(*) FILTER (WHERE EXISTS (
         SELECT 1 FROM memberships m2
         WHERE m2.member_id = m.member_id AND m2.package_type = m.package_type
           AND m2.id <> m.id AND m2.invoice_item_id IS NOT NULL
           AND m2.status IN ('UPCOMING','ACTIVE','FROZEN','EXPIRED','TRANSFERRED')
           AND m2.start_date > m.start_date
           AND m2.start_date <= m.end_date + :renewalDays)) AS renewed
FROM memberships m
WHERE m.sold_branch_id = :branchId
  AND m.end_date BETWEEN :from AND :to
  AND m.status IN ('ACTIVE','FROZEN','EXPIRED')
GROUP BY m.package_type
```

## 3. Chuyển trạng thái

Không có. F16 không đổi trạng thái nào.
