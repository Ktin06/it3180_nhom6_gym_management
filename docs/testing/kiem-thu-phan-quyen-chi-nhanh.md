# Báo cáo kiểm thử phân quyền theo chi nhánh trên mọi API (S3-55)

- **Issue:** `#352` — `[Chung] S3-55 — Kiểm thử phân quyền theo chi nhánh trên mọi API`
- **Người thực hiện:** Nguyễn Trọng Việt · **Người duyệt:** Hoàng Kim Tiến
- **Phạm vi kiểm tra:** Toàn bộ **162 endpoint** thuộc **39 controller** của hệ thống từ **F1 đến F19** (bao gồm đầy đủ **12 API F13** theo `specs/013-f13-nhan-su-luong/tasks.md` T063), đối chiếu với bảng đầu vào S3-55 tại `specs/018-f18-da-chi-nhanh/tasks.md` (mục *Đầu vào S3-55*).
- **Ngày thực hiện:** 10/12/2026 (trên commit `main` mới nhất sau code freeze Sprint 3).

---

## 1. Tóm tắt kết quả

| Chỉ số | Giá trị | Ghi chú |
| --- | ---: | --- |
| Tổng số controller đã kiểm tra | 39 | Toàn bộ `feature/**/controller/*Controller.java` (F1–F19) |
| Tổng số endpoint đã kiểm tra | 162 | F1–F6 (41), F7–F10 (48), F11–F14 (44), F15–F19 (29) |
| Đạt chuẩn cô lập chi nhánh & hội viên | 158 / 162 | Không phát hiện rò rỉ dữ liệu chéo chi nhánh hay chéo hội viên |
| Lỗi phân quyền/chi nhánh cần mở issue `type:bug` | 4 lỗi | Chủ yếu liên quan chi nhánh `INACTIVE` (BR-F18-03) ở F8/F9 và edge-case chuyển chi nhánh `DRAFT` ở F13 |
| Điểm cần lưu ý / khác biệt nhẹ giữa các module | 4 mục | Không phải lỗ hổng bảo mật; ghi rõ để đồng bộ hậu kỳ |
| Kiểm thử tích hợp bổ sung viết mới trong S3-55 | 6 ca (phủ 30+ assertion) | `BranchAuthorizationMatrixIntegrationTest.java` |

**Kết luận tổng quát:**
1. **Cô lập dữ liệu giữa nhân viên các chi nhánh (`BR-F18-04`):** Đạt **100%** trên mọi API đọc/ghi của F1–F19. Không có API nào cho phép nhân viên chi nhánh B đọc hoặc sửa dữ liệu chi nhánh A; tham số `branchId` do nhân viên gửi lên luôn bị bỏ qua (hoặc bị chặn `403` chặt hơn ở F13).
2. **Cô lập dữ liệu giữa các hội viên:** Đạt **100%** trên mọi API hội viên (`F1`, `F2`, `F5 PDF`, `F7`, `F8`, `F9`, `F10`, `F19`). Hội viên A không thể xem, sửa, hủy hay đánh dấu đã đọc dữ liệu của hội viên B.
3. **Ngoại lệ phục vụ chéo chi nhánh (`BR-F18-07`):** Được giới hạn chặt đúng 3 điểm đã chốt: **F4 check-in**, **F2 xem ảnh đại diện (`GET /members/{id}/avatar`)**, và **F8 đặt/xem/hủy lớp hộ**; không bị rò sang hồ sơ hội viên, chỉ số cơ thể, hóa đơn, bảo lưu hay chuyển nhượng.
4. **Chi nhánh ngừng hoạt động (`BR-F18-03`):** Cơ chế tập trung qua `StaffService.requireBranchId` / `requireActiveStaff` chặn `403` cho hầu hết API; phát hiện **3 lỗi thiếu kiểm tra `branches.status = 'ACTIVE'`** ở F8 (`GET /class-types`, `POST /class-sessions/{id}/bookings` khi hội viên tự đặt) và F9 (`GET /trainers/{trainerId}/availabilities`, `POST /pt-sessions`), cùng **1 edge-case `DRAFT` payroll** ở F13 khi nhân viên chuyển chi nhánh.

---

## 2. Cơ chế phân quyền & phương pháp kiểm thử

