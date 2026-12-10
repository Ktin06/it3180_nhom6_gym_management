---
description: "Danh sách việc F18 – Đa chi nhánh"
---

# Tasks: F18 – Đa chi nhánh

**Input**: `specs/018-f18-da-chi-nhanh/` (spec.md, plan.md, research.md, data-model.md, contracts/api.md, quickstart.md)

**Tests**: **Bắt buộc.** Hiến pháp nguyên tắc III và quy tắc mã số 14: mỗi quy tắc nghiệp vụ có kiểm thử JUnit (Vitest với giao diện), mỗi kiểm thử mang mã TC ở đầu tên hiển thị, ví dụ `@DisplayName("TC-F18.3.1-02a: …")`. Viết kiểm thử trước (TDD), chạy thấy đỏ rồi mới viết mã.

**Organization**: theo user story trong spec.md. Mỗi giai đoạn ghi rõ **người làm** và **issue**. Thành viên chỉ chạy `implement`, `converge` trong khoảng task của mình.

**Điều kiện chung:** họp giữa sprint 04/12 quyết làm F18. Nếu cắt F18 thì không làm task nào dưới đây; đặc tả giữ nguyên.

## Format: `[ID] [P?] [Story] Mô tả`

- **[P]**: làm song song được (khác file, không chờ việc chưa xong)
- **[Story]**: user story của việc đó

| Nhãn | User story | Ưu tiên | Người làm, issue |
| --- | --- | --- | --- |
| US1 | US-F18.1.1 Chủ chuỗi xem các chi nhánh | P1 | Nguyễn Trọng Việt, S3-30 |
| US2 | US-F18.2.1 Chủ chuỗi thêm và sửa chi nhánh | P1 | Nguyễn Trọng Việt, S3-30 |
| US3 | US-F18.3.1 Chủ chuỗi ngừng và mở lại chi nhánh | P2 | Nguyễn Trọng Việt, S3-30 |
| US4 | US-F18.4.1 Chủ chuỗi chọn chi nhánh đang xem | P1 | Nguyễn Anh Tú, S3-42 |
| US5 | US-F18.5.1 Nhân viên chỉ làm việc trong chi nhánh mình | P1 | Nguyễn Trọng Việt, S3-30 (mẫu) và S3-55 (mọi API) |
| US6 | US-F18.6.1 Chủ chuỗi tạo gói dùng toàn chuỗi | P1 | Thái Hùng Lân, S3-25 |
| US7 | US-F18.7.1 Lễ tân bán gói toàn chuỗi | P1 | Thái Hùng Lân, S3-25 |
| US8 | US-F18.7.2 Hội viên dùng gói toàn chuỗi ở chi nhánh khác | P1 | Lê Phước Minh Quân + Bùi Trần Đức Việt (issue F4), Phạm Gia Bảo (issue F8) |
| US9 | US-F18.8.1 Chủ chuỗi xem báo cáo cộng mọi chi nhánh | P2 | Lê Phước Minh Quân, S3-28 |

Đường dẫn: `BE` = `backend/src/main/java/vn/edu/hust/nhom6/gym/feature/`, `BT` = `backend/src/test/java/vn/edu/hust/nhom6/gym/feature/`, `FE` = `frontend/src/`.

---

## Phase 1: Setup (Trọng Việt, S3-30)

- [x] T001 Tạo nhánh `feature/F18-chi-nhanh` từ `main` sau khi N3 (S3-12, `AuditLogService`) đã gộp; tạo khung `BE/branch/{controller,dto,entity}` (gói `repository`, `service` đã có) và `BT/branch/`
- [x] T002 [P] Tạo collection `postman/f18-da-chi-nhanh.postman_collection.json` theo khung `quickstart.md` (thư mục con: chi nhánh, gói toàn chuỗi, hội viên chi nhánh khác, báo cáo)
- [ ] T003 [P] Gửi yêu cầu dữ liệu mẫu vào S3-13 (Phú Trọng) theo giả định A1 của spec: `CN02` `ACTIVE` có quản lý, lễ tân, huấn luyện viên; gói `TC-TIME-30`, `TC-SESSION-10` toàn chuỗi; hội viên `CN01` có gói toàn chuỗi; một buổi lớp `CN02` còn chỗ

---

## Phase 2: Foundational – chặn issue F4, F8 (Trọng Việt, S3-30, gộp sớm nhất trong S3-30)

**Mục đích:** `BranchAccessService` là thứ hai issue người giữ mã cần. Làm và có thể gộp trước phần CRUD (plan "Rủi ro").

- [x] T004 [P] Kiểm thử `BT/branch/BranchAccessServiceTest.java`: `canServeVisitingMember` đúng khi có gói `branch_id` rỗng loại TIME hoặc SESSION ở `ACTIVE`, `FROZEN`; sai khi chỉ có gói riêng, gói toàn chuỗi `UPCOMING`, `PENDING`, `EXPIRED`, gói PT toàn chuỗi (TC-F18.7.2-01a, TC-F18.7.2-03a, TC-F18.7.2-07a)
- [x] T005 Viết truy vấn chỉ đọc có tham số và `BranchAccessService.canServeVisitingMember(Long memberId)` trong `BE/branch/service/BranchAccessService.java` (research R5; đọc data-model.md `memberships.branch_id`), Javadoc ghi ba nơi gọi (F4, F2 ảnh, F8)

**Checkpoint:** issue F4, F8 (Phase 9) bắt đầu được.

---

## Phase 3: User Story 1 – Xem chi nhánh (P1) 🎯 MVP (Trọng Việt, S3-30)

**Goal:** chủ chuỗi xem mọi chi nhánh; nhân viên chỉ chi nhánh mình. **Independent test:** quickstart "quản lý chi nhánh" bước 4.

### Tests

- [x] T006 [P] [US1] Kiểm thử tích hợp `BT/branch/BranchQueryIntegrationTest.java`: CC thấy ba chi nhánh, lọc `status` (TC-F18.1.1-01a); LT `CN02` nhận một phần tử dù gửi `status` (TC-F18.1.1-02a); QL `CN01` xem chi tiết `CN02` → `404` (TC-F18.1.1-03a); HV `403`, không token `401` (TC-F18.1.1-04a)

### Implementation

