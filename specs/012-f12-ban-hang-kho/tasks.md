---
description: "Danh sách việc F12 – Bán hàng tại quầy (POS) và kho"
---

# Tasks: F12 – Bán hàng tại quầy (POS) và kho

**Input**: `specs/012-f12-ban-hang-kho/` (spec.md, plan.md, research.md, data-model.md, contracts/api.md, quickstart.md)

**Tests**: **Bắt buộc.** Hiến pháp nguyên tắc III và quy tắc mã số 14: mỗi quy tắc nghiệp vụ có kiểm thử JUnit, mỗi kiểm thử mang mã TC ở đầu `@DisplayName`. Viết kiểm thử trước (TDD), chạy thấy đỏ rồi mới viết mã.

**Organization**: theo user story trong spec.md.

## Format: `[ID] [P?] [Story] Mô tả`

- **[P]**: làm song song được (khác file, không chờ việc chưa xong)
- **[Story]**: user story của việc đó

| Nhãn | User story | Ưu tiên | Issue |
| --- | --- | --- | --- |
| US1 | US-F12.1.1 Quản lý danh mục hàng bán tại quầy | P1 | S3-35 |
| US2 | US-F12.2.1 Quản lý ghi hàng nhập về | P1 | S3-35 |
| US3 | US-F12.3.1 Quản lý điều chỉnh kho sau kiểm kê | P2 | S3-35 |
| US4 | US-F12.3.2 Quản lý đặt mức cảnh báo sắp hết | P2 | S3-35 |
| US5 | US-F12.4.1 Quản lý theo dõi tồn kho và hàng sắp hết | P1 | S3-35 |
| US6 | US-F12.6.1 Lễ tân thu tiền và kho tự trừ (hàm trừ kho) | P1 | S3-35 (hàm), S3-36 (kiểm thử đầu cuối) |
| US7 | US-F12.5.1 Lễ tân bán hàng cho khách tại quầy | P1 | S3-36 |

Đường dẫn: `BE` = `backend/src/main/java/vn/edu/hust/nhom6/gym/feature/`, `BT` = `backend/src/test/java/vn/edu/hust/nhom6/gym/feature/`, `FE` = `frontend/src/features/`.

**Giao việc:** toàn bộ T001–T054 là của Nguyễn Phú Trọng: T001–T038 thuộc S3-35 (kho, 03–04/12), T039–T050 thuộc S3-36 (bán hàng, 05–07/12). T055–T059 mở issue hoặc báo cho người giữ mã khác. T060–T063 hoàn thiện.

---

## Phase 1: Setup

- [x] T001 Tạo nhánh `feature/F12-kho` từ `main` sau khi N1 (S3-10) và N3 (S3-12) đã gộp; tạo khung gói `BE/sales/{controller,dto,entity,repository,service}`, `BT/sales/`, `FE/sales/{api,components,pages,types}`
- [x] T002 [P] Tạo collection rỗng `postman/f12-ban-hang-kho.postman_collection.json` theo khung `quickstart.md`

---

## Phase 2: Foundational (chặn mọi user story)

