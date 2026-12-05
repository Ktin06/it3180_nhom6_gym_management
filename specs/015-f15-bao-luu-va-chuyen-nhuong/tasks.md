---
description: "Danh sách việc F15 – Bảo lưu và chuyển nhượng gói"
---

# Tasks: F15 – Bảo lưu và chuyển nhượng gói

**Input**: `specs/015-f15-bao-luu-va-chuyen-nhuong/` (spec.md, plan.md, research.md, data-model.md, contracts/api.md, quickstart.md)

**Tests**: **Bắt buộc.** Hiến pháp nguyên tắc III và quy tắc mã số 14: mỗi quy tắc nghiệp vụ có kiểm thử JUnit, mỗi kiểm thử mang mã TC ở đầu `@DisplayName`. Viết kiểm thử trước (TDD), chạy thấy đỏ rồi mới viết mã.

**Organization**: theo user story trong spec.md.

## Format: `[ID] [P?] [Story] Mô tả`

- **[P]**: làm song song được (khác file, không chờ việc chưa xong)
- **[Story]**: user story của việc đó

| Nhãn | User story | Ưu tiên |
| --- | --- | --- |
| US1 | US-F15.1.1 Lễ tân tạo yêu cầu bảo lưu | P1 |
| US2 | US-F15.2.1 Quản lý duyệt hoặc từ chối bảo lưu | P1 |
| US3 | US-F15.3.1 Quản lý kết thúc bảo lưu sớm | P2 |
| US4 | US-F15.4.1 Lễ tân tạo chuyển nhượng gói | P1 |
| US5 | US-F15.5.1 Thu phí xong thì gói chuyển sang người nhận | P1 |
| US6 | US-F15.6.1 Xem yêu cầu trong chi nhánh | P2 |

Đường dẫn: `BE` = `backend/src/main/java/vn/edu/hust/nhom6/gym/feature/`, `BT` = `backend/src/test/java/vn/edu/hust/nhom6/gym/feature/`, `FE` = `frontend/src/features/`.

---

## Phase 1: Setup

- [ ] T001 Tạo nhánh `feature/F15-bao-luu-chuyen-nhuong` từ `main` sau khi N1 (S3-10), N3 (S3-12) đã gộp; tạo khung gói `BE/membershipchange/{controller,dto,entity,repository,service}` và `BT/membershipchange/`
- [ ] T002 [P] Tạo collection rỗng `postman/f15-bao-luu-chuyen-nhuong.postman_collection.json` theo khung `quickstart.md`

---

## Phase 2: Foundational (chặn mọi user story)

- [ ] T003 [P] Entity `MembershipFreeze` + enum `FreezeStatus` trong `BE/membershipchange/entity/`, ánh xạ đúng các cột trong data-model.md `membership_freezes.*` (đặc biệt `membership_freezes.status`, `membership_freezes.to_date`)
- [ ] T004 [P] Entity `MembershipTransfer` + enum `TransferStatus` trong `BE/membershipchange/entity/`, theo data-model.md `membership_transfers.*` (đặc biệt `membership_transfers.status`, `membership_transfers.to_membership_id`, `membership_transfers.fee`)
- [ ] T005 [P] `MembershipFreezeRepository`, `MembershipTransferRepository` trong `BE/membershipchange/repository/` (tìm theo `membership_id` + trạng thái; tìm chuyển nhượng theo `invoice_id`)
- [ ] T006 Thêm vào `BE/membership/entity/Membership.java` các hàm `freeze()`, `unfreeze()`, `shiftDates(int days)`, `extendEndDate(int days)`, `markTransferred()` theo data-model.md mục 2 (chuyển trạng thái `memberships.status`) — chạy `./mvnw -B verify` để chắc ddl-auto validate vẫn qua
- [ ] T007 Hàm phạm vi chi nhánh `requireInScope(CurrentUser, Membership)` trong `BE/membershipchange/service/MembershipScope.java` (research R8, BR-F15-12): ngoài phạm vi ném `NotFoundException`
- [ ] T008 [P] `ScheduleLookupRepository` chỉ đọc trong `BE/membershipchange/repository/` (research R6): đếm `pt_sessions` `BOOKED` theo gói; đếm `class_bookings` `BOOKED` của hội viên trong khoảng ngày

**Checkpoint**: entity, repository, phạm vi chi nhánh sẵn sàng.

---

## Phase 3: User Story 1 – Tạo yêu cầu bảo lưu (P1) 🎯 MVP

