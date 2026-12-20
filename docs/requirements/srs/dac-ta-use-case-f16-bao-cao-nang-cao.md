# Đặc tả Use Case – F16: Báo cáo nâng cao

> Ghép từ specs/016-f16-bao-cao-nang-cao/ (spec.md, data-model.md, contracts/api.md) ngày 10/12/2026 (S3-06). Từ ngày này file này là bản chuẩn.
> Ghi chú "research Rn" trỏ tới lý do chọn thiết kế trong [research.md](../../../specs/016-f16-bao-cao-nang-cao/research.md), không ghép vào SRS.

- **Mã chức năng:** F16
- **Version:** v3 (Mục tiêu); phần báo cáo toàn chuỗi thuộc F18 (v4)
- **Người biên soạn:** Lê Phước Minh Quân (nháp do trưởng nhóm lập bằng Spec Kit, 02/12/2026)
- **Người duyệt chéo:** Nguyễn Trọng Việt
- **Tài liệu chuẩn tham chiếu:**
  - [Bản chốt phạm vi](../ban-chot-pham-vi.md) – bảng chức năng (dòng 58), vai trò Chủ chuỗi, Quản lý chi nhánh (dòng 30–31), Huấn luyện viên (dòng 120: hoa hồng chốt lúc xác nhận), Thanh toán (dòng 122–131), NF1, S3, S5
  - [ERD v2 (`erd-v2.dbml`)](../../design/erd/erd-v2.dbml) – `invoices`, `invoice_items` (ghi chú `discount_amount`: "Doanh thu theo gói (F16) … dùng amount − discount_amount"), `packages`, `memberships`, `pt_sessions.commission_amount`, `class_sessions`, `class_bookings`, `class_types`, `staff`
  - [Thiết kế dữ liệu](../../design/erd/thiet-ke-du-lieu.md) – ràng buộc "Giảm giá phân bổ xuống dòng" (dòng 132)
  - [Quy tắc mã nguồn](../../guides/quy-tac-ma-nguon.md) – "Báo cáo doanh thu dùng `LEFT JOIN` với `members`" (F6, F16)
  - [ADR 0012](../../decisions/0012-quy-uoc-ma-truy-vet.md)
  - Liên quan: [F6](dac-ta-use-case-f6-dashboard-co-ban.md) (BR-F6.2 toàn vẹn doanh thu, BR-F6.4 ngày giờ Việt Nam), [F5](dac-ta-use-case-f5-thanh-toan-tai-quay.md) (hoàn tiền), [F9](dac-ta-use-case-f9-huan-luyen-vien.md) (BR-F9.8 hoa hồng), [F12](dac-ta-use-case-f12-ban-hang-kho.md) (BR-F12-16), [F14](dac-ta-use-case-f14-khuyen-mai.md) (BR-F14-06), [F15](dac-ta-use-case-f15-bao-luu-va-chuyen-nhuong.md) (AC-F15.5.1-04)

---

## 1. Tổng quan chức năng

Dashboard F6 chỉ cho số liệu trong ngày. F16 cho quản lý xem số liệu **cả một kỳ** (ví dụ cả tháng 11) để biết gói nào bán chạy, huấn luyện viên nào dạy nhiều, lớp nào đông, và bao nhiêu hội viên quay lại gia hạn. Mọi báo cáo xuất được ra Excel và PDF để gửi chủ chuỗi hoặc in.

F16 gồm bốn báo cáo trên một màn hình M-16 (`/bao-cao`), mỗi báo cáo một tab:

| Báo cáo | Trả lời câu hỏi | Đọc từ |
| --- | --- | --- |
| Doanh thu theo gói | Gói nào bán được bao nhiêu, thu bao nhiêu tiền; tổng thu kỳ chia theo gói tập, bán hàng, phí chuyển nhượng | Hóa đơn `PAID` và dòng hóa đơn |
| Theo huấn luyện viên | Mỗi huấn luyện viên dạy bao nhiêu buổi PT, bao nhiêu buổi lớp, được bao nhiêu hoa hồng | Buổi PT, buổi lớp, chỗ đặt lớp |
| Theo lớp | Mỗi loại lớp (Yoga, Zumba…) có bao nhiêu buổi, lấp đầy bao nhiêu phần trăm, bao nhiêu người đến | Buổi lớp, chỗ đặt lớp |
| Tỷ lệ giữ chân | Trong các gói hết hạn trong kỳ, bao nhiêu phần trăm được hội viên gia hạn | Gói tập của hội viên |

F16 **chỉ đọc**: không tạo, sửa dữ liệu nào, không ghi nhật ký hoạt động.

**Vai trò:**

| Vai trò | Được làm |
| --- | --- |
| Quản lý chi nhánh | Xem và xuất bốn báo cáo của chi nhánh mình |
| Chủ chuỗi | Chọn một chi nhánh rồi xem và xuất như quản lý. Bỏ trống chi nhánh thì xem toàn chuỗi (cộng mọi chi nhánh), phần này do F18 thêm (S3-28, BR-F18-12) |
| Lễ tân, Huấn luyện viên, Hội viên | Không vào được M-16, mọi API F16 trả `403` |

**Ngoài phạm vi:** báo cáo toàn chuỗi (F18 thêm trên cùng API, BR-F18-12) và so sánh giữa chi nhánh (F18, S3-28); doanh thu theo từng sản phẩm, giá vốn, lãi gộp, xuất nhập tồn (F12 chỉ có tổng bán hàng trong F16); chi phí bảo trì (F11), lương (F13); dự báo, phân tích nguy cơ bỏ tập (bản chốt phạm vi dòng 137, không AI); gửi báo cáo tự động qua email; báo cáo đặt lịch chạy định kỳ.

---

## 2. Danh sách Use Case

| Mã UC | Tên Use Case | Tác nhân chính | Mức ưu tiên | Sprint thực hiện |
| --- | --- | --- | --- | --- |
| **UC-F16.1** | Xem báo cáo doanh thu theo gói | Quản lý chi nhánh, Chủ chuỗi | Cao | Sprint 3 |
| **UC-F16.2** | Xem báo cáo theo huấn luyện viên | Quản lý chi nhánh, Chủ chuỗi | Cao | Sprint 3 |
| **UC-F16.3** | Xem báo cáo theo lớp | Quản lý chi nhánh, Chủ chuỗi | Trung bình | Sprint 3 |
| **UC-F16.4** | Xem tỷ lệ giữ chân (tỷ lệ gia hạn) | Quản lý chi nhánh, Chủ chuỗi | Trung bình | Sprint 3 |
| **UC-F16.5** | Xuất báo cáo ra Excel và PDF | Quản lý chi nhánh, Chủ chuỗi | Cao | Sprint 3 |

UC-F16.1 đến UC-F16.4 dùng chung bộ lọc và quy tắc phân quyền (BR-F16-01, BR-F16-02). Các ngoại lệ chung (E1, E2, E3, E5 dưới đây) áp cho cả bốn, mỗi UC chỉ ghi phần riêng.

**Ngoại lệ chung của UC-F16.1 đến UC-F16.5:**
- **E1 – 400:** thiếu `from` hoặc `to`; sai định dạng ngày (`YYYY-MM-DD`); `branchId` không phải số dương. Chủ chuỗi không gửi `branchId` không phải lỗi: hệ thống trả báo cáo toàn chuỗi (BR-F16-01, BR-F18-12).
- **E2 – 401/403:** chưa đăng nhập (401); vai trò không phải Quản lý chi nhánh, Chủ chuỗi (403) *"Bạn không có quyền thực hiện thao tác này."*
- **E3 – 404:** chủ chuỗi chọn chi nhánh không tồn tại: *"Không tìm thấy chi nhánh."* (thông báo có sẵn của `BranchLookupService`, dùng chung với F6)
- **E5 – 422:** vi phạm BR-F16-02, mỗi trường hợp một thông báo:
  - `from` sau `to`: *"Ngày bắt đầu phải trước hoặc bằng ngày kết thúc."*
  - `to` sau hôm nay (giờ Việt Nam): *"Ngày kết thúc không được sau hôm nay."*
  - Kỳ dài hơn 366 ngày: *"Kỳ báo cáo tối đa 366 ngày."*

---

## 3. Đặc tả chi tiết từng Use Case

### 3.1. UC-F16.1: Xem báo cáo doanh thu theo gói

- **Mã UC:** UC-F16.1
- **Tác nhân chính:** Quản lý chi nhánh, Chủ chuỗi
- **Mô tả ngắn gọn:** Quản lý chọn kỳ, xem từng gói đã bán bao nhiêu lượt và thu bao nhiêu tiền, kèm tổng thu của kỳ chia theo ba loại dòng hóa đơn.

#### A. Tiền điều kiện
- Người dùng đã đăng nhập với vai trò `BRANCH_MANAGER` hoặc `SUPER_ADMIN`.

#### B. Hậu điều kiện
- **Thành công:** trả số liệu; không đổi dữ liệu.
- **Thất bại:** không đổi dữ liệu.

