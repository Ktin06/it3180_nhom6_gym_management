# Research: F11 – Thiết bị

Mỗi mục: **Quyết định**, **Lý do**, **Phương án đã cân nhắc**. Đọc từ mã trên `main` ngày 02/12/2026 (`a79896dd`).

## R1. Không cần migration mới

- **Quyết định:** dùng nguyên `rooms` (V2_02), `equipment` (V2_03), `maintenance_logs` (V2_04). Không thêm cột, không thêm chỉ mục.
- **Lý do:** đủ cột cho mọi BR (BR-F11-01 đến BR-F11-14). Phiếu do quản lý tạo lịch (BR-F11-14) dùng chung bảng, `issue` là nội dung bảo trì, `reported_by` là quản lý. Không phải giữ số migration ở #110 (danh sách giữ số migration).
- **Đã cân nhắc:**
  - Thêm cột `kind` (`BREAKDOWN`, `PLANNED`) vào `maintenance_logs` để phân biệt phiếu báo hỏng và phiếu bảo trì hẹn trước. Không cần: trạng thái thiết bị (`GOOD` hay `BROKEN`) đã cho biết điều đó, và giao diện không lọc theo loại.
  - Thêm chỉ mục duy nhất có điều kiện "một phiếu mở mỗi thiết bị" (`WHERE status IN ('REPORTED','SCHEDULED','IN_PROGRESS')`). Chắc hơn ở mức CSDL nhưng tốn một migration `V9_xx`. Khóa dòng ở R2 đủ dùng; thêm sau nếu kiểm thử đồng thời lộ lỗi.
- **Ghi chú:** `equipment` không có cột `version`, nên không dùng khóa lạc quan `@Version` được (xem R2).

## R2. Chống thao tác trùng (NF6, BR-F11-11)

- **Quyết định:** mọi thao tác ghi (báo hỏng, tạo lịch, hẹn ngày, bắt đầu, hoàn tất, thanh lý, sửa) khóa dòng `equipment` trước bằng `@Lock(PESSIMISTIC_WRITE)` (`SELECT … FOR UPDATE`), rồi mới đọc phiếu mở và kiểm bước chuyển. Thao tác trên phiếu cũng khóa dòng thiết bị của phiếu đó.
- **Lý do:** hai người báo hỏng cùng lúc sẽ chạy lần lượt; người sau thấy đã có phiếu mở và nhận `409`. Hai quản lý cùng hoàn tất: người sau thấy phiếu đã `DONE`, nhận `409`. Một khóa duy nhất (dòng thiết bị) nên không có khóa chéo. Cùng kiểu với `MembershipService.deductSessionForCheckin`.
- **Đã cân nhắc:** thêm cột `version` để dùng `@Version`. Cần migration; không cần thiết vì khóa dòng đã đủ.

## R3. Gói mã nguồn

- **Quyết định:** backend gói mới `feature/facility` (cơ sở vật chất, khớp tên nhóm 2 trong ERD) gồm thiết bị, phiếu bảo trì và API phòng. Frontend `features/equipment` (đúng trang tạm `equipment/pages/EquipmentPage.tsx` ở bảng màn hình M-11).
- **Lý do:** `rooms`, `equipment`, `maintenance_logs` cùng nhóm bảng; cả ba do Gia Bảo làm (S3-32). Gói `groupclass` (cũng của Gia Bảo) đang đọc `rooms` bằng `ClassRepository.room(id)`; **không** sửa, không chuyển sang gói mới trong S3-32, để PR nhỏ.
- **Đã cân nhắc:** gói `feature/equipment` và gói `feature/room` riêng. Hai gói cho 3 bảng nhỏ là thừa.

## R4. Phạm vi chi nhánh (BR-F11-01)

- **Quyết định:** quản lý, lễ tân, huấn luyện viên: chi nhánh = `StaffService.requireActiveStaff(userId).branchId()` (có sẵn, Trọng Việt giữ, chỉ gọi). Chủ chuỗi: không có dòng `staff`; đọc `branchId` từ tham số, không truyền thì xem mọi chi nhánh. Thiết bị, phiếu ngoài chi nhánh trả `404` (không lộ là có tồn tại).
- **Lý do:** giống cách F15, F5 đang làm (`InvoiceService.getInScope`). Hội viên bị chặn ở `@PreAuthorize`.
- **Chủ chuỗi thêm thiết bị:** bắt buộc gửi `branchId` (chi nhánh `ACTIVE`, kiểm bằng `BranchLookupService.isActive`); quản lý gửi `branchId` thì bỏ qua.

## R5. Mã tài sản duy nhất (BR-F11-03)

