# Research: F18 – Đa chi nhánh

Mỗi mục: **Quyết định**, **Lý do**, **Phương án đã cân nhắc**. Đọc từ mã trên `main` ngày 02/12/2026 (commit `a79896dd`).

## R1. Không cần migration mới

- **Quyết định:** dùng nguyên `branches` (V2_01), `packages.branch_id`, `memberships.branch_id` (rỗng được), chỉ mục `uq_one_active_per_type` (V3_05, đã `NULLS NOT DISTINCT`). Không thêm cột "chi nhánh mặc định".
- **Lý do:** V2_01 đã có `uq_branches_code`, `ck_branches_open_close_time`, `ck_branches_capacity`, `ck_branches_status` đúng BR-F18-01. Chi nhánh mặc định nhận ra bằng mã `CN01` như `BranchLookupService.DEFAULT_BRANCH_CODE` đang làm (giả định A2). Không phải giữ số migration ở #110.
- **Đã cân nhắc:** cột `branches.is_default`. Rõ hơn nhưng tốn một migration, và phải sửa `BranchLookupService` mà ba chức năng đang dùng.

## R2. Gói mã `feature/branch`: thêm, không sửa phần có sẵn

- **Quyết định:** S3-30 thêm vào `feature/branch` các lớp mới: entity `Branch`, `BranchStatus`, `BranchRepository` (JPA), `BranchOpenItemsRepository` (truy vấn chỉ đọc đếm việc dở), `BranchService`, `BranchController`, DTO. **Giữ nguyên** `BranchLookupRepository` và `BranchLookupService` (F2, F3, F4, F6, F8 đang gọi).
- **Lý do:** `BranchLookupService` là API nội bộ ổn định; đổi chữ ký sẽ đụng mã năm người. Hai repository cùng đọc bảng `branches` không xung đột vì `BranchLookupRepository` chỉ đọc.
- **Đã cân nhắc:** gộp hết vào `BranchLookupService`. Bỏ: lớp đó vốn chỉ đọc (Javadoc ghi "không tạo hoặc cập nhật chi nhánh").

## R3. Chống thao tác trùng trên chi nhánh (NF6)

- **Quyết định:** ngừng, mở lại, sửa đều đọc dòng `branches` bằng `PESSIMISTIC_WRITE` rồi mới kiểm trạng thái. Thêm chi nhánh trùng mã lúc đồng thời: bắt `DataIntegrityViolationException` của `uq_branches_code`, đổi thành `409`.
- **Lý do:** `branches` không có cột `version`; thêm cột cần migration (R1). Khóa dòng là mẫu nhóm đang dùng (`ClassSessionService` khóa `branches` trước tiên, thứ tự khóa NF6: `branches -> staff -> class_sessions`). Ngừng chi nhánh khóa đúng dòng này, nên không đảo thứ tự khóa của F8.
- **Đã cân nhắc:** chỉ kiểm trước rồi `UPDATE`. Hai lần ngừng cùng lúc đều thấy `ACTIVE` và đều trả `200`, sai AC NF6.

## R4. Đếm việc dở trước khi ngừng (BR-F18-02)

- **Quyết định:** API riêng `GET /api/v1/branches/{id}/open-items` trả năm con số. Truy vấn chỉ đọc đặt trong `feature/branch/repository/BranchOpenItemsRepository` (SQL có tham số):
  - nhân viên: `staff` có `branch_id` = chi nhánh, `users.status = ACTIVE`;
  - gói: `memberships.branch_id` = chi nhánh, `status IN (PENDING, UPCOMING, ACTIVE, FROZEN)` (gói toàn chuỗi **không** đếm, vì vẫn dùng được ở chi nhánh khác);
  - buổi lớp: `class_sessions` của chi nhánh, `start_at > now`, `status` chưa hủy, có ít nhất một `class_bookings.status = BOOKED`;
  - buổi PT: `pt_sessions` của chi nhánh, `start_at > now`, `status = BOOKED`;
  - hóa đơn: `invoices` của chi nhánh, `status = PENDING`.
  `PUT /deactivate` không đếm lại (chỉ cảnh báo, không chặn).
- **Lý do:** tách đọc và ghi cho giao diện hỏi trước. Kế hoạch Sprint 3 mục 7 cho phép viết truy vấn chỉ đọc trong gói của mình, không thêm hàm vào repository người khác.
- **Đã cân nhắc:** trả con số trong phản hồi của `PUT /deactivate`. Bỏ: lúc đó đã ngừng rồi, chủ chuỗi không còn cơ hội hủy.

