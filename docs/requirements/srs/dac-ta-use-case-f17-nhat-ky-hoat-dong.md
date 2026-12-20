# Đặc tả Use Case – F17: Nhật ký hoạt động (audit log)

> Ghép từ specs/017-f17-nhat-ky-hoat-dong/ (spec.md, data-model.md, contracts/api.md) ngày 10/12/2026 (S3-06). Từ ngày này file này là bản chuẩn.
> Ghi chú "research Rn" trỏ tới lý do chọn thiết kế trong [research.md](../../../specs/017-f17-nhat-ky-hoat-dong/research.md), không ghép vào SRS.

- **Mã chức năng:** F17
- **Version:** v3 (Mục tiêu)
- **Người biên soạn:** Bùi Trần Đức Việt (nháp do trưởng nhóm lập bằng Spec Kit, 02/12/2026)
- **Người duyệt chéo:** Thái Hùng Lân
- **Tài liệu chuẩn tham chiếu:**
  - [Bản chốt phạm vi](../ban-chot-pham-vi.md) – bảng chức năng (dòng 59), vai trò Chủ chuỗi (dòng 30), S9 (dòng 168), các đoạn "ghi nhật ký" (dòng 109, 118, 130)
  - [ERD v2 (`erd-v2.dbml`)](../../design/erd/erd-v2.dbml) – `audit_logs`, `users`, `staff`, `branches`
  - [Thiết kế dữ liệu](../../design/erd/thiet-ke-du-lieu.md) – bảng `audit_logs`; ràng buộc "Sửa điểm danh có dấu vết"
  - [Quy tắc mã nguồn](../../guides/quy-tac-ma-nguon.md)
  - [ADR 0008](../../decisions/0008-goi-api-cung-domain.md) (IP thật nằm trong `X-Forwarded-For`), [ADR 0014](../../decisions/0014-bo-danh-sach-cho-lop-hoc-nhom.md) (gỡ khóa đặt lớp ghi nhật ký), [ADR 0012](../../decisions/0012-quy-uoc-ma-truy-vet.md)
  - Kế hoạch Sprint 3: N3 (S3-12), S3-20, màn M-17 (mục 8.2, chốt 02/12)
  - Liên quan: [F5](dac-ta-use-case-f5-thanh-toan-tai-quay.md) (BR-F5-12 hoàn tiền), [F8](dac-ta-use-case-f8-lop-hoc-nhom.md) (BR-F8-02, BR-F8.6-01), [F9](dac-ta-use-case-f9-huan-luyen-vien.md) (BR-F9.15, BR-F9.17, BR-F9.19), F11 (BR-F11-12), F15 (BR-F15-13) trong `specs/`

---

## 1. Tổng quan chức năng

Nhật ký hoạt động trả lời câu hỏi: **ai đã đổi dữ liệu quan trọng, lúc nào, từ giá trị nào sang giá trị nào**. Ví dụ: quản lý chi nhánh Cầu Giấy đổi giá gói "3 tháng" từ 1.500.000 đ sang 1.200.000 đ lúc 14:05 ngày 03/12; chủ chuỗi mở nhật ký là thấy ngay.

F17 gồm hai phần:

- **Ghi nhật ký (N3, S3-12):** một hàm ghi chung `AuditLogService` cho mọi chức năng gọi, trong cùng giao dịch với thao tác chính. Thay cho việc mỗi chức năng tự viết câu `INSERT INTO audit_logs` riêng.
- **Xem nhật ký (S3-20):** API và màn M-17 `/nhat-ky` để chủ chuỗi, quản lý chi nhánh lọc và đọc nhật ký.

F17 cũng là nơi liệt kê **những thay đổi S9 nào phải ghi** (mục 4, BR-F17-04), để mở issue cho người giữ mã ở các chỗ còn thiếu.

**Vai trò:**

| Vai trò | Được làm |
| --- | --- |
| Chủ chuỗi (`SUPER_ADMIN`) | Xem nhật ký mọi chi nhánh, kể cả dòng do tác vụ nền ghi |
| Quản lý chi nhánh (`BRANCH_MANAGER`) | Xem nhật ký có chi nhánh là chi nhánh mình (chốt 02/12, kế hoạch Sprint 3 mục 11) |
| Lễ tân, Huấn luyện viên, Hội viên | Không xem nhật ký. Thao tác của họ vẫn được ghi khi thuộc danh mục BR-F17-04 |

**Ngoài phạm vi:** sửa hoặc xóa dòng nhật ký; xuất nhật ký ra file; cảnh báo theo thời gian thực; ghi nhật ký mọi lượt đọc dữ liệu (chỉ ghi thay đổi); tự động hoàn tác (undo) theo giá trị cũ.

---

## 2. Danh sách Use Case

| Mã UC | Tên Use Case | Tác nhân chính | Mức ưu tiên | Sprint thực hiện |
| --- | --- | --- | --- | --- |
| **UC-F17.1** | Ghi nhật ký khi có thay đổi quan trọng | Hệ thống (chức năng khác gọi `AuditLogService`) | Cao | Sprint 3 |
| **UC-F17.2** | Xem và lọc nhật ký hoạt động | Chủ chuỗi, Quản lý chi nhánh | Cao | Sprint 3 |
| **UC-F17.3** | Xem chi tiết một dòng nhật ký (giá trị cũ và mới) | Chủ chuỗi, Quản lý chi nhánh | Trung bình | Sprint 3 |

---

## 3. Đặc tả chi tiết từng Use Case

### 3.1. UC-F17.1: Ghi nhật ký khi có thay đổi quan trọng

- **Mã UC:** UC-F17.1
- **Tác nhân chính:** Hệ thống. Một chức năng khác (F3, F5, F8, F9, F11–F15, F18…) gọi `AuditLogService` khi làm một thay đổi thuộc danh mục BR-F17-04.
- **Tác nhân phụ:** Người dùng đang đăng nhập (lấy làm người thao tác); tác vụ nền (người thao tác rỗng).
- **Mô tả ngắn gọn:** Thao tác chính thành công thì có đúng một dòng nhật ký mô tả thay đổi. Thao tác chính thất bại thì không có dòng nào.

#### A. Tiền điều kiện
- Chức năng gọi đang ở trong một giao dịch ghi dữ liệu.
- Thay đổi thuộc danh mục BR-F17-04.

