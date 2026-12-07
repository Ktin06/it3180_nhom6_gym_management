---
description: "Danh sách việc F14 – Khuyến mãi"
---

# Tasks: F14 – Khuyến mãi

**Input**: `specs/014-f14-khuyen-mai/` (spec.md, plan.md, research.md, data-model.md, contracts/api.md, quickstart.md)

**Tests**: **Bắt buộc.** Hiến pháp nguyên tắc III và quy tắc mã số 14: mỗi quy tắc nghiệp vụ có kiểm thử JUnit, mỗi kiểm thử mang mã TC ở đầu `@DisplayName`. Viết kiểm thử trước (TDD), chạy thấy đỏ rồi mới viết mã.

**Organization**: theo user story trong spec.md.

## Format: `[ID] [P?] [Story] Mô tả`

- **[P]**: làm song song được (khác file, không chờ việc chưa xong)
- **[Story]**: user story của việc đó

| Nhãn | User story | Ưu tiên |
| --- | --- | --- |
| US1 | US-F14.1.1 Quản lý tạo mã giảm giá | P1 |
| US2 | US-F14.2.1 Quản lý sửa hoặc ngừng mã | P2 |
| US3 | US-F14.3.1 Quản lý xem mã trong phạm vi | P2 |
| US4 | US-F14.4.1 Lễ tân áp mã giảm giá cho khách | P1 |
| US5 | US-F14.5.1 Lễ tân gỡ mã nhập nhầm, trả lượt khi hủy | P1 |

Đường dẫn: `BE` = `backend/src/main/java/vn/edu/hust/nhom6/gym/feature/`, `BT` = `backend/src/test/java/vn/edu/hust/nhom6/gym/feature/`, `FE` = `frontend/src/features/`.

**Giao việc:** T001–T032 Phạm Gia Bảo (S3-33, API). T033–T042 Nguyễn Anh Tú (S3-39, giao diện). T043–T048 mở issue cho người giữ mã khác. T049–T052 hoàn thiện (mỗi người phần mình).

---

## Phase 1: Setup

- [x] T001 Tạo nhánh `feature/F14-api-khuyen-mai` từ `main` sau khi N3 (S3-12) đã gộp; tạo khung gói `BE/promotion/{controller,dto,entity,repository,service}` và `BT/promotion/`
- [x] T002 [P] Tạo collection rỗng `postman/f14-khuyen-mai.postman_collection.json` theo khung `quickstart.md`

---

## Phase 2: Foundational (chặn mọi user story)

- [x] T003 [P] Entity `Promotion` + enum `PromotionType`, `PromotionStatus` trong `BE/promotion/entity/`, ánh xạ đủ cột data-model.md `promotions.*` (đặc biệt `promotions.version` là `@Version`, `promotions.used_count`, `promotions.branch_id` rỗng được) — chạy `./mvnw -B verify` để chắc `ddl-auto = validate` qua
- [x] T004 [P] Enum `PromotionDisplayStatus` (`RUNNING`, `SCHEDULED`, `EXPIRED`, `USED_UP`, `INACTIVE`) + hàm `Promotion.displayStatus(OffsetDateTime now)` theo thứ tự ưu tiên BR-F14-13 (data-model.md mục 2)
- [x] T005 [P] `PromotionRepository` trong `BE/promotion/repository/`: `existsByCode`, `findByCode`, `findByCodeForUpdate` (`@Lock(PESSIMISTIC_WRITE)`, research R5), `findByIdForUpdate`, truy vấn danh sách có lọc phạm vi, tình trạng (`CASE`, research R6), một phần mã
- [x] T006 [P] Kiểm thử đơn vị `BT/promotion/PromotionDiscountTest.java`: TC-F14.4.1-01a, -02a, -03a (công thức BR-F14-03, gồm tràn số với tạm tính lớn); TC-F14.3.1-02a (tình trạng hiển thị, đồng hồ giả)
- [x] T007 `PromotionDiscount.compute(Promotion, int subtotal)` trong `BE/promotion/service/` theo data-model.md mục 3 (tính bằng `long`, `floor`, trần, không vượt tạm tính)
- [x] T008 `PromotionCodes.normalize(String)` và kiểm định dạng `^[A-Z0-9-]{3,50}$` (research R2); sai thì `InvalidRequestException` (400)
- [x] T009 Hàm phạm vi trong `BE/promotion/service/PromotionScope.java` (research R7, BR-F14-09): `requireReadable` (chi nhánh khác `404`), `requireEditable` (toàn chuỗi với QL `403`), `branchForCreate`

