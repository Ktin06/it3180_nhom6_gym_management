# Data model: F19 – Gamification

Nguồn: `erd-v2.dbml` mục 8, migration `V8_01`, `V8_02`, `V4_01`, `V3_01`. **Một migration mới `V9_xx`** (research R1).
File này là **mục F** của SRS; khi xuất SRS, mỗi bảng dưới đây đặt vào mục F của UC ghi ở cột "Dùng ở".

## 1. Bảng và cột

### `badges` (V8_01, thêm `status` ở `V9_xx`)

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

### `member_badges` (V8_02, không đổi)

| Tên cột | Kiểu dữ liệu | Ràng buộc | Ý nghĩa / Ghi chú | Dùng ở |
| --- | --- | --- | --- | --- |
| `id` | `bigint` | PK | | UC-F19.1, 2 |
| `member_id` | `bigint` | NOT NULL, FK `members.id` | Bảng con, không có `branch_id` (quy tắc mã số 9) | UC-F19.1 |
| `badge_id` | `bigint` | NOT NULL, FK `badges.id` | | UC-F19.1 |
| `earned_at` | `timestamptz` | NOT NULL | Thời điểm check-in đạt mốc; cấp bù thì thời điểm cấp bù (BR-F19-05) | UC-F19.1, 2 |
| `created_at`, `updated_at` | `timestamptz` | NOT NULL | | |

Ràng buộc: `uq_member_badges_member_badge UNIQUE (member_id, badge_id)` (BR-F19-06, R5).

### Cột của bảng khác F19 chỉ đọc

| Bảng | Cột | F19 dùng làm gì | Dùng ở |
| --- | --- | --- | --- |
| `checkins` | `member_id`, `checkin_date`, `checked_in_at` | Ngày tập (BR-F19-01), chuỗi, tổng số ngày, bảng xếp hạng | UC-F19.1–3 |
| `members` | `user_id` | Tìm hồ sơ của người đăng nhập (R7) | UC-F19.2, 3 |
| `members` | `home_branch_id`, `full_name`, `status`, `deleted_at` | Phạm vi bảng xếp hạng, tên rút gọn (BR-F19-08, BR-F19-09) | UC-F19.3 |
| `branches` | `name` | Tên chi nhánh trên đầu bảng xếp hạng | UC-F19.3 |

Không có bảng lưu chuỗi ngày tập hay bảng xếp hạng: tính khi truy vấn (thiết kế dữ liệu mục 8; R4, R6).

## 2. Chuyển trạng thái

**Huy hiệu (`badges.status`):**

```
(tạo) ──▶ ACTIVE ──ngừng dùng──▶ INACTIVE
             ▲                       │
             └────────dùng lại───────┘   (dùng lại bị chặn 422 nếu trùng điều kiện với huy hiệu ACTIVE khác, BR-F19-10)
```

**Huy hiệu của hội viên (`member_badges`):** chỉ thêm, không sửa, không xóa (BR-F19-06).

## 3. Danh mục nạp sẵn (`V9_xx`)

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

## 4. Kiểm tra dữ liệu cần kiểm thử

| Ràng buộc | Kiểm thử |
| --- | --- |
| Một hội viên một huy hiệu một lần | AC-F19.1.1-05 |
| `status` chỉ `ACTIVE`, `INACTIVE` | Kiểm thử migration: chèn `DELETED` bị `CHECK` chặn |
| `rule` sai loại hoặc mốc ngoài 1–365 | Kiểm thử migration: chèn `{"type":"LEVEL"}` hoặc `days: 0` bị chặn; DTO trả `400`/`422` trước đó (AC-F19.4.1-02, -08) |
| Nạp lại danh mục không nhân đôi | Chạy migration trên DB đã có 4 huy hiệu của `R__05`: còn đúng 7 dòng, tên mới |
