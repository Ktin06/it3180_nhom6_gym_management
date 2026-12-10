# Đặc tả Use Case – F19: Gamification (chuỗi ngày tập, huy hiệu, bảng xếp hạng)

> Ghép từ specs/019-f19-gamification/ (spec.md, data-model.md, contracts/api.md) ngày 10/12/2026 (S3-06). Từ ngày này file này là bản chuẩn.
> Ghi chú "research Rn" trỏ tới lý do chọn thiết kế trong [research.md](../../../specs/019-f19-gamification/research.md), không ghép vào SRS.

- **Mã chức năng:** F19
- **Version:** v4 (Mục tiêu; đứng thứ hai trong thứ tự cắt, sau F18)
- **Người biên soạn:** Phạm Gia Bảo – API (nháp do trưởng nhóm lập bằng Spec Kit, 02/12/2026); giao diện M-19, M-19b: Nguyễn Trọng Việt (trưởng nhóm chốt 02/12)
- **Người duyệt chéo:** Nguyễn Anh Tú; Lê Phước Minh Quân duyệt thêm (dùng dữ liệu check-in F4)
- **Tài liệu chuẩn tham chiếu:**
  - [Bản chốt phạm vi](../ban-chot-pham-vi.md) – dòng 21 (v4), dòng 34 (vai trò Hội viên: "huy hiệu"), dòng 61 (F19)
  - [ERD v2 (`erd-v2.dbml`)](../../design/erd/erd-v2.dbml) – `badges`, `member_badges`, `checkins`, `members`
  - [Thiết kế dữ liệu](../../design/erd/thiet-ke-du-lieu.md) – mục 8 Gamification: "Chuỗi ngày tập và bảng xếp hạng không có bảng riêng; được tính khi truy vấn từ `checkins`. Không dùng AI."
  - [Quy tắc mã nguồn](../../guides/quy-tac-ma-nguon.md)
  - [ADR 0012](../../decisions/0012-quy-uoc-ma-truy-vet.md) (mã truy vết)
  - Liên quan: [F4](dac-ta-use-case-f4-check-in-tai-quay.md) (BR-F4.3 ngày Việt Nam, BR-F4.8 check-in bằng gói PT), [F15](dac-ta-use-case-f15-bao-luu-va-chuyen-nhuong.md) (bảo lưu), issue #292 (N5, S3-14: sự kiện `CheckinRecordedEvent`)

---

## 1. Tổng quan chức năng

F19 khuyến khích hội viên đi tập đều bằng ba thứ, đều **tính theo quy tắc cố định từ lượt check-in**, không dùng AI:

- **Chuỗi ngày tập:** số ngày có tập liên tiếp, được nghỉ tối đa 1 ngày giữa hai ngày tập.
- **Huy hiệu:** tự cấp khi hội viên đạt điều kiện (ví dụ chuỗi 7 ngày tập, tổng 50 ngày tập). Đã đạt thì giữ mãi.
- **Bảng xếp hạng trong chi nhánh:** xếp hội viên cùng chi nhánh nhà theo số ngày tập trong tháng hiện tại.

Nguồn dữ liệu duy nhất là bảng `checkins` (F4). F19 nhận tin "vừa có lượt check-in" qua sự kiện `CheckinRecordedEvent` của N5, **không sửa** mã check-in.

**Vai trò:**

| Vai trò | Được làm |
| --- | --- |
| Hội viên (`MEMBER`) | Xem chuỗi ngày tập, huy hiệu (đã đạt và tiến độ chưa đạt), bảng xếp hạng chi nhánh nhà của mình ở màn M-19 `/member/thanh-tich` |
| Chủ chuỗi (`SUPER_ADMIN`) | Quản lý danh mục huy hiệu: xem, thêm, sửa, ngừng dùng, dùng lại (màn M-19b) |
| Hệ thống | Xét và cấp huy hiệu sau mỗi lượt check-in |
| Quản lý chi nhánh, lễ tân, huấn luyện viên | Không thao tác trong F19 |

**Ngoài phạm vi:** thông báo F10 khi đạt huy hiệu; hội viên tự ẩn mình khỏi bảng xếp hạng; điểm thưởng đổi quà; xếp hạng toàn chuỗi; thử thách theo nhóm; gợi ý bằng AI (bản chốt phạm vi dòng 61: "không dùng AI"); nhân viên xem thành tích của hội viên.

---

## 2. Danh sách Use Case

| Mã UC | Tên Use Case | Tác nhân chính | Mức ưu tiên | Sprint thực hiện |
| --- | --- | --- | --- | --- |
| **UC-F19.1** | Xét và cấp huy hiệu sau lượt check-in | Hệ thống (do F4 phát sự kiện) | Cao | Sprint 3 |
| **UC-F19.2** | Xem thành tích của tôi (chuỗi ngày tập, huy hiệu) | Hội viên | Cao | Sprint 3 |
| **UC-F19.3** | Xem bảng xếp hạng chi nhánh | Hội viên | Cao | Sprint 3 |
| **UC-F19.4** | Quản lý danh mục huy hiệu | Chủ chuỗi | Trung bình | Sprint 3 |

---

## 3. Đặc tả chi tiết từng Use Case

### 3.1. UC-F19.1: Xét và cấp huy hiệu sau lượt check-in

- **Mã UC:** UC-F19.1
- **Tác nhân chính:** Hệ thống
- **Tác nhân phụ:** F4 (phát `CheckinRecordedEvent` sau khi lượt check-in đã lưu xong)
- **Mô tả ngắn gọn:** Sau mỗi lượt check-in đã lưu, hệ thống tính lại chuỗi ngày tập và tổng số ngày tập của hội viên, rồi cấp mọi huy hiệu đang dùng mà hội viên vừa đủ điều kiện.

#### A. Tiền điều kiện
- Lượt check-in đã lưu thành công (giao dịch check-in đã commit).

#### B. Hậu điều kiện
- **Thành công:** thêm một dòng `member_badges` cho mỗi huy hiệu mới đạt, `earned_at` = thời điểm check-in của lượt vừa ghi. Huy hiệu đã có thì không thêm lần hai.
- **Thất bại:** không có dòng `member_badges` mới; **lượt check-in vẫn giữ nguyên** (F19 chạy sau khi check-in đã lưu, lỗi F19 không làm hỏng check-in).

#### C. Luồng sự kiện chính
1. F4 lưu xong lượt check-in và phát `CheckinRecordedEvent` (mã hội viên, chi nhánh, ngày check-in theo giờ Việt Nam, thời điểm check-in).
2. Hệ thống lấy danh sách ngày có tập của hội viên từ `checkins` (BR-F19-01).
3. Hệ thống tính chuỗi hiện tại (BR-F19-02) và tổng số ngày tập (BR-F19-03).
4. Với mỗi huy hiệu đang dùng (`ACTIVE`) mà hội viên chưa có, hệ thống so điều kiện (BR-F19-04). Đủ điều kiện thì ghi `member_badges`.
5. Kết thúc; không trả gì cho người dùng (lễ tân vẫn thấy màn check-in như cũ).

#### D. Luồng thay thế và ngoại lệ
- **A1 – Check-in lần thứ hai trong ngày:** ngày đó đã có tập, chuỗi và tổng số ngày không đổi, nên không có huy hiệu mới.
- **A2 – Cấp bù khi hội viên mở màn thành tích:** tại UC-F19.2 bước 3, hệ thống xét lại như bước 2–4 ở đây, dùng **chuỗi dài nhất** thay cho chuỗi hiện tại (BR-F19-05). Cách này cấp bù cho huy hiệu mới thêm vào danh mục và cho lần xét bị lỗi.
- **E1 – Lỗi khi xét huy hiệu:** hệ thống ghi log lỗi, bỏ qua; check-in không bị ảnh hưởng. Lần check-in sau hoặc lần mở màn thành tích sau sẽ cấp bù (A2).
- **E2 – Hai lần xét cùng lúc cho một hội viên** (ví dụ xét sau check-in và xét bù khi mở màn): ràng buộc duy nhất `(member_id, badge_id)` chặn bản ghi thứ hai; hệ thống coi như đã có, không báo lỗi.

