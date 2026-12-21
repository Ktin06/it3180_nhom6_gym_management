# Đặc tả Use Case – F14: Khuyến mãi

> Ghép từ specs/014-f14-khuyen-mai/ (spec.md, data-model.md, contracts/api.md) ngày 10/12/2026 (S3-06). Từ ngày này file này là bản chuẩn.
> Ghi chú "research Rn" trỏ tới lý do chọn thiết kế trong [research.md](../../../specs/014-f14-khuyen-mai/research.md), không ghép vào SRS.

- **Mã chức năng:** F14
- **Version:** v3 (Mục tiêu)
- **Người biên soạn:** Phạm Gia Bảo (nháp do trưởng nhóm lập bằng Spec Kit, 02/12/2026)
- **Người duyệt chéo:** Nguyễn Anh Tú; Thái Hùng Lân duyệt thêm (tạo hóa đơn)
- **Tài liệu chuẩn tham chiếu:**
  - [Bản chốt phạm vi](../ban-chot-pham-vi.md) – bảng chức năng (dòng 56), vai trò Quản lý chi nhánh (dòng 31), Huấn luyện viên (dòng 120), Thanh toán (dòng 122–129), S3, S7, S9, NF6
  - [ERD v2 (`erd-v2.dbml`)](../../design/erd/erd-v2.dbml) – `promotions`, `invoices`, `invoice_items`, `pt_sessions.commission_amount`
  - [Thiết kế dữ liệu](../../design/erd/thiet-ke-du-lieu.md) – ràng buộc "Giảm giá phân bổ xuống dòng", "Hoa hồng PT chụp lúc DONE", mục Ghi đồng thời
  - [Quy tắc mã nguồn](../../guides/quy-tac-ma-nguon.md)
  - [ADR 0005](../../decisions/0005-erd-v2.md) mục 17, 21; [ADR 0012](../../decisions/0012-quy-uoc-ma-truy-vet.md)
  - Liên quan: [F5](dac-ta-use-case-f5-thanh-toan-tai-quay.md) (BR-F5-06, BR-F5-07, UC-F5.3 A1), [F15](dac-ta-use-case-f15-bao-luu-va-chuyen-nhuong.md) (BR-F15-09, AC-F15.4.1-08), [F17](dac-ta-use-case-f17-nhat-ky-hoat-dong.md) (BR-F17-04 c, BR-F17-08)

---

## 1. Tổng quan chức năng

Phòng tập phát mã giảm giá để kéo khách mua gói hoặc mua hàng tại quầy. Mỗi mã giảm theo **phần trăm** (có thể kèm mức giảm tối đa) hoặc theo **số tiền cố định**, chỉ dùng được trong một khoảng thời gian và (nếu đặt) một số lượt.

- **Quản lý mã:** quản lý chi nhánh và chủ chuỗi tạo, sửa, ngừng, mở lại mã ở màn M-14 (`/khuyen-mai`).
- **Dùng mã:** Lễ tân, quản lý chi nhánh hoặc chủ chuỗi áp mã cho hóa đơn chờ thanh toán tại màn bán gói (`/ban-goi`), bán hàng (`/ban-hang`) hoặc chi tiết hóa đơn (`/hoa-don/{id}`). Hệ thống kiểm tra mã, tính tiền giảm và phân bổ cho từng dòng hóa đơn.

**Vai trò:**

| Vai trò | Được làm |
| --- | --- |
| Chủ chuỗi | Tạo, sửa, ngừng, mở lại mọi mã, kể cả mã toàn chuỗi; áp, gỡ mã trên mọi hóa đơn |
| Quản lý chi nhánh | Tạo, sửa, ngừng, mở lại mã của chi nhánh mình; xem mã toàn chuỗi (không sửa); áp, gỡ mã trên hóa đơn chi nhánh mình |
| Lễ tân | Áp, gỡ mã trên hóa đơn chi nhánh mình. Không vào màn M-14 |
| Huấn luyện viên, Hội viên | Không thao tác trong F14. Hội viên không nhập mã trên cổng F7 (bản chốt phạm vi dòng 34 không có quyền này) |

**Ngoài phạm vi:** cộng dồn nhiều mã trên một hóa đơn (bản chốt phạm vi dòng 129); mã chỉ dùng cho một gói, một sản phẩm hay một hội viên cụ thể (ERD không có cột này); giới hạn số lần mỗi hội viên dùng một mã; mã tự sinh hàng loạt; thanh toán online.

---

## 2. Danh sách Use Case

| Mã UC | Tên Use Case | Tác nhân chính | Mức ưu tiên | Sprint thực hiện |
| --- | --- | --- | --- | --- |
| **UC-F14.1** | Tạo mã giảm giá | Quản lý chi nhánh, Chủ chuỗi | Cao | Sprint 3 |
| **UC-F14.2** | Sửa, ngừng, mở lại mã giảm giá | Quản lý chi nhánh, Chủ chuỗi | Trung bình | Sprint 3 |
| **UC-F14.3** | Xem danh sách mã giảm giá | Quản lý chi nhánh, Chủ chuỗi | Trung bình | Sprint 3 |
| **UC-F14.4** | Áp mã vào hóa đơn chờ thanh toán | Lễ tân, Quản lý, Chủ chuỗi | Cao | Sprint 3 |
| **UC-F14.5** | Gỡ mã khỏi hóa đơn, trả lượt khi hóa đơn bị hủy | Lễ tân, Quản lý, Chủ chuỗi; Hệ thống (F5, F7) | Cao | Sprint 3 |

---

## 3. Đặc tả chi tiết từng Use Case

### 3.1. UC-F14.1: Tạo mã giảm giá

- **Mã UC:** UC-F14.1
- **Tác nhân chính:** Quản lý chi nhánh, Chủ chuỗi
- **Mô tả ngắn gọn:** Quản lý nhập mã, loại giảm, giá trị, thời gian và số lượt. Hệ thống kiểm rồi lưu mã ở trạng thái `ACTIVE`.

#### A. Tiền điều kiện
- Người dùng đã đăng nhập với vai trò `BRANCH_MANAGER` hoặc `SUPER_ADMIN`.

#### B. Hậu điều kiện
- **Thành công:** thêm một dòng `promotions`, `status = ACTIVE`, `used_count = 0`. Quản lý chi nhánh tạo thì `branch_id` = chi nhánh của quản lý; chủ chuỗi chọn một chi nhánh hoặc để rỗng (toàn chuỗi). Ghi nhật ký hoạt động (BR-F14-11).
- **Thất bại:** không có dòng mới.

#### C. Luồng sự kiện chính
1. Quản lý mở M-14, bấm "Tạo mã", nhập: mã, loại (`PERCENT` hoặc `FIXED`), giá trị, mức giảm tối đa (chỉ loại phần trăm, không bắt buộc), giá trị hóa đơn tối thiểu (không bắt buộc), thời điểm bắt đầu, thời điểm kết thúc, số lượt tối đa (không bắt buộc). Chủ chuỗi có thể chọn một chi nhánh đang hoạt động.
2. Hệ thống chuẩn hóa mã (BR-F14-01) và kiểm định dạng (E1), quyền (E2).
3. Hệ thống kiểm tra BR-F14-02 (E5) trước khi kiểm tra mã trùng (E4).
4. Hệ thống lưu mã, ghi nhật ký, trả `201 Created`.

#### D. Luồng thay thế và ngoại lệ
- **E1 – 400:** thiếu mã, loại, giá trị, thời điểm bắt đầu hoặc kết thúc; mã sai định dạng (BR-F14-01); `value`, `maxDiscount`, `minAmount` hoặc `usageLimit` âm, `branchId` không dương; sai định dạng thời điểm.
- **E2 – 401/403:** chưa đăng nhập (401); vai trò không phải Quản lý chi nhánh, Chủ chuỗi (403).
- **E4 – 409:** mã đã có, kể cả mã đã ngừng, không phân biệt hoa thường: *"Mã khuyến mãi đã tồn tại."*
- **E5 – 422:** vi phạm BR-F14-02. Mỗi trường hợp một thông báo:
  - Loại phần trăm mà giá trị ngoài 1–100: *"Mức giảm theo phần trăm phải từ 1 đến 100."*
  - Loại số tiền mà giá trị nhỏ hơn 1.000 đ: *"Số tiền giảm phải từ 1.000 đ."*
  - Loại số tiền mà có mức giảm tối đa: *"Chỉ mã giảm theo phần trăm mới có mức giảm tối đa."*
  - Mức giảm tối đa nhỏ hơn 1.000 đ: *"Mức giảm tối đa phải từ 1.000 đ."*
  - Thời điểm kết thúc không sau thời điểm bắt đầu: *"Thời điểm kết thúc phải sau thời điểm bắt đầu."*
  - Thời điểm kết thúc không sau hiện tại: *"Thời điểm kết thúc phải sau thời điểm hiện tại."*
  - Số lượt tối đa nhỏ hơn 1: *"Số lượt tối đa phải từ 1 trở lên."*
  - Chi nhánh chủ chuỗi chọn không tồn tại hoặc đã ngừng: *"Chi nhánh không tồn tại trên hệ thống."*

#### E. Quy tắc nghiệp vụ liên quan
- BR-F14-01, BR-F14-02, BR-F14-09, BR-F14-11.

#### G. Thiết kế giao diện và API liên quan

- API liên quan: `POST /api/v1/promotions` (chi tiết xem mục 7).

#### H. User story và tiêu chí chấp nhận