**Checkpoint**: entity, repository, cách tính, phạm vi sẵn sàng. Không cần N2.

---

## Phase 3: User Story 1 – Tạo mã (P1) 🎯 MVP

**Goal**: quản lý, chủ chuỗi tạo mã hợp lệ; mọi trường hợp sai bị chặn đúng mã lỗi.
**Independent Test**: `POST /api/v1/promotions` với dữ liệu mẫu, kiểm dòng `promotions`.

### Tests (viết trước)

- [x] T010 [P] [US1] `BT/promotion/PromotionCreateIntegrationTest.java`: TC-F14.1.1-01a … TC-F14.1.1-10a (AC-F14.1.1-01 đến -10), gồm biên 0/1/100/101 phần trăm, 999/1.000 đ, mã trùng khác hoa thường, ghi nhật ký `CREATE`

### Implementation

- [x] T011 [P] [US1] DTO `CreatePromotionRequest` (Bean Validation theo data-model.md mục 4) và `PromotionDto` (contracts/api.md mục 1, có `remainingUses`, `displayStatus`, `version`) trong `BE/promotion/dto/`
- [x] T012 [US1] `PromotionService.create(...)`: chuẩn hóa mã, kiểm BR-F14-02, `branch_id` theo `PromotionScope.branchForCreate`; trùng mã `409` (bắt cả `DataIntegrityViolationException`, research R2); ghi nhật ký `CREATE` (research R10)
- [x] T013 [US1] `PromotionController` `POST /api/v1/promotions`, `@PreAuthorize("hasAnyRole('SUPER_ADMIN','BRANCH_MANAGER')")`
- [x] T014 [US1] Request Postman kịch bản quản lý mã 1–3

**Checkpoint**: US1 chạy độc lập. Mở PR sớm được nếu N2 chưa gộp.

---

## Phase 4: User Story 2 – Sửa, ngừng, mở lại (P2)

**Goal**: sửa có khóa lạc quan, khóa mức giảm khi đã có lượt; ngừng, mở lại.
**Independent Test**: tạo (US1) → sửa → ngừng → mở lại; kiểm `promotions` và nhật ký.

- [x] T015 [P] [US2] `BT/promotion/PromotionUpdateIntegrationTest.java`: TC-F14.2.1-01a … -08a. Riêng phần "áp mã đã ngừng bị 422" của AC-F14.2.1-04 cần API áp mã, nên viết thành TC-F14.2.1-04b trong T023
- [x] T016 [P] [US2] DTO `UpdatePromotionRequest` (không có `code`, `branchId`, `usedCount`, `status`; bắt buộc `version`)
- [x] T017 [US2] `PromotionService.update(...)`: so `version` (khác thì `409`); kiểm BR-F14-02 trên giá trị mới; BR-F14-10 (`usageLimit ≥ usedCount`; `usedCount > 0` thì cấm đổi `type`, `value`, `maxDiscount`, `minAmount`); nhật ký `UPDATE` chỉ trường đã đổi
- [x] T018 [US2] `PromotionService.deactivate`, `activate`: đã ở trạng thái đó thì `422`; nhật ký `DEACTIVATE`, `ACTIVATE`
- [x] T019 [US2] Endpoint `PUT /api/v1/promotions/{id}`, `/deactivate`, `/activate` theo contracts/api.md mục 2–4
- [x] T020 [US2] Request Postman kịch bản quản lý mã 4–5

---

## Phase 5: User Story 3 – Xem danh sách (P2)

- [x] T021 [P] [US3] `BT/promotion/PromotionListIntegrationTest.java`: TC-F14.3.1-01a … -03a
- [x] T022 [US3] `GET /api/v1/promotions` (`PageResponse`, lọc `status`, `q`, `branchId` chỉ CC, `size` 1–100) và `GET /api/v1/promotions/{id}` theo contracts/api.md mục 5, 6; Postman kịch bản quản lý mã 6

---

## Phase 6: User Story 4 – Áp mã vào hóa đơn chờ (P1)