#### E. Quy tắc nghiệp vụ liên quan
- BR-F19-01, BR-F19-02, BR-F19-03, BR-F19-04, BR-F19-05, BR-F19-06 (mục 4).

#### G. Thiết kế giao diện và API liên quan

- Sự kiện nội bộ `CheckinRecordedEvent` (F4 phát, F19 nghe); cấp bù qua `GET /api/v1/me/achievements` (A2) (chi tiết xem mục 7).

#### H. User story và tiêu chí chấp nhận

##### US-F19.1.1: Hệ thống tự cấp huy hiệu khi hội viên đạt điều kiện
- **User story:** Là **hội viên**, tôi muốn **được cấp huy hiệu ngay khi đạt mốc tập luyện**, để **có động lực đi tập đều**.
- **BR liên quan:** BR-F19-01 đến BR-F19-06
- **Version / Sprint:** v4 / Sprint 3
- **Issue:** Không có issue riêng (ADR 0015)
- **Tiêu chí chấp nhận:**
  - **AC-F19.1.1-01: Lượt check-in đầu tiên được huy hiệu "Lần đầu đi tập"** (BR-F19-04)
    - **Given** Hội viên chưa có lượt check-in nào; huy hiệu `BADGE_CHECKIN_FIRST` (`CHECKIN_COUNT`, 1) đang dùng
    - **When** Lễ tân check-in cho hội viên
    - **Then** Có một dòng `member_badges` cho `BADGE_CHECKIN_FIRST`, `earned_at` = thời điểm check-in
  - **AC-F19.1.1-02: Đạt chuỗi 7 ngày tập có nghỉ xen kẽ** (BR-F19-02, BR-F19-04)
    - **Given** Hội viên đã tập các ngày 01, 02, 04, 05, 07, 09/12 (6 ngày, mỗi khoảng nghỉ đúng 1 ngày)
    - **When** Hội viên check-in ngày 10/12
    - **Then** Chuỗi hiện tại = 7; được cấp `BADGE_STREAK_07`
  - **AC-F19.1.1-03: Nghỉ 2 ngày liên tiếp làm đứt chuỗi** (BR-F19-02)
    - **Given** Hội viên đã tập các ngày 01 đến 06/12 (chuỗi 6), nghỉ ngày 07 và 08/12
    - **When** Hội viên check-in ngày 09/12
    - **Then** Chuỗi hiện tại = 1; không được cấp `BADGE_STREAK_07`
  - **AC-F19.1.1-04: Check-in hai lần trong ngày chỉ tính một ngày** (BR-F19-01, BR-F19-03)
    - **Given** Hội viên có 9 ngày tập; ngày 10 đã check-in buổi sáng (tổng 10 ngày, đã được `BADGE_DAYS_010`)
    - **When** Hội viên check-in lần hai ngày 10 ở chi nhánh khác
    - **Then** Tổng số ngày tập vẫn là 10; không có dòng `member_badges` mới, không lỗi
  - **AC-F19.1.1-05: Huy hiệu đã có không cấp lần hai** (BR-F19-06)
    - **Given** Hội viên đã có `BADGE_STREAK_07`, chuỗi đứt rồi lại đạt 7
    - **When** Hội viên check-in ngày đạt chuỗi 7 lần thứ hai
    - **Then** Vẫn chỉ có một dòng `member_badges` cho `BADGE_STREAK_07`, `earned_at` giữ như lần đầu
  - **AC-F19.1.1-06: Ngày bảo lưu không có ngoại lệ** (BR-F19-02)
    - **Given** Hội viên tập các ngày 01 đến 05/12 (chuỗi 5), sau đó gói bảo lưu từ 06 đến 12/12 (F15) và không tập
    - **When** Hội viên check-in ngày 13/12
    - **Then** Chuỗi hiện tại = 1
  - **AC-F19.1.1-07: Huy hiệu ngừng dùng không được cấp** (BR-F19-04)
    - **Given** `BADGE_DAYS_050` đang `INACTIVE`; hội viên có 49 ngày tập
    - **When** Hội viên check-in ngày tập thứ 50
    - **Then** Không có dòng `member_badges` cho `BADGE_DAYS_050`
  - **AC-F19.1.1-08: Lỗi xét huy hiệu không làm hỏng check-in** (BR-F19-06)
    - **Given** Phần xét huy hiệu ném lỗi (giả lập trong kiểm thử)
    - **When** Lễ tân check-in cho hội viên
    - **Then** Check-in vẫn trả thành công và dòng `checkins` vẫn còn; không có `member_badges` mới
  - **AC-F19.1.1-09: Check-in bị từ chối không xét huy hiệu** (BR-F19-01)
    - **Given** Hội viên không có gói dùng được (F4 trả `422`)
    - **When** Lễ tân check-in
    - **Then** Không có dòng `checkins` và không có `member_badges` mới

---

### 3.2. UC-F19.2: Xem thành tích của tôi

- **Mã UC:** UC-F19.2
- **Tác nhân chính:** Hội viên
- **Mô tả ngắn gọn:** Hội viên mở M-19, thấy chuỗi hiện tại, chuỗi dài nhất, tổng số ngày tập, huy hiệu đã đạt và tiến độ đến huy hiệu chưa đạt.

#### A. Tiền điều kiện
- Hội viên đã đăng nhập; tài khoản gắn với một hồ sơ hội viên.

#### B. Hậu điều kiện
- **Thành công:** trả số liệu thành tích. Có thể thêm `member_badges` do cấp bù (UC-F19.1 A2).
- **Thất bại:** không đổi dữ liệu.

#### C. Luồng sự kiện chính
1. Hội viên mở màn M-19 `/member/thanh-tich`.
2. Hệ thống kiểm quyền (E2). Hệ thống chỉ dùng hồ sơ hội viên của chính người đăng nhập, không nhận mã hội viên từ trình duyệt (S3).
3. Hệ thống cấp bù huy hiệu còn thiếu (UC-F19.1 A2, BR-F19-05).
4. Hệ thống trả:
   - chuỗi hiện tại, chuỗi dài nhất, tổng số ngày tập, ngày tập gần nhất (BR-F19-02, BR-F19-03);
   - lời nhắc giữ chuỗi theo ngày tập gần nhất: hôm nay → "Hôm nay đã tập. Ngày mai được nghỉ"; hôm qua → "Hôm nay được nghỉ. Ngày mai tập để giữ chuỗi"; hôm kia → "Hôm nay tập để giữ chuỗi"; xa hơn → "Bắt đầu chuỗi mới hôm nay" (BR-F19-02);
   - danh sách huy hiệu: đã đạt (kèm `earned_at`, nhãn "Mới" nếu đạt trong 7 ngày gần nhất, kể cả huy hiệu nay đã ngừng dùng), chưa đạt (chỉ huy hiệu đang dùng, kèm tiến độ `hiện có / cần đạt`) (BR-F19-07).

#### D. Luồng thay thế và ngoại lệ
- **A1 – Hội viên chưa tập ngày nào:** mọi số đều 0; danh sách huy hiệu toàn chưa đạt; màn hiện lời mời "Check-in lần đầu để nhận huy hiệu đầu tiên".
- **E2 – 401/403:** chưa đăng nhập (401); vai trò khác `MEMBER` (403): *"Bạn không có quyền thực hiện thao tác này."*

