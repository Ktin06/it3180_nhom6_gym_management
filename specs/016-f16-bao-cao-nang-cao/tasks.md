---
description: "Danh sách việc F16 – Báo cáo nâng cao"
---

# Tasks: F16 – Báo cáo nâng cao

**Input**: `specs/016-f16-bao-cao-nang-cao/` (spec.md, plan.md, research.md, data-model.md, contracts/api.md, quickstart.md)

**Tests**: **Bắt buộc.** Hiến pháp nguyên tắc III và quy tắc mã số 14: mỗi quy tắc nghiệp vụ có kiểm thử JUnit, mỗi kiểm thử mang mã TC ở đầu `@DisplayName` (ví dụ `TC-F16.1.1-01a`). Viết kiểm thử trước (TDD), chạy thấy đỏ rồi mới viết mã. Kiểm thử tích hợp tự tạo dữ liệu, không dựa vào dữ liệu mẫu N4.

**Organization**: theo user story trong spec.md.

## Format: `[ID] [P?] [Story] Mô tả`

- **[P]**: làm song song được (khác file, không chờ việc chưa xong)
- **[Story]**: user story của việc đó

| Nhãn | User story | Ưu tiên | Issue |
| --- | --- | --- | --- |
| US1 | US-F16.1.2 Lọc kỳ và chi nhánh dùng chung | P1 | S3-26 |
| US2 | US-F16.1.1 Quản lý xem doanh thu theo gói | P1 | S3-26 (API), S3-27 (biểu đồ) |
| US3 | US-F16.2.1 Quản lý xem hoạt động của huấn luyện viên | P1 | S3-26 |
| US4 | US-F16.3.1 Quản lý xem mức lấp đầy của lớp | P2 | S3-26 |
| US5 | US-F16.4.1 Quản lý xem tỷ lệ gia hạn | P2 | S3-26 |
| US6 | US-F16.5.1 Quản lý xuất báo cáo | P1 | S3-27 |

Đường dẫn: `BE` = `backend/src/main/java/vn/edu/hust/nhom6/gym/feature/`, `BT` = `backend/src/test/java/vn/edu/hust/nhom6/gym/feature/`, `FE` = `frontend/src/features/`.

**Chia việc cho người làm (Lê Phước Minh Quân):** S3-26 = T001–T034 (03–04/12, một PR API). S3-27 = T035–T051 và T052 ở Phase 12 (05/12, một PR xuất file và giao diện). T053–T057 là việc phối hợp, trưởng nhóm làm.

---

## Phase 1: Setup

- [x] T001 Tạo nhánh `feature/F16-bao-cao-api` từ `main` sau khi N1 (S3-10) gộp; tạo khung gói `BE/report/{controller,dto,repository,service}` và `BT/report/`
- [x] T002 [P] Tạo collection rỗng `postman/f16-bao-cao-nang-cao.postman_collection.json` theo khung `quickstart.md`, biến `from`, `to`, `branchId`, token quản lý, chủ chuỗi, lễ tân

---

## Phase 2: Foundational (chặn mọi user story)

- [x] T003 [P] DTO chung trong `BE/report/dto/`: `ReportBranchDto` (`id`, `code`, `name`), `ReportHeader` (`branch`, `from`, `to`, `generatedAt`) theo contracts/api.md "Phần đầu chung"
- [x] T004 [P] Lớp tiện ích `BE/report/service/ReportRates.java`: `percent(long part, long whole)` trả `BigDecimal` 1 chữ số, `HALF_UP`, mẫu số 0 trả `null` (research R5); kiểm thử đơn vị `BT/report/ReportRatesTest.java` (0/0, 60/80 = 75.0, 2/3 = 66.7, 1/8 = 12.5)
- [x] T005 Khung `BE/report/repository/ReportQueryRepository.java` (`EntityManager`, SQL native, tham số đặt tên, research R2), chưa có truy vấn; chép cách đọc `NativeQuery` của `dashboard/repository/DashboardQueryRepository.java`, **không** sửa file đó

