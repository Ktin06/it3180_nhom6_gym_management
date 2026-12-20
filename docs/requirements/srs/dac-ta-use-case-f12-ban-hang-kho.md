# Đặc tả Use Case – F12: Bán hàng tại quầy (POS) và kho

> Ghép từ specs/012-f12-ban-hang-kho/ (spec.md, data-model.md, contracts/api.md) ngày 10/12/2026 (S3-06). Từ ngày này file này là bản chuẩn.
> Ghi chú "research Rn" trỏ tới lý do chọn thiết kế trong [research.md](../../../specs/012-f12-ban-hang-kho/research.md).

- **Mã chức năng:** F12
- **Version:** v3 (Mục tiêu)
- **Người biên soạn:** Nguyễn Phú Trọng (nháp do trưởng nhóm lập bằng Spec Kit, 02/12/2026)
- **Người duyệt chéo:** Hoàng Kim Tiến; Thái Hùng Lân duyệt thêm (tạo hóa đơn, thu tiền)
- **Tài liệu chuẩn tham chiếu:**
  - [Bản chốt phạm vi](../ban-chot-pham-vi.md) – bảng chức năng (dòng 54), vai trò Quản lý chi nhánh, Lễ tân (dòng 31–32), Thanh toán (dòng 122–131), S3, S7, S9, NF1, NF6
  - [ERD v2 (`erd-v2.dbml`)](../../design/erd/erd-v2.dbml) – `products`, `inventories`, `stock_movements`, `invoices`, `invoice_items`, `payments`
  - [Thiết kế dữ liệu](../../design/erd/thiet-ke-du-lieu.md) – ràng buộc "Kho điều chỉnh có dấu", "Dòng hóa đơn khớp loại", "Hóa đơn có gói hoặc phí chuyển nhượng phải có hội viên", mục Ghi đồng thời
  - [Quy tắc mã nguồn](../../guides/quy-tac-ma-nguon.md)
  - [ADR 0004](../../decisions/0004-thanh-toan-chi-tai-quay.md), [ADR 0005](../../decisions/0005-erd-v2.md), [ADR 0012](../../decisions/0012-quy-uoc-ma-truy-vet.md)
  - Liên quan: [F5](dac-ta-use-case-f5-thanh-toan-tai-quay.md) (BR-F5-03 đến BR-F5-09, BR-F5-13, UC-F5.2, UC-F5.3 A1, UC-F5.5), [F14](dac-ta-use-case-f14-khuyen-mai.md) (BR-F14-07, BR-F14-14), [F17](dac-ta-use-case-f17-nhat-ky-hoat-dong.md) (BR-F17-04 c, BR-F17-08)

---

## 1. Tổng quan chức năng

Phòng tập bán thêm nước uống, đồ ăn nhẹ và phụ kiện (găng tay, khăn, bình nước) tại quầy lễ tân. F12 giúp chi nhánh biết mình còn bao nhiêu hàng, hàng nào sắp hết, và bán hàng có hóa đơn như bán gói.

Năng lực chính:

- **Danh mục sản phẩm** (chung toàn chuỗi): mã hàng (SKU), tên, đơn vị tính, giá bán; ngừng bán, mở bán lại. Không xóa sản phẩm.
- **Nhập hàng:** ghi số lượng nhập về chi nhánh, kèm giá nhập nếu có. Tồn kho tăng ngay.
- **Điều chỉnh kho khi kiểm kê:** đếm hàng thật lệch với số trên hệ thống (hỏng, mất, đếm sai) thì quản lý ghi một lần điều chỉnh có dấu (dương là tăng, âm là giảm) kèm lý do.
- **Tồn kho và cảnh báo sắp hết:** mỗi sản phẩm tại mỗi chi nhánh có một mức cảnh báo riêng (`inventories.min_quantity`). Tồn dưới mức đó thì màn kho báo "Sắp hết"; tồn bằng 0 thì báo "Hết hàng".
- **Lịch sử kho:** mọi lần nhập, xuất (do bán), điều chỉnh, ai làm, lúc nào, gắn hóa đơn nào.
- **Bán hàng tại quầy (POS):** lễ tân chọn hàng, lập hóa đơn chờ, áp mã giảm giá (F14) nếu có, rồi thu tiền (F5). Khách lẻ không cần hồ sơ hội viên. **Kho chỉ bị trừ lúc thu tiền** (BR-F12-09).

Màn hình (kế hoạch Sprint 3 mục 8):

- **M-12a `/kho`:** danh mục sản phẩm và tồn kho hiển thị chung trong một bảng. Chủ chuỗi và quản lý chi nhánh có thể nhập hàng, điều chỉnh kho, xem hàng sắp hết và lịch sử kho. Chỉ chủ chuỗi được thêm, sửa, ngừng bán và mở bán sản phẩm. **Lễ tân không vào màn kho** (trưởng nhóm chốt 02/12).
- **M-12b `/ban-hang`:** bán tại quầy. Lễ tân và quản lý chi nhánh. Màn này hiện số tồn của từng món để lễ tân biết còn hàng không (chốt 02/12). Gắn ô nhập mã giảm giá M-14b của F14.

**Vai trò:**

| Vai trò | Được làm |
| --- | --- |
| Chủ chuỗi | Tạo, sửa, ngừng, mở bán sản phẩm (danh mục chung, **chỉ chủ chuỗi**, chốt lại 02/12 cho khớp BR-F18-06); xem tồn, nhập hàng, điều chỉnh kho, đặt mức cảnh báo ở mọi chi nhánh. Không bán tại quầy (không gắn với chi nhánh nào) |
| Quản lý chi nhánh | Xem danh mục sản phẩm (không tạo, sửa, ngừng, mở bán); xem tồn, nhập hàng, điều chỉnh kho, đặt mức cảnh báo ở chi nhánh mình; bán tại quầy |
| Lễ tân | Bán tại quầy ở chi nhánh mình; xem danh sách hàng đang bán kèm số tồn trên màn M-12b. Không vào M-12a |
| Huấn luyện viên, Hội viên | Không dùng F12 |

**Ngoài phạm vi:** thanh toán online (bản chốt phạm vi dòng 140); quét mã vạch; nhà cung cấp, đơn đặt hàng, công nợ nhà cung cấp; giá vốn, lãi gộp, báo cáo xuất nhập tồn (F16 chỉ đọc doanh thu); chuyển kho giữa chi nhánh; giá bán khác nhau theo chi nhánh (`products` không có `branch_id`); hạn sử dụng, lô hàng; gửi thông báo F10 khi hàng sắp hết; trả hàng, hoàn một phần hóa đơn (F5 chỉ hoàn toàn bộ hóa đơn, bản chốt phạm vi dòng 131); bán gói và hàng chung một hóa đơn (bán gói vẫn ở `/ban-goi`).

Từ v1 đến v3 hệ thống chạy với một chi nhánh mặc định (bản chốt phạm vi dòng 26). Quy tắc phạm vi chi nhánh vẫn viết đủ để F18 (v4) dùng lại.

---

## 2. Danh sách Use Case

| Mã UC | Tên Use Case | Tác nhân chính | Mức ưu tiên | Sprint thực hiện |
| --- | --- | --- | --- | --- |
| **UC-F12.1** | Quản lý danh mục sản phẩm | Chủ chuỗi (quản lý chi nhánh chỉ xem) | Cao | Sprint 3 |
| **UC-F12.2** | Nhập hàng | Quản lý chi nhánh, Chủ chuỗi | Cao | Sprint 3 |
| **UC-F12.3** | Điều chỉnh kho và đặt mức cảnh báo | Quản lý chi nhánh, Chủ chuỗi | Trung bình | Sprint 3 |
| **UC-F12.4** | Xem tồn kho, hàng sắp hết, lịch sử kho | Quản lý chi nhánh, Chủ chuỗi | Cao | Sprint 3 |
| **UC-F12.5** | Lập hóa đơn bán hàng tại quầy | Lễ tân, Quản lý chi nhánh | Cao | Sprint 3 |
| **UC-F12.6** | Thu tiền hóa đơn bán hàng và trừ kho | Lễ tân, Quản lý chi nhánh; Hệ thống (F5) | Cao | Sprint 3 |

---

## 3. Đặc tả chi tiết từng Use Case

### 3.1. UC-F12.1: Quản lý danh mục sản phẩm

- **Mã UC:** UC-F12.1
- **Tác nhân chính:** Chủ chuỗi
- **Mô tả ngắn gọn:** Thêm sản phẩm mới vào danh mục chung, sửa tên, đơn vị, giá bán; ngừng bán sản phẩm không còn kinh doanh, mở bán lại khi cần. Không xóa sản phẩm.

#### A. Tiền điều kiện
- Người dùng đã đăng nhập với vai trò `SUPER_ADMIN`.
- Sửa, ngừng, mở bán: sản phẩm tồn tại.

#### B. Hậu điều kiện
- **Tạo:** thêm một dòng `products`, `status = ACTIVE`. Chưa có dòng `inventories` nào; tồn coi như 0 ở mọi chi nhánh đến lần nhập đầu tiên. Ghi nhật ký `CREATE` (BR-F12-14).
- **Sửa:** hệ thống thay toàn bộ ba trường tên (`name`), đơn vị tính (`unit`) và giá bán (`price`). Mã hàng (`sku`) và trạng thái (`status`) không đổi. Hóa đơn đã lập giữ giá cũ (BR-F12-03). Nếu có thay đổi, hệ thống ghi nhật ký `UPDATE` với các trường đã đổi.
- **Ngừng bán:** `status = INACTIVE`; tồn kho giữ nguyên. Ghi nhật ký `DEACTIVATE`.
- **Mở bán:** `status = ACTIVE`. Ghi nhật ký `ACTIVATE`.
- **Thất bại:** không có dòng mới, sản phẩm không đổi.

#### C. Luồng sự kiện chính
1. Chủ chuỗi mở màn kho M-12a, bấm "Thêm sản phẩm" và nhập mã hàng, tên, đơn vị tính (không bắt buộc) và giá bán.
2. Hệ thống chuẩn hóa mã hàng (BR-F12-01), kiểm định dạng (E1), quyền (E2).
3. Hệ thống kiểm mã hàng chưa có (E4) và các quy tắc BR-F12-02 (E5).
4. Hệ thống lưu, ghi nhật ký, trả `201 Created`.

#### D. Luồng thay thế và ngoại lệ
- **A1 – Sửa sản phẩm:** chủ chuỗi chọn một sản phẩm, bấm "Sửa", đổi tên, đơn vị hoặc giá. Hệ thống kiểm như bước 2–3 (trừ trùng mã hàng), lưu, trả `200`.
- **A2 – Ngừng bán, mở bán:** chủ chuỗi bấm "Ngừng bán" hoặc "Mở bán". Sản phẩm ngừng bán không hiện trên màn bán hàng và không lập hóa đơn được (UC-F12.5 E5); vẫn xem tồn và điều chỉnh kho được, để xử lý số hàng còn lại.
- **E1 – 400:** thiếu mã hàng, tên hoặc giá; mã hàng sai định dạng (BR-F12-01); tên dài quá 255 ký tự; đơn vị dài quá 20 ký tự; giá không phải số nguyên.
- **E2 – 401/403:** chưa đăng nhập (401). Quản lý chi nhánh, lễ tân, huấn luyện viên và hội viên nhận lỗi 403 khi thay đổi danh mục. Quản lý chi nhánh vẫn xem được danh mục trong bảng tồn kho của M-12a. Các nút thêm, sửa, ngừng bán và mở bán sản phẩm chỉ hiện với chủ chuỗi.
- **E3 – 404:** sản phẩm không tồn tại: *"Sản phẩm không tồn tại trên hệ thống."*
- **E4 – 409:** mã hàng đã có, kể cả sản phẩm đã ngừng bán, không phân biệt hoa thường: *"Mã hàng đã tồn tại."*
- **E5 – 422:**
  - Giá âm hoặc lớn hơn 100.000.000 đ: *"Giá bán phải từ 0 đến 100.000.000 đ."*
  - Ngừng sản phẩm đang `INACTIVE`, hoặc mở bán sản phẩm đang `ACTIVE`: *"Sản phẩm đã ở trạng thái này."*