#### B. Hậu điều kiện
- **Thành công:** thêm một dòng `audit_logs` gồm người thao tác, chi nhánh, hành động, tên bảng, mã bản ghi, giá trị cũ, giá trị mới, địa chỉ IP, thời điểm (BR-F17-03). Dòng nằm trong cùng giao dịch với thao tác chính (BR-F17-02).
- **Thất bại:** thao tác chính bị hủy (rollback) thì dòng nhật ký cũng bị hủy. Ghi nhật ký lỗi thì thao tác chính cũng bị hủy.

#### C. Luồng sự kiện chính
1. Chức năng gọi thực hiện thay đổi dữ liệu (ví dụ cập nhật `packages.price`).
2. Chức năng gọi `AuditLogService` với: hành động, tên bảng, mã bản ghi, chi nhánh, giá trị cũ, giá trị mới.
3. Hệ thống tự lấy người thao tác từ phiên đăng nhập và IP từ request (BR-F17-03).
4. Hệ thống bỏ các trường nhạy cảm khỏi giá trị cũ và mới (BR-F17-05).
5. Hệ thống thêm dòng `audit_logs`, thời điểm lấy theo giờ UTC của máy chủ.
6. Giao dịch của thao tác chính kết thúc; dòng nhật ký được lưu cùng lúc.

#### D. Luồng thay thế và ngoại lệ
- **A1 – Tác vụ nền:** tại bước 3, không có phiên đăng nhập (một tác vụ chạy lúc 00:00 có thay đổi thuộc BR-F17-04). Hiện chưa tác vụ nền nào phải ghi; quy tắc này để sẵn cho chức năng sau. `user_id` và `ip` để rỗng; giao diện hiện người thao tác là "Hệ thống".
- **A2 – Không có gì thay đổi:** tại bước 1, giá trị mới bằng giá trị cũ (ví dụ gửi form sửa gói mà không đổi trường nào). Chức năng gọi không ghi nhật ký (BR-F17-03).
- **A3 – Gọi ngoài giao dịch:** chức năng gọi `AuditLogService` khi không có giao dịch đang mở. Hệ thống báo lỗi lập trình ngay (không ghi lẻ một mình), để lỗi lộ ra trong kiểm thử thay vì mất dấu vết khi chạy thật.
- **E1 – Thiếu thông tin bắt buộc:** thiếu hành động hoặc tên bảng. Hệ thống báo lỗi lập trình và thao tác chính bị hủy. Đây không phải lỗi người dùng nên không có thông báo tiếng Việt riêng; trả `500` qua bộ xử lý lỗi chung.

#### E. Quy tắc nghiệp vụ liên quan
- BR-F17-01, BR-F17-02, BR-F17-03, BR-F17-04, BR-F17-05, BR-F17-08, BR-F17-09 (mục 4).

#### G. Thiết kế giao diện và API liên quan

- Hàm nội bộ dùng chung: `AuditLogService.record(...)` (không có API HTTP `POST`/`PUT`/`PATCH`/`DELETE` cho nhật ký; chi tiết xem mục 7).

#### H. User story và tiêu chí chấp nhận

##### US-F17.1.1: Mọi thay đổi quan trọng đều để lại dấu vết
- **User story:** Là **chủ chuỗi**, tôi muốn **mọi thay đổi về giá, hoàn tiền, phân quyền, xóa dữ liệu đều được ghi lại tự động**, để **truy ra ai làm khi có sai sót hoặc gian lận**.
- **BR liên quan:** BR-F17-01, BR-F17-02, BR-F17-03, BR-F17-05
- **Version / Sprint:** v3 / Sprint 3
- **Issue:** Không có issue riêng (ADR 0015)
- **Tiêu chí chấp nhận:**
  - **AC-F17.1.1-01: Ghi đủ thông tin** (BR-F17-03)
    - **Given** Quản lý chi nhánh A (`users.id = 7`) đăng nhập; request đến với `X-Forwarded-For: 203.0.113.5, 10.0.0.1`
    - **When** Một chức năng gọi `AuditLogService` ghi hành động `UPDATE` trên `packages` mã 12, chi nhánh A, giá trị cũ `{"price": 1500000}`, giá trị mới `{"price": 1200000}`
    - **Then** Có một dòng `audit_logs` với `user_id = 7`, `branch_id` = A, `action = UPDATE`, `entity = packages`, `entity_id = 12`, `old_value`, `new_value` đúng như trên, `ip = 203.0.113.5`, `created_at` là thời điểm UTC
  - **AC-F17.1.1-02: Cùng giao dịch – thao tác chính lỗi** (BR-F17-02)
    - **Given** Một thao tác ghi nhật ký xong rồi gặp lỗi nghiệp vụ (`422`) ở bước sau
    - **When** Giao dịch bị hủy
    - **Then** Không có dòng `audit_logs` mới; dữ liệu chính không đổi
  - **AC-F17.1.1-03: Cùng giao dịch – ghi nhật ký lỗi** (BR-F17-02)
    - **Given** Ghi nhật ký bị lỗi (ví dụ thiếu `action`)
    - **When** Chức năng gọi `AuditLogService`
    - **Then** Thao tác chính bị hủy; dữ liệu chính không đổi
  - **AC-F17.1.1-04: Tác vụ nền** (BR-F17-03)
    - **Given** Không có người đăng nhập (tác vụ nền)
    - **When** Ghi nhật ký
    - **Then** `user_id` rỗng, `ip` rỗng; các cột khác đủ
  - **AC-F17.1.1-05: Không lưu dữ liệu nhạy cảm** (BR-F17-05)
    - **Given** Giá trị mới truyền vào có khóa `password`, `passwordHash` hoặc `token`
    - **When** Ghi nhật ký
    - **Then** Dòng `audit_logs` không chứa các khóa đó; các khóa khác giữ nguyên
  - **AC-F17.1.1-06: Gọi ngoài giao dịch bị chặn** (BR-F17-02)
    - **Given** Không có giao dịch đang mở
    - **When** Gọi `AuditLogService`
    - **Then** Báo lỗi ngay; không có dòng `audit_logs` mới
  - **AC-F17.1.1-07: IP khi không có header chuyển tiếp** (BR-F17-03)
    - **Given** Request gọi thẳng máy chủ, không có `X-Forwarded-For`, địa chỉ nguồn `127.0.0.1`
    - **When** Ghi nhật ký
    - **Then** `ip = 127.0.0.1`
  - **AC-F17.1.1-08: Không đổi gì thì không ghi** (BR-F17-03)
    - **Given** Giá trị cũ `{"price": 1500000}`, giá trị mới `{"price": 1500000}`
    - **When** Chức năng gọi `AuditLogService`
    - **Then** Không có dòng `audit_logs` mới; thao tác chính vẫn thành công

