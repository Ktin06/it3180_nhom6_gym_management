# Kết quả triển khai issue #293 — S3-11/N2

Ngày: 02/12/2026. Nhánh: `feature/s3-11-invoice-multiple-items`. Nền: `origin/main` tại `a79896d`, được fetch trước khi thực hiện. Worktree: `.worktrees/issue-293` trong workspace gốc.

## Những phần đã triển khai

| Yêu cầu | Kết quả |
| --- | --- |
| Hàm tạo hóa đơn nhiều dòng | `InvoiceService.createInvoice(...)`, kết quả `CreatedInvoice` gồm invoice/memberships; `createCounterInvoice(...)` cho F12/F15 |
| Giá server và snapshot | PACKAGE đọc catalog ở N2; PRODUCT do F12 đọc tên/giá phía server rồi truyền theo bình luận mới; TRANSFER_FEE nhận phí F15 tính từ cấu hình |
| quantity/amount | PRODUCT quantity > 0; PACKAGE/TRANSFER_FEE quantity 1; kiểm nhân và cộng vượt integer trước ghi |
| Khách lẻ | memberId nullable chỉ khi toàn PRODUCT; có PACKAGE/TRANSFER_FEE mà thiếu member bị chặn |
| Nhận giảm giá tùy chọn | discount null = 0; nhận promotionId tùy chọn, N2 không kiểm điều kiện mã |
| Phân bổ | floor theo tỷ lệ, phần dư theo amount giảm/ID tăng, không vượt giá trị dòng; xử lí subtotal 0 |
| F14 áp/gỡ sau tạo | `Invoice.applyDiscount`, `clearDiscount`, `hasItemType`, `InvoiceService.saveDiscount` |
| Đồng thời | Giữ @Version; saveAndFlush bắt lỗi khóa lạc quan, ConflictException/409 với thông báo issue yêu cầu |
| Hồi quy bán gói | createPackageInvoice/createAtCounter gọi lõi mới; khóa hội viên và tạo membership cùng transaction |
| Bàn giao | Javadoc và [hướng dẫn F12/F14/F15](../guides/tich-hop-hoa-don-n2.md); [bản nháp PR](nhap-pr-issue-293.md) |

Không đổi HTTP API, schema, dependency hoặc frontend. Không thực hiện trừ kho, hoàn tất chuyển nhượng hay hoàn lượt mã khi hủy.

## Các quyết định triển khai cần người duyệt biết

1. **PRODUCT nhận snapshot nội bộ:** theo bình luận mới nhất từ F12 trên issue; không tạo entity/cổng đọc sản phẩm trùng module sales. F12 phải kiểm sản phẩm và lấy giá từ server; request công khai không truyền tiền.
2. **PACKAGE một quyền tập mỗi dòng:** quantity = 1 để khớp membership hiện có. Nhiều dòng gói vẫn chịu quy tắc không có hai gói chờ cùng loại/phạm vi.
3. **Phần dư giảm giá có giới hạn:** bổ sung bảo vệ trường hợp nhiều dòng giá nhỏ theo kế hoạch. Ví dụ 10 dòng 1 đồng giảm 9 đồng: chín dòng giảm 1 đồng. Cần F14 xác nhận khi review; chưa có xác nhận từ thành viên trên GitHub.
4. **Giảm nội bộ không mã:** applyDiscount cho promotionId null, nhưng không cho ghi đè khoản giảm dương hiện có; phải clear trước. F14 truyền ID mã đã kiểm, quản lí lượt mã cùng transaction.
5. **No-op:** clear trên PENDING chưa có giảm không đổi dữ liệu; saveAndFlush không hứa tăng version trong trường hợp này. Áp mã 0 đồng có thay đổi promotionId được kiểm thử phát hiện cạnh tranh.

## Kiểm thử

Hai lớp mới: `InvoiceDiscountTest` và `InvoiceMultipleItemsIntegrationTest`, tổng **18 ca qua, 0 lỗi, 0 bỏ qua** trong lần chạy riêng. Kiểm thử bất biến dùng 500 bộ dữ liệu có seed cố định trong một ca JUnit. Kiểm thử tích hợp chạy PostgreSQL thật bằng Testcontainers, bao gồm hai transaction độc lập và chốt đồng bộ để chứng minh xung đột áp/gỡ/thu/hủy.

Lệnh trong backend:

```powershell
$env:JAVA_TOOL_OPTIONS = '-Duser.timezone=UTC'
.\mvnw.cmd -B '-Dtest=InvoiceDiscountTest,InvoiceMultipleItemsIntegrationTest' test
.\mvnw.cmd -B verify
```

Kết quả verify toàn bộ: **BUILD SUCCESS — 1.146 kiểm thử, 89 bộ, 0 thất bại, 0 lỗi, 0 bỏ qua**; thời gian 13 phút 32 giây. Đã đối chiếu tổng trong báo cáo XML Surefire. Bộ hồi quy F3/F5/F7 và các test N2 đều chạy trong lần verify này, không chỉ chạy riêng N2. Log cục bộ: `backend/test-n2.log`, `backend/verify-n2.log` (được ignore); báo cáo chi tiết trong `backend/target/surefire-reports/`.

Lần verify đầu đã dừng do môi trường JVM dùng alias Asia/Saigon bị PostgreSQL từ chối. Lần chạy lại đặt JVM UTC, không thay đổi code cấu hình thời gian của ứng dụng. Docker Desktop đã được khởi động để chạy Testcontainers. Máy có JDK 25.0.3, biên dịch release 21; cần CI JDK 21 trước merge.

Sau lần verify, chỉ chuẩn hóa import và Javadoc, không đổi logic; đã chạy thêm `mvnw.cmd -B compile` trên bản nguồn cuối, BUILD SUCCESS. `git diff --check` không báo lỗi.

## Review và trạng thái bàn giao

### Đối chiếu lại bình luận Tiến

Đã đọc lại [bình luận F12 lúc 15:26 ngày 02/12](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/293#issuecomment-7339455515). API GitHub hiện trả hai bình luận, mới nhất là bình luận F12 này. Hợp đồng đã được triển khai trong lần trước nên không đổi logic production. Đã sửa trực tiếp phần hợp đồng/nguồn giá/danh sách tệp/ma trận kiểm thử của kế hoạch gốc để bỏ mô tả cổng đọc sản phẩm cũ, bổ sung liên kết nguồn chính xác và trách nhiệm issue trừ kho sau S3-35.

Đã tăng độ bao phủ ca POS trong InvoiceMultipleItemsIntegrationTest: kiểm COUNTER/PENDING, memberId null, promotionId null, discount hóa đơn và từng dòng bằng 0, giá/tên snapshot cùng amount/total đúng. Đã chạy lại hai lớp N2 sau bổ sung: **BUILD SUCCESS, 18 ca, 0 thất bại, 0 lỗi, 0 bỏ qua**, trong 1 phút 35 giây; log `backend/test-n2-comment-f12.log`. Lần verify toàn bộ 1.146 ca ở trên là lần kiểm tra hồi quy nền; không chạy lại toàn bộ vì lần bổ sung này chỉ đổi tài liệu và assertion kiểm thử, không đổi logic production.

Đã đọc diff và các file mới theo checklist: tiền nguyên/tràn số, bảo toàn tổng, snapshot, null member, transaction rollback, khóa hội viên và version. Kiểm tra truy vấn InvoiceRepository dùng LEFT JOIN Member và InvoiceDocumentService xử lí member null; bộ test hóa đơn cũ xác minh hồi quy phần đọc/chứng từ.

Nguồn đã đọc: issue #293 và cả bình luận F14/F12, kế hoạch gốc, CONTRIBUTING, quy tắc mã nguồn/checklist, phạm vi/ERD và các mục BR/AC liên quan F3/F5/F7, code invoice/membership và test fixture/concurrency hiện có. Đặc tả `specs/012-f12-ban-hang-kho/`, `specs/014-f14-khuyen-mai/` được bình luận nhắc đến chưa có trong main đã fetch; hợp đồng của N2 dựa trên chính các bình luận đó, không xác nhận đã rà toàn bộ đặc tả riêng của F12/F14.

Các thay đổi nằm trong worktree riêng; không đụng vào các sửa đổi F3 có sẵn. Kết quả kiểm thử là căn cứ bàn giao qua commit/nhánh và PR vào main theo yêu cầu. Trước merge vẫn cần review/CI xanh theo CONTRIBUTING. Người duyệt chính: Bùi Trần Đức Việt, cùng Nguyễn Phú Trọng/Phạm Gia Bảo cho hợp đồng tích hợp. Báo cáo này không xác nhận issue đã được merge/đóng hoặc đã nghiệm thu staging.