**Goal**: áp mã đúng số tiền, chia đúng xuống dòng, giữ lượt; mọi điều kiện sai bị chặn đúng câu.
**Independent Test**: lập hóa đơn bán gói (F3) → `POST /api/v1/invoices/{id}/promotion` → kiểm `invoices`, `invoice_items`, `promotions.used_count`.
**Phụ thuộc**: N2 (S3-11) đã gộp **có** các hàm ở research R3 (xem T043).

### Tests

- [x] T023 [P] [US4] `BT/promotion/InvoicePromotionApplyIntegrationTest.java`: TC-F14.4.1-01a … -14a, -16a, -17a, -19a (-19a chờ T044 gộp), -20a (hóa đơn `MEMBER_PORTAL` tạo bằng `PortalInvoiceService.createForMember` có sẵn) và TC-F14.2.1-04b; hóa đơn nhiều dòng (-04a, -05a) dựng bằng hàm của N2
- [x] T024 [P] [US4] `BT/promotion/InvoicePromotionConcurrencyIntegrationTest.java`: TC-F14.4.1-15a (hai luồng tranh lượt cuối) và TC-F14.4.1-15b (hai mã khác nhau vào cùng hóa đơn: một `409`, `used_count` của bên thua không đổi)
- [x] T025 [P] [US4] `BT/promotion/PromotionPtCommissionTest.java`: TC-F14.4.1-18a — gọi `PtCommission.calculate` có sẵn với dòng gói PT sau khi chia (research R11), không sửa mã F9

### Implementation

- [x] T026 [P] [US4] DTO `ApplyPromotionRequest` (chỉ `code`, `@NotBlank`, `@Size(max = 50)`) và `InvoiceDiscountDto` (contracts/api.md mục 7)
- [x] T027 [US4] `InvoicePromotionService.apply(me, invoiceId, code)` theo thứ tự research R3, R5: `InvoiceService.getInScope` → kiểm BR-F14-04 a (dùng `requireWithinPaymentDeadline`, kiểm dòng `TRANSFER_FEE`) → `findByCodeForUpdate` → kiểm BR-F14-04 b → `PromotionDiscount.compute` → `Invoice.applyDiscount` + `InvoiceService.saveDiscount` (N2) → `used_count + 1` → nhật ký `APPLY_PROMOTION`
- [x] T028 [US4] `InvoicePromotionController` `POST /api/v1/invoices/{invoiceId}/promotion`, `@PreAuthorize("hasAnyRole('SUPER_ADMIN','BRANCH_MANAGER','RECEPTIONIST')")` (research R8)
- [x] T029 [US4] Request Postman kịch bản áp, gỡ mã 1–3, 5–6, 9

---

## Phase 7: User Story 5 – Gỡ mã, trả lượt (P1)

- [x] T030 [P] [US5] `BT/promotion/InvoicePromotionRemoveIntegrationTest.java`: TC-F14.5.1-01a … -03a, -06a, -07a; TC-F14.5.1-04a, -05a (hủy hóa đơn trả lượt) chờ T045 gộp
- [x] T031 [US5] `PromotionUsageService.release(promotionId)` (`MANDATORY`, khóa dòng, không xuống dưới 0; research R4) + `InvoicePromotionService.remove(...)` (`Invoice.clearDiscount`, `used_count − 1`, nhật ký `REMOVE_PROMOTION`). **Gộp trong PR API** để Hùng Lân gọi được ở T045
- [x] T032 [US5] Endpoint `DELETE /api/v1/invoices/{invoiceId}/promotion` (contracts/api.md mục 8); Postman kịch bản áp, gỡ mã 4, 7–8

**Checkpoint**: API F14 xong (S3-33, hạn 04/12).

---

## Phase 8: Giao diện (Nguyễn Anh Tú, S3-39)

### Ô nhập mã M-14b – PR riêng, **gộp 05/12**