##### US-F17.1.2: Thay đổi S9 đang thiếu được bổ sung ghi nhật ký
- **User story:** Là **trưởng nhóm**, tôi muốn **biết thay đổi S9 nào trong mã hiện tại chưa ghi nhật ký và mở việc cho người giữ mã**, để **S9 được đáp ứng đầy đủ trước khi bảo vệ**.
- **BR liên quan:** BR-F17-04, BR-F17-08, BR-F17-09
- **Version / Sprint:** v3 / Sprint 3
- **Issue:** Không có issue riêng (ADR 0015)
- **Tiêu chí chấp nhận:**
  - **AC-F17.1.2-01: Đổi giá gói** (BR-F17-04)
    - **Given** Gói mã 12 giá 1.500.000 đ thuộc chi nhánh A
    - **When** Quản lý chi nhánh A sửa giá thành 1.200.000 đ (F3)
    - **Then** Có dòng `audit_logs` `UPDATE`, `entity = packages`, `entity_id = 12`, `old_value` có `price = 1500000`, `new_value` có `price = 1200000`. Sửa tên gói mà không đổi giá vẫn ghi (chỉ các trường đã đổi); gửi form không đổi trường nào thì không ghi
  - **AC-F17.1.2-02: Ngừng bán gói có dấu vết** (BR-F17-04)
    - **Given** Gói mã 12 `ACTIVE` thuộc chi nhánh A
    - **When** Quản lý chi nhánh A ngừng bán gói (F3)
    - **Then** Có dòng `audit_logs` `DEACTIVATE`, `entity = packages`, `entity_id = 12`, `old_value = {"status": "ACTIVE"}`, `new_value = {"status": "INACTIVE"}`
  - **AC-F17.1.2-03: Hủy hóa đơn chờ có dấu vết** (BR-F17-04)
    - **Given** Hóa đơn mã 30 `PENDING`, tổng 1.200.000 đ, thuộc chi nhánh A
    - **When** Lễ tân chi nhánh A hủy hóa đơn (F5)
    - **Then** Có dòng `audit_logs` `CANCEL`, `entity = invoices`, `entity_id = 30`, `user_id` = lễ tân, `old_value` có `status = PENDING` và `total = 1200000`, `new_value` có `status = CANCELLED`. Ghi nhật ký đặt trong `InvoiceService.cancel`, nên mọi lần hủy do nhân viên kích hoạt đều ghi, kể cả khi F15 hủy hóa đơn phí vì gói hết buổi lúc thu tiền (người thao tác là lễ tân đang thu). Tác vụ tự hủy hóa đơn quá hạn (F7, `PortalInvoiceService.cancelExpired`) không ghi
  - **AC-F17.1.2-04: Nơi cũ chuyển sang hàm chung, giữ tên hành động** (BR-F17-08, BR-F17-09)
    - **Given** Mã đã chuyển `RefundAuditRepository` sang `AuditLogService`; quản lý hoàn tiền từ IP `203.0.113.5` qua proxy (header `X-Forwarded-For: 203.0.113.5`)
    - **When** Chạy lại kiểm thử hoàn tiền (F5)
    - **Then** Kiểm thử cũ vẫn qua; dòng `audit_logs` vẫn `action = REFUND`, `entity = invoices`, cùng khóa JSON như trước; cột `ip` = `203.0.113.5`; không còn lớp `RefundAuditRepository`
  - **AC-F17.1.2-05: Nhật ký cũ vẫn đọc được** (BR-F17-09)
    - **Given** Các dòng do `RefundAuditRepository`, `TrainerAuditRepository`, `WorkoutLogAuditRepository`, `ClassRepository` ghi trước khi có N3
    - **When** Chủ chuỗi mở M-17
    - **Then** Thấy đủ các dòng đó, cùng cách hiển thị như dòng mới

---

### 3.2. UC-F17.2: Xem và lọc nhật ký hoạt động

- **Mã UC:** UC-F17.2
- **Tác nhân chính:** Chủ chuỗi, Quản lý chi nhánh
- **Mô tả ngắn gọn:** Mở màn M-17, lọc theo người thao tác, bảng, hành động, khoảng ngày; xem danh sách mới nhất trước, có phân trang.

#### A. Tiền điều kiện
- Người dùng đã đăng nhập với vai trò `SUPER_ADMIN` hoặc `BRANCH_MANAGER`.

#### B. Hậu điều kiện
- **Thành công:** trả danh sách dòng nhật ký trong phạm vi được xem (BR-F17-06). Không thay đổi dữ liệu; việc xem nhật ký không tự ghi nhật ký.
- **Thất bại:** không trả dòng nào.

#### C. Luồng sự kiện chính
1. Người dùng mở M-17 `/nhat-ky`. Mặc định hiện 7 ngày gần nhất (theo ngày Việt Nam), mới nhất trước, 20 dòng một trang.
2. Người dùng chọn bộ lọc: người thao tác, bảng (`entity`), hành động (`action`), từ ngày – đến ngày; chủ chuỗi lọc chi nhánh bằng ô chọn chi nhánh chung trên thanh trên (không có ô riêng trong bộ lọc; chọn "Toàn chuỗi" thì hiện mọi chi nhánh — BR-F18-14).
3. Hệ thống kiểm định dạng (E1) và quyền (E2).
4. Hệ thống giới hạn phạm vi theo vai trò (BR-F17-06), áp bộ lọc (BR-F17-07).
5. Hệ thống trả `200` với danh sách phân trang (`PageResponse`). Mỗi dòng có: thời điểm (giờ Việt Nam), người thao tác (họ tên, vai trò; "Hệ thống" nếu rỗng), chi nhánh, hành động, bảng, mã bản ghi, tóm tắt thay đổi. Màn rộng dưới 640px (tối thiểu 360px) thì mỗi dòng hiện thành một thẻ, không cuộn ngang.

#### D. Luồng thay thế và ngoại lệ
- **A1 – Không có dòng nào:** trả `200` với danh sách rỗng; giao diện hiện *"Không có nhật ký phù hợp với bộ lọc."*
- **A2 – Quản lý chọn chi nhánh khác:** quản lý gửi bộ lọc chi nhánh khác chi nhánh mình. Hệ thống bỏ qua bộ lọc đó và vẫn chỉ trả dòng của chi nhánh mình (không lộ việc chi nhánh kia có dữ liệu hay không).
- **E1 – 400:** sai định dạng ngày; từ ngày sau đến ngày; khoảng ngày dài hơn 31 ngày; `size` ngoài 1–100; `page` âm. Thông báo: *"Khoảng thời gian không hợp lệ."* hoặc lỗi theo từng trường.
- **E2 – 401/403:** chưa đăng nhập (401); vai trò lễ tân, huấn luyện viên, hội viên (403): *"Bạn không có quyền thực hiện thao tác này."*

