# Đặc tả Use Case – F11: Thiết bị

> Ghép từ specs/011-f11-thiet-bi/ (spec.md, data-model.md, contracts/api.md) ngày 10/12/2026 (S3-06). Từ ngày này file này là bản chuẩn.
> Ghi chú "research Rn" trỏ tới lý do chọn thiết kế trong [research.md](../../../specs/011-f11-thiet-bi/research.md), không ghép vào SRS.

- **Mã chức năng:** F11
- **Version:** v3 (Mục tiêu)
- **Người biên soạn:** Phạm Gia Bảo (API, S3-32), Nguyễn Anh Tú (giao diện, S3-38) — nháp do trưởng nhóm lập bằng Spec Kit, 02/12/2026
- **Người duyệt chéo:** Nguyễn Anh Tú và Phạm Gia Bảo duyệt cho nhau
- **Tài liệu chuẩn tham chiếu:**
  - [Bản chốt phạm vi](../ban-chot-pham-vi.md) – bảng chức năng (dòng 53), vai trò Quản lý chi nhánh (dòng 31), S3, S9, NF4, NF6
  - [ERD v2 (`erd-v2.dbml`)](../../design/erd/erd-v2.dbml) – `rooms`, `equipment`, `maintenance_logs`, enum `equipment_status`, `maintenance_status`
  - [Thiết kế dữ liệu](../../design/erd/thiet-ke-du-lieu.md) – nhóm 2 "Chi nhánh và cơ sở vật chất"
  - Migration `V2_02__create_rooms.sql`, `V2_03__create_equipment.sql`, `V2_04__create_maintenance_logs.sql`
  - [Quy tắc mã nguồn](../../guides/quy-tac-ma-nguon.md); [ADR 0012](../../decisions/0012-quy-uoc-ma-truy-vet.md)
  - Liên quan: [F8](dac-ta-use-case-f8-lop-hoc-nhom.md) (UC-F8.7 chọn phòng khi tạo lịch, đổi phòng – dùng API danh sách phòng)

---

## 1. Tổng quan chức năng

Mỗi chi nhánh có nhiều máy tập và thiết bị đặt trong các phòng. F11 giúp chi nhánh biết mình có máy gì, máy nào đang hỏng, và máy đó đã được sửa những lần nào.

Năng lực chính:

- **Danh sách thiết bị** theo phòng và theo trạng thái (tốt, hỏng, đang bảo trì, đã thanh lý).
- **Báo hỏng:** nhân viên thấy máy hỏng thì ghi lại, máy chuyển sang "hỏng" ngay để người khác biết.
- **Lịch bảo trì:** quản lý hẹn ngày sửa cho máy đã báo hỏng, hoặc tạo lịch bảo trì cho máy đang tốt (ví dụ tra dầu băng chạy); cập nhật lúc bắt đầu sửa và lúc sửa xong (kèm chi phí).
- **Lịch sử bảo trì:** xem mọi lần báo hỏng, sửa chữa của một thiết bị.
- **Danh sách phòng** (`GET /api/v1/rooms`): dùng để gắn thiết bị vào phòng (M-11) và để chọn phòng khi quản lý lớp nhóm (M-04, F8, S3-45).

**Vai trò:**

| Vai trò | Được làm |
| --- | --- |
| Quản lý chi nhánh | Xem; thêm, sửa, thanh lý thiết bị; báo hỏng; lên lịch, cập nhật, hoàn tất bảo trì |
| Chủ chuỗi | Như quản lý, ở mọi chi nhánh |
| Lễ tân | Xem danh sách thiết bị, lịch sử bảo trì; báo hỏng |
| Huấn luyện viên | Xem danh sách thiết bị, lịch sử bảo trì; báo hỏng (trưởng nhóm chốt 02/12: huấn luyện viên đứng sàn tập nên thấy máy hỏng sớm nhất) |
| Hội viên, khách | Không dùng F11 |

**Ngoài phạm vi:** thêm, sửa, ngừng phòng (phòng lấy từ dữ liệu mẫu, F11 chỉ có API đọc danh sách phòng; trưởng nhóm chốt 02/12); bảo trì định kỳ tự lặp lại; thiết bị IoT gắn trên máy tập (bản chốt phạm vi dòng 138); hội viên báo hỏng qua cổng hội viên; gửi thông báo F10 khi có báo hỏng; tính chi phí bảo trì vào báo cáo doanh thu, chi phí (F16).

Từ v1 đến v3 hệ thống chạy với một chi nhánh mặc định (bản chốt phạm vi dòng 27). Quy tắc phạm vi chi nhánh vẫn viết đủ để F18 (v4) dùng lại.

---

## 2. Danh sách Use Case

| Mã UC | Tên Use Case | Tác nhân chính | Mức ưu tiên | Sprint thực hiện |
| --- | --- | --- | --- | --- |
| **UC-F11.1** | Xem danh sách thiết bị | Quản lý, Chủ chuỗi, Lễ tân, Huấn luyện viên | Cao | Sprint 3 |
| **UC-F11.2** | Thêm, sửa, thanh lý thiết bị | Quản lý, Chủ chuỗi | Cao | Sprint 3 |
| **UC-F11.3** | Báo hỏng thiết bị | Lễ tân, Huấn luyện viên, Quản lý, Chủ chuỗi | Cao | Sprint 3 |
| **UC-F11.4** | Lên lịch và cập nhật bảo trì | Quản lý, Chủ chuỗi | Cao | Sprint 3 |
| **UC-F11.5** | Xem lịch và lịch sử bảo trì | Quản lý, Chủ chuỗi, Lễ tân, Huấn luyện viên | Trung bình | Sprint 3 |
| **UC-F11.6** | Xem danh sách phòng | Quản lý, Chủ chuỗi, Lễ tân, Huấn luyện viên | Cao (F8 S3-45 cần) | Sprint 3 |

---

## 3. Đặc tả chi tiết từng Use Case

### 3.1. UC-F11.1: Xem danh sách thiết bị

- **Mã UC:** UC-F11.1
- **Tác nhân chính:** Quản lý chi nhánh, Chủ chuỗi, Lễ tân, Huấn luyện viên
- **Mô tả ngắn gọn:** Nhân viên xem thiết bị của chi nhánh, lọc theo phòng, trạng thái và từ khóa, để biết máy nào dùng được.

#### A. Tiền điều kiện
- Nhân viên đã đăng nhập, có hồ sơ nhân viên `ACTIVE` gắn chi nhánh (trừ chủ chuỗi).

#### B. Hậu điều kiện
- Không thay đổi dữ liệu.

#### C. Luồng sự kiện chính
1. Nhân viên mở M-11 `/thiet-bi`.
2. Hệ thống kiểm quyền (E2) và xác định chi nhánh (BR-F11-01).
3. Hệ thống trả danh sách phân trang (`PageResponse`) thiết bị của chi nhánh, mặc định **không gồm** thiết bị `RETIRED` (BR-F11-06). Mỗi dòng có mã tài sản, tên, loại, phòng, trạng thái, ngày mua, và phiếu bảo trì đang mở nếu có (trạng thái, ngày hẹn).
4. Nhân viên lọc theo phòng, trạng thái (có thể chọn `RETIRED`), hoặc tìm theo tên, mã tài sản.

#### D. Luồng thay thế và ngoại lệ
- **A1 – Chủ chuỗi chọn chi nhánh:** chủ chuỗi truyền `branchId` để xem một chi nhánh; không truyền thì xem mọi chi nhánh.
- **E1 – 400:** bộ lọc sai (trạng thái không thuộc `GOOD`, `BROKEN`, `MAINTENANCE`, `RETIRED`; trang, cỡ trang âm; `branchId` hoặc `roomId` bằng 0 hoặc âm).
- **E2 – 401/403:** chưa đăng nhập (401); hội viên gọi (403).

#### E. Quy tắc nghiệp vụ liên quan
- BR-F11-01, BR-F11-06.

#### G. Thiết kế giao diện và API liên quan

- API liên quan: `GET /api/v1/equipment` (chi tiết xem mục 7).

#### H. User story và tiêu chí chấp nhận

##### US-F11.1.1: Nhân viên xem thiết bị của chi nhánh
- **User story:** Là **nhân viên chi nhánh**, tôi muốn **xem danh sách thiết bị theo phòng và trạng thái**, để **biết máy nào đang dùng được, máy nào đang hỏng**.
- **BR liên quan:** BR-F11-01, BR-F11-06
- **Version / Sprint:** v3 / Sprint 3
- **Issue:** Không có issue riêng (ADR 0015)
- **Tiêu chí chấp nhận:**
  - **AC-F11.1.1-01: Danh sách mặc định** (BR-F11-06)
    - **Given** Chi nhánh có 3 thiết bị `GOOD`, 1 `BROKEN`, 1 `RETIRED`
    - **When** Lễ tân xem danh sách không lọc
    - **Then** Trả `200` với 4 thiết bị (không có thiết bị `RETIRED`); thiết bị `BROKEN` kèm phiếu đang mở
  - **AC-F11.1.1-02: Lọc theo phòng, trạng thái, từ khóa** (BR-F11-01)
    - **Given** "Khu Gym" có 2 máy chạy bộ (1 `BROKEN`), "Studio Yoga" có 1 máy
    - **When** Lọc `roomId` = Khu Gym và `status=BROKEN`; rồi tìm "chạy"
    - **Then** Lần đầu trả đúng 1 máy; lần sau trả 2 máy chạy bộ
  - **AC-F11.1.1-03: Xem thiết bị đã thanh lý** (BR-F11-06)
    - **Given** Có 1 thiết bị `RETIRED`
    - **When** Lọc `status=RETIRED`
    - **Then** Trả đúng thiết bị đó
  - **AC-F11.1.1-04: Phạm vi chi nhánh và phân quyền** (BR-F11-01)
    - **Given** Chi nhánh A có 2 thiết bị, chi nhánh B có 1
    - **When** Quản lý chi nhánh A xem; chủ chuỗi xem không lọc; hội viên gọi; không có token
    - **Then** Quản lý A thấy 2; chủ chuỗi thấy 3; hội viên `403`; không token `401`
    - **And** Khi chủ chuỗi lọc danh sách phòng, thiết bị hoặc phiếu bảo trì theo `branchId` không tồn tại, cả ba API trả `404`. Chi nhánh đã ngừng vẫn xem được.

