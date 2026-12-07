---
description: "Danh sách việc F17 – Nhật ký hoạt động"
---

# Tasks: F17 – Nhật ký hoạt động

**Input**: `specs/017-f17-nhat-ky-hoat-dong/` (spec.md, plan.md, research.md, data-model.md, contracts/api.md, quickstart.md)

**Tests**: **Bắt buộc.** Hiến pháp nguyên tắc III và quy tắc mã số 14: mỗi quy tắc nghiệp vụ có kiểm thử JUnit, mỗi kiểm thử mang mã TC ở đầu `@DisplayName`. Viết kiểm thử trước (TDD), chạy thấy đỏ rồi mới viết mã.

**Organization**: theo user story trong spec.md.

## Format: `[ID] [P?] [Story] Mô tả`

- **[P]**: làm song song được (khác file, không chờ việc chưa xong)
- **[Story]**: user story của việc đó

| Nhãn | User story | Ưu tiên | Issue | Người làm |
| --- | --- | --- | --- | --- |
| US1 | US-F17.1.1 Mọi thay đổi quan trọng đều để lại dấu vết (`AuditLogService`, N3) | P1 | S3-12 | Bùi Trần Đức Việt |
| US2 | US-F17.2.1 Chủ chuỗi xem nhật ký toàn chuỗi | P1 | S3-20 | Bùi Trần Đức Việt |
| US3 | US-F17.2.2 Quản lý chi nhánh xem nhật ký chi nhánh mình | P1 | S3-20 | Bùi Trần Đức Việt |
| US4 | US-F17.3.1 Xem giá trị cũ và mới | P2 | S3-20 | Bùi Trần Đức Việt |
| US5 | US-F17.1.2 Thay đổi S9 đang thiếu được bổ sung, nơi cũ chuyển sang hàm chung | P2 | 3 issue cho người giữ mã | Thái Hùng Lân, Phạm Gia Bảo, Nguyễn Trọng Việt |

Đường dẫn: `BE` = `backend/src/main/java/vn/edu/hust/nhom6/gym/feature/`, `BT` = `backend/src/test/java/vn/edu/hust/nhom6/gym/feature/`, `FE` = `frontend/src/features/`.

**Chia PR:** T001–T012 là PR N3 (S3-12, gộp 02/12). T013–T034 là PR S3-20 (có thể tách API và giao diện thành hai PR). T035–T046 là việc của người giữ mã, mỗi người một PR.

---

## Phase 1: Setup (S3-12)

- [ ] T001 Tạo nhánh `feature/N3-audit-log-service` từ `main`; tạo khung gói `BE/auditlog/{entity,repository,service}` và `BT/auditlog/`

---

## Phase 2: Foundational (chặn mọi user story)

- [ ] T002 [P] Entity `AuditLog` trong `BE/auditlog/entity/AuditLog.java` kế thừa `BaseEntity`, ánh xạ data-model.md `AuditLog.userId`, `AuditLog.branchId`, `AuditLog.action`, `AuditLog.entity`, `AuditLog.entityId`, `AuditLog.ip`, và `AuditLog.oldValue`, `AuditLog.newValue` (jsonb bằng `@JdbcTypeCode(SqlTypes.JSON)`, research R6); chỉ có hàm tạo tĩnh `AuditLog.of(...)`, không setter (BR-F17-01). Chạy `./mvnw -B verify` để chắc `ddl-auto = validate` qua
- [ ] T003 [P] `AuditLogRepository extends JpaRepository<AuditLog, Long>` trong `BE/auditlog/repository/AuditLogRepository.java` (chỉ dùng `save`; không có hàm xóa riêng)

**Checkpoint**: entity khớp bảng `audit_logs` có sẵn (V1_04), không migration mới (research R1).

---

## Phase 3: User Story 1 – `AuditLogService.record(...)` (P1) 🎯 MVP, gộp 02/12

**Goal**: một hàm ghi nhật ký dùng chung, đúng chữ ký ở contracts/api.md mục 4.
**Independent Test**: gọi `record(...)` trong một giao dịch kiểm thử, kiểm dòng `audit_logs`.

