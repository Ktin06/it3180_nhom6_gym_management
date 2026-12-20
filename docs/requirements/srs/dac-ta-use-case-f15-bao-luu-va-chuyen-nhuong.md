# Đặc tả Use Case – F15: Bảo lưu và chuyển nhượng gói

> Ghép từ specs/015-f15-bao-luu-va-chuyen-nhuong/ (spec.md, data-model.md, contracts/api.md) ngày 10/12/2026 (S3-06). Từ ngày này file này là bản chuẩn.
> Ghi chú "research Rn" trỏ tới lý do chọn thiết kế trong [research.md](../../../specs/015-f15-bao-luu-va-chuyen-nhuong/research.md), không ghép vào SRS.

- **Mã chức năng:** F15
- **Version:** v3 (Mục tiêu)
- **Người biên soạn:** Thái Hùng Lân (nháp do trưởng nhóm lập bằng Spec Kit, 01/12/2026)
- **Người duyệt chéo:** Bùi Trần Đức Việt
- **Tài liệu chuẩn tham chiếu:**
  - [Bản chốt phạm vi](../ban-chot-pham-vi.md) – mục Gói tập (dòng 88–89), Thanh toán (dòng 128, 131)
  - [ERD v2 (`erd-v2.dbml`)](../../design/erd/erd-v2.dbml) – `memberships`, `membership_freezes`, `membership_transfers`, `invoices`, `invoice_items`, `system_configs`
  - [Thiết kế dữ liệu](../../design/erd/thiet-ke-du-lieu.md) – ràng buộc "Không bảo lưu, chuyển nhượng gói hết buổi", "Bảo lưu dời gói nối tiếp", "Chuyển nhượng chỉ hoàn tất khi đã thu phí"
  - [Quy tắc mã nguồn](../../guides/quy-tac-ma-nguon.md)
  - [ADR 0005](../../decisions/0005-erd-v2.md) mục 15, 31; [ADR 0012](../../decisions/0012-quy-uoc-ma-truy-vet.md)
  - Liên quan: [F3](dac-ta-use-case-f3-goi-tap-va-gia-han.md) (BR-F3-10, BR-F3-11), [F4](dac-ta-use-case-f4-check-in-tai-quay.md) (E5 gói `FROZEN`), [F5](dac-ta-use-case-f5-thanh-toan-tai-quay.md) (UC-F5.2 thu tiền, UC-F5.3 A1 hủy hóa đơn chờ)

---

## 1. Tổng quan chức năng

Phòng tập không hoàn tiền khi hội viên đổi ý (BR-F5-14). Thay vào đó, hội viên có hai cách giữ quyền lợi của gói đã mua:

- **Bảo lưu:** tạm dừng gói trong một khoảng ngày. Gói được cộng thêm đúng số ngày đó vào ngày hết hạn. Cần quản lý chi nhánh duyệt.
- **Chuyển nhượng:** chuyển phần còn lại của gói cho một hội viên khác, có thu phí bằng hóa đơn. Người nhận có gói mới giữ nguyên ngày hết hạn và số buổi còn lại.

**Vai trò:**

| Vai trò | Được làm |
| --- | --- |
| Lễ tân | Tạo yêu cầu bảo lưu; hủy yêu cầu bảo lưu đang chờ; tạo yêu cầu chuyển nhượng và hóa đơn phí; thu phí qua F5 |
| Quản lý chi nhánh | Mọi việc của lễ tân; duyệt, từ chối yêu cầu bảo lưu; kết thúc bảo lưu sớm |
| Chủ chuỗi | Xem yêu cầu mọi chi nhánh; duyệt, từ chối, kết thúc bảo lưu sớm. **Không** tạo yêu cầu bảo lưu, không tạo chuyển nhượng, không thu phí, vì đó là việc tại quầy và chủ chuỗi không có hồ sơ nhân viên (BR-F18-05; trưởng nhóm chốt lại 02/12) |
| Hội viên | Không thao tác trong F15. Bản chốt phạm vi (vai trò Hội viên) không có quyền gửi yêu cầu bảo lưu hay chuyển nhượng, nên màn M-15 **không có phần cho hội viên** |

**Ngoài phạm vi:** hoàn tiền (F5, UC-F5.5); thanh toán online; hội viên tự gửi yêu cầu từ cổng hội viên.

---

## 2. Danh sách Use Case

| Mã UC | Tên Use Case | Tác nhân chính | Mức ưu tiên | Sprint thực hiện |
| --- | --- | --- | --- | --- |
| **UC-F15.1** | Tạo yêu cầu bảo lưu gói | Lễ tân, Quản lý | Cao | Sprint 3 |
| **UC-F15.2** | Duyệt hoặc từ chối yêu cầu bảo lưu | Quản lý chi nhánh, Chủ chuỗi | Cao | Sprint 3 |
| **UC-F15.3** | Hủy yêu cầu bảo lưu, kết thúc bảo lưu sớm | Lễ tân (hủy yêu cầu chờ), Quản lý, Chủ chuỗi | Trung bình | Sprint 3 |
| **UC-F15.4** | Tạo yêu cầu chuyển nhượng và hóa đơn phí | Lễ tân, Quản lý | Cao | Sprint 3 |
| **UC-F15.5** | Hoàn tất hoặc hủy chuyển nhượng theo hóa đơn phí | Hệ thống (do F5 kích hoạt) | Cao | Sprint 3 |
| **UC-F15.6** | Xem danh sách yêu cầu bảo lưu, chuyển nhượng | Lễ tân, Quản lý, Chủ chuỗi | Trung bình | Sprint 3 |

---

## 3. Đặc tả chi tiết từng Use Case

### 3.1. UC-F15.1: Tạo yêu cầu bảo lưu gói

- **Mã UC:** UC-F15.1
- **Tác nhân chính:** Lễ tân, Quản lý chi nhánh
- **Mô tả ngắn gọn:** Nhân viên nhập khoảng ngày bảo lưu cho một gói đang dùng của hội viên. Hệ thống kiểm điều kiện rồi lưu yêu cầu ở trạng thái chờ duyệt.

#### A. Tiền điều kiện
- Nhân viên đã đăng nhập. Gói thuộc phạm vi chi nhánh của nhân viên (BR-F15-12).

#### B. Hậu điều kiện
- **Thành công:** thêm một dòng `membership_freezes` với `status = PENDING`, `requested_by` = người tạo. Gói chưa đổi gì.
- **Thất bại:** không có dòng mới.

#### C. Luồng sự kiện chính
1. Nhân viên mở màn M-15, tìm hội viên, chọn gói, nhập `fromDate`, `toDate` và lý do (không bắt buộc).
2. Hệ thống kiểm định dạng (E1) và quyền (E2).
3. Hệ thống kiểm gói tồn tại (E3) và các quy tắc BR-F15-01, BR-F15-02, BR-F15-03, BR-F15-05 (E5).
4. Hệ thống lưu yêu cầu `PENDING` và trả `201 Created`.

#### D. Luồng thay thế và ngoại lệ
- **E1 – 400:** thiếu `membershipId`, `fromDate`, `toDate`; sai định dạng ngày; lý do dài quá 500 ký tự.
- **E2 – 401/403:** chưa đăng nhập (401); vai trò không phải Lễ tân, Quản lý (403), kể cả chủ chuỗi.
- **E3 – 404:** gói không tồn tại hoặc ngoài phạm vi chi nhánh: *"Gói tập không tồn tại trên hệ thống."*
- **E4 – 409:** gói đã có một yêu cầu bảo lưu `PENDING`: *"Gói tập đang có yêu cầu bảo lưu chờ duyệt."*
- **E5 – 422:** vi phạm quy tắc. Mỗi trường hợp một thông báo:
  - Gói không ở `ACTIVE` (BR-F15-01): *"Chỉ bảo lưu được gói đang sử dụng."*
  - Gói SESSION, PT hết buổi (BR-F15-01): *"Gói tập đã hết buổi, không thể bảo lưu."*
  - Gói đang có yêu cầu chuyển nhượng chờ thanh toán (BR-F15-01): *"Gói tập đang có yêu cầu chuyển nhượng chờ thanh toán."*
  - Số ngày ngoài khoảng (BR-F15-02): *"Mỗi lần bảo lưu từ {FREEZE_MIN_DAYS} đến {FREEZE_MAX_DAYS} ngày."*
  - `fromDate` trước hôm nay hoặc sau `end_date` (BR-F15-02): *"Ngày bắt đầu bảo lưu phải từ hôm nay đến ngày hết hạn của gói."*
  - Đã bảo lưu đủ số lần (BR-F15-03): *"Gói tập đã bảo lưu tối đa {FREEZE_MAX_TIMES} lần."*
  - Còn bảo lưu đã duyệt chưa kết thúc (BR-F15-03): *"Gói tập đang có kỳ bảo lưu chưa kết thúc."*
  - Có lịch đã đặt trong khoảng bảo lưu (BR-F15-05): *"Hội viên còn lịch lớp hoặc buổi PT đã đặt trong thời gian bảo lưu. Vui lòng hủy lịch trước."*

#### E. Quy tắc nghiệp vụ liên quan
- BR-F15-01, BR-F15-02, BR-F15-03, BR-F15-05, BR-F15-12 (mục 4).

#### G. Thiết kế giao diện và API liên quan

- API liên quan: `POST /api/v1/membership-freezes` (chi tiết xem mục 7).

