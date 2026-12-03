# Research: F15 – Bảo lưu và chuyển nhượng gói

Mỗi mục: **Quyết định**, **Lý do**, **Phương án đã cân nhắc**. Đọc từ mã trên `main` ngày 01/12/2026.

## R1. Không cần migration mới

- **Quyết định:** dùng nguyên `membership_freezes` (V3_06) và `membership_transfers` (V3_07). Không thêm cột, không thêm chỉ mục.
- **Lý do:** đủ cột cho mọi BR. Chống trùng yêu cầu `PENDING` bằng khóa dòng gói (R2), nên không cần chỉ mục duy nhất. Không phải giữ số migration ở #110 (danh sách giữ số migration).
- **Đã cân nhắc:** thêm chỉ mục duy nhất có điều kiện `WHERE status = 'PENDING'` trên `membership_id` và `from_membership_id`. Chắc hơn ở mức cơ sở dữ liệu, nhưng tốn một migration `V9_xx` và phải giữ số. Có thể thêm sau nếu kiểm thử đồng thời lộ lỗi.
- **Ghi chú:** `rejected` không có cột lý do riêng. Lý do từ chối (nếu có) không lưu. SRS không đòi.

## R2. Chống thao tác trùng (NF6)

- **Quyết định:** tạo yêu cầu, duyệt, kết thúc sớm đều khóa dòng gói trước bằng `entities.refresh(membership, LockModeType.PESSIMISTIC_WRITE)`, rồi mới đọc lại trạng thái yêu cầu. Lỗi `@Version` trên `memberships` thì đổi thành `409`.
- **Lý do:** đúng mẫu đang dùng ở `MembershipService.deductSessionForCheckin` và `deductPtSession`. Hai quản lý duyệt cùng lúc sẽ chạy lần lượt; người sau thấy yêu cầu đã `APPROVED` và nhận `409`.
- **Đã cân nhắc:** chỉ dựa vào `@Version`. Bị lọt khi hai giao dịch cùng đọc yêu cầu `PENDING` trước khi một bên ghi.

## R3. Hoàn tất chuyển nhượng gắn vào `InvoiceService.pay()` và `cancel()`

- **Quyết định:** trong `pay()`, sau `markPaid`, thêm nhánh cho dòng `TRANSFER_FEE`: gọi `MembershipTransferService.completeForPaidInvoice(invoiceId)`. Trong `cancel()`, gọi `cancelForCancelledInvoice(invoiceId)`.
- **Lý do:** `pay()` đã xử lý dòng `PACKAGE` theo đúng kiểu này (`activateForPaidInvoice`), trong cùng giao dịch. `InvoiceService` do Hùng Lân giữ (kế hoạch mục 4), nên cùng người làm.
- **Đã cân nhắc:** phát sự kiện `InvoicePaidEvent` để F15 nghe. Tách rời hơn, nhưng thêm một cơ chế mới cho một chỗ gọi duy nhất.

## R4. Gói hết buổi lúc thu phí (UC-F15.5 A1)

- **Quyết định:** kiểm điều kiện **trước** `markPaid`. Không đạt thì gọi `MembershipTransferService.abortUnusable(transferId)` có `@Transactional(propagation = REQUIRES_NEW)`: hủy hóa đơn và chuyển nhượng trong giao dịch riêng, rồi ném `BusinessRuleException` (422).
- **Lý do:** ném 422 trong giao dịch của `pay()` thì mọi thay đổi bị hoàn tác, kể cả việc hủy. Giao dịch riêng giữ được việc hủy. Kiểm trước khi ghi gì vào hóa đơn, nên hai giao dịch không tranh cùng một dòng.
- **Đã cân nhắc:**
  - (a) Chỉ trả 422, để hóa đơn `PENDING`, lễ tân tự hủy. Đơn giản, nhưng khác bản chốt phạm vi dòng 89 ("hủy yêu cầu và hóa đơn phí").
  - (b) Trả 200 với kết quả "đã hủy". Sai nghĩa: lễ tân tưởng đã thu tiền.