### Tests (viết trước)

- [ ] T004 [P] [US1] `BT/auditlog/AuditLogServiceIntegrationTest.java` (Testcontainers): TC-F17.1.1-01a (đủ cột, `ip` lấy phần tử đầu của `X-Forwarded-For`), TC-F17.1.1-02a (thao tác lỗi `422` sau khi ghi → không còn dòng), TC-F17.1.1-03a (thiếu `action` → thao tác chính bị hủy), TC-F17.1.1-04a (không có `Authentication` → `user_id`, `ip` rỗng), TC-F17.1.1-05a (khóa `password`, `passwordHash`, `token` bị bỏ, kể cả lồng trong đối tượng con), TC-F17.1.1-06a (gọi ngoài giao dịch → `IllegalTransactionStateException`, không có dòng), TC-F17.1.1-07a (không header → `getRemoteAddr()`)
- [ ] T005 [P] [US1] Thêm vào cùng file: TC-F17.1.1-08a (`oldValue` bằng `newValue` → không ghi) và TC-F17.1.1-02b (dòng ghi xong đọc được ngay bằng JDBC trong cùng giao dịch, research R5 – bảo vệ `ClassRepository.latestLock`)

### Implementation

- [ ] T006 [US1] `AuditLogService` trong `BE/auditlog/service/AuditLogService.java`: hằng số `CREATE`, `UPDATE`, `DELETE`, `DEACTIVATE`, `CANCEL`; hàm `record(action, entity, entityId, branchId, oldValue, newValue)` có `@Transactional(propagation = MANDATORY)` (research R2, R5); kiểm `action`, `entity` theo data-model.md mục 4 (`AuditLog.action`, `AuditLog.entity`)
- [ ] T007 [US1] Trong `AuditLogService`: lấy người thao tác từ `SecurityContextHolder` qua `CurrentUser.from` (research R3), IP từ `RequestContextHolder` (research R4, cắt tối đa 45 ký tự theo data-model.md `AuditLog.ip`)
- [ ] T008 [US1] Trong `AuditLogService`: lọc đệ quy khóa nhạy cảm (BR-F17-05, không phân biệt hoa thường), `Map` rỗng sau lọc thì lưu `null`, bằng nhau thì bỏ qua (research R6); `persist` rồi `flush` ngay (research R5)
- [ ] T009 [US1] Javadoc lớp `AuditLogService` có ví dụ gọi từ contracts/api.md mục 4 và quy ước tên `action` (BR-F17-08), để F11, F12, F13, F14, F15, F18 gọi đúng

### Hoàn tất PR N3

- [ ] T010 `./mvnw -B verify` (đặt `JAVA_TOOL_OPTIONS=-Duser.timezone=Asia/Ho_Chi_Minh`)
- [ ] T011 Tự review theo `docs/guides/checklist-review.md`; PR mô tả rõ "chỉ thêm hàm ghi, chưa có API xem"
- [ ] T012 Sau khi gộp: báo nhóm (Hùng Lân, Gia Bảo, Phú Trọng, Trọng Việt) rằng `AuditLogService` đã có; mở Issue A ở Phase 8 (Issue B, C đã bỏ)

**Checkpoint**: N3 gộp; F11, F15, F13 gọi được `record(...)`.

---

## Phase 4: User Story 2 – Chủ chuỗi xem nhật ký (P1, S3-20)

**Goal**: API danh sách có lọc, phân trang, đúng ngày Việt Nam.
**Independent Test**: chèn dòng mẫu bằng SQL, gọi `GET /api/v1/audit-logs` bằng token chủ chuỗi.

### Tests (viết trước)

