# Đặc tả Use Case – F18: Đa chi nhánh

> Ghép từ specs/018-f18-da-chi-nhanh/ (spec.md, data-model.md, contracts/api.md) ngày 10/12/2026 (S3-06). Từ ngày này file này là bản chuẩn.
> Ghi chú "research Rn" trỏ tới lý do chọn thiết kế trong [research.md](../../../specs/018-f18-da-chi-nhanh/research.md), không ghép vào SRS.

- **Mã chức năng:** F18
- **Version:** v4 (Mục tiêu); đứng đầu thứ tự cắt (F18 → F19 → F13 → F12), quyết định làm hay cắt ở họp giữa sprint 04/12. Bị cắt thì vẫn giữ đặc tả này, báo cáo ghi "chưa làm"
- **Người biên soạn:** Nguyễn Trọng Việt (S3-30, phần chính), Thái Hùng Lân (S3-25, gói theo chi nhánh), Lê Phước Minh Quân (S3-28, báo cáo toàn chuỗi), Nguyễn Anh Tú (S3-42, giao diện) — nháp do trưởng nhóm lập bằng Spec Kit, 02/12/2026
- **Người duyệt chéo:** Hoàng Kim Tiến
- **Tài liệu chuẩn tham chiếu:**
  - [Bản chốt phạm vi](../ban-chot-pham-vi.md) – dòng 21 (v4), 26 (một chi nhánh mặc định đến v3), 30–31 (vai trò chủ chuỗi, quản lý), 60 (dòng F18), 73 (tự đăng ký gắn chi nhánh mặc định), 81 (mỗi loại một gói tại mỗi chi nhánh), 93 (check-in "dùng được tại chi nhánh đó"), 106 (đặt lớp)
  - [ERD v2 (`erd-v2.dbml`)](../../design/erd/erd-v2.dbml) – `branches`, `packages.branch_id`, `memberships.branch_id`, `memberships.sold_branch_id`, `uq_one_active_per_type`, `staff.branch_id`, `members.home_branch_id`, `audit_logs.branch_id`
  - [Thiết kế dữ liệu](../../design/erd/thiet-ke-du-lieu.md) – nguyên tắc "Chi nhánh từ ngày đầu", ràng buộc "Lọc theo chi nhánh", "Mỗi loại gói tối đa một gói đang hiệu lực"; câu hỏi đã chốt "Giới hạn check-in liên chi nhánh của gói toàn chuỗi: để đến v4"
  - [Quy tắc mã nguồn](../../guides/quy-tac-ma-nguon.md) – quy tắc 2 (kiểm vai trò và chi nhánh ở backend), 9 (`branch_id`), 12 (chi nhánh nhân viên chỉ ở `staff.branch_id`)
  - [ADR 0002](../../decisions/0002-phat-trien-tang-dan-5-version.md) (v4), [ADR 0005](../../decisions/0005-erd-v2.md) mục 3, 9; [ADR 0012](../../decisions/0012-quy-uoc-ma-truy-vet.md)
  - Liên quan: [F3](dac-ta-use-case-f3-goi-tap-va-gia-han.md) (BR-F3-01, BR-F3-07, BR-F3-10), [F4](dac-ta-use-case-f4-check-in-tai-quay.md) (UC-F4.1, UC-F4.2), [F8](dac-ta-use-case-f8-lop-hoc-nhom.md) (đặt chỗ), F15 (BR-F15-12), F16 (BR-F16-01), F17 (BR-F17-04)

---

## 1. Tổng quan chức năng

Từ v1 đến v3 hệ thống chạy với một chi nhánh mặc định (`CN01`), dù mọi bảng nghiệp vụ đã có `branch_id` từ đầu. F18 mở phần nhiều chi nhánh. F18 gồm bốn phần, mỗi phần một người làm:

1. **Quản lý chi nhánh (S3-30, Nguyễn Trọng Việt):** chủ chuỗi thêm, sửa, ngừng, mở lại chi nhánh trên màn M-18a `/branches`.
2. **Phân quyền theo chi nhánh trên mọi API (S3-30):** gom thành một bộ quy tắc chung (BR-F18-04 đến BR-F18-07) các quy ước F1–F17 đang dùng. Nhân viên chỉ thấy chi nhánh mình. Chủ chuỗi xem mọi chi nhánh và chọn chi nhánh cần xem. Kiểm thử trên mọi API là S3-55 (Nguyễn Trọng Việt, 09–10/12); danh sách API nằm ở `tasks.md` mục "Đầu vào S3-55".
3. **Gói dùng một chi nhánh hoặc toàn chuỗi (S3-25, Thái Hùng Lân):** chủ chuỗi tạo gói toàn chuỗi. Lễ tân mọi chi nhánh bán được gói này. Hội viên có gói toàn chuỗi được check-in và đặt lớp ở mọi chi nhánh đang hoạt động.
4. **Báo cáo toàn chuỗi (S3-28, Lê Phước Minh Quân):** chủ chuỗi xem các báo cáo F16 cộng cho mọi chi nhánh.

Giao diện M-18a và ô chọn chi nhánh M-18b trên thanh trên do Nguyễn Anh Tú làm (S3-42).

**Vai trò:**

| Vai trò | Được làm trong F18 |
| --- | --- |
| Chủ chuỗi (`SUPER_ADMIN`) | Thêm, sửa, ngừng, mở lại chi nhánh; chọn chi nhánh đang xem (M-18b); tạo, sửa, ngừng bán gói toàn chuỗi và gói của một chi nhánh; xem báo cáo toàn chuỗi. **Không** làm thao tác tại quầy (check-in, lập hóa đơn tại quầy, đặt lớp hộ), vì chủ chuỗi không có hồ sơ nhân viên (`staff`) |
| Quản lý chi nhánh (`BRANCH_MANAGER`) | Xem thông tin chi nhánh mình; xem gói toàn chuỗi (không sửa); mọi việc khác chỉ trong chi nhánh mình |
| Lễ tân (`RECEPTIONIST`) | Bán gói toàn chuỗi; check-in, check-out, đặt chỗ lớp cho hội viên chi nhánh khác có gói toàn chuỗi (BR-F18-07) |
| Huấn luyện viên (`TRAINER`) | Không có thao tác mới; chỉ thấy dữ liệu chi nhánh mình |
| Hội viên (`MEMBER`) | Không có màn mới. Dùng gói toàn chuỗi ở mọi chi nhánh: tự đặt lớp ở chi nhánh khác qua cổng hội viên |

**Ngoài phạm vi:**
- Chuyển nhân viên sang chi nhánh khác (đổi `staff.branch_id`), tạo tài khoản nhân viên: nhân viên của chi nhánh mới có sẵn trong dữ liệu mẫu (S3-13). Ghi vào báo cáo là việc làm tiếp (trưởng nhóm chốt 02/12).
- Đổi chi nhánh gốc của hội viên (`members.home_branch_id`).
- Gộp ba API danh sách chi nhánh đang có (`/dashboard/branches`, `/invoices/branches`, `/public/class-branches`); kế hoạch Sprint 3 mục 8.4 đã chốt không gộp.
- Giới hạn số lượt check-in ở chi nhánh khác của gói toàn chuỗi: không giới hạn, gói toàn chuỗi dùng như gói của chính chi nhánh (giả định A4).
- Cho khách chọn chi nhánh trên bảng giá công khai: bảng giá vẫn chỉ có gói của `CN01` và gói toàn chuỗi như F3 (AC-F3.1.2-01), khớp với tự đăng ký gắn `CN01`; gói riêng của chi nhánh khác chỉ xem tại quầy (chốt 02/12, ghi vào báo cáo là việc làm tiếp).
- Bảng so sánh doanh thu giữa các chi nhánh trên một màn: báo cáo toàn chuỗi chỉ có số cộng; chủ chuỗi đổi ô chọn M-18b để xem từng chi nhánh (chốt 02/12, ghi vào báo cáo là việc làm tiếp).
- Cấu hình riêng từng chi nhánh trong `system_configs` qua giao diện: chi nhánh mới dùng giá trị toàn chuỗi (`branch_id` rỗng), không chép thêm dòng.

---

## 2. Danh sách Use Case

| Mã UC | Tên Use Case | Tác nhân chính | Mức ưu tiên | Sprint thực hiện |
| --- | --- | --- | --- | --- |
| **UC-F18.1** | Xem danh sách và chi tiết chi nhánh | Chủ chuỗi; nhân viên (chỉ chi nhánh mình) | Cao | Sprint 3 |
| **UC-F18.2** | Thêm, sửa chi nhánh | Chủ chuỗi | Cao | Sprint 3 |
| **UC-F18.3** | Ngừng, mở lại chi nhánh | Chủ chuỗi | Trung bình | Sprint 3 |
| **UC-F18.4** | Chọn chi nhánh đang xem (M-18b) | Chủ chuỗi | Cao | Sprint 3 |
| **UC-F18.5** | Kiểm phạm vi chi nhánh trên mọi API | Hệ thống (mọi vai trò) | Cao | Sprint 3 |
| **UC-F18.6** | Quản lý gói toàn chuỗi | Chủ chuỗi | Cao | Sprint 3 |
| **UC-F18.7** | Bán và dùng gói toàn chuỗi ở mọi chi nhánh | Lễ tân, Hội viên | Cao | Sprint 3 |
| **UC-F18.8** | Xem báo cáo toàn chuỗi | Chủ chuỗi | Trung bình | Sprint 3 |

---

## 3. Đặc tả chi tiết từng Use Case

### 3.1. UC-F18.1: Xem danh sách và chi tiết chi nhánh

- **Mã UC:** UC-F18.1
- **Tác nhân chính:** Chủ chuỗi. Quản lý, lễ tân, huấn luyện viên chỉ xem chi nhánh mình (để hiện tên chi nhánh trên thanh trên)
- **Mô tả ngắn gọn:** Chủ chuỗi xem mọi chi nhánh, kể cả chi nhánh đã ngừng. Nhân viên chỉ nhận đúng một chi nhánh của mình.

#### A. Tiền điều kiện
- Người gọi đã đăng nhập với vai trò `SUPER_ADMIN`, `BRANCH_MANAGER`, `RECEPTIONIST` hoặc `TRAINER`.

#### B. Hậu điều kiện
- **Thành công:** trả danh sách hoặc chi tiết; không đổi dữ liệu.
- **Thất bại:** không đổi dữ liệu.

#### C. Luồng sự kiện chính
1. Chủ chuỗi mở M-18a `/branches`.
2. Hệ thống kiểm quyền (E2).
3. Hệ thống trả mọi chi nhánh, sắp theo mã chi nhánh. Mỗi dòng có mã, tên, địa chỉ, số điện thoại, giờ mở, giờ đóng, sức chứa, trạng thái. Lọc được theo trạng thái (`ACTIVE`, `INACTIVE`).
4. Không có màn chi tiết riêng trên giao diện: bảng danh sách trên M-18a và form **"Sửa"** đã hiển thị đủ mọi trường của chi nhánh (API `GET /api/v1/branches/{id}` vẫn giữ để tra cứu chi tiết khi cần).

#### D. Luồng thay thế và ngoại lệ
- **A1 – Nhân viên gọi danh sách:** tại bước 3, hệ thống chỉ trả chi nhánh của nhân viên (`staff.branch_id`). Tham số lọc bị bỏ qua.
- **E2 – 401/403:** chưa đăng nhập (401); hội viên gọi (403).
- **E3 – 404:** chi nhánh không tồn tại, hoặc nhân viên xem chi tiết chi nhánh khác: *"Không tìm thấy chi nhánh."*

#### E. Quy tắc nghiệp vụ liên quan
- BR-F18-04, BR-F18-05 (mục 4).

#### G. Thiết kế giao diện và API liên quan

- API liên quan: `GET /api/v1/branches`, `GET /api/v1/branches/{id}` (chi tiết xem mục 7).