- [x] T007 [P] [US1] Entity `Branch`, enum `BranchStatus` trong `BE/branch/entity/`, ánh xạ data-model.md `branches.code`, `branches.name`, `branches.address`, `branches.phone`, `branches.open_time`, `branches.close_time`, `branches.capacity`, `branches.status`; giờ đọc, ghi dạng chữ như `BranchLookupRepository` (lỗi VD-13 múi giờ)
- [x] T008 [P] [US1] `BranchRepository` (JPA, có `findForUpdate` khóa `PESSIMISTIC_WRITE`, research R3) trong `BE/branch/repository/BranchRepository.java`
- [x] T009 [P] [US1] `BranchDto` (có `isDefault` = mã `CN01`, giờ dạng `HH:mm`) trong `BE/branch/dto/BranchDto.java` theo contracts mục 1
- [x] T010 [US1] `BranchService.list(me, status)` và `detail(me, id)` trong `BE/branch/service/BranchService.java`: CC mọi chi nhánh; nhân viên qua `StaffService.requireBranchId` (research R11)
- [x] T011 [US1] `BranchController` `GET /api/v1/branches`, `GET /api/v1/branches/{id}` trong `BE/branch/controller/BranchController.java`, `@PreAuthorize` CC, QL, LT, HLV
- [x] T012 [P] [US1] Request Postman mục "Danh sách chi nhánh" (CC, LT `CN02`, HV)

---

## Phase 4: User Story 2 – Thêm, sửa chi nhánh (P1) (Trọng Việt, S3-30)

**Goal:** chủ chuỗi thêm và sửa chi nhánh, có nhật ký. **Independent test:** quickstart bước 1–3.

### Tests

- [x] T013 [P] [US2] Kiểm thử `BT/branch/BranchCommandIntegrationTest.java`: thêm hợp lệ, có dòng `audit_logs` `CREATE` (TC-F18.2.1-01a); mã trùng kể cả chi nhánh `INACTIVE` → `409` (TC-F18.2.1-02a); biên giờ bằng nhau, giờ đóng trước, sức chứa `0`, mã `cn-2` → `400`, giờ đóng sau 1 phút và sức chứa `1` → `201` (TC-F18.2.1-03a); sửa có `code` khác thì mã giữ nguyên, nhật ký ghi cũ và mới (TC-F18.2.1-04a); QL, LT `403`, không token `401` (TC-F18.2.1-06a)
- [x] T014 [P] [US2] Kiểm thử `BT/branch/BranchHoursCheckinTest.java`: sửa giờ đóng thành 21:00 thì check-in 21:30 bị từ chối như F4 (TC-F18.2.1-05a)
- [x] T015 [P] [US2] Kiểm thử đồng thời: hai lần thêm cùng mã cùng lúc → một `201`, một `409` (TC-F18.2.1-02b, NF6)

### Implementation

- [x] T016 [P] [US2] `BranchRequest` với Bean Validation theo bảng contracts mục 3 (đọc data-model.md `branches.code`, `branches.name`, `branches.address`, `branches.phone`, `branches.capacity`; kiểm `closeTime > openTime` bằng ràng buộc mức lớp) trong `BE/branch/dto/BranchRequest.java`
- [x] T017 [US2] `BranchService.create`, `update` trong `BE/branch/service/BranchService.java`: bỏ qua `code` khi sửa; bắt vi phạm `uq_branches_code` → `ConflictException`; gọi `AuditLogService.record` với data-model.md `audit_logs.branch_id` = id chi nhánh (research R12, BR-F18-13)
- [x] T018 [US2] `POST /api/v1/branches`, `PUT /api/v1/branches/{id}` (CC) trong `BE/branch/controller/BranchController.java`
- [x] T019 [P] [US2] Request Postman mục "Thêm, sửa chi nhánh"

---

## Phase 5: User Story 3 – Ngừng, mở lại chi nhánh (P2) (Trọng Việt, S3-30)

**Goal:** chủ chuỗi xem việc dở rồi ngừng; mở lại được. **Independent test:** quickstart bước 5–8.

### Tests

- [x] T020 [P] [US3] Kiểm thử `BT/branch/BranchOpenItemsIntegrationTest.java`: dữ liệu như AC-F18.3.1-01 → đúng năm con số; gói toàn chuỗi không đếm; buổi lớp đã qua, buổi lớp không có chỗ `BOOKED` không đếm (TC-F18.3.1-01a)
- [x] T021 [P] [US3] Kiểm thử `BT/branch/BranchStatusIntegrationTest.java`: ngừng dù còn việc dở, gói và hóa đơn giữ nguyên, nhật ký `UPDATE` (TC-F18.3.1-02a); `CN01` → `422` (TC-F18.3.1-03a); sau khi ngừng, LT `CN02` gọi `GET /checkins/search-member` → `403`, `GET /public/class-branches` không có `CN02`, CC lọc hóa đơn theo `CN02` vẫn được (TC-F18.3.1-04a); mở lại → LT dùng lại được (TC-F18.3.1-05a); ngừng lần hai → `422` (TC-F18.3.1-06a); QL của `CN02` → `403`, không token `401` (TC-F18.3.1-07a); hai lần ngừng đồng thời → một `200`, một `422` (TC-F18.3.1-06b, NF6)

### Implementation

- [x] T022 [P] [US3] `BranchOpenItemsRepository` (năm truy vấn đếm chỉ đọc theo data-model.md mục 3) và `BranchOpenItemsDto` trong `BE/branch/repository/`, `BE/branch/dto/`
- [x] T023 [US3] `BranchService.openItems`, `deactivate`, `activate` trong `BE/branch/service/BranchService.java`: khóa dòng trước khi đọc `branches.status` (data-model.md `branches.status`, research R3); chặn `CN01`; ghi nhật ký với data-model.md `audit_logs.branch_id` = id chi nhánh
- [x] T024 [US3] `GET /api/v1/branches/{id}/open-items`, `PUT /api/v1/branches/{id}/deactivate`, `PUT /api/v1/branches/{id}/activate` (CC) trong `BE/branch/controller/BranchController.java`
- [x] T025 [P] [US3] Request Postman mục "Ngừng, mở lại"

---

## Phase 6: User Story 5 – Phân quyền mẫu (P1) (Trọng Việt, S3-30)

**Goal:** chứng minh BR-F18-04 đến BR-F18-06 trên vài API đại diện; phủ hết mọi API là S3-55 (giai đoạn kiểm thử, dùng bảng "Đầu vào S3-55" bên dưới).

