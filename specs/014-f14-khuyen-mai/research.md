# Research: F14 – Khuyến mãi

Mỗi mục: **Quyết định**, **Lý do**, **Phương án đã cân nhắc**. Đọc từ mã trên `main` ngày 02/12/2026 (commit `a79896dd`).

## R1. Không cần migration mới

- **Quyết định:** dùng nguyên bảng `promotions` (`V6_04`) và các cột `invoices.promotion_id`, `invoices.discount`, `invoice_items.discount_amount` (`V6_05`, `V6_06`). Không thêm cột, không thêm chỉ mục.
- **Lý do:** đủ cột cho mọi BR. `code` đã `UNIQUE` (có sẵn chỉ mục). `CHECK used_count <= usage_limit` chặn vượt lượt ở mức cơ sở dữ liệu. Không phải giữ số migration ở #110.
- **Ràng buộc chặt hơn CHECK:** CHECK cho `FIXED` chỉ đòi `value >= 0`, `max_discount >= 0`. BR-F14-02 đòi từ 1.000 đ. Kiểm ở DTO và service; không đổi CHECK.
- **Đã cân nhắc:** thêm cột `name`, `description` để màn M-14 dễ đọc. Ngoài ERD, tốn một migration `V9_xx`. Bỏ.

## R2. Chuẩn hóa và trùng mã

- **Quyết định:** service `trim()` rồi `toUpperCase(Locale.ROOT)` trước khi kiểm định dạng `^[A-Z0-9-]{3,50}$`, lưu và tìm. Trước khi lưu, kiểm `existsByCode`; nếu hai yêu cầu tạo cùng mã lọt qua cùng lúc thì bắt `DataIntegrityViolationException` của ràng buộc `UNIQUE` và đổi thành `409`.
- **Lý do:** lưu sẵn chữ in hoa nên so khớp chính xác, dùng được chỉ mục `UNIQUE`, không cần `lower()` hay chỉ mục hàm.
- **Bean Validation:** DTO kiểm `@NotBlank`, `@Size(max = 50)` trên chuỗi thô; định dạng kiểm sau khi chuẩn hóa (để ` he2026 ` hợp lệ). Sai định dạng trả `400` qua `InvalidRequestException`.

## R3. Hàm cần có từ N2 (S3-11, Hùng Lân)

- **Quyết định:** F14 tính số tiền giảm (`PromotionDiscount.compute`) rồi gọi N2. N2 cung cấp:
  1. `Invoice.applyDiscount(Long promotionId, int discount)`: đặt `promotion_id`, `discount`, chia `discount_amount` theo BR-F14-05, tính lại `total`. Chặn lỗi lập trình khi hóa đơn không `PENDING`, đã có mã, hoặc `discount > subtotal`.
  2. `Invoice.clearDiscount()`: `promotion_id` rỗng, `discount = 0`, mọi dòng `discount_amount = 0`, `total = subtotal`.
  3. `Invoice.hasItemType(InvoiceItemType)` (hoặc tương đương) để F14 biết hóa đơn có dòng `TRANSFER_FEE`.
  4. `InvoiceService.saveDiscount(Invoice)`: `saveAndFlush`, bắt `OptimisticLockingFailureException` đổi thành `409` với câu của F5.
- **Lý do:** kế hoạch Sprint 3 mục 7: `Invoice`, `InvoiceService` chỉ Hùng Lân sửa; N2 đã nhận việc "nhận số tiền giảm, phân bổ `discount_amount`". Chia dòng nằm trong entity `Invoice` vì `addItem` đang tính tổng ở đó.
- **Lệch với issue #293 (đọc 02/12):** #293 cho hàm tạo hóa đơn nhận số tiền giảm và `promotion_id` **lúc tạo**, và ghi "số lẻ dồn vào một dòng" mà không nói dòng nào. F14 đã chốt áp lên hóa đơn chờ có sẵn (BR-F14-14), nên cần thêm bốn hàm trên và cách chia phần lẻ của BR-F14-05. Phần nhận giảm giá lúc tạo có thể giữ (dùng chung hàm chia) nhưng F14 không gọi. Nháp bình luận: `HKT/spec-kit/issue-nhap-f14.md` mục C (T043).
- **Đã cân nhắc:** F14 tự ghi `invoice_items.discount_amount` bằng câu `UPDATE`. Nhanh nhưng phá quy tắc file dùng chung và bỏ qua `@Version` của hóa đơn. Bỏ.
- **Đọc hóa đơn:** F14 gọi `InvoiceService.getInScope(invoiceId, me)` (có sẵn, trả `404` khi ngoài chi nhánh) và `InvoiceService.requireWithinPaymentDeadline(invoice)` (có sẵn, câu lỗi BR-F5-07).

## R4. Trả lượt khi hủy hóa đơn

