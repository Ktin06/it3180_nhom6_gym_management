---
description: "Danh sách việc F13 – Nhân sự và lương"
---

# Tasks: F13 – Nhân sự và lương

**Input**: `specs/013-f13-nhan-su-luong/` (spec.md, plan.md, research.md, data-model.md, contracts/api.md, quickstart.md)

**Tests**: **Bắt buộc.** Hiến pháp nguyên tắc III và quy tắc mã số 14: mỗi quy tắc nghiệp vụ có kiểm thử JUnit, mỗi kiểm thử mang mã TC ở đầu `@DisplayName` (ví dụ `TC-F13.1.1-01a`). Viết kiểm thử trước (TDD), chạy thấy đỏ rồi mới viết mã. Kiểm thử tích hợp tự tạo dữ liệu, không dựa vào dữ liệu mẫu N4; "bây giờ" dùng `VnTime` giả.

**Organization**: theo user story trong spec.md.

## Format: `[ID] [P?] [Story] Mô tả`

- **[P]**: làm song song được (khác file, không chờ việc chưa xong)
- **[Story]**: user story của việc đó

| Nhãn | User story | Ưu tiên | Issue |
| --- | --- | --- | --- |
| US1 | US-F13.1.1 Xếp ca cho nhân viên | P1 | S3-29 |
| US2 | US-F13.1.2 Sửa hoặc bỏ ca chưa diễn ra | P1 | S3-29 |
| US3 | US-F13.2.1 Ghi vắng, đi muộn, về sớm | P1 | S3-29 |
| US4 | US-F13.3.1 Nhân viên xem ca của mình | P2 | S3-29 |
| US5 | US-F13.4.1 Sửa lương cứng và tỷ lệ hoa hồng | P1 | S3-29 |
| US6 | US-F13.5.1 Tính bảng lương tháng | P1 | S3-31 |
| US7 | US-F13.5.2 Chốt và đánh dấu đã trả | P1 | S3-31 |

Đường dẫn: `BE` = `backend/src/main/java/vn/edu/hust/nhom6/gym/feature/`, `BT` = `backend/src/test/java/vn/edu/hust/nhom6/gym/feature/`, `FE` = `frontend/src/features/`.

**Chia việc cho người làm (Bùi Trần Đức Việt):** S3-29 = T001–T040 (05–06/12, một PR: ca, chấm công, ca của tôi, sửa lương, giao diện M-13a, M-13c). S3-31 = T041–T058 (07–08/12, một PR: bảng lương và M-13b). T059–T064 là việc phối hợp, trưởng nhóm làm. T065–T068 hoàn tất.

---

## Phase 1: Setup

- [x] T001 Tạo nhánh `feature/F13-ca-lam-cham-cong` từ `main` sau khi N1 (S3-10) và N3 (S3-12) gộp; tạo khung gói `BE/hr/{controller,dto,entity,repository,service}`, `BT/hr/`, `FE/hr/{api,components,pages,types}`
- [x] T002 Giữ số migration ở issue #110 (bình luận: số, nội dung "thêm `shifts.deleted_at`", S3-29), rồi tạo `backend/src/main/resources/db/migration/V9_xx__shifts_deleted_at.sql` thêm cột `Shift.deleted_at` theo data-model.md mục 3; cùng commit sửa `docs/design/erd/erd-v2.dbml` (bảng `shifts`) và `docs/design/erd/thiet-ke-du-lieu.md` (dòng `shifts`, lịch sử thay đổi) (research R1)
- [x] T003 [P] Tạo collection `postman/f13-nhan-su-luong.postman_collection.json`, biến `baseUrl`, token QL, CC, LT, HLV; thêm request theo từng API khi làm

---

## Phase 2: Foundational (chặn mọi user story)

