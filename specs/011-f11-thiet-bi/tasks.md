---
description: "Danh sách việc F11 – Thiết bị"
---

# Tasks: F11 – Thiết bị

**Input**: `specs/011-f11-thiet-bi/` (spec.md, plan.md, research.md, data-model.md, contracts/api.md, quickstart.md)

**Tests**: **Bắt buộc.** Hiến pháp nguyên tắc III và quy tắc mã số 14: mỗi quy tắc nghiệp vụ có kiểm thử JUnit, mỗi kiểm thử mang mã TC ở đầu `@DisplayName` (frontend: đầu `it(...)`). Viết kiểm thử trước (TDD), chạy thấy đỏ rồi mới viết mã.

**Organization**: theo user story trong spec.md. Ba PR, ba issue task: S3-32a (API phòng, gộp trước 03/12), S3-32b (API thiết bị, bảo trì), S3-38 (giao diện).

## Format: `[ID] [P?] [Story] Mô tả`

- **[P]**: làm song song được (khác file, không chờ việc chưa xong)
- **[Story]**: user story của việc đó

| Nhãn | User story | Ưu tiên | PR |
| --- | --- | --- | --- |
| US1 | US-F11.6.1 Chọn phòng từ danh sách | P1 (S3-45 chờ) | S3-32a |
| US2 | US-F11.1.1 Nhân viên xem thiết bị của chi nhánh | P1 | S3-32b |
| US3 | US-F11.2.1 Quản lý khai báo và thanh lý thiết bị | P1 | S3-32b |
| US4 | US-F11.3.1 Nhân viên báo hỏng thiết bị | P1 | S3-32b |
| US5 | US-F11.4.1 Quản lý theo dõi việc sửa thiết bị | P1 | S3-32b |
| US6 | US-F11.4.2 Quản lý tạo lịch bảo trì cho máy đang tốt | P2 | S3-32b |
| US7 | US-F11.5.1 Xem lịch và lịch sử bảo trì | P2 | S3-32b |

Đường dẫn: `BE` = `backend/src/main/java/vn/edu/hust/nhom6/gym/feature/`, `BT` = `backend/src/test/java/vn/edu/hust/nhom6/gym/feature/`, `FE` = `frontend/src/features/`.

---

## Phase 1: Setup

- [x] T001 Tạo nhánh `feature/F11-api-phong` từ `main`; tạo khung gói `BE/facility/{controller,dto,entity,repository,service}` và `BT/facility/`
- [x] T002 [P] Tạo collection `postman/f11-thiet-bi.postman_collection.json` theo khung `quickstart.md` (thêm dần request ở từng phase)

---

## Phase 2: Foundational (chặn mọi user story)

- [x] T003 `FacilityScope` trong `BE/facility/service/FacilityScope.java` (research R4, BR-F11-01): trả chi nhánh người gọi qua `StaffService.requireActiveStaff(userId).branchId()`; chủ chuỗi trả "mọi chi nhánh" hoặc `branchId` tham số; hàm `requireInScope(CurrentUser, branchId)` ném `NotFoundException` khi ngoài phạm vi. Kiểm thử đơn vị `BT/facility/FacilityScopeTest.java`

**Checkpoint**: xác định được chi nhánh người gọi cho mọi API.

---

## Phase 3: US1 – Danh sách phòng (P1) 🎯 PR S3-32a, gộp trước 03/12

**Goal**: `GET /api/v1/rooms` cho M-11 và M-04 (F8).
**Independent Test**: quickstart "Kịch bản phòng" bước 1–4.

### Tests (viết trước)

- [x] T004 [P] [US1] `BT/facility/RoomListIntegrationTest.java`: TC-F11.6.1-01a … TC-F11.6.1-03a (AC-F11.6.1-01 đến -03): chỉ `ACTIVE`, `includeInactive=true`, lễ tân truyền `branchId` khác bị bỏ qua, chủ chuỗi lọc được, hội viên `403`, không token `401`

### Implementation