- [x] T003 [P] Entity `Product` + enum `ProductStatus` trong `BE/sales/entity/`, ánh xạ đủ cột data-model.md `products.*` (`products.sku`, `products.name`, `products.price`, `products.unit`, `products.status`); **không** có `@Version` (research R1). Chạy `./mvnw -B verify` để chắc `ddl-auto = validate` qua
- [x] T004 [P] Entity `Inventory` trong `BE/sales/entity/`, ánh xạ data-model.md `inventories.*` (`inventories.quantity`, `inventories.min_quantity`, `inventories.version` là `@Version`, `inventories.branch_id`, `inventories.product_id`)
- [x] T005 [P] Entity `StockMovement` + enum `StockMovementType` trong `BE/sales/entity/`, ánh xạ data-model.md `stock_movements.*` (`stock_movements.type`, `stock_movements.quantity` có dấu khi `ADJUST`, `stock_movements.unit_cost`, `stock_movements.invoice_id`, `stock_movements.created_by`, `stock_movements.note`); chỉ thêm, không có hàm sửa
- [x] T006 [P] Enum `StockStatus` (`OK`, `LOW`, `OUT`) + hàm tĩnh `StockStatus.of(int quantity, int minQuantity)` theo data-model.md mục 2 (BR-F12-07); kiểm thử đơn vị `BT/sales/StockStatusTest.java`: TC-F12.4.1-01a (biên tồn = mức → `OK`, tồn 0 mức 0 → `OUT`)
- [x] T007 [P] `ProductRepository` (`existsBySku`, `findBySku`), `StockMovementRepository` (trang lịch sử theo chi nhánh, sản phẩm, loại, khoảng thời gian; sắp `created_at` rồi `id` giảm dần) trong `BE/sales/repository/`
- [x] T008 `InventoryRepository` trong `BE/sales/repository/`: `lockAllForUpdate(branchId, productIds)` (`PESSIMISTIC_WRITE`, `ORDER BY product_id`), `insertIfMissing(branchId, productId)` (`INSERT ... ON CONFLICT DO NOTHING`), truy vấn native bảng tồn `products LEFT JOIN inventories` có lọc `q`, `stockStatus`, `productStatus`, đếm `summary` (research R5, R6)
- [x] T009 `SalesScope` trong `BE/sales/service/` (research R10, BR-F12-13): `branchForStock(me, branchId)` (QL bỏ qua tham số, CC bắt buộc → `400`, chi nhánh không có → `404`), `branchForCounter(me)` (LT, QL qua `StaffService.requireBranchId`)
- [x] T010 `ProductSkus.normalize(String)` trong `BE/sales/service/`: `trim`, in hoa, kiểm data-model.md `products.sku` (research R2); sai thì `InvalidRequestException` (400)

**Checkpoint**: entity, repository, phạm vi sẵn sàng. Không cần N2.

---

## Phase 3: User Story 1 – Danh mục sản phẩm (P1) 🎯 MVP

**Goal**: chủ chuỗi tạo, sửa, ngừng, mở bán sản phẩm (quản lý chi nhánh chỉ xem, chốt lại 02/12); đổi giá có nhật ký.
**Independent Test**: `POST/PUT /api/v1/products` với dữ liệu mẫu, kiểm dòng `products` và `audit_logs`.

### Tests (viết trước)

- [x] T011 [P] [US1] `BT/sales/ProductIntegrationTest.java`: TC-F12.1.1-01a … TC-F12.1.1-10a (AC-F12.1.1-01 đến -10), gồm quản lý chi nhánh gọi API 1–4 bị `403` (TC-F12.1.1-09a), biên giá −1/0/100.000.000/100.000.001, mã trùng khác hoa thường, `sku` trong request sửa bị bỏ qua, nhật ký `UPDATE` chỉ trường giá, `DEACTIVATE`. AC-F12.1.1-05 (hóa đơn giữ giá cũ) để ở T049 vì cần N2

### Implementation

- [x] T012 [US1] DTO `CreateProductRequest`, `UpdateProductRequest` (không có `sku`, `status`), `ProductDto` trong `BE/sales/dto/` theo contracts/api.md mục 1–2; Bean Validation theo data-model.md `products.name`, `products.unit`, `products.price` (mục 4); khoảng giá 0–100.000.000 kiểm ở service (422)
- [x] T013 [US1] `ProductService` trong `BE/sales/service/`: `create` (bắt `DataIntegrityViolationException` của `UNIQUE` → `409`), `update`, `deactivate`, `activate` (trạng thái trùng → `422`); ghi `AuditLogService.record` `CREATE`/`UPDATE` (chỉ trường đổi)/`DEACTIVATE`/`ACTIVATE`, `entity = products`, `branch_id` rỗng (BR-F12-14, research R9)
- [x] T014 [US1] `ProductController` trong `BE/sales/controller/`: API 1–4 của contracts/api.md, `@PreAuthorize("hasRole('SUPER_ADMIN')")` (chỉ chủ chuỗi, BR-F12-13)
- [x] T015 [P] [US1] Request Postman mục "Sản phẩm" (quickstart kho bước 1–3, 9)