#### C. Luồng sự kiện chính
1. Quản lý mở M-16, tab "Theo gói". Màn hình điền sẵn kỳ từ ngày 1 tháng này đến hôm nay (BR-F16-02). Chủ chuỗi chọn thêm chi nhánh.
2. Hệ thống kiểm định dạng (E1), quyền và chi nhánh (E2, E3, BR-F16-01), kỳ báo cáo (E5, BR-F16-02).
3. Hệ thống lấy các hóa đơn `PAID` của chi nhánh có ngày thanh toán trong kỳ (BR-F16-03), gộp dòng `PACKAGE` theo gói (BR-F16-04).
4. Hệ thống trả bảng theo gói và ba dòng tổng theo loại (BR-F16-05).
5. Màn hình hiện biểu đồ cột doanh thu theo gói phía trên bảng (BR-F16-12).

#### D. Luồng thay thế và ngoại lệ
- **A1 – Kỳ không có hóa đơn nào:** bảng rỗng, ba dòng tổng bằng 0, màn hình hiện *"Không có số liệu trong kỳ đã chọn."*
- Ngoại lệ chung E1, E2, E3, E5 (mục 2).

#### E. Quy tắc nghiệp vụ liên quan
- BR-F16-01, BR-F16-02, BR-F16-03, BR-F16-04, BR-F16-05, BR-F16-10, BR-F16-12.

#### G. Thiết kế giao diện và API liên quan

- API liên quan: `GET /api/v1/reports/packages` (chi tiết xem mục 7).

#### H. User story và tiêu chí chấp nhận

##### US-F16.1.1: Quản lý xem doanh thu theo gói
- **User story:** Là **quản lý chi nhánh**, tôi muốn **xem mỗi gói bán được bao nhiêu và thu bao nhiêu trong một kỳ**, để **biết gói nào nên đẩy mạnh, gói nào nên ngừng bán**.
- **BR liên quan:** BR-F16-01 đến BR-F16-05, BR-F16-10, BR-F16-12
- **Version / Sprint:** v3 / Sprint 3
- **Issue:** Không có issue riêng (ADR 0015)
- **Tiêu chí chấp nhận:**
  - **AC-F16.1.1-01: Gộp theo gói, trừ giảm giá** (BR-F16-04)
    - **Given** Chi nhánh 1, tháng 11/2026 có 3 hóa đơn `PAID`: hóa đơn A bán gói "Gym 1 tháng" 500.000 đ; hóa đơn B bán gói "Gym 1 tháng" 500.000 đ, giảm 50.000 đ; hóa đơn C bán gói "PT 10 buổi" 3.000.000 đ
    - **When** Quản lý chi nhánh 1 xem kỳ 01/11/2026–30/11/2026
    - **Then** Trả `200`; dòng "Gym 1 tháng": số lượt bán 2, trước giảm 1.000.000, giảm giá 50.000, doanh thu 950.000; dòng "PT 10 buổi": 1, 3.000.000, 0, 3.000.000; "PT 10 buổi" đứng trước vì doanh thu lớn hơn
  - **AC-F16.1.1-02: Chỉ tính hóa đơn đã thanh toán** (BR-F16-03)
    - **Given** Trong kỳ có thêm một hóa đơn `PENDING`, một `CANCELLED`, một `REFUNDED` cùng bán gói "Gym 1 tháng"
    - **When** Xem cùng kỳ như AC-01
    - **Then** Dòng "Gym 1 tháng" vẫn là 2 lượt, 950.000 đ
  - **AC-F16.1.1-03: Tính theo ngày thanh toán, giờ Việt Nam** (BR-F16-02, BR-F16-03)
    - **Given** Hóa đơn D lập 31/10/2026, thanh toán lúc 00:30 ngày 01/11/2026 giờ Việt Nam (17:30 ngày 31/10 UTC); hóa đơn E thanh toán 23:50 ngày 30/11/2026 giờ Việt Nam
    - **When** Xem kỳ 01/11/2026–30/11/2026
    - **Then** Có cả D và E; xem kỳ 01/10/2026–31/10/2026 thì không có D
  - **AC-F16.1.1-04: Dòng tổng theo loại, gồm khách lẻ** (BR-F16-05)
    - **Given** Trong kỳ, ngoài AC-01 còn một hóa đơn bán hàng 60.000 đ không gắn hội viên (`member_id` rỗng) và một hóa đơn phí chuyển nhượng 200.000 đ
    - **When** Xem kỳ
    - **Then** Dòng tổng: Gói tập 3.950.000; Bán hàng 60.000; Phí chuyển nhượng 200.000; Tổng cộng 4.210.000, bằng tổng `invoices.total` các hóa đơn `PAID` trong kỳ
  - **AC-F16.1.1-05: Chỉ chi nhánh mình** (BR-F16-01)
    - **Given** Chi nhánh 2 có hóa đơn `PAID` bán "Gym 1 tháng" trong kỳ
    - **When** Quản lý chi nhánh 1 xem, gửi kèm `branchId = 2`
    - **Then** Số liệu chỉ của chi nhánh 1 (`branchId` bị bỏ qua), như AC-01
  - **AC-F16.1.1-06: Gói ngừng bán và hóa đơn 0 đồng vẫn hiện** (BR-F16-04)
    - **Given** Gói "Tập thử" giá 0 đ đã chuyển `INACTIVE`, trong kỳ bán 4 lượt
    - **When** Xem kỳ
    - **Then** Có dòng "Tập thử": 4 lượt, doanh thu 0; gói không bán lượt nào trong kỳ thì không có dòng
  - **AC-F16.1.1-07: Kỳ rỗng** (A1)
    - **Given** Chi nhánh không có hóa đơn `PAID` nào trong kỳ
    - **When** Xem kỳ
    - **Then** Trả `200`, danh sách gói rỗng, các dòng tổng bằng 0
  - **AC-F16.1.1-08: Biểu đồ cột doanh thu theo gói** (BR-F16-12)
    - **Given** Dữ liệu như AC-F16.1.1-01
    - **When** Quản lý mở tab "Theo gói" trên M-16
    - **Then** Biểu đồ có 2 cột theo thứ tự "PT 10 buổi", "Gym 1 tháng"; cột "PT 10 buổi" dài nhất; mỗi cột ghi tên gói và doanh thu dạng `3.000.000 đ`; kỳ rỗng thì biểu đồ hiện *"Không có số liệu trong kỳ đã chọn."*

##### US-F16.1.2: Lọc kỳ và chi nhánh dùng chung
- **User story:** Là **chủ chuỗi**, tôi muốn **chọn chi nhánh và kỳ cho mọi báo cáo**, để **xem riêng từng chi nhánh hoặc cả chuỗi**.
- **BR liên quan:** BR-F16-01, BR-F16-02, BR-F18-12
- **Version / Sprint:** v3 / Sprint 3
- **Issue:** Không có issue riêng (ADR 0015)
- **Tiêu chí chấp nhận:**
  - *Các AC của US-F16.1.2 kiểm một lần cho bộ lọc và phân quyền chung; kiểm thử chạy trên API theo gói, và lặp lại trên ba API xem còn lại cùng API xuất bằng kiểm thử có tham số.*
  - **AC-F16.1.2-01: Chủ chuỗi chọn chi nhánh** (BR-F16-01)
    - **Given** Chủ chuỗi đã đăng nhập; chi nhánh 2 có số liệu
    - **When** Xem báo cáo với `branchId = 2`
    - **Then** Trả `200`, số liệu của chi nhánh 2
  - **AC-F16.1.2-02: Chủ chuỗi bỏ trống chi nhánh xem toàn chuỗi; chi nhánh không tồn tại** (BR-F16-01, BR-F18-12)
    - **Given** Chủ chuỗi
    - **When** Gửi không có `branchId`; rồi gửi `branchId = 999` (không tồn tại)
    - **Then** Lần đầu trả `200`, `scope = CHAIN`, `branch` rỗng, số liệu cộng mọi chi nhánh (BR-F18-12); lần sau trả `404` *"Không tìm thấy chi nhánh."* (thông báo có sẵn của `BranchLookupService`, dùng chung với F6)
  - **AC-F16.1.2-03: Vai trò không được xem** (BR-F16-01)
    - **Given** Người gọi là lễ tân, huấn luyện viên, hội viên; hoặc không có token
    - **When** Gọi bất kỳ API F16
    - **Then** Lần lượt trả `403`, `403`, `403`, `401`
  - **AC-F16.1.2-04: Biên kỳ báo cáo** (BR-F16-02)
    - **Given** Hôm nay 02/12/2026
    - **When** Gửi `from = to = 02/12/2026`; `from = 02/12/2025, to = 02/12/2026` (366 ngày); `from = 01/12/2025, to = 02/12/2026` (367 ngày); `from = 05/11, to = 01/11`; `to = 03/12/2026`
    - **Then** Hai lần đầu trả `200`; ba lần sau trả `422` với thông báo tương ứng ở mục 2
  - **AC-F16.1.2-05: Thiếu hoặc sai định dạng ngày** (BR-F16-02)
    - **Given** Quản lý chi nhánh
    - **When** Không gửi `from`; gửi `to = 30/11/2026`
    - **Then** Trả `400`
  - **AC-F16.1.2-06: Chỉ đọc** (BR-F16-10)
    - **Given** Đếm số dòng mọi bảng nghiệp vụ và `audit_logs` trước khi gọi
    - **When** Gọi lần lượt bốn API xem và một API xuất file
    - **Then** Số dòng không đổi

