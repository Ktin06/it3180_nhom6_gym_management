# API contract: F18 – Đa chi nhánh

File này là **mục G** của SRS. Mọi API có `Authorization: Bearer <access_token>`, lỗi trả `ProblemDetail` tiếng Việt.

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

## 1. Danh sách chi nhánh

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

## 2. Chi tiết chi nhánh

`GET /api/v1/branches/{id}` → `200 OK`, một phần tử như mục 1.

Lỗi: `401`, `403`, `404` *"Không tìm thấy chi nhánh."* (không tồn tại; nhân viên xem chi nhánh khác).

## 3. Thêm chi nhánh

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

`201 Created`: phần tử như mục 1, `status = "ACTIVE"`. Ghi nhật ký `CREATE` `branches`.

Lỗi: `400`, `401`, `403`, `409` *"Mã chi nhánh 'CN02' đã tồn tại."*

## 4. Sửa chi nhánh

`PUT /api/v1/branches/{id}` – body như mục 3, gửi đủ các trường sửa được (thay toàn bộ). `code` có trong body thì bị bỏ qua.

`200 OK`: phần tử như mục 1. Ghi nhật ký `UPDATE` với các trường đổi (BR-F18-13). Không đổi gì thì không ghi nhật ký (BR-F17).

Lỗi: `400`, `401`, `403`, `404`.

## 5. Việc dở trước khi ngừng

`GET /api/v1/branches/{id}/open-items`

`200 OK`

```json
{ "branchId": 2, "activeStaff": 3, "openMemberships": 3, "upcomingClassSessions": 1,
  "upcomingPtSessions": 0, "pendingInvoices": 1 }
```

Cách đếm: `data-model.md` mục 3. Gọi được cho chi nhánh `INACTIVE` (để xem lại). Lỗi: `401`, `403`, `404`.

## 6. Ngừng hoạt động

`PUT /api/v1/branches/{id}/deactivate` – không có body.

`200 OK`: phần tử như mục 1, `status = "INACTIVE"`. Ghi nhật ký `UPDATE` trường `status`.

| Mã | Khi nào | Thông báo |
| --- | --- | --- |
| `401`, `403` | Chưa đăng nhập; không phải CC | |
| `404` | Không có chi nhánh | *"Không tìm thấy chi nhánh."* |
| `422` | `code = CN01` | *"Không thể ngừng chi nhánh mặc định, vì hội viên tự đăng ký được gắn vào chi nhánh này."* |
| `422` | Đã `INACTIVE` | *"Chi nhánh đã ngừng hoạt động."* |

## 7. Mở lại

`PUT /api/v1/branches/{id}/activate` – không có body. `200 OK` như mục 1, `status = "ACTIVE"`.

Lỗi: `401`, `403`, `404`, `422` *"Chi nhánh đang hoạt động."*

## 8. Danh mục gói: phần đổi cho chủ chuỗi (S3-25)

`POST /api/v1/packages` – thêm trường `branchId` vào body của F3:

```json
{ "code": "TC-TIME-30", "name": "Toàn chuỗi 30 ngày", "type": "TIME", "durationDays": 30,
  "sessionCount": null, "price": 900000, "description": null, "branchId": null }
```

- CC: `branchId` rỗng = gói toàn chuỗi; có giá trị thì chi nhánh phải tồn tại (`404`) và `ACTIVE` (`422` *"Chi nhánh đã ngừng hoạt động."*).
- QL: `branchId` bị bỏ qua, luôn là chi nhánh mình (BR-F18-04; SRS F3 AC-F3.2.1-04 sửa theo).

`PUT /api/v1/packages/{id}`, `PUT /api/v1/packages/{id}/deactivate`: CC làm được với mọi gói; QL giữ BR-F3-07 (`403` với gói toàn chuỗi, gói chi nhánh khác). Không đổi được `branchId` của gói đã tạo (như `code`, `type`).

`GET /api/v1/packages?branchId=2`: CC lọc gói của chi nhánh 2 **và** gói toàn chuỗi; không gửi thì mọi gói (như hiện nay). QL, LT gửi thì bị bỏ qua. Phần tử đã có `branchId` (rỗng = toàn chuỗi); giao diện hiện nhãn "Toàn chuỗi".

## 9. Check-in hội viên chi nhánh khác (issue F4, F2)

Không đổi đường dẫn, body; phản hồi tra cứu thêm trường tùy chọn `homeBranchName` cho hội viên chi nhánh khác. Đổi điều kiện phạm vi (research R5):

- `GET /api/v1/checkins/search-member?keyword=HV000101`: tìm thấy khi hội viên có `home_branch_id` = chi nhánh nhân viên, **hoặc** `BranchAccessService.canServeVisitingMember(memberId)`. Với hội viên chi nhánh khác, `memberships` chỉ gồm gói có `branchId = null` và phản hồi có thêm `homeBranchName` (`String`, tên chi nhánh gốc từ `branches.name`); với hội viên cùng chi nhánh trường này `null` và bỏ khỏi JSON.
- `POST /api/v1/checkins`: cùng điều kiện; gói dùng được theo `findUsable` (có sẵn).
- `GET /api/v1/members/{id}/avatar`: LT, QL được xem ảnh của hội viên thỏa điều kiện trên.
- Không thỏa: `404` *"Không tìm thấy hội viên."* như hiện nay.
- `GET /api/v1/members?branchId=2`: CC lọc theo `members.home_branch_id`; không gửi thì mọi chi nhánh (như hiện nay); `branchId` không tồn tại trả `404`. QL, LT gửi thì bị bỏ qua (BR-F18-04, BR-F18-05).

## 10. Đặt lớp cho hội viên chi nhánh khác (issue F8)

`POST /api/v1/class-sessions/{id}/bookings`, `GET /api/v1/class-bookings/{id}`, `PUT /api/v1/class-bookings/{id}/cancel` với LT: cho phép khi chi nhánh của LT = chi nhánh buổi học **và** (hội viên thuộc chi nhánh đó **hoặc** `canServeVisitingMember`). Không thỏa: `403` như F8 hiện nay. HV tự đặt: không đổi.

## 11. Báo cáo toàn chuỗi (S3-28)

Bốn API xem và API xuất của F16 không đổi tham số. Đổi ý nghĩa với CC:

| `branchId` | Trước (F16) | Sau (F18) |
| --- | --- | --- |
| Có | Chi nhánh đó | Không đổi |
| Không có | `400` *"Chủ chuỗi cần chọn chi nhánh để xem báo cáo."* | Toàn chuỗi (mọi chi nhánh, kể cả `INACTIVE`) |

Phản hồi thêm trường `scope`: `"BRANCH"` hoặc `"CHAIN"`, và `branch` rỗng khi `scope = "CHAIN"`. File xuất ghi "Toàn chuỗi" ở chỗ tên chi nhánh. QL: không đổi.

## 12. Hàm nội bộ dùng chung (không phải API)

```java
// feature/branch/service/BranchAccessService.java (S3-30)
/** true khi hội viên có gói toàn chuỗi TIME hoặc SESSION ở ACTIVE hoặc FROZEN (BR-F18-07). */
public boolean canServeVisitingMember(Long memberId)
```

Gọi từ `CheckinService` (F4), `MemberService` (F2, ảnh đại diện), `ClassBookingService` (F8). Gộp trước các issue đó.