#### H. User story và tiêu chí chấp nhận

##### US-F15.1.1: Lễ tân tạo yêu cầu bảo lưu cho hội viên
- **User story:** Là **lễ tân**, tôi muốn **gửi yêu cầu bảo lưu gói cho hội viên**, để **hội viên tạm nghỉ mà không mất ngày đã mua**.
- **BR liên quan:** BR-F15-01, BR-F15-02, BR-F15-03, BR-F15-05, BR-F15-12
- **Version / Sprint:** v3 / Sprint 3
- **Issue:** Không có issue riêng (ADR 0015)
- **Tiêu chí chấp nhận:**
  - **AC-F15.1.1-01: Tạo yêu cầu hợp lệ** (BR-F15-02)
    - **Given** Gói TIME `ACTIVE` của chi nhánh lễ tân, `end_date` còn 60 ngày, `freeze_count = 0`, không có lịch đặt
    - **When** Lễ tân gửi bảo lưu từ hôm nay đến hôm nay + 14 ngày (15 ngày)
    - **Then** Trả `201`, có dòng `membership_freezes` `PENDING`, `requested_by` = lễ tân; `memberships` không đổi
    - **And** Nếu gửi số lẻ như `100.5` hoặc `-0.9` cho `membershipId`, API trả `400` kèm tên trường và không lưu thay đổi.
  - **AC-F15.1.1-02: Số ngày ở biên** (BR-F15-02)
    - **Given** `FREEZE_MIN_DAYS = 7`, `FREEZE_MAX_DAYS = 30`
    - **When** Gửi khoảng 7 ngày, 30 ngày, 6 ngày, 31 ngày
    - **Then** 7 và 30 ngày trả `201`; 6 và 31 ngày trả `422`
  - **AC-F15.1.1-03: Gói hết buổi bị từ chối** (BR-F15-01)
    - **Given** Gói SESSION `ACTIVE` có `remaining_sessions = 0`
    - **When** Lễ tân gửi bảo lưu
    - **Then** Trả `422` *"Gói tập đã hết buổi, không thể bảo lưu."*
  - **AC-F15.1.1-04: Gói không đang dùng bị từ chối** (BR-F15-01)
    - **Given** Gói ở `UPCOMING`, `FROZEN`, `EXPIRED`, `TRANSFERRED` hoặc `PENDING`
    - **When** Lễ tân gửi bảo lưu
    - **Then** Trả `422` *"Chỉ bảo lưu được gói đang sử dụng."*
  - **AC-F15.1.1-05: Đã bảo lưu đủ số lần** (BR-F15-03)
    - **Given** `FREEZE_MAX_TIMES = 2`, gói có `freeze_count = 2`
    - **When** Lễ tân gửi bảo lưu
    - **Then** Trả `422`
  - **AC-F15.1.1-06: Đã có yêu cầu chờ** (BR-F15-03)
    - **Given** Gói đã có một yêu cầu `PENDING`
    - **When** Lễ tân gửi thêm một yêu cầu
    - **Then** Trả `409`
  - **AC-F15.1.1-07: Còn lịch đặt trong khoảng bảo lưu** (BR-F15-05)
    - **Given** Hội viên có `class_bookings` `BOOKED` hoặc `pt_sessions` `BOOKED` của gói này rơi vào khoảng bảo lưu
    - **When** Lễ tân gửi bảo lưu
    - **Then** Trả `422`, không tạo yêu cầu
  - **AC-F15.1.1-08: Ngày bắt đầu sai** (BR-F15-02)
    - **Given** Gói `ACTIVE` có `end_date` = 31/12
    - **When** `fromDate` là hôm qua, hoặc `fromDate` = 01/01 năm sau
    - **Then** Trả `422`
  - **AC-F15.1.1-09: Phân quyền** (BR-F15-12)
    - **Given** Gói thuộc chi nhánh khác; hoặc người gọi là hội viên, huấn luyện viên, chủ chuỗi; hoặc không có token
    - **When** Gửi yêu cầu
    - **Then** Lần lượt trả `404`, `403` (hội viên, huấn luyện viên, chủ chuỗi), `401`

  - **AC-F15.1.1-10: Còn bảo lưu đã duyệt chưa kết thúc** (BR-F15-03)
    - **Given** Gói có yêu cầu `APPROVED` từ 10/12 đến 24/12; hôm nay 05/12 (hoặc 15/12)
    - **When** Lễ tân gửi thêm một yêu cầu bảo lưu
    - **Then** Trả `422` *"Gói tập đang có kỳ bảo lưu chưa kết thúc."*; ngày 25/12 trở đi thì gửi được
  - **AC-F15.1.1-11: Chặn bảo lưu khi gói đang chờ chuyển nhượng** (BR-F15-01)
    - **Given** Gói `ACTIVE` đang có một yêu cầu chuyển nhượng `PENDING`
    - **When** Nhân viên tạo yêu cầu bảo lưu mới (hoặc quản lý/chủ chuỗi duyệt yêu cầu bảo lưu `PENDING`) cho gói này
    - **Then** Trả `422` *"Gói tập đang có yêu cầu chuyển nhượng chờ thanh toán."*; không tạo/duyệt yêu cầu bảo lưu
---

### 3.2. UC-F15.2: Duyệt hoặc từ chối yêu cầu bảo lưu

- **Mã UC:** UC-F15.2
- **Tác nhân chính:** Quản lý chi nhánh, Chủ chuỗi
- **Tác nhân phụ:** Tác vụ nền 00:00 giờ Việt Nam (đổi `ACTIVE` ↔ `FROZEN` đúng ngày)
- **Mô tả ngắn gọn:** Quản lý duyệt thì gói được cộng ngày hết hạn và sẽ chuyển `FROZEN` trong khoảng bảo lưu. Từ chối thì gói giữ nguyên.

#### A. Tiền điều kiện
- Yêu cầu đang `PENDING` và thuộc chi nhánh của quản lý.

#### B. Hậu điều kiện
- **Duyệt:** `membership_freezes.status = APPROVED`, `approved_by`, `decided_at`. Trên gói: `end_date += N` (N = `to_date − from_date + 1`), `freeze_count += 1`. Gói `UPCOMING` cùng loại, cùng phạm vi chi nhánh nối tiếp phía sau: `start_date += N`, `end_date += N`. Nếu `from_date` = hôm nay thì gói chuyển `FROZEN` ngay. Tất cả trong một giao dịch. Ghi nhật ký hoạt động (BR-F15-13).
- **Từ chối:** `status = REJECTED`, `approved_by` (người quyết định), `decided_at`. Gói không đổi.

#### C. Luồng sự kiện chính
1. Quản lý mở danh sách yêu cầu chờ, chọn một yêu cầu, bấm "Duyệt".
2. Hệ thống kiểm quyền (E2), yêu cầu tồn tại (E3) và còn `PENDING` (E4).
3. Hệ thống **kiểm lại** BR-F15-01, BR-F15-02 (ngày bắt đầu chưa qua), BR-F15-03, BR-F15-05 (E5), vì điều kiện có thể đã đổi từ lúc tạo.
4. Hệ thống cập nhật gói, gói nối tiếp và yêu cầu như mục B (BR-F15-04).
5. Trả `200` kèm `end_date` mới của gói.

#### D. Luồng thay thế và ngoại lệ
- **A1 – Từ chối:** tại bước 1 quản lý bấm "Từ chối". Hệ thống bỏ qua bước 3, ghi `REJECTED`, trả `200`.
- **A2 – Tác vụ nền đổi trạng thái:** lúc 00:00 giờ Việt Nam và khi máy chủ khởi động, hệ thống:
  - Chuyển gói `ACTIVE` sang `FROZEN` nếu có yêu cầu `APPROVED` với `from_date ≤ hôm nay ≤ to_date`.
  - Chuyển gói `FROZEN` về `ACTIVE` nếu yêu cầu `APPROVED` gần nhất có `to_date < hôm nay`.
  - Chạy **trước** tác vụ chuyển `EXPIRED` của F3; chạy lại không đổi thêm.
- **E2 – 401/403:** lễ tân bấm duyệt hoặc từ chối trả `403`.
- **E3 – 404:** yêu cầu không tồn tại (*"Yêu cầu bảo lưu không tồn tại trên hệ thống."*) hoặc gói ngoài phạm vi chi nhánh (*"Gói tập không tồn tại trên hệ thống."*).
- **E4 – 409:** yêu cầu không còn `PENDING` (đã duyệt, từ chối, hủy), hoặc hai quản lý duyệt cùng lúc (khóa lạc quan `memberships.version`): *"Yêu cầu bảo lưu đã được xử lý."*
- **E5 – 422:** kiểm lại ở bước 3 không đạt, cùng thông báo như UC-F15.1 E5. Yêu cầu vẫn `PENDING` để quản lý từ chối.

#### E. Quy tắc nghiệp vụ liên quan
- BR-F15-01 đến BR-F15-05, BR-F15-12, BR-F15-13, BR-F15-14.

#### G. Thiết kế giao diện và API liên quan

- API liên quan: `POST /api/v1/membership-freezes/{id}/approve`, `POST /api/v1/membership-freezes/{id}/reject` (A1) (chi tiết xem mục 7).

#### H. User story và tiêu chí chấp nhận

