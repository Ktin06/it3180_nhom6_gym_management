# Implementation Plan: F19 – Gamification

**Branch**: `019-f19-gamification` (nhánh thật khi code: `feature/F19-gamification`) | **Date**: 2026-12-02 | **Spec**: [spec.md](spec.md)

## Summary

Thêm gói chức năng `gamification` (backend và frontend). Backend nghe `CheckinRecordedEvent` của N5 để cấp huy hiệu; tính chuỗi ngày tập và bảng xếp hạng khi truy vấn từ `checkins`; quản lý danh mục huy hiệu cho chủ chuỗi. Frontend có màn hội viên M-19 `/member/thanh-tich` (thẻ Thành tích, thẻ Bảng xếp hạng) và màn chủ chuỗi M-19b `/huy-hieu`. Một migration `V9_xx` thêm `badges.status` và nạp 7 huy hiệu. Không sửa mã của người khác.

## Technical Context

**Language/Version**: Java 21 (Spring Boot 3), TypeScript (React, Vite, antd)
**Primary Dependencies**: Spring Data JPA, Bean Validation, Spring application events (`@TransactionalEventListener`); `@ant-design/icons` cho biểu tượng huy hiệu
**Storage**: PostgreSQL; Flyway, `ddl-auto = validate`; bảng có sẵn `badges` (V8_01), `member_badges` (V8_02), `checkins` (V4_01); migration mới `V9_xx`
**Testing**: JUnit 5 (lớp thuần `StreakCalculator` không cần Spring) + Testcontainers (`./mvnw -B verify`, cần `JAVA_TOOL_OPTIONS=-Duser.timezone=Asia/Ho_Chi_Minh`); Vitest cho giao diện; Postman collection `postman/f19-gamification.postman_collection.json`
**Target Platform**: máy chủ staging của nhóm; trình duyệt Chrome, Edge, Firefox, rộng từ 360px (M-19 chủ yếu dùng trên điện thoại)
**Project Type**: ứng dụng web (backend + frontend)
**Performance Goals**: NF1 – mỗi API dưới 2 giây với 10.000 hội viên (đo ở S3-53); xét huy hiệu không làm chậm check-in thấy được (vài truy vấn nhỏ)
**Constraints**: S3 – API hội viên không nhận `memberId`, `branchId`; tên người khác rút gọn ở server. Ngày tập theo `Asia/Ho_Chi_Minh` (`VnTime`, `checkins.checkin_date`). Không sửa `CheckinService`, `CheckinRepository`, `MemberPortalController`
**Scale/Scope**: 7 API mới, 1 listener, 1 migration, 2 trang, 33 AC

## Constitution Check

*Kiểm trước Phase 0, kiểm lại sau Phase 1.*

| Nguyên tắc | Kết quả | Ghi chú |
| --- | --- | --- |
| I. `specs/` là bản chuẩn | Đạt | `spec.md` + `data-model.md` (mục F) + `contracts/api.md` (mục G) ghép thành `docs/requirements/srs/dac-ta-use-case-f19-gamification.md` ở code freeze |
| II. Không thêm ngoài phạm vi | Đạt | Tính theo quy tắc, không AI (bản chốt phạm vi dòng 61). Màn quản lý danh mục do trưởng nhóm chốt 02/12; không có điểm đổi quà |
| III. Truy vết được | Đạt | 33 AC có mã; quickstart trỏ AC |
| IV. Bảo mật và tiền | Đạt | Không đụng tiền. Mọi API kiểm vai trò; API hội viên lấy hồ sơ từ token (R7). F19 không có tham số `*` trong bản chốt phạm vi |
| V. Dữ liệu | Đạt | Không xóa cứng (thêm `status`, R1); trạng thái `varchar` + `CHECK`; migration mới dải `V9_xx`, giữ số ở #110; ERD sửa cùng PR |
| VI. Ngôn ngữ | Đạt | Thông báo lỗi tiếng Việt trong spec |

Không có vi phạm cần biện minh.

## Project Structure

### Documentation (this feature)

```text
specs/019-f19-gamification/
├── spec.md              # nghiệp vụ (mục 1–3, A–E, H)
├── plan.md              # file này
├── research.md          # R1–R10
├── data-model.md        # mục F
├── contracts/api.md     # mục G
├── quickstart.md        # kịch bản chạy thử
├── checklists/          # requirements.md (specify) + nghiep-vu.md (bước checklist)
└── tasks.md             # bước tasks
```

### Source Code (repository root)

