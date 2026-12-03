# Research: F16 – Báo cáo nâng cao

Mỗi mục: quyết định, lý do, phương án đã cân nhắc.

## R1. Không có migration mới

- **Quyết định:** F16 không thêm bảng, cột, chỉ mục hay khóa `system_configs`.
- **Lý do:** mọi số liệu đã có trong `invoices`, `invoice_items`, `memberships`, `pt_sessions`, `class_sessions`, `class_bookings`, `staff`. Hai hằng số (366 ngày, 30 ngày gia hạn) không có dấu `*` trong bản chốt phạm vi, nên để trong mã như khoảng 7 ngày của F6 (BR-F6.5).
- **Đã cân nhắc:** thêm khóa `RETENTION_RENEWAL_DAYS` vào `system_configs`. Bỏ vì quy tắc mã số 15 chỉ bắt buộc với tham số có dấu `*`, và thêm khóa phải qua N4 (Phú Trọng) đúng ngày 03/12.

## R2. Truy vấn native chỉ đọc trong gói `feature/report`

- **Quyết định:** một lớp `ReportQueryRepository` dùng `EntityManager` và SQL native có tham số đặt tên, giống `DashboardQueryRepository` (F6). Không gọi repository của `invoice`, `trainer`, `groupclass`, `membership`.
- **Lý do:** kế hoạch Sprint 3 mục 7 ("F16 viết truy vấn báo cáo trong gói `feature/report`, không thêm hàm vào repository của người khác"). Báo cáo cần `GROUP BY`, `FILTER`, `LEFT JOIN`, viết JPQL dài và khó đọc hơn SQL.
- **Đã cân nhắc:** JPQL qua entity của người khác. Bỏ vì phải import entity của 4 gói, sửa entity của họ là ảnh hưởng ngược lại F16.

## R3. Đổi thời điểm sang ngày Việt Nam

- **Quyết định:** service đổi `from`, `to` sang khoảng nửa mở `[VnTime.dayStart(from), VnTime.dayStart(to + 1))` rồi truyền vào SQL so với `paid_at`, `start_at`. Không dùng `AT TIME ZONE` trong điều kiện `WHERE`.
- **Lý do:** so sánh trực tiếp cột `timestamptz` dùng được chỉ mục `(branch_id, start_at)` của `class_sessions`, `(trainer_id, start_at)` của `pt_sessions`; giống BR-F6.4. `end_date` của `memberships` là cột `date` nên so trực tiếp với `from`, `to`.
- **Đã cân nhắc:** `date(paid_at AT TIME ZONE 'Asia/Ho_Chi_Minh') BETWEEN :from AND :to`. Bỏ vì không dùng được chỉ mục và dễ sai khi máy chủ chạy UTC.

## R4. Tổng tiền dùng `long` trong DTO

- **Quyết định:** các cột tiền trong DB vẫn là `integer` (quy tắc mã số 6). Tổng trong báo cáo (`SUM`) trả về kiểu `long` (Java), số nguyên trong JSON.
- **Lý do:** `int` tối đa khoảng 2,1 tỷ đồng. Doanh thu một chi nhánh trong 366 ngày có thể vượt mức này; F6 dùng `Math.toIntExact` được vì chỉ cộng một ngày. Vẫn là số nguyên VND, không dùng số thực.
- **Đã cân nhắc:** `Math.toIntExact` như F6. Bỏ vì gặp kỳ dài sẽ ném lỗi 500.

## R5. Tỷ lệ tính ở service, kiểu `BigDecimal` một chữ số thập phân

- **Quyết định:** SQL trả số đếm; service tính tỷ lệ bằng `BigDecimal`, `RoundingMode.HALF_UP`, 1 chữ số; mẫu số 0 trả `null`. JSON trả số phần trăm (ví dụ `75.0`), không phải phân số.
- **Lý do:** một chỗ làm tròn cho cả API, Excel, PDF (BR-F16-11 "cùng số liệu"). Kiểm thử đơn vị không cần cơ sở dữ liệu.

## R6. Kiểm chi nhánh và người xuất

- **Quyết định:** dùng lại `StaffService.requireBranchId` (quản lý) và `BranchLookupService.listAll()` (chủ chuỗi, kiểm tồn tại và lấy mã, tên chi nhánh cho phần đầu file). Chi nhánh không có trong danh sách thì ném `NotFoundException("Không tìm thấy chi nhánh.")`, cùng thông báo với F6. Người xuất: `StaffService.findFullName(userId)`; chủ chuỗi không có dòng `staff` thì in "Chủ chuỗi".
- **Lý do:** gọi service của chức năng khác là được phép (quy tắc mã nguồn); không thêm hàm vào mã của người khác.
- **Đã cân nhắc:** gọi `DashboardService.resolveBranchId`. Bỏ vì hàm đó `private` và thông báo lỗi nói "Dashboard".