- [x] T013 Tạo nhánh `feature/F17-nhat-ky-hoat-dong` từ `main` (sau khi N1 S3-10 và N3 gộp)
- [x] T014 [P] [US2] `BT/auditlog/AuditLogQueryIntegrationTest.java`: TC-F17.2.1-01a (đủ 6 dòng, `created_at` giảm dần, dòng `user_id` rỗng có `actorName` rỗng), TC-F17.2.1-02a (lọc `userId` + `entity`), TC-F17.2.1-03a (dòng 17:30Z ngày 02/12 thuộc ngày 03/12 giờ Việt Nam), TC-F17.2.1-05a (45 dòng, `page=2`, `size=20` → 5 dòng)
- [x] T015 [P] [US2] `BT/auditlog/AuditLogControllerTest.java`: TC-F17.2.1-04a (từ ngày sau đến ngày → 400; 32 ngày → 400; 31 ngày → 200), TC-F17.2.1-05b (`size=101` → 400), TC-F17.2.1-06a (`actorName` = `staff.full_name`; chủ chuỗi thì `users.email`; `changedFields` đúng)

### Implementation

- [x] T016 [P] [US2] DTO `AuditLogFilter`, `AuditLogSummaryDto`, `AuditActorDto` trong `BE/auditlog/dto/` theo contracts/api.md mục 1, 3; validation theo data-model.md mục 4 (`fromDate`, `toDate`, `userId`, `branchId`, `entity`, `action`, `page`, `size`)
- [x] T017 [US2] `AuditLogQueryRepository` trong `BE/auditlog/repository/AuditLogQueryRepository.java`: truy vấn native có tham số theo research R8 (LEFT JOIN `users`, `staff`, `members`, `branches`; `COALESCE` tên; sắp `created_at DESC, id DESC`; đếm tổng); hàm `actors(...)` cho research R9
- [x] T018 [US2] `AuditLogQueryService` trong `BE/auditlog/service/AuditLogQueryService.java`: mặc định 7 ngày, thiếu một đầu theo data-model.md mục 4, kiểm tối đa 31 ngày (`InvalidRequestException` 400 *"Khoảng thời gian không hợp lệ."*), đổi ngày Việt Nam sang khoảng UTC bằng `VnTime.dayStart` (BR-F17-07); tính `changedFields`
- [x] T019 [US2] `AuditLogController` trong `BE/auditlog/controller/AuditLogController.java`: `GET /api/v1/audit-logs`, `GET /api/v1/audit-logs/actors`, `@PreAuthorize("hasAnyRole('SUPER_ADMIN','BRANCH_MANAGER')")`, tài liệu springdoc đủ mã lỗi
- [x] T020 [US2] Request Postman cho kịch bản xem 1, 2, 7, 8 của quickstart.md trong `postman/f17-nhat-ky-hoat-dong.postman_collection.json`

**Checkpoint**: chủ chuỗi lọc được nhật ký qua API.

---

## Phase 5: User Story 3 – Quản lý chi nhánh xem chi nhánh mình (P1, S3-20)

**Goal**: phạm vi chi nhánh ở backend (BR-F17-06).
**Independent Test**: token quản lý chi nhánh A không thấy dòng của B và dòng `branch_id` rỗng.

### Tests (viết trước)

- [x] T021 [P] [US3] Thêm vào `BT/auditlog/AuditLogQueryIntegrationTest.java`: TC-F17.2.2-01a (chỉ 3 dòng của A), TC-F17.2.2-02a (gửi `branchId` = B vẫn chỉ dòng của A), TC-F17.2.2-01b (`/actors` của quản lý A không có người chỉ làm ở B)
- [x] T022 [P] [US3] Thêm vào `BT/auditlog/AuditLogControllerTest.java`: TC-F17.2.2-03a (lễ tân, huấn luyện viên, hội viên → 403; không token → 401), TC-F17.2.2-04a (`PUT`, `DELETE /api/v1/audit-logs/{id}` → 405, dòng không đổi)

### Implementation

- [x] T023 [US3] Trong `AuditLogQueryService`: `BRANCH_MANAGER` thì ghi đè `branchId` = `StaffService.requireBranchId(userId)` và loại dòng `branch_id` rỗng; `SUPER_ADMIN` dùng tham số (research R8)
- [x] T024 [US3] Request Postman cho kịch bản xem 3, 4, 6 của quickstart.md

