# Research: F12 – Bán hàng tại quầy (POS) và kho

Mỗi mục: **Quyết định**, **Lý do**, **Phương án đã cân nhắc**. Đọc từ mã trên `main` ngày 02/12/2026 (commit `a79896dd`) và issue #293 (N2).

## R1. Không cần migration mới

- **Quyết định:** dùng nguyên `products` (`V6_01`), `inventories` (`V6_02`), `stock_movements` (`V6_03`) và khóa ngoại ở `V8_03`. Không thêm cột, không thêm chỉ mục.
- **Lý do:** đủ cột cho mọi BR. `products.sku` đã `UNIQUE`; `uq_inventories_branch_product` bảo đảm mỗi (chi nhánh, sản phẩm) một dòng tồn; `ck_inventories_quantity` (≥ 0) chặn tồn âm ở mức cơ sở dữ liệu; `ck_stock_movements_quantity` đúng quy ước ADJUST mang dấu; `ix_stock_movements_branch_product_created_at` phục vụ lịch sử kho; `ix_stock_movements_invoice_id` có sẵn.
- **`products` không có `version`:** bỏ khóa lạc quan khi sửa sản phẩm (spec BR-F12-12). Sửa sản phẩm hiếm khi trùng lúc; đổi giá có nhật ký F17.
- **Đã cân nhắc:** thêm `products.version` (migration `V9_xx`) để có `409` khi hai người cùng sửa. Tốn một migration và thêm việc cho ERD chỉ để chặn tình huống hiếm. Bỏ.

## R2. Chuẩn hóa và trùng mã hàng

- **Quyết định:** service `trim()` rồi `toUpperCase(Locale.ROOT)`, kiểm `^[A-Z0-9-]{1,50}$`, rồi `existsBySku`. Hai yêu cầu tạo cùng mã lọt qua cùng lúc thì bắt `DataIntegrityViolationException` của `UNIQUE` và đổi thành `409`. Giống F14 R2.
- **Lý do:** lưu sẵn chữ in hoa nên so khớp chính xác bằng chỉ mục `UNIQUE`.
- **Bean Validation:** DTO kiểm `@NotBlank`, `@Size(max = 50)` trên chuỗi thô; định dạng kiểm sau khi chuẩn hóa (`InvalidRequestException`, `400`). `UpdateProductRequest` không có trường `sku` (trường lạ bị Jackson bỏ qua, AC-F12.1.1-06).

## R3. Hàm cần có từ N2 (S3-11, Hùng Lân)

- **Quyết định:** `PosService` (F12) tự đọc `products` ở server, kiểm trạng thái bán và tồn, rồi gọi N2 với các dòng **đã có giá**:
  - `InvoiceService.createCounterInvoice(Long createdBy, Long branchId, Long memberId /* F12 luôn truyền null */, List<InvoiceLineDraft> lines)` trả `Invoice` (`PENDING`, `COUNTER`).
  - `InvoiceLineDraft.product(Long productId, String description, int unitPrice, int quantity)`.
  - N2 tự tính `amount`, `subtotal`, `total`, kiểm `member_id` bắt buộc khi có `PACKAGE`/`TRANSFER_FEE`, và cấp mã `HD…`.
- **Lý do:** issue #293 ghi "dòng sản phẩm: lấy giá từ `products`". Nếu N2 tự đọc `products` thì phải có repository của F12 trước 03/12, trong khi F12 (S3-35) cũng bắt đầu 03/12; hoặc N2 tạo entity `Product` trong gói `invoice`, trùng với F12. Truyền dòng đã có giá vẫn đúng S7 (giá đọc ở server, request không có giá), giống cách #293 cho F15 truyền số tiền phí chuyển nhượng. Tên chữ ký là đề xuất; Hùng Lân chốt tên thật trong PR N2.
- **Việc cần làm:** bình luận nháp vào #293 trong `HKT/spec-kit/issue-nhap-f12.md` mục C.
- **Đã cân nhắc:** F12 tự `INSERT` vào `invoices`, `invoice_items`. Phá quy tắc file dùng chung (kế hoạch Sprint 3 mục 7) và trùng logic mã hóa đơn. Bỏ.

## R4. Trừ kho trong `pay()` (F5, Hùng Lân)

- **Quyết định:** F12 cung cấp trong PR S3-35:
  ```java
  // InventoryService (gói sales), @Transactional(propagation = MANDATORY)
  void deductForPaidInvoice(Long invoiceId, Long branchId, List<StockLine> lines, Long userId);
  record StockLine(Long productId, int quantity) {}
  ```
  Hùng Lân thêm vào `InvoiceService.pay()`, **sau** `requireWithinPaymentDeadline` và `markPaid` + `saveAndFlush` (để `409` của khóa lạc quan hóa đơn báo trước), **trước** khi lưu phiếu thu:
  ```java
  List<StockLine> productLines = invoice.getItems().stream()
      .filter(i -> i.getItemType() == InvoiceItemType.PRODUCT)
      .map(i -> new StockLine(i.getProductId(), i.getQuantity())).toList();
  if (!productLines.isEmpty()) inventory.deductForPaidInvoice(invoice.getId(), invoice.getBranchId(), productLines, me.userId());
  ```
  Thiếu hàng thì `deductForPaidInvoice` ném `BusinessRuleException` (`422`), cả giao dịch `pay()` rollback (BR-F12-09).