**Goal**: lễ tân tạo yêu cầu `PENDING` hợp lệ; mọi trường hợp sai bị chặn đúng mã lỗi.
**Independent Test**: gọi `POST /api/v1/membership-freezes` với dữ liệu mẫu, kiểm dòng `membership_freezes` và gói không đổi.

### Tests (viết trước)

- [ ] T009 [P] [US1] `BT/membershipchange/MembershipFreezeCreateIntegrationTest.java`: TC-F15.1.1-01a … TC-F15.1.1-10a (AC-F15.1.1-01 đến -10), gồm biên 6/7/30/31 ngày đọc từ `system_configs`

### Implementation

- [ ] T010 [P] [US1] DTO `CreateFreezeRequest` (Bean Validation theo data-model.md mục 4: `membershipId`, `fromDate`, `toDate`, `reason` ≤ 500) và `FreezeDto` trong `BE/membershipchange/dto/`
- [ ] T011 [US1] `MembershipFreezeService.create(...)` trong `BE/membershipchange/service/MembershipFreezeService.java`: khóa dòng gói (research R2), kiểm BR-F15-01, -02, -03, -05 với `SystemConfigService.getInt` (research R9)
- [ ] T012 [US1] `MembershipFreezeController` `POST /api/v1/membership-freezes` theo contracts/api.md mục 1, `@PreAuthorize("hasAnyRole('BRANCH_MANAGER','RECEPTIONIST')")` (chủ chuỗi `403`, chốt lại 02/12)
- [ ] T013 [US1] Request Postman cho các kịch bản bảo lưu 1–2 của quickstart.md

**Checkpoint**: US1 chạy độc lập.

---

## Phase 4: User Story 2 – Duyệt hoặc từ chối (P1)

**Goal**: duyệt cộng ngày, dời gói nối tiếp, đổi `ACTIVE` ↔ `FROZEN` đúng ngày; từ chối không đổi gói.
**Independent Test**: tạo yêu cầu (US1) → duyệt → kiểm `end_date`, gói nối tiếp, tác vụ nền.

### Tests

- [ ] T014 [P] [US2] `BT/membershipchange/MembershipFreezeDecisionIntegrationTest.java`: TC-F15.2.1-01a … -03a, -05a … -09a (-10a thuộc F8, F9, xem T049)
- [ ] T015 [P] [US2] Thêm vào `BT/membership/MembershipLifecycleIntegrationTest.java`: TC-F15.2.1-04a (tác vụ ngày `from_date`, ngày `to_date + 1`, chạy lại cùng ngày không đổi)
- [ ] T016 [P] [US2] Kiểm thử đồng thời hai quản lý duyệt cùng lúc: TC-F15.2.1-07b trong `BT/membershipchange/MembershipFreezeConcurrencyIntegrationTest.java`

### Implementation

- [ ] T017 [US2] `MembershipFreezeService.approve(...)`, `reject(...)`: kiểm lại BR (spec §3.2 C bước 3), cộng `memberships.end_date`, tăng `memberships.freeze_count` (data-model.md), dời gói `UPCOMING` cùng nhóm, `FROZEN` ngay nếu `from_date` = hôm nay; ghi nhật ký qua `AuditLogService` (N3, BR-F15-13)
- [ ] T018 [US2] Thêm hai bước bảo lưu vào **đầu** `BE/membership/service/MembershipLifecycleService.runDaily` (research R5), truy vấn mới trong `MembershipFreezeRepository`
- [ ] T019 [US2] Endpoint `approve`, `reject` theo contracts/api.md mục 2, 3; chỉ `SUPER_ADMIN`, `BRANCH_MANAGER`
- [ ] T020 [US2] Request Postman kịch bản bảo lưu 3–6

---

## Phase 5: User Story 3 – Hủy, kết thúc bảo lưu sớm (P2)

**Goal**: hủy yêu cầu chờ; kết thúc sớm trả lại ngày chưa dùng.
**Independent Test**: duyệt (US2) → kết thúc sớm → kiểm `to_date`, `end_date`, gói nối tiếp, check-in được.

- [ ] T021 [P] [US3] `BT/membershipchange/MembershipFreezeCancelIntegrationTest.java`: TC-F15.3.1-01a … -05a (-05a: kết thúc đúng ngày `from_date`, không vi phạm `CHECK to_date >= from_date`)
- [ ] T022 [US3] `MembershipFreezeService.cancel(...)` theo BR-F15-06; giữ `membership_freezes.to_date >= from_date` (data-model.md `membership_freezes.to_date`); ghi nhật ký
- [ ] T023 [US3] Endpoint `cancel` theo contracts/api.md mục 4 (lễ tân chỉ với `PENDING`)
- [ ] T024 [US3] Request Postman kịch bản bảo lưu 7