#### E. Quy tắc nghiệp vụ liên quan
- BR-F17-06, BR-F17-07, BR-F17-08, BR-F17-10 (mục 4).
- **Phi chức năng:** NF1 – trang danh sách trả dưới 2 giây với 100.000 dòng nhật ký (dùng chỉ mục `(branch_id, created_at)` và `created_at` đã có).

#### G. Thiết kế giao diện và API liên quan

- API liên quan: `GET /api/v1/audit-logs`, `GET /api/v1/audit-logs/actors` (ô chọn người thao tác) (chi tiết xem mục 7).

#### H. User story và tiêu chí chấp nhận

##### US-F17.2.1: Chủ chuỗi xem nhật ký toàn chuỗi
- **User story:** Là **chủ chuỗi**, tôi muốn **lọc nhật ký theo người, bảng và thời gian trên mọi chi nhánh**, để **kiểm tra nhanh các thay đổi nhạy cảm**.
- **BR liên quan:** BR-F17-06, BR-F17-07, BR-F17-10
- **Version / Sprint:** v3 / Sprint 3
- **Issue:** Không có issue riêng (ADR 0015)
- **Tiêu chí chấp nhận:**
  - **AC-F17.2.1-01: Thấy mọi chi nhánh, mới nhất trước** (BR-F17-06)
    - **Given** Chi nhánh A có 3 dòng, chi nhánh B có 2 dòng, 1 dòng tác vụ nền có `branch_id` rỗng, tất cả trong 7 ngày gần nhất
    - **When** Chủ chuỗi mở M-17 không lọc
    - **Then** Trả `200`, đủ 6 dòng, sắp theo `created_at` giảm dần; dòng tác vụ nền hiện người thao tác "Hệ thống"
  - **AC-F17.2.1-02: Lọc theo người, bảng, hành động** (BR-F17-07)
    - **Given** Như AC-01; 2 trong 3 dòng của A do quản lý `users.id = 7` ghi trên `packages`
    - **When** Lọc `userId = 7`, `entity = packages`
    - **Then** Trả đúng 2 dòng đó
  - **AC-F17.2.1-03: Lọc theo ngày Việt Nam, tính cả hai đầu** (BR-F17-07)
    - **Given** Một dòng `created_at = 2026-12-02T17:30:00Z` (00:30 ngày 03/12 giờ Việt Nam), một dòng `2026-12-02T16:59:00Z` (23:59 ngày 02/12 giờ Việt Nam)
    - **When** Lọc từ 03/12 đến 03/12
    - **Then** Chỉ có dòng 00:30 ngày 03/12
  - **AC-F17.2.1-04: Khoảng ngày sai** (BR-F17-07)
    - **Given** Bất kỳ
    - **When** Lọc từ 10/12 đến 01/12; hoặc khoảng dài 32 ngày (01/12 đến 01/01)
    - **Then** Trả `400`; khoảng đúng 31 ngày (01/12 đến 31/12) thì `200`
  - **AC-F17.2.1-05: Phân trang** (BR-F17-07)
    - **Given** 45 dòng trong khoảng lọc
    - **When** Xem `page = 2`, `size = 20` (trang thứ ba, đánh số từ 0)
    - **Then** Trả 5 dòng; `totalElements = 45`; `size = 101` trả `400`
  - **AC-F17.2.1-06: Hiển thị tên người và nhãn tiếng Việt** (BR-F17-08, BR-F17-10)
    - **Given** Dòng `action = REFUND`, `entity = invoices`, do quản lý "Nguyễn Văn A" ghi
    - **When** Xem danh sách
    - **Then** Cột người thao tác hiện "Nguyễn Văn A – Quản lý chi nhánh"; hành động hiện "Hoàn tiền", bảng hiện "Hóa đơn". Dòng có `action` chưa có nhãn thì hiện nguyên mã

##### US-F17.2.2: Quản lý chi nhánh xem nhật ký chi nhánh mình
- **User story:** Là **quản lý chi nhánh**, tôi muốn **xem nhật ký của chi nhánh mình**, để **kiểm soát thao tác của lễ tân và huấn luyện viên**.
- **BR liên quan:** BR-F17-01, BR-F17-06
- **Version / Sprint:** v3 / Sprint 3
- **Tiêu chí chấp nhận:**
  - **AC-F17.2.2-01: Chỉ thấy chi nhánh mình** (BR-F17-06)
    - **Given** Như AC-F17.2.1-01; người xem là quản lý chi nhánh A
    - **When** Mở M-17 không lọc
    - **Then** Trả đúng 3 dòng của A; không thấy dòng của B và dòng `branch_id` rỗng
  - **AC-F17.2.2-02: Lọc chi nhánh khác bị bỏ qua** (BR-F17-06)
    - **Given** Quản lý chi nhánh A
    - **When** Gửi bộ lọc `branchId` = B
    - **Then** Trả `200` với đúng 3 dòng của A (không có dòng nào của B)
  - **AC-F17.2.2-03: Vai trò khác bị chặn** (BR-F17-06)
    - **Given** Người gọi là lễ tân, huấn luyện viên, hội viên; hoặc không có token
    - **When** Gọi API xem nhật ký hoặc mở `/nhat-ky`
    - **Then** API trả lần lượt `403`, `403`, `403`, `401`; giao diện không có mục menu "Nhật ký hoạt động" cho các vai trò này
  - **AC-F17.2.2-04: Không sửa, không xóa được nhật ký** (BR-F17-01)
    - **Given** Chủ chuỗi đăng nhập; dòng nhật ký mã 1042 tồn tại
    - **When** Gọi `PUT /api/v1/audit-logs/1042` hoặc `DELETE /api/v1/audit-logs/1042`
    - **Then** Trả `405`; dòng 1042 không đổi

---

### 3.3. UC-F17.3: Xem chi tiết một dòng nhật ký

- **Mã UC:** UC-F17.3
- **Tác nhân chính:** Chủ chuỗi, Quản lý chi nhánh
- **Mô tả ngắn gọn:** Bấm một dòng trên M-17 để xem giá trị cũ và mới đặt cạnh nhau, trường đã đổi được tô nổi.

#### A. Tiền điều kiện
- Dòng nhật ký nằm trong phạm vi được xem (BR-F17-06).