##### US-F15.2.1: Quản lý duyệt hoặc từ chối bảo lưu
- **User story:** Là **quản lý chi nhánh**, tôi muốn **duyệt hoặc từ chối yêu cầu bảo lưu**, để **kiểm soát việc kéo dài gói tập**.
- **BR liên quan:** BR-F15-01 đến BR-F15-05, BR-F15-12, BR-F15-13
- **Version / Sprint:** v3 / Sprint 3
- **Tiêu chí chấp nhận:**
  - **AC-F15.2.1-01: Duyệt cộng ngày hết hạn** (BR-F15-04)
    - **Given** Gói TIME `ACTIVE`, `end_date` = 31/12, `freeze_count = 0`; yêu cầu `PENDING` 15 ngày bắt đầu từ ngày mai
    - **When** Quản lý duyệt
    - **Then** Trả `200`; `end_date` = 15/01 năm sau; `freeze_count = 1`; gói vẫn `ACTIVE`; yêu cầu `APPROVED`, có `approved_by`, `decided_at`
  - **AC-F15.2.1-02: Dời gói nối tiếp** (BR-F15-04)
    - **Given** Như AC-01, thêm gói TIME `UPCOMING` cùng phạm vi chi nhánh, `start_date` = 01/01, `end_date` = 30/01
    - **When** Quản lý duyệt
    - **Then** Gói nối tiếp có `start_date` = 16/01, `end_date` = 14/02, trong cùng giao dịch
  - **AC-F15.2.1-03: Bảo lưu bắt đầu hôm nay thì FROZEN ngay** (BR-F15-04)
    - **Given** Yêu cầu có `from_date` = hôm nay
    - **When** Quản lý duyệt
    - **Then** Gói chuyển `FROZEN`; check-in của hội viên bị từ chối theo F4 E5
  - **AC-F15.2.1-04: Tác vụ nền đổi trạng thái đúng ngày** (BR-F15-04)
    - **Given** Yêu cầu `APPROVED` từ 10/12 đến 24/12
    - **When** Tác vụ chạy ngày 10/12, rồi ngày 25/12
    - **Then** Ngày 10/12 gói thành `FROZEN`; ngày 25/12 gói về `ACTIVE`; chạy lại cùng ngày không đổi thêm
  - **AC-F15.2.1-05: Kiểm lại lúc duyệt** (BR-F15-01)
    - **Given** Gói SESSION có yêu cầu `PENDING`, sau đó hội viên dùng hết buổi (`remaining_sessions = 0`)
    - **When** Quản lý duyệt
    - **Then** Trả `422`; gói và yêu cầu không đổi
  - **AC-F15.2.1-06: Từ chối** (BR-F15-12)
    - **Given** Yêu cầu `PENDING`
    - **When** Quản lý từ chối
    - **Then** Trả `200`; yêu cầu `REJECTED`; gói không đổi; `freeze_count` không tăng
  - **AC-F15.2.1-07: Không duyệt hai lần** (BR-F15-04)
    - **Given** Yêu cầu đã `APPROVED`; hoặc hai quản lý duyệt cùng lúc
    - **When** Duyệt lần nữa
    - **Then** Trả `409`; `end_date` chỉ được cộng một lần
  - **AC-F15.2.1-08: Lễ tân không được duyệt** (BR-F15-12)
    - **Given** Người gọi là lễ tân
    - **When** Gọi API duyệt hoặc từ chối
    - **Then** Trả `403`
  - **AC-F15.2.1-09: Ghi nhật ký** (BR-F15-13)
    - **Given** Quản lý duyệt hoặc từ chối thành công
    - **When** Xem nhật ký hoạt động (F17)
    - **Then** Có dòng ghi người làm, thời điểm, `end_date` cũ và mới của gói
  - **AC-F15.2.1-10: Không đặt lịch mới trong kỳ bảo lưu đã duyệt** (BR-F15-14)
    - **Given** Gói TIME `ACTIVE` có bảo lưu `APPROVED` từ 10/12 đến 24/12; hôm nay 05/12
    - **When** Hội viên đặt lớp ngày 12/12 (F8), hoặc đặt buổi PT ngày 12/12 với gói PT đang có kỳ bảo lưu (F9)
    - **Then** Trả `422`; đặt lớp ngày 25/12 thì được
  - **AC-F15.2.1-11: Gói SESSION hết buổi trước kỳ bảo lưu không bị đóng băng và không dời ngược gói nối tiếp** (BR-F15-04, BR-F15-06)
    - **Given** Gói SESSION `ACTIVE` đã có bảo lưu `APPROVED` và một gói SESSION `UPCOMING` nối tiếp; hội viên tập hết buổi (`remaining_sessions = 0`) trước ngày bảo lưu nên gói nối tiếp đã được kéo về ngày mai
    - **When** (a) Tác vụ nền chạy vào ngày `from_date` của kỳ bảo lưu; hoặc (b) Quản lý bấm "Kết thúc bảo lưu" trên gói SESSION đã còn `0` buổi
    - **Then** (a) Tác vụ nền bỏ qua không đóng băng gói SESSION còn `0` buổi, để gói cũ chuyển `EXPIRED` và gói nối tiếp lên `ACTIVE`; (b) Kết thúc bảo lưu không dời ngược ngày của gói nối tiếp (`start_date` và số ngày hiệu lực giữ nguyên)

---

### 3.3. UC-F15.3: Hủy yêu cầu bảo lưu, kết thúc bảo lưu sớm

- **Mã UC:** UC-F15.3
- **Tác nhân chính:** Lễ tân (chỉ yêu cầu `PENDING`), Quản lý chi nhánh, Chủ chuỗi
- **Mô tả ngắn gọn:** Hủy một yêu cầu chưa duyệt, hoặc cho hội viên tập lại trước ngày hết bảo lưu. Đây là thao tác mà thông báo F4 E5 hướng dẫn: *"liên hệ quản lý để hủy bảo lưu sớm"*.

#### A. Tiền điều kiện
- Yêu cầu `PENDING`, hoặc `APPROVED` mà `to_date ≥ hôm nay`.

#### B. Hậu điều kiện
- **Hủy yêu cầu `PENDING`:** `status = CANCELLED`. Gói không đổi.
- **Kết thúc sớm yêu cầu `APPROVED`:** xem BR-F15-06 (chưa bắt đầu hoặc bắt đầu hôm nay thì `CANCELLED`; đang giữa kỳ thì sửa `to_date`). Gói về `ACTIVE`, `end_date` bớt số ngày bảo lưu chưa dùng, gói nối tiếp dời ngược lại đúng số ngày đó (trừ trường hợp gói đang bảo lưu là gói `SESSION` đã hết buổi `remaining_sessions = 0` thì giữ nguyên ngày của gói nối tiếp). Ghi nhật ký (BR-F15-13).

#### C. Luồng sự kiện chính
1. Nhân viên chọn yêu cầu, bấm "Hủy" (yêu cầu chờ) hoặc "Kết thúc bảo lưu" (yêu cầu đã duyệt).
2. Hệ thống kiểm quyền (E2): lễ tân chỉ hủy được yêu cầu `PENDING`.
3. Hệ thống cập nhật như mục B trong một giao dịch, trả `200`.

#### D. Luồng thay thế và ngoại lệ
- **E2 – 403:** lễ tân kết thúc sớm yêu cầu `APPROVED`.
- **E3 – 404:** yêu cầu không tồn tại (*"Yêu cầu bảo lưu không tồn tại trên hệ thống."*) hoặc gói ngoài phạm vi chi nhánh (*"Gói tập không tồn tại trên hệ thống."*).
- **E4 – 409:** yêu cầu đã `REJECTED`, `CANCELLED` (*"Yêu cầu bảo lưu đã được xử lý."*), hoặc `APPROVED` đã qua `to_date` (*"Kỳ bảo lưu đã kết thúc."*), hoặc gói đã hết hạn / không còn ở trạng thái `ACTIVE`, `FROZEN` (*"Gói tập đã hết hạn hoặc không còn hiệu lực."*).

#### E. Quy tắc nghiệp vụ liên quan
- BR-F15-06, BR-F15-12, BR-F15-13.

#### G. Thiết kế giao diện và API liên quan

- API liên quan: `POST /api/v1/membership-freezes/{id}/cancel` (chi tiết xem mục 7).

#### H. User story và tiêu chí chấp nhận