#### E. Quy tắc nghiệp vụ liên quan
- BR-F19-02, BR-F19-03, BR-F19-05, BR-F19-07, BR-F19-09.

#### G. Thiết kế giao diện và API liên quan

- API liên quan: `GET /api/v1/me/achievements` (chi tiết xem mục 7).

#### H. User story và tiêu chí chấp nhận

##### US-F19.2.1: Hội viên xem chuỗi ngày tập và huy hiệu
- **User story:** Là **hội viên**, tôi muốn **xem chuỗi ngày tập và huy hiệu của mình**, để **biết mình còn cách mốc tiếp theo bao xa**.
- **BR liên quan:** BR-F19-02, BR-F19-03, BR-F19-05, BR-F19-07, BR-F19-09
- **Version / Sprint:** v4 / Sprint 3
- **Issue:** Không có issue riêng (ADR 0015)
- **Tiêu chí chấp nhận:**
  - **AC-F19.2.1-01: Số liệu đúng** (BR-F19-02, BR-F19-03)
    - **Given** Hôm nay 10/12; hội viên tập các ngày 20, 21, 22, 23/11 và 05, 07, 09/12
    - **When** Hội viên mở M-19
    - **Then** Trả `200`; chuỗi hiện tại = 3 (05, 07, 09/12); chuỗi dài nhất = 4; tổng số ngày tập = 7; ngày tập gần nhất 09/12
  - **AC-F19.2.1-02: Chuỗi còn giữ khi hôm nay chưa tập** (BR-F19-02)
    - **Given** Ngày tập gần nhất là hôm kia, chuỗi = 5
    - **When** Hội viên mở M-19 hôm nay, chưa check-in
    - **Then** Chuỗi hiện tại = 5, có lời nhắc "Hôm nay tập để giữ chuỗi"; nếu ngày tập gần nhất cách hôm nay 3 ngày trở lên thì chuỗi hiện tại = 0
  - **AC-F19.2.1-03: Tiến độ huy hiệu chưa đạt** (BR-F19-07)
    - **Given** Chuỗi dài nhất = 4, tổng 7 ngày tập; chưa có `BADGE_STREAK_07`, `BADGE_DAYS_010`
    - **When** Hội viên mở M-19
    - **Then** `BADGE_STREAK_07` hiện tiến độ 4/7; `BADGE_DAYS_010` hiện 7/10
  - **AC-F19.2.1-04: Huy hiệu đã đạt nay ngừng dùng vẫn hiện** (BR-F19-07)
    - **Given** Hội viên đã có `BADGE_STREAK_30`; chủ chuỗi ngừng dùng huy hiệu này
    - **When** Hội viên mở M-19
    - **Then** `BADGE_STREAK_30` vẫn ở mục đã đạt; huy hiệu ngừng dùng mà hội viên chưa đạt thì không hiện
  - **AC-F19.2.1-05: Cấp bù huy hiệu mới thêm** (BR-F19-05)
    - **Given** Chuỗi dài nhất của hội viên là 12 (đã đứt); chủ chuỗi vừa thêm huy hiệu `STREAK` 10 ngày
    - **When** Hội viên mở M-19
    - **Then** Huy hiệu mới nằm ở mục đã đạt, có dòng `member_badges`
  - **AC-F19.2.1-06: Chỉ xem được của chính mình** (BR-F19-09)
    - **Given** Người gọi là lễ tân, huấn luyện viên, quản lý; hoặc không có token
    - **When** Gọi API thành tích của tôi
    - **Then** Lần lượt trả `403` cho vai trò khác `MEMBER`, `401` khi không có token. API không có tham số mã hội viên
  - **AC-F19.2.1-07: Nhãn "Mới" cho huy hiệu vừa đạt** (BR-F19-07)
    - **Given** Hôm nay 10/12; hội viên đạt `BADGE_DAYS_010` ngày 04/12 và `BADGE_CHECKIN_FIRST` ngày 03/12
    - **When** Hội viên mở M-19
    - **Then** `BADGE_DAYS_010` có nhãn "Mới"; `BADGE_CHECKIN_FIRST` không có; không có dòng `notifications` nào được tạo do đạt huy hiệu

---

### 3.3. UC-F19.3: Xem bảng xếp hạng chi nhánh

- **Mã UC:** UC-F19.3
- **Tác nhân chính:** Hội viên
- **Mô tả ngắn gọn:** Hội viên xem 10 người dẫn đầu chi nhánh nhà của mình theo số ngày tập trong tháng hiện tại, và hạng của chính mình.

#### A. Tiền điều kiện
- Hội viên đã đăng nhập.

#### B. Hậu điều kiện
- Chỉ đọc, không đổi dữ liệu.

#### C. Luồng sự kiện chính
1. Hội viên mở thẻ "Bảng xếp hạng" trên M-19.
2. Hệ thống kiểm quyền (E2) và lấy chi nhánh nhà (`home_branch_id`) của chính hội viên.
3. Hệ thống đếm số ngày có tập trong tháng hiện tại (giờ Việt Nam) của từng hội viên cùng chi nhánh nhà (BR-F19-08).
4. Hệ thống trả tên chi nhánh, tháng, 10 dòng dẫn đầu (hạng, tên rút gọn, số ngày tập) và dòng của chính hội viên (hạng, số ngày tập).

#### D. Luồng thay thế và ngoại lệ
- **A1 – Hội viên chưa tập ngày nào trong tháng:** dòng của chính mình hiện "Chưa có hạng tháng này", số ngày 0.
- **A2 – Đầu tháng, chưa ai tập:** danh sách trống, màn hiện "Chưa có ai tập trong tháng này".
- **E2 – 401/403:** như UC-F19.2.

#### E. Quy tắc nghiệp vụ liên quan
- BR-F19-01, BR-F19-08, BR-F19-09.

#### G. Thiết kế giao diện và API liên quan

- API liên quan: `GET /api/v1/me/leaderboard` (chi tiết xem mục 7).

#### H. User story và tiêu chí chấp nhận