**Checkpoint**: danh mục chạy độc lập.

---

## Phase 4: User Story 2 – Nhập hàng (P1)

**Goal**: quản lý ghi hàng nhập, tồn tăng, có dòng `IN`.
**Independent Test**: `POST /api/v1/inventories/imports`, kiểm `inventories` và `stock_movements`.

### Tests (viết trước)

- [x] T016 [P] [US2] `BT/sales/StockImportIntegrationTest.java`: TC-F12.2.1-01a … TC-F12.2.1-06a (AC-F12.2.1-01 đến -06), gồm tạo dòng tồn lần đầu, biên 0/1/100.000/100.001, sản phẩm ngừng bán, QL gửi `branchId` khác bị bỏ qua, CC thiếu `branchId` → `400`

### Implementation

- [x] T017 [US2] DTO `StockImportRequest`, `StockMovementDto` (có `signedQuantity`, `quantityAfter`, `createdByName`, `invoiceCode`) trong `BE/sales/dto/` theo contracts/api.md mục 7; validation theo data-model.md `stock_movements.quantity`, `stock_movements.unit_cost`, `stock_movements.note` (mục 4: nhập 1–100.000)
- [x] T018 [US2] `InventoryService.importStock(me, request)` trong `BE/sales/service/`: phạm vi (T009), sản phẩm `ACTIVE`, `insertIfMissing` + khóa dòng, cộng tồn, lưu `IN` (BR-F12-04)
- [x] T019 [US2] `InventoryController` trong `BE/sales/controller/` với API 7 của contracts/api.md, `@PreAuthorize("hasAnyRole('BRANCH_MANAGER','SUPER_ADMIN')")`

---

## Phase 5: User Story 3 – Điều chỉnh kho (P2)

**Goal**: điều chỉnh có dấu kèm lý do, không cho tồn âm, có nhật ký.
**Independent Test**: `POST /api/v1/inventories/adjustments`, kiểm tồn, dòng `ADJUST`, `audit_logs`.

### Tests (viết trước)

- [x] T020 [P] [US3] `BT/sales/StockAdjustmentIntegrationTest.java`: TC-F12.3.1-01a … TC-F12.3.1-06a, -08a (AC-F12.3.1-01 đến -06, -08), gồm biên tồn âm −6/−5, số 0, lý do rỗng hoặc chỉ khoảng trắng, sản phẩm ngừng bán, nhật ký `ADJUST_STOCK` với `old_value`, `new_value`. AC-F12.3.1-07 (hoàn tiền không cộng kho) để ở T050

### Implementation

- [x] T021 [US3] DTO `StockAdjustmentRequest` trong `BE/sales/dto/` theo contracts/api.md mục 8; validation theo data-model.md `stock_movements.quantity` (ADJUST khác 0, −100.000 đến 100.000) và `stock_movements.note` (bắt buộc với điều chỉnh)
- [x] T022 [US3] `InventoryService.adjust(me, request)`: khóa dòng, kiểm tồn sau ≥ 0 (câu lỗi có tồn hiện tại), lưu `ADJUST`, ghi `ADJUST_STOCK` (`entity = inventories`, BR-F12-14); thêm API 8 vào `InventoryController`

---

## Phase 6: User Story 4 – Mức cảnh báo (P2)

**Goal**: đặt `min_quantity` riêng từng chi nhánh.
**Independent Test**: `PUT /api/v1/inventories/min-quantity`.

- [x] T023 [P] [US4] `BT/sales/MinQuantityIntegrationTest.java`: TC-F12.3.2-01a … TC-F12.3.2-04a (AC-F12.3.2-01 đến -04)
- [x] T024 [US4] DTO `MinQuantityRequest` theo data-model.md `inventories.min_quantity` (0–100.000); `InventoryService.setMinQuantity` (`insertIfMissing`, không ghi lịch sử kho, không ghi nhật ký); API 9 trong `InventoryController`

