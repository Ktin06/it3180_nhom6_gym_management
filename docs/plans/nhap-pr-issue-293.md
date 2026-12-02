# chore(invoice): hỗ trợ hóa đơn nhiều dòng và phân bổ giảm giá

## Liên kết

Closes #293

**Mã chức năng:** Chung — S3-11/N2, nền cho F12/F14/F15.

**AC đã làm:** Không có AC mới theo issue nền; hồi quy các AC F3/F5/F7 qua bộ kiểm thử hiện có.

## Mô tả

Trước đây lõi hóa đơn chỉ lập một dòng bán gói. Bổ sung `createInvoice` và `createCounterInvoice` để lập nhiều dòng PACKAGE/PRODUCT/TRANSFER_FEE, hỗ trợ khách lẻ toàn sản phẩm và nhận giảm giá nội bộ đã tính ở server. Adapter bán gói cũ dùng lõi mới, giữ việc tạo membership PENDING trong cùng transaction.

F12 truyền snapshot tên/giá sản phẩm do service đọc từ products theo bình luận bổ sung trên issue; F15 truyền phí do server tính từ system_configs. Các hợp đồng nội bộ không dùng làm request DTO.

Thêm `applyDiscount`, `clearDiscount`, `hasItemType` và `saveDiscount` cho F14 áp/gỡ mã trên hóa đơn PENDING. Phân bổ tiền bằng số nguyên, kiểm tràn số và trả ConflictException 409 khi version xung đột. Thay đổi không mở HTTP API mới, không đổi schema, không xử lí kho hoặc hoàn tất chuyển nhượng trong pay/cancel.

**Cần chú ý khi review với F14:** phần dư ưu tiên amount lớn nhất/ID nhỏ nhất, nhưng có giới hạn bằng giá trị còn lại của dòng, sau đó chuyển dòng kế tiếp. Ví dụ 10 dòng 1 đồng giảm 9 đồng không được dồn giảm 9 đồng vào một dòng. Quy tắc bổ sung này giữ các bất biến mà issue và database yêu cầu.

## Cách kiểm thử

Trong backend, với Docker đang chạy:

```powershell
$env:JAVA_TOOL_OPTIONS = '-Duser.timezone=UTC'
.\mvnw.cmd -B '-Dtest=InvoiceDiscountTest,InvoiceMultipleItemsIntegrationTest' test
.\mvnw.cmd -B verify
```

18 ca N2 riêng đã qua. `verify` toàn bộ BUILD SUCCESS: **1.146 kiểm thử, 0 thất bại, 0 lỗi, 0 bỏ qua** trong 89 bộ, gồm hồi quy F3/F5/F7; chi tiết trong [báo cáo triển khai](ket-qua-issue-293.md). Test dùng PostgreSQL Testcontainers và hai transaction độc lập cho áp/gỡ/thu/hủy cạnh tranh.

JDK máy kiểm thử là 25.0.3, biên dịch release 21; cần CI JDK 21 trước merge. JVM UTC tránh lỗi alias Asia/Saigon của môi trường máy này; quy tắc ngày Việt Nam qua VnTime giữ nguyên.

## Checklist

- [x] Có kiểm thử domain và tích hợp cho quy tắc N2 mới/thay đổi.
- [x] Tài liệu/Javadoc và ví dụ F12/F14/F15 đã cập nhật: [hướng dẫn tích hợp](../guides/tich-hop-hoa-don-n2.md).
- [x] Không sửa migration cũ hoặc schema.
- [x] Không thêm dependency hoặc đưa cấu hình bí mật vào thay đổi.
- [x] Tự đọc diff và các file mới theo checklist repository.
- [ ] CI xanh trên GitHub.
- [ ] Người duyệt xác nhận hợp đồng tích hợp và quy tắc phần dư với F14.
- [ ] Sau khi gộp: kiểm tra staging.

TC/AC mới và request Postman không áp dụng: issue là việc nền không có AC mới, không mở endpoint mới. Người duyệt chính theo issue: Bùi Trần Đức Việt; Nguyễn Phú Trọng và Phạm Gia Bảo duyệt thêm hợp đồng F12/F14. Đây là bản nháp nội bộ, chưa tạo PR trên GitHub.