- [x] T004 [P] Entity `BE/hr/entity/Shift.java` theo data-model.md `Shift.staff_id`, `Shift.branch_id`, `Shift.start_at`, `Shift.end_at`, `Shift.created_by`, `Shift.deleted_at`; `ShiftRepository` (Spring Data) có hàm tìm ca chưa bỏ theo id, theo chi nhánh và khoảng `start_at`, theo nhân viên và khoảng, và hàm tìm ca chồng giờ (`start_at < :end AND end_at > :start AND deleted_at IS NULL`, trừ một id) (research R3)
- [x] T005 [P] Entity `BE/hr/entity/Attendance.java` + enum `AttendanceStatus` theo data-model.md `Attendance.staff_id`, `Attendance.shift_id` (duy nhất), `Attendance.status`, `Attendance.check_in_at`, `Attendance.check_out_at`; `AttendanceRepository` (tìm theo `shift_id`, theo danh sách `shift_id`)
- [x] T006 [P] Entity `BE/hr/entity/Payroll.java` + enum `PayrollStatus` theo data-model.md `Payroll.month`, `Payroll.base_amount`, `Payroll.commission_amount`, `Payroll.deduction`, `Payroll.total`, `Payroll.status`, `Payroll.branch_id`; `PayrollRepository` (theo chi nhánh + tháng, theo nhân viên + tháng)
- [x] T007 [P] `BE/hr/repository/HrStaffRepository.java` (SQL native, research R2): `listActiveByBranch(branchId)` (nối `users.role`), `findById(id)` (gồm `branch_id`, `status`, `role`, `user_id`, `base_salary`, `commission_rate`), `lockById(id)` (`FOR UPDATE`), `updateSalary(id, baseSalary, rate)` (chỉ data-model.md `staff.base_salary`, `staff.commission_rate`, `updated_at`). Không sửa `staff/repository/StaffLookupRepository.java`
- [x] T008 `BE/hr/service/HrScope.java` (research R11): `resolveBranch(me, branchId)` (QL → `StaffService.requireBranchId`; CC → bắt buộc `branchId`, `400` *"Chủ chuỗi cần chọn chi nhánh."*, không tồn tại `404`; vai trò khác `403`) và `requireSameBranch(me, recordBranchId)`; kiểm thử đơn vị `BT/hr/HrScopeTest.java` (TC-F13.1.1-09a phần vai trò)
- [x] T009 [P] DTO dùng chung `BE/hr/dto/ShiftDto.java`, `AttendanceDto.java` theo contracts/api.md "Đối tượng ca"; hàm dựng trạng thái `NOT_STARTED`/`ON_TIME`/… từ ca + dòng `attendances` + `VnTime.now()` (BR-F13-05) và kiểm thử đơn vị `BT/hr/ShiftDtoTest.java` (TC-F13.2.1-01a, TC-F13.3.1-02a)

**Checkpoint**: migration chạy, entity khớp `ddl-auto=validate`, phạm vi chi nhánh dùng chung sẵn sàng.

---

## Phase 3: User Story 1 – Xếp ca (P1) 🎯 MVP

**Goal**: quản lý xếp ca đúng chi nhánh, không trùng giờ.
**Independent Test**: `POST /api/v1/hr/shifts` với các ca biên; `GET /api/v1/hr/shifts` trả đúng tuần.

### Tests (viết trước)

- [x] T010 [US1] `BT/hr/ShiftServiceIntegrationTest.java` (Testcontainers, `VnTime` giả 05/12/2026 08:00): TC-F13.1.1-01a (lưu UTC, `branch_id`, `created_by`), TC-F13.1.1-02a (tự xếp cho mình), TC-F13.1.1-03a (nhân viên chi nhánh khác, nhân viên INACTIVE → `422`), TC-F13.1.1-04a (bằng giờ, ngược giờ), TC-F13.1.1-05a (ca đã bắt đầu), TC-F13.1.1-06a (trùng 13:00 bị từ chối, nối tiếp 14:00 được), TC-F13.1.1-07a (ca đã bỏ không tính trùng), TC-F13.1.1-10a (lọc tuần, ẩn ca đã bỏ, ẩn chi nhánh khác, thứ tự)
- [x] T011 [US1] `BT/hr/ShiftConcurrencyIntegrationTest.java`: TC-F13.1.1-08a (hai luồng xếp cùng ca, một `201` một `422`, đúng một dòng) (BR-F13-17)
- [x] T012 [P] [US1] `BT/hr/ShiftControllerTest.java` (MockMvc): TC-F13.1.1-09a (LT, HLV, CC gọi POST → `403`), `400` khi thiếu trường, sai `HH:mm`; TC-F13.3.1-04b (API 1) (khoảng 32 ngày, `from > to` → `422`)