- [x] T026 [P] [US5] Kiểm thử `BT/branch/BranchScopeSampleIntegrationTest.java` với dữ liệu hai chi nhánh: LT `CN02` gọi `GET /invoices`, `GET /checkins` có và không có `branchId=<CN01>` chỉ thấy `CN02` (TC-F18.5.1-01a); QL `CN02` xem, sửa hồ sơ và hủy hóa đơn của `CN01` → `404`/`403` đúng SRS F2, F5 (TC-F18.5.1-02a); CC `GET /invoices` có và không có `branchId` (TC-F18.5.1-03a); CC dashboard `branchId=999` → `404`, thiếu → `400` (TC-F18.5.1-04a); gói toàn chuỗi của hội viên `CN01`: QL `CN01` thấy, QL `CN02` nhận `404` ở `GET /memberships?memberId=` (TC-F18.5.1-05a); HV A gọi `/members/{B}` → `404` (TC-F18.5.1-06a)
- [x] T027 [US5] Phần CC lọc danh sách hội viên của AC-F18.5.1-03 (TC-F18.5.1-03b) để trong issue F2 (T045), không viết ở S3-30

---

## Phase 7: User Story 6 – Gói toàn chuỗi ở danh mục (P1) (Hùng Lân, S3-25)

**Goal:** chủ chuỗi tạo, sửa, ngừng bán gói toàn chuỗi và gói mọi chi nhánh. **Independent test:** quickstart "gói toàn chuỗi" bước 1–2.

- [x] T028 Tạo nhánh `feature/F18-goi-toan-chuoi` từ `main` sau khi S3-30 gộp (cần `Branch`, `BranchLookupService.isActive`)

### Tests

- [x] T029 [P] [US6] Kiểm thử `BT/packagecatalog/ChainPackageIntegrationTest.java`: CC tạo gói `branchId = null`, LT `CN01` và `CN02` thấy khi bán (TC-F18.6.1-01a); CC tạo cho `CN02` → chỉ LT `CN02` thấy, cho `CN03` `INACTIVE` → `422`, cho id không có → `404` (TC-F18.6.1-02a); CC sửa giá, ngừng bán gói đã bán: gói và hóa đơn cũ giữ giá, nhật ký `branch_id` rỗng (TC-F18.6.1-03a); QL `CN01` thấy gói toàn chuỗi, sửa và ngừng → `403` (TC-F18.6.1-04a); LT tạo → `403`, không token `401` (TC-F18.6.1-05a); CC `GET /packages?branchId=2` trả gói `CN02` và gói toàn chuỗi

### Implementation

- [x] T030 [US6] `PackageController`: thêm `SUPER_ADMIN` vào `@PreAuthorize` của `POST`, `PUT /{id}`, `PUT /{id}/deactivate`; `GET` nhận `branchId` không bắt buộc (contracts mục 8) trong `BE/packagecatalog/controller/PackageController.java`
- [x] T031 [US6] `CreatePackageRequest` thêm `branchId` ánh xạ data-model.md `packages.branch_id` (rỗng = toàn chuỗi; chỉ CC dùng, QL bị bỏ qua; riêng task này thêm: không đổi được sau khi tạo) trong `BE/packagecatalog/dto/CreatePackageRequest.java`
- [x] T032 [US6] `PackageCatalogService.create`, `update`, `deactivate`, `search`: CC không gọi `StaffService.requireBranchId`; `findOwnedPackageForUpdate` cho CC qua mọi gói; kiểm chi nhánh `ACTIVE` qua `BranchLookupService.isActive` trước khi ghi data-model.md `packages.branch_id`; ghi nhật ký giá gói toàn chuỗi qua `AuditLogService` (data-model.md `audit_logs.branch_id` rỗng) nếu issue nhật ký giá F3 (F17 BR-F17-04 b) chưa làm (research R6) trong `BE/packagecatalog/service/PackageCatalogService.java`
- [x] T033 [US6] **(Anh Tú, trong S3-42, sau T030–T032)** Giao diện danh mục gói F3: ô chọn phạm vi "Toàn chuỗi / chi nhánh" khi CC tạo gói; nhãn "Toàn chuỗi" và ẩn nút sửa, ngừng với QL (UC-F18.6 A1) trong `FE/features/packages/components/PackageFormModal.tsx`, `FE/features/packages/pages/PackagesPage.tsx` (Anh Tú viết hai file này theo `git log`)
- [x] T034 [P] [US6] **(Anh Tú, S3-42)** Kiểm thử Vitest cho nhãn toàn chuỗi và ô phạm vi (TC-F18.6.1-01b, TC-F18.6.1-04b) trong `FE/features/packages/components/PackageFormModal.test.tsx`
- [x] T035 [P] [US6] Request Postman mục "Gói toàn chuỗi"

---

## Phase 8: User Story 7 – Bán gói toàn chuỗi (P1) (Hùng Lân, S3-25)

**Goal:** chứng minh mã bán, gia hạn có sẵn đúng với gói toàn chuỗi (research R7). Thường **không** cần sửa mã.

- [x] T036 [P] [US7] Kiểm thử `BT/invoice/ChainPackageSaleIntegrationTest.java`: LT `CN02` bán `TC-TIME-30`, thu tiền → `memberships.branch_id` rỗng, `sold_branch_id` và `invoices.branch_id` = `CN02` (TC-F18.7.1-01a; data-model.md `memberships.branch_id`, `memberships.sold_branch_id`); gói riêng `CN01` → `422` (TC-F18.7.1-02a); gói riêng `CN02` `ACTIVE` + gói TIME toàn chuỗi → cả hai `ACTIVE` (TC-F18.7.1-03a); gia hạn gói toàn chuỗi → `UPCOMING` từ ngày sau `end_date`, không vi phạm `uq_one_active_per_type` (TC-F18.7.1-04a; data-model.md `memberships` chỉ mục `uq_one_active_per_type`)
- [x] T037 [P] [US7] Kiểm thử `BT/membership/ChainSessionDeductionTest.java` (Hùng Lân viết trong gói của mình, chỉ gọi API F4, không sửa `BT/checkin/`): gói SESSION toàn chuỗi check-in `CN01` rồi `CN02` cùng ngày chỉ trừ một buổi (TC-F18.7.2-05a); có cả gói SESSION riêng và toàn chuỗi thì trừ gói hết hạn sớm hơn (TC-F18.7.2-08a). Chạy sau khi issue F4 (T041) gộp
- [x] T038 [US7] Nếu T036 hoặc T037 đỏ: sửa trong `BE/membership/` hoặc `BE/invoice/` (Hùng Lân giữ); lỗi nằm trong `CheckinService` thì ghi vào `HKT/van-de-can-quyet-<ngày>.md` và báo trưởng nhóm

---

## Phase 9: User Story 8 – Hội viên đến chi nhánh khác (P1) (issue cho người giữ mã)

**Goal:** lễ tân chi nhánh khác tìm, check-in, đặt lớp cho hội viên có gói toàn chuỗi; không mở thêm gì khác (BR-F18-07). **Cần:** Phase 2 (T005) đã gộp.

### Issue F4 – Lê Phước Minh Quân (`CheckinService`) và Bùi Trần Đức Việt (`MemberService`)