##### US-F14.1.1: Quản lý tạo mã giảm giá
- **User story:** Là **quản lý chi nhánh**, tôi muốn **tạo mã giảm giá có hạn dùng và số lượt**, để **chạy chương trình khuyến mãi mà không vượt ngân sách**.
- **BR liên quan:** BR-F14-01, BR-F14-02, BR-F14-09, BR-F14-11
- **Version / Sprint:** v3 / Sprint 3
- **Issue:** Không có issue riêng (ADR 0015)
- **Tiêu chí chấp nhận:**
  - **AC-F14.1.1-01: Tạo mã phần trăm hợp lệ** (BR-F14-02)
    - **Given** Quản lý chi nhánh 1 đã đăng nhập
    - **When** Gửi mã `he2026`, `PERCENT`, giá trị 10, mức giảm tối đa 150.000, tối thiểu 500.000, từ 01/12/2026 00:00 đến 31/12/2026 23:59 (giờ Việt Nam), tối đa 100 lượt
    - **Then** Trả `201`; dòng `promotions` có `code = HE2026`, `branch_id = 1`, `status = ACTIVE`, `used_count = 0`
  - **AC-F14.1.1-02: Tạo mã số tiền không giới hạn lượt** (BR-F14-02)
    - **Given** Quản lý chi nhánh 1
    - **When** Gửi mã `GIAM50K`, `FIXED`, giá trị 50.000, không có số lượt tối đa
    - **Then** Trả `201`; `usage_limit` rỗng, `max_discount` rỗng
  - **AC-F14.1.1-03: Mã trùng** (BR-F14-01)
    - **Given** Đã có mã `HE2026` (kể cả đã ngừng)
    - **When** Tạo mã `He2026` hoặc ` HE2026 `
    - **Then** Trả `409` *"Mã khuyến mãi đã tồn tại."*; không có dòng mới
    - **And** Nếu mã trùng và giá trị phần trăm là 101, trả `422` cho giá trị sai trước khi xét trùng mã.
  - **AC-F14.1.1-04: Biên phần trăm** (BR-F14-02)
    - **Given** Loại `PERCENT`
    - **When** Gửi giá trị 0, 1, 100, 101
    - **Then** 1 và 100 trả `201`; 0 và 101 trả `422`
    - **And** Nếu gửi số lẻ như `100.5` hoặc `-0.9` cho `value`, `maxDiscount`, `minAmount`, `usageLimit`, `branchId`, API trả `400` kèm tên trường và không lưu thay đổi.
  - **AC-F14.1.1-05: Biên số tiền và mức giảm tối đa** (BR-F14-02)
    - **Given** Loại `FIXED`
    - **When** Gửi giá trị 999, rồi 1.000; gửi `FIXED` kèm mức giảm tối đa 100.000
    - **Then** 999 trả `422`; 1.000 trả `201`; `FIXED` kèm mức giảm tối đa trả `422` *"Chỉ mã giảm theo phần trăm mới có mức giảm tối đa."*
  - **AC-F14.1.1-06: Thời gian sai** (BR-F14-02)
    - **Given** Hôm nay 02/12/2026
    - **When** Gửi kết thúc = bắt đầu; hoặc kết thúc trước bắt đầu; hoặc kết thúc là 01/12/2026
    - **Then** Trả `422`
  - **AC-F14.1.1-07: Mã sai định dạng** (BR-F14-01)
    - **Given** Quản lý chi nhánh
    - **When** Gửi mã `AB`, mã có dấu cách giữa (`HE 2026`), mã có dấu tiếng Việt (`GIẢM`), mã dài 51 ký tự
    - **Then** Trả `400`
  - **AC-F14.1.1-08: Phạm vi chi nhánh khi tạo** (BR-F14-09)
    - **Given** Quản lý chi nhánh 1; chủ chuỗi
    - **When** Quản lý gửi kèm `branchId = 2` hoặc `branchId` rỗng; chủ chuỗi gửi `branchId` rỗng
    - **Then** Mã của quản lý luôn có `branch_id = 1`; mã của chủ chuỗi có `branch_id` rỗng (toàn chuỗi)
    - **And** Ô chọn khi tạo mã chỉ liệt kê chi nhánh đang hoạt động. Gửi mã chi nhánh đã ngừng trả `422`.
  - **AC-F14.1.1-09: Phân quyền** (BR-F14-09)
    - **Given** Người gọi là lễ tân, huấn luyện viên, hội viên; hoặc không có token
    - **When** Gửi tạo mã
    - **Then** Lần lượt trả `403`, `403`, `403`, `401`
  - **AC-F14.1.1-10: Ghi nhật ký** (BR-F14-11)
    - **Given** Quản lý tạo mã thành công
    - **When** Xem nhật ký hoạt động (F17)
    - **Then** Có dòng `action = CREATE`, `entity = promotions`, `new_value` gồm mã, loại, giá trị, thời gian, số lượt

---

### 3.2. UC-F14.2: Sửa, ngừng, mở lại mã giảm giá

- **Mã UC:** UC-F14.2
- **Tác nhân chính:** Quản lý chi nhánh (mã chi nhánh mình), Chủ chuỗi
- **Mô tả ngắn gọn:** Đổi giá trị, thời gian, số lượt của mã; ngừng mã khi muốn dừng chương trình sớm; mở lại mã đã ngừng. Không xóa mã.

#### A. Tiền điều kiện
- Mã tồn tại và thuộc phạm vi sửa của người gọi (BR-F14-09).

#### B. Hậu điều kiện
- **Sửa:** các trường được gửi cập nhật; `code`, `branch_id`, `used_count` không đổi. Hóa đơn đã áp mã giữ nguyên số tiền giảm (BR-F14-08). Ghi nhật ký `UPDATE` với giá trị cũ và mới.
- **Ngừng:** `status = INACTIVE`. Ghi nhật ký `DEACTIVATE`.
- **Mở lại:** `status = ACTIVE`. Ghi nhật ký `ACTIVATE`.

#### C. Luồng sự kiện chính
1. Quản lý chọn một mã trên M-14, bấm "Sửa" (hoặc "Ngừng", "Mở lại").
2. Hệ thống kiểm định dạng (E1), quyền (E2), mã tồn tại trong phạm vi (E3).
3. Hệ thống kiểm BR-F14-02 trên giá trị sau khi sửa và BR-F14-10 (E5).
4. Hệ thống lưu, ghi nhật ký, trả `200` kèm mã sau khi sửa.

#### D. Luồng thay thế và ngoại lệ
- **E1 – 400:** như UC-F14.1 E1 đối với trường cho phép sửa. Thiếu `version` hoặc `version` âm cũng trả `400`.
- **E2 – 401/403:** lễ tân, huấn luyện viên, hội viên (403); quản lý chi nhánh sửa, ngừng, mở lại mã toàn chuỗi (403): *"Chỉ chủ chuỗi được sửa mã khuyến mãi toàn chuỗi."*
- **E3 – 404:** mã không tồn tại, hoặc là mã của chi nhánh khác với quản lý: *"Mã khuyến mãi không tồn tại trên hệ thống."*
- **E4 – 409:** người khác vừa sửa mã, hoặc mã vừa được áp vào hóa đơn (khóa lạc quan `promotions.version`): *"Mã khuyến mãi vừa được cập nhật bởi thao tác khác. Vui lòng tải lại."*
- **E5 – 422:**
  - Như UC-F14.1 E5, áp cho giá trị sau khi sửa. Riêng quy tắc "thời điểm kết thúc phải sau hiện tại" chỉ kiểm khi thời điểm kết thúc bị đổi (BR-F14-10).
  - Số lượt tối đa mới nhỏ hơn số lượt đã dùng (BR-F14-10): *"Số lượt tối đa không được nhỏ hơn số lượt đã dùng ({used_count})."*
  - Đổi loại, giá trị, mức giảm tối đa hoặc giá trị tối thiểu của mã đã có lượt dùng (BR-F14-10): *"Mã khuyến mãi đã được dùng, không đổi được mức giảm. Hãy tạo mã mới."*
  - Ngừng mã đang `INACTIVE`, hoặc mở lại mã đang `ACTIVE`: *"Mã khuyến mãi đã ở trạng thái này."*

#### E. Quy tắc nghiệp vụ liên quan
- BR-F14-02, BR-F14-08, BR-F14-09, BR-F14-10, BR-F14-11, BR-F14-12.

#### G. Thiết kế giao diện và API liên quan

- API liên quan: `PUT /api/v1/promotions/{id}`, `PUT /api/v1/promotions/{id}/deactivate`, `PUT /api/v1/promotions/{id}/activate`, `GET /api/v1/promotions/{id}` (chi tiết xem mục 7).

#### H. User story và tiêu chí chấp nhận

