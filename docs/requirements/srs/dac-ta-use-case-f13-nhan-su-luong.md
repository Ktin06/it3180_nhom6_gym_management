# Đặc tả Use Case – F13: Nhân sự và lương

> Ghép từ specs/013-f13-nhan-su-luong/ (spec.md, data-model.md, contracts/api.md) ngày 10/12/2026 (S3-06). Từ ngày này file này là bản chuẩn.
> Ghi chú "research Rn" trỏ tới lý do chọn thiết kế trong [research.md](../../../specs/013-f13-nhan-su-luong/research.md), không ghép vào SRS.

- **Mã chức năng:** F13
- **Version:** v3 (Mục tiêu); đứng thứ ba trong thứ tự cắt (F18 → F19 → F13 → F12)
- **Người biên soạn:** Bùi Trần Đức Việt (nháp do trưởng nhóm lập bằng Spec Kit, 02/12/2026)
- **Người duyệt chéo:** Thái Hùng Lân; Nguyễn Trọng Việt duyệt thêm phần đọc `staff`, `pt_sessions`
- **Tài liệu chuẩn tham chiếu:**
  - [Bản chốt phạm vi](../ban-chot-pham-vi.md) – bảng chức năng (dòng 55), vai trò Quản lý chi nhánh "quản lý nhân viên, ca làm" (dòng 31), hoa hồng PT (dòng 120), phạm vi không làm "máy chấm công vân tay" (dòng 138), "kế toán, thuế" (dòng 142), S3, S5, S7, S9
  - [ERD v2 (`erd-v2.dbml`)](../../design/erd/erd-v2.dbml) – nhóm 7 Nhân sự: `staff`, `shifts`, `attendances`, `payrolls`; `pt_sessions.commission_amount`; `audit_logs`
  - [Thiết kế dữ liệu](../../design/erd/thiet-ke-du-lieu.md) – dòng 20 (`payrolls.branch_id` chép lúc tính lương), dòng 98–101, ràng buộc "Hoa hồng PT chụp lúc DONE" (dòng 148)
  - [Quy tắc mã nguồn](../../guides/quy-tac-ma-nguon.md) – quy tắc 6 (tiền nguyên VND), 7 (UTC, ngày Việt Nam), 8 (không xóa cứng)
  - [ADR 0012](../../decisions/0012-quy-uoc-ma-truy-vet.md)
  - Kế hoạch Sprint 3 – mục 8 (M-13a, M-13b, M-13c), mục 10.1 (hồ sơ nhân viên tối thiểu, chốt 02/12), dòng S3-29, S3-31
  - Liên quan: [F9](dac-ta-use-case-f9-huan-luyen-vien.md) (BR-F9.8 hoa hồng, xác nhận buổi), [F16](dac-ta-use-case-f16-bao-cao-nang-cao.md) (BR-F16-06, BR-F16-07: cùng mốc tháng), [F17](dac-ta-use-case-f17-nhat-ky-hoat-dong.md) (BR-F17-04 c), [F15](dac-ta-use-case-f15-bao-luu-va-chuyen-nhuong.md) (AC-F15.5.1-04)

---

## 1. Tổng quan chức năng

F13 giúp quản lý chi nhánh trả lương cho nhân viên. Có ba phần:

| Phần | Làm gì | Màn hình |
| --- | --- | --- |
| Ca làm và chấm công | Quản lý xếp ca cho lễ tân, huấn luyện viên và chính mình. Ca đã xếp **mặc định là có mặt đúng giờ**; quản lý chỉ ghi ngoại lệ: vắng, đi muộn, về sớm | M-13a `/nhan-su/ca-lam` |
| Hồ sơ lương nhân viên | Xem danh sách nhân viên; sửa lương cứng và tỷ lệ hoa hồng PT | M-13a `/nhan-su/ca-lam` (tab "Nhân viên") |
| Bảng lương tháng | Tính lương cứng, hoa hồng PT, khấu trừ ca vắng, tổng; chốt; đánh dấu đã trả | M-13b `/nhan-su/luong` |

Nhân viên (lễ tân, huấn luyện viên, quản lý) xem ca và kết quả chấm công của mình ở M-13c `/ca-cua-toi`, chỉ xem.

Ví dụ một dòng bảng lương tháng 11/2026: huấn luyện viên An, lương cứng 6.000.000 đ, được xếp 24 ca, vắng 2 ca, dạy 10 buổi PT đã xác nhận (hoa hồng mỗi buổi 30.000 đ):
lương cứng 6.000.000 + hoa hồng 300.000 − khấu trừ 500.000 (= 6.000.000 × 2 ÷ 24) = **5.800.000 đ**.

**Vai trò:**

| Vai trò | Được làm |
| --- | --- |
| Quản lý chi nhánh (`BRANCH_MANAGER`) | Xếp, sửa, bỏ ca; ghi ngoại lệ chấm công; sửa lương cứng, tỷ lệ hoa hồng của lễ tân, huấn luyện viên **chi nhánh mình** (không sửa của chính mình); tính, chốt, đánh dấu đã trả bảng lương chi nhánh mình; xem ca của mình ở M-13c |
| Chủ chuỗi (`SUPER_ADMIN`) | Chọn một chi nhánh để xem danh sách nhân viên, ca làm, bảng lương; sửa lương cứng, tỷ lệ hoa hồng của **mọi** nhân viên, kể cả quản lý chi nhánh. Không xếp ca, không chấm công, không tính hay chốt lương |
| Lễ tân (`RECEPTIONIST`), Huấn luyện viên (`TRAINER`) | Chỉ xem ca và chấm công của mình (M-13c) |
| Hội viên (`MEMBER`) | Không dùng F13, mọi API F13 trả `403` |

**Ngoài phạm vi:** thêm nhân viên mới, tạo tài khoản nhân viên, cho nhân viên nghỉ việc (ghi vào báo cáo là hướng phát triển, kế hoạch Sprint 3 mục 10.1); nhân viên tự bấm vào ca, ra ca; xếp ca hàng loạt hay chép lịch tuần trước; máy chấm công vân tay (bản chốt phạm vi dòng 138); lương theo giờ (`staff.hourly_rate` không dùng); thưởng, phụ cấp, bảo hiểm, thuế thu nhập, chuyển khoản lương (bản chốt phạm vi dòng 142: không làm kế toán, thuế); nhân viên xem phiếu lương của mình; mở lại bảng lương đã chốt.

---

## 2. Danh sách Use Case

| Mã UC | Tên Use Case | Tác nhân chính | Mức ưu tiên | Sprint thực hiện |
| --- | --- | --- | --- | --- |
| **UC-F13.1** | Xếp, sửa, bỏ ca làm | Quản lý chi nhánh | Cao | Sprint 3 |
| **UC-F13.2** | Ghi ngoại lệ chấm công | Quản lý chi nhánh | Cao | Sprint 3 |
| **UC-F13.3** | Xem ca và chấm công của mình | Lễ tân, Huấn luyện viên, Quản lý chi nhánh | Trung bình | Sprint 3 |
| **UC-F13.4** | Xem nhân viên, sửa lương cứng và tỷ lệ hoa hồng | Quản lý chi nhánh, Chủ chuỗi | Cao | Sprint 3 |
| **UC-F13.5** | Tính, chốt và đánh dấu đã trả bảng lương tháng | Quản lý chi nhánh (Chủ chuỗi chỉ xem) | Cao | Sprint 3 |

UC-F13.1, UC-F13.2, UC-F13.3 thuộc S3-29 (05–06/12). UC-F13.4 cũng thuộc S3-29 (kế hoạch Sprint 3 dòng 156). UC-F13.5 thuộc S3-31 (07–08/12).

**Ngoại lệ chung của mọi UC:**
- **E1 – 400:** request sai Bean Validation (thiếu trường bắt buộc, sai định dạng ngày giờ, tháng không đúng dạng `YYYY-MM`, số âm). `ProblemDetail` có danh sách lỗi theo từng trường. Chủ chuỗi gọi API xem mà không gửi chi nhánh: *"Chủ chuỗi cần chọn chi nhánh."*
- **E2 – 401/403:** chưa đăng nhập (401). Sai vai trò theo BR-F13-01, hoặc thao tác trên nhân viên, ca, bảng lương của chi nhánh khác (403): *"Bạn không có quyền thực hiện thao tác này."*
- **E3 – 404:** mã nhân viên, mã ca không tồn tại, hoặc ca đã bị bỏ: *"Không tìm thấy nhân viên."*, *"Không tìm thấy ca làm."* Chủ chuỗi chọn chi nhánh không tồn tại: *"Không tìm thấy chi nhánh."*

---

## 3. Đặc tả chi tiết từng Use Case

### 3.1. UC-F13.1: Xếp, sửa, bỏ ca làm

- **Mã UC:** UC-F13.1
- **Tên Use Case:** Xếp, sửa, bỏ ca làm
- **Tác nhân chính:** Quản lý chi nhánh
- **Tác nhân phụ:** F17 (ghi nhật ký khi bỏ ca)
- **Mô tả ngắn gọn:** Quản lý xếp ca cho nhân viên chi nhánh mình theo ngày giờ cụ thể; sửa giờ, đổi người hoặc bỏ ca chưa bắt đầu.

#### A. Tiền điều kiện
- Quản lý đã đăng nhập, có dòng `staff` ACTIVE ở chi nhánh đang hoạt động.
- Nhân viên được xếp ca có dòng `staff` ACTIVE cùng chi nhánh, vai trò `RECEPTIONIST`, `TRAINER` hoặc `BRANCH_MANAGER`.

#### B. Hậu điều kiện
- **Thành công:** xếp ca thêm một dòng `shifts` (`branch_id` = chi nhánh của nhân viên, `created_by` = quản lý). Sửa ca cập nhật `staff_id`, `start_at`, `end_at`. Bỏ ca gán `deleted_at` và ghi một dòng `audit_logs`.
- **Thất bại:** không có dòng nào được thêm hay sửa.

#### C. Luồng sự kiện chính (xếp ca)
1. Quản lý mở M-13a, tab "Ca làm", xem lịch ca theo tuần của chi nhánh (BR-F13-08).
2. Quản lý bấm "Xếp ca", chọn nhân viên, ngày, giờ bắt đầu, giờ kết thúc.
3. Hệ thống kiểm tra dữ liệu (E1) và quyền (BR-F13-01).
4. Hệ thống khóa dòng `staff` của nhân viên, rồi kiểm tra BR-F13-02, BR-F13-03.
5. Hệ thống lưu ca, trả `201` kèm ca vừa tạo.

#### D. Các luồng thay thế và ngoại lệ
- **A1 – Sửa ca:** quản lý sửa giờ hoặc đổi người của ca chưa bắt đầu. Hệ thống kiểm tra lại BR-F13-02, BR-F13-03 với giá trị mới (bỏ qua chính ca đang sửa khi kiểm trùng), lưu, trả `200`.
- **A2 – Bỏ ca:** quản lý bấm "Bỏ ca" trên ca chưa bắt đầu, xác nhận. Hệ thống gán `deleted_at`, ghi nhật ký (BR-F13-04), trả `200`. Ca đã bỏ không còn hiện ở đâu.
- **E5 – 422:**
  - Nhân viên không ACTIVE hoặc khác chi nhánh của quản lý: *"Nhân viên không thuộc chi nhánh hoặc đã ngừng làm việc."*
  - Giờ kết thúc không sau giờ bắt đầu, hoặc ca vượt sang ngày khác: *"Ca làm phải kết thúc sau giờ bắt đầu và trong cùng một ngày."*
  - Giờ bắt đầu không sau thời điểm hiện tại: *"Chỉ xếp ca chưa bắt đầu."*
  - Trùng giờ với ca khác của cùng nhân viên: *"Nhân viên đã có ca từ HH:mm đến HH:mm ngày dd/MM/yyyy."*
  - Sửa hoặc bỏ ca đã bắt đầu: *"Ca đã bắt đầu, không sửa hoặc bỏ được."*

#### E. Quy tắc nghiệp vụ liên quan
BR-F13-01, BR-F13-02, BR-F13-03, BR-F13-04, BR-F13-08, BR-F13-16, BR-F13-17.

#### G. Thiết kế giao diện và API liên quan