#### B. Hậu điều kiện
- Không thay đổi dữ liệu.

#### C. Luồng sự kiện chính
1. Người dùng bấm một dòng trên M-17.
2. Hệ thống kiểm quyền (E2) và phạm vi (E3).
3. Hệ thống trả `200` với đủ thông tin của dòng, gồm `old_value`, `new_value`, `ip`.
4. Giao diện hiện bảng ba cột: tên trường, giá trị cũ, giá trị mới. Trường có giá trị khác nhau được tô nổi. Trường chỉ có ở một bên thì bên kia hiện "—".

#### D. Luồng thay thế và ngoại lệ
- **A1 – Không có giá trị cũ hoặc mới:** hành động tạo mới (`old_value` rỗng) hoặc xóa (`new_value` rỗng). Cột tương ứng hiện "—" cho mọi trường.
- **E2 – 401/403:** như UC-F17.2 E2.
- **E3 – 404:** dòng không tồn tại hoặc ngoài chi nhánh của quản lý: *"Nhật ký không tồn tại trên hệ thống."*

#### E. Quy tắc nghiệp vụ liên quan
- BR-F17-06, BR-F17-10.

#### G. Thiết kế giao diện và API liên quan

- API liên quan: `GET /api/v1/audit-logs/{id}` (chi tiết xem mục 7).

#### H. User story và tiêu chí chấp nhận

##### US-F17.3.1: Xem giá trị cũ và mới
- **User story:** Là **chủ chuỗi**, tôi muốn **thấy giá trị trước và sau của một thay đổi**, để **biết chính xác điều gì đã bị đổi**.
- **BR liên quan:** BR-F17-06, BR-F17-10
- **Version / Sprint:** v3 / Sprint 3
- **Tiêu chí chấp nhận:**
  - **AC-F17.3.1-01: So sánh cũ và mới** (BR-F17-10)
    - **Given** Dòng `old_value = {"price": 1500000, "name": "3 tháng"}`, `new_value = {"price": 1200000, "name": "3 tháng"}`
    - **When** Chủ chuỗi mở chi tiết
    - **Then** Trả `200`; giao diện hiện hai trường; `price` được tô nổi, `name` không
  - **AC-F17.3.1-02: Ngoài phạm vi** (BR-F17-06)
    - **Given** Quản lý chi nhánh A; dòng thuộc chi nhánh B; hoặc dòng không tồn tại
    - **When** Mở chi tiết
    - **Then** Trả `404` cả hai trường hợp
  - **AC-F17.3.1-03: Dòng tạo mới hoặc xóa** (BR-F17-10)
    - **Given** Dòng `action = DELETE`, `entity = trainer_availabilities`, `new_value` rỗng
    - **When** Mở chi tiết
    - **Then** Cột giá trị mới hiện "—" cho mọi trường

---

## 4. Quy tắc áp dụng chung

- **BR-F17-01:** Nhật ký **chỉ thêm**. Không có API, màn hình hay mã nghiệp vụ nào sửa hoặc xóa dòng `audit_logs` (quy tắc mã số 8). Không có thời hạn tự xóa.
- **BR-F17-02:** Dòng nhật ký được ghi **trong cùng giao dịch** với thao tác chính. Thao tác bị hủy thì dòng nhật ký bị hủy; ghi nhật ký lỗi thì thao tác bị hủy. Không ghi nhật ký ngoài giao dịch (kế hoạch Sprint 3 mục 6, N3).
- **BR-F17-03:** Mỗi dòng gồm:
  - `user_id`: người đang đăng nhập (`users.id`); rỗng nếu do tác vụ nền (ERD).
  - `branch_id`: chi nhánh **của dữ liệu bị đổi** (ví dụ chi nhánh của gói, của hóa đơn), không phải chi nhánh của người làm. Rỗng khi dữ liệu không thuộc chi nhánh nào (ví dụ gói toàn chuỗi F18).
  - `action`: chữ in hoa, tối đa 50 ký tự (BR-F17-08).
  - `entity`: tên bảng bị đổi, ví dụ `packages`; `entity_id`: khóa chính của dòng bị đổi.
  - `old_value`, `new_value`: đối tượng JSON, **chỉ chứa các trường đã đổi** (cộng các trường cần để đọc hiểu, ví dụ lý do hủy). Khóa đặt theo kiểu camelCase như API. Không đổi trường nào thì không ghi.
  - `ip`: địa chỉ đầu tiên trong header `X-Forwarded-For` nếu có (ADR 0008), nếu không thì địa chỉ nguồn của request; rỗng với tác vụ nền.
  - `created_at`: thời điểm UTC (quy tắc mã số 7).