- [x] T033 [P] Kiểu dữ liệu `FE/promotions/types/promotion.ts` và hàm gọi API `FE/promotions/api/promotions-api.ts` qua `services/http.ts` theo contracts/api.md (mục 7, 8 trước)
- [x] T034 `FE/promotions/components/PromotionCodeInput.tsx` theo research R9: ô nhập, nút "Áp dụng"; đã có mã thì hiện "Đã áp mã HE2026: −150.000 đ" và nút "Gỡ mã"; lỗi `422` hiện nguyên câu của server; số tiền lấy từ phản hồi (S7); rộng 360px
- [x] T035 [P] Vitest cho `PromotionCodeInput`: áp thành công cập nhật tổng, hiện câu lỗi `422`, gỡ mã, khóa nút khi đang gửi
- [x] T036 Gắn M-14b vào `/ban-goi` (`FE/packages/pages/SellPackagePage.tsx`, thẻ "Hóa đơn vừa tạo") và `/hoa-don/{id}` (`FE/invoices/pages/InvoiceDetailPage.tsx`, thẻ "Thu tiền và xử lý hóa đơn chờ"; đọc mã đang áp từ `promotionCode` của T044). Mời Hùng Lân duyệt thêm phần `InvoiceDetailPage` (chốt 02/12)
- [ ] T037 Báo Phú Trọng (S3-36) cách dùng `PromotionCodeInput` khi PR gộp

### Màn quản lý mã M-14

- [ ] T038 [P] Hàm gọi API quản lý mã (contracts/api.md mục 1–6) trong `FE/promotions/api/promotions-api.ts`
- [ ] T039 `FE/promotions/components/PromotionTable.tsx`: cột mã, loại và mức giảm, thời gian (giờ Việt Nam), lượt đã dùng / tối đa, tình trạng (nhãn BR-F14-13), chi nhánh; lọc tình trạng, tìm mã
- [ ] T040 `FE/promotions/components/PromotionForm.tsx`: tạo, sửa; ẩn "mức giảm tối đa" khi `FIXED`; khóa ô loại, giá trị, mức tối đa, mức tối thiểu khi `usedCount > 0`; chủ chuỗi chọn chi nhánh hoặc "Toàn chuỗi"; gửi `version` khi sửa, `409` thì báo tải lại
- [ ] T041 Thay trang tạm `FE/promotions/pages/PromotionsPage.tsx` (từ N1); nút Ngừng, Mở lại; quản lý không thấy nút sửa trên mã toàn chuỗi; kiểm 360px
- [ ] T042 [P] Vitest cho form và bảng: ẩn, khóa trường theo loại và `usedCount`; thông báo lỗi tiếng Việt

---

## Phase 9: Phối hợp chức năng khác (không sửa mã của người khác)

- [ ] T043 Bình luận vào #293 (S3-11, N2) cho **Thái Hùng Lân** (nháp ở `HKT/spec-kit/issue-nhap-f14.md` mục C): `Invoice.applyDiscount(promotionId, discount)` chia `discount_amount` theo BR-F14-05, `Invoice.clearDiscount()`, kiểm loại dòng `TRANSFER_FEE`, `InvoiceService.saveDiscount(invoice)` đổi lỗi khóa lạc quan thành `409` (research R3). **Làm ngay 02/12** vì N2 gộp 03/12
- [ ] T044 Mở issue cho **Thái Hùng Lân (F5)**: `InvoiceDetailDto` thêm `promotionCode`; `InvoicePdfRenderer` in "Giảm giá (HE2026)" (BR-F14-15, AC-F14.4.1-19); kiểm thử TC-F14.4.1-19a nằm ở F5 hoặc gọi API F5 từ T023
- [ ] T045 Mở issue cho **Thái Hùng Lân (F5, F7)**: gọi `PromotionUsageService.release(promotionId)` trong `InvoiceService.cancel` và `PortalInvoiceService.cancelIfPending` khi hóa đơn có mã (research R4, AC-F14.5.1-04, -05); sau khi T031 gộp **Gom một PR (chốt 02/12):** Hùng Lân làm mọi móc nối vào `InvoiceService.pay()`/`cancel()` (F12 trừ kho, F14 trả lượt và hiện mã, F15 hoàn tất hoặc hủy chuyển nhượng, F17 ghi nhật ký hủy hóa đơn và hoàn tiền) trong **một PR**, ngay khi các hàm được gọi đã gộp (04–05/12), để không có nhiều PR cùng sửa `pay()`.
- [ ] T046 Bình luận vào S3-13 cho **Nguyễn Phú Trọng (N4)**: dữ liệu mẫu mã khuyến mãi theo quickstart.md "Chuẩn bị"
- [ ] T047 Báo **Bùi Trần Đức Việt (F17)**: thêm nhãn tiếng Việt cho `action` `ACTIVATE`, `APPLY_PROMOTION`, `REMOVE_PROMOTION`, `entity` `promotions`, và khóa tiền `discount` (BR-F17-08, BR-F17-10; research R10)
- [ ] T048 Báo **Nguyễn Anh Tú (N1)**: route `/khuyen-mai` và menu "Khuyến mãi" chỉ cho `BRANCH_MANAGER`, `SUPER_ADMIN` (kiểm lại trong PR N1)