### Implementation

- [x] T013 [P] [US1] `BE/hr/dto/ShiftRequest.java` (`staffId`, `date`, `startTime`, `endTime`, Bean Validation theo contracts/api.md mục 2), `ShiftListDto.java`
- [x] T014 [US1] `BE/hr/service/ShiftService.create` và `list` (BR-F13-02, BR-F13-03, BR-F13-08; ghép giờ bằng `VnTime.at`, research R4; khóa `staff` rồi kiểm trùng, research R7); thông báo lỗi đúng chữ ở spec UC-F13.1 E5, định dạng `HH:mm`, `dd/MM/yyyy` giờ Việt Nam
- [x] T015 [US1] `BE/hr/controller/ShiftController.java`: `GET /api/v1/hr/shifts` (QL, CC), `POST /api/v1/hr/shifts` (QL) (contracts/api.md mục 1–2); request Postman

---

## Phase 4: User Story 2 – Sửa, bỏ ca (P1)

**Goal**: sửa giờ, đổi người, bỏ ca chưa bắt đầu; bỏ ca là xóa mềm có nhật ký.
**Independent Test**: `PUT`, `DELETE /api/v1/hr/shifts/{id}` trên ca tương lai và ca đã bắt đầu.

- [x] T016 [US2] Thêm vào `BT/hr/ShiftServiceIntegrationTest.java`: TC-F13.1.2-01a (sửa giờ, không thêm dòng), TC-F13.1.2-02a (đổi người trùng ca người mới → `422`, ca giữ nguyên), TC-F13.1.2-03a (bỏ ca: `deleted_at` có giá trị, dòng còn, `audit_logs` `DELETE` `shifts` với `staffId`, `startAt`, `endAt`), TC-F13.1.2-04a (ca đã bắt đầu → `422`), TC-F13.1.2-05a (ca đã bỏ → `404`), TC-F13.1.2-06a (chi nhánh khác → `403`)
- [x] T017 [US2] `ShiftService.update`, `ShiftService.delete` (BR-F13-04; khóa hai dòng `staff` theo thứ tự `id` khi đổi người, research R7; `AuditLogService.record(DELETE, "shifts", …)`, research R9)
- [x] T018 [US2] `PUT /api/v1/hr/shifts/{id}`, `DELETE /api/v1/hr/shifts/{id}` trong `ShiftController` (contracts/api.md mục 3–4); Postman

---

## Phase 5: User Story 3 – Chấm công (P1)

**Goal**: ghi ngoại lệ vắng, muộn, về sớm; đặt lại đúng giờ.
**Independent Test**: `PUT /api/v1/hr/shifts/{id}/attendance` với các giờ biên.

- [x] T019 [US3] `BT/hr/AttendanceServiceIntegrationTest.java`: TC-F13.2.1-02a (vắng, một dòng), TC-F13.2.1-03a (muộn 06:25 lưu UTC), TC-F13.2.1-04a (thiếu giờ vào, 06:00, 14:00 → `422`), TC-F13.2.1-05a (về sớm 12:30; 06:00, 14:00 → `422`), TC-F13.2.1-06a (sửa, vẫn một dòng), TC-F13.2.1-07a (đặt lại `ON_TIME`, xóa giờ, dòng còn), TC-F13.2.1-08a (ca chưa bắt đầu), TC-F13.2.1-09a (ca đang diễn ra được ghi), TC-F13.2.1-10a (bảng lương nhân viên đó tháng đó `CONFIRMED` → `422`; nhân viên khác cùng tháng chưa chốt vẫn ghi được), TC-F13.2.1-11a (chi nhánh khác `403`, ca đã bỏ `404`)
- [x] T020 [P] [US3] `BE/hr/dto/AttendanceRequest.java` theo contracts/api.md mục 5 (`status` bắt buộc; `checkInTime`, `checkOutTime` `HH:mm`)
- [x] T021 [US3] `BE/hr/service/AttendanceService.record` (BR-F13-06, BR-F13-07, BR-F13-15 phần khóa chấm công; khóa dòng `shifts`, research R7; đọc `PayrollRepository` theo `staff_id` + tháng Việt Nam của ca). Không ghi nhật ký
- [x] T022 [US3] `PUT /api/v1/hr/shifts/{id}/attendance` trong `ShiftController` (QL); Postman