- [ ] T039 Trưởng nhóm mở issue "F18: phục vụ hội viên chi nhánh khác ở check-in và ảnh đại diện" gán Minh Quân (phần F4) và Đức Việt (phần F2), nội dung từ T040–T051; nháp trong `HKT/spec-kit/issue-nhap-f18.md`
- [x] T040 [P] [US8] (Minh Quân) Kiểm thử `BT/checkin/VisitingMemberCheckinIntegrationTest.java`: tìm theo mã và số điện thoại đầy đủ ra hội viên `CN01` có gói toàn chuỗi, chỉ có gói toàn chuỗi trong kết quả (TC-F18.7.2-01a); check-in, check-out ở `CN02`, lượt có `branch_id` = `CN02`, lịch sử `CN01` không có (TC-F18.7.2-02a); hội viên chỉ có gói riêng hoặc gói toàn chuỗi `EXPIRED` → `404` (TC-F18.7.2-03b); gói toàn chuỗi `FROZEN` → tìm thấy, check-in trả câu bảo lưu của F4 (TC-F18.7.2-07b)
- [x] T041 [US8] (Minh Quân) `CheckinService.search`, `checkin`: thay `requireInBranch` bằng "hồ sơ trong chi nhánh **hoặc** `BranchAccessService.canServeVisitingMember`"; lọc `held` còn gói `branchId == null` với hội viên chi nhánh khác (contracts mục 9) trong `BE/checkin/service/CheckinService.java`
- [x] T042 [US8] (Minh Quân) Sửa SRS F4 (UC-F4.1 bước 4, UC-F4.2 bước 3) bỏ câu "tra cứu và check-in liên chi nhánh để đến v4", trỏ BR-F18-07, trong `docs/requirements/srs/dac-ta-use-case-f4-check-in-tai-quay.md` cùng PR
- [x] T043 [P] [US8] (Đức Việt) Kiểm thử `BT/member/VisitingMemberAvatarTest.java`: LT `CN02` xem ảnh hội viên `CN01` có gói toàn chuỗi → `200`; không có → `404`; LT `CN02` xem chi tiết, sửa hồ sơ, chỉ số cơ thể → `404` (TC-F18.7.2-04a)
- [x] T044 [US8] (Đức Việt) `MemberService.requireServableForCheckin(actor, memberId)` và dùng trong `MemberAvatarService` cho `GET /members/{id}/avatar` (research R5) trong `BE/member/service/`
- [x] T045 [US8] (Đức Việt) `GET /api/v1/members` nhận `branchId` không bắt buộc cho CC, lọc theo data-model.md `members.home_branch_id`, `404` khi chi nhánh không có (contracts mục 9) trong `BE/member/controller/MemberController.java`, `BE/member/service/MemberService.java`; kiểm thử TC-F18.5.1-03b
- [x] T046 [US8] (Minh Quân) Giao diện `/checkins` hiện nhãn "Hội viên chi nhánh <tên>" khi hội viên không thuộc chi nhánh lễ tân, trong `FE/features/checkins/pages/CheckinPage.tsx`

### Issue F8 – Phạm Gia Bảo (`ClassBookingService`)

- [ ] T047 Trưởng nhóm mở issue "F18: lễ tân đặt lớp cho hội viên chi nhánh khác" gán Gia Bảo, nội dung T048–T050; nháp trong `HKT/spec-kit/issue-nhap-f18.md`
- [x] T048 [P] [US8] (Gia Bảo) Kiểm thử `BT/groupclass/VisitingMemberBookingIntegrationTest.java`: hội viên `CN01` có gói TIME toàn chuỗi tự đặt buổi `CN02` → `201`; LT `CN02` đặt hộ → `201`, xem và hủy hộ → `200`; hội viên chỉ có gói TIME riêng `CN01` → bị từ chối như F8 (TC-F18.7.2-06a)
- [x] T049 [US8] (Gia Bảo) `ClassBookingService`: điều kiện của lễ tân thành "chi nhánh lễ tân = chi nhánh buổi **và** (hội viên thuộc chi nhánh đó **hoặc** `canServeVisitingMember`)" (contracts mục 10) trong `BE/groupclass/service/ClassBookingService.java`
- [x] T050 [US8] (Gia Bảo) Sửa SRS F8 mục phân quyền đặt chỗ, trỏ BR-F18-07, trong `docs/requirements/srs/dac-ta-use-case-f8-lop-hoc-nhom.md` cùng PR
- [x] T051 [P] [US8] Request Postman mục "Hội viên chi nhánh khác" (mỗi người thêm vào collection của chức năng mình: `postman/f4-...`, `postman/f8-...`)

---

## Phase 10: User Story 9 – Báo cáo toàn chuỗi (P2) (Minh Quân, S3-28)

**Goal:** CC bỏ trống `branchId` ở F16 = toàn chuỗi. **Cần:** F16 (S3-26, S3-27) và S3-30 đã gộp.

- [x] T052 Tạo nhánh `feature/F18-bao-cao-toan-chuoi` từ `main`
- [x] T053 [P] [US9] Kiểm thử `BT/report/ChainReportIntegrationTest.java`: doanh thu toàn chuỗi = tổng ba chi nhánh, kể cả `INACTIVE` và khách lẻ (TC-F18.8.1-01a); gói toàn chuỗi bán ở hai chi nhánh tính mỗi nơi một lượt, toàn chuỗi hai lượt (TC-F18.8.1-02a); tỷ lệ giữ chân: mẫu số toàn chuỗi = tổng mẫu số, gia hạn ở chi nhánh khác vẫn tính (TC-F18.8.1-03a); báo cáo theo huấn luyện viên, theo lớp: tổng toàn chuỗi = tổng các chi nhánh; xuất Excel có "Toàn chuỗi" và cùng số (TC-F18.8.1-04a); QL không có toàn chuỗi (TC-F18.8.1-05a)
- [x] T054 [US9] `ReportScopeResolver`: CC thiếu `branchId` → phạm vi toàn chuỗi; các truy vấn đổi điều kiện chi nhánh thành `(CAST(:branchId AS bigint) IS NULL OR … = :branchId)`; phản hồi thêm `scope` (research R9, contracts mục 11) trong `BE/report/service/ReportScopeResolver.java` và các truy vấn của `BE/report/repository/`
- [x] T055 [US9] File xuất ghi "Toàn chuỗi" ở chỗ tên chi nhánh (BR-F16-11) trong `BE/report/service/` (lớp xuất file của S3-27)
- [x] T056 [US9] M-16 đọc chi nhánh qua `useSelectedBranch` (T061); bỏ ô chọn chi nhánh riêng của trang nếu có, trong `FE/features/reports/pages/ReportsPage.tsx`
- [x] T057 [US9] Sửa câu "CC bắt buộc gửi `branchId`" ở BR-F16-01, contracts F16 dòng `branchId` (báo trưởng nhóm sửa `specs/016-...`, không tự sửa)
- [x] T058 [P] [US9] Request Postman mục "Báo cáo toàn chuỗi"