##### US-F15.3.1: Quản lý kết thúc bảo lưu sớm
- **User story:** Là **quản lý chi nhánh**, tôi muốn **kết thúc bảo lưu sớm khi hội viên muốn tập lại**, để **hội viên không phải chờ hết khoảng đã đăng ký**.
- **BR liên quan:** BR-F15-06, BR-F15-12, BR-F15-13
- **Version / Sprint:** v3 / Sprint 3
- **Tiêu chí chấp nhận:**
  - **AC-F15.3.1-01: Lễ tân hủy yêu cầu chờ** (BR-F15-12)
    - **Given** Yêu cầu `PENDING`
    - **When** Lễ tân bấm Hủy
    - **Then** Trả `200`; yêu cầu `CANCELLED`; gói không đổi
  - **AC-F15.3.1-02: Kết thúc sớm trả lại ngày chưa dùng** (BR-F15-06)
    - **Given** Yêu cầu `APPROVED` từ 10/12 đến 24/12 (15 ngày); hôm nay 15/12; gói `FROZEN`, `end_date` đã được cộng 15 ngày
    - **When** Quản lý kết thúc bảo lưu
    - **Then** `to_date` = 14/12; gói về `ACTIVE`; `end_date` bớt 10 ngày (15/12 đến 24/12 chưa dùng); hội viên check-in được ngay hôm nay
  - **AC-F15.3.1-03: Kết thúc trước ngày bắt đầu** (BR-F15-06)
    - **Given** Yêu cầu `APPROVED` có `from_date` sau hôm nay, hoặc `from_date` = hôm nay
    - **When** Quản lý kết thúc bảo lưu
    - **Then** Yêu cầu `CANCELLED`; `end_date` bớt đủ N ngày; gói nối tiếp dời ngược lại N ngày; `freeze_count` không giảm
  - **AC-F15.3.1-04: Lễ tân không kết thúc sớm được** (BR-F15-12)
    - **Given** Yêu cầu `APPROVED`
    - **When** Lễ tân gọi hủy
    - **Then** Trả `403`
  - **AC-F15.3.1-05: Kết thúc đúng ngày bắt đầu không vi phạm ràng buộc ngày** (BR-F15-06)
    - **Given** Yêu cầu `APPROVED` từ hôm nay đến hôm nay + 14; gói đã `FROZEN`
    - **When** Quản lý kết thúc bảo lưu ngay trong ngày
    - **Then** Trả `200`; yêu cầu `CANCELLED`, `to_date` giữ nguyên; `end_date` bớt đủ 15 ngày; gói `ACTIVE`
  - **AC-F15.3.1-06: Gói đã hết hạn hoặc không còn hiệu lực trả 409 khi kết thúc bảo lưu** (BR-F15-06)
    - **Given** Yêu cầu bảo lưu `APPROVED` có `to_date ≥ hôm nay`, nhưng gói không còn ở `ACTIVE` hay `FROZEN` (ví dụ đã `EXPIRED` hoặc `TRANSFERRED`)
    - **When** Quản lý hoặc Chủ chuỗi gọi kết thúc bảo lưu sớm
    - **Then** Trả `409 Conflict` *"Gói tập đã hết hạn hoặc không còn hiệu lực."*; dữ liệu không đổi

---

### 3.4. UC-F15.4: Tạo yêu cầu chuyển nhượng và hóa đơn phí

- **Mã UC:** UC-F15.4
- **Tác nhân chính:** Lễ tân, Quản lý chi nhánh
- **Tác nhân phụ:** F5 (hóa đơn), N2 (`InvoiceService` hóa đơn nhiều dòng)
- **Mô tả ngắn gọn:** Nhân viên chọn gói của người chuyển và hồ sơ người nhận. Hệ thống kiểm điều kiện, tạo yêu cầu `PENDING` và một hóa đơn phí chờ thanh toán.

#### A. Tiền điều kiện
- Người nhận đã có hồ sơ hội viên (lễ tân tạo trước ở F2 nếu chưa có).

#### B. Hậu điều kiện
- **Thành công:** một dòng `membership_transfers` `PENDING` với `fee` = `TRANSFER_FEE` tại thời điểm tạo. Một hóa đơn `invoices` `PENDING`, `source = COUNTER`, một dòng `invoice_items` `item_type = TRANSFER_FEE`, `member_id` theo BR-F15-09. Gói của người chuyển chưa đổi.
- **Thất bại:** không có dòng mới.

#### C. Luồng sự kiện chính
1. Nhân viên chọn gói của người chuyển, tìm người nhận theo mã hội viên hoặc số điện thoại.
2. Hệ thống kiểm định dạng (E1), quyền (E2), tồn tại (E3).
3. Hệ thống kiểm BR-F15-07, BR-F15-08 (E5) và không có chuyển nhượng `PENDING` khác của gói (E4).
4. Hệ thống đọc `TRANSFER_FEE` từ `system_configs`, tạo yêu cầu và hóa đơn trong một giao dịch.
5. Trả `201` kèm mã hóa đơn để lễ tân thu tiền ở F5.

#### D. Luồng thay thế và ngoại lệ
- **E1 – 400:** thiếu `fromMembershipId`, `toMemberId`. Request có trường số tiền thì bỏ qua, không dùng (S7).
- **E2 – 401/403:** vai trò không phải Lễ tân, Quản lý (403), kể cả chủ chuỗi.
- **E3 – 404:** gói không tồn tại hoặc ngoài phạm vi chi nhánh (*"Gói tập không tồn tại trên hệ thống."*), hoặc hồ sơ người nhận không tồn tại (*"Hội viên nhận không tồn tại trên hệ thống."*).
- **E4 – 409:** gói đã có chuyển nhượng `PENDING`: *"Gói tập đang có yêu cầu chuyển nhượng chờ thanh toán."*
- **E5 – 422:**
  - Gói không `ACTIVE`, hoặc có bảo lưu `PENDING`/`APPROVED` chưa kết thúc (BR-F15-07): *"Chỉ chuyển nhượng được gói đang sử dụng, không trong thời gian bảo lưu."*
  - Còn dưới `TRANSFER_MIN_DAYS` ngày (BR-F15-07): *"Gói tập phải còn ít nhất {TRANSFER_MIN_DAYS} ngày mới được chuyển nhượng."*
  - Gói SESSION, PT hết buổi (BR-F15-07): *"Gói tập đã hết buổi, không thể chuyển nhượng."*
  - Còn lịch lớp hoặc buổi PT `BOOKED` của gói (BR-F15-07): *"Vui lòng hủy các lịch đã đặt của gói trước khi chuyển nhượng."*
  - Người nhận trùng người chuyển, hoặc hồ sơ không `ACTIVE` (BR-F15-08): *"Người nhận không hợp lệ."*
  - Gói riêng một chi nhánh nhưng người nhận thuộc chi nhánh khác (BR-F15-08): *"Người nhận phải thuộc cùng chi nhánh với gói tập."*
  - Người nhận đã có gói cùng loại, cùng phạm vi chi nhánh ở `ACTIVE`, `FROZEN`, `UPCOMING` hoặc `PENDING` (BR-F15-08): *"Người nhận đã có gói cùng loại."*
  - Người nhận đang có yêu cầu chuyển nhượng `PENDING` khác cho gói cùng loại, cùng phạm vi chi nhánh (BR-F15-08): *"Người nhận đang có yêu cầu chuyển nhượng chờ thanh toán cho gói cùng loại."*

#### E. Quy tắc nghiệp vụ liên quan
- BR-F15-07, BR-F15-08, BR-F15-09, BR-F15-12.

#### G. Thiết kế giao diện và API liên quan

- API liên quan: `POST /api/v1/membership-transfers` (chi tiết xem mục 7).

#### H. User story và tiêu chí chấp nhận

##### US-F15.4.1: Lễ tân tạo chuyển nhượng gói
- **User story:** Là **lễ tân**, tôi muốn **chuyển phần còn lại của gói sang hội viên khác và lập hóa đơn phí**, để **hội viên không dùng nữa vẫn giữ được giá trị gói**.
- **BR liên quan:** BR-F15-07, BR-F15-08, BR-F15-09, BR-F15-12
- **Version / Sprint:** v3 / Sprint 3
- **Tiêu chí chấp nhận:**
  - **AC-F15.4.1-01: Tạo hợp lệ** (BR-F15-09)
    - **Given** Gói TIME `ACTIVE` còn 45 ngày; người nhận có hồ sơ `ACTIVE`, chưa có gói TIME; `TRANSFER_FEE = 200000`
    - **When** Lễ tân tạo chuyển nhượng
    - **Then** Trả `201`; yêu cầu `PENDING`, `fee = 200000`; hóa đơn `PENDING` có một dòng `TRANSFER_FEE` 200.000 đ; gói cũ vẫn `ACTIVE`
    - **And** Nếu gửi số lẻ như `100.5` hoặc `-0.9` cho `fromMembershipId`, `toMemberId`, API trả `400` kèm tên trường và không lưu thay đổi.
  - **AC-F15.4.1-02: Biên số ngày còn lại** (BR-F15-07)
    - **Given** `TRANSFER_MIN_DAYS = 30`
    - **When** Gói còn đúng 30 ngày (tính cả hôm nay), rồi còn 29 ngày
    - **Then** 30 ngày trả `201`; 29 ngày trả `422`
  - **AC-F15.4.1-03: Gói hết buổi** (BR-F15-07)
    - **Given** Gói PT `remaining_sessions = 0`
    - **When** Tạo chuyển nhượng
    - **Then** Trả `422`
  - **AC-F15.4.1-04: Gói đang bảo lưu hoặc còn lịch** (BR-F15-07)
    - **Given** Gói `FROZEN`; hoặc có yêu cầu bảo lưu `PENDING`; hoặc có `pt_sessions` `BOOKED`
    - **When** Tạo chuyển nhượng
    - **Then** Trả `422`
  - **AC-F15.4.1-05: Người nhận không hợp lệ** (BR-F15-08)
    - **Given** Người nhận là chính người chuyển; hoặc hồ sơ `INACTIVE`; hoặc đã có gói cùng loại, cùng phạm vi `ACTIVE`
    - **When** Tạo chuyển nhượng
    - **Then** Trả `422`
  - **AC-F15.4.1-06: Phí do server tính** (BR-F15-09)
    - **Given** Request gửi kèm `"fee": 0`
    - **When** Tạo chuyển nhượng
    - **Then** Hóa đơn vẫn 200.000 đ theo `system_configs`
  - **AC-F15.4.1-07: Đã có chuyển nhượng chờ** (BR-F15-07)
    - **Given** Gói đã có chuyển nhượng `PENDING`
    - **When** Tạo thêm
    - **Then** Trả `409`
  - **AC-F15.4.1-08: Không giảm giá phí chuyển nhượng** (BR-F15-09)
    - **Given** Hóa đơn phí chuyển nhượng `PENDING`; một mã giảm giá F14 còn hiệu lực
    - **When** Lễ tân áp mã vào hóa đơn này
    - **Then** Bị từ chối `422`; hóa đơn vẫn 200.000 đ
  - **AC-F15.4.1-09: Chủ chuỗi không tạo chuyển nhượng, không thu phí** (BR-F15-12, BR-F18-05)
    - **Given** Gói hợp lệ để chuyển nhượng; một hóa đơn phí chuyển nhượng `PENDING`
    - **When** Chủ chuỗi gửi tạo chuyển nhượng; chủ chuỗi gửi thu tiền hóa đơn phí
    - **Then** Cả hai trả `403`; không có yêu cầu mới, hóa đơn vẫn `PENDING`
  - **AC-F15.4.1-10: Gói riêng chi nhánh chỉ chuyển cho hội viên cùng chi nhánh** (BR-F15-08)
    - **Given** Gói TIME riêng CN01 đang `ACTIVE` và một gói TIME toàn chuỗi đang `ACTIVE`; người nhận là hội viên `ACTIVE` thuộc CN02
    - **When** Nhân viên tạo chuyển nhượng từng gói cho hội viên CN02
    - **Then** Gói riêng CN01 bị từ chối `422` (*"Người nhận phải thuộc cùng chi nhánh với gói tập."*), gói toàn chuỗi tạo thành công `201`
  - **AC-F15.4.1-11: Chặn hai chuyển nhượng chờ cùng loại cho cùng người nhận** (BR-F15-08)
    - **Given** Người nhận đang có một yêu cầu chuyển nhượng `PENDING` cho gói cùng loại và cùng phạm vi chi nhánh
    - **When** Nhân viên tạo thêm một yêu cầu chuyển nhượng khác cùng loại và cùng phạm vi chi nhánh cho chính người nhận đó
    - **Then** Trả `422` *"Người nhận đang có yêu cầu chuyển nhượng chờ thanh toán cho gói cùng loại."*