## R5. Tác vụ nền bảo lưu

- **Quyết định:** thêm hai bước vào **đầu** `MembershipLifecycleService.runDaily`, trước `expireOverdue`:
  1. `FROZEN` → `ACTIVE` cho gói có yêu cầu `APPROVED` gần nhất với `to_date < today`.
  2. `ACTIVE` → `FROZEN` cho gói có yêu cầu `APPROVED` với `from_date <= today <= to_date`.
- **Lý do:** cùng một lượt, cùng giao dịch, cùng cơ chế thử lại và chạy bù khi khởi động của `MembershipLifecycleJob`. Gỡ `FROZEN` trước để bước `EXPIRED` thấy đúng trạng thái. `findDueToExpire` chỉ xét `ACTIVE`; gói `FROZEN` không bị `EXPIRED` nhầm, vì `end_date` đã được cộng thêm ngày bảo lưu.
- **Đã cân nhắc:** tác vụ riêng của F15. Hai tác vụ 00:00 có thể chạy chồng, sai thứ tự với `EXPIRED`.
- **Cần báo:** `MembershipLifecycleService` thuộc gói `membership` (Hùng Lân giữ), nên không đụng mã người khác.

## R6. Lịch đã đặt trong khoảng bảo lưu (BR-F15-05) và trước chuyển nhượng (BR-F15-07)

- **Quyết định:** truy vấn chỉ đọc trong gói `membershipchange`:
  - Gói PT: `pt_sessions` `status = 'BOOKED'` và `membership_id` = gói.
  - Gói TIME: `class_bookings` `status = 'BOOKED'` của hội viên, ngày buổi lớp (`class_sessions.occurrence_date`) trong khoảng.
  - Gói SESSION: không có lịch đặt (gói SESSION không đặt lớp).
- **Lý do:** quy tắc "repository của người khác không thêm hàm" (kế hoạch mục 4). Truy vấn native chỉ đọc đặt trong gói của mình, như F16 làm.

## R7. Một bảo lưu tại một thời điểm

- **Quyết định:** từ chối tạo yêu cầu mới khi gói còn yêu cầu `APPROVED` có `to_date >= today`.
- **Lý do:** hai khoảng bảo lưu chồng nhau làm `end_date` bị cộng hai lần cho cùng ngày.
- **Đã vào spec:** BR-F15-03 và AC-F15.1.1-10 (clarify Q1).

## R8. Phạm vi chi nhánh (BR-F15-12)

- **Quyết định:** gói trong phạm vi nếu `memberships.branch_id = staff.branch_id`, hoặc `branch_id IS NULL` và `members.home_branch_id = staff.branch_id`. Chủ chuỗi bỏ qua. Ngoài phạm vi trả 404.
- **Lý do:** giống cách `InvoiceService.getInScope` và `MembershipService.listForStaff` đang làm.

## R9. Phí và tham số

- **Quyết định:** `SystemConfigService.getInt(branchId, "TRANSFER_FEE")` với `branchId` = chi nhánh của gói (rỗng thì chi nhánh nhà của người chuyển). Tương tự cho `FREEZE_*`, `TRANSFER_MIN_DAYS`.
- **Lý do:** `system_configs` cho phép giá trị riêng theo chi nhánh, `getInt` đã có sẵn.

## R10. Màn hình

- **Quyết định:** `frontend/src/features/membership-changes/` (theo bảng màn hình M-15), một trang hai thẻ "Bảo lưu", "Chuyển nhượng". Nút "Thu tiền" chuyển sang trang hóa đơn có sẵn ở `features/invoices`.
- **Lý do:** route, menu do Anh Tú tạo ở N1 (S3-10); trang tạm nằm sẵn trong thư mục này.