---

## Phase 6: User Story 4 – Ca của tôi (P2)

**Goal**: nhân viên xem ca và chấm công của mình.
**Independent Test**: `GET /api/v1/hr/my-shifts` bằng token LT, HLV, QL, CC.

- [x] T023 [US4] `BT/hr/MyShiftIntegrationTest.java`: TC-F13.3.1-01a (chỉ ca của mình, ẩn ca đã bỏ; tham số `staffId` gửi kèm bị bỏ qua), TC-F13.3.1-02b (bốn trạng thái hiển thị qua API), TC-F13.3.1-03a (CC, hội viên `403`), TC-F13.3.1-04a (khoảng ngày sai `422`)
- [x] T024 [US4] `ShiftService.listMine` (lấy `staff.id` qua `StaffService.requireActiveStaff`) và `BE/hr/controller/MyShiftController.java` `GET /api/v1/hr/my-shifts` (LT, HLV, QL) (contracts/api.md mục 6); Postman

---

## Phase 7: User Story 5 – Sửa lương cứng, tỷ lệ hoa hồng (P1)

**Goal**: danh sách nhân viên; QL sửa lễ tân, huấn luyện viên chi nhánh mình; CC sửa mọi người; có nhật ký.
**Independent Test**: `GET /api/v1/hr/staff`, `PUT /api/v1/hr/staff/{id}/salary` với ba vai trò.

- [x] T025 [US5] `BT/hr/StaffSalaryIntegrationTest.java`: TC-F13.4.1-01a (danh sách, thứ tự, `canEditSalary`), TC-F13.4.1-02a (sửa, `commission_rate = 0.1250`, một dòng `audit_logs` đúng khóa), TC-F13.4.1-04a (tỷ lệ cho lễ tân `422`, không nhật ký), TC-F13.4.1-05a (QL sửa mình `403`; QL sửa `BRANCH_MANAGER` khác `403`), TC-F13.4.1-06a (CC sửa quản lý, người thao tác là CC), TC-F13.4.1-07a (chi nhánh khác `403`), TC-F13.4.1-08a (đổi tỷ lệ, `pt_sessions.commission_amount` cũ không đổi), TC-F13.4.1-09a (gửi giá trị cũ, không nhật ký), TC-F13.4.1-10a (LT, HLV `403`)
- [x] T026 [P] [US5] `BT/hr/StaffSalaryControllerTest.java`: TC-F13.4.1-03a (biên: lương 0, tỷ lệ 0 và 100 → `200`; −1, 100,01, 12,345 → `400`)
- [x] T027 [P] [US5] `BE/hr/dto/StaffSalaryRequest.java` (data-model.md `staff.base_salary`: `@Min(0) @Max(1000000000)`, thêm giới hạn trên mà CHECK của cột không có; `staff.commission_rate` nhập dạng phần trăm, research R10), `StaffSalaryDto.java`, `StaffListDto.java` theo contracts/api.md mục 7–8
- [x] T028 [US5] `BE/hr/service/StaffSalaryService` `list`, `update` (BR-F13-09, BR-F13-10, BR-F13-11; đổi phần trăm ↔ tỷ lệ scale 4; `AuditLogService.record(UPDATE, "staff", …)` chỉ khóa đã đổi, research R9)
- [x] T029 [US5] `BE/hr/controller/StaffSalaryController.java`: `GET /api/v1/hr/staff` (QL, CC), `PUT /api/v1/hr/staff/{id}/salary` (QL, CC); Postman