---

## Phase 7: User Story 5 – Tồn kho, sắp hết, lịch sử, màn M-12a (P1)

**Goal**: quản lý thấy tồn, tình trạng, số cần nhập, lịch sử; màn `/kho` đủ thao tác US1–US4.
**Independent Test**: `GET /api/v1/inventories`, `/summary`, `/movements`; mở `/kho` bằng tài khoản QL và LT.

### Tests (viết trước)

- [x] T025 [P] [US5] `BT/sales/InventoryQueryIntegrationTest.java`: TC-F12.4.1-01a … TC-F12.4.1-07a (AC-F12.4.1-01 đến -07), gồm sản phẩm chưa có dòng tồn, sản phẩm ngừng bán không vào số cần nhập, tìm có dấu (`găng`), lịch sử mới nhất trước kèm mã hóa đơn, lễ tân `403`, lọc lịch sử sai ngày hoặc `size` → `400`
- [x] T026 [P] [US5] `FE/sales/pages/InventoryPage.test.tsx`: TC-F12.4.1-06b (menu không có "Kho" với lễ tân), hiển thị nhãn tình trạng, ô điều chỉnh tính chênh lệch từ số đếm (BR-F12-05)

### Implementation (backend)

- [x] T027 [US5] DTO `InventoryRowDto`, `InventorySummaryDto`; `StockMovementQueryService` trong `BE/sales/service/` (lọc ngày theo `VnTime`, `size` 1–100); API 5, 6, 10 trong `InventoryController` theo contracts/api.md

### Implementation (giao diện M-12a)

- [x] T028 [P] [US5] `FE/sales/types/sales.ts`, `FE/sales/api/products-api.ts`, `FE/sales/api/inventories-api.ts` theo contracts/api.md mục 1–10
- [x] T029 [US5] `FE/sales/pages/InventoryPage.tsx` (thay trang tạm N1): thẻ đầu trang "Cần nhập: N", bảng tồn có tìm, lọc tình trạng và trạng thái bán, phân trang; chủ chuỗi chọn chi nhánh (v3 điền sẵn chi nhánh mặc định)
- [x] T030 [P] [US5] `FE/sales/components/ProductFormModal.tsx` (tạo, sửa; ngừng, mở bán có xác nhận) – US1. Nút thêm, sửa, ngừng, mở bán chỉ hiện cho chủ chuỗi; quản lý chi nhánh chỉ xem danh mục
- [x] T031 [P] [US5] `FE/sales/components/StockImportModal.tsx` – US2; `StockAdjustModal.tsx` (nhập số đếm thực tế, hiện chênh lệch trước khi gửi, lý do bắt buộc) – US3; `MinQuantityModal.tsx` – US4
- [x] T032 [P] [US5] `FE/sales/components/StockMovementDrawer.tsx`: lịch sử kho một sản phẩm, lọc loại và khoảng ngày, hiện số có dấu, mã hóa đơn, lý do, người thao tác
- [x] T033 [US5] Responsive từ 360px; thông báo lỗi lấy `detail` của `ProblemDetail`
- [x] T034 [P] [US5] Request Postman mục "Kho" (quickstart kho bước 4–8, 10)

**Checkpoint**: M-12a dùng được, demo được dù S3-36 bị cắt.

---

## Phase 8: User Story 6 – Hàm trừ kho khi thu tiền (P1, trong S3-35)

**Goal**: có sẵn hàm để Hùng Lân gọi trong `pay()`.
**Independent Test**: gọi `deductForPaidInvoice` trong một giao dịch kiểm thử.