##### US-F19.3.1: Hội viên xem bảng xếp hạng chi nhánh trong tháng
- **User story:** Là **hội viên**, tôi muốn **so số ngày tập trong tháng với người cùng chi nhánh**, để **có thêm động lực**.
- **BR liên quan:** BR-F19-01, BR-F19-08, BR-F19-09
- **Version / Sprint:** v4 / Sprint 3
- **Issue:** Không có issue riêng (ADR 0015)
- **Tiêu chí chấp nhận:**
  - **AC-F19.3.1-01: Xếp theo số ngày tập trong tháng** (BR-F19-08)
    - **Given** Chi nhánh CN01 tháng 12: A tập 12 ngày, B 9 ngày, C 15 ngày; hôm nay 20/12
    - **When** Hội viên A xem bảng xếp hạng
    - **Then** Trả `200`; thứ tự C (hạng 1, 15), A (hạng 2, 12), B (hạng 3, 9); dòng của A là hạng 2
  - **AC-F19.3.1-02: Bằng số ngày thì cùng hạng** (BR-F19-08)
    - **Given** A và C cùng 15 ngày, B 9 ngày
    - **When** Xem bảng xếp hạng
    - **Then** A và C cùng hạng 1, B hạng 3
  - **AC-F19.3.1-03: Chỉ tính hội viên cùng chi nhánh nhà, tính cả lượt tập ở chi nhánh khác** (BR-F19-08)
    - **Given** A có chi nhánh nhà CN01, tập 5 ngày ở CN01 và 3 ngày khác ở CN02; D có chi nhánh nhà CN02 nhưng tập 20 ngày ở CN01
    - **When** Hội viên CN01 xem bảng xếp hạng
    - **Then** A có 8 ngày; D không có trong bảng CN01
  - **AC-F19.3.1-04: Chỉ tính tháng hiện tại theo giờ Việt Nam** (BR-F19-08)
    - **Given** Hội viên check-in lúc 23:30 ngày 30/11 giờ Việt Nam (16:30 UTC 30/11) và lúc 06:30 ngày 01/12 giờ Việt Nam (23:30 UTC 30/11)
    - **When** Xem bảng xếp hạng tháng 12
    - **Then** Chỉ lượt 01/12 được tính (1 ngày)
  - **AC-F19.3.1-05: Tối đa 10 dòng và luôn có dòng của mình** (BR-F19-08)
    - **Given** Chi nhánh có 15 hội viên có tập trong tháng; người xem đứng hạng 13
    - **When** Xem bảng xếp hạng
    - **Then** Danh sách có 10 dòng đầu; dòng của mình hiện hạng 13. Hội viên chưa tập trong tháng thì "Chưa có hạng"
  - **AC-F19.3.1-06: Tên rút gọn, không lộ thông tin cá nhân** (BR-F19-09)
    - **Given** Hội viên "Nguyễn Anh Tú" (mã HV000123, số điện thoại 0912345678) đứng hạng 1
    - **When** Hội viên khác xem bảng xếp hạng
    - **Then** Dòng hạng 1 hiện "Tú N.A."; phản hồi API không có mã hội viên, số điện thoại, email, ảnh, mã định danh nội bộ của người khác
  - **AC-F19.3.1-07: Không tính hội viên ngừng hoạt động hoặc đã xóa** (BR-F19-08)
    - **Given** Hội viên E của CN01 có 20 ngày tập trong tháng nhưng hồ sơ đã `INACTIVE`
    - **When** Xem bảng xếp hạng CN01
    - **Then** E không có trong bảng
  - **AC-F19.3.1-08: Phân quyền** (BR-F19-09)
    - **Given** Người gọi là nhân viên; hoặc không có token
    - **When** Gọi API bảng xếp hạng
    - **Then** Lần lượt trả `403`, `401`. API không nhận tham số chi nhánh: hội viên không xem được bảng của chi nhánh khác
  - **AC-F19.3.1-09: Tính cả hội viên chưa có tài khoản** (BR-F19-08)
    - **Given** Hội viên F của CN01 do lễ tân tạo hồ sơ, `user_id` rỗng, có 6 ngày tập trong tháng
    - **When** Hội viên CN01 khác xem bảng xếp hạng
    - **Then** F có trên bảng với tên rút gọn và 6 ngày

---

### 3.4. UC-F19.4: Quản lý danh mục huy hiệu

- **Mã UC:** UC-F19.4
- **Tác nhân chính:** Chủ chuỗi
- **Mô tả ngắn gọn:** Chủ chuỗi xem, thêm, sửa huy hiệu và điều kiện đạt; ngừng dùng hoặc dùng lại một huy hiệu. Danh mục dùng chung cả chuỗi.

#### A. Tiền điều kiện
- Chủ chuỗi đã đăng nhập.

#### B. Hậu điều kiện
- **Thêm:** một dòng `badges` mới, đang dùng.
- **Sửa:** đổi tên, mô tả, biểu tượng; đổi điều kiện chỉ khi chưa ai đạt (BR-F19-11).
- **Ngừng dùng / dùng lại:** đổi trạng thái; `member_badges` đã có giữ nguyên.
- **Thất bại:** không đổi dữ liệu.

#### C. Luồng sự kiện chính
1. Chủ chuỗi mở màn M-19b, thấy danh sách huy hiệu (mã, tên, điều kiện, trạng thái, số hội viên đã đạt).
2. Chủ chuỗi bấm "Thêm", nhập mã, tên, mô tả, chọn biểu tượng, loại điều kiện và mốc.
3. Hệ thống kiểm dữ liệu (E1), quyền (E2), mã chưa trùng (E4), quy tắc (E5).
4. Hệ thống lưu và trả `201`. Hội viên đủ điều kiện sẽ được cấp ở lần check-in hoặc lần mở M-19 tiếp theo (BR-F19-05).

#### D. Luồng thay thế và ngoại lệ
- **A1 – Sửa:** tại bước 2 chủ chuỗi chọn một huy hiệu, bấm "Sửa". Mã huy hiệu không sửa được.
- **A2 – Ngừng dùng / dùng lại:** chủ chuỗi bấm nút trên dòng huy hiệu; hệ thống đổi trạng thái, trả `200`.
- **E1 – 400:** thiếu mã, tên, loại điều kiện, mốc; mã sai định dạng (BR-F19-10); tên dài quá 100 ký tự; mô tả dài quá 500 ký tự.
- **E2 – 401/403:** vai trò khác `SUPER_ADMIN` trả `403`.
- **E3 – 404:** huy hiệu không tồn tại: *"Huy hiệu không tồn tại trên hệ thống."*
- **E4 – 409:** mã đã có: *"Mã huy hiệu đã tồn tại."*
- **E5 – 422:**
  - Mốc ngoài khoảng (BR-F19-10): *"Mốc của huy hiệu phải từ 1 đến 365 ngày."*
  - Trùng điều kiện với một huy hiệu đang dùng khác (BR-F19-10): *"Đã có huy hiệu đang dùng với cùng điều kiện."*
  - Đổi điều kiện của huy hiệu đã có hội viên đạt (BR-F19-11): *"Huy hiệu đã có hội viên đạt, không thể đổi điều kiện. Hãy ngừng dùng và tạo huy hiệu mới."*

#### E. Quy tắc nghiệp vụ liên quan
- BR-F19-04, BR-F19-05, BR-F19-10, BR-F19-11, BR-F19-12.

#### G. Thiết kế giao diện và API liên quan

- API liên quan: `GET /api/v1/badges`, `POST /api/v1/badges`, `PUT /api/v1/badges/{id}` (A1), `POST /api/v1/badges/{id}/deactivate` (A2), `POST /api/v1/badges/{id}/activate` (A2) (chi tiết xem mục 7).

#### H. User story và tiêu chí chấp nhận