**Checkpoint**: DTO chung, hàm tỷ lệ, khung truy vấn sẵn sàng.

---

## Phase 3: User Story 1 – Lọc kỳ và chi nhánh dùng chung (P1) 🎯 MVP nền

**Goal**: mọi API F16 dùng chung một chỗ kiểm vai trò, chi nhánh, kỳ.
**Independent Test**: gọi `GET /api/v1/reports/packages` với các tổ hợp vai trò và kỳ biên, kiểm mã lỗi và thông báo.

### Tests (viết trước)

- [x] T006 [P] [US1] `BT/report/ReportScopeResolverTest.java` (đơn vị, `VnTime` giả 02/12/2026): TC-F16.1.2-04a (biên `from = to`, 02/12/2025–02/12/2026 = 366 ngày đạt; 01/12/2025–02/12/2026 = 367 ngày, `from > to`, `to` ngày mai bị `422` đúng chữ ở spec §2 E5); TC-F16.1.2-04c (kỳ vi phạm nhiều điều kiện trả thông báo theo thứ tự kiểm ở BR-F16-02)
- [x] T007 [US1] `BT/report/ReportAccessIntegrationTest.java`: TC-F16.1.2-01a (chủ chuỗi `branchId = 2`), TC-F16.1.2-02a (thiếu `branchId` → `400`, `branchId = 999` → `404` "Không tìm thấy chi nhánh."), TC-F16.1.2-03a (lễ tân, huấn luyện viên, hội viên `403`; không token `401`), TC-F16.1.2-05a (thiếu `from`, `to = 30/11/2026` → `400`), TC-F16.1.1-05a (quản lý gửi `branchId` khác bị bỏ qua). Viết dạng kiểm thử có tham số chạy trên cả 4 đường dẫn xem và đường dẫn xuất (spec §3.1, US-F16.1.2)

### Implementation

- [x] T008 [US1] `BE/report/service/ReportScopeResolver.java`: `resolve(CurrentUser, Long branchId, LocalDate from, LocalDate to)` trả `ReportScope` (chi nhánh, `from`, `to`, `fromInstant = VnTime.dayStart(from)`, `toInstantExclusive = VnTime.dayStart(to + 1)`, `now`). Quản lý dùng `StaffService.requireBranchId`; chủ chuỗi bắt buộc `branchId`, tìm trong `BranchLookupService.listAll()` (gồm `INACTIVE`), không có thì `NotFoundException("Không tìm thấy chi nhánh.")` (BR-F16-01, BR-F16-02, research R3, R6). Hằng số `MAX_PERIOD_DAYS = 366`
- [x] T009 [US1] `BE/report/controller/ReportController.java`: `@RequestMapping("/api/v1/reports")`, `@PreAuthorize("hasAnyRole('BRANCH_MANAGER','SUPER_ADMIN')")`, `@Validated`; tham số `from`, `to` (`@DateTimeFormat(iso = DATE)`, bắt buộc), `branchId` (`@Positive`); khai báo `@Operation`, `@ApiResponse` tiếng Việt như `DashboardController`

**Checkpoint**: T006–T007 xanh với một API tạm trả phần đầu chung.

---

## Phase 4: User Story 2 – Doanh thu theo gói (P1) 🎯 MVP

**Goal**: bảng doanh thu theo gói và ba dòng tổng đúng BR-F16-03 đến BR-F16-05.
**Independent Test**: tạo hóa đơn đủ trạng thái, gọi `GET /api/v1/reports/packages`, so với tổng `invoices.total` các hóa đơn `PAID`.

### Tests (viết trước)

- [x] T010 [P] [US2] `BT/report/PackageReportIntegrationTest.java`: TC-F16.1.1-01a (gộp, trừ giảm giá, thứ tự), TC-F16.1.1-02a (bỏ `PENDING`, `CANCELLED`, `REFUNDED`), TC-F16.1.1-03a (mốc nửa đêm giờ Việt Nam theo `paid_at`), TC-F16.1.1-04a (ba dòng tổng, khách lẻ `member_id` rỗng, "Tổng cộng" = tổng `invoices.total`), TC-F16.1.1-06a (gói `INACTIVE`, hóa đơn 0 đồng), TC-F16.1.1-07a (kỳ rỗng)