---

### 3.2. UC-F11.2: Thêm, sửa, thanh lý thiết bị

- **Mã UC:** UC-F11.2
- **Tác nhân chính:** Quản lý chi nhánh, Chủ chuỗi
- **Mô tả ngắn gọn:** Quản lý khai báo thiết bị mới, sửa thông tin, hoặc thanh lý thiết bị không dùng nữa. Thanh lý là đổi trạng thái `RETIRED`, không xóa.

#### A. Tiền điều kiện
- Quản lý đã đăng nhập; thiết bị (khi sửa, thanh lý) thuộc chi nhánh của quản lý.

#### B. Hậu điều kiện
- **Thêm:** một dòng `equipment` mới, `status = GOOD`, `branch_id` = chi nhánh của quản lý (chủ chuỗi chọn chi nhánh).
- **Sửa:** cập nhật tên, loại, phòng, mã tài sản, ngày mua. Không đổi `status`, `branch_id`.
- **Thanh lý:** `status = RETIRED`; ghi nhật ký hoạt động (BR-F11-12).
- **Thất bại:** không thay đổi dữ liệu.

#### C. Luồng sự kiện chính
1. Quản lý bấm "Thêm thiết bị", nhập tên (bắt buộc), loại, phòng, mã tài sản, ngày mua.
2. Hệ thống kiểm định dạng (E1), quyền (E2).
3. Hệ thống kiểm phòng (BR-F11-04), mã tài sản (BR-F11-03), ngày mua (BR-F11-03).
4. Hệ thống lưu và trả `201` (thêm) hoặc `200` (sửa).

#### D. Luồng thay thế và ngoại lệ
- **A1 – Thanh lý:** quản lý bấm "Thanh lý". Hệ thống kiểm thiết bị không còn phiếu bảo trì mở (E5), đổi `RETIRED`, trả `200`.
- **E1 – 400:** thiếu tên; tên dài quá 255 ký tự; mã tài sản, loại dài quá 50 ký tự; ngày sai định dạng; chủ chuỗi thêm thiết bị mà thiếu `branchId`; `branchId` hoặc `roomId` bằng 0 hoặc âm. Request gửi `status` hay `branchId` khi sửa thì bỏ qua; quản lý gửi `branchId` khi thêm thì bỏ qua.
- **E2 – 401/403:** lễ tân, huấn luyện viên, hội viên gọi (403).
- **E3 – 404:** thiết bị không tồn tại hoặc ngoài chi nhánh: *"Thiết bị không tồn tại trên hệ thống."*
- **E4 – 409:** mã tài sản đã dùng cho thiết bị khác: *"Mã tài sản đã được dùng cho thiết bị khác."*
- **E5 – 422:**
  - Phòng không thuộc chi nhánh của thiết bị, hoặc phòng `INACTIVE` (BR-F11-04): *"Phòng không hợp lệ."*
  - Ngày mua sau hôm nay (BR-F11-03): *"Ngày mua không được sau hôm nay."*
  - Chủ chuỗi thêm thiết bị vào chi nhánh không tồn tại hoặc đã ngừng (BR-F11-01): *"Chi nhánh không hợp lệ."*
  - Sửa hoặc thanh lý thiết bị đã `RETIRED` (BR-F11-06): *"Thiết bị đã thanh lý."*
  - Thanh lý khi còn phiếu bảo trì mở (BR-F11-06): *"Thiết bị đang có phiếu bảo trì chưa hoàn tất."*

#### E. Quy tắc nghiệp vụ liên quan
- BR-F11-01 đến BR-F11-06, BR-F11-12.

#### G. Thiết kế giao diện và API liên quan

- API liên quan: `POST /api/v1/equipment`, `PUT /api/v1/equipment/{id}`, `POST /api/v1/equipment/{id}/retire` (A1) (chi tiết xem mục 7).

#### H. User story và tiêu chí chấp nhận

##### US-F11.2.1: Quản lý khai báo và thanh lý thiết bị
- **User story:** Là **quản lý chi nhánh**, tôi muốn **thêm, sửa, thanh lý thiết bị**, để **danh sách thiết bị luôn đúng với thực tế phòng tập**.
- **BR liên quan:** BR-F11-02 đến BR-F11-06, BR-F11-12
- **Version / Sprint:** v3 / Sprint 3
- **Tiêu chí chấp nhận:**
  - **AC-F11.2.1-01: Thêm thiết bị hợp lệ** (BR-F11-02)
    - **Given** Quản lý chi nhánh A; phòng "Khu Gym" `ACTIVE` của chi nhánh A
    - **When** Thêm "Máy chạy bộ T1", mã "TB-001", phòng Khu Gym, ngày mua hôm qua
    - **Then** Trả `201`; thiết bị `GOOD`, `branch_id` = A
  - **AC-F11.2.1-02: Mã tài sản trùng** (BR-F11-03)
    - **Given** Đã có thiết bị mã "TB-001" (kể cả thiết bị `RETIRED` hoặc ở chi nhánh khác)
    - **When** Thêm hoặc sửa thiết bị khác thành mã "TB-001"
    - **Then** Trả `409`; không đổi dữ liệu. Để trống mã tài sản thì nhiều thiết bị cùng trống vẫn được
  - **AC-F11.2.1-03: Phòng không hợp lệ** (BR-F11-04)
    - **Given** Phòng thuộc chi nhánh B, hoặc phòng `INACTIVE`
    - **When** Quản lý chi nhánh A gắn thiết bị vào phòng đó
    - **Then** Trả `422` *"Phòng không hợp lệ."*
  - **AC-F11.2.1-04: Ngày mua ở biên** (BR-F11-03)
    - **Given** Hôm nay 05/12 (giờ Việt Nam)
    - **When** Nhập ngày mua 05/12, rồi 06/12
    - **Then** 05/12 được; 06/12 trả `422`
  - **AC-F11.2.1-05: Sửa không đổi trạng thái** (BR-F11-05)
    - **Given** Thiết bị `BROKEN`
    - **When** Quản lý sửa tên, gửi kèm `"status": "GOOD"`
    - **Then** Trả `200`; tên đổi; trạng thái vẫn `BROKEN`
  - **AC-F11.2.1-06: Thanh lý** (BR-F11-06, BR-F11-12)
    - **Given** Thiết bị `GOOD`, không có phiếu mở
    - **When** Quản lý thanh lý
    - **Then** Trả `200`; `status = RETIRED`; dòng vẫn còn trong CSDL; có dòng nhật ký hoạt động ghi người làm, trạng thái cũ và mới
  - **AC-F11.2.1-07: Không thanh lý khi còn phiếu mở** (BR-F11-06)
    - **Given** Thiết bị có phiếu `REPORTED`, `SCHEDULED` hoặc `IN_PROGRESS`
    - **When** Quản lý thanh lý
    - **Then** Trả `422`; thiết bị không đổi
  - **AC-F11.2.1-08: Thiết bị đã thanh lý không sửa được** (BR-F11-06)
    - **Given** Thiết bị `RETIRED`
    - **When** Sửa, hoặc thanh lý lần nữa
    - **Then** Trả `422` *"Thiết bị đã thanh lý."*
  - **AC-F11.2.1-09: Phân quyền** (BR-F11-01, BR-F11-02)
    - **Given** Thiết bị thuộc chi nhánh B; hoặc người gọi là lễ tân, huấn luyện viên
    - **When** Quản lý chi nhánh A sửa; lễ tân, huấn luyện viên thêm
    - **Then** Lần lượt `404`, `403`
  - **AC-F11.2.1-10: Chủ chuỗi thêm thiết bị phải chọn chi nhánh** (BR-F11-01)
    - **Given** Người gọi là chủ chuỗi; chi nhánh CN02 `ACTIVE`, một chi nhánh khác `INACTIVE`
    - **When** Thêm thiết bị với `branchId` = CN02; không có `branchId`; `branchId` = chi nhánh `INACTIVE`
    - **Then** Lần lượt `201` (`branch_id` = CN02), `400`, `422`
  - **AC-F11.2.1-11: Giữ phòng đã ngừng khi sửa thông tin khác** (BR-F11-04)
    - **Given** Thiết bị gắn phòng "Phòng cũ" nay đã `INACTIVE`
    - **When** Quản lý sửa tên thiết bị, giữ nguyên phòng; rồi đổi sang một phòng `INACTIVE` khác
    - **Then** Lần đầu `200`; lần sau `422` *"Phòng không hợp lệ."*

---

### 3.3. UC-F11.3: Báo hỏng thiết bị