##### US-F14.2.1: Quản lý sửa hoặc ngừng mã
- **User story:** Là **quản lý chi nhánh**, tôi muốn **gia hạn, đổi số lượt hoặc ngừng mã giảm giá**, để **điều chỉnh chương trình khuyến mãi theo tình hình thực tế**.
- **BR liên quan:** BR-F14-02, BR-F14-08, BR-F14-09, BR-F14-10, BR-F14-11
- **Version / Sprint:** v3 / Sprint 3
- **Tiêu chí chấp nhận:**
  - **AC-F14.2.1-01: Gia hạn và đổi số lượt** (BR-F14-10)
    - **Given** Mã `HE2026` kết thúc 31/12/2026, `usage_limit = 100`, `used_count = 40`
    - **When** Quản lý sửa kết thúc thành 15/01/2027, `usage_limit = 150`
    - **Then** Trả `200`; mã có giá trị mới; `code`, `used_count` không đổi
    - **And** Nếu gửi số lẻ như `100.5` hoặc `-0.9` cho `value`, `maxDiscount`, `minAmount`, `usageLimit`, `version`, API trả `400` kèm tên trường và không lưu thay đổi.
  - **AC-F14.2.1-02: Số lượt tối đa nhỏ hơn số đã dùng** (BR-F14-10)
    - **Given** `used_count = 40`
    - **When** Sửa `usage_limit` thành 39, rồi 40
    - **Then** 39 trả `422` *"Số lượt tối đa không được nhỏ hơn số lượt đã dùng (40)."*; 40 trả `200`
  - **AC-F14.2.1-03: Khóa mức giảm khi mã đã có lượt dùng** (BR-F14-10)
    - **Given** Mã A 10%, `used_count = 40`; mã B 10%, `used_count = 0`
    - **When** Quản lý sửa giá trị mã A thành 20% (hoặc đổi loại, mức tối đa, mức tối thiểu); rồi sửa mã B thành 20%
    - **Then** Mã A trả `422` *"Mã khuyến mãi đã được dùng, không đổi được mức giảm. Hãy tạo mã mới."*, mã không đổi; mã B trả `200`. Sửa mã A chỉ đổi thời điểm kết thúc, số lượt thì trả `200`
  - **AC-F14.2.1-04: Ngừng và mở lại** (BR-F14-10)
    - **Given** Mã `HE2026` đang `ACTIVE`
    - **When** Quản lý ngừng mã, lễ tân áp mã vào hóa đơn; sau đó quản lý mở lại, lễ tân áp lại
    - **Then** Ngừng trả `200`, `status = INACTIVE`, áp mã trả `422` *"Mã khuyến mãi đã ngừng áp dụng."*; mở lại trả `200`, áp mã trả `200`
  - **AC-F14.2.1-05: Phạm vi sửa** (BR-F14-09)
    - **Given** Quản lý chi nhánh 1; mã `X` của chi nhánh 2; mã `Y` toàn chuỗi
    - **When** Quản lý sửa `X`, rồi sửa `Y`
    - **Then** `X` trả `404`; `Y` trả `403`; chủ chuỗi sửa cả hai trả `200`
  - **AC-F14.2.1-06: Hai người sửa cùng lúc** (BR-F14-12)
    - **Given** Hai quản lý cùng mở mã ở `version = 3`
    - **When** Cả hai gửi sửa
    - **Then** Một người `200`; người còn lại `409`
  - **AC-F14.2.1-07: Ghi nhật ký** (BR-F14-11)
    - **Given** Mã có `used_count = 0`; quản lý sửa `value` từ 10 thành 20, rồi ngừng mã
    - **When** Xem nhật ký F17
    - **Then** Có dòng `UPDATE` với `old_value = {"value": 10, "type": "PERCENT"}`, `new_value = {"value": 20, "type": "PERCENT"}`; có dòng `DEACTIVATE`
  - **AC-F14.2.1-08: Sửa mã đã hết hạn** (BR-F14-10)
    - **Given** Hôm nay 02/12/2026; mã kết thúc 01/12/2026, `usage_limit = 10`, `used_count = 5`
    - **When** Quản lý sửa `usage_limit` thành 20, giữ nguyên thời điểm kết thúc; rồi sửa thời điểm kết thúc thành 30/11/2026
    - **Then** Lần đầu trả `200`; lần sau trả `422` *"Thời điểm kết thúc phải sau thời điểm hiện tại."*

---

### 3.3. UC-F14.3: Xem danh sách mã giảm giá

- **Mã UC:** UC-F14.3
- **Tác nhân chính:** Quản lý chi nhánh, Chủ chuỗi
- **Mô tả ngắn gọn:** Xem, tìm, lọc mã để biết mã nào đang chạy, còn bao nhiêu lượt.

#### C. Luồng sự kiện chính
1. Quản lý mở M-14, có thể tìm theo một phần mã và lọc theo tình trạng (BR-F14-13).
2. Hệ thống trả danh sách phân trang (`PageResponse`), mới tạo trước, mỗi mã kèm tình trạng hiển thị và số lượt còn lại.

#### D. Luồng thay thế và ngoại lệ
- **E2 – 401/403:** lễ tân, huấn luyện viên, hội viên (403).

#### E. Quy tắc nghiệp vụ liên quan
- BR-F14-09, BR-F14-13.

#### G. Thiết kế giao diện và API liên quan

- API liên quan: `GET /api/v1/promotions`, `GET /api/v1/promotions/{id}` (chi tiết xem mục 7).

#### H. User story và tiêu chí chấp nhận

##### US-F14.3.1: Quản lý xem mã trong phạm vi
- **User story:** Là **quản lý chi nhánh**, tôi muốn **xem các mã đang chạy và số lượt còn lại**, để **biết chương trình nào sắp hết**.
- **BR liên quan:** BR-F14-09, BR-F14-13
- **Version / Sprint:** v3 / Sprint 3
- **Tiêu chí chấp nhận:**
  - **AC-F14.3.1-01: Phạm vi xem** (BR-F14-09)
    - **Given** Chi nhánh 1 có 2 mã, chi nhánh 2 có 1 mã, có 1 mã toàn chuỗi
    - **When** Quản lý chi nhánh 1 xem danh sách; chủ chuỗi xem danh sách
    - **Then** Quản lý thấy 3 mã (2 của chi nhánh 1 và mã toàn chuỗi); chủ chuỗi thấy cả 4
  - **AC-F14.3.1-02: Tình trạng hiển thị** (BR-F14-13)
    - **Given** Hôm nay 02/12/2026 10:00. Mã A bắt đầu 05/12; mã B đang trong hạn, còn lượt; mã C kết thúc 01/12; mã D `usage_limit = 5`, `used_count = 5`; mã E `INACTIVE`
    - **When** Xem danh sách, rồi lọc `status=RUNNING`
    - **Then** Lần lượt hiện "Chưa bắt đầu", "Đang chạy", "Hết hạn", "Hết lượt", "Đã ngừng"; lọc `RUNNING` chỉ còn mã B
  - **AC-F14.3.1-03: Tìm theo mã** (BR-F14-13)
    - **Given** Có mã `HE2026`, `TET2027`
    - **When** Tìm `he`
    - **Then** Chỉ thấy `HE2026`

---

### 3.4. UC-F14.4: Áp mã vào hóa đơn chờ thanh toán

- **Mã UC:** UC-F14.4
- **Tác nhân chính:** Lễ tân, Quản lý chi nhánh, Chủ chuỗi
- **Tác nhân phụ:** N2 (`InvoiceService` hóa đơn nhiều dòng, Thái Hùng Lân) ghi số tiền giảm vào hóa đơn
- **Mô tả ngắn gọn:** Lễ tân nhập mã ở ô M-14b trên hóa đơn đang chờ. Hệ thống kiểm mã, tính số tiền giảm ở server, chia xuống từng dòng hóa đơn và giữ một lượt dùng.

#### A. Tiền điều kiện
- Hóa đơn đã được lập ở `PENDING` (bán gói F3, bán hàng F12, hoặc hóa đơn chờ do hội viên tạo ở F7), thuộc phạm vi chi nhánh của người gọi (BR-F5-06). Mã chỉ áp lên hóa đơn đã lập, không nhập trong request tạo hóa đơn (BR-F14-14).

#### B. Hậu điều kiện
- **Thành công:** trong một giao dịch: `invoices.promotion_id` = mã; `invoices.discount` = số tiền giảm (BR-F14-03); `invoice_items.discount_amount` của từng dòng theo BR-F14-05; `invoices.total = subtotal − discount`; `promotions.used_count + 1` (BR-F14-07). Ghi nhật ký (BR-F14-11).
- **Thất bại:** hóa đơn và mã không đổi.

#### C. Luồng sự kiện chính
1. Lễ tân mở hóa đơn chờ, nhập mã vào ô M-14b, bấm "Áp dụng".
2. Hệ thống chuẩn hóa mã (BR-F14-01), kiểm định dạng (E1), quyền (E2), hóa đơn tồn tại trong phạm vi (E3).
3. Hệ thống kiểm hóa đơn (BR-F14-04 a) rồi khóa dòng mã và kiểm mã (BR-F14-04 b) (E5).
4. Hệ thống tính số tiền giảm (BR-F14-03), ghi vào hóa đơn qua N2 (BR-F14-05), tăng `used_count`.
5. Trả `200` kèm `subtotal`, `discount`, `total` và `discountAmount` của từng dòng. Ô M-14b hiện "Đã áp mã HE2026: −100.000 ₫".

#### D. Luồng thay thế và ngoại lệ
- **E1 – 400:** mã rỗng hoặc dài quá 50 ký tự kể cả khoảng trắng. Request gửi kèm số tiền giảm hay tổng tiền thì bỏ qua, không dùng (S7).
- **E2 – 401/403:** huấn luyện viên, hội viên (403).
- **E3 – 404:** hóa đơn không tồn tại hoặc thuộc chi nhánh khác: *"Hóa đơn không tồn tại trên hệ thống."*
- **E4 – 409:** người khác vừa thu tiền, hủy hoặc áp mã cho hóa đơn này (khóa lạc quan `invoices.version`): *"Dữ liệu hóa đơn vừa được cập nhật bởi thao tác khác. Vui lòng tải lại hóa đơn."*
- **E5 – 422:** mỗi trường hợp một thông báo, kiểm theo thứ tự dưới đây:
  - Hóa đơn không ở `PENDING`: *"Chỉ áp mã cho hóa đơn đang chờ thanh toán."*
  - Hóa đơn chờ của cổng hội viên đã quá hạn (BR-F5-07): *"Hóa đơn chờ đã quá hạn thanh toán, vui lòng lập hóa đơn mới tại quầy."*
  - Hóa đơn có dòng `TRANSFER_FEE` (BR-F15-09): *"Không áp mã khuyến mãi cho hóa đơn phí chuyển nhượng."*
  - Hóa đơn đã có mã (bản chốt phạm vi dòng 129): *"Hóa đơn đã áp một mã khuyến mãi. Gỡ mã cũ trước khi áp mã khác."*
  - Mã không tồn tại: *"Mã khuyến mãi không tồn tại."*
  - Mã `INACTIVE`: *"Mã khuyến mãi đã ngừng áp dụng."*
  - Chưa tới thời điểm bắt đầu: *"Mã khuyến mãi chưa đến thời gian áp dụng."*
  - Đã qua thời điểm kết thúc: *"Mã khuyến mãi đã hết hạn."*
  - Mã của chi nhánh khác với hóa đơn: *"Mã khuyến mãi không áp dụng tại chi nhánh này."*
  - Hết lượt: *"Mã khuyến mãi đã hết lượt sử dụng."*
  - Tạm tính dưới mức tối thiểu: *"Hóa đơn chưa đạt giá trị tối thiểu {min_amount} đ để dùng mã này."*
  - Số tiền giảm tính ra bằng 0 (hóa đơn 0 đồng): *"Hóa đơn không có số tiền để giảm."*