### Implementation

- [x] T011 [P] [US2] DTO `PackageReportRow`, `RevenueTotals`, `PackageReportDto` trong `BE/report/dto/` theo data-model.md §2 "Dòng báo cáo theo gói" (tổng tiền kiểu `long`, research R4)
- [x] T012 [US2] `ReportQueryRepository.findPackageRevenue(branchId, fromInstant, toInstantExclusive)`: lọc data-model.md `invoices.status` = `PAID`, `invoices.branch_id`, `invoices.paid_at` trong khoảng nửa mở; `LEFT JOIN members`; chỉ data-model.md `invoice_items.item_type` = `PACKAGE`; cộng data-model.md `invoice_items.quantity`, `invoice_items.amount`, `invoice_items.discount_amount`; nối `packages` lấy tên hiện tại (giả định 1)
- [x] T013 [US2] `ReportQueryRepository.sumRevenueByItemType(...)`: cùng điều kiện T012, gộp theo data-model.md `invoice_items.item_type` (BR-F16-05)
- [x] T014 [US2] `BE/report/service/ReportService.packages(CurrentUser, …)`: gọi `ReportScopeResolver`, T012, T013; sắp xếp doanh thu giảm dần rồi mã gói (BR-F16-04); loại thiếu trong T013 trả 0; `@Transactional(readOnly = true)`
- [x] T015 [US2] `GET /api/v1/reports/packages` trong `ReportController` (contracts/api.md §1)
- [x] T016 [P] [US2] Postman: request theo gói (quản lý, chủ chuỗi, lễ tân `403`, kỳ 367 ngày `422`)

**Checkpoint**: US1 + US2 xanh; có thể mở PR nháp S3-26.

---

## Phase 5: User Story 3 – Theo huấn luyện viên (P1)

**Goal**: số buổi PT, buổi lớp, hoa hồng theo BR-F16-06, BR-F16-07.
**Independent Test**: tạo buổi PT đủ trạng thái và buổi lớp có điểm danh cho hai huấn luyện viên, gọi `GET /api/v1/reports/trainers`.

### Tests (viết trước)

- [x] T017 [P] [US3] `BT/report/TrainerReportIntegrationTest.java`: TC-F16.2.1-01a (đếm `DONE`, `NO_SHOW`, `BOOKED` quá giờ; bỏ `CANCELLED`; cộng hoa hồng), TC-F16.2.1-02a (đổi `staff.commission_rate` sau xác nhận không đổi số), TC-F16.2.1-03a (buổi lớp đã kết thúc, lượt `ATTENDED`, bỏ buổi hủy), TC-F16.2.1-04a (huấn luyện viên `ACTIVE` không hoạt động có dòng toàn 0), TC-F16.2.1-05a (buổi ở chi nhánh khác không tính), TC-F16.2.1-06a (mốc nửa đêm theo `start_at`), TC-F16.2.1-07a (xác nhận muộn sang ngày sau vẫn thuộc kỳ ngày tập)

### Implementation