---

### 3.5. UC-F15.5: Hoàn tất hoặc hủy chuyển nhượng theo hóa đơn phí

- **Mã UC:** UC-F15.5
- **Tác nhân chính:** Hệ thống, khi F5 xác nhận thu tiền (UC-F5.2) hoặc hủy hóa đơn chờ (UC-F5.3 A1)
- **Mô tả ngắn gọn:** Thu đủ phí thì chuyển gói sang người nhận. Hủy hóa đơn thì hủy chuyển nhượng.

#### A. Tiền điều kiện
- Hóa đơn có dòng `TRANSFER_FEE` gắn với một chuyển nhượng `PENDING`.

#### B. Hậu điều kiện
- **Hóa đơn PAID:** trong **cùng giao dịch** với việc thu tiền: gói cũ `TRANSFERRED`; tạo gói mới cho người nhận (BR-F15-10); chuyển nhượng `COMPLETED`, `to_membership_id` = gói mới. Ghi nhật ký (BR-F15-13).
- **Hóa đơn CANCELLED:** chuyển nhượng `CANCELLED`; gói cũ giữ nguyên (BR-F15-11).

#### C. Luồng sự kiện chính
1. Lễ tân xác nhận thu phí ở F5.
2. Trước khi ghi `PAID`, hệ thống kiểm lại gói cũ: còn `ACTIVE`; gói SESSION, PT còn ít nhất 1 buổi.
3. Hệ thống làm như mục B, rồi F5 ghi `PAID` và phiếu thu.

#### D. Luồng thay thế và ngoại lệ
- **A1 – Gói hết buổi giữa chừng** (Bản chốt phạm vi dòng 89): tại bước 2, nếu gói đã về 0 buổi, hoặc không còn `ACTIVE`, thì **không nhận phí**: hệ thống hủy chuyển nhượng và hóa đơn, trả `422` *"Gói tập đã hết buổi hoặc không còn sử dụng được. Yêu cầu chuyển nhượng và hóa đơn phí đã bị hủy."*
- **A2 – Hủy hóa đơn phí:** lễ tân hủy hóa đơn chờ ở F5; hệ thống chuyển chuyển nhượng `CANCELLED` trong cùng giao dịch.
- **A3 – Người nhận ngừng hoạt động trong lúc chờ:** F5 từ chối thu tiền (422, quy tắc F5 hội viên không còn `ACTIVE`). Lễ tân hủy hóa đơn phí theo A2; chuyển nhượng `CANCELLED`, không kẹt ở `PENDING`.
- **E4 – 409:** hai lần thu tiền cùng lúc; khóa lạc quan trên `memberships.version` và trạng thái hóa đơn chặn lần thứ hai.

#### E. Quy tắc nghiệp vụ liên quan
- BR-F15-10, BR-F15-11, BR-F15-13.

#### G. Thiết kế giao diện và API liên quan

- API liên quan: `POST /api/v1/invoices/{id}/payments` (F5), `PUT /api/v1/invoices/{id}/cancel` (F5, A2) (chi tiết xem mục 7).

#### H. User story và tiêu chí chấp nhận

##### US-F15.5.1: Thu phí xong thì gói chuyển sang người nhận
- **User story:** Là **lễ tân**, tôi muốn **gói tự chuyển sang người nhận ngay khi thu đủ phí**, để **người nhận tập được luôn**.
- **BR liên quan:** BR-F15-10, BR-F15-11, BR-F15-13
- **Version / Sprint:** v3 / Sprint 3
- **Tiêu chí chấp nhận:**
  - **AC-F15.5.1-01: Hoàn tất khi PAID** (BR-F15-10)
    - **Given** Chuyển nhượng `PENDING` của gói SESSION còn 6 buổi, `end_date` = 20/02
    - **When** Lễ tân thu phí
    - **Then** Hóa đơn `PAID`; gói cũ `TRANSFERRED`; người nhận có gói `ACTIVE` từ hôm nay đến 20/02, `remaining_sessions = 6`; chuyển nhượng `COMPLETED`, có `to_membership_id`
  - **AC-F15.5.1-02: Hết buổi trước khi thu phí** (BR-F15-10)
    - **Given** Chuyển nhượng `PENDING`; sau đó người chuyển check-in dùng hết buổi
    - **When** Lễ tân thu phí
    - **Then** Trả `422`; không có phiếu thu; hóa đơn `CANCELLED`; chuyển nhượng `CANCELLED`; gói cũ không đổi
  - **AC-F15.5.1-03: Hủy hóa đơn phí** (BR-F15-11)
    - **Given** Chuyển nhượng `PENDING`
    - **When** Lễ tân hủy hóa đơn chờ ở F5
    - **Then** Chuyển nhượng `CANCELLED`; gói cũ vẫn `ACTIVE`
  - **AC-F15.5.1-04: Hoa hồng PT của gói nhận** (BR-F15-10)
    - **Given** Gói PT nhận chuyển nhượng, huấn luyện viên xác nhận một buổi
    - **When** Tính `commission_amount` (F9)
    - **Then** Dùng dòng hóa đơn của gói gốc, truy ngược chuỗi `membership_transfers` (`status = COMPLETED`) trong `PtCommissionLookupRepository` (ERD `pt_sessions.commission_amount`)
  - **AC-F15.5.1-05: Hóa đơn phí tại quầy không tự hủy** (BR-F15-11)
    - **Given** Hóa đơn phí chuyển nhượng `PENDING`, `source = COUNTER`, đã quá `PENDING_INVOICE_TTL_DAYS` ngày
    - **When** Tác vụ tự hủy hóa đơn chờ (F7) chạy
    - **Then** Hóa đơn vẫn `PENDING`; chuyển nhượng vẫn `PENDING`
  - **AC-F15.5.1-06: Người nhận ngừng hoạt động** (BR-F15-11)
    - **Given** Chuyển nhượng `PENDING`; hồ sơ người nhận chuyển `INACTIVE`
    - **When** Lễ tân thu phí, rồi hủy hóa đơn
    - **Then** Thu phí trả `422`; sau khi hủy hóa đơn, chuyển nhượng `CANCELLED`, gói cũ `ACTIVE`
  - **AC-F15.5.1-07: Đặt thêm lịch trong lúc chờ thu phí** (BR-F15-07, BR-F15-10)
    - **Given** Chuyển nhượng `PENDING` của gói TIME hoặc PT; sau khi tạo chuyển nhượng, người chuyển đặt thêm một buổi lớp nhóm chưa kết thúc (cùng phạm vi chi nhánh) hoặc buổi PT `BOOKED` trên gói đó
    - **When** Lễ tân thu phí hóa đơn chuyển nhượng
    - **Then** Trả `422` (*"Vui lòng hủy các lịch đã đặt của gói trước khi chuyển nhượng."*), không có phiếu thu; hóa đơn và chuyển nhượng giữ `PENDING` để hủy lịch trước rồi thu lại
  - **AC-F15.5.1-08: Không hoàn tiền hóa đơn phí chuyển nhượng** (BR-F15-09)
    - **Given** Chuyển nhượng đã `COMPLETED`, hóa đơn phí chuyển nhượng (`TRANSFER_FEE`) đang `PAID`
    - **When** Quản lý chi nhánh gọi hoàn tiền hóa đơn phí chuyển nhượng (`POST /api/v1/invoices/{id}/refund`)
    - **Then** Trả `422` (*"Không thể hoàn tiền hóa đơn phí chuyển nhượng gói tập."*); hóa đơn giữ nguyên `PAID`, gói của người nhận giữ `ACTIVE`, không ghi nhật ký `REFUND`