---

## Phase 6: User Story 4 – Xem chi tiết (P2, S3-20)

**Goal**: xem giá trị cũ, mới của một dòng.
**Independent Test**: `GET /api/v1/audit-logs/{id}` trả `oldValue`, `newValue`, `ip`.

### Tests

- [x] T025 [P] [US4] Thêm vào `BT/auditlog/AuditLogQueryIntegrationTest.java`: TC-F17.3.1-01a (trả đủ `oldValue`, `newValue`), TC-F17.3.1-02a (quản lý A xem dòng của B → 404; id không tồn tại → 404), TC-F17.3.1-03a (dòng `DELETE` có `newValue` rỗng)

### Implementation

- [x] T026 [US4] DTO `AuditLogDetailDto` (contracts/api.md mục 2); hàm `detail(...)` trong `AuditLogQueryService` dùng cùng điều kiện phạm vi của T023; `NotFoundException` *"Nhật ký không tồn tại trên hệ thống."*
- [x] T027 [US4] `GET /api/v1/audit-logs/{id}` trong `AuditLogController`; request Postman cho kịch bản xem 5

---

## Phase 7: Giao diện M-17 `/nhat-ky` (US2, US3, US4)

- [x] T028 [P] [US2] Kiểu dữ liệu `FE/audit-logs/types/audit-logs.ts` và hàm gọi API `FE/audit-logs/api/audit-logs-api.ts` (dùng `services/http.ts`) theo contracts/api.md
- [x] T029 [P] [US2] Bảng nhãn `FE/audit-logs/labels.ts` theo data-model.md mục 2 (research R10); mã chưa có nhãn trả nguyên mã; hàm định dạng tiền theo BR-F17-10
- [x] T030 [US2] `FE/audit-logs/components/AuditLogFilters.tsx`: khoảng ngày (mặc định 7 ngày, chặn quá 31 ngày ở giao diện kèm thông báo), ô chọn người từ `/actors`, ô chọn bảng, hành động; ô chọn chi nhánh chỉ hiện với chủ chuỗi
- [x] T031 [US2] `FE/audit-logs/components/AuditLogTable.tsx`: cột thời điểm (giờ Việt Nam `dd/MM/yyyy HH:mm:ss`), người ("Hệ thống" nếu rỗng), vai trò, chi nhánh, hành động, bảng, mã bản ghi, tóm tắt `changedFields`; trạng thái đang tải, trống (*"Không có nhật ký phù hợp với bộ lọc."*), lỗi; phân trang; dạng thẻ khi rộng dưới 640px
- [x] T032 [US4] `FE/audit-logs/components/AuditLogDetailDialog.tsx`: bảng ba cột tên trường – cũ – mới, tô nổi trường khác nhau, "—" khi thiếu (UC-F17.3 C bước 4, A1)
- [x] T033 [US2] Ghép vào `FE/audit-logs/pages/AuditLogPage.tsx` (thay trang tạm của N1)
- [x] T034 [P] [US2] Vitest `FE/audit-logs/__tests__/`: `it('TC-F17.2.1-06b: …')` nhãn và tên "Hệ thống"; `it('TC-F17.3.1-01b: …')` tô nổi `price`, tiền hiện `1.500.000`; `it('TC-F17.2.1-04b: …')` chặn khoảng 32 ngày

---

## Phase 8: User Story 5 – Việc của người giữ mã (P2, mở issue, không do Đức Việt sửa)

Theo hiến pháp: lỗi, thiếu sót ở mã của người khác thì mở issue cho người giữ mã. Mỗi người một PR, làm sau khi N3 gộp.

**Issue A – Thái Hùng Lân (F3, F5):**

