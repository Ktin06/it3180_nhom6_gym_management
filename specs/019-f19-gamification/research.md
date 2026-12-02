# Research: F19 – Gamification

Mỗi mục: **Quyết định**, **Lý do**, **Phương án đã cân nhắc**. Đọc từ mã trên `main` ngày 02/12/2026 và issue #292 (N5).

## R1. Một migration `V9_xx`: thêm trạng thái huy hiệu và nạp danh mục 7 huy hiệu

- **Quyết định:** một migration (giữ số ở #110 trước khi tạo file):
  1. `badges.status varchar(20) NOT NULL DEFAULT 'ACTIVE'`, `CHECK (status IN ('ACTIVE','INACTIVE'))` (BR-F19-12).
  2. `CHECK` cho cột `rule`: `rule->>'type' IN ('STREAK','CHECKIN_COUNT')` và mốc là số nguyên 1–365 (BR-F19-10).
  3. Nạp 7 huy hiệu BR-F19-04 bằng `INSERT … ON CONFLICT (code) DO UPDATE SET name, description, rule` để sửa luôn tên cũ "Đi tập liên tục N ngày" trên máy đã chạy dữ liệu mẫu.
  4. Cập nhật `erd-v2.dbml` và `thiet-ke-du-lieu.md` trong cùng PR (quy tắc file dùng chung, kế hoạch mục 7).
- **Lý do:** ERD không có cột trạng thái mà quy tắc mã số 8 cấm xóa cứng, nên cần cột để "ngừng dùng". Danh mục ban đầu phải có ở **mọi** môi trường; thư mục `db/seed` chỉ chạy ở `local`, `staging` (`application-local.yml`, `application-staging.yml`), nên nạp bằng migration. Flyway chạy migration trước `R__05`, nên `ON CONFLICT DO NOTHING` của `R__05` không ghi đè tên mới.
- **Đã cân nhắc:** (a) xóa huy hiệu nếu chưa ai đạt: vẫn là xóa cứng, trái quy tắc 8. (b) Để danh mục trong `R__05`: môi trường không có seed sẽ trống huy hiệu.
- **Việc kéo theo:** nhờ Phú Trọng (N4, giữ `db/seed`) bỏ 4 dòng `INSERT INTO badges` trong `R__05_checkin_huy_hieu.sql` sau khi migration gộp, để danh mục chỉ ở một nơi. Không bắt buộc cho chạy đúng.

## R2. Định dạng `rule` giữ đúng ví dụ ERD

- **Quyết định:** `{"type":"STREAK","days":N}` và `{"type":"CHECKIN_COUNT","count":N}`. Ánh xạ sang Java bằng `@JdbcTypeCode(SqlTypes.JSON)` vào record `BadgeRule(type, days, count)`, có hàm `threshold()` trả mốc theo loại.
- **Lý do:** đúng ghi chú cột `rule` trong `erd-v2.dbml` và dữ liệu mẫu có sẵn; mẫu `@JdbcTypeCode` đã dùng ở `WorkoutPlan`. API ra vào dùng hai trường phẳng `ruleType`, `threshold` cho giao diện dễ làm.
- **Đã cân nhắc:** tách thành hai cột `rule_type`, `threshold`: dễ truy vấn hơn nhưng lệch ERD và thêm việc cho migration.

## R3. Nghe sự kiện check-in

- **Quyết định:** `BadgeAwardListener` trong gói `feature/gamification`:
  `@TransactionalEventListener(phase = AFTER_COMMIT)` + `@Transactional(propagation = REQUIRES_NEW)`, bọc toàn bộ trong `try/catch` ghi log `WARN`.
- **Lý do:** issue #292 yêu cầu nghe `AFTER_COMMIT` (chỉ đếm check-in đã lưu thật, AC-F19.1.1-09). Sau commit không còn giao dịch nên ghi `member_badges` cần giao dịch mới. Bắt lỗi để không ném ngược về luồng check-in (AC-F19.1.1-08; Spring không hoàn tác check-in đã commit, nhưng lỗi chưa bắt sẽ làm API check-in trả 500 dù đã lưu).
- **Đã cân nhắc:** `@Async`: tách luồng hẳn, nhưng dự án chưa bật `@EnableAsync` và kiểm thử khó chờ hơn. Thời gian xét chỉ vài truy vấn nhỏ, chạy đồng bộ đủ nhanh (NF1).

## R4. Tính chuỗi và tổng số ngày trong Java, không lưu bảng

- **Quyết định:** một truy vấn `SELECT DISTINCT checkin_date FROM checkins WHERE member_id = ? ORDER BY 1` (trong `GamificationQueryRepository`, gói của F19), rồi lớp thuần `StreakCalculator` tính chuỗi hiện tại, chuỗi dài nhất, tổng số ngày, ngày gần nhất theo BR-F19-02.
- **Lý do:** thiết kế dữ liệu mục 8 ghi "không có bảng riêng; tính khi truy vấn từ `checkins`". Một hội viên tập nhiều nhất vài trăm ngày một năm, đọc hết vẫn nhẹ. Lớp thuần không cần Spring nên kiểm thử đơn vị nhanh, phủ được mọi ví dụ ngày trong AC.
- **Đã cân nhắc:** hàm cửa sổ SQL (`gaps and islands`) tính chuỗi trong cơ sở dữ liệu: khó đọc, khó giải thích cho nhóm; lưu cột `current_streak`: hai nơi giữ một thông tin, lệch khi có lỗi.
- **Ghi chú:** truy vấn chỉ đọc `checkins` trong gói F19, không thêm hàm vào `CheckinRepository` (kế hoạch mục 7: repository của `checkin` thuộc Minh Quân).

## R5. Cấp huy hiệu không trùng

- **Quyết định:** `INSERT INTO member_badges (member_id, badge_id, earned_at) VALUES (…) ON CONFLICT (member_id, badge_id) DO NOTHING` bằng truy vấn native.
- **Lý do:** hai lần xét cùng lúc (sau check-in và cấp bù khi mở màn) không ném lỗi (UC-F19.1 E2). Dựa vào ràng buộc `uq_member_badges_member_badge` có sẵn trong `V8_02`.
- **Đã cân nhắc:** kiểm `exists` rồi `save`: hở giữa hai bước, lỗi trùng khóa làm hỏng giao dịch.

## R6. Bảng xếp hạng bằng một truy vấn

- **Quyết định:** truy vấn native:
  `SELECT m.id, m.full_name, COUNT(DISTINCT c.checkin_date) AS days FROM members m JOIN checkins c ON c.member_id = m.id WHERE m.home_branch_id = :branch AND m.status = 'ACTIVE' AND m.deleted_at IS NULL AND c.checkin_date BETWEEN :monthStart AND :today AND c.checked_in_at >= :monthStartUtc GROUP BY m.id, m.full_name`, xếp hạng bằng `RANK() OVER (ORDER BY days DESC)`.
  Service lấy 10 dòng đầu, tìm dòng của người xem, rút gọn tên (BR-F19-09) **ở server** rồi mới trả.
- **Lý do:** `RANK()` cho đúng kiểu 1, 1, 3 (AC-F19.3.1-02). Điều kiện `checked_in_at >=` cho phép dùng chỉ mục có sẵn `ix_checkins_member_checked_in`; `checkin_date` giữ đúng ngày Việt Nam (AC-F19.3.1-04). Rút gọn ở server để tên đầy đủ không bao giờ ra khỏi API.
- **Đã cân nhắc:** thêm chỉ mục `(member_id, checkin_date)`: chỉ làm nếu S3-53 đo thấy chậm.

## R7. Lấy hội viên và chi nhánh nhà từ token

- **Quyết định:** controller `GamificationController` đặt dưới `/api/v1/me/...`, `@PreAuthorize("hasRole('MEMBER')")`, lấy `CurrentUser.from(auth)` rồi tra `members` theo `user_id` (truy vấn chỉ đọc trong gói F19), giống `MemberPortalController` (BR-F7.1).
- **Lý do:** không nhận `memberId`, `branchId` từ trình duyệt (BR-F19-09, S3). Đặt controller riêng trong gói F19 để không sửa `MemberPortalController`.

## R8. Biểu tượng huy hiệu

- **Quyết định:** cột `icon_url` lưu **khóa biểu tượng** trong một danh sách cố định ở giao diện (8 khóa: `rocket`, `star`, `trophy`, `crown`, `fire`, `thunderbolt`, `heart`, `smile`), dùng bộ `@ant-design/icons` đi kèm `antd`. Backend kiểm khóa thuộc danh sách (Bean Validation `@Pattern`). Rỗng thì giao diện dùng biểu tượng mặc định.
- **Lý do:** giả định 4 của spec; không phải làm tải ảnh lên (thêm API, lưu trữ, kiểm tra tệp).
- **Đã cân nhắc:** tải ảnh lên như ảnh đại diện (ADR 0011): nhiều việc, không đem lại giá trị nghiệp vụ.

## R9. Xét lại điều kiện huy hiệu đã cấp

- **Quyết định:** sửa huy hiệu kiểm `EXISTS member_badges WHERE badge_id = ?` trước khi đổi `rule` (BR-F19-11). Danh sách quản lý trả kèm `earnedCount` bằng `COUNT` nhóm theo `badge_id`.
- **Lý do:** đơn giản, đúng BR; danh mục chỉ vài chục dòng.

## R10. Màn M-19b chưa có trong bảng màn hình

- **Quyết định:** đề xuất M-19b `/huy-hieu`, vai trò Chủ chuỗi, trang `gamification/pages/BadgeCatalogPage.tsx`. Trưởng nhóm thêm vào kế hoạch Sprint 3 mục 8.3; Anh Tú thêm route và mục menu (file dùng chung chỉ Anh Tú sửa).
- **Lý do:** màn quản lý danh mục được chốt 02/12 (câu hỏi bước specify), sau khi N1 đã lên danh sách route.