---

### 3.6. UC-F15.6: Xem danh sách yêu cầu bảo lưu, chuyển nhượng

- **Mã UC:** UC-F15.6
- **Tác nhân chính:** Lễ tân, Quản lý chi nhánh, Chủ chuỗi
- **Mô tả ngắn gọn:** Xem, lọc yêu cầu theo trạng thái để biết việc cần làm.

#### C. Luồng sự kiện chính
1. Nhân viên mở M-15, chọn thẻ Bảo lưu hoặc Chuyển nhượng, lọc theo trạng thái.
2. Hệ thống trả danh sách phân trang (`PageResponse`) trong phạm vi chi nhánh, mới nhất trước.

#### G. Thiết kế giao diện và API liên quan

- API liên quan: `GET /api/v1/membership-freezes`, `GET /api/v1/membership-transfers` (chi tiết xem mục 7).

#### H. User story và tiêu chí chấp nhận

##### US-F15.6.1: Xem yêu cầu trong chi nhánh
- **User story:** Là **quản lý chi nhánh**, tôi muốn **xem yêu cầu đang chờ**, để **duyệt kịp thời**.
- **BR liên quan:** BR-F15-12
- **Tiêu chí chấp nhận:**
  - **AC-F15.6.1-01: Lọc theo trạng thái và chi nhánh** (BR-F15-12)
    - **Given** Chi nhánh A có 2 yêu cầu bảo lưu `PENDING`, chi nhánh B có 1
    - **When** Quản lý chi nhánh A xem với `status=PENDING`
    - **Then** Thấy đúng 2 yêu cầu của chi nhánh A; chủ chuỗi thấy cả 3

---

## 4. Quy tắc áp dụng chung

- **BR-F15-01:** Chỉ bảo lưu gói `ACTIVE`. Gói SESSION, PT có `remaining_sessions = 0` thì không bảo lưu; gói đang có yêu cầu chuyển nhượng `PENDING` cũng không bảo lưu (422). Kiểm cả lúc tạo và lúc duyệt ([Bản chốt phạm vi](../ban-chot-pham-vi.md) dòng 88; ADR 0005 mục 31).
- **BR-F15-02:** Mỗi lần bảo lưu N ngày, N = `to_date − from_date + 1`, trong khoảng `FREEZE_MIN_DAYS`–`FREEZE_MAX_DAYS` (mặc định 7–30). `from_date` từ hôm nay (giờ Việt Nam) đến `end_date` của gói.
- **BR-F15-03:** Mỗi gói bảo lưu tối đa `FREEZE_MAX_TIMES` lần (mặc định 2), đếm bằng `freeze_count` (tăng khi duyệt). Mỗi gói chỉ một bảo lưu tại một thời điểm: không tạo yêu cầu mới khi còn yêu cầu `PENDING` (409), hoặc yêu cầu `APPROVED` có `to_date ≥ hôm nay` (422).
- **BR-F15-04:** Duyệt thì cộng N vào `end_date` của gói, và vào `start_date`, `end_date` của gói `UPCOMING` cùng loại, cùng phạm vi chi nhánh nối tiếp, trong cùng giao dịch (ADR 0005 mục 15). Gói ở `FROZEN` từ `from_date` đến hết `to_date`, sau đó về `ACTIVE`; riêng gói `SESSION` đã còn `0` buổi (`remaining_sessions = 0`) thì tác vụ nền bỏ qua không đóng băng.
- **BR-F15-05:** Không bảo lưu khi hội viên còn `class_bookings` `BOOKED` hoặc `pt_sessions` `BOOKED` của gói rơi vào khoảng bảo lưu. Kiểm cả lúc tạo và lúc duyệt (chốt 01/12).
- **BR-F15-06:** Kết thúc yêu cầu `APPROVED` có `from_date ≥ hôm nay` (chưa bắt đầu, hoặc bắt đầu đúng hôm nay): yêu cầu `CANCELLED`, `end_date` của gói và gói nối tiếp bớt đủ N ngày (trừ gói `SESSION` đã hết buổi thì không dời ngược gói nối tiếp), gói về `ACTIVE`. Kết thúc khi `from_date < hôm nay ≤ to_date`: `to_date` = hôm qua (luôn `≥ from_date`), `end_date` bớt số ngày chưa dùng (`to_date cũ − hôm nay + 1`), tương tự không dời ngược gói nối tiếp nếu gói `SESSION` đã hết buổi. Lần bảo lưu đã duyệt vẫn tính vào `freeze_count`. (trưởng nhóm chốt 01/12: trả lại ngày chưa dùng)
- **BR-F15-07:** Chỉ chuyển nhượng gói `ACTIVE`, không có bảo lưu `PENDING` hoặc đang hiệu lực, còn ít nhất `TRANSFER_MIN_DAYS` ngày (`end_date − hôm nay + 1 ≥ TRANSFER_MIN_DAYS`, mặc định 30), gói SESSION, PT còn ít nhất 1 buổi, không còn lịch lớp chưa kết thúc (`end_at > now`, lọc theo chi nhánh của gói nếu gói riêng chi nhánh) hoặc buổi PT `BOOKED`, không có chuyển nhượng `PENDING` khác ([Bản chốt phạm vi](../ban-chot-pham-vi.md) dòng 89).
- **BR-F15-08:** Người nhận phải có hồ sơ hội viên `ACTIVE`, khác người chuyển, thuộc cùng chi nhánh nếu gói chuyển là gói riêng một chi nhánh (gói toàn chuỗi không ràng buộc chi nhánh người nhận), chưa có gói cùng loại, cùng phạm vi chi nhánh ở `ACTIVE`, `FROZEN`, `UPCOMING`, `PENDING` (giữ BR-F3-10), và chưa có yêu cầu chuyển nhượng `PENDING` khác cho gói cùng loại, cùng phạm vi chi nhánh. Chuyển nhượng do nhân viên tạo, không cần quản lý duyệt; `approved_by` ghi người tạo. (trưởng nhóm chốt 01/12)
- **BR-F15-09:** Phí = `TRANSFER_FEE` đọc lúc tạo, server tính (S7). Hóa đơn phí không áp mã giảm giá F14 (`discount_amount = 0`); F14 từ chối mã trên hóa đơn có dòng `TRANSFER_FEE`. Hóa đơn phí chuyển nhượng không được hoàn tiền ở F5 (trả `422`). Hóa đơn phí bắt buộc gắn một hội viên ([Bản chốt phạm vi](../ban-chot-pham-vi.md) dòng 128); hóa đơn gắn với **người nhận**. (trưởng nhóm chốt 01/12)
- **BR-F15-10:** Hóa đơn phí `PAID` thì, trong cùng giao dịch: kiểm lại BR-F15-07 về số buổi và lịch lớp/PT còn treo `BOOKED`; gói cũ `TRANSFERRED`; gói mới cho người nhận như bảng mục 5.3; chuyển nhượng `COMPLETED`. Hết buổi giữa chừng thì không nhận phí, hủy yêu cầu và hóa đơn; còn lịch `BOOKED` thì trả `422` yêu cầu hủy lịch trước và giữ hóa đơn `PENDING`.
- **BR-F15-11:** Hóa đơn phí `CANCELLED` thì chuyển nhượng `CANCELLED`, gói cũ giữ nguyên. Người nhận ngừng hoạt động trước khi thu phí thì lễ tân hủy hóa đơn (UC-F15.5 A3). Hóa đơn phí lập tại quầy (`COUNTER`) không tự hủy theo `PENDING_INVOICE_TTL_DAYS` (tác vụ đó chỉ cho `MEMBER_PORTAL`, F7).
- **BR-F15-12:** Lễ tân, quản lý chỉ thao tác gói có `branch_id` = chi nhánh mình, hoặc gói toàn chuỗi của hội viên có `home_branch_id` = chi nhánh mình. Ngoài phạm vi trả `404`. Chủ chuỗi xem mọi chi nhánh và chỉ được duyệt, từ chối, kết thúc bảo lưu sớm; chủ chuỗi tạo yêu cầu bảo lưu, tạo chuyển nhượng hoặc thu phí trả `403` (BR-F18-05, chốt lại 02/12). Chỉ quản lý, chủ chuỗi duyệt, từ chối, kết thúc bảo lưu sớm (S3).
- **BR-F15-14:** Không đặt lớp nhóm hoặc buổi PT mới vào ngày nằm trong kỳ bảo lưu `APPROVED` của gói (kể cả kỳ chưa bắt đầu). F8, F9 kiểm khi đặt (mục 6).
- **BR-F15-13:** Duyệt, từ chối, kết thúc sớm bảo lưu và hoàn tất chuyển nhượng ghi `audit_logs` qua `AuditLogService` (N3), gồm giá trị cũ và mới của `end_date`, `status` (S9, F17).
- **Tham số:** `FREEZE_MIN_DAYS`, `FREEZE_MAX_DAYS`, `FREEZE_MAX_TIMES`, `TRANSFER_MIN_DAYS`, `TRANSFER_FEE` đọc từ `system_configs` (quy tắc mã số 15).
- **Phi chức năng:** NF6 – duyệt bảo lưu, thu phí chuyển nhượng dùng khóa lạc quan `memberships.version`; xung đột trả `409`.

