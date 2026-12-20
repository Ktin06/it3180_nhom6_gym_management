# Đặc tả Use Case – F5: Thanh toán tại quầy

- **Cập nhật:** 03/12/2026 — bổ sung AC-F5.2.1-13 theo review PR #297: chặn thu tiền hội viên INACTIVE hoặc xóa mềm; bản trước 26/11/2026 — S2-09/S2-10 (#184, #185), đồng bộ SRS từ S2-50 (#186, PR #256), bổ sung các lựa chọn triển khai đã thống nhất và giữ quy tắc chặn hóa đơn cổng hội viên quá hạn theo [nhận xét PR #257](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/257#issuecomment-7157367483).
- **Mã chức năng:** F5
- **Version:** v1 (Bắt buộc)
- **Người biên soạn:** Thái Hùng Lân
- **Người duyệt chéo:** Nguyễn Anh Tú (S2-32, #204; cập nhật theo phân công Sprint 2).
- **Tài liệu chuẩn tham chiếu:**
  - [Bản chốt phạm vi](../ban-chot-pham-vi.md) (mục Thanh toán; quy tắc S3, S7, S9, NF1, NF6)
  - [ERD v2 (`erd-v2.dbml`)](../../design/erd/erd-v2.dbml) (Nhóm 6: Bán hàng và thanh toán – `invoices`, `invoice_items`, `payments`)
  - [Thiết kế dữ liệu](../../design/erd/thiet-ke-du-lieu.md)
  - [ADR 0004: Thanh toán chỉ tại quầy](../../decisions/0004-thanh-toan-chi-tai-quay.md)
  - [Quy tắc mã nguồn](../../guides/quy-tac-ma-nguon.md)
  - [ADR 0012: Quy ước mã truy vết](../../decisions/0012-quy-uoc-ma-truy-vet.md)
  - [Chốt phạm vi F5 của trưởng nhóm tại #186](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/186#issuecomment-7082427117)

---

## 1. Tổng quan chức năng

Chức năng **F5 – Thanh toán tại quầy** là trung tâm dòng tiền và vận hành tài chính trực tiếp tại cơ sở của chuỗi phòng tập gym:
- **Phương thức thanh toán:** Hệ thống chỉ hỗ trợ thanh toán trực tiếp tại quầy bằng **Tiền mặt (`CASH`)** hoặc **Chuyển khoản ngân hàng (`BANK_TRANSFER`) qua mã VietQR**.
- **Không thanh toán online qua cổng:** Dự án không tích hợp cổng thanh toán trực tuyến (VNPay, Momo...) để tránh phức tạp về tài khoản doanh nghiệp, callback và đối soát tự động ([ADR 0004](../../decisions/0004-thanh-toan-chi-tai-quay.md)).
- **Cơ chế VietQR:** Đối với hình thức chuyển khoản, hệ thống tự động sinh ảnh/chuỗi VietQR động chuẩn Napas 247 chứa đúng số tài khoản chi nhánh, số tiền cần thanh toán (`invoices.total`) và nội dung chuyển khoản chuẩn theo mã hóa đơn (ví dụ: `CN01 HD000123`). Lễ tân kiểm tra biến động số dư và bấm xác nhận đã nhận tiền (S7).
- **Kích hoạt dịch vụ:** Gói tập (`memberships`) hoặc dịch vụ chỉ được kích hoạt sang `ACTIVE` (hoặc `UPCOMING` nếu là gia hạn) sau khi hóa đơn được chuyển thành công sang trạng thái đã thanh toán (`PAID`).
- **Phân quyền chặt chẽ:** Chỉ Lễ tân và Quản lý chi nhánh được xác nhận thu tiền (S7). Riêng nghiệp vụ **Hoàn tiền (`REFUND`)**, chỉ Quản lý chi nhánh mới có thẩm quyền và mọi thao tác hoàn tiền bắt buộc phải lưu vết vào nhật ký kiểm toán (`audit_logs` – S9).
- **Hoàn tiền chỉ để sửa sai sót khi thu tiền:** phòng tập không hoàn tiền khi hội viên đổi ý hay không muốn tập nữa (hội viên dùng bảo lưu hoặc chuyển nhượng gói, F15). Hệ thống chỉ cho hoàn khi gói tập của hóa đơn **chưa được dùng** (BR-F5-14), ví dụ lễ tân bán nhầm gói hoặc xác nhận thu tiền hai lần.
- **Phạm vi Sprint 1:** Lập hóa đơn và xác nhận thanh toán tại quầy (`CASH`, `VietQR`), tra cứu hóa đơn chi nhánh, hủy hóa đơn chờ tại quầy, xuất/in hóa đơn PDF.
- **Phạm vi Sprint 2:** Xử lý tiếp nhận hóa đơn chờ từ Cổng hội viên (F7). Tác vụ nền tự động hủy hóa đơn chờ `PENDING` quá hạn `PENDING_INVOICE_TTL_DAYS` thuộc **F7** (UC-F7.4 A1, BR-F7.5), không làm ở F5 (chốt 22/11/2026).

---

## 2. Danh sách Use Case

| Mã UC | Tên Use Case | Tác nhân chính | Mức ưu tiên | Sprint thực hiện |
| --- | --- | --- | --- | --- |
| **UC-F5.1** | Sinh mã VietQR và xem chi tiết thanh toán hóa đơn | Lễ tân, Quản lý chi nhánh | Cao | Sprint 1 |
| **UC-F5.2** | Ghi nhận thanh toán tại quầy và kích hoạt dịch vụ | Lễ tân, Quản lý chi nhánh | Cao | Sprint 1 |
| **UC-F5.3** | Tra cứu và quản lý hóa đơn tại quầy | Lễ tân, Quản lý chi nhánh, Chủ chuỗi | Cao | Sprint 1 |
| **UC-F5.4** | In và xuất hóa đơn PDF | Lễ tân, Quản lý chi nhánh, Hội viên | Trung bình | Sprint 1 |
| **UC-F5.5** | Hoàn tiền hóa đơn (Refund) | Quản lý chi nhánh | Trung bình | Sprint 1 / Sprint 2 |

---

## 3. Đặc tả chi tiết từng Use Case

---

### 3.1. UC-F5.1: Sinh mã VietQR và xem chi tiết thanh toán hóa đơn

- **Mã UC:** UC-F5.1
- **Tên Use Case:** Sinh mã VietQR và xem chi tiết thanh toán hóa đơn
- **Tác nhân chính:** Lễ tân (`RECEPTIONIST`), Quản lý chi nhánh (`BRANCH_MANAGER`)
- **Tác nhân phụ:** Dịch vụ VietQR Quick Link
- **Mô tả ngắn gọn:** Khi khách chọn hình thức chuyển khoản, hệ thống hiển thị thông tin hóa đơn và sinh mã QR động VietQR có sẵn số tiền và nội dung chuyển khoản để khách quét trên ứng dụng ngân hàng.

#### A. Tiền điều kiện (Preconditions)
- Lễ tân/Quản lý đã đăng nhập với JWT hợp lệ (S2).
- Hóa đơn cần thanh toán tồn tại trong hệ thống, thuộc chi nhánh của nhân viên thao tác, và đang ở trạng thái `PENDING`.

#### B. Hậu điều kiện (Postconditions)
- **Thành công:** Màn hình quầy hiển thị đầy đủ thông tin hóa đơn, chi tiết số tiền và ảnh mã VietQR kèm số tài khoản ngân hàng thụ hưởng của chi nhánh.
- **Thất bại:** Không hiển thị mã VietQR; trả thông báo lỗi tương ứng.

#### C. Luồng sự kiện chính (Basic Flow / Happy Path)
1. Lễ tân mở chi tiết một hóa đơn đang ở trạng thái `PENDING` và chọn phương thức thanh toán "Chuyển khoản VietQR".
2. Hệ thống kiểm tra JWT (S2) và quyền thao tác của Lễ tân/Quản lý chi nhánh (S3).
3. Hệ thống kiểm tra hóa đơn tồn tại, thuộc chi nhánh hiện tại, và đang ở trạng thái `status = PENDING`.
4. Hệ thống tra cứu thông tin tài khoản ngân hàng của chi nhánh từ bảng `system_configs` theo `branch_id` (các key: `BANK_ID`, `BANK_ACCOUNT_NO`, `BANK_ACCOUNT_NAME`; từng khóa chưa có cấu hình riêng thì lấy giá trị mặc định toàn chuỗi với `branch_id` rỗng) và số tiền cần thanh toán `invoices.total`. Nếu thiếu khóa ở cả hai phạm vi hoặc giá trị được chọn rỗng thì chuyển E5.
5. Hệ thống khởi tạo nội dung chuyển khoản chuẩn theo định dạng: `{branch_code} {invoice_code}` (ví dụ: `CN01 HD000088`).
6. Hệ thống tạo đường dẫn sinh ảnh VietQR Quick Link chuẩn Napas247:
   `https://img.vietqr.io/image/<BANK_ID>-<ACCOUNT_NO>-compact.png?amount=<total>&addInfo=<content>&accountName=<account_name>`
7. Hệ thống trả về `200 OK` kèm `VietQrPaymentDto` (chứa URL ảnh QR, thông tin ngân hàng thụ hưởng, mã hóa đơn, số tiền và cú pháp chuyển khoản).
8. Màn hình giao diện hiển thị mã VietQR cho khách hàng quét thanh toán.

#### D. Các luồng thay thế và ngoại lệ (Alternative / Exception Flows)
- **E1 – Chưa đăng nhập hoặc token hết hạn (401 Unauthorized):**
  - Tại bước 2, JWT không hợp lệ hoặc hết hạn.
  - Hệ thống trả `ProblemDetail` (401): *"Phiên đăng nhập hết hạn. Vui lòng đăng nhập lại."*
- **E2 – Không có quyền truy cập (403 Forbidden):**
  - Tại bước 2, người dùng không phải Lễ tân/Quản lý, gồm Huấn luyện viên, Hội viên và Chủ chuỗi (S3). Ngoài chi nhánh được xử lý ở E3 (404).
  - Hệ thống trả `ProblemDetail` (403): *"Bạn không có quyền thực hiện thao tác này."*
- **E3 – Hóa đơn không tồn tại (404 Not Found):**
  - Tại bước 3, không tìm thấy hóa đơn theo `id` hoặc hóa đơn ngoài chi nhánh của nhân viên. Hai trường hợp trả cùng thông báo (VD-16).
  - Hệ thống trả `ProblemDetail` (404): *"Hóa đơn không tồn tại trên hệ thống."*
- **E4 – Hóa đơn không ở trạng thái chờ thanh toán (422 Unprocessable Content):**
  - Tại bước 3, hóa đơn có `status` là `PAID`, `CANCELLED` hoặc `REFUNDED`.
  - Hệ thống trả `ProblemDetail` (422): *"Hóa đơn này không ở trạng thái chờ thanh toán."*
- **E5 – Thiếu cấu hình ngân hàng (422 Unprocessable Content):**
  - Thiếu một trong ba khóa ngân hàng tại cả chi nhánh và toàn chuỗi, hoặc giá trị được chọn rỗng.
  - Trả `ProblemDetail` (422): *"Chi nhánh chưa cấu hình tài khoản nhận chuyển khoản"*; không sinh QR.
- **E6 – ID không hợp lệ (400 Bad Request):**
  - ID không phải số nguyên hợp lệ hoặc nhỏ hơn hay bằng 0; trả `ProblemDetail` (400) có `errors.id`.
- **E7 – Hóa đơn cổng hội viên quá hạn (422 Unprocessable Content):**
  - Hóa đơn MEMBER_PORTAL còn PENDING nhưng now > created_at + PENDING_INVOICE_TTL_DAYS ngày; dù tác vụ F7 chưa hủy cũng không sinh VietQR.
  - Trả `ProblemDetail` (422): *"Hóa đơn chờ đã quá hạn thanh toán, vui lòng lập hóa đơn mới tại quầy."*; hóa đơn COUNTER không áp dụng hạn này.

#### E. Quy tắc nghiệp vụ liên quan (Business Rules)
- **BR-F5-01:** Số tiền nhúng trong mã VietQR bắt buộc lấy từ `invoices.total` được tính toán tại server (S7); client không được tự ý gửi số tiền lên để tạo QR.
- **BR-F5-02:** Nội dung chuyển khoản chuẩn hóa theo cấu trúc `{branch_code} {invoice_code}` để hỗ trợ nhân viên đối chiếu bằng mắt nhanh và chính xác với tin nhắn thông báo biến động số dư.
- **NF1:** API sinh thông tin VietQR phản hồi dưới 2 giây.

#### F. Dữ liệu và bảng cơ sở dữ liệu liên quan
- **Bảng tác động:** `invoices`, `branches`, `system_configs` (chỉ đọc)
- **Chi tiết trường dữ liệu:**
  | Tên bảng | Tên cột | Kiểu dữ liệu | Ràng buộc | Ý nghĩa / Ghi chú |
  | --- | --- | --- | --- | --- |
  | `invoices` | `id` | `bigint` | PK | Khóa chính hóa đơn |
  | `invoices` | `code` | `varchar(30)` | UNIQUE, NOT NULL | Mã hiển thị của hóa đơn |
  | `invoices` | `total` | `int` | NOT NULL, CHECK >= 0 | Số tiền thanh toán (VND) |
  | `invoices` | `status` | `varchar(20)` | NOT NULL | Bắt buộc là `PENDING` |
  | `branches` | `code` | `varchar(20)` | NOT NULL | Mã chi nhánh (ghép vào nội dung chuyển khoản) |
  | `system_configs` | `config_key` | `varchar(100)` | NOT NULL | `BANK_ID`, `BANK_ACCOUNT_NO`, `BANK_ACCOUNT_NAME` |
  | `system_configs` | `config_value` | `varchar(255)` | NOT NULL | Giá trị tài khoản ngân hàng thụ hưởng |

#### G. Thiết kế giao diện và API liên quan
- **API Endpoint:** `GET /api/v1/invoices/{id}/vietqr`
- **Header:** `Authorization: Bearer <access_token>`
- **Response Success (200 OK):**
  ```json
  {
    "invoiceId": 88,
    "invoiceCode": "HD000088",
    "total": 3000000,
    "bankId": "MB",
    "bankName": "MBBank (NHTM CP Quân Đội)",
    "accountNo": "0987654321",
    "accountName": "CONG TY GYM NHOM 6 CN01",
    "transferContent": "CN01 HD000088",
    "qrImageUrl": "https://img.vietqr.io/image/MB-0987654321-compact.png?amount=3000000&addInfo=CN01%20HD000088&accountName=CONG%20TY%20GYM%20NHOM%206%20CN01"
  }
  ```
- **Màn hình liên quan:** Màn hình "Thanh toán VietQR tại quầy" – `docs/design/wireframe/f5-thanh-toan-vietqr.drawio.svg`.

#### H. User story và tiêu chí chấp nhận (Acceptance Criteria)

##### US-F5.1.1: Mã VietQR cho hóa đơn
- **User story:** Là **Lễ tân**, tôi muốn **hiện mã VietQR có sẵn số tiền và nội dung**, để **khách chuyển khoản đúng, không nhầm**.
- **BR liên quan:** BR-F5-01, BR-F5-02, BR-F5-07; S2, S3, S7, NF1
- **Version / Sprint:** v1 / Sprint 2
- **Issue:** #140
- **Tiêu chí chấp nhận:**
  - **AC-F5.1.1-01: Sinh VietQR cho hóa đơn chờ bằng số tiền server** (BR-F5-01, BR-F5-02, S7)
    - **Given** Lễ tân hoặc Quản lý CN01 đã đăng nhập; hóa đơn PENDING thuộc CN01 có tổng tiền 3.000.000 đ
    - **When** Gọi GET /api/v1/invoices/{id}/vietqr
    - **Then** 200 OK; thông tin QR có đúng tài khoản thụ hưởng, số tiền 3000000 và nội dung {branch_code} {invoice_code}; dữ liệu chứa khoảng trắng hoặc dấu tiếng Việt được mã hóa đúng trong URL. Trình duyệt không quyết định số tiền; hóa đơn và gói tập không đổi trạng thái
  - **AC-F5.1.1-02: Chỉ sinh VietQR khi hóa đơn PENDING**
    - **Given** Hóa đơn cùng chi nhánh đã PAID, CANCELLED hoặc REFUNDED
    - **When** Gọi API VietQR
    - **Then** 422 Unprocessable Content: “Hóa đơn này không ở trạng thái chờ thanh toán.”; không thay đổi dữ liệu; giao diện hiển thị đúng thông báo lỗi
  - **AC-F5.1.1-03: Cấu hình ngân hàng ưu tiên theo chi nhánh**
    - **Given** Các khóa BANK_ID, BANK_ACCOUNT_NO, BANK_ACCOUNT_NAME có giá trị riêng tại CN01 và giá trị mặc định toàn chuỗi
    - **When** Sinh VietQR cho hóa đơn CN01
    - **Then** Dùng giá trị của CN01; với từng khóa không có giá trị riêng thì dùng giá trị toàn chuỗi. Không dùng tài khoản của chi nhánh khác
  - **AC-F5.1.1-04: Từ chối chưa đăng nhập và sai vai trò** (S2, S3)
    - **Given** Không có token hợp lệ; hoặc người gọi là Huấn luyện viên, Hội viên, Chủ chuỗi
    - **When** Gọi API VietQR
    - **Then** Chưa đăng nhập/token hết hạn trả 401: “Phiên đăng nhập hết hạn. Vui lòng đăng nhập lại.”; sai vai trò trả 403: “Bạn không có quyền thực hiện thao tác này.”; không sinh QR
  - **AC-F5.1.1-05: Hóa đơn ngoài chi nhánh được giấu như không tồn tại** (S3)
    - **Given** Lễ tân hoặc Quản lý CN01 gọi hóa đơn CN02, hoặc ID không tồn tại
    - **When** Gọi API VietQR
    - **Then** Cả hai trả 404 cùng câu “Hóa đơn không tồn tại trên hệ thống.”; không lộ thông tin hóa đơn, không thay đổi dữ liệu

  - **AC-F5.1.1-06: Thiếu cấu hình ngân hàng không sinh VietQR** (S5)
    - **Given** Hóa đơn PENDING đúng phạm vi; ít nhất một khóa BANK_ID, BANK_ACCOUNT_NO, BANK_ACCOUNT_NAME thiếu ở cả chi nhánh và toàn chuỗi, hoặc giá trị được chọn rỗng
    - **When** Lễ tân/Quản lý gọi VietQR
    - **Then** 422 “Chi nhánh chưa cấu hình tài khoản nhận chuyển khoản”; không thay đổi hóa đơn/gói. Chỉ chuẩn hóa lỗi tại luồng VietQR, giữ hợp đồng SystemConfigService dùng chung
  - **AC-F5.1.1-07: ID VietQR không hợp lệ** (S5)
    - **Given** Người gọi đúng quyền, ID không phải số nguyên hợp lệ hoặc nhỏ hơn hay bằng 0
    - **When** Gọi GET /api/v1/invoices/{id}/vietqr
    - **Then** 400 có errors.id; không sinh QR, không thay đổi dữ liệu

  - **AC-F5.1.1-08: Không sinh VietQR cho hóa đơn cổng hội viên quá hạn** (BR-F5-07)
    - **Given** Hóa đơn MEMBER_PORTAL còn PENDING đúng phạm vi nhưng now > created_at + PENDING_INVOICE_TTL_DAYS ngày, tác vụ tự hủy F7 chưa chạy
    - **When** Lễ tân/Quản lý gọi API VietQR
    - **Then** 422 “Hóa đơn chờ đã quá hạn thanh toán, vui lòng lập hóa đơn mới tại quầy.”; không sinh QR, không đổi hóa đơn/gói hoặc ghi phiếu thu. Đọc TTL của chi nhánh, thiếu thì dùng toàn chuỗi; trước hoặc đúng mốc hạn vẫn sinh được QR nếu đủ điều kiện khác. Hóa đơn COUNTER không áp dụng hạn này
  - **AC-F5.1.1-09: Không sinh VietQR cho hóa đơn 0 đồng** (BR-F5-01, S5)
    - **Given** Hóa đơn PENDING đúng phạm vi, chưa quá hạn và có `total = 0` (kể cả khi chi nhánh chưa cấu hình `BANK_*`)
    - **When** Lễ tân/Quản lý gọi API VietQR
    - **Then** 422 “Hóa đơn 0 đồng không cần chuyển khoản, vui lòng xác nhận tại quầy.”; không sinh QR, không đổi hóa đơn/gói hoặc ghi phiếu thu. Hóa đơn 0 đồng vẫn xác nhận thu tiền tại quầy theo AC-F5.2.1-03


---

### 3.2. UC-F5.2: Ghi nhận thanh toán tại quầy và kích hoạt dịch vụ

- **Mã UC:** UC-F5.2
- **Tên Use Case:** Ghi nhận thanh toán tại quầy và kích hoạt dịch vụ
- **Tác nhân chính:** Lễ tân (`RECEPTIONIST`), Quản lý chi nhánh (`BRANCH_MANAGER`)
- **Tác nhân phụ:** Không có
- **Mô tả ngắn gọn:** Lễ tân bấm xác nhận sau khi đã thu đủ tiền mặt hoặc đã đối chiếu tin nhắn biến động số dư ngân hàng khớp với mã VietQR. Hệ thống tạo phiếu thu `payments`, chuyển hóa đơn sang `PAID`, và tự động kích hoạt gói tập (`memberships`) liên đới.

#### A. Tiền điều kiện (Preconditions)
- Lễ tân hoặc Quản lý chi nhánh đã đăng nhập với JWT hợp lệ (S2).
- Hóa đơn tồn tại trong hệ thống, thuộc chi nhánh của nhân viên thao tác, và đang ở trạng thái `PENDING`.

#### B. Hậu điều kiện (Postconditions)
- **Thành công:**
  - Bảng `payments`: Thêm 1 dòng mới với `status = CONFIRMED`, `amount = invoices.total`, `received_by = user_id`, `paid_at = now()`.
  - Bảng `invoices`: Cập nhật `status = PAID`, `paid_at = now()`.
  - Bảng `memberships` (nếu hóa đơn chứa dòng gói tập `PACKAGE`):
    - Xác định số ngày hiệu lực của gói từ chính bản ghi `memberships` PENDING: `số ngày = (memberships.end_date - memberships.start_date + 1)` (không đọc lại `packages.duration_days` từ bảng `packages` để tránh bị ảnh hưởng nếu danh mục gói bị sửa đổi sau khi lập hóa đơn).
    - Chuyển `status = ACTIVE` (nếu hội viên mua mới, chưa có gói cùng loại đang `ACTIVE` hoặc `FROZEN` tại chi nhánh); `start_date` cập nhật bằng ngày thanh toán (`:today` theo giờ Việt Nam `Asia/Ho_Chi_Minh`), `end_date = start_date + số ngày - 1`.
    - Chuyển `status = UPCOMING` (nếu là gói gia hạn nối tiếp khi hội viên đã có gói cùng loại đang `ACTIVE` hoặc `FROZEN` theo BR-F3-11):
      + Nếu gói cũ là gói `TIME`, gói `PT` (kể cả dữ liệu 0 buổi vẫn còn ACTIVE/FROZEN) hoặc gói `SESSION` còn buổi (`remaining_sessions > 0`): `start_date = end_date_gói_cũ + 1 ngày`, không sớm hơn hôm nay.
      + Chỉ khi gói cũ là `SESSION` đã hết buổi (`remaining_sessions = 0`, vẫn giữ `ACTIVE` đến hết ngày hôm nay): `start_date = :today + 1 ngày` (bắt đầu từ ngày mai theo `ban-chot-pham-vi.md` dòng 85 và `ADR 0005` mục 27).
      + `end_date = start_date + số ngày - 1`.
- **Thất bại:** Dữ liệu giữ nguyên vẹn (rollback giao dịch); không có bản ghi `payments` rác.

#### C. Luồng sự kiện chính (Basic Flow / Happy Path)
1. Lễ tân chọn phương thức thanh toán (`CASH` hoặc `BANK_TRANSFER`), nhập mã tham chiếu giao dịch `transactionRef` (tùy chọn với chuyển khoản), và bấm "Xác nhận đã nhận tiền".
2. Hệ thống kiểm tra JWT hợp lệ và vai trò Lễ tân/Quản lý chi nhánh (Spring Security – S2, S3, S7).
3. Hệ thống kiểm tra tính hợp lệ của dữ liệu đầu vào (Bean Validation – S5): `method` bắt buộc là `CASH` hoặc `BANK_TRANSFER`; `transactionRef` tùy chọn, tối đa 100 ký tự theo ERD.
4. Hệ thống nạp hóa đơn từ bảng `invoices`, kiểm tra thuộc chi nhánh và có `status = PENDING`. Nếu hóa đơn có `member_id`, khóa dòng hội viên (kể cả hồ sơ xóa mềm) rồi kiểm tra `status = ACTIVE` và `deleted_at IS NULL`; nếu không thỏa thì chuyển E6d trước mọi cập nhật tiền hoặc kích hoạt dịch vụ. Hóa đơn khách lẻ không có hội viên bỏ qua kiểm tra này.
5. Hệ thống thực hiện các thay đổi dữ liệu trong cùng một giao dịch an toàn `@Transactional`:
   - a. Khóa lạc quan kiểm tra phiên bản `@Version` trên bản ghi `invoices` để chống ghi đè đồng thời.
   - b. Tạo bản ghi `payments`: `invoice_id`, `method`, `amount = invoices.total`, `status = CONFIRMED`, `transaction_ref`, `received_by = current_user.id`, `paid_at = now()`.
   - c. Cập nhật `invoices`: `status = PAID`, `paid_at = now()`. Trong Service, gọi `invoiceRepository.saveAndFlush(invoice)` để kích hoạt kiểm tra khóa lạc quan ngay lập tức; nếu xung đột phiên bản, bắt `OptimisticLockingFailureException` và ném `ConflictException` (409).
   - d. Kích hoạt dịch vụ: Tra cứu các dòng `invoice_items` của hóa đơn:
     - Nếu có dòng `item_type = PACKAGE`: Tra cứu bản ghi `memberships` liên kết qua `invoice_item_id`.
     - **Kiểm tra lại điều kiện tại thời điểm thanh toán (Re-check):** Hệ thống kiểm tra xem hội viên đã có gói nào khác cùng loại ở trạng thái `UPCOMING` chưa (do một hóa đơn khác vừa được thanh toán trước đó). Nếu đã có, từ chối giao dịch và chuyển sang ngoại lệ **E6b** (422 Unprocessable Content).
     - Xác định số ngày hiệu lực của gói đã chốt lúc tạo hóa đơn: `số ngày = (memberships.end_date - memberships.start_date + 1)` (hệ thống tính toán từ 2 mốc ngày dự kiến đã lưu lúc tạo PENDING, **tuyệt đối không đọc lại `packages.duration_days`** từ bảng `packages` để tránh trường hợp quản lý chi nhánh chỉnh sửa cấu hình gói trong danh mục trong thời gian hóa đơn đang chờ thanh toán).
     - Nếu hội viên chưa có gói cùng loại đang `ACTIVE` hoặc `FROZEN`: cập nhật `memberships.status = ACTIVE`, `start_date = :today` (ngày hiện tại tính theo múi giờ `Asia/Ho_Chi_Minh`, không dùng `CURRENT_DATE` UTC của PostgreSQL), `end_date = start_date + số ngày - 1`.
     - Nếu hội viên đã có gói cùng loại đang `ACTIVE` hoặc `FROZEN`: cập nhật `memberships.status = UPCOMING`:
       + Nếu gói cũ là `TIME`, `PT` (kể cả dữ liệu 0 buổi vẫn còn ACTIVE/FROZEN) hoặc `SESSION` còn buổi (`remaining_sessions > 0`): `start_date = end_date_gói_cũ + 1 ngày`, không sớm hơn hôm nay.
       + Chỉ khi gói cũ là `SESSION` đã hết buổi (`remaining_sessions = 0`): `start_date = :today + 1 ngày` (bắt đầu từ ngày mai).
       + `end_date = start_date + số ngày - 1` (theo BR-F3-11, BR-F5-04).
6. Hệ thống trả về `200 OK` kèm `PaymentConfirmationDto` thông báo xác nhận thanh toán thành công và trạng thái gói tập đã được kích hoạt.

#### D. Các luồng thay thế và ngoại lệ (Alternative / Exception Flows)
- **E1 – Dữ liệu đầu vào không hợp lệ (400 Bad Request):**
  - Tại bước 3, thiếu `method`, `method` khác `CASH`/`BANK_TRANSFER`, hoặc `transactionRef` dài quá 100 ký tự.
  - Hệ thống trả `ProblemDetail` (400) với lỗi theo trường `method` hoặc `transactionRef`; không ghi thay đổi.
- **E2 – Chưa đăng nhập hoặc token hết hạn (401 Unauthorized):**
  - Tại bước 2, JWT không hợp lệ hoặc hết hạn.
  - Hệ thống trả `ProblemDetail` (401): *"Phiên đăng nhập hết hạn. Vui lòng đăng nhập lại."*
- **E3 – Không có quyền thao tác (403 Forbidden):**
  - Tại bước 2, người dùng không phải Lễ tân hoặc Quản lý chi nhánh (gồm Chủ chuỗi, Huấn luyện viên, Hội viên cố gọi API xác nhận – vi phạm S7).
  - Hệ thống trả `ProblemDetail` (403): *"Bạn không có quyền thực hiện thao tác này."*
- **E4 – Hóa đơn không tồn tại (404 Not Found):**
  - Tại bước 4, không tìm thấy hóa đơn theo `id` hoặc hóa đơn thuộc chi nhánh khác; không phân biệt hai trường hợp trong thông báo (VD-16).
  - Hệ thống trả `ProblemDetail` (404): *"Hóa đơn không tồn tại trên hệ thống."*
- **E5 – Xung đột dữ liệu đồng thời (409 Conflict):**
  - Tại bước 5a/5c, hai lễ tân cùng mở màn hình và cùng bấm xác nhận thu tiền cho cùng một hóa đơn; phiên bản `invoices.version` bị xung đột (`@Version`).
  - Trong Service, hệ thống gọi `invoiceRepository.saveAndFlush(invoice)`, bắt `OptimisticLockingFailureException` và ném `ConflictException` (409) với thông báo riêng: *"Dữ liệu hóa đơn vừa được cập nhật bởi thao tác khác. Vui lòng tải lại hóa đơn."* (áp dụng cả khi thao tác đồng thời là thu tiền hoặc hủy).
- **E6a – Hóa đơn không ở trạng thái chờ thanh toán (422 Unprocessable Content):**
  - Tại bước 4, hóa đơn không có `status = PENDING` (đã là `PAID`, `CANCELLED` hoặc `REFUNDED`).
  - Hệ thống trả `ProblemDetail` (422): *"Hóa đơn đã được thanh toán hoặc đã bị hủy trước đó."*
- **E6c – Hóa đơn cổng hội viên quá hạn (422 Unprocessable Content):**
  - Sau khi khóa hội viên và trước khi cập nhật hóa đơn, kiểm tra now > created_at + PENDING_INVOICE_TTL_DAYS ngày đối với MEMBER_PORTAL; đọc TTL theo chi nhánh rồi toàn chuỗi.
  - Trả `ProblemDetail` (422): *"Hóa đơn chờ đã quá hạn thanh toán, vui lòng lập hóa đơn mới tại quầy."*; không ghi phiếu thu hay đổi hóa đơn/gói. Tác vụ hủy vẫn thuộc F7; hóa đơn COUNTER không áp dụng hạn này.
- **E6d – Hội viên đã ngừng hoạt động hoặc xóa mềm (422 Unprocessable Content):**
  - Tại bước 4, hội viên của hóa đơn có `status != ACTIVE` hoặc `deleted_at` khác rỗng, kể cả trạng thái đã đổi sau khi lập hóa đơn.
  - Trả **"Hội viên đã ngừng hoạt động, không thể thu tiền."**; hóa đơn và gói chờ giữ `PENDING`, không ghi phiếu thu hoặc kích hoạt/chuyển quyền tập. Áp dụng cả dòng PACKAGE và TRANSFER_FEE. Hóa đơn khách lẻ `member_id` rỗng không bị chặn bởi điều kiện này.

- **E6b – Hội viên đã có gói cùng loại đang chờ kích hoạt (422 Unprocessable Content):**
  - Tại bước 5d, kiểm tra lại điều kiện kích hoạt: nếu hội viên đã có một gói khác cùng loại ở trạng thái `UPCOMING` (do một hóa đơn khác vừa được xác nhận thanh toán trước đó), hệ thống từ chối kích hoạt và trả `ProblemDetail` (422): *"Hội viên đã có gói cùng loại đang chờ kích hoạt (UPCOMING). Không thể kích hoạt thêm gói này. Vui lòng liên hệ quản lý để kiểm tra hoặc hoàn tiền hóa đơn."*

#### E. Quy tắc nghiệp vụ liên quan (Business Rules)
- **BR-F5-03:** Chỉ Lễ tân và Quản lý chi nhánh mới có quyền xác nhận đã thu tiền tại quầy (S7, [ADR 0004](../../decisions/0004-thanh-toan-chi-tai-quay.md)).
- **BR-F5-04:** Gói tập chỉ kích hoạt (`ACTIVE` hoặc `UPCOMING`) khi và chỉ khi hóa đơn chuyển sang trạng thái `PAID`. Ngày bắt đầu và ngày kết thúc của gói được tính toán lại tại chính thời điểm thanh toán thành công theo ngày hiện tại (`:today` theo múi giờ `Asia/Ho_Chi_Minh` – BR-F3-12). Số ngày hiệu lực của gói được bảo toàn nguyên vẹn dựa trên khoảng ngày dự kiến đã lưu lúc lập hóa đơn (`memberships.end_date - memberships.start_date + 1`), không bị ảnh hưởng nếu Quản lý chi nhánh thay đổi `packages.duration_days` trong danh mục sau đó (BR-F3-06).
  - Nếu hội viên đã có gói cùng loại đang `ACTIVE` hoặc `FROZEN`, gói mới bắt buộc chuyển `UPCOMING` để đảm bảo ràng buộc duy nhất `uq_one_active_per_type` (BR-F3-10, BR-F3-11).
  - Quy tắc xác định `start_date` cho gói `UPCOMING`: nếu gói cũ là `TIME`, `PT` (kể cả dữ liệu 0 buổi vẫn còn ACTIVE/FROZEN) hoặc `SESSION` còn buổi, `start_date = end_date_gói_cũ + 1 ngày`, không sớm hơn hôm nay; chỉ khi gói cũ là `SESSION` đã về 0 buổi (`remaining_sessions = 0`, vẫn giữ `ACTIVE` hết hôm nay), gói mới bắt đầu từ ngày mai: `start_date = :today + 1 ngày` (`ban-chot-pham-vi.md` dòng 85, `ADR 0005` mục 27).
  - **Phân biệt PT với SESSION:** F9 chuyển PT hết buổi sang EXPIRED ngay khi xác nhận buổi cuối. Với dữ liệu PT 0 buổi vẫn còn ACTIVE/FROZEN, S2-09 kế thừa phép tính sau ngày hết hạn gói cũ của S2-07 theo AC-F5.2.1-11; không thực hiện tác vụ sửa trạng thái gói cũ trong giao dịch thu tiền.
- **BR-F5-05:** Toàn vẹn đồng thời (NF6): Bảng `invoices` sử dụng khóa lạc quan `@Version`. Service sử dụng `invoiceRepository.saveAndFlush(invoice)`, bắt `OptimisticLockingFailureException` và ném `ConflictException` (409) để trả thông báo xung đột cụ thể. Nếu hai nhân viên cùng xác nhận một hóa đơn, chỉ một giao dịch thành công, giao dịch còn lại nhận lỗi 409.
- **Quyết định VD-10 (20/11/2026):** Hóa đơn tổng tiền 0 vẫn chuyển PAID và ghi phiếu thu CONFIRMED amount=0; không bỏ phiếu thu. S2-09 đã đồng bộ ERD và bổ sung migration `V9_06__payments_amount_cho_phep_0.sql` để đổi ràng buộc thành `amount >= 0`, tiếp tục chặn số âm và giữ nguyên các migration đã gộp.
- **NF1:** Phản hồi xác nhận thanh toán và kích hoạt gói dưới 2 giây.

#### F. Dữ liệu và bảng cơ sở dữ liệu liên quan
- **Bảng tác động:** `invoices`, `payments`, `memberships`, `invoice_items`
- **Chi tiết trường dữ liệu:**
  | Tên bảng | Tên cột | Kiểu dữ liệu | Ràng buộc | Ý nghĩa / Ghi chú |
  | --- | --- | --- | --- | --- |
  | `payments` | `id` | `bigint` | PK, Generated Always | Khóa chính tự tăng |
  | `payments` | `invoice_id` | `bigint` | NOT NULL, FK → `invoices.id` | Hóa đơn được thanh toán |
  | `payments` | `method` | `varchar(20)` | NOT NULL, CHECK IN ('CASH','BANK_TRANSFER') | Hình thức thanh toán |
  | `payments` | `amount` | `int` | NOT NULL, CHECK amount >= 0 theo VD-10 | Số tiền thu bằng `invoices.total`, kể cả 0 đồng; ràng buộc được cập nhật bởi migration `V9_06__payments_amount_cho_phep_0.sql` |
  | `payments` | `status` | `varchar(20)` | NOT NULL, default 'CONFIRMED', CHECK IN ('CONFIRMED','CANCELLED') | Trạng thái phiếu thu (CONFIRMED khi thu tiền, CANCELLED khi hoàn tiền) |
  | `payments` | `transaction_ref` | `varchar(100)` | nullable | Mã giao dịch ngân hàng / tham chiếu VietQR |
  | `payments` | `received_by` | `bigint` | NOT NULL, FK → `users.id` | Nhân viên xác nhận thu tiền |
  | `payments` | `paid_at` | `timestamptz` | NOT NULL | Thời điểm xác nhận thu tiền (UTC) |
  | `invoices` | `status` | `varchar(20)` | NOT NULL | Chuyển `PENDING` → `PAID` |
  | `invoices` | `paid_at` | `timestamptz` | nullable | Cập nhật thời điểm thanh toán |
  | `invoices` | `version` | `int` | NOT NULL, default 0 | Khóa lạc quan chống ghi đè đồng thời |
  | `memberships` | `status` | `varchar(20)` | NOT NULL | Chuyển `PENDING` → `ACTIVE` hoặc `UPCOMING` |
  | `memberships` | `start_date` | `date` | NOT NULL | Tính lại ngày bắt đầu |
  | `memberships` | `end_date` | `date` | NOT NULL | Tính lại ngày kết thúc |

#### G. Thiết kế giao diện và API liên quan
- **API Endpoint:** `POST /api/v1/invoices/{id}/payments`
- **Header:** `Authorization: Bearer <access_token>`
- **Request Body (DTO):**
  ```json
  {
    "method": "BANK_TRANSFER",
    "transactionRef": "FT263078912345"
  }
  ```
- **Response Success (200 OK):**
  ```json
  {
    "paymentId": 105,
    "invoiceId": 88,
    "invoiceCode": "HD000088",
    "method": "BANK_TRANSFER",
    "amount": 3000000,
    "status": "PAID",
    "paidAt": "2026-11-03T09:15:00Z",
    "receivedBy": 2,
    "receivedByName": "Nguyễn Văn Lễ Tân",
    "activatedMemberships": [
      {
        "membershipId": 77,
        "packageType": "PT",
        "status": "ACTIVE",
        "startDate": "2026-11-03",
        "endDate": "2027-01-31",
        "remainingSessions": 10
      }
    ]
  }
  ```
- **Màn hình liên quan:** Màn hình "Xác nhận thanh toán tại quầy" – `docs/design/wireframe/f5-thanh-toan-vietqr.drawio.svg`.

#### H. User story và tiêu chí chấp nhận (Acceptance Criteria)

##### US-F5.2.1: Ghi nhận thanh toán, kích hoạt gói
- **User story:** Là **Lễ tân**, tôi muốn **xác nhận đã thu tiền để hóa đơn chuyển PAID và gói tự kích hoạt**, để **không phải kích hoạt tay**.
- **BR liên quan:** BR-F5-03, BR-F5-04, BR-F5-05, BR-F5-07; BR-F3-06, BR-F3-11, BR-F3-12; S2, S3, S5, S7, NF6
- **Version / Sprint:** v1 / Sprint 2
- **Issue:** #141
- **Tiêu chí chấp nhận:**
  - **AC-F5.2.1-01: Thu tiền mặt kích hoạt gói mới đúng ngày và giữ thời hạn đã chốt** (BR-F5-03, BR-F5-04, BR-F3-06, S7)
    - **Given** Hóa đơn PENDING có gói TIME đã chốt 30 ngày; hội viên chưa có gói cùng loại đang giữ; sau khi lập hóa đơn quản lý có thể đã sửa thông số danh mục
    - **When** Lễ tân xác nhận thu tiền ngày 01/11/2026 giờ Việt Nam bằng POST /api/v1/invoices/{id}/payments với method=CASH
    - **Then** 200 OK; hóa đơn PAID, ghi đúng một phiếu thu CONFIRMED có amount=invoices.total và người/thời điểm thu; gói ACTIVE từ 01/11 đến hết 30/11. Số ngày và số buổi giữ bản đã chốt lúc lập hóa đơn, không đọc lại cấu hình danh mục; trước PAID gói không dùng được. Nếu một bước lỗi thì rollback toàn bộ, không có phiếu thu rác
  - **AC-F5.2.1-02: Thu chuyển khoản cho gia hạn nối tiếp** (BR-F5-04, BR-F3-11)
    - **Given** Hội viên có gói TIME ACTIVE hoặc FROZEN tới hết 31/12/2026; hoặc gói SESSION/PT còn buổi; hoặc SESSION vừa hết buổi nhưng vẫn ACTIVE trong ngày; hóa đơn gia hạn đang PENDING
    - **When** Lễ tân/Quản lý xác nhận BANK_TRANSFER sau khi đối chiếu đã nhận đủ tiền, kèm transactionRef nếu có
    - **Then** 200 OK; phiếu thu lưu phương thức và mã tham chiếu đã nhập; hóa đơn PAID, gói cũ giữ nguyên. Gói mới UPCOMING: TIME hoặc SESSION/PT còn buổi bắt đầu sau ngày cuối hiện tại của gói cũ; SESSION 0 buổi bắt đầu ngày mai theo giờ Việt Nam. Với FROZEN dùng ngày cuối đã cộng thời gian bảo lưu. Giữ số ngày và số buổi đã chốt lúc lập hóa đơn; end_date = start_date + số ngày - 1. Ví dụ gia hạn TIME 30 ngày sau 31/12/2026 có hạn 01/01–30/01/2027
  - **AC-F5.2.1-03: Hóa đơn 0 đồng vẫn ghi phiếu thu và kích hoạt gói** (BR-F5-04; VD-10 (đã chốt 20/11))
    - **Given** Hóa đơn PENDING có total=0 và gói đủ điều kiện kích hoạt
    - **When** Lễ tân/Quản lý xác nhận thu tiền với phương thức hợp lệ
    - **Then** 200 OK; hóa đơn PAID; ghi đúng một phiếu thu CONFIRMED có amount=0, người thu, thời điểm và phương thức; gói ACTIVE hoặc UPCOMING theo cùng quy tắc như hóa đơn có tiền. Không bỏ phiếu thu, không để hóa đơn kẹt PENDING
  - **AC-F5.2.1-04: Chỉ Lễ tân và Quản lý chi nhánh được xác nhận thu** (BR-F5-03, S2, S3)
    - **Given** Hóa đơn PENDING đủ điều kiện; người gọi là Quản lý cùng chi nhánh, hoặc Chủ chuỗi/Huấn luyện viên/Hội viên, hoặc không có token hợp lệ
    - **When** Gọi API xác nhận thu tiền
    - **Then** Quản lý cùng chi nhánh được xử lý 200 như Lễ tân; ba vai trò còn lại trả 403 “Bạn không có quyền thực hiện thao tác này.”; chưa đăng nhập trả 401. Trường hợp từ chối không ghi phiếu thu, không đổi hóa đơn/gói
  - **AC-F5.2.1-05: Dữ liệu thu tiền sai không làm thay đổi hóa đơn** (S5)
    - **Given** Người gọi đúng quyền; ID không phải số nguyên dương; method thiếu hoặc không phải CASH/BANK_TRANSFER; hoặc transactionRef vượt 100 ký tự theo ERD
    - **When** Gửi yêu cầu xác nhận thu tiền
    - **Then** 400 Bad Request kèm errors theo trường id, method hoặc transactionRef; không ghi phiếu thu hoặc đổi hóa đơn/gói. transactionRef là tùy chọn với chuyển khoản
  - **AC-F5.2.1-06: Thu tiền hóa đơn không tồn tại hoặc ngoài chi nhánh** (S3)
    - **Given** Lễ tân/Quản lý CN01 gọi hóa đơn CN02 hoặc ID không tồn tại
    - **When** Gửi yêu cầu xác nhận thu tiền hợp lệ
    - **Then** 404 cùng câu “Hóa đơn không tồn tại trên hệ thống.”; không đổi hóa đơn/gói, không ghi phiếu thu
  - **AC-F5.2.1-07: Hai nhân viên cùng thu một hóa đơn** (BR-F5-05, NF6)
    - **Given** Hai Lễ tân cùng mở một hóa đơn PENDING và gửi xác nhận gần như đồng thời
    - **When** Hệ thống xử lý hai yêu cầu thu tiền
    - **Then** Đúng một bên 200; bên còn lại 409 “Dữ liệu hóa đơn vừa được cập nhật bởi thao tác khác. Vui lòng tải lại hóa đơn.”; chỉ có một phiếu thu, gói chỉ kích hoạt một lần; giao diện bên lỗi tải lại hóa đơn
  - **AC-F5.2.1-08: Không thu lại hóa đơn đã xử lý**
    - **Given** Hóa đơn cùng chi nhánh đã PAID, CANCELLED hoặc REFUNDED
    - **When** Gửi yêu cầu xác nhận thu tiền lần nữa
    - **Then** 422 “Hóa đơn đã được thanh toán hoặc đã bị hủy trước đó.”; không thêm phiếu thu, không đổi trạng thái; gói đã CANCELLED không được kích hoạt lại
  - **AC-F5.2.1-09: Kiểm tra lại gói UPCOMING ở thời điểm thu tiền** (BR-F5-04, BR-F3-11, NF6)
    - **Given** Một hóa đơn gia hạn khác đã tạo gói UPCOMING cùng hội viên, cùng loại và cùng phạm vi chi nhánh
    - **When** Thu tiền hóa đơn gia hạn thứ hai; hoặc hai nhân viên thu hai hóa đơn gia hạn cùng nhóm gần như đồng thời
    - **Then** Yêu cầu thứ hai trả 422 “Hội viên đã có gói cùng loại đang chờ kích hoạt (UPCOMING). Không thể kích hoạt thêm gói này. Vui lòng liên hệ quản lý để kiểm tra hoặc hoàn tiền hóa đơn.”; không ghi phiếu thu cho yêu cầu bị chặn. Khi đồng thời, đúng một bên 200. UPCOMING khác loại hoặc khác phạm vi không chặn
  - **AC-F5.2.1-10: Không sử dụng số tiền giả từ trình duyệt** (BR-F5-01, S7)
    - **Given** Hóa đơn PENDING có tổng tiền đã được server chốt; client gửi thêm amount hoặc total giả vào yêu cầu thu tiền
    - **When** Lễ tân/Quản lý xác nhận thu bằng CASH hoặc BANK_TRANSFER
    - **Then** Số tiền ghi nhận phải bằng invoices.total; giá và tổng tiền do client gửi không được dùng để thay đổi khoản thu hoặc hóa đơn. Không sửa đơn giá lịch sử trong invoice_items

  - **AC-F5.2.1-11: Gia hạn sau gói PT 0 buổi còn giữ trạng thái ACTIVE hoặc FROZEN** (BR-F3-11)
    - **Given** Dữ liệu gói PT cũ cùng phạm vi còn ACTIVE hoặc FROZEN nhưng remaining_sessions=0; hóa đơn mới PENDING và chưa có UPCOMING cùng nhóm
    - **When** Xác nhận thu tiền hóa đơn mới
    - **Then** Kế thừa plannedStartDate của S2-07: gói mới UPCOMING từ ngày sau end_date gói cũ, không sớm hơn hôm nay theo giờ Việt Nam; không áp dụng ngoại lệ SESSION 0 buổi bắt đầu ngày mai. Giữ số ngày và số buổi đã chốt; gói cũ giữ nguyên. Ví dụ gói PT cũ hết hạn 05/12/2026, thu tiền ngày 20/11/2026 cho gói mới 30 ngày thì gói mới có hạn 06/12/2026–04/01/2027. Không thay quy tắc F9 chuyển PT sang EXPIRED ngay khi dùng buổi cuối; nếu gói cũ đã EXPIRED và không còn gói đang giữ thì áp dụng quy tắc mua mới


  - **AC-F5.2.1-12: Không thu tiền hóa đơn cổng hội viên quá hạn** (BR-F5-07)
    - **Given** Hóa đơn MEMBER_PORTAL còn PENDING đúng phạm vi nhưng now > created_at + PENDING_INVOICE_TTL_DAYS ngày, tác vụ tự hủy F7 chưa chạy
    - **When** Lễ tân/Quản lý xác nhận thu tiền
    - **Then** 422 “Hóa đơn chờ đã quá hạn thanh toán, vui lòng lập hóa đơn mới tại quầy.”; hóa đơn/gói vẫn PENDING, không ghi phiếu thu, không kích hoạt gói. TTL đọc theo chi nhánh rồi toàn chuỗi; trước hoặc đúng mốc hạn vẫn được thu nếu đủ điều kiện khác. Hóa đơn COUNTER không áp dụng hạn này

  - **AC-F5.2.1-13: Không thu tiền cho hội viên đã ngừng hoạt động hoặc xóa mềm** (S7, NF6; chốt tại [review PR #297](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/297#pullrequestreview-6166037571))
    - **Given** Hóa đơn PENDING đúng chi nhánh, có hội viên; sau khi lập, hội viên chuyển INACTIVE hoặc có deleted_at (kể cả status vẫn ACTIVE). Hóa đơn là bán gói PACKAGE hoặc thu phí TRANSFER_FEE.
    - **When** Lễ tân/Quản lý chi nhánh xác nhận đã nhận tiền.
    - **Then** Trả 422 **"Hội viên đã ngừng hoạt động, không thể thu tiền."** sau khi khóa/kiểm lại hội viên; hóa đơn giữ PENDING, paid_at và version không đổi, không phát sinh payment. Với PACKAGE, membership giữ PENDING và không đổi ngày/số buổi; với TRANSFER_FEE, không chuyển PAID để hoàn tất chuyển nhượng. Hội viên ACTIVE chưa xóa và POS không có member_id tiếp tục được thu nếu đủ điều kiện khác.

---

### 3.3. UC-F5.3: Tra cứu và quản lý hóa đơn tại quầy (và toàn chuỗi)

- **Mã UC:** UC-F5.3
- **Tên Use Case:** Tra cứu và quản lý hóa đơn tại quầy (và toàn chuỗi)
- **Tác nhân chính:** Lễ tân (`RECEPTIONIST`), Quản lý chi nhánh (`BRANCH_MANAGER`), Chủ chuỗi (`SUPER_ADMIN`)
- **Tác nhân phụ:** Không có
- **Mô tả ngắn gọn:** Nhân viên xem danh sách hóa đơn theo chi nhánh (hoặc toàn hệ thống đối với Chủ chuỗi), tìm kiếm theo mã hóa đơn, hội viên, trạng thái hoặc khoảng thời gian. Cho phép hủy hóa đơn chờ `PENDING` khi khách đổi ý không mua.

#### A. Tiền điều kiện (Preconditions)
- Người dùng đã đăng nhập với vai trò Lễ tân, Quản lý chi nhánh hoặc Chủ chuỗi (JWT hợp lệ – S2).

#### B. Hậu điều kiện (Postconditions)
- **Thành công (Xem):** Danh sách hóa đơn phân trang được trả về kèm trạng thái và tổng tiền.
- **Thành công (Hủy hóa đơn chờ):** `invoices.status = CANCELLED`; các bản ghi `memberships` đang ở trạng thái `PENDING` đi kèm chuyển sang `CANCELLED`.

#### C. Luồng sự kiện chính (Basic Flow / Happy Path)
1. Nhân viên truy cập danh sách hóa đơn, chọn các tiêu chí lọc: `status` (`PENDING`, `PAID`, `CANCELLED`, `REFUNDED`), `source` (`COUNTER`, `MEMBER_PORTAL`), `fromDate`, `toDate`, hoặc từ khóa tìm kiếm (`keyword` = mã hóa đơn, tên hoặc số điện thoại hội viên).
2. Hệ thống kiểm tra JWT (S2) và vai trò người dùng (S3).
3. Hệ thống kiểm tra vai trò: nếu là Chủ chuỗi (`SUPER_ADMIN`), cho phép xem hóa đơn toàn chuỗi hoặc lọc theo bất kỳ chi nhánh nào; nếu là Lễ tân hoặc Quản lý chi nhánh, hệ thống tự động gắn điều kiện lọc theo `branch_id` của chi nhánh người dùng đang làm việc (không cho xem chéo chi nhánh – S3).
4. Hệ thống truy vấn CSDL và trả về `PageResponse<InvoiceSummaryDto>` sắp xếp giảm dần theo thời gian tạo (`created_at DESC`).

#### D. Các luồng thay thế và ngoại lệ (Alternative / Exception Flows)
- **A1 – Hủy hóa đơn chờ tại quầy (Cancel Pending Invoice):**
  - Tại danh sách, Lễ tân, Quản lý chi nhánh hoặc Chủ chuỗi chọn hóa đơn PENDING trong phạm vi được phép và bấm "Hủy hóa đơn".
  - Hệ thống kiểm tra hóa đơn đang ở trạng thái `PENDING`.
  - Trong giao dịch `@Transactional`, hệ thống cập nhật `invoices.status = CANCELLED`. Đồng thời tìm các gói `memberships` đang `PENDING` gắn với hóa đơn này và cập nhật sang `CANCELLED`.
  - Hệ thống trả `200 OK` xác nhận đã hủy hóa đơn.
- **E1 – Chưa đăng nhập hoặc token hết hạn (401 Unauthorized):**
  - Tại bước 2, JWT không có hoặc hết hạn.
  - Hệ thống trả `ProblemDetail` (401): *"Phiên đăng nhập hết hạn. Vui lòng đăng nhập lại."*
- **E2 – Không có quyền thao tác (403 Forbidden):**
  - Người dùng không thuộc các vai trò Lễ tân, Quản lý chi nhánh, Chủ chuỗi (ví dụ Hội viên, Huấn luyện viên cố truy cập API này) (S3). Lễ tân hoặc Quản lý chi nhánh truy cập hóa đơn của chi nhánh khác thuộc E3 (404).
  - Hệ thống trả `ProblemDetail` (403): *"Bạn không có quyền thực hiện thao tác này."*
- **E3 – Không tìm thấy hóa đơn (404 Not Found):**
  - Hóa đơn yêu cầu không tồn tại trên hệ thống, **hoặc thuộc chi nhánh khác** với chi nhánh của Lễ tân/Quản lý. Hai trường hợp trả cùng một câu để không lộ hóa đơn của chi nhánh khác có tồn tại hay không (chốt 22/11/2026).
  - Hệ thống trả `ProblemDetail` (404): *"Hóa đơn không tồn tại trên hệ thống."*
- **E4 – Hóa đơn không thể hủy (422 Unprocessable Content):**
  - Người có quyền cố hủy hóa đơn PAID, REFUNDED hoặc đã CANCELLED.
  - Hệ thống từ chối và trả `ProblemDetail` (422): *"Chỉ có thể hủy hóa đơn đang ở trạng thái chờ thanh toán."*
- **E5 – Tham số tra cứu không hợp lệ (400 Bad Request):**
  - page âm, size ngoài 1..100, fromDate > toDate, ngày/enum sai hoặc ID chi tiết không hợp lệ; trả `ProblemDetail` (400), có lỗi theo trường khi xác định được.
- **E6 – Nhân viên chưa có chi nhánh làm việc hoạt động (403 Forbidden):**
  - Kế thừa kiểm tra `StaffService.requireBranchId`; từ chối truy cập, không dùng chi nhánh mặc định.

#### E. Quy tắc nghiệp vụ liên quan (Business Rules)
- **BR-F5-06:** Lễ tân và Quản lý chi nhánh chỉ được xem và thao tác trên hóa đơn thuộc chi nhánh của mình; Chủ chuỗi xem được hóa đơn toàn hệ thống (S3).
- **BR-F5-07:** Hóa đơn lập tại quầy (`source = COUNTER`) **không tự động hủy**; chỉ hóa đơn do hội viên tự tạo từ cổng web (`source = MEMBER_PORTAL` – F7) mới tự hủy sau `PENDING_INVOICE_TTL_DAYS` (mặc định 3 ngày) ([ADR 0004](../../decisions/0004-thanh-toan-chi-tai-quay.md)). Khi now > created_at + TTL ngày, F5 chặn cả thu tiền và sinh VietQR bằng 422 “Hóa đơn chờ đã quá hạn thanh toán, vui lòng lập hóa đơn mới tại quầy.” dù tác vụ F7 chưa hủy. TTL đọc từ cấu hình chi nhánh, thiếu thì dùng toàn chuỗi; COUNTER không áp dụng hạn này (chốt tại nhận xét PR #257 ngày 25/11/2026).
- **BR-F5-08:** Hủy hóa đơn `PENDING` thì bắt buộc phải đồng thời hủy gói tập `memberships` ở trạng thái `PENDING` tương ứng để không để lại dữ liệu rác.
- **NF1:** Tải danh sách hóa đơn và tìm kiếm phản hồi dưới 2 giây.

#### F. Dữ liệu và bảng cơ sở dữ liệu liên quan
- **Bảng tác động:** `invoices`, `memberships`
- **Chi tiết trường dữ liệu:**
  | Tên bảng | Tên cột | Kiểu dữ liệu | Ràng buộc | Ý nghĩa / Ghi chú |
  | --- | --- | --- | --- | --- |
  | `invoices` | `id` | `bigint` | PK | Khóa chính hóa đơn |
  | `invoices` | `code` | `varchar(30)` | UNIQUE, NOT NULL | Mã hóa đơn |
  | `invoices` | `branch_id` | `bigint` | NOT NULL | Dùng để phân quyền chi nhánh (S3) |
  | `invoices` | `member_id` | `bigint` | nullable | Hội viên liên kết (nếu có) |
  | `invoices` | `source` | `varchar(20)` | NOT NULL | `COUNTER` hoặc `MEMBER_PORTAL` |
  | `invoices` | `total` | `int` | NOT NULL | Tổng tiền cần thu / đã thu |
  | `invoices` | `status` | `varchar(20)` | NOT NULL | Lọc trạng thái |
  | `invoices` | `created_at` | `timestamptz` | NOT NULL | Thời điểm tạo hóa đơn |
  | `memberships` | `status` | `varchar(20)` | NOT NULL | Chuyển `CANCELLED` khi hóa đơn PENDING bị hủy |

#### G. Thiết kế giao diện và API liên quan
- **API Tra cứu danh sách:** `GET /api/v1/invoices`
  - **Query Parameters:** `status`, `source`, `keyword`, `fromDate`, `toDate`, `branchId` (chỉ có tác dụng với Chủ chuỗi), `page=0&size=20`. Giới hạn: page >= 0, size từ 1 đến 100, fromDate <= toDate; sai định dạng ngày/enum trả 400 theo S5.
  - **Response Success (200 OK):**
    ```json
    {
      "content": [
        {
          "id": 88,
          "code": "HD000088",
          "memberId": 123,
          "memberCode": "HV000123",
          "memberName": "Nguyễn Văn A",
          "total": 3000000,
          "source": "COUNTER",
          "status": "PENDING",
          "createdAt": "2026-11-03T08:30:00Z"
        }
      ],
      "page": 0,
      "size": 20,
      "totalElements": 1,
      "totalPages": 1
    }
    ```
- **Danh mục chi nhánh cho bộ lọc (S2-10, AC-F5.3.1-04):** `GET /api/v1/invoices/branches`, chỉ Chủ chuỗi được gọi; trả mảng `{ id, code, name }` sắp theo mã, gồm cả chi nhánh ngừng hoạt động để tra cứu lịch sử. Chưa đăng nhập trả 401; vai trò khác trả 403. API chỉ đọc, không quản lý chi nhánh và không thay đổi quyền tra cứu hóa đơn.
- **API Chi tiết hóa đơn:** `GET /api/v1/invoices/{id}`; trả đủ thông tin hóa đơn, dòng hóa đơn và phiếu thu kèm tên người thu trong phạm vi được phép.
- **Đường dẫn giao diện S2-10:** `/hoa-don` và `/hoa-don/:id`; quyền trang khai báo trong `ROUTE_ACCESS`, quyền thao tác vẫn do backend kiểm tra.
- **API Hủy hóa đơn chờ:** `PUT /api/v1/invoices/{id}/cancel`
  - **Header:** `Authorization: Bearer <access_token>`
  - **Response Success (200 OK):**
    ```json
    {
      "id": 88,
      "code": "HD000088",
      "status": "CANCELLED",
      "updatedAt": "2026-11-03T10:00:00Z"
    }
    ```
- **Màn hình liên quan:** Màn hình "Quản lý hóa đơn tại quầy" – `docs/design/wireframe/f5-hoa-don.drawio.svg`.

#### H. User story và tiêu chí chấp nhận (Acceptance Criteria)

##### US-F5.3.1: Tra cứu và hủy hóa đơn chờ
- **User story:** Là **Lễ tân**, tôi muốn **tìm hóa đơn và hủy hóa đơn chờ khi khách đổi ý**, để **quản lý thu tiền tại quầy**.
- **BR liên quan:** BR-F5-06, BR-F5-07, BR-F5-08; S2, S3, S5, NF1
- **Version / Sprint:** v1 / Sprint 2
- **Issue:** #142
- **Tiêu chí chấp nhận:**
  - **AC-F5.3.1-01: Danh sách hóa đơn theo chi nhánh của nhân viên** (BR-F5-06, S3)
    - **Given** Lễ tân/Quản lý CN01 đã đăng nhập; có hóa đơn ở CN01 và CN02
    - **When** Gọi GET /api/v1/invoices, kể cả khi tự truyền branchId của CN02
    - **Then** 200 OK; chỉ có hóa đơn CN01, mới nhất trước, có phân trang và tổng số kết quả đúng; branchId client gửi không mở rộng phạm vi
  - **AC-F5.3.1-02: Lọc và tìm hóa đơn theo ngày Việt Nam** (BR-F5-06)
    - **Given** Có hóa đơn nhiều trạng thái, nguồn, mã, tên/số điện thoại hội viên và ngày tạo khác nhau
    - **When** Lọc status, source, fromDate/toDate hoặc keyword riêng lẻ hay kết hợp
    - **Then** Trả đúng hóa đơn khớp trong phạm vi được phép; khoảng ngày tính theo Asia/Ho_Chi_Minh. Khi lọc cùng ngày D, hóa đơn 23:30 ngày D được lấy, hóa đơn 00:00 ngày D+1 không lọt; không có kết quả thì danh sách rỗng
  - **AC-F5.3.1-03: Hóa đơn có member_id rỗng vẫn tra cứu được** (BR-F5-06)
    - **Given** Có sẵn hóa đơn khách lẻ với member_id rỗng
    - **When** Người có quyền xem danh sách hoặc chi tiết hóa đơn
    - **Then** Hóa đơn vẫn xuất hiện với các thông tin hội viên rỗng; dòng hóa đơn và số tiền hiển thị đầy đủ, tiền là số nguyên VND. AC này chỉ mô tả tra cứu dữ liệu có sẵn, không mở chức năng tạo hóa đơn POS v3
  - **AC-F5.3.1-04: Chủ chuỗi xem toàn chuỗi hoặc lọc chi nhánh** (BR-F5-06)
    - **Given** Chủ chuỗi đã đăng nhập; có hóa đơn tại nhiều chi nhánh
    - **When** Gọi danh sách có hoặc không có branchId
    - **Then** Không lọc thì thấy mọi chi nhánh; có branchId thì chỉ thấy chi nhánh đó; không áp đặt chi nhánh nhân viên cho Chủ chuỗi
  - **AC-F5.3.1-05: Chi tiết hóa đơn gồm dòng hóa đơn và lịch sử thu** (BR-F5-06)
    - **Given** Hóa đơn thuộc phạm vi người gọi; hóa đơn PAID đã có phiếu thu hoặc hóa đơn PENDING chưa thu tiền
    - **When** Gọi GET /api/v1/invoices/{id}
    - **Then** 200 OK; đủ thông tin hóa đơn, khách hàng nếu có, danh sách dòng và các phiếu thu kèm tên người thu; chưa thu thì danh sách phiếu thu rỗng
  - **AC-F5.3.1-06: Hủy hóa đơn chờ đồng thời hủy gói chờ** (BR-F5-06, BR-F5-08)
    - **Given** Hóa đơn PENDING kèm gói PENDING trong phạm vi người gọi
    - **When** Lễ tân, Quản lý chi nhánh hoặc Chủ chuỗi gọi PUT /api/v1/invoices/{id}/cancel
    - **Then** 200 OK; hóa đơn và mọi gói PENDING gắn với hóa đơn cùng chuyển CANCELLED trong một giao dịch, không ghi phiếu thu. Sau đó có thể bán lại cùng loại nếu không còn ràng buộc gói chờ khác; không xóa lịch sử
  - **AC-F5.3.1-07: Không hủy hóa đơn ngoài trạng thái PENDING**
    - **Given** Hóa đơn PAID, REFUNDED hoặc đã CANCELLED
    - **When** Người có quyền gửi yêu cầu hủy
    - **Then** 422 “Chỉ có thể hủy hóa đơn đang ở trạng thái chờ thanh toán.”; hóa đơn, gói và phiếu thu giữ nguyên
  - **AC-F5.3.1-08: Phân biệt sai vai trò với hóa đơn ngoài phạm vi** (BR-F5-06, S2, S3)
    - **Given** Người gọi không có token hợp lệ; hoặc là Huấn luyện viên/Hội viên; hoặc Lễ tân/Quản lý gọi hóa đơn ngoài chi nhánh hay ID không tồn tại
    - **When** Gọi danh sách, chi tiết hoặc hủy theo tình huống tương ứng
    - **Then** Chưa đăng nhập trả 401; sai vai trò trả 403 “Bạn không có quyền thực hiện thao tác này.”; chi tiết/hủy ngoài chi nhánh hoặc không tồn tại trả 404 cùng câu “Hóa đơn không tồn tại trên hệ thống.”. Không thay đổi dữ liệu khi bị từ chối

  - **AC-F5.3.1-09: Bộ lọc và phân trang không hợp lệ** (S5)
    - **Given** Người gọi đúng quyền; page<0, size ngoài 1..100, fromDate>toDate, `keyword` vượt quá 100 ký tự, ngày/enum sai hoặc ID chi tiết/hủy không phải số nguyên dương
    - **When** Gọi danh sách, chi tiết hoặc hủy hóa đơn
    - **Then** 400 ProblemDetail, kèm errors theo trường khi xác định được; không truy cập dữ liệu ngoài phạm vi. Mặc định page=0,size=20; branchId nếu truyền phải là số nguyên dương
  - **AC-F5.3.1-10: Nhân viên không có phân công chi nhánh hoạt động** (S3)
    - **Given** Lễ tân/Quản lý không có dòng staff hoạt động hoặc chi nhánh được phân công ngừng hoạt động
    - **When** Gọi danh sách hóa đơn
    - **Then** 403 theo StaffService.requireBranchId; không tự gán chi nhánh mặc định, không trả hóa đơn toàn chuỗi


---

### 3.4. UC-F5.4: In và xuất hóa đơn PDF

- **Mã UC:** UC-F5.4
- **Tên Use Case:** In và xuất hóa đơn PDF
- **Tác nhân chính:** Lễ tân (`RECEPTIONIST`), Quản lý chi nhánh (`BRANCH_MANAGER`), Hội viên (`MEMBER`)
- **Tác nhân phụ:** Không có
- **Mô tả ngắn gọn:** Xuất file hóa đơn thanh toán định dạng PDF chuẩn để in nhiệt hoặc tải về lưu trữ, hiển thị chi tiết dòng dịch vụ, đơn giá lúc bán và số tiền đã thanh toán.

#### A. Tiền điều kiện (Preconditions)
- Người dùng đã đăng nhập với JWT hợp lệ (S2).
- Hóa đơn ở trạng thái `PAID` hoặc `REFUNDED`.
- Nếu là Hội viên: Hóa đơn phải thuộc quyền sở hữu của chính hội viên đó (`invoices.member_id = current_member.id` – S3).

#### B. Hậu điều kiện (Postconditions)
- **Thành công:** Trả về luồng dữ liệu nhị phân file PDF (`application/pdf`) hiển thị hóa đơn thanh toán hoàn chỉnh.
- **Thất bại:** Không xuất file, trả về mã lỗi thích hợp.

#### C. Luồng sự kiện chính (Basic Flow / Happy Path)
1. Người dùng bấm "In hóa đơn" hoặc "Tải hóa đơn PDF" từ chi tiết hóa đơn.
2. Hệ thống kiểm tra JWT và xác thực phân quyền (S2, S3):
   - Nhân viên chi nhánh chỉ xem được hóa đơn thuộc chi nhánh mình.
   - Hội viên chỉ xem được hóa đơn mang `member_id` của chính mình.
3. Hệ thống kiểm tra hóa đơn tồn tại và đã ở trạng thái `PAID` hoặc `REFUNDED`.
4. Hệ thống nạp dữ liệu: Thông tin phòng tập & chi nhánh (tên, địa chỉ, hotline), mã hóa đơn, ngày thanh toán, thông tin hội viên (tên, SĐT, mã HV), danh sách `invoice_items` (mô tả, số lượng, đơn giá lúc bán, thành tiền), tổng tiền thanh toán, và thông tin giao dịch `payments` (phương thức thanh toán, mã giao dịch).
5. Hệ thống kết xuất file PDF bằng thư viện sinh tài liệu (OpenPDF).
6. Hệ thống trả về file PDF với `Content-Type: application/pdf` và header `Content-Disposition: inline; filename="hoa-don-{code}.pdf"`.

#### D. Các luồng thay thế và ngoại lệ (Alternative / Exception Flows)
- **E1 – Chưa đăng nhập (401 Unauthorized):**
  - JWT không hợp lệ hoặc hết hạn.
  - Hệ thống trả `ProblemDetail` (401).
- **E2 – Không có quyền truy cập (403 Forbidden):**
  - Người dùng không thuộc vai trò được tải PDF (Lễ tân, Quản lý chi nhánh, Hội viên).
  - Hệ thống trả `ProblemDetail` (403).
- **E3 – Hóa đơn không tồn tại (404 Not Found):**
  - Không tìm thấy hóa đơn theo `id`, **hoặc** Hội viên A tải hóa đơn của Hội viên B, **hoặc** nhân viên tải hóa đơn chi nhánh khác (S3). Các trường hợp trả cùng một câu, để không ai dò được hóa đơn nào đang tồn tại (chốt 22/11/2026).
  - Hệ thống trả `ProblemDetail` (404): *"Hóa đơn không tồn tại trên hệ thống."*
- **E4 – Hóa đơn chưa thanh toán (422 Unprocessable Content):**
  - Hóa đơn đang ở trạng thái `PENDING` hoặc `CANCELLED`.
  - Hệ thống từ chối xuất file và trả `ProblemDetail` (422): *"Chỉ có thể xuất hóa đơn cho các giao dịch đã thanh toán hoặc đã hoàn tiền."*
- **E5 – ID xuất PDF không hợp lệ (400 Bad Request):**
  - ID không phải số nguyên hợp lệ hoặc nhỏ hơn hay bằng 0; trả `ProblemDetail` (400) có `errors.id`, không trả file.

#### E. Quy tắc nghiệp vụ liên quan (Business Rules)
- **BR-F5-09:** Dữ liệu in trên hóa đơn PDF về tên sản phẩm/gói tập và đơn giá **bắt buộc lấy từ `invoice_items.description` và `invoice_items.unit_price`** (ảnh chụp tại thời điểm bán), không được truy vấn ngược lại `packages.price` hiện tại để đảm bảo tính toàn vẹn lịch sử hóa đơn.
- **BR-F5-10:** Không làm chức năng xuất hóa đơn điện tử có mã cơ quan thuế (thuộc danh mục ngoài phạm vi dự án – xem Bản chốt phạm vi).
- **NF1:** Thời gian sinh và trả về file PDF dưới 2 giây.

#### F. Dữ liệu và bảng cơ sở dữ liệu liên quan
- **Bảng tác động:** `invoices`, `invoice_items`, `payments`, `branches`, `members` (chỉ đọc)
- **Chi tiết trường dữ liệu xuất PDF:**
  | Tên bảng | Tên cột | Kiểu dữ liệu | Ý nghĩa khi in trên PDF |
  | --- | --- | --- | --- |
  | `branches` | `name`, `address`, `phone` | `varchar` | Thông tin cơ sở phòng tập trên tiêu đề hóa đơn |
  | `invoices` | `code` | `varchar(30)` | Số/mã hóa đơn hiển thị |
  | `invoices` | `paid_at` | `timestamptz` | Ngày giờ thanh toán hóa đơn |
  | `invoices` | `subtotal`, `discount`, `total` | `int` | Tiền hàng, giảm giá (0 ở v1), và tổng thanh toán |
  | `invoice_items` | `description` | `varchar(255)` | Tên gói/sản phẩm đã mua (chụp lúc bán) |
  | `invoice_items` | `quantity`, `unit_price`, `amount` | `int` | Số lượng, đơn giá lúc bán và thành tiền |
  | `payments` | `method`, `transaction_ref` | `varchar` | Hình thức thu tiền (Tiền mặt / Chuyển khoản) |
  | `members` | `member_code`, `full_name`, `phone` | `varchar` | Thông tin người mua hàng (nếu có) |

#### G. Thiết kế giao diện và API liên quan
- **API Endpoint:** `GET /api/v1/invoices/{id}/pdf`
- **Header:** `Authorization: Bearer <access_token>`
- **Response Success (200 OK):**
  - Header: `Content-Type: application/pdf`
  - Body: Binary stream dữ liệu PDF

- **Điểm vào giao diện hội viên (S2-10):** Trên tab **"Hóa đơn"** của cổng hội viên (F7), nút "Tải PDF" ở từng hóa đơn `PAID` / `REFUNDED` gọi thẳng `GET /api/v1/invoices/{id}/pdf` để tải hoặc mở tệp PDF. Trang `/member/invoices/:id/pdf` (chỉ dành cho `MEMBER`) chỉ là đường vào phụ khi mở trực tiếp liên kết theo ID hóa đơn; trang chỉ gọi API PDF, không gọi API danh sách/chi tiết dành cho nhân viên, và backend kiểm tra quyền sở hữu. Màn hình lịch sử giao dịch vẫn thuộc F7.

#### H. User story và tiêu chí chấp nhận (Acceptance Criteria)

##### US-F5.4.1: Hóa đơn PDF
- **User story:** Là **Lễ tân**, tôi muốn **in hoặc tải hóa đơn PDF**, để **đưa khách làm chứng từ**.
- **BR liên quan:** BR-F5-09, BR-F5-10; S2, S3, NF1
- **Version / Sprint:** v1 / Sprint 2
- **Issue:** #143
- **Tiêu chí chấp nhận:**
  - **AC-F5.4.1-01: Xuất PDF hóa đơn PAID hoặc REFUNDED**
    - **Given** Hóa đơn trong phạm vi nhân viên, ở trạng thái PAID hoặc REFUNDED
    - **When** Lễ tân/Quản lý gọi GET /api/v1/invoices/{id}/pdf
    - **Then** 200 OK, Content-Type application/pdf; tên file hoa-don-{code}.pdf; PDF có mã hóa đơn, chi nhánh, dòng hóa đơn và số tiền, tiếng Việt hiển thị đúng dấu. Giao diện mở PDF ở tab mới hoặc tải file nếu trình duyệt chặn cửa sổ
  - **AC-F5.4.1-02: PDF giữ tên và giá ở thời điểm bán** (BR-F5-09, S7)
    - **Given** Hóa đơn đã thu tiền; sau đó tên/giá danh mục gói bị sửa
    - **When** Xuất lại PDF
    - **Then** Tên và đơn giá lấy từ invoice_items.description, invoice_items.unit_price của hóa đơn; không thay theo danh mục hiện tại
  - **AC-F5.4.1-03: Không xuất PDF hóa đơn chưa thanh toán**
    - **Given** Hóa đơn cùng phạm vi đang PENDING hoặc CANCELLED
    - **When** Gọi xuất PDF
    - **Then** 422 “Chỉ có thể xuất hóa đơn cho các giao dịch đã thanh toán hoặc đã hoàn tiền.”; không trả file; giao diện không hiện nút in/tải cho hóa đơn PENDING
  - **AC-F5.4.1-04: Hội viên chỉ tải hóa đơn của mình; nhân viên đúng chi nhánh** (S3)
    - **Given** Hội viên A có hóa đơn đã thanh toán; hóa đơn khác thuộc B; tài khoản MEMBER chưa gắn hồ sơ hoặc hồ sơ đã xóa mềm; hoặc Lễ tân/Quản lý CN01 gọi hóa đơn CN02
    - **When** Gọi xuất PDF các hóa đơn tương ứng
    - **Then** A tải hóa đơn của A nhận 200; tải hóa đơn B, tài khoản MEMBER chưa gắn hồ sơ/đã xóa mềm, hoặc nhân viên tải ngoài chi nhánh trả 404 giống ID không tồn tại: “Hóa đơn không tồn tại trên hệ thống.”
  - **AC-F5.4.1-05: Vai trò không được tải PDF và chưa đăng nhập** (S2, S3)
    - **Given** Người gọi là Huấn luyện viên, Chủ chuỗi hoặc không có token hợp lệ
    - **When** Gọi xuất PDF
    - **Then** Huấn luyện viên và Chủ chuỗi nhận 403; chưa đăng nhập nhận 401; không trả file. Giữ đúng danh sách vai trò hiện có của UC-F5.4, không mở rộng quyền chỉ vì Chủ chuỗi xem được danh sách hóa đơn

  - **AC-F5.4.1-06: Xuất PDF hóa đơn khách lẻ đã có** (BR-F5-09, S3)
    - **Given** Hóa đơn PAID hoặc REFUNDED có sẵn với member_id rỗng, thuộc chi nhánh nhân viên
    - **When** Lễ tân/Quản lý tải PDF; hoặc Hội viên cố tải cùng hóa đơn
    - **Then** Nhân viên nhận 200 application/pdf có nhãn “Khách lẻ”, đủ dòng và số tiền; Hội viên nhận 404 cùng câu hóa đơn không tồn tại. Không bổ sung API tạo POS
  - **AC-F5.4.1-07: ID xuất PDF không hợp lệ** (S5)
    - **Given** Người gọi đúng quyền; ID không phải số nguyên hợp lệ hoặc nhỏ hơn hay bằng 0
    - **When** Gọi GET /api/v1/invoices/{id}/pdf
    - **Then** 400 có errors.id, không trả file


---

### 3.5. UC-F5.5: Hoàn tiền hóa đơn (Refund)

- **Mã UC:** UC-F5.5
- **Tên Use Case:** Hoàn tiền hóa đơn
- **Tác nhân chính:** Quản lý chi nhánh (`BRANCH_MANAGER`)
- **Tác nhân phụ:** Không có
- **Mô tả ngắn gọn:** Quản lý chi nhánh hoàn tiền một hóa đơn đã thanh toán để **sửa sai sót khi thu tiền** (bán nhầm gói, nhầm hội viên, xác nhận thu tiền hai lần). Chỉ hoàn được khi gói tập của hóa đơn chưa được dùng (BR-F5-14). Hệ thống cập nhật hóa đơn sang `REFUNDED`, hủy các gói tập liên đới và ghi vết kiểm toán vào `audit_logs`.
- **Ngoài phạm vi:** hoàn tiền vì hội viên đổi ý (hội viên dùng bảo lưu hoặc chuyển nhượng gói, F15); hoàn một phần tiền cho gói đã dùng dở, ví dụ khi chi nhánh đóng cửa (ERD không có cột số tiền hoàn, hệ thống chỉ hoàn toàn bộ hóa đơn). Các trường hợp này xử lý ngoài hệ thống và ghi vào hướng phát triển.

#### A. Tiền điều kiện (Preconditions)
- Người dùng đã đăng nhập với vai trò **Quản lý chi nhánh** (`BRANCH_MANAGER`) (S3).
- Hóa đơn cần hoàn tiền đang ở trạng thái `PAID` và thuộc chi nhánh do quản lý đó điều hành.
- Mọi gói tập sinh ra từ hóa đơn chưa được dùng (BR-F5-14).

#### B. Hậu điều kiện (Postconditions)
- **Thành công:**
  - `invoices.status = REFUNDED`, `refunded_by = user_id`, `refunded_at = now()`, `refund_reason` được cập nhật.
  - `payments.status`: Cập nhật bản ghi phiếu thu của hóa đơn này sang `status = CANCELLED` (ghi nhận hủy phiếu thu).
  - Các gói tập (`memberships`) liên kết với hóa đơn này chuyển trạng thái `status = CANCELLED`.
  - Một bản ghi vết kiểm toán được thêm mới vào bảng `audit_logs` (S9).
- **Thất bại:** Trạng thái hóa đơn và gói tập giữ nguyên vẹn; giao dịch rollback.

#### C. Luồng sự kiện chính (Basic Flow / Happy Path)
1. Quản lý chi nhánh xem chi tiết hóa đơn `PAID`, bấm nút "Hoàn tiền", nhập lý do hoàn tiền `refundReason` và xác nhận.
2. Hệ thống kiểm tra JWT và xác thực phân quyền: **Chỉ duy nhất Quản lý chi nhánh** có quyền thực hiện hoàn tiền (S3, [ADR 0004](../../decisions/0004-thanh-toan-chi-tai-quay.md)).
3. Hệ thống kiểm tra dữ liệu đầu vào: `refundReason` bắt buộc không được để trống (Bean Validation – S5).
4. Hệ thống kiểm tra trạng thái hóa đơn: Bắt buộc là `PAID` và thuộc chi nhánh quản lý.
4a. Hệ thống kiểm tra mọi gói tập sinh ra từ hóa đơn (qua `invoice_items` kiểu `PACKAGE` → `memberships.invoice_item_id`) đều chưa được dùng theo BR-F5-14.
5. Trong một giao dịch an toàn `@Transactional`:
   - a. Khóa lạc quan kiểm tra `invoices.version` để chống xung đột xử lý.
   - b. Cập nhật `invoices`: `status = REFUNDED`, `refunded_by = current_user.id`, `refunded_at = now()`, `refund_reason = refundReason`. Trong Service, gọi `invoiceRepository.saveAndFlush(invoice)` để kích hoạt kiểm tra khóa lạc quan ngay lập tức; nếu xung đột, bắt `OptimisticLockingFailureException` và ném `ConflictException` (409).
   - c. Cập nhật phiếu thu: Tra cứu bản ghi phiếu thu liên kết trong bảng `payments`, cập nhật `status = CANCELLED`.
   - d. Vô hiệu hóa gói tập: Tra cứu các dòng `invoice_items` kiểu `PACKAGE` của hóa đơn, cập nhật các bản ghi `memberships` liên kết sang `status = CANCELLED`.
   - e. Ghi nhật ký kiểm toán vào bảng `audit_logs`: `user_id`, `branch_id`, `action = 'REFUND'`, `entity = 'invoices'`, `entity_id = invoice.id`, `old_value`, `new_value`, địa chỉ IP (S9).
6. Hệ thống trả về `200 OK` thông báo hoàn tiền thành công.

#### D. Các luồng thay thế và ngoại lệ (Alternative / Exception Flows)
- **E1 – Thiếu lý do hoàn tiền (400 Bad Request):**
  - Tại bước 3, quản lý không gửi body, thiếu `refundReason`, hoặc lý do rỗng/chỉ có khoảng trắng. Lý do quá 500 ký tự sau khi cắt khoảng trắng hai đầu cũng trả 400.
  - Hệ thống trả `ProblemDetail` (400) thông báo lỗi trường `refundReason` là bắt buộc.
- **E2 – Chưa đăng nhập (401 Unauthorized):**
  - JWT không hợp lệ hoặc hết hạn.
  - Hệ thống trả `ProblemDetail` (401).
- **E3 – Không có quyền hoàn tiền (403 Forbidden):**
  - Tại bước 2, Lễ tân, Huấn luyện viên, Hội viên hoặc Chủ chuỗi gọi API này; kiểm tra quyền trước lỗi lý do đầu vào.
  - Hệ thống từ chối và trả `ProblemDetail` (403): *"Chỉ quản lý chi nhánh mới có quyền hoàn tiền hóa đơn."*
- **E4 – Hóa đơn không tồn tại (404 Not Found):**
  - Không tìm thấy hóa đơn theo `id` hoặc hóa đơn ngoài chi nhánh của quản lý; cả hai trả cùng thông báo (VD-16).
  - Hệ thống trả `ProblemDetail` (404): *"Hóa đơn không tồn tại trên hệ thống."*
- **E5 – Xung đột dữ liệu đồng thời (409 Conflict):**
  - Tại bước 5a/5b, hai thao tác cập nhật hóa đơn diễn ra đồng thời dẫn đến xung đột phiên bản `invoices.version` (`@Version`).
  - Trong Service, hệ thống gọi `invoiceRepository.saveAndFlush(invoice)`, bắt `OptimisticLockingFailureException` và ném `ConflictException` (409) trả về thông báo: *"Dữ liệu hóa đơn vừa được cập nhật bởi thao tác khác. Vui lòng thử lại."*
- **E6 – Hóa đơn không đủ điều kiện hoàn tiền (422 Unprocessable Content):**
  - Tại bước 4, hóa đơn không ở trạng thái `PAID` (ví dụ: đang `PENDING`, đã `CANCELLED`, hoặc đã được `REFUNDED` trước đó).
  - Hệ thống từ chối và trả `ProblemDetail` (422): *"Chỉ có thể hoàn tiền cho hóa đơn đã thanh toán thành công."*
- **E7 – Gói tập đã được dùng (422 Unprocessable Content):**
  - Tại bước 4a, có ít nhất một gói tập của hóa đơn vi phạm BR-F5-14 (đã check-in, đã có buổi PT, còn chỗ đặt lớp, hoặc gói không còn ở `ACTIVE`/`UPCOMING`).
  - Hệ thống từ chối và trả `ProblemDetail` (422): *"Gói tập của hóa đơn đã được sử dụng nên không thể hoàn tiền. Hội viên có thể bảo lưu hoặc chuyển nhượng gói."* Nếu lý do là chỗ đặt lớp còn hiệu lực: *"Hội viên còn chỗ đặt lớp nhóm chưa hủy. Hủy chỗ đặt trước khi hoàn tiền."*

#### E. Quy tắc nghiệp vụ liên quan (Business Rules)
- **BR-F5-11:** Phân quyền hoàn tiền: Chỉ có vai trò Quản lý chi nhánh (`BRANCH_MANAGER`) mới được quyền hoàn tiền. Lễ tân không có quyền này ([Bản chốt phạm vi](../ban-chot-pham-vi.md)).
- **BR-F5-12:** Truy vết kiểm toán bắt buộc (S9): Mọi hành động hoàn tiền bắt buộc phải lưu vết vào bảng `audit_logs` gồm người duyệt, thời gian, số tiền và lý do hoàn tiền.
- **BR-F5-13:** Tính nhất quán dữ liệu: Khi hóa đơn bị hoàn tiền, tất cả các gói tập `memberships` sinh ra từ hóa đơn đó lập tức chuyển sang `CANCELLED` để hội viên không thể tiếp tục check-in (F4) hay đặt lịch (F8, F9); bản ghi phiếu thu `payments` tương ứng chuyển `CANCELLED`. Hoàn tiền không đụng tới gói khác của hội viên: gói gia hạn nối tiếp (`UPCOMING`) mua bằng hóa đơn khác giữ nguyên ngày bắt đầu.
- **BR-F5-14:** Chỉ hoàn tiền gói chưa dùng: hoàn tiền dùng để sửa sai sót khi thu tiền, không hoàn vì hội viên đổi ý (chốt 19/11/2026). Một gói tập được coi là **chưa dùng** khi đủ cả bốn điều kiện:
  1. Gói đang ở `ACTIVE` hoặc `UPCOMING` (không `FROZEN`, `TRANSFERRED`, `EXPIRED`, `CANCELLED`).
  2. Không có lượt check-in nào gắn với gói (`checkins.membership_id`).
  3. Không có buổi PT nào gắn với gói (`pt_sessions.membership_id`), kể cả buổi `BOOKED` hay `CANCELLED`. Ghi chú: buổi đã hủy cũng tính, để quy tắc đơn giản và dễ kiểm thử.
  4. Với gói TIME: hội viên không còn chỗ đặt lớp nhóm BOOKED của buổi **chưa kết thúc** (`class_sessions.end_at > thời điểm hiện tại`). Xét mọi chỗ BOOKED của hội viên, kể cả khi gói bị hoàn là UPCOMING hoặc chỗ đặt dựa trên gói TIME khác. Buổi đang diễn ra vẫn chặn; chỗ CANCELLED hoặc buổi đã kết thúc không chặn. Quản lý hủy chỗ bằng thao tác có sẵn của F8 trước khi hoàn tiền (VD-22, chốt 21/11/2026).

  Giữ đúng bốn điều kiện: chỉ có chỗ ATTENDED mà không có check-in không được tự bổ sung thành điều kiện đã dùng thứ năm (VD-22).

  **Hóa đơn phí chuyển nhượng (`TRANSFER_FEE`):** không được hoàn tiền (trả `422` *"Không thể hoàn tiền hóa đơn phí chuyển nhượng gói tập."*), xem quy tắc `BR-F15-09` và `AC-F15.5.1-08` tại [SRS F15](dac-ta-use-case-f15-bao-luu-va-chuyen-nhuong.md).

  Ví dụ: lễ tân bán nhầm gói TIME 3 tháng thay vì 1 tháng, phát hiện trước khi hội viên check-in lần đầu: hoàn được. Hội viên đã tập 2 tuần rồi xin hoàn: bị từ chối (E7).

#### F. Dữ liệu và bảng cơ sở dữ liệu liên quan
- **Bảng tác động:** `invoices`, `payments`, `memberships`, `audit_logs`. **Bảng chỉ đọc để kiểm tra BR-F5-14:** `invoice_items`, `checkins`, `pt_sessions`, `class_bookings`, `class_sessions`
- **Chi tiết trường dữ liệu:**
  | Tên bảng | Tên cột | Kiểu dữ liệu | Ràng buộc | Ý nghĩa / Ghi chú |
  | --- | --- | --- | --- | --- |
  | `invoices` | `status` | `varchar(20)` | NOT NULL | Chuyển `PAID` → `REFUNDED` |
  | `invoices` | `refunded_by` | `bigint` | nullable, FK → `users.id` | Quản lý duyệt hoàn tiền |
  | `invoices` | `refunded_at` | `timestamptz` | nullable | Thời điểm hoàn tiền |
  | `invoices` | `refund_reason` | `text` | nullable | Lý do hoàn tiền bắt buộc |
  | `payments` | `status` | `varchar(20)` | NOT NULL, CHECK IN ('CONFIRMED','CANCELLED') | Chuyển sang `CANCELLED` khi hoàn tiền |
  | `memberships` | `status` | `varchar(20)` | NOT NULL | Chuyển sang `CANCELLED` |
  | `audit_logs` | `user_id` | `bigint` | nullable, FK → `users.id` | Quản lý thực hiện hoàn tiền |
  | `audit_logs` | `branch_id` | `bigint` | nullable, FK → `branches.id` | Chi nhánh phát sinh hoàn tiền |
  | `audit_logs` | `action` | `varchar(50)` | NOT NULL | Ghi nhận giá trị 'REFUND' |
  | `audit_logs` | `entity` | `varchar(50)` | NOT NULL | Ghi nhận giá trị 'invoices' |
  | `audit_logs` | `entity_id` | `bigint` | nullable | ID của hóa đơn được hoàn |
  | `audit_logs` | `old_value` | `jsonb` | nullable | Trạng thái hóa đơn trước khi hoàn tiền |
  | `audit_logs` | `new_value` | `jsonb` | nullable | Trạng thái hóa đơn sau khi hoàn tiền |

#### G. Thiết kế giao diện và API liên quan
- **API Endpoint:** `POST /api/v1/invoices/{id}/refund`
- **Header:** `Authorization: Bearer <access_token>`
- **Request Body (DTO):**
  ```json
  {
    "refundReason": "Lễ tân bán nhầm gói TIME 3 tháng, hội viên mua gói 1 tháng"
  }
  ```
- **Response Success (200 OK):**
  ```json
  {
    "invoiceId": 88,
    "invoiceCode": "HD000088",
    "status": "REFUNDED",
    "refundedAt": "2026-11-03T11:00:00Z",
    "refundedBy": 3,
    "refundedByName": "Trần Quản Lý",
    "refundReason": "Lễ tân bán nhầm gói TIME 3 tháng, hội viên mua gói 1 tháng"
  }
  ```
- **Màn hình liên quan:** Màn hình "Chi tiết hóa đơn và hoàn tiền" – `docs/design/wireframe/f5-hoa-don.drawio.svg`.

#### H. User story và tiêu chí chấp nhận (Acceptance Criteria)

##### US-F5.5.1: Hoàn tiền có kiểm soát
- **User story:** Là **Quản lý chi nhánh**, tôi muốn **hoàn toàn bộ hóa đơn thu sai khi gói chưa được dùng, có ghi nhật ký**, để **sửa sai sót và kiểm tra lại được**.
- **BR liên quan:** BR-F5-11, BR-F5-12, BR-F5-13, BR-F5-14; S2, S3, S5, S7, S9, NF6
- **Version / Sprint:** v1 / Sprint 2
- **Issue:** #144
- **Tiêu chí chấp nhận:**
  - **AC-F5.5.1-01: Hoàn toàn bộ hóa đơn có gói chưa dùng** (BR-F5-11, BR-F5-12, BR-F5-13, BR-F5-14, S7, S9)
    - **Given** Quản lý CN01 đã đăng nhập; hóa đơn PAID thuộc CN01, các gói ACTIVE/UPCOMING đều chưa dùng theo BR-F5-14
    - **When** Nhập lý do hợp lệ và xác nhận hoàn hai bước qua POST /api/v1/invoices/{id}/refund, không gửi số tiền hoàn từ trình duyệt
    - **Then** 200 OK; hóa đơn REFUNDED, mọi gói sinh từ hóa đơn CANCELLED, phiếu thu CANCELLED; ghi một nhật ký REFUND có người duyệt, thời gian, số tiền và lý do. Giao diện hiện người hoàn, thời gian giờ Việt Nam, lý do. Hoàn toàn bộ số tiền của hóa đơn để sửa sai sót thu tiền; không hoàn một phần hoặc vì hội viên đổi ý; lỗi giữa chừng rollback toàn bộ
  - **AC-F5.5.1-02: Không làm thay đổi gói nối tiếp mua bằng hóa đơn khác** (BR-F5-13)
    - **Given** Hội viên có gói TIME A ACTIVE chưa dùng thuộc hóa đơn 1 và gói B UPCOMING thuộc hóa đơn 2; các điều kiện hoàn khác đều hợp lệ
    - **When** Quản lý hoàn hóa đơn 1
    - **Then** Gói A CANCELLED; gói B giữ nguyên trạng thái, ngày bắt đầu/kết thúc và số buổi; không tự kéo lịch gói B
  - **AC-F5.5.1-03: Chỉ Quản lý chi nhánh được hoàn tiền** (BR-F5-11, S3)
    - **Given** Người gọi đã đăng nhập là Lễ tân, Huấn luyện viên, Hội viên hoặc Chủ chuỗi
    - **When** Gọi hoàn tiền, kể cả khi thiếu lý do
    - **Then** 403 “Chỉ quản lý chi nhánh mới có quyền hoàn tiền hóa đơn.”; kiểm tra quyền trước lỗi dữ liệu; không đổi hóa đơn, gói, phiếu thu và không ghi nhật ký hoàn. Giao diện chỉ hiện nút Hoàn tiền cho Quản lý khi hóa đơn PAID
  - **AC-F5.5.1-04: Bắt buộc lý do hoàn tiền có nội dung** (S5)
    - **Given** Người gọi đúng quyền, hóa đơn PAID; body không có hoặc refundReason thiếu, rỗng hoặc dài quá 500 ký tự sau khi cắt khoảng trắng hai đầu
    - **When** Gọi hoàn tiền
    - **Then** 400 Bad Request kèm errors.refundReason; hóa đơn vẫn PAID, không hủy gói/phiếu thu và không ghi nhật ký hoàn
  - **AC-F5.5.1-05: Hóa đơn không tồn tại, ngoài chi nhánh và chưa đăng nhập** (BR-F5-11, S2, S3)
    - **Given** Quản lý CN01 gọi hóa đơn CN02 hoặc ID không tồn tại; hoặc người gọi không có token hợp lệ
    - **When** Gọi hoàn tiền
    - **Then** Đúng vai trò nhưng ngoài chi nhánh/không tồn tại đều trả 404 “Hóa đơn không tồn tại trên hệ thống.”; thiếu token trả 401; không thay đổi dữ liệu
  - **AC-F5.5.1-06: Hai quản lý cùng hoàn một hóa đơn** (BR-F5-12, NF6)
    - **Given** Hai Quản lý cùng chi nhánh mở một hóa đơn PAID đủ điều kiện
    - **When** Cùng xác nhận hoàn gần như đồng thời
    - **Then** Một yêu cầu 200, yêu cầu còn lại 409 “Dữ liệu hóa đơn vừa được cập nhật bởi thao tác khác. Vui lòng thử lại.”; chỉ một nhật ký REFUND và một lần chuyển trạng thái. Giao diện nhận 409 tải lại chi tiết
  - **AC-F5.5.1-07: Chỉ hoàn hóa đơn đang PAID**
    - **Given** Hóa đơn PENDING, CANCELLED hoặc REFUNDED
    - **When** Quản lý gọi hoàn tiền với lý do hợp lệ
    - **Then** 422 “Chỉ có thể hoàn tiền cho hóa đơn đã thanh toán thành công.”; không đổi gói/phiếu thu; hoàn lại hóa đơn REFUNDED không sinh thêm nhật ký REFUND
  - **AC-F5.5.1-08: Gói ngoài ACTIVE hoặc UPCOMING không đủ điều kiện** (BR-F5-14)
    - **Given** Hóa đơn PAID có ít nhất một gói FROZEN, EXPIRED, TRANSFERRED hoặc CANCELLED
    - **When** Quản lý gọi hoàn tiền
    - **Then** 422 “Gói tập của hóa đơn đã được sử dụng nên không thể hoàn tiền. Hội viên có thể bảo lưu hoặc chuyển nhượng gói.”; hóa đơn vẫn PAID, không đổi gói/phiếu thu và không ghi nhật ký hoàn
  - **AC-F5.5.1-09: Gói đã có check-in không được hoàn** (BR-F5-14)
    - **Given** Hóa đơn PAID có gói TIME/SESSION hoặc PT đã có ít nhất một check-in gắn với chính gói đó
    - **When** Quản lý gọi hoàn tiền
    - **Then** 422 “Gói tập của hóa đơn đã được sử dụng nên không thể hoàn tiền. Hội viên có thể bảo lưu hoặc chuyển nhượng gói.”; hóa đơn vẫn PAID, gói và phiếu thu giữ nguyên, không ghi nhật ký hoàn
  - **AC-F5.5.1-10: Gói PT có buổi đặt kể cả đã hủy không được hoàn** (BR-F5-14)
    - **Given** Hóa đơn PAID có gói PT đã có buổi BOOKED hoặc buổi CANCELLED gắn với chính gói đó
    - **When** Quản lý gọi hoàn tiền
    - **Then** 422 “Gói tập của hóa đơn đã được sử dụng nên không thể hoàn tiền. Hội viên có thể bảo lưu hoặc chuyển nhượng gói.”; không hủy hoặc sửa buổi PT, không đổi hóa đơn/gói/phiếu thu và không ghi nhật ký hoàn
  - **AC-F5.5.1-11: Chỗ lớp BOOKED chưa kết thúc chặn hoàn gói TIME** (BR-F5-14; VD-22 (đã chốt 21/11))
    - **Given** Hóa đơn PAID có gói TIME ACTIVE hoặc UPCOMING; hội viên còn chỗ BOOKED của buổi chưa kết thúc, gồm buổi tương lai hoặc đang diễn ra
    - **When** Quản lý gọi hoàn tiền
    - **Then** 422 “Hội viên còn chỗ đặt lớp nhóm chưa hủy. Hủy chỗ đặt trước khi hoàn tiền.”; xét mọi chỗ BOOKED của hội viên, không chỉ chỗ dựa trên gói bị hoàn, kể cả gói đó UPCOMING. Chỗ CANCELLED hoặc buổi đã kết thúc không chặn; điều kiện lớp không áp cho gói PT. Chỉ có ATTENDED mà không có check-in không tự thêm điều kiện đã dùng thứ năm
  - **AC-F5.5.1-12: Lượt dùng gắn với gói khác không chặn hoàn gói chưa dùng** (BR-F5-14)
    - **Given** Hội viên có check-in/buổi PT gắn với gói thuộc hóa đơn khác; gói cần hoàn chưa dùng và mọi điều kiện khác đều hợp lệ
    - **When** Quản lý hoàn hóa đơn của gói chưa dùng
    - **Then** 200 OK; không lấy check-in/buổi PT của gói khác để chặn hoàn. Riêng điều kiện chỗ lớp BOOKED của gói TIME vẫn xét toàn hội viên như AC-F5.5.1-11


---

## 4. Nguồn, điểm lệch và nội dung chờ duyệt của S2-50

**Bản chuẩn:** US và AC ở mục H của từng UC. Bộ gợi ý S2-50 đóng gói 23/11/2026, đối chiếu main 7c1ebae và prototype 62f1802, chỉ dùng hỗ trợ tìm kịch bản. Không coi danh sách 95 tên test là kết quả chạy test hoặc bằng chứng AC đã nghiệm thu. Không thay danh sách 5 US và không đổi mã BR-F5-01…14.

### 4.1. Chuyển kịch bản từ issue cũ

| Nguồn | Kịch bản | Nơi tiếp nhận |
| --- | --- | --- |
| #59, kịch bản 1 | Thu tiền mặt/chuyển khoản, kích hoạt và PDF | AC-F5.1.1-01; AC-F5.2.1-01, -02; AC-F5.4.1-01 |
| #59, kịch bản 2 | Client sửa giá/tổng tiền | AC-F5.2.1-10, AC-F5.1.1-01, AC-F5.4.1-02; khâu tạo hóa đơn thuộc SRS F3 (US-F3.5.1) |
| #59, kịch bản 3 | Hội viên tự xác nhận thu hoặc hóa đơn gói thiếu hội viên | AC-F5.2.1-04 chặn sai vai trò; tiền điều kiện hóa đơn PACKAGE phải có hội viên giữ theo bản chốt và SRS F3. Không mở POS v3 |
| #60, kịch bản 1 | Quản lý sửa khoản thu sai, lưu người và thời điểm | AC-F5.5.1-01, -05; giữ BR-F5-11…14 đã chốt |
| #60, kịch bản 2 | Lễ tân/hội viên không được hoàn | AC-F5.5.1-03 |

### 4.2. Điểm lệch đã có quyết định

| Nội dung | Căn cứ | Xử lý trong SRS này |
| --- | --- | --- |
| Phạm vi tác vụ tự hủy hóa đơn chờ | VD-04; bình luận trưởng nhóm ở #186 | Giao F7 #194; F5 giữ hàm hủy tại UC-F5.3 A1 và BR-F5-07/08, không có AC tác vụ nền F5 |
| Ngoài phạm vi hóa đơn 403 hay 404 | VD-16; bình luận trưởng nhóm ở #186 | Đồng bộ UC-F5.1/2/3/4/5: ngoài phạm vi 404 cùng câu như không tồn tại; sai vai trò 403 |
| Hóa đơn 0 đồng nhưng schema CHECK > 0 | VD-10, trưởng nhóm chốt 20/11 | AC-F5.2.1-03 yêu cầu phiếu thu 0 đồng; ghi rõ phụ thuộc điều chỉnh ERD/schema ở nhiệm vụ API, không sửa migration cũ |
| Chỗ lớp chưa diễn ra và gói UPCOMING khi hoàn | VD-22, trưởng nhóm chốt 21/11 | BR-F5-14 và AC-F5.5.1-11 xét mọi chỗ BOOKED của buổi chưa kết thúc, không thêm điều kiện thứ năm |
| Issue #144 dùng cụm khiếu nại hợp lệ quá rộng | Bản chốt phạm vi; UC-F5.5/BR-F5-14 đã chốt 19/11 | US-F5.5.1 chỉ hoàn toàn bộ để sửa sai sót thu tiền khi gói chưa dùng; không hoàn do đổi ý hoặc một phần |

### 4.3. Các lựa chọn triển khai S2-09

Ngày 25/11/2026, thống nhất với người phụ trách áp dụng các hành vi đã có trong diff prototype khi triển khai S2-09. Giữ nguyên mọi mã AC của PR #256; chỉ cấp số tiếp theo cho hành vi bổ sung.

| Lựa chọn | AC / cách áp dụng |
| --- | --- |
| Thiếu BANK_* trả 422 với thông báo riêng tại VietQR | AC-F5.1.1-06 |
| ID VietQR/PDF sai trả 400 | AC-F5.1.1-07, AC-F5.4.1-07 |
| page >= 0, size 1..100, khoảng ngày đúng thứ tự, enum/ngày sai trả 400 | AC-F5.3.1-09 |
| Nhân viên không có phân công hoạt động trả 403 theo nền chung | AC-F5.3.1-10 |
| PDF khách lẻ có sẵn, đúng chi nhánh được xuất | AC-F5.4.1-06 |
| PT 0 buổi còn ACTIVE/FROZEN bắt đầu sau end_date gói cũ theo S2-07 | AC-F5.2.1-11; không áp dụng ngoại lệ SESSION, không thay quy tắc trừ buổi của F9 |
| Quyền Chủ chuỗi tải PDF | Giữ 403 theo AC-F5.4.1-05 |

S2-38: cắt khoảng trắng hai đầu trước khi kiểm tra và lưu lý do. Nội dung sau chuẩn hóa phải dài từ 1 đến 500 ký tự, giữ nguyên khoảng trắng và xuống dòng bên trong.

### 4.4. Bàn giao kiểm thử và truy vết

- Các API/luồng giao diện thuộc S2-09 #184, S2-10 #185 và S2-38 #213. PR S2-50 chỉ chuẩn hóa tài liệu; S2-09 triển khai API và migration theo các AC của UC-F5.1–F5.4. Các yêu cầu giao diện và hoàn tiền tiếp tục thuộc task tương ứng.
- Khi gắn TC cho test đã có, chỉ đổi tên hiển thị trong commit riêng theo ADR 0012 mục 8, không đổi logic; một AC có thể có nhiều TC.
- Ma trận docs/testing/ma-tran-truy-vet.md được sinh từ SRS và mã test đang có. AC F5 chưa có TC trên main phải giữ trạng thái chưa có TC; danh sách test prototype không được dùng để đánh dấu đã chạy thành công.
- Các lựa chọn S2-09 tại mục 4.3 được bổ sung AC với số tiếp theo.