- [x] T035 [P] [US6] `BT/sales/StockDeductionTest.java`: TC-F12.6.1-01a (trừ đúng, dòng `OUT` có `invoice_id`, `created_by`), TC-F12.6.1-04a (một dòng thiếu thì ném `422`, không dòng nào bị trừ sau rollback), TC-F12.6.1-05a (hai luồng tranh món cuối: một thành công, một `422`, tồn 0); gọi ngoài giao dịch thì lỗi (`MANDATORY`)
- [x] T036 [US6] `InventoryService.deductForPaidInvoice(Long invoiceId, Long branchId, List<StockLine> lines, Long userId)` với `@Transactional(propagation = MANDATORY)` (research R4): khóa theo `product_id` tăng dần, kiểm từng dòng, trừ data-model.md `inventories.quantity`, lưu `OUT` (data-model.md `stock_movements.invoice_id`); thiếu hàng ném `BusinessRuleException` câu UC-F12.6 E5. Không phụ thuộc gói `invoice`
- [x] T037 [US2] `BT/sales/StockConcurrencyIntegrationTest.java`: TC-F12.2.1-07a (nhập và trừ kho cùng lúc, hai luồng thật; phần trừ kho gọi thẳng `deductForPaidInvoice` của T036); thêm ca hai lần nhập đầu tiên cùng lúc khi chưa có dòng tồn (research R5)
- [ ] T038 [US6] Mở PR S3-35 (`feature/F12-kho`): backend US1–US6 phần hàm + M-12a. Người duyệt: Hoàng Kim Tiến. Ghi trong mô tả PR chữ ký hàm `deductForPaidInvoice` để Hùng Lân gọi (T055)

---

## Phase 9: User Story 7 – Bán hàng tại quầy, màn M-12b (P1, S3-36)

**Goal**: lễ tân lập hóa đơn chờ chỉ có sản phẩm, áp mã, thu tiền, kho tự trừ.
**Independent Test**: quickstart "Kịch bản bán hàng" bước 1–9.
**Chờ**: N2 gộp (có hàm R3), T055 gộp (pay() gọi trừ kho), M-14b của S3-39 gộp.

### Tests (viết trước)

- [ ] T039 [P] [US7] `BT/sales/PosInvoiceIntegrationTest.java`: TC-F12.5.1-01a … TC-F12.5.1-08a, -10a (AC-F12.5.1-01 đến -08, -10): khách lẻ `member_id` rỗng, giá từ server (bỏ `unitPrice` của request), thiếu hàng, không giữ hàng, giỏ sai `400`, ngừng bán, phân quyền (CC `403`), danh sách hàng kèm tồn, hủy không đổi kho
- [ ] T040 [P] [US7] `FE/sales/pages/PosPage.test.tsx`: món hết hàng hiện mờ, không thêm vào giỏ; tạm tính chỉ để xem; sau khi lập hóa đơn hiện ô M-14b và nút thu tiền

### Implementation (backend)

- [ ] T041 [US7] Tạo nhánh `feature/F12-ban-hang` từ `main` sau khi N2, T055 đã gộp. DTO `PosProductDto`, `CreatePosInvoiceRequest` (chỉ `items[].productId`, `items[].quantity`; giới hạn ở data-model.md mục 4), `PosInvoiceDto` theo contracts/api.md mục 11–12
- [ ] T042 [US7] `PosService` trong `BE/sales/service/`: `sellableProducts(me, q)` (chỉ `ACTIVE`, tồn chi nhánh mình); `createInvoice(me, request)`: kiểm trùng sản phẩm, đọc data-model.md `products.price`, `products.name`, `products.status`, kiểm tồn (không khóa, BR-F12-10), gọi hàm N2 `createCounterInvoice(createdBy, branchId, null, lines)` với `InvoiceLineDraft.product(...)` (research R3)
- [ ] T043 [US7] `PosController` trong `BE/sales/controller/`: API 11–12, `@PreAuthorize("hasAnyRole('RECEPTIONIST','BRANCH_MANAGER')")`

### Implementation (giao diện M-12b)