- [x] T005 [P] [US1] `RoomDto` (record) trong `BE/facility/dto/RoomDto.java` theo data-model.md `rooms.id`, `rooms.branch_id`, `rooms.name`, `rooms.type`, `rooms.capacity`, `rooms.status`
- [x] T006 [US1] `RoomQueryRepository` (native, chỉ đọc) trong `BE/facility/repository/RoomQueryRepository.java`: lọc `branch_id` (hoặc mọi chi nhánh), `status = 'ACTIVE'` trừ khi `includeInactive`, sắp `branch_id, name` (BR-F11-13)
- [x] T007 [US1] `RoomService.list(CurrentUser, Long branchId, boolean includeInactive)` trong `BE/facility/service/RoomService.java` (research R10: nhân viên thường bỏ qua `branchId`)
- [x] T008 [US1] `RoomController` `GET /api/v1/rooms` trong `BE/facility/controller/RoomController.java`, `@PreAuthorize("hasAnyRole('SUPER_ADMIN','BRANCH_MANAGER','RECEPTIONIST','TRAINER')")`
- [x] T009 [US1] Thêm request phòng vào Postman; `./mvnw -B verify`; mở PR S3-32a, nhờ Anh Tú duyệt (và báo Gia Bảo dùng cho S3-45)

**Checkpoint**: PR S3-32a gộp; S3-45 dùng được.

---

## Phase 4: Nền thiết bị và phiếu (thuộc PR S3-32b)

- [x] T010 Tạo nhánh `feature/F11-thiet-bi` từ `main` (sau khi S3-32a gộp)
- [x] T011 [P] Entity `Equipment` + enum `EquipmentStatus` trong `BE/facility/entity/` (kế thừa `BaseEntity`), ánh xạ data-model.md `equipment.*` (đặc biệt `equipment.status`, `equipment.code`, `equipment.room_id`, `equipment.purchased_at`); hàm `markBroken()`, `markMaintenance()`, `markGood()`, `retire()` theo data-model.md mục 2
- [x] T012 [P] Entity `MaintenanceLog` + enum `MaintenanceStatus` trong `BE/facility/entity/`, ánh xạ data-model.md `maintenance_logs.*` (đặc biệt `maintenance_logs.status`, `maintenance_logs.issue`, `maintenance_logs.scheduled_date`, `maintenance_logs.completed_date`, `maintenance_logs.cost`, `maintenance_logs.reported_by`); hàm chuyển trạng thái `schedule(date)`, `start()`, `complete(date, cost)`, `appendBreakdown(text)` ném `ConflictException` khi bước chuyển sai (BR-F11-08)
- [x] T013 [P] Kiểm thử đơn vị bước chuyển `BT/facility/MaintenanceLogTransitionTest.java`: mọi cặp trong BR-F11-08 (hợp lệ và `409`)
- [x] T014 `EquipmentRepository` (có `@Lock(PESSIMISTIC_WRITE) findLockedById`, `existsByCodeAndIdNot`) và `MaintenanceLogRepository` (`findOpenByEquipmentId`) trong `BE/facility/repository/` (research R2, R5)
- [x] T015 `./mvnw -B verify` để chắc `ddl-auto = validate` qua với hai entity mới

---

## Phase 5: US2 – Xem danh sách thiết bị (P1)

**Goal**: danh sách phân trang theo chi nhánh, lọc phòng, trạng thái, từ khóa, kèm phiếu mở.
**Independent Test**: `GET /api/v1/equipment` với dữ liệu mẫu (quickstart bước 15).

- [x] T016 [P] [US2] `BT/facility/EquipmentListIntegrationTest.java`: TC-F11.1.1-01a … TC-F11.1.1-04a (AC-F11.1.1-01 đến -04)
- [x] T017 [P] [US2] `EquipmentDto`, `OpenLogDto` trong `BE/facility/dto/` theo contracts/api.md mục 2
- [x] T018 [US2] `EquipmentQueryRepository.search(...)` (native, research R6) trong `BE/facility/repository/EquipmentQueryRepository.java`: ẩn `RETIRED` khi không lọc trạng thái (BR-F11-06); tìm có tham số, thoát `%`, `_`
- [x] T019 [US2] `EquipmentService.list(...)` trong `BE/facility/service/EquipmentService.java`; `EquipmentController` `GET /api/v1/equipment` trong `BE/facility/controller/EquipmentController.java` (bốn vai trò nhân viên)