## R7. Excel bằng Apache POI, PDF bằng OpenPDF

- **Quyết định:** Excel dùng `poi-ooxml` (`XSSFWorkbook`), thêm qua N4 (S3-13). PDF dùng OpenPDF đã có trong `pom.xml`, nhúng font DejaVu Sans ở `resources/fonts/` như `InvoicePdfRenderer` (F5). Hai lớp `ReportExcelWriter`, `ReportPdfWriter` nhận cùng một mô hình bảng (`ReportTable`: tiêu đề, phần đầu, danh sách cột, các dòng, dòng tổng) để bốn báo cáo dùng chung một cách xuất.
- **Lý do:** một mô hình bảng chung thì Excel và PDF luôn cùng cột, cùng số; thêm báo cáo không phải viết lại phần xuất. POI là thư viện Excel phổ biến nhất trong Java, chạy được không cần Office.
- **Đã cân nhắc:** xuất ở trình duyệt (SheetJS, jsPDF). Bỏ vì `npm audit` (S10) với SheetJS bản npm có lỗ hổng đã biết, và jsPDF cần tự nhúng font tiếng Việt; kế hoạch Sprint 3 đã ghi thư viện Excel ở `pom.xml`. Ghi file CSV: bỏ vì bản chốt phạm vi ghi Excel.

## R8. Tải file trên giao diện

- **Quyết định:** `http.get(url, { responseType: 'blob' })` như `invoices.ts` (F5), đọc tên file từ `Content-Disposition`, tạo liên kết tạm bằng `URL.createObjectURL`. Lỗi `ProblemDetail` khi `responseType = blob` đọc như `invoice-errors.ts`.
- **Lý do:** cần gửi kèm access token (S2), nên không mở thẳng URL bằng thẻ `<a>`.

## R9. API: bốn API xem và một API xuất

- **Quyết định:** `GET /api/v1/reports/{packages|trainers|classes|retention}` và `GET /api/v1/reports/{type}/export?format=xlsx|pdf`. Cùng tham số `from`, `to`, `branchId`.
- **Lý do:** mỗi tab một API nhỏ, kiểm thử riêng được; API xuất gọi lại đúng hàm service của API xem (BR-F16-11 "cùng số liệu").
- **Đã cân nhắc:** một API trả cả bốn báo cáo. Bỏ vì tab nào cũng phải chờ truy vấn chậm nhất.

## R10. Buổi lớp "đã diễn ra"

- **Quyết định:** buổi lớp tính khi `status <> 'CANCELLED'` và `end_at < now`. Không dùng `COMPLETED`.
- **Lý do:** `grep` trong `feature/groupclass` không có chỗ nào chuyển buổi sang `COMPLETED`; nếu dựa vào trạng thái này thì báo cáo luôn rỗng. Không phải lỗi của F8 (bản chốt không yêu cầu), nên không mở issue.

## R11. Lỗi G1 (hoa hồng gói nhận chuyển nhượng)

- **Quyết định:** F16 cộng `commission_amount` như đã lưu (trưởng nhóm chốt 02/12). Việc sửa thuộc F9 (Trọng Việt), đã có nháp issue ở `HKT/van-de-can-quyet-01-12.md` mục 9.1. `tasks.md` có task nhắc kiểm issue đó đã đăng.
- **Lý do:** một nguồn số liệu cho F13 và F16. Hiện `PtCommissionLookupRepository` dùng `LEFT JOIN invoice_items` nên gói nhận chuyển nhượng cho hoa hồng 0 (không phải rỗng, vì `PtCommission.calculate` nhận số rỗng). Báo cáo không lỗi, chỉ thiếu tiền.

## R12. Hiệu năng

- **Quyết định:** không thêm chỉ mục. Kiểm NF1 ở S3-26 bằng kỳ 31 ngày trên dữ liệu mẫu staging; nếu chậm thì báo trưởng nhóm để xét migration chỉ mục `invoices (branch_id, paid_at)`.
- **Lý do:** `invoices` có chỉ mục `(branch_id, created_at)`; hóa đơn thường thanh toán cùng ngày lập, lọc theo chi nhánh trước đã đủ nhỏ với dữ liệu của đồ án.