#### E. Quy tắc nghiệp vụ liên quan
- BR-F14-01, BR-F14-03 đến BR-F14-09, BR-F14-11, BR-F14-12, BR-F14-14, BR-F14-15.

#### G. Thiết kế giao diện và API liên quan

- API liên quan: `POST /api/v1/invoices/{invoiceId}/promotion` (chi tiết xem mục 7).

#### H. User story và tiêu chí chấp nhận

##### US-F14.4.1: Lễ tân áp mã giảm giá cho khách
- **User story:** Là **lễ tân**, tôi muốn **nhập mã giảm giá vào hóa đơn trước khi thu tiền**, để **khách được giảm đúng số tiền của chương trình**.
- **BR liên quan:** BR-F14-01, BR-F14-03 đến BR-F14-09, BR-F14-12, BR-F14-14, BR-F14-15
- **Version / Sprint:** v3 / Sprint 3
- **Tiêu chí chấp nhận:**
  - **AC-F14.4.1-01: Phần trăm có mức giảm tối đa** (BR-F14-03)
    - **Given** Hóa đơn chờ chi nhánh 1, tạm tính 2.000.000; mã `HE2026` 10%, tối đa 150.000, `used_count = 40`
    - **When** Lễ tân áp `HE2026`
    - **Then** Trả `200`; `discount = 150.000`, `total = 1.850.000`, `promotion_id` = mã; `used_count = 41`
  - **AC-F14.4.1-02: Phần trăm làm tròn xuống** (BR-F14-03)
    - **Given** Tạm tính 999.999; mã 10%, không có mức tối đa
    - **When** Áp mã
    - **Then** `discount = 99.999` (99.999,9 làm tròn xuống), `total = 900.000`
  - **AC-F14.4.1-03: Số tiền lớn hơn tạm tính** (BR-F14-03)
    - **Given** Tạm tính 300.000; mã `FIXED` 500.000
    - **When** Áp mã
    - **Then** `discount = 300.000`, `total = 0`; thu tiền ở F5 được với phiếu thu 0 đồng
  - **AC-F14.4.1-04: Chia số tiền giảm xuống từng dòng** (BR-F14-05)
    - **Given** Hóa đơn hai dòng: gói PT 3.000.000 và một sản phẩm 1.000.000; mã `FIXED` 400.000
    - **When** Áp mã
    - **Then** Dòng gói PT `discount_amount = 300.000`; dòng sản phẩm `discount_amount = 100.000`; tổng các dòng bằng `invoices.discount = 400.000`
  - **AC-F14.4.1-05: Phần lẻ khi chia** (BR-F14-05)
    - **Given** Ba dòng 100.000, 100.000, 100.000; mã `FIXED` 100.000
    - **When** Áp mã
    - **Then** Các dòng nhận 33.334, 33.333, 33.333 (phần lẻ vào dòng có `amount` lớn nhất, bằng nhau thì dòng tạo trước); tổng đúng 100.000; không dòng nào có `discount_amount > amount`. Ca biên: 10 dòng mỗi dòng 1 đ, giảm 9 đ thì 9 dòng tạo trước mỗi dòng nhận 1 đ, dòng cuối nhận 0 (phần lẻ không dồn quá giá của một dòng)
  - **AC-F14.4.1-06: Biên thời gian** (BR-F14-04)
    - **Given** Mã bắt đầu 05/12/2026 08:00, kết thúc 05/12/2026 20:00 (giờ Việt Nam)
    - **When** Áp lúc 07:59, 08:00, 20:00, 20:01 ngày 05/12
    - **Then** 07:59 trả `422` "chưa đến thời gian áp dụng"; 08:00 và 20:00 trả `200`; 20:01 trả `422` "đã hết hạn"
  - **AC-F14.4.1-07: Biên giá trị tối thiểu** (BR-F14-04)
    - **Given** Mã tối thiểu 500.000
    - **When** Áp vào hóa đơn tạm tính 499.999, rồi 500.000
    - **Then** 499.999 trả `422` *"Hóa đơn chưa đạt giá trị tối thiểu 500.000 đ để dùng mã này."*; 500.000 trả `200`
  - **AC-F14.4.1-08: Hết lượt và không giới hạn lượt** (BR-F14-04, BR-F14-07)
    - **Given** Mã A `usage_limit = 3`, `used_count = 3`; mã B `usage_limit` rỗng, `used_count = 500`
    - **When** Áp mã A, rồi mã B
    - **Then** A trả `422` *"Mã khuyến mãi đã hết lượt sử dụng."*; B trả `200`, `used_count = 501`
  - **AC-F14.4.1-09: Phạm vi chi nhánh của mã** (BR-F14-04)
    - **Given** Hóa đơn chi nhánh 1; mã X của chi nhánh 2; mã Y toàn chuỗi
    - **When** Áp X, rồi áp Y
    - **Then** X trả `422` *"Mã khuyến mãi không áp dụng tại chi nhánh này."*; Y trả `200`
  - **AC-F14.4.1-10: Mỗi hóa đơn một mã** (BR-F14-04)
    - **Given** Hóa đơn đã áp `HE2026`
    - **When** Áp thêm `GIAM50K`
    - **Then** Trả `422`; hóa đơn vẫn giữ `HE2026` và số tiền giảm cũ; `used_count` của `GIAM50K` không đổi
  - **AC-F14.4.1-11: Từ chối hóa đơn phí chuyển nhượng** (BR-F14-04; AC-F15.4.1-08)
    - **Given** Hóa đơn chờ có dòng `TRANSFER_FEE` 200.000; mã `GIAM50K` còn hiệu lực
    - **When** Lễ tân áp mã
    - **Then** Trả `422` *"Không áp mã khuyến mãi cho hóa đơn phí chuyển nhượng."*; hóa đơn vẫn 200.000 đ, `discount = 0`
  - **AC-F14.4.1-12: Hóa đơn không còn chờ** (BR-F14-04)
    - **Given** Hóa đơn `PAID`, `CANCELLED`, `REFUNDED`; hoặc hóa đơn cổng hội viên `PENDING` đã quá `PENDING_INVOICE_TTL_DAYS`
    - **When** Áp mã
    - **Then** Trả `422`; `discount`, `discount_amount` không đổi
  - **AC-F14.4.1-13: Số tiền từ trình duyệt bị bỏ qua** (BR-F14-03)
    - **Given** Hóa đơn tạm tính 2.000.000; mã 10%, tối đa 150.000
    - **When** Request gửi kèm `"discount": 2000000`
    - **Then** `discount = 150.000` do server tính
  - **AC-F14.4.1-14: Phân quyền** (BR-F14-09)
    - **Given** Người gọi là huấn luyện viên, hội viên; hoặc không có token; hoặc lễ tân chi nhánh 1 với hóa đơn chi nhánh 2
    - **When** Gửi áp mã
    - **Then** Lần lượt trả `403`, `403`, `401`, `404`
  - **AC-F14.4.1-15: Hai hóa đơn tranh lượt cuối** (BR-F14-12)
    - **Given** Mã `usage_limit = 1`, `used_count = 0`; hai hóa đơn chờ
    - **When** Hai lễ tân áp mã cùng lúc
    - **Then** Một bên `200`, bên kia `422` "hết lượt"; `used_count = 1`
  - **AC-F14.4.1-16: Nhập chữ thường, có khoảng trắng** (BR-F14-01)
    - **Given** Mã `HE2026`
    - **When** Lễ tân nhập ` he2026 `
    - **Then** Áp được như nhập `HE2026`
    - **And** Mã dài 50 ký tự có thêm một khoảng trắng ở đầu hoặc cuối nhận `400` cho `code`. Hóa đơn và số lượt không đổi.
  - **AC-F14.4.1-17: Số tiền giảm chốt lúc áp** (BR-F14-08)
    - **Given** Hóa đơn đã áp mã, giảm 150.000; sau đó mã hết hạn (hoặc bị ngừng)
    - **When** Lễ tân thu tiền ở F5
    - **Then** Thu được; `total` và phiếu thu vẫn theo số đã giảm 150.000; F5 không kiểm lại mã
  - **AC-F14.4.1-18: Hoa hồng PT dùng giá sau giảm** (BR-F14-06)
    - **Given** Như AC-04; gói PT 10 buổi; huấn luyện viên có `commission_rate = 10%`; hóa đơn đã `PAID`
    - **When** Huấn luyện viên xác nhận một buổi (F9)
    - **Then** `commission_amount = 10% × (3.000.000 − 300.000) ÷ 10 = 27.000`
  - **AC-F14.4.1-19: Hiện mã trên hóa đơn** (BR-F14-15)
    - **Given** Hóa đơn đã áp `HE2026`, giảm 150.000
    - **When** Lễ tân mở lại trang chi tiết hóa đơn, và in hóa đơn PDF
    - **Then** API chi tiết trả `promotionCode = HE2026`, ô M-14b hiện "Đã áp mã HE2026: −150.000 ₫"; PDF có dòng "Giảm giá (HE2026): 150.000 đ"
  - **AC-F14.4.1-20: Áp mã cho hóa đơn chờ do hội viên tạo ở F7** (BR-F14-14)
    - **Given** Hội viên tự gửi yêu cầu mua gói 1.000.000 ở cổng F7, hóa đơn `MEMBER_PORTAL` `PENDING` còn hạn; mã `GIAM50K`
    - **When** Hội viên ra quầy, lễ tân mở hóa đơn ở `/hoa-don/{id}` và áp `GIAM50K`
    - **Then** Trả `200`; `discount = 50.000`, `total = 950.000`; thu tiền ở F5 theo 950.000
  - **AC-F14.4.1-21: Hóa đơn vừa bị thao tác khác cập nhật** (BR-F14-12)
    - **Given** Lễ tân A đang mở hóa đơn chờ tạm tính 3.000.000, chưa áp mã; lễ tân B vừa áp `HE2026` (giảm 150.000) cho chính hóa đơn này
    - **When** Lễ tân A áp mã `GIAM50K`
    - **Then** API trả `409` (E4); giao diện hiện nguyên câu lỗi, tự tải lại hóa đơn và VietQR theo dữ liệu mới, ô M-14b hiện "Đã áp mã HE2026", `total = 2.850.000`. Lần tải lại bị lỗi thì khóa nút "Áp dụng" và hiện nút "Tải lại hóa đơn"

