# Research: F17 – Nhật ký hoạt động

Mỗi mục: **Quyết định**, **Lý do**, **Phương án đã cân nhắc**. Đọc từ mã trên `main` ngày 02/12/2026 (Spring Boot 4.1, Jackson 3 `tools.jackson`).

## R1. Không cần migration mới

- **Quyết định:** dùng nguyên `audit_logs` (`V1_04`) và khóa ngoại `branch_id` (`V8_03`). Không thêm cột, chỉ mục.
- **Lý do:** đủ cột cho mọi BR. Ba chỉ mục có sẵn `(entity, entity_id)`, `created_at`, `(branch_id, created_at)` phục vụ đúng hai kiểu lọc chính: chủ chuỗi lọc theo thời gian, quản lý lọc theo chi nhánh + thời gian (NF1).
- **Đã cân nhắc:** chỉ mục `(user_id, created_at)` cho bộ lọc người thao tác. Chưa cần: bộ lọc người luôn đi kèm khoảng ngày tối đa 31 ngày, nên PostgreSQL quét theo `created_at` rồi lọc tiếp là đủ nhanh. Thêm sau bằng `V9_xx` nếu đo NF1 không đạt.
- **Ghi chú:** bảng không có `CHECK` cho `action`, vì danh sách hành động mở rộng theo từng chức năng (ERD ghi "CREATE, UPDATE, DELETE, REFUND, CHANGE_ROLE, ..."). Quy ước tên nằm ở BR-F17-08 và hằng số trong `AuditLogService`.

## R2. Chữ ký `AuditLogService.record(...)` (N3)

- **Quyết định:**

  ```java
  // feature/auditlog/service/AuditLogService.java
  public void record(String action, String entity, Long entityId, Long branchId,
                     Map<String, ?> oldValue, Map<String, ?> newValue)
  ```

  Có sẵn hằng số `CREATE`, `UPDATE`, `DELETE`, `DEACTIVATE`, `CANCEL`. Hành động riêng (ví dụ `REFUND`, `APPROVE`, `RETIRE`) chức năng gọi tự đặt hằng số trong gói của mình.
- **Lý do:**
  - Khớp cách F11 (`research.md` R9: `entity = "equipment"`, `old_value = {"status": ...}`) và F15 (BR-F15-13: giá trị cũ và mới của `end_date`, `status`) đã mô tả.
  - Người gọi truyền `Map`, không truyền chuỗi JSON. Như vậy `AuditLogService` tự lọc khóa nhạy cảm (BR-F17-05) và so sánh "không đổi gì" (spec A2) được. Chức năng gọi cũng không phải tự chuyển sang JSON như `RefundService.oldValue()` hiện làm.
  - Người thao tác và IP **không** nằm trong tham số: service tự đọc từ phiên đăng nhập và request (R3, R4). Nhờ vậy không ai truyền nhầm người, và chữ ký ngắn.
- **Đã cân nhắc:**
  - (a) Tham số là một `record AuditEntry` dùng builder. Rõ tên hơn nhưng dài dòng cho 6 trường; Javadoc ghi ví dụ gọi là đủ.
  - (b) Truyền `CurrentUser` vào. Không dùng được cho tác vụ nền, và lặp lại việc Spring Security đã biết.

## R3. Người thao tác

- **Quyết định:** đọc `SecurityContextHolder.getContext().getAuthentication()`. Có xác thực hợp lệ thì dùng `CurrentUser.from(auth).userId()`. Không có (tác vụ nền, `AnonymousAuthenticationToken`) thì `user_id = null` (spec A1).
- **Lý do:** mọi request nghiệp vụ đã qua bộ lọc JWT trong `SecurityConfig`. Tác vụ nền (`@Scheduled`) chạy trên luồng riêng, không có `Authentication`, nên tự ra `null` đúng như ERD.
- **Rủi ro:** việc chạy bằng `@Async` sẽ mất ngữ cảnh. Hiện không chức năng nào ghi nhật ký trong luồng `@Async` (F10 chỉ gửi thông báo).

## R4. Địa chỉ IP