- API liên quan: `GET /api/v1/hr/shifts`, `POST /api/v1/hr/shifts`, `PUT /api/v1/hr/shifts/{id}`, `DELETE /api/v1/hr/shifts/{id}` (chi tiết xem mục 7).

#### H. User story và tiêu chí chấp nhận

##### US-F13.1.1: Xếp ca cho nhân viên
- **User story:** Là **quản lý chi nhánh**, tôi muốn **xếp ca làm cho nhân viên chi nhánh mình**, để **biết ai trực lúc nào và có số ca để tính lương**.
- **BR liên quan:** BR-F13-01, BR-F13-02, BR-F13-03, BR-F13-08
- **Version / Sprint:** v3 / Sprint 3 (S3-29)
- **Issue:** Không có issue riêng (ADR 0015)
- **Tiêu chí chấp nhận:**
  - **AC-F13.1.1-01: Xếp ca thành công** (BR-F13-02)
    - **Given** Quản lý chi nhánh 1; lễ tân Bình (ACTIVE, chi nhánh 1) chưa có ca ngày 10/12/2026; bây giờ là 08:00 ngày 05/12/2026
    - **When** Quản lý xếp ca cho Bình 06:00–14:00 ngày 10/12/2026
    - **Then** Trả `201`; có dòng `shifts` với `staff_id` của Bình, `branch_id = 1`, `start_at`, `end_at` lưu UTC (09/12 23:00Z – 10/12 07:00Z), `created_by` là quản lý
  - **AC-F13.1.1-02: Quản lý tự xếp ca cho mình** (BR-F13-02)
    - **Given** Quản lý chi nhánh 1 chưa có ca ngày 10/12/2026
    - **When** Quản lý xếp ca cho chính mình 08:00–17:00 ngày 10/12/2026
    - **Then** Trả `201`
  - **AC-F13.1.1-03: Từ chối nhân viên chi nhánh khác** (BR-F13-01, BR-F13-02)
    - **Given** Huấn luyện viên Cường thuộc chi nhánh 2
    - **When** Quản lý chi nhánh 1 xếp ca cho Cường
    - **Then** Trả `422` *"Nhân viên không thuộc chi nhánh hoặc đã ngừng làm việc."*; không có dòng mới
  - **AC-F13.1.1-04: Từ chối ca giờ kết thúc không sau giờ bắt đầu** (BR-F13-02)
    - **Given** Quản lý chi nhánh 1
    - **When** Xếp ca 14:00–14:00 ngày 10/12/2026 (bằng nhau), rồi thử ca 22:00 ngày 10/12 – 02:00 ngày 11/12
    - **Then** Cả hai trả `422` *"Ca làm phải kết thúc sau giờ bắt đầu và trong cùng một ngày."*
  - **AC-F13.1.1-05: Từ chối ca đã bắt đầu hoặc đã qua** (BR-F13-02)
    - **Given** Bây giờ là 08:00 ngày 05/12/2026
    - **When** Xếp ca 07:00–12:00 ngày 05/12/2026
    - **Then** Trả `422` *"Chỉ xếp ca chưa bắt đầu."*
  - **AC-F13.1.1-06: Từ chối trùng giờ, chấp nhận ca nối tiếp** (BR-F13-03)
    - **Given** Bình có ca 06:00–14:00 ngày 10/12/2026
    - **When** Xếp thêm cho Bình ca 13:00–18:00 cùng ngày; rồi ca 14:00–18:00 cùng ngày
    - **Then** Ca 13:00–18:00 trả `422` *"Nhân viên đã có ca từ 06:00 đến 14:00 ngày 10/12/2026."*; ca 14:00–18:00 trả `201` (chạm đầu cuối không tính là trùng)
  - **AC-F13.1.1-07: Ca đã bỏ không tính khi kiểm trùng** (BR-F13-03, BR-F13-04)
    - **Given** Ca 06:00–14:00 ngày 10/12 của Bình đã bị bỏ
    - **When** Xếp ca 06:00–14:00 ngày 10/12 cho Bình
    - **Then** Trả `201`
  - **AC-F13.1.1-08: Hai quản lý xếp trùng cùng lúc chỉ một ca được lưu** (BR-F13-03, BR-F13-17)
    - **Given** Bình chưa có ca ngày 10/12; hai request xếp ca 06:00–14:00 ngày 10/12 cho Bình gửi cùng lúc
    - **When** Hai request chạy đồng thời
    - **Then** Một request trả `201`, request kia trả `422` trùng giờ; Bình có đúng một ca
  - **AC-F13.1.1-09: Lễ tân, huấn luyện viên, chủ chuỗi không xếp được ca** (BR-F13-01)
    - **Given** Tài khoản lễ tân, huấn luyện viên, chủ chuỗi
    - **When** Gọi API xếp ca
    - **Then** Trả `403`
  - **AC-F13.1.1-10: Xem lịch ca theo tuần** (BR-F13-08)
    - **Given** Chi nhánh 1 có 5 ca trong tuần 07/12–13/12/2026, trong đó một ca đã bỏ; chi nhánh 2 có 3 ca cùng tuần
    - **When** Quản lý chi nhánh 1 xem tuần 07/12–13/12
    - **Then** Thấy 4 ca của chi nhánh 1, mỗi ca có họ tên, vai trò nhân viên, giờ bắt đầu, giờ kết thúc theo giờ Việt Nam và trạng thái chấm công; không thấy ca đã bỏ, không thấy ca chi nhánh 2; các ca cùng giờ xếp theo họ tên tiếng Việt

##### US-F13.1.2: Sửa hoặc bỏ ca chưa diễn ra
- **User story:** Là **quản lý chi nhánh**, tôi muốn **sửa giờ, đổi người hoặc bỏ ca chưa diễn ra**, để **sửa lịch khi xếp nhầm hoặc nhân viên đổi ca**.
- **BR liên quan:** BR-F13-02, BR-F13-03, BR-F13-04
- **Version / Sprint:** v3 / Sprint 3 (S3-29)
- **Issue:** Không có issue riêng (ADR 0015)
- **Tiêu chí chấp nhận:**
  - **AC-F13.1.2-01: Sửa giờ ca chưa bắt đầu** (BR-F13-02)
    - **Given** Ca của Bình 06:00–14:00 ngày 10/12; bây giờ 05/12
    - **When** Quản lý sửa thành 07:00–15:00
    - **Then** Trả `200`; ca có giờ mới; không có dòng ca mới
  - **AC-F13.1.2-02: Đổi người, kiểm trùng với người mới** (BR-F13-03)
    - **Given** Ca A của Bình 06:00–14:00 ngày 10/12; lễ tân Dung có ca 12:00–18:00 cùng ngày
    - **When** Quản lý đổi ca A sang Dung
    - **Then** Trả `422` *"Nhân viên đã có ca từ 12:00 đến 18:00 ngày 10/12/2026."*; ca A vẫn của Bình
  - **AC-F13.1.2-03: Bỏ ca chưa bắt đầu** (BR-F13-04)
    - **Given** Ca của Bình 06:00–14:00 ngày 10/12; bây giờ 05/12
    - **When** Quản lý bỏ ca
    - **Then** Trả `200`; dòng `shifts` còn trong CSDL, có `deleted_at`; có một dòng `audit_logs` hành động `DELETE`, bảng `shifts`, mã ca, giá trị cũ gồm nhân viên và giờ ca; danh sách ca không còn ca này
  - **AC-F13.1.2-04: Không sửa, không bỏ ca đã bắt đầu** (BR-F13-04)
    - **Given** Ca của Bình 06:00–14:00 ngày 05/12; bây giờ 08:00 ngày 05/12
    - **When** Quản lý sửa giờ, rồi bỏ ca
    - **Then** Cả hai trả `422` *"Ca đã bắt đầu, không sửa hoặc bỏ được."*
  - **AC-F13.1.2-05: Sửa, bỏ ca đã bỏ trả 404** (BR-F13-04)
    - **Given** Ca đã bỏ
    - **When** Quản lý sửa hoặc bỏ lại ca đó
    - **Then** Trả `404` *"Không tìm thấy ca làm."*
  - **AC-F13.1.2-06: Không sửa ca chi nhánh khác** (BR-F13-01)
    - **Given** Ca thuộc chi nhánh 2
    - **When** Quản lý chi nhánh 1 sửa hoặc bỏ ca đó
    - **Then** Trả `403`; ca không đổi

---

### 3.2. UC-F13.2: Ghi ngoại lệ chấm công

- **Mã UC:** UC-F13.2
- **Tên Use Case:** Ghi ngoại lệ chấm công
- **Tác nhân chính:** Quản lý chi nhánh
- **Mô tả ngắn gọn:** Ca đã xếp mặc định là có mặt đúng giờ. Khi nhân viên vắng, đi muộn hoặc về sớm, quản lý ghi lại trên ca đó; ghi nhầm thì sửa hoặc đặt lại "đúng giờ".

#### A. Tiền điều kiện
- Ca thuộc chi nhánh của quản lý, chưa bị bỏ, đã bắt đầu.
- Bảng lương tháng của ca đó (của nhân viên đó) chưa chốt.

#### B. Hậu điều kiện
- **Thành công:** dòng `attendances` của ca được tạo (lần đầu) hoặc cập nhật: `status`, `check_in_at`, `check_out_at`. Mỗi ca có tối đa một dòng.
- **Thất bại:** không đổi.

#### C. Luồng sự kiện chính
1. Quản lý mở M-13a, chọn một ca đã bắt đầu, bấm "Chấm công".
2. Quản lý chọn trạng thái: Vắng, Đi muộn (nhập giờ vào thực tế), Về sớm (nhập giờ ra thực tế), hoặc Đúng giờ.
3. Hệ thống kiểm tra dữ liệu, quyền, BR-F13-06, BR-F13-07.
4. Hệ thống lưu, trả `200` kèm kết quả chấm công của ca.

#### D. Các luồng thay thế và ngoại lệ
- **A1 – Đặt lại đúng giờ:** quản lý chọn "Đúng giờ" cho ca đã ghi ngoại lệ. Dòng `attendances` chuyển `ON_TIME`, xóa giờ vào, giờ ra. Dòng không bị xóa.
- **E5 – 422:**
  - Ca chưa bắt đầu: *"Ca chưa bắt đầu, chưa chấm công được."*
  - Đi muộn thiếu giờ vào, hoặc giờ vào không nằm sau giờ bắt đầu và trước giờ kết thúc ca: *"Giờ vào thực tế phải sau giờ bắt đầu và trước giờ kết thúc ca."*
  - Về sớm thiếu giờ ra, hoặc giờ ra không nằm sau giờ bắt đầu và trước giờ kết thúc ca: *"Giờ ra thực tế phải sau giờ bắt đầu và trước giờ kết thúc ca."*
  - Bảng lương tháng đã chốt: *"Bảng lương tháng MM/yyyy của nhân viên đã chốt, không sửa chấm công được."*

#### E. Quy tắc nghiệp vụ liên quan
BR-F13-01, BR-F13-05, BR-F13-06, BR-F13-07, BR-F13-15.

#### G. Thiết kế giao diện và API liên quan

- API liên quan: `PUT /api/v1/hr/shifts/{id}/attendance` (chi tiết xem mục 7).

#### H. User story và tiêu chí chấp nhận