### 2.1. Kiến trúc thực thi phạm vi chi nhánh trong backend
- **Xác thực JWT (`SecurityConfig`, `CurrentUser`):** Giải mã token HS256 lấy `userId` (`sub`) và 1 vai trò (`ROLE_SUPER_ADMIN`, `ROLE_BRANCH_MANAGER`, `ROLE_RECEPTIONIST`, `ROLE_TRAINER`, `ROLE_MEMBER`). JWT không kiểm tra `branches.status` để nhân viên chi nhánh `INACTIVE` vẫn đăng nhập xem thông báo (đúng `BR-F18-03`).
- **Cổng chặn chi nhánh tập trung (`StaffService`):** `requireBranchId(userId)`, `requireActiveStaff(userId)`, `requireStaffId(userId)` kiểm tra đồng thời `staff.status = 'ACTIVE'` và `branches.status = 'ACTIVE'`; nếu không đạt thì ném `AccessDeniedException` (**403**).
- **Cổng ngoại lệ khách chi nhánh khác (`BranchAccessService`):** `canServeVisitingMember(memberId)` chỉ trả `true` khi hội viên có gói toàn chuỗi (`branch_id IS NULL`) loại `TIME` hoặc `SESSION` ở trạng thái `ACTIVE` hoặc `FROZEN`. Chỉ được gọi ở F2 (avatar), F4 (check-in), và F8 (đặt lớp).

### 2.2. Bốn trục kiểm tra áp dụng cho từng API
1. **Nhân viên CN B → dữ liệu CN A:** Đọc danh sách phải ẩn dòng của CN A; đọc/sửa/xóa theo `{id}` phải trả đúng mã lỗi quy định (`404` hoặc `403`).
2. **Nhân viên giả mạo `branchId`:** Truyền `branchId` của chi nhánh khác qua query/body phải bị bỏ qua (luôn lấy `staff.branch_id`) hoặc từ chối `403`.
3. **Chủ chuỗi (`SUPER_ADMIN`):** Bỏ trống `branchId` trả đúng quy ước (toàn chuỗi / `400` / `403` tùy API); truyền `branchId` không tồn tại trả `404` (hoặc `422` khi tạo tài nguyên trên chi nhánh không hợp lệ).
4. **Cô lập hội viên & `BR-F18-03` / `BR-F18-07`:** Hội viên A không truy cập được dữ liệu hội viên B (`404`/`403`); nhân viên chi nhánh `INACTIVE` đăng nhập `200` nhưng gọi API nghiệp vụ bị `403`; phục vụ chéo chỉ mở ở F2 avatar, F4, F8.

---

## 3. Ma trận kết quả kiểm thử chi tiết theo chức năng (F1–F19)

### 3.1. Nhóm F1 – F6 (41 endpoint)

