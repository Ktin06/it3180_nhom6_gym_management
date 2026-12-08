# API contract: F19 – Gamification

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

## 1. Thành tích của tôi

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

## 2. Bảng xếp hạng chi nhánh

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

## 3. Danh sách huy hiệu (quản lý)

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

## 4. Thêm huy hiệu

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

## 5. Sửa huy hiệu

`PUT /api/v1/badges/{id}` – body như API 4 nhưng **không có `code`** (mã không sửa được).

`200 OK`: như API 3.

Lỗi: `400`; `401`; `403`; `404`; `422` mốc ngoài khoảng, trùng điều kiện, **đổi `ruleType` hoặc `threshold` khi `earnedCount > 0`** (BR-F19-11).

## 6. Ngừng dùng, dùng lại

`POST /api/v1/badges/{id}/deactivate`, `POST /api/v1/badges/{id}/activate` – không có body.

`200 OK`: như API 3 với `status` mới. Gọi lại khi đã ở trạng thái đích vẫn trả `200`, không đổi gì.

Lỗi: `401`; `403`; `404`; `422` dùng lại khi trùng điều kiện với huy hiệu `ACTIVE` khác.

## 7. Sự kiện vào: `CheckinRecordedEvent` (N5)

Do F4 phát (issue #292); F19 chỉ nghe.

| Trường | Kiểu | Dùng |
| --- | --- | --- |
| `checkinId` | `Long` | Ghi log |
| `memberId` | `Long` | Hội viên cần xét |
| `branchId` | `Long` | Không dùng (ngày tập tính mọi chi nhánh) |
| `checkinDate` | `LocalDate` (giờ Việt Nam) | Ngày tập |
| `checkedInAt` | `OffsetDateTime` | `member_badges.earned_at` |

Nghe bằng `@TransactionalEventListener(phase = AFTER_COMMIT)` + giao dịch mới `REQUIRES_NEW` (research R3). Tên trường chốt theo PR của #292 khi gộp; lệch thì sửa bảng này.