##### US-F13.2.1: Ghi vắng, đi muộn, về sớm
- **User story:** Là **quản lý chi nhánh**, tôi muốn **ghi lại ca nhân viên vắng, đi muộn hoặc về sớm**, để **khấu trừ lương đúng và theo dõi chuyên cần**.
- **BR liên quan:** BR-F13-05, BR-F13-06, BR-F13-07, BR-F13-15
- **Version / Sprint:** v3 / Sprint 3 (S3-29)
- **Issue:** Không có issue riêng (ADR 0015)
- **Tiêu chí chấp nhận:**
  - **AC-F13.2.1-01: Ca không ghi gì là có mặt đúng giờ** (BR-F13-05)
    - **Given** Ca 06:00–14:00 ngày 03/12 của Bình, không có dòng `attendances`
    - **When** Quản lý xem ca đó ngày 04/12
    - **Then** Trạng thái chấm công là "Đúng giờ"; không có dòng `attendances` nào được tạo chỉ vì xem
  - **AC-F13.2.1-02: Ghi vắng** (BR-F13-06)
    - **Given** Ca 06:00–14:00 ngày 03/12 của Bình, chưa ghi gì
    - **When** Quản lý ghi "Vắng"
    - **Then** Trả `200`; có một dòng `attendances` (`shift_id` của ca, `staff_id` của Bình, `status = ABSENT`, `check_in_at`, `check_out_at` rỗng)
  - **AC-F13.2.1-03: Ghi đi muộn có giờ vào** (BR-F13-06)
    - **Given** Ca 06:00–14:00 ngày 03/12
    - **When** Quản lý ghi "Đi muộn", giờ vào 06:25
    - **Then** Trả `200`; `status = LATE`, `check_in_at` = 06:25 ngày 03/12 giờ Việt Nam (lưu UTC), `check_out_at` rỗng
  - **AC-F13.2.1-04: Từ chối giờ vào ngoài ca** (BR-F13-06)
    - **Given** Ca 06:00–14:00 ngày 03/12
    - **When** Ghi "Đi muộn" không có giờ vào; rồi giờ vào 06:00; rồi giờ vào 14:00
    - **Then** Cả ba trả `422` *"Giờ vào thực tế phải sau giờ bắt đầu và trước giờ kết thúc ca."*
  - **AC-F13.2.1-05: Ghi về sớm có giờ ra** (BR-F13-06)
    - **Given** Ca 06:00–14:00 ngày 03/12
    - **When** Quản lý ghi "Về sớm", giờ ra 12:30
    - **Then** Trả `200`; `status = EARLY_LEAVE`, `check_out_at` = 12:30 ngày 03/12 giờ Việt Nam, `check_in_at` rỗng. Giờ ra 06:00 hoặc 14:00 trả `422` *"Giờ ra thực tế phải sau giờ bắt đầu và trước giờ kết thúc ca."*
  - **AC-F13.2.1-06: Sửa ngoại lệ, không thêm dòng** (BR-F13-06)
    - **Given** Ca đã ghi "Vắng"
    - **When** Quản lý sửa thành "Đi muộn", giờ vào 07:00
    - **Then** Trả `200`; ca vẫn có đúng một dòng `attendances`, nay là `LATE`, `check_in_at` 07:00
  - **AC-F13.2.1-07: Đặt lại đúng giờ** (BR-F13-06)
    - **Given** Ca đã ghi "Đi muộn" giờ vào 06:25
    - **When** Quản lý chọn "Đúng giờ"
    - **Then** Trả `200`; dòng `attendances` còn, `status = ON_TIME`, `check_in_at`, `check_out_at` rỗng
  - **AC-F13.2.1-08: Chưa chấm công được ca chưa bắt đầu** (BR-F13-07)
    - **Given** Ca 06:00–14:00 ngày 10/12; bây giờ 05/12
    - **When** Quản lý ghi "Vắng"
    - **Then** Trả `422` *"Ca chưa bắt đầu, chưa chấm công được."*
  - **AC-F13.2.1-09: Ghi được ca đang diễn ra** (BR-F13-07)
    - **Given** Ca 06:00–14:00 ngày 05/12; bây giờ 09:00 ngày 05/12
    - **When** Quản lý ghi "Đi muộn", giờ vào 06:40
    - **Then** Trả `200`
  - **AC-F13.2.1-10: Khóa chấm công khi bảng lương đã chốt** (BR-F13-15)
    - **Given** Ca ngày 20/11 của Bình; bảng lương 2026-11 của Bình `CONFIRMED`
    - **When** Quản lý ghi "Vắng" cho ca đó
    - **Then** Trả `422` *"Bảng lương tháng 11/2026 của nhân viên đã chốt, không sửa chấm công được."*; không đổi
  - **AC-F13.2.1-11: Không chấm công ca chi nhánh khác, ca đã bỏ** (BR-F13-01, BR-F13-04)
    - **Given** Ca thuộc chi nhánh 2; một ca khác đã bỏ
    - **When** Quản lý chi nhánh 1 ghi "Vắng" cho từng ca
    - **Then** Ca chi nhánh 2 trả `403`; ca đã bỏ trả `404`

---

### 3.3. UC-F13.3: Xem ca và chấm công của mình

- **Mã UC:** UC-F13.3
- **Tên Use Case:** Xem ca và chấm công của mình
- **Tác nhân chính:** Lễ tân, Huấn luyện viên, Quản lý chi nhánh
- **Mô tả ngắn gọn:** Nhân viên mở M-13c xem các ca được xếp và kết quả chấm công của chính mình. Chỉ xem, không có nút vào ca, ra ca.

#### A. Tiền điều kiện
- Người dùng có dòng `staff` ACTIVE.

#### B. Hậu điều kiện
- Không đổi dữ liệu.

#### C. Luồng sự kiện chính
1. Nhân viên mở M-13c, mặc định tuần hiện tại.
2. Hệ thống lấy ca chưa bỏ của chính người đó trong khoảng ngày (BR-F13-08), kèm trạng thái chấm công (BR-F13-05).
3. Trả `200`. Nhân viên chuyển tuần trước, tuần sau.

#### D. Các luồng thay thế và ngoại lệ
- **E2 – 403:** chủ chuỗi (không có dòng `staff`), hội viên: *"Bạn không có quyền thực hiện thao tác này."*
- **E5 – 422:** khoảng ngày quá 31 ngày hoặc ngày đầu sau ngày cuối: *"Khoảng ngày không hợp lệ (tối đa 31 ngày)."*

#### E. Quy tắc nghiệp vụ liên quan
BR-F13-01, BR-F13-05, BR-F13-08.

#### G. Thiết kế giao diện và API liên quan

- API liên quan: `GET /api/v1/hr/my-shifts` (chi tiết xem mục 7).

#### H. User story và tiêu chí chấp nhận

##### US-F13.3.1: Nhân viên xem ca của mình
- **User story:** Là **lễ tân, huấn luyện viên hoặc quản lý**, tôi muốn **xem ca làm và kết quả chấm công của mình**, để **biết lịch trực và kiểm tra mình có bị ghi vắng nhầm không**.
- **BR liên quan:** BR-F13-01, BR-F13-05, BR-F13-08
- **Version / Sprint:** v3 / Sprint 3 (S3-29)
- **Issue:** Không có issue riêng (ADR 0015)
- **Tiêu chí chấp nhận:**
  - **AC-F13.3.1-01: Chỉ thấy ca của mình** (BR-F13-01, BR-F13-08)
    - **Given** Tuần 30/11–06/12: Bình có 4 ca (một ca đã bỏ), Dung có 3 ca
    - **When** Bình mở M-13c tuần đó
    - **Then** Thấy 3 ca của Bình; không thấy ca đã bỏ, không thấy ca của Dung. API không nhận mã nhân viên từ request: người được xem luôn là người đang đăng nhập
  - **AC-F13.3.1-02: Hiện trạng thái chấm công** (BR-F13-05)
    - **Given** Bình có ca 01/12 không ghi gì, ca 02/12 ghi "Đi muộn" giờ vào 06:25, ca 03/12 ghi "Vắng", ca 10/12 chưa diễn ra; bây giờ 05/12
    - **When** Bình xem
    - **Then** Lần lượt: "Đúng giờ", "Đi muộn – vào 06:25", "Vắng", "Chưa diễn ra"
  - **AC-F13.3.1-03: Chủ chuỗi, hội viên không dùng được** (BR-F13-01)
    - **Given** Tài khoản chủ chuỗi; tài khoản hội viên
    - **When** Gọi API xem ca của mình
    - **Then** Trả `403`
  - **AC-F13.3.1-04: Giới hạn khoảng ngày** (BR-F13-08)
    - **Given** Bình
    - **When** Xem 01/11–02/12 (32 ngày); rồi 05/12–01/12; rồi chỉ gửi một trong hai ngày `from`, `to`
    - **Then** Hai lần đầu trả `422` *"Khoảng ngày không hợp lệ (tối đa 31 ngày)."*; lần thiếu ngày trả `400`

---

### 3.4. UC-F13.4: Xem nhân viên, sửa lương cứng và tỷ lệ hoa hồng

- **Mã UC:** UC-F13.4
- **Tên Use Case:** Xem nhân viên, sửa lương cứng và tỷ lệ hoa hồng
- **Tác nhân chính:** Quản lý chi nhánh, Chủ chuỗi
- **Tác nhân phụ:** F17 (ghi nhật ký)
- **Mô tả ngắn gọn:** Xem danh sách nhân viên của chi nhánh với lương cứng và tỷ lệ hoa hồng; sửa hai số này. Không thêm, không xóa nhân viên.

#### A. Tiền điều kiện
- Quản lý có dòng `staff` ACTIVE; chủ chuỗi đã chọn một chi nhánh.

#### B. Hậu điều kiện
- **Thành công:** `staff.base_salary` và/hoặc `staff.commission_rate` đổi; một dòng `audit_logs` ghi giá trị cũ và mới, cùng giao dịch.
- **Thất bại:** không đổi, không ghi nhật ký.

#### C. Luồng sự kiện chính
1. Người dùng mở M-13a, tab "Nhân viên". Hệ thống hiện danh sách theo BR-F13-09.
2. Người dùng bấm "Sửa lương" trên một dòng, nhập lương cứng (VND) và, nếu là huấn luyện viên, tỷ lệ hoa hồng (%).
3. Hệ thống kiểm tra dữ liệu, quyền (BR-F13-10), quy tắc BR-F13-11.
4. Hệ thống lưu và ghi nhật ký trong cùng giao dịch, trả `200` kèm dòng nhân viên mới.

#### D. Các luồng thay thế và ngoại lệ
- **A1 – Không có gì thay đổi:** giá trị gửi lên bằng giá trị cũ. Hệ thống trả `200`, không ghi nhật ký.
- **E2 – 403:** quản lý sửa chính mình hoặc sửa quản lý khác; quản lý sửa nhân viên chi nhánh khác.
- **E5 – 422:**
  - Nhân viên đã ngừng làm việc: *"Nhân viên đã ngừng làm việc."*
  - Đặt tỷ lệ hoa hồng cho nhân viên không phải huấn luyện viên: *"Chỉ huấn luyện viên có tỷ lệ hoa hồng."*

#### E. Quy tắc nghiệp vụ liên quan
BR-F13-01, BR-F13-09, BR-F13-10, BR-F13-11.

#### G. Thiết kế giao diện và API liên quan

- API liên quan: `GET /api/v1/hr/staff`, `PUT /api/v1/hr/staff/{id}/salary` (chi tiết xem mục 7).

#### H. User story và tiêu chí chấp nhận