| CN | API | Vai trò được phép | NV CN B → CN A | NV giả mạo `branchId` | CC thiếu / sai `branchId` | HV A → HV B | Bằng chứng kiểm thử JUnit | Kết quả |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| F1 | `POST /auth/register`, `/login`, `/refresh`, `/logout`, `/forgot-password`, `/reset-password` | Public | N/A | N/A | N/A (`register` gắn `CN01`) | Chỉ tác động token của mình | `F1RegistrationIntegrationTest`, `AuthServiceTest`, `BranchAuthorizationMatrixIntegrationTest` | Đạt |
| F1 | `GET /auth/me`, `POST /auth/change-password` | Mọi vai trò | N/A | N/A | N/A | Chỉ tài khoản từ JWT `sub` | `JwtSecurityIntegrationTest`, `ChangePasswordIntegrationTest` | Đạt |
| F2 | `POST /members`, `GET /members` | CC, QL, LT | Ẩn khỏi DS; tạo luôn gắn CN mình | Bỏ qua | `GET`: toàn chuỗi / `404`; `POST`: gắn `CN01` | 403 | `MemberApiIntegrationTest`, `VisitingMemberAvatarTest`, `MemberServiceTest` | Đạt |
| F2 | `GET/PUT /members/{id}`, `POST /members/{id}/account`, `PUT /members/{id}/avatar` | CC, QL, LT (`GET`: +HV) | `404` | N/A | Mọi CN | `404` (`GET`), `403` (ghi) | `BranchScopeSampleIntegrationTest`, `MemberAccountIntegrationTest`, `MemberAvatarIntegrationTest` | Đạt |
| F2 | `GET /members/{id}/avatar` | CC, QL, LT, HV | `404` (trừ `BR-F18-07`: `200`) | N/A | Mọi CN | `404` | `VisitingMemberAvatarTest`, `MemberAvatarIntegrationTest` | Đạt |
| F2 | `GET/POST /members/{id}/body-metrics` | CC, QL, LT, HLV (`GET`: +HV) | `404` (HLV cùng CN không dạy: `403`) | N/A | Mọi CN | `404` (`GET`), `403` (`POST`) | `BodyMetricApiIntegrationTest`, `VisitingMemberAvatarTest` | Đạt |
| F3 | `GET /public/packages` | Public | Ẩn gói CN khác (chỉ `CN01` + toàn chuỗi) | N/A | N/A | N/A | `PublicPackageIntegrationTest` | Đạt |
| F3 | `GET/POST /packages`, `PUT /packages/{id}`, `PUT /packages/{id}/deactivate` | `GET`: CC, QL, LT; ghi: CC, QL | `GET`: ẩn CN khác; `PUT`/deactivate: `403` (cả gói toàn chuỗi) | Bỏ qua | `GET`: toàn chuỗi / `404`; `POST`: toàn chuỗi / `404` / `422` (INACTIVE) | 403 | `PackageCatalogIntegrationTest`, `PackageCreateIntegrationTest`, `PackageUpdateIntegrationTest`, `PackageDeactivateIntegrationTest`, `ChainPackageIntegrationTest` | Đạt |
| F3 | `GET /memberships?memberId=` | CC, QL, LT | `404` (kể cả khách có gói toàn chuỗi) | N/A | Mọi CN | 403 | `MembershipListIntegrationTest`, `BranchScopeSampleIntegrationTest` | Đạt |
| F4 | `GET /checkins/search-member`, `POST /checkins` | LT, QL | `404` (trừ `BR-F18-07`: `200`/`201`, chỉ hiện gói toàn chuỗi) | N/A | `403` | 403 | `CheckinApiIntegrationTest`, `VisitingMemberCheckinIntegrationTest`, `BranchStatusIntegrationTest` | Đạt |
| F4 | `POST /checkins/{id}/checkout`, `GET /checkins` | LT, QL | `404` / ẩn khỏi DS | Bỏ qua | `403` | 403 | `CheckinCheckoutHistoryIntegrationTest`, `BranchScopeSampleIntegrationTest` | Đạt |
| F5 | `POST /invoices` | LT | `404` (HV CN khác), `422` (gói CN khác) | N/A | `403` | 403 | `InvoiceSaleIntegrationTest`, `ChainPackageSaleIntegrationTest` | Đạt |
| F5 | `GET /invoices`, `GET /invoices/branches` | `GET`: LT, QL, CC; `/branches`: CC | Ẩn khỏi DS / `403` | Bỏ qua | Toàn chuỗi / `200` rỗng (xem mục 6.1) | 403 | `InvoiceQueryIntegrationTest`, `BranchScopeSampleIntegrationTest` | Đạt |
| F5 | `GET/PUT /invoices/{id}[/cancel]`, `POST /payments`, `GET /vietqr`, `GET /pdf`, `POST /refund` | Theo từng API (PDF: +HV; refund: QL) | `404` | N/A | `GET/cancel`: mọi CN; còn lại: `403` | `404` (PDF), `403` (còn lại) | `InvoiceQueryIntegrationTest`, `InvoiceCancelIntegrationTest`, `InvoicePaymentIntegrationTest`, `InvoiceDocumentIntegrationTest`, `RefundIntegrationTest` | Đạt |
| F6 | `GET /dashboard/branches` | CC | `403` | N/A | Trả mọi CN (gồm `INACTIVE`) | 403 | `DashboardApiIntegrationTest` | Đạt |
| F6 | `GET /dashboard/{stats,hourly-checkins,expiring-memberships,latest-checkins}` | LT, QL, CC | Chỉ số liệu CN mình | Bỏ qua (cả 4 API) | Thiếu: `400`; sai: `404` | 403 | `DashboardApiIntegrationTest`, `BranchScopeSampleIntegrationTest`, `BranchAuthorizationMatrixIntegrationTest` | Đạt |

### 3.2. Nhóm F7 – F10 (48 endpoint)