---

### 3.2. UC-F16.2: Xem báo cáo theo huấn luyện viên

- **Mã UC:** UC-F16.2
- **Tác nhân chính:** Quản lý chi nhánh, Chủ chuỗi
- **Mô tả ngắn gọn:** Quản lý xem mỗi huấn luyện viên trong kỳ đã dạy bao nhiêu buổi PT, bao nhiêu buổi hội viên vắng, được bao nhiêu hoa hồng, dạy bao nhiêu buổi lớp và có bao nhiêu lượt học viên đến lớp.

#### A. Tiền điều kiện
- Như UC-F16.1.

#### B. Hậu điều kiện
- Như UC-F16.1.

#### C. Luồng sự kiện chính
1. Quản lý mở tab "Theo huấn luyện viên", chọn kỳ.
2. Hệ thống kiểm như UC-F16.1 bước 2.
3. Hệ thống đếm buổi PT và buổi lớp của chi nhánh trong kỳ theo từng huấn luyện viên (BR-F16-06), cộng hoa hồng đã chốt (BR-F16-07).
4. Hệ thống trả danh sách, sắp xếp theo số buổi PT đã dạy giảm dần, rồi theo họ tên.

#### D. Luồng thay thế và ngoại lệ
- **A1 – Huấn luyện viên không có hoạt động trong kỳ:** vẫn hiện nếu đang `ACTIVE` ở chi nhánh, mọi cột bằng 0.
- Ngoại lệ chung E1, E2, E3, E5 (mục 2).

#### E. Quy tắc nghiệp vụ liên quan
- BR-F16-01, BR-F16-02, BR-F16-06, BR-F16-07, BR-F16-10.

#### G. Thiết kế giao diện và API liên quan

- API liên quan: `GET /api/v1/reports/trainers` (chi tiết xem mục 7).

#### H. User story và tiêu chí chấp nhận

##### US-F16.2.1: Quản lý xem hoạt động của huấn luyện viên
- **User story:** Là **quản lý chi nhánh**, tôi muốn **xem số buổi dạy và hoa hồng của từng huấn luyện viên trong kỳ**, để **đánh giá và xếp lịch huấn luyện viên**.
- **BR liên quan:** BR-F16-01, BR-F16-02, BR-F16-06, BR-F16-07, BR-F16-10
- **Version / Sprint:** v3 / Sprint 3
- **Issue:** Không có issue riêng (ADR 0015)
- **Tiêu chí chấp nhận:**
  - **AC-F16.2.1-01: Đếm buổi PT theo trạng thái và cộng hoa hồng** (BR-F16-06, BR-F16-07)
    - **Given** Huấn luyện viên An (chi nhánh 1) trong tháng 11/2026 có 5 buổi PT `DONE` (hoa hồng mỗi buổi 30.000 đ), 1 buổi `NO_SHOW`, 2 buổi `CANCELLED`, 1 buổi `BOOKED` đã qua giờ chưa xác nhận
    - **When** Quản lý xem kỳ 01/11/2026–30/11/2026
    - **Then** Dòng An: PT đã dạy 5, hội viên vắng 1, chưa xác nhận 1, hoa hồng 150.000; buổi `CANCELLED` không hiện ở cột nào
  - **AC-F16.2.1-02: Hoa hồng lấy đúng số đã chốt** (BR-F16-07)
    - **Given** Buổi PT `DONE` có `commission_amount = 30.000`; sau đó tỷ lệ hoa hồng của An đổi từ 10% sang 15%
    - **When** Xem kỳ có buổi đó
    - **Then** Buổi đó vẫn cộng 30.000 vào hoa hồng
  - **AC-F16.2.1-03: Buổi lớp và lượt đến lớp** (BR-F16-06)
    - **Given** An dạy 4 buổi lớp trong kỳ: 3 buổi đã kết thúc (tổng 20 lượt `ATTENDED`, 3 lượt `NO_SHOW`), 1 buổi bị hủy
    - **When** Xem kỳ
    - **Then** Dòng An: buổi lớp đã dạy 3, lượt học viên đến lớp 20
  - **AC-F16.2.1-04: Huấn luyện viên không có hoạt động** (A1)
    - **Given** Huấn luyện viên Bình `ACTIVE` ở chi nhánh 1, không có buổi nào trong kỳ
    - **When** Xem kỳ
    - **Then** Có dòng Bình, mọi cột bằng 0
  - **AC-F16.2.1-05: Chỉ tính buổi ở chi nhánh đang xem** (BR-F16-01, BR-F16-06)
    - **Given** Huấn luyện viên An dạy 2 buổi PT `DONE` ở chi nhánh 2 trong kỳ
    - **When** Quản lý chi nhánh 1 xem
    - **Then** Hai buổi đó không cộng vào dòng An
  - **AC-F16.2.1-06: Buổi PT theo ngày tập, giờ Việt Nam** (BR-F16-02, BR-F16-06)
    - **Given** Buổi PT `DONE` bắt đầu 06:00 ngày 01/12/2026 giờ Việt Nam (23:00 ngày 30/11 UTC)
    - **When** Xem kỳ 01/11/2026–30/11/2026
    - **Then** Buổi đó không được tính
  - **AC-F16.2.1-07: Xác nhận muộn vẫn thuộc kỳ của ngày tập** (BR-F16-06, BR-F16-07)
    - **Given** Buổi PT tập 18:00 ngày 30/11/2026, quản lý xác nhận hộ ngày 01/12/2026 (`DONE`, hoa hồng 30.000 đ)
    - **When** Xem kỳ 01/11/2026–30/11/2026; rồi xem kỳ 01/12/2026–02/12/2026
    - **Then** Kỳ tháng 11 có buổi đó và 30.000 đ hoa hồng; kỳ tháng 12 không có

---

### 3.3. UC-F16.3: Xem báo cáo theo lớp

- **Mã UC:** UC-F16.3
- **Tác nhân chính:** Quản lý chi nhánh, Chủ chuỗi
- **Mô tả ngắn gọn:** Quản lý xem mỗi loại lớp trong kỳ có bao nhiêu buổi, tổng bao nhiêu chỗ, bao nhiêu chỗ được đặt, bao nhiêu người đến, để biết lớp nào nên mở thêm hay cắt bớt.

#### A. Tiền điều kiện
- Như UC-F16.1.

#### B. Hậu điều kiện
- Như UC-F16.1.

#### C. Luồng sự kiện chính
1. Quản lý mở tab "Theo lớp", chọn kỳ.
2. Hệ thống kiểm như UC-F16.1 bước 2.
3. Hệ thống gộp buổi lớp của chi nhánh trong kỳ theo loại lớp và tính các tỷ lệ (BR-F16-08).
4. Hệ thống trả danh sách, sắp xếp theo tỷ lệ lấp đầy giảm dần.

#### D. Luồng thay thế và ngoại lệ
- **A1 – Kỳ không có buổi lớp nào:** danh sách rỗng, màn hình hiện *"Không có số liệu trong kỳ đã chọn."*
- Ngoại lệ chung E1, E2, E3, E5 (mục 2).

#### E. Quy tắc nghiệp vụ liên quan
- BR-F16-01, BR-F16-02, BR-F16-08, BR-F16-10.

#### G. Thiết kế giao diện và API liên quan

- API liên quan: `GET /api/v1/reports/classes` (chi tiết xem mục 7).

#### H. User story và tiêu chí chấp nhận

##### US-F16.3.1: Quản lý xem mức lấp đầy của lớp
- **User story:** Là **quản lý chi nhánh**, tôi muốn **xem mỗi loại lớp lấp đầy bao nhiêu và có bao nhiêu người thật sự đến**, để **quyết định mở thêm hay cắt bớt lớp**.
- **BR liên quan:** BR-F16-01, BR-F16-02, BR-F16-08, BR-F16-10
- **Version / Sprint:** v3 / Sprint 3
- **Issue:** Không có issue riêng (ADR 0015)
- **Tiêu chí chấp nhận:**
  - **AC-F16.3.1-01: Gộp theo loại lớp và tính tỷ lệ** (BR-F16-08)
    - **Given** Lớp Yoga trong kỳ có 4 buổi đã kết thúc, mỗi buổi 20 chỗ; tổng 60 chỗ đặt không hủy, gồm 45 `ATTENDED`, 5 `NO_SHOW`, 10 `BOOKED` (chưa điểm danh)
    - **When** Quản lý xem kỳ
    - **Then** Dòng Yoga: số buổi 4, tổng chỗ 80, lượt đặt 60, có mặt 45, vắng 5, tỷ lệ lấp đầy 75,0%, tỷ lệ có mặt 90,0%
  - **AC-F16.3.1-02: Buổi bị hủy và chỗ đã hủy** (BR-F16-08)
    - **Given** Ngoài AC-01, Yoga có 1 buổi `CANCELLED` (mọi chỗ đặt bị hủy) và 7 chỗ đặt khác đã hủy ở các buổi còn lại
    - **When** Xem kỳ
    - **Then** Số buổi, tổng chỗ, lượt đặt như AC-01; cột "buổi bị hủy" bằng 1. Lớp Pilates trong kỳ chỉ có 1 buổi `CANCELLED`: có dòng Pilates với số buổi 0, tổng chỗ 0, buổi bị hủy 1, hai tỷ lệ `null`, đứng cuối danh sách
  - **AC-F16.3.1-03: Buổi chưa kết thúc không tính** (BR-F16-08)
    - **Given** Hôm nay 30/11/2026 lúc 17:00 giờ Việt Nam; buổi Zumba 18:00–19:00 cùng ngày
    - **When** Xem kỳ 01/11/2026–30/11/2026
    - **Then** Buổi Zumba 18:00 không được tính
  - **AC-F16.3.1-04: Không chia cho 0** (BR-F16-08)
    - **Given** Lớp Boxing có 2 buổi đã kết thúc, chưa ai đặt chỗ
    - **When** Xem kỳ
    - **Then** Tỷ lệ lấp đầy 0,0%; tỷ lệ có mặt rỗng (`null`), màn hình hiện "—"
  - **AC-F16.3.1-05: Buổi có đổi giờ** (BR-F16-08)
    - **Given** Buổi Yoga ngày 30/11 bị đổi giờ sang 01/12 (`RESCHEDULED`)
    - **When** Xem kỳ 01/11/2026–30/11/2026
    - **Then** Buổi đó không được tính trong kỳ tháng 11 (tính theo giờ bắt đầu thực tế)