##### US-F13.4.1: Sửa lương cứng và tỷ lệ hoa hồng
- **User story:** Là **quản lý chi nhánh**, tôi muốn **xem và sửa lương cứng, tỷ lệ hoa hồng của nhân viên chi nhánh mình**, để **bảng lương tính theo số đúng**.
- **BR liên quan:** BR-F13-09, BR-F13-10, BR-F13-11
- **Version / Sprint:** v3 / Sprint 3 (S3-29)
- **Issue:** Không có issue riêng (ADR 0015)
- **Tiêu chí chấp nhận:**
  - **AC-F13.4.1-01: Danh sách nhân viên chi nhánh** (BR-F13-09)
    - **Given** Chi nhánh 1 có quản lý Hà, lễ tân Bình, huấn luyện viên An (tỷ lệ 10%); chi nhánh 2 có huấn luyện viên Cường
    - **When** Quản lý Hà mở tab "Nhân viên"
    - **Then** Thấy 3 dòng Hà, Bình, An với mã nhân viên, họ tên, vai trò, số điện thoại, lương cứng, tỷ lệ hoa hồng ("10%" cho An, "—" cho Hà, Bình); không thấy Cường. Dòng của Hà không có nút "Sửa lương"
  - **AC-F13.4.1-02: Sửa lương cứng và tỷ lệ của huấn luyện viên** (BR-F13-10, BR-F13-11)
    - **Given** An: lương cứng 6.000.000, tỷ lệ 0,1000
    - **When** Quản lý Hà sửa lương cứng 6.500.000, tỷ lệ 12,5%
    - **Then** Trả `200`; `base_salary = 6500000`, `commission_rate = 0.1250`; có một dòng `audit_logs` hành động `UPDATE`, bảng `staff`, mã của An, chi nhánh 1, giá trị cũ `{"baseSalary": 6000000, "commissionRate": 0.1}`, giá trị mới `{"baseSalary": 6500000, "commissionRate": 0.125}`
    - **And** Nếu gửi số lẻ như `100.5` hoặc `-0.9` cho `baseSalary`, API trả `400` kèm tên trường và không lưu thay đổi.
  - **AC-F13.4.1-03: Biên giá trị** (BR-F13-11)
    - **Given** Huấn luyện viên An
    - **When** Gửi lương cứng 0 và tỷ lệ 0%; rồi tỷ lệ 100%; rồi lương cứng −1; rồi tỷ lệ 100,01%; rồi tỷ lệ 12,345%
    - **Then** Hai lần đầu trả `200`; ba lần sau trả `400` (lương cứng không âm; tỷ lệ từ 0 đến 100%, tối đa 2 chữ số thập phân)
  - **AC-F13.4.1-04: Không đặt tỷ lệ hoa hồng cho người không phải huấn luyện viên** (BR-F13-11)
    - **Given** Lễ tân Bình
    - **When** Quản lý gửi tỷ lệ 10% cho Bình
    - **Then** Trả `422` *"Chỉ huấn luyện viên có tỷ lệ hoa hồng."*; không đổi, không ghi nhật ký
  - **AC-F13.4.1-05: Quản lý không sửa lương của mình** (BR-F13-10)
    - **Given** Quản lý Hà
    - **When** Hà sửa lương cứng của chính mình
    - **Then** Trả `403`; không đổi
  - **AC-F13.4.1-06: Chủ chuỗi sửa lương quản lý** (BR-F13-10)
    - **Given** Chủ chuỗi chọn chi nhánh 1
    - **When** Sửa lương cứng của Hà thành 12.000.000
    - **Then** Trả `200`; có dòng nhật ký với người thao tác là chủ chuỗi
  - **AC-F13.4.1-07: Không sửa nhân viên chi nhánh khác** (BR-F13-10)
    - **Given** Huấn luyện viên Cường chi nhánh 2
    - **When** Quản lý chi nhánh 1 sửa lương Cường
    - **Then** Trả `403`
  - **AC-F13.4.1-08: Đổi tỷ lệ không đổi hoa hồng đã chốt** (BR-F13-11)
    - **Given** An có buổi PT `DONE` với `commission_amount = 30000`
    - **When** Quản lý đổi tỷ lệ của An từ 10% sang 15%
    - **Then** Buổi đó vẫn `commission_amount = 30000`
  - **AC-F13.4.1-09: Lưu giá trị cũ không ghi nhật ký** (BR-F13-11)
    - **Given** An: lương cứng 6.000.000, tỷ lệ 10%
    - **When** Gửi đúng lương cứng 6.000.000, tỷ lệ 10%
    - **Then** Trả `200`; không có dòng `audit_logs` mới
  - **AC-F13.4.1-10: Lễ tân, huấn luyện viên không xem được danh sách** (BR-F13-01)
    - **Given** Tài khoản lễ tân, huấn luyện viên
    - **When** Gọi API danh sách nhân viên hoặc sửa lương
    - **Then** Trả `403`
  - **AC-F13.4.1-11: Không sửa lương nhân viên đã ngừng làm việc** (BR-F13-10)
    - **Given** Lễ tân đã ngừng làm việc (`staff.status = INACTIVE`), lương cứng 6.000.000
    - **When** Quản lý gửi lương cứng 7.000.000
    - **Then** Trả `422` *"Nhân viên đã ngừng làm việc."*; lương không đổi, không ghi nhật ký

---

### 3.5. UC-F13.5: Tính, chốt và đánh dấu đã trả bảng lương tháng

- **Mã UC:** UC-F13.5
- **Tên Use Case:** Tính, chốt và đánh dấu đã trả bảng lương tháng
- **Tác nhân chính:** Quản lý chi nhánh
- **Tác nhân phụ:** Chủ chuỗi (chỉ xem)
- **Mô tả ngắn gọn:** Quản lý chọn một tháng đã kết thúc, bấm "Tính lương" để hệ thống lập bảng lương nháp cho mọi nhân viên chi nhánh; kiểm tra, rồi "Chốt" để khóa số; sau khi trả tiền ngoài hệ thống thì "Đánh dấu đã trả".

#### A. Tiền điều kiện
- Tháng chọn đã kết thúc theo giờ Việt Nam.

#### B. Hậu điều kiện
- **Tính:** mỗi nhân viên ACTIVE của chi nhánh có một dòng `payrolls` của tháng; dòng `DRAFT` được ghi số mới; dòng `CONFIRMED`, `PAID` giữ nguyên.
- **Chốt:** mọi dòng `DRAFT` của tháng được tính lại lần cuối rồi chuyển `CONFIRMED`, trong một giao dịch.
- **Đánh dấu đã trả:** mọi dòng `CONFIRMED` của tháng chuyển `PAID`.
- **Thất bại:** không dòng nào đổi.

#### C. Luồng sự kiện chính
1. Quản lý mở M-13b, chọn tháng (mặc định tháng trước).
2. Hệ thống hiện bảng lương đã có của tháng (BR-F13-14), hoặc bảng trống kèm nút "Tính lương".
3. Quản lý bấm "Tính lương". Hệ thống kiểm tra BR-F13-12, tính từng dòng theo BR-F13-12, BR-F13-13, lưu `DRAFT`, trả `200` kèm bảng lương.
4. Quản lý kiểm tra, bấm "Chốt bảng lương", xác nhận. Hệ thống kiểm tra BR-F13-15, tính lại, chuyển `CONFIRMED`.
5. Sau khi trả lương, quản lý bấm "Đánh dấu đã trả". Hệ thống chuyển các dòng `CONFIRMED` sang `PAID`.

#### D. Các luồng thay thế và ngoại lệ
- **A1 – Tính lại:** quản lý sửa chấm công hoặc lương cứng sau khi tính, rồi bấm "Tính lương" lần nữa. Các dòng `DRAFT` của nhân viên đang hoạt động tại chi nhánh được ghi đè bằng số mới; dòng `DRAFT` của người đã nghỉ hoặc chuyển chi nhánh chỉ được tính lại khi chốt.
- **A2 – Chủ chuỗi xem:** chủ chuỗi chọn chi nhánh và tháng, xem bảng lương; không có nút tính, chốt, đánh dấu đã trả.
- **E5 – 422:**
  - Tháng chưa kết thúc: *"Chỉ tính lương cho tháng đã kết thúc."*
  - Chốt khi chưa tính lần nào (không có dòng nào của tháng): *"Chưa tính lương tháng MM/yyyy."*
  - Chốt khi không còn dòng `DRAFT` (đã chốt hết): *"Bảng lương tháng MM/yyyy đã chốt."*
  - Chốt khi còn buổi PT của tháng chưa xác nhận: *"Còn N buổi PT trong tháng MM/yyyy chưa xác nhận hoặc ghi vắng. Xác nhận hết trước khi chốt lương."*
  - Đánh dấu đã trả khi không có dòng `CONFIRMED`: *"Bảng lương tháng MM/yyyy chưa chốt."*
  - Đánh dấu đã trả khi danh sách dòng đã thay đổi so với lúc mở màn: *"Bảng lương đã thay đổi. Vui lòng tải lại trang."*

#### E. Quy tắc nghiệp vụ liên quan
BR-F13-01, BR-F13-12, BR-F13-13, BR-F13-14, BR-F13-15, BR-F13-16, BR-F13-17.

#### G. Thiết kế giao diện và API liên quan

- API liên quan: `GET /api/v1/hr/payrolls`, `POST /api/v1/hr/payrolls/calculate`, `POST /api/v1/hr/payrolls/confirm`, `POST /api/v1/hr/payrolls/mark-paid` (chi tiết xem mục 7).

#### H. User story và tiêu chí chấp nhận

##### US-F13.5.1: Tính bảng lương tháng
- **User story:** Là **quản lý chi nhánh**, tôi muốn **hệ thống tự tính lương cứng, hoa hồng PT và khấu trừ cho từng nhân viên**, để **không phải cộng tay và không sai số**.
- **BR liên quan:** BR-F13-12, BR-F13-13, BR-F13-14
- **Version / Sprint:** v3 / Sprint 3 (S3-31)
- **Issue:** Không có issue riêng (ADR 0015)
- **Tiêu chí chấp nhận:**
  - **AC-F13.5.1-01: Tính đúng công thức** (BR-F13-12, BR-F13-13)
    - **Given** Bây giờ 05/12/2026. Huấn luyện viên An (chi nhánh 1): lương cứng 6.000.000; tháng 11/2026 được xếp 24 ca, 2 ca `ABSENT`, 1 ca `LATE`; 10 buổi PT `DONE` có `commission_amount` 30.000 mỗi buổi, 1 buổi `NO_SHOW`
    - **When** Quản lý tính lương tháng 2026-11
    - **Then** Dòng của An: `base_amount = 6000000`, `commission_amount = 300000`, `deduction = 500000`, `total = 5800000`, `status = DRAFT`, `branch_id = 1`; màn hình hiện thêm: 24 ca, vắng 2, đi muộn 1, về sớm 0, 10 buổi PT
  - **AC-F13.5.1-02: Hoa hồng theo ngày tập, không theo ngày xác nhận** (BR-F13-12)
    - **Given** Buổi PT của An tập 18:00 ngày 30/11/2026, quản lý xác nhận hộ ngày 01/12 (`DONE`, 30.000); buổi tập 00:30 ngày 01/12 giờ Việt Nam (30/11 17:30Z), `DONE`, 30.000
    - **When** Tính lương tháng 2026-11
    - **Then** Hoa hồng tháng 11 có buổi 30/11, không có buổi 01/12; bằng hoa hồng tháng 11 của An ở báo cáo F16 (An không chuyển chi nhánh trong tháng, BR-F13-12)
  - **AC-F13.5.1-03: Khấu trừ làm tròn đến đồng** (BR-F13-13)
    - **Given** Lễ tân Bình lương cứng 5.000.000, tháng 11 có 26 ca, 1 ca `ABSENT`
    - **When** Tính lương tháng 2026-11
    - **Then** `deduction = 192308` (5.000.000 × 1 ÷ 26 = 192.307,69 làm tròn nửa lên), `total = 4807692`
  - **AC-F13.5.1-04: Nhân viên không có ca, không có buổi PT** (BR-F13-12, BR-F13-13)
    - **Given** Lễ tân Dung lương cứng 5.000.000, tháng 11 không có ca nào; quản lý Hà không có tỷ lệ hoa hồng
    - **When** Tính lương tháng 2026-11
    - **Then** Dòng Dung: `deduction = 0`, `commission_amount = 0`, `total = 5000000`. Dòng Hà có `commission_amount = 0`
  - **AC-F13.5.1-05: Vắng hết ca thì tổng bằng hoa hồng** (BR-F13-13)
    - **Given** An lương cứng 6.000.000, tháng 11 có 2 ca, cả 2 `ABSENT`, hoa hồng 60.000
    - **When** Tính lương
    - **Then** `deduction = 6000000`, `total = 60000`
  - **AC-F13.5.1-06: Ca đã bỏ, ca tháng khác không tính** (BR-F13-13)
    - **Given** Bình tháng 11 có 25 ca, 1 ca trong đó đã bỏ; ca 22:00–23:30 ngày 30/11 giờ Việt Nam; ca ngày 01/12 `ABSENT`
    - **When** Tính lương tháng 2026-11
    - **Then** Số ca đã xếp = 24 (gồm ca 22:00 ngày 30/11, không gồm ca đã bỏ); ca 01/12 không tính
  - **AC-F13.5.1-07: Tính lại ghi đè bản nháp** (BR-F13-14)
    - **Given** Bảng lương 2026-11 đã tính, dòng Bình `DRAFT` với `deduction = 0`
    - **When** Quản lý ghi "Vắng" cho một ca tháng 11 của Bình rồi tính lại
    - **Then** Dòng Bình vẫn là một dòng (`staff_id`, `month` không trùng), `deduction` theo số mới
  - **AC-F13.5.1-08: Tính lại không đụng dòng đã chốt** (BR-F13-14)
    - **Given** Tháng 2026-11 đã chốt; sau đó lương cứng của An đổi
    - **When** Quản lý bấm tính lại tháng 2026-11
    - **Then** Các dòng `CONFIRMED` giữ nguyên số cũ
  - **AC-F13.5.1-09: Chỉ tính tháng đã kết thúc** (BR-F13-12)
    - **Given** Bây giờ 05/12/2026
    - **When** Tính lương tháng 2026-12; rồi 2027-01
    - **Then** Cả hai trả `422` *"Chỉ tính lương cho tháng đã kết thúc."*
  - **AC-F13.5.1-10: Chép chi nhánh vào bảng lương** (BR-F13-12)
    - **Given** An thuộc chi nhánh 1 lúc tính
    - **When** Tính lương tháng 2026-11
    - **Then** `payrolls.branch_id = 1`; dòng chỉ có ở bảng lương chi nhánh 1
  - **AC-F13.5.1-11: Lễ tân, huấn luyện viên không tính, không xem được** (BR-F13-01)
    - **Given** Tài khoản lễ tân, huấn luyện viên
    - **When** Gọi API xem hoặc tính bảng lương
    - **Then** Trả `403`

