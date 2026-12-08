---
description: "Danh sách việc F19 – Gamification"
---

# Tasks: F19 – Gamification

**Input**: `specs/019-f19-gamification/` (spec.md, plan.md, research.md, data-model.md, contracts/api.md, quickstart.md)

**Tests**: **Bắt buộc.** Hiến pháp nguyên tắc III và quy tắc mã số 14: mỗi quy tắc nghiệp vụ có kiểm thử JUnit, mỗi kiểm thử mang mã TC ở đầu `@DisplayName` (ví dụ `TC-F19.1.1-02a: …`). Viết kiểm thử trước (TDD), chạy thấy đỏ rồi mới viết mã.

**Organization**: theo user story trong spec.md.

## Format: `[ID] [P?] [Story] Mô tả`

- **[P]**: làm song song được (khác file, không chờ việc chưa xong)
- **[Story]**: user story của việc đó

| Nhãn | User story | Ưu tiên |
| --- | --- | --- |
| US1 | US-F19.1.1 Hệ thống tự cấp huy hiệu khi hội viên đạt điều kiện | P1 |
| US2 | US-F19.2.1 Hội viên xem chuỗi ngày tập và huy hiệu | P1 |
| US3 | US-F19.3.1 Hội viên xem bảng xếp hạng chi nhánh trong tháng | P1 |
| US4 | US-F19.4.1 Chủ chuỗi quản lý danh mục huy hiệu | P2 (cắt giao diện đầu tiên nếu thiếu giờ) |

Đường dẫn: `BE` = `backend/src/main/java/vn/edu/hust/nhom6/gym/feature/`, `BT` = `backend/src/test/java/vn/edu/hust/nhom6/gym/feature/`, `FE` = `frontend/src/features/`, `MIG` = `backend/src/main/resources/db/migration/`.

Người làm: API (Phase 1–6) Phạm Gia Bảo, 06–07/12; giao diện (Phase 7) Nguyễn Trọng Việt, 07–08/12 (trưởng nhóm chốt 02/12). Duyệt: Nguyễn Anh Tú; Lê Phước Minh Quân duyệt thêm phần nghe sự kiện check-in.

---

## Phase 1: Setup

- [x] T001 Giữ số migration `V9_xx` ở #110 (danh sách giữ số migration); tạo nhánh `feature/F19-gamification` từ `main`; tạo khung gói `BE/gamification/{controller,dto,entity,repository,service,listener}` và `BT/gamification/`
- [x] T002 [P] Tạo collection rỗng `postman/f19-gamification.postman_collection.json` với biến `memberToken`, `adminToken` (quickstart.md)

---

## Phase 2: Foundational (chặn mọi user story)