---

## 5. Bảng dữ liệu liên quan

Nguồn: `erd-v2.dbml`, migration `V3_05`, `V3_06`, `V3_07`, `V6_06`. **Không có migration mới** (research R1).
File này là **mục F** của SRS; khi xuất SRS, mỗi bảng dưới đây đặt vào mục F của UC ghi ở cột "Dùng ở".

### 5.1. Bảng và cột

#### `membership_freezes` (V3_06)

| Tên cột | Kiểu dữ liệu | Ràng buộc | Ý nghĩa / Ghi chú | Dùng ở |
| --- | --- | --- | --- | --- |
| `id` | `bigint` | PK, Generated Always | | UC-F15.1–3, 6 |
| `membership_id` | `bigint` | NOT NULL, FK `memberships.id` | Gói được bảo lưu | UC-F15.1 |
| `requested_by` | `bigint` | NOT NULL, FK `users.id` | Lễ tân hoặc quản lý tạo yêu cầu | UC-F15.1 |
| `approved_by` | `bigint` | FK `users.id` | Người duyệt, từ chối hoặc kết thúc sớm | UC-F15.2, 3 |
| `from_date` | `date` | NOT NULL | Ngày Việt Nam bắt đầu bảo lưu | UC-F15.1 |
| `to_date` | `date` | NOT NULL, CHECK `to_date >= from_date` | Ngày cuối bảo lưu; sửa thành hôm qua khi kết thúc sớm | UC-F15.1, 3 |
| `reason` | `text` | | Lý do hội viên nêu, tối đa 500 ký tự (kiểm ở DTO) | UC-F15.1 |
| `status` | `varchar(20)` | NOT NULL, CHECK IN (`PENDING`,`APPROVED`,`REJECTED`,`CANCELLED`), mặc định `PENDING` | | UC-F15.1–3 |
| `decided_at` | `timestamptz` | | Lúc duyệt, từ chối, kết thúc sớm (UTC) | UC-F15.2, 3 |
| `created_at`, `updated_at` | `timestamptz` | NOT NULL | UTC | |

Chỉ mục: `ix_membership_freezes_membership_id`.

#### `membership_transfers` (V3_07)

| Tên cột | Kiểu dữ liệu | Ràng buộc | Ý nghĩa / Ghi chú | Dùng ở |
| --- | --- | --- | --- | --- |
| `id` | `bigint` | PK | | UC-F15.4–6 |
| `from_membership_id` | `bigint` | NOT NULL, FK | Gói của người chuyển | UC-F15.4 |
| `to_membership_id` | `bigint` | FK; CHECK có giá trị khi và chỉ khi `status = COMPLETED` | Gói mới của người nhận | UC-F15.5 |
| `from_member_id`, `to_member_id` | `bigint` | NOT NULL, FK `members.id`, CHECK khác nhau | | UC-F15.4 |
| `invoice_id` | `bigint` | FK `invoices.id` | Hóa đơn phí | UC-F15.4, 5 |
| `fee` | `integer` | NOT NULL, CHECK `fee >= 0` | VND, chụp `TRANSFER_FEE` lúc tạo | UC-F15.4 |
| `status` | `varchar(20)` | NOT NULL, CHECK IN (`PENDING`,`COMPLETED`,`CANCELLED`) | | UC-F15.4, 5 |
| `approved_by` | `bigint` | FK `users.id` | Người tạo yêu cầu (BR-F15-08) | UC-F15.4 |
| `created_at`, `updated_at` | `timestamptz` | NOT NULL | | |

#### Cột của bảng khác bị F15 đổi

| Bảng | Cột | F15 làm gì | Dùng ở |
| --- | --- | --- | --- |
| `memberships` | `end_date` | `+ N` khi duyệt; `− số ngày chưa dùng` khi kết thúc sớm | UC-F15.2, 3 |
| `memberships` | `start_date`, `end_date` (gói `UPCOMING` nối tiếp) | Dời cùng số ngày | UC-F15.2, 3 |
| `memberships` | `freeze_count` | `+ 1` khi duyệt; không giảm | UC-F15.2 |
| `memberships` | `status` | `ACTIVE` ↔ `FROZEN`; gói cũ → `TRANSFERRED`; gói mới `ACTIVE` | UC-F15.2, 3, 5 |
| `memberships` | `version` | Khóa lạc quan | UC-F15.2, 3, 5 |
| `memberships` (gói mới) | xem mục 5.3 | Tạo dòng mới | UC-F15.5 |
| `invoices` | `member_id` = `to_member_id`; `source = COUNTER`; `status` | Tạo `PENDING`; `PAID` hoặc `CANCELLED` qua F5 | UC-F15.4, 5 |
| `invoice_items` | `item_type = TRANSFER_FEE`, `package_id` và `product_id` rỗng, `quantity = 1`, `unit_price = amount = fee`, `discount_amount = 0` | Tạo qua N2 | UC-F15.4 |
| `audit_logs` | `action`, `entity`, `entity_id`, `old_value`, `new_value` | Ghi qua N3 | UC-F15.2, 3, 5 |

### 5.2. Chuyển trạng thái

**Yêu cầu bảo lưu (`membership_freezes.status`):**

```
PENDING ──duyệt──▶ APPROVED ──kết thúc khi from_date ≥ hôm nay──▶ CANCELLED (to_date giữ nguyên)
   │                   └──kết thúc khi from_date < hôm nay ≤ to_date──▶ APPROVED (to_date = hôm qua ≥ from_date)
   ├──từ chối──▶ REJECTED
   └──hủy──▶ CANCELLED
```

**Gói của người được bảo lưu (`memberships.status`):**

```
ACTIVE ──duyệt (from_date = hôm nay) hoặc tác vụ 00:00 ngày from_date──▶ FROZEN
FROZEN ──tác vụ 00:00 ngày to_date + 1, hoặc kết thúc sớm──▶ ACTIVE
```

**Chuyển nhượng (`membership_transfers.status`) và gói:**

```
PENDING ──hóa đơn PAID──▶ COMPLETED   (gói cũ ACTIVE → TRANSFERRED; gói mới ACTIVE)
   ├──hóa đơn CANCELLED──▶ CANCELLED (gói cũ giữ nguyên)
   └──thu phí mà gói hết buổi / không ACTIVE──▶ CANCELLED, hóa đơn CANCELLED (R4)
```

### 5.3. Gói mới của người nhận (UC-F15.5)

| Cột | Giá trị |
| --- | --- |
| `member_id` | `to_member_id` |
| `package_id`, `package_type`, `branch_id`, `sold_branch_id`, `total_sessions`, `freeze_count` | Chép từ gói cũ |
| `remaining_sessions` | Số buổi còn lại của gói cũ lúc hoàn tất |
| `start_date` | Hôm nay (giờ Việt Nam) |
| `end_date` | `end_date` của gói cũ |
| `invoice_item_id` | Rỗng |
| `status` | `ACTIVE` |

Thứ tự ghi: gói cũ `TRANSFERRED` và flush **trước**, rồi mới lưu gói mới (`uq_one_active_per_type` không bị chạm vì khác `member_id`, nhưng giữ thói quen của checklist-review).

### 5.4. Kiểm tra dữ liệu (validation)

| Trường | Quy tắc | Lỗi |
| --- | --- | --- |
| `membershipId`, `fromMembershipId`, `toMemberId` | Bắt buộc, số dương | 400 |
| `fromDate`, `toDate` | Bắt buộc, định dạng `yyyy-MM-dd` | 400 |
| `reason` | Tối đa 500 ký tự | 400 |
| `toDate − fromDate + 1` | Trong `FREEZE_MIN_DAYS`–`FREEZE_MAX_DAYS` | 422 |
| `fromDate` | `today ≤ fromDate ≤ end_date` của gói | 422 |
| Trường `fee` trong request | Bỏ qua (không có trong DTO) | — |

---

## 6. Tích hợp với chức năng liên quan

> Mục F (dữ liệu) và G (API) của từng UC do bước `plan` sinh ra (`data-model.md`, `contracts/`), ghép vào khi xuất SRS.


- **N2 (S3-11, Hùng Lân):** tạo hóa đơn có dòng `TRANSFER_FEE`.
- **N3 (S3-12, Đức Việt):** ghi nhật ký hoạt động.
- **F5:** gọi F15 khi thu tiền hoặc hủy hóa đơn có dòng `TRANSFER_FEE`.
- **F3:** tác vụ nền 00:00; tác vụ bảo lưu (UC-F15.2 A2) chạy trước tác vụ `EXPIRED`.
- **F4:** E5 đã xử lý gói `FROZEN`, không cần sửa.
- **F8 (Gia Bảo), F9 (Trọng Việt):** đã kiểm BR-F15-14 khi đặt lịch qua `MembershipFreezeQueryService` (`ClassBookingService`, `PtSessionService`).
- **F9 (Trọng Việt):** `PtCommissionLookupRepository` đã truy ngược chuỗi `membership_transfers` (`status = COMPLETED`) để lấy dòng hóa đơn của gói gốc khi `memberships.invoice_item_id` rỗng (AC-F15.5.1-04).

---