- [ ] T044 [P] [US7] `FE/sales/api/pos-api.ts`; dùng lại `features/invoices/api` cho thu tiền, VietQR, hủy, PDF (research R7)
- [ ] T045 [P] [US7] `FE/sales/components/PosProductGrid.tsx` (tìm, số tồn, món hết hàng mờ) và `PosCart.tsx` (số lượng 1–999, tối đa 30 dòng)
- [ ] T046 [US7] `FE/sales/components/PosCheckoutPanel.tsx`: tóm tắt hóa đơn, `PromotionCodeInput` (M-14b, S3-39), chọn tiền mặt hoặc chuyển khoản (VietQR), "Thu tiền", "Hủy hóa đơn", "In hóa đơn"; thu xong làm mới danh sách hàng và xóa giỏ; lỗi `422` thiếu hàng hiện nguyên câu và gợi ý hủy
- [ ] T047 [US7] `FE/sales/pages/PosPage.tsx` ghép T045–T046 (thay trang tạm N1); responsive từ 360px
- [ ] T048 [P] [US7] Request Postman mục "Bán hàng" (quickstart bán hàng bước 1–9)

### Kiểm thử đầu cuối qua F5 (cần T055)

- [ ] T049 [US7] `BT/sales/PosPaymentIntegrationTest.java`: TC-F12.6.1-01b … TC-F12.6.1-07a (AC-F12.6.1-01 đến -07) gọi `POST /invoices/{id}/payments` thật; TC-F12.1.1-05a (đổi giá khi hóa đơn còn chờ); TC-F12.5.1-09a (áp mã F14 lên hóa đơn bán hàng)
- [ ] T050 [US7] Trong cùng lớp: TC-F12.3.1-07a (hoàn tiền hóa đơn sản phẩm, tồn không đổi, không có dòng kho mới)
- [ ] T051 [US7] Mở PR S3-36. Người duyệt: Hoàng Kim Tiến; Thái Hùng Lân duyệt thêm (tạo hóa đơn, thu tiền)

### Dự phòng nếu trễ 07/12

- [ ] T052 [US7] (Chỉ khi T046 chưa xong trưa 07/12) Sau khi lập hóa đơn thì chuyển sang `/hoa-don/{id}` để thu tiền (research R7 phương án dự phòng); báo trưởng nhóm

---

## Phase 10: Dữ liệu mẫu (N4, chính Phú Trọng)

- [ ] T053 Thêm vào `R__06_v3_v4.sql` (S3-13): khoảng 10 sản phẩm, một sản phẩm ngừng bán; tồn chi nhánh mặc định có đủ "Còn hàng", "Sắp hết", "Hết hàng"; lịch sử `IN`, `ADJUST`; vài hóa đơn bán hàng `PAID` kèm dòng `OUT` khớp (spec mục 5, quickstart "Chuẩn bị")
- [ ] T054 Kiểm màn M-12a, M-12b trên staging với dữ liệu mẫu (kế hoạch Sprint 3 mục 10: thiếu dữ liệu mẫu làm màn trông như hỏng)

---

## Phase 11: Việc cho người giữ mã khác (mở issue, không tự sửa)

Nháp issue và bình luận ở `HKT/spec-kit/issue-nhap-f12.md`. Không đăng khi chưa được trưởng nhóm đồng ý.

- [x] T055 Issue cho **Thái Hùng Lân (F5)**: `InvoiceService.pay()` gọi `InventoryService.deductForPaidInvoice` cho dòng `PRODUCT`, đúng vị trí ở research R4; kiểm thử F5 cũ vẫn qua. Làm sau khi PR S3-35 gộp (04/12), hạn 05/12 **Gom một PR (chốt 02/12):** Hùng Lân làm mọi móc nối vào `InvoiceService.pay()`/`cancel()` (F12 trừ kho, F14 trả lượt và hiện mã, F15 hoàn tất hoặc hủy chuyển nhượng, F17 ghi nhật ký hủy hóa đơn và hoàn tiền) trong **một PR**, ngay khi các hàm được gọi đã gộp (04–05/12), để không có nhiều PR cùng sửa `pay()`.
- [ ] T056 Bình luận vào #293 (N2, **Thái Hùng Lân**): F12 cần hàm lập hóa đơn nhận dòng `PRODUCT` đã có `description`, `unitPrice` do service gọi đọc ở server, `member_id` rỗng (research R3). Làm **ngay** 02/12, trước khi N2 gộp
- [ ] T057 Báo **Bùi Trần Đức Việt (F17)**: nhãn tiếng Việt cho `action` `ADJUST_STOCK`, `ACTIVATE` và `entity` `products`, `inventories` (BR-F17-08, BR-F17-10; research R9)
- [ ] T058 Báo **Nguyễn Anh Tú (N1)**: route `/kho` (menu "Kho" chỉ `BRANCH_MANAGER`, `SUPER_ADMIN`) và `/ban-hang` (menu "Bán hàng" cho `RECEPTIONIST`, `BRANCH_MANAGER`); kiểm lại trong PR N1
- [ ] T059 Báo **Nguyễn Anh Tú (S3-39)**: `PromotionCodeInput` cần nhận `invoiceId` và gọi lại hàm làm mới tổng tiền sau khi áp, gỡ mã, để gắn vào `PosCheckoutPanel` (T046)