#### H. User story và tiêu chí chấp nhận

##### US-F18.1.1: Chủ chuỗi xem các chi nhánh
- **User story:** Là **chủ chuỗi**, tôi muốn **xem mọi chi nhánh và trạng thái của chúng**, để **nắm chuỗi đang có những cơ sở nào**.
- **BR liên quan:** BR-F18-04, BR-F18-05
- **Version / Sprint:** v4 / Sprint 3
- **Issue:** Không có issue riêng (ADR 0015)
- **Tiêu chí chấp nhận:**
  - **AC-F18.1.1-01: Chủ chuỗi xem mọi chi nhánh** (BR-F18-05)
    - **Given** Có `CN01` (`ACTIVE`), `CN02` (`ACTIVE`), `CN03` (`INACTIVE`)
    - **When** Chủ chuỗi gọi danh sách không lọc
    - **Then** Trả `200` gồm cả ba chi nhánh, sắp theo mã; lọc `status=ACTIVE` thì chỉ còn `CN01`, `CN02`
  - **AC-F18.1.1-02: Nhân viên chỉ thấy chi nhánh mình** (BR-F18-04)
    - **Given** Lễ tân thuộc `CN02`
    - **When** Lễ tân gọi danh sách, kể cả khi gửi `status=INACTIVE`
    - **Then** Trả `200` với đúng một phần tử là `CN02`
  - **AC-F18.1.1-03: Nhân viên xem chi tiết chi nhánh khác** (BR-F18-04)
    - **Given** Quản lý thuộc `CN01`
    - **When** Quản lý xem chi tiết `CN02`
    - **Then** Trả `404` *"Không tìm thấy chi nhánh."*
  - **AC-F18.1.1-04: Phân quyền** (BR-F18-04)
    - **Given** Người gọi là hội viên; hoặc không có token
    - **When** Gọi danh sách
    - **Then** Lần lượt trả `403`, `401`

---

### 3.2. UC-F18.2: Thêm, sửa chi nhánh

- **Mã UC:** UC-F18.2
- **Tác nhân chính:** Chủ chuỗi
- **Mô tả ngắn gọn:** Chủ chuỗi thêm chi nhánh mới hoặc sửa thông tin chi nhánh. Mã chi nhánh không đổi sau khi tạo.

#### A. Tiền điều kiện
- Chủ chuỗi đã đăng nhập.

#### B. Hậu điều kiện
- **Thành công:** thêm hoặc cập nhật một dòng `branches`; chi nhánh mới ở `ACTIVE`. Ghi một dòng nhật ký hoạt động (BR-F18-13).
- **Thất bại:** không đổi dữ liệu, không ghi nhật ký.

#### C. Luồng sự kiện chính
1. Chủ chuỗi bấm "Thêm chi nhánh" (hoặc "Sửa") trên M-18a, nhập mã (chỉ khi thêm), tên, địa chỉ, số điện thoại, giờ mở, giờ đóng, sức chứa.
2. Hệ thống kiểm định dạng (E1) và quyền (E2).
3. Hệ thống kiểm mã chưa có (E4) và quy tắc BR-F18-01 (E1).
4. Hệ thống lưu, ghi nhật ký, trả `201 Created` (thêm) hoặc `200 OK` (sửa).

#### D. Luồng thay thế và ngoại lệ
- **A1 – Sửa giờ mở cửa:** giờ mới áp dụng ngay cho check-in (F4) từ lần gọi sau. Buổi lớp, buổi PT đã xếp ngoài giờ mới **không** tự đổi; chủ chuỗi tự báo quản lý chi nhánh xếp lại.
- **E1 – 400:** thiếu mã, tên, giờ mở, giờ đóng; mã sai định dạng; giờ đóng không sau giờ mở; sức chứa không dương; số điện thoại sai định dạng; tên, địa chỉ quá 255 ký tự. Gửi `code` khi sửa thì bị bỏ qua (mã không đổi).
- **E2 – 401/403:** chưa đăng nhập (401); vai trò khác chủ chuỗi (403).
- **E3 – 404:** sửa chi nhánh không tồn tại: *"Không tìm thấy chi nhánh."*
- **E4 – 409:** mã đã có (kể cả của chi nhánh đã ngừng): *"Mã chi nhánh '{code}' đã tồn tại."*

#### E. Quy tắc nghiệp vụ liên quan
- BR-F18-01, BR-F18-13 (mục 4).

#### G. Thiết kế giao diện và API liên quan

- API liên quan: `POST /api/v1/branches`, `PUT /api/v1/branches/{id}` (chi tiết xem mục 7).

#### H. User story và tiêu chí chấp nhận

##### US-F18.2.1: Chủ chuỗi thêm và sửa chi nhánh
- **User story:** Là **chủ chuỗi**, tôi muốn **thêm chi nhánh mới và sửa thông tin chi nhánh**, để **mở rộng chuỗi và giữ giờ mở cửa đúng**.
- **BR liên quan:** BR-F18-01, BR-F18-13
- **Version / Sprint:** v4 / Sprint 3
- **Issue:** Không có issue riêng (ADR 0015)
- **Tiêu chí chấp nhận:**
  - **AC-F18.2.1-01: Thêm chi nhánh hợp lệ** (BR-F18-01)
    - **Given** Chưa có mã `CN02`
    - **When** Chủ chuỗi thêm `CN02`, tên "Chi nhánh Cầu Giấy", mở 06:00, đóng 22:00
    - **Then** Trả `201`, chi nhánh ở `ACTIVE`; có một dòng nhật ký `CREATE` bảng `branches` với `branch_id` = id chi nhánh mới
  - **AC-F18.2.1-02: Mã trùng** (BR-F18-01)
    - **Given** Đã có `CN03` ở `INACTIVE`
    - **When** Chủ chuỗi thêm chi nhánh mã `CN03`
    - **Then** Trả `409`, không có dòng mới
  - **AC-F18.2.1-03: Giờ và sức chứa ở biên** (BR-F18-01)
    - **Given** Form thêm chi nhánh
    - **When** Gửi giờ đóng = giờ mở; giờ đóng trước giờ mở; sức chứa `0`; mã `cn-2` (chữ thường, có gạch)
    - **Then** Mỗi trường hợp trả `400`; giờ đóng sau giờ mở 1 phút và sức chứa `1` thì trả `201`
    - **And** Nếu gửi số lẻ như `100.5` hoặc `-0.9` cho `capacity`, API trả `400` kèm tên trường và không lưu thay đổi.
  - **AC-F18.2.1-04: Sửa không đổi mã** (BR-F18-01)
    - **Given** Chi nhánh `CN02`
    - **When** Chủ chuỗi sửa tên, giờ đóng thành 23:00 và gửi kèm `code = CN09`
    - **Then** Trả `200`; tên, giờ đóng đổi; mã vẫn là `CN02`; nhật ký `UPDATE` ghi giá trị cũ và mới của tên, giờ đóng
  - **AC-F18.2.1-05: Giờ mới áp dụng cho check-in** (BR-F18-01)
    - **Given** `CN02` đóng 22:00; chủ chuỗi sửa thành 21:00
    - **When** Lễ tân `CN02` check-in lúc 21:30
    - **Then** Bị từ chối như E-giờ-đóng-cửa của F4
  - **AC-F18.2.1-06: Phân quyền** (BR-F18-01)
    - **Given** Người gọi là quản lý chi nhánh, lễ tân; hoặc không có token
    - **When** Thêm hoặc sửa chi nhánh
    - **Then** Lần lượt trả `403`, `401`

---

### 3.3. UC-F18.3: Ngừng, mở lại chi nhánh

- **Mã UC:** UC-F18.3
- **Tác nhân chính:** Chủ chuỗi
- **Mô tả ngắn gọn:** Chủ chuỗi ngừng hoạt động một chi nhánh (không xóa). Trước khi xác nhận, hệ thống cho biết chi nhánh còn bao nhiêu việc dở. Chi nhánh ngừng có thể mở lại.

#### A. Tiền điều kiện
- Chủ chuỗi đã đăng nhập. Chi nhánh tồn tại.

#### B. Hậu điều kiện
- **Thành công:** `branches.status` đổi `ACTIVE` ↔ `INACTIVE`, ghi nhật ký (BR-F18-13). Gói, lịch, hóa đơn của chi nhánh **không tự đổi** (BR-F18-03).
- **Thất bại:** không đổi dữ liệu.

#### C. Luồng sự kiện chính
1. Chủ chuỗi bấm "Ngừng hoạt động" ở một chi nhánh trên M-18a.
2. Hệ thống trả số việc dở của chi nhánh (BR-F18-02): nhân viên đang hoạt động; gói riêng của chi nhánh ở `PENDING`, `UPCOMING`, `ACTIVE`, `FROZEN`; buổi lớp sắp tới còn chỗ đặt `BOOKED`; buổi PT sắp tới `BOOKED`; hóa đơn `PENDING`.
3. Giao diện hiện các con số trong hộp xác nhận, kèm câu cảnh báo hậu quả (BR-F18-03).
4. Chủ chuỗi xác nhận. Hệ thống kiểm quyền (E2), kiểm BR-F18-02 (E5) rồi đổi trạng thái sang `INACTIVE`, trả `200 OK`.

#### D. Luồng thay thế và ngoại lệ
- **A1 – Mở lại:** chủ chuỗi bấm "Mở lại" ở chi nhánh `INACTIVE`. Hệ thống đổi sang `ACTIVE`, không hỏi việc dở.
- **A2 – Không còn việc dở:** tại bước 3 mọi con số bằng 0; giao diện vẫn hỏi xác nhận, không hiện bảng số.
- **E2 – 401/403:** chưa đăng nhập (401); vai trò khác chủ chuỗi (403).
- **E3 – 404:** chi nhánh không tồn tại.
- **E5 – 422:**
  - Ngừng chi nhánh mặc định `CN01` (BR-F18-02): *"Không thể ngừng chi nhánh mặc định, vì hội viên tự đăng ký được gắn vào chi nhánh này."*
  - Ngừng chi nhánh đã `INACTIVE`: *"Chi nhánh đã ngừng hoạt động."*; mở lại chi nhánh đang `ACTIVE`: *"Chi nhánh đang hoạt động."*

#### E. Quy tắc nghiệp vụ liên quan
- BR-F18-02, BR-F18-03, BR-F18-13 (mục 4).

#### G. Thiết kế giao diện và API liên quan

- API liên quan: `GET /api/v1/branches/{id}/open-items`, `PUT /api/v1/branches/{id}/deactivate`, `PUT /api/v1/branches/{id}/activate` (A1) (chi tiết xem mục 7).

#### H. User story và tiêu chí chấp nhận