- [x] T018 [P] [US3] DTO `TrainerReportRow`, `TrainerReportDto` trong `BE/report/dto/` theo data-model.md §2 "Dòng báo cáo theo huấn luyện viên"
- [x] T019 [US3] `ReportQueryRepository.findTrainerPtStats(...)`: data-model.md `pt_sessions.branch_id`, `pt_sessions.start_at` trong kỳ (không dùng `confirmed_at`, BR-F16-06); đếm theo data-model.md `pt_sessions.status`; "chưa xác nhận" dùng `pt_sessions.end_at < :now`; cộng data-model.md `pt_sessions.commission_amount` của buổi `DONE` (BR-F16-07, không tính lại)
- [x] T020 [US3] `ReportQueryRepository.findTrainerClassStats(...)`: data-model.md `class_sessions.trainer_id`, `class_sessions.status` khác `CANCELLED`, `class_sessions.end_at < :now` (research R10); đếm data-model.md `class_bookings.status` = `ATTENDED`
- [x] T021 [US3] `ReportQueryRepository.findBranchTrainers(branchId)`: data-model.md `staff.branch_id`, `staff.status` = `ACTIVE`, `users.role` = `TRAINER`; thêm `findStaffByIds(ids)` cho huấn luyện viên có buổi nhưng không thuộc danh sách (BR-F16-06)
- [x] T022 [US3] `ReportService.trainers(...)`: ghép T019–T021, cột thiếu trả 0, sắp xếp "PT đã dạy" giảm dần rồi họ tên
- [x] T023 [US3] `GET /api/v1/reports/trainers` trong `ReportController` (contracts/api.md §2); Postman

---

## Phase 6: User Story 4 – Theo lớp (P2)

**Goal**: số buổi, chỗ, lượt đặt, tỷ lệ theo BR-F16-08.
**Independent Test**: tạo buổi lớp đã kết thúc, đã hủy, chưa kết thúc, đổi giờ; gọi `GET /api/v1/reports/classes`.

### Tests (viết trước)

- [x] T024 [P] [US4] `BT/report/ClassReportIntegrationTest.java`: TC-F16.3.1-01a (số buổi, tổng chỗ, lượt đặt, tỷ lệ 75,0% và 90,0%), TC-F16.3.1-02a (buổi hủy đếm riêng, chỗ đã hủy không tính; loại lớp chỉ có buổi hủy vẫn có dòng, tỷ lệ `null`, xếp cuối), TC-F16.3.1-03a (buổi chưa kết thúc không tính), TC-F16.3.1-04a (không có lượt đặt: lấp đầy 0,0%, có mặt `null`), TC-F16.3.1-05a (buổi đổi giờ sang kỳ sau)

### Implementation

- [x] T025 [P] [US4] DTO `ClassReportRow`, `ClassReportDto` trong `BE/report/dto/` theo data-model.md §2 "Dòng báo cáo theo lớp"
- [x] T026 [US4] `ReportQueryRepository.findClassStats(...)`: gộp theo data-model.md `class_sessions.class_type_id`; điều kiện data-model.md `class_sessions.status`, `class_sessions.start_at`, `class_sessions.end_at`, `class_sessions.capacity`; đếm data-model.md `class_bookings.status` (`<> CANCELLED`, `ATTENDED`, `NO_SHOW`); buổi `CANCELLED` đếm riêng
- [x] T027 [US4] `ReportService.classes(...)`: tính `fillRate`, `attendanceRate` bằng `ReportRates` (T004); sắp xếp lấp đầy giảm dần, `null` xếp cuối, rồi tên loại lớp
- [x] T028 [US4] `GET /api/v1/reports/classes` trong `ReportController` (contracts/api.md §3); Postman

---

## Phase 7: User Story 5 – Tỷ lệ gia hạn (P2)

**Goal**: tỷ lệ gia hạn theo loại gói theo BR-F16-09.
**Independent Test**: tạo gói hết hạn với gói nối tiếp đủ kiểu, gọi `GET /api/v1/reports/retention`.

### Tests (viết trước)

- [x] T029 [P] [US5] `BT/report/RetentionReportIntegrationTest.java`: TC-F16.4.1-01a (75,0%), TC-F16.4.1-02a (biên 30/31 ngày), TC-F16.4.1-03a (gói nối tiếp mua trước khi hết hạn), TC-F16.4.1-04a (khác loại không tính), TC-F16.4.1-05a (`PENDING`, `CANCELLED`, nhận chuyển nhượng không tính), TC-F16.4.1-06a (`TRANSFERRED`, `CANCELLED` không vào mẫu số), TC-F16.4.1-07a (bán ở chi nhánh khác), TC-F16.4.1-08a (không có gói: đủ 3 dòng, tỷ lệ `null`), TC-F16.4.1-09a (`pendingWindow` đúng hai phía mốc `to + 30 > hôm nay`)