---

### 3.4. UC-F16.4: Xem tỷ lệ giữ chân (tỷ lệ gia hạn)

- **Mã UC:** UC-F16.4
- **Tác nhân chính:** Quản lý chi nhánh, Chủ chuỗi
- **Mô tả ngắn gọn:** Quản lý xem trong các gói hết hạn trong kỳ, bao nhiêu phần trăm được hội viên mua gói mới cùng loại để tập tiếp. Đây là cách F16 đo "tỷ lệ giữ chân" (trưởng nhóm chốt 02/12).

#### A. Tiền điều kiện
- Như UC-F16.1.

#### B. Hậu điều kiện
- Như UC-F16.1.

#### C. Luồng sự kiện chính
1. Quản lý mở tab "Tỷ lệ giữ chân", chọn kỳ.
2. Hệ thống kiểm như UC-F16.1 bước 2.
3. Hệ thống lấy các gói bán tại chi nhánh có ngày hết hạn trong kỳ, xét từng gói đã được gia hạn hay chưa (BR-F16-09).
4. Hệ thống trả số gói hết hạn, số gói được gia hạn và tỷ lệ, tách theo loại gói `TIME`, `SESSION`, `PT` và dòng tổng.

#### D. Luồng thay thế và ngoại lệ
- **A1 – Không có gói hết hạn trong kỳ:** số gói bằng 0, tỷ lệ rỗng, màn hình hiện "—".
- Ngoại lệ chung E1, E2, E3, E5 (mục 2).

#### E. Quy tắc nghiệp vụ liên quan
- BR-F16-01, BR-F16-02, BR-F16-09, BR-F16-10.

#### G. Thiết kế giao diện và API liên quan

- API liên quan: `GET /api/v1/reports/retention` (chi tiết xem mục 7).

#### H. User story và tiêu chí chấp nhận

##### US-F16.4.1: Quản lý xem tỷ lệ gia hạn
- **User story:** Là **quản lý chi nhánh**, tôi muốn **biết bao nhiêu phần trăm hội viên gia hạn khi gói hết hạn**, để **đánh giá chất lượng phục vụ và chăm sóc hội viên sắp hết gói**.
- **BR liên quan:** BR-F16-01, BR-F16-02, BR-F16-09, BR-F16-10
- **Version / Sprint:** v3 / Sprint 3
- **Issue:** Không có issue riêng (ADR 0015)
- **Tiêu chí chấp nhận:**
  - **AC-F16.4.1-01: Tính tỷ lệ gia hạn theo loại gói** (BR-F16-09)
    - **Given** Chi nhánh 1 có 4 gói `TIME` hết hạn trong tháng 10/2026; 3 hội viên đã mua gói `TIME` mới bắt đầu không quá 30 ngày sau ngày hết hạn; 1 hội viên không mua
    - **When** Quản lý xem kỳ 01/10/2026–31/10/2026
    - **Then** Dòng `TIME`: hết hạn 4, gia hạn 3, tỷ lệ 75,0%
  - **AC-F16.4.1-02: Biên 30 ngày** (BR-F16-09)
    - **Given** Gói `TIME` hết hạn 10/10/2026 (`end_date`). Hội viên X mua gói mới bắt đầu 09/11/2026; hội viên Y mua gói mới bắt đầu 10/11/2026
    - **When** Xem kỳ tháng 10/2026
    - **Then** Gói của X tính là đã gia hạn (09/11 = 10/10 + 30 ngày); gói của Y không
  - **AC-F16.4.1-03: Gia hạn nối tiếp trước khi hết hạn** (BR-F16-09)
    - **Given** Gói `SESSION` hết hạn 20/10/2026; hội viên đã mua gói `SESSION` mới từ 15/10, gói mới bắt đầu 21/10 (gói nối tiếp `UPCOMING` rồi `ACTIVE`)
    - **When** Xem kỳ tháng 10/2026
    - **Then** Gói cũ tính là đã gia hạn
  - **AC-F16.4.1-04: Gói mới khác loại không tính** (BR-F16-09)
    - **Given** Gói `TIME` của hội viên hết hạn trong kỳ; hội viên chỉ mua gói `PT` sau đó
    - **When** Xem kỳ
    - **Then** Gói `TIME` tính là chưa gia hạn
  - **AC-F16.4.1-05: Gói mới chưa thanh toán hoặc nhận chuyển nhượng không tính** (BR-F16-09)
    - **Given** Ba gói `TIME` hết hạn trong kỳ. Hội viên thứ nhất có gói mới `PENDING` (chưa trả tiền); thứ hai có gói mới bị `CANCELLED`; thứ ba có gói `TIME` nhận chuyển nhượng từ người khác (F15)
    - **When** Xem kỳ
    - **Then** Cả ba gói đều tính là chưa gia hạn
  - **AC-F16.4.1-06: Gói không tính vào mẫu số** (BR-F16-09)
    - **Given** Trong kỳ có gói hết hạn ở trạng thái `TRANSFERRED` (đã chuyển nhượng) và gói `CANCELLED` (hoàn tiền)
    - **When** Xem kỳ
    - **Then** Hai gói này không tính vào số gói hết hạn
  - **AC-F16.4.1-07: Gói bán ở chi nhánh khác** (BR-F16-01, BR-F16-09)
    - **Given** Gói toàn chuỗi bán ở chi nhánh 2 (`sold_branch_id = 2`), hội viên tập ở chi nhánh 1, hết hạn trong kỳ
    - **When** Quản lý chi nhánh 1 xem
    - **Then** Gói đó không tính cho chi nhánh 1
  - **AC-F16.4.1-08: Không có gói hết hạn** (A1)
    - **Given** Kỳ không có gói nào hết hạn
    - **When** Xem kỳ
    - **Then** Trả `200`; mọi dòng hết hạn 0, gia hạn 0, tỷ lệ `null`
  - **AC-F16.4.1-09: Gói hết hạn chưa đủ 30 ngày** (BR-F16-09)
    - **Given** Hôm nay 02/12/2026; gói `TIME` hết hạn 25/11/2026, hội viên chưa mua gói mới
    - **When** Xem kỳ 01/11/2026–30/11/2026
    - **Then** Gói đó tính là chưa gia hạn; phản hồi có `pendingWindow = true` vì `to + 30 ngày` sau hôm nay, màn hình hiện ghi chú *"Hội viên còn tới 30 ngày sau ngày hết hạn để gia hạn, tỷ lệ của kỳ này có thể còn tăng."*
  - **AC-F16.4.1-10: Dòng tổng mọi loại gói** (BR-F16-09)
    - **Given** Kỳ 01/10/2026–31/10/2026 có 4 gói `TIME` (3 gia hạn), 0 gói `SESSION`, 2 gói `PT` (1 gia hạn); API trả `"total": { "expired": 6, "renewed": 4, "rate": 66.7 }` (bỏ khóa `packageType` khi rỗng theo mục 7.4)
    - **When** Mở tab **Tỷ lệ giữ chân** và tải báo cáo của kỳ đó
    - **Then** Dòng cuối bảng hiện nhãn in đậm *"Tất cả loại gói"* ở cột **Loại gói**, số `6`, `4` và tỷ lệ in đậm `66,7%`

---

### 3.5. UC-F16.5: Xuất báo cáo ra Excel và PDF

- **Mã UC:** UC-F16.5
- **Tác nhân chính:** Quản lý chi nhánh, Chủ chuỗi
- **Mô tả ngắn gọn:** Quản lý bấm "Xuất Excel" hoặc "Xuất PDF" trên tab đang xem. Hệ thống tạo file chứa đúng số liệu tab đó với cùng bộ lọc, trình duyệt tải file về.

#### A. Tiền điều kiện
- Như UC-F16.1.

#### B. Hậu điều kiện
- **Thành công:** trình duyệt tải về một file `.xlsx` hoặc `.pdf`; không đổi dữ liệu.
- **Thất bại:** không có file; không đổi dữ liệu.