- **Mã UC:** UC-F11.3
- **Tác nhân chính:** Lễ tân, Huấn luyện viên, Quản lý chi nhánh, Chủ chuỗi
- **Mô tả ngắn gọn:** Nhân viên thấy máy hỏng thì ghi mô tả lỗi. Hệ thống tạo phiếu bảo trì và đánh dấu máy hỏng để mọi người biết không dùng.

#### A. Tiền điều kiện
- Thiết bị thuộc chi nhánh của nhân viên, không `RETIRED`.

#### B. Hậu điều kiện
- **Thành công:** một dòng `maintenance_logs` `status = REPORTED`, `reported_by` = người báo, `issue` = mô tả. Thiết bị chuyển `BROKEN` (BR-F11-05).
- **Thành công, trường hợp gộp (A1):** không có dòng mới; `issue` của phiếu `SCHEDULED` hẹn trước được nối thêm dòng báo hỏng; thiết bị chuyển `BROKEN`.
- **Thất bại:** không có dòng mới; thiết bị không đổi.

#### C. Luồng sự kiện chính
1. Nhân viên chọn thiết bị trên M-11, bấm "Báo hỏng", nhập mô tả lỗi.
2. Hệ thống kiểm định dạng (E1), quyền (E2), thiết bị tồn tại trong chi nhánh (E3).
3. Hệ thống kiểm thiết bị không `RETIRED` (E5). Thiết bị `BROKEN` hoặc `MAINTENANCE` (đã có phiếu báo hỏng hoặc đang sửa) thì từ chối (E4). Thiết bị `GOOD` có phiếu hẹn trước thì theo A1.
4. Hệ thống tạo phiếu, đổi thiết bị `BROKEN` trong một giao dịch, trả `201`.


#### D. Luồng thay thế và ngoại lệ
- **A1 – Máy tốt đã có lịch bảo trì hẹn trước** (chốt 02/12): tại bước 3, nếu thiết bị `GOOD` và phiếu mở duy nhất là phiếu `SCHEDULED` do quản lý tạo (BR-F11-14), hệ thống không tạo phiếu mới. Hệ thống nối vào `issue` của phiếu đó một dòng *"[Báo hỏng dd/MM/yyyy – <tên người báo>] <mô tả>"*, đổi thiết bị `BROKEN`, giữ phiếu `SCHEDULED` và ngày hẹn, trả `200` kèm phiếu (BR-F11-07).
- **E1 – 400:** thiếu mô tả lỗi, hoặc dài quá 1.000 ký tự.
- **E2 – 401/403:** chưa đăng nhập (401); hội viên gọi (403).
- **E3 – 404:** thiết bị không tồn tại hoặc ngoài chi nhánh.
- **E4 – 409:** thiết bị đã `BROKEN` hoặc `MAINTENANCE` (đã có phiếu báo hỏng hoặc đang sửa) (BR-F11-07): *"Thiết bị đã được báo hỏng và đang chờ xử lý."* Hai người báo cùng lúc thì chỉ một người thành công (NF6).
- **E5 – 422:** thiết bị `RETIRED` (BR-F11-06): *"Thiết bị đã thanh lý."*

#### E. Quy tắc nghiệp vụ liên quan
- BR-F11-01, BR-F11-05, BR-F11-06, BR-F11-07, BR-F11-11.

#### G. Thiết kế giao diện và API liên quan

- API liên quan: `POST /api/v1/equipment/{id}/breakdowns` (chi tiết xem mục 7).

#### H. User story và tiêu chí chấp nhận

##### US-F11.3.1: Nhân viên báo hỏng thiết bị
- **User story:** Là **lễ tân**, tôi muốn **báo một máy tập bị hỏng**, để **quản lý biết và cho sửa, hội viên không dùng phải máy hỏng**.
- **BR liên quan:** BR-F11-05, BR-F11-06, BR-F11-07, BR-F11-11
- **Version / Sprint:** v3 / Sprint 3
- **Tiêu chí chấp nhận:**
  - **AC-F11.3.1-01: Báo hỏng hợp lệ** (BR-F11-05, BR-F11-07)
    - **Given** Thiết bị `GOOD` của chi nhánh, không có phiếu mở
    - **When** Lễ tân báo hỏng "Băng chạy bị trượt"
    - **Then** Trả `201`; phiếu `REPORTED`, `reported_by` = lễ tân; thiết bị `BROKEN`
  - **AC-F11.3.1-02: Không báo trùng** (BR-F11-07)
    - **Given** Thiết bị đã `BROKEN` có phiếu `REPORTED` (hoặc `SCHEDULED`), hoặc thiết bị `MAINTENANCE` có phiếu `IN_PROGRESS`
    - **When** Nhân viên khác báo hỏng lần nữa
    - **Then** Trả `409`; không có phiếu mới
  - **AC-F11.3.1-03: Báo hỏng đồng thời** (BR-F11-11)
    - **Given** Thiết bị `GOOD`, không có phiếu mở
    - **When** Hai nhân viên báo hỏng cùng lúc
    - **Then** Một yêu cầu `201`, yêu cầu kia `409`; chỉ có một phiếu mở
  - **AC-F11.3.1-04: Thiết bị đã thanh lý** (BR-F11-06)
    - **Given** Thiết bị `RETIRED`
    - **When** Báo hỏng
    - **Then** Trả `422`
  - **AC-F11.3.1-05: Thiếu mô tả** (BR-F11-07)
    - **Given** Thiết bị `GOOD`
    - **When** Báo hỏng với mô tả rỗng, hoặc 1.001 ký tự
    - **Then** Trả `400`; 1.000 ký tự thì được
  - **AC-F11.3.1-06: Phân quyền** (BR-F11-01, BR-F11-02)
    - **Given** Thiết bị thuộc chi nhánh khác; hoặc người gọi là hội viên
    - **When** Báo hỏng
    - **Then** Lần lượt `404`, `403`
  - **AC-F11.3.1-07: Huấn luyện viên báo hỏng** (BR-F11-02)
    - **Given** Huấn luyện viên chi nhánh A; thiết bị `GOOD` của chi nhánh A
    - **When** Huấn luyện viên báo hỏng
    - **Then** Trả `201`; `reported_by` = tài khoản huấn luyện viên; thiết bị `BROKEN`
  - **AC-F11.3.1-09: Thanh lý và báo hỏng cùng lúc** (BR-F11-11)
    - **Given** Thiết bị `GOOD`, không có phiếu mở
    - **When** Quản lý thanh lý và lễ tân báo hỏng cùng lúc
    - **Then** Chỉ một thao tác thành công. Thanh lý trước thì báo hỏng trả `422`; báo hỏng trước thì thanh lý trả `422` (còn phiếu mở). Không bao giờ có thiết bị `RETIRED` mà còn phiếu mở
  - **AC-F11.3.1-08: Máy tốt đã có lịch hẹn thì gộp vào phiếu hẹn** (BR-F11-07)
    - **Given** Thiết bị `GOOD` có phiếu `SCHEDULED` "Tra dầu" ngày 15/12 do quản lý tạo; hôm nay 10/12
    - **When** Lễ tân báo hỏng "Băng chạy kêu to"
    - **Then** Trả `200`; không có phiếu mới; phiếu vẫn `SCHEDULED` ngày 15/12, `issue` có thêm dòng "[Báo hỏng 10/12/2026 – <tên lễ tân>] Băng chạy kêu to"; thiết bị `BROKEN`. Báo hỏng lần nữa thì `409`

---

### 3.4. UC-F11.4: Lên lịch và cập nhật bảo trì

- **Mã UC:** UC-F11.4
- **Tác nhân chính:** Quản lý chi nhánh, Chủ chuỗi
- **Mô tả ngắn gọn:** Quản lý hẹn ngày sửa cho phiếu đã báo, ghi lúc bắt đầu sửa và lúc sửa xong kèm chi phí. Trạng thái thiết bị đổi theo phiếu.

#### A. Tiền điều kiện
- Phiếu đang mở (`REPORTED`, `SCHEDULED`, `IN_PROGRESS`), thuộc thiết bị trong chi nhánh của quản lý.

#### B. Hậu điều kiện
- **Lên lịch:** phiếu `SCHEDULED`, `scheduled_date` = ngày hẹn. Thiết bị giữ trạng thái.
- **Bắt đầu sửa:** phiếu `IN_PROGRESS`; thiết bị `MAINTENANCE`.
- **Hoàn tất:** phiếu `DONE`, `completed_date`, `cost` (nếu có); thiết bị `GOOD`.
- Mọi bước trong một giao dịch (phiếu và thiết bị cùng đổi hoặc cùng không đổi).

#### C. Luồng sự kiện chính
1. Quản lý chọn phiếu đang mở, chọn thao tác: "Hẹn ngày", "Bắt đầu sửa" hoặc "Hoàn tất".
2. Hệ thống kiểm định dạng (E1), quyền (E2), phiếu tồn tại (E3).
3. Hệ thống kiểm bước chuyển trạng thái hợp lệ (BR-F11-08, E4) và giá trị ngày, chi phí (BR-F11-09, E5).
4. Hệ thống cập nhật phiếu và thiết bị, trả `200`.