- **BR-F17-04:** Danh mục thay đổi **phải ghi nhật ký**, theo bốn nhóm của S9 (giá, hoàn tiền, phân quyền, xóa dữ liệu) và các chỗ SRS chức năng khác đã hứa. "Xóa dữ liệu" gồm cả xóa mềm: ngừng, hủy, thanh lý (quy tắc mã số 8).

  **a. Đã ghi trong mã hiện tại (Sprint 2):**

  | Thay đổi | Nhóm S9 / nguồn | Nơi ghi hiện tại | `action` | `entity` |
  | --- | --- | --- | --- | --- |
  | Quản lý hoàn tiền hóa đơn | Hoàn tiền; BR-F5-12 | `RefundAuditRepository` | `REFUND` | `invoices` |
  | Hội viên bị khóa đặt lớp (tự động) | Bản chốt dòng 109 | `ClassRepository.lockBooking` | `CLASS_BOOKING_LOCK` | `members` |
  | Quản lý gỡ khóa đặt lớp | BR-F8-02, ADR 0014 | `ClassRepository.unlockBooking` | `CLASS_BOOKING_UNLOCK` | `members` |
  | Sửa kết quả điểm danh lớp | BR-F8.6-01 | `ClassRepository.auditAttendance` | `CLASS_ATTENDANCE_CORRECT` | `class_bookings` |
  | Quản lý hủy hộ buổi PT | BR-F9.17, bản chốt dòng 118 | `TrainerAuditRepository` | `CANCEL` | `pt_sessions` |
  | Quản lý xác nhận, ghi vắng buổi PT quá hạn | BR-F9.19 | `TrainerAuditRepository` | `CONFIRM`, `NO_SHOW` | `pt_sessions` |
  | Huấn luyện viên xóa khung giờ rảnh | Xóa dữ liệu; BR-F9.15 | `TrainerAuditRepository` | `DELETE` | `trainer_availabilities` |
  | Huấn luyện viên ghi nhật ký tập | Truy người ghi (TV-07) | `WorkoutLogAuditRepository` | `CREATE` | `workout_logs` |

  **b. Thuộc S9 nhưng mã hiện tại chưa ghi** (mở issue cho người giữ mã, xem mục 6):

  | Thay đổi | Nhóm S9 | Chỗ trong mã | `action` | Người giữ mã | Sprint 3 (chốt 02/12) |
  | --- | --- | --- | --- | --- | --- |
  | Sửa gói tập, gồm đổi giá (`PUT /api/v1/packages/{id}`) | Giá | `PackageCatalogService.update` (F3) | `UPDATE` | Thái Hùng Lân | **Bổ sung** (AC-F17.1.2-01) |
  | Ngừng bán gói (`PUT /api/v1/packages/{id}/deactivate`) | Xóa dữ liệu | `PackageCatalogService.deactivate` (F3) | `DEACTIVATE` | Thái Hùng Lân | **Bổ sung** (AC-F17.1.2-02) |
  | Hủy hóa đơn chờ (`PUT /api/v1/invoices/{id}/cancel`) | Xóa dữ liệu | `InvoiceService.cancel` (F5) | `CANCEL` | Thái Hùng Lân | **Bổ sung** (AC-F17.1.2-03) |
  | Chuyển hồ sơ hội viên sang `INACTIVE` (`PUT /api/v1/members/{id}`) | Xóa dữ liệu | `MemberService` (F2) | `UPDATE` | Bùi Trần Đức Việt | Hạn chế đã biết |
  | Ngừng lịch lớp (`PUT /api/v1/class-schedules/{id}/deactivate`) | Xóa dữ liệu | `ClassScheduleService.deactivate` (F8) | `DEACTIVATE` | Phạm Gia Bảo | Hạn chế đã biết |
  | Hủy buổi lớp (`PUT /api/v1/class-sessions/{id}/cancel`) | Xóa dữ liệu | `ClassSessionService.cancel` (F8) | `CANCEL` | Phạm Gia Bảo | Hạn chế đã biết |

  Ba dòng "hạn chế đã biết" ghi vào báo cáo cuối kỳ; không mở issue trong Sprint 3.

  **c. Chức năng Sprint 3 phải ghi qua `AuditLogService` ngay từ đầu:** F11 thanh lý thiết bị (BR-F11-12); F15 duyệt, từ chối, kết thúc sớm bảo lưu, hoàn tất chuyển nhượng (BR-F15-13); F13 sửa lương cứng, tỷ lệ hoa hồng (kế hoạch Sprint 3 mục 10.1); F12 đổi giá bán sản phẩm, điều chỉnh kho; F14 tạo, sửa, ngừng mã giảm giá (giá); F18 gán hoặc đổi chi nhánh, vai trò của nhân viên (phân quyền). SRS của F12, F14, F18 phải có BR trỏ về BR-F17-04.

  **Không ghi:** đăng nhập, đổi mật khẩu, đọc dữ liệu, thao tác thường ngày đã có cột người làm riêng (check-in có `checkins.created_by`, thu tiền có `payments.received_by`).
- **BR-F17-05:** Không bao giờ ghi vào `old_value`, `new_value` các khóa: `password`, `passwordHash`, `token`, `refreshToken`, `resetToken` (không phân biệt hoa thường). `AuditLogService` tự bỏ các khóa này, kể cả khi chức năng gọi lỡ truyền vào.
- **BR-F17-06:** Phạm vi xem (S3, chốt 02/12):
  - `SUPER_ADMIN`: mọi dòng, kể cả dòng `branch_id` rỗng; lọc được theo chi nhánh.
  - `BRANCH_MANAGER`: chỉ dòng có `branch_id` = `staff.branch_id` của mình. Dòng `branch_id` rỗng không thấy. Bộ lọc chi nhánh bị bỏ qua. Dòng ngoài phạm vi trả `404` khi xem chi tiết.
  - Vai trò khác: `403`.
- **BR-F17-07:** Bộ lọc: người thao tác (`userId`), bảng (`entity`), hành động (`action`), chi nhánh (chỉ chủ chuỗi), từ ngày – đến ngày theo **ngày Việt Nam**, tính cả hai đầu. Khoảng tối đa 31 ngày (chốt 02/12); không gửi khoảng thì mặc định 7 ngày gần nhất tính cả hôm nay; chỉ gửi `toDate` thì `fromDate = toDate − 6`; chỉ gửi `fromDate` thì `toDate` = hôm nay. Sắp `created_at` giảm dần, cùng thời điểm thì `id` giảm dần. Phân trang `PageResponse`, `size` 1–100, mặc định 20.
- **BR-F17-08:** Tên `action` dùng chữ in hoa, nối gạch dưới. Hành động chung dùng `CREATE`, `UPDATE`, `DELETE`, `DEACTIVATE`, `CANCEL`; hành động nghiệp vụ riêng dùng tên riêng (`REFUND`, `APPROVE`, `REJECT`, `RETIRE`…). **Giữ nguyên** tên đã có ở bảng a, vì `ClassRepository.latestLock` đọc lại dòng `CLASS_BOOKING_LOCK` để tính mốc vi phạm đặt lớp (TV-03); đổi tên sẽ làm sai việc khóa đặt lớp. Giao diện có bảng nhãn tiếng Việt cho `action` và `entity`; mã chưa có nhãn thì hiện nguyên mã.
- **BR-F17-09:** Trong bốn chỗ đang tự ghi nhật ký (bảng a), **chỉ `RefundAuditRepository` chuyển sang gọi `AuditLogService` trong Sprint 3**, giữ nguyên `action`, `entity` và các khóa JSON đang dùng; nhờ vậy cột `ip` của dòng hoàn tiền lấy đúng IP người dùng (BR-F17-03). Ba chỗ còn lại (`ClassRepository` của F8; `TrainerAuditRepository`, `WorkoutLogAuditRepository` của F9) **giữ nguyên**, vẫn tự `INSERT INTO audit_logs`, và được ghi vào báo cáo cuối kỳ là nợ kỹ thuật (trưởng nhóm chốt lại 02/12: không đáng rủi ro làm sai khóa đặt lớp sát code freeze, vì người dùng không thấy khác biệt). Chức năng mới (BR-F17-04 c) vẫn bắt buộc gọi `AuditLogService`, không viết `INSERT` riêng. Kiểm bằng AC-F17.1.2-04. Dòng đã ghi trước khi chuyển vẫn hiển thị bình thường (AC-F17.1.2-05), vì cùng bảng `audit_logs`.
- **BR-F17-10:** Hiển thị: thời điểm (cả cột thời gian lẫn chuỗi thời điểm trong giá trị cũ, mới, dạng ISO hoặc dạng PostgreSQL) theo giờ Việt Nam (`dd/MM/yyyy HH:mm:ss`); người thao tác là họ tên (`staff.full_name`; hội viên thì `members.full_name`; chủ chuỗi không có dòng `staff` nên dùng `users.email`) kèm vai trò (`users.role`); `user_id` rỗng hiện "Hệ thống"; giá trị rỗng (`null`) trong giá trị cũ, mới hiện `—`. Tiền trong giá trị cũ, mới hiện dạng số nguyên VND có dấu chấm ngăn cách khi khóa là `price`, `total`, `amount`, `fee`, `baseSalary`, `discount`, `maxDiscount`, khóa `value` khi mã khuyến mãi giảm theo số tiền (`type = FIXED`), hoặc khóa kết thúc bằng `Price`, `Amount`, `Total` (ví dụ `unitPrice`, `discountAmount`).