---

## Phase 11: User Story 4 + giao diện M-18a (P1) (Anh Tú, S3-42)

**Goal:** màn `/branches`, ô chọn M-18b, hook dùng chung. **Cần:** S3-30 đã gộp (`GET /branches`). **Independent test:** quickstart "Giao diện".

- [x] T059 Tạo nhánh `feature/F18-giao-dien` từ `main`
- [x] T060 [P] [US4] Kiểm thử Vitest `FE/layouts/BranchSwitcher.test.tsx`: CC mặc định "Toàn chuỗi", đổi sang `CN02` thì hook trả id `CN02` và lưu `localStorage` khóa `gym.selectedBranch.<userId>` (TC-F18.4.1-01a); QL thấy tên chi nhánh, không có ô chọn (TC-F18.4.1-03a); đăng xuất, đăng nhập lại → "Toàn chuỗi" (TC-F18.4.1-04a); chi nhánh đã chọn không còn trong danh sách → về "Toàn chuỗi" (UC-F18.4 A3)
- [x] T061 [US4] `FE/layouts/BranchProvider.tsx` (context), `FE/hooks/useSelectedBranch.ts` (hook), `FE/layouts/BranchSwitcher.tsx` (ô chọn trên `StaffLayout`, chi nhánh `INACTIVE` có nhãn, rộng 360px không tràn) theo research R10
- [x] T062 [US4] `FE/components/RequireSingleBranch.tsx`: đang chọn "Toàn chuỗi" thì hiện lời nhắc UC-F18.4 A2, không gọi API; kiểm thử TC-F18.4.1-02a
- [x] T063 [P] [US1] `FE/features/branches/api/branches-api.ts`, `FE/features/branches/types/branch.ts` theo contracts mục 1–7
- [x] T064 [US1] `FE/features/branches/pages/BranchesPage.tsx`: bảng chi nhánh, lọc trạng thái, nhãn "Mặc định" cho `CN01` (ẩn nút ngừng)
- [x] T065 [US2] `FE/features/branches/components/BranchFormModal.tsx`: thêm, sửa; mã chỉ nhập khi thêm; hiện lỗi theo trường từ `ProblemDetail`
- [x] T066 [US3] `FE/features/branches/components/DeactivateBranchDialog.tsx`: gọi `open-items`, hiện năm con số và câu hậu quả BR-F18-03 (UC-F18.3 bước 3, A2), rồi gọi `deactivate`; nút "Mở lại"
- [x] T067 [P] [US1] Kiểm thử Vitest trang và hai hộp thoại (TC-F18.1.1-01b, TC-F18.2.1-01b, TC-F18.3.1-01b) trong `FE/features/branches/`
- [x] T068 [US4] Gắn hook vào trang F11 (M-11), F14 (M-14) mà Anh Tú giữ; trang có ô chọn riêng của người khác giữ nguyên (giả định A5)
- [x] T069 [US4] Kiểm thử Vitest ở bề rộng 360px: ô chọn không tràn ngang (TC-F18.4.1-05a); chụp ảnh làm bằng chứng

---

## Phase 12: Phối hợp (trưởng nhóm)

- [ ] T070 Nháp 4 issue chính (S3-30, S3-25, S3-28, S3-42) và 2 issue người giữ mã (F4 + F2, F8) vào `HKT/spec-kit/issue-nhap-f18.md`; không đăng trước họp 04/12
- [ ] T071 Báo Phú Trọng thêm dữ liệu mẫu ở T003 vào S3-13
- [ ] T072 Ghi các việc ngoài phạm vi (chuyển nhân viên, bảng giá theo chi nhánh, bảng so sánh chi nhánh, gộp ba API chi nhánh, bộ lọc chi nhánh chung) vào báo cáo Sprint 3 mục "việc làm tiếp"
- [ ] T073 Code freeze 08/12: ghép SRS `docs/requirements/srs/dac-ta-use-case-f18-da-chi-nhanh.md` bằng `HKT/spec-kit/ghep_srs.py` (thêm mục `CONFIG` cho F18); sửa BR-F3-07, BR-F16-01 trỏ BR-F18-08, BR-F18-12

---

## Phase 13: Polish

- [ ] T074 [P] Chạy `./mvnw -B verify` (có `JAVA_TOOL_OPTIONS=-Duser.timezone=Asia/Ho_Chi_Minh`) và `npm run lint && npm test -- --run && npm run build` trong mỗi PR
- [ ] T075 [P] Chạy `node scripts/export-truy-vet.cjs --check` để chắc mọi TC-F18 trỏ đúng AC
- [ ] T076 Tự review theo `docs/guides/checklist-review.md`, đặc biệt mục phân quyền (S3)
- [ ] T077 Chạy hết `quickstart.md` trên staging lần 2 (S3-37, tối 08/12)
- [ ] T078 Báo Đức Việt thêm `GET /branches`, tìm hội viên chi nhánh khác và báo cáo toàn chuỗi vào đợt đo NF1 (09–11/12, 10.000 hội viên, mỗi API dưới 2 giây)

---

## Đầu vào S3-55: danh sách API phải kiểm chi nhánh

Dùng cho **S3-55 (Nguyễn Trọng Việt, 09–10/12)**. Mỗi dòng là một API; S3-55 viết kiểm thử theo ba câu hỏi: (1) nhân viên chi nhánh B có đọc, sửa được dữ liệu chi nhánh A không (phải **không**, mã ở cột "Ngoài phạm vi"); (2) nhân viên gửi `branchId` của chi nhánh khác có bị bỏ qua không; (3) chủ chuỗi thiếu `branchId` thì ra đúng cột "CC thiếu `branchId`". Cột "Nguồn" là nơi quy định; mã khác nguồn thì là lỗi, mở issue cho người giữ mã.

Viết tắt: CC, QL, LT, HLV, HV như contracts. "Chi nhánh NV" = `staff.branch_id`. "Gốc HV" = `members.home_branch_id`. "—" = không áp dụng.

### F1 – Tài khoản (không theo chi nhánh)