##### US-F19.4.1: Chủ chuỗi quản lý danh mục huy hiệu
- **User story:** Là **chủ chuỗi**, tôi muốn **thêm, sửa, ngừng dùng huy hiệu**, để **điều chỉnh chương trình khích lệ mà không cần sửa mã**.
- **BR liên quan:** BR-F19-04, BR-F19-05, BR-F19-10, BR-F19-11, BR-F19-12
- **Version / Sprint:** v4 / Sprint 3
- **Issue:** Không có issue riêng (ADR 0015)
- **Tiêu chí chấp nhận:**
  - **AC-F19.4.1-01: Thêm huy hiệu hợp lệ** (BR-F19-10)
    - **Given** Chưa có mã `BADGE_STREAK_14`
    - **When** Chủ chuỗi thêm `BADGE_STREAK_14`, "Chuỗi 14 ngày tập", loại `STREAK`, mốc 14
    - **Then** Trả `201`; dòng `badges` mới đang dùng
  - **AC-F19.4.1-02: Mốc ở biên** (BR-F19-10)
    - **When** Thêm huy hiệu mốc 0, 1, 365, 366
    - **Then** 1 và 365 trả `201`; 0 và 366 trả `422`
  - **AC-F19.4.1-03: Mã trùng** (BR-F19-10)
    - **Given** Đã có `BADGE_STREAK_07`
    - **When** Thêm huy hiệu mã `BADGE_STREAK_07`
    - **Then** Trả `409` *"Mã huy hiệu đã tồn tại."*
  - **AC-F19.4.1-04: Trùng điều kiện với huy hiệu đang dùng** (BR-F19-10)
    - **Given** `BADGE_STREAK_07` (`STREAK`, 7) đang dùng
    - **When** Thêm `BADGE_TUAN_VANG` loại `STREAK`, mốc 7
    - **Then** Trả `422`. Nếu `BADGE_STREAK_07` đã ngừng dùng thì trả `201`
  - **AC-F19.4.1-05: Không đổi điều kiện khi đã có người đạt** (BR-F19-11)
    - **Given** `BADGE_STREAK_07` có 3 hội viên đã đạt
    - **When** Chủ chuỗi sửa mốc thành 10; rồi chỉ sửa tên thành "Tuần vàng"
    - **Then** Sửa mốc trả `422`; sửa tên trả `200`
  - **AC-F19.4.1-06: Ngừng dùng giữ huy hiệu đã cấp** (BR-F19-12)
    - **Given** `BADGE_STREAK_30` đang dùng, 2 hội viên đã đạt
    - **When** Chủ chuỗi ngừng dùng
    - **Then** Trả `200`, trạng thái `INACTIVE`; 2 dòng `member_badges` giữ nguyên; huy hiệu không còn được cấp mới (AC-F19.1.1-07)
  - **AC-F19.4.1-07: Phân quyền và không tồn tại** (BR-F19-12)
    - **Given** Người gọi là quản lý chi nhánh, lễ tân, huấn luyện viên, hội viên; hoặc không có token; hoặc mã huy hiệu không có
    - **When** Gọi API thêm, sửa, đổi trạng thái
    - **Then** Lần lượt trả `403`, `401`, `404`
  - **AC-F19.4.1-08: Dữ liệu sai** (BR-F19-10)
    - **When** Thêm huy hiệu thiếu tên; mã `badge streak` (có chữ thường, khoảng trắng); loại điều kiện `LEVEL`
    - **Then** Trả `400` kèm lỗi theo từng trường

---

## 4. Quy tắc áp dụng chung

- **BR-F19-01 – Ngày tập:** một **ngày tập** là một ngày (giờ Việt Nam, `checkins.checkin_date`) mà hội viên có ít nhất một lượt check-in đã lưu, ở bất kỳ chi nhánh nào, bằng bất kỳ gói nào (kể cả gói PT theo BR-F4.8). Nhiều lượt trong một ngày vẫn là một ngày tập. Check-in bị từ chối không có dòng `checkins` nên không tính. Nguồn: thiết kế dữ liệu mục 8 ("tính khi truy vấn từ `checkins`").
- **BR-F19-02 – Chuỗi ngày tập:** xếp các ngày tập tăng dần. Hai ngày tập liền nhau trong danh sách thuộc cùng chuỗi nếu cách nhau **tối đa 2 ngày lịch** (nghỉ tối đa 1 ngày ở giữa). Độ dài chuỗi = **số ngày tập** trong chuỗi, không tính ngày nghỉ. **Chuỗi hiện tại** = độ dài chuỗi chứa ngày tập gần nhất, nếu ngày đó cách hôm nay tối đa 2 ngày; ngược lại bằng 0. **Chuỗi dài nhất** = độ dài lớn nhất trong lịch sử. Ngày gói bảo lưu (F15), ngày chi nhánh nghỉ hay ngày lễ **không có ngoại lệ**: không tập quá 1 ngày là đứt. (trưởng nhóm chốt 02/12)
  - Ví dụ: tập 01, 02, 04, 05, 07/12 → chuỗi 5. Tập thêm 10/12 (nghỉ 08, 09) → chuỗi mới bằng 1.
- **BR-F19-03 – Tổng số ngày tập:** số ngày tập phân biệt từ trước đến nay.
- **BR-F19-04 – Điều kiện huy hiệu:** mỗi huy hiệu có một loại điều kiện và một mốc N (cột `badges.rule`):
  - `STREAK`: chuỗi đạt N ngày tập. Sau check-in so với chuỗi hiện tại; khi cấp bù so với chuỗi dài nhất (BR-F19-05).
  - `CHECKIN_COUNT`: tổng số ngày tập (BR-F19-03) đạt N. Đếm ngày, không đếm lượt, để check-in nhiều lần trong ngày không được thêm.
  - Chỉ huy hiệu đang dùng (`ACTIVE`) mới được cấp.
  - Danh mục ban đầu (7 huy hiệu, trưởng nhóm chốt 02/12):

    | Mã | Tên | Loại | Mốc |
    | --- | --- | --- | --- |
    | `BADGE_CHECKIN_FIRST` | Lần đầu đi tập | `CHECKIN_COUNT` | 1 |
    | `BADGE_DAYS_010` | 10 ngày tập | `CHECKIN_COUNT` | 10 |
    | `BADGE_DAYS_050` | 50 ngày tập | `CHECKIN_COUNT` | 50 |
    | `BADGE_DAYS_100` | 100 ngày tập | `CHECKIN_COUNT` | 100 |
    | `BADGE_STREAK_07` | Chuỗi 7 ngày tập | `STREAK` | 7 |
    | `BADGE_STREAK_30` | Chuỗi 30 ngày tập | `STREAK` | 30 |
    | `BADGE_STREAK_90` | Chuỗi 90 ngày tập | `STREAK` | 90 |

    Bốn mã `BADGE_CHECKIN_FIRST`, `BADGE_STREAK_07/30/90` đã có trong dữ liệu mẫu `R__05_checkin_huy_hieu.sql`; tên cũ "Đi tập liên tục N ngày" không còn đúng với BR-F19-02 nên đổi thành "Chuỗi N ngày tập".