##### US-F13.5.2: Chốt và đánh dấu đã trả
- **User story:** Là **quản lý chi nhánh**, tôi muốn **chốt bảng lương rồi đánh dấu đã trả**, để **số lương không bị đổi sau khi đã thống nhất và biết tháng nào đã trả**.
- **BR liên quan:** BR-F13-14, BR-F13-15
- **Version / Sprint:** v3 / Sprint 3 (S3-31)
- **Issue:** Không có issue riêng (ADR 0015)
- **Tiêu chí chấp nhận:**
  - **AC-F13.5.2-01: Chốt bảng lương** (BR-F13-15)
    - **Given** Bảng lương 2026-11 chi nhánh 1 có 3 dòng `DRAFT`; mọi buổi PT tháng 11 đã xác nhận hoặc ghi vắng
    - **When** Quản lý chốt
    - **Then** Trả `200`; 3 dòng `CONFIRMED`, số tiền bằng lần tính ngay lúc chốt
  - **AC-F13.5.2-02: Chốt tính lại số mới nhất** (BR-F13-15)
    - **Given** Bảng lương 2026-11 đã tính, dòng Bình `deduction = 0`; sau đó quản lý ghi "Vắng" một ca tháng 11 của Bình, không bấm tính lại
    - **When** Quản lý chốt
    - **Then** Dòng Bình `CONFIRMED` có `deduction` đã gồm ca vắng đó
  - **AC-F13.5.2-03: Chặn chốt khi còn buổi PT chưa xác nhận** (BR-F13-15)
    - **Given** An có 2 buổi PT `BOOKED` tập trong tháng 11 (đã qua giờ, chưa xác nhận)
    - **When** Quản lý chốt bảng lương 2026-11
    - **Then** Trả `422` *"Còn 2 buổi PT trong tháng 11/2026 chưa xác nhận hoặc ghi vắng. Xác nhận hết trước khi chốt lương."*; mọi dòng vẫn `DRAFT`
  - **AC-F13.5.2-04: Chốt khi chưa tính** (BR-F13-15)
    - **Given** Tháng 2026-10 chưa có dòng nào
    - **When** Quản lý chốt
    - **Then** Trả `422` *"Chưa tính lương tháng 10/2026."*
  - **AC-F13.5.2-05: Đánh dấu đã trả** (BR-F13-14)
    - **Given** Bảng lương 2026-11 có 3 dòng `CONFIRMED`
    - **When** Quản lý đánh dấu đã trả
    - **Then** Trả `200`; 3 dòng `PAID`; số tiền không đổi
  - **AC-F13.5.2-06: Đánh dấu đã trả khi chưa chốt** (BR-F13-14)
    - **Given** Bảng lương 2026-11 chỉ có dòng `DRAFT`
    - **When** Quản lý đánh dấu đã trả
    - **Then** Trả `422` *"Bảng lương tháng 11/2026 chưa chốt."*
  - **AC-F13.5.2-07: Không chốt hai lần cùng lúc** (BR-F13-17)
    - **Given** Bảng lương 2026-11 `DRAFT`; hai request chốt gửi cùng lúc
    - **When** Hai request chạy đồng thời
    - **Then** Một trả `200`; request kia chờ request đầu xong, thấy không còn dòng `DRAFT`, trả `422` *"Bảng lương tháng 11/2026 đã chốt."*; mỗi nhân viên vẫn đúng một dòng
  - **AC-F13.5.2-08: Chủ chuỗi chỉ xem** (BR-F13-01)
    - **Given** Chủ chuỗi chọn chi nhánh 1, tháng 2026-11
    - **When** Xem bảng lương; rồi gọi API tính, chốt, đánh dấu đã trả
    - **Then** Xem trả `200` với cùng số liệu quản lý thấy; ba API kia trả `403`
  - **AC-F13.5.2-09: Bảng lương có dòng tổng** (BR-F13-14)
    - **Given** Bảng lương 2026-11 chi nhánh 1 có 3 dòng
    - **When** Quản lý xem
    - **Then** Có dòng tổng cộng lương cứng, hoa hồng, khấu trừ, tổng của 3 dòng; mỗi dòng hiện trạng thái "Nháp", "Đã chốt" hoặc "Đã trả"
  - **AC-F13.5.2-10: Không đánh dấu đã trả theo bảng cũ** (BR-F13-17)
    - **Given** Quản lý đang xem bảng có dòng của nhân viên A đã chốt; ở thẻ khác nhân viên B vừa được tính và chốt
    - **When** Quản lý bấm "Đánh dấu đã trả" ở thẻ đầu
    - **Then** `422` "Bảng lương tháng 11/2026 đã thay đổi. Kiểm tra lại bảng rồi đánh dấu đã trả."; không dòng nào chuyển `PAID`
  - **AC-F13.5.2-11: Chấm công và chốt cùng lúc không lệch số** (BR-F13-15, BR-F13-17)
    - **Given** Bảng lương 2026-11 còn nháp
    - **When** Ghi vắng một ca trong tháng và chốt bảng lương cùng lúc
    - **Then** Chấm công xong trước thì ca vắng được tính vào khấu trừ; chốt trước thì chấm công bị từ chối `422`

---

## 4. Quy tắc áp dụng chung

- **BR-F13-01:** Phân quyền (S3). Mọi kiểm tra ở backend; chi nhánh của quản lý lấy qua `StaffService.requireBranchId`.
  - `BRANCH_MANAGER`: xếp, sửa, bỏ ca; chấm công; xem danh sách nhân viên; sửa lương (theo BR-F13-10); tính, chốt, đánh dấu đã trả bảng lương — chỉ nhân viên, ca, bảng lương có chi nhánh = chi nhánh của mình. Dữ liệu chi nhánh khác trả `403`. Ngoại lệ: khi xếp hoặc sửa ca, nhân viên được **chọn trong request** không thuộc chi nhánh hoặc không ACTIVE thì trả `422` theo BR-F13-02 (đó là dữ liệu nhập sai, không phải truy cập tài nguyên của chi nhánh khác).
  - `SUPER_ADMIN`: phải chọn chi nhánh (`branchId`); xem danh sách nhân viên, lịch ca, bảng lương của chi nhánh đó; sửa lương (theo BR-F13-10). Các thao tác ghi khác trả `403`. Không có M-13c (không có dòng `staff`).
  - `RECEPTIONIST`, `TRAINER`, `BRANCH_MANAGER`: xem ca của mình (UC-F13.3). Người được xem luôn là người đang đăng nhập.
  - `MEMBER`: `403` trên mọi API F13. `RECEPTIONIST`, `TRAINER`: `403` trên mọi API F13 trừ UC-F13.3.
- **BR-F13-02:** Xếp ca. Nhân viên phải có `staff.status = ACTIVE`, `staff.branch_id` = chi nhánh của quản lý, vai trò (`users.role`) là `RECEPTIONIST`, `TRAINER` hoặc `BRANCH_MANAGER` (kể cả quản lý tự xếp cho mình). `shifts.branch_id` = `staff.branch_id`. `end_at > start_at` và `start_at`, `end_at` thuộc cùng một ngày Việt Nam (người dùng chọn một ngày, giờ bắt đầu, giờ kết thúc; ca muộn nhất kết thúc 23:59). `start_at` phải sau thời điểm hiện tại. Không giới hạn xếp trước bao xa.
- **BR-F13-03:** Không trùng ca. Hai ca chưa bỏ của cùng nhân viên không được giao nhau: trùng khi `a.start_at < b.end_at` và `b.start_at < a.end_at`. Ca chạm đầu cuối (14:00 kết thúc, 14:00 bắt đầu) không trùng. F13 không kiểm ca với lịch dạy PT, lớp nhóm.
- **BR-F13-04:** Sửa, bỏ ca. Chỉ ca chưa bỏ có `start_at` sau thời điểm hiện tại. Sửa được nhân viên, giờ bắt đầu, giờ kết thúc (kiểm lại BR-F13-02, BR-F13-03). Bỏ ca là xóa mềm: gán `shifts.deleted_at` (migration `V9_09__shifts_deleted_at.sql`), không xóa dòng (quy tắc mã số 8). Ca đã bỏ không hiện, không tính lương, coi như không tồn tại (`404`). Mỗi lần bỏ ca ghi một dòng `audit_logs` qua `AuditLogService` (hành động `DELETE`, bảng `shifts`, giá trị cũ: `staffId`, `startAt`, `endAt`; S9 "xóa dữ liệu", BR-F17-04). Sửa ca không ghi nhật ký.
- **BR-F13-05:** Chấm công mặc định. Ca chưa bỏ, đã bắt đầu, không có dòng `attendances` thì kết quả là **có mặt đúng giờ** (chốt 02/12). Không tạo dòng `attendances` hàng loạt, không có tác vụ nền. Ca chưa bắt đầu hiện "Chưa diễn ra". Nhân viên không tự bấm vào ca, ra ca.
- **BR-F13-06:** Ghi ngoại lệ. Quản lý đặt trạng thái của ca:
  - `ABSENT` (vắng): không có giờ vào, giờ ra.
  - `LATE` (đi muộn): bắt buộc `check_in_at`, `start_at < check_in_at < end_at`; `check_out_at` rỗng.
  - `EARLY_LEAVE` (về sớm): bắt buộc `check_out_at`, `start_at < check_out_at < end_at`; `check_in_at` rỗng.
  - `ON_TIME` (đặt lại đúng giờ): xóa giờ vào, giờ ra.
  Mỗi ca tối đa một dòng `attendances` (`uq_attendances_shift`); ghi lần đầu thì tạo, các lần sau thì cập nhật. `attendances.staff_id` = `shifts.staff_id`. Ghi chấm công không ghi nhật ký (không thuộc S9).
- **BR-F13-07:** Thời điểm chấm công. Chỉ ghi cho ca có `start_at` ≤ thời điểm hiện tại (đang diễn ra hoặc đã qua). Không giới hạn lùi bao lâu, trừ BR-F13-15.
- **BR-F13-08:** Xem lịch ca. Lọc theo khoảng ngày Việt Nam `from`–`to` (tính cả hai ngày, tối đa 31 ngày, `from ≤ to`), ca thuộc khoảng theo ngày Việt Nam của `start_at`. Màn hình mặc định tuần hiện tại (thứ Hai đến Chủ nhật). Sắp xếp theo `start_at`, rồi họ tên. Mỗi ca hiện họ tên, vai trò nhân viên, giờ bắt đầu, giờ kết thúc (giờ Việt Nam `HH:mm`) và kết quả chấm công. M-13a có thể lọc theo một nhân viên.
- **BR-F13-09:** Danh sách nhân viên. Nhân viên `staff.status = ACTIVE`, `staff.branch_id` = chi nhánh; cột: mã nhân viên (`staff_code`), họ tên, vai trò, số điện thoại, lương cứng, tỷ lệ hoa hồng (hiện phần trăm; "—" khi rỗng). Sắp xếp theo vai trò (quản lý, lễ tân, huấn luyện viên) rồi họ tên. F13 không thêm, không xóa, không cho nghỉ việc nhân viên (kế hoạch Sprint 3 mục 10.1).
- **BR-F13-10:** Ai sửa lương của ai (chốt 02/12).
  - Quản lý chi nhánh sửa nhân viên `RECEPTIONIST`, `TRAINER` của chi nhánh mình. Không sửa chính mình, không sửa `BRANCH_MANAGER` khác: `403`.
  - Chủ chuỗi sửa mọi nhân viên, kể cả `BRANCH_MANAGER`.