- [x] T003 [P] Kiểm thử đơn vị trước: `BT/gamification/StreakCalculatorTest.java` – TC-F19.1.1-02a, -03a, -06a; TC-F19.2.1-01a, -02a (chuỗi nghỉ xen 1 ngày, đứt khi nghỉ 2 ngày, ngày bảo lưu không miễn, chuỗi dài nhất, chuỗi hiện tại còn sống khi ngày gần nhất là hôm kia, bằng 0 khi cách 3 ngày, danh sách rỗng). Lớp thuần, không cần Spring
- [x] T004 `BE/gamification/service/StreakCalculator.java` (research R4, BR-F19-02, BR-F19-03): nhận danh sách `LocalDate` tăng dần và `today`, trả `currentStreak`, `longestStreak`, `totalDays`, `lastCheckinDate`, `streakStatus` (`NONE`/`SAFE`/`AT_RISK`, contracts §1). Chạy T003 thấy xanh
- [x] T005 Migration `MIG/V9_xx__badges_status_va_danh_muc.sql` (research R1): thêm data-model.md `badges.status`; thêm `CHECK` cho data-model.md `badges.rule` (loại và mốc 1–365); nạp 7 huy hiệu data-model.md mục 3 bằng `ON CONFLICT (code) DO UPDATE`. Cùng PR: sửa `docs/design/erd/erd-v2.dbml` (thêm `badges.status`, ghi chú `icon_url` là khóa biểu tượng) và `docs/design/erd/thiet-ke-du-lieu.md` mục 8
- [x] T006 [P] Kiểm thử migration `BT/gamification/BadgeMigrationIntegrationTest.java` theo data-model.md mục 4: có đúng 7 huy hiệu `ACTIVE`; chèn `status = 'DELETED'`, `rule` loại `LEVEL` hoặc `days: 0` bị chặn
- [x] T007 [P] Entity `Badge`, `BadgeStatus`, `RuleType`, record `BadgeRule` (`@JdbcTypeCode(SqlTypes.JSON)`, research R2) và `MemberBadge` trong `BE/gamification/entity/`, ánh xạ data-model.md `badges.code`, `badges.name`, `badges.description`, `badges.icon_url`, `badges.rule`, `badges.status`, `member_badges.member_id`, `member_badges.badge_id`, `member_badges.earned_at`. Chạy `./mvnw -B verify` để chắc `ddl-auto = validate` qua
- [x] T008 [P] `BE/gamification/repository/BadgeRepository.java` (tìm theo `status`, theo mã, đếm `earnedCount` theo huy hiệu) và `MemberBadgeRepository.java` có `insertIgnore(memberId, badgeId, earnedAt)` dùng `ON CONFLICT (member_id, badge_id) DO NOTHING` (research R5; ràng buộc trên data-model.md `member_badges.member_id` + `member_badges.badge_id`)
- [x] T009 [P] `BE/gamification/repository/GamificationQueryRepository.java` chỉ đọc (research R4, R6, R7): ngày tập phân biệt của một hội viên (`checkins.checkin_date`); tìm hồ sơ theo `members.user_id`; truy vấn bảng xếp hạng có `RANK()`. **Không** thêm hàm vào `CheckinRepository` (của Minh Quân)
- [x] T010 [P] `BE/gamification/service/DisplayNames.java` + `BT/gamification/DisplayNamesTest.java` – TC-F19.3.1-06a: "Nguyễn Anh Tú" → "Tú N.A."; tên một từ; khoảng trắng thừa (BR-F19-09)

**Checkpoint**: tính chuỗi đúng mọi ví dụ trong spec; bảng có cột mới, danh mục đủ 7 huy hiệu.

---

## Phase 3: User Story 1 – Cấp huy hiệu sau check-in (P1) 🎯 MVP

**Goal**: mỗi lượt check-in đã lưu thì hội viên được cấp đúng huy hiệu vừa đạt, không trùng, không làm hỏng check-in.
**Independent Test**: check-in cho hội viên mới ở `/checkins`, thấy dòng `member_badges` của `BADGE_CHECKIN_FIRST`.

### Tests (viết trước)