#### C. Luồng sự kiện chính
1. Quản lý đang xem một tab (UC-F16.1 đến UC-F16.4), bấm "Xuất Excel" hoặc "Xuất PDF".
2. Hệ thống kiểm như UC-F16.1 bước 2 và kiểm loại báo cáo, định dạng file (E1).
3. Hệ thống tính số liệu như báo cáo tương ứng, rồi tạo file theo BR-F16-11.
4. Hệ thống trả file với tên theo BR-F16-11, trình duyệt tải về.

#### D. Luồng thay thế và ngoại lệ
- **A1 – Báo cáo rỗng:** vẫn tạo file, có phần đầu (tên báo cáo, chi nhánh, kỳ) và dòng *"Không có số liệu trong kỳ đã chọn."*
- **E1 – 400 (thêm):** loại báo cáo không phải `packages`, `trainers`, `classes`, `retention`: *"Loại báo cáo không hợp lệ."*; định dạng thiếu hoặc không phải `xlsx`, `pdf`: *"Định dạng file phải là xlsx hoặc pdf."*
- Ngoại lệ chung E1, E2, E3, E5 (mục 2).

#### E. Quy tắc nghiệp vụ liên quan
- BR-F16-01, BR-F16-02, BR-F16-11, BR-F16-10.

#### G. Thiết kế giao diện và API liên quan

- API liên quan: `GET /api/v1/reports/{type}/export` (chi tiết xem mục 7).

#### H. User story và tiêu chí chấp nhận

##### US-F16.5.1: Quản lý xuất báo cáo
- **User story:** Là **quản lý chi nhánh**, tôi muốn **xuất báo cáo đang xem ra Excel hoặc PDF**, để **gửi chủ chuỗi, lưu hồ sơ hoặc in ra họp**.
- **BR liên quan:** BR-F16-01, BR-F16-02, BR-F16-10, BR-F16-11
- **Version / Sprint:** v3 / Sprint 3
- **Issue:** Không có issue riêng (ADR 0015)
- **Tiêu chí chấp nhận:**
  - **AC-F16.5.1-01: Xuất Excel khớp số trên màn hình** (BR-F16-11)
    - **Given** Dữ liệu như AC-F16.1.1-04, chi nhánh 1, mã chi nhánh `CN01`
    - **When** Quản lý xuất báo cáo theo gói kỳ 01/11/2026–30/11/2026, định dạng `xlsx`
    - **Then** Trả `200`, file `bao-cao-theo-goi-CN01-2026-11-01-2026-11-30.xlsx`; phần đầu có tên báo cáo, tên chi nhánh, kỳ, người xuất, thời điểm xuất (giờ Việt Nam); các dòng và dòng tổng đúng như API xem; ô tiền là số nguyên (không phải chữ), cộng được trong Excel
  - **AC-F16.5.1-02: Xuất PDF tiếng Việt** (BR-F16-11)
    - **Given** Dữ liệu như AC-F16.3.1-01
    - **When** Xuất báo cáo theo lớp, định dạng `pdf`
    - **Then** Trả `200`, file `.pdf` hiện đúng chữ tiếng Việt có dấu, cùng các cột và số như API xem
  - **AC-F16.5.1-03: Đủ bốn loại báo cáo** (BR-F16-11)
    - **Given** Có số liệu cho cả bốn báo cáo
    - **When** Xuất từng loại `packages`, `trainers`, `classes`, `retention` ở cả hai định dạng
    - **Then** Cả 8 lần đều trả `200`, đúng loại file và đúng tên file
  - **AC-F16.5.1-04: Tham số sai** (E1)
    - **Given** Quản lý chi nhánh
    - **When** Gửi định dạng `csv`; hoặc loại báo cáo `products`
    - **Then** Trả `400`
  - **AC-F16.5.1-05: Phân quyền và kỳ áp cả khi xuất** (BR-F16-01, BR-F16-02)
    - **Given** Lễ tân đã đăng nhập; quản lý gửi kỳ 01/01/2025–30/11/2026 (699 ngày, ngày kết thúc không sau hôm nay)
    - **When** Gọi xuất file
    - **Then** Lễ tân nhận `403`; quản lý nhận `422` *"Kỳ báo cáo tối đa 366 ngày."*

---

## 4. Quy tắc áp dụng chung

- **BR-F16-01:** Phân quyền (S3), giống Dashboard F6:
  - `BRANCH_MANAGER`: luôn xem chi nhánh của mình (`staff.branch_id`); `branchId` gửi lên bị bỏ qua.
  - `SUPER_ADMIN`: gửi `branchId` để xem một chi nhánh; chi nhánh không tồn tại trả `404`. Chi nhánh `INACTIVE` vẫn xem được để xem số liệu cũ. Bỏ trống `branchId` thì xem toàn chuỗi (`scope = CHAIN`) theo BR-F18-12 của F18 (S3-28); câu "chủ chuỗi bắt buộc gửi `branchId`, thiếu trả `400`" của bản trước không còn áp dụng.
  - `RECEPTIONIST`, `TRAINER`, `MEMBER`: `403` trên mọi API F16.
- **BR-F16-02:** Kỳ báo cáo gồm `from` và `to` là **ngày theo giờ Việt Nam**, tính cả hai ngày. Thời điểm (`timestamptz`) được đổi sang ngày Việt Nam trước khi so (như BR-F6.4); mốc "hôm nay" do ứng dụng tính, không dùng `CURRENT_DATE` của PostgreSQL. Ràng buộc kiểm **theo thứ tự**, gặp lỗi đầu tiên thì dừng và trả thông báo của lỗi đó: (1) `from ≤ to`; (2) `to ≤ hôm nay`; (3) `to − from + 1 ≤ 366` ngày. Giới hạn 366 ngày là hằng số trong mã (bản chốt không có dấu `*`), để báo cáo phản hồi kịp NF1 và vừa một năm nhuận. Màn hình mặc định từ ngày 1 tháng hiện tại đến hôm nay.
- **BR-F16-03:** Doanh thu chỉ tính hóa đơn `invoices.status = PAID`, chi nhánh là `invoices.branch_id`, ngày là ngày Việt Nam của `invoices.paid_at`. Hóa đơn `PENDING`, `CANCELLED`, `REFUNDED` không tính. Truy vấn dùng `LEFT JOIN members` để không bỏ sót hóa đơn khách lẻ, hóa đơn bán hàng (`member_id` rỗng, BR-F12-16). Với cùng một ngày, "Tổng cộng" của F16 bằng doanh thu ngày đó trên Dashboard F6 (F6 cộng `payments.amount` theo `payments.paid_at`; mỗi hóa đơn `PAID` có một phiếu thu, `invoices.paid_at` gán cùng lúc), để người kiểm thử đối chiếu được. Báo cáo đọc trạng thái **hiện tại**: hóa đơn bị hoàn tiền sau kỳ thì không còn trong báo cáo của kỳ đó nữa, vì hoàn tiền chỉ để sửa thu nhầm (bản chốt phạm vi dòng 131).
- **BR-F16-04:** Báo cáo theo gói gộp các dòng `invoice_items.item_type = PACKAGE` theo `package_id`. Mỗi gói: mã gói, tên gói (tên hiện tại trong `packages`), loại (`TIME`, `SESSION`, `PT`), số lượt bán = tổng `quantity`, trước giảm = tổng `amount`, giảm giá = tổng `discount_amount`, doanh thu = tổng `amount − discount_amount` (ERD, F14 BR-F14-06). Gói đã ngừng bán (`INACTIVE`) và hóa đơn 0 đồng vẫn tính. Gói không bán lượt nào trong kỳ thì không có dòng. Sắp xếp doanh thu giảm dần, bằng nhau thì theo mã gói.
- **BR-F16-05:** Báo cáo theo gói có thêm ba dòng tổng theo `item_type`: "Gói tập" (`PACKAGE`), "Bán hàng" (`PRODUCT`), "Phí chuyển nhượng" (`TRANSFER_FEE`), mỗi dòng là tổng `amount − discount_amount`; và "Tổng cộng" = tổng ba dòng, bằng tổng `invoices.total` của các hóa đơn tính ở BR-F16-03 (trưởng nhóm chốt 02/12). F16 không có báo cáo theo từng sản phẩm.
- **BR-F16-06:** Báo cáo theo huấn luyện viên, chi nhánh đang xem:
  - **Danh sách:** nhân viên có `users.role = TRAINER` và `staff.branch_id` = chi nhánh, đang `ACTIVE`; cộng thêm huấn luyện viên khác (đã nghỉ, chi nhánh khác) nếu có buổi PT hoặc buổi lớp tại chi nhánh trong kỳ.
  - **Buổi PT:** `pt_sessions.branch_id` = chi nhánh, ngày Việt Nam của `start_at` (ngày tập) trong kỳ, kể cả buổi xác nhận muộn sang ngày sau (chốt 02/12). Không dùng `confirmed_at`. Cột "PT đã dạy" = số buổi `DONE`; "hội viên vắng" = `NO_SHOW`; "chưa xác nhận" = `BOOKED` có `end_at` trước thời điểm xem. Buổi `CANCELLED` không đếm.
  - **Buổi lớp:** `class_sessions.branch_id` = chi nhánh, `trainer_id` là huấn luyện viên (người dạy thực tế, đã tính dạy thay), ngày Việt Nam của `start_at` trong kỳ, `status ≠ CANCELLED`, `end_at` trước thời điểm xem. Cột "buổi lớp đã dạy" = số buổi; "lượt đến lớp" = số `class_bookings` `ATTENDED` của các buổi đó.
  - Sắp xếp theo "PT đã dạy" giảm dần, rồi họ tên.
