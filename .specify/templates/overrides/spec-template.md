<!--
  MẪU ĐẶC TẢ CỦA NHÓM 6 (thay cho spec-template mặc định của Spec Kit).
  - Viết tiếng Việt có dấu. Giữ đúng cấu trúc mục 1–3 và mục A–H dưới đây; KHÔNG dùng các mục mặc định
    của Spec Kit (User Scenarios, FR-xxx, SC-xxx).
  - Mã: UC-F<x>.<y>, US-F<x>.<y>.<z>, AC-F<x>.<y>.<z>-<nn>, BR-F<x>-<nn> (ADR 0012). Luồng thay thế A1.., ngoại lệ E1.. kèm mã HTTP.
  - KHÔNG viết mục F (dữ liệu) và G (API) ở bước specify: bước plan sinh data-model.md và contracts/, ghép vào khi xuất SRS.
  - Mọi quy tắc trỏ về docs/requirements/ban-chot-pham-vi.md; tham số có dấu * đọc từ system_configs.
  - Điểm chưa rõ đánh dấu [NEEDS CLARIFICATION: ...] (tối đa 3).
  - Khi xong, xóa khối chú thích này và các đoạn gợi ý trong ngoặc vuông.
-->
# Đặc tả Use Case – F[Số]: [Tên chức năng]

- **Mã chức năng:** F[Số]
- **Version:** [v1 / v2 / v3 / v4 / v5] ([Bắt buộc / Mục tiêu])
- **Người biên soạn:** [Họ và tên thành viên]
- **Người duyệt chéo:** [Họ và tên thành viên duyệt theo phân công mục 2.4 Sprint 1]
- **Tài liệu chuẩn tham chiếu:** 
  - [Bản chốt phạm vi](../ban-chot-pham-vi.md)
  - [ERD v2 (`erd-v2.dbml`)](../../design/erd/erd-v2.dbml)
  - [Thiết kế dữ liệu](../../design/erd/thiet-ke-du-lieu.md)
  - [Quy tắc mã nguồn](../../guides/quy-tac-ma-nguon.md)
  - [ADR liên quan](../../decisions/)

---

## 1. Tổng quan chức năng

[Mô tả tổng quát mục đích, phạm vi của chức năng trong hệ thống quản lý chuỗi phòng tập gym. Liệt kê các năng lực chính của chức năng, các vai trò được phép tiếp cận, và lưu ý về phạm vi của chức năng ở sprint hiện tại.]

---

## 2. Danh sách Use Case

| Mã UC | Tên Use Case | Tác nhân chính | Mức ưu tiên | Sprint thực hiện |
| --- | --- | --- | --- | --- |
| **UC-F[X].1** | [Tên use case 1] | [Khách / Hội viên / Lễ tân / PT / Quản lý / Chủ chuỗi] | Cao / Trung bình / Thấp | Sprint 1 / Sprint 2 |
| **UC-F[X].2** | [Tên use case 2] | [...] | [...] | [...] |

---

## 3. Đặc tả chi tiết từng Use Case

### 3.1. UC-F[X].1: [Tên Use Case 1]

- **Mã UC:** UC-F[X].1
- **Tên Use Case:** [Tên đầy đủ của use case]
- **Tác nhân chính:** [Vai trò kích hoạt và tương tác trực tiếp với hệ thống]
- **Tác nhân phụ (nếu có):** [Hệ thống nền, dịch vụ thông báo, vai trò liên đới]
- **Mô tả ngắn gọn:** [Tóm tắt 1-2 câu về mục tiêu của use case]

#### A. Tiền điều kiện (Preconditions)
- [Điều kiện hệ thống, dữ liệu hoặc quyền hạn cần thỏa mãn trước khi use case bắt đầu, ví dụ: Người dùng đã đăng nhập với vai trò X, gói tập đang ở trạng thái ACTIVE...]

#### B. Hậu điều kiện (Postconditions)
- **Thành công:** [Dữ liệu nào được tạo mới, cập nhật, xóa mềm trong CSDL; trạng thái thay đổi ra sao; email/thông báo nào được phát ra...]
- **Thất bại:** [Trạng thái hệ thống được giữ nguyên vẹn (rollback giao dịch), không có dữ liệu rác...]

#### C. Luồng sự kiện chính (Basic Flow / Happy Path)
1. Tác nhân thực hiện thao tác [hành động cụ thể trên giao diện hoặc gửi request API].
2. Hệ thống kiểm tra tính hợp lệ của dữ liệu đầu vào [Bean Validation: định dạng, bắt buộc...].
3. Hệ thống kiểm tra quyền hạn và vai trò của người thao tác (S3).
4. Hệ thống thực hiện kiểm tra quy tắc nghiệp vụ [ví dụ: tra cứu CSDL, kiểm tra trạng thái gói, kiểm tra trùng lịch...].
5. Hệ thống thực hiện thay đổi dữ liệu trong CSDL trong một giao dịch an toàn (`@Transactional`).
6. Hệ thống trả về kết quả thành công [mã HTTP 200 OK / 201 Created] kèm dữ liệu phản hồi tương ứng.
7. [Tùy chọn] Hệ thống kích hoạt các tác vụ nền liên quan (gửi email, thông báo real-time, ghi audit log...).