---

## Phase 6: US3 – Thêm, sửa, thanh lý (P1)

**Goal**: quản lý khai báo thiết bị; thanh lý là `RETIRED`, có nhật ký.
**Independent Test**: quickstart bước 1–3, 13–14.

- [x] T020 [P] [US3] `BT/facility/EquipmentManageIntegrationTest.java`: TC-F11.2.1-01a … TC-F11.2.1-11a (AC-F11.2.1-01 đến -11), gồm mã trùng với thiết bị `RETIRED`, ngày mua biên, gửi `status` khi sửa bị bỏ qua
- [x] T021 [P] [US3] `EquipmentRequest` (thêm) và `EquipmentUpdateRequest` (sửa, không có `status`, `branchId`) trong `BE/facility/dto/`, Bean Validation theo data-model.md `equipment.name`, `equipment.code`, `equipment.type`, `equipment.purchased_at` (mục 3); `branchId` chỉ ở `EquipmentRequest`
- [x] T022 [US3] `EquipmentService.create/update` (BR-F11-02, BR-F11-03, BR-F11-04): chuẩn hóa mã (R5), kiểm phòng cùng chi nhánh và `ACTIVE` chỉ khi thêm hoặc đổi phòng, chủ chuỗi bắt buộc `branchId` + `BranchLookupService.isActive`; bắt `DataIntegrityViolationException` của `uq_equipment_code` thành `409`
- [x] T023 [US3] `EquipmentService.retire` (BR-F11-06, BR-F11-12): khóa dòng, chặn khi còn phiếu mở (`422`), gọi `AuditLogService.record(...)` của N3 (research R9). Làm sau cùng nếu N3 chưa gộp
- [x] T024 [US3] `POST /api/v1/equipment`, `PUT /api/v1/equipment/{id}`, `POST /api/v1/equipment/{id}/retire` trong `EquipmentController`, `@PreAuthorize` QL, CC

---

## Phase 7: US4 – Báo hỏng (P1)

**Goal**: mọi nhân viên báo hỏng; máy `BROKEN` ngay; gộp vào phiếu hẹn trước của máy tốt.
**Independent Test**: quickstart bước 4–5; AC-F11.3.1-08.

- [x] T025 [P] [US4] `BT/facility/BreakdownIntegrationTest.java`: TC-F11.3.1-01a … TC-F11.3.1-09a (AC-F11.3.1-01 đến -09; -09 chạy thanh lý và báo hỏng song song); TC-F11.3.1-03a chạy hai luồng song song (`ExecutorService` + `CountDownLatch`) và kiểm chỉ một phiếu mở
- [x] T026 [P] [US4] `BreakdownRequest` trong `BE/facility/dto/` theo data-model.md `maintenance_logs.issue`; `MaintenanceLogDto` theo contracts/api.md mục 8 (tên người báo theo research R7)
- [x] T027 [US4] `MaintenanceService.reportBreakdown` trong `BE/facility/service/MaintenanceService.java`: khóa dòng thiết bị (R2); `RETIRED` → `422`; `BROKEN`/`MAINTENANCE` → `409`; `GOOD` có phiếu `SCHEDULED` → gộp (UC-F11.3 A1, trả `200`); không có phiếu → tạo `REPORTED` (`201`); `reported_by` = `users.id` người gọi
- [x] T028 [US4] `POST /api/v1/equipment/{id}/breakdowns` trong `EquipmentController`, `@PreAuthorize` bốn vai trò nhân viên; trả `201` hoặc `200` theo kết quả

---

## Phase 8: US5 – Hẹn ngày, bắt đầu, hoàn tất (P1)

**Goal**: quản lý đưa phiếu đến `DONE`; thiết bị đổi theo.
**Independent Test**: quickstart bước 6–9.