## R5. Hội viên đến chi nhánh khác (BR-F18-07)

- **Quyết định:** S3-30 thêm một hàm dùng chung `BranchAccessService.canServeVisitingMember(Long memberId)` trong `feature/branch/service`: trả `true` khi hội viên có gói `branch_id IS NULL`, `package_type IN (TIME, SESSION)`, `status IN (ACTIVE, FROZEN)`. Truy vấn chỉ đọc nằm trong `feature/branch`. Người giữ mã gọi hàm này ở chỗ của mình:
  - **F4 (Lê Phước Minh Quân, `CheckinService`):** `search` và `checkin` dùng "hồ sơ trong chi nhánh **hoặc** `canServeVisitingMember`" thay cho `requireInBranch`. Kết quả tìm của hội viên ngoài chi nhánh lọc `held` chỉ còn gói `branchId == null`. `checkout` không đổi (đã theo `checkins.branch_id`).
  - **F2 (Bùi Trần Đức Việt, `MemberService`):** thêm hàm công khai `requireServableForCheckin(actor, memberId)` dùng cho ảnh đại diện; `GET /members/{id}/avatar` cho phép hội viên đến chi nhánh khác. Mọi API hồ sơ khác giữ `requireBranch`.
  - **F8 (Phạm Gia Bảo, `ClassBookingService`):** lễ tân đặt, hủy, xem chỗ đặt khi `member.homeBranchId == session.branchId` **hoặc** `canServeVisitingMember`. Điều kiện gói TIME vẫn do `ClassRepository.hasActiveTimePackage` (đã có `branch_id IS NULL`).
- **Lý do:** đúng nguyên tắc "người giữ mã làm phần đụng vào" (kế hoạch mục 2.2). Một hàm dùng chung tránh ba cách hiểu "gói toàn chuỗi" khác nhau. F4 đã chỉ nhận mã `HV\d{6}` hoặc số điện thoại đủ 10 số (`CheckinService.findByKeyword`), nên đã đúng "không tìm theo tên".
- **Đã cân nhắc:** sửa `MemberService.requireInStaffScope` để mọi nơi tự cho hội viên đến chi nhánh khác. Bỏ: mở rộng cả F2 sửa hồ sơ, F3 bán gói, F15, trái BR-F18-07.

## R6. Gói toàn chuỗi ở danh mục (BR-F18-08, S3-25)

- **Quyết định:** `PackageController` cho `SUPER_ADMIN` gọi `POST`, `PUT /{id}`, `PUT /{id}/deactivate`. `CreatePackageRequest` thêm `branchId` (không bắt buộc): chủ chuỗi để rỗng = toàn chuỗi, có giá trị thì chi nhánh phải `ACTIVE`; quản lý gửi thì bị bỏ qua. `PackageCatalogService.findOwnedPackageForUpdate` cho chủ chuỗi qua mọi gói. `GET /packages` của chủ chuỗi thêm `branchId` không bắt buộc (rỗng = mọi gói như hiện nay); phần tử đã có `branchId` (rỗng = toàn chuỗi).
- **Lý do:** BR-F3-07 đã giao việc này cho F18. Hùng Lân giữ `packagecatalog` (F3), nên làm trong S3-25.
- **Ghi chú:** đổi giá gói ghi nhật ký là việc F17 đã giao (BR-F17-04 b). Nếu S3-25 gộp trước issue đó, S3-25 gọi `AuditLogService` luôn cho gói toàn chuỗi.

## R7. Bán và dùng gói (BR-F18-09 đến BR-F18-11)

- **Quyết định:** không sửa luồng bán, kích hoạt, gia hạn. S3-25 chỉ thêm kiểm thử chứng minh AC-F18.7.1-01 đến -04 và AC-F18.7.2-05 trên mã có sẵn.
- **Lý do:** mã đã làm đúng: `requireSellable` từ chối gói chi nhánh khác; `Membership.pending` chép `pkg.branchId()`; `MembershipRepository.findSameType` so `branch_id` có xử lý rỗng; `findUsable` lấy `branch_id IS NULL OR = :branchId`, xếp `end_date, id`; `CheckinLookupRepository.findFrozen` cũng vậy.
- **Đã kiểm:** gói SESSION toàn chuỗi check-in ở hai chi nhánh cùng ngày chỉ trừ một buổi. `CheckinRepository.findDeductedMembershipIds` lọc theo `member_id` và `checkin_date`, không theo chi nhánh; chỉ mục `uq_one_deduction_per_day` (mỗi gói một lượt trừ mỗi ngày) chặn thêm ở cơ sở dữ liệu. S3-25 chỉ cần kiểm thử AC-F18.7.2-05.