---

## Phase 6: User Story 4 – Tạo chuyển nhượng (P1)

**Goal**: tạo yêu cầu `PENDING` và hóa đơn phí chờ thu, phí do server tính.
**Independent Test**: `POST /api/v1/membership-transfers` → kiểm `membership_transfers`, hóa đơn có một dòng `TRANSFER_FEE`.
**Phụ thuộc**: N2 (S3-11) đã gộp.

- [ ] T025 [P] [US4] `BT/membershipchange/MembershipTransferCreateIntegrationTest.java`: TC-F15.4.1-01a … -08a, gồm biên 29/30 ngày
- [ ] T026 [P] [US4] DTO `CreateTransferRequest` (chỉ `fromMembershipId`, `toMemberId`, không có trường phí – S7) và `TransferDto`
- [ ] T027 [US4] `MembershipTransferService.create(...)`: khóa dòng gói, kiểm BR-F15-07, -08; đọc `TRANSFER_FEE` vào `membership_transfers.fee` (data-model.md); tạo hóa đơn qua hàm của N2: `invoices.member_id` = người nhận (data-model.md `invoices.member_id`), `invoices.source = COUNTER` (data-model.md `invoices.source`), một dòng theo data-model.md `invoice_items.item_type` và `invoice_items.discount_amount` (= 0, BR-F15-09)
- [ ] T028 [US4] Endpoint `POST /api/v1/membership-transfers` theo contracts/api.md mục 6, chỉ `BRANCH_MANAGER`, `RECEPTIONIST` (chủ chuỗi `403`, chốt lại 02/12); kiểm thử TC-F15.4.1-09a (chủ chuỗi tạo chuyển nhượng và thu phí đều `403`); TC-F15.1.1-09a thêm ca chủ chuỗi
- [ ] T029 [US4] Phối hợp Gia Bảo (F14): API áp mã từ chối hóa đơn có dòng `TRANSFER_FEE` (AC-F15.4.1-08) — ghi vào issue F14, không sửa mã F14
- [ ] T030 [US4] Request Postman kịch bản chuyển nhượng 1

---

## Phase 7: User Story 5 – Hoàn tất hoặc hủy theo hóa đơn (P1)

**Goal**: thu phí xong thì gói sang người nhận; hủy hóa đơn thì hủy chuyển nhượng; hết buổi giữa chừng thì hủy và không nhận phí.
**Independent Test**: tạo (US4) → thu tiền F5 → kiểm gói cũ `TRANSFERRED`, gói mới `ACTIVE`.

- [ ] T031 [P] [US5] `BT/membershipchange/MembershipTransferCompleteIntegrationTest.java`: TC-F15.5.1-01a … -03a, -05a, -06a (-04a thuộc F9, xem T048); ca -02a kiểm hóa đơn **thật sự** `CANCELLED` trong CSDL sau khi API trả 422 (research R4)
- [ ] T032 [US5] `MembershipTransferService.completeForPaidInvoice(invoiceId)`: gói cũ `TRANSFERRED` + flush trước, rồi tạo gói mới theo data-model.md mục 3
- [ ] T033 [US5] `MembershipTransferService.abortUnusable(transferId)` với `REQUIRES_NEW` (research R4); `cancelForCancelledInvoice(invoiceId)`
- [ ] T034 [US5] Sửa `BE/invoice/service/InvoiceService.java`: trong `pay()` kiểm điều kiện **trước** `markPaid`, gọi `completeForPaidInvoice` sau đó; trong `cancel()` gọi `cancelForCancelledInvoice`; thêm `completedTransfer` vào `PaymentConfirmationDto` (contracts/api.md mục 8) **Gom một PR (chốt 02/12):** Hùng Lân làm mọi móc nối vào `InvoiceService.pay()`/`cancel()` (F12 trừ kho, F14 trả lượt và hiện mã, F15 hoàn tất hoặc hủy chuyển nhượng, F17 ghi nhật ký hủy hóa đơn và hoàn tiền) trong **một PR**, ngay khi các hàm được gọi đã gộp (04–05/12), để không có nhiều PR cùng sửa `pay()`.
- [ ] T035 [US5] Request Postman kịch bản chuyển nhượng 2–4

---

## Phase 8: User Story 6 – Xem danh sách (P2)