#### E. Quy tắc nghiệp vụ liên quan
- BR-F12-01, BR-F12-02, BR-F12-03, BR-F12-13, BR-F12-14, BR-F12-15.

#### G. Thiết kế giao diện và API liên quan

- API liên quan: `POST /api/v1/products`, `PUT /api/v1/products/{id}`, `PUT /api/v1/products/{id}/deactivate`, `PUT /api/v1/products/{id}/activate`, `GET /api/v1/inventories` (chi tiết xem mục 7).

#### H. User story và tiêu chí chấp nhận

##### US-F12.1.1: Quản lý danh mục hàng bán tại quầy
- **User story:** Là **chủ chuỗi**, tôi muốn **thêm sản phẩm, đổi giá và ngừng bán món không còn kinh doanh trên danh mục chung**, để **lễ tân mọi chi nhánh bán đúng hàng, cùng một giá**.
- **BR liên quan:** BR-F12-01, BR-F12-02, BR-F12-03, BR-F12-13, BR-F12-14, BR-F12-15
- **Version / Sprint:** v3 / Sprint 3
- **Issue:** Không có issue riêng (ADR 0015)
- **Tiêu chí chấp nhận:**
  - **AC-F12.1.1-01: Tạo sản phẩm hợp lệ** (BR-F12-02)
    - **Given** Chủ chuỗi đã đăng nhập
    - **When** Gửi mã hàng `nuoc-suoi-500`, tên "Nước suối 500ml", đơn vị "chai", giá 10.000
    - **Then** Trả `201`; dòng `products` có `sku = NUOC-SUOI-500`, `price = 10000`, `status = ACTIVE`; chưa có dòng `inventories`
  - **AC-F12.1.1-02: Mã hàng trùng** (BR-F12-01)
    - **Given** Đã có sản phẩm mã `NUOC-SUOI-500` (kể cả đã ngừng bán)
    - **When** Tạo sản phẩm mã ` Nuoc-Suoi-500 `
    - **Then** Trả `409` *"Mã hàng đã tồn tại."*; không có dòng mới
  - **AC-F12.1.1-03: Mã hàng sai định dạng** (BR-F12-01)
    - **Given** Chủ chuỗi
    - **When** Gửi mã hàng rỗng, `NƯỚC` (có dấu), `NUOC 500` (dấu cách giữa), mã dài 51 ký tự
    - **Then** Trả `400`
  - **AC-F12.1.1-04: Biên giá bán** (BR-F12-02)
    - **Given** Chủ chuỗi
    - **When** Gửi giá −1, 0, 100.000.000, 100.000.001
    - **Then** 0 và 100.000.000 trả `201`; −1 và 100.000.001 trả `422` *"Giá bán phải từ 0 đến 100.000.000 đ."*
  - **AC-F12.1.1-05: Đổi giá không làm đổi hóa đơn đã lập** (BR-F12-03)
    - **Given** Hóa đơn chờ có 2 chai `NUOC-SUOI-500` giá 10.000 (`amount = 20.000`)
    - **When** Chủ chuỗi sửa giá thành 12.000, rồi lễ tân thu tiền hóa đơn đó
    - **Then** Sửa trả `200`; hóa đơn vẫn `unit_price = 10.000`, `total = 20.000`; hóa đơn lập sau đó dùng giá 12.000
  - **AC-F12.1.1-06: Sửa sản phẩm giữ nguyên mã hàng và trạng thái** (BR-F12-01, BR-F12-02)
    - **Given** Sản phẩm `NUOC-SUOI-500` đang `ACTIVE`, tên "Nước suối 500ml", đơn vị "chai", giá 10.000
    - **When** Chủ chuỗi gửi tên "Nước suối mới", đơn vị "chai", giá 12.000, kèm `sku = NUOC-500` và `status = INACTIVE`
    - **Then** Trả `200` với tên "Nước suối mới", đơn vị "chai" và giá 12.000. Hệ thống bỏ qua hai trường gửi kèm nên `sku` vẫn là `NUOC-SUOI-500` và `status` vẫn là `ACTIVE`
  - **AC-F12.1.1-07: Ngừng bán và mở bán** (BR-F12-15)
    - **Given** Sản phẩm `GANG-TAY` đang `ACTIVE`, tồn 5
    - **When** Chủ chuỗi ngừng bán; lễ tân mở màn bán hàng và gửi lập hóa đơn có `GANG-TAY`; chủ chuỗi mở bán lại
    - **Then** Ngừng trả `200`, `status = INACTIVE`, tồn vẫn 5; màn bán hàng không có `GANG-TAY`, lập hóa đơn trả `422` *"Sản phẩm Găng tay đã ngừng bán."*; mở bán trả `200`
  - **AC-F12.1.1-08: Ngừng hai lần** (BR-F12-15)
    - **Given** Sản phẩm đang `INACTIVE`
    - **When** Gửi ngừng bán
    - **Then** Trả `422` *"Sản phẩm đã ở trạng thái này."*
  - **AC-F12.1.1-09: Phân quyền** (BR-F12-13)
    - **Given** Có một sản phẩm trong danh mục và một mã hàng mới chưa sử dụng
    - **When** Gửi yêu cầu tạo sản phẩm với mã mới khi không có token, sau đó lần lượt với quyền quản lý chi nhánh, lễ tân, huấn luyện viên, hội viên và chủ chuỗi. Quản lý chi nhánh mở M-12a và gọi thêm các API sửa, ngừng bán, mở bán sản phẩm có sẵn
    - **Then** Yêu cầu tạo sản phẩm trả `401` khi thiếu token, `201` với chủ chuỗi và `403` với các vai trò còn lại. Quản lý thấy danh mục trong bảng tồn kho nhưng không thấy nút thêm, sửa, ngừng bán hay mở bán sản phẩm. Cả ba yêu cầu thay đổi sản phẩm có sẵn đều trả `403`, sản phẩm không đổi
  - **AC-F12.1.1-10: Ghi nhật ký đổi giá** (BR-F12-14)
    - **Given** Sản phẩm giá 10.000
    - **When** Chủ chuỗi sửa giá thành 12.000 (giữ tên), rồi ngừng bán
    - **Then** Nhật ký F17 có dòng `UPDATE`, `entity = products`, `old_value = {"price": 10000}`, `new_value = {"price": 12000}`; có dòng `DEACTIVATE`

---

### 3.2. UC-F12.2: Nhập hàng

- **Mã UC:** UC-F12.2
- **Tác nhân chính:** Quản lý chi nhánh, Chủ chuỗi
- **Mô tả ngắn gọn:** Hàng về chi nhánh thì quản lý ghi số lượng nhập (và giá nhập nếu có). Tồn kho của chi nhánh tăng ngay, có dòng lịch sử kho.

#### A. Tiền điều kiện
- Người dùng là `BRANCH_MANAGER` (chi nhánh mình) hoặc `SUPER_ADMIN` (chọn chi nhánh).
- Sản phẩm tồn tại và đang bán (`ACTIVE`).

#### B. Hậu điều kiện
- **Thành công:** trong một giao dịch: thêm dòng `stock_movements` `type = IN`, `quantity` dương, `unit_cost` (nếu có), `created_by` = người nhập, `branch_id` = chi nhánh nhập; `inventories.quantity` của (chi nhánh, sản phẩm) tăng đúng số đó. Chưa có dòng `inventories` thì tạo mới với `min_quantity = 0`.
- **Thất bại:** tồn kho và lịch sử kho không đổi.

#### C. Luồng sự kiện chính
1. Quản lý mở M-12a, chọn sản phẩm, bấm "Nhập hàng", nhập số lượng, giá nhập một đơn vị (không bắt buộc), ghi chú (không bắt buộc).
2. Hệ thống kiểm định dạng (E1), quyền (E2), sản phẩm tồn tại (E3), chi nhánh (BR-F12-13).
3. Hệ thống kiểm BR-F12-04 (E5).
4. Hệ thống khóa dòng tồn kho (BR-F12-12), cộng số lượng, ghi lịch sử kho, trả `201` kèm tồn mới.

#### D. Luồng thay thế và ngoại lệ
- **E1 – 400:** thiếu sản phẩm hoặc số lượng; số lượng, giá nhập không phải số nguyên; ghi chú dài quá 500 ký tự; chủ chuỗi không gửi chi nhánh.
- **E2 – 401/403:** lễ tân, huấn luyện viên, hội viên (403).
- **E3 – 404:** sản phẩm không tồn tại: *"Sản phẩm không tồn tại trên hệ thống."*; chủ chuỗi chọn chi nhánh không tồn tại: *"Chi nhánh không tồn tại trên hệ thống."*
- **E5 – 422:**
  - Số lượng ngoài 1–100.000: *"Số lượng nhập phải từ 1 đến 100.000."*
  - Giá nhập âm: *"Giá nhập không được âm."*
  - Sản phẩm đã ngừng bán: *"Sản phẩm đã ngừng bán, không nhập thêm hàng."*

#### E. Quy tắc nghiệp vụ liên quan
- BR-F12-04, BR-F12-12, BR-F12-13.

#### G. Thiết kế giao diện và API liên quan

- API liên quan: `POST /api/v1/inventories/imports` (chi tiết xem mục 7).

#### H. User story và tiêu chí chấp nhận

##### US-F12.2.1: Quản lý ghi hàng nhập về
- **User story:** Là **quản lý chi nhánh**, tôi muốn **ghi số hàng vừa nhập về**, để **số tồn trên hệ thống khớp hàng thật trên kệ**.
- **BR liên quan:** BR-F12-04, BR-F12-12, BR-F12-13
- **Version / Sprint:** v3 / Sprint 3
- **Tiêu chí chấp nhận:**
  - **AC-F12.2.1-01: Nhập lần đầu tạo dòng tồn** (BR-F12-04)
    - **Given** Sản phẩm `NUOC-SUOI-500` chưa có dòng `inventories` ở chi nhánh 1
    - **When** Quản lý chi nhánh 1 nhập 48 chai, giá nhập 6.000
    - **Then** Trả `201`; `inventories` (chi nhánh 1, sản phẩm) có `quantity = 48`, `min_quantity = 0`; `stock_movements` có dòng `IN`, `quantity = 48`, `unit_cost = 6000`, `created_by` = quản lý
  - **AC-F12.2.1-02: Nhập thêm cộng dồn** (BR-F12-04)
    - **Given** Tồn 10
    - **When** Nhập 24, không có giá nhập
    - **Then** Tồn 34; dòng `IN` có `unit_cost` rỗng
  - **AC-F12.2.1-03: Biên số lượng** (BR-F12-04)
    - **Given** Quản lý chi nhánh
    - **When** Nhập 0, 1, 100.000, 100.001
    - **Then** 1 và 100.000 trả `201`; 0 và 100.001 trả `422`; tồn không đổi với lần bị từ chối
  - **AC-F12.2.1-04: Sản phẩm ngừng bán** (BR-F12-04)
    - **Given** Sản phẩm `INACTIVE`
    - **When** Nhập 10
    - **Then** Trả `422` *"Sản phẩm đã ngừng bán, không nhập thêm hàng."*
  - **AC-F12.2.1-05: Phạm vi chi nhánh** (BR-F12-13)
    - **Given** Quản lý chi nhánh 1; chủ chuỗi
    - **When** Quản lý gửi nhập kèm `branchId = 2`; chủ chuỗi gửi nhập với `branchId = 2`; chủ chuỗi gửi không có `branchId`
    - **Then** Hàng của quản lý vào chi nhánh 1 (trường chi nhánh bị bỏ qua); hàng của chủ chuỗi vào chi nhánh 2; không có `branchId` trả `400`
  - **AC-F12.2.1-06: Phân quyền** (BR-F12-13)
    - **Given** Lễ tân, huấn luyện viên, hội viên; không có token
    - **When** Gửi nhập hàng
    - **Then** Lần lượt `403`, `403`, `403`, `401`
  - **AC-F12.2.1-07: Nhập trong lúc đang bán** (BR-F12-12)
    - **Given** Tồn 10
    - **When** Quản lý nhập 24 cùng lúc lễ tân thu tiền hóa đơn 3 chai
    - **Then** Cả hai thành công, chạy lần lượt; tồn cuối 31; có một dòng `IN` 24 và một dòng `OUT` 3