##### US-F18.3.1: Chủ chuỗi ngừng và mở lại chi nhánh
- **User story:** Là **chủ chuỗi**, tôi muốn **ngừng hoạt động một chi nhánh sau khi biết còn bao nhiêu việc dở**, để **đóng cơ sở mà không mất dữ liệu cũ**.
- **BR liên quan:** BR-F18-02, BR-F18-03, BR-F18-13
- **Version / Sprint:** v4 / Sprint 3
- **Issue:** Không có issue riêng (ADR 0015)
- **Tiêu chí chấp nhận:**
  - **AC-F18.3.1-01: Xem việc dở trước khi ngừng** (BR-F18-02)
    - **Given** `CN02` có 3 nhân viên đang hoạt động, 2 gói riêng `ACTIVE`, 1 gói riêng `PENDING`, 1 buổi lớp ngày mai có 4 chỗ `BOOKED`, 0 buổi PT, 1 hóa đơn `PENDING`
    - **When** Chủ chuỗi xem việc dở của `CN02`
    - **Then** Trả `200` với nhân viên 3, gói 3, buổi lớp 1, buổi PT 0, hóa đơn chờ 1; chưa đổi trạng thái
  - **AC-F18.3.1-02: Ngừng dù còn việc dở** (BR-F18-02, BR-F18-03)
    - **Given** `CN02` như AC-01
    - **When** Chủ chuỗi xác nhận ngừng
    - **Then** Trả `200`, `CN02` ở `INACTIVE`; 3 gói, buổi lớp, hóa đơn chờ giữ nguyên trạng thái; nhật ký ghi `UPDATE` trạng thái `ACTIVE` → `INACTIVE`
  - **AC-F18.3.1-03: Không ngừng được chi nhánh mặc định** (BR-F18-02)
    - **Given** `CN01` là chi nhánh mặc định
    - **When** Chủ chuỗi ngừng `CN01`
    - **Then** Trả `422`, `CN01` vẫn `ACTIVE`
  - **AC-F18.3.1-04: Hậu quả của chi nhánh ngừng** (BR-F18-03)
    - **Given** `CN02` đã `INACTIVE`; lễ tân thuộc `CN02`; hội viên `CN01` có gói TIME toàn chuỗi
    - **When** Lễ tân `CN02` gọi tìm hội viên ở màn check-in; khách mở trang lớp công khai
    - **Then** Lễ tân nhận `403` (nhân viên của chi nhánh ngừng không dùng được API nghiệp vụ); trang lớp công khai không có `CN02`; chủ chuỗi vẫn lọc được hóa đơn, báo cáo, nhật ký theo `CN02`
  - **AC-F18.3.1-05: Mở lại** (BR-F18-03)
    - **Given** `CN02` ở `INACTIVE`
    - **When** Chủ chuỗi mở lại
    - **Then** Trả `200`, `CN02` ở `ACTIVE`; lễ tân `CN02` dùng lại được API
  - **AC-F18.3.1-06: Trạng thái không hợp lệ** (BR-F18-02)
    - **Given** `CN02` đang `INACTIVE`
    - **When** Chủ chuỗi gọi ngừng `CN02` lần nữa
    - **Then** Trả `422` *"Chi nhánh đã ngừng hoạt động."*
  - **AC-F18.3.1-07: Phân quyền** (BR-F18-02)
    - **Given** Người gọi là quản lý chi nhánh của chính `CN02`; hoặc không có token
    - **When** Ngừng `CN02`
    - **Then** Lần lượt trả `403`, `401`

---

### 3.4. UC-F18.4: Chọn chi nhánh đang xem (M-18b)

- **Mã UC:** UC-F18.4
- **Tác nhân chính:** Chủ chuỗi
- **Mô tả ngắn gọn:** Trên thanh trên của nhân viên có ô chọn chi nhánh. Chủ chuỗi chọn "Toàn chuỗi" hoặc một chi nhánh. Các trang khác đọc lựa chọn này qua một hook dùng chung và gửi `branchId` tương ứng cho API.

#### A. Tiền điều kiện
- Người dùng đã đăng nhập vào giao diện nhân viên.

#### B. Hậu điều kiện
- **Thành công:** lựa chọn được nhớ trên trình duyệt đến khi đăng xuất; trang đang mở tải lại dữ liệu theo chi nhánh mới.
- **Thất bại:** giữ lựa chọn cũ.

#### C. Luồng sự kiện chính
1. Chủ chuỗi đăng nhập. Ô chọn hiện "Toàn chuỗi" (mặc định) và danh sách chi nhánh lấy từ UC-F18.1; chi nhánh ngừng hoạt động có nhãn "Ngừng hoạt động".
2. Chủ chuỗi chọn `CN02`.
3. Trang đang mở tải lại dữ liệu với `branchId` của `CN02`.

#### D. Luồng thay thế và ngoại lệ
- **A1 – Nhân viên đăng nhập:** ô chọn thay bằng tên chi nhánh của nhân viên, không bấm được. Hook trả về chi nhánh của nhân viên.
- **A2 – Trang cần đúng một chi nhánh khi đang chọn "Toàn chuỗi":** trang (ví dụ dashboard F6, kho F12, ca làm F13, buổi học F8 của chủ chuỗi) không gọi API, chỉ hiện lời nhắc *"Chọn một chi nhánh trên thanh trên để xem trang này."*
- **A3 – Chi nhánh đã chọn không còn trong danh sách** (ví dụ dữ liệu bị dựng lại): ô chọn quay về "Toàn chuỗi".
- **A4 – Đăng xuất hoặc đổi tài khoản:** lựa chọn bị xóa; người đăng nhập sau thấy mặc định của vai trò mình.

#### E. Quy tắc nghiệp vụ liên quan
- BR-F18-14 (mục 4).

#### G. Thiết kế giao diện và API liên quan

- API liên quan: `GET /api/v1/branches` (chi tiết xem mục 7).

#### H. User story và tiêu chí chấp nhận

##### US-F18.4.1: Chủ chuỗi chọn chi nhánh đang xem
- **User story:** Là **chủ chuỗi**, tôi muốn **chọn một chi nhánh hoặc toàn chuỗi ở một chỗ duy nhất trên thanh trên**, để **mọi trang hiện đúng số liệu tôi cần mà không phải chọn lại ở từng trang**.
- **BR liên quan:** BR-F18-14
- **Version / Sprint:** v4 / Sprint 3
- **Issue:** Không có issue riêng (ADR 0015)
- **Tiêu chí chấp nhận:**
  - **AC-F18.4.1-01: Mặc định và đổi chi nhánh** (BR-F18-14)
    - **Given** Chủ chuỗi vừa đăng nhập, mở trang báo cáo M-16
    - **When** Ô chọn đang "Toàn chuỗi", chủ chuỗi đổi sang `CN02`
    - **Then** Trang gọi lại API báo cáo với `branchId` của `CN02`; tải lại trình duyệt vẫn giữ `CN02`
  - **AC-F18.4.1-02: Trang cần một chi nhánh** (BR-F18-14)
    - **Given** Ô chọn đang "Toàn chuỗi"
    - **When** Chủ chuỗi mở dashboard F6
    - **Then** Trang hiện lời nhắc chọn chi nhánh, không gọi API dashboard
  - **AC-F18.4.1-03: Nhân viên không chọn được** (BR-F18-14)
    - **Given** Quản lý thuộc `CN01`
    - **When** Mở bất kỳ trang nhân viên nào
    - **Then** Thanh trên hiện tên `CN01`, không có ô chọn; hook trả id của `CN01`
  - **AC-F18.4.1-04: Đổi tài khoản trên cùng trình duyệt** (BR-F18-14)
    - **Given** Chủ chuỗi đã chọn `CN02` rồi đăng xuất
    - **When** Chủ chuỗi khác (hoặc cùng người) đăng nhập lại
    - **Then** Ô chọn về "Toàn chuỗi"
  - **AC-F18.4.1-05: Màn hẹp** (BR-F18-14)
    - **Given** Màn rộng 360px
    - **When** Chủ chuỗi mở thanh trên
    - **Then** Ô chọn vẫn dùng được, không tràn ngang

---

### 3.5. UC-F18.5: Kiểm phạm vi chi nhánh trên mọi API

- **Mã UC:** UC-F18.5
- **Tác nhân chính:** Hệ thống, khi bất kỳ vai trò nào gọi API nghiệp vụ
- **Mô tả ngắn gọn:** Mỗi API tự xác định chi nhánh của người gọi và chỉ đọc, ghi dữ liệu trong phạm vi đó. Đây không phải màn hình riêng mà là quy tắc chung cho F1–F19. Phần lớn đã có trong mã; F18 gom lại thành một quy tắc để S3-55 kiểm đủ.

#### A. Tiền điều kiện
- Có ít nhất hai chi nhánh `ACTIVE` với dữ liệu riêng (dữ liệu mẫu S3-13).

#### B. Hậu điều kiện
- **Thành công:** người gọi chỉ nhận, chỉ sửa dữ liệu trong phạm vi của mình.
- **Thất bại:** từ chối, không lộ dữ liệu chi nhánh khác (kể cả việc bản ghi có tồn tại hay không, khi SRS chức năng đó quy định `404`).

#### C. Luồng sự kiện chính
1. Người gọi gửi request tới một API nghiệp vụ.
2. Hệ thống xác định phạm vi: nhân viên dùng `staff.branch_id` (BR-F18-04); chủ chuỗi dùng `branchId` gửi kèm hoặc mọi chi nhánh (BR-F18-05); hội viên chỉ dữ liệu của chính mình.
3. Hệ thống xác định chi nhánh của dữ liệu theo BR-F18-06.
4. Dữ liệu ngoài phạm vi thì từ chối (E2/E3); trong phạm vi thì xử lý như SRS của chức năng đó.

#### D. Luồng thay thế và ngoại lệ
- **A1 – Nhân viên gửi `branchId`:** bỏ qua, không báo lỗi; luôn dùng chi nhánh của mình.
- **A2 – Hội viên đến chi nhánh khác:** áp BR-F18-07.
- **E1 – 400:** chủ chuỗi không gửi `branchId` ở API chỉ có nghĩa trong một chi nhánh: *"Chủ chuỗi cần chọn chi nhánh."* (câu chữ cụ thể theo SRS từng chức năng).
- **E2 – 403:** vai trò không được gọi API; nhân viên của chi nhánh `INACTIVE`; hoặc thao tác ghi trên dữ liệu chi nhánh khác mà SRS chức năng đó quy định `403`.
- **E3 – 404:** đọc, ghi theo id một bản ghi thuộc chi nhánh khác mà SRS chức năng đó quy định `404`; `branchId` chủ chuỗi gửi không tồn tại.

#### E. Quy tắc nghiệp vụ liên quan
- BR-F18-04, BR-F18-05, BR-F18-06, BR-F18-07 (mục 4).

#### G. Thiết kế giao diện và API liên quan

- Áp dụng phạm vi chi nhánh trên mọi API nghiệp vụ, trong đó `GET /api/v1/members` bổ sung `branchId` không bắt buộc cho chủ chuỗi (chi tiết xem mục 7).

#### H. User story và tiêu chí chấp nhận

##### US-F18.5.1: Nhân viên chỉ làm việc trong chi nhánh mình
- **User story:** Là **chủ chuỗi**, tôi muốn **nhân viên mỗi chi nhánh chỉ đọc và sửa được dữ liệu chi nhánh mình**, để **dữ liệu hội viên, doanh thu không lộ sang cơ sở khác (S3)**.
- **BR liên quan:** BR-F18-04, BR-F18-05, BR-F18-06
- **Version / Sprint:** v4 / Sprint 3
- **Issue:** Không có issue riêng (ADR 0015)
- **Tiêu chí chấp nhận:**
  - **AC-F18.5.1-01: Danh sách chỉ có dữ liệu chi nhánh mình** (BR-F18-04)
    - **Given** Mỗi chi nhánh `CN01`, `CN02` có hội viên, hóa đơn, lượt check-in, buổi lớp riêng
    - **When** Lễ tân `CN02` gọi từng API danh sách trong "Đầu vào S3-55" (`tasks.md`), có và không có `branchId=<id CN01>`
    - **Then** Mọi kết quả chỉ chứa dữ liệu thuộc `CN02` theo BR-F18-06
  - **AC-F18.5.1-02: Đọc, sửa theo id ngoài phạm vi** (BR-F18-04)
    - **Given** Hội viên `HV000101` có chi nhánh gốc `CN01`, không có gói toàn chuỗi; hóa đơn `HD...` của `CN01`
    - **When** Quản lý `CN02` xem, sửa hồ sơ `HV000101`; xem, hủy hóa đơn đó
    - **Then** Mọi lời gọi trả `404` hoặc `403` đúng như SRS của F2, F5; không lời gọi nào trả `2xx`; dữ liệu không đổi
  - **AC-F18.5.1-03: Chủ chuỗi lọc theo chi nhánh** (BR-F18-05)
    - **Given** Như AC-01
    - **When** Chủ chuỗi gọi danh sách hội viên, hóa đơn với `branchId=<id CN02>`, rồi không gửi `branchId`
    - **Then** Lần đầu chỉ có dữ liệu `CN02`; lần sau có cả hai chi nhánh
  - **AC-F18.5.1-04: Chủ chuỗi gửi chi nhánh không tồn tại hoặc thiếu chi nhánh** (BR-F18-05)
    - **Given** Không có chi nhánh id `999`
    - **When** Chủ chuỗi gọi dashboard F6 với `branchId=999`, rồi không gửi `branchId`
    - **Then** Lần lượt trả `404`, `400`
  - **AC-F18.5.1-05: Gói toàn chuỗi thuộc chi nhánh gốc của hội viên** (BR-F18-06)
    - **Given** Hội viên chi nhánh gốc `CN01` có gói TIME toàn chuỗi
    - **When** Quản lý `CN01` và quản lý `CN02` cùng xem gói của hội viên này (`GET /api/v1/memberships?memberId=`) và danh sách yêu cầu bảo lưu F15
    - **Then** Quản lý `CN01` thấy gói; quản lý `CN02` nhận `404` ở API gói và không thấy yêu cầu bảo lưu của gói này
  - **AC-F18.5.1-06: Hội viên chỉ thấy dữ liệu của mình** (BR-F18-04)
    - **Given** Hai hội viên A, B
    - **When** Hội viên A gọi các API `/me/...` và API theo id hồ sơ, hóa đơn của B
    - **Then** A chỉ nhận dữ liệu của A; gọi theo id của B trả `404` hoặc `403` như SRS F2, F5, F7