#### D. Luồng thay thế và ngoại lệ
- **A1 – Dời ngày hẹn:** phiếu `SCHEDULED` được hẹn lại ngày khác (vẫn `SCHEDULED`).
- **A2 – Tạo lịch bảo trì cho máy đang tốt** (trưởng nhóm chốt 02/12): quản lý chọn thiết bị không có phiếu mở, nhập nội dung bảo trì và ngày hẹn. Hệ thống tạo phiếu `SCHEDULED`, `reported_by` = quản lý; thiết bị giữ `GOOD` đến khi bắt đầu sửa (BR-F11-14). Không tự lặp lại.
- **A3 – Hoàn tất phiếu báo nhầm** (giả định 5, S3-58): quản lý hoàn tất phiếu với `falseAlarm = true` và chi phí `0` (bỏ trống chi phí được tự đặt về `0`). Server tự thêm tiền tố `"Báo nhầm: "` vào đầu nội dung phiếu (`maintenance_logs.issue`) nếu chưa bắt đầu bằng `"Báo nhầm"`, chuyển phiếu sang `DONE` và đưa thiết bị về `GOOD`.
- **E1 – 400:** thiếu ngày hẹn (khi hẹn), thiếu ngày hoàn tất (khi hoàn tất); chi phí âm hoặc không phải số nguyên.
- **E2 – 403:** lễ tân, huấn luyện viên gọi.
- **E3 – 404:** phiếu không tồn tại hoặc ngoài chi nhánh: *"Phiếu bảo trì không tồn tại trên hệ thống."*
- **E4 – 409:** bước chuyển không hợp lệ, ví dụ phiếu đã `DONE`, hoặc hẹn ngày cho phiếu `IN_PROGRESS`; hai người cập nhật cùng lúc (BR-F11-11): *"Phiếu bảo trì đã được cập nhật, vui lòng tải lại."* Tạo lịch bảo trì cho thiết bị đã có phiếu mở (BR-F11-07): *"Thiết bị đang có phiếu bảo trì chưa hoàn tất."*
- **E5 – 422:**
  - Ngày hẹn trước hôm nay (BR-F11-09): *"Ngày hẹn bảo trì phải từ hôm nay trở đi."*
  - Tạo lịch bảo trì cho thiết bị `RETIRED` (BR-F11-06): *"Thiết bị đã thanh lý."*
  - Ngày hoàn tất sau hôm nay, hoặc trước ngày báo hỏng (BR-F11-09): *"Ngày hoàn tất phải từ ngày báo hỏng đến hôm nay."*
  - Hoàn tất phiếu báo nhầm (`falseAlarm = true`) nhưng chi phí khác 0 (giả định 5): *"Phiếu báo nhầm phải có chi phí bằng 0."*

#### E. Quy tắc nghiệp vụ liên quan
- BR-F11-01, BR-F11-02, BR-F11-05 đến BR-F11-09, BR-F11-11, BR-F11-14.

#### G. Thiết kế giao diện và API liên quan

- API liên quan: `POST /api/v1/equipment/{id}/maintenance-logs` (A2), `POST /api/v1/maintenance-logs/{id}/schedule`, `POST /api/v1/maintenance-logs/{id}/start`, `POST /api/v1/maintenance-logs/{id}/complete` (chi tiết xem mục 7).

#### H. User story và tiêu chí chấp nhận

##### US-F11.4.1: Quản lý theo dõi việc sửa thiết bị
- **User story:** Là **quản lý chi nhánh**, tôi muốn **hẹn ngày sửa, ghi lúc bắt đầu và lúc sửa xong kèm chi phí**, để **biết máy nào sắp được sửa và máy nào đã dùng lại được**.
- **BR liên quan:** BR-F11-05, BR-F11-08, BR-F11-09, BR-F11-11
- **Version / Sprint:** v3 / Sprint 3
- **Tiêu chí chấp nhận:**
  - **AC-F11.4.1-01: Hẹn ngày sửa** (BR-F11-08)
    - **Given** Phiếu `REPORTED`, thiết bị `BROKEN`; hôm nay 05/12
    - **When** Quản lý hẹn ngày 07/12
    - **Then** Trả `200`; phiếu `SCHEDULED`, `scheduled_date` = 07/12; thiết bị vẫn `BROKEN`
  - **AC-F11.4.1-02: Ngày hẹn ở biên** (BR-F11-09)
    - **Given** Hôm nay 05/12 (giờ Việt Nam)
    - **When** Hẹn ngày 05/12, rồi 04/12
    - **Then** 05/12 được; 04/12 trả `422`
  - **AC-F11.4.1-03: Dời ngày hẹn** (BR-F11-08)
    - **Given** Phiếu `SCHEDULED` ngày 07/12
    - **When** Quản lý hẹn lại ngày 10/12
    - **Then** Trả `200`; `scheduled_date` = 10/12
  - **AC-F11.4.1-04: Bắt đầu sửa** (BR-F11-05, BR-F11-08)
    - **Given** Phiếu `REPORTED` hoặc `SCHEDULED`
    - **When** Quản lý bấm "Bắt đầu sửa"
    - **Then** Phiếu `IN_PROGRESS`; thiết bị `MAINTENANCE`
  - **AC-F11.4.1-05: Hoàn tất** (BR-F11-05, BR-F11-09)
    - **Given** Phiếu `IN_PROGRESS` tạo ngày 03/12; hôm nay 05/12
    - **When** Quản lý hoàn tất, ngày 05/12, chi phí 350.000 đ
    - **Then** Trả `200`; phiếu `DONE`, `completed_date` = 05/12, `cost = 350000`; thiết bị `GOOD`
  - **AC-F11.4.1-06: Ngày hoàn tất ở biên** (BR-F11-09)
    - **Given** Phiếu tạo ngày 03/12; hôm nay 05/12
    - **When** Hoàn tất với ngày 03/12, 05/12, 02/12, 06/12
    - **Then** 03/12 và 05/12 được; 02/12 và 06/12 trả `422`. Phiếu báo lúc 06:30 ngày 03/12 giờ Việt Nam (lưu 23:30 ngày 02/12 UTC) vẫn có ngày báo hỏng là 03/12, nên hoàn tất ngày 02/12 bị từ chối
  - **AC-F11.4.1-07: Chi phí** (BR-F11-09)
    - **Given** Phiếu `IN_PROGRESS`
    - **When** Hoàn tất với chi phí 0, bỏ trống, và -1
    - **Then** 0 và bỏ trống được; -1 trả `400`
    - **And** Nếu gửi số lẻ như `100.5` hoặc `-0.9` cho `cost`, API trả `400` kèm tên trường và không lưu thay đổi.
  - **AC-F11.4.1-08: Bước chuyển không hợp lệ** (BR-F11-08)
    - **Given** Phiếu `DONE`; hoặc phiếu `IN_PROGRESS`
    - **When** Cập nhật phiếu `DONE` bất kỳ; hẹn ngày cho phiếu `IN_PROGRESS`
    - **Then** Trả `409`; phiếu và thiết bị không đổi
  - **AC-F11.4.1-09: Hai người cập nhật cùng lúc** (BR-F11-11)
    - **Given** Phiếu `IN_PROGRESS`
    - **When** Hai quản lý cùng bấm hoàn tất
    - **Then** Một yêu cầu `200`, yêu cầu kia `409`
  - **AC-F11.4.1-10: Phân quyền** (BR-F11-02)
    - **Given** Người gọi là lễ tân hoặc huấn luyện viên; hoặc phiếu thuộc chi nhánh khác
    - **When** Hẹn ngày, bắt đầu, hoàn tất
    - **Then** Lần lượt `403`, `404`
  - **AC-F11.4.1-11: Hoàn tất phiếu báo nhầm** (BR-F11-05, BR-F11-09)
    - **Given** Phiếu đang mở có nội dung `"Băng chạy trượt"` (hoặc đã bắt đầu bằng `"Báo nhầm"`), thiết bị `BROKEN`
    - **When** Quản lý hoàn tất với `falseAlarm = true` và `cost = 0` (hoặc bỏ trống `cost`); hoặc hoàn tất với `falseAlarm = true` và `cost > 0`; hoặc hoàn tất không gửi `falseAlarm`
    - **Then** Với `falseAlarm = true` và `cost = 0` (hoặc bỏ trống): trả `200`, phiếu `DONE`, `cost = 0`, thiết bị `GOOD`, `issue` có tiền tố `"Báo nhầm: "` (không lặp tiền tố nếu đã bắt đầu bằng `"Báo nhầm"`). Với `falseAlarm = true` và `cost > 0`: trả `422` *"Phiếu báo nhầm phải có chi phí bằng 0."*, phiếu và thiết bị không đổi. Không gửi `falseAlarm`: hoạt động như hoàn tất thường (`AC-F11.4.1-05`), không đổi `issue`.

##### US-F11.4.2: Quản lý tạo lịch bảo trì cho máy đang tốt
- **User story:** Là **quản lý chi nhánh**, tôi muốn **hẹn ngày bảo trì cho máy còn tốt**, để **máy được bảo dưỡng trước khi hỏng**.
- **BR liên quan:** BR-F11-06, BR-F11-07, BR-F11-09, BR-F11-14
- **Version / Sprint:** v3 / Sprint 3
- **Tiêu chí chấp nhận:**
  - **AC-F11.4.2-01: Tạo lịch hợp lệ** (BR-F11-14)
    - **Given** Thiết bị `GOOD`, không có phiếu mở; hôm nay 05/12
    - **When** Quản lý tạo lịch "Tra dầu băng chạy" ngày 15/12
    - **Then** Trả `201`; phiếu `SCHEDULED`, `scheduled_date` = 15/12, `reported_by` = quản lý; thiết bị vẫn `GOOD` và vẫn hiện trong lịch bảo trì
  - **AC-F11.4.2-02: Đã có phiếu mở** (BR-F11-07)
    - **Given** Thiết bị đã có phiếu `REPORTED` hoặc `SCHEDULED`
    - **When** Quản lý tạo lịch bảo trì
    - **Then** Trả `409`; không có phiếu mới
  - **AC-F11.4.2-03: Ngày hẹn và thiết bị không hợp lệ** (BR-F11-06, BR-F11-09)
    - **Given** Hôm nay 05/12; một thiết bị `RETIRED`
    - **When** Tạo lịch ngày 04/12; tạo lịch cho thiết bị `RETIRED`; thiếu nội dung bảo trì
    - **Then** Lần lượt `422`, `422`, `400`
  - **AC-F11.4.2-04: Bắt đầu và hoàn tất bảo trì đã hẹn** (BR-F11-05)
    - **Given** Phiếu tạo theo AC-01
    - **When** Ngày 15/12 quản lý bấm "Bắt đầu sửa", rồi "Hoàn tất"
    - **Then** Thiết bị `MAINTENANCE`, rồi `GOOD`; phiếu `DONE`
  - **AC-F11.4.2-05: Phân quyền** (BR-F11-02)
    - **Given** Người gọi là lễ tân hoặc huấn luyện viên
    - **When** Tạo lịch bảo trì
    - **Then** Trả `403`