- **Quyết định:** F14 có `PromotionUsageService.release(Long promotionId)` (`@Transactional(propagation = MANDATORY)`): khóa dòng mã, `used_count − 1` (không xuống dưới 0). Hùng Lân gọi hàm này:
  - trong `InvoiceService.cancel` (UC-F5.3 A1), và
  - trong `PortalInvoiceService.cancelIfPending` (F7 tự hủy),
  khi `invoice.getPromotionId() != null`, cùng giao dịch với việc hủy.
- **Lý do:** `PromotionUsageService` chỉ phụ thuộc `PromotionRepository`, không gọi `InvoiceService`, nên không tạo vòng phụ thuộc bean. Cùng kiểu F15 gắn vào `pay()`, `cancel()` (F15 R3).
- **Đã cân nhắc:** `InvoiceService` phát sự kiện `InvoiceCancelledEvent`, F14 nghe bằng `@EventListener`. Tách rời hơn, nhưng thêm cơ chế mới cho hai chỗ gọi. Bỏ.
- **Hoàn tiền:** không gọi `release` (BR-F14-07). `RefundService` không đổi.

## R5. Thao tác đồng thời (NF6)

- **Quyết định:**
  - Áp mã: `PromotionRepository.findByCodeForUpdate(code)` với `@Lock(PESSIMISTIC_WRITE)` rồi mới kiểm lượt và tăng `used_count`. Gỡ mã và trả lượt cũng khóa dòng mã trước khi giảm.
  - Hóa đơn: dựa vào `invoices.version` (N2 `saveDiscount` đổi xung đột thành `409`). Hai người áp hai mã khác nhau vào cùng hóa đơn: một bên `409`, giao dịch bị hoàn tác cả phần tăng `used_count`.
  - Sửa mã: `UpdatePromotionRequest` mang `version` client đang xem; khác `promotions.version` hiện tại thì `409`. Lỗi `@Version` lúc flush cũng đổi thành `409`.
- **Lý do:** tranh lượt cuối là tình huống chắc chắn xảy ra khi chạy khuyến mãi. Khóa bi quan cho kết quả rõ (người sau `422` hết lượt) thay vì `409` khó hiểu. Đúng mẫu `@Lock(PESSIMISTIC_WRITE)` đã dùng ở `UserRepository`.
- **Thứ tự khóa:** đọc hóa đơn (không khóa) → khóa dòng mã → flush hóa đơn. Luồng hủy: flush hóa đơn → khóa dòng mã. Hóa đơn chỉ dùng khóa lạc quan, nên không có hai khóa dòng chờ nhau.
- **Ghi chú:** tăng `used_count` làm tăng `promotions.version`. Quản lý đang mở form sửa sẽ nhận `409` nếu mã vừa được áp. Chấp nhận được (UC-F14.2 E4 đã ghi).

## R6. Thời gian và tình trạng hiển thị

- **Quyết định:** `startAt`, `endAt` nhận và trả dạng ISO có múi giờ (`2026-12-01T00:00:00+07:00`), lưu `timestamptz` (UTC). Thời điểm áp lấy từ `VnTime.now()` (bean dùng chung, như `InvoiceService`). Tình trạng hiển thị (BR-F14-13) tính trong truy vấn danh sách bằng `CASE` theo đúng thứ tự ưu tiên, để lọc và phân trang ở cơ sở dữ liệu.
- **Lý do:** form chọn ngày giờ theo giờ Việt Nam; gửi kèm `+07:00` thì server không phải đoán múi giờ.
- **Biên:** `start_at ≤ now ≤ end_at` (bao cả hai đầu). Form chỉ chọn đến phút; kiểm thử AC-F14.4.1-06 dùng đồng hồ giả.

## R7. Phạm vi chi nhánh

- **Quyết định:** chi nhánh của quản lý, lễ tân lấy qua `StaffService.requireBranchId(userId)` (như `InvoiceService`); chủ chuỗi `me.isOwner()` bỏ qua.
  - Xem: quản lý thấy `branch_id = chi nhánh mình OR branch_id IS NULL`.
  - Sửa, ngừng, mở lại: mã chi nhánh khác `404`; mã toàn chuỗi `403` (quản lý thấy được nên trả `403`, không giả là không tồn tại).
  - Tạo: quản lý luôn ghi `branch_id` = chi nhánh mình, bỏ qua `branchId` trong request.
- **Lý do:** khớp BR-F5-06 và cách F15 R8 làm.

## R8. Vị trí API áp, gỡ mã