- **BR-F13-11:** Giá trị lương.
  - Lương cứng (`base_salary`): số nguyên VND, từ 0 đến 1.000.000.000 (giới hạn chống gõ nhầm, hằng số trong mã).
  - Tỷ lệ hoa hồng: nhập phần trăm từ 0 đến 100, tối đa 2 chữ số thập phân; lưu `commission_rate` = phần trăm ÷ 100 (ví dụ 12,5% → `0.1250`). Được để trống (rỗng) nghĩa là không có hoa hồng.
  - Chỉ huấn luyện viên có tỷ lệ hoa hồng: gửi tỷ lệ khác rỗng cho người không phải `TRAINER` trả `422`.
  - Lưu và ghi một dòng `audit_logs` qua `AuditLogService` trong cùng giao dịch (S9 "giá", BR-F17-04 c): hành động `UPDATE`, bảng `staff`, mã nhân viên, chi nhánh của nhân viên, giá trị cũ và mới chỉ gồm các khóa `baseSalary`, `commissionRate`. Không đổi gì thì không ghi.
  - Đổi tỷ lệ **không** đổi `pt_sessions.commission_amount` đã chốt (bản chốt phạm vi dòng 120). Đổi lương cứng không đổi bảng lương `CONFIRMED`, `PAID`; bảng lương `DRAFT` nhận số mới ở lần tính kế tiếp.
- **BR-F13-12:** Tính bảng lương. Tháng `YYYY-MM` phải trước tháng hiện tại theo giờ Việt Nam. Danh sách: nhân viên `staff.status = ACTIVE` có `staff.branch_id` = chi nhánh lúc tính (mọi vai trò có dòng `staff`). Mỗi người một dòng `payrolls` (`uq_payrolls_staff_month`):
  - `branch_id` = `staff.branch_id` lúc tính (thiết kế dữ liệu dòng 20).
  - `base_amount` = `staff.base_salary` lúc tính.
  - `commission_amount` = tổng `pt_sessions.commission_amount` của các buổi có `trainer_id` = nhân viên, `status = DONE`, ngày Việt Nam của `start_at` (ngày tập) trong tháng (cùng mốc với BR-F16-06, BR-F16-07). Không lọc theo chi nhánh của buổi, vì mỗi người chỉ có một dòng lương mỗi tháng nên mọi buổi người đó dạy phải vào dòng này. Bảng lương F13 là lương của **người**, báo cáo F16 là hoa hồng phát sinh **tại chi nhánh**: hai số chỉ bằng nhau khi huấn luyện viên không chuyển chi nhánh trong tháng (chuyển chi nhánh có từ v4, F18), vì `pt_sessions.branch_id` là chi nhánh của huấn luyện viên lúc đặt buổi (trưởng nhóm chốt 02/12). F13 **không tự tính lại** hoa hồng từ tỷ lệ, chỉ cộng số đã chốt (F9). Buổi `NO_SHOW`, `CANCELLED`, `BOOKED` không có hoa hồng.
  - `deduction` theo BR-F13-13.
  - `total = base_amount + commission_amount − deduction` (CHECK `ck_payrolls_total`).
- **BR-F13-13:** Khấu trừ ca vắng (chốt 02/12). Gọi `S` = số ca chưa bỏ của nhân viên có ngày Việt Nam của `start_at` trong tháng, `V` = số ca trong đó có `attendances.status = ABSENT`.
  - `S = 0` thì `deduction = 0`.
  - Ngược lại `deduction = base_amount × V ÷ S`, làm tròn nửa lên đến đồng; tính bằng số nguyên hoặc thập phân chính xác, không dùng số thực.
  - `LATE`, `EARLY_LEAVE` không trừ tiền, chỉ đếm để hiển thị.
  - Vì `V ≤ S` nên `deduction ≤ base_amount` và `total ≥ 0`.
  - `staff.hourly_rate` không dùng.
- **BR-F13-14:** Trạng thái bảng lương. `DRAFT` (nháp, tính lại được) → `CONFIRMED` (đã chốt, số không đổi nữa) → `PAID` (đã trả, tiền trả ngoài hệ thống). Không quay lui. Tính lại chỉ ghi đè dòng `DRAFT`. Chốt và đánh dấu đã trả áp cho **cả bảng lương tháng của chi nhánh** (mọi dòng đang ở trạng thái trước đó), không từng dòng. Màn hình hiện mỗi dòng: mã, họ tên, vai trò, lương cứng, số ca, ca vắng, đi muộn, về sớm, số buổi PT `DONE`, hoa hồng, khấu trừ, tổng, trạng thái; cuối bảng có dòng tổng cộng các cột tiền. Số liệu hiển thị (số ca, buổi PT) tính lại lúc xem; các cột tiền lấy từ dòng `payrolls` đã lưu.
- **BR-F13-15:** Chốt. Trong một giao dịch: (1) khóa dòng `branches` của chi nhánh (`SELECT … FOR UPDATE`); không có dòng nào của tháng thì `422` "Chưa tính lương"; có dòng nhưng không dòng nào `DRAFT` thì `422` "đã chốt"; (2) đếm buổi PT `BOOKED` có ngày tập trong tháng của các huấn luyện viên có dòng `DRAFT`: còn thì `422` kèm số buổi (F9 cho quản lý xác nhận muộn, nên chốt khi còn buổi chưa xác nhận sẽ làm thiếu hoa hồng); (3) tính lại các dòng `DRAFT` theo BR-F13-12, BR-F13-13; (4) chuyển `CONFIRMED`. Khi bảng lương tháng của một nhân viên đã `CONFIRMED` hoặc `PAID`, không ghi, sửa chấm công các ca của nhân viên đó trong tháng đó (`422`).
- **BR-F13-16:** Thời gian. Mọi thời điểm lưu UTC (`timestamptz`), hiện giờ Việt Nam. "Bây giờ", "hôm nay", "tháng hiện tại" do ứng dụng tính (`VnTime`), không dùng giờ của PostgreSQL. Tháng, ngày của ca và buổi PT là ngày Việt Nam của `start_at`.
- **BR-F13-17:** Đồng thời (NF6). Xếp, sửa ca: khóa dòng `staff` của nhân viên (`SELECT … FOR UPDATE`) trước khi kiểm trùng, như F9 khóa dòng cha. Tính, chốt bảng lương: khóa dòng `branches` của chi nhánh; hai lần tính cùng lúc không tạo dòng trùng (`uq_payrolls_staff_month`). Ghi chấm công và chốt cùng chi nhánh chạy lần lượt. Đánh dấu đã trả chỉ nhận khi tập dòng `CONFIRMED` đúng bằng tập người bấm đang thấy.
- **BR-F13-18:** Mã nguồn. Mã F13 ở gói `feature/hr` (backend) và `features/hr` (frontend). F13 đọc `staff`, `pt_sessions`, `users` bằng truy vấn chỉ đọc trong `feature/hr`, không thêm hàm vào mã F9 (`feature/trainer`) hay `StaffService` của Nguyễn Trọng Việt (kế hoạch Sprint 3 mục 7, dòng 160). Riêng ghi hai cột `staff.base_salary`, `staff.commission_rate` làm trong `feature/hr` (kế hoạch Sprint 3 dòng 361). Phi chức năng NF1: mỗi API xem phản hồi dưới 2 giây với dữ liệu mẫu staging.

---

## 5. Bảng dữ liệu liên quan

Nguồn: `erd-v2.dbml` nhóm 7 (Nhân sự), migration `V7_01`–`V7_04`. **Một migration mới**: thêm `shifts.deleted_at` (research R1).
File này là **mục F** của SRS; khi xuất SRS, mỗi bảng đặt vào mục F của UC ghi ở cột "Dùng ở".

### 5.1. Bảng F13 ghi

#### `shifts` (entity `Shift`; ca làm)

| Tên cột | Kiểu dữ liệu | Ràng buộc | F13 dùng thế nào | Dùng ở |
| --- | --- | --- | --- | --- |
| `id` | `bigint` | PK | | UC-F13.1, UC-F13.2, UC-F13.3 |
| `staff_id` | `bigint` | NOT NULL, FK `staff.id` | Người làm ca; đổi được khi ca chưa bắt đầu | UC-F13.1 |
| `branch_id` | `bigint` | NOT NULL, FK `branches.id` | = `staff.branch_id` lúc xếp, sửa (BR-F13-02); lọc chi nhánh | UC-F13.1, UC-F13.2 |
| `start_at` | `timestamptz` | NOT NULL | Sau thời điểm xếp; ngày Việt Nam của cột này quyết định ngày, tháng của ca | UC-F13.1 – UC-F13.5 |
| `end_at` | `timestamptz` | NOT NULL, CHECK `end_at > start_at` | Cùng ngày Việt Nam với `start_at` (kiểm ở mã) | UC-F13.1 |
| `created_by` | `bigint` | FK `users.id` | Quản lý xếp ca | UC-F13.1 |
| `deleted_at` | `timestamptz` | **MỚI**, rỗng | Có giá trị = ca đã bỏ (xóa mềm, BR-F13-04). Mọi truy vấn F13 lọc `deleted_at IS NULL` | UC-F13.1 – UC-F13.5 |
| `created_at`, `updated_at` | `timestamptz` | NOT NULL | | |

Chỉ mục có sẵn: `ix_shifts_staff_start (staff_id, start_at)` – kiểm trùng ca, lọc theo nhân viên.

#### `attendances` (entity `Attendance`; chấm công theo ca)

| Tên cột | Kiểu dữ liệu | Ràng buộc | F13 dùng thế nào | Dùng ở |
| --- | --- | --- | --- | --- |
| `id` | `bigint` | PK | | UC-F13.2 |
| `staff_id` | `bigint` | NOT NULL, FK | = `shifts.staff_id` | UC-F13.2 |
| `shift_id` | `bigint` | NOT NULL, FK, **duy nhất** (`uq_attendances_shift`) | Mỗi ca tối đa một dòng; ca không có dòng = có mặt đúng giờ (BR-F13-05) | UC-F13.2, UC-F13.3, UC-F13.5 |
| `check_in_at` | `timestamptz` | | Chỉ có với `LATE`; `start_at < check_in_at < end_at` | UC-F13.2 |
| `check_out_at` | `timestamptz` | | Chỉ có với `EARLY_LEAVE`; `start_at < check_out_at < end_at` | UC-F13.2 |
| `status` | `varchar(20)` | NOT NULL, CHECK IN (`ON_TIME`,`LATE`,`EARLY_LEAVE`,`ABSENT`) | `ABSENT` dùng để khấu trừ (BR-F13-13) | UC-F13.2, UC-F13.5 |
| `created_at`, `updated_at` | `timestamptz` | NOT NULL | | |

Ca đã sửa thành `ON_TIME` vẫn giữ dòng (không xóa cứng).

#### `payrolls` (entity `Payroll`; bảng lương tháng)

| Tên cột | Kiểu dữ liệu | Ràng buộc | F13 dùng thế nào | Dùng ở |
| --- | --- | --- | --- | --- |
| `id` | `bigint` | PK | | UC-F13.5 |
| `staff_id` | `bigint` | NOT NULL, FK | | UC-F13.5 |
| `branch_id` | `bigint` | NOT NULL | Chép `staff.branch_id` lúc tính; lọc bảng lương theo chi nhánh | UC-F13.5 |
| `month` | `varchar(7)` | NOT NULL, CHECK `ck_payrolls_month` (dạng `YYYY-MM`, tháng 01–12); duy nhất cùng `staff_id` (`uq_payrolls_staff_month`) | Tháng trước tháng hiện tại | UC-F13.5 |
| `base_amount` | `integer` | NOT NULL, ≥ 0 | = `staff.base_salary` lúc tính | UC-F13.5 |
| `commission_amount` | `integer` | NOT NULL, ≥ 0 | Tổng `pt_sessions.commission_amount` `DONE` theo ngày tập (R6) | UC-F13.5 |
| `deduction` | `integer` | NOT NULL, ≥ 0 | Khấu trừ ca vắng (R5) | UC-F13.5 |
| `total` | `integer` | NOT NULL, CHECK `total = base_amount + commission_amount - deduction` | | UC-F13.5 |
| `status` | `varchar(20)` | NOT NULL, CHECK IN (`DRAFT`,`CONFIRMED`,`PAID`), mặc định `DRAFT` | Chuyển một chiều | UC-F13.5 |
| `created_at`, `updated_at` | `timestamptz` | NOT NULL | | |