- **BR-F16-07:** Hoa hồng của huấn luyện viên = tổng `pt_sessions.commission_amount` của các buổi `DONE` ở BR-F16-06. F16 **không tự tính lại** hoa hồng; số đã chốt lúc xác nhận buổi (F9, bản chốt phạm vi dòng 120) là nguồn duy nhất, để báo cáo khớp bảng lương F13 (trưởng nhóm chốt 02/12). Hoa hồng thuộc kỳ của ngày tập như BR-F16-06; F13 cần dùng cùng mốc để hoa hồng tháng ở báo cáo và bảng lương bằng nhau (ghi vào đặc tả F13). Bảng lương F13 là lương của **người**, báo cáo F16 là hoa hồng phát sinh **tại chi nhánh**: hai số chỉ bằng nhau khi huấn luyện viên không chuyển chi nhánh trong tháng (chuyển chi nhánh có từ v4, F18), vì `pt_sessions.branch_id` là chi nhánh của huấn luyện viên lúc đặt buổi (trưởng nhóm chốt 02/12). Lỗi G1 ở F9 (hoa hồng gói nhận chuyển nhượng) đã được sửa trong F9 nên các buổi xác nhận đều có hoa hồng đúng.
- **BR-F16-08:** Báo cáo theo lớp gộp theo `class_sessions.class_type_id`, chi nhánh đang xem, ngày Việt Nam của `start_at` trong kỳ (giờ bắt đầu thực tế, kể cả buổi đã đổi giờ). Cho mỗi loại lớp:
  - **Số buổi** = buổi `status ≠ CANCELLED` có `end_at` trước thời điểm xem (mã F8 hiện không chuyển buổi sang `COMPLETED`, nên dựa vào giờ kết thúc). **Buổi bị hủy** = buổi `CANCELLED` trong kỳ.
  - **Tổng chỗ** = tổng `capacity` của các buổi được tính. **Lượt đặt** = chỗ đặt `status ≠ CANCELLED` của các buổi đó. **Có mặt** = `ATTENDED`. **Vắng** = `NO_SHOW`.
  - **Tỷ lệ lấp đầy** = lượt đặt ÷ tổng chỗ. **Tỷ lệ có mặt** = có mặt ÷ (có mặt + vắng); chỗ `BOOKED` chưa điểm danh không tính vào tỷ lệ này.
  - Tỷ lệ là phần trăm làm tròn 1 chữ số thập phân (làm tròn nửa lên). Mẫu số bằng 0 thì tỷ lệ rỗng (`null`), màn hình hiện "—".
  - Loại lớp có ít nhất một buổi trong kỳ (kể cả chỉ có buổi `CANCELLED`) thì có dòng; loại lớp không có buổi nào trong kỳ thì không có dòng.
  - Sắp xếp tỷ lệ lấp đầy giảm dần (`null` xếp cuối), rồi tên loại lớp.
- **BR-F16-09:** **Tỷ lệ giữ chân** là **tỷ lệ gia hạn** (trưởng nhóm chốt 02/12):
  - **Gói xét (mẫu số):** `memberships` có `sold_branch_id` = chi nhánh, `end_date` trong kỳ, `status` ∈ {`ACTIVE`, `FROZEN`, `EXPIRED`}. Không xét gói `TRANSFERRED` (đã sang người khác), `CANCELLED` (hoàn tiền, hủy), `PENDING`, `UPCOMING`.
  - **Đã gia hạn (tử số):** có gói khác `m2` cùng `member_id`, cùng `package_type`, `m2.invoice_item_id` có giá trị (mua bằng hóa đơn, không phải nhận chuyển nhượng), `m2.status` ∈ {`UPCOMING`, `ACTIVE`, `FROZEN`, `EXPIRED`, `TRANSFERRED`} (đã thanh toán), `m2.start_date > m.start_date` và `m2.start_date ≤ m.end_date + 30 ngày`. Gói mới không bắt buộc cùng chi nhánh bán.
  - Khoảng 30 ngày là hằng số trong mã (bản chốt không có dấu `*`, như khoảng 7 ngày của BR-F6.5).
  - Kết quả tách theo `TIME`, `SESSION`, `PT` và dòng tổng: số gói hết hạn, số đã gia hạn, tỷ lệ = đã gia hạn ÷ hết hạn (làm tròn như BR-F16-08; mẫu số 0 thì `null`).
  - Ngày hết hạn là `end_date` (đã cộng ngày bảo lưu). Gói `SESSION`, `PT` hết buổi trước hạn vẫn xét theo `end_date`.
  - Gói chưa gia hạn mà chưa qua đủ 30 ngày sau `end_date` vẫn tính là **chưa gia hạn** (chốt 02/12). Khi `to + 30 ngày` sau hôm nay, phản hồi có `pendingWindow = true` và màn hình hiện ghi chú *"Hội viên còn tới 30 ngày sau ngày hết hạn để gia hạn, tỷ lệ của kỳ này có thể còn tăng."*; file xuất in cùng ghi chú.
- **BR-F16-10:** F16 chỉ đọc. Mọi truy vấn là truy vấn chỉ đọc đặt trong gói `feature/report`, có tham số, không thêm hàm vào repository của chức năng khác (kế hoạch Sprint 3 mục 7). Xem, xuất báo cáo không ghi `audit_logs` (không phải thay đổi S9). Phi chức năng: NF1 – mỗi API xem phản hồi dưới 2 giây với kỳ 31 ngày trên dữ liệu mẫu staging.
- **BR-F16-11:** Xuất file:
  - Một file cho **một** báo cáo (tab đang xem), cùng bộ lọc, cùng số liệu với API xem tương ứng.
  - Phần đầu: tên báo cáo, tên và mã chi nhánh (hoặc `"Toàn chuỗi"` khi chủ chuỗi xem toàn chuỗi theo BR-F18-12), kỳ (`dd/MM/yyyy – dd/MM/yyyy`), họ tên người xuất (mặc định `"Chủ chuỗi"` nếu tài khoản không có hồ sơ nhân viên), thời điểm xuất theo giờ Việt Nam.
  - Excel (`.xlsx`): một sheet; ô tiền và ô số là kiểu số (không phải chữ), định dạng có dấu phân cách hàng nghìn; tỷ lệ là số phần trăm.
  - PDF: khổ A4, chữ tiếng Việt có dấu đúng (nhúng font như hóa đơn PDF của F5).
  - Tên file: `bao-cao-<loai>-<mã chi nhánh>-<from>-<to>.<xlsx|pdf>`, trong đó `<loai>` là `theo-goi`, `theo-huan-luyen-vien`, `theo-lop`, `giu-chan`; `<mã chi nhánh>` là mã chi nhánh (ví dụ `CN01`) hoặc `toan-chuoi` khi xem toàn chuỗi; ngày dạng `YYYY-MM-DD`.
  - File không có biểu đồ (BR-F16-12).
- **BR-F16-12:** Tab "Theo gói" có một biểu đồ cột ngang doanh thu theo gói, đặt trên bảng, cùng thứ tự với bảng; vẽ bằng thẻ và CSS như biểu đồ check-in của F6 (`HourlyCheckinChart`), không thêm thư viện biểu đồ. Ba tab còn lại chỉ có bảng (chốt 02/12).

---

## 5. Bảng dữ liệu liên quan

Nguồn: `erd-v2.dbml`. **Không có migration mới** (research R1). F16 **chỉ đọc** các bảng dưới đây.
File này là **mục F** của SRS; khi xuất SRS, mỗi bảng đặt vào mục F của UC ghi ở cột "Dùng ở".

### 5.1. Bảng và cột được đọc

#### `invoices`

| Tên cột | Kiểu dữ liệu | Ràng buộc | F16 dùng thế nào | Dùng ở |
| --- | --- | --- | --- | --- |
| `id` | `bigint` | PK | Nối `invoice_items` | UC-F16.1 |
| `branch_id` | `bigint` | NOT NULL, FK | Lọc chi nhánh (BR-F16-03) | UC-F16.1 |
| `member_id` | `bigint` | FK, rỗng với khách lẻ | `LEFT JOIN members`, không lọc bỏ dòng rỗng | UC-F16.1 |
| `total` | `integer` | CHECK `total = subtotal - discount` | Đối chiếu "Tổng cộng" (BR-F16-05) | UC-F16.1 |
| `status` | `varchar` | CHECK IN (`PENDING`,`PAID`,`CANCELLED`,`REFUNDED`) | Chỉ `PAID` | UC-F16.1 |
| `paid_at` | `timestamptz` | | Ngày Việt Nam trong kỳ (R3) | UC-F16.1 |

#### `invoice_items`