---

## Phase 8: Giao diện M-13a, M-13c (S3-29)

**Goal**: trang xếp ca, chấm công, sửa lương và trang ca của tôi; rộng từ 360px.
**Independent Test**: Vitest với API giả; chạy tay quickstart.md bước 1–7.

- [x] T030 [P] `FE/hr/types/hr.ts` theo contracts/api.md (đối tượng ca, API 7–8)
- [x] T031 [P] `FE/hr/api/hr-api.ts`: hàm cho API 1–8 qua `services/http.ts`; kiểm thử `hr-api.test.ts` (đúng URL, tham số)
- [x] T032 [P] [US1] `FE/hr/components/WeekNavigator.tsx` (tuần thứ Hai–Chủ nhật, nút trước, sau) và `ShiftWeekTable.tsx` (bảng theo ngày; ở 360px chuyển thành danh sách theo ngày; nhãn trạng thái chấm công như AC-F13.3.1-02)
- [x] T033 [P] [US1] `FE/hr/components/ShiftFormModal.tsx` (xếp, sửa: chọn nhân viên từ API 7, ngày, giờ; hiện lỗi `422` của server); kiểm thử TC-F13.1.1-01b (gửi đúng thân request)
- [x] T034 [P] [US3] `FE/hr/components/AttendanceModal.tsx` (bốn trạng thái; ô giờ vào chỉ hiện với "Đi muộn", giờ ra chỉ với "Về sớm"); kiểm thử TC-F13.2.1-03b
- [x] T035 [P] [US5] `FE/hr/components/StaffSalaryTable.tsx` + `SalaryFormModal.tsx` (ô tỷ lệ chỉ với huấn luyện viên; ẩn nút khi `canEditSalary = false`); kiểm thử TC-F13.4.1-01b
- [x] T036 [US1] `FE/hr/pages/ShiftsPage.tsx` (M-13a): thay trang tạm N1; tab "Ca làm" (QL đủ nút; CC chỉ xem, có ô chọn chi nhánh từ `GET /api/v1/dashboard/branches`), tab "Nhân viên"; menu ca có Sửa, Bỏ ca (hộp xác nhận), Chấm công theo trạng thái `started`
- [x] T037 [US4] `FE/hr/pages/MyShiftsPage.tsx` (M-13c): `WeekNavigator` + `ShiftWeekTable` chỉ xem, không có nút vào ca, ra ca; kiểm thử `MyShiftsPage.test.tsx`

---

## Phase 9: Hoàn tất S3-29

- [ ] T038 Kiểm route: `/nhan-su/ca-lam` cho `BRANCH_MANAGER` **và** `SUPER_ADMIN`, `/ca-cua-toi` cho `RECEPTIONIST`, `TRAINER`, `BRANCH_MANAGER`; nếu N1 chỉ cho QL thì thêm `SUPER_ADMIN` trong PR này và ghi vào mô tả PR (spec §5)
- [ ] T039 `./mvnw -B verify`; `npm run lint && npm test -- --run && npm run build`; chạy tay quickstart.md bước 1–7, 15; đo thời gian API 1 (tuần), 7 trên dữ liệu mẫu staging, ghi vào mô tả PR (NF1, BR-F13-18)
- [ ] T040 Tự review theo `docs/guides/checklist-review.md`; mở PR S3-29, người duyệt Thái Hùng Lân, Nguyễn Trọng Việt (phần đọc `staff`)

---

## Phase 10: User Story 6 – Tính bảng lương (P1, S3-31)

**Goal**: tính lương cứng, hoa hồng (theo ngày tập), khấu trừ ca vắng cho mọi nhân viên chi nhánh.
**Independent Test**: `POST /api/v1/hr/payrolls/calculate`, `GET /api/v1/hr/payrolls` với dữ liệu tháng 11 tự tạo.

**Chờ:** S3-29 gộp. Tạo nhánh `feature/F13-bang-luong` từ `main`.