- **Quyết định:** `POST /api/v1/invoices/{invoiceId}/promotion` (áp), `DELETE /api/v1/invoices/{invoiceId}/promotion` (gỡ), trong `InvoicePromotionController` thuộc gói `promotion`.
- **Lý do:** đường dẫn nói đúng tài nguyên bị đổi (hóa đơn). Controller riêng nên không sửa `InvoiceController`. `SecurityConfig` không chặn theo đường dẫn `/invoices/**` (chỉ có danh sách công khai), nên chỉ cần `@PreAuthorize`; không phải nhờ Phú Trọng (N4).
- **Đã cân nhắc:** `POST /api/v1/promotions/apply` với `invoiceId` trong body. Kém rõ, khó đọc trong Postman.
- **"API kiểm tra mã" của kế hoạch Sprint 3 (mục 8.4):** chính là API áp mã: trả số tiền giảm do server tính. Không làm API xem thử riêng, vì hóa đơn luôn có trước khi nhập mã (BR-F14-14).

## R9. Ô nhập mã M-14b và chỗ gắn

- **Quyết định:** `PromotionCodeInput` nhận `invoiceId`, `appliedCode` (có thể rỗng), `disabled`, `onChange(totals)`. Có ô nhập, nút "Áp dụng"; khi đã có mã thì hiện "Đã áp mã HE2026: −150.000 đ" và nút "Gỡ mã". Lỗi `422` hiện nguyên câu tiếng Việt của server.
- **Chỗ gắn:**
  1. `/ban-goi` (`SellPackagePage.tsx`, Anh Tú giữ): thẻ "Hóa đơn vừa tạo", ngay dưới tổng tiền.
  2. `/hoa-don/{id}` (`InvoiceDetailPage.tsx`): thẻ "Thu tiền và xử lý hóa đơn chờ". **Chỗ gắn mới**, cần vì hóa đơn chờ F7 chỉ thu tiền ở trang này. Anh Tú gắn trong S3-39, Hùng Lân duyệt thêm (clarify 02/12). Mã đang áp lấy từ `promotionCode` của API chi tiết hóa đơn (BR-F14-15).
  3. `/ban-hang` (Phú Trọng, S3-36).
- **Lý do:** một component, ba chỗ gắn. Mọi số tiền hiện lấy từ phản hồi của server (S7).

## R10. Nhật ký hoạt động

- **Quyết định:** gọi `AuditLogService.record(action, entity, entityId, branchId, old, new)` (F17 contracts mục 4):

| Thao tác | `action` | `entity` | `branchId` | Giá trị |
| --- | --- | --- | --- | --- |
| Tạo mã | `CREATE` | `promotions` | `promotions.branch_id` | `new`: `code`, `type`, `value`, `maxDiscount`, `minAmount`, `startAt`, `endAt`, `usageLimit` |
| Sửa mã | `UPDATE` | `promotions` | như trên | chỉ trường đã đổi |
| Ngừng, mở lại | `DEACTIVATE`, `ACTIVATE` | `promotions` | như trên | `status` cũ, mới |
| Áp mã | `APPLY_PROMOTION` | `invoices` | `invoices.branch_id` | `new`: `promotionCode`, `discount`, `total` |
| Gỡ mã | `REMOVE_PROMOTION` | `invoices` | như trên | `old`: `promotionCode`, `discount` |

- **Lý do:** BR-F17-04 c giao F14 ghi tạo, sửa, ngừng mã. `ACTIVATE`, `APPLY_PROMOTION`, `REMOVE_PROMOTION` là tên riêng hợp lệ theo BR-F17-08. Khóa `discount`, `total` được F17 hiển thị dạng tiền (BR-F17-10 có `total`; `discount` cần thêm vào bảng nhãn — báo Đức Việt).
- **Mã toàn chuỗi:** `branch_id` rỗng, nên chỉ chủ chuỗi thấy dòng nhật ký (BR-F17-06). Chấp nhận: chỉ chủ chuỗi sửa được mã toàn chuỗi.

## R11. Hoa hồng PT không lệch

- **Quyết định:** không sửa F9. Đã đọc `trainer/service/PtCommission.java`: tính `rate × (amount − discountAmount) ÷ totalSessions`, `discountAmount` rỗng coi là 0. `PtCommissionLookupRepository` đọc `invoice_items.discount_amount` của dòng gói.
- **Lý do:** BR-F14-06 chỉ cho đổi `discount_amount` khi hóa đơn `PENDING`, trước khi gói kích hoạt, nên trước mọi buổi PT `DONE`. Hoa hồng chụp lúc `DONE` luôn đọc số đã chốt. Chia theo tỷ lệ `amount` (BR-F14-05) cho dòng gói PT đúng phần giảm của nó, đúng nghĩa "giá gói PT sau giảm giá" (bản chốt phạm vi dòng 120).
- **Kiểm chứng:** AC-F14.4.1-18 (kiểm thử nằm trong gói `promotion`, gọi `PtCommission.calculate` có sẵn, không sửa mã F9).