- [x] T029 [P] [US5] `BT/facility/MaintenanceUpdateIntegrationTest.java`: TC-F11.4.1-01a … TC-F11.4.1-10a (AC-F11.4.1-01 đến -10); ngày hoàn tất biên dùng `Clock` cố định và một phiếu có `created_at` lúc 23:30 UTC (06:30 giờ Việt Nam hôm sau) (research R8)
- [x] T030 [P] [US5] `ScheduleRequest`, `CompleteRequest` trong `BE/facility/dto/` theo data-model.md `maintenance_logs.scheduled_date`, `maintenance_logs.completed_date`, `maintenance_logs.cost`
- [x] T031 [US5] `MaintenanceService.schedule/start/complete` (BR-F11-05, BR-F11-08, BR-F11-09, BR-F11-11): khóa dòng thiết bị của phiếu, phiếu ngoài chi nhánh `404`
- [x] T032 [US5] `MaintenanceLogController` trong `BE/facility/controller/MaintenanceLogController.java`: `POST /api/v1/maintenance-logs/{id}/schedule|start|complete`, `@PreAuthorize` QL, CC

---

## Phase 9: US6 – Tạo lịch bảo trì cho máy tốt (P2)

**Goal**: quản lý hẹn bảo trì cho máy không có phiếu mở.
**Independent Test**: quickstart bước 11.

- [x] T033 [P] [US6] `BT/facility/PlanMaintenanceIntegrationTest.java`: TC-F11.4.2-01a … TC-F11.4.2-05a (AC-F11.4.2-01 đến -05)
- [x] T034 [US6] `PlanMaintenanceRequest` theo data-model.md `maintenance_logs.issue`, `maintenance_logs.scheduled_date`; `MaintenanceService.plan` (BR-F11-14) và `POST /api/v1/equipment/{id}/maintenance-logs` trong `EquipmentController`

---

## Phase 10: US7 – Lịch và lịch sử bảo trì (P2)

**Goal**: xem phiếu sắp sửa theo ngày hẹn và lịch sử từng máy; ẩn chi phí với LT, HLV.
**Independent Test**: quickstart bước 10, 12.

- [x] T035 [P] [US7] `BT/facility/MaintenanceQueryIntegrationTest.java`: TC-F11.5.1-01a … TC-F11.5.1-04a (AC-F11.5.1-01 đến -04)
- [x] T036 [US7] `EquipmentQueryRepository.history(...)`, `schedule(...)` (sắp theo BR-F11-10, phiếu chưa hẹn cuối); ẩn `cost` cho `RECEPTIONIST`, `TRAINER` ở mapper (BR-F11-15) — áp cả cho phản hồi của T028
- [x] T037 [US7] `GET /api/v1/equipment/{id}/maintenance-logs` trong `EquipmentController`; `GET /api/v1/maintenance-logs` trong `MaintenanceLogController`
- [x] T038 [US7] Hoàn thiện Postman theo quickstart; `./mvnw -B verify`; mở PR S3-32b, nhờ Anh Tú duyệt

**Checkpoint**: API F11 đủ; giao diện gọi được.

---

## Phase 11: Giao diện M-11 (S3-38, Nguyễn Anh Tú)

- [x] T039 Tạo nhánh `feature/F11-giao-dien-thiet-bi` sau khi N1 (S3-10) gộp; sửa vai trò route `/thiet-bi` trong `route-access.ts` thành QL, LT, HLV, SA, bỏ chữ "chờ SRS" (Anh Tú giữ file này)
- [x] T040 [P] Kiểu dữ liệu `FE/equipment/types/equipment.ts` và hàm gọi API `FE/equipment/api/equipment-api.ts` theo contracts/api.md mục 1–12
- [x] T041 [P] `FE/equipment/components/EquipmentTable.tsx` (bộ lọc phòng, trạng thái, ô tìm; dưới 600px thành thẻ) + kiểm thử `it('TC-F11.1.1-01b: …')`
- [x] T042 [P] `EquipmentForm.tsx` (thêm, sửa; chọn phòng từ `GET /rooms`) và nút thanh lý có hỏi lại
- [x] T043 [P] `BreakdownDialog.tsx` (mọi nhân viên) + kiểm thử hiện thông báo `409`
- [x] T044 [P] `MaintenanceSchedule.tsx` (thẻ "Lịch bảo trì") và `MaintenanceActionDialog.tsx` (hẹn ngày, bắt đầu, hoàn tất; tạo lịch cho máy tốt)
- [x] T045 [P] `MaintenanceHistoryDrawer.tsx`; không hiện cột chi phí khi `cost` rỗng
- [x] T046 Ghép vào `FE/equipment/pages/EquipmentPage.tsx` (thay trang tạm); ẩn nút quản lý với LT, HLV (chỉ là trải nghiệm, backend đã chặn)
- [x] T047 Trạng thái rỗng (chưa có thiết bị, chưa có lịch sử), trạng thái đang tải và lỗi; thử 360px trên Chrome, Edge, Firefox (NF4)
- [x] T048 `npm run lint && npm test -- --run && npm run build`; mở PR S3-38, nhờ Gia Bảo duyệt