- [x] T011 [P] [US1] `BT/gamification/BadgeAwardServiceIntegrationTest.java`: TC-F19.1.1-01a, -02a, -03a, -04a, -05a, -06a, -07a (AC-F19.1.1-01 đến -07), dựng `checkins` trực tiếp bằng SQL, gọi service với `VnTime` cố định
- [x] T012 [P] [US1] `BT/gamification/BadgeAwardListenerIntegrationTest.java`: TC-F19.1.1-08a (listener ném lỗi thì API check-in vẫn thành công, `checkins` còn), TC-F19.1.1-09a (check-in bị từ chối không có `member_badges` mới). Chạy qua `CheckinService.checkin(...)` thật; **cần N5 (#292) đã gộp**

### Implementation

- [x] T013 [US1] `BE/gamification/service/BadgeAwardService.java`: `awardAfterCheckin(memberId, checkedInAt)` so `STREAK` với chuỗi hiện tại, `CHECKIN_COUNT` với tổng số ngày tập; `awardCatchUp(memberId)` so `STREAK` với chuỗi dài nhất, `earned_at` = bây giờ (BR-F19-04, BR-F19-05, BR-F19-06). Chỉ xét data-model.md `badges.status` = `ACTIVE`; ghi `member_badges.earned_at` qua `insertIgnore`
- [x] T014 [US1] `BE/gamification/listener/BadgeAwardListener.java` (research R3): `@TransactionalEventListener(phase = AFTER_COMMIT)` + `@Transactional(propagation = REQUIRES_NEW)`, `try/catch` toàn bộ, log `WARN`. Dùng `memberId`, `checkedInAt` của `CheckinRecordedEvent` (contracts §7). Chạy T011, T012 thấy xanh

**Checkpoint**: check-in cấp huy hiệu đúng; lỗi F19 không ảnh hưởng F4.

---

## Phase 4: User Story 2 – Xem thành tích của tôi (P1)

**Goal**: hội viên thấy chuỗi, tổng số ngày, huy hiệu đã đạt (có nhãn "Mới") và tiến độ; huy hiệu còn thiếu được cấp bù.
**Independent Test**: `GET /api/v1/me/achievements` bằng token hội viên mẫu.

### Tests (viết trước)

- [x] T015 [P] [US2] `BT/gamification/AchievementApiIntegrationTest.java`: TC-F19.2.1-01a đến -07a (AC-F19.2.1-01 đến -07), gồm `403` cho lễ tân, huấn luyện viên, quản lý; `401` không token; không có dòng `notifications` mới (-07)

### Implementation

- [x] T016 [P] [US2] DTO `AchievementsDto`, `EarnedBadgeDto` (`isNew`), `BadgeProgressDto` trong `BE/gamification/dto/` theo contracts §1
- [x] T017 [US2] `BE/gamification/service/AchievementService.java`: tìm hồ sơ từ `CurrentUser` (research R7), gọi `awardCatchUp`, ghép số liệu `StreakCalculator`; nhãn "Mới" khi `earned_at` trong 7 ngày gần nhất theo `VnTime`; huy hiệu chưa đạt chỉ lấy data-model.md `badges.status` = `ACTIVE`, xếp theo phần trăm hoàn thành giảm dần (BR-F19-07)
- [x] T018 [US2] `BE/gamification/controller/GamificationController.java`: `GET /api/v1/me/achievements`, `@PreAuthorize("hasRole('MEMBER')")`, không nhận tham số (BR-F19-09)
- [x] T019 [P] [US2] Thêm request "Thành tích của tôi" vào `postman/f19-gamification.postman_collection.json`

---

## Phase 5: User Story 3 – Bảng xếp hạng chi nhánh (P1)

**Goal**: hội viên thấy top 10 chi nhánh nhà theo số ngày tập trong tháng, hạng của mình, tên người khác rút gọn.
**Independent Test**: `GET /api/v1/me/leaderboard`; đọc JSON thô, không có tên đầy đủ, mã hội viên.

### Tests (viết trước)

- [x] T020 [P] [US3] `BT/gamification/LeaderboardApiIntegrationTest.java`: TC-F19.3.1-01a đến -09a (AC-F19.3.1-01 đến -09). -04a dựng hai lượt 23:30 ngày 30/11 và 06:30 ngày 01/12 giờ Việt Nam; -06a kiểm JSON không có `memberId`, `memberCode`, `phone`, `email`, `fullName`

### Implementation

- [x] T021 [P] [US3] DTO `LeaderboardDto`, `LeaderboardRowDto` trong `BE/gamification/dto/` theo contracts §2 (không có trường định danh người khác)
- [x] T022 [US3] `BE/gamification/service/LeaderboardService.java` (BR-F19-08): chi nhánh nhà lấy từ hồ sơ của người gọi; tháng hiện tại theo `VnTime`; cắt 10 dòng; tìm dòng của mình; rút gọn tên bằng `DisplayNames` trước khi trả
- [x] T023 [US3] Thêm `GET /api/v1/me/leaderboard` vào `GamificationController.java`
- [x] T024 [P] [US3] Thêm request "Bảng xếp hạng" vào collection Postman

---

## Phase 6: User Story 4 – Quản lý danh mục huy hiệu (P2)

**Goal**: chủ chuỗi thêm, sửa, ngừng dùng, dùng lại huy hiệu theo đúng ràng buộc.
**Independent Test**: gọi các API `/api/v1/badges` bằng token chủ chuỗi và token lễ tân.

### Tests (viết trước)

- [x] T025 [P] [US4] `BT/gamification/BadgeCatalogApiIntegrationTest.java`: TC-F19.4.1-01a đến -08a (AC-F19.4.1-01 đến -08), gồm biên mốc 0/1/365/366 và dùng lại khi trùng điều kiện (contracts §6)

### Implementation

- [x] T026 [P] [US4] `BadgeRequest`, `BadgeUpdateRequest`, `BadgeDto` trong `BE/gamification/dto/`: Bean Validation cho data-model.md `badges.code`, `badges.name`, `badges.description`, `badges.icon_url`; danh sách khóa biểu tượng và mẫu mã theo contracts §4. `BadgeUpdateRequest` không có `code`
- [x] T027 [US4] `BE/gamification/service/BadgeCatalogService.java`: mã trùng → `ConflictException` (409); mốc ngoài 1–365, trùng điều kiện với huy hiệu `ACTIVE` khác, đổi loại hoặc mốc khi đã có `member_badges` → `BusinessRuleException` (422) (BR-F19-10, BR-F19-11); ngừng dùng, dùng lại đổi data-model.md `badges.status`, gọi lặp không lỗi (BR-F19-12). Thông báo lỗi đúng chữ trong spec §3.4 D
- [x] T028 [US4] `BE/gamification/controller/BadgeController.java`: 5 API contracts §3–§6, `@PreAuthorize("hasRole('SUPER_ADMIN')")`
- [x] T029 [P] [US4] Thêm 5 request danh mục vào collection Postman

---

## Phase 7: Giao diện (M-19, M-19b) – Nguyễn Trọng Việt

Bắt đầu khi PR API gộp (hoặc dùng dữ liệu giả theo contracts trong lúc chờ). Chỉ sửa trong `FE/gamification/`.

- [x] T030 [P] `FE/gamification/types/gamification.ts`, `FE/gamification/api/gamification-api.ts` theo contracts (dùng `services/http.ts`)
- [x] T031 [P] [US2] `FE/gamification/components/BadgeIcon.tsx` (bảng khóa → biểu tượng `@ant-design/icons`, mặc định khi rỗng hoặc lạ), `StreakCard.tsx` (chuỗi hiện tại, dài nhất, tổng, lời nhắc theo `streakStatus`), `BadgeGrid.tsx` (đã đạt có nhãn "Mới"; chưa đạt có thanh tiến độ `progress/threshold`)
- [x] T032 [P] [US3] `FE/gamification/components/LeaderboardTable.tsx`: tối đa 10 dòng, dòng `me` tô nổi và có nhãn "Bạn", dòng "Chưa có hạng tháng này" khi `myRank` rỗng, trạng thái trống đầu tháng
- [x] T033 [US2] [US3] Thay trang tạm `FE/gamification/pages/AchievementsPage.tsx` (M-19, `/member/thanh-tich`): hai thẻ Thành tích, Bảng xếp hạng; trạng thái đang tải, lỗi, hội viên chưa tập (spec §3.2 D A1). Vitest `AchievementsPage.test.tsx`: `TC-F19.2.1-07b` nhãn "Mới", `TC-F19.3.1-05b` dòng của mình ngoài top 10
- [x] T034 [US4] `FE/gamification/components/BadgeFormModal.tsx` + `FE/gamification/pages/BadgeCatalogPage.tsx` (M-19b): bảng danh mục có `earnedCount`, lọc trạng thái, nút ngừng dùng / dùng lại; ô loại và mốc khóa lại khi `earnedCount > 0`. Vitest `BadgeCatalogPage.test.tsx`: `TC-F19.4.1-05b`. **Cần T036 xong** mới có route
- [x] T035 Kiểm M-19 và M-19b ở bề rộng 360px (bảng xếp hạng không tràn ngang)

---

## Phase 8: Việc ở mã người khác (mở issue, không tự sửa)

- [ ] T036 Nhờ Nguyễn Anh Tú (N1, giữ `router.tsx`, `route-access.ts`, `staff-menu.tsx`): thêm route `/huy-hieu` vai trò `SUPER_ADMIN` trỏ `BadgeCatalogPage`, mục menu "Huy hiệu" (research R10)
- [ ] T037 Nhờ Nguyễn Phú Trọng (N4, giữ `db/seed`): ghi vào S3-13 dữ liệu check-in trải ít nhất 60 ngày có người nghỉ xen kẽ; sau khi T005 gộp thì bỏ 4 dòng `INSERT INTO badges` trong `R__05_checkin_huy_hieu.sql` (research R1)
- [ ] T038 Trưởng nhóm thêm M-19b vào `docs/plans/sprint-3-ke-hoach.md` mục 8.3
- [ ] T044 Nhờ Bùi Trần Đức Việt (S3-53, đo hiệu năng): thêm `GET /api/v1/me/achievements` và `GET /api/v1/me/leaderboard` với 10.000 hội viên vào lượt đo NF1, ngưỡng 2 giây (spec mục 4 Phi chức năng)
- [ ] T039 Khi #292 (N5) gộp: đối chiếu tên trường `CheckinRecordedEvent` với contracts §7; lệch thì báo trưởng nhóm sửa `specs/`

---

## Phase 9: Polish

- [ ] T040 Chạy `node scripts/export-truy-vet.cjs --check` (không đưa `ma-tran-truy-vet.md` vào PR)
- [ ] T041 `JAVA_TOOL_OPTIONS=-Duser.timezone=Asia/Ho_Chi_Minh ./mvnw -B verify`; `npm run lint && npm test -- --run && npm run build`
- [ ] T042 Tự review theo `docs/guides/checklist-review.md`; chạy lại toàn bộ quickstart.md trên máy
- [ ] T043 (Trưởng nhóm, ở code freeze 08/12) Ghép `spec.md` + `data-model.md` (mục F) + `contracts/api.md` (mục G) thành `docs/requirements/srs/dac-ta-use-case-f19-gamification.md` bằng `HKT/spec-kit/ghep_srs.py`

---

## Dependencies & Execution Order

```
Phase 1 ──▶ Phase 2 ──▶ US1 (T011, T013) ──▶ US2 ──▶ US3
                    │        │                        
N5 (#292) gộp ──────┴──▶ T012, T014 (listener)        
                    └──▶ US4 (độc lập với US1–US3)
API gộp ──▶ Phase 7 (giao diện); T036 xong ──▶ T034
```

- `StreakCalculator` (T003–T004) là nền của US1, US2; làm đầu tiên.
- US1 trước US2 vì US2 gọi `awardCatchUp`. US3 chỉ cần Phase 2.
- US4 làm song song được sau Phase 2.
- Chỉ T012, T014 chờ N5; phần còn lại làm được trước khi #292 gộp.

## Parallel Example

```text
# Phase 2 song song:
T003 StreakCalculatorTest | T006 migration test | T007 entity | T008 repository | T009 query repository | T010 DisplayNames
# Viết kiểm thử các US song song:
T011 BadgeAward | T015 Achievement API | T020 Leaderboard API | T025 Catalog API
```

## Implementation Strategy

1. **06/12 (MVP):** Phase 1–3 và US2: tính chuỗi, migration, cấp huy hiệu, API thành tích. Mở PR API (issue S3-34a).
2. **07/12:** US3 (bảng xếp hạng), US4 (API danh mục). Thêm vào PR API hoặc PR thứ hai nếu PR đầu đã gộp.
3. **07–08/12:** Phase 7 giao diện, Nguyễn Trọng Việt: M-19 trước, M-19b sau (issue S3-34b).
4. **Nếu thiếu giờ:** cắt T034 (màn M-19b) trước. Danh mục đã nạp sẵn bằng migration nên hội viên vẫn có đủ 7 huy hiệu; API danh mục vẫn dùng được qua Postman.

---

## Phase 10: Convergence

- [ ] T045 Hiện ngày tập gần nhất trên M-19 (`FE/gamification/components/StreakCard.tsx`) per AC-F19.2.1-01, UC-F19.2 bước 4 (partial)