---

### 3.6. UC-F18.6: Quản lý gói toàn chuỗi

- **Mã UC:** UC-F18.6
- **Tác nhân chính:** Chủ chuỗi
- **Mô tả ngắn gọn:** Chủ chuỗi tạo, sửa, ngừng bán gói toàn chuỗi (`packages.branch_id` rỗng), và gói riêng của một chi nhánh bất kỳ. Quản lý chi nhánh chỉ xem gói toàn chuỗi. Thay phần "v1 đến v3" của BR-F3-07.

#### A. Tiền điều kiện
- Chủ chuỗi đã đăng nhập.

#### B. Hậu điều kiện
- **Thành công:** thêm hoặc cập nhật dòng `packages`; ghi nhật ký giá như F3 (BR-F18-13). Gói đã bán không đổi (BR-F3-06).
- **Thất bại:** không đổi dữ liệu.

#### C. Luồng sự kiện chính
1. Chủ chuỗi mở màn danh mục gói của F3, bấm "Thêm gói", chọn phạm vi "Toàn chuỗi" hoặc một chi nhánh, nhập thông tin gói như UC tạo gói của F3.
2. Hệ thống kiểm định dạng và quy tắc gói như F3 (BR-F3-02 đến BR-F3-05), kiểm quyền (E2), kiểm chi nhánh được chọn còn `ACTIVE` (E5).
3. Hệ thống lưu gói với `branch_id` rỗng (toàn chuỗi) hoặc id chi nhánh, trả `201`.
4. Sửa, ngừng bán gói: như F3, nhưng chủ chuỗi làm được với mọi gói.

#### D. Luồng thay thế và ngoại lệ
- **A1 – Quản lý xem danh mục:** quản lý thấy gói chi nhánh mình và gói toàn chuỗi; gói toàn chuỗi có nhãn "Toàn chuỗi", không có nút sửa, ngừng bán.
- **E1 – 400:** như F3.
- **E2 – 403:** quản lý sửa, ngừng bán gói toàn chuỗi hoặc gói chi nhánh khác (BR-F3-07, giữ nguyên); lễ tân, huấn luyện viên, hội viên tạo, sửa gói.
- **E4 – 409:** mã gói trùng (như F3).
- **E5 – 422:** chủ chuỗi tạo gói cho chi nhánh `INACTIVE`: *"Chi nhánh đã ngừng hoạt động."*; chi nhánh không tồn tại trả `404`.

#### E. Quy tắc nghiệp vụ liên quan
- BR-F18-08, BR-F18-13; BR-F3-02 đến BR-F3-09 (F3).

#### G. Thiết kế giao diện và API liên quan

- API liên quan: `GET /api/v1/packages` (A1), `POST /api/v1/packages`, `PUT /api/v1/packages/{id}`, `PUT /api/v1/packages/{id}/deactivate` (chi tiết xem mục 7).

#### H. User story và tiêu chí chấp nhận

##### US-F18.6.1: Chủ chuỗi tạo gói dùng toàn chuỗi
- **User story:** Là **chủ chuỗi**, tôi muốn **tạo gói tập dùng được ở mọi chi nhánh**, để **hội viên hay di chuyển chỉ cần mua một gói**.
- **BR liên quan:** BR-F18-08, BR-F18-13
- **Version / Sprint:** v4 / Sprint 3
- **Issue:** Không có issue riêng (ADR 0015)
- **Tiêu chí chấp nhận:**
  - **AC-F18.6.1-01: Tạo gói toàn chuỗi** (BR-F18-08)
    - **Given** Chủ chuỗi đã đăng nhập
    - **When** Tạo gói TIME `TC-TIME-30`, 30 ngày, 900.000 đ, phạm vi "Toàn chuỗi"
    - **Then** Trả `201`, gói có `branchId = null`; lễ tân `CN01` và `CN02` đều thấy gói khi bán
  - **AC-F18.6.1-02: Tạo gói cho một chi nhánh** (BR-F18-08)
    - **Given** `CN02` `ACTIVE`; `CN03` `INACTIVE`
    - **When** Chủ chuỗi tạo gói cho `CN02`, rồi cho `CN03`
    - **Then** Lần đầu `201` với `branchId` của `CN02`, chỉ lễ tân `CN02` thấy; lần sau `422`
  - **AC-F18.6.1-03: Chủ chuỗi sửa giá, ngừng bán gói toàn chuỗi** (BR-F18-08, BR-F18-13)
    - **Given** Gói `TC-TIME-30` đã bán cho 2 hội viên, giá 900.000 đ
    - **When** Chủ chuỗi sửa giá thành 950.000 đ, rồi ngừng bán
    - **Then** Trả `200`; hai gói đã bán và hóa đơn cũ giữ 900.000 đ; nhật ký có dòng đổi giá với `branch_id` rỗng; gói không còn trong danh sách bán
  - **AC-F18.6.1-04: Quản lý không sửa gói toàn chuỗi** (BR-F18-08)
    - **Given** Quản lý `CN01`; gói `TC-TIME-30`
    - **When** Quản lý xem danh mục, rồi sửa, ngừng bán gói này
    - **Then** Danh mục có gói với nhãn toàn chuỗi; sửa và ngừng bán trả `403`
  - **AC-F18.6.1-05: Phân quyền tạo gói** (BR-F18-08)
    - **Given** Người gọi là lễ tân; hoặc không có token
    - **When** Tạo gói
    - **Then** Lần lượt trả `403`, `401`

---

### 3.7. UC-F18.7: Bán và dùng gói toàn chuỗi ở mọi chi nhánh

- **Mã UC:** UC-F18.7
- **Tác nhân chính:** Lễ tân (bán, check-in, đặt lớp hộ); Hội viên (tự đặt lớp, tự gửi yêu cầu mua qua cổng F7)
- **Mô tả ngắn gọn:** Lễ tân chi nhánh nào cũng bán được gói toàn chuỗi. Hội viên có gói toàn chuỗi check-in, đặt lớp được ở mọi chi nhánh đang hoạt động, kể cả chi nhánh không phải chi nhánh gốc.

#### A. Tiền điều kiện
- Gói toàn chuỗi `ACTIVE` trong danh mục (UC-F18.6). Chi nhánh nơi phục vụ ở `ACTIVE`.

#### B. Hậu điều kiện
- **Thành công (bán):** hóa đơn và gói như F3, F5; `memberships.branch_id` rỗng; `memberships.sold_branch_id` và `invoices.branch_id` = chi nhánh của lễ tân.
- **Thành công (check-in, đặt lớp):** lượt check-in, chỗ đặt ghi `branch_id` = chi nhánh nơi hội viên đến (như F4, F8).
- **Thất bại:** không đổi dữ liệu.

#### C. Luồng sự kiện chính (bán)
1. Lễ tân `CN02` mở màn bán gói, chọn hội viên chi nhánh mình, chọn gói toàn chuỗi.
2. Hệ thống kiểm gói dùng được tại `CN02` (BR-F18-09) và quy tắc một gói mỗi loại trong mỗi phạm vi (BR-F18-10).
3. Hệ thống lập hóa đơn chờ và gói `PENDING` như F3; thu tiền như F5.

#### C2. Luồng sự kiện chính (hội viên đến chi nhánh khác)
1. Hội viên có chi nhánh gốc `CN01`, có gói TIME toàn chuỗi `ACTIVE`, đến quầy `CN02`.
2. Lễ tân `CN02` nhập mã hội viên hoặc số điện thoại đầy đủ ở màn check-in.
3. Hệ thống tìm thấy hội viên vì hội viên có gói toàn chuỗi (BR-F18-07). Kết quả có họ tên, mã, ảnh đại diện và **chỉ** các gói toàn chuỗi.
4. Lễ tân bấm check-in. Hệ thống kiểm như F4 (giờ mở cửa của `CN02`, gói dùng được tại `CN02` theo BR-F18-11), ghi lượt check-in của `CN02`.

#### D. Luồng thay thế và ngoại lệ
- **A1 – Đặt lớp ở chi nhánh khác:** lễ tân `CN02` đặt chỗ hộ hội viên `CN01` vào buổi lớp của `CN02`; hoặc hội viên tự đặt trên cổng hội viên. Điều kiện như F8, với gói TIME `ACTIVE` dùng được tại `CN02` (BR-F18-11).
- **A2 – Gói SESSION toàn chuỗi check-in hai chi nhánh trong một ngày:** lượt sau không trừ thêm buổi (BR-F18-11).
- **A3 – Bán qua cổng hội viên (F7):** hội viên chọn gói toàn chuỗi; hóa đơn chờ thuộc chi nhánh gốc của hội viên như F7 hiện nay.
- **E2 – 403:** người gọi không đúng vai trò (như F3, F4, F8).
- **E3 – 404:** lễ tân `CN02` tìm hội viên `CN01` **không** có gói toàn chuỗi `ACTIVE` hoặc `FROZEN`; hoặc lễ tân `CN02` mở hồ sơ, bán gói cho hội viên `CN01` (kể cả khi hội viên có gói toàn chuỗi): *"Không tìm thấy thông tin hội viên trong hệ thống. Vui lòng kiểm tra lại mã hoặc số điện thoại."* (câu E2 của UC-F4.1 ở tìm kiếm check-in; các API hồ sơ/bán gói trả `404`/`403` theo SRS F2, F3).
- **E5 – 422:**
  - Bán gói riêng của chi nhánh khác (đã có trong mã): *"Gói tập này không áp dụng tại chi nhánh của bạn."*
  - Check-in khi hội viên chỉ có gói riêng của chi nhánh khác: như E "không có gói dùng được" của F4.

#### E. Quy tắc nghiệp vụ liên quan
- BR-F18-07, BR-F18-09, BR-F18-10, BR-F18-11 (mục 4); BR-F3-10, BR-F3-11.

#### G. Thiết kế giao diện và API liên quan

- API liên quan: `GET /api/v1/checkins/search-member`, `POST /api/v1/checkins`, `GET /api/v1/members/{id}/avatar` (C2); `POST /api/v1/class-sessions/{id}/bookings`, `GET /api/v1/class-bookings/{id}`, `PUT /api/v1/class-bookings/{id}/cancel` (A1); hàm nội bộ `BranchAccessService.canServeVisitingMemberAt(memberId, branchId)` cho check-in và ảnh đại diện, `canServeVisitingMember(memberId)` cho đặt lớp (chi tiết xem mục 7).