### Tests (viết trước)

- [x] T041 [P] [US6] `BT/hr/PayrollCalculatorTest.java` (đơn vị, research R5): 6.000.000 × 2 ÷ 24 = 500.000; 5.000.000 × 1 ÷ 26 = 192.308 (TC-F13.5.1-03a); `S = 0` → 0 (TC-F13.5.1-04a); vắng hết → `total` = hoa hồng (TC-F13.5.1-05a); lương 1.000.000.000 × 31 ÷ 31 không tràn
- [x] T042 [US6] `BT/hr/PayrollServiceIntegrationTest.java` (`VnTime` giả 05/12/2026): TC-F13.5.1-01a (công thức đủ và số đếm hiển thị), TC-F13.5.1-02a (buổi tập 30/11 xác nhận 01/12 vào tháng 11; buổi 00:30 ngày 01/12 giờ Việt Nam không vào), TC-F13.5.1-04b (nhân viên không ca, không buổi PT), TC-F13.5.1-06a (ca đã bỏ, ca 22:00 ngày 30/11, ca 01/12), TC-F13.5.1-07a (tính lại ghi đè `DRAFT`, không trùng dòng), TC-F13.5.1-08a (tính lại không đụng `CONFIRMED`), TC-F13.5.1-09a (tháng 2026-12, 2027-01 → `422`), TC-F13.5.1-10a (`branch_id` chép từ `staff`), TC-F13.5.1-11a (LT, HLV `403`)
- [x] T043 [P] [US6] `BT/hr/PayrollControllerTest.java`: `month` sai dạng (`2026-13`, `2026/11`) → `400`; CC thiếu `branchId` → `400`

### Implementation

- [x] T044 [P] [US6] `BE/hr/service/PayrollCalculator.java` (hàm thuần, `long`, research R5)
- [x] T045 [P] [US6] `BE/hr/repository/HrPtSessionRepository.java` (SQL native chỉ đọc, research R6): tổng `commission_amount` và số buổi `DONE` theo `trainer_id` + khoảng `start_at`, gộp `GROUP BY trainer_id` cho danh sách nhân viên; đếm `BOOKED` theo danh sách `trainer_id` + khoảng. Không sửa `trainer/…`
- [x] T046 [P] [US6] `BE/hr/repository/HrPayrollLockRepository.java`: `lockBranch(branchId)` (`SELECT id FROM branches WHERE id = :id FOR UPDATE`, research R7); truy vấn gộp số ca, vắng, muộn, sớm theo nhân viên trong khoảng (research R13)
- [x] T047 [P] [US6] `BE/hr/dto/PayrollMonthRequest.java` (`month` `@Pattern("^[0-9]{4}-(0[1-9]|1[0-2])$")`, data-model.md `Payroll.month`), `PayrollRowDto.java`, `PayrollSheetDto.java` (tổng kiểu `long`, `status` của bảng theo contracts/api.md mục 9)
- [x] T048 [US6] `BE/hr/service/PayrollService.calculate`, `get` (BR-F13-12, BR-F13-13, BR-F13-14; khóa chi nhánh trước; chỉ ghi đè `DRAFT`; `payrolls.branch_id` = `staff.branch_id`)
- [x] T049 [US6] `BE/hr/controller/PayrollController.java`: `GET /api/v1/hr/payrolls` (QL, CC), `POST /api/v1/hr/payrolls/calculate` (QL) (contracts/api.md mục 9–10); Postman

---

## Phase 11: User Story 7 – Chốt, đánh dấu đã trả (P1, S3-31)

**Goal**: khóa số lương; chặn khi còn buổi PT chưa xác nhận; đánh dấu đã trả.
**Independent Test**: `POST /api/v1/hr/payrolls/confirm`, `/mark-paid` theo các trạng thái.