---

### 3.5. UC-F14.5: Gỡ mã khỏi hóa đơn, trả lượt khi hóa đơn bị hủy

- **Mã UC:** UC-F14.5
- **Tác nhân chính:** Lễ tân, Quản lý chi nhánh, Chủ chuỗi (gỡ mã); Hệ thống, khi F5 hủy hóa đơn chờ (UC-F5.3 A1) hoặc F7 tự hủy hóa đơn chờ quá hạn
- **Mô tả ngắn gọn:** Lễ tân gỡ mã nhập nhầm để áp mã khác. Hóa đơn chờ bị hủy thì lượt dùng được trả lại cho mã.

#### A. Tiền điều kiện
- Hóa đơn `PENDING` đã áp mã.

#### B. Hậu điều kiện
- **Gỡ mã:** `invoices.promotion_id` rỗng, `discount = 0`, mọi `invoice_items.discount_amount = 0`, `total = subtotal`; `promotions.used_count − 1`. Ghi nhật ký (BR-F14-11).
- **Hủy hóa đơn có mã:** `promotions.used_count − 1` trong cùng giao dịch với việc hủy. Hóa đơn giữ `promotion_id` và số tiền giảm để tra cứu.

#### C. Luồng sự kiện chính
1. Lễ tân bấm "Gỡ mã" trên ô M-14b.
2. Hệ thống kiểm quyền (E2), hóa đơn trong phạm vi (E3), hóa đơn `PENDING` và đang có mã (E5).
3. Hệ thống gỡ mã như mục B, trả `200` kèm `subtotal`, `discount = 0`, `total`.

#### D. Luồng thay thế và ngoại lệ
- **A1 – Hủy hóa đơn chờ:** lễ tân hủy hóa đơn ở F5 (UC-F5.3 A1), hoặc tác vụ nền F7 tự hủy hóa đơn cổng hội viên quá hạn. Nếu hóa đơn có mã thì hệ thống trả một lượt cho mã (BR-F14-07), trong cùng giao dịch.
- **A2 – Hoàn tiền:** hóa đơn `PAID` có mã được hoàn tiền (UC-F5.5). Lượt dùng không trả lại (BR-F14-07).
- **E2 – 401/403:** huấn luyện viên, hội viên (403).
- **E3 – 404:** hóa đơn không tồn tại hoặc thuộc chi nhánh khác.
- **E4 – 409:** người khác vừa cập nhật hóa đơn.
- **E5 – 422:**
  - Hóa đơn không ở `PENDING`: *"Chỉ gỡ mã khỏi hóa đơn đang chờ thanh toán."*
  - Hóa đơn chưa có mã: *"Hóa đơn chưa áp mã khuyến mãi."*

#### E. Quy tắc nghiệp vụ liên quan
- BR-F14-06, BR-F14-07, BR-F14-09, BR-F14-11.

#### G. Thiết kế giao diện và API liên quan

- API liên quan: `DELETE /api/v1/invoices/{invoiceId}/promotion`, `PUT /api/v1/invoices/{id}/cancel` (F5, A1) (chi tiết xem mục 7).

#### H. User story và tiêu chí chấp nhận

##### US-F14.5.1: Lễ tân gỡ mã nhập nhầm
- **User story:** Là **lễ tân**, tôi muốn **gỡ mã đã áp khỏi hóa đơn chờ**, để **áp mã đúng mà không phải hủy và lập lại hóa đơn**.
- **BR liên quan:** BR-F14-06, BR-F14-07, BR-F14-09, BR-F14-11, BR-F14-12
- **Version / Sprint:** v3 / Sprint 3
- **Tiêu chí chấp nhận:**
  - **AC-F14.5.1-01: Gỡ mã** (BR-F14-07)
    - **Given** Hóa đơn chờ tạm tính 2.000.000 đã áp `HE2026`, giảm 150.000; `used_count = 41`
    - **When** Lễ tân gỡ mã
    - **Then** Trả `200`; `promotion_id` rỗng, `discount = 0`, mọi dòng `discount_amount = 0`, `total = 2.000.000`; `used_count = 40`
  - **AC-F14.5.1-02: Gỡ mã rồi áp mã khác** (BR-F14-07)
    - **Given** Như AC-01
    - **When** Gỡ `HE2026`, rồi áp `GIAM50K`
    - **Then** Hóa đơn giảm 50.000, `promotion_id` = `GIAM50K`
  - **AC-F14.5.1-03: Gỡ mã sai trạng thái** (BR-F14-06)
    - **Given** Hóa đơn `PAID` có mã; hoặc hóa đơn `PENDING` chưa có mã
    - **When** Gỡ mã
    - **Then** Lần lượt trả `422` *"Chỉ gỡ mã khỏi hóa đơn đang chờ thanh toán."* và *"Hóa đơn chưa áp mã khuyến mãi."*; `discount_amount` của hóa đơn `PAID` không đổi
  - **AC-F14.5.1-04: Hủy hóa đơn trả lượt** (BR-F14-07)
    - **Given** Hóa đơn chờ đã áp mã, `used_count = 41`
    - **When** Lễ tân hủy hóa đơn ở F5
    - **Then** Hóa đơn `CANCELLED`, vẫn giữ `promotion_id`; `used_count = 40`
  - **AC-F14.5.1-05: Tự hủy hóa đơn cổng hội viên trả lượt** (BR-F14-07)
    - **Given** Hóa đơn `MEMBER_PORTAL` chờ đã áp mã, quá `PENDING_INVOICE_TTL_DAYS`
    - **When** Tác vụ tự hủy của F7 chạy
    - **Then** Hóa đơn `CANCELLED`; `used_count` giảm 1
  - **AC-F14.5.1-06: Gỡ mã đã ngừng hoặc hết hạn vẫn trả lượt** (BR-F14-07)
    - **Given** Hóa đơn chờ đã áp mã; sau đó mã bị ngừng
    - **When** Lễ tân gỡ mã
    - **Then** Trả `200`; `used_count` giảm 1
  - **AC-F14.5.1-07: Hoàn tiền hóa đơn có mã** (BR-F14-07)
    - **Given** Hóa đơn `PAID` đã áp mã, `used_count = 41`
    - **When** Quản lý hoàn tiền (F5)
    - **Then** Hóa đơn `REFUNDED`; `used_count` vẫn 41 (hoàn tiền không trả lượt)
  - **AC-F14.5.1-08: Hóa đơn vừa bị thao tác khác cập nhật** (BR-F14-12)
    - **Given** Hóa đơn chờ tạm tính 3.000.000 đang hiện đã áp `HE2026`; người khác vừa gỡ mã khỏi hóa đơn này
    - **When** Lễ tân bấm "Gỡ mã"
    - **Then** API trả `409` (E4); giao diện hiện nguyên câu lỗi, tự tải lại hóa đơn và VietQR theo `total = 3.000.000`, ô nhập mã hiện lại

---

## 4. Quy tắc áp dụng chung

- **BR-F14-01:** Mã gồm chữ cái A–Z không dấu, chữ số và dấu gạch ngang, dài 3–50 ký tự. Khi tạo, bỏ khoảng trắng hai đầu và đổi sang chữ in hoa trước khi kiểm định dạng. Khi áp, kiểm giới hạn 50 ký tự trên chuỗi gốc, tính cả khoảng trắng, rồi mới bỏ khoảng trắng hai đầu và đổi sang chữ in hoa để tra mã. Mã duy nhất trên toàn hệ thống, kể cả mã đã ngừng (`promotions.code` UNIQUE). Không đổi mã sau khi tạo.
- **BR-F14-02:** Loại `PERCENT`: giá trị 1–100; mức giảm tối đa không bắt buộc, nếu có thì từ 1.000 đ. Loại `FIXED`: giá trị từ 1.000 đ, không có mức giảm tối đa (ERD `ck_promotions_percent_max_discount`). Giá trị hóa đơn tối thiểu không bắt buộc, nếu có thì từ 0. Số lượt tối đa không bắt buộc (rỗng = không giới hạn), nếu có thì từ 1. Thời điểm kết thúc sau thời điểm bắt đầu và sau hiện tại. Tiền là số nguyên VND.
- **BR-F14-03:** Số tiền giảm do server tính (S7), dựa trên **tạm tính** (`invoices.subtotal`, tổng `amount` các dòng trước giảm):
  - `PERCENT`: `floor(subtotal × value ÷ 100)`, rồi lấy nhỏ hơn giữa kết quả và `max_discount` (nếu có).
  - `FIXED`: `value`.
  - Sau cùng lấy nhỏ hơn giữa kết quả và `subtotal`, để `total ≥ 0`.
  - Request không có trường số tiền; trường lạ bị bỏ qua.
