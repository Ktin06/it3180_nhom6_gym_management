# Tích hợp hóa đơn nhiều dòng N2 — issue #293

Cập nhật: 02/12/2026. Hợp đồng nội bộ cho F12, F14, F15, giữ API bán gói F3/F5/F7 hiện có.

## Hàm tạo

`InvoiceService.createCounterInvoice(createdBy, branchId, memberId, lines)` trả `Invoice` đã lưu, trạng thái `PENDING`, nguồn `COUNTER`, không giảm giá ban đầu.

`InvoiceService.createInvoice(createdBy, branchId, memberId, source, lines, discountAmount, promotionId)` trả `CreatedInvoice` gồm invoice và danh sách membership PENDING của các dòng PACKAGE. Hai tham số cuối tùy chọn; discount null tương đương 0. Hàm tạo hỗ trợ giảm lúc tạo cho caller nội bộ, còn F14 áp mã sau khi hóa đơn đã lập.

Các hàm chạy trong transaction ghi. Caller phải kiểm quyền của tác nhân và chi nhánh, đồng thời bao cả nghiệp vụ liên quan trong transaction nếu cần nguyên tử. Không bind `InvoiceLineDraft` hoặc các tham số giá/tiền giảm nội bộ trực tiếp từ request.

| Dòng | Cách dựng | Trách nhiệm nguồn giá |
| --- | --- | --- |
| PACKAGE | `InvoiceLineDraft.packageLine(packageId)` | N2 đọc lại catalog bằng `requireSellable`; quantity luôn 1 |
| PRODUCT | `InvoiceLineDraft.product(productId, name, unitPrice, quantity)` | F12 kiểm sản phẩm và đọc snapshot từ products ở server |
| TRANSFER_FEE | `InvoiceLineDraft.transferFee(description, serverCalculatedFee)` | F15 tính từ system_configs (`TRANSFER_*`), quantity luôn 1 |