| Tên cột | Kiểu dữ liệu | Ràng buộc | F16 dùng thế nào | Dùng ở |
| --- | --- | --- | --- | --- |
| `invoice_id` | `bigint` | NOT NULL, FK | | UC-F16.1 |
| `item_type` | `varchar` | CHECK IN (`PACKAGE`,`PRODUCT`,`TRANSFER_FEE`) | Bảng theo gói chỉ `PACKAGE`; dòng tổng theo loại | UC-F16.1 |
| `package_id` | `bigint` | FK, bắt buộc với `PACKAGE` | Khóa gộp | UC-F16.1 |
| `quantity` | `integer` | CHECK > 0 | Số lượt bán | UC-F16.1 |
| `amount` | `integer` | `= quantity × unit_price` | Trước giảm | UC-F16.1 |
| `discount_amount` | `integer` | `0 ≤ discount_amount ≤ amount` | Giảm giá; doanh thu = `amount − discount_amount` | UC-F16.1 |

#### `packages`

| Tên cột | Kiểu dữ liệu | F16 dùng thế nào | Dùng ở |
| --- | --- | --- | --- |
| `id`, `code`, `name`, `type` | `bigint`, `varchar`, `varchar`, `varchar` | Hiển thị dòng gói (tên hiện tại, giả định 1) | UC-F16.1 |

#### `memberships`

| Tên cột | Kiểu dữ liệu | Ràng buộc | F16 dùng thế nào | Dùng ở |
| --- | --- | --- | --- | --- |
| `id`, `member_id` | `bigint` | | Ghép gói cũ với gói mới cùng hội viên | UC-F16.4 |
| `package_type` | `varchar` | `TIME`, `SESSION`, `PT` | Cùng loại mới tính gia hạn; tách dòng | UC-F16.4 |
| `sold_branch_id` | `bigint` | NOT NULL | Chi nhánh của gói xét (BR-F16-09) | UC-F16.4 |
| `invoice_item_id` | `bigint` | rỗng với gói nhận chuyển nhượng | Gói mới phải có giá trị | UC-F16.4 |
| `start_date`, `end_date` | `date` | `end_date ≥ start_date` | `end_date` trong kỳ; `m2.start_date ≤ m.end_date + 30` | UC-F16.4 |
| `status` | `varchar` | 7 trạng thái | Lọc mẫu số và tử số (BR-F16-09) | UC-F16.4 |

#### `pt_sessions`

| Tên cột | Kiểu dữ liệu | Ràng buộc | F16 dùng thế nào | Dùng ở |
| --- | --- | --- | --- | --- |
| `trainer_id` | `bigint` | NOT NULL, FK `staff.id` | Khóa gộp | UC-F16.2 |
| `branch_id` | `bigint` | NOT NULL | Lọc chi nhánh | UC-F16.2 |
| `start_at`, `end_at` | `timestamptz` | | `start_at` trong kỳ; `BOOKED` có `end_at < now` là "chưa xác nhận" | UC-F16.2 |
| `status` | `varchar` | `BOOKED`,`DONE`,`CANCELLED`,`NO_SHOW` | Đếm theo trạng thái | UC-F16.2 |
| `commission_amount` | `integer` | có giá trị khi và chỉ khi `DONE` | Cộng hoa hồng (BR-F16-07) | UC-F16.2 |

#### `class_sessions`, `class_bookings`, `class_types`

| Bảng | Cột | F16 dùng thế nào | Dùng ở |
| --- | --- | --- | --- |
| `class_sessions` | `branch_id`, `class_type_id`, `trainer_id`, `start_at`, `end_at`, `capacity`, `status` | Lọc chi nhánh, kỳ; khóa gộp theo loại lớp hoặc huấn luyện viên; `status <> CANCELLED` và `end_at < now` (R10) | UC-F16.2, 3 |
| `class_bookings` | `class_session_id`, `status` (`BOOKED`,`CANCELLED`,`ATTENDED`,`NO_SHOW`) | Lượt đặt, có mặt, vắng | UC-F16.2, 3 |
| `class_types` | `id`, `name` | Tên loại lớp | UC-F16.3 |

#### `staff`, `users`, `branches`

| Bảng | Cột | F16 dùng thế nào | Dùng ở |
| --- | --- | --- | --- |
| `staff` | `id`, `user_id`, `branch_id`, `staff_code`, `full_name`, `status` | Danh sách huấn luyện viên, họ tên | UC-F16.2 |
| `users` | `role` | Chỉ `TRAINER` | UC-F16.2 |
| `branches` | `id`, `code`, `name` | Qua `BranchLookupService.listAll()` (R6); phần đầu file, tên file | UC-F16.1–5 |

### 5.2. Mô hình kết quả (không lưu, chỉ trả về)

#### Dòng báo cáo theo gói – `PackageReportRow`

| Trường | Kiểu | Công thức |
| --- | --- | --- |
| `packageId`, `packageCode`, `packageName`, `packageType` | | `packages` |
| `quantity` | `long` | `SUM(ii.quantity)` |
| `grossAmount` | `long` | `SUM(ii.amount)` |
| `discountAmount` | `long` | `SUM(ii.discount_amount)` |
| `revenue` | `long` | `SUM(ii.amount - ii.discount_amount)` |

Dòng tổng `RevenueTotals`: `packageRevenue`, `productRevenue`, `transferFeeRevenue` (mỗi loại `SUM(amount - discount_amount)` theo `item_type`), `total` = tổng ba số.

#### Dòng báo cáo theo huấn luyện viên – `TrainerReportRow`

| Trường | Kiểu | Công thức |
| --- | --- | --- |
| `trainerId`, `staffCode`, `fullName` | | `staff` |
| `ptDone` | `long` | `COUNT(*) FILTER (WHERE status = 'DONE')` |
| `ptNoShow` | `long` | `… 'NO_SHOW'` |
| `ptUnconfirmed` | `long` | `… status = 'BOOKED' AND end_at < :now` |
| `commission` | `long` | `COALESCE(SUM(commission_amount) FILTER (WHERE status = 'DONE'), 0)` |
| `classSessions` | `long` | số `class_sessions` đã diễn ra (R10) |
| `classAttendances` | `long` | số `class_bookings` `ATTENDED` của các buổi đó |

#### Dòng báo cáo theo lớp – `ClassReportRow`

| Trường | Kiểu | Công thức |
| --- | --- | --- |
| `classTypeId`, `classTypeName` | | `class_types` |
| `sessions` | `long` | buổi đã diễn ra |
| `cancelledSessions` | `long` | buổi `CANCELLED` trong kỳ |
| `capacity` | `long` | `SUM(capacity)` các buổi đã diễn ra |
| `bookings`, `attended`, `noShow` | `long` | đếm `class_bookings` theo trạng thái |
| `fillRate` | `BigDecimal` hoặc `null` | `bookings ÷ capacity × 100`, 1 chữ số (R5) |
| `attendanceRate` | `BigDecimal` hoặc `null` | `attended ÷ (attended + noShow) × 100` |

#### Dòng tỷ lệ giữ chân – `RetentionRow`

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

### 5.3. Chuyển trạng thái

Không có. F16 không đổi trạng thái nào.

---

## 6. Tích hợp với chức năng liên quan

> Mục F (dữ liệu) và G (API) của từng UC do bước `plan` sinh ra (`data-model.md`, `contracts/`), ghép vào khi xuất SRS.

- **N4 (S3-13, Nguyễn Phú Trọng, gộp 03/12):** thư viện xuất Excel trong `pom.xml` (đề xuất Apache POI `poi-ooxml`; PDF dùng OpenPDF đã có). Dữ liệu mẫu: hóa đơn `PAID` trải 3 tháng ở cả hai chi nhánh, có khách lẻ, có giảm giá, có một hóa đơn `REFUNDED`; buổi PT `DONE` có `commission_amount`, `NO_SHOW`; buổi lớp có điểm danh; **gói hết hạn trong tháng 10–11, có người gia hạn trong 30 ngày, có người không** (cho BR-F16-09).
- **N1 (S3-10, Nguyễn Anh Tú):** route `/bao-cao`, mục menu "Báo cáo" cho `BRANCH_MANAGER`, `SUPER_ADMIN`, trang tạm `reports/pages/ReportsPage.tsx`.
- **F9 (Nguyễn Trọng Việt):** đã sửa lỗi G1 (hoa hồng gói nhận chuyển nhượng). F16 giữ nguyên đọc `commission_amount` đã chốt.
- **F18 (S3-28, Lê Phước Minh Quân, 08/12):** thêm lựa chọn toàn chuỗi cho chủ chuỗi trên cùng API và màn M-16; dựa vào S3-30 (Nguyễn Trọng Việt).
- **Chọn chi nhánh cho chủ chuỗi:** dùng ô chọn chi nhánh chung M-18b (`useSelectedBranch` đọc `GET /api/v1/branches`), như các trang quản trị khác; riêng trang hóa đơn F5 vẫn giữ ô chọn riêng (giả định A5 của SRS F18).
- **F12, F14, F15:** không đổi; F16 đọc `invoice_items` theo `item_type`.

---

## 7. API

File này là **mục G** của SRS. Mọi API có `Authorization: Bearer <access_token>`, lỗi trả `ProblemDetail` tiếng Việt.

Vai trò viết tắt: QL = Quản lý chi nhánh, CC = Chủ chuỗi. Lễ tân, huấn luyện viên, hội viên nhận `403` trên mọi API dưới đây.