#### D. Các luồng thay thế và ngoại lệ (Alternative / Exception Flows)
- **A1 – [Tên luồng thay thế]:**
  - Tại bước [X] của luồng chính, nếu [điều kiện thay thế xảy ra]...
  - Hệ thống thực hiện [xử lý tương ứng] và tiếp tục bước [Y] của luồng chính.
- **E1 – Dữ liệu đầu vào không hợp lệ (400 Bad Request):**
  - Tại bước 2, nếu một hoặc nhiều trường vi phạm Bean Validation (thiếu trường bắt buộc, sai định dạng số/ngày, chuỗi quá dài...).
  - Hệ thống từ chối xử lý và trả về `ProblemDetail` (400) chứa danh sách lỗi chi tiết theo từng trường (`errors`).
- **E2 – Không có quyền truy cập tài nguyên (403 Forbidden):**
  - Tại bước 3, người thao tác không đúng vai trò hoặc thao tác trên dữ liệu chi nhánh/hội viên khác (S3).
  - Hệ thống trả `ProblemDetail` (403): *"Bạn không có quyền thực hiện thao tác này."*
- **E3 – Không tìm thấy bản ghi dữ liệu (404 Not Found):**
  - Tại bước 4, định danh yêu cầu không tồn tại trong CSDL.
  - Hệ thống trả `ProblemDetail` (404): *"[Tên thực thể] không tồn tại trên hệ thống."*
- **E4 – Xung đột dữ liệu / Trùng lặp (409 Conflict):**
  - Tại bước 4, vi phạm ràng buộc duy nhất hoặc xung đột phiên bản `@Version` (lạc quan).
  - Hệ thống trả `ProblemDetail` (409): *"[Mô tả nguyên nhân xung đột cụ thể]."*
- **E5 – Vi phạm quy tắc nghiệp vụ (422 Unprocessable Content):**
  - Tại bước 4, dữ liệu hợp lệ về cú pháp nhưng vi phạm logic kinh doanh phòng tập.
  - Hệ thống từ chối và trả `ProblemDetail` (422): *"[Thông báo lý do nghiệp vụ bằng tiếng Việt]."*

#### E. Quy tắc nghiệp vụ liên quan (Business Rules)
- **[Mã quy tắc dạng BR-F[X]-01]:** [Mô tả chi tiết quy tắc nghiệp vụ áp dụng, trỏ cụ thể về mục tương ứng trong `docs/requirements/ban-chot-pham-vi.md`].
- **[Tham số cấu hình, ví dụ: CONFIG-01]:** Đọc từ bảng `system_configs` với key `[KEY_NAME]` (giá trị mặc định: `[Giá trị]`), không viết cứng mã nguồn (Quy tắc số 15).
- **[Yêu cầu phi chức năng]:**
  - Hiệu năng (NF1): Thời gian phản hồi API dưới [X] giây.
  - Toàn vẹn đồng thời (NF6): [Mô tả cơ chế khóa bi quan / lạc quan nếu có giao dịch cạnh tranh].
  - Bảo mật (S1–S10): [Kiểm tra JWT (S2), phân quyền backend (S3), tính tiền server (S7)...].

#### H. User story và tiêu chí chấp nhận (Acceptance Criteria)

##### US-F[X].1.1: [Tên ngắn của user story]
- **User story:** Là **[vai trò]**, tôi muốn **[hành động]**, để **[lợi ích]**.
- **BR liên quan:** [BR-F[X]-01, BR-F[X]-02]
- **Version / Sprint:** [v1 / Sprint 2]
- **Issue:** [#số issue user story, điền sau khi tạo issue]
- **Tiêu chí chấp nhận:**
  - **AC-F[X].1.1-01: [Tên kịch bản thành công]** ([BR-F[X]-01])
    - **Given** [Trạng thái ban đầu của hệ thống và người dùng]
    - **When** [Người dùng thực hiện hành động]
    - **Then** [Kết quả mong đợi, dữ liệu thay đổi và mã trả về]
  - **AC-F[X].1.1-02: [Tên kịch bản bị từ chối]** ([BR-F[X]-02])
    - **Given** [...]
    - **When** [...]
    - **Then** [...]

*(UC có nhiều nhu cầu khác nhau, ví dụ nhiều vai trò cùng dùng, thì thêm US-F[X].1.2, US-F[X].1.3… Mỗi US một tiểu mục như trên.)*

---

*(Lặp lại mục 3 cho các Use Case tiếp theo: UC-F[X].2, UC-F[X].3...)*