### Implementation

- [x] T030 [P] [US5] DTO `RetentionRow`, `RetentionReportDto` (`renewalWindowDays`, `pendingWindow`, `rows`, `total`) trong `BE/report/dto/` theo data-model.md §2 "Dòng tỷ lệ giữ chân"
- [x] T031 [US5] `ReportQueryRepository.findRetentionStats(branchId, from, to, renewalDays)` theo phác thảo SQL ở data-model.md §2: data-model.md `memberships.sold_branch_id`, `memberships.end_date`, `memberships.status` (mẫu số và tử số khác nhau, BR-F16-09), `memberships.package_type`, `memberships.invoice_item_id` có giá trị, `memberships.start_date`
- [x] T032 [US5] `ReportService.retention(...)`: hằng số `RENEWAL_WINDOW_DAYS = 30` (research R1); luôn trả đủ `TIME`, `SESSION`, `PT` theo thứ tự; dòng tổng; `pendingWindow = to.plusDays(30).isAfter(today)`
- [x] T033 [US5] `GET /api/v1/reports/retention` trong `ReportController` (contracts/api.md §4); Postman

---

## Phase 8: Hoàn tất S3-26

- [x] T034 `BT/report/ReportReadOnlyIntegrationTest.java`: TC-F16.1.2-06a (đếm dòng các bảng nghiệp vụ và `audit_logs` trước, sau 4 API xem không đổi); đo thời gian 4 API với kỳ 31 ngày trên dữ liệu mẫu, ghi vào mô tả PR (NF1, research R12); `./mvnw -B verify`; mở PR S3-26, người duyệt Nguyễn Trọng Việt

---

## Phase 9: User Story 6 – Xuất Excel và PDF (P1, S3-27)

**Goal**: một file cho một báo cáo, cùng số với API xem (BR-F16-11).
**Independent Test**: gọi API xuất, đọc lại file bằng POI và PDFBox/OpenPDF, so với DTO của API xem.

**Chờ:** N4 (S3-13) đã có `poi-ooxml` trong `pom.xml`. Tạo nhánh `feature/F16-bao-cao-giao-dien` từ `main` sau khi S3-26 gộp.

### Tests (viết trước)

- [ ] T035 [P] [US6] `BT/report/ReportTableFactoryTest.java` (đơn vị): bốn DTO → `ReportTable` đúng cột, thứ tự, dòng tổng, ghi chú `pendingWindow`
- [ ] T036 [US6] `BT/report/ReportExportIntegrationTest.java`: TC-F16.5.1-01a (xlsx: tên file, phần đầu, ô tiền là số, khớp DTO), TC-F16.5.1-02a (pdf: trích chữ có "Báo cáo theo lớp", tên lớp có dấu), TC-F16.5.1-03a (8 tổ hợp loại × định dạng trả `200`, đúng `Content-Type`), TC-F16.5.1-04a (`format=csv`, `type=products` → `400` đúng chữ), TC-F16.5.1-05a (lễ tân `403`; kỳ 367 ngày `422`)

### Implementation