#### H. User story và tiêu chí chấp nhận

##### US-F18.7.1: Lễ tân bán gói toàn chuỗi
- **User story:** Là **lễ tân**, tôi muốn **bán gói toàn chuỗi ngay tại quầy chi nhánh mình**, để **hội viên mua một lần, tập ở mọi cơ sở**.
- **BR liên quan:** BR-F18-09, BR-F18-10
- **Version / Sprint:** v4 / Sprint 3
- **Issue:** Không có issue riêng (ADR 0015)
- **Tiêu chí chấp nhận:**
  - **AC-F18.7.1-01: Bán gói toàn chuỗi** (BR-F18-09)
    - **Given** Lễ tân `CN02`; hội viên chi nhánh gốc `CN02`; gói `TC-TIME-30`
    - **When** Lễ tân lập hóa đơn và thu tiền
    - **Then** Gói `ACTIVE` có `branchId = null`, `soldBranchId` = `CN02`; hóa đơn thuộc `CN02`
  - **AC-F18.7.1-02: Không bán gói riêng của chi nhánh khác** (BR-F18-09)
    - **Given** Gói `CN01-TIME-30` thuộc `CN01`
    - **When** Lễ tân `CN02` lập hóa đơn với gói này
    - **Then** Trả `422` *"Gói tập này không áp dụng tại chi nhánh của bạn."*
  - **AC-F18.7.1-03: Một gói mỗi loại trong mỗi phạm vi** (BR-F18-10)
    - **Given** Hội viên có gói TIME `ACTIVE` riêng của `CN02`
    - **When** Lễ tân bán thêm gói TIME toàn chuỗi
    - **Then** Bán được; sau khi thu tiền, gói toàn chuỗi `ACTIVE` song song với gói `CN02` (hai phạm vi khác nhau)
  - **AC-F18.7.1-04: Gia hạn gói toàn chuỗi** (BR-F18-10)
    - **Given** Hội viên đang có gói TIME toàn chuỗi `ACTIVE` đến 31/12
    - **When** Lễ tân bán thêm một gói TIME toàn chuỗi và thu tiền
    - **Then** Gói mới ở `UPCOMING`, bắt đầu 01/01 năm sau (BR-F3-11); không vi phạm `uq_one_active_per_type`

##### US-F18.7.2: Hội viên dùng gói toàn chuỗi ở chi nhánh khác
- **User story:** Là **hội viên có gói toàn chuỗi**, tôi muốn **check-in và đặt lớp ở chi nhánh không phải chi nhánh gốc**, để **tập ở cơ sở gần mình nhất hôm đó**.
- **BR liên quan:** BR-F18-07, BR-F18-11
- **Version / Sprint:** v4 / Sprint 3
- **Issue:** Không có issue riêng (ADR 0015)
- **Tiêu chí chấp nhận:**
  - **AC-F18.7.2-01: Lễ tân chi nhánh khác tìm thấy hội viên** (BR-F18-07)
    - **Given** Hội viên `HV000101` chi nhánh gốc `CN01`, có gói TIME toàn chuỗi `ACTIVE` và gói PT riêng của `CN01`
    - **When** Lễ tân `CN02` tìm theo mã `HV000101`, rồi theo số điện thoại đầy đủ
    - **Then** Cả hai lần trả hội viên kèm ảnh đại diện; danh sách gói chỉ có gói TIME toàn chuỗi, không có gói PT của `CN01`
  - **AC-F18.7.2-02: Check-in ở chi nhánh khác** (BR-F18-07, BR-F18-11)
    - **Given** Như AC-01, trong giờ mở cửa của `CN02`
    - **When** Lễ tân `CN02` check-in, rồi check-out
    - **Then** Trả `201`, lượt check-in có `branchId` = `CN02`, gói là gói toàn chuỗi; check-out thành công; danh sách check-in trong ngày của `CN02` có lượt này, của `CN01` thì không
  - **AC-F18.7.2-03: Không có gói toàn chuỗi thì không tìm thấy** (BR-F18-07)
    - **Given** Hội viên `HV000102` chi nhánh gốc `CN01`, chỉ có gói TIME riêng `CN01`; hoặc gói toàn chuỗi đã `EXPIRED`; hoặc chỉ có gói PT toàn chuỗi mà hôm nay không có buổi PT `BOOKED` tại `CN02`
    - **When** Lễ tân `CN02` tìm theo mã
    - **Then** Trả `404` *"Không tìm thấy thông tin hội viên trong hệ thống. Vui lòng kiểm tra lại mã hoặc số điện thoại."*
  - **AC-F18.7.2-04: Không mở rộng sang hồ sơ, bán gói** (BR-F18-07)
    - **Given** Như AC-01
    - **When** Lễ tân `CN02` xem chi tiết hồ sơ, sửa hồ sơ, xem danh sách gói (`GET /api/v1/memberships?memberId=`), lập hóa đơn cho `HV000101`
    - **Then** Mỗi lời gọi trả `404` (hoặc `403` theo SRS F2, F3); tìm kiếm theo tên một phần ở danh sách hội viên `CN02` không ra `HV000101`
  - **AC-F18.7.2-05: Gói SESSION toàn chuỗi trừ một buổi mỗi ngày** (BR-F18-11)
    - **Given** Hội viên có gói SESSION toàn chuỗi còn 5 buổi; sáng nay đã check-in ở `CN01` (còn 4)
    - **When** Chiều cùng ngày check-in ở `CN02`
    - **Then** Check-in thành công, gói vẫn còn 4 buổi, lượt `CN02` có `sessionDeducted = false`
  - **AC-F18.7.2-06: Đặt lớp ở chi nhánh khác** (BR-F18-07, BR-F18-11)
    - **Given** Hội viên `CN01` có gói TIME toàn chuỗi; buổi Yoga của `CN02` còn chỗ
    - **When** Hội viên tự đặt trên cổng; lần khác lễ tân `CN02` đặt hộ rồi hủy hộ
    - **Then** Cả hai cách đặt trả `201`; lễ tân hủy được; hội viên chỉ có gói TIME riêng `CN01` thì đặt buổi `CN02` bị từ chối như F8 (không có gói TIME dùng được)
  - **AC-F18.7.2-07: Gói toàn chuỗi đang bảo lưu** (BR-F18-07)
    - **Given** Gói TIME toàn chuỗi duy nhất của hội viên `CN01` đang `FROZEN`
    - **When** Lễ tân `CN02` tìm rồi check-in
    - **Then** Tìm thấy hội viên; check-in bị từ chối với câu "gói đang bảo lưu" của F4 (lễ tân biết lý do)
  - **AC-F18.7.2-08: Có cả gói riêng và gói toàn chuỗi cùng loại** (BR-F18-11)
    - **Given** Hội viên chi nhánh gốc `CN01` có gói SESSION riêng `CN01` còn 5 buổi, hết hạn 31/12, và gói SESSION toàn chuỗi còn 10 buổi, hết hạn 20/12
    - **When** Lễ tân `CN01` check-in ngày 05/12
    - **Then** Trừ gói toàn chuỗi (hết hạn sớm hơn) còn 9 buổi; gói riêng giữ 5 buổi
  - **AC-F18.7.2-09: Chỉ có gói PT toàn chuỗi, hôm nay có buổi PT ở chi nhánh khác** (BR-F18-07, BR-F4.8)
    - **Given** Hội viên chi nhánh gốc `CN01` chỉ có gói PT toàn chuỗi `ACTIVE`; hôm nay (giờ Việt Nam) có buổi PT `BOOKED` tại `CN02`; trong giờ mở cửa của `CN02`
    - **When** Lễ tân `CN02` tìm hội viên theo mã rồi check-in
    - **Then** Tìm thấy hội viên; check-in trả `201`, lượt check-in có `branchId` = `CN02` và gắn gói PT; số buổi còn lại của gói PT không đổi

---

### 3.8. UC-F18.8: Xem báo cáo toàn chuỗi

- **Mã UC:** UC-F18.8
- **Tác nhân chính:** Chủ chuỗi
- **Mô tả ngắn gọn:** Chủ chuỗi xem bốn báo cáo của F16 (theo gói, theo huấn luyện viên, theo lớp, tỷ lệ giữ chân) và xuất file, với phạm vi "Toàn chuỗi" là cộng mọi chi nhánh.

#### A. Tiền điều kiện
- Chủ chuỗi đã đăng nhập; F16 (S3-26, S3-27) đã gộp.

#### B. Hậu điều kiện
- **Thành công:** trả số liệu, file xuất có tiêu đề "Toàn chuỗi"; không đổi dữ liệu.
- **Thất bại:** không đổi dữ liệu.

#### C. Luồng sự kiện chính
1. Chủ chuỗi chọn "Toàn chuỗi" ở M-18b, mở M-16, chọn loại báo cáo và khoảng ngày.
2. Hệ thống kiểm định dạng như F16 (E1), kiểm quyền (E2).
3. Hệ thống tính như F16 nhưng trên mọi chi nhánh, kể cả `INACTIVE` (BR-F18-12).
4. Trả kết quả; chủ chuỗi xuất Excel hoặc PDF như F16.

#### D. Luồng thay thế và ngoại lệ
- **A1 – Chủ chuỗi chọn một chi nhánh:** như F16 hiện nay.
- **A2 – Quản lý gọi không có `branchId`:** như F16: luôn là chi nhánh của quản lý, không phải toàn chuỗi.
- **E1 – 400:** như F16 (khoảng ngày, định dạng).
- **E2 – 403:** lễ tân, huấn luyện viên, hội viên (như F16).

#### E. Quy tắc nghiệp vụ liên quan
- BR-F18-12 (mục 4); các BR của F16.

#### G. Thiết kế giao diện và API liên quan

- API liên quan: `GET /api/v1/reports/packages`, `GET /api/v1/reports/trainers`, `GET /api/v1/reports/classes`, `GET /api/v1/reports/retention`, `GET /api/v1/reports/{type}/export` (chủ chuỗi bỏ trống `branchId` để xem toàn chuỗi; chi tiết xem mục 7).

#### H. User story và tiêu chí chấp nhận

##### US-F18.8.1: Chủ chuỗi xem báo cáo cộng mọi chi nhánh
- **User story:** Là **chủ chuỗi**, tôi muốn **xem báo cáo cộng cho cả chuỗi**, để **biết tổng doanh thu và hiệu quả mà không phải cộng tay từng chi nhánh**.
- **BR liên quan:** BR-F18-12
- **Version / Sprint:** v4 / Sprint 3
- **Issue:** Không có issue riêng (ADR 0015)
- **Tiêu chí chấp nhận:**
  - **AC-F18.8.1-01: Doanh thu toàn chuỗi bằng tổng các chi nhánh** (BR-F18-12)
    - **Given** Trong tháng 11: `CN01` có doanh thu gói 10.000.000 đ, `CN02` 4.000.000 đ, `CN03` (`INACTIVE`) 1.000.000 đ, kể cả hóa đơn khách lẻ
    - **When** Chủ chuỗi xem báo cáo theo gói, không gửi `branchId`
    - **Then** Tổng là 15.000.000 đ; bằng tổng ba lần xem từng chi nhánh
  - **AC-F18.8.1-02: Gói toàn chuỗi tính theo chi nhánh bán** (BR-F18-12)
    - **Given** Gói `TC-TIME-30` bán một lần ở `CN01`, một lần ở `CN02`
    - **When** Chủ chuỗi xem báo cáo theo gói cho `CN01`, `CN02`, toàn chuỗi
    - **Then** Mỗi chi nhánh có 1 lượt bán; toàn chuỗi có 2; không lượt nào bị đếm hai lần
  - **AC-F18.8.1-03: Gói đếm một lần trong tỷ lệ giữ chân** (BR-F18-12)
    - **Given** Trong kỳ: gói TIME bán ở `CN01` hết hạn, hội viên gia hạn bằng gói TIME toàn chuỗi mua ở `CN02` sau 10 ngày; một gói SESSION bán ở `CN02` hết hạn, chưa gia hạn
    - **When** Chủ chuỗi xem tỷ lệ giữ chân toàn chuỗi
    - **Then** Mẫu số 2 gói, tử số 1 gói (gói `CN01` tính là đã gia hạn dù gói mới bán ở chi nhánh khác, như BR-F16-09); mẫu số bằng tổng mẫu số của `CN01` và `CN02`
  - **AC-F18.8.1-04: Xuất file toàn chuỗi** (BR-F18-12)
    - **Given** Như AC-01
    - **When** Chủ chuỗi xuất Excel
    - **Then** File có tiêu đề phạm vi "Toàn chuỗi" và cùng số với màn hình
  - **AC-F18.8.1-05: Quản lý không xem được toàn chuỗi** (BR-F18-12)
    - **Given** Quản lý `CN01`
    - **When** Gọi báo cáo không có `branchId`, rồi với `branchId` của `CN02`
    - **Then** Cả hai lần chỉ trả số liệu `CN01`