- [ ] T035 [US5] Mở issue cho Thái Hùng Lân gồm T036–T039 **Gom một PR (chốt 02/12):** Hùng Lân làm mọi móc nối vào `InvoiceService.pay()`/`cancel()` (F12 trừ kho, F14 trả lượt và hiện mã, F15 hoàn tất hoặc hủy chuyển nhượng, F17 ghi nhật ký hủy hóa đơn và hoàn tiền) trong **một PR**, ngay khi các hàm được gọi đã gộp (04–05/12), để không có nhiều PR cùng sửa `pay()`.
- [x] T036 [US5] `BE/packagecatalog/service/PackageCatalogService.java` `update`: chụp giá trị trước khi sửa, gọi `record(UPDATE, "packages", …)` chỉ với trường đã đổi; kiểm thử TC-F17.1.2-01a (đổi giá ghi; gửi lại cùng body không ghi)
- [x] T037 [US5] `PackageCatalogService.deactivate`: gọi `record(DEACTIVATE, "packages", …, {"status":"ACTIVE"}, {"status":"INACTIVE"})`; kiểm thử TC-F17.1.2-02a
- [x] T038 [US5] `BE/invoice/service/InvoiceService.java` `cancel`: gọi `record(CANCEL, "invoices", …)` với `status`, `total` (mọi đường do nhân viên kích hoạt, kể cả F15 hủy hóa đơn phí; không đụng `PortalInvoiceService.cancelExpired` của F7); kiểm thử TC-F17.1.2-03a
- [x] T039 [US5] `BE/invoice/service/RefundService.java`: thay `RefundAuditRepository.insertRefund` bằng `record("REFUND", "invoices", …)` giữ nguyên khóa JSON; bỏ tham số `ip` ở `RefundController`; xóa `RefundAuditRepository`; kiểm thử hoàn tiền cũ vẫn qua (TC-F17.1.2-04a). Ghi chú: `RefundService` do Nguyễn Phú Trọng viết; gói `invoice` do Hùng Lân giữ (kế hoạch Sprint 3 mục 4), cần thì hỏi Phú Trọng

**Issue B, Issue C – bỏ (chốt lại 02/12, BR-F17-09):** Phạm Gia Bảo (F8, `ClassRepository`) và Nguyễn Trọng Việt (F9, `TrainerAuditRepository`, `WorkoutLogAuditRepository`) **không** chuyển nơi ghi nhật ký trong Sprint 3. Giữ số T040–T043 để không lệch tham chiếu.

- [-] T040 (bỏ) Mở issue cho Phạm Gia Bảo
- [-] T041 (bỏ) Chuyển `ClassRepository` sang `AuditLogService`
- [-] T042 (bỏ) Mở issue cho Nguyễn Trọng Việt
- [-] T043 (bỏ) Chuyển `TrainerAuditRepository`, `WorkoutLogAuditRepository` sang `AuditLogService`

**Chung:**

- [ ] T044 [US5] Sau khi Issue A gộp: `grep -rn "INSERT INTO audit_logs" backend/src/main/java` chỉ còn trong `BE/auditlog/`, `ClassRepository` (F8), `TrainerAuditRepository`, `WorkoutLogAuditRepository` (F9); không còn `RefundAuditRepository` (BR-F17-09)
- [ ] T045 [US5] Kiểm thử TC-F17.1.2-05a trong `BT/auditlog/AuditLogQueryIntegrationTest.java`: dòng chèn theo định dạng cũ (`REFUND`, `CLASS_BOOKING_LOCK`, `CREATE workout_logs`) vẫn hiện trong danh sách và chi tiết
- [ ] T046 [US5] Ghi ba thay đổi "hạn chế đã biết" ở BR-F17-04 b (ngừng hồ sơ hội viên F2, ngừng lịch lớp, hủy buổi lớp F8) vào phần hạn chế của báo cáo cuối kỳ; thêm mục nợ kỹ thuật: ba nơi F8, F9 còn tự ghi `audit_logs` và hàm thừa `TrainerAuditRepository.insertWorkoutLogCreated` (BR-F17-09)

---

## Phase 9: Polish