---

### 3.3. UC-F12.3: Điều chỉnh kho và đặt mức cảnh báo

- **Mã UC:** UC-F12.3
- **Tác nhân chính:** Quản lý chi nhánh, Chủ chuỗi
- **Mô tả ngắn gọn:** Kiểm kê thấy hàng thật lệch số trên hệ thống thì quản lý ghi điều chỉnh có dấu kèm lý do. Quản lý đặt mức cảnh báo sắp hết cho từng sản phẩm ở chi nhánh mình.

#### A. Tiền điều kiện
- Người dùng là `BRANCH_MANAGER` (chi nhánh mình) hoặc `SUPER_ADMIN` (chọn chi nhánh).
- Sản phẩm tồn tại (đang bán hay đã ngừng đều được).

#### B. Hậu điều kiện
- **Điều chỉnh:** trong một giao dịch: thêm dòng `stock_movements` `type = ADJUST`, `quantity` có dấu khác 0, `note` = lý do; `inventories.quantity` cộng đúng số đó (BR-F12-05). Ghi nhật ký `ADJUST_STOCK` (BR-F12-14).
- **Đặt mức cảnh báo:** `inventories.min_quantity` của (chi nhánh, sản phẩm) bằng giá trị mới. Chưa có dòng `inventories` thì tạo mới với `quantity = 0`. Không ghi lịch sử kho.
- **Thất bại:** tồn kho, mức cảnh báo, lịch sử kho không đổi.

#### C. Luồng sự kiện chính
1. Quản lý chọn sản phẩm trên M-12a, bấm "Điều chỉnh kho".
2. Màn hình hiện tồn hiện tại. Quản lý nhập **số đếm thực tế**; màn hình tính số chênh lệch (ví dụ tồn 20, đếm được 18 → −2) và hiện trước khi gửi. Quản lý nhập lý do.
3. Hệ thống nhận số chênh lệch có dấu, kiểm định dạng (E1), quyền (E2), sản phẩm (E3).
4. Hệ thống khóa dòng tồn kho, kiểm BR-F12-05 (E5), cộng số chênh lệch, ghi lịch sử kho và nhật ký, trả `201` kèm tồn mới.

#### D. Luồng thay thế và ngoại lệ
- **A1 – Đặt mức cảnh báo:** quản lý bấm "Mức cảnh báo", nhập số (0 là tắt cảnh báo "Sắp hết"). Hệ thống kiểm BR-F12-06, lưu, trả `200`.
- **A2 – Hàng về lại sau hoàn tiền:** hóa đơn bán hàng đã được hoàn tiền ở F5 và hàng thật sự quay về quầy. Quản lý điều chỉnh dương, ghi số hóa đơn vào lý do (ví dụ "Hoàn HD000123: 2 chai còn nguyên"). Hệ thống không tự cộng kho khi hoàn tiền (BR-F12-11).
- **E1 – 400:** thiếu sản phẩm, số chênh lệch hoặc lý do; lý do chỉ có khoảng trắng hoặc dài quá 500 ký tự; số không phải số nguyên; chủ chuỗi không gửi chi nhánh.
- **E2 – 401/403:** lễ tân, huấn luyện viên, hội viên (403).
- **E3 – 404:** sản phẩm không tồn tại; chi nhánh không tồn tại.
- **E5 – 422:**
  - Số chênh lệch bằng 0: *"Số lượng điều chỉnh phải khác 0."*
  - Số chênh lệch ngoài −100.000 đến 100.000: *"Số lượng điều chỉnh vượt giới hạn cho phép."*
  - Tồn sau điều chỉnh âm: *"Tồn kho sau điều chỉnh không được âm. Tồn hiện tại: {quantity}."*
  - Mức cảnh báo ngoài 0–100.000: *"Mức cảnh báo phải từ 0 đến 100.000."*

#### E. Quy tắc nghiệp vụ liên quan
- BR-F12-05, BR-F12-06, BR-F12-11, BR-F12-12, BR-F12-13, BR-F12-14.

#### G. Thiết kế giao diện và API liên quan

- API liên quan: `POST /api/v1/inventories/adjustments`, `PUT /api/v1/inventories/min-quantity` (chi tiết xem mục 7).

#### H. User story và tiêu chí chấp nhận

##### US-F12.3.1: Quản lý điều chỉnh kho sau kiểm kê
- **User story:** Là **quản lý chi nhánh**, tôi muốn **sửa số tồn cho khớp hàng thật và ghi lại lý do**, để **số liệu kho đáng tin và truy được ai đã sửa**.
- **BR liên quan:** BR-F12-05, BR-F12-11, BR-F12-12, BR-F12-13, BR-F12-14
- **Version / Sprint:** v3 / Sprint 3
- **Tiêu chí chấp nhận:**
  - **AC-F12.3.1-01: Điều chỉnh giảm** (BR-F12-05)
    - **Given** Tồn `NUOC-SUOI-500` ở chi nhánh 1 là 20
    - **When** Quản lý điều chỉnh −2, lý do "Vỡ 2 chai"
    - **Then** Trả `201`; tồn 18; `stock_movements` có dòng `ADJUST`, `quantity = -2`, `note = "Vỡ 2 chai"`
  - **AC-F12.3.1-02: Điều chỉnh tăng** (BR-F12-05)
    - **Given** Tồn 18
    - **When** Điều chỉnh +3, lý do "Đếm sót"
    - **Then** Tồn 21; dòng `ADJUST`, `quantity = 3`
  - **AC-F12.3.1-03: Biên tồn âm** (BR-F12-05)
    - **Given** Tồn 5
    - **When** Điều chỉnh −6, rồi −5
    - **Then** −6 trả `422` *"Tồn kho sau điều chỉnh không được âm. Tồn hiện tại: 5."*, tồn vẫn 5; −5 trả `201`, tồn 0
  - **AC-F12.3.1-04: Số chênh lệch bằng 0 và thiếu lý do** (BR-F12-05)
    - **Given** Tồn 5
    - **When** Điều chỉnh 0; điều chỉnh −1 với lý do rỗng hoặc chỉ có dấu cách
    - **Then** Lần lượt `422` *"Số lượng điều chỉnh phải khác 0."* và `400`
  - **AC-F12.3.1-05: Điều chỉnh sản phẩm đã ngừng bán** (BR-F12-05)
    - **Given** Sản phẩm `INACTIVE`, tồn 4
    - **When** Điều chỉnh −4, lý do "Thanh lý hàng tồn"
    - **Then** Trả `201`; tồn 0
  - **AC-F12.3.1-06: Ghi nhật ký** (BR-F12-14)
    - **Given** Tồn 20
    - **When** Quản lý điều chỉnh −2, lý do "Vỡ 2 chai"
    - **Then** Nhật ký F17 có dòng `action = ADJUST_STOCK`, `entity = inventories`, `branch_id` = chi nhánh, `old_value = {"quantity": 20}`, `new_value = {"quantity": 18, "change": -2, "note": "Vỡ 2 chai"}`
  - **AC-F12.3.1-07: Hoàn tiền không tự cộng kho** (BR-F12-11)
    - **Given** Hóa đơn bán 2 chai đã `PAID`, tồn sau bán 18
    - **When** Quản lý hoàn tiền hóa đơn ở F5
    - **Then** Hóa đơn `REFUNDED`; tồn vẫn 18; không có dòng `stock_movements` mới
  - **AC-F12.3.1-08: Phân quyền và phạm vi** (BR-F12-13)
    - **Given** Quản lý chi nhánh 1; lễ tân chi nhánh 1
    - **When** Quản lý gửi điều chỉnh kèm `branchId = 2`; lễ tân gửi điều chỉnh
    - **Then** Điều chỉnh của quản lý áp vào chi nhánh 1; lễ tân `403`

##### US-F12.3.2: Quản lý đặt mức cảnh báo sắp hết
- **User story:** Là **quản lý chi nhánh**, tôi muốn **đặt mức tồn tối thiểu cho từng món ở chi nhánh mình**, để **được nhắc nhập hàng trước khi hết**.
- **BR liên quan:** BR-F12-06, BR-F12-13
- **Version / Sprint:** v3 / Sprint 3
- **Tiêu chí chấp nhận:**
  - **AC-F12.3.2-01: Đặt mức cảnh báo** (BR-F12-06)
    - **Given** Tồn `NUOC-SUOI-500` là 18, `min_quantity = 0`
    - **When** Quản lý đặt mức cảnh báo 24
    - **Then** Trả `200`; `min_quantity = 24`; sản phẩm hiện "Sắp hết" (UC-F12.4)
  - **AC-F12.3.2-02: Đặt mức cho sản phẩm chưa có dòng tồn** (BR-F12-06)
    - **Given** Sản phẩm mới, chưa nhập lần nào ở chi nhánh 1
    - **When** Quản lý đặt mức cảnh báo 10
    - **Then** Có dòng `inventories` `quantity = 0`, `min_quantity = 10`; không có dòng `stock_movements`
  - **AC-F12.3.2-03: Biên mức cảnh báo** (BR-F12-06)
    - **Given** Quản lý chi nhánh
    - **When** Đặt −1, 0, 100.000, 100.001
    - **Then** 0 và 100.000 trả `200`; −1 và 100.001 trả `422`
  - **AC-F12.3.2-04: Mức cảnh báo riêng từng chi nhánh** (BR-F12-06, BR-F12-13)
    - **Given** Chủ chuỗi; sản phẩm X
    - **When** Đặt mức 10 ở chi nhánh 1 và 30 ở chi nhánh 2
    - **Then** Hai dòng `inventories` có `min_quantity` lần lượt 10 và 30

---

### 3.4. UC-F12.4: Xem tồn kho, hàng sắp hết, lịch sử kho

- **Mã UC:** UC-F12.4
- **Tác nhân chính:** Quản lý chi nhánh, Chủ chuỗi
- **Mô tả ngắn gọn:** Xem tồn của mọi sản phẩm ở chi nhánh kèm tình trạng (còn hàng, sắp hết, hết hàng), lọc ra hàng cần nhập, và xem lịch sử nhập, xuất, điều chỉnh.

#### A. Tiền điều kiện
- Người dùng là `BRANCH_MANAGER` hoặc `SUPER_ADMIN`.

#### B. Hậu điều kiện
- Chỉ đọc, không đổi dữ liệu.

#### C. Luồng sự kiện chính
1. Quản lý mở M-12a. Đầu trang hiện số sản phẩm cần nhập (tình trạng "Sắp hết" hoặc "Hết hàng", chỉ tính sản phẩm đang bán).
2. Bảng tồn kho liệt kê sản phẩm với: mã hàng, tên, đơn vị, giá bán, tồn, mức cảnh báo, tình trạng (BR-F12-07). Tìm theo một phần mã hàng hoặc tên, lọc theo tình trạng và trạng thái bán; phân trang (`PageResponse`).
3. Quản lý bấm một sản phẩm để xem lịch sử kho (BR-F12-08).

#### D. Luồng thay thế và ngoại lệ
- **A1 – Chủ chuỗi:** chọn chi nhánh trên thanh trên để xem kho. Khi chọn "Toàn chuỗi", màn kho nhắc chọn một chi nhánh và không gọi API kho. Gọi trực tiếp API kho với vai trò chủ chuỗi mà thiếu `branchId` vẫn trả `400` (BR-F18-14, BR-F12-13).
- **E1 – 400:** tham số lọc sai; khoảng ngày lịch sử sai (từ ngày sau đến ngày); `size` ngoài 1–100 (AC-F12.4.1-07).
- **E2 – 401/403:** lễ tân, huấn luyện viên, hội viên (403).
- **E3 – 404:** xem lịch sử của sản phẩm không tồn tại.

#### E. Quy tắc nghiệp vụ liên quan
- BR-F12-07, BR-F12-08, BR-F12-13, BR-F18-14.
- **Phi chức năng:** NF1 – danh sách tồn và lịch sử phản hồi dưới 2 giây với 200 sản phẩm và 10.000 dòng lịch sử.

#### G. Thiết kế giao diện và API liên quan