- **Quyết định:** đọc `RequestContextHolder.getRequestAttributes()`. Có request thì lấy phần tử đầu của `X-Forwarded-For` (cắt khoảng trắng, tối đa 45 ký tự), nếu không có header thì `getRemoteAddr()`. Không có request (tác vụ nền) thì `null`.
- **Lý do:** ADR 0008: mọi request đi qua Vercel, IP thật nằm ở `X-Forwarded-For`. `application.yml` không bật `server.forward-headers-strategy`, nên `getRemoteAddr()` trên staging trả IP của proxy. `RefundController` hiện dùng `getRemoteAddr()`, nên dòng `REFUND` đang ghi sai IP; khi F5 chuyển sang `AuditLogService` (BR-F17-09) thì tự sửa.
- **Giới hạn:** gọi thẳng Render (bỏ qua Vercel) thì người gọi tự đặt được `X-Forwarded-For`. Cột `ip` chỉ để tham khảo, không dùng để phân quyền. Ghi vào báo cáo.
- **Đã cân nhắc:** bật `server.forward-headers-strategy: framework` trong `application.yml`. Sửa cả `getRemoteAddr()` ở mọi nơi, nhưng đổi file cấu hình chung (chỉ Phú Trọng sửa sau N4) và ảnh hưởng chuyển hướng URL toàn ứng dụng. Ghi vào `HKT/van-de-can-quyet` để trưởng nhóm cân nhắc riêng.

## R5. Cùng giao dịch (BR-F17-02)

- **Quyết định:** `record(...)` gắn `@Transactional(propagation = Propagation.MANDATORY)`. Gọi khi không có giao dịch thì Spring ném `IllegalTransactionStateException` (AC-F17.1.1-06).
- Ghi bằng `EntityManager.persist(log)` rồi `flush()` ngay.
- **Lý do flush ngay:** `ClassRepository` (F8) đọc và ghi bằng `NamedParameterJdbcTemplate`, không qua Hibernate. Không flush thì dòng nhật ký nằm chờ trong phiên Hibernate, và câu SQL JDBC chạy sau trong cùng giao dịch (ví dụ `latestLock`) không thấy dòng đó. Flush ngay giữ hành vi giống câu `INSERT` hiện tại.
- **Đã cân nhắc:** `REQUIRES_NEW` (ghi nhật ký kể cả khi thao tác lỗi). Trái BR-F17-02: thao tác bị hủy mà vẫn có nhật ký "đã đổi giá" là sai sự thật.

## R6. Lưu JSON và lọc khóa nhạy cảm

- **Quyết định:** entity `AuditLog` ánh xạ `old_value`, `new_value` bằng `@JdbcTypeCode(SqlTypes.JSON) Map<String, Object>`. Trước khi lưu: bỏ đệ quy các khóa trong BR-F17-05 (không phân biệt hoa thường). `Map` rỗng sau khi lọc thì lưu `null`.
- **Không đổi gì:** `oldValue` và `newValue` đều khác `null` và `equals` nhau thì **không ghi**, trả về luôn (spec A2). Chức năng gọi vẫn nên chỉ truyền trường đã đổi.
- **Lý do:** Hibernate 7 hỗ trợ `jsonb` qua `SqlTypes.JSON`, khớp `ddl-auto = validate`. Lọc ở một chỗ thì chức năng gọi lỡ truyền cả entity người dùng cũng không lộ `password_hash`.
- **Đã cân nhắc:** lưu chuỗi JSON và `CAST(:v AS jsonb)` như mã cũ. Khi đọc lại phải tự parse, và không lọc khóa được.

## R7. Thời điểm

- **Quyết định:** `created_at` do `BaseEntity` + JPA auditing (`utcDateTimeProvider`) tự điền, giống mọi entity khác.
- **Lý do:** quy tắc mã số 7 (UTC). Kiểm thử cố định giờ bằng `Clock` của `TimeConfig` như các chức năng khác.

## R8. Truy vấn xem nhật ký và tên người thao tác

- **Quyết định:** truy vấn native chỉ đọc trong `feature/auditlog/repository/AuditLogQueryRepository`, có tham số:

  ```sql
  FROM audit_logs a
  LEFT JOIN users u   ON u.id = a.user_id
  LEFT JOIN staff s   ON s.user_id = a.user_id
  LEFT JOIN members m ON m.user_id = a.user_id
  LEFT JOIN branches b ON b.id = a.branch_id
  WHERE a.created_at >= :from AND a.created_at < :toExclusive
    AND (:branchId IS NULL OR a.branch_id = :branchId) ...
  ORDER BY a.created_at DESC, a.id DESC
  ```

  Tên hiển thị = `COALESCE(s.full_name, m.full_name, u.email)`. `user_id` rỗng thì giao diện ghi "Hệ thống".