- **BR-F14-04:** Điều kiện áp mã, kiểm theo thứ tự (thông báo ở UC-F14.4 E5):
  - **a. Hóa đơn:** ở `PENDING`; nếu là hóa đơn `MEMBER_PORTAL` thì chưa quá hạn (BR-F5-07); không có dòng `TRANSFER_FEE` (BR-F15-09); chưa có mã khác (bản chốt phạm vi dòng 129).
  - **b. Mã:** tồn tại; `status = ACTIVE`; `start_at ≤ thời điểm áp ≤ end_at`; `branch_id` rỗng hoặc bằng `invoices.branch_id`; `usage_limit` rỗng hoặc `used_count < usage_limit`; `min_amount` rỗng hoặc `subtotal ≥ min_amount`; số tiền giảm tính ra lớn hơn 0.
- **BR-F14-05:** Số tiền giảm của hóa đơn chia xuống các dòng theo tỷ lệ `amount` (ERD `invoice_items.discount_amount`): mỗi dòng nhận `floor(discount × amount ÷ subtotal)`. Phần lẻ còn lại chia lần lượt theo thứ tự `amount` giảm dần, bằng nhau thì dòng tạo trước (`id` nhỏ nhất): mỗi dòng nhận thêm tối đa phần còn trống của nó (`amount` trừ số đã nhận), còn thừa thì sang dòng kế tiếp (khớp hàm `Invoice.applyDiscount` của N2, PR #297; chốt 02/12). Tổng `discount_amount` các dòng bằng `invoices.discount`; mỗi dòng `0 ≤ discount_amount ≤ amount`. Việc ghi vào hóa đơn do hàm của N2 làm (mục 6).
- **BR-F14-06:** Số tiền giảm chỉ đổi khi hóa đơn còn `PENDING` (áp hoặc gỡ mã). Từ lúc hóa đơn `PAID`, `discount_amount` của các dòng không đổi nữa. Nhờ đó hoa hồng PT vẫn đúng công thức của bản chốt phạm vi dòng 120 và ERD `pt_sessions.commission_amount`: `commission_rate × (amount − discount_amount) ÷ total_sessions` của dòng gói PT, tức "giá gói PT sau giảm giá ÷ số buổi". F14 không sửa công thức này và không sửa mã F9.
- **BR-F14-07:** Lượt dùng (`used_count`) được **giữ lúc áp**: áp mã thì `+1` ngay, trong cùng giao dịch. Trả lại (`−1`) khi gỡ mã, hoặc khi hóa đơn chờ bị hủy (F5 hủy tay, F7 tự hủy quá hạn), trong cùng giao dịch với việc hủy. Thu tiền không đổi `used_count`. **Hoàn tiền không trả lượt.** Hóa đơn chờ tại quầy bị bỏ quên vẫn giữ lượt đến khi có người hủy (chốt 02/12).
- **BR-F14-08:** Số tiền giảm chốt vào hóa đơn lúc áp. Sau đó mã bị sửa, ngừng hay hết hạn đều không đổi hóa đơn đã áp, và thu tiền (F5) không kiểm lại mã (chốt 02/12).
- **BR-F14-09:** Phân quyền (S3):
  - Quản lý mã (UC-F14.1–3): `SUPER_ADMIN` mọi mã; `BRANCH_MANAGER` tạo mã cho chi nhánh mình (trường chi nhánh trong request bị bỏ qua), sửa, ngừng, mở lại mã chi nhánh mình; xem mã chi nhánh mình và mã toàn chuỗi; sửa mã toàn chuỗi trả `403`; mã chi nhánh khác trả `404`. Chỉ chủ chuỗi tạo mã toàn chuỗi.
  - Áp, gỡ mã (UC-F14.4–5): `RECEPTIONIST`, `BRANCH_MANAGER` trên hóa đơn chi nhánh mình, `SUPER_ADMIN` mọi hóa đơn (BR-F5-06). Hóa đơn ngoài phạm vi trả `404`.
  - `TRAINER`, `MEMBER`: `403` trên mọi API F14.
- **BR-F14-10:** Không xóa mã (quy tắc mã số 8); muốn dừng thì ngừng (`INACTIVE`), mở lại được. Sửa không đổi `code`, `branch_id`, `used_count`. Số lượt tối đa mới không nhỏ hơn `used_count`. Khi `used_count > 0`, không đổi `type`, `value`, `max_discount`, `min_amount` (mỗi mã một mức giảm để đối soát); vẫn sửa được thời điểm bắt đầu, kết thúc và số lượt tối đa. Muốn đổi mức giảm thì tạo mã mới (chốt 02/12). Khi sửa, quy tắc "thời điểm kết thúc phải sau hiện tại" (BR-F14-02) chỉ kiểm nếu thời điểm kết thúc bị đổi, để mã đã hết hạn vẫn sửa được số lượt.
- **BR-F14-11:** Ghi `audit_logs` qua `AuditLogService` (N3) trong cùng giao dịch (S9 nhóm "giá"; BR-F17-04 c, tên `action` theo BR-F17-08):
  - Tạo mã `CREATE`, sửa `UPDATE` (chỉ trường đã đổi, giá trị cũ và mới; đổi `value` thì kèm `type` để biết là tiền hay phần trăm), ngừng `DEACTIVATE`, mở lại `ACTIVATE`; `entity = promotions`, `branch_id` = chi nhánh của mã.
  - Áp mã `APPLY_PROMOTION`, gỡ mã `REMOVE_PROMOTION`; `entity = invoices`, `entity_id` = hóa đơn, giá trị gồm mã và số tiền giảm.
- **BR-F14-12:** Thao tác đồng thời (NF6): áp mã khóa dòng `promotions` (khóa bi quan) trước khi kiểm lượt, nên hai hóa đơn tranh lượt cuối chạy lần lượt và người sau nhận `422` hết lượt. Sửa mã dùng khóa lạc quan `promotions.version`; xung đột trả `409`. Hóa đơn dùng khóa lạc quan `invoices.version` (BR-F5-05).
- **BR-F14-13:** Tình trạng hiển thị của mã, tính lúc xem, theo thứ tự ưu tiên: `INACTIVE` → "Đã ngừng"; hiện tại trước `start_at` → "Chưa bắt đầu"; hiện tại sau `end_at` → "Hết hạn"; `used_count = usage_limit` → "Hết lượt"; còn lại "Đang chạy". Bộ lọc dùng mã `INACTIVE`, `SCHEDULED`, `EXPIRED`, `USED_UP`, `RUNNING`. Tìm theo một phần mã, không phân biệt hoa thường. Thời điểm hiển thị theo giờ Việt Nam.
- **BR-F14-14:** Mã chỉ áp lên hóa đơn đã lập ở `PENDING`, qua API áp mã riêng; request tạo hóa đơn (bán gói, POS) không có trường mã. Cách này dùng chung cho hóa đơn bán gói tại quầy, hóa đơn bán hàng và hóa đơn chờ do hội viên tạo ở F7 (lễ tân áp khi hội viên ra quầy). Hội viên không tự nhập mã (chốt 02/12).
- **BR-F14-15:** Hóa đơn đã áp mã hiện tên mã: API chi tiết hóa đơn (F5) trả `promotionCode`; hóa đơn PDF in dòng "Giảm giá (HE2026): 150.000 đ". Hóa đơn bị hủy vẫn hiện mã đã áp (chốt 02/12).
- **Phi chức năng:** NF1 – danh sách mã và áp mã phản hồi dưới 2 giây. S7 – số tiền giảm tính ở server.

---

## 5. Bảng dữ liệu liên quan

Nguồn: `erd-v2.dbml`, migration `V6_04`, `V6_05`, `V6_06`, `V8_03`. **Không có migration mới** (research R1).

### 5.1. Bảng và cột

#### `promotions` (V6_04)

| Tên cột | Kiểu dữ liệu | Ràng buộc | Ý nghĩa / Ghi chú | Dùng ở |
| --- | --- | --- | --- | --- |
| `id` | `bigint` | PK, Generated Always | | UC-F14.1–5 |
| `branch_id` | `bigint` | FK `branches.id` (V8_03) | Rỗng = toàn chuỗi. Quản lý tạo thì = chi nhánh của quản lý | UC-F14.1, 3, 4 |
| `code` | `varchar(50)` | NOT NULL, UNIQUE | Lưu chữ in hoa, `^[A-Z0-9-]{3,50}$` (kiểm ở service, BR-F14-01). Không sửa | UC-F14.1, 4 |
| `type` | `varchar(20)` | NOT NULL, CHECK IN (`PERCENT`,`FIXED`) | | UC-F14.1, 2 |
| `value` | `integer` | NOT NULL, CHECK `PERCENT` 1–100, `FIXED` ≥ 0 | Phần trăm, hoặc số tiền VND. Service đòi `FIXED` ≥ 1.000 (BR-F14-02) | UC-F14.1, 2, 4 |
| `max_discount` | `integer` | CHECK ≥ 0; CHECK `type = PERCENT OR max_discount IS NULL` | Mức giảm tối đa, VND. Service đòi ≥ 1.000 nếu có | UC-F14.1, 2, 4 |
| `min_amount` | `integer` | CHECK ≥ 0 | Tạm tính tối thiểu của hóa đơn, VND | UC-F14.1, 2, 4 |
| `start_at` | `timestamptz` | NOT NULL | Lưu UTC; nhập, hiển thị giờ Việt Nam | UC-F14.1, 2, 4 |
| `end_at` | `timestamptz` | NOT NULL, CHECK `end_at > start_at` | | UC-F14.1, 2, 4 |
| `usage_limit` | `integer` | CHECK rỗng hoặc > 0 | Rỗng = không giới hạn | UC-F14.1, 2, 4 |
| `used_count` | `integer` | NOT NULL, mặc định 0, CHECK `0 ≤ used_count ≤ usage_limit` | `+1` khi áp, `−1` khi gỡ hoặc hủy hóa đơn (BR-F14-07) | UC-F14.4, 5 |
| `status` | `varchar(20)` | NOT NULL, mặc định `ACTIVE`, CHECK IN (`ACTIVE`,`INACTIVE`) | Ngừng = `INACTIVE` | UC-F14.2 |
| `version` | `integer` | NOT NULL, mặc định 0 | Khóa lạc quan (`@Version`) khi sửa | UC-F14.2, 4 |
| `created_at`, `updated_at` | `timestamptz` | NOT NULL | UTC | |

Chỉ mục: ràng buộc `UNIQUE (code)`. Không thêm chỉ mục (vài chục mã mỗi chi nhánh).

#### Cột của bảng khác bị F14 đổi (qua hàm của N2)

| Bảng | Cột | F14 làm gì | Dùng ở |
| --- | --- | --- | --- |
| `invoices` | `promotion_id` | Gán khi áp; rỗng khi gỡ. Giữ nguyên khi hủy hóa đơn | UC-F14.4, 5 |
| `invoices` | `discount` | Số tiền giảm theo BR-F14-03; `0` khi gỡ | UC-F14.4, 5 |
| `invoices` | `total` | `subtotal − discount` (CHECK `ck_invoices_amounts`) | UC-F14.4, 5 |
| `invoices` | `version` | Khóa lạc quan; xung đột trả `409` | UC-F14.4, 5 |
| `invoice_items` | `discount_amount` | Chia theo BR-F14-05; `0` khi gỡ. CHECK `0 ≤ discount_amount ≤ amount` | UC-F14.4, 5 |
| `audit_logs` | `action`, `entity`, `entity_id`, `branch_id`, `old_value`, `new_value` | Ghi qua N3 (research R10) | UC-F14.1, 2, 4, 5 |

#### Cột chỉ đọc

| Bảng | Cột | Vì sao | Dùng ở |
| --- | --- | --- | --- |
| `invoices` | `status`, `source`, `branch_id`, `subtotal`, `created_at` | Điều kiện áp (BR-F14-04 a), hạn hóa đơn F7 | UC-F14.4 |
| `invoice_items` | `item_type`, `amount` | Từ chối `TRANSFER_FEE`; tỷ lệ chia | UC-F14.4 |
| `staff` | `branch_id` | Phạm vi chi nhánh | UC-F14.1–5 |
| `pt_sessions` | `commission_amount` | Không ghi; F9 đọc `amount − discount_amount` (research R11) | UC-F14.4 |

### 5.2. Chuyển trạng thái

**Mã (`promotions.status`):**

```
ACTIVE ──ngừng──▶ INACTIVE
INACTIVE ──mở lại──▶ ACTIVE
```

**Tình trạng hiển thị (tính lúc xem, BR-F14-13), theo thứ tự ưu tiên:**

```
status = INACTIVE                       → INACTIVE  "Đã ngừng"
now < start_at                          → SCHEDULED "Chưa bắt đầu"
now > end_at                            → EXPIRED   "Hết hạn"
usage_limit có giá trị và used_count = usage_limit → USED_UP "Hết lượt"
còn lại                                 → RUNNING   "Đang chạy"
```

**Mã trên hóa đơn và lượt dùng:**

```
Hóa đơn PENDING, chưa mã ──áp──▶ PENDING có mã (used_count + 1)
PENDING có mã ──gỡ──▶ PENDING chưa mã (used_count − 1)
PENDING có mã ──F5 hủy / F7 tự hủy──▶ CANCELLED, giữ promotion_id (used_count − 1)
PENDING có mã ──thu tiền──▶ PAID (used_count giữ nguyên; discount_amount không đổi nữa)
PAID có mã ──hoàn tiền──▶ REFUNDED (used_count giữ nguyên)
```

### 5.3. Cách tính và chia số tiền giảm

| Bước | Công thức | Ví dụ (tạm tính 2.000.000; 10%, tối đa 150.000) |
| --- | --- | --- |
| 1. Theo loại | `PERCENT`: `floor(subtotal × value ÷ 100)`; `FIXED`: `value` | 200.000 |
| 2. Trần | `PERCENT` có `max_discount`: `min(bước 1, max_discount)` | 150.000 |
| 3. Không vượt tạm tính | `min(bước 2, subtotal)` | 150.000 |
| 4. Chia dòng | mỗi dòng `floor(discount × amount ÷ subtotal)`; phần lẻ chia lần lượt theo `amount` giảm dần, bằng nhau thì `id` nhỏ nhất; mỗi dòng nhận thêm tối đa `amount` trừ số đã nhận, thừa thì sang dòng kế (PR #297) | một dòng: 150.000 |

Tính bằng `long` để tránh tràn (`subtotal × value` có thể vượt `int`).

### 5.4. Kiểm tra dữ liệu (validation)

| Trường | Quy tắc | Lỗi |
| --- | --- | --- |
| `code` (tạo) | Bắt buộc; sau khi `trim` và in hoa khớp `^[A-Z0-9-]{3,50}$` | 400 |
| `code` (áp) | Bắt buộc, tối đa 50 ký tự kể cả khoảng trắng | 400 |
| `type` | Bắt buộc, `PERCENT` hoặc `FIXED` | 400 |
| `value` | Bắt buộc, số nguyên; `PERCENT` 1–100, `FIXED` ≥ 1.000 | 400 nếu thiếu hoặc âm; 422 nếu ngoài khoảng |
| `maxDiscount` | Không bắt buộc; ≥ 1.000; chỉ với `PERCENT` | 400 nếu âm, 422 nếu vi phạm quy tắc còn lại |
| `minAmount` | Không bắt buộc; ≥ 0 | 400 nếu âm |
| `startAt`, `endAt` | Bắt buộc, ISO 8601 có múi giờ; `endAt > startAt`, `endAt > now` | 400 sai định dạng; 422 sai thứ tự |
| `usageLimit` | Không bắt buộc; ≥ 1; khi sửa ≥ `used_count` | 400 nếu âm, 422 nếu vi phạm quy tắc còn lại |
| `branchId` | Chỉ chủ chuỗi dùng; rỗng = toàn chuỗi; phải tồn tại và đang hoạt động | 400 nếu không dương, 422 nếu không tìm thấy chi nhánh phù hợp |
| `version` (sửa) | Bắt buộc, không âm | 400 nếu thiếu hoặc âm, 409 nếu khác phiên bản hiện tại |
| Trường số tiền giảm, tổng tiền trong request áp mã | Bỏ qua (không có trong DTO) | — |

---

## 6. Tích hợp với chức năng liên quan

- **N2 (S3-11, Thái Hùng Lân, gộp 03/12):** hàm ghi số tiền giảm vào hóa đơn `PENDING` (đặt `promotion_id`, `discount`, chia `discount_amount` theo BR-F14-05, tính lại `total`) và hàm gỡ. F14 không sửa `Invoice`, `InvoiceService` (kế hoạch Sprint 3 mục 7).
- **F5, F7 (Thái Hùng Lân):** khi hủy hóa đơn chờ (`InvoiceService.cancel`, tác vụ tự hủy của `PortalInvoiceService`) gọi hàm trả lượt của F14 (BR-F14-07).
- **N3 (S3-12, Bùi Trần Đức Việt):** `AuditLogService.record(...)`.
- **N1 (S3-10, Nguyễn Anh Tú):** route `/khuyen-mai`, mục menu "Khuyến mãi" (nhóm Vận hành) cho `BRANCH_MANAGER`, `SUPER_ADMIN`.
- **M-14b:** Dùng chung ô áp và gỡ mã ở ba màn hình nêu tại mục 1.
- **F5 (Thái Hùng Lân):** `InvoiceDetailDto` thêm `promotionCode`; `InvoicePdfRenderer` in mã cạnh dòng giảm giá (BR-F14-15).
- **F15 (Thái Hùng Lân):** dòng `TRANSFER_FEE` do N2 tạo; F14 chỉ đọc loại dòng để từ chối.
- **F9 (Nguyễn Trọng Việt), F16 (Lê Phước Minh Quân):** không đổi; đã dùng `amount − discount_amount`.
- **N4 (S3-13, Nguyễn Phú Trọng):** dữ liệu mẫu vài mã: đang chạy, hết hạn, hết lượt, đã ngừng, toàn chuỗi.

---

## 7. API

Mọi API có `Authorization: Bearer <access_token>`, lỗi trả `ProblemDetail` tiếng Việt.

Vai trò viết tắt: LT = Lễ tân, QL = Quản lý chi nhánh, CC = Chủ chuỗi.

| # | Phương thức và đường dẫn | Vai trò | UC |
| --- | --- | --- | --- |
| 1 | `POST /api/v1/promotions` | QL, CC | UC-F14.1 |
| 2 | `PUT /api/v1/promotions/{id}` | QL (mã chi nhánh mình), CC | UC-F14.2 |
| 3 | `PUT /api/v1/promotions/{id}/deactivate` | QL (mã chi nhánh mình), CC | UC-F14.2 |
| 4 | `PUT /api/v1/promotions/{id}/activate` | QL (mã chi nhánh mình), CC | UC-F14.2 |
| 5 | `GET /api/v1/promotions` | QL, CC | UC-F14.3 |
| 6 | `GET /api/v1/promotions/{id}` | QL, CC | UC-F14.2, 3 |
| 7 | `POST /api/v1/invoices/{invoiceId}/promotion` | LT, QL, CC | UC-F14.4 |
| 8 | `DELETE /api/v1/invoices/{invoiceId}/promotion` | LT, QL, CC | UC-F14.5 |
| — | `PUT /api/v1/invoices/{id}/cancel` (có sẵn, F5) | LT, QL, CC | UC-F14.5 A1 |

### 7.1. Tạo mã

`POST /api/v1/promotions`

```json
{
  "code": "he2026", "type": "PERCENT", "value": 10, "maxDiscount": 150000, "minAmount": 500000,
  "startAt": "2026-12-01T00:00:00+07:00", "endAt": "2026-12-31T23:59:00+07:00",
  "usageLimit": 100, "branchId": null
}
```

`branchId` chỉ có tác dụng với CC (rỗng = toàn chuỗi); QL gửi thì bị bỏ qua.

`201 Created`: `PromotionDto`

```json
{
  "id": 7, "code": "HE2026", "type": "PERCENT", "value": 10, "maxDiscount": 150000, "minAmount": 500000,
  "startAt": "2026-12-01T00:00:00+07:00", "endAt": "2026-12-31T23:59:00+07:00",
  "usageLimit": 100, "usedCount": 0, "remainingUses": 100,
  "branchId": 1, "branchName": "Chi nhánh Bách Khoa",
  "status": "ACTIVE", "displayStatus": "RUNNING", "version": 0,
  "createdAt": "2026-12-02T03:00:00Z", "updatedAt": "2026-12-02T03:00:00Z"
}
```

`remainingUses` rỗng khi `usageLimit` rỗng. `displayStatus` theo BR-F14-13.

Lỗi: `400` (E1), `401`, `403` (E2), `409` mã đã tồn tại (E4), `422` (E5, xem spec UC-F14.1).

### 7.2. Sửa mã

`PUT /api/v1/promotions/{id}`

```json
{
  "type": "PERCENT", "value": 10, "maxDiscount": 150000, "minAmount": 500000,
  "startAt": "2026-12-01T00:00:00+07:00", "endAt": "2027-01-15T23:59:00+07:00",
  "usageLimit": 150, "version": 3
}
```

Gửi đủ các trường sửa được (thay toàn bộ). Không có `code`, `branchId`, `usedCount`, `status`.

`200 OK`: `PromotionDto` sau khi sửa.

Lỗi: `400`; `403` QL sửa mã toàn chuỗi; `404` mã không có hoặc của chi nhánh khác; `409` `version` cũ; `422` (E5, xem spec UC-F14.2).

### 7.3 và 7.4. Ngừng và mở lại mã

`PUT /api/v1/promotions/{id}/deactivate`, `PUT /api/v1/promotions/{id}/activate` – không có body.

`200 OK`: `PromotionDto` với `status` mới.

Lỗi: `403`, `404` như mục 7.2; `422` *"Mã khuyến mãi đã ở trạng thái này."*

### 7.5. Danh sách mã

`GET /api/v1/promotions?status=RUNNING&q=he&branchId=1&page=0&size=20`

- `status` (không bắt buộc): `RUNNING`, `SCHEDULED`, `EXPIRED`, `USED_UP`, `INACTIVE`.
- `q` (không bắt buộc): một phần mã, không phân biệt hoa thường.
- `branchId` (chỉ CC): lọc theo chi nhánh; QL gửi thì bị bỏ qua.
- `size` 1–100, mặc định 20.

`200 OK`: `PageResponse<PromotionDto>`, sắp `createdAt` giảm dần. QL thấy mã chi nhánh mình và mã toàn chuỗi; CC thấy mọi mã.

Lỗi: `400` `status` sai; `401`; `403`.

### 7.6. Xem một mã

`GET /api/v1/promotions/{id}` → `200 OK`: `PromotionDto`. Lỗi: `403`; `404` mã không có hoặc của chi nhánh khác.

### 7.7. Áp mã vào hóa đơn chờ

`POST /api/v1/invoices/{invoiceId}/promotion`

```json
{ "code": " he2026 " }
```

`200 OK`: `InvoiceDiscountDto`

```json
{
  "invoiceId": 88, "invoiceCode": "HD000088", "status": "PENDING",
  "promotionId": 7, "promotionCode": "HE2026",
  "subtotal": 2000000, "discount": 150000, "total": 1850000,
  "items": [
    { "id": 120, "itemType": "PACKAGE", "description": "Gói PT 10 buổi", "amount": 2000000, "discountAmount": 150000 }
  ]
}
```

Lỗi: `400` mã rỗng hoặc quá 50 ký tự kể cả khoảng trắng; `401`; `403` HLV, hội viên; `404` hóa đơn không có hoặc ngoài chi nhánh; `409` hóa đơn vừa bị người khác cập nhật; `422` (E5, mỗi trường hợp một câu, xem spec UC-F14.4).

### 7.8. Gỡ mã

`DELETE /api/v1/invoices/{invoiceId}/promotion` – không có body.

`200 OK`: `InvoiceDiscountDto` với `promotionId`, `promotionCode` rỗng, `discount = 0`, `total = subtotal`, mọi `discountAmount = 0`.

Lỗi: `401`; `403`; `404`; `409`; `422` *"Chỉ gỡ mã khỏi hóa đơn đang chờ thanh toán."* hoặc *"Hóa đơn chưa áp mã khuyến mãi."*

### 7.9. Thay đổi ở API có sẵn (Hùng Lân)

- `PUT /api/v1/invoices/{id}/cancel` (F5) và tác vụ tự hủy hóa đơn F7: không đổi đầu ra; hóa đơn có mã thì `promotions.used_count` giảm 1 trong cùng giao dịch (research R4).
- `GET /api/v1/invoices/{id}` (F5): `InvoiceDetailDto` đã có `discount` và `discountAmount` từng dòng; **thêm** `promotionCode` (rỗng nếu chưa áp) để M-14b biết hóa đơn đang có mã nào khi mở lại trang (BR-F14-15).
- `GET /api/v1/invoices/{id}/pdf` (F5): dòng tổng in "Giảm giá (HE2026): 150.000 đ" khi có mã (BR-F14-15).

### 7.10. Hàm nội bộ (không phải API)

```java
// vn.edu.hust.nhom6.gym.feature.promotion.service.PromotionUsageService – Gia Bảo
@Transactional(propagation = Propagation.MANDATORY)
public void release(Long promotionId)   // InvoiceService.cancel, PortalInvoiceService.cancelIfPending gọi khi promotionId != null

// vn.edu.hust.nhom6.gym.feature.invoice.entity.Invoice – Hùng Lân (N2)
public void applyDiscount(Long promotionId, int discount)  // chia discount_amount theo BR-F14-05
public void clearDiscount()
```

---

## 8. Quyết định và giả định

### 8.1. Làm rõ yêu cầu (Clarifications)

#### Session 2026-12-02

- Q: Lễ tân áp mã vào lúc nào? → A: Áp lên hóa đơn chờ đã lập (mọi nguồn, kể cả hóa đơn chờ F7), có gỡ mã; request tạo hóa đơn không nhận mã (BR-F14-14).
- Q: Lượt dùng đếm lúc nào? → A: Giữ lượt lúc áp; trả lại khi gỡ mã hoặc hóa đơn chờ bị hủy; hoàn tiền không trả (BR-F14-07).
- Q: Mã hết hạn hoặc bị ngừng sau khi đã áp thì lúc thu tiền thế nào? → A: Giữ số tiền đã giảm, F5 không kiểm lại (BR-F14-08).
- Q: Ai gắn ô M-14b vào trang chi tiết hóa đơn `/hoa-don/{id}` (nơi thu tiền hóa đơn chờ F7)? → A: Nguyễn Anh Tú gắn trong S3-39, Thái Hùng Lân duyệt thêm (mục 6).
- Q: Có hiện mã đã áp trên hóa đơn không? → A: Có: API chi tiết hóa đơn trả `promotionCode`, PDF in "Giảm giá (HE2026)" (BR-F14-15).
- Q: Có sửa loại và mức giảm của mã đã có lượt dùng không? → A: Không. Khi `used_count > 0` thì khóa `type`, `value`, `max_discount`, `min_amount`; vẫn gia hạn, đổi số lượt, ngừng được (BR-F14-10).

### 8.2. Các quyết định đã xác nhận

1. Mã áp cho cả hóa đơn (mọi dòng gói, sản phẩm). ERD không có cột giới hạn mã theo gói hay sản phẩm.
2. Thời điểm bắt đầu, kết thúc nhập theo giờ Việt Nam, lưu UTC; mã dùng được ở cả hai mốc (`start_at ≤ thời điểm áp ≤ end_at`).
3. Mã của chi nhánh khác có thông báo riêng, dù lộ việc mã đó tồn tại. Lý do: lễ tân biết ngay mã sai chỗ, không tưởng gõ nhầm.
4. Áp, gỡ mã ghi nhật ký (BR-F14-11), vì làm đổi số tiền phải thu và hóa đơn không có cột "người áp mã".
5. Cách chia phần lẻ ở BR-F14-05: đã khớp với mã N2 (PR #297, Thái Hùng Lân) ngày 02/12; không còn là giả định.