---

### 3.5. UC-F11.5: Xem lịch và lịch sử bảo trì

- **Mã UC:** UC-F11.5
- **Tác nhân chính:** Quản lý chi nhánh, Chủ chuỗi, Lễ tân, Huấn luyện viên
- **Mô tả ngắn gọn:** Xem các phiếu sắp sửa theo ngày hẹn (lịch bảo trì) và mọi lần báo hỏng, sửa của một thiết bị (lịch sử).

#### C. Luồng sự kiện chính
1. **Lịch bảo trì:** nhân viên mở thẻ "Lịch bảo trì" trên M-11. Hệ thống trả các phiếu đang mở của chi nhánh, phiếu có ngày hẹn xếp theo ngày hẹn tăng dần, phiếu chưa hẹn ở cuối. Lọc được theo khoảng ngày hẹn và trạng thái.
2. **Lịch sử:** nhân viên chọn một thiết bị. Hệ thống trả mọi phiếu của thiết bị đó, mới nhất trước, gồm người báo, mô tả, trạng thái, ngày hẹn, ngày hoàn tất, chi phí.

#### D. Luồng thay thế và ngoại lệ
- **E1 – 400:** khoảng ngày sai (ngày bắt đầu sau ngày kết thúc).
- **E2 – 401/403:** hội viên gọi.
- **E3 – 404:** thiết bị không tồn tại hoặc ngoài chi nhánh.

#### E. Quy tắc nghiệp vụ liên quan
- BR-F11-01, BR-F11-10, BR-F11-15.

#### G. Thiết kế giao diện và API liên quan

- API liên quan: `GET /api/v1/equipment/{id}/maintenance-logs` (lịch sử), `GET /api/v1/maintenance-logs` (lịch bảo trì) (chi tiết xem mục 7).

#### H. User story và tiêu chí chấp nhận

##### US-F11.5.1: Xem lịch và lịch sử bảo trì
- **User story:** Là **quản lý chi nhánh**, tôi muốn **xem máy nào sắp được sửa và lịch sử sửa của từng máy**, để **sắp xếp thợ sửa và quyết định khi nào nên thay máy**.
- **BR liên quan:** BR-F11-01, BR-F11-10
- **Version / Sprint:** v3 / Sprint 3
- **Tiêu chí chấp nhận:**
  - **AC-F11.5.1-01: Lịch bảo trì xếp theo ngày hẹn** (BR-F11-10)
    - **Given** Phiếu A hẹn 10/12, phiếu B hẹn 07/12, phiếu C `REPORTED` chưa hẹn, phiếu D `DONE`
    - **When** Quản lý xem lịch bảo trì
    - **Then** Thứ tự B, A, C; không có D
  - **AC-F11.5.1-02: Lịch sử một thiết bị** (BR-F11-10)
    - **Given** Thiết bị có 2 phiếu `DONE` (tháng 10, tháng 11) và 1 phiếu `REPORTED`
    - **When** Quản lý xem lịch sử thiết bị
    - **Then** Trả 3 phiếu, mới nhất trước, có tên người báo và chi phí
  - **AC-F11.5.1-03: Phạm vi chi nhánh** (BR-F11-01)
    - **Given** Thiết bị thuộc chi nhánh B
    - **When** Nhân viên chi nhánh A xem lịch sử; hội viên gọi
    - **Then** Lần lượt `404`, `403`
  - **AC-F11.5.1-04: Ẩn chi phí với lễ tân, huấn luyện viên** (BR-F11-15)
    - **Given** Thiết bị có phiếu `DONE`, `cost = 350000`
    - **When** Lễ tân, huấn luyện viên, quản lý lần lượt xem lịch sử (và lịch bảo trì lọc `DONE`)
    - **Then** Lễ tân, huấn luyện viên nhận `cost` rỗng; quản lý nhận `350000`

---

### 3.6. UC-F11.6: Xem danh sách phòng

- **Mã UC:** UC-F11.6
- **Tác nhân chính:** Quản lý chi nhánh, Chủ chuỗi, Lễ tân, Huấn luyện viên
- **Tác nhân phụ:** Màn M-04 của F8 (S3-45) gọi để chọn phòng khi tạo lịch lặp, đổi phòng
- **Mô tả ngắn gọn:** Trả danh sách phòng của chi nhánh để chọn phòng cho thiết bị (M-11) và cho lớp nhóm (M-04). Chỉ đọc: F11 không thêm, sửa, ngừng phòng; phòng lấy từ dữ liệu mẫu (trưởng nhóm chốt 02/12).

#### C. Luồng sự kiện chính
1. Giao diện gọi danh sách phòng, có thể truyền `branchId`.
2. Hệ thống trả các phòng `ACTIVE` của chi nhánh, xếp theo tên: mã phòng, tên, loại, sức chứa, trạng thái.

#### D. Luồng thay thế và ngoại lệ
- **A2 – Xem cả phòng ngừng:** truyền `includeInactive=true` thì trả cả phòng `INACTIVE` (để hiện tên phòng cũ của thiết bị).
- **E2 – 401/403:** chưa đăng nhập; hội viên gọi.
- **A3 – Nhân viên truyền `branchId` chi nhánh khác:** nhân viên (trừ chủ chuỗi) truyền `branchId` khác chi nhánh mình thì hệ thống bỏ qua `branchId`, vẫn trả phòng của chi nhánh mình (BR-F11-01, BR-F11-13).
- **E1 – 400:** `branchId` bằng 0 hoặc âm.
- **E3 – 404:** chủ chuỗi truyền `branchId` không tồn tại (BR-F11-01).

#### E. Quy tắc nghiệp vụ liên quan
- BR-F11-01, BR-F11-13.

#### G. Thiết kế giao diện và API liên quan

- API liên quan: `GET /api/v1/rooms` (chi tiết xem mục 7).

#### H. User story và tiêu chí chấp nhận

##### US-F11.6.1: Chọn phòng từ danh sách
- **User story:** Là **quản lý chi nhánh**, tôi muốn **chọn phòng từ một danh sách**, để **gắn thiết bị và xếp lớp đúng phòng mà không phải nhớ mã phòng**.
- **BR liên quan:** BR-F11-01, BR-F11-13
- **Version / Sprint:** v3 / Sprint 3
- **Tiêu chí chấp nhận:**
  - **AC-F11.6.1-01: Danh sách phòng đang dùng** (BR-F11-13)
    - **Given** Chi nhánh A có "Khu Gym", "Studio Yoga" `ACTIVE` và "Phòng cũ" `INACTIVE`
    - **When** Quản lý chi nhánh A xem danh sách phòng
    - **Then** Trả `200` với 2 phòng `ACTIVE`, xếp theo tên, có sức chứa; `includeInactive=true` thì trả 3
  - **AC-F11.6.1-02: Phạm vi chi nhánh** (BR-F11-01)
    - **Given** Chi nhánh A có 2 phòng, chi nhánh B có 1
    - **When** Lễ tân chi nhánh A gọi với `branchId` = B; chủ chuỗi gọi với `branchId` = B
    - **Then** Lễ tân nhận danh sách của chi nhánh A (bỏ qua `branchId`); chủ chuỗi nhận 1 phòng của B
  - **AC-F11.6.1-03: Phân quyền** (BR-F11-01)
    - **Given** Người gọi là hội viên; hoặc không có token
    - **When** Xem danh sách phòng
    - **Then** Lần lượt `403`, `401`

---

## 4. Quy tắc áp dụng chung