- [x] T050 [US7] Thêm vào `BT/hr/PayrollServiceIntegrationTest.java`: TC-F13.5.2-01a (chốt), TC-F13.5.2-02a (chốt tính lại sau khi chấm công đổi), TC-F13.5.2-03a (còn 2 buổi `BOOKED` → `422` đúng chữ, dòng vẫn `DRAFT`), TC-F13.5.2-04a (chưa tính), TC-F13.5.2-05a (đánh dấu đã trả), TC-F13.5.2-06a (chưa chốt), TC-F13.5.2-08a (CC xem cùng số, ba API ghi `403`), TC-F13.5.2-09a (dòng tổng)
- [x] T051 [US7] `BT/hr/PayrollConcurrencyIntegrationTest.java`: TC-F13.5.2-07a (hai luồng chốt cùng lúc: một `200`, một `422` "đã chốt"; mỗi nhân viên một dòng)
- [x] T052 [US7] `PayrollService.confirm`, `markPaid` (BR-F13-14, BR-F13-15, research R8)
- [x] T053 [US7] `POST /api/v1/hr/payrolls/confirm`, `POST /api/v1/hr/payrolls/mark-paid` trong `PayrollController` (QL) (contracts/api.md mục 11–12); Postman

---

## Phase 12: Giao diện M-13b (S3-31)

- [x] T054 [P] [US6] Thêm vào `FE/hr/types/hr.ts`, `FE/hr/api/hr-api.ts` các hàm API 9–12; kiểm thử URL
- [x] T055 [P] [US6] `FE/hr/components/PayrollTable.tsx`: cột theo BR-F13-14, tiền định dạng `5.800.000 đ`, dòng tổng, nhãn trạng thái "Nháp", "Đã chốt", "Đã trả"; ở 360px cuộn ngang; kiểm thử TC-F13.5.2-09b
- [x] T056 [US7] `FE/hr/pages/PayrollPage.tsx` (M-13b): chọn tháng (mặc định tháng trước), chọn chi nhánh cho CC; nút "Tính lương", "Chốt bảng lương" (hộp xác nhận), "Đánh dấu đã trả" theo `status`; CC không có nút; hiện lỗi `422` của server; kiểm thử `PayrollPage.test.tsx` (nút theo trạng thái, theo vai trò)

---

## Phase 13: Hoàn tất S3-31

- [ ] T057 `./mvnw -B verify`; `npm run lint && npm test -- --run && npm run build`; chạy tay quickstart.md bước 8–14; đo thời gian API 9 trên dữ liệu mẫu staging, ghi vào mô tả PR (NF1, research R13)
- [ ] T058 Tự review theo `docs/guides/checklist-review.md`; mở PR S3-31, người duyệt Thái Hùng Lân, Nguyễn Trọng Việt (phần đọc `pt_sessions`)

---

## Phase 14: Phối hợp chức năng khác (trưởng nhóm, không sửa mã của người khác)

- [x] T059 Đăng issue G1 cho Nguyễn Trọng Việt (F9, `trainer/repository/PtCommissionLookupRepository.java`, nháp ở `HKT/van-de-can-quyet-01-12.md` mục 9.1). Đến 02/12 chưa thấy trên GitHub; hạn trước 05/12 (spec §5, research R12)
- [ ] T060 Nhờ Nguyễn Anh Tú (N1, S3-10) thêm `SUPER_ADMIN` vào route `/nhan-su/ca-lam` và sửa dòng M-13a ở `docs/plans/sprint-3-ke-hoach.md` mục 8 (vai trò "QL, SA"); nếu N1 đã gộp thì để T038 làm
- [ ] T061 Ghi vào S3-13 (N4, Nguyễn Phú Trọng) dữ liệu mẫu F13 ở spec §5: `base_salary` mọi nhân viên, `commission_rate` huấn luyện viên, ca tháng 11–12 có vắng, muộn, về sớm; một buổi PT `BOOKED` đã qua giờ tháng 11
- [ ] T062 Báo Lê Phước Minh Quân (F16): bảng lương F13 cộng hoa hồng mọi chi nhánh của huấn luyện viên, F16 lọc theo chi nhánh của buổi; với v3 một chi nhánh hai số bằng nhau, từ v4 có thể khác (checklist CHK015). Đã chốt 02/12 phương án A: ghi rõ ở BR-F13-12, BR-F16-07, không đổi mã; chỉ cần báo Minh Quân biết câu mới trong spec F16
- [ ] T063 Khi chạy Spec Kit cho F18: liệt kê 12 API F13 vào danh sách kiểm phân quyền chi nhánh của S3-55; ghi rằng chuyển chi nhánh nhân viên không đổi `payrolls.branch_id` đã tính
- [ ] T064 Người duyệt chéo (Thái Hùng Lân, Nguyễn Trọng Việt) đánh dấu `checklists/nghiep-vu.md` trước khi S3-29 bắt đầu code (05/12)