---

## 4. Quy tắc áp dụng chung

- **BR-F18-01 (Thông tin chi nhánh):** Chỉ chủ chuỗi thêm, sửa chi nhánh. `code` bắt buộc, duy nhất trên mọi chi nhánh (kể cả đã ngừng), dạng `^[A-Z0-9]{2,20}$`, **không đổi** sau khi tạo. `name` bắt buộc, tối đa 255 ký tự. `open_time`, `close_time` bắt buộc, `close_time > open_time` (không có khung qua nửa đêm, như F4). `capacity` rỗng hoặc lớn hơn 0. `phone` rỗng hoặc đúng định dạng số điện thoại của nhóm. Giờ mới áp dụng ngay cho check-in; lịch đã xếp không tự đổi. ([ERD `branches`](../../design/erd/erd-v2.dbml), bản chốt phạm vi dòng 30)
- **BR-F18-02 (Ngừng chi nhánh):** Không xóa chi nhánh; ngừng là `status = INACTIVE` (quy tắc mã số 8). Ngừng được kể cả khi còn việc dở. Trước khi ngừng, hệ thống cho biết năm con số: nhân viên đang hoạt động; gói riêng của chi nhánh ở `PENDING`, `UPCOMING`, `ACTIVE`, `FROZEN`; buổi lớp chưa bắt đầu còn chỗ `BOOKED`; buổi PT chưa bắt đầu ở `BOOKED`; hóa đơn `PENDING` (trưởng nhóm chốt 02/12). **Ngoại lệ:** chi nhánh mặc định `CN01` không ngừng được, vì hội viên tự đăng ký được gắn vào chi nhánh này (bản chốt phạm vi dòng 73).
- **BR-F18-03 (Hậu quả của chi nhánh ngừng):** Nhân viên của chi nhánh `INACTIVE` bị từ chối mọi API nghiệp vụ (`403`, đã có trong `StaffService`), nên chi nhánh đó không check-in, không bán, không thu tiền. Trang công khai và cổng hội viên không cho đặt lớp mới ở chi nhánh `INACTIVE` (đã có trong F8); cổng hội viên cũng không nhận yêu cầu mua hoặc gia hạn khi chi nhánh gốc của hội viên đã ngừng (`422`, AC-F7.4.1-10). Gói, lịch, hóa đơn đã có **không tự đổi trạng thái**; tác vụ nền (hết hạn gói, hủy hóa đơn quá hạn F7) vẫn chạy bình thường. Chủ chuỗi vẫn xem, lọc được chi nhánh `INACTIVE` ở báo cáo, hóa đơn, nhật ký, và **chỉ chủ chuỗi** được sửa dữ liệu tại chi nhánh đã ngừng để dọn dẹp (kho F12, gói F3, thiết bị F11, khuyến mãi F14, lớp F8); riêng **tạo gói tập mới (F3)**, **tạo thiết bị mới (F11)** và **tạo mã khuyến mãi mới (F14)** ở chi nhánh `INACTIVE` vẫn bị chặn (`422`). Mở lại thì mọi thứ dùng lại như cũ.
- **BR-F18-04 (Phạm vi của nhân viên):** Quản lý, lễ tân, huấn luyện viên chỉ đọc, ghi dữ liệu có chi nhánh (theo BR-F18-06) bằng `staff.branch_id` của mình (quy tắc mã số 12). Tham số `branchId` nhân viên gửi bị bỏ qua, không báo lỗi (cùng quy ước F11–F17, **ngoại lệ F13**: quản lý gửi `branchId` khác chi nhánh của mình thì trả `403`). Đọc, ghi theo id một bản ghi ngoài phạm vi thì trả `404` hoặc `403` đúng như SRS của chức năng đó, **không bao giờ** `2xx`. Ngoại lệ duy nhất là BR-F18-07. Hội viên chỉ đọc dữ liệu của chính mình. (S3)
- **BR-F18-05 (Phạm vi của chủ chuỗi):** Chủ chuỗi đọc được mọi chi nhánh. API danh sách nhận `branchId` không bắt buộc: có thì lọc theo chi nhánh đó; không có thì lấy mọi chi nhánh, **trừ** API chỉ có nghĩa trong một chi nhánh (dashboard F6, kho F12, ca làm và lương F13): các API này trả `400` khi thiếu, như SRS từng chức năng. `branchId` không tồn tại trả `404`. Chủ chuỗi chỉ làm thao tác ghi mà SRS của chức năng cho phép (ví dụ hủy hóa đơn F5, đổi giờ buổi lớp F8, thêm thiết bị F11 kèm `branchId`); chủ chuỗi **không** làm thao tác tại quầy vì không có hồ sơ nhân viên (bản chốt phạm vi dòng 30). Riêng tạo hồ sơ hội viên, F2 đang cho chủ chuỗi tạo và luôn gắn `CN01`; F18 giữ nguyên hành vi này (ghi vào vấn đề cần quyết 02/12).
- **BR-F18-06 (Chi nhánh của dữ liệu):** Bảng gốc dùng cột `branch_id` của nó (`checkins`, `class_sessions`, `pt_sessions`, `invoices`, `equipment`, `inventories`, `promotions`, `shifts`, `payrolls`…). Bảng con lấy qua bảng cha (`class_bookings` qua `class_sessions`, `payments` qua `invoices`). Hồ sơ hội viên theo `members.home_branch_id`. Gói riêng theo `memberships.branch_id`. **Gói toàn chuỗi** (`memberships.branch_id` rỗng) thuộc chi nhánh gốc của hội viên, giống BR-F15-12, dashboard F6 và thông báo F10 đang làm. Dữ liệu toàn chuỗi khác (`packages`, `promotions` có `branch_id` rỗng; danh mục sản phẩm F12) mọi nhân viên **đọc** được, chỉ chủ chuỗi sửa.
- **BR-F18-07 (Hội viên đến chi nhánh khác):** Nhân viên chi nhánh X được phục vụ hội viên có chi nhánh gốc khác X trong hai trường hợp:
  1. Hội viên có ít nhất một gói toàn chuỗi loại `TIME` hoặc `SESSION` ở `ACTIVE` hoặc `FROZEN`: nhân viên X được tìm hội viên ở màn check-in theo mã hội viên hoặc số điện thoại **đầy đủ** (không tìm theo tên); xem ảnh đại diện để nhận diện; check-in, check-out tại X; lễ tân đặt, hủy chỗ lớp tại X cho hội viên.
  2. Hội viên chỉ có gói `PT` toàn chuỗi `ACTIVE` và **hôm nay (giờ Việt Nam) có buổi PT `BOOKED` tại chính chi nhánh X** (khớp ngoại lệ BR-F4.8): nhân viên X chỉ được tìm hội viên ở màn check-in, xem ảnh đại diện để nhận diện và check-in, check-out tại X (check-in gắn gói PT, không trừ buổi); ngày khác, buổi đã hủy hoặc buổi ở chi nhánh khác vẫn trả `404`, và không được đặt lớp nhóm.
  Kết quả tìm ở cả hai trường hợp chỉ hiện các gói toàn chuỗi. Mọi việc khác (xem, sửa hồ sơ, chỉ số cơ thể, bán gói, bảo lưu, xem hóa đơn) vẫn theo BR-F18-04. (Bản chốt phạm vi dòng 93, 106; trưởng nhóm chốt 02/12 và cập nhật 20/12 cho gói PT toàn chuỗi)
- **BR-F18-08 (Gói toàn chuỗi):** Gói toàn chuỗi có `packages.branch_id` rỗng. Chỉ chủ chuỗi tạo, sửa, ngừng bán gói toàn chuỗi; chủ chuỗi tạo gói cho bất kỳ chi nhánh `ACTIVE` nào (tạo gói mới ở chi nhánh `INACTIVE` bị chặn `422`), còn sửa và ngừng bán gói hiện có thì làm được cả ở chi nhánh đã ngừng để dọn dẹp (BR-F18-03). Quản lý giữ nguyên BR-F3-07 (chỉ gói chi nhánh mình; gói toàn chuỗi chỉ xem). Thay câu "từ v1 đến v3 không ai sửa gói toàn chuỗi qua API" của BR-F3-07.
- **BR-F18-09 (Bán gói):** Lễ tân chi nhánh X bán được gói của X và gói toàn chuỗi `ACTIVE`; gói của chi nhánh khác bị từ chối `422` (đã có trong mã). `memberships.branch_id` chép từ `packages.branch_id`; `memberships.sold_branch_id` và `invoices.branch_id` là X. Bán qua cổng hội viên F7 thì X là chi nhánh gốc của hội viên. Giá vẫn tính ở server (S7).
- **BR-F18-10 (Một gói mỗi loại trong mỗi phạm vi):** Mỗi hội viên, mỗi loại gói, tối đa một gói `ACTIVE` hoặc `FROZEN` trong mỗi phạm vi. Mỗi chi nhánh là một phạm vi; "toàn chuỗi" là một phạm vi riêng. Thực thi bằng `uq_one_active_per_type` (`NULLS NOT DISTINCT`), nên hai gói toàn chuỗi cùng loại cũng bị chặn. Gia hạn nối tiếp (`UPCOMING`) chỉ xếp sau gói cùng loại, **cùng phạm vi**. (Bản chốt phạm vi dòng 81, BR-F3-10)
- **BR-F18-11 (Dùng gói tại chi nhánh X):** Gói dùng được tại X khi `memberships.branch_id` = X hoặc rỗng, và X đang `ACTIVE`. Check-in, đặt lớp, đặt buổi PT đều theo quy tắc này. Gói SESSION toàn chuỗi trừ tối đa **một** buổi mỗi ngày Việt Nam, dù hội viên check-in ở nhiều chi nhánh. Có nhiều gói cùng loại dùng được tại X thì chọn như mã hiện tại: gói hết hạn sớm hơn trước, không ưu tiên theo phạm vi (chốt 02/12). Không giới hạn số lượt dùng ở chi nhánh khác (giả định A4).
- **BR-F18-12 (Báo cáo toàn chuỗi):** Ở bốn API báo cáo F16 và API xuất file, chủ chuỗi không gửi `branchId` thì phạm vi là toàn chuỗi: cộng mọi chi nhánh, kể cả `INACTIVE`. Doanh thu tính theo `invoices.branch_id` (chi nhánh bán), nên gói toàn chuỗi tính cho chi nhánh đã bán. Hóa đơn khách lẻ vẫn tính (`LEFT JOIN members`). Tỷ lệ giữ chân giữ công thức BR-F16-09 (đếm theo gói, gói xét lấy mọi `sold_branch_id`), nên mẫu số toàn chuỗi bằng tổng mẫu số các chi nhánh. File xuất ghi phạm vi "Toàn chuỗi" ở chỗ tên chi nhánh (BR-F16-11). Quản lý không có phạm vi toàn chuỗi. Dạng phản hồi và file xuất giữ như F16, chỉ thêm trường `scope`; không có bảng so sánh giữa chi nhánh. Thay câu "chủ chuỗi bắt buộc gửi `branchId`" của BR-F16-01.
- **BR-F18-13 (Nhật ký):** Thêm, sửa, ngừng, mở lại chi nhánh và tạo, sửa giá, ngừng bán gói toàn chuỗi ghi qua `AuditLogService.record(...)` trong cùng giao dịch (BR-F17-04 c). Dòng nhật ký về chi nhánh có `branch_id` = id chi nhánh đó. Dòng về gói toàn chuỗi có `branch_id` rỗng, nên chỉ chủ chuỗi thấy (F17).
- **BR-F18-14 (Ô chọn chi nhánh M-18b):** Chỉ chủ chuỗi có ô chọn. Lựa chọn: "Toàn chuỗi" và từng chi nhánh (chi nhánh `INACTIVE` có nhãn). Mặc định "Toàn chuỗi". Lựa chọn được nhớ trên trình duyệt, xóa khi đăng xuất. Trang cần đúng một chi nhánh mà đang chọn "Toàn chuỗi" thì không gọi API, hiện lời nhắc. Nhân viên thấy tên chi nhánh mình, không chọn được. Ô chọn chỉ là trải nghiệm; backend vẫn kiểm theo BR-F18-04, BR-F18-05 (quy tắc mã số 2).
- **Yêu cầu phi chức năng:**
  - Hiệu năng (NF1): danh sách chi nhánh, tìm hội viên ở chi nhánh khác dưới 2 giây với 10.000 hội viên; báo cáo toàn chuỗi cùng mức của F16.
  - Đồng thời (NF6): hai lần ngừng, mở lại cùng một chi nhánh cùng lúc chỉ đổi trạng thái một lần, lần sau nhận `422`; thêm hai chi nhánh cùng mã cùng lúc thì một lần `201`, một lần `409`.
  - Bảo mật (S3): mọi API kiểm vai trò và chi nhánh ở backend; S3-55 kiểm trên mọi API.