| CN | API | Vai trò được phép | NV CN B → CN A | NV giả mạo `branchId` | CC thiếu / sai `branchId` | HV A → HV B | Bằng chứng kiểm thử JUnit | Kết quả |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| F7 | `GET /me/{memberships,checkins,invoices}`, `POST /me/{purchase-requests,renewal-requests}` | HV | `403` | N/A | `403` | Cô lập theo JWT; gia hạn gói HV khác → `404`; mua gói CN khác → `422` | `MemberPortalQueryIntegrationTest`, `PortalPurchaseIntegrationTest` | Đạt |
| F10 | `GET /me/notifications`, `/unread-count`, `PATCH /me/notifications/{id}/read` | HV | `403` | N/A | `403` | Cô lập theo JWT; đọc hộ thông báo HV khác → `403` | `NotificationApiIntegrationTest` | Đạt |
| F8 | `GET /public/class-branches`, `GET /public/class-sessions` | Public | Ẩn CN `INACTIVE` | N/A | `INACTIVE`/sai → `404` | N/A | `ClassApiIntegrationTest`, `BranchStatusIntegrationTest` | Đạt |
| F8 | `GET /class-sessions` | QL, CC | Ẩn CN khác | Bỏ qua | Toàn CN `ACTIVE` / `404` | 403 | `ClassApiIntegrationTest`, `BranchAuthorizationMatrixIntegrationTest` | Đạt |
| F8 | `GET /class-types` | QL | Danh mục chung | N/A | `403` | 403 | `ClassApiIntegrationTest` | **LỖI (BUG-01)** — QL CN `INACTIVE` vẫn `200` |
| F8 | `GET /members/me/class-sessions`, `GET /trainers/me/class-sessions` | HV / HLV | HLV chỉ thấy buổi mình dạy tại CN mình | N/A | `403` | HV chỉ thấy chỗ đặt của mình | `ClassApiIntegrationTest` | Đạt |
| F8 | `GET/POST/PUT /class-schedules[/{id},/{id}/deactivate]` | QL | `403` (lịch/phòng/HLV CN khác) | N/A | `403` | 403 | `ClassApiIntegrationTest` | Đạt |
| F8 | `POST /class-sessions/{id}/bookings`, `GET/PUT /class-bookings/{id}[/cancel]` | HV, LT | `403` (trừ `BR-F18-07`: LT đặt/xem/hủy hộ khách toàn chuỗi tại CN mình) | N/A | `403` | `403` | `ClassApiIntegrationTest`, `VisitingMemberBookingIntegrationTest` | **LỖI (BUG-03)** — HV tự đặt buổi ở CN `INACTIVE` chưa bị chặn |
| F8 | `PUT /class-sessions/{id}/{time,room,capacity,cancel}`, `GET/PUT /attendance`, `DELETE /members/{id}/class-booking-lock` | QL (+CC cho sửa buổi; +HLV cho điểm danh) | `403` | N/A | Sửa buổi: mọi CN; điểm danh & mở khóa: `403` | 403 | `ClassApiIntegrationTest` | Đạt |
| F9 | `POST/PUT/DELETE /pt/availabilities[/{id}]`, `GET /pt/schedule` | HLV | `403` (slot HLV khác) | `403` nếu body `branchId` khác CN mình | `403` | 403 | `TrainerAvailabilityApiIntegrationTest` | Đạt |
| F9 | `GET /trainers/{trainerId}/availabilities`, `POST /pt-sessions` | HV | `403` | N/A | `403` | Token-only; gói PT CN khác → `422` (gói PT toàn chuỗi → `201`) | `TrainerAvailabilityApiIntegrationTest`, `PtSessionBookingApiIntegrationTest` | **LỖI (BUG-02)** — Cho xem/đặt PT thuộc CN `INACTIVE` hoặc user `DISABLED` |
| F9 | `POST /pt-sessions/{id}/cancel`, `PATCH /{confirm,no-show}` | `cancel`: HV, LT, QL; `confirm`/`no-show`: HLV, QL | `403` | N/A | `403` | `403` | `PtSessionCancelApiIntegrationTest`, `PtSessionCompletionApiIntegrationTest` | Đạt |
| F9 | `GET /pt/students`, `GET/POST /pt/members/{id}/workout-plans`, `POST /workout-logs`, `GET /members/{id}/progress`, `GET /me/progress` | HLV (`progress`: +HV) | HLV không dạy: `404` (CN khác) / `403` (cùng CN) | N/A | `403` | `404` | `TrainerStudentAccessIntegrationTest`, `WorkoutPlanApiIntegrationTest`, `WorkoutLogApiIntegrationTest`, `ProgressApiIntegrationTest` | Đạt |
| F9 | `GET /trainers`, `GET /members/me/pt-sessions`, `GET /members/{id}/pt-sessions`, `GET /pt-sessions/overdue` | Theo từng API | Ẩn CN khác / `404` | Bỏ qua | `GET /trainers`: toàn CN `ACTIVE` / `200 []`; còn lại: `403` | Cô lập theo JWT | `PtAuxiliaryApiIntegrationTest`, `BranchAuthorizationMatrixIntegrationTest` | Đạt |

### 3.3. Nhóm F11 – F14 (44 endpoint, gồm đầy đủ 12 API F13 theo T063)