---

## Phase 10: Polish

- [ ] T049 Chạy `node scripts/export-truy-vet.cjs --check` (không đưa `ma-tran-truy-vet.md` vào PR)
- [ ] T050 `./mvnw -B verify`; `npm run lint && npm test -- --run && npm run build`
- [ ] T051 Tự review theo `docs/guides/checklist-review.md`; chạy lại toàn bộ quickstart.md trên máy
- [ ] T052 (Trưởng nhóm, code freeze 08/12) Ghép `spec.md` + `data-model.md` (mục F) + `contracts/api.md` (mục G) thành `docs/requirements/srs/dac-ta-use-case-f14-khuyen-mai.md` bằng `HKT/spec-kit/ghep_srs.py`

---

## Dependencies & Execution Order

```
N3 gộp ──▶ Phase 1 ──▶ Phase 2 ──▶ US1 ──▶ US2
                                │     └──▶ US3
T043 → N2 gộp (03/12) ──────────┴──▶ US4 ──▶ US5 ──▶ PR API (04/12)
PR API ──▶ T033–T037 M-14b (gộp 05/12) ──▶ Phú Trọng gắn POS (S3-36)
       └─▶ T038–T042 M-14 (06/12)
T031 gộp ──▶ T045 (Hùng Lân)
```

- US1 → US2: cùng `PromotionService`, làm lần lượt. US3 làm ngay sau Phase 2.
- US4, US5 chờ N2 (hạn 03/12). Trong lúc chờ làm US1–US3 (kế hoạch Sprint 3 mục 10, chỗ tắc số 2).
- T043 làm **trước** mọi việc khác: nếu N2 gộp mà thiếu hàm, US4 bị chặn.

## Parallel Example

```text
# Phase 2 song song:
T003 Promotion entity  |  T004 PromotionDisplayStatus  |  T005 PromotionRepository  |  T006 PromotionDiscountTest
# Đầu US4 song song (viết kiểm thử):
T023 ApplyIntegrationTest  |  T024 ConcurrencyIntegrationTest  |  T025 PtCommissionTest
```

## Implementation Strategy

1. **03/12 (Gia Bảo):** Phase 1–3, rồi US2, US3. Mở PR "quản lý mã" nếu N2 chưa gộp.
2. **04/12 (Gia Bảo):** US4, US5 sau khi N2 gộp. Mở PR "áp mã". Hạn S3-33.
3. **05/12 (Anh Tú):** M-14b (T033–T037), gộp trong ngày để Phú Trọng gắn POS.
4. **06/12 (Anh Tú):** M-14 (T038–T042). Hạn S3-39.

## Phase 11: Convergence (S3-39a, #355)

- [x] T053 [US4] Làm mới hoặc ẩn VietQR khi tải lại chi tiết hóa đơn mà tổng tiền đã đổi do áp hoặc gỡ mã từ phiên khác. Giữ nút xác nhận chuyển khoản ở trạng thái khóa trong lúc đồng bộ số tiền. Bổ sung Vitest đổi tổng từ 350.000 đ thành 500.000 đ sau khi tải lại và xác nhận QR cũ biến mất (T036, AC-F14.4.1-20, BR-F5-01, partial).
- [x] T054 [US4] Kiểm tra độ dài mã trong `PromotionCodeInput` và hiển thị lỗi khi mã vượt 50 ký tự. Thêm Vitest nhập 51 ký tự và xác nhận không gửi yêu cầu áp mã bằng chuỗi bị cắt (T034–T035, UC-F14.4 E1, partial).
- [x] T055 [US4] Rà mã TC trên ca chủ chuỗi thấy mã đã áp trong `InvoiceDetailPage.test.tsx`. Giữ liên kết với AC-F14.4.1-19 và dùng mã theo AC-F14.4.1-14 cho ca kiểm tra hành vi từ chối tương ứng (T035–T036, AC-F14.4.1-14, partial).