- API liên quan: `GET /api/v1/inventories`, `GET /api/v1/inventories/summary`, `GET /api/v1/inventories/movements` (chi tiết xem mục 7).

#### H. User story và tiêu chí chấp nhận

##### US-F12.4.1: Quản lý theo dõi tồn kho và hàng sắp hết
- **User story:** Là **quản lý chi nhánh**, tôi muốn **thấy ngay món nào sắp hết hoặc đã hết**, để **nhập hàng kịp, không để khách hỏi mua mà không có**.
- **BR liên quan:** BR-F12-07, BR-F12-08, BR-F12-13, BR-F18-14
- **Version / Sprint:** v3 / Sprint 3
- **Tiêu chí chấp nhận:**
  - **AC-F12.4.1-01: Tình trạng tồn** (BR-F12-07)
    - **Given** Chi nhánh 1: sản phẩm A tồn 30, mức 10; B tồn 9, mức 10; C tồn 10, mức 10; D tồn 0, mức 0; E chưa nhập lần nào; F tồn 2, mức 5 nhưng đã ngừng bán
    - **When** Quản lý xem bảng tồn kho
    - **Then** A "Còn hàng"; B "Sắp hết"; C "Còn hàng" (bằng mức cảnh báo chưa tính là sắp hết); D "Hết hàng"; E "Hết hàng", tồn 0; F hiện "Sắp hết" kèm nhãn "Ngừng bán"
  - **AC-F12.4.1-02: Số sản phẩm cần nhập** (BR-F12-07)
    - **Given** Như AC-01
    - **When** Xem đầu trang M-12a, rồi lọc `stockStatus=LOW,OUT`
    - **Then** Đầu trang hiện 3 (B, D, E; F đã ngừng bán nên không tính); bộ lọc trả B, D, E (thêm F nếu chọn hiện cả sản phẩm ngừng bán)
  - **AC-F12.4.1-03: Tìm theo mã hoặc tên** (BR-F12-07)
    - **Given** Có `NUOC-SUOI-500` "Nước suối 500ml" và `GANG-TAY` "Găng tay"
    - **When** Tìm `nuoc`, rồi tìm `găng`
    - **Then** Lần lượt chỉ thấy nước suối, chỉ thấy găng tay
  - **AC-F12.4.1-04: Lịch sử kho** (BR-F12-08)
    - **Given** Sản phẩm có: nhập 48 (01/12), bán 3 theo hóa đơn HD000120 (02/12), điều chỉnh −2 (02/12)
    - **When** Xem lịch sử sản phẩm đó
    - **Then** Thấy 3 dòng từ mới đến cũ gồm "Điều chỉnh −2" kèm lý do, "Xuất bán 3" kèm mã hóa đơn HD000120 và "Nhập 48" kèm giá nhập. Mỗi dòng có tên người thao tác và thời điểm theo giờ Việt Nam. API lịch sử kho trả `quantityAfter = null` cho cả ba dòng
  - **AC-F12.4.1-05: Phạm vi chi nhánh** (BR-F12-13)
    - **Given** Chi nhánh 1 tồn X là 10; chi nhánh 2 tồn X là 50
    - **When** Quản lý chi nhánh 1 gọi API tồn kho kèm `branchId = 2`. Chủ chuỗi mở M-12a rồi đổi ô chọn trên thanh trên từ chi nhánh 1 sang chi nhánh 2
    - **Then** Quản lý thấy tồn 10. Với chủ chuỗi, bảng tồn và số sản phẩm cần nhập tải theo chi nhánh 2, sản phẩm X hiện tồn 50. Biểu mẫu thao tác kho đang mở của chi nhánh 1 đóng lại. Các thao tác kho và lịch sử mở sau đó dùng chi nhánh 2
  - **AC-F12.4.1-06: Lễ tân không vào màn kho** (BR-F12-13)
    - **Given** Lễ tân đã đăng nhập
    - **When** Gọi API tồn kho hoặc lịch sử kho; mở `/kho`
    - **Then** API trả `403`; menu không có mục "Kho", vào thẳng đường dẫn thì hiện trang không có quyền
  - **AC-F12.4.1-07: Lọc lịch sử kho sai** (BR-F12-08)
    - **Given** Quản lý chi nhánh 1; sản phẩm `NUOC-SUOI-500`
    - **When** Xem lịch sử với `fromDate = 03/12/2026`, `toDate = 01/12/2026`; rồi với `size = 0` và `size = 101`; rồi `fromDate = toDate = 02/12/2026`, `size = 100`
    - **Then** Ba lần đầu trả `400`; lần cuối trả `200` với các dòng trong ngày 02/12 theo giờ Việt Nam
  - **AC-F12.4.1-08: Chọn Toàn chuỗi khi xem kho** (BR-F18-14)
    - **Given** Chủ chuỗi đã đăng nhập
    - **When** Mở M-12a khi thanh trên đang chọn "Toàn chuỗi", hoặc đổi từ một chi nhánh sang "Toàn chuỗi" khi đang xem kho
    - **Then** Màn kho hiện lời nhắc "Chọn một chi nhánh trên thanh trên để xem trang này.", không hiện dữ liệu tồn kho và không gọi API kho

---

### 3.5. UC-F12.5: Lập hóa đơn bán hàng tại quầy

- **Mã UC:** UC-F12.5
- **Tác nhân chính:** Lễ tân, Quản lý chi nhánh
- **Tác nhân phụ:** N2 (`InvoiceService` hóa đơn nhiều dòng, Thái Hùng Lân) lưu hóa đơn; F14 (ô M-14b) áp mã giảm giá
- **Mô tả ngắn gọn:** Lễ tân chọn hàng và số lượng trên màn bán hàng. Hệ thống lấy giá ở server, kiểm còn đủ hàng và lập hóa đơn chờ. Sau đó lễ tân áp mã giảm giá (nếu có) rồi thu tiền (UC-F12.6).

#### A. Tiền điều kiện
- Người dùng là `RECEPTIONIST` hoặc `BRANCH_MANAGER`, gắn với một chi nhánh.

#### B. Hậu điều kiện
- **Thành công:** một hóa đơn `invoices` `status = PENDING`, `source = COUNTER`, `branch_id` = chi nhánh của người lập, `member_id` rỗng (BR-F12-16); mỗi sản phẩm một dòng `invoice_items` `item_type = PRODUCT`, `description` = tên sản phẩm lúc bán, `unit_price` = giá lúc bán, `amount = quantity × unit_price`; `subtotal` = tổng `amount`, `discount = 0`, `total = subtotal`. **Tồn kho không đổi** (BR-F12-09).
- **Thất bại:** không có hóa đơn.

#### C. Luồng sự kiện chính
1. Lễ tân mở M-12b. Màn hình hiện các sản phẩm đang bán kèm giá và **số tồn ở chi nhánh mình**; món hết hàng hiện mờ, không chọn được. Tìm theo một phần mã hàng hoặc tên.
2. Lễ tân chọn món, nhập số lượng. Giỏ hàng hiện tạm tính (chỉ để xem; tiền thật do server tính).
3. Lễ tân bấm "Lập hóa đơn". Hệ thống kiểm định dạng (E1), quyền (E2), sản phẩm (E3), rồi BR-F12-10 (E5).
4. Hệ thống lấy giá từ `products.price` (BR-F12-03), lập hóa đơn chờ qua hàm của N2, trả `201` kèm mã hóa đơn, các dòng, `subtotal`, `discount`, `total`.
5. Màn hình chuyển sang bước thanh toán của hóa đơn vừa lập: ô nhập mã M-14b (F14, BR-F14-14), nút "Thu tiền" (UC-F12.6), nút "Hủy hóa đơn".

#### D. Luồng thay thế và ngoại lệ
- **A1 – Áp mã giảm giá:** lễ tân nhập mã ở ô M-14b trên hóa đơn chờ. F14 tính số tiền giảm và chia xuống từng dòng (UC-F14.4). Màn hình cập nhật `total`.
- **A2 – Hủy hóa đơn chờ:** khách đổi ý. Lễ tân bấm "Hủy hóa đơn" (F5 UC-F5.3 A1). Hóa đơn `CANCELLED`; **tồn kho không đổi** vì chưa trừ (BR-F12-10); mã giảm giá đã áp được trả lượt (BR-F14-07).
- **A3 – Hóa đơn chờ bị bỏ dở:** hóa đơn tại quầy không tự hủy (BR-F5-07). Hóa đơn vẫn nằm ở danh sách hóa đơn F5, thu tiền hoặc hủy sau ở `/hoa-don/{id}`. Không giữ hàng, nên không làm sai số tồn.
- **E1 – 400:** giỏ rỗng; quá 30 dòng; một sản phẩm xuất hiện hai dòng; số lượng không phải số nguyên hoặc ngoài 1–999. Request gửi kèm giá, thành tiền, tổng tiền thì bỏ qua (S7).
- **E2 – 401/403:** chưa đăng nhập (401); chủ chuỗi, huấn luyện viên, hội viên (403).
- **E3 – 404:** sản phẩm không tồn tại: *"Sản phẩm không tồn tại trên hệ thống."*
- **E5 – 422:** kiểm theo thứ tự dòng trong giỏ, báo lỗi đầu tiên:
  - Sản phẩm đã ngừng bán: *"Sản phẩm {tên} đã ngừng bán."*
  - Không đủ hàng: *"Sản phẩm {tên} chỉ còn {tồn} {đơn vị}."* (tồn 0: *"Sản phẩm {tên} đã hết hàng."*)

#### E. Quy tắc nghiệp vụ liên quan
- BR-F12-03, BR-F12-09, BR-F12-10, BR-F12-13, BR-F12-16, BR-F12-17.

#### G. Thiết kế giao diện và API liên quan

- API liên quan: `GET /api/v1/pos/products`, `POST /api/v1/pos/invoices`; áp/gỡ mã `POST /api/v1/invoices/{id}/promotion`, `DELETE /api/v1/invoices/{id}/promotion` (F14, A1); hủy hóa đơn `PUT /api/v1/invoices/{id}/cancel` (F5, A2) (chi tiết xem mục 7).

#### H. User story và tiêu chí chấp nhận