- [ ] T037 [P] [US6] `BE/report/export/ReportTable.java` (tiêu đề, phần đầu, cột có kiểu TEXT/MONEY/NUMBER/PERCENT, dòng, dòng tổng, ghi chú) và `ReportTableFactory.java` (bốn hàm từ DTO, research R7); enum `ReportType` (`packages`, `trainers`, `classes`, `retention` kèm phần tên file `theo-goi`…), `ExportFormat` (`xlsx`, `pdf`) trong `BE/report/dto/`
- [ ] T038 [P] [US6] `BE/report/export/ReportExcelWriter.java`: `XSSFWorkbook`, một sheet, ô MONEY/NUMBER kiểu số định dạng `#,##0`, PERCENT định dạng `0.0"%"`, ô rỗng cho `null` (BR-F16-11)
- [ ] T039 [P] [US6] `BE/report/export/ReportPdfWriter.java`: OpenPDF, A4, font DejaVu Sans nạp từ `resources/fonts/` như `invoice/service/InvoicePdfRenderer.java` (không sửa file đó), bảng có dòng tiêu đề lặp lại khi sang trang
- [ ] T040 [US6] `BE/report/export/ReportExportService.java`: gọi đúng hàm `ReportService` của loại báo cáo, dựng `ReportTable`, người xuất = `StaffService.findFullName` hoặc "Chủ chuỗi" (research R6), tên file theo BR-F16-11
- [ ] T041 [US6] `GET /api/v1/reports/{type}/export` trong `ReportController` (contracts/api.md §5): `Content-Type`, `Content-Disposition: attachment; filename="…"`; loại, định dạng sai trả `400` đúng chữ; Postman

---

## Phase 10: Giao diện M-16 (S3-27)

**Goal**: trang `/bao-cao` 4 tab, bộ lọc, biểu đồ tab theo gói, nút xuất file; rộng từ 360px.
**Independent Test**: Vitest với API giả; chạy tay theo quickstart.md "Kịch bản xuất file" bước 4.

- [ ] T042 [P] [US6] `FE/reports/types/reports.ts`: kiểu theo contracts/api.md §1–§4
- [ ] T043 [P] [US6] `FE/reports/api/reports-api.ts`: 4 hàm xem; `exportReport(type, format, params)` dùng `http.get(…, { responseType: 'blob' })`, đọc tên file từ `Content-Disposition`, lỗi blob đọc như `invoices/invoice-errors.ts` (research R8); kiểm thử `reports-api.test.ts` (TC-F16.5.1-01b: gọi đúng URL và `responseType`)
- [ ] T044 [P] [US1] `FE/reports/components/ReportFilter.tsx`: hai ô ngày (mặc định ngày 1 tháng này đến hôm nay, BR-F16-02), ô chọn chi nhánh chỉ cho chủ chuỗi dùng `GET /api/v1/dashboard/branches`; chặn chọn ngày sau hôm nay; kiểm thử TC-F16.1.2-04b
- [ ] T045 [P] [US2] `FE/reports/components/PackageRevenueChart.tsx`: cột ngang vẽ bằng thẻ và CSS như `dashboard/components/HourlyCheckinChart.tsx` (BR-F16-12), không thêm thư viện; kiểm thử TC-F16.1.1-08a (thứ tự, nhãn `3.000.000 đ`, trạng thái rỗng)
- [ ] T046 [P] [US2] `FE/reports/components/PackageReportTable.tsx` (bảng + ba dòng tổng + "Tổng cộng")
- [ ] T047 [P] [US3] `FE/reports/components/TrainerReportTable.tsx`
- [ ] T048 [P] [US4] `FE/reports/components/ClassReportTable.tsx` (tỷ lệ `null` hiện "—")
- [ ] T049 [P] [US5] `FE/reports/components/RetentionReportTable.tsx` (ghi chú khi `pendingWindow`, kiểm thử TC-F16.4.1-09b)
- [ ] T050 [P] [US6] `FE/reports/components/ExportButtons.tsx`: "Xuất Excel", "Xuất PDF" cho tab đang xem, khóa nút khi đang tải, báo lỗi tiếng Việt
- [ ] T051 [US6] `FE/reports/pages/ReportsPage.tsx`: thay trang tạm của N1; 4 tab; trạng thái đang tải, rỗng ("Không có số liệu trong kỳ đã chọn."), lỗi; bảng cuộn ngang ở 360px; kiểm thử `ReportsPage.test.tsx`

---

## Phase 11: Phối hợp chức năng khác (trưởng nhóm, không sửa mã của người khác)