---

## Phase 12: Polish

- [ ] T060 Chạy `node scripts/export-truy-vet.cjs --check` (không đưa `ma-tran-truy-vet.md` vào PR)
- [ ] T061 `./mvnw -B verify`; `npm run lint && npm test -- --run && npm run build`
- [ ] T062 Tự review theo `docs/guides/checklist-review.md`; chạy lại toàn bộ quickstart.md trên máy; đo NF1 thủ công trên dữ liệu mẫu (200 sản phẩm, 10.000 dòng lịch sử kho, hóa đơn 30 dòng): mỗi API dưới 2 giây, ghi kết quả vào mô tả PR S3-36
- [ ] T063 (Trưởng nhóm, code freeze 08/12) Ghép `spec.md` + `data-model.md` (mục F) + `contracts/api.md` (mục G) thành `docs/requirements/srs/dac-ta-use-case-f12-ban-hang-va-kho.md` bằng `HKT/spec-kit/ghep_srs.py` (thêm mục F12 vào `CONFIG`)

---

## Dependencies & Execution Order

```
N1, N3 gộp ──▶ Phase 1 ──▶ Phase 2 ──▶ US1 ──▶ US2 ──▶ US3, US4 ──▶ US5 (M-12a) ──▶ US6 hàm ──▶ PR S3-35 (04/12)
T056 (02/12) ──▶ N2 gộp (03/12) ─────────────────────────────────────────────┐
PR S3-35 gộp ──▶ T055 Hùng Lân sửa pay() (05/12) ───────────────────────────┤
S3-39 M-14b gộp (05/12) ─────────────────────────────────────────────────────┴──▶ US7 (05–07/12) ──▶ PR S3-36
```

- Kiểm thử nhập hàng chạy cùng lúc với trừ kho (T037) nằm ở Phase 8 vì cần hàm trừ kho (T036).
- T056 làm **trước** mọi việc khác: nếu N2 gộp mà chỉ nhận dòng `PRODUCT` bằng cách tự đọc `products`, US7 phải đổi cách gọi.

## Parallel Example

```text
# Phase 2 song song:
T003 Product  |  T004 Inventory  |  T005 StockMovement  |  T006 StockStatus  |  T007 repositories
# Giao diện M-12a song song (sau T028):
T030 ProductFormModal  |  T031 Import/Adjust/MinQuantity modals  |  T032 StockMovementDrawer
# Đầu US7 song song:
T039 PosInvoiceIntegrationTest  |  T040 PosPage.test  |  T044 pos-api  |  T045 grid + cart
```

## Implementation Strategy

1. **03/12:** Phase 1–4 (danh mục, nhập hàng) và Phase 8 (hàm trừ kho). Gửi T056 ngay 02/12.
2. **04/12:** US3, US4, US5 (M-12a). Mở PR S3-35. Hạn S3-35.
3. **05/12:** Hùng Lân làm T055; Anh Tú gộp M-14b. Phú Trọng bắt đầu US7 backend (T039–T043).
4. **06–07/12:** M-12b (T044–T048), kiểm thử đầu cuối (T049–T050), PR S3-36. Trưa 07/12 là mốc cắt: chưa xong bước thanh toán thì dùng T052.