## R8. Phạm vi chủ chuỗi trên API có sẵn (BR-F18-05)

- **Quyết định:** không đổi cách chủ chuỗi gọi API của F1–F17. Ghi lại hành vi hiện có của từng API vào "Đầu vào S3-55" (`tasks.md`) để S3-55 kiểm đúng như SRS từng chức năng.
- **Lý do:** các SRS đã quy định riêng (F6, F13, F16 bắt buộc `branchId`; F2, F5, F11, F14, F17 không bắt buộc). Đổi đồng loạt là đụng mã bảy người ngay trước code freeze.
- **Đã cân nhắc:** một bộ lọc chung `BranchScopeResolver` cho mọi controller. Tốt cho lâu dài, ghi vào báo cáo là việc làm tiếp.

## R9. Báo cáo toàn chuỗi (BR-F18-12, S3-28)

- **Quyết định:** sửa `ReportScopeResolver` của F16 (task T008 của F16): chủ chuỗi không gửi `branchId` → phạm vi `null` = toàn chuỗi; truy vấn đổi điều kiện `branch_id = :branchId` thành `(:branchId IS NULL OR branch_id = :branchId)` (với cột `bigint` cần `CAST(:branchId AS bigint)` để PostgreSQL biết kiểu khi tham số rỗng). Tiêu đề file xuất dùng "Toàn chuỗi". Không đổi API, chỉ đổi ý nghĩa khi thiếu `branchId`.
- **Lý do:** cùng người giữ mã (Minh Quân), cùng API; plan F16 đã ghi sẵn bước này.
- **Đã cân nhắc:** API riêng `/reports/chain/...`. Bỏ: trùng năm API, giao diện phải gọi hai chỗ.

## R10. Ô chọn chi nhánh M-18b (BR-F18-14, S3-42)

- **Quyết định:** `layouts/BranchProvider.tsx` giữ chi nhánh đang chọn trong React context; `hooks/useSelectedBranch.ts` trả `{ branchId: number | null, branch, isChain, needsSingleBranch(): boolean }`. Chủ chuỗi: lưu `localStorage` khóa `gym.selectedBranch.<userId>`; xóa khi đăng xuất hoặc đổi tài khoản (nghe cùng sự kiện đổi phiên mà `auth/account-change` đang dùng). Nhân viên: `branchId` = chi nhánh của mình lấy từ `GET /api/v1/branches` (một phần tử). `layouts/BranchSwitcher.tsx` vẽ ô chọn trên `StaffLayout`. Component `components/RequireSingleBranch.tsx` hiện lời nhắc A2 thay cho nội dung trang.
- **Lý do:** đúng mục 8.3 kế hoạch (trang tạm `layouts/BranchSwitcher.tsx`, hook dùng chung). Khóa theo `userId` để AC-F18.4.1-04 đạt kể cả khi xóa phiên lỗi.
- **Trang dùng hook trong Sprint 3:** M-16 (S3-28 cần), M-11 F11, M-14 F14 (Anh Tú làm). Trang khác giữ ô chọn riêng (giả định A5).

## R11. `GET /api/v1/branches` cho nhân viên

- **Quyết định:** nhân viên nhận mảng một phần tử (chi nhánh của `StaffService.requireBranchId`). Nhân viên chi nhánh `INACTIVE` nhận `403` (do `requireBranchId`). Hội viên `403`.
- **Lý do:** thanh trên cần tên chi nhánh của nhân viên (BR-F18-14). Không mở thông tin chi nhánh khác cho nhân viên (S3).

## R12. Nhật ký (BR-F18-13)

- **Quyết định:** `BranchService` gọi `AuditLogService.record("CREATE"|"UPDATE", "branches", id, id, before, after)` trong cùng giao dịch; ngừng, mở lại là `UPDATE` với trường `status`. Phụ thuộc N3 (S3-12).
- **Lý do:** BR-F17-04 c giao cho F18; quy ước tên `action` theo BR-F17-08.
