# Research: F13 – Nhân sự và lương

Mỗi mục: quyết định, lý do, phương án đã cân nhắc.

## R1. Một migration: thêm `shifts.deleted_at`

- **Quyết định:** migration `V9_xx__shifts_deleted_at.sql` (giữ số ở issue #110 trước khi tạo file) chỉ thêm cột `deleted_at timestamptz` (rỗng = ca còn hiệu lực). Không thêm chỉ mục: chỉ mục `ix_shifts_staff_start (staff_id, start_at)` có sẵn đủ cho kiểm trùng và lọc theo nhân viên; lọc `deleted_at IS NULL` chạy trên ít dòng. Cập nhật `erd-v2.dbml` (thêm cột, ghi chú) và `thiet-ke-du-lieu.md` (dòng `shifts`, lịch sử thay đổi) trong cùng PR.
- **Lý do:** chốt 02/12 (spec, Clarifications). Quy tắc mã số 8 cấm xóa cứng dữ liệu nghiệp vụ.
- **Đã cân nhắc:** cột `status` (`SCHEDULED`/`CANCELLED`) + CHECK. Bỏ vì ca chỉ có hai trạng thái, `deleted_at` vừa đủ vừa cho biết lúc bỏ; người bỏ nằm trong `audit_logs` (R9). Không thêm `attendances.marked_by`: ERD không có, chấm công không thuộc S9; thêm cột là thêm việc ngoài phạm vi chốt.

## R2. Không có entity `Staff`: đọc, ghi `staff` bằng SQL native trong `feature/hr`

- **Quyết định:** lớp `HrStaffRepository` (gói `feature/hr/repository`) dùng `EntityManager` + SQL native có tham số: danh sách nhân viên chi nhánh (nối `users` lấy vai trò), khóa một dòng `staff` (`SELECT … FOR UPDATE`), cập nhật đúng hai cột `base_salary`, `commission_rate` (và `updated_at`). Lớp `HrPtSessionRepository` đọc `pt_sessions`: tổng `commission_amount`, đếm `DONE`, đếm `BOOKED` theo huấn luyện viên và khoảng thời gian.
- **Lý do:** mã hiện không có entity `Staff` (chỉ `StaffLookupRepository` native của Nguyễn Trọng Việt). Kế hoạch Sprint 3 mục 7 và dòng 160: F13 đọc `staff`, `pt_sessions` bằng truy vấn trong `feature/hr`, không thêm hàm vào `StaffService` hay `feature/trainer`. Dòng 361 giao việc sửa hai cột cho F13.
- **Đã cân nhắc:** tạo entity `Staff` mới trong `feature/hr`. Bỏ: hai entity cùng ánh xạ một bảng (nếu sau này F18 tạo entity) dễ ghi đè nhau; F13 chỉ cần hai cột. Chi nhánh của quản lý vẫn lấy qua `StaffService.requireBranchId` (hàm công khai có sẵn).

## R3. Entity JPA cho ba bảng của F13

- **Quyết định:** `Shift`, `Attendance`, `Payroll` là entity trong `feature/hr/entity`, kế thừa `BaseEntity` nếu khớp cột `created_at`, `updated_at`; trạng thái `@Enumerated(EnumType.STRING)` với `AttendanceStatus {ON_TIME, LATE, EARLY_LEAVE, ABSENT}`, `PayrollStatus {DRAFT, CONFIRMED, PAID}`. Repository Spring Data cho ba bảng này.
- **Lý do:** ba bảng chỉ F13 dùng (thiết kế dữ liệu dòng 99–101), theo ADR 0007.

## R4. Thời gian và "cùng một ngày Việt Nam"

- **Quyết định:**
  - Request gửi ngày `date` (`YYYY-MM-DD`) và giờ `startTime`, `endTime` (`HH:mm`) theo giờ Việt Nam; service ghép bằng `VnTime.at(date, time)`. `endTime = "24:00"` không hỗ trợ; ca muộn nhất kết thúc `23:59`. Như vậy "cùng một ngày" luôn đúng khi `endTime > startTime`, khỏi kiểm riêng ca qua đêm.
  - Lọc khoảng ngày, tháng: khoảng nửa mở `[VnTime.dayStart(from), VnTime.dayStart(to + 1))`, so trực tiếp với `start_at` (dùng được chỉ mục), giống F16 R3.
  - "Bây giờ", "tháng hiện tại" lấy từ `VnTime.now()`, `VnTime.today()`.
- **Lý do:** BR-F13-02, BR-F13-16. Gửi ngày + giờ khớp với ô chọn trên màn hình và tránh lệch múi giờ ở trình duyệt.
- **Đã cân nhắc:** nhận `startAt`, `endAt` dạng ISO có múi giờ. Bỏ vì phải kiểm thêm "cùng ngày" và dễ gửi nhầm UTC. Sửa spec: BR-F13-02 bỏ ý "`end_at` được bằng 24:00", và AC-F13.1.1-04 vẫn đúng (ca 22:00–02:00 có `endTime < startTime` nên bị từ chối với cùng thông báo).

## R5. Khấu trừ bằng số nguyên

- **Quyết định:** `deduction = (base × V × 2 + S) / (2 × S)` tính bằng `long` (chia nguyên), tương đương `base × V ÷ S` làm tròn nửa lên khi các số không âm. Hàm thuần `PayrollCalculator.calculate(base, commission, scheduled, absent)` trả `base`, `commission`, `deduction`, `total`, kiểm thử đơn vị không cần DB.
- **Lý do:** BR-F13-13, quy tắc mã số 6 (không số thực). `base ≤ 10⁹`, `V ≤ S` nên `base × V × 2` vượt `int` nhưng vừa `long`.
- **Đã cân nhắc:** `BigDecimal.divide(…, HALF_UP)`. Dùng được, nhưng phép nguyên ngắn hơn và dễ đối chiếu với AC-F13.5.1-03.

## R6. Hoa hồng: cộng `commission_amount` theo ngày tập

- **Quyết định:** `SELECT COALESCE(SUM(commission_amount),0), COUNT(*) FROM pt_sessions WHERE trainer_id = :staffId AND status = 'DONE' AND start_at >= :from AND start_at < :to`. Không lọc `branch_id` của buổi (BR-F13-12). Tổng là `long`, kiểm `≤ Integer.MAX_VALUE` trước khi gán vào cột `integer` (vượt thì lỗi 500 có thông báo rõ: không thể xảy ra với dữ liệu thật).
- **Lý do:** cùng mốc với F16 (BR-F16-06, BR-F16-07): hoa hồng tháng ở hai nơi bằng nhau với một chi nhánh (v3).
- **Đã cân nhắc:** theo `confirmed_at`. Bỏ: lệch với F16; thay bằng chặn chốt khi còn buổi `BOOKED` (R8).

## R7. Khóa khi chạy đồng thời

- **Quyết định:**
  - Xếp, sửa ca: khóa dòng `staff` của nhân viên (mới, và cũ khi đổi người, theo thứ tự `id` tăng dần để không tắc nghẽn) bằng `HrStaffRepository.lockById`, rồi mới kiểm trùng (BR-F13-17). Giống F9 khóa dòng cha.
  - Tính, chốt, đánh dấu đã trả: khóa dòng `branches` của chi nhánh (`SELECT id FROM branches WHERE id = :id FOR UPDATE`, đặt trong `HrPayrollLockRepository`) ở đầu giao dịch. Ba thao tác của cùng chi nhánh chạy lần lượt.
  - Ghi chấm công: khóa dòng `shifts` (`PESSIMISTIC_WRITE`), rồi khóa chia sẻ dòng `branches` (`FOR SHARE`) trước khi kiểm bảng lương đã chốt chưa. Chấm công xong trước thì được tính vào khấu trừ lúc chốt; chốt trước thì chấm công bị từ chối. Các lượt chấm công không chặn nhau.
- **Lý do:** tháng đầu tiên chưa có dòng `payrolls` nào để khóa; khóa dòng cha `branches` đơn giản nhất. AC-F13.1.1-08, AC-F13.5.2-07.
- **Đã cân nhắc:** dựa vào `uq_payrolls_staff_month` và bắt lỗi trùng. Bỏ: trả `500`/`409` khó hiểu cho người dùng.

## R8. Chốt = tính lại + khóa số trong một giao dịch

- **Quyết định:** `PayrollService.confirm(month)`: khóa chi nhánh → đọc dòng của tháng (không có → 422 "Chưa tính", không có `DRAFT` → 422 "đã chốt") → đếm `BOOKED` của các huấn luyện viên có dòng `DRAFT` (`start_at` trong tháng) → > 0 thì 422 kèm số → tính lại các dòng `DRAFT` → `CONFIRMED`. `markPaid(month, payrollIds)`: khóa chi nhánh → các dòng `CONFIRMED`; không có → 422; khác tập `payrollIds` → 422 "đã thay đổi"; còn lại → `PAID`.
- **Lý do:** BR-F13-15; tránh bảng nháp cũ bị chốt sau khi chấm công đổi (AC-F13.5.2-02).
- **Đã cân nhắc:** chốt từng dòng. Bỏ (spec BR-F13-14: cả bảng một lần).

## R9. Nhật ký qua `AuditLogService` (N3)

- **Quyết định:** sửa lương: `record(UPDATE, "staff", staffId, staff.branch_id, before, after)` với khóa `baseSalary` (số nguyên), `commissionRate` (số thập phân, ví dụ `0.125`) — chỉ trường đổi; `AuditLogService` tự bỏ qua khi không đổi (F17 contract mục 4). Bỏ ca: `record(DELETE, "shifts", shiftId, branchId, {staffId, startAt, endAt}, null)`.
- **Lý do:** BR-F13-04, BR-F13-11, BR-F17-04 c. Hàm chạy `MANDATORY` nên gọi trong service `@Transactional`.
- **Phụ thuộc:** N3 (S3-12) gộp trước 05/12. Nếu trễ, task S3-29 làm phần ca và chấm công trước, sửa lương sau.

## R10. Tỷ lệ hoa hồng: nhập phần trăm, lưu tỷ lệ

- **Quyết định:** request có `commissionPercent` (`BigDecimal`, `@DecimalMin("0")`, `@DecimalMax("100")`, `@Digits(integer = 3, fraction = 2)`), có thể `null`. Lưu `commission_rate = commissionPercent ÷ 100` với scale 4 (12,5 → `0.1250`). Phản hồi trả cả `commissionPercent` để màn hình không phải đổi.
- **Lý do:** BR-F13-11; cột `decimal(5,4)`, CHECK 0..1 (V7_01). Hai chữ số thập phân phần trăm = bốn chữ số tỷ lệ, khớp cột.

## R11. Phạm vi chi nhánh

- **Quyết định:** một hàm `HrScope.resolveBranch(me, branchId)`: `BRANCH_MANAGER` → `StaffService.requireBranchId(me.userId())`, bỏ qua `branchId` gửi lên; `SUPER_ADMIN` → `branchId` bắt buộc (`400` nếu thiếu), chi nhánh không tồn tại `404` (danh sách từ `BranchLookupService.listAll()`); vai trò khác → `403`. Với bản ghi có sẵn (ca, nhân viên), so `branch_id` của bản ghi với chi nhánh của quản lý → khác thì `403`.
- **Lý do:** BR-F13-01, S3; giống cách F16 xử lý chủ chuỗi. Danh sách chi nhánh cho chủ chuỗi dùng `GET /api/v1/dashboard/branches` (F6) cho tới khi có `GET /api/v1/branches` (F18).

## R12. Lỗi G1 (hoa hồng gói nhận chuyển nhượng) không sửa ở F13

- **Quyết định:** F13 không tự tính lại hoa hồng. Task nhắc kiểm issue F9 (Nguyễn Trọng Việt) đã đăng chưa (`HKT/van-de-can-quyet-01-12.md` mục 9.1). Đến 02/12 chưa thấy issue trên GitHub.
- **Lý do:** BR-F13-12, BR-F13-18; kế hoạch Sprint 3 mục 7.

## R13. Phi chức năng NF1

- **Quyết định:** bảng lương tính số liệu hiển thị (số ca, vắng, muộn, sớm, buổi PT) bằng một truy vấn gộp `GROUP BY staff_id` cho cả chi nhánh, không truy vấn từng nhân viên. Dữ liệu một chi nhánh: khoảng 10–30 nhân viên, vài trăm ca mỗi tháng, nên dưới 2 giây dễ đạt.