| CN | API | Vai trò được phép | NV CN B → CN A | NV giả mạo `branchId` | CC thiếu / sai `branchId` | HV A → HV B | Bằng chứng kiểm thử JUnit | Kết quả |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| F11 | `GET /rooms`, `GET /equipment`, `GET /maintenance-logs` | CC, QL, LT, HLV | Ẩn CN khác | Bỏ qua | Toàn chuỗi / `200` rỗng | 403 | `RoomListIntegrationTest`, `EquipmentListIntegrationTest`, `BranchAuthorizationMatrixIntegrationTest` | Đạt |
| F11 | `POST /equipment` | CC, QL | Tạo luôn gắn CN mình | Bỏ qua | Thiếu: `400`; sai/`INACTIVE`: `422` | 403 | `EquipmentManageIntegrationTest` | Đạt |
| F11 | `PUT /equipment/{id}`, `POST /equipment/{id}/{retire,breakdowns,maintenance-logs}`, `GET /equipment/{id}/maintenance-logs`, `POST /maintenance-logs/{id}/{schedule,start,complete}` | CC, QL (+LT, HLV cho breakdown & history) | `404` | N/A | Mọi CN | 403 | `EquipmentManageIntegrationTest`, `BreakdownIntegrationTest`, `MaintenanceQueryIntegrationTest`, `MaintenanceUpdateIntegrationTest`, `BranchAuthorizationMatrixIntegrationTest` | Đạt |
| F12 | `POST/PUT /products[/{id},/{id}/deactivate,/{id}/activate]` | CC | `403` | N/A | Danh mục chung | 403 | `ProductIntegrationTest` | Đạt |
| F12 | `GET /inventories`, `/summary`, `/movements`, `POST /inventories/{imports,adjustments}`, `PUT /inventories/min-quantity` | QL, CC | Chỉ kho CN mình | Bỏ qua | Thiếu: `400`; sai: `404` (xem mục 6.2 cho `INACTIVE`) | 403 | `InventoryQueryIntegrationTest`, `StockImportIntegrationTest`, `StockAdjustmentIntegrationTest`, `MinQuantityIntegrationTest`, `BranchAuthorizationMatrixIntegrationTest` | Đạt |
| F12 | `GET /pos/products`, `POST /pos/invoices` | LT, QL | Chỉ kho & hóa đơn CN mình | N/A | `403` | 403 | `PosInvoiceIntegrationTest` | Đạt |
| F13 (#1) | `GET /hr/shifts` | CC, QL | Ẩn CN khác | `403` (xem mục 6.3) | Thiếu: `400`; sai: `404` | 403 | `ShiftServiceIntegrationTest`, `HrScopeTest`, `BranchAuthorizationMatrixIntegrationTest` | Đạt |
| F13 (#2) | `POST /hr/shifts` | QL | NV CN khác → `422` | `403` | `403` | 403 | `ShiftServiceIntegrationTest`, `ShiftControllerTest` | Đạt |
| F13 (#3–#5) | `PUT/DELETE /hr/shifts/{id}`, `PUT /hr/shifts/{id}/attendance` | QL | `403` (gán NV CN khác → `422`) | N/A | `403` | 403 | `ShiftServiceIntegrationTest`, `AttendanceServiceIntegrationTest`, `ShiftControllerTest` | Đạt |
| F13 (#6) | `GET /hr/my-shifts` (alias `/me/shifts`) | QL, LT, HLV | Chỉ ca của chính mình | Bỏ qua `staffId`/`branchId` | `403` | 403 | `MyShiftIntegrationTest`, `BranchAuthorizationMatrixIntegrationTest` | Đạt |
| F13 (#7) | `GET /hr/staff` | CC, QL | Ẩn CN khác | `403` (xem mục 6.3) | Thiếu: `400`; sai: `404` | 403 | `StaffSalaryIntegrationTest`, `HrScopeTest`, `BranchAuthorizationMatrixIntegrationTest` | Đạt |
| F13 (#8) | `PUT /hr/staff/{id}/salary` | CC, QL | `403` (QL cũng không sửa mình/QL khác) | N/A | Mọi CN | 403 | `StaffSalaryIntegrationTest` | Đạt |
| F13 (#9) | `GET /hr/payrolls` | CC, QL | Ẩn CN khác | `403` (xem mục 6.3) | Thiếu: `400`; sai: `404` | 403 | `PayrollServiceIntegrationTest`, `PayrollControllerTest`, `BranchAuthorizationMatrixIntegrationTest` | Đạt |
| F13 (#10) | `POST /hr/payrolls/calculate` | QL | Chỉ tính CN mình | N/A | `403` | 403 | `PayrollServiceIntegrationTest`, `BranchAuthorizationMatrixIntegrationTest` | **LỖI (BUG-04)** — Edge-case ghi đè dòng `DRAFT` của CN cũ sau khi NV chuyển CN |
| F13 (#11–#12) | `POST /hr/payrolls/{confirm,mark-paid}` | QL | Chỉ CN mình (`mark-paid` gửi ID CN khác → `422`) | N/A | `403` | 403 | `PayrollServiceIntegrationTest`, `PayrollControllerTest` | Đạt |
| F14 | `POST/PUT/GET /promotions[/{id},/{id}/deactivate,/{id}/activate]` | CC, QL | CN khác: `404`; toàn chuỗi: `GET` `200`, ghi `403` | Bỏ qua | `POST`: toàn chuỗi / `422` (`INACTIVE`/sai); `GET`: toàn chuỗi / `200` rỗng | 403 | `PromotionCreateIntegrationTest`, `PromotionUpdateIntegrationTest`, `PromotionListIntegrationTest` | Đạt |
| F14 | `POST/DELETE /invoices/{invoiceId}/promotion` | CC, QL, LT | Hóa đơn CN khác → `404`; mã CN khác → `422` | N/A | Mọi CN (mã vẫn phải khớp `invoice.branchId` hoặc toàn chuỗi) | 403 | `InvoicePromotionApplyIntegrationTest`, `BranchAuthorizationMatrixIntegrationTest` | Đạt |

### 3.4. Nhóm F15 – F19 (29 endpoint)

| CN | API | Vai trò được phép | NV CN B → CN A | NV giả mạo `branchId` | CC thiếu / sai `branchId` | HV A → HV B | Bằng chứng kiểm thử JUnit | Kết quả |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| F15 | `GET /membership-freezes`, `GET /membership-transfers` | CC, QL, LT | Ẩn CN khác (gói toàn chuỗi tính theo `home_branch_id`) | Bỏ qua | Toàn chuỗi / `200` rỗng | 403 | `MembershipChangeListIntegrationTest`, `BranchAuthorizationMatrixIntegrationTest` | Đạt |
| F15 | `POST /membership-freezes`, `POST /membership-transfers` | QL, LT | `404` | N/A | `403` | 403 | `MembershipFreezeCreateIntegrationTest`, `MembershipTransferCreateIntegrationTest` | Đạt |
| F15 | `POST /membership-freezes/{id}/{approve,reject,cancel}` | CC, QL (`cancel`: +LT trên `PENDING`) | `404` | N/A | Mọi CN | 403 | `MembershipFreezeDecisionIntegrationTest`, `MembershipFreezeCancelIntegrationTest`, `BranchAuthorizationMatrixIntegrationTest` | Đạt |
| F16 | `GET /reports/{packages,trainers,classes,retention}`, `GET /reports/{type}/export` | QL, CC | Chỉ số liệu CN mình | Bỏ qua | Toàn chuỗi (`CHAIN`) / `404` | 403 | `ReportAccessIntegrationTest`, `ChainReportIntegrationTest`, `ReportExportIntegrationTest` | Đạt |
| F17 | `GET /audit-logs`, `/actors`, `/{id}` | CC, QL | Ẩn CN khác & ẩn dòng `branch_id IS NULL`; `/{id}` → `404` | Bỏ qua | Toàn chuỗi (gồm `NULL`) / `200` rỗng | 403 | `AuditLogQueryIntegrationTest`, `AuditLogControllerTest` | Đạt |
| F18 | `GET /branches`, `GET /branches/{id}` | CC, QL, LT, HLV | `GET`: chỉ trả 1 phần tử CN mình; `/{id}` → `404` | N/A | Mọi CN / `404` | 403 | `BranchQueryIntegrationTest`, `BranchServiceUnitTest` | Đạt |
| F18 | `POST/PUT /branches[/{id}]`, `GET /{id}/open-items`, `PUT /{id}/{deactivate,activate}` | CC | `403` | N/A | Mọi CN / `404` | 403 | `BranchCommandIntegrationTest`, `BranchStatusIntegrationTest` | Đạt |
| F19 | `GET /me/achievements`, `GET /me/leaderboard` | HV | `403` | N/A | `403` | Cô lập theo JWT + `home_branch_id`; BXH ẩn thông tin định danh cá nhân | `AchievementApiIntegrationTest`, `LeaderboardApiIntegrationTest` | Đạt |
| F19 | `GET/POST/PUT /badges[/{id}]`, `POST /badges/{id}/{deactivate,activate}` | CC | `403` | N/A | Danh mục chung / `404` | 403 | `BadgeCatalogApiIntegrationTest` | Đạt |

---

## 4. Xác minh riêng cho 12 API F13 (`specs/013-f13-nhan-su-luong/tasks.md` T063)

1. **Cả 12 API `/api/v1/hr/...`** đều đã được rà soát ở bảng mục 3.3 và có kiểm thử JUnit xác nhận cô lập chi nhánh, chặn vai trò không hợp lệ (`LT`/`HLV` không gọi được API quản lý, `CC` chỉ được xem trên `GET /shifts`, `GET /staff`, `GET /payrolls` và sửa lương, bị `403` trên tạo/sửa/xóa ca, chấm công, tính/chốt/trả lương).
2. **Bất biến `payrolls.branch_id` khi chuyển chi nhánh nhân viên (yêu cầu T063):**
   - Trong `Payroll.java`, trường `branchId` chỉ gán một lần khi `Payroll.createDraft(...)` và không có setter.
   - Đã viết kiểm thử tích hợp `BranchAuthorizationMatrixIntegrationTest.hrCrossBranchAndPayrollBranchIdImmutableAfterStaffTransfer` xác nhận: khi nhân viên đã có bảng lương tháng `CONFIRMED` tại `CN01`, sau đó chuyển `staff.branch_id` sang `CN02` và quản lý `CN02` chạy `POST /api/v1/hr/payrolls/calculate`, bản ghi lương tháng đó vẫn giữ nguyên `payrolls.branch_id = CN01`.
   - **Tuy nhiên**, nếu bản ghi lương ở `CN01` đang là `DRAFT` (chưa chốt) thì phát hiện edge-case **BUG-04** ở mục 5.

---

## 5. Danh sách lỗi phát hiện cần mở issue `type:bug`

> Theo phạm vi task `test` (S3-55), PR này **không tự sửa mã nguồn nghiệp vụ** của các chức năng khác mà ghi nhận đầy đủ vị trí, nguyên nhân và hướng sửa để mở issue `type:bug` cho người phụ trách tương ứng.

### BUG-01 (Trung bình — F8 / BR-F18-03): `GET /api/v1/class-types` không chặn quản lý thuộc chi nhánh `INACTIVE`
- **Vị trí:** `backend/src/main/java/vn/edu/hust/nhom6/gym/feature/groupclass/controller/ClassController.java:57-62` (`ClassScheduleService.java:45-47`).
- **Hiện trạng:** Method `classTypes()` không nhận `Authentication` và không gọi `staffService.requireBranchId(userId)`. Quản lý chi nhánh có `branches.status = 'INACTIVE'` (hoặc không có bản ghi `staff` hoạt động) vẫn nhận `200 OK` thay vì `403 Forbidden`.
- **Kỳ vọng:** Phải gọi `schedules.managerBranch(CurrentUser.from(auth))` (qua `StaffService.requireBranchId`) để trả `403` thống nhất với các API F8 khác.
- **Phụ trách đề xuất:** Người phụ trách BE F8.

### BUG-02 (Trung bình — F9 / BR-F18-03): Hội viên vẫn xem khung rảnh và đặt buổi PT với HLV thuộc chi nhánh `INACTIVE` hoặc tài khoản `DISABLED`
- **Vị trí:** `backend/src/main/java/vn/edu/hust/nhom6/gym/feature/trainer/repository/TrainerScheduleLookupRepository.java:62-75` (dùng bởi `TrainerAvailabilityService.java:173-179` cho `GET /api/v1/trainers/{trainerId}/availabilities` và `PtSessionService.java:94-96` cho `POST /api/v1/pt-sessions`).
- **Hiện trạng:** Câu SQL `findTrainer` chỉ kiểm tra `s.status = 'ACTIVE'` và `u.role = 'TRAINER'`, bỏ sót `JOIN branches b` (`b.status = 'ACTIVE'`) và `u.status <> 'DISABLED'` (trong khi `PtSessionQueryRepository.java:40-50` đã kiểm tra đủ 2 điều kiện này). Do đó hội viên biết `trainerId` vẫn xem được lịch (`200`) và đặt buổi PT mới (`201`) tại chi nhánh đã ngừng hoạt động.
- **Kỳ vọng:** Bổ sung `JOIN branches b ON b.id = s.branch_id` và điều kiện `b.status = 'ACTIVE' AND u.status <> 'DISABLED'` để trả `404`.
- **Phụ trách đề xuất:** Người phụ trách BE F9.

### BUG-03 (Trung bình — F8 / BR-F18-03): Hội viên tự đặt lớp `POST /api/v1/class-sessions/{id}/bookings` không kiểm tra chi nhánh của buổi học còn `ACTIVE`
- **Vị trí:** `backend/src/main/java/vn/edu/hust/nhom6/gym/feature/groupclass/service/ClassBookingService.java:51-58, 66-101`.
- **Hiện trạng:** Với vai trò `RECEPTIONIST`, `staff.requireBranchId` tự chặn chi nhánh `INACTIVE` (`403`). Nhưng với vai trò `MEMBER`, luồng `book()` không kiểm tra `branches.status = 'ACTIVE'` của `session.branchId()`. Nếu chi nhánh vừa chuyển sang `INACTIVE` mà còn buổi học `SCHEDULED`, hội viên gọi thẳng `POST /api/v1/class-sessions/{id}/bookings` vẫn đặt được.
- **Kỳ vọng:** Kiểm tra chi nhánh của buổi học phải đang `ACTIVE` trước khi cho phép đặt mới (trả `422` hoặc `404` tương tự `GET /public/class-sessions`).
- **Phụ trách đề xuất:** Người phụ trách BE F8.

### BUG-04 (Thấp-Trung bình — F13 / T063): `POST /api/v1/hr/payrolls/calculate` ghi đè số liệu dòng `DRAFT` thuộc chi nhánh cũ nếu nhân viên chuyển chi nhánh trong tháng
- **Vị trí:** `backend/src/main/java/vn/edu/hust/nhom6/gym/feature/hr/service/PayrollService.java:109-133`.
- **Hiện trạng:** `payrollRepository.findByStaffIdInAndMonth(staffIds, month)` lấy dòng lương theo `(staff_id, month)` mà không kiểm tra `existing.getBranchId().equals(branch.id())`. Nếu nhân viên có dòng `DRAFT` tháng `M` tại `CN01`, sau đó chuyển sang `CN02` trước khi `CN01` chốt, khi quản lý `CN02` chạy `calculate` cho tháng `M`, hệ thống ghi đè số tiền trên dòng `DRAFT` của `CN01` (nhưng không đổi `branch_id` và không khóa `CN01`).
- **Kỳ vọng:** Tại dòng 121, bỏ qua dòng lương đã tồn tại nếu `!Objects.equals(existing.getBranchId(), branch.id())` (tương tự khi trạng thái khác `DRAFT`).
- **Phụ trách đề xuất:** Người phụ trách BE F13 (Phạm Gia Bảo).

---

## 6. Ghi nhận khác biệt nhỏ (không phải lỗi bảo mật)

1. **Chủ chuỗi truyền `branchId` không tồn tại trên API lọc danh sách:** `GET /members`, `GET /packages`, `GET /dashboard/*`, `GET /reports/*`, `GET /inventories*`, `GET /hr/*` trả `404`; còn `GET /invoices`, `GET /equipment`, `GET /maintenance-logs`, `GET /promotions`, `GET /membership-freezes`, `GET /membership-transfers`, `GET /audit-logs`, `GET /trainers` trả `200` rỗng. Không gây rò rỉ dữ liệu.
2. **F12 `SalesScope.branchForStock` (`SalesScope.java:31-33`):** Kiểm tra `branchLookupService.exists(branchId)` cho cả đọc và ghi kho (`imports`, `adjustments`, `min-quantity`), nên `SUPER_ADMIN` vẫn ghi được kho trên chi nhánh `INACTIVE` (khác F11/F14 chặn `422`). Nên cân nhắc tách `branchForStockWrite` kiểm tra `isActive` nếu muốn chặn ghi hoàn toàn trên chi nhánh ngừng hoạt động.
3. **F13 `HrScope.resolveBranch` (`HrScope.java:49-51`):** Khi `BRANCH_MANAGER` truyền `branchId` khác chi nhánh mình trên `GET /hr/{shifts,staff,payrolls}` hoặc `POST /hr/shifts`, backend trả `403 Forbidden` thay vì bỏ qua như `specs/013-f13-nhan-su-luong/contracts/api.md` mục 23. Cách làm này chặt hơn (không có rủi ro bảo mật) và đã có test cố định trong `HrScopeTest`.
4. **Thứ tự kiểm tra `INACTIVE` branch với ID không tồn tại (F2, F3, F5, F15):** Các endpoint thao tác theo `{id}` tải bản ghi trước khi gọi `staff.requireBranchId`, nên nhân viên chi nhánh `INACTIVE` gọi vào ID tồn tại nhận `403`, còn gọi vào ID không tồn tại nhận `404`.