- **BR-F11-01:** Nhân viên chỉ xem và thao tác thiết bị, phiếu bảo trì, phòng thuộc chi nhánh của mình (`staff.branch_id`). Thiết bị, phiếu ngoài chi nhánh trả `404`. Chủ chuỗi xem và làm ở mọi chi nhánh, lọc bằng `branchId`. Chi nhánh đã ngừng vẫn xem được. Nếu chi nhánh không tồn tại, API danh sách phòng, thiết bị và phiếu bảo trì trả `404`. Hội viên `403`; chưa đăng nhập `401` (S3). Tài khoản nhân viên không có hồ sơ `staff` `ACTIVE` hoặc chi nhánh đã ngừng thì `403` (theo `StaffService.requireActiveStaff`).
- **BR-F11-02:** Chỉ quản lý chi nhánh và chủ chuỗi được thêm, sửa, thanh lý thiết bị và lên lịch, cập nhật, hoàn tất bảo trì ([Bản chốt phạm vi](../ban-chot-pham-vi.md) dòng 31: quản lý chi nhánh "quản lý … thiết bị"). Lễ tân và huấn luyện viên báo hỏng được (trưởng nhóm chốt 02/12), không lên lịch, không cập nhật phiếu.
- **BR-F11-03:** Tên thiết bị bắt buộc. Mã tài sản không bắt buộc; nếu có thì duy nhất trên toàn hệ thống, kể cả thiết bị đã thanh lý (ràng buộc `uq_equipment_code`), trùng trả `409`. Ngày mua không bắt buộc, không được sau hôm nay (giờ Việt Nam).
- **BR-F11-04:** Phòng gắn với thiết bị không bắt buộc; nếu có thì phải cùng chi nhánh với thiết bị và đang `ACTIVE`. Chỉ kiểm khi thêm thiết bị hoặc khi đổi sang phòng khác; sửa thông tin khác mà giữ nguyên phòng (kể cả phòng đã ngừng) thì không kiểm.
- **BR-F11-05:** Trạng thái thiết bị không sửa trực tiếp, chỉ đổi theo phiếu bảo trì hoặc thanh lý:
  - Báo hỏng (kể cả gộp vào phiếu hẹn trước) → `BROKEN`. Tạo lịch bảo trì cho máy tốt (BR-F11-14) → giữ `GOOD`.
  - Bắt đầu sửa (`IN_PROGRESS`) → `MAINTENANCE`.
  - Hoàn tất (`DONE`) → `GOOD`.
  - Thanh lý → `RETIRED`.
- **BR-F11-06:** `RETIRED` là trạng thái cuối: không sửa, không báo hỏng, không lên lịch. Thiết bị không bị xóa khỏi CSDL (quy tắc mã số 8). Danh sách mặc định ẩn thiết bị `RETIRED`. Chỉ thanh lý khi thiết bị không còn phiếu mở.
- **BR-F11-07:** Mô tả lỗi (hoặc nội dung bảo trì) bắt buộc, tối đa 1.000 ký tự. Mỗi thiết bị có tối đa một phiếu mở (`REPORTED`, `SCHEDULED`, `IN_PROGRESS`). Tạo lịch bảo trì khi đã có phiếu mở trả `409`. Báo hỏng khi đã có phiếu mở: thiết bị `BROKEN` hoặc `MAINTENANCE` thì `409`; thiết bị `GOOD` (phiếu mở là lịch hẹn trước, BR-F11-14) thì gộp vào phiếu đó như UC-F11.3 A1 (chốt 02/12). `reported_by` là `users.id` của người báo (quy tắc mã số 11).
- **BR-F11-08:** Bước chuyển hợp lệ của phiếu:
  - `REPORTED` → `SCHEDULED`, `IN_PROGRESS`, `DONE`.
  - `SCHEDULED` → `SCHEDULED` (dời ngày), `IN_PROGRESS`, `DONE`.
  - `IN_PROGRESS` → `DONE`.
  - `DONE` là trạng thái cuối. Bước khác trả `409`.
- **BR-F11-09:** Ngày hẹn từ hôm nay trở đi. Ngày hoàn tất bắt buộc khi hoàn tất, từ ngày báo hỏng đến hôm nay. "Ngày báo hỏng" luôn là ngày Việt Nam của `created_at` của phiếu; với phiếu gộp (UC-F11.3 A1) đó là ngày tạo lịch, không phải ngày báo hỏng gộp vào. Chi phí không bắt buộc, là số nguyên VND ≥ 0 (quy tắc mã số 6).
- **BR-F11-10:** Lịch bảo trì gồm phiếu đang mở, xếp theo ngày hẹn tăng dần, phiếu chưa hẹn ở cuối. Lịch sử gồm mọi phiếu của thiết bị, mới nhất trước.
- **BR-F11-11:** Báo hỏng và cập nhật phiếu đồng thời: chỉ một thao tác thành công, thao tác kia `409` (NF6).
- **BR-F11-12:** Thanh lý thiết bị ghi `audit_logs` qua `AuditLogService` (N3), gồm trạng thái cũ và mới (S9: "xóa dữ liệu").
- **BR-F11-13:** Danh sách phòng chỉ đọc; mặc định chỉ gồm phòng `ACTIVE`, xếp theo tên. Nhân viên (trừ chủ chuỗi) luôn nhận phòng của chi nhánh mình. Không có API thêm, sửa, ngừng phòng (trưởng nhóm chốt 02/12).
- **BR-F11-14:** Quản lý, chủ chuỗi tạo được lịch bảo trì cho thiết bị không `RETIRED` và không có phiếu mở: phiếu tạo thẳng ở `SCHEDULED`, có nội dung và ngày hẹn (BR-F11-09); thiết bị giữ trạng thái đến khi bắt đầu sửa. Không có chu kỳ tự lặp (trưởng nhóm chốt 02/12).
- **BR-F11-15:** Chi phí bảo trì chỉ trả cho quản lý chi nhánh và chủ chuỗi; lễ tân, huấn luyện viên nhận `cost` rỗng ở mọi API (S3, chốt 02/12).
- **Tham số:** F11 không có tham số trong `system_configs`.
- **Phi chức năng:** NF4 – M-11 dùng được từ 360px; NF6 – BR-F11-11.

---

## 5. Bảng dữ liệu liên quan

Nguồn: `erd-v2.dbml`, migration `V2_02`, `V2_03`, `V2_04`, `V8_03`. **Không có migration mới** (research R1).
Mục này là **mục F** (dữ liệu) của các UC ở mục 3: mỗi bảng dưới đây thuộc mục F của UC ghi ở cột "Dùng ở".

### 5.1. Bảng và cột

#### `equipment` (V2_03)

| Tên cột | Kiểu dữ liệu | Ràng buộc | Ý nghĩa / Ghi chú | Dùng ở |
| --- | --- | --- | --- | --- |
| `id` | `bigint` | PK, Generated Always | | UC-F11.1–5 |
| `branch_id` | `bigint` | NOT NULL, FK `branches.id` | Chi nhánh sở hữu; không đổi sau khi tạo | UC-F11.1, 2 |
| `room_id` | `bigint` | FK `rooms.id` | Phòng đặt máy; không bắt buộc; cùng chi nhánh, `ACTIVE` khi gắn (BR-F11-04) | UC-F11.1, 2 |
| `code` | `varchar(50)` | UNIQUE `uq_equipment_code` | Mã tài sản dán trên máy; rỗng lưu `NULL` (R5) | UC-F11.1, 2 |
| `name` | `varchar(255)` | NOT NULL | Tên thiết bị | UC-F11.1, 2 |
| `type` | `varchar(50)` | | Loại máy, chữ tự do (ví dụ "Cardio", "Tạ") | UC-F11.1, 2 |
| `status` | `varchar(20)` | NOT NULL, CHECK IN (`GOOD`,`BROKEN`,`MAINTENANCE`,`RETIRED`), mặc định `GOOD` | Chỉ đổi theo phiếu hoặc thanh lý (BR-F11-05) | UC-F11.1–4 |
| `purchased_at` | `date` | | Ngày mua, không sau hôm nay (BR-F11-03) | UC-F11.2 |
| `created_at`, `updated_at` | `timestamptz` | NOT NULL | UTC | |

#### `maintenance_logs` (V2_04)

| Tên cột | Kiểu dữ liệu | Ràng buộc | Ý nghĩa / Ghi chú | Dùng ở |
| --- | --- | --- | --- | --- |
| `id` | `bigint` | PK | Mã phiếu | UC-F11.3–5 |
| `equipment_id` | `bigint` | NOT NULL, FK `equipment.id`; chỉ mục `ix_maintenance_logs_equipment_id` | Chi nhánh của phiếu lấy qua thiết bị (quy tắc mã số 9) | UC-F11.3–5 |
| `reported_by` | `bigint` | NOT NULL, FK `users.id` | Người báo hỏng, hoặc quản lý tạo lịch (BR-F11-14) | UC-F11.3, 4 |
| `issue` | `text` | NOT NULL | Mô tả lỗi hoặc nội dung bảo trì, tối đa 1.000 ký tự (kiểm ở DTO) | UC-F11.3, 4 |
| `status` | `varchar(20)` | NOT NULL, CHECK IN (`REPORTED`,`SCHEDULED`,`IN_PROGRESS`,`DONE`), mặc định `REPORTED` | Xem mục 5.2 | UC-F11.3–5 |
| `scheduled_date` | `date` | | Ngày hẹn (giờ Việt Nam); bắt buộc khi `SCHEDULED` | UC-F11.4, 5 |
| `completed_date` | `date` | | Ngày hoàn tất; bắt buộc khi `DONE` | UC-F11.4 |
| `cost` | `integer` | CHECK `cost IS NULL OR cost >= 0` | Chi phí VND, không bắt buộc | UC-F11.4 |
| `created_at`, `updated_at` | `timestamptz` | NOT NULL | `created_at` đổi ra ngày Việt Nam = "ngày báo hỏng" (R8) | UC-F11.4, 5 |

#### `rooms` (V2_02) – chỉ đọc

| Tên cột | Kiểu dữ liệu | Ràng buộc | Ý nghĩa / Ghi chú | Dùng ở |
| --- | --- | --- | --- | --- |
| `id` | `bigint` | PK | | UC-F11.6 |
| `branch_id` | `bigint` | NOT NULL, FK | | UC-F11.6 |
| `name` | `varchar(100)` | NOT NULL, UNIQUE (`branch_id`, `name`) | | UC-F11.6 |
| `type` | `varchar(50)` | | `GYM_FLOOR`, `STUDIO`, `PT_ROOM` | UC-F11.6 |
| `capacity` | `integer` | NOT NULL, CHECK `> 0` | F8 dùng để kiểm sức chứa lớp | UC-F11.6 |
| `status` | `varchar(20)` | NOT NULL, CHECK IN (`ACTIVE`,`INACTIVE`) | | UC-F11.6 |