---

## 5. Bảng dữ liệu liên quan

Nguồn: `erd-v2.dbml`, migration `V2_01`, `V3_04` (`packages`), `V3_05` (`memberships`), `V7_01` (`staff`). **Không có migration mới** (research R1).

### 5.1. Bảng và cột

#### `branches` (V2_01) – F18 ghi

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

#### Cột của bảng khác F18 dùng (không đổi cấu trúc)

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

### 5.2. Trạng thái chi nhánh

```text
ACTIVE --(chủ chuỗi ngừng; không áp dụng CN01)--> INACTIVE
INACTIVE --(chủ chuỗi mở lại)--> ACTIVE
```

Ngừng không đổi trạng thái của bất kỳ bảng nào khác (BR-F18-03).

### 5.3. Năm con số việc dở (research R4)

| Con số | Bảng | Điều kiện |
| --- | --- | --- |
| `activeStaff` | `staff` JOIN `users` | `staff.branch_id = :id`, `staff.status = 'ACTIVE'`, `users.status = 'ACTIVE'` |
| `openMemberships` | `memberships` | `branch_id = :id`, `status IN ('PENDING','UPCOMING','ACTIVE','FROZEN')` |
| `upcomingClassSessions` | `class_sessions` JOIN `class_bookings` | `class_sessions.branch_id = :id`, `start_at > now()`, `status <> 'CANCELLED'`, có `class_bookings.status = 'BOOKED'` (đếm buổi, không đếm chỗ) |
| `upcomingPtSessions` | `pt_sessions` | `branch_id = :id`, `start_at > now()`, `status = 'BOOKED'` |
| `pendingInvoices` | `invoices` | `branch_id = :id`, `status = 'PENDING'` |

### 5.4. Kiểm thử ràng buộc

| Ràng buộc | Cách kiểm | AC |
| --- | --- | --- |
| `uq_branches_code` | Thêm trùng mã, kể cả mã của chi nhánh `INACTIVE` → `409` | AC-F18.2.1-02 |
| `ck_branches_open_close_time`, `ck_branches_capacity` | Kiểm ở DTO trước (400); kiểm thử biên | AC-F18.2.1-03 |
| `uq_one_active_per_type` với `branch_id` rỗng | Gói riêng và gói toàn chuỗi cùng loại cùng `ACTIVE` được; hai gói toàn chuỗi cùng loại thì gói sau `UPCOMING` | AC-F18.7.1-03, -04 |

---

## 6. Tích hợp với chức năng liên quan

| Chức năng | Thay đổi | Người giữ mã | Việc |
| --- | --- | --- | --- |
| F3 gói tập | Chủ chuỗi tạo, sửa, ngừng bán gói toàn chuỗi và gói mọi chi nhánh (BR-F18-08); danh mục của quản lý có nhãn toàn chuỗi | Thái Hùng Lân (API); Nguyễn Anh Tú (trang danh mục gói, do Anh Tú viết) | S3-25 (API), S3-42 (giao diện) |
| F3, F5 bán gói, thu tiền | Kiểm lại BR-F18-09, BR-F18-10 bằng kiểm thử (mã đã có) | Thái Hùng Lân | S3-25 |
| F4 check-in | Tìm và check-in hội viên chi nhánh khác có gói toàn chuỗi (BR-F18-07); kết quả tìm chỉ có gói toàn chuỗi | Lê Phước Minh Quân (`CheckinService`); hàm phạm vi hồ sơ của Bùi Trần Đức Việt (`MemberService`) | Issue cho người giữ mã (xem `tasks.md`) |
| F2 ảnh đại diện, danh sách hội viên | Lễ tân chi nhánh X xem ảnh hội viên đến chi nhánh khác (BR-F18-07); danh sách hội viên nhận `branchId` không bắt buộc cho chủ chuỗi (BR-F18-05, AC-F18.5.1-03) | Bùi Trần Đức Việt | Gộp vào issue F4 ở trên |
| F8 đặt lớp | Lễ tân X đặt, hủy chỗ hộ hội viên chi nhánh khác có gói toàn chuỗi (BR-F18-07) | Phạm Gia Bảo | Issue cho người giữ mã |
| F16 báo cáo | Chủ chuỗi bỏ trống `branchId` = toàn chuỗi (BR-F18-12) | Lê Phước Minh Quân | S3-28 |
| F1 tự đăng ký | Không đổi: vẫn gắn `CN01`; `CN01` không ngừng được (BR-F18-02) | — | — |
| F6, F11–F15, F17, F19 | Áp dụng BR-F18-03, BR-F18-04, BR-F18-05 (chủ chuỗi dọn dẹp dữ liệu chi nhánh `INACTIVE`, trừ tạo mới gói, thiết bị, mã khuyến mãi); S3-55 kiểm lại toàn bộ | — | S3-55 |
| Giao diện mọi trang của chủ chuỗi | Đọc chi nhánh đang chọn qua hook của M-18b | Nguyễn Anh Tú (hook, M-16, F11, F14); chủ từng trang đổi dần | S3-42 |

---

## 7. API

Mọi API có `Authorization: Bearer <access_token>`, lỗi trả `ProblemDetail` tiếng Việt.

Vai trò viết tắt: CC = Chủ chuỗi, QL = Quản lý chi nhánh, LT = Lễ tân, HLV = Huấn luyện viên, HV = Hội viên.

| # | Phương thức và đường dẫn | Vai trò | UC | Việc |
| --- | --- | --- | --- | --- |
| 1 | `GET /api/v1/branches` | CC; QL, LT, HLV (chỉ chi nhánh mình) | UC-F18.1, UC-F18.4 | S3-30 |
| 2 | `GET /api/v1/branches/{id}` | CC; QL, LT, HLV (chỉ chi nhánh mình) | UC-F18.1 | S3-30 |
| 3 | `POST /api/v1/branches` | CC | UC-F18.2 | S3-30 |
| 4 | `PUT /api/v1/branches/{id}` | CC | UC-F18.2 | S3-30 |
| 5 | `GET /api/v1/branches/{id}/open-items` | CC | UC-F18.3 | S3-30 |
| 6 | `PUT /api/v1/branches/{id}/deactivate` | CC | UC-F18.3 | S3-30 |
| 7 | `PUT /api/v1/branches/{id}/activate` | CC | UC-F18.3 A1 | S3-30 |
| — | `GET /api/v1/packages` (có sẵn, F3; thêm `branchId` cho CC) | CC, QL, LT | UC-F18.6 A1 | S3-25 |
| — | `POST /api/v1/packages` (có sẵn, F3; mở cho CC, thêm `branchId`) | CC, QL | UC-F18.6 | S3-25 |
| — | `PUT /api/v1/packages/{id}`, `PUT /api/v1/packages/{id}/deactivate` (có sẵn, F3; mở cho CC) | CC, QL | UC-F18.6 | S3-25 |
| — | `GET /api/v1/checkins/search-member`, `POST /api/v1/checkins` (có sẵn, F4; nhận hội viên chi nhánh khác) | LT, QL | UC-F18.7 C2 | Issue F4 |
| — | `GET /api/v1/members/{id}/avatar` (có sẵn, F2; nhận hội viên chi nhánh khác) | LT, QL | UC-F18.7 C2 | Issue F4 (phần F2) |
| — | `GET /api/v1/members` (có sẵn, F2; thêm `branchId` không bắt buộc cho CC) | CC, QL, LT | UC-F18.5 (AC-F18.5.1-03) | Issue F4 (phần F2) |
| — | `POST /api/v1/class-sessions/{id}/bookings`, `GET /api/v1/class-bookings/{id}`, `PUT /api/v1/class-bookings/{id}/cancel` (có sẵn, F8; LT phục vụ hội viên chi nhánh khác) | LT, HV | UC-F18.7 A1 | Issue F8 |
| — | `GET /api/v1/reports/{packages,trainers,classes,retention}`, `GET /api/v1/reports/{type}/export` (F16; CC bỏ trống `branchId` = toàn chuỗi) | CC, QL | UC-F18.8 | S3-28 |

### 7.1. Danh sách chi nhánh

`GET /api/v1/branches?status=ACTIVE`

- `status` (không bắt buộc, `ACTIVE` hoặc `INACTIVE`): chỉ CC dùng; nhân viên gửi thì bị bỏ qua.
- Không phân trang (chuỗi ít chi nhánh). Sắp theo `code`.

`200 OK`

```json
[
  {
    "id": 1, "code": "CN01", "name": "Chi nhánh Bách Khoa", "address": "Số 1 Đại Cồ Việt, Hai Bà Trưng, Hà Nội",
    "phone": "0900000001", "openTime": "05:30", "closeTime": "22:00", "capacity": 200,
    "status": "ACTIVE", "isDefault": true,
    "createdAt": "2026-11-01T00:00:00Z", "updatedAt": "2026-11-01T00:00:00Z"
  },
  {
    "id": 2, "code": "CN02", "name": "Chi nhánh Cầu Giấy", "address": null, "phone": null,
    "openTime": "06:00", "closeTime": "22:00", "capacity": null,
    "status": "INACTIVE", "isDefault": false,
    "createdAt": "2026-12-05T02:00:00Z", "updatedAt": "2026-12-06T09:00:00Z"
  }
]
```

Nhân viên nhận mảng một phần tử. Lỗi: `400` (`status` sai), `401`, `403` (HV; nhân viên của chi nhánh `INACTIVE`).

### 7.2. Chi tiết chi nhánh

`GET /api/v1/branches/{id}` → `200 OK`, một phần tử như mục 7.1.

