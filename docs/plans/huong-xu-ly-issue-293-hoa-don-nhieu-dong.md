# Hướng xử lí issue #293 — N2: hóa đơn nhiều dòng và nhận số tiền giảm

Ngày phân tích/cập nhật: 02/12/2026 (Asia/Saigon). Kế hoạch đã được triển khai tại `.worktrees/issue-293`; mục 10 ghi kết quả. Các mục hợp đồng bên dưới đã được đồng bộ với bình luận F12 mới nhất của Tiến.

## 1. Nguồn và phạm vi

- [Issue #293](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/293): trạng thái OPEN tại thời điểm đọc, mã S3-11/N2, người làm Thái Hùng Lân.
- [Bình luận bổ sung F14 ngày 02/12](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/293#issuecomment-7335208809): bổ sung áp/gỡ giảm giá trên hóa đơn đã lập, khóa lạc quan và quy tắc chia phần lẻ. Phải tính cả bình luận này vào phạm vi nghiệm thu.
- [Bình luận F12 của Tiến lúc 15:26 ngày 02/12](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/293#issuecomment-7339455515): PRODUCT nhận snapshot tên/giá từ service F12; POS không gắn hội viên, áp mã sau qua F14; trừ kho khi thu tiền thuộc issue riêng sau S3-35.
- Hạn trong issue: **PR gộp vào main trước 23:59 ngày 03/12/2026**, để F12, F14, F15 tích hợp.
- Đối chiếu code bằng `git show origin/main:<path>` tại ref cục bộ `9503ecf` ngày 28/11/2026. Chưa xác minh đây là main mới nhất trên GitHub. Nhánh đang mở là `feature/f3-api-danh-muc-goi`, chưa có module invoice; không dùng nhánh này làm nền triển khai N2.
- Đặc tả `specs/014-f14-khuyen-mai/` được bình luận dẫn chiếu nhưng chưa có trong ref đã đọc; các BR-F14/BR-F15 dưới đây được hiểu theo nội dung bình luận, chưa phải kết quả rà toàn bộ đặc tả đó.

## 2. Tóm tắt yêu cầu

Xây dựng một luồng backend dùng chung để lập hóa đơn nhiều dòng `PACKAGE`, `PRODUCT`, `TRANSFER_FEE`. Giá và tên tại thời điểm bán phải lấy từ server; chỉ hóa đơn toàn sản phẩm mới được thiếu hội viên. Nhận số tiền giảm và mã khuyến mãi đã được service nghiệp vụ xử lí, chia tiền giảm xuống từng dòng và bảo toàn tổng tiền.

Giữ nguyên API và hành vi bán gói/thu tiền hiện có của F3, F5, F7. Không thêm giao diện. Không làm nghiệp vụ trừ kho trong `pay()`, hoàn tất chuyển nhượng, hay hoàn lượt mã khi hủy; các phần này thuộc F12/F15 hoặc issue tiếp theo.

F14 áp mã **sau khi tạo hóa đơn PENDING**, nên ngoài hàm tạo chung cần có:

1. `Invoice.applyDiscount(Long promotionId, int discount)`.
2. `Invoice.clearDiscount()`.
3. `Invoice.hasItemType(InvoiceItemType)`.
4. `InvoiceService.saveDiscount(Invoice)` gọi `saveAndFlush` và chuyển lỗi khóa lạc quan thành HTTP 409.

## 3. Hiện trạng cần tận dụng

Các đường dẫn Java bên dưới có gốc `backend/src/main/java/vn/edu/hust/nhom6/gym/` và thuộc ref cục bộ nêu trên.

| Thành phần | Hiện trạng | Hướng thay đổi |
| --- | --- | --- |
| `feature/invoice/service/InvoiceService.java` | `createAtCounter` gọi `createPackageInvoice`; khóa hội viên, kiểm gói, lưu hóa đơn rồi tạo membership PENDING | Tách lõi tạo nhiều dòng, giữ adapter bán gói và thứ tự khóa |
| `feature/invoice/entity/Invoice.java` | Có collection items, cộng tổng bằng `Math.addExact`, có `@Version`, chưa có áp/gỡ giảm giá | Bổ sung hành vi domain và bảo vệ bất biến |
| `feature/invoice/entity/InvoiceItem.java` | Đã map productId, discountAmount; chỉ có factory `forPackage`, quantity luôn 1 | Thêm factory sản phẩm/phí và hàm nội bộ cập nhật giảm giá |
| `feature/membership/service/MembershipService.java` | `createPending` đòi hỏi đã khóa hội viên, kiểm lại gói chờ cùng loại/phạm vi | Mỗi dòng PACKAGE hợp lệ phải có membership liên kết; tránh tạo hai lần |
| `InvoiceService.pay()/cancel()` | Duyệt các dòng PACKAGE để kích hoạt/hủy membership | Giữ nguyên trong N2; không để lõi mới tạo dòng PACKAGE thiếu membership |
| Migration `V6_05`, `V6_06`, `V6_01` | Đã có cột cần thiết; tiền là integer; member nullable; constraint tham chiếu theo item type và giới hạn giảm từng dòng | Chưa thấy nhu cầu migration chỉ để hỗ trợ N2; không sửa migration cũ |

`Invoice.detail()` đã xử lí member null và map danh sách items. Khi triển khai vẫn phải kiểm tra lại các truy vấn/PDF liên quan trên main mới nhất, đặc biệt các phép JOIN với members.

## 4. Hợp đồng hàm tạo chung đã triển khai

Hợp đồng nội bộ hiện có trong `InvoiceService` và `InvoiceLineDraft`:

```java
CreatedInvoice createInvoice(Long createdBy, Long branchId, Long memberId,
    InvoiceSource source, List<InvoiceLineDraft> lines,
    Integer discountAmount, Long promotionId);
Invoice createCounterInvoice(Long createdBy, Long branchId, Long memberId,
    List<InvoiceLineDraft> lines);
InvoiceLineDraft.product(Long productId, String description, int unitPrice, int quantity);
```

Đây là **hợp đồng nội bộ giữa các service**, không dùng trực tiếp làm JSON request DTO. Không mở endpoint cho trình duyệt truyền đơn giá, phí chuyển nhượng hoặc tiền giảm đã tính.

| Loại dòng | Dữ liệu đầu vào nội bộ | Nguồn giá/mô tả | Ràng buộc |
| --- | --- | --- | --- |
| PACKAGE | packageId, quantity | `PackageCatalogService.requireSellable(id, branchId)` | productId rỗng; có hội viên; giữ quy tắc bán gói/chi nhánh |
| PRODUCT | productId, description, unitPrice, quantity do F12 truyền nội bộ | F12 đọc name/price từ products ở server trước khi gọi N2 | packageId rỗng; quantity > 0; F12 kiểm sản phẩm theo đặc tả của mình |
| TRANSFER_FEE | phí đã được F15 đọc/tính từ `system_configs`, mô tả phía server | F15 dùng các khóa `TRANSFER_*` | hai ID rỗng; có hội viên nhận; đề xuất quantity = 1 |

`InvoiceLineDraft` có các factory `packageLine`, `product`, `transferFee` và kiểm tổ hợp tham số ngay khi dựng. N2 không tạo entity Product hoặc cổng đọc giá sản phẩm: bảng products thuộc `feature/sales` của F12. F12 đọc snapshot từ server và truyền vào; việc này vẫn đáp ứng S7 vì trình duyệt không được truyền giá vào hợp đồng HTTP.

F12 gọi `createCounterInvoice(actorId, branchId, null, lines)`: nhận Invoice đã lưu với `status = PENDING`, `source = COUNTER`, `promotionId = null`, discount và discountAmount bằng 0. Hàm này không có tham số giảm giá. F14 áp mã sau khi tạo hóa đơn; hàm lõi createInvoice vẫn hỗ trợ khoản giảm nội bộ tùy chọn cho các caller khác.

Quyết định cần chốt về PACKAGE: đề xuất **quantity = 1** trong N2 vì một dòng hiện liên kết một membership. Vẫn nhận quantity trong hợp đồng chung, nhưng không âm thầm nhân tiền gói mà chỉ tạo một quyền tập. Nếu yêu cầu quantity > 1 cho gói, cần chốt cách tách dòng và kiểm tra quy tắc gói chờ trước khi triển khai; đây chưa phải yêu cầu được issue xác nhận rõ.

Quy trình xử lí trong một transaction ghi:

1. Kiểm tra command, source, danh sách không rỗng, không chứa dòng null, quantity và tổ hợp ID hợp lệ. Chuẩn hóa discount null thành 0.
2. Nếu có PACKAGE/TRANSFER_FEE mà memberId null thì từ chối trước khi ghi. Nếu có memberId, kiểm tra tồn tại và phạm vi theo luồng nghiệp vụ; không áp máy móc toàn bộ điều kiện bán gói lên người nhận chuyển nhượng.
3. Với bán gói, khóa hội viên trước kiểm tra gói chờ như hiện tại. Kiểm tra gói còn bán, trạng thái hội viên và chi nhánh; giữ thứ tự khóa nhất quán với F3/F5/F7.
4. PACKAGE: N2 đọc giá/tên catalog. PRODUCT: nhận snapshot F12 đã đọc từ products ở server, không tự truy vấn lại hoặc ánh xạ Product. TRANSFER_FEE: nhận phí F15 đã tính từ cấu hình. Tính `amount = quantity * unitPrice`, `subtotal = sum(amount)`; kiểm tra tràn số trước khi lưu.
5. Kiểm tra `0 <= discount <= subtotal`; không tự cắt discount về subtotal. promotionId tùy chọn theo issue; N2 không kiểm điều kiện/hiệu lực mã. F14 chịu trách nhiệm xác thực và tính giảm trước khi gọi.
6. Tạo invoice PENDING và các dòng với discount ban đầu bằng 0. Lưu/flush để có ID dòng nếu cần phân bổ giảm ngay lúc tạo; vẫn trong cùng transaction.
7. Phân bổ giảm, cập nhật tổng và promotionId. Tạo membership PENDING cho từng dòng PACKAGE, gắn đúng invoiceItemId. Nếu một dòng vi phạm quy tắc gói chờ, rollback toàn bộ hóa đơn và membership.
8. Flush, trả kết quả đủ để adapter cũ dựng `PackageInvoiceDto` nguyên dạng. Lỗi bất kỳ không được để hóa đơn hoặc dòng bán dở dang.

`createPackageInvoice` và `createAtCounter` giữ chữ ký/hợp đồng HTTP cũ, chuyển vào lõi mới với một dòng PACKAGE, quantity 1, discount 0. Một nơi duy nhất chịu trách nhiệm tạo membership. Giữ quy tắc sinh mã hiện hành và không yêu cầu sequence liên tục khi rollback.

## 5. Phân bổ giảm giá và điểm cần chốt

### Quy tắc theo bình luận F14

Với `D = discount`, `S = subtotal`, `a[i] = amount`:

```text
b[i] = floor(D * a[i] / S)
R = D - sum(b[i])
Chọn dòng amount lớn nhất; nếu bằng nhau chọn id nhỏ nhất.
Cộng toàn bộ R vào dòng đó.
```

- Dùng số nguyên VND, không dùng float/double. Dùng `long` cho phép nhân `D * a[i]` sau khi kiểm tra các đầu vào nằm trong miền integer không âm; kiểm tra giới hạn trước khi chuyển về int.
- Nếu S = 0: chỉ D = 0 hợp lệ; mọi discountAmount bằng 0, không chia cho 0.
- Khi D = S: mỗi dòng giảm đúng amount, total bằng 0.
- Hai dòng 300.000 và 200.000, D = 100.000: giảm 60.000 và 40.000.
- Ba dòng 100.000, D = 100.000: dòng ID nhỏ nhất nhận 33.334, hai dòng còn lại nhận 33.333.
- Tạo mới chưa có ID: lưu các dòng trước khi phân bổ trong cùng transaction; không lấy thứ tự collection chưa được đảm bảo làm quy tắc hòa thay cho ID.

### Mâu thuẫn biên phải giải quyết trước khi chốt Javadoc

Quy tắc dồn toàn bộ R vào một dòng **không luôn bảo đảm** discountAmount <= amount. Ví dụ 10 dòng, mỗi dòng 1 đồng, D = 9: tất cả phần floor bằng 0, R = 9; dồn vào một dòng làm giảm 9 đồng trên dòng trị giá 1 đồng, vi phạm issue và CHECK của DB.

Đề xuất thống nhất với Gia Bảo/Hùng Lân: vẫn ưu tiên amount giảm dần, ID tăng dần; cộng phần dư vào dòng đầu **tối đa bằng phần tiền còn lại của dòng**, phần còn dư chuyển sang dòng kế tiếp. Cách này giữ kết quả ví dụ F14 và bảo toàn bất biến cho dữ liệu nhỏ. Đây là **điều chỉnh đề xuất**, không được mô tả như BR đã được chấp thuận. Nếu giữ nguyên BR hiện tại, cần chốt giới hạn dữ liệu chứng minh trường hợp trên không thể xảy ra; không chỉ để DB báo lỗi.

Viết một bộ phân bổ dùng chung cho tạo mới và applyDiscount; tính toàn bộ kết quả và kiểm bất biến trước khi sửa entity để không để object ở trạng thái cập nhật một nửa.

## 6. Áp/gỡ mã cho F14 và đồng thời

### `Invoice.applyDiscount(Long promotionId, int discount)`

- Chỉ nhận PENDING, chặn nếu đã có promotionId; discount âm hoặc lớn hơn subtotal bị chặn.
- Với thao tác áp mã F14, đề xuất promotionId bắt buộc khác null. Phân biệt với giảm tiền nội bộ khi tạo hóa đơn có thể không có mã theo issue.
- Chốt với F14 cách xử lí hóa đơn đã có discount > 0 nhưng promotionId null: đề xuất từ chối ghi đè cho đến khi gỡ giảm, tránh mất khoản giảm cũ ngoài ý muốn.
- Gọi bộ phân bổ chung, đặt promotionId, discount, discountAmount từng dòng và total.
- Không tự đọc promotion, kiểm hạn sử dụng, tăng lượt hoặc tính phần trăm; F14 chịu trách nhiệm.

### `Invoice.clearDiscount()` và `hasItemType(...)`

- Đề xuất clearDiscount cũng chỉ dùng cho PENDING; đặt promotionId null, discount 0, tất cả discountAmount 0, total = subtotal. Khi PENDING chưa có giảm thì có thể là thao tác không đổi trạng thái.
- `hasItemType` chỉ kiểm tra tồn tại loại dòng. F14 dùng nó để chặn mã trên hóa đơn có TRANSFER_FEE theo BR-F15-09, kể cả hóa đơn trộn loại dòng.
- Đối với luồng F15 trong N2: tạo một dòng phí, memberId là người nhận, source COUNTER, discount 0.

### `InvoiceService.saveDiscount(Invoice)`

- Có transaction ghi, gọi `invoices.saveAndFlush(invoice)`; bắt `OptimisticLockingFailureException` và ném `ConflictException` với câu chính xác:

  > Dữ liệu hóa đơn vừa được cập nhật bởi thao tác khác. Vui lòng tải lại hóa đơn.

- Không tự retry vì có thể ghi đè thao tác áp/gỡ mã, thanh toán hoặc hủy vừa hoàn tất.
- F14 cần đọc invoice trong scope, kiểm trạng thái/hạn hóa đơn, kiểm mã, apply/clear và save trong **một transaction**; cập nhật lượt mã phải cùng transaction để rollback khi invoice xung đột.
- Giữ `@Version` hiện có; xác minh thay đổi giảm giá làm UPDATE bản ghi cha, tăng version. Đặc biệt kiểm trường hợp mã giảm 0 và thao tác không thay đổi dữ liệu; nếu cần buộc phát hiện xung đột trên thao tác no-op, thống nhất cơ chế version lock phù hợp thay vì giả định saveAndFlush luôn tăng version.
- Lưu ý class InvoiceService mặc định readOnly: entry point tạo/cập nhật phải có `@Transactional` ghi; lời gọi nội bộ cùng bean không tạo transaction proxy mới.

## 7. Các tệp dự kiến thay đổi

| Tệp/nhóm | Nội dung |
| --- | --- |
| `feature/invoice/entity/Invoice.java` | apply/clear/hasItemType; bảo vệ tổng tiền; sửa Javadoc memberId gồm cả TRANSFER_FEE |
| `feature/invoice/entity/InvoiceItem.java` | Factory product/fee, kiểm quantity/amount, cập nhật giảm trong phạm vi domain |
| `feature/invoice/service/InvoiceService.java` | Hàm tạo chung, adapter cũ, saveDiscount và thông báo 409 |
| Command/result nội bộ mới trong module invoice | Tách khỏi CreateInvoiceRequest công khai; biểu diễn từng loại dòng và kết quả membership |
| Bộ phân bổ giảm giá nội bộ | Một thuật toán có quy tắc làm tròn, tie-break và kiểm bất biến rõ ràng |
| `InvoiceLineDraft.product` và `createCounterInvoice` | Nhận snapshot nội bộ F12, trả hóa đơn COUNTER/PENDING không giảm giá; không tạo cổng đọc sản phẩm trong N2 |
| Test invoice hiện có và test mới | Tạo nhiều dòng, phân bổ, rollback, optimistic locking, hồi quy |

Không cần sửa DTO/controller F5 để công khai bán đa loại trong issue này. Nếu main mới nhất đã có thành phần tương ứng thì mở rộng tại đó, tránh tạo bản trùng.

## 8. Ma trận kiểm thử và nghiệm thu

| Nhóm | Ca kiểm thử bắt buộc/đề xuất | Kết quả cần chứng minh |
| --- | --- | --- |
| Nhiều dòng | PACKAGE + PRODUCT + TRANSFER_FEE, có hội viên | Đúng snapshot, quantity, amount; membership chỉ cho PACKAGE |
| Khách lẻ/POS F12 | Nhiều PRODUCT, member null, giá/tên do F12 đọc ở server | Tạo/đọc được; COUNTER/PENDING; chưa có promotion, discount từng dòng và cả hóa đơn bằng 0; không tạo membership |
| Thiếu hội viên | PACKAGE hoặc TRANSFER_FEE, kể cả trộn PRODUCT | Bị chặn; không ghi dữ liệu dở dang |
| Giá server | Đổi tên/giá catalog sau khi tạo | Hóa đơn cũ giữ tên/giá lúc bán; request công khai không điều khiển giá |
| Dữ liệu dòng | Rỗng, quantity <= 0, sai tổ hợp ID; gói không có | N2 chặn dữ liệu sai; F12 kiểm tồn tại/trạng thái sản phẩm trước lời gọi nội bộ; FK bảo vệ tham chiếu khi lưu |
| Giảm cơ bản | 300k + 200k, giảm 100k | 60k + 40k; tổng dòng bằng discount hóa đơn |
| Làm tròn | Ba dòng 100k, giảm 100k; đổi thứ tự collection | ID nhỏ nhất nhận 33.334, kết quả ổn định |
| Biên | D = 0, D = S, S = 0; D âm hoặc > S | Không chia 0; total không âm; dữ liệu sai bị từ chối |
| Phần dư lớn | 10 dòng 1 đồng, giảm 9 | Theo quy tắc đã thống nhất, mọi dòng giảm <= amount |
| Tràn số | quantity × price hoặc subtotal vượt Integer.MAX_VALUE | Từ chối có kiểm soát; không tràn thành tiền âm |
| Áp/gỡ | Áp một mã, áp tiếp mã khác, gỡ rồi áp lại | Chặn mã chồng, tổng và từng dòng được reset đúng |
| Trạng thái | apply/clear trên PAID/CANCELLED/REFUNDED | Không đổi dữ liệu |
| Phí chuyển nhượng | hasItemType trên hóa đơn phí và hóa đơn trộn | F14 có thông tin để từ chối áp mã |
| Đồng thời | Hai transaction cùng áp/gỡ; áp mã đua pay/cancel | Version phát hiện xung đột, thông báo 409 chính xác, không ghi đè |
| Atomicity | Dòng cuối lỗi hoặc tạo membership thất bại | Rollback invoice, items, membership trong cùng transaction |
| Hồi quy | Bộ F3/F5/F7, bán/thu/hủy, mã hóa đơn và quyền chi nhánh | API, hành vi, kiểm soát cạnh tranh cũ còn đúng |

Dùng JUnit cho domain/thuật toán, Testcontainers PostgreSQL cho persistence, constraint, transaction và concurrency. Test concurrency phải dùng hai transaction/entity context riêng và đồng bộ điểm đọc; không chỉ sửa hai object trong cùng transaction rồi coi là kiểm tra cạnh tranh.

Sau khi cập nhật main và triển khai, chạy trong `backend/`:

```powershell
.\mvnw.cmd -B verify
```

Lệnh tương đương trên Linux/macOS: `./mvnw -B verify`. Cần môi trường Docker/Testcontainers hoạt động, không bỏ qua integration test. Kiểm tra báo cáo Surefire/Failsafe theo cấu hình pom thực tế để bảo đảm test đã chạy, không chỉ nhìn exit code. Chưa chạy lệnh này cho tài liệu phân tích hiện tại.

## 9. Thứ tự triển khai và bàn giao

1. **Ngày 02/12 — chốt hợp đồng:** cập nhật main trong nhánh/worktree riêng; đọc AGENTS và đặc tả F14/F15 hiện hành; thống nhất quantity PACKAGE, xử lí phần dư lớn, snapshot sản phẩm do F12 cung cấp và transaction F14. Bảo toàn các thay đổi đang có trong workspace.
2. **Ngày 02/12 — domain và test:** thêm factory, bộ phân bổ, apply/clear/hasItemType; viết test các biên và bất biến trước khi nối service.
3. **Ngày 02/12 — lõi service:** tạo nhiều dòng, member null, giá server, membership nguyên tử; adapter F3/F5/F7; saveDiscount và optimistic locking.
4. **Ngày 03/12 — tích hợp/kiểm thử:** chạy ma trận mới và verify đầy đủ; kiểm tra lời gọi mẫu cùng F12/F14/F15. Sửa lỗi hồi quy trước khi yêu cầu merge.
5. **Trước 23:59 ngày 03/12 — review và gộp:** Bùi Trần Đức Việt duyệt chính; Nguyễn Phú Trọng và Phạm Gia Bảo duyệt hợp đồng họ dùng. Hùng Lân giữ quyền phối hợp chỉnh InvoiceService; phần PRODUCT trong pay sẽ trao đổi với Hùng Lân ở công việc F12.

Javadoc bàn giao phải ghi: hàm gọi, command từng loại dòng, nguồn giá, quy tắc memberId, transaction, exception, giới hạn số tiền, quy tắc phần lẻ đã thống nhất và ví dụ F15. Kèm ví dụ F12 tạo hóa đơn sản phẩm khách lẻ, F14 đọc PENDING → applyDiscount → saveDiscount và gỡ mã tương ứng.

Điều kiện hoàn tất toàn bộ issue: checklist gốc và bổ sung F14/F12 được bao phủ, các quyết định còn mở được chốt thành Javadoc/test, verify qua với kiểm thử cũ và mới, PR được duyệt và gộp. Triển khai/kiểm thử cục bộ đã có kết quả tại mục 10; chưa gửi bình luận hoặc tạo PR trên GitHub. Phần trừ kho của PRODUCT trong pay() do Tiến mở issue riêng sau khi PR kho S3-35 gộp, không nằm trong N2.

## 10. Cập nhật triển khai ngày 02/12/2026

Khi thực hiện, đã cập nhật `origin/main` lên `a79896d` và tạo nhánh `feature/s3-11-invoice-multiple-items` tại worktree `.worktrees/issue-293`. Các thay đổi sẵn có trên nhánh F3 được giữ nguyên. Sau khi đọc lại bình luận Tiến, đã sửa trực tiếp các mục 1, 4, 7, 8, 9 để hợp đồng PRODUCT nhất quán trong toàn bộ tài liệu.

Bình luận F12 đã bổ sung hợp đồng: F12 đọc tên/giá sản phẩm từ `products` ở server và truyền `InvoiceLineDraft.product(...)` vào `createCounterInvoice(...)`; POS truyền memberId null. Không triển khai cổng đọc sản phẩm/entity Product trong N2. Kiểm thử POS kiểm rõ nguồn COUNTER, trạng thái PENDING, promotionId null, tiền giảm bằng 0 và snapshot giá/tên. Sau khi bổ sung các assertion này đã chạy lại hai lớp N2: **18 ca qua, 0 lỗi, 0 bỏ qua, BUILD SUCCESS**. Logic production đã đáp ứng hợp đồng Tiến ngay từ lần triển khai trước.

Đã triển khai lõi nhiều dòng, adapter bán gói cũ, factory PRODUCT/TRANSFER_FEE, phân bổ giảm có giới hạn theo giá trị dòng, apply/clear/hasItemType và saveDiscount với thông báo xung đột 409. PACKAGE và TRANSFER_FEE giữ quantity = 1; PRODUCT cho phép quantity dương. Quy tắc phần dư được ghi rõ trong Javadoc và tài liệu để F14 review, chưa có xác nhận riêng từ thành viên trên GitHub.

Hướng dẫn tích hợp và ví dụ lời gọi nằm tại [tich-hop-hoa-don-n2.md](../guides/tich-hop-hoa-don-n2.md). Hai lớp kiểm thử N2 đã chạy qua 18 ca. Toàn bộ `verify` **BUILD SUCCESS: 1.146 kiểm thử thuộc 89 bộ, 0 thất bại, 0 lỗi, 0 bỏ qua**, gồm hồi quy F3/F5/F7. Kết quả và trạng thái bàn giao ghi tại [ket-qua-issue-293.md](ket-qua-issue-293.md). Bàn giao qua nhánh `feature/s3-11-invoice-multiple-items` và PR vào main; cần review hợp đồng F14 và CI JDK 21 trước khi gộp theo quy tắc repository.