##### US-F12.5.1: Lễ tân bán hàng cho khách tại quầy
- **User story:** Là **lễ tân**, tôi muốn **chọn món, lập hóa đơn và áp mã giảm giá cho khách mà không cần hồ sơ hội viên**, để **bán nhanh tại quầy mà vẫn có hóa đơn đúng giá**.
- **BR liên quan:** BR-F12-03, BR-F12-09, BR-F12-10, BR-F12-13, BR-F12-16, BR-F12-17
- **Version / Sprint:** v3 / Sprint 3
- **Tiêu chí chấp nhận:**
  - **AC-F12.5.1-01: Khách lẻ mua hàng** (BR-F12-16)
    - **Given** Lễ tân chi nhánh 1; `NUOC-SUOI-500` giá 10.000, tồn 20; `GANG-TAY` giá 150.000, tồn 5
    - **When** Lập hóa đơn 2 chai nước, 1 đôi găng
    - **Then** Trả `201`; hóa đơn `PENDING`, `source = COUNTER`, `member_id` rỗng; hai dòng `PRODUCT` (`amount` 20.000 và 150.000); `subtotal = total = 170.000`, `discount = 0`; tồn vẫn 20 và 5
  - **AC-F12.5.1-02: Giá lấy từ server** (BR-F12-03)
    - **Given** `NUOC-SUOI-500` giá 10.000
    - **When** Request gửi kèm `"unitPrice": 1000, "total": 2000` cho 2 chai
    - **Then** Hóa đơn `unit_price = 10.000`, `total = 20.000`; `description` = "Nước suối 500ml"
  - **AC-F12.5.1-03: Không đủ hàng** (BR-F12-10)
    - **Given** `GANG-TAY` tồn 5; `KHAN` tồn 0
    - **When** Lập hóa đơn 6 đôi găng; rồi lập hóa đơn 5 đôi găng; rồi lập hóa đơn 1 khăn
    - **Then** 6 đôi trả `422` *"Sản phẩm Găng tay chỉ còn 5 đôi."*, không có hóa đơn; 5 đôi trả `201`; khăn trả `422` *"Sản phẩm Khăn tập đã hết hàng."*
  - **AC-F12.5.1-04: Lập hóa đơn không giữ hàng** (BR-F12-09)
    - **Given** `GANG-TAY` tồn 5; đã có hóa đơn chờ A 5 đôi
    - **When** Lễ tân khác lập hóa đơn B 5 đôi
    - **Then** B trả `201` (tồn vẫn 5 vì A chưa thu tiền); hóa đơn nào thu tiền trước thì được, hóa đơn sau bị từ chối khi thu (AC-F12.6.1-03)
  - **AC-F12.5.1-05: Giỏ hàng sai** (BR-F12-17)
    - **Given** Lễ tân
    - **When** Gửi giỏ rỗng; một dòng số lượng 0 hoặc 1.000; cùng sản phẩm hai dòng; 31 dòng
    - **Then** Mỗi trường hợp trả `400`
  - **AC-F12.5.1-06: Sản phẩm ngừng bán** (BR-F12-15)
    - **Given** `GANG-TAY` `INACTIVE`, còn tồn
    - **When** Lập hóa đơn có găng tay
    - **Then** Trả `422` *"Sản phẩm Găng tay đã ngừng bán."*
  - **AC-F12.5.1-07: Phân quyền** (BR-F12-13)
    - **Given** Chủ chuỗi, huấn luyện viên, hội viên; không có token; quản lý chi nhánh 1
    - **When** Gửi lập hóa đơn bán hàng
    - **Then** Lần lượt `403`, `403`, `403`, `401`; quản lý trả `201`, hóa đơn thuộc chi nhánh 1
  - **AC-F12.5.1-08: Màn bán hàng hiện số tồn** (BR-F12-13)
    - **Given** Chi nhánh 1 còn 20 chai nước, khăn tồn 0, găng tay ngừng bán
    - **When** Lễ tân chi nhánh 1 mở M-12b
    - **Then** Nước hiển thị "Tồn: 20 chai". Khăn hiện mờ với nhãn "Hết hàng" và không thể thêm vào giỏ. Găng tay không xuất hiện
  - **AC-F12.5.1-09: Áp mã giảm giá lên hóa đơn bán hàng** (BR-F14-14)
    - **Given** Hóa đơn chờ 170.000 vừa lập ở AC-01; mã `GIAM50K` (F14) còn hiệu lực
    - **When** Lễ tân nhập `GIAM50K` ở ô M-14b
    - **Then** Trả `200`; `discount = 50.000`, `total = 120.000`; hai dòng có `discount_amount` chia theo BR-F14-05; tồn không đổi
  - **AC-F12.5.1-10: Hủy hóa đơn chờ không đổi kho** (BR-F12-10)
    - **Given** Hóa đơn chờ 2 chai nước, đã áp `GIAM50K`; tồn nước 20
    - **When** Lễ tân bấm "Hủy hóa đơn"
    - **Then** Hóa đơn `CANCELLED`; tồn vẫn 20; không có dòng `stock_movements`; `used_count` của `GIAM50K` giảm 1 (F14)

---

### 3.6. UC-F12.6: Thu tiền hóa đơn bán hàng và trừ kho

- **Mã UC:** UC-F12.6
- **Tác nhân chính:** Lễ tân, Quản lý chi nhánh
- **Tác nhân phụ:** F5 (`InvoiceService.pay()`, Thái Hùng Lân) gọi hàm trừ kho của F12
- **Mô tả ngắn gọn:** Lễ tân xác nhận đã nhận tiền (tiền mặt hoặc chuyển khoản VietQR) như mọi hóa đơn F5. Trong cùng giao dịch thu tiền, hệ thống trừ kho từng sản phẩm trên hóa đơn và ghi phiếu xuất gắn hóa đơn. Thiếu hàng thì không thu được.

#### A. Tiền điều kiện
- Hóa đơn `PENDING` có dòng `PRODUCT`, thuộc chi nhánh của người thu (BR-F5-06).

#### B. Hậu điều kiện
- **Thành công:** trong **một giao dịch** với việc thu tiền của F5: hóa đơn `PAID`, phiếu thu `CONFIRMED` (UC-F5.2); với mỗi dòng `PRODUCT`: `inventories.quantity` của (chi nhánh hóa đơn, sản phẩm) giảm đúng `quantity` của dòng; thêm dòng `stock_movements` `type = OUT`, `quantity` dương, `invoice_id` = hóa đơn, `created_by` = người thu tiền.
- **Thất bại:** rollback toàn bộ: hóa đơn vẫn `PENDING`, không có phiếu thu, tồn kho và lịch sử kho không đổi.

#### C. Luồng sự kiện chính
1. Lễ tân bấm "Thu tiền" trên M-12b (hoặc trên trang chi tiết hóa đơn `/hoa-don/{id}` của F5), chọn tiền mặt hoặc chuyển khoản (hiện mã VietQR theo `total`, BR-F5-01).
2. F5 kiểm hóa đơn như UC-F5.2 (phạm vi, `PENDING`, khóa lạc quan).
3. F5 gọi hàm trừ kho của F12. F12 khóa các dòng tồn kho của hóa đơn theo thứ tự `product_id` tăng dần (BR-F12-12), kiểm từng dòng còn đủ hàng (E5), trừ kho, ghi phiếu xuất.
4. F5 ghi phiếu thu, trả `200`. Màn hình hiện "Đã thu tiền" và nút in hóa đơn PDF (UC-F5.4).

#### D. Luồng thay thế và ngoại lệ
- **A1 – Hóa đơn 0 đồng:** mã giảm giá làm `total = 0` (AC-F14.4.1-03). Vẫn thu được với phiếu thu 0 đồng (V9_06) và vẫn trừ kho đủ số lượng.
- **A2 – Hoàn tiền sau này:** quản lý hoàn tiền ở F5 (UC-F5.5). Kho không tự cộng lại (BR-F12-11); xem UC-F12.3 A2.
- **E2, E3, E4:** như UC-F5.2 (403, 404 hóa đơn ngoài phạm vi, 409 người khác vừa thu hoặc hủy).
- **E5 – 422:** không đủ hàng ở một dòng: *"Không đủ hàng: {tên} chỉ còn {tồn} {đơn vị}. Hủy hóa đơn này và lập hóa đơn mới."* Hóa đơn giữ `PENDING`.

#### E. Quy tắc nghiệp vụ liên quan
- BR-F12-09, BR-F12-10, BR-F12-11, BR-F12-12; BR-F5-03, BR-F5-05, BR-F5-06.
- **Phi chức năng:** NF1 – thu tiền hóa đơn 30 dòng phản hồi dưới 2 giây. NF6 – hai quầy cùng bán món cuối không làm tồn âm.

#### G. Thiết kế giao diện và API liên quan

- API liên quan: `GET /api/v1/invoices/{id}/vietqr` (F5), `POST /api/v1/invoices/{id}/payments` (F5, gọi hàm nội bộ `InventoryService.deductForPaidInvoice`) (chi tiết xem mục 7).

#### H. User story và tiêu chí chấp nhận

##### US-F12.6.1: Lễ tân thu tiền và kho tự trừ
- **User story:** Là **lễ tân**, tôi muốn **kho tự trừ đúng số hàng khi tôi thu tiền**, để **không phải ghi xuất kho bằng tay và số tồn luôn khớp hàng đã bán**.
- **BR liên quan:** BR-F12-09, BR-F12-10, BR-F12-11, BR-F12-12
- **Version / Sprint:** v3 / Sprint 3
- **Tiêu chí chấp nhận:**
  - **AC-F12.6.1-01: Thu tiền trừ kho** (BR-F12-09)
    - **Given** Hóa đơn chờ chi nhánh 1: 2 chai nước (tồn 20), 1 đôi găng (tồn 5)
    - **When** Lễ tân thu tiền mặt
    - **Then** Trả `200`; hóa đơn `PAID`; tồn nước 18, găng 4; có 2 dòng `stock_movements` `OUT` (2 và 1), `invoice_id` = hóa đơn, `created_by` = lễ tân
  - **AC-F12.6.1-02: Thu tiền trên trang chi tiết hóa đơn cũng trừ kho** (BR-F12-09)
    - **Given** Hóa đơn chờ bán hàng lập hôm trước, chưa thu
    - **When** Lễ tân thu tiền ở `/hoa-don/{id}` (F5)
    - **Then** Kho bị trừ như AC-01
  - **AC-F12.6.1-03: Thiếu hàng lúc thu tiền** (BR-F12-09)
    - **Given** Găng tay tồn 5; hóa đơn chờ A 5 đôi, hóa đơn chờ B 5 đôi
    - **When** Thu tiền A, rồi thu tiền B
    - **Then** A `200`, tồn 0; B `422` *"Không đủ hàng: Găng tay chỉ còn 0 đôi. Hủy hóa đơn này và lập hóa đơn mới."*; B vẫn `PENDING`, không có phiếu thu của B, không có dòng `OUT` của B
  - **AC-F12.6.1-04: Một dòng thiếu thì không trừ dòng nào** (BR-F12-09)
    - **Given** Hóa đơn chờ 2 chai nước (tồn 20) và 3 đôi găng (tồn 2, do điều chỉnh sau khi lập hóa đơn)
    - **When** Thu tiền
    - **Then** Trả `422`; tồn nước vẫn 20, găng vẫn 2; hóa đơn `PENDING`
  - **AC-F12.6.1-05: Hai quầy thu cùng lúc món cuối** (BR-F12-12)
    - **Given** Nước tồn 1; hai hóa đơn chờ, mỗi hóa đơn 1 chai
    - **When** Hai lễ tân bấm thu tiền cùng lúc
    - **Then** Một bên `200`; bên kia `422` thiếu hàng; tồn cuối 0, không âm; đúng một dòng `OUT`
  - **AC-F12.6.1-06: Hóa đơn 0 đồng vẫn trừ kho** (BR-F12-09)
    - **Given** Hóa đơn 1 chai nước 10.000, đã áp mã giảm 10.000 (`total = 0`)
    - **When** Thu tiền mặt
    - **Then** `PAID`, phiếu thu 0 đồng; tồn nước giảm 1
  - **AC-F12.6.1-07: Hóa đơn bán gói không đụng kho** (BR-F12-09)
    - **Given** Hóa đơn chờ chỉ có dòng `PACKAGE`
    - **When** Thu tiền
    - **Then** Thu tiền như UC-F5.2; không có dòng `stock_movements` nào

---

## 4. Quy tắc áp dụng chung