| API | Vai trò | Ghi chú cho S3-55 |
| --- | --- | --- |
| `POST /auth/register`, `/login`, `/refresh`, `/logout`, `/forgot-password`, `/reset-password`, `/change-password`; `GET /auth/me` | Công khai / mọi vai trò | Chỉ dữ liệu của chính tài khoản. Kiểm: nhân viên chi nhánh `INACTIVE` đăng nhập được nhưng API nghiệp vụ `403` (BR-F18-03). Tự đăng ký gắn `CN01` |

### F2 – Hồ sơ hội viên

| API | Vai trò | Chi nhánh xác định bằng | CC thiếu `branchId` | Ngoài phạm vi | Nguồn |
| --- | --- | --- | --- | --- | --- |
| `POST /members` | CC, QL, LT | Chi nhánh NV; CC → luôn `CN01` (không chọn được chi nhánh, xem `HKT/van-de-can-quyet-02-12.md`) | — | — | SRS F2, `MemberService.create` |
| `GET /members` | CC, QL, LT | Gốc HV | Mọi chi nhánh (`branchId` thêm ở T045) | Không có trong kết quả | SRS F2, contracts F18 mục 9 |
| `GET /members/{id}`, `PUT /members/{id}`, `POST /members/{id}/account` | CC, QL, LT (+HV chỉ của mình ở `GET`) | Gốc HV | — | `404` | SRS F2 |
| `GET /members/{id}/avatar` | CC, QL, LT, HV | Gốc HV; **hoặc** BR-F18-07 | — | `404` | SRS F2, BR-F18-07 |
| `PUT /members/{id}/avatar` | CC, QL, LT | Gốc HV | — | `404` | SRS F2 |
| `GET`, `POST /members/{id}/body-metrics` | CC, QL, LT, HLV (+HV `GET` của mình) | Gốc HV; HLV: học viên của mình (`TrainerStudentAccess`) | — | `404` (HLV cùng chi nhánh, không dạy: `403`) | SRS F2, F9 |

### F3 – Gói tập

| API | Vai trò | Chi nhánh xác định bằng | CC thiếu `branchId` | Ngoài phạm vi | Nguồn |
| --- | --- | --- | --- | --- | --- |
| `GET /public/packages` | Công khai | `CN01` + toàn chuỗi | — | Gói `CN02` không có | SRS F3 AC-F3.1.2-01, clarify F18 |
| `GET /packages` | CC, QL, LT | `packages.branch_id` = chi nhánh NV hoặc rỗng | Mọi gói (`branchId` thêm ở T030) | Gói chi nhánh khác không có | SRS F3 BR-F3-01, contracts F18 mục 8 |
| `POST /packages` | CC, QL | QL: chi nhánh NV; CC: `branchId` hoặc toàn chuỗi | Toàn chuỗi | — | BR-F18-08 |
| `PUT /packages/{id}`, `PUT /packages/{id}/deactivate` | CC, QL | `packages.branch_id` | — | QL: `403` (gói chi nhánh khác, gói toàn chuỗi) | BR-F3-07 |
| `GET /memberships?memberId=` | CC, QL, LT | Gốc HV | — | `404` | SRS F3, BR-F18-06 |

### F4 – Check-in

| API | Vai trò | Chi nhánh xác định bằng | CC thiếu `branchId` | Ngoài phạm vi | Nguồn |
| --- | --- | --- | --- | --- | --- |
| `GET /checkins/search-member` | QL, LT | Gốc HV **hoặc** BR-F18-07 | — (CC `403`) | `404` | SRS F4, BR-F18-07 |
| `POST /checkins` | QL, LT | Chi nhánh NV; hội viên như trên | — (CC `403`) | `404` | SRS F4 |
| `POST /checkins/{id}/checkout` | QL, LT | `checkins.branch_id` | — | `404` | SRS F4 |
| `GET /checkins` | QL, LT | `checkins.branch_id` | — (CC `403`) | Không có trong kết quả | SRS F4 |

### F5 – Thanh toán, hóa đơn

| API | Vai trò | Chi nhánh xác định bằng | CC thiếu `branchId` | Ngoài phạm vi | Nguồn |
| --- | --- | --- | --- | --- | --- |
| `POST /invoices` | LT | Chi nhánh NV | — | Hội viên chi nhánh khác: `404` | SRS F3, F5 |
| `GET /invoices` | CC, QL, LT | `invoices.branch_id` | Mọi chi nhánh | Không có trong kết quả | SRS F5 |
| `GET /invoices/branches` | CC | — | — | QL, LT `403` | SRS F5 |
| `GET /invoices/{id}`, `PUT /invoices/{id}/cancel` | CC, QL, LT | `invoices.branch_id` | — | `404` | SRS F5 |
| `POST /invoices/{id}/payments`, `GET /invoices/{id}/vietqr` | QL, LT (CC `403`; contracts F15 đã sửa khớp, chốt 02/12) | `invoices.branch_id` | — | `404` | SRS F5 |
| `GET /invoices/{id}/pdf` | QL, LT, HV (của mình) | `invoices.branch_id`; HV: `member_id` | — | `404` | SRS F5 |
| `POST /invoices/{id}/refund` | QL | `invoices.branch_id` | — | `404` (LT, HLV, HV `403`) | SRS F5 |

### F6 – Dashboard

| API | Vai trò | Chi nhánh xác định bằng | CC thiếu `branchId` | Ngoài phạm vi | Nguồn |
| --- | --- | --- | --- | --- | --- |
| `GET /dashboard/stats`, `/hourly-checkins`, `/expiring-memberships`, `/latest-checkins` | CC, QL, LT | Chi nhánh NV; CC: `branchId` | `400` | `branchId` của NV bị bỏ qua | SRS F6 |
| `GET /dashboard/branches` | CC | — | — | QL, LT `403` | SRS F6 |

### F7 – Cổng hội viên, F10 – Thông báo

| API | Vai trò | Ghi chú cho S3-55 |
| --- | --- | --- |
| `GET /me/memberships`, `/me/checkins`, `/me/invoices`, `POST /me/purchase-requests`, `/me/renewal-requests` | HV | Chỉ của mình. Hóa đơn F7 thuộc gốc HV (BR-F18-09). Nhân viên gọi → `403` |
| `GET /me/notifications`, `/me/notifications/unread-count`, `PATCH /me/notifications/{id}/read` | HV | Thông báo của tài khoản khác → `403`; không tồn tại hoặc kênh `EMAIL` → `404` (`MemberNotificationService`) |
| `GET /me/progress` | HV | Chỉ của mình |

### F8 – Lớp học nhóm