#### `staff` – chỉ hai cột được F13 ghi

| Tên cột | Kiểu dữ liệu | Ràng buộc | F13 dùng thế nào | Dùng ở |
| --- | --- | --- | --- | --- |
| `base_salary` | `integer` | NOT NULL, mặc định 0, CHECK ≥ 0 | Sửa (0 – 1.000.000.000); đọc khi tính lương | UC-F13.4, UC-F13.5 |
| `commission_rate` | `decimal(5,4)` | CHECK rỗng hoặc 0..1 | Sửa, chỉ với `TRAINER`; F13 không dùng để tính tiền (hoa hồng đã chốt ở `pt_sessions`) | UC-F13.4 |
| `updated_at` | `timestamptz` | NOT NULL | Cập nhật khi sửa lương | UC-F13.4 |

### 5.2. Bảng F13 chỉ đọc

| Bảng | Cột | F13 dùng thế nào | Dùng ở |
| --- | --- | --- | --- |
| `staff` | `id`, `user_id`, `branch_id`, `staff_code`, `full_name`, `phone`, `status` | Danh sách nhân viên ACTIVE của chi nhánh; kiểm nhân viên xếp ca; khóa dòng khi xếp ca (R7) | UC-F13.1, UC-F13.4, UC-F13.5 |
| `users` | `id`, `role` | Vai trò nhân viên (BR-F13-02, BR-F13-10, BR-F13-11) | UC-F13.1, UC-F13.4 |
| `pt_sessions` | `trainer_id`, `status`, `start_at`, `commission_amount` | Tổng hoa hồng, đếm `DONE`, đếm `BOOKED` khi chốt | UC-F13.5 |
| `branches` | `id` | Khóa dòng khi tính, chốt (R7); kiểm chi nhánh tồn tại cho chủ chuỗi | UC-F13.5 |
| `audit_logs` | (ghi qua `AuditLogService`) | Sửa lương, bỏ ca | UC-F13.1, UC-F13.4 |

### 5.3. Migration đã áp dụng

`backend/src/main/resources/db/migration/V9_09__shifts_deleted_at.sql`:

| Thay đổi | Nội dung |
| --- | --- |
| Thêm cột | `ALTER TABLE shifts ADD COLUMN deleted_at timestamptz;` – rỗng với mọi dòng cũ |
| ERD | `erd-v2.dbml` bảng `shifts`: thêm `deleted_at timestamptz [note: 'xóa mềm: ca đã bỏ (F13 BR-F13-04); chỉ bỏ được ca chưa bắt đầu']` |
| Thiết kế dữ liệu | `thiet-ke-du-lieu.md` dòng `shifts` thêm `deleted_at`; thêm một dòng lịch sử thay đổi |

Không thêm khóa `system_configs`: F13 không có tham số có dấu `*` (giới hạn 1 tỷ đồng và 31 ngày là hằng số trong mã).

### 5.4. Chuyển trạng thái

**Ca (`shifts`):** đang hiệu lực (`deleted_at` rỗng) → đã bỏ (`deleted_at` có giá trị), chỉ khi `start_at` sau thời điểm bỏ. Không có chiều ngược lại.

**Chấm công của một ca** (không có dòng = `ON_TIME`):

| Từ \ sang | `ON_TIME` | `LATE` | `EARLY_LEAVE` | `ABSENT` |
| --- | --- | --- | --- | --- |
| Mọi trạng thái | Được | Được | Được | Được |

Điều kiện chung: ca đã bắt đầu, chưa bỏ, bảng lương tháng của nhân viên chưa `CONFIRMED`/`PAID`.

**Bảng lương:** `DRAFT` → `CONFIRMED` (chốt, cả chi nhánh) → `PAID` (đánh dấu đã trả, cả chi nhánh). `DRAFT` tính lại được nhiều lần. Không quay lui.

### 5.5. Quy tắc kiểm ở mã (không có CHECK)

| Quy tắc | Nơi kiểm |
| --- | --- |
| Ca cùng ngày Việt Nam, bắt đầu sau hiện tại, không trùng ca khác của cùng nhân viên | `ShiftService` (BR-F13-02 – 04) |
| `attendances.staff_id = shifts.staff_id`; giờ vào, giờ ra khớp trạng thái | `AttendanceService` (BR-F13-06) |
| Chỉ `TRAINER` có `commission_rate` | `StaffSalaryService` (BR-F13-11) |
| `payrolls.branch_id = staff.branch_id` lúc tính | `PayrollService` (BR-F13-12) |

---

## 6. Tích hợp với chức năng liên quan

- **F17 (Audit Log):** `AuditLogService` ghi nhật ký cho thao tác bỏ ca (`DELETE`, bảng `shifts`) và sửa lương (`UPDATE`, bảng `staff`).
- **Điều hướng giao diện:** Route `/nhan-su/ca-lam` (QL, CC), `/nhan-su/luong` (QL, CC), `/ca-cua-toi` (lễ tân, huấn luyện viên, quản lý).
- **F9 (Huấn luyện viên):** F13 chỉ cộng `commission_amount` đã chốt từ các buổi PT `DONE` của F9.
- **F16 (Báo cáo nâng cao):** Cùng mốc tháng theo ngày tập (BR-F16-07). Đổi mốc ở một bên thì phải đổi bên kia.
- **F18 (Đa chi nhánh):** Khi nhân viên chuyển chi nhánh, bảng lương đã tính giữ `branch_id` cũ; khi chi nhánh khác tính lại không ghi đè dòng `DRAFT` của chi nhánh cũ.

---

## 7. API

File này là **mục G** của SRS. Mọi API có `Authorization: Bearer <access_token>`, lỗi trả `ProblemDetail` tiếng Việt.

Vai trò viết tắt: QL = Quản lý chi nhánh, CC = Chủ chuỗi, LT = Lễ tân, HLV = Huấn luyện viên. Hội viên nhận `403` trên mọi API dưới đây.

| # | Phương thức và đường dẫn | Vai trò | UC | Màn hình |
| --- | --- | --- | --- | --- |
| 1 | `GET /api/v1/hr/shifts` | QL, CC | UC-F13.1 | M-13a |
| 2 | `POST /api/v1/hr/shifts` | QL | UC-F13.1 | M-13a |
| 3 | `PUT /api/v1/hr/shifts/{id}` | QL | UC-F13.1 | M-13a |
| 4 | `DELETE /api/v1/hr/shifts/{id}` | QL | UC-F13.1 | M-13a |
| 5 | `PUT /api/v1/hr/shifts/{id}/attendance` | QL | UC-F13.2 | M-13a |
| 6 | `GET /api/v1/hr/my-shifts` (cùng alias `/api/v1/me/shifts`) | LT, HLV, QL | UC-F13.3 | M-13c |
| 7 | `GET /api/v1/hr/staff` | QL, CC | UC-F13.4 | M-13a |
| 8 | `PUT /api/v1/hr/staff/{id}/salary` | QL, CC | UC-F13.4 | M-13a |
| 9 | `GET /api/v1/hr/payrolls` | QL, CC | UC-F13.5 | M-13b |
| 10 | `POST /api/v1/hr/payrolls/calculate` | QL | UC-F13.5 | M-13b |
| 11 | `POST /api/v1/hr/payrolls/confirm` | QL | UC-F13.5 | M-13b |
| 12 | `POST /api/v1/hr/payrolls/mark-paid` | QL | UC-F13.5 | M-13b |
| — | `GET /api/v1/dashboard/branches` (có sẵn, F6) | CC | — | Chọn chi nhánh trên M-13a, M-13b |

**Tham số `branchId`** (API 1, 7, 9): CC bắt buộc (thiếu: `400` *"Chủ chuỗi cần chọn chi nhánh."*; không tồn tại: `404` *"Không tìm thấy chi nhánh."*); QL gửi `branchId` khác chi nhánh của mình thì trả **`403`** (ngoại lệ F13 của BR-F18-04). API 2 (`POST /api/v1/hr/shifts`) không nhận tham số `branchId` vì chỉ QL gọi được và luôn dùng chi nhánh của QL.

**Đối tượng ca** (dùng ở API 1–6):

```json
{
  "id": 51,
  "staffId": 4,
  "staffCode": "NV004",
  "staffName": "Trần Văn An",
  "role": "TRAINER",
  "date": "2026-12-10",
  "startTime": "06:00",
  "endTime": "14:00",
  "startAt": "2026-12-09T23:00:00Z",
  "endAt": "2026-12-10T07:00:00Z",
  "attendance": {
    "status": "LATE",
    "checkInAt": "2026-12-09T23:25:00Z",
    "checkOutAt": null
  },
  "started": true
}
```

`attendance.status` là `NOT_STARTED` (ca chưa bắt đầu, không có trong DB), `ON_TIME` (kể cả ca không có dòng `attendances`), `LATE`, `EARLY_LEAVE`, `ABSENT`. `date`, `startTime`, `endTime` theo giờ Việt Nam.

### 7.1. Xem lịch ca của chi nhánh

`GET /api/v1/hr/shifts?from=2026-12-07&to=2026-12-13&staffId=4&branchId=1`

| Tham số | Bắt buộc | Kiểm |
| --- | --- | --- |
| `from`, `to` | Có | `YYYY-MM-DD`, sai: `400`; `from > to` hoặc quá 31 ngày: `422` *"Khoảng ngày không hợp lệ (tối đa 31 ngày)."* |
| `staffId` | Không | Lọc một nhân viên |

`200 OK`: `{ "branch": { "id": 1, "name": "Chi nhánh Bách Khoa" }, "from": "…", "to": "…", "shifts": [ <đối tượng ca> ] }`, sắp xếp `startAt`, rồi họ tên (BR-F13-08). Ca đã bỏ không có.

### 7.2. Xếp ca

`POST /api/v1/hr/shifts`

```json
{ "staffId": 4, "date": "2026-12-10", "startTime": "06:00", "endTime": "14:00" }
```

| Trường | Kiểm |
| --- | --- |
| `staffId` | `@NotNull @Positive` |
| `date` | `@NotNull`, `YYYY-MM-DD` |
| `startTime`, `endTime` | `@NotNull`, `HH:mm` (chấp nhận cả dạng kèm giây `HH:mm:ss`, từ `00:00` đến `23:59`) |

`201 Created`: đối tượng ca. Lỗi:
- `404` *"Không tìm thấy nhân viên."* – `staffId` không có.
- `422` *"Nhân viên không thuộc chi nhánh hoặc đã ngừng làm việc."*
- `422` *"Ca làm phải kết thúc sau giờ bắt đầu và trong cùng một ngày."* – `endTime ≤ startTime`.
- `422` *"Chỉ xếp ca chưa bắt đầu."*
- `422` *"Nhân viên đã có ca từ 06:00 đến 14:00 ngày 10/12/2026."*

### 7.3. Sửa ca

`PUT /api/v1/hr/shifts/{id}` – thân như API 2 (gửi đủ cả bốn trường). `200 OK`: đối tượng ca.

Lỗi như API 2, thêm: `404` *"Không tìm thấy ca làm."* (không có hoặc đã bỏ); `403` ca chi nhánh khác; `422` *"Ca đã bắt đầu, không sửa hoặc bỏ được."*

### 7.4. Bỏ ca

`DELETE /api/v1/hr/shifts/{id}` – không có thân. `200 OK`: `{ "id": 51, "deletedAt": "2026-12-05T01:00:00Z" }`. Gán `deleted_at`, ghi `audit_logs` (`DELETE`, `shifts`).

Lỗi: `404`, `403`, `422` như API 3.

### 7.5. Ghi chấm công

`PUT /api/v1/hr/shifts/{id}/attendance`