Lỗi: `401`, `403`, `404` *"Không tìm thấy chi nhánh."* (không tồn tại; nhân viên xem chi nhánh khác).

### 7.3. Thêm chi nhánh

`POST /api/v1/branches`

```json
{ "code": "CN02", "name": "Chi nhánh Cầu Giấy", "address": "12 Xuân Thủy, Cầu Giấy, Hà Nội",
  "phone": "0912345678", "openTime": "06:00", "closeTime": "22:00", "capacity": 150 }
```

| Trường | Bắt buộc | Kiểm tra | Thông báo khi sai |
| --- | --- | --- | --- |
| `code` | Có | `^[A-Z0-9]{2,20}$` | *"Mã chi nhánh gồm 2–20 chữ in hoa hoặc số."* |
| `name` | Có | 1–255 ký tự sau khi bỏ khoảng trắng hai đầu | *"Tên chi nhánh không được để trống."* / *"Tên chi nhánh tối đa 255 ký tự."* |
| `address` | Không | tối đa 255 ký tự | *"Địa chỉ tối đa 255 ký tự."* |
| `phone` | Không | `@ValidPhone` | Câu của `@ValidPhone` |
| `openTime`, `closeTime` | Có | `HH:mm`; `closeTime > openTime` | *"Giờ đóng cửa phải sau giờ mở cửa."* |
| `capacity` | Không | số nguyên > 0 | *"Sức chứa phải lớn hơn 0."* |

`201 Created`: phần tử như mục 7.1, `status = "ACTIVE"`. Ghi nhật ký `CREATE` `branches`.

Lỗi: `400`, `401`, `403`, `409` *"Mã chi nhánh 'CN02' đã tồn tại."*

### 7.4. Sửa chi nhánh

`PUT /api/v1/branches/{id}` – body như mục 7.3, gửi đủ các trường sửa được (thay toàn bộ). `code` có trong body thì bị bỏ qua.

`200 OK`: phần tử như mục 7.1. Ghi nhật ký `UPDATE` với các trường đổi (BR-F18-13). Không đổi gì thì không ghi nhật ký (BR-F17).

Lỗi: `400`, `401`, `403`, `404`.

### 7.5. Việc dở trước khi ngừng

`GET /api/v1/branches/{id}/open-items`

`200 OK`

```json
{ "branchId": 2, "activeStaff": 3, "openMemberships": 3, "upcomingClassSessions": 1,
  "upcomingPtSessions": 0, "pendingInvoices": 1 }
```

Cách đếm: mục 5.3. Gọi được cho chi nhánh `INACTIVE` (để xem lại). Lỗi: `401`, `403`, `404`.

### 7.6. Ngừng hoạt động

`PUT /api/v1/branches/{id}/deactivate` – không có body.

`200 OK`: phần tử như mục 7.1, `status = "INACTIVE"`. Ghi nhật ký `UPDATE` trường `status`.

| Mã | Khi nào | Thông báo |
| --- | --- | --- |
| `401`, `403` | Chưa đăng nhập; không phải CC | |
| `404` | Không có chi nhánh | *"Không tìm thấy chi nhánh."* |
| `422` | `code = CN01` | *"Không thể ngừng chi nhánh mặc định, vì hội viên tự đăng ký được gắn vào chi nhánh này."* |
| `422` | Đã `INACTIVE` | *"Chi nhánh đã ngừng hoạt động."* |

### 7.7. Mở lại

`PUT /api/v1/branches/{id}/activate` – không có body. `200 OK` như mục 7.1, `status = "ACTIVE"`.

Lỗi: `401`, `403`, `404`, `422` *"Chi nhánh đang hoạt động."*

### 7.8. Danh mục gói: phần đổi cho chủ chuỗi (S3-25)

`POST /api/v1/packages` – thêm trường `branchId` vào body của F3:

```json
{ "code": "TC-TIME-30", "name": "Toàn chuỗi 30 ngày", "type": "TIME", "durationDays": 30,
  "sessionCount": null, "price": 900000, "description": null, "branchId": null }
```

- CC: `branchId` rỗng = gói toàn chuỗi; có giá trị thì chi nhánh phải tồn tại (`404`) và `ACTIVE` (`422` *"Chi nhánh đã ngừng hoạt động."*).
- QL: `branchId` bị bỏ qua, luôn là chi nhánh mình (BR-F18-04; SRS F3 AC-F3.2.1-04 sửa theo).

`PUT /api/v1/packages/{id}`, `PUT /api/v1/packages/{id}/deactivate`: CC làm được với mọi gói; QL giữ BR-F3-07 (`403` với gói toàn chuỗi, gói chi nhánh khác). Không đổi được `branchId` của gói đã tạo (như `code`, `type`).

`GET /api/v1/packages?branchId=2`: CC lọc gói của chi nhánh 2 **và** gói toàn chuỗi; không gửi thì mọi gói (như hiện nay). QL, LT gửi thì bị bỏ qua. Phần tử đã có `branchId` (rỗng = toàn chuỗi); giao diện hiện nhãn "Toàn chuỗi".

### 7.9. Check-in hội viên chi nhánh khác (issue F4, F2)

Không đổi đường dẫn, body, phản hồi. Đổi điều kiện phạm vi (research R5):

- `GET /api/v1/checkins/search-member?keyword=HV000101`: tìm thấy khi hội viên có `home_branch_id` = chi nhánh nhân viên, **hoặc** `BranchAccessService.canServeVisitingMemberAt(memberId, branchId)` với `branchId` là chi nhánh nhân viên. Với hội viên chi nhánh khác, `memberships` chỉ gồm gói có `branchId = null`.
- `POST /api/v1/checkins`: cùng điều kiện; gói dùng được theo `findUsable` (có sẵn).
- `GET /api/v1/members/{id}/avatar`: LT, QL được xem ảnh của hội viên thỏa điều kiện trên.
- Không thỏa: `404` *"Không tìm thấy thông tin hội viên trong hệ thống. Vui lòng kiểm tra lại mã hoặc số điện thoại."* (ở tra cứu/check-in) hoặc *"Không tìm thấy hội viên."* (ở ảnh đại diện F2).
- `GET /api/v1/members?branchId=2`: CC lọc theo `members.home_branch_id`; không gửi thì mọi chi nhánh (như hiện nay); `branchId` không tồn tại trả `404`. QL, LT gửi thì bị bỏ qua (BR-F18-04, BR-F18-05).

### 7.10. Đặt lớp cho hội viên chi nhánh khác (issue F8)

`POST /api/v1/class-sessions/{id}/bookings`, `GET /api/v1/class-bookings/{id}`, `PUT /api/v1/class-bookings/{id}/cancel` với LT: cho phép khi chi nhánh của LT = chi nhánh buổi học **và** (hội viên thuộc chi nhánh đó **hoặc** `canServeVisitingMember`). Không thỏa: `403` như F8 hiện nay. HV tự đặt: không đổi.

### 7.11. Báo cáo toàn chuỗi (S3-28)

Bốn API xem và API xuất của F16 không đổi tham số. Đổi ý nghĩa với CC:

| `branchId` | Trước (F16) | Sau (F18) |
| --- | --- | --- |
| Có | Chi nhánh đó | Không đổi |
| Không có | `400` *"Chủ chuỗi cần chọn chi nhánh để xem báo cáo."* | Toàn chuỗi (mọi chi nhánh, kể cả `INACTIVE`) |

Phản hồi thêm trường `scope`: `"BRANCH"` hoặc `"CHAIN"`, và `branch` rỗng khi `scope = "CHAIN"`. File xuất ghi "Toàn chuỗi" ở chỗ tên chi nhánh. QL: không đổi.

### 7.12. Hàm nội bộ dùng chung (không phải API)

```java
// feature/branch/service/BranchAccessService.java (S3-30)
/** true khi hội viên có gói toàn chuỗi TIME hoặc SESSION ở ACTIVE hoặc FROZEN (BR-F18-07). */
public boolean canServeVisitingMember(Long memberId)

/**
 * true khi canServeVisitingMember(memberId), hoặc hôm nay (giờ Việt Nam) hội viên có buổi PT BOOKED tại branchId
 * bằng gói PT ACTIVE dùng được ở chi nhánh đó (BR-F18-07, BR-F4.8).
 */
public boolean canServeVisitingMemberAt(Long memberId, Long branchId)
```

`CheckinService` (F4) và `MemberService` (F2, ảnh đại diện) gọi `canServeVisitingMemberAt`; `ClassBookingService` (F8) gọi `canServeVisitingMember`, vì gói PT không đặt được lớp nhóm. Gộp trước các issue đó.

---

## 8. Quyết định và giả định

### 8.1. Làm rõ yêu cầu (Clarifications)

#### Session 2026-12-02 (specify)

- Q: Lễ tân chi nhánh B được làm gì với hội viên có chi nhánh gốc A nhưng có gói toàn chuỗi? → A: Chỉ tìm (theo mã hội viên hoặc số điện thoại đầy đủ), xem ảnh để nhận diện, check-in, check-out, đặt và hủy chỗ lớp tại chi nhánh B. Không xem, không sửa hồ sơ, không bán gói (BR-F18-07).
- Q: Chi nhánh còn việc dở (nhân viên, gói, lịch, hóa đơn chờ) có được ngừng hoạt động không? → A: Được. Hệ thống chỉ hiện số việc dở để chủ chuỗi xác nhận, không chặn (BR-F18-02).
- Q: F18 có làm việc chuyển nhân viên sang chi nhánh khác không? → A: Không. Nhân viên chi nhánh mới lấy từ dữ liệu mẫu.

#### Session 2026-12-02 (clarify)

- Q: Hội viên có cả gói SESSION riêng của chi nhánh và gói SESSION toàn chuỗi cùng dùng được thì check-in trừ gói nào? → A: Giữ như mã hiện tại: gói hết hạn sớm hơn trước, không ưu tiên theo phạm vi (BR-F18-11, AC-F18.7.2-08).
- Q: Bảng giá công khai cho khách có cho chọn chi nhánh để xem gói riêng của chi nhánh khác `CN01` không? → A: Không. Giữ như F3: gói `CN01` và gói toàn chuỗi, khớp với tự đăng ký gắn `CN01` (mục 1 "Ngoài phạm vi").
- Q: Báo cáo toàn chuỗi chỉ hiện số cộng hay thêm bảng so sánh từng chi nhánh? → A: Chỉ số cộng; muốn so sánh thì đổi ô chọn sang từng chi nhánh (BR-F18-12, mục 1 "Ngoài phạm vi").

### 8.2. Giả định cần người duyệt xác nhận

> **Trưởng nhóm xác nhận 02/12:** đồng ý mọi giả định dưới đây. Các giả định này nay là quy tắc của chức năng; khi ghép SRS giữ nguyên mục này.

- **A1:** Dữ liệu mẫu S3-13 có ít nhất `CN01`, `CN02` `ACTIVE`, mỗi chi nhánh đủ một quản lý, một lễ tân, một huấn luyện viên, và vài hội viên có gói toàn chuỗi (kế hoạch Sprint 3 mục 6 đã có "cả hai chi nhánh").
- **A2:** Chi nhánh mặc định là chi nhánh mã `CN01` (`BranchLookupService.DEFAULT_BRANCH_CODE`), không có cột riêng đánh dấu mặc định.
- **A3:** Không có migration mới: bảng `branches`, cột `branch_id` rỗng được và chỉ mục `uq_one_active_per_type` đã có từ V1–V3.
- **A4:** Gói toàn chuỗi không giới hạn số lượt dùng ở chi nhánh khác chi nhánh gốc (câu hỏi đã chốt "để đến v4" trong thiết kế dữ liệu; v4 chọn không giới hạn để giữ đơn giản).
- **A5:** Dashboard F6 dùng ô chọn chi nhánh chung M-18b (`useSelectedBranch`); chỉ còn trang hóa đơn F5 giữ ô chọn chi nhánh riêng.