---

## 5. Bảng dữ liệu liên quan

Nguồn: `erd-v2.dbml` (bảng `audit_logs`), migration `V1_04__create_audit_logs.sql`, `V8_03__add_all_foreign_keys.sql`. **Không có migration mới** (research R1).
File này là **mục F** của SRS; khi xuất SRS, mỗi bảng dưới đây đặt vào mục F của UC ghi ở cột "Dùng ở".

### 5.1. Bảng và cột

#### `audit_logs` (V1_04)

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

#### Bảng chỉ đọc để hiển thị (UC-F17.2, 3)

| Bảng | Cột | Dùng để |
| --- | --- | --- |
| `users` | `id`, `email`, `role` | Vai trò người thao tác; email làm tên dự phòng cho chủ chuỗi |
| `staff` | `user_id`, `full_name`, `branch_id` | Tên nhân viên; `branch_id` của quản lý đang xem (qua `StaffService.requireBranchId`) |
| `members` | `user_id`, `full_name` | Tên hội viên khi hội viên là người thao tác |
| `branches` | `id`, `name` | Tên chi nhánh trên mỗi dòng |

F17 không ghi vào các bảng này.

### 5.2. Bảng nhận dòng nhật ký (sau Sprint 3)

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

### 5.3. Đối tượng `AuditLog` (entity Java)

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

### 5.4. Kiểm tra dữ liệu (validation)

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

---

## 6. Tích hợp với chức năng liên quan

> Mục F (dữ liệu) và G (API) của từng UC do bước `plan` sinh ra (`data-model.md`, `contracts/`), ghép vào khi xuất SRS.

- **N1 (S3-10, Nguyễn Anh Tú):** route `/nhat-ky`, mục menu "Nhật ký hoạt động" cho `SUPER_ADMIN`, `BRANCH_MANAGER`, trang tạm.
- **N3 (S3-12, Đức Việt) đi trước S3-20 và trước F11, F12, F13, F14, F15, F18:** các chức năng này gọi `AuditLogService` (BR-F17-04 c).
- **F3, F5 (Thái Hùng Lân):** bổ sung ghi nhật ký sửa gói, ngừng bán gói, hủy hóa đơn chờ (BR-F17-04 b); chuyển `RefundAuditRepository` sang `AuditLogService` (BR-F17-09). Một issue.
- **F8 (Phạm Gia Bảo), F9 (Nguyễn Trọng Việt):** không có việc trong Sprint 3 (BR-F17-09, chốt lại 02/12). `ClassRepository`, `TrainerAuditRepository`, `WorkoutLogAuditRepository` giữ nguyên; hàm thừa `TrainerAuditRepository.insertWorkoutLogCreated` để lại, ghi cùng mục nợ kỹ thuật.
- **Không có migration mới:** bảng `audit_logs` và ba chỉ mục đã có từ `V1_04`, khóa ngoại `branch_id` từ `V8_03`.

---

## 7. API

File này là **mục G** của SRS. Mọi API có `Authorization: Bearer <access_token>`, lỗi trả `ProblemDetail` tiếng Việt.

Vai trò viết tắt: QL = Quản lý chi nhánh (`BRANCH_MANAGER`), CC = Chủ chuỗi (`SUPER_ADMIN`). Vai trò khác nhận `403`.

| # | Phương thức và đường dẫn | Vai trò | UC |
| --- | --- | --- | --- |
| 1 | `GET /api/v1/audit-logs` | QL, CC | UC-F17.2 |
| 2 | `GET /api/v1/audit-logs/{id}` | QL, CC | UC-F17.3 |
| 3 | `GET /api/v1/audit-logs/actors` | QL, CC | UC-F17.2 (ô chọn người) |
| — | `AuditLogService.record(...)` (hàm Java dùng chung, không phải API HTTP) | — | UC-F17.1 |

Không có API `POST`, `PUT`, `PATCH`, `DELETE` cho nhật ký (BR-F17-01).

### 7.1. Danh sách nhật ký

`GET /api/v1/audit-logs?fromDate=2026-12-01&toDate=2026-12-07&userId=7&entity=packages&action=UPDATE&branchId=1&page=0&size=20`

Mọi tham số không bắt buộc. Thiếu khoảng ngày thì lấy 7 ngày gần nhất tính cả hôm nay (BR-F17-07). `branchId` chỉ có tác dụng với CC; QL gửi thì bị bỏ qua (spec UC-F17.2 A2).

`200 OK` – `PageResponse`, sắp `createdAt` giảm dần, cùng thời điểm thì `id` giảm dần:

```json
{
  "content": [
    {
      "id": 1042,
      "createdAt": "2026-12-03T07:05:12Z",
      "userId": 7,
      "actorName": "Nguyễn Văn A",
      "actorRole": "BRANCH_MANAGER",
      "branchId": 1,
      "branchName": "Cầu Giấy",
      "action": "UPDATE",
      "entity": "packages",
      "entityId": 12,
      "changedFields": ["price"]
    },
    {
      "id": 1040,
      "createdAt": "2026-12-02T17:00:03Z",
      "userId": 9,
      "actorName": "Lê Văn C",
      "actorRole": "BRANCH_MANAGER",
      "branchId": 1,
      "branchName": "Cầu Giấy",
      "action": "CLASS_BOOKING_UNLOCK",
      "entity": "members",
      "entityId": 88,
      "changedFields": ["lockedUntil"]
    }
  ],
  "page": 0, "size": 20, "totalElements": 2, "totalPages": 1
}
```