- **Lý do:** quy tắc "không thêm hàm vào repository của người khác" (kế hoạch Sprint 3 mục 4). F17 chỉ đọc `users`, `staff`, `members`, `branches` trong gói của mình, như F16 làm. Chủ chuỗi không có dòng `staff` (ERD), nên cần `users.email` làm dự phòng.
- **Khoảng ngày:** `from = VnTime.dayStart(fromDate)`, `toExclusive = VnTime.dayStart(toDate + 1)`. Đúng AC-F17.2.1-03 (00:30 ngày 03/12 giờ Việt Nam thuộc ngày 03/12).
- **Phạm vi:** `BRANCH_MANAGER` thì `branchId` = `StaffService.requireBranchId(userId)`, bỏ qua tham số gửi lên (A2). `SUPER_ADMIN` thì dùng tham số nếu có.

## R9. Bộ lọc "người thao tác" trên giao diện

- **Quyết định:** thêm API `GET /api/v1/audit-logs/actors?fromDate&toDate` trả danh sách người **đã có dòng nhật ký** trong phạm vi và khoảng ngày (id, tên, vai trò). Giao diện dùng làm ô chọn.
- **Lý do:** chưa có API danh sách nhân viên dùng chung (F13 làm sau, 05–06/12). Lấy từ chính nhật ký thì không phụ thuộc F13, và chỉ hiện người có dữ liệu để lọc.
- **Đã cân nhắc:** ô nhập email. Dễ gõ sai, và chủ chuỗi khó nhớ email của từng lễ tân.

## R10. Nhãn tiếng Việt

- **Quyết định:** bảng nhãn đặt ở frontend `features/audit-logs/labels.ts` (`action` → "Hoàn tiền", "Ngừng bán"…; `entity` → "Hóa đơn", "Gói tập"…). Mã chưa có nhãn hiện nguyên mã (BR-F17-08).
- **Lý do:** nhãn là việc hiển thị. Chức năng mới thêm hành động chỉ cần thêm một dòng nhãn, không phải sửa backend F17. Danh sách nhãn ban đầu lấy từ bảng BR-F17-04 a, b, c.

## R11. Chuyển bốn nơi ghi cũ sang `AuditLogService` (BR-F17-09)

> **Chốt lại 02/12:** Sprint 3 chỉ làm dòng `RefundAuditRepository`. Ba dòng còn lại giữ nguyên làm tham khảo cho việc làm tiếp sau môn học.

| Nơi cũ | Cách chuyển | Lưu ý |
| --- | --- | --- |
| `RefundAuditRepository.insertRefund` | `RefundService` gọi `audit.record("REFUND", "invoices", id, branchId, old, new)`; bỏ tham số `ip` ở controller, service | IP từ nay lấy theo R4, đúng IP thật |
| `ClassRepository.auditAttendance`, `unlockBooking`, `lockBooking` | Phần `INSERT INTO audit_logs` chuyển sang service gọi `AuditLogService`; phần `UPDATE members` giữ trong repository | `latestLock` vẫn đọc `audit_logs` trực tiếp, giữ nguyên `action = 'CLASS_BOOKING_LOCK'` và khóa `lockedUntil`. người thao tác của `lockBooking` xem R11a |
| `TrainerAuditRepository` (3 hàm còn dùng) | Ba service F9 gọi `AuditLogService`; xóa lớp | Hàm `insertWorkoutLogCreated` trong lớp này không ai gọi, xóa luôn |
| `WorkoutLogAuditRepository` | `WorkoutLogService` gọi `AuditLogService`; xóa lớp | Giữ `action = CREATE`, `entity = workout_logs` vì F9 tra người ghi nhật ký tập theo hai giá trị này (TV-07) |

Kiểm thử cũ của F5, F8, F9 phải qua mà không sửa phần kiểm `audit_logs` (AC-F17.1.2-04). Riêng `lockBooking`: cần xem hiện ai là `actor` khi khóa tự động, xem mục R11a.

### R11a. `lockBooking` và người thao tác

- Hiện `lockBooking(member, branch, actor, …)` ghi `user_id = actor` là người vừa làm hành động gây khóa (hội viên hủy muộn, hoặc huấn luyện viên ghi vắng). Khi chuyển sang `AuditLogService`, `user_id` lấy từ phiên đăng nhập, cũng chính là người đó, nên **không đổi** kết quả. Gia Bảo kiểm lại khi làm issue.