- **Lý do:** `pay()` là nơi duy nhất hóa đơn thành `PAID` (cả M-12b lẫn `/hoa-don/{id}`), nên mọi đường thu tiền đều trừ kho (AC-F12.6.1-02). `MANDATORY` bảo đảm không ai gọi ngoài giao dịch thu tiền.
- **Không vòng bean:** `InventoryService` chỉ phụ thuộc repository của gói `sales` và `AuditLogService`; không phụ thuộc gói `invoice`.
- **`cancel()`, `RefundService`:** không đổi cho F12 (BR-F12-10, BR-F12-11).
- **Kiểm thử:** S3-35 kiểm thử `deductForPaidInvoice` trực tiếp (gọi trong một giao dịch kiểm thử). Kiểm thử qua `pay()` (AC-F12.6.1-01 đến -07) nằm ở S3-36, sau khi Hùng Lân gộp phần gọi.
- **Đã cân nhắc:** F12 nghe sự kiện `InvoicePaidEvent` (`@TransactionalEventListener(BEFORE_COMMIT)`). Không phải sửa `pay()` nhiều, nhưng ném lỗi trong listener khó đọc, khó kiểm, và vẫn phải có người phát sự kiện trong `pay()`. Bỏ.

## R5. Khóa dòng tồn (NF6)

- **Quyết định:** `InventoryRepository.lockAllForUpdate(branchId, productIds)` bằng `@Lock(PESSIMISTIC_WRITE)` + `ORDER BY product_id`. Nhập hàng, đặt mức cảnh báo khi chưa có dòng tồn: `INSERT ... ON CONFLICT (branch_id, product_id) DO NOTHING` rồi khóa dòng, để hai lần nhập đầu tiên cùng lúc không đụng `UNIQUE`.
- **Lý do:** thứ tự khóa cố định tránh khóa chéo khi hai hóa đơn có cùng hai món theo thứ tự khác nhau. Cột `inventories.version` (`@Version`) vẫn khai trên entity theo ERD, nhưng khóa bi quan làm cho xung đột lạc quan không xảy ra trong luồng bình thường.
- **Đã cân nhắc:** chỉ dùng `@Version` và thử lại. Người bán thứ hai nhận `409` thay vì `422` "chỉ còn N", khó hiểu với lễ tân. Bỏ.

## R6. Bảng tồn kho, tình trạng, số cần nhập

- **Quyết định:** truy vấn native `products LEFT JOIN inventories ON product_id AND branch_id = :branch`, `COALESCE(quantity, 0)`, `COALESCE(min_quantity, 0)`; tình trạng tính bằng `CASE` theo BR-F12-07 để lọc và phân trang ở cơ sở dữ liệu. Số cần nhập: một truy vấn đếm riêng (`GET /inventories/summary`) chỉ trên `products.status = ACTIVE`.
- **Lý do:** sản phẩm chưa có dòng tồn vẫn phải hiện "Hết hàng" (AC-F12.4.1-01, sản phẩm E).
- **Sắp xếp:** tình trạng (`OUT`, `LOW`, `OK`) rồi tên, để hàng cần nhập nổi lên đầu.

## R7. Bước thanh toán trên M-12b

- **Quyết định:** sau khi `POST /api/v1/pos/invoices` trả hóa đơn, `PosCheckoutPanel` hiện ngay trên M-12b: tóm tắt hóa đơn, `PromotionCodeInput` (M-14b của S3-39), chọn tiền mặt/chuyển khoản, nút "Thu tiền", "Hủy hóa đơn", "In hóa đơn". Gọi API F5 có sẵn qua `features/invoices/api`: `POST /invoices/{id}/payments`, `GET /invoices/{id}/vietqr`, `PUT /invoices/{id}/cancel`, PDF. Thu xong thì làm mới danh sách hàng (số tồn mới) và xóa giỏ.
- **Lý do:** lễ tân bán liên tục ở một màn; không phải sang trang khác. Không viết lại logic thu tiền.
- **Phương án dự phòng (nếu trễ 07/12):** sau khi lập hóa đơn thì chuyển sang `/hoa-don/{id}` (đã có thu tiền; M-14b do Anh Tú gắn ở S3-39). Mất trải nghiệm một màn nhưng đủ AC.

## R8. Không chọn hội viên trên M-12b

- **Quyết định:** hóa đơn bán hàng luôn có `member_id` rỗng (BR-F12-16, chốt 02/12). `CreatePosInvoiceRequest` không có `memberId`; F12 không gọi `MemberService`.
- **Lý do:** giữ S3-36 gọn; F12 đứng cuối thứ tự cắt.
- **Đã cân nhắc:** cho chọn hội viên bằng API tìm của F2 và `MemberService.requireInStaffScope`. Trưởng nhóm không chọn.

## R9. Nhật ký hoạt động

- **Quyết định:** gọi `AuditLogService.record(...)` (N3) trong cùng giao dịch: `products` `CREATE`/`UPDATE`/`DEACTIVATE`/`ACTIVATE` với `branch_id` rỗng; `inventories` `ADJUST_STOCK` với `branch_id` chi nhánh. `UPDATE` chỉ ghi trường đã đổi.
- **Lý do:** BR-F17-04 c đòi F12 ghi đổi giá và điều chỉnh kho; F14 ghi đủ bốn hành động của mã, F12 làm giống để màn F17 đồng nhất.

## R10. Phân quyền chủ chuỗi trên kho

- **Quyết định:** API kho nhận `branchId`: `BRANCH_MANAGER` bị bỏ qua và dùng `StaffService.requireBranchId(me.userId())`; `SUPER_ADMIN` bắt buộc gửi (`400` nếu thiếu), chi nhánh phải tồn tại (`404`). API bán hàng (`/pos/**`) chỉ `RECEPTIONIST`, `BRANCH_MANAGER`.
- **Lý do:** tồn kho luôn theo một chi nhánh; v3 chỉ một chi nhánh nên giao diện điền sẵn chi nhánh mặc định cho chủ chuỗi. F18 (v4) thay bằng ô chọn chi nhánh M-18b.