| API | Vai trò | Chi nhánh xác định bằng | CC thiếu `branchId` | Ngoài phạm vi | Nguồn |
| --- | --- | --- | --- | --- | --- |
| `GET /public/class-branches`, `/public/class-sessions` | Công khai | Chỉ chi nhánh `ACTIVE` | — | Chi nhánh `INACTIVE` không có | SRS F8, BR-F18-03 |
| `GET /members/me/class-sessions` | HV | Của mình | — | — | SRS F8 |
| `GET /trainers/me/class-sessions` | HLV | Chi nhánh NV, lớp mình dạy | — | — | SRS F8 |
| `GET /class-sessions` | CC, QL | Chi nhánh NV; CC: `branchId` | **Toàn chuỗi** | `branchId` của QL bị bỏ qua; LT, HLV, HV `403` | SRS F8 |
| `GET /class-types` | QL | Danh mục chung toàn chuỗi | — (CC `403`) | LT, HLV, HV `403` | SRS F8 |
| `GET`, `POST /class-schedules`; `GET`, `PUT /class-schedules/{id}`; `PUT /class-schedules/{id}/deactivate` | QL | Chi nhánh NV | — (CC `403`) | `403`/`404` theo SRS F8 | SRS F8 |
| `POST /class-sessions/{id}/bookings`, `GET /class-bookings/{id}`, `PUT /class-bookings/{id}/cancel` | HV, LT | `class_sessions.branch_id`; LT: hội viên gốc **hoặc** BR-F18-07 | — | LT: `403` | SRS F8, BR-F18-07 |
| `PUT /class-sessions/{id}/time`, `/room`, `/capacity`, `/cancel` | CC, QL | `class_sessions.branch_id` | — | QL: `403` | SRS F8 |
| `GET`, `PUT /class-sessions/{id}/attendance` | HLV, QL | `class_sessions.branch_id` (HLV: lớp mình dạy) | — | `403` | SRS F8 |
| `DELETE /members/{id}/class-booking-lock` | QL | Gốc HV | — | `403` | SRS F8, `ClassAttendanceService` |

### F9 – Huấn luyện viên

| API | Vai trò | Chi nhánh xác định bằng | CC thiếu `branchId` | Ngoài phạm vi | Nguồn |
| --- | --- | --- | --- | --- | --- |
| `POST`, `PUT`, `DELETE /pt/availabilities[/{id}]`, `GET /pt/schedule` | HLV | Của chính HLV, chi nhánh NV | — | Khung của HLV khác: `403`/`404` theo SRS F9 | SRS F9 |
| `GET /trainers/{trainerId}/availabilities` | HV | Chi nhánh của HLV; gói PT dùng được ở đó (BR-F18-11) | — | — | SRS F9 |
| `POST /pt-sessions` | HV | `pt_sessions.branch_id` = chi nhánh HLV; gói `findUsable` | — | Gói PT riêng chi nhánh khác: từ chối như F9 | SRS F9, BR-F18-11 |
| `POST /pt-sessions/{id}/cancel` | HV, LT, QL | `pt_sessions.branch_id` | — | LT, QL: `403` | SRS F9 |
| `PATCH /pt-sessions/{id}/confirm`, `/no-show` | HLV, QL | HLV: buổi của mình; QL: `pt_sessions.branch_id` | — | `403` | SRS F9 |
| `GET /pt/students`, `GET`, `POST /pt/members/{memberId}/workout-plans`, `POST /pt/members/{memberId}/workout-logs`, `GET /members/{memberId}/progress` | HLV (+HV `progress` của mình) | Học viên của HLV | — | Hội viên chi nhánh khác: `404`; cùng chi nhánh nhưng không phải học viên: `403` | SRS F9, `TrainerStudentAccess` |
| `GET /trainers?branchId=`, `GET /members/me/pt-sessions`, `GET /members/{id}/pt-sessions`, API buổi PT quá hạn (S3-43, S3-44) | Theo S3-43, S3-44 | Theo SRS F9 bổ sung | Theo SRS F9 | Theo SRS F9 | Kế hoạch S3 mục 8.4; **bổ sung khi S3-43, S3-44 gộp** |

### F11 – Thiết bị

| API | Vai trò | Chi nhánh xác định bằng | CC thiếu `branchId` | Ngoài phạm vi | Nguồn |
| --- | --- | --- | --- | --- | --- |
| `GET /rooms`, `GET /equipment`, `GET /maintenance-logs` | LT, HLV, QL, CC | Chi nhánh NV; CC: `branchId` | Mọi chi nhánh | Không có trong kết quả | contracts F11 |
| `POST /equipment` | QL, CC | QL: chi nhánh NV; CC: `branchId` | `400` | — | contracts F11 mục 3 |
| `PUT /equipment/{id}`, `POST /equipment/{id}/retire`, `/breakdowns`, `/maintenance-logs`; `GET /equipment/{id}/maintenance-logs` | Theo contracts F11 | `equipment.branch_id` | — | `404` | contracts F11 |
| `POST /maintenance-logs/{id}/schedule`, `/start`, `/complete` | QL, CC | qua `equipment.branch_id` | — | `404` | contracts F11 |

### F12 – Bán hàng và kho

| API | Vai trò | Chi nhánh xác định bằng | CC thiếu `branchId` | Ngoài phạm vi | Nguồn |
| --- | --- | --- | --- | --- | --- |
| `POST`, `PUT /products[/{id}]`, `/activate`, `/deactivate` | CC (QL `403`, chốt lại 02/12) | Danh mục toàn chuỗi | — | — | contracts F12 |
| `GET /inventories`, `/inventories/summary`, `/inventories/movements` | QL, CC | Chi nhánh NV; CC: `branchId` | `400` | Không có trong kết quả | contracts F12 |
| `POST /inventories/imports`, `/adjustments`; `PUT /inventories/min-quantity` | QL, CC | QL: chi nhánh NV (body `branchId` bỏ qua); CC: `branchId` | `400` | — | contracts F12 |
| `GET /pos/products`, `POST /pos/invoices` | LT, QL | Chi nhánh NV | — (CC `403`) | — | contracts F12 |

### F13 – Nhân sự và lương

| API | Vai trò | Chi nhánh xác định bằng | CC thiếu `branchId` | Ngoài phạm vi | Nguồn |
| --- | --- | --- | --- | --- | --- |
| `GET /hr/shifts`, `/hr/staff`, `/hr/payrolls` | QL, CC | Chi nhánh NV; CC: `branchId` | `400` | Không có trong kết quả | contracts F13 |
| `POST`, `PUT`, `DELETE /hr/shifts[/{id}]`, `PUT /hr/shifts/{id}/attendance` | QL | `shifts.branch_id` | — (CC `403`) | `403` | contracts F13 |
| `PUT /hr/staff/{id}/salary` | QL, CC | `staff.branch_id` | — | `403` | contracts F13 |
| `POST /hr/payrolls/calculate`, `/confirm`, `/mark-paid` | QL | Chi nhánh NV | — | — | contracts F13 |
| `GET /hr/my-shifts` | LT, HLV, QL | Của chính mình | — | — | contracts F13 |