Hợp đồng PRODUCT theo [bình luận F12 của Tiến ngày 02/12](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/293#issuecomment-7339455515): không tạo entity Product hay cổng truy vấn sản phẩm trùng với F12. F12 chịu trách nhiệm tồn tại/trạng thái sản phẩm và quyền bán trước khi gọi. FK database vẫn kiểm mã sản phẩm.

## F12 — sản phẩm, khách lẻ

```java
// Trong service F12: product đã được đọc/kiểm tra ở server.
Invoice invoice = invoices.createCounterInvoice(actorId, branchId, null,
    List.of(InvoiceLineDraft.product(product.id(), product.name(), product.price(), 2)));
```

Theo bình luận F12, hóa đơn POS không gắn hội viên nên F12 truyền memberId null. Lõi N2 chỉ cho phép null khi tất cả dòng là PRODUCT; danh sách rỗng bị chặn. Kết quả có source COUNTER, status PENDING, promotionId null, discount và discountAmount bằng 0; total bằng subtotal. F12 không truyền giảm giá vào hàm này, F14 áp mã sau khi lập.

N2 không trừ kho trong pay(), không sửa stock_movements; đó là tích hợp sau của F12.

## F15 — phí chuyển nhượng

```java
// serverFee do F15 đọc/tính từ cấu hình, không lấy từ JSON request.
Invoice invoice = invoices.createCounterInvoice(actorId, branchId, recipientMemberId,
    List.of(InvoiceLineDraft.transferFee("Phí chuyển nhượng", serverFee)));
```

memberId là người nhận và phải tồn tại. F15 chịu trách nhiệm các điều kiện chuyển nhượng, phạm vi và nguồn phí. Hóa đơn ban đầu không có mã, discount và discountAmount bằng 0. N2 chưa hoàn tất chuyển nhượng khi pay/cancel.

## PACKAGE — giữ luồng F3/F5/F7

Các hàm cũ `createPackageInvoice`/`createAtCounter` dùng lõi chung. Khóa hội viên trước kiểm điều kiện bán, giữ quy tắc trạng thái/chi nhánh và gói chờ. Mỗi dòng PACKAGE có một membership PENDING liên kết invoiceItemId; một dòng quantity > 1 không được hỗ trợ vì sẽ không tương ứng với số quyền tập hiện có.

Nếu các dòng PACKAGE vi phạm quy tắc chờ cùng loại/phạm vi, toàn bộ transaction rollback, kể cả invoice/items và membership đã tạo ở dòng trước. Các loại gói/phạm vi hợp lệ khác nhau có thể dùng nhiều dòng theo quy tắc bán hiện hành.

## F14 — áp/gỡ mã đã lập

Luồng mẫu dưới đây là mã minh họa trong **service F14 có `@Transactional` ghi**, không phải endpoint mới của N2:

```java
Invoice invoice = invoices.getInScope(invoiceId, me);
invoices.requireWithinPaymentDeadline(invoice);
if (invoice.hasItemType(InvoiceItemType.TRANSFER_FEE)) {
    // F14 từ chối theo BR-F15-09.
}
// F14 kiểm trạng thái, hiệu lực/điều kiện mã và tính discount ở server.
invoice.applyDiscount(promotionId, discount);
invoices.saveDiscount(invoice);
// Cập nhật lượt mã trong cùng transaction theo hợp đồng F14.
```

Gỡ mã: F14 đọc trong scope, ghi nhận promotionId cũ nếu cần hoàn lượt, gọi `invoice.clearDiscount()` rồi `invoices.saveDiscount(invoice)`; hoàn lượt cùng transaction theo quy tắc F14. N2 không tự đọc/kiểm mã hoặc thay đổi lượt dùng.

- apply/clear chỉ cho PENDING. apply từ chối nếu đã có promotionId **hoặc** khoản giảm dương; cần gỡ trước khi áp lại.
- apply nhận promotionId null để phục vụ khoản giảm nội bộ lúc tạo; F14 phải truyền ID mã đã kiểm.
- clear trên PENDING chưa có giảm là no-op. `saveAndFlush` không cam kết tăng version với thao tác không đổi dữ liệu.
- `@Version` phát hiện cập nhật cạnh tranh. saveDiscount không retry và chuyển lỗi khóa lạc quan thành `ConflictException` (HTTP 409) với câu: **Dữ liệu hóa đơn vừa được cập nhật bởi thao tác khác. Vui lòng tải lại hóa đơn.**

## Quy tắc tiền và làm tròn

Tiền là integer VND, quantity > 0, unitPrice >= 0; phép nhân và tổng phải không vượt Integer.MAX_VALUE. Dữ liệu sai bị chặn bằng BusinessRuleException (422); không cắt ngầm tiền về giá trị hợp lệ.

`amount = quantity × unitPrice`, `subtotal = sum(amount)`, `0 <= discount <= subtotal`, `total = subtotal - discount`. Mọi dòng giữ `0 <= discountAmount <= amount` và tổng discountAmount bằng discount.

Phân bổ dùng chung trong `Invoice.applyDiscount`, áp dụng cả lúc tạo và khi F14 áp mã:

1. Mỗi dòng nhận `floor(discount × amount / subtotal)`, tính phép nhân bằng long.
2. Phần dư ưu tiên amount giảm dần, hòa thì ID tăng dần. Dồn vào dòng đầu đến tối đa giá trị còn lại; còn dư mới chuyển dòng tiếp theo.
3. Tạo mới persist dòng trước khi phân bổ để có ID ổn định; mọi bước cùng transaction.
4. subtotal = 0 chỉ chấp nhận discount = 0; không thực hiện phép chia.

Ví dụ 300.000 + 200.000 giảm 100.000 → 60.000 + 40.000. Ba dòng 100.000 giảm 100.000 → 33.334 vào ID nhỏ nhất, còn lại 33.333 mỗi dòng. Giảm toàn bộ → mỗi dòng giảm đúng amount.

**Điểm điều chỉnh cần người duyệt chú ý:** bình luận F14 ghi dồn toàn bộ phần dư vào một dòng. N2 bổ sung giới hạn theo giá trị dòng để giữ bất biến tiền: 10 dòng mỗi dòng 1 đồng, giảm 9 đồng, phải giảm 1 đồng trên chín dòng; không thể giảm 9 đồng trên một dòng. Cần thống nhất quy tắc này với F14 khi review; chưa có xác nhận từ các thành viên trên GitHub.

## Kiểm thử

`InvoiceDiscountTest`: tỷ lệ, hòa ID, phần dư vượt giá trị một dòng, giảm toàn bộ/0, số lớn, bất biến trên 500 bộ dữ liệu có seed cố định, chặn trạng thái và dữ liệu dòng sai.

`InvoiceMultipleItemsIntegrationTest`: Testcontainers PostgreSQL, snapshot giá/tên, khách lẻ, thiếu hội viên, tràn số, rollback membership, lưu áp/gỡ giảm và hai transaction độc lập đua áp/gỡ/thu/hủy. Ca áp mã 0 đồng kiểm tra version vẫn phát hiện cập nhật promotionId.

Windows, trong backend:

```powershell
$env:JAVA_TOOL_OPTIONS = '-Duser.timezone=UTC'
.\mvnw.cmd -B verify
```

UTC dùng cho môi trường kiểm thử vì JVM trên máy này mặc định Asia/Saigon, PostgreSQL container từ chối alias đó. Không sửa timezone production hay quy tắc ngày Việt Nam qua VnTime. Môi trường hiện có JDK 25.0.3, compiler target release 21; CI JDK 21 vẫn là bước cần chạy trước khi merge.