#### Bảng khác F11 đọc hoặc ghi

| Bảng | Cột | F11 làm gì | Dùng ở |
| --- | --- | --- | --- |
| `staff` | `user_id`, `branch_id`, `full_name` | Đọc chi nhánh người gọi (qua `StaffService`); tên người báo (R7) | Mọi UC |
| `users` | `email` | Tên người báo khi là chủ chuỗi (R7) | UC-F11.5 |
| `branches` | `status` | Chủ chuỗi thêm thiết bị vào chi nhánh `ACTIVE` | UC-F11.2 |
| `audit_logs` | `action`, `entity`, `entity_id`, `old_value`, `new_value` | Ghi khi thanh lý, qua N3 (R9) | UC-F11.2 A1 |

### 5.2. Chuyển trạng thái

**Phiếu bảo trì (`maintenance_logs.status`, BR-F11-08):**

```
(báo hỏng) ─▶ REPORTED ──hẹn ngày──▶ SCHEDULED ──hẹn lại──▶ SCHEDULED
                 │                      │
(tạo lịch, BR-F11-14) ──────────────────┘
                 │                      │
                 ├──bắt đầu sửa─────────┴──▶ IN_PROGRESS ──hoàn tất──▶ DONE
                 └──hoàn tất (REPORTED, SCHEDULED cũng được)────────▶ DONE
```

**Thiết bị (`equipment.status`, BR-F11-05) theo phiếu:**

| Sự kiện | Trạng thái thiết bị sau |
| --- | --- |
| Báo hỏng (tạo phiếu `REPORTED`, hoặc gộp vào phiếu `SCHEDULED` hẹn trước khi máy đang `GOOD`) | `BROKEN` |
| Quản lý tạo lịch cho máy tốt | giữ `GOOD` |
| Hẹn ngày, hẹn lại | giữ nguyên |
| Bắt đầu sửa | `MAINTENANCE` |
| Hoàn tất | `GOOD` |
| Thanh lý (không còn phiếu mở) | `RETIRED` (cuối) |

**Gộp báo hỏng** (UC-F11.3 A1): nối vào `issue` dòng `"
[Báo hỏng dd/MM/yyyy – <tên>] <mô tả>"`; `status`, `scheduled_date`, `reported_by` của phiếu giữ nguyên.

**Ẩn chi phí** (BR-F11-15): DTO trả `cost = null` khi người gọi là `RECEPTIONIST` hoặc `TRAINER`.

**Bất biến** (kiểm thử dùng): thiết bị có tối đa một phiếu mở; `BROKEN` ⇒ có phiếu `REPORTED` hoặc `SCHEDULED`; `MAINTENANCE` ⇔ có phiếu `IN_PROGRESS`; `RETIRED` ⇒ không có phiếu mở.

### 5.3. Kiểm tra dữ liệu (validation)

| Trường | Quy tắc | Lỗi |
| --- | --- | --- |
| `name` | Bắt buộc, không rỗng, tối đa 255 ký tự | 400 |
| `code`, `type` | Tối đa 50 ký tự; `code` cắt khoảng trắng, rỗng thành `NULL` | 400 |
| `code` | Không trùng thiết bị khác (toàn hệ thống) | 409 |
| `roomId` | Số dương; phòng cùng chi nhánh, `ACTIVE` | 400 / 422 |
| `purchasedAt` | `yyyy-MM-dd`; `≤ hôm nay` | 400 / 422 |
| `branchId` (chủ chuỗi thêm thiết bị) | Bắt buộc với chủ chuỗi; chi nhánh `ACTIVE` | 400 / 422 |
| `issue` | Bắt buộc, không rỗng, tối đa 1.000 ký tự | 400 |
| `scheduledDate` | Bắt buộc khi hẹn, tạo lịch; `≥ hôm nay` | 400 / 422 |
| `completedDate` | Bắt buộc khi hoàn tất; `ngày báo hỏng ≤ completedDate ≤ hôm nay` | 400 / 422 |
| `cost` | Số nguyên `≥ 0`, không bắt buộc; khi `falseAlarm = true` bắt buộc `0` (bỏ trống đặt về `0`) | 400 / 422 |
| `falseAlarm` | `boolean`, không bắt buộc, mặc định `false`; khi `true` server thêm tiền tố `"Báo nhầm: "` vào đầu `issue` nếu chưa có | — |
| `status` (bộ lọc) | Thuộc enum tương ứng | 400 |
| `from`, `to` (bộ lọc lịch) | `from ≤ to` | 400 |
| Trường `status`, `branchId` khi sửa thiết bị | Bỏ qua (không có trong DTO sửa) | — |

---

## 6. Tích hợp với chức năng liên quan

- **N1 (S3-10, Anh Tú):** route `/thiet-bi`, quyền truy cập, mục menu "Thiết bị", trang tạm `equipment/pages/EquipmentPage.tsx`. Vai trò của route giữ như bảng màn hình (QL, LT, HLV; SA), bỏ chữ "chờ SRS".
- **N3 (S3-12, Đức Việt):** `AuditLogService.record(...)` cho BR-F11-12.
- **N4 (S3-13, Phú Trọng):** dữ liệu mẫu thiết bị, phiếu bảo trì (danh sách ở mục 8.2).
- **F8 (S3-45, Gia Bảo):** M-04 dùng `GET /api/v1/rooms`. API này phải gộp trước 03/12.
- **`StaffService` (Trọng Việt):** dùng `requireActiveStaff` để lấy chi nhánh của nhân viên, không sửa.

---

## 7. API

Mục này là **mục G** (API) của các UC ở mục 3. Mọi API có `Authorization: Bearer <access_token>`, lỗi trả `ProblemDetail` tiếng Việt.

Vai trò viết tắt: LT = Lễ tân, HLV = Huấn luyện viên, QL = Quản lý chi nhánh, CC = Chủ chuỗi. Hội viên gọi mọi API dưới đây nhận `403`.

| # | Phương thức và đường dẫn | Vai trò | UC |
| --- | --- | --- | --- |
| 1 | `GET /api/v1/rooms` | LT, HLV, QL, CC | UC-F11.6 |
| 2 | `GET /api/v1/equipment` | LT, HLV, QL, CC | UC-F11.1 |
| 3 | `POST /api/v1/equipment` | QL, CC | UC-F11.2 |
| 4 | `PUT /api/v1/equipment/{id}` | QL, CC | UC-F11.2 |
| 5 | `POST /api/v1/equipment/{id}/retire` | QL, CC | UC-F11.2 A1 |
| 6 | `POST /api/v1/equipment/{id}/breakdowns` | LT, HLV, QL, CC | UC-F11.3 |
| 7 | `POST /api/v1/equipment/{id}/maintenance-logs` | QL, CC | UC-F11.4 A2 |
| 8 | `GET /api/v1/equipment/{id}/maintenance-logs` | LT, HLV, QL, CC | UC-F11.5 (lịch sử) |
| 9 | `GET /api/v1/maintenance-logs` | LT, HLV, QL, CC | UC-F11.5 (lịch bảo trì) |
| 10 | `POST /api/v1/maintenance-logs/{id}/schedule` | QL, CC | UC-F11.4 |
| 11 | `POST /api/v1/maintenance-logs/{id}/start` | QL, CC | UC-F11.4 |
| 12 | `POST /api/v1/maintenance-logs/{id}/complete` | QL, CC | UC-F11.4 |

### 7.1. Danh sách phòng

`GET /api/v1/rooms?branchId=1&includeInactive=false`

- `branchId`: chỉ chủ chuỗi dùng; nhân viên khác bị bỏ qua, luôn nhận phòng chi nhánh mình (BR-F11-13). Chủ chuỗi không truyền thì nhận mọi chi nhánh.
- `includeInactive`: mặc định `false`.

`200 OK` (mảng, không phân trang; xếp theo `branchId`, rồi `name`):

```json
[
  { "id": 2, "branchId": 1, "name": "Khu Gym", "type": "GYM_FLOOR", "capacity": 100, "status": "ACTIVE" },
  { "id": 1, "branchId": 1, "name": "Studio Yoga", "type": "STUDIO", "capacity": 30, "status": "ACTIVE" }
]
```

Lỗi: `400` (`branchId` bằng 0 hoặc âm), `401`, `403`, `404` (chủ chuỗi truyền `branchId` không tồn tại).

### 7.2. Danh sách thiết bị

`GET /api/v1/equipment?roomId=2&status=BROKEN&q=chạy&branchId=1&page=0&size=20`

- Không truyền `status` thì trả mọi trạng thái trừ `RETIRED` (BR-F11-06).
- `q`: tìm trong tên và mã tài sản, không phân biệt hoa thường.

`200 OK`: `PageResponse`, mỗi phần tử:

```json
{
  "id": 11, "branchId": 1, "code": "TB-001", "name": "Máy chạy bộ T1", "type": "Cardio",
  "roomId": 2, "roomName": "Khu Gym", "status": "BROKEN", "purchasedAt": "2025-06-01",
  "openLog": { "id": 40, "status": "SCHEDULED", "scheduledDate": "2026-12-07", "issue": "Băng chạy bị trượt" }
}
```