- [ ] T053 Kiểm issue G1 cho Nguyễn Trọng Việt (F9, `trainer/repository/PtCommissionLookupRepository.java`, nháp ở `HKT/van-de-can-quyet-01-12.md` mục 9.1) đã đăng, hạn trước 05/12 (BR-F16-07, research R11)
- [ ] T054 Ghi vào S3-13 (N4, Nguyễn Phú Trọng) trước khi N4 gộp: thư viện `poi-ooxml`; dữ liệu mẫu ở spec §5, nhất là gói hết hạn tháng 10–11 có người gia hạn trong 30 ngày và có người không
- [ ] T055 Khi chạy Spec Kit cho F13: đưa yêu cầu "hoa hồng thuộc tháng của ngày tập (`pt_sessions.start_at`)" vào spec F13, để bảng lương khớp báo cáo F16 (BR-F16-07)
- [ ] T056 Khi chạy Spec Kit cho F18: S3-28 mở rộng `ReportScopeResolver` (T008) cho chủ chuỗi bỏ trống `branchId` = toàn chuỗi; liệt kê 5 API F16 vào danh sách kiểm phân quyền chi nhánh của S3-55
- [ ] T057 Kiểm N1 (S3-10) đã có route `/bao-cao`, mục menu "Báo cáo" cho `BRANCH_MANAGER`, `SUPER_ADMIN` và trang tạm `FE/reports/pages/ReportsPage.tsx`; thiếu thì nhờ Nguyễn Anh Tú

---

## Phase 12: Polish

- [ ] T052 Hoàn tất S3-27: `npm run lint && npm test -- --run && npm run build`; `./mvnw -B verify`; chạy tay quickstart.md; mở PR S3-27, người duyệt Nguyễn Trọng Việt
- [ ] T058 Chạy `node scripts/export-truy-vet.cjs --check` (không đưa `ma-tran-truy-vet.md` vào PR)
- [ ] T059 Tự review theo `docs/guides/checklist-review.md`; người duyệt đánh dấu `checklists/nghiep-vu.md`
- [ ] T060 Ở code freeze 08/12: trưởng nhóm ghép `spec.md` + `data-model.md` (mục F) + `contracts/api.md` (mục G) thành `docs/requirements/srs/dac-ta-use-case-f16-bao-cao-nang-cao.md` bằng `HKT/spec-kit/ghep_srs.py`

---

## Dependencies & Execution Order

```
N1 gộp ──▶ Phase 1 ──▶ Phase 2 ──▶ US1 ──┬──▶ US2 ──▶ US3 ──▶ US4 ──▶ US5 ──▶ Phase 8 (PR S3-26, 04/12)
                                         │
N4 gộp (03/12) ──────────────────────────┴──────────────▶ US6 backend (Phase 9) ──▶ Phase 10 (PR S3-27, 05/12)
```

- US1 trước mọi báo cáo: mọi API dùng `ReportScopeResolver`.
- US2–US5 cùng sửa `ReportQueryRepository`, `ReportService`, `ReportController`: làm lần lượt; phần kiểm thử và DTO của mỗi story viết song song được.
- US6 cần cả bốn DTO; nếu S3-26 xong sớm ngày 04/12 thì làm luôn T035–T041 trong nhánh S3-26 để 05/12 chỉ còn giao diện.

## Parallel Example

```text
# Phase 2 song song:
T003 DTO chung   |  T004 ReportRates + test   |  T005 khung ReportQueryRepository
# Viết trước kiểm thử của các story (khác file):
T010 PackageReportIntegrationTest  |  T017 TrainerReportIntegrationTest  |  T024 ClassReportIntegrationTest  |  T029 RetentionReportIntegrationTest
# Giao diện song song:
T045 PackageRevenueChart  |  T046–T049 bốn bảng  |  T050 ExportButtons
```

## Implementation Strategy

1. **MVP (03/12):** Phase 1–4 (bộ lọc chung, doanh thu theo gói).
2. **04/12:** US3, US4, US5; Phase 8 mở PR S3-26.
3. **05/12:** Phase 9 (xuất file), Phase 10 (giao diện), mở PR S3-27.
4. **08/12:** S3-28 (F18) thêm toàn chuỗi trên cùng API.