```text
backend/src/main/resources/db/migration/
└── V9_xx__badges_status_va_danh_muc.sql        # MỚI (R1)

backend/src/main/java/vn/edu/hust/nhom6/gym/feature/gamification/   # MỚI – Gia Bảo
├── controller/
│   ├── GamificationController.java     # /api/v1/me/achievements, /api/v1/me/leaderboard (MEMBER)
│   └── BadgeController.java            # /api/v1/badges (SUPER_ADMIN)
├── dto/ (AchievementsDto, EarnedBadgeDto, BadgeProgressDto, LeaderboardDto, LeaderboardRowDto,
│        BadgeDto, BadgeRequest, BadgeUpdateRequest)
├── entity/ (Badge, BadgeStatus, BadgeRule, RuleType, MemberBadge)
├── repository/
│   ├── BadgeRepository.java
│   ├── MemberBadgeRepository.java      # insertIgnore(...) ON CONFLICT DO NOTHING (R5)
│   └── GamificationQueryRepository.java  # chỉ đọc checkins, members, branches (R4, R6, R7)
├── service/
│   ├── StreakCalculator.java           # lớp thuần, BR-F19-02/03 (R4)
│   ├── DisplayNames.java               # rút gọn tên, BR-F19-09
│   ├── BadgeAwardService.java          # xét, cấp, cấp bù (BR-F19-04/05/06)
│   ├── AchievementService.java         # UC-F19.2
│   ├── LeaderboardService.java         # UC-F19.3
│   └── BadgeCatalogService.java        # UC-F19.4
└── listener/BadgeAwardListener.java    # nghe CheckinRecordedEvent (R3)

backend/src/test/java/.../feature/gamification/   # kiểm thử mang mã TC-F19.x.x-nn
postman/f19-gamification.postman_collection.json

frontend/src/features/gamification/              # MỚI – Trọng Việt (giao diện, chốt 02/12)
├── api/gamification-api.ts
├── components/ (StreakCard, BadgeGrid, BadgeIcon, LeaderboardTable, BadgeFormModal)
├── pages/AchievementsPage.tsx          # M-19, trang tạm có sẵn từ N1
├── pages/BadgeCatalogPage.tsx          # M-19b, cần Anh Tú thêm route (R10)
└── types/gamification.ts
```

**Structure Decision**: gói chức năng mới `gamification` theo ADR 0007. Không sửa file của người khác: đọc `checkins`, `members` bằng truy vấn chỉ đọc trong gói F19; nhận check-in qua sự kiện N5. Hai file dùng chung phải nhờ người giữ: route, menu M-19b (Anh Tú), bỏ 4 dòng huy hiệu trong `R__05` (Phú Trọng, không bắt buộc).

## Phụ thuộc và thứ tự

1. N5 (S3-14, #292, Minh Quân) gộp: có `CheckinRecordedEvent`. Trước đó làm được mọi phần trừ listener; kiểm thử listener tự phát sự kiện giả.
2. Giữ số migration ở #110, gộp migration cùng PR API.
3. N1 (S3-10, Anh Tú): route `/member/thanh-tich` có sẵn; route `/huy-hieu` và mục menu chủ chuỗi cần nhờ thêm.
4. Thứ tự làm: `StreakCalculator` (kiểm thử đơn vị trước) → migration + entity → cấp huy hiệu + listener → API hội viên → API danh mục → giao diện M-19 → M-19b.

## Rủi ro

| Rủi ro | Cách giảm |
| --- | --- |
| Lỗi listener làm API check-in trả 500 dù đã lưu | `try/catch` toàn bộ listener, log `WARN` (R3); kiểm thử AC-F19.1.1-08 |
| Sai ngày ở ranh giới nửa đêm (UTC lệch 7 giờ) | Chỉ dùng `checkin_date` (ngày Việt Nam) và `VnTime.today()`; kiểm thử AC-F19.3.1-04 |
| Lộ tên đầy đủ trên bảng xếp hạng | Rút gọn ở server; kiểm thử AC-F19.3.1-06 đọc JSON thô, không có `full_name`, `memberId` |
| N5 trễ hoặc đổi tên trường | Listener chỉ dùng `memberId`, `checkedInAt`; sửa bảng contracts mục 7 khi #292 gộp |
| Gia Bảo tải cao (3,5), F19 đứng thứ hai trong thứ tự cắt | M-19b là phần cắt đầu tiên nếu thiếu giờ (danh mục đã nạp sẵn bằng migration nên F19 vẫn chạy đủ). Ghi trong tasks.md |

## Complexity Tracking

Không có vi phạm hiến pháp.