`openLog` là `null` khi không có phiếu mở. Lỗi: `400` (bộ lọc sai), `401`, `403`.

### 7.3. Thêm thiết bị

`POST /api/v1/equipment`

```json
{ "name": "Máy chạy bộ T1", "code": "TB-001", "type": "Cardio", "roomId": 2, "purchasedAt": "2025-06-01", "branchId": 1 }
```

`branchId` bắt buộc với chủ chuỗi, bỏ qua với quản lý. `201 Created`: phần tử như mục 7.2, `status = "GOOD"`, `openLog = null`.

Lỗi: `400`; `401`; `403`; `409` mã tài sản trùng; `422` phòng không hợp lệ, ngày mua sau hôm nay, chi nhánh không hoạt động.

### 7.4. Sửa thiết bị

`PUT /api/v1/equipment/{id}` – body như mục 7.3, không có `branchId`. Gửi `status` thì bị bỏ qua.

`200 OK`: phần tử như mục 7.2. Lỗi: `400`; `403`; `404`; `409`; `422` (thêm: thiết bị đã thanh lý).

### 7.5. Thanh lý

`POST /api/v1/equipment/{id}/retire` – không có body.

`200 OK`: phần tử như mục 7.2, `status = "RETIRED"`. Lỗi: `403`; `404`; `422` đã thanh lý, hoặc còn phiếu mở.

### 7.6. Báo hỏng

`POST /api/v1/equipment/{id}/breakdowns`

```json
{ "issue": "Băng chạy bị trượt khi chạy trên 10 km/h" }
```

`201 Created`: phiếu như mục 7.8, `status = "REPORTED"`; kèm `equipmentStatus = "BROKEN"`.

Thiết bị `GOOD` đang có phiếu `SCHEDULED` hẹn trước (UC-F11.3 A1): `200 OK`, trả phiếu đã hẹn với `issue` đã nối thêm dòng báo hỏng, `equipmentStatus = "BROKEN"`.

Lỗi: `400`; `401`; `403`; `404`; `409` thiết bị đã `BROKEN` hoặc `MAINTENANCE`; `422` thiết bị đã thanh lý.

### 7.7. Quản lý tạo lịch bảo trì

`POST /api/v1/equipment/{id}/maintenance-logs`

```json
{ "issue": "Tra dầu băng chạy định kỳ", "scheduledDate": "2026-12-15" }
```

`201 Created`: phiếu như mục 7.8, `status = "SCHEDULED"`; `equipmentStatus` giữ nguyên (`GOOD`).

Lỗi: `400`; `403`; `404`; `409` đã có phiếu mở; `422` ngày hẹn trước hôm nay, thiết bị đã thanh lý.

### 7.8. Lịch sử bảo trì của một thiết bị

`GET /api/v1/equipment/{id}/maintenance-logs?page=0&size=20`

`200 OK`: `PageResponse`, sắp `createdAt` giảm dần, mỗi phần tử:

```json
{
  "id": 40, "equipmentId": 11, "equipmentName": "Máy chạy bộ T1", "equipmentCode": "TB-001", "roomName": "Khu Gym",
  "equipmentStatus": "GOOD", "issue": "Băng chạy bị trượt", "status": "DONE",
  "reportedBy": 7, "reportedByName": "Trần Văn HLV", "reportedDate": "2026-12-03",
  "scheduledDate": "2026-12-04", "completedDate": "2026-12-05", "cost": 350000,
  "createdAt": "2026-12-03T02:15:00Z"
}
```

`equipmentStatus` là trạng thái hiện tại của thiết bị, có trong mọi phản hồi phiếu (mục 7.6 đến 7.12). `cost` là `null` khi người gọi là lễ tân hoặc huấn luyện viên (BR-F11-15), ở cả mục 7.8, 7.9 và các phản hồi phiếu khác.

Lỗi: `401`, `403`, `404`.

### 7.9. Lịch bảo trì của chi nhánh

`GET /api/v1/maintenance-logs?status=SCHEDULED&from=2026-12-01&to=2026-12-31&branchId=1&page=0&size=20`

- Không truyền `status` thì trả mọi phiếu mở (`REPORTED`, `SCHEDULED`, `IN_PROGRESS`); truyền `DONE` để xem phiếu đã xong.
- `from`, `to` lọc theo `scheduledDate`; có lọc ngày thì phiếu chưa hẹn bị loại.
- Sắp: `scheduledDate` tăng dần, phiếu chưa hẹn cuối cùng, rồi `createdAt` (BR-F11-10).

`200 OK`: `PageResponse` phần tử như mục 7.8. Lỗi: `400` (`from` sau `to`, trạng thái sai), `401`, `403`.

### 7.10. Hẹn ngày, hẹn lại

`POST /api/v1/maintenance-logs/{id}/schedule`

```json
{ "scheduledDate": "2026-12-07" }
```

`200 OK`: phiếu như mục 7.8, kèm `equipmentStatus`. Lỗi: `400`; `403`; `404`; `409` phiếu `IN_PROGRESS`, `DONE` hoặc cập nhật đồng thời; `422` ngày trước hôm nay.

### 7.11. Bắt đầu sửa

`POST /api/v1/maintenance-logs/{id}/start` – không có body.

`200 OK`: phiếu `IN_PROGRESS`, `equipmentStatus = "MAINTENANCE"`. Lỗi: `403`; `404`; `409` phiếu đã `IN_PROGRESS` hoặc `DONE`.

### 7.12. Hoàn tất

`POST /api/v1/maintenance-logs/{id}/complete`

```json
{ "completedDate": "2026-12-05", "cost": 350000, "falseAlarm": false }
```

- `falseAlarm` (`boolean`, không bắt buộc, mặc định `false`): đánh dấu phiếu báo nhầm (máy thật ra không hỏng, mục 8.2 giả định 5). Gửi thiếu trường này thì API chạy như hoàn tất thường.
- Khi `falseAlarm = true`: chi phí bắt buộc bằng `0` (bỏ trống `cost` được tự đặt về `0`; gửi `cost > 0` trả `422` *"Phiếu báo nhầm phải có chi phí bằng 0."*). Server tự thêm tiền tố `"Báo nhầm: "` vào đầu `issue` nếu `issue` chưa bắt đầu bằng `"Báo nhầm"`.

`200 OK`: phiếu `DONE`, `equipmentStatus = "GOOD"`. Lỗi: `400` thiếu ngày, chi phí âm; `403`; `404`; `409` phiếu đã `DONE`; `422` ngày ngoài khoảng [ngày báo hỏng, hôm nay], hoặc `falseAlarm = true` với `cost > 0`.

---

## 8. Quyết định và giả định

### 8.1. Làm rõ yêu cầu (Clarifications)

#### Session 2026-12-02 (bước specify)

- Q: Huấn luyện viên có được báo hỏng không? → A: Có. Lễ tân, huấn luyện viên, quản lý, chủ chuỗi đều báo hỏng được; chỉ quản lý, chủ chuỗi lên lịch và cập nhật phiếu.
- Q: "Lịch bảo trì" là gì? → A: Hẹn ngày sửa cho máy đã báo hỏng, và quản lý tạo được lịch bảo trì cho máy đang tốt. Không có chu kỳ tự lặp.
- Q: API phòng có thêm, sửa, ngừng phòng không? → A: Không. Chỉ `GET /api/v1/rooms`, phòng lấy từ dữ liệu mẫu.

#### Session 2026-12-02 (bước clarify)

- Q: Máy đang tốt đã có lịch bảo trì hẹn trước mà bị hỏng, nhân viên bấm "Báo hỏng" thì sao? → A: Gộp vào phiếu đã hẹn: không tạo phiếu mới, máy chuyển `BROKEN`, mô tả lỗi nối vào nội dung phiếu kèm ngày và người báo.
- Q: Chi phí sửa có hiện cho lễ tân, huấn luyện viên không? → A: Không. API trả `cost` rỗng cho hai vai trò này; quản lý, chủ chuỗi thấy.

### 8.2. Giả định cần người duyệt xác nhận

> **Trưởng nhóm xác nhận 02/12:** đồng ý mọi giả định dưới đây (giả định 5 kèm điều kiện ghi ở cuối dòng). Các giả định này nay là quy tắc của chức năng; khi ghép SRS giữ nguyên mục này.

1. Báo hỏng đổi thiết bị sang `BROKEN` ngay, không chờ quản lý xác nhận.
2. Không thanh lý khi còn phiếu mở: máy không sửa được thì quản lý hoàn tất phiếu (ghi chi phí kiểm tra nếu có) rồi thanh lý.
3. Không gửi thông báo F10 khi có báo hỏng; quản lý xem lịch bảo trì trên M-11.
4. (Đã chốt ở mục Clarifications: máy có lịch hẹn trước mà hỏng thì gộp vào phiếu hẹn.)
5. Phiếu báo nhầm (máy thật ra không hỏng): quản lý hoàn tất phiếu với chi phí 0, không có trạng thái "hủy phiếu" riêng (ERD không có `CANCELLED` cho `maintenance_status`). **Điều kiện (chốt 02/12):** khi hoàn tất phiếu báo nhầm, quản lý ghi "Báo nhầm" ở đầu nội dung, để lịch sử bảo trì không bị hiểu là máy đã được sửa.
6. Dữ liệu mẫu (S3-13): khoảng 10 thiết bị ở 2 phòng của CN01 và 2 ở CN02, đủ 4 trạng thái; 5 phiếu bảo trì đủ 4 trạng thái, có phiếu `DONE` kèm chi phí.