- `createdAt` là UTC; giao diện đổi sang giờ Việt Nam (BR-F17-10).
- `changedFields`: các khóa có giá trị khác nhau giữa `old_value` và `new_value` (hợp hai bên), để giao diện tóm tắt mà không phải tải JSON đầy đủ.
- `userId` rỗng (tác vụ nền): `actorName`, `actorRole` cũng rỗng; giao diện hiện "Hệ thống".

Lỗi: `400` (sai ngày, khoảng quá 31 ngày, `size` ngoài 1–100); `401`; `403`.

### 7.2. Chi tiết một dòng

`GET /api/v1/audit-logs/{id}`

`200 OK`:

```json
{
  "id": 1042,
  "createdAt": "2026-12-03T07:05:12Z",
  "userId": 7,
  "actorName": "Nguyễn Văn A",
  "actorRole": "BRANCH_MANAGER",
  "branchId": 1,
  "branchName": "Cầu Giấy",
  "action": "UPDATE",
  "entity": "packages",
  "entityId": 12,
  "oldValue": { "price": 1500000 },
  "newValue": { "price": 1200000 },
  "ip": "203.0.113.5"
}
```

Lỗi: `400` (`id` không dương); `401`; `403`; `404` *"Nhật ký không tồn tại trên hệ thống."* (không tồn tại, hoặc QL xem dòng của chi nhánh khác hay dòng `branch_id` rỗng).

### 7.3. Danh sách người thao tác (cho ô lọc)

`GET /api/v1/audit-logs/actors?fromDate=2026-12-01&toDate=2026-12-07`

`200 OK` – những người có ít nhất một dòng nhật ký trong phạm vi được xem và khoảng ngày, sắp theo tên:

```json
[
  { "userId": 7, "name": "Nguyễn Văn A", "role": "BRANCH_MANAGER" },
  { "userId": 15, "name": "Trần Thị B", "role": "RECEPTIONIST" }
]
```

Không gồm dòng tác vụ nền. Lỗi: như API 1.

### 7.4. Hàm ghi dùng chung (N3, S3-12)

```java
// vn.edu.hust.nhom6.gym.feature.auditlog.service.AuditLogService
@Transactional(propagation = Propagation.MANDATORY)
public void record(String action, String entity, Long entityId, Long branchId,
                   Map<String, ?> oldValue, Map<String, ?> newValue)
```

Ví dụ gọi trong `PackageCatalogService.update` (F3):

```java
Map<String, Object> before = new LinkedHashMap<>(), after = new LinkedHashMap<>();
if (!Objects.equals(oldPrice, item.getPrice())) { before.put("price", oldPrice); after.put("price", item.getPrice()); }
if (!after.isEmpty()) {
    audit.record(AuditLogService.UPDATE, "packages", item.getId(), item.getBranchId(), before, after);
}
```

| Tham số | Bắt buộc | Ghi chú |
| --- | --- | --- |
| `action` | Có | Hằng số `CREATE`, `UPDATE`, `DELETE`, `DEACTIVATE`, `CANCEL` hoặc tên riêng in hoa (BR-F17-08) |
| `entity` | Có | Tên bảng |
| `entityId` | Không | Khóa chính dòng bị đổi |
| `branchId` | Không | Chi nhánh của dữ liệu; rỗng thì chỉ CC thấy dòng này |
| `oldValue`, `newValue` | Không | Chỉ trường đã đổi; khóa camelCase; hai bên bằng nhau thì không ghi |

Tự điền: `user_id` (phiên đăng nhập), `ip` (request), `created_at` (UTC). Gọi ngoài giao dịch: `IllegalTransactionStateException`.

---

## 8. Quyết định và giả định

### 8.1. Làm rõ yêu cầu (Clarifications)

#### Session 2026-12-02

- Q: Bốn chỗ đang tự ghi nhật ký (`RefundAuditRepository`, `TrainerAuditRepository`, `WorkoutLogAuditRepository`, `ClassRepository`) có chuyển sang `AuditLogService` trong Sprint 3 không? → A: Chỉ chuyển `RefundAuditRepository` (hoàn tiền, sửa luôn lỗi ghi IP của proxy), giữ nguyên `action`, `entity`. Ba chỗ còn lại (`ClassRepository` F8, `TrainerAuditRepository`, `WorkoutLogAuditRepository` F9) giữ nguyên trong Sprint 3, ghi vào báo cáo là nợ kỹ thuật (BR-F17-09). Chốt lại 02/12 sau rà soát: chuyển ba chỗ này người dùng không thấy khác gì, mà có rủi ro làm sai khóa đặt lớp sát code freeze.
- Q: Thay đổi S9 nào đang thiếu phải bổ sung ghi nhật ký trong Sprint 3? → A: Chỉ ba việc liên quan tiền của F3, F5: sửa gói (gồm đổi giá), ngừng bán gói, hủy hóa đơn chờ. Ngừng hồ sơ hội viên (F2), ngừng lịch lớp, hủy buổi lớp (F8) ghi vào báo cáo là hạn chế đã biết (BR-F17-04 b).
- Q: Mỗi lần lọc nhật ký được xem tối đa bao nhiêu ngày? → A: 31 ngày; mở trang lần đầu hiện 7 ngày gần nhất (BR-F17-07).
- Q: Quản lý chi nhánh có xem nhật ký không? → A: Có, chỉ dòng của chi nhánh mình (đã chốt 02/12 trong kế hoạch Sprint 3 mục 11; ghi lại để đủ nguồn).

### 8.2. Giả định cần người duyệt xác nhận

> **Trưởng nhóm xác nhận 02/12:** đồng ý mọi giả định dưới đây. Các giả định này nay là quy tắc của chức năng; khi ghép SRS giữ nguyên mục này.

1. Việc xem nhật ký không tự ghi nhật ký (tránh nhật ký phình ra vì chính nó).
2. (Đã chốt ở mục Clarifications: mặc định 7 ngày, tối đa 31 ngày mỗi lần lọc.)
3. Hội viên tự thao tác (ví dụ hủy chỗ lớp đúng hạn) không ghi nhật ký, trừ khi thuộc bảng a hoặc b.
4. Lễ tân không xem nhật ký, kể cả thao tác của chính mình (bản chốt phạm vi chỉ giao "xem nhật ký" cho chủ chuỗi).
5. Không có màn hình xuất nhật ký ra file; chủ chuỗi cần đối chiếu thì lọc trên màn hình.