- **BR-F19-05 – Cấp bù:** khi hội viên mở màn thành tích, hệ thống xét lại mọi huy hiệu đang dùng mà hội viên chưa có, dùng chuỗi dài nhất và tổng số ngày tập. Nhờ vậy huy hiệu mới thêm được cấp cho người đã đạt mốc từ trước, và lần xét sau check-in bị lỗi được bù. `earned_at` của huy hiệu cấp bù = thời điểm cấp bù. (trưởng nhóm chốt 02/12)
- **BR-F19-06 – Huy hiệu giữ mãi, xét sau khi check-in đã lưu:** mỗi hội viên có mỗi huy hiệu tối đa một lần (ràng buộc duy nhất `(member_id, badge_id)`), không thu hồi. Việc xét chạy sau khi giao dịch check-in đã commit, nên lỗi của F19 không làm hỏng hay hủy check-in (issue #292: nghe bằng `AFTER_COMMIT`).
- **BR-F19-07 – Hiện huy hiệu:** mục đã đạt gồm mọi huy hiệu hội viên có (cả huy hiệu nay đã ngừng dùng), mới nhất trước; huy hiệu có `earned_at` trong 7 ngày gần nhất (tính cả hôm nay, giờ Việt Nam) có nhãn "Mới". Không gửi thông báo F10 khi đạt huy hiệu (chốt 02/12). Mục chưa đạt chỉ gồm huy hiệu đang dùng, kèm tiến độ `min(giá trị hiện có, N) / N`, với giá trị hiện có là chuỗi dài nhất (`STREAK`) hoặc tổng số ngày tập (`CHECKIN_COUNT`); xếp theo phần trăm hoàn thành giảm dần, bằng nhau thì mốc nhỏ trước.
- **BR-F19-08 – Bảng xếp hạng:** mỗi chi nhánh một bảng, gồm hội viên có `home_branch_id` = chi nhánh đó, hồ sơ `ACTIVE`, chưa xóa (`deleted_at` rỗng), có ít nhất 1 ngày tập trong **tháng dương lịch hiện tại theo giờ Việt Nam**. Tính cả hội viên chưa có tài khoản (hồ sơ do lễ tân tạo), vì họ vẫn tập; họ chỉ không tự xem được bảng. Điểm = số ngày tập trong tháng (tính cả ngày tập ở chi nhánh khác). Xếp giảm dần; bằng điểm thì cùng hạng, hạng sau nhảy cóc (1, 1, 3); trong cùng hạng xếp theo tên rút gọn. Trả đúng 10 dòng đầu theo thứ tự trên (cắt ở dòng 10 kể cả khi dòng 11 bằng điểm) và dòng của người xem. Đầu tháng mọi người về 0. (trưởng nhóm chốt 02/12)
- **BR-F19-09 – Quyền riêng tư và phân quyền:** chỉ `MEMBER` xem thành tích và bảng xếp hạng, và chỉ của chính mình, chi nhánh nhà của mình; API không nhận mã hội viên hay mã chi nhánh từ trình duyệt (S3). Trên bảng xếp hạng, người khác chỉ hiện **tên rút gọn**: tên gọi (từ cuối của `full_name`) + chữ cái đầu các từ còn lại, mỗi chữ có dấu chấm (ví dụ "Nguyễn Anh Tú" → "Tú N.A."; tên một từ giữ nguyên). Không trả mã hội viên, số điện thoại, email, ảnh, mã định danh nội bộ. Dòng của chính người xem đánh dấu "Bạn". Hội viên không tự ẩn mình khỏi bảng (chốt 02/12).
- **BR-F19-10 – Dữ liệu huy hiệu:** mã gồm chữ in hoa, số, dấu gạch dưới, dài 3–50 ký tự, duy nhất, không sửa sau khi tạo. Tên bắt buộc, tối đa 100 ký tự; mô tả tối đa 500 ký tự. Loại điều kiện chỉ `STREAK` hoặc `CHECKIN_COUNT`; mốc N là số nguyên từ 1 đến 365. Không có hai huy hiệu **đang dùng** cùng loại và cùng mốc.
- **BR-F19-11 – Không đổi điều kiện sau khi đã cấp:** huy hiệu đã có ít nhất một dòng `member_badges` thì không đổi loại hay mốc (chỉ đổi tên, mô tả, biểu tượng), để huy hiệu cùng mã luôn có cùng ý nghĩa với mọi người đã đạt. Muốn đổi thì ngừng dùng và tạo huy hiệu mới. (trưởng nhóm chốt 02/12)
- **BR-F19-12 – Không xóa huy hiệu:** không xóa cứng (quy tắc mã số 8); thay bằng ngừng dùng (`INACTIVE`). Chỉ chủ chuỗi quản lý danh mục (S3).
- **Tham số:** F19 không có tham số có dấu * trong bản chốt phạm vi; các mốc (nghỉ tối đa 1 ngày, 10 dòng đầu, mốc 1–365) là quy tắc chốt, không đặt trong `system_configs`.
- **Phi chức năng:**
  - NF1: mở M-19 và bảng xếp hạng dưới 2 giây với 10.000 hội viên (đo ở S3-53, Đức Việt).
  - S3: xem BR-F19-09, BR-F19-12.

---

## 5. Bảng dữ liệu liên quan

Nguồn: `erd-v2.dbml` mục 8, migration `V8_01`, `V8_02`, `V4_01`, `V3_01`. **Một migration mới `V9_xx`** (research R1).
File này là **mục F** của SRS; khi xuất SRS, mỗi bảng dưới đây đặt vào mục F của UC ghi ở cột "Dùng ở".

### 5.1. Bảng và cột

#### `badges` (V8_01, thêm `status` ở `V9_xx`)

| Tên cột | Kiểu dữ liệu | Ràng buộc | Ý nghĩa / Ghi chú | Dùng ở |
| --- | --- | --- | --- | --- |
| `id` | `bigint` | PK, Generated Always | | UC-F19.1–4 |
| `code` | `varchar(50)` | NOT NULL, UNIQUE | Chữ in hoa, số, `_`, 3–50 ký tự (kiểm ở DTO). Không sửa sau khi tạo | UC-F19.4 |
| `name` | `varchar(100)` | NOT NULL | Tên hiện cho hội viên | UC-F19.2, 4 |
| `description` | `text` | | Tối đa 500 ký tự (kiểm ở DTO) | UC-F19.2, 4 |
| `icon_url` | `varchar(500)` | | **Khóa biểu tượng** trong danh sách cố định của giao diện (R8), ví dụ `fire`. Rỗng = biểu tượng mặc định | UC-F19.2, 4 |
| `rule` | `jsonb` | NOT NULL; **mới:** CHECK `rule->>'type' IN ('STREAK','CHECKIN_COUNT')` và mốc 1–365 | `{"type":"STREAK","days":N}` hoặc `{"type":"CHECKIN_COUNT","count":N}` (R2) | UC-F19.1, 4 |
| `status` | `varchar(20)` | **Mới.** NOT NULL, DEFAULT `'ACTIVE'`, CHECK IN (`ACTIVE`,`INACTIVE`) | Chỉ huy hiệu `ACTIVE` được cấp mới (BR-F19-04, BR-F19-12) | UC-F19.1, 2, 4 |
| `created_at`, `updated_at` | `timestamptz` | NOT NULL | UTC | |

#### `member_badges` (V8_02, không đổi)

| Tên cột | Kiểu dữ liệu | Ràng buộc | Ý nghĩa / Ghi chú | Dùng ở |
| --- | --- | --- | --- | --- |
| `id` | `bigint` | PK | | UC-F19.1, 2 |
| `member_id` | `bigint` | NOT NULL, FK `members.id` | Bảng con, không có `branch_id` (quy tắc mã số 9) | UC-F19.1 |
| `badge_id` | `bigint` | NOT NULL, FK `badges.id` | | UC-F19.1 |
| `earned_at` | `timestamptz` | NOT NULL | Thời điểm check-in đạt mốc; cấp bù thì thời điểm cấp bù (BR-F19-05) | UC-F19.1, 2 |
| `created_at`, `updated_at` | `timestamptz` | NOT NULL | | |

Ràng buộc: `uq_member_badges_member_badge UNIQUE (member_id, badge_id)` (BR-F19-06, R5).

#### Cột của bảng khác F19 chỉ đọc

| Bảng | Cột | F19 dùng làm gì | Dùng ở |
| --- | --- | --- | --- |
| `checkins` | `member_id`, `checkin_date`, `checked_in_at` | Ngày tập (BR-F19-01), chuỗi, tổng số ngày, bảng xếp hạng | UC-F19.1–3 |
| `members` | `user_id` | Tìm hồ sơ của người đăng nhập (R7) | UC-F19.2, 3 |
| `members` | `home_branch_id`, `full_name`, `status`, `deleted_at` | Phạm vi bảng xếp hạng, tên rút gọn (BR-F19-08, BR-F19-09) | UC-F19.3 |
| `branches` | `name` | Tên chi nhánh trên đầu bảng xếp hạng | UC-F19.3 |

Không có bảng lưu chuỗi ngày tập hay bảng xếp hạng: tính khi truy vấn (thiết kế dữ liệu mục 8; R4, R6).

### 5.2. Chuyển trạng thái

**Huy hiệu (`badges.status`):**

```
(tạo) ──▶ ACTIVE ──ngừng dùng──▶ INACTIVE
             ▲                       │
             └────────dùng lại───────┘   (dùng lại bị chặn 422 nếu trùng điều kiện với huy hiệu ACTIVE khác, BR-F19-10)
```

**Huy hiệu của hội viên (`member_badges`):** chỉ thêm, không sửa, không xóa (BR-F19-06).

### 5.3. Danh mục nạp sẵn (`V9_xx`)

| `code` | `name` | `description` | `rule` | `icon_url` |
| --- | --- | --- | --- | --- |
| `BADGE_CHECKIN_FIRST` | Lần đầu đi tập | Có ngày tập đầu tiên | `{"type":"CHECKIN_COUNT","count":1}` | `rocket` |
| `BADGE_DAYS_010` | 10 ngày tập | Tổng cộng 10 ngày có tập | `{"type":"CHECKIN_COUNT","count":10}` | `star` |
| `BADGE_DAYS_050` | 50 ngày tập | Tổng cộng 50 ngày có tập | `{"type":"CHECKIN_COUNT","count":50}` | `trophy` |
| `BADGE_DAYS_100` | 100 ngày tập | Tổng cộng 100 ngày có tập | `{"type":"CHECKIN_COUNT","count":100}` | `crown` |
| `BADGE_STREAK_07` | Chuỗi 7 ngày tập | Có 7 ngày tập liên tiếp, nghỉ tối đa 1 ngày giữa hai ngày tập | `{"type":"STREAK","days":7}` | `fire` |
| `BADGE_STREAK_30` | Chuỗi 30 ngày tập | Có 30 ngày tập liên tiếp, nghỉ tối đa 1 ngày giữa hai ngày tập | `{"type":"STREAK","days":30}` | `thunderbolt` |
| `BADGE_STREAK_90` | Chuỗi 90 ngày tập | Có 90 ngày tập liên tiếp, nghỉ tối đa 1 ngày giữa hai ngày tập | `{"type":"STREAK","days":90}` | `heart` |

Nạp bằng `ON CONFLICT (code) DO UPDATE SET name, description, rule, icon_url` (R1).

### 5.4. Kiểm tra dữ liệu cần kiểm thử

| Ràng buộc | Kiểm thử |
| --- | --- |
| Một hội viên một huy hiệu một lần | AC-F19.1.1-05 |
| `status` chỉ `ACTIVE`, `INACTIVE` | Kiểm thử migration: chèn `DELETED` bị `CHECK` chặn |
| `rule` sai loại hoặc mốc ngoài 1–365 | Kiểm thử migration: chèn `{"type":"LEVEL"}` hoặc `days: 0` bị chặn; DTO trả `400`/`422` trước đó (AC-F19.4.1-02, -08) |
| Nạp lại danh mục không nhân đôi | Chạy migration trên DB đã có 4 huy hiệu của `R__05`: còn đúng 7 dòng, tên mới |

---

## 6. Tích hợp với chức năng liên quan

> Mục F (dữ liệu) và G (API) của từng UC do bước `plan` sinh ra (`data-model.md`, `contracts/`), ghép vào khi xuất SRS.

- **N5 (S3-14, #292, Minh Quân):** F4 phát `CheckinRecordedEvent` (mã lượt, hội viên, chi nhánh, ngày Việt Nam, thời điểm) sau check-in thành công. F19 nghe bằng `@TransactionalEventListener(phase = AFTER_COMMIT)`, không sửa `CheckinService`.
- **N1 (S3-10, Anh Tú):** route và mục menu cho M-19 (`/member/thanh-tich`, hội viên) và màn quản lý danh mục huy hiệu M-19b (chủ chuỗi). M-19b **chưa có** trong bảng màn hình (kế hoạch Sprint 3 mục 8.3): cần thêm vào bảng và nhờ Anh Tú thêm route.
- **N4 (S3-13, Phú Trọng):** dữ liệu mẫu check-in trải ít nhất 60 ngày, có người tập nghỉ xen kẽ; đổi tên 4 huy hiệu cũ trong `R__05_checkin_huy_hieu.sql` theo BR-F19-04.
- **F4 (Minh Quân):** nguồn dữ liệu `checkins`; F19 chỉ đọc bằng truy vấn trong gói `feature/gamification`, không thêm hàm vào repository của F4.
- **F2 (Đức Việt):** đọc `members.home_branch_id`, `full_name`, `status`, `deleted_at` (chỉ đọc).

---

## 7. API

File này là **mục G** của SRS. Mọi API có `Authorization: Bearer <access_token>`, lỗi trả `ProblemDetail` tiếng Việt.

Vai trò viết tắt: HV = Hội viên, CC = Chủ chuỗi.

| # | Phương thức và đường dẫn | Vai trò | UC |
| --- | --- | --- | --- |
| 1 | `GET /api/v1/me/achievements` | HV | UC-F19.2 (gồm cấp bù UC-F19.1 A2) |
| 2 | `GET /api/v1/me/leaderboard` | HV | UC-F19.3 |
| 3 | `GET /api/v1/badges` | CC | UC-F19.4 |
| 4 | `POST /api/v1/badges` | CC | UC-F19.4 |
| 5 | `PUT /api/v1/badges/{id}` | CC | UC-F19.4 A1 |
| 6 | `POST /api/v1/badges/{id}/deactivate` | CC | UC-F19.4 A2 |
| 7 | `POST /api/v1/badges/{id}/activate` | CC | UC-F19.4 A2 |
| — | Sự kiện `CheckinRecordedEvent` (N5, #292) | Hệ thống | UC-F19.1 |

API 1, 2 **không có tham số** mã hội viên hay chi nhánh: lấy từ token (BR-F19-09).

### 7.1. Thành tích của tôi

`GET /api/v1/me/achievements`

`200 OK` (hôm nay 10/12/2026, ví dụ AC-F19.2.1-01, -03)

```json
{
  "currentStreak": 3,
  "longestStreak": 4,
  "totalDays": 7,
  "lastCheckinDate": "2026-12-09",
  "streakStatus": "SAFE",
  "earned": [
    { "code": "BADGE_CHECKIN_FIRST", "name": "Lần đầu đi tập", "description": "Check-in lần đầu",
      "icon": "rocket", "ruleType": "CHECKIN_COUNT", "threshold": 1, "earnedAt": "2026-11-20T10:30:00Z", "isNew": false }
  ],
  "inProgress": [
    { "code": "BADGE_STREAK_07", "name": "Chuỗi 7 ngày tập", "description": null,
      "icon": "fire", "ruleType": "STREAK", "threshold": 7, "progress": 4 },
    { "code": "BADGE_DAYS_010", "name": "10 ngày tập", "description": null,
      "icon": "star", "ruleType": "CHECKIN_COUNT", "threshold": 10, "progress": 7 }
  ]
}
```

- `streakStatus` (BR-F19-02): `NONE` (chuỗi hiện tại 0), `SAFE` (đã tập hôm nay hoặc hôm qua), `AT_RISK` (ngày tập gần nhất là hôm kia: hôm nay phải tập để giữ chuỗi).

  | Ngày tập gần nhất | `streakStatus` | Giao diện hiện |
  | --- | --- | --- |
  | hôm nay | `SAFE` | "Hôm nay đã tập. Ngày mai được nghỉ" |
  | hôm qua | `SAFE` | "Hôm nay được nghỉ. Ngày mai tập để giữ chuỗi" |
  | hôm kia | `AT_RISK` | "Hôm nay tập để giữ chuỗi" |
  | trước nữa, hoặc chưa tập | `NONE` | "Bắt đầu chuỗi mới hôm nay" |
- `earned`: mọi huy hiệu đã đạt, kể cả `INACTIVE`, mới nhất trước; `isNew = true` khi `earnedAt` trong 7 ngày gần nhất theo giờ Việt Nam (BR-F19-07). `inProgress`: huy hiệu `ACTIVE` chưa đạt, `progress = min(giá trị hiện có, threshold)`, xếp theo phần trăm hoàn thành giảm dần (BR-F19-07).
- Gọi API có thể thêm `member_badges` (cấp bù, BR-F19-05); không phải lỗi khi gọi lặp lại.

Lỗi: `401`; `403` vai trò khác `MEMBER`.

### 7.2. Bảng xếp hạng chi nhánh

`GET /api/v1/me/leaderboard`

`200 OK` (ví dụ AC-F19.3.1-05, -06)

```json
{
  "branchName": "Chi nhánh Cầu Giấy",
  "month": "2026-12",
  "top": [
    { "rank": 1, "displayName": "Tú N.A.", "days": 15, "me": false },
    { "rank": 1, "displayName": "Hà T.T.", "days": 15, "me": false },
    { "rank": 3, "displayName": "Bạn", "days": 12, "me": true }
  ],
  "myRank": 3,
  "myDays": 12
}
```

- `top` tối đa 10 dòng (BR-F19-08). Dòng của người xem có `me = true`, `displayName` = tên rút gọn của chính mình; giao diện hiện thêm nhãn "Bạn".
- Không trả `memberId`, mã hội viên, số điện thoại, email, ảnh (BR-F19-09).
- Chưa tập trong tháng: `myRank = null`, `myDays = 0`.

Lỗi: `401`; `403` vai trò khác `MEMBER`.

### 7.3. Danh sách huy hiệu (quản lý)

`GET /api/v1/badges?status=ACTIVE` – `status` không bắt buộc (`ACTIVE` | `INACTIVE`; bỏ trống = tất cả).

`200 OK`

```json
[
  { "id": 5, "code": "BADGE_STREAK_07", "name": "Chuỗi 7 ngày tập", "description": null, "icon": "fire",
    "ruleType": "STREAK", "threshold": 7, "status": "ACTIVE", "earnedCount": 3,
    "createdAt": "2026-12-06T02:00:00Z", "updatedAt": "2026-12-06T02:00:00Z" }
]
```

Danh mục nhỏ (vài chục dòng) nên không phân trang. Lỗi: `401`, `403`.

### 7.4. Thêm huy hiệu

`POST /api/v1/badges`

```json
{ "code": "BADGE_STREAK_14", "name": "Chuỗi 14 ngày tập", "description": "Giữ chuỗi 14 ngày tập",
  "icon": "fire", "ruleType": "STREAK", "threshold": 14 }
```

Kiểm dữ liệu (Bean Validation, `400`):

| Trường | Ràng buộc |
| --- | --- |
| `code` | Bắt buộc, `^[A-Z0-9_]{3,50}$` |
| `name` | Bắt buộc, không rỗng, tối đa 100 ký tự |
| `description` | Không bắt buộc, tối đa 500 ký tự |
| `icon` | Không bắt buộc; thuộc danh sách `rocket`, `star`, `trophy`, `crown`, `fire`, `thunderbolt`, `heart`, `smile` (R8) |
| `ruleType` | Bắt buộc, `STREAK` hoặc `CHECKIN_COUNT` |
| `threshold` | Bắt buộc, số nguyên |

`201 Created`: như một phần tử ở API 3, `earnedCount = 0`.

Lỗi: `400`; `401`; `403`; `409` mã trùng; `422` mốc ngoài 1–365, trùng điều kiện với huy hiệu `ACTIVE` khác.

### 7.5. Sửa huy hiệu

`PUT /api/v1/badges/{id}` – body như API 4 nhưng **không có `code`** (mã không sửa được).

`200 OK`: như API 3.

Lỗi: `400`; `401`; `403`; `404`; `422` mốc ngoài khoảng, trùng điều kiện, **đổi `ruleType` hoặc `threshold` khi `earnedCount > 0`** (BR-F19-11).

### 7.6. Ngừng dùng, dùng lại

`POST /api/v1/badges/{id}/deactivate`, `POST /api/v1/badges/{id}/activate` – không có body.

`200 OK`: như API 3 với `status` mới. Gọi lại khi đã ở trạng thái đích vẫn trả `200`, không đổi gì.

Lỗi: `401`; `403`; `404`; `422` dùng lại khi trùng điều kiện với huy hiệu `ACTIVE` khác.

### 7.7. Sự kiện vào: `CheckinRecordedEvent` (N5)

Do F4 phát (issue #292); F19 chỉ nghe.

| Trường | Kiểu | Dùng |
| --- | --- | --- |
| `checkinId` | `Long` | Ghi log |
| `memberId` | `Long` | Hội viên cần xét |
| `branchId` | `Long` | Không dùng (ngày tập tính mọi chi nhánh) |
| `checkinDate` | `LocalDate` (giờ Việt Nam) | Ngày tập |
| `checkedInAt` | `OffsetDateTime` | `member_badges.earned_at` |

Nghe bằng `@TransactionalEventListener(phase = AFTER_COMMIT)` + giao dịch mới `REQUIRES_NEW` (research R3). Tên trường chốt theo PR của #292 khi gộp; lệch thì sửa bảng này.

---

## 8. Quyết định và giả định

### 8.1. Làm rõ yêu cầu (Clarifications)

#### Session 2026-12-02

- Q: Chuỗi ngày tập tính thế nào, ngày nghỉ và ngày bảo lưu F15 có làm đứt chuỗi không? → A: Được nghỉ tối đa 1 ngày giữa hai ngày tập; ngày bảo lưu không có ngoại lệ (BR-F19-02).
- Q: Danh sách huy hiệu và cách quản lý? → A: 7 huy hiệu ban đầu (BR-F19-04) và có màn cho chủ chuỗi quản lý danh mục (UC-F19.4).
- Q: Bảng xếp hạng tính theo gì, kỳ nào, hiện tên ra sao? → A: Số ngày tập trong tháng hiện tại, chi nhánh nhà, top 10 + hạng của mình, tên rút gọn (BR-F19-08, BR-F19-09).
- Q: Đạt huy hiệu có gửi thông báo F10 không? → A: Không. Huy hiệu đạt trong 7 ngày gần nhất có nhãn "Mới" trên M-19 (BR-F19-07).
- Q: Huy hiệu mới thêm có cấp bù cho người đã đạt mốc từ trước không? → A: Có, xét lại khi hội viên mở M-19 (BR-F19-05).
- Q: Huy hiệu đã có người đạt có được đổi điều kiện không? → A: Không, chỉ sửa tên, mô tả, biểu tượng (BR-F19-11).
- Q: Hội viên có được tự ẩn mình khỏi bảng xếp hạng không? → A: Không; tên rút gọn là đủ (BR-F19-09).

### 8.2. Giả định cần người duyệt xác nhận

> **Trưởng nhóm xác nhận 02/12:** đồng ý mọi giả định dưới đây. Các giả định này nay là quy tắc của chức năng; khi ghép SRS giữ nguyên mục này.

1. Bảng xếp hạng chỉ có tháng hiện tại, không xem lại tháng trước.
2. Nhân viên (lễ tân, quản lý) không xem thành tích của hội viên trong F19.
3. (Đã chốt ở mục Clarifications: không gửi thông báo F10 khi đạt huy hiệu.)
4. Biểu tượng huy hiệu chọn từ một bộ biểu tượng có sẵn ở giao diện, không tải ảnh lên.
5. Danh mục huy hiệu cần một cột trạng thái `ACTIVE`/`INACTIVE` chưa có trong ERD (bước plan thêm migration `V9_xx`).