---

## Phase 15: Polish

- [ ] T065 Chạy `node scripts/export-truy-vet.cjs --check` (không đưa `ma-tran-truy-vet.md` vào PR)
- [ ] T066 Ghi vào báo cáo cuối kỳ (mục hạn chế, hướng phát triển): thêm nhân viên, nhân viên tự vào ca, xếp ca hàng loạt, nhân viên xem lương, mở lại bảng lương đã chốt
- [ ] T067 Ở code freeze 08/12: trưởng nhóm thêm mục F13 vào `CONFIG` của `HKT/spec-kit/ghep_srs.py` (bảng → UC theo data-model.md, `g_map` theo contracts/api.md, màn hình M-13a, M-13b, M-13c)
- [ ] T068 Ghép `spec.md` + `data-model.md` (mục F) + `contracts/api.md` (mục G) thành `docs/requirements/srs/dac-ta-use-case-f13-nhan-su-va-luong.md`

---

## Dependencies & Execution Order

```
N1, N3 gộp ──▶ Phase 1 ──▶ Phase 2 ──▶ US1 ──▶ US2 ──▶ US3 ──┬──▶ Phase 8 ──▶ Phase 9 (PR S3-29, 06/12)
                                         │                     │
                                         ├──▶ US4 ─────────────┤
                                         └──▶ US5 ─────────────┘
PR S3-29 gộp + N4 ──▶ US6 ──▶ US7 ──▶ Phase 12 ──▶ Phase 13 (PR S3-31, 08/12)
```

- US1 trước US2, US3: cùng `ShiftService`, `ShiftController`.
- US4, US5 độc lập với US2, US3 (khác service, khác controller), làm song song được sau Phase 2.
- US3 kiểm "bảng lương đã chốt" (BR-F13-15) bằng `PayrollRepository` (T006) có từ Phase 2, nên không phải chờ S3-31.
- US7 cần US6 (`PayrollService.calculate` dùng lại khi chốt).

## Parallel Example

```text
# Phase 2 song song:
T004 Shift  |  T005 Attendance  |  T006 Payroll  |  T007 HrStaffRepository  |  T009 ShiftDto
# Sau Phase 2 (khác file):
T010–T015 (US1)  |  T023–T024 (US4)  |  T025–T029 (US5)
# Giao diện:
T032 WeekNavigator/ShiftWeekTable  |  T033 ShiftFormModal  |  T034 AttendanceModal  |  T035 StaffSalaryTable
# S3-31:
T041 PayrollCalculatorTest  |  T045 HrPtSessionRepository  |  T046 HrPayrollLockRepository  |  T047 DTO
```

## Implementation Strategy

1. **MVP (05/12):** Phase 1–5: xếp, sửa, bỏ ca, chấm công (API).
2. **06/12:** US4, US5, giao diện M-13a, M-13c; mở PR S3-29.
3. **07/12:** US6 (công thức, tính lương). Mốc cắt 12:00 07/12: nếu F13 bị cắt, giữ S3-29, bỏ S3-31 và ghi vào báo cáo.
4. **08/12:** US7, M-13b; mở PR S3-31 trước code freeze 23:59.

---

## Phase 16: Convergence

- [ ] T069 Hiện họ tên và vai trò trên mỗi ca ở M-13c (`FE/hr/pages/MyShiftsPage.tsx`) per BR-F13-08 (partial)