| # | Phương thức và đường dẫn | Vai trò | UC |
| --- | --- | --- | --- |
| 1 | `GET /api/v1/reports/packages` | QL, CC | UC-F16.1 |
| 2 | `GET /api/v1/reports/trainers` | QL, CC | UC-F16.2 |
| 3 | `GET /api/v1/reports/classes` | QL, CC | UC-F16.3 |
| 4 | `GET /api/v1/reports/retention` | QL, CC | UC-F16.4 |
| 5 | `GET /api/v1/reports/{type}/export` | QL, CC | UC-F16.5 |
| — | `GET /api/v1/branches` (ô chọn chi nhánh chung M-18b, F18) | CC | Chọn chi nhánh hoặc Toàn chuỗi trên M-16 |

### Tham số chung (API 1–5)

| Tham số | Bắt buộc | Kiểu | Kiểm |
| --- | --- | --- | --- |
| `from` | Có | `YYYY-MM-DD` (ngày Việt Nam) | Thiếu, sai định dạng: `400` |
| `to` | Có | `YYYY-MM-DD` | Thiếu, sai định dạng: `400`; `from > to`, `to > hôm nay`, kỳ > 366 ngày: `422` (BR-F16-02) |
| `branchId` | CC không bắt buộc (bỏ trống là toàn chuỗi, BR-F18-12); QL bỏ qua | số dương | Không dương: `400`; không tồn tại: `404` (BR-F16-01) |

Phần đầu chung của mọi phản hồi xem (API 1–4):

```json
{
  "branch": { "id": 1, "code": "CN01", "name": "Chi nhánh Bách Khoa" },
  "from": "2026-11-01",
  "to": "2026-11-30",
  "generatedAt": "2026-12-02T03:15:00Z"
}
```

F18 thêm trường `scope` vào phần đầu: `BRANCH` khi xem một chi nhánh, `CHAIN` khi chủ chuỗi bỏ trống `branchId`; với `CHAIN` thì `branch` rỗng (BR-F18-12).

Tiền là số nguyên VND (kiểu `long` cho tổng, R4). Tỷ lệ là phần trăm 1 chữ số thập phân hoặc `null` (R5).

### 7.1. Doanh thu theo gói

`GET /api/v1/reports/packages?from=2026-11-01&to=2026-11-30`

`200 OK` (phần đầu chung, thêm):

```json
{
  "rows": [
    { "packageId": 7, "packageCode": "PT10", "packageName": "PT 10 buổi", "packageType": "PT",
      "quantity": 1, "grossAmount": 3000000, "discountAmount": 0, "revenue": 3000000 },
    { "packageId": 1, "packageCode": "GYM1M", "packageName": "Gym 1 tháng", "packageType": "TIME",
      "quantity": 2, "grossAmount": 1000000, "discountAmount": 50000, "revenue": 950000 }
  ],
  "totals": { "packageRevenue": 3950000, "productRevenue": 60000, "transferFeeRevenue": 200000, "total": 4210000 }
}
```

### 7.2. Theo huấn luyện viên

`GET /api/v1/reports/trainers?from=…&to=…`

```json
{
  "rows": [
    { "trainerId": 4, "staffCode": "NV004", "fullName": "Trần Văn An",
      "ptDone": 5, "ptNoShow": 1, "ptUnconfirmed": 1, "commission": 150000,
      "classSessions": 3, "classAttendances": 20 }
  ]
}
```

### 7.3. Theo lớp

`GET /api/v1/reports/classes?from=…&to=…`

```json
{
  "rows": [
    { "classTypeId": 2, "classTypeName": "Yoga", "sessions": 4, "cancelledSessions": 1, "capacity": 80,
      "bookings": 60, "attended": 45, "noShow": 5, "fillRate": 75.0, "attendanceRate": 90.0 }
  ]
}
```

### 7.4. Tỷ lệ giữ chân

`GET /api/v1/reports/retention?from=…&to=…`

```json
{
  "renewalWindowDays": 30,
  "pendingWindow": false,
  "rows": [
    { "packageType": "TIME", "expired": 4, "renewed": 3, "rate": 75.0 },
    { "packageType": "SESSION", "expired": 0, "renewed": 0, "rate": null },
    { "packageType": "PT", "expired": 2, "renewed": 1, "rate": 50.0 }
  ],
  "total": { "expired": 6, "renewed": 4, "rate": 66.7 }
}
```

Luôn trả đủ ba dòng `TIME`, `SESSION`, `PT` theo thứ tự này, kể cả dòng bằng 0. `pendingWindow = true` khi `to + 30` ngày sau hôm nay (BR-F16-09): giao diện và file xuất in ghi chú "tỷ lệ có thể còn tăng".

### 7.5. Xuất file

`GET /api/v1/reports/{type}/export?format=xlsx&from=…&to=…&branchId=…`

| Tham số | Giá trị | Lỗi |
| --- | --- | --- |
| `type` (đường dẫn) | `packages`, `trainers`, `classes`, `retention` | Khác: `400` *"Loại báo cáo không hợp lệ."* |
| `format` | `xlsx`, `pdf` | Thiếu hoặc khác: `400` *"Định dạng file phải là xlsx hoặc pdf."* |

`200 OK`, thân là nội dung file:

| `format` | `Content-Type` |
| --- | --- |
| `xlsx` | `application/vnd.openxmlformats-officedocument.spreadsheetml.sheet` |
| `pdf` | `application/pdf` |

`Content-Disposition: attachment; filename="bao-cao-theo-goi-CN01-2026-11-01-2026-11-30.xlsx"` (hoặc `bao-cao-theo-goi-toan-chuoi-2026-11-01-2026-11-30.xlsx` khi xem toàn chuỗi; BR-F16-11).

Lỗi trả `ProblemDetail` JSON như API xem (giao diện đọc lỗi từ blob như F5, research R8).

### Mã lỗi

| Mã | Khi nào | Thông báo |
| --- | --- | --- |
| `400` | Thiếu, sai định dạng `from`, `to`, `branchId`, `type`, `format` | Theo trường, hoặc như bảng trên |
| `401` | Không có token, token hết hạn | |
| `403` | Không phải QL, CC | *"Bạn không có quyền thực hiện thao tác này."* |
| `404` | `branchId` không tồn tại | *"Không tìm thấy chi nhánh."* |
| `422` | `from > to` | *"Ngày bắt đầu phải trước hoặc bằng ngày kết thúc."* |
| `422` | `to` sau hôm nay | *"Ngày kết thúc không được sau hôm nay."* |
| `422` | Kỳ dài hơn 366 ngày | *"Kỳ báo cáo tối đa 366 ngày."* |

---

## 8. Quyết định và giả định

### 8.1. Làm rõ yêu cầu (Clarifications)

#### Session 2026-12-02

- Q: "Tỷ lệ giữ chân" đo bằng công thức nào? → A: Tỷ lệ gia hạn: gói hết hạn trong kỳ có gói mới cùng loại, đã thanh toán, bắt đầu không quá 30 ngày sau ngày hết hạn (BR-F16-09).
- Q: Báo cáo theo huấn luyện viên hiện gì về tiền? → A: Cộng `pt_sessions.commission_amount` đã chốt, không tự tính lại; lỗi G1 sửa ở F9 (BR-F16-07).
- Q: Báo cáo theo gói có tính bán hàng và phí chuyển nhượng không? → A: Bảng theo gói chỉ dòng `PACKAGE`, thêm ba dòng tổng theo loại và tổng cộng (BR-F16-05).
- Q: Gói vừa hết hạn chưa đủ 30 ngày, chưa gia hạn, tính thế nào? → A: Tính là chưa gia hạn; màn hình ghi chú tỷ lệ của kỳ gần đây có thể còn tăng (BR-F16-09).
- Q: Buổi PT và hoa hồng thuộc kỳ theo ngày tập hay ngày xác nhận? → A: Theo ngày tập (`start_at`); F13 nên dùng cùng mốc (BR-F16-06, BR-F16-07).
- Q: Màn M-16 có biểu đồ không? → A: Một biểu đồ cột doanh thu theo gói ở tab "Theo gói", vẽ bằng CSS như F6, không có trong file xuất (BR-F16-12).
- Q: Hóa đơn bị hoàn tiền sau kỳ thì báo cáo kỳ đó tính thế nào? → A: Bỏ khỏi kỳ đó; báo cáo đọc trạng thái hiện tại, chỉ `PAID` (BR-F16-03).

### 8.2. Giả định cần người duyệt xác nhận

> **Trưởng nhóm xác nhận 02/12:** đồng ý mọi giả định dưới đây. Các giả định này nay là quy tắc của chức năng; khi ghép SRS giữ nguyên mục này.

1. Báo cáo theo gói lấy tên gói hiện tại; gói đổi tên giữa kỳ thì cả kỳ hiện tên mới. Tên in trên hóa đơn (`invoice_items.description`) không dùng để gộp vì có thể khác nhau giữa các lần bán.
2. Huấn luyện viên dạy ở chi nhánh khác chi nhánh của mình vẫn hiện ở báo cáo của chi nhánh có buổi dạy (BR-F16-06).
3. Mỗi gói hết hạn tính một lần ở tỷ lệ gia hạn; hội viên có hai gói cùng loại hết hạn trong kỳ thì tính hai gói.