- [ ] T047 Chạy `node scripts/export-truy-vet.cjs --check` (không đưa `ma-tran-truy-vet.md` vào PR)
- [ ] T048 `./mvnw -B verify`; `npm run lint && npm test -- --run && npm run build`
- [ ] T049 Đo NF1: sinh 100.000 dòng `audit_logs` bằng `generate_series` trên DB máy, gọi danh sách 31 ngày bằng token chủ chuỗi, ghi thời gian vào báo cáo đo hiệu năng của Đức Việt
- [ ] T050 Tự review theo `docs/guides/checklist-review.md`; chạy lại toàn bộ quickstart.md trên máy và trên staging (kiểm `ip` là IP thật, không phải IP proxy)
- [ ] T051 Code freeze 08/12: trưởng nhóm ghép `spec.md` + `data-model.md` + `contracts/api.md` thành `docs/requirements/srs/dac-ta-use-case-f17-nhat-ky-hoat-dong.md` bằng `HKT/spec-kit/ghep_srs.py`

---

## Dependencies & Execution Order

```
Phase 1 ─▶ Phase 2 ─▶ US1 (N3) ─▶ gộp 02/12 ─┬─▶ US2 ─▶ US3 ─▶ US4 ─▶ Phase 7 (giao diện) ─▶ Phase 9
                                              └─▶ Issue A (Hùng Lân) ──▶ T044, T045
N1 gộp ──────────────────────────────▶ US2
```

- US1 chặn mọi thứ khác; làm và gộp trong 02/12.
- US2 → US3 → US4: cùng `AuditLogQueryService`, làm lần lượt.
- Phase 8 không chặn S3-20: dòng cũ và dòng mới cùng bảng.

## Parallel Example

```text
# Phase 2 song song:
T002 AuditLog entity   |  T003 AuditLogRepository
# Đầu US1 (viết kiểm thử):
T004, T005 AuditLogServiceIntegrationTest
# Đầu US2 song song:
T014 AuditLogQueryIntegrationTest  |  T015 AuditLogControllerTest  |  T016 DTO
# Giao diện song song:
T028 types + api  |  T029 labels  |  T034 Vitest
# Issue A (Hùng Lân) chạy song song với S3-20:
Issue A  |  US2–US4
```

## Implementation Strategy

1. **02/12 (S3-12):** Phase 1–3, mở PR N3, gộp trong ngày. Đây là MVP: các chức năng khác bắt đầu ghi nhật ký được.
2. **03/12 (S3-20 API):** US2, US3, US4 (T013–T027). Có thể mở PR API riêng.
3. **04/12 (S3-20 giao diện):** Phase 7. Mở PR giao diện, hạn gộp 04/12.
4. **03–06/12:** Issue A cho Hùng Lân (Phase 8), trước code freeze 08/12; nên gom vào cùng một PR với các móc nối khác vào `InvoiceService` (F12 trừ kho, F14 trả lượt, F15 chuyển nhượng; trưởng nhóm chốt 02/12).
5. Khớp lịch kế hoạch Sprint 3: S3-12 gộp 02/12; S3-20 làm 03–04/12, gộp 04/12.

## Phase 10: Convergence

- [x] T052 [US2] Giữ người thao tác đã chọn khi đổi khoảng ngày nếu người đó vẫn có trong kết quả /actors. Trong AuditLogFilters.tsx, chỉ bỏ lựa chọn sau khi xác nhận người đó không có trong danh sách của khoảng mới. Kiểm thử TC-F17.2.1-02c đến TC-F17.2.1-02e (T030, AC-F17.2.1-02, BR-F17-07, research R9).
- [x] T053 [US2] Trong audit-dates.ts và AuditLogFilters.tsx, áp dụng mốc ngày mặc định theo giờ Việt Nam khi thiếu một hoặc cả hai mốc. Dùng cùng một khoảng đã suy ra cho danh sách người thao tác và nhật ký, giữ kiểm tra tối đa 31 ngày. Kiểm thử TC-F17.2.1-04c đến TC-F17.2.1-04f (T030, AC-F17.2.1-04, BR-F17-07).