## 7. API

File này là **mục G** của SRS. Mọi API có `Authorization: Bearer <access_token>`, lỗi trả `ProblemDetail` tiếng Việt.

Vai trò viết tắt: LT = Lễ tân, QL = Quản lý chi nhánh, CC = Chủ chuỗi.

CC không làm việc tại quầy (BR-F18-05, chốt lại 02/12): API 1, 6 và thu tiền F5 trả `403` cho CC. CC chỉ xem, duyệt, từ chối, kết thúc sớm. Hủy hóa đơn phí theo quyền có sẵn của F5 (BR-F5-06).

| # | Phương thức và đường dẫn | Vai trò | UC |
| --- | --- | --- | --- |
| 1 | `POST /api/v1/membership-freezes` | LT, QL | UC-F15.1 |
| 2 | `POST /api/v1/membership-freezes/{id}/approve` | QL, CC | UC-F15.2 |
| 3 | `POST /api/v1/membership-freezes/{id}/reject` | QL, CC | UC-F15.2 A1 |
| 4 | `POST /api/v1/membership-freezes/{id}/cancel` | LT (chỉ `PENDING`), QL, CC | UC-F15.3 |
| 5 | `GET /api/v1/membership-freezes` | LT, QL, CC | UC-F15.6 |
| 6 | `POST /api/v1/membership-transfers` | LT, QL | UC-F15.4 |
| 7 | `GET /api/v1/membership-transfers` | LT, QL, CC | UC-F15.6 |
| — | `POST /api/v1/invoices/{id}/payments` (có sẵn, F5) | LT, QL | UC-F15.5 |
| — | `PUT /api/v1/invoices/{id}/cancel` (có sẵn, F5) | LT, QL, CC | UC-F15.5 A2 |

### 7.1. Tạo yêu cầu bảo lưu

`POST /api/v1/membership-freezes`

```json
{ "membershipId": 12, "fromDate": "2026-12-10", "toDate": "2026-12-24", "reason": "Đi công tác" }
```

`201 Created`

```json
{
  "id": 5, "membershipId": 12, "memberId": 30, "memberName": "Nguyễn Văn A", "packageName": "Gói 3 tháng",
  "branchId": 1, "fromDate": "2026-12-10", "toDate": "2026-12-24", "days": 15, "reason": "Đi công tác",
  "status": "PENDING", "requestedBy": 7, "requestedByName": "Lễ tân B",
  "approvedBy": null, "decidedAt": null, "createdAt": "2026-12-01T03:00:00Z"
}
```

Lỗi: `400` (E1), `401`, `403` (E2), `404` (E3), `409` (E4 đã có yêu cầu chờ), `422` (E5, xem spec UC-F15.1).

### 7.2. Duyệt

`POST /api/v1/membership-freezes/{id}/approve` – không có body.

`200 OK`

```json
{ "id": 5, "status": "APPROVED", "approvedBy": 3, "decidedAt": "2026-12-01T04:00:00Z",
  "membershipStatus": "ACTIVE", "membershipEndDate": "2027-01-29",
  "shiftedUpcoming": [ { "membershipId": 19, "startDate": "2027-01-30", "endDate": "2027-02-28" } ] }
```

Lỗi: `403` lễ tân; `404`; `409` không còn `PENDING` hoặc duyệt trùng; `422` kiểm lại không đạt.

### 7.3. Từ chối

`POST /api/v1/membership-freezes/{id}/reject` – không có body.

`200 OK`: `{ "id": 5, "status": "REJECTED", "approvedBy": 3, "decidedAt": "..." }`

Lỗi: `403`, `404`, `409`.

### 7.4. Hủy yêu cầu hoặc kết thúc bảo lưu sớm

`POST /api/v1/membership-freezes/{id}/cancel` – không có body.

`200 OK`, yêu cầu `PENDING`, hoặc `APPROVED` có `from_date ≥ hôm nay`:

```json
{ "id": 5, "status": "CANCELLED", "membershipStatus": "ACTIVE", "membershipEndDate": "2027-01-14" }
```

`200 OK`, kết thúc sớm khi đang bảo lưu:

```json
{ "id": 5, "status": "APPROVED", "toDate": "2026-12-14", "returnedDays": 10,
  "membershipStatus": "ACTIVE", "membershipEndDate": "2027-01-19" }
```

Lỗi: `403` lễ tân với yêu cầu `APPROVED`; `404` (*"Yêu cầu bảo lưu không tồn tại trên hệ thống."* hoặc *"Gói tập không tồn tại trên hệ thống."* nếu ngoài chi nhánh); `409` đã `REJECTED`, `CANCELLED`, đã qua `to_date`, hoặc gói đã hết hạn / không còn ở `ACTIVE`, `FROZEN` (*"Gói tập đã hết hạn hoặc không còn hiệu lực."*).

### 7.5. Danh sách yêu cầu bảo lưu

`GET /api/v1/membership-freezes?status=PENDING&memberId=30&page=0&size=20`

`200 OK`: `PageResponse` gồm các phần tử như mục 7.1, sắp `createdAt` giảm dần. Lọc theo chi nhánh của người gọi (CC thấy mọi chi nhánh, có thêm `branchId`).

### 7.6. Tạo chuyển nhượng

`POST /api/v1/membership-transfers`

```json
{ "fromMembershipId": 12, "toMemberId": 40 }
```

`201 Created`

```json
{
  "id": 3, "fromMembershipId": 12, "fromMemberId": 30, "fromMemberName": "Nguyễn Văn A",
  "toMemberId": 40, "toMemberName": "Trần Thị C", "packageName": "Gói 3 tháng",
  "branchId": 1, "endDate": "2027-01-14",
  "fee": 200000, "invoiceId": 88, "invoiceCode": "HD000088", "status": "PENDING",
  "createdAt": "2026-12-01T03:00:00Z"
}
```

> Lưu ý: `TransferDto` dùng `@JsonInclude(NON_NULL)`, nên với gói `TIME` phản hồi **không có** trường `remainingSessions` (chỉ trả với gói `SESSION`, `PT`), và chỉ có `toMembershipId` khi `status = COMPLETED`. So với bản nháp ban đầu, phản hồi trả thêm các trường `branchId` và `createdAt`.

Lỗi: `400`; `401`; `403`; `404` (*"Gói tập không tồn tại trên hệ thống."* hoặc *"Hội viên nhận không tồn tại trên hệ thống."*); `409` đã có chuyển nhượng chờ; `422` (E5, xem spec UC-F15.4).

### 7.7. Danh sách chuyển nhượng

`GET /api/v1/membership-transfers?status=PENDING&page=0&size=20` → `PageResponse` như mục 7.6, thêm `toMembershipId` khi `COMPLETED`.

### 7.8. Thay đổi ở API F5 có sẵn

- `POST /api/v1/invoices/{id}/payments`: hóa đơn có dòng `TRANSFER_FEE` thì `PaymentConfirmationDto` có thêm `completedTransfer: { "transferId": 3, "toMembershipId": 51 }`. Gói hết buổi giữa chừng trả `422` *"Gói tập đã hết buổi hoặc không còn sử dụng được. Yêu cầu chuyển nhượng và hóa đơn phí đã bị hủy."* (research R4).
- `PUT /api/v1/invoices/{id}/cancel`: không đổi đầu ra; chuyển nhượng `PENDING` đi kèm chuyển `CANCELLED`.

---

## 8. Quyết định và giả định

### 8.1. Làm rõ yêu cầu (Clarifications)

#### Session 2026-12-01

- Q: Gói đã có bảo lưu được duyệt nhưng chưa kết thúc thì có được tạo thêm yêu cầu bảo lưu không? → A: Không. Mỗi gói chỉ một bảo lưu tại một thời điểm.
- Q: Có áp mã giảm giá F14 vào hóa đơn phí chuyển nhượng không? → A: Không. Phí thu đủ theo `TRANSFER_FEE`.
- Q: Còn lịch lớp hoặc buổi PT đã đặt trong khoảng bảo lưu thì xử lý thế nào? → A: Chặn tạo (và duyệt) yêu cầu, lễ tân hủy lịch trước.
- Q: Người chuyển có gói `UPCOMING` cùng loại nối tiếp thì sau chuyển nhượng xử lý thế nào? → A: Giữ nguyên lịch, gói tự kích hoạt đúng ngày đã xếp.

### 8.2. Giả định cần người duyệt xác nhận

> **Trưởng nhóm xác nhận 02/12:** đồng ý mọi giả định dưới đây. Các giả định này nay là quy tắc của chức năng; khi ghép SRS giữ nguyên mục này.

1. Bảo lưu được đặt trước (`from_date` sau hôm nay), tác vụ nền đổi `ACTIVE` ↔ `FROZEN` đúng ngày.
2. Không chuyển nhượng khi còn lịch lớp, buổi PT đã đặt (BR-F15-07). Lý do: tránh lịch đã đặt thuộc gói của người khác. (Phần bảo lưu đã chốt ở mục Clarifications.)
3. Gói mới của người nhận chép `freeze_count` từ gói cũ, vì "tối đa 2 lần mỗi gói" áp cho cả vòng đời gói.
4. (Đã chốt ở mục Clarifications: gói `UPCOMING` nối tiếp của người chuyển giữ nguyên lịch.)
5. "Còn ít nhất 30 ngày" tính cả hôm nay: `end_date − hôm nay + 1 ≥ 30`.