- **BR-F12-01:** Mã hàng (`products.sku`) gồm chữ cái A–Z không dấu, chữ số và dấu gạch ngang, dài 1–50 ký tự. Hệ thống bỏ khoảng trắng hai đầu và đổi sang chữ in hoa trước khi kiểm. Mã hàng duy nhất trên toàn hệ thống, kể cả sản phẩm đã ngừng bán (`products.sku` UNIQUE). Không đổi mã hàng sau khi tạo.
- **BR-F12-02:** Tên sản phẩm bắt buộc, 1–255 ký tự sau khi bỏ khoảng trắng hai đầu. Đơn vị tính không bắt buộc, tối đa 20 ký tự (ví dụ "chai", "gói", "đôi"). Mọi câu có `{đơn vị}` (thiếu hàng ở UC-F12.5, UC-F12.6): sản phẩm không có đơn vị thì bỏ phần đơn vị, ví dụ *"Sản phẩm Khăn tập chỉ còn 3."* Giá bán là số nguyên VND từ 0 đến 100.000.000 (`ck_products_price`; mức trên chống gõ thừa số 0).
- **BR-F12-03:** Giá trên hóa đơn luôn lấy từ `products.price` ở server lúc lập hóa đơn (S7); request không có trường giá. Dòng hóa đơn chép tên (`description`) và giá (`unit_price`) lúc bán (bản chốt phạm vi dòng 126, BR-F5-09). Đổi giá sau đó không làm đổi hóa đơn đã lập, kể cả hóa đơn còn chờ.
- **BR-F12-04:** Nhập hàng: số lượng nguyên 1–100.000; giá nhập một đơn vị (`unit_cost`) không bắt buộc, nếu có thì là số nguyên ≥ 0 (`ck_stock_movements_unit_cost`); chỉ sản phẩm `ACTIVE`. Ghi một dòng `stock_movements` `IN` và cộng `inventories.quantity`; chưa có dòng tồn thì tạo dòng mới với `min_quantity = 0`. Giá nhập chỉ để tra cứu, không dùng để tính giá bán hay lãi.
- **BR-F12-05:** Điều chỉnh kho: số chênh lệch nguyên, khác 0, từ −100.000 đến 100.000; dương là tăng, âm là giảm, lưu nguyên dấu trong `stock_movements.quantity` với `type = ADJUST` (ERD, `ck_stock_movements_quantity`). Lý do (`note`) bắt buộc, 1–500 ký tự. Tồn sau điều chỉnh không âm (`ck_inventories_quantity`). Sản phẩm đã ngừng bán vẫn điều chỉnh được. Màn hình cho nhập số đếm thực tế rồi tự tính số chênh lệch; API chỉ nhận số chênh lệch.
- **BR-F12-06:** Mức cảnh báo (`inventories.min_quantity`) đặt riêng cho từng (chi nhánh, sản phẩm), số nguyên 0–100.000. 0 nghĩa là không cảnh báo "Sắp hết" (vẫn báo "Hết hàng" khi tồn 0).
- **BR-F12-07:** Tình trạng tồn, tính lúc xem, theo thứ tự: tồn = 0 → "Hết hàng" (`OUT`); tồn < `min_quantity` → "Sắp hết" (`LOW`); còn lại "Còn hàng" (`OK`). Tồn bằng đúng mức cảnh báo là "Còn hàng" (ERD: "dưới mức này thì cảnh báo"; trưởng nhóm chốt 02/12). Sản phẩm chưa có dòng `inventories` ở chi nhánh coi như tồn 0, mức 0. **Số sản phẩm cần nhập** = số sản phẩm `ACTIVE` có tình trạng `LOW` hoặc `OUT`. Cảnh báo chỉ hiện trên màn M-12a, không gửi thông báo. Tìm theo một phần mã hàng hoặc tên, không phân biệt hoa thường.
- **BR-F12-08:** Lịch sử kho của một sản phẩm ở một chi nhánh: mọi dòng `stock_movements`, mới nhất trước (`created_at` giảm dần, cùng thời điểm thì `id` giảm dần), phân trang `PageResponse` (`size` 1–100, mặc định 20), lọc theo loại và khoảng ngày theo giờ Việt Nam. Mỗi dòng hiện loại ("Nhập", "Xuất bán", "Điều chỉnh"), số lượng có dấu theo chiều (nhập +, xuất −, điều chỉnh giữ dấu), giá nhập, mã hóa đơn (dòng `OUT`), lý do, tên người thao tác, thời điểm. Lịch sử kho không sửa, không xóa.
- **BR-F12-09:** **Kho trừ lúc thu tiền**, không trừ lúc lập hóa đơn (trưởng nhóm chốt 02/12). Khi F5 xác nhận thu tiền một hóa đơn có dòng `PRODUCT`, trong cùng giao dịch: mỗi dòng `PRODUCT` trừ `inventories.quantity` của (chi nhánh hóa đơn, sản phẩm) đúng `invoice_items.quantity` và ghi một dòng `stock_movements` `OUT` (số dương, `invoice_id` = hóa đơn, `created_by` = người thu tiền). Một dòng thiếu hàng thì cả giao dịch thu tiền bị từ chối (`422`), không trừ dòng nào, không có phiếu thu. Áp dụng cho mọi nơi thu tiền (M-12b, `/hoa-don/{id}`). Thu tiền không kiểm lại trạng thái bán và giá của sản phẩm (đã chốt vào dòng hóa đơn lúc lập).
- **BR-F12-10:** Lập hóa đơn chỉ **kiểm** còn đủ hàng tại thời điểm lập (để báo sớm cho lễ tân), không giữ hàng. Vì không giữ hàng nên **hủy hóa đơn chờ** (F5 hủy tay) **không đổi tồn kho** và không ghi lịch sử kho. Hóa đơn bán hàng luôn là `COUNTER`, nên không bị tác vụ tự hủy của F7 đụng tới (BR-F5-07).
- **BR-F12-11:** **Hoàn tiền không tự cộng kho** (trưởng nhóm chốt 02/12). Hoàn tiền (F5 UC-F5.5) để sửa sai sót khi thu tiền; hàng đã giao có thể đã dùng. Hàng thật sự quay về quầy thì quản lý điều chỉnh kho dương (UC-F12.3 A2), ghi số hóa đơn vào lý do. F12 không sửa `RefundService`.
- **BR-F12-12:** Thao tác đồng thời (NF6): mọi thay đổi tồn (nhập, điều chỉnh, trừ kho lúc thu tiền) khóa dòng `inventories` bằng `SELECT ... FOR UPDATE` trước khi kiểm và cộng trừ, nên chạy lần lượt, không mất số, không âm. Thu tiền hóa đơn nhiều dòng khóa các dòng tồn theo `product_id` tăng dần để tránh khóa chéo. Sửa sản phẩm không khóa (bảng `products` không có cột `version`; hai người sửa cùng lúc thì bản lưu sau thắng, nhật ký F17 giữ cả hai lần). Hóa đơn dùng khóa lạc quan `invoices.version` (BR-F5-05).
- **BR-F12-13:** Phân quyền (S3):
  - Danh mục sản phẩm (UC-F12.1): **chỉ** `SUPER_ADMIN` tạo, sửa, ngừng, mở bán (danh mục chung toàn chuỗi; trưởng nhóm chốt lại 02/12 cho khớp BR-F18-06). `BRANCH_MANAGER` chỉ xem danh mục; gọi API ghi sản phẩm trả `403`.
  - Kho (UC-F12.2–4): `BRANCH_MANAGER` chỉ chi nhánh của mình (trường chi nhánh trong request bị bỏ qua); `SUPER_ADMIN` mọi chi nhánh, bắt buộc gửi chi nhánh. Với chi nhánh đã ngừng (`INACTIVE`), chỉ `SUPER_ADMIN` vẫn thao tác kho được để dọn dẹp dữ liệu, còn nhân viên chi nhánh đó bị chặn `403` (xem [BR-F18-03](dac-ta-use-case-f18-da-chi-nhanh.md#4-quy-tắc-áp-dụng-chung)).
  - Bán hàng (UC-F12.5–6): `RECEPTIONIST`, `BRANCH_MANAGER` ở chi nhánh của mình. `SUPER_ADMIN` không lập hóa đơn bán hàng (không gắn chi nhánh); thu tiền theo quyền của F5 (BR-F5-03).
  - Danh sách hàng đang bán kèm số tồn cho màn M-12b: `RECEPTIONIST`, `BRANCH_MANAGER`, chỉ chi nhánh mình. Lễ tân không gọi được API kho của UC-F12.2–4 (chốt 02/12).
  - `TRAINER`, `MEMBER`: `403` trên mọi API F12.
- **BR-F12-14:** Ghi `audit_logs` qua `AuditLogService` (N3) trong cùng giao dịch (S9 nhóm "giá" và "xóa dữ liệu"; BR-F17-04 c; tên `action` theo BR-F17-08):
  - Sản phẩm: tạo `CREATE`, sửa `UPDATE` (chỉ trường đã đổi, giá trị cũ và mới), ngừng bán `DEACTIVATE`, mở bán `ACTIVATE`; `entity = products`, `branch_id` rỗng (danh mục chung).
  - Điều chỉnh kho: `ADJUST_STOCK`; `entity = inventories`, `entity_id` = dòng tồn, `branch_id` = chi nhánh; `old_value` gồm tồn cũ, `new_value` gồm tồn mới, số chênh lệch, lý do.
  - Nhập hàng, xuất bán, đặt mức cảnh báo không ghi nhật ký: không thuộc S9, và nhập, xuất đã có lịch sử kho với người thao tác.
- **BR-F12-15:** Không xóa sản phẩm (quy tắc mã số 8); muốn dừng bán thì ngừng (`INACTIVE`), mở lại được. Sản phẩm ngừng bán: không hiện trên M-12b, không lập hóa đơn mới, không nhập hàng; vẫn hiện trên M-12a (lọc theo trạng thái), vẫn điều chỉnh kho được. Hóa đơn chờ đã có sản phẩm đó vẫn thu tiền được (BR-F12-09).
- **BR-F12-16:** Khách mua hàng tại quầy không cần hồ sơ hội viên (bản chốt phạm vi dòng 128). Hóa đơn bán hàng **luôn** để `member_id` rỗng, kể cả khi khách là hội viên; màn M-12b không có ô chọn hội viên (trưởng nhóm chốt 02/12, để S3-36 gọn vì F12 đứng cuối thứ tự cắt). Hệ quả: hóa đơn bán hàng không hiện trên cổng hội viên; báo cáo F16 tính doanh thu bán hàng như khách lẻ (`LEFT JOIN members`).
- **BR-F12-17:** Hóa đơn bán hàng chỉ có dòng `PRODUCT`: 1–30 dòng, mỗi sản phẩm một dòng, số lượng nguyên 1–999 mỗi dòng. Bán gói vẫn ở `/ban-goi` (F3). Mã giảm giá áp sau khi lập, qua API của F14 (BR-F14-14); request lập hóa đơn không có trường mã.
- **Phi chức năng:** NF1 – mọi API F12 phản hồi dưới 2 giây. S7 – giá và tổng tiền tính ở server. NF6 – BR-F12-12.

---

## 5. Bảng dữ liệu liên quan

Nguồn: `erd-v2.dbml`, migration `V6_01`, `V6_02`, `V6_03`, `V6_05`, `V6_06`, `V8_03`. **Không có migration mới** (research R1).

### 5.1. Bảng và cột

#### `products` (V6_01) – danh mục chung toàn chuỗi

| Tên cột | Kiểu dữ liệu | Ràng buộc | Ý nghĩa / Ghi chú | Dùng ở |
| --- | --- | --- | --- | --- |
| `id` | `bigint` | PK, Generated Always | | UC-F12.1–6 |
| `sku` | `varchar(50)` | NOT NULL, UNIQUE | Mã hàng, lưu chữ in hoa, `^[A-Z0-9-]{1,50}$` (kiểm ở service, BR-F12-01). Không sửa | UC-F12.1, 4, 5 |
| `name` | `varchar(255)` | NOT NULL | Chép vào `invoice_items.description` lúc lập hóa đơn | UC-F12.1, 4, 5 |
| `price` | `integer` | NOT NULL, CHECK `price >= 0` | Giá bán, VND. Service đòi ≤ 100.000.000 (BR-F12-02) | UC-F12.1, 5 |
| `unit` | `varchar(20)` | | Đơn vị tính ("chai", "đôi"); hiện trong câu lỗi thiếu hàng | UC-F12.1, 5, 6 |
| `status` | `varchar(20)` | NOT NULL, mặc định `ACTIVE`, CHECK IN (`ACTIVE`,`INACTIVE`) | `INACTIVE` = ngừng bán, không xóa (BR-F12-15) | UC-F12.1, 2, 4, 5 |
| `created_at`, `updated_at` | `timestamptz` | NOT NULL | UTC | |

Không có `branch_id` (danh mục chung, quy tắc mã số 9 áp cho `inventories`, `stock_movements`). Không có `version` (research R1).

#### `inventories` (V6_02) – tồn theo chi nhánh

| Tên cột | Kiểu dữ liệu | Ràng buộc | Ý nghĩa / Ghi chú | Dùng ở |
| --- | --- | --- | --- | --- |
| `id` | `bigint` | PK | `entity_id` của nhật ký `ADJUST_STOCK` | UC-F12.3 |
| `branch_id` | `bigint` | NOT NULL, FK `branches.id` (V8_03) | | UC-F12.2–6 |
| `product_id` | `bigint` | NOT NULL, FK `products.id`; UNIQUE (`branch_id`, `product_id`) | Mỗi (chi nhánh, sản phẩm) một dòng; tạo lúc nhập hoặc đặt mức cảnh báo lần đầu | UC-F12.2–6 |
| `quantity` | `integer` | NOT NULL, mặc định 0, CHECK `quantity >= 0` | Tồn hiện tại. Tăng khi `IN`, giảm khi `OUT`, cộng có dấu khi `ADJUST` | UC-F12.2–6 |
| `min_quantity` | `integer` | NOT NULL, mặc định 0, CHECK `min_quantity >= 0` | Mức cảnh báo (BR-F12-06, BR-F12-07). Service đòi ≤ 100.000 | UC-F12.3, 4 |
| `version` | `integer` | NOT NULL, mặc định 0 | `@Version`; thay đổi tồn đi qua khóa bi quan (research R5) | UC-F12.2, 3, 6 |
| `created_at`, `updated_at` | `timestamptz` | NOT NULL | UTC | |

#### `stock_movements` (V6_03) – lịch sử kho, chỉ thêm

| Tên cột | Kiểu dữ liệu | Ràng buộc | Ý nghĩa / Ghi chú | Dùng ở |
| --- | --- | --- | --- | --- |
| `id` | `bigint` | PK | | UC-F12.2, 3, 4, 6 |
| `branch_id` | `bigint` | NOT NULL, FK `branches.id` | | UC-F12.2, 3, 4, 6 |
| `product_id` | `bigint` | NOT NULL, FK `products.id` | | UC-F12.2, 3, 4, 6 |
| `invoice_id` | `bigint` | FK `invoices.id` | Chỉ có với `OUT` (bán hàng) | UC-F12.4, 6 |
| `created_by` | `bigint` | NOT NULL, FK `users.id` | Người nhập, điều chỉnh, hoặc người thu tiền (`OUT`) | UC-F12.2, 3, 4, 6 |
| `type` | `varchar(20)` | NOT NULL, CHECK IN (`IN`,`OUT`,`ADJUST`) | | UC-F12.2, 3, 4, 6 |
| `quantity` | `integer` | NOT NULL, CHECK `(type = 'ADJUST' AND quantity <> 0) OR quantity > 0` | `IN`, `OUT` số dương; `ADJUST` có dấu (BR-F12-05) | UC-F12.2, 3, 4, 6 |
| `unit_cost` | `integer` | CHECK `unit_cost IS NULL OR (type = 'IN' AND unit_cost >= 0)` | Giá nhập, chỉ `IN`, không bắt buộc | UC-F12.2, 4 |
| `note` | `text` | | Ghi chú nhập (≤ 500); lý do điều chỉnh (bắt buộc, ≤ 500) | UC-F12.2, 3, 4 |
| `created_at`, `updated_at` | `timestamptz` | NOT NULL | UTC; lọc theo ngày Việt Nam | UC-F12.4 |

Chỉ mục có sẵn: `ix_stock_movements_branch_product_created_at` (lịch sử kho), `ix_stock_movements_invoice_id`.

#### Cột của bảng khác (qua hàm của N2, F5, N3)

| Bảng | Cột | F12 làm gì | Dùng ở |
| --- | --- | --- | --- |
| `invoices` | `branch_id`, `member_id`, `created_by`, `source = COUNTER`, `status = PENDING`, `subtotal`, `discount = 0`, `total` | Tạo qua hàm N2 (research R3). `member_id` luôn rỗng (BR-F12-16) | UC-F12.5 |
| `invoice_items` | `item_type = PRODUCT`, `product_id`, `description`, `quantity`, `unit_price`, `amount` | Tạo qua hàm N2; `description`, `unit_price` chép từ `products` lúc lập (BR-F12-03) | UC-F12.5 |
| `invoice_items` | `discount_amount` | F12 không ghi; F14 chia khi áp mã | UC-F12.5 A1 |
| `invoices` | `status`, `paid_at`; `payments` | F12 không ghi; F5 `pay()` ghi, cùng giao dịch với trừ kho | UC-F12.6 |
| `audit_logs` | `action`, `entity`, `entity_id`, `branch_id`, `old_value`, `new_value` | Ghi qua N3 (research R9) | UC-F12.1, 3 |

#### Cột chỉ đọc

| Bảng | Cột | Vì sao | Dùng ở |
| --- | --- | --- | --- |
| `staff` | `branch_id` | Phạm vi chi nhánh của QL, LT | UC-F12.2–6 |
| `branches` | `id` | Kiểm chi nhánh chủ chuỗi chọn | UC-F12.2–4 |
| `users` | tên qua `staff.full_name` | Tên người thao tác trong lịch sử kho | UC-F12.4 |

### 5.2. Chuyển trạng thái

**Sản phẩm (`products.status`):**

```
ACTIVE ──ngừng bán──▶ INACTIVE
INACTIVE ──mở bán──▶ ACTIVE
```

**Tình trạng tồn (tính lúc xem, BR-F12-07), theo thứ tự:**

```
COALESCE(quantity, 0) = 0                     → OUT "Hết hàng"
COALESCE(quantity, 0) < COALESCE(min_quantity, 0) → LOW "Sắp hết"
còn lại                                        → OK  "Còn hàng"
```

**Hóa đơn bán hàng và kho:**

```
(lập)            ──▶ PENDING        tồn không đổi; chỉ kiểm đủ hàng
PENDING ──áp/gỡ mã (F14)──▶ PENDING  tồn không đổi
PENDING ──hủy (F5)──▶ CANCELLED      tồn không đổi, không có stock_movements
PENDING ──thu tiền (F5 pay)──▶ PAID  mỗi dòng PRODUCT: quantity −= n, thêm OUT(n, invoice_id); thiếu hàng thì 422, rollback
PAID ──hoàn tiền (F5)──▶ REFUNDED    tồn không đổi; QL tự ADJUST nếu hàng về lại
```

### 5.3. Thay đổi tồn theo loại

| Thao tác | `stock_movements` | `inventories.quantity` | Ví dụ (tồn 20) |
| --- | --- | --- | --- |
| Nhập 24, giá 6.000 | `IN`, `quantity = 24`, `unit_cost = 6000` | `+24` | 44 |
| Bán 2 (thu tiền HD000120) | `OUT`, `quantity = 2`, `invoice_id` = HD000120 | `−2` | 18 |
| Kiểm kê thiếu 2 | `ADJUST`, `quantity = -2`, `note` = lý do | `+(−2)` | 18 |
| Kiểm kê thừa 3 | `ADJUST`, `quantity = 3` | `+3` | 23 |

Lịch sử kho hiển thị số có dấu theo chiều: `IN` +, `OUT` −, `ADJUST` giữ dấu.

### 5.4. Kiểm tra dữ liệu (validation)

| Trường | Quy tắc | Lỗi |
| --- | --- | --- |
| `sku` (tạo) | Bắt buộc; sau `trim` và in hoa khớp `^[A-Z0-9-]{1,50}$` | 400 |
| `name` | Bắt buộc, 1–255 ký tự sau `trim` | 400 |
| `unit` | Không bắt buộc, ≤ 20 ký tự | 400 |
| `price` | Bắt buộc, số nguyên; 0–100.000.000 | 400 nếu thiếu, không phải số nguyên; 422 ngoài khoảng |
| `quantity` (nhập) | Bắt buộc, số nguyên; 1–100.000 | 400 / 422 |
| `unitCost` | Không bắt buộc; số nguyên ≥ 0 | 400 / 422 |
| `note` (nhập) | Không bắt buộc; ≤ 500 ký tự | 400 |
| `change` (điều chỉnh) | Bắt buộc, số nguyên; khác 0; −100.000 đến 100.000; tồn sau ≥ 0 | 400 / 422 |
| `note` (điều chỉnh) | Bắt buộc, 1–500 ký tự sau `trim` | 400 |
| `minQuantity` | Bắt buộc, số nguyên; 0–100.000 | 400 / 422 |
| `branchId` (kho) | QL: bỏ qua; CC: bắt buộc, phải tồn tại | 400 / 404 |
| `items` (lập hóa đơn) | 1–30 phần tử; `productId` không trùng | 400 |
| `items[].quantity` | Số nguyên 1–999 | 400 |
| Giá, thành tiền, tổng tiền trong request lập hóa đơn | Bỏ qua (không có trong DTO) | — |

---

## 6. Tích hợp với chức năng liên quan

- **N2 (S3-11, Thái Hùng Lân, gộp 03/12):** hàm lập hóa đơn `PENDING` nhiều dòng `PRODUCT` với `member_id` rỗng (UC-F12.5 bước 4). F12 không sửa `Invoice`, `InvoiceItem`, `InvoiceService` (kế hoạch Sprint 3 mục 7).
- **F5 (Thái Hùng Lân):** `InvoiceService.pay()` gọi hàm trừ kho của F12 cho hóa đơn có dòng `PRODUCT`, trong cùng giao dịch, sau khi kiểm hóa đơn và trước khi ghi phiếu thu (BR-F12-09). `cancel()` và `RefundService` **không** cần đổi cho F12 (BR-F12-10, BR-F12-11). Việc này là thay đổi trong mã của Hùng Lân: mở issue cho Hùng Lân, hoặc gộp vào N2 nếu N2 chưa gộp.
- **F14 (Phạm Gia Bảo, Nguyễn Anh Tú):** API áp, gỡ mã (UC-F14.4–5) và ô M-14b gộp 05/12. Phú Trọng gắn M-14b vào M-12b trong S3-36.
- **N3 (S3-12, Bùi Trần Đức Việt):** `AuditLogService.record(...)` (BR-F12-14).
- **N1 (S3-10, Nguyễn Anh Tú):** route `/kho` (mục menu "Kho" cho `BRANCH_MANAGER`, `SUPER_ADMIN`) và `/ban-hang` (mục menu "Bán hàng" cho `RECEPTIONIST`, `BRANCH_MANAGER`), trang tạm.
- **F16 (Lê Phước Minh Quân):** doanh thu bán hàng đọc `invoice_items` `PRODUCT` với `LEFT JOIN members`; F12 không đổi gì cho F16.
- **N4 (S3-13, Nguyễn Phú Trọng):** dữ liệu mẫu: khoảng 10 sản phẩm (nước, đồ ăn, phụ kiện), một sản phẩm ngừng bán; tồn ở chi nhánh mặc định có món "Còn hàng", "Sắp hết" (tồn dưới `min_quantity`), "Hết hàng"; lịch sử nhập, điều chỉnh; vài hóa đơn bán hàng đã `PAID` kèm dòng `OUT` khớp.

---

## 7. API

Mọi API yêu cầu `Authorization: Bearer <access_token>`. Khi có lỗi, API trả `ProblemDetail` bằng tiếng Việt.

Vai trò viết tắt: LT = Lễ tân, QL = Quản lý chi nhánh, CC = Chủ chuỗi.

| # | Phương thức và đường dẫn | Vai trò | UC | Issue |
| --- | --- | --- | --- | --- |
| 1 | `POST /api/v1/products` | CC | UC-F12.1 | S3-35 |
| 2 | `PUT /api/v1/products/{id}` | CC | UC-F12.1 | S3-35 |
| 3 | `PUT /api/v1/products/{id}/deactivate` | CC | UC-F12.1 | S3-35 |
| 4 | `PUT /api/v1/products/{id}/activate` | CC | UC-F12.1 | S3-35 |
| 5 | `GET /api/v1/inventories` | QL, CC | UC-F12.1, 4 | S3-35 |
| 6 | `GET /api/v1/inventories/summary` | QL, CC | UC-F12.4 | S3-35 |
| 7 | `POST /api/v1/inventories/imports` | QL, CC | UC-F12.2 | S3-35 |
| 8 | `POST /api/v1/inventories/adjustments` | QL, CC | UC-F12.3 | S3-35 |
| 9 | `PUT /api/v1/inventories/min-quantity` | QL, CC | UC-F12.3 | S3-35 |
| 10 | `GET /api/v1/inventories/movements` | QL, CC | UC-F12.4 | S3-35 |
| 11 | `GET /api/v1/pos/products` | LT, QL | UC-F12.5 | S3-36 |
| 12 | `POST /api/v1/pos/invoices` | LT, QL | UC-F12.5 | S3-36 |
| — | `POST /api/v1/invoices/{id}/promotion`, `DELETE …/promotion` (F14) | LT, QL, CC | UC-F12.5 A1 | S3-33 |
| — | `GET /api/v1/invoices/{id}/vietqr` (F5, có sẵn) | LT, QL | UC-F12.6 | — |
| — | `POST /api/v1/invoices/{id}/payments` (F5, có sẵn; gọi trừ kho) | LT, QL | UC-F12.6 | việc của Hùng Lân |
| — | `PUT /api/v1/invoices/{id}/cancel` (F5, có sẵn; không đổi kho) | LT, QL, CC | UC-F12.5 A2 | — |

Hàm nội bộ (không phải API): `InventoryService.deductForPaidInvoice(invoiceId, branchId, lines, userId)` (research R4), gọi từ `InvoiceService.pay()`.

### 7.1. Tạo sản phẩm

`POST /api/v1/products`

```json
{ "sku": "nuoc-suoi-500", "name": "Nước suối 500ml", "unit": "chai", "price": 10000 }
```

`201 Created`: `ProductDto`

```json
{ "id": 12, "sku": "NUOC-SUOI-500", "name": "Nước suối 500ml", "unit": "chai", "price": 10000,
  "status": "ACTIVE", "createdAt": "2026-12-03T02:00:00Z", "updatedAt": "2026-12-03T02:00:00Z" }
```

Lỗi: `400` (E1), `401`, `403` (E2), `409` mã hàng đã tồn tại (E4), `422` giá ngoài 0–100.000.000 (E5).

### 7.2. Sửa sản phẩm

`PUT /api/v1/products/{id}`

```json
{ "name": "Nước suối 500ml", "unit": "chai", "price": 12000 }
```

Thao tác này thay toàn bộ ba trường `name`, `unit` và `price`. Bắt buộc gửi `name` và `price`. Nếu thiếu `unit`, hoặc giá trị là `null` hay chuỗi rỗng sau khi bỏ khoảng trắng hai đầu, hệ thống đặt đơn vị tính về `null`. Hệ thống bỏ qua `sku` và `status` nếu gửi kèm.

`200 OK`: `ProductDto`. Lỗi: `400`, `403`, `404`, `422`.

### 7.3. Ngừng bán sản phẩm

`PUT /api/v1/products/{id}/deactivate` – không có body.

`200 OK` trả `ProductDto` với `status = INACTIVE`. Các mã lỗi gồm `403`, `404` và `422` (*"Sản phẩm đã ở trạng thái này."*).

### 7.4. Mở bán sản phẩm

`PUT /api/v1/products/{id}/activate` – không có body.

`200 OK` trả `ProductDto` với `status = ACTIVE`. Các mã lỗi gồm `403`, `404` và `422` (*"Sản phẩm đã ở trạng thái này."*).

### 7.5. Bảng tồn kho

`GET /api/v1/inventories?branchId=1&q=nuoc&stockStatus=LOW,OUT&productStatus=ACTIVE&page=0&size=20`

- `branchId`: CC bắt buộc; QL bị bỏ qua.
- `q`: một phần mã hàng hoặc tên, không phân biệt hoa thường.
- `stockStatus` (không bắt buộc, nhiều giá trị): `OK`, `LOW`, `OUT`.
- `productStatus` (không bắt buộc): `ACTIVE`, `INACTIVE`; bỏ trống = cả hai.
- Sắp: `OUT`, `LOW`, `OK`, rồi tên (research R6).

`200 OK`: `PageResponse<InventoryRowDto>`

```json
{ "content": [
    { "productId": 12, "sku": "NUOC-SUOI-500", "name": "Nước suối 500ml", "unit": "chai", "price": 10000,
      "productStatus": "ACTIVE", "branchId": 1, "quantity": 18, "minQuantity": 24, "stockStatus": "LOW" }
  ], "page": 0, "size": 20, "totalElements": 1, "totalPages": 1 }
```

Sản phẩm chưa có dòng tồn ở chi nhánh: `quantity = 0`, `minQuantity = 0`, `stockStatus = OUT`.

Lỗi: `400` (CC thiếu `branchId`, tham số sai), `403`, `404` chi nhánh không tồn tại.

### 7.6. Số sản phẩm cần nhập

`GET /api/v1/inventories/summary?branchId=1`

`200 OK`

```json
{ "branchId": 1, "lowCount": 1, "outCount": 2, "needRestockCount": 3 }
```

Chỉ đếm sản phẩm `ACTIVE` (BR-F12-07).

### 7.7. Nhập hàng

`POST /api/v1/inventories/imports`

```json
{ "branchId": null, "productId": 12, "quantity": 48, "unitCost": 6000, "note": "Nhập lô đầu tháng" }
```

`201 Created`: `StockMovementDto` kèm tồn mới

```json
{ "id": 301, "branchId": 1, "productId": 12, "productName": "Nước suối 500ml", "type": "IN", "quantity": 48,
  "signedQuantity": 48, "unitCost": 6000, "invoiceId": null, "invoiceCode": null, "note": "Nhập lô đầu tháng",
  "createdBy": 5, "createdByName": "Nguyễn Văn Quản", "createdAt": "2026-12-03T02:10:00Z", "quantityAfter": 48 }
```

Lỗi: `400`, `403`, `404` sản phẩm hoặc chi nhánh không tồn tại, `422` (E5 UC-F12.2).

### 7.8. Điều chỉnh kho

`POST /api/v1/inventories/adjustments`

```json
{ "branchId": null, "productId": 12, "change": -2, "note": "Vỡ 2 chai" }
```

`change` là số chênh lệch có dấu; giao diện tính từ số đếm thực tế (BR-F12-05).

`201 Created`: `StockMovementDto` với `type = ADJUST`, `quantity = -2`, `signedQuantity = -2`, `quantityAfter`.

Lỗi: `400` (thiếu lý do), `403`, `404`, `422` (bằng 0, vượt giới hạn, tồn sau âm).

### 7.9. Đặt mức cảnh báo

`PUT /api/v1/inventories/min-quantity`

```json
{ "branchId": null, "productId": 12, "minQuantity": 24 }
```

`200 OK`: `InventoryRowDto` của sản phẩm đó. Lỗi: `400`, `403`, `404`, `422` ngoài 0–100.000.

### 7.10. Lịch sử kho

`GET /api/v1/inventories/movements?branchId=1&productId=12&type=OUT&fromDate=2026-12-01&toDate=2026-12-03&page=0&size=20`

- `productId` bắt buộc; `type` (`IN`, `OUT`, `ADJUST`), `fromDate`, `toDate` (ngày Việt Nam, tính cả hai đầu) không bắt buộc.
- Sắp `createdAt` giảm dần, rồi `id` giảm dần.

`200 OK` trả `PageResponse<StockMovementDto>`. Mỗi dòng lịch sử đều có trường `quantityAfter` với giá trị `null`.

Lỗi: `400` (`fromDate` sau `toDate`, `size` ngoài 1–100), `403`, `404` sản phẩm không tồn tại.

### 7.11. Hàng đang bán kèm tồn (màn M-12b)

`GET /api/v1/pos/products?q=nuoc`

Chi nhánh luôn là chi nhánh của người gọi. Chỉ sản phẩm `ACTIVE`, sắp theo tên, không phân trang (vài trăm món).

`200 OK`

```json
[ { "productId": 12, "sku": "NUOC-SUOI-500", "name": "Nước suối 500ml", "unit": "chai", "price": 10000, "quantity": 20 },
  { "productId": 15, "sku": "KHAN", "name": "Khăn tập", "unit": "cái", "price": 50000, "quantity": 0 } ]
```

Lỗi: `401`, `403` (CC, huấn luyện viên, hội viên).

### 7.12. Lập hóa đơn bán hàng

`POST /api/v1/pos/invoices`

```json
{ "items": [ { "productId": 12, "quantity": 2 }, { "productId": 20, "quantity": 1 } ] }
```

Không có trường giá, tổng tiền, mã giảm giá (S7, BR-F14-14). Gửi kèm thì bị bỏ qua.

`201 Created`: `PosInvoiceDto`

```json
{ "invoiceId": 120, "invoiceCode": "HD000120", "status": "PENDING", 
  "items": [
    { "invoiceItemId": 501, "productId": 12, "description": "Nước suối 500ml", "quantity": 2, "unitPrice": 10000, "amount": 20000, "discountAmount": 0 },
    { "invoiceItemId": 502, "productId": 20, "description": "Găng tay", "quantity": 1, "unitPrice": 150000, "amount": 150000, "discountAmount": 0 } ],
  "subtotal": 170000, "discount": 0, "total": 170000 }
```

Lỗi: `400` (giỏ rỗng, quá 30 dòng, trùng sản phẩm, số lượng ngoài 1–999), `401`, `403`, `404` sản phẩm không tồn tại, `422` (ngừng bán, không đủ hàng).

Hóa đơn luôn có `member_id` rỗng (BR-F12-16).

### Thu tiền (F5, có sẵn) – thêm hành vi

`POST /api/v1/invoices/{id}/payments` giữ nguyên request, response của F5. Thêm:

- Hóa đơn có dòng `PRODUCT`: trừ kho trong cùng giao dịch (BR-F12-09).
- Lỗi mới `422`: *"Không đủ hàng: {tên} chỉ còn {tồn} {đơn vị}. Hủy hóa đơn này và lập hóa đơn mới."*

---

## 8. Quyết định và giả định

### 8.1. Làm rõ yêu cầu (Clarifications)

#### Session 2026-12-02

- Q: Kho bị trừ lúc lập hóa đơn chờ hay lúc thu tiền? Hủy hóa đơn sản phẩm thì kho làm gì? → A: Trừ lúc thu tiền (F5 `pay()`), trong cùng giao dịch; lập hóa đơn chỉ kiểm còn đủ hàng. Hủy hóa đơn chờ không đổi kho (BR-F12-09, BR-F12-10).
- Q: Hoàn tiền hóa đơn sản phẩm đã thu thì kho làm gì? → A: Không tự cộng kho. Hàng thật sự về quầy thì quản lý điều chỉnh kho tay, ghi số hóa đơn vào lý do (BR-F12-11).
- Q: Ai tạo, sửa sản phẩm và giá bán (danh mục chung toàn chuỗi)? → A: **Chỉ chủ chuỗi**; quản lý chi nhánh chỉ xem danh mục. Đổi giá ghi nhật ký F17 (BR-F12-13, BR-F12-14). (Chốt lại 02/12 sau rà soát: giá chung toàn chuỗi thì quản lý một chi nhánh không được đổi giá của chi nhánh khác; khớp BR-F18-06.)
- Q: Hai người cùng sửa một sản phẩm thì sao? → A: Không khóa, bản lưu sau thắng, nhật ký F17 giữ cả hai lần; bảng `products` không có cột `version` và không thêm migration (phát hiện lúc lập kế hoạch, BR-F12-12, research R1).
- Q: Khi bán hàng, lễ tân có được chọn hội viên để gắn vào hóa đơn không? → A: Không. Hóa đơn bán hàng luôn để `member_id` rỗng (BR-F12-16).
- Q: Tồn bằng đúng mức cảnh báo thì báo "Sắp hết" hay "Còn hàng"? → A: "Còn hàng"; chỉ cảnh báo khi tồn nhỏ hơn mức (BR-F12-07, theo ERD).
- Q: Lễ tân có xem tồn kho không? → A: Không vào màn kho M-12a; màn bán hàng M-12b hiện số tồn của từng món (kế hoạch Sprint 3 mục 11, chốt 02/12).

### 8.2. Giả định cần người duyệt xác nhận

> **Trưởng nhóm xác nhận 02/12:** các giả định dưới đây đã trở thành quy tắc của chức năng.

1. Các giới hạn số: giá ≤ 100.000.000 đ, nhập và điều chỉnh ≤ 100.000 mỗi lần, mức cảnh báo ≤ 100.000, giỏ ≤ 30 dòng, số lượng mỗi dòng ≤ 999. Bản chốt phạm vi không có con số; chọn để chặn gõ nhầm.
2. Chủ chuỗi không bán tại quầy vì không gắn chi nhánh (giống cách F3 lập hóa đơn bán gói).
3. Thông báo thiếu hàng nêu số tồn hiện tại. Lễ tân thấy được số tồn trên M-12b nên không lộ thêm gì.