### F14 – Khuyến mãi

| API | Vai trò | Chi nhánh xác định bằng | CC thiếu `branchId` | Ngoài phạm vi | Nguồn |
| --- | --- | --- | --- | --- | --- |
| `GET /promotions`, `GET /promotions/{id}` | QL, CC | `promotions.branch_id` = chi nhánh NV hoặc rỗng | Mọi mã | `404` | contracts F14 |
| `POST /promotions` | QL, CC | QL: chi nhánh NV; CC: `branchId` hoặc toàn chuỗi | Toàn chuỗi | — | contracts F14 |
| `PUT /promotions/{id}`, `/activate`, `/deactivate` | QL, CC | `promotions.branch_id` | — | QL: `404` (chi nhánh khác), `403` (mã toàn chuỗi) | contracts F14 |
| `POST`, `DELETE /invoices/{invoiceId}/promotion` | LT, QL, CC | `invoices.branch_id` | — | `404` | contracts F14 |

### F15 – Bảo lưu, chuyển nhượng

| API | Vai trò | Chi nhánh xác định bằng | CC thiếu `branchId` | Ngoài phạm vi | Nguồn |
| --- | --- | --- | --- | --- | --- |
| `POST /membership-freezes`, `/{id}/approve`, `/reject`, `/cancel`; `POST /membership-transfers` | Theo contracts F15 (CC chỉ `approve`, `reject`, `cancel`; tạo bảo lưu, tạo chuyển nhượng `403`) | Gói riêng: `memberships.branch_id`; gói toàn chuỗi: gốc HV | — | `404` | BR-F15-12 |
| `GET /membership-freezes`, `GET /membership-transfers` | LT, QL, CC | Như trên | Mọi chi nhánh | Không có trong kết quả | contracts F15 |

### F16 – Báo cáo

| API | Vai trò | Chi nhánh xác định bằng | CC thiếu `branchId` | Ngoài phạm vi | Nguồn |
| --- | --- | --- | --- | --- | --- |
| `GET /reports/packages`, `/trainers`, `/classes`, `/retention`, `/reports/{type}/export` | QL, CC | Chi nhánh NV; CC: `branchId` | **Toàn chuỗi** (sau S3-28; trước đó `400`) | `branchId` của QL bị bỏ qua | contracts F16, BR-F18-12 |

### F17 – Nhật ký

| API | Vai trò | Chi nhánh xác định bằng | CC thiếu `branchId` | Ngoài phạm vi | Nguồn |
| --- | --- | --- | --- | --- | --- |
| `GET /audit-logs`, `/audit-logs/actors` | QL, CC | `audit_logs.branch_id` (QL không thấy dòng rỗng) | Mọi dòng | Không có trong kết quả | contracts F17 |
| `GET /audit-logs/{id}` | QL, CC | Như trên | — | `404` | contracts F17 |

### F18 – Đa chi nhánh

| API | Vai trò | Chi nhánh xác định bằng | CC thiếu `branchId` | Ngoài phạm vi | Nguồn |
| --- | --- | --- | --- | --- | --- |
| `GET /branches`, `GET /branches/{id}` | CC, QL, LT, HLV | NV: chi nhánh NV | — | `404` | contracts F18 mục 1, 2 |
| `POST`, `PUT /branches[/{id}]`, `GET /branches/{id}/open-items`, `PUT /branches/{id}/deactivate`, `/activate` | CC | — | — | NV `403` | contracts F18 |

### F19 – Gamification

| API | Vai trò | Chi nhánh xác định bằng | CC thiếu `branchId` | Ngoài phạm vi | Nguồn |
| --- | --- | --- | --- | --- | --- |
| `GET /me/achievements`, `GET /me/leaderboard` | HV | Của mình; bảng xếp hạng theo gốc HV | — | Không nhận tham số chi nhánh | contracts F19 |
| `GET`, `POST /badges`, `PUT /badges/{id}`, `POST /badges/{id}/activate`, `/deactivate` | CC | Toàn chuỗi | — | Nhân viên `403` | contracts F19 |

---

## Dependencies & Execution Order

1. Họp 04/12 quyết làm F18.
2. N3 (S3-12) gộp → Phase 1, 2 (S3-30).
3. **Phase 2 (T005) gộp sớm** → Phase 9 (issue F4, F8) bắt đầu.
4. **S3-30 gộp 06/12** (Phase 3–6) → Phase 7–8 (S3-25), Phase 11 (S3-42).
5. F16 (S3-26, S3-27) + S3-30 gộp → Phase 10 (S3-28) ngày 08/12. T056 cần T061.
6. T037 cần issue F4 (T041) gộp.
7. 09–10/12: S3-55 dùng bảng "Đầu vào S3-55".

## Parallel Example

```text
06/12 sau khi S3-30 gộp, bốn người làm song song, khác file:
  Hùng Lân   : T029–T035 (packagecatalog, PackagesPage)
  Anh Tú     : T060–T068 (layouts, hooks, features/branches)
  Minh Quân  : T040–T042, T046 (checkin)
  Đức Việt   : T043–T045 (member)
  Gia Bảo    : T048–T050 (groupclass)
08/12: Minh Quân T053–T058 (report)
```

## Implementation Strategy

1. **MVP (06/12):** Phase 1–3 + Phase 2 (`BranchAccessService`): chủ chuỗi xem chi nhánh, nhân viên thấy tên chi nhánh mình.
2. **07/12:** thêm, sửa, ngừng chi nhánh (Phase 4–5) nếu chưa xong trong S3-30; gói toàn chuỗi (Phase 7–8); hội viên chi nhánh khác (Phase 9); giao diện (Phase 11).
3. **08/12:** báo cáo toàn chuỗi (Phase 10); code freeze 23:59.
4. **Mốc cắt trưa 07/12:** nếu S3-30 chưa gộp thì cắt F18 theo thứ tự cắt; phần đã gộp (nếu có) giữ lại vì không đổi hành vi cũ.

## Phase 14: Convergence (S3-42, #384)

- [ ] T079 [US8] Chốt với Hoàng Kim Tiến và người giữ API F4 cách trả tên chi nhánh gốc cho kết quả tìm hội viên chi nhánh khác trong `GET /api/v1/checkins/search-member`, giữ phạm vi BR-F18-07. Sau khi API trả dữ liệu đã chốt, hoàn tất nhãn và kiểm thử của T046 (UC-F18.7, T046, missing).