---

## Phase 12: Polish và việc ngoài mã F11

- [ ] T049 Ghép `spec.md` + `data-model.md` (mục F) + `contracts/api.md` (mục G) thành `docs/requirements/srs/dac-ta-use-case-f11-thiet-bi.md`
- [ ] T050 Chạy `node scripts/export-truy-vet.cjs --check` (không đưa `ma-tran-truy-vet.md` vào PR)
- [ ] T051 Bình luận vào S3-13 (Phú Trọng) danh sách dữ liệu mẫu ở spec mục 6 giả định 6
- [ ] T052 Tự review theo `docs/guides/checklist-review.md`; chạy lại toàn bộ quickstart.md trên máy

---

## Dependencies & Execution Order

```
Phase 1 ──▶ Phase 2 ──▶ US1 (PR S3-32a, gộp 03/12) ──▶ S3-45 (F8) dùng được
                    └──▶ Phase 4 ──▶ US2 ──▶ US3 (thanh lý chờ N3)
                                    └──▶ US4 ──▶ US5 ──▶ US6 ──▶ US7 ──▶ PR S3-32b
N1 gộp + contracts/api.md ──▶ Phase 11 (giao diện, dữ liệu giả tới khi S3-32b gộp) ──▶ PR S3-38
```

- US1 độc lập, làm đầu tiên vì S3-45 chờ.
- US4 → US5 → US6: cùng `MaintenanceService`, làm lần lượt.
- US2, US3 dùng `EquipmentService`, làm song song được với US4 nếu hai người (hiện một người, làm lần lượt).
- Giao diện bắt đầu 03/12 với dữ liệu giả theo contracts, nối API thật khi S3-32b gộp.

## Parallel Example

```text
# Phase 4 song song:
T011 Equipment entity  |  T012 MaintenanceLog entity  |  T013 kiểm thử bước chuyển
# Viết kiểm thử trước, song song:
T016 EquipmentList  |  T020 EquipmentManage  |  T025 Breakdown  |  T029 MaintenanceUpdate
# Giao diện song song:
T041 EquipmentTable  |  T042 EquipmentForm  |  T043 BreakdownDialog  |  T044 Schedule  |  T045 History
```

## Implementation Strategy

1. **02–03/12 sáng:** Phase 1–3, mở PR S3-32a (API phòng). Gộp trong 03/12.
2. **02–03/12:** Phase 4–10, mở PR S3-32b cuối 03/12.
3. **03–04/12:** Phase 11 (Anh Tú), mở PR S3-38 cuối 04/12.
4. Duyệt chéo: Anh Tú duyệt S3-32a, S3-32b; Gia Bảo duyệt S3-38.

## Phase 13: Convergence

- [ ] T053 Đối chiếu hợp đồng hoàn tất phiếu báo nhầm với người phụ trách API. Khi API cho phép ghi dấu “Báo nhầm” vào đầu nội dung phiếu, nối luồng hoàn tất với chi phí 0 trong `FE/equipment/components/MaintenanceActionDialog.tsx` và kiểm thử dấu này hiện trong lịch sử. API hiện chỉ nhận `completedDate` và `cost`. (T044, UC-F11.4, spec mục 6 giả định 5, contracts/api.md mục 12) (partial).