```json
{ "status": "LATE", "checkInTime": "06:25", "checkOutTime": null }
```

| Trường | Kiểm |
| --- | --- |
| `status` | `@NotNull`, một trong `ON_TIME`, `LATE`, `EARLY_LEAVE`, `ABSENT` |
| `checkInTime` | `HH:mm` (chấp nhận cả dạng kèm giây `HH:mm:ss`); bắt buộc khi `LATE`, bị bỏ qua với trạng thái khác |
| `checkOutTime` | `HH:mm` (chấp nhận cả dạng kèm giây `HH:mm:ss`); bắt buộc khi `EARLY_LEAVE`, bị bỏ qua với trạng thái khác |

Giờ ghép với ngày của ca theo giờ Việt Nam. `200 OK`: đối tượng ca với `attendance` mới.

Lỗi: `404` ca không có, đã bỏ; `403` chi nhánh khác; `422`:
- *"Ca chưa bắt đầu, chưa chấm công được."*
- *"Giờ vào thực tế phải sau giờ bắt đầu và trước giờ kết thúc ca."*
- *"Giờ ra thực tế phải sau giờ bắt đầu và trước giờ kết thúc ca."*
- *"Bảng lương tháng 11/2026 của nhân viên đã chốt, không sửa chấm công được."*

### 7.6. Ca của tôi

`GET /api/v1/hr/my-shifts?from=2026-11-30&to=2026-12-06` (alias tương đương: `GET /api/v1/me/shifts?from=2026-11-30&to=2026-12-06`)

Tham số và lỗi khoảng ngày như API 1. Không nhận `staffId`: luôn là người đăng nhập. CC, hội viên: `403`. `200 OK`: `{ "from": "…", "to": "…", "shifts": [ <đối tượng ca> ] }`.

### 7.7. Danh sách nhân viên

`GET /api/v1/hr/staff?branchId=1`

`200 OK`:

```json
{
  "branch": { "id": 1, "name": "Chi nhánh Bách Khoa" },
  "staff": [
    { "id": 1, "staffCode": "NV001", "fullName": "Lê Thu Hà", "role": "BRANCH_MANAGER", "phone": "0901234567",
      "baseSalary": 12000000, "commissionPercent": null, "canEditSalary": false },
    { "id": 4, "staffCode": "NV004", "fullName": "Trần Văn An", "role": "TRAINER", "phone": "0907654321",
      "baseSalary": 6000000, "commissionPercent": 10.00, "canEditSalary": true }
  ]
}
```

`canEditSalary` theo BR-F13-10 với người đang xem (QL: `false` ở dòng `BRANCH_MANAGER`; CC: luôn `true`). Sắp xếp: `BRANCH_MANAGER`, `RECEPTIONIST`, `TRAINER`, rồi họ tên.

### 7.8. Sửa lương cứng và tỷ lệ hoa hồng

`PUT /api/v1/hr/staff/{id}/salary`

```json
{ "baseSalary": 6500000, "commissionPercent": 12.5 }
```

| Trường | Kiểm |
| --- | --- |
| `baseSalary` | `@NotNull`, số nguyên, `@Min(0)`, `@Max(1000000000)` |
| `commissionPercent` | Có thể `null` (không có hoa hồng); `@DecimalMin("0")`, `@DecimalMax("100")`, `@Digits(integer=3, fraction=2)` |

Gửi đủ cả hai trường (thay thế). `200 OK`: một dòng như API 7. Ghi `audit_logs` (`UPDATE`, `staff`, khóa `baseSalary`, `commissionRate`) khi có thay đổi.

Lỗi: `404` *"Không tìm thấy nhân viên."*; `403` QL sửa chính mình, sửa `BRANCH_MANAGER` khác, sửa chi nhánh khác; `422` *"Nhân viên đã ngừng làm việc."* hoặc *"Chỉ huấn luyện viên có tỷ lệ hoa hồng."*

### 7.9. Xem bảng lương tháng

`GET /api/v1/hr/payrolls?month=2026-11&branchId=1`

`month`: `@NotNull`, `YYYY-MM` (sai: `400`). Tháng chưa tính trả `rows` rỗng.

`200 OK`:

```json
{
  "branch": { "id": 1, "name": "Chi nhánh Bách Khoa" },
  "month": "2026-11",
  "status": "DRAFT",
  "rows": [
    { "payrollId": 31, "staffId": 4, "staffCode": "NV004", "fullName": "Trần Văn An", "role": "TRAINER",
      "scheduledShifts": 24, "absentShifts": 2, "lateShifts": 1, "earlyLeaveShifts": 0, "ptSessionsDone": 10,
      "baseAmount": 6000000, "commissionAmount": 300000, "deduction": 500000, "total": 5800000,
      "status": "DRAFT" }
  ],
  "totals": { "baseAmount": 6000000, "commissionAmount": 300000, "deduction": 500000, "total": 5800000 }
}
```

`status` của bảng: `null` khi chưa tính; `DRAFT` nếu còn dòng `DRAFT`; `CONFIRMED` nếu mọi dòng đã chốt và còn dòng chưa trả; `PAID` nếu mọi dòng đã trả. Các cột tiền lấy từ `payrolls`; các cột đếm tính lúc xem. Tổng dùng kiểu `long`.

### 7.10. Tính lương

`POST /api/v1/hr/payrolls/calculate` – thân `{ "month": "2026-11" }`. `200 OK`: như API 9.

Lỗi: `400` sai định dạng tháng; `422` *"Chỉ tính lương cho tháng đã kết thúc."*

### 7.11. Chốt bảng lương

`POST /api/v1/hr/payrolls/confirm` – thân `{ "month": "2026-11" }`. `200 OK`: như API 9.

Lỗi `422`:
- *"Chưa tính lương tháng 11/2026."*
- *"Bảng lương tháng 11/2026 đã chốt."*
- *"Còn 2 buổi PT trong tháng 11/2026 chưa xác nhận hoặc ghi vắng. Xác nhận hết trước khi chốt lương."*

### 7.12. Đánh dấu đã trả

`POST /api/v1/hr/payrolls/mark-paid` – thân `{ "month": "2026-11", "payrollIds": [31, 32] }`. `payrollIds` là các dòng `CONFIRMED` người bấm đang thấy. `200 OK`: như API 9.

Lỗi: `400` thiếu `payrollIds`; `422`:
- *"Bảng lương tháng 11/2026 chưa chốt."* (không có dòng `CONFIRMED`).
- *"Bảng lương tháng 11/2026 đã thay đổi. Kiểm tra lại bảng rồi đánh dấu đã trả."* (`payrollIds` khác tập dòng `CONFIRMED` hiện tại).

### Giao diện

| Màn hình | Đường dẫn | Vai trò | Nội dung |
| --- | --- | --- | --- |
| M-13a | `/nhan-su/ca-lam` | QL; CC (chỉ tab "Nhân viên" có nút sửa, tab "Ca làm" chỉ xem) | Tab "Ca làm": lịch tuần (bảng theo ngày), nút "Xếp ca", mỗi ca có menu Sửa, Bỏ ca, Chấm công; ô lọc nhân viên; chuyển tuần. Tab "Nhân viên": bảng API 7, nút "Sửa lương" mở hộp thoại hai ô (lương cứng VND; tỷ lệ % chỉ hiện với huấn luyện viên) |
| M-13b | `/nhan-su/luong` | QL, CC | Chọn tháng (mặc định tháng trước); bảng API 9 có dòng tổng; nút "Tính lương", "Chốt bảng lương" (hộp xác nhận), "Đánh dấu đã trả" theo trạng thái; CC không có nút |
| M-13c | `/ca-cua-toi` | LT, HLV, QL | Lịch ca tuần của mình, trạng thái chấm công, chuyển tuần. Không có nút vào ca, ra ca |

Rộng từ 360px (NF4): lịch tuần chuyển thành danh sách theo ngày khi màn hình hẹp.

---

## 8. Quyết định và giả định

### 8.1. Làm rõ yêu cầu (Clarifications)

#### Session 2026-12-02

- Q: Nhân viên tự bấm vào ca, ra ca hay quản lý ghi giúp? → A: Không có nút vào ca, ra ca. Ca đã xếp mặc định là có mặt; quản lý ghi ngoại lệ (vắng, đi muộn, về sớm). M-13c chỉ xem (kế hoạch Sprint 3 mục 8, chốt 02/12) (BR-F13-06).
- Q: Có màn quản lý hồ sơ nhân viên không? → A: Làm tối thiểu: danh sách nhân viên, sửa lương cứng và tỷ lệ hoa hồng, ghi nhật ký; không thêm nhân viên mới (kế hoạch Sprint 3 mục 10.1, chốt 02/12) (BR-F13-09).
- Q: Khấu trừ tính thế nào? → A: Tự trừ ca vắng: mỗi ca `ABSENT` trừ lương cứng ÷ số ca đã xếp trong tháng; đi muộn, về sớm chỉ ghi nhận, không trừ tiền (BR-F13-13).
- Q: Bỏ một ca chưa diễn ra thế nào khi `shifts` không có cột trạng thái? → A: Thêm cột `shifts.deleted_at` bằng migration mới (xóa mềm); chỉ bỏ được ca chưa bắt đầu (BR-F13-04).
- Q: Quản lý có được sửa lương của chính mình không? → A: Không. Quản lý sửa lễ tân, huấn luyện viên chi nhánh mình; lương quản lý chỉ chủ chuỗi sửa. Quản lý tính và chốt bảng lương chi nhánh; chủ chuỗi xem mọi chi nhánh (BR-F13-01, BR-F13-10).
- Q: Hoa hồng PT thuộc tháng nào? → A: Tháng của **ngày tập** (`pt_sessions.start_at` theo giờ Việt Nam), cùng mốc với báo cáo F16 (BR-F16-06, BR-F16-07), để hoa hồng tháng ở hai nơi bằng nhau (BR-F13-12).
- Q: Có nút chép lịch ca tuần trước sang tuần này không? → A: Không. Quản lý xếp từng ca; demo dùng ca trong dữ liệu mẫu N4. Ghi vào báo cáo là hướng phát triển (mục 1, ngoài phạm vi).
- Q: Nhân viên có xem được dòng lương của mình không? → A: Không. M-13c chỉ hiện ca và chấm công; nhân viên hỏi quản lý (mục 1, ngoài phạm vi).

### 8.2. Giả định cần người duyệt xác nhận

> **Trưởng nhóm xác nhận 02/12:** đồng ý mọi giả định dưới đây (giả định 3 kèm điều kiện ghi ở cuối dòng). Các giả định này nay là quy tắc của chức năng; khi ghép SRS giữ nguyên mục này.

1. Ca nằm trọn trong một ngày Việt Nam (không có ca qua đêm). Phòng tập thường đóng cửa ban đêm; quy tắc này giúp ca thuộc đúng một ngày, một tháng.
2. Nhân viên vừa đi muộn vừa về sớm trong cùng ca: quản lý chọn một trạng thái (đề xuất "Đi muộn"), vì mỗi ca chỉ có một dòng `attendances` với một `status`. Không ảnh hưởng tiền vì đi muộn, về sớm không trừ.
3. Lương cứng là lương cả tháng, không chia theo ngày làm. Nhân viên mới vào giữa tháng vẫn nhận đủ lương cứng trừ ca vắng (v3 không có thêm nhân viên mới, nên chưa gặp). **Điều kiện (chốt 02/12):** quản lý phải xếp đủ ca của tháng trên hệ thống, vì khấu trừ chia cho số ca đã xếp (BR-F13-13). Ví dụ: chỉ xếp 4 ca mà vắng 1 thì bị trừ 25% lương cứng, còn xếp đủ 26 ca thì mỗi ca vắng trừ khoảng 3,8%. Dữ liệu mẫu N4 xếp đủ ca. Ghi giới hạn này vào báo cáo.
4. Bảng lương đã chốt sai thì không mở lại trên hệ thống; quản lý ghi chú ngoài hệ thống. Ghi vào báo cáo là hạn chế đã biết.
5. Chốt, đánh dấu đã trả bảng lương không ghi nhật ký: S9 không liệt kê, và BR-F17-04 c chỉ yêu cầu F13 ghi khi sửa lương cứng, tỷ lệ hoa hồng.