- [ ] T036 [P] [US6] `BT/membershipchange/MembershipChangeListIntegrationTest.java`: TC-F15.6.1-01a
- [ ] T037 [US6] `GET /api/v1/membership-freezes`, `GET /api/v1/membership-transfers` trả `PageResponse` theo contracts/api.md mục 5, 7

---

## Phase 9: Giao diện M-15 (Hùng Lân, sau khi API gộp)

- [x] T038 [P] Kiểu dữ liệu trong `FE/membership-changes/types/membership-changes.ts` theo contracts/api.md
- [x] T039 [P] Hàm gọi API trong `FE/membership-changes/api/membership-changes-api.ts` qua `services/http.ts`
- [x] T040 Thẻ "Bảo lưu": `FreezeTable`, `FreezeForm` trong `FE/membership-changes/components/`; nút Duyệt, Từ chối, Kết thúc chỉ hiện với quản lý
- [x] T041 Thẻ "Chuyển nhượng": `TransferForm`, `TransferTable`; sau khi tạo, nút "Thu tiền" mở trang hóa đơn của `FE/invoices`
- [x] T042 Thay trang tạm `FE/membership-changes/pages/MembershipChangesPage.tsx` (từ N1) bằng trang hai thẻ; kiểm 360px
- [x] T043 [P] Kiểm thử Vitest cho form: thông báo lỗi tiếng Việt, ẩn nút theo vai trò

---

## Phase 10: Phối hợp chức năng khác (không sửa mã của người khác)

- [x] T048 Mở issue cho Trọng Việt (F9): `trainer/repository/PtCommissionLookupRepository.java` tìm dòng hóa đơn qua `membership_transfers` khi `memberships.invoice_item_id` rỗng (AC-F15.5.1-04); kiểm thử TC-F15.5.1-04a nằm ở F9
- [ ] T049 Mở issue cho Gia Bảo (F8, `ClassBookingService`) và Trọng Việt (F9, `PtSessionService`): từ chối đặt lịch vào ngày trong kỳ bảo lưu `APPROVED` (BR-F15-14, AC-F15.2.1-10), gọi hàm của T050
- [ ] T050 [US2] Hàm `MembershipFreezeService.isFrozenOn(membershipId, date)` trong `BE/membershipchange/service/MembershipFreezeService.java` + kiểm thử; gộp sớm để F8, F9 gọi

---

## Phase 11: Polish

- [ ] T044 Ghép `spec.md` + `data-model.md` (mục F) + `contracts/api.md` (mục G) thành `docs/requirements/srs/dac-ta-use-case-f15-bao-luu-va-chuyen-nhuong.md`
- [ ] T045 Chạy `node scripts/export-truy-vet.cjs --check` (không đưa `ma-tran-truy-vet.md` vào PR)
- [ ] T046 `./mvnw -B verify`; `npm run lint && npm test -- --run && npm run build`
- [ ] T047 Tự review theo `docs/guides/checklist-review.md`; chạy lại toàn bộ quickstart.md trên máy

---

## Dependencies & Execution Order

```
N1, N3 gộp ──▶ Phase 1 ──▶ Phase 2 ──▶ US1 ──▶ US2 ──▶ US3
                                   │              └──▶ US6
N2 gộp ────────────────────────────┴──▶ US4 ──▶ US5
API gộp ──▶ Phase 9 (giao diện) ──▶ Phase 10
```

- US1 → US2 → US3: cùng `MembershipFreezeService`, làm lần lượt.
- US4, US5 chờ N2 (hạn 03/12). Trong lúc chờ làm US1–US3.
- US6 làm được ngay sau Phase 2.

## Parallel Example

```text
# Phase 2 song song:
T003 MembershipFreeze entity   |  T004 MembershipTransfer entity  |  T005 repository  |  T008 ScheduleLookupRepository
# Đầu US2 song song (viết kiểm thử):
T014 DecisionIntegrationTest   |  T015 LifecycleIntegrationTest    |  T016 ConcurrencyIntegrationTest
```

## Implementation Strategy

1. **MVP (đến 04/12):** Phase 1–4 (tạo và duyệt bảo lưu). Mở PR API bảo lưu.
2. **05/12:** US4, US5 (chuyển nhượng) sau khi N2 gộp; US3, US6. Mở PR API chuyển nhượng.
3. **05–06/12:** Phase 9 giao diện (S3-24). Mở PR giao diện.
4. Khớp lịch: S3-23 (API) 03–05/12, S3-24 (giao diện) 05–06/12.