- **Quyết định:** cắt khoảng trắng hai đầu; chuỗi rỗng lưu `NULL` (để nhiều thiết bị không có mã). Kiểm trùng trước bằng `existsByCodeAndIdNot`, và vẫn bắt `DataIntegrityViolationException` của `uq_equipment_code` (hai người thêm cùng lúc) để trả `409`.
- **Lý do:** ràng buộc `uq_equipment_code` là trên toàn bảng, kể cả thiết bị `RETIRED` và chi nhánh khác. PostgreSQL coi các `NULL` khác nhau nên không chạm ràng buộc.

## R6. Danh sách thiết bị kèm phiếu mở

- **Quyết định:** truy vấn native chỉ đọc: `equipment` LEFT JOIN `rooms` LEFT JOIN phiếu mở (`maintenance_logs` có `status IN ('REPORTED','SCHEDULED','IN_PROGRESS')`, theo R2 tối đa một dòng). Lọc `branch_id`, `room_id`, `status` (mặc định `status <> 'RETIRED'`), từ khóa `lower(name) LIKE :q OR lower(code) LIKE :q` có tham số, thoát ký tự `%`, `_`. Sắp theo phòng rồi tên. Trả `PageResponse`.
- **Lý do:** một truy vấn cho cả trang, không N+1. Dữ liệu nhỏ (vài chục máy mỗi chi nhánh), không cần chỉ mục thêm; `equipment.branch_id` chưa có chỉ mục nhưng NF1 không bị ảnh hưởng ở cỡ này.

## R7. Tên người báo

- **Quyết định:** `maintenance_logs.reported_by` → `users.id`; tên lấy `staff.full_name` qua `staff.user_id` (LEFT JOIN). Chủ chuỗi không có dòng `staff` thì hiện `users.email`.
- **Lý do:** mỗi thông tin chỉ lưu một nơi (quy tắc mã số 12); `users` không có cột họ tên.

## R8. Ngày theo giờ Việt Nam (BR-F11-03, BR-F11-09)

- **Quyết định:** "hôm nay" = `VnTime.today()`. "Ngày báo hỏng" = `VnTime.toVnDate(maintenance_logs.created_at)`. Kiểm thử dùng `Clock` cố định như các chức năng khác.
- **Lý do:** `created_at` lưu UTC; báo hỏng lúc 06:30 sáng 05/12 giờ Việt Nam là 23:30 ngày 04/12 UTC. Không đổi thì AC-F11.4.1-06 sai biên.

## R9. Nhật ký thanh lý (BR-F11-12)

- **Quyết định:** gọi `AuditLogService.record(...)` của N3 (S3-12, Đức Việt) với `entity = "equipment"`, `old_value = {"status": "<cũ>"}`, `new_value = {"status": "RETIRED"}`.
- **Lý do:** S9 "xóa dữ liệu"; thanh lý là xóa mềm. Các thao tác khác của F11 không thuộc S9 (không phải giá, hoàn tiền, phân quyền, xóa), nên không ghi.
- **Nếu N3 trễ:** làm phần thanh lý sau cùng; không tự viết `INSERT INTO audit_logs` riêng (F17 đang gom các chỗ ghi riêng lẻ về một nơi).

## R10. API danh sách phòng (UC-F11.6)

- **Quyết định:** `GET /api/v1/rooms?branchId=&includeInactive=` trong `feature/facility`, mọi nhân viên gọi được. Nhân viên thường bỏ qua `branchId`, luôn trả phòng của chi nhánh mình (BR-F11-13). Làm và gộp **trước** phần còn lại (03/12), vì S3-45 cần từ 04/12.
- **Lý do:** kế hoạch Sprint 3 mục 4 bảng API thiếu. Tách PR nhỏ giúp gộp sớm.
- **Đã cân nhắc:** nhân viên truyền `branchId` khác thì trả `404`/`403`. Bỏ qua tham số đơn giản hơn cho giao diện F8 (không cần biết chi nhánh của mình).

## R11. Màn hình M-11

- **Quyết định:** một trang `/thiet-bi` ba phần: (1) bảng thiết bị có bộ lọc phòng, trạng thái, ô tìm; (2) thẻ "Lịch bảo trì"; (3) ngăn bên (drawer) lịch sử một thiết bị. Nút theo vai trò: "Báo hỏng" cho mọi nhân viên; "Thêm", "Sửa", "Thanh lý", "Tạo lịch bảo trì", "Hẹn ngày", "Bắt đầu sửa", "Hoàn tất" chỉ quản lý, chủ chuỗi. Dưới 600px bảng chuyển thành thẻ (NF4).
- **Lý do:** route, menu do Anh Tú tạo ở N1 (S3-10); Anh Tú cũng làm giao diện (S3-38) nên không phải nhờ ai.
