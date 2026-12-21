# Ma trận truy vết UC → US → AC → TC

> **File sinh tự động, không sửa tay.** Chạy `node scripts/export-truy-vet.cjs` ở gốc repo để sinh lại.
> Nguồn: mã UC, US, AC, BR trong `docs/requirements/srs/` (chức năng chưa có SRS: `specs/*/spec.md`); mã TC trong tên kiểm thử backend (JUnit `@DisplayName`)
> và frontend (Vitest `it`, `test`, `describe`). Quy ước và cách dùng: [README](README.md), [ADR 0012](../decisions/0012-quy-uoc-ma-truy-vet.md).

## 1. Tổng quan theo chức năng

| Chức năng | UC | US | AC | AC đã có TC | AC chưa có TC | TC |
| --- | --- | --- | --- | --- | --- | --- |
| F1 | 6 | 6 | 31 | 31 | 0 | 145 |
| F2 | 5 | 6 | 31 | 31 | 0 | 126 |
| F3 | 5 | 6 | 45 | 45 | 0 | 141 |
| F4 | 5 | 5 | 37 | 37 | 0 | 64 |
| F5 | 5 | 5 | 51 | 51 | 0 | 165 |
| F6 | 5 | 5 | 19 | 19 | 0 | 33 |
| F7 | 5 | 5 | 36 | 36 | 0 | 80 |
| F8 | 9 | 9 | 56 | 56 | 0 | 144 |
| F9 | 7 | 7 | 70 | 70 | 0 | 259 |
| F10 | 5 | 4 | 25 | 25 | 0 | 62 |
| F11 | 6 | 7 | 47 | 47 | 0 | 63 |
| F12 | 6 | 7 | 54 | 54 | 0 | 96 |
| F13 | 5 | 7 | 64 | 64 | 0 | 113 |
| F14 | 5 | 5 | 48 | 48 | 0 | 85 |
| F15 | 6 | 6 | 48 | 48 | 0 | 70 |
| F16 | 5 | 6 | 41 | 41 | 0 | 69 |
| F17 | 3 | 5 | 26 | 26 | 0 | 52 |
| F18 | 8 | 9 | 51 | 51 | 0 | 94 |
| F19 | 4 | 4 | 33 | 33 | 0 | 55 |
| **Tổng** | **105** | **114** | **813** | **813** | **0** | **1916** |

Chức năng có US = 0 là chức năng chưa viết lại SRS theo ADR 0012 (chưa có mã US, AC).

## 2. Lỗi cần sửa

### 2.1. TC trỏ tới AC không tồn tại hoặc đã bỏ

Không có.

### 2.2. Mã AC bị trùng trong SRS

Không có.

### 2.3. US không nằm dưới UC nào

Không có.

### 2.4. Mã TC dùng cho nhiều kiểm thử (cảnh báo)

Mỗi kiểm thử cần một mã riêng ([README, mục 2](README.md#2-đặt-mã-tc)). Đây là cảnh báo, không làm `--check` báo lỗi.

| TC | Các kiểm thử đang dùng |
| --- | --- |
| TC-F2.4.2-08a | `MemberAvatarIntegrationTest#newProfileHasNoAvatar`<br>`features/members/components/MemberAvatar.test.tsx › TC-F2.4.2-08a: hiện chữ cái đầu của tên khi hasAvatar là fal` |
| TC-F2.4.2-08b | `MemberAvatarIntegrationTest#profileResponsesReflectAvatarPresence`<br>`features/members/components/MemberFormModal.test.tsx › TC-F2.4.2-08b: mở hồ sơ chưa có ảnh thì hiện chữ cái đầu và ` |
| TC-F3.5.1-03c | `InvoicePaymentIntegrationTest#payRenewalAfterActiveTimePackageIsUpcoming`<br>`MembershipServiceTest#ptRenewalWithSessionsLeft` |
| TC-F3.5.1-04d | `InvoicePaymentIntegrationTest#payRenewalAfterEmptySessionPackageStartsTomorrow`<br>`MembershipServiceTest#emptyPtDoesNotUseSessionTomorrowRule` |
| TC-F4.1.1-06b | `CheckinApiIntegrationTest#staffWithoutBranchGetsSpecificForbiddenMessage`<br>`features/checkins/pages/CheckinPage.test.tsx › TC-F4.1.1-06b: S3 – route /checkins và menu Check-in (F4) ch` |
| TC-F8.1.1-09b | `ClassApiIntegrationTest#staffCannotCrossBranchesAndMemberCannotReadOrCancelOthersBookings`<br>`features/classes/pages/ReceptionClassBookingPage.test.tsx › TC-F8.1.1-09b: quản lý chi nhánh thấy nút Đặt hộ bị khóa cùn` |
| TC-F8.3.1-01b | `ClassApiIntegrationTest#receptionistIsRecordedWhenBookingForMember`<br>`features/classes/pages/ReceptionClassBookingPage.test.tsx › TC-F8.3.1-01b, TC-F8.3.1-02b, TC-F8.3.1-08b: tra cứu trước r` |
| TC-F9.3.1-01b | `PtSessionCompletionApiIntegrationTest#notFound`<br>`features/trainer/pages/StaffPtSessionsPage.test.tsx › TC-F9.3.1-11b, TC-F9.3.1-01b, TC-F9.3.1-08b: quản lý mở tab ` |
| TC-F9.3.1-08b | `PtSessionCompletionApiIntegrationTest#noShowOnLastSessionPullsNextPackage`<br>`features/trainer/pages/StaffPtSessionsPage.test.tsx › TC-F9.3.1-11b, TC-F9.3.1-01b, TC-F9.3.1-08b: quản lý mở tab ` |
| TC-F9.3.1-11b | `PtAuxiliaryApiIntegrationTest#sameDaySessionBeforeMidnightIsNotOverdue`<br>`features/trainer/pages/StaffPtSessionsPage.test.tsx › TC-F9.3.1-11b, TC-F9.3.1-01b, TC-F9.3.1-08b: quản lý mở tab ` |
| TC-F9.7.1-04b | `PtSessionCancelApiIntegrationTest#lateCancelMessageDependsOnRole`<br>`features/trainer/pages/StaffPtSessionsPage.test.tsx › TC-F9.7.1-13b, TC-F9.7.1-04b, TC-F9.3.1-12b: lễ tân xem buổi` |
| TC-F9.7.1-06b | `PtSessionCancelApiIntegrationTest#managerNoBody`<br>`features/trainer/pages/StaffPtSessionsPage.test.tsx › TC-F9.7.1-05b, TC-F9.7.1-06b: quản lý chi nhánh hủy hộ bắt b` |
| TC-F9.7.1-13b | `PtAuxiliaryApiIntegrationTest#staffMemberPtSessionsChecksBranchAndValidation`<br>`features/trainer/pages/StaffPtSessionsPage.test.tsx › TC-F9.7.1-13b, TC-F9.7.1-04b, TC-F9.3.1-12b: lễ tân xem buổi` |
| TC-F12.4.1-01b | `StockStatusTest#tcF12_4_1_01a_stockStatusBoundaries`<br>`features/sales/pages/InventoryPage.test.tsx › TC-F12.4.1-01b: hiển thị đúng nhãn tình trạng Còn hàng, Sắp ` |
| TC-F12.6.1-01b | `PosPaymentIntegrationTest#tcF12_6_1_01b_payPosInvoiceDeductsStockAndRecordsOutMovements`<br>`features/sales/pages/PosPage.test.tsx › TC-F12.5.1-09b, TC-F12.6.1-01b: áp và gỡ mã giảm giá qua M-1` |
| TC-F13.4.1-03a | `StaffSalaryControllerTest#acceptsSalaryAndCommissionBoundaries`<br>`StaffSalaryControllerTest#rejectsInvalidSalaryAndCommissionBoundaries` |
| TC-F14.3.1-02b | `PromotionListIntegrationTest#filterByDisplayStatusInDatabase`<br>`features/promotions/pages/PromotionsPage.test.tsx › TC-F14.3.1-02b, TC-F14.3.1-03b, TC-F18.4.1-01d: báo trạng th` |
| TC-F14.4.1-01b | `InvoicePromotionApplyIntegrationTest#applyPercentWithMaxDiscountAndNormalizedInput`<br>`features/promotions/components/PromotionCodeInput.test.tsx › TC-F14.4.1-01b, TC-F14.4.1-16b: gửi mã và dùng tổng do serve` |
| TC-F15.2.1-07b | `MembershipFreezeConcurrencyIntegrationTest#concurrentApproveOnlySucceedsOnce`<br>`features/membership-changes/__tests__/MembershipChangesPage.test.tsx › TC-F15.2.1-07b: đang chờ duyệt thì chỉ gửi một POST và giữ b` |
| TC-F16.5.1-01c | `ReportTableFactoryTest#excelWriterFormatsNumbersPercentNullAndEmptyReport`<br>`features/reports/pages/ReportsPage.test.tsx › TC-F16.5.1-01c: nút Xuất Excel và Xuất PDF gọi đúng loại tab` |
| TC-F16.5.1-03b | `ReportTableFactoryTest#buildsTablesForAllFourReports`<br>`features/reports/api/reports-api.test.ts › TC-F16.5.1-03b: gọi đúng 4 API xem và 4 loại xuất báo cáo` |
| TC-F18.2.1-03b | `IntegerRequestTest#rejectsFractionsWithFieldName`<br>`features/branches/pages/BranchesPage.test.tsx › TC-F18.2.1-03b: giờ đóng sớm hơn hoặc bằng giờ mở thì báo lỗ` |
| TC-F18.4.1-02b | `features/classes/pages/ManagerClassesPage.test.tsx › TC-F18.4.1-01f, TC-F18.4.1-02b: M-04 của chủ chuỗi theo chi `<br>`features/dashboard/pages/DashboardPage.test.tsx › TC-F6.1.1-02b, TC-F18.4.1-02b: KB2 – chủ chuỗi dùng ô chọn c` |
| TC-F18.6.1-01b | `ChainPackageIntegrationTest#ownerCreatesChainPackageRecordsCreateAuditLog`<br>`features/packages/components/PackageFormModal.test.tsx › TC-F18.6.1-01b: chủ chuỗi tạo gói trong phạm vi %s` |
| TC-F18.8.1-01b | `ReportScopeResolverTest#ownerWithoutBranchIdResolvesChainScope`<br>`features/reports/pages/ReportsPage.test.tsx › TC-F16.1.2-01b, TC-F18.8.1-01b: báo cáo mặc định toàn chuỗi ` |
| TC-F19.2.1-01c | `features/gamification/pages/AchievementsPage.test.tsx › TC-F19.2.1-01c: hiện chuỗi hiện tại, chuỗi dài nhất và tổng `<br>`features/gamification/pages/AchievementsPage.test.tsx › TC-F19.2.1-01c: hiện dòng Ngày tập gần nhất khi có lastCheck` |

## 3. AC chưa có TC

Một US chỉ đủ điều kiện nghiệm thu và đóng khi không còn AC nào của nó trong bảng này ([CONTRIBUTING.md, mục 5](../../CONTRIBUTING.md#5-định-nghĩa-hoàn-thành)).

Không có.

## 4. Cây xuôi: chức năng → UC → US → AC → TC

### F1

- **UC-F1.1** Khách tự đăng ký tài khoản hội viên
  - **US-F1.1.1** Tự đăng ký tài khoản hội viên (#117) ✅ mọi AC có TC
    - AC-F1.1.1-01 Đăng ký thành công tạo đồng thời tài khoản và hồ sơ hội viên (BR-F1-01, BR-F1-03, BR-F1-04, BR-F1-09)
      - TC-F1.1.1-01a `AuthControllerTest#dangKyThanhCongTra201KemCookieVaAccessToken`
      - TC-F1.1.1-01b `AuthServiceTest#dangKyThanhCongTaoUserVaGoiMemberService`
      - TC-F1.1.1-01c `F1RegistrationIntegrationTest#realF1RegistrationCreatesProfileAndJwtCanReadOwnF2Profile`
      - TC-F1.1.1-01d `features/auth/pages/RegisterPage.test.tsx › TC-F1.1.1-01d: chuẩn hóa dữ liệu, giữ họ tên tiếng Việt và t`
    - AC-F1.1.1-02 Từ chối khi số điện thoại đã thuộc hồ sơ hội viên có sẵn (BR-F1-02)
      - TC-F1.1.1-02a `F1RegistrationIntegrationTest#phoneAlreadyInRealMembersTableRejectsRegistrationAndRollsBackUser`
      - TC-F1.1.1-02b `MemberApiIntegrationTest#registrationPortJoinsCallerTransactionAndRollsBackOnDuplicate`
      - TC-F1.1.1-02c `MemberServiceTest#selfRegisterDuplicatePhoneDoesNotLeakMemberCode`
      - TC-F1.1.1-02d `features/auth/pages/RegisterPage.test.tsx › TC-F1.1.1-02d: lỗi 409 không có errors hiện chung, không suy`
    - AC-F1.1.1-03 Từ chối khi email đã được sử dụng (BR-F1-01)
      - TC-F1.1.1-03a `AuthServiceTest#dangKyEmailDaTonTaiNemConflictException`
      - TC-F1.1.1-03b `MemberApiIntegrationTest#registrationPortJoinsCallerTransactionAndRollsBackOnDuplicate`
      - TC-F1.1.1-03c `features/auth/pages/RegisterPage.test.tsx › TC-F1.1.1-03c: dùng tên trường lỗi thay vì suy từ câu báo lỗ`
    - AC-F1.1.1-04 Từ chối dữ liệu đầu vào sai định dạng (BR-F1-01, BR-F1-03)
      - TC-F1.1.1-04a `AuthControllerTest#dangKyThieuEmailTra400KemProblemDetailErrors`
      - TC-F1.1.1-04b `AuthControllerTest#dangKyMatKhauThieuChuSoTra400TheoS1`
      - TC-F1.1.1-04c `AuthControllerTest#dangKyMatKhauDaiHon72KyTuTra400ThayVi500`
      - TC-F1.1.1-04d `AuthControllerTest#dangKyMatKhauCoDau50KyTuVuot72ByteTra400ThayVi422`
      - TC-F1.1.1-04e `AuthControllerTest#dangKySoDienThoaiSaiDinhDangTra400`
      - TC-F1.1.1-04f `AuthControllerTest#dangKyNgaySinhTuongLaiTra400`
      - TC-F1.1.1-04g `AuthServiceTest#dangKySoDienThoaiSaiDinhDangNemBusinessRuleException`
      - TC-F1.1.1-04h `AuthServiceTest#dangKyMatKhauVuotQua72ByteUtf8NemBusinessRuleException`
      - TC-F1.1.1-04i `MemberApiIntegrationTest#directRegistrationUsesTheSameDtoConstraints`
      - TC-F1.1.1-04j `features/auth/pages/RegisterPage.test.tsx › TC-F1.1.1-04j: không gửi dữ liệu khi số điện thoại hoặc mật `
      - TC-F1.1.1-04k `features/auth/api/validation.test.ts › TC-F1.1.1-04k: khớp quy tắc chữ ASCII và số của backend, vẫn`
      - TC-F1.1.1-04l `features/auth/api/validation.test.ts › TC-F1.1.1-04l: giới hạn đúng 72 byte UTF-8 thay vì đếm ký tự`
    - AC-F1.1.1-05 Hoàn tác toàn bộ giao dịch khi xảy ra lỗi giữa chừng hoặc chi nhánh mặc định ngừng hoạt động (BR-F1-09)
      - TC-F1.1.1-05a `F1RegistrationIntegrationTest#failureAfterPersistingProfileRollsBackBothUserAndMember`
      - TC-F1.1.1-05b `F1RegistrationIntegrationTest#inactiveDefaultBranchRejectsRealRegistrationAndRollsBackNewAccount`
      - TC-F1.1.1-05c `MemberApiIntegrationTest#registrationPortJoinsCallerTransactionAndRollsBackOnDuplicate`
      - TC-F1.1.1-05d `StaffBranchIntegrationTest#missingDefaultBranchIsNotFoundInsteadOfCreatingOne`
      - TC-F1.1.1-05e `StaffBranchIntegrationTest#inactiveDefaultBranchIsNotFound`
- **UC-F1.2** Đăng nhập bằng email
  - **US-F1.2.1** Đăng nhập bằng email (#118) ✅ mọi AC có TC
    - AC-F1.2.1-01 Nhập sai mật khẩu từ lần 1 đến lần 4 trả 401 thông báo chung, tăng bộ đếm và không lộ email tồn tại (BR-F1-01, BR-F1-03, BR-F1-06)
      - TC-F1.2.1-01a `AuthServiceTest#saiMatKhauLan1Den4Tra401CauChungVaTangBoDem`
      - TC-F1.2.1-01b `AuthServiceTest#khongLoEmailKhiEmailKhongTonTai`
      - TC-F1.2.1-01c `AuthServiceTest#taiKhoanDisabledNhapSaiMatKhauTra401KhongPhai403`
      - TC-F1.2.1-01d `AuthControllerTest#dangNhapSaiMatKhauTra401ProblemDetailTiengViet`
      - TC-F1.2.1-01e `AuthServiceTest#dangNhapSaiMatKhauNemUnauthorizedException`
      - TC-F1.2.1-01f `AuthServiceTest#dangNhapMatKhauVuotQua72ByteNemUnauthorizedExceptionKhongNem500`
      - TC-F1.2.1-01g `AuthServiceTest#dangNhapEmailKhongTonTaiVanChayPasswordEncoderMatchesDeChongDoanEmailQuaThoiGian`
    - AC-F1.2.1-02 Nhập sai mật khẩu lần thứ 5 liên tiếp (kể cả gửi đồng thời) đặt bộ đếm bằng 5 và khóa tạm 15 phút (BR-F1-06)
      - TC-F1.2.1-02a `AuthServiceTest#lanSaiThu5Khoa15Phut`
      - TC-F1.2.1-02b `AuthSessionConcurrencyIntegrationTest#namRequestDangNhapSaiDongThoiTangBoDemDung5VaKhoaTaiKhoan`
    - AC-F1.2.1-03 Từ chối mọi yêu cầu đăng nhập trong thời gian đang bị khóa tạm 15 phút, kể cả nhập đúng mật khẩu (BR-F1-06)
      - TC-F1.2.1-03a `AuthServiceTest#dangKhoaNhapDungMatKhauVanTra403KemThoiGianConLai`
    - AC-F1.2.1-04 Đăng nhập thành công hoặc hết thời gian khóa tạm (BR-F1-01, BR-F1-04, BR-F1-06)
      - TC-F1.2.1-04a `AuthServiceTest#hetKhoaThiDangNhapLaiDuoc`
      - TC-F1.2.1-04b `AuthServiceTest#dangNhapDungDatLaiBoDemVe0VaXoaLockedUntil`
      - TC-F1.2.1-04c `AuthServiceTest#hetKhoaRoiNhapSaiThiBoDemTinhLaiTu1`
      - TC-F1.2.1-04d `AuthControllerTest#dangNhapThanhCongTra200KemCookieVaAccessToken`
      - TC-F1.2.1-04e `AuthServiceTest#dangNhapThanhCongCapTokenVaCapNhatLastLoginAt`
      - TC-F1.2.1-04f `JwtSecurityIntegrationTest#tokenHopLeLayThongTinTaiKhoanHienTaiThanhCong`
      - TC-F1.2.1-04g `features/auth/pages/LoginPage.test.tsx › TC-F1.2.1-04g: đăng nhập bằng email đã chuẩn hóa rồi mở tran`
    - AC-F1.2.1-05 Từ chối tài khoản bị khóa hoặc ngừng hoạt động khi nhập đúng mật khẩu (BR-F1-05)
      - TC-F1.2.1-05a `AuthControllerTest#dangNhapTaiKhoanBiKhoaTra403ProblemDetailTiengViet`
      - TC-F1.2.1-05b `AuthServiceTest#dangNhapTaiKhoanBiKhoaNemForbiddenException`
    - AC-F1.2.1-06 Từ chối dữ liệu đăng nhập sai định dạng (không hỗ trợ đăng nhập bằng số điện thoại) (BR-F1-01)
      - TC-F1.2.1-06a `AuthControllerTest#dangNhapSaiDinhDangTra400KemErrors`
- **UC-F1.3** Làm mới phiên đăng nhập (Refresh Token) & Đăng xuất
  - **US-F1.3.1** Làm mới phiên và đăng xuất (#119) ✅ mọi AC có TC
    - AC-F1.3.1-01 Xoay vòng refresh token và chặn dùng lại token cũ (BR-F1-04)
      - TC-F1.3.1-01a `AuthControllerTest#lamMoiPhienThanhCongTra200KemCookieMoi`
      - TC-F1.3.1-01b `AuthServiceTest#lamMoiThanhCongXoayVongRefreshToken`
      - TC-F1.3.1-01c `AuthServiceTest#lamMoiTokenDaBiThuHoiThuHoiToanBoPhienVaNemUnauthorizedException`
      - TC-F1.3.1-01d `AuthSessionConcurrencyIntegrationTest#haiYeuCauRefreshDongThoiChiMotThanhCongVaMotNhan401`
      - TC-F1.3.1-01e `auth/AuthProvider.test.tsx › TC-F1.3.1-01e: bootstrap làm mới cookie rồi lấy user từ /me`
    - AC-F1.3.1-02 Đăng xuất thu hồi refresh token và xóa cookie (BR-F1-04)
      - TC-F1.3.1-02a `AuthControllerTest#dangXuatThanhCongTra204VaXoaCookie`
      - TC-F1.3.1-02b `AuthControllerTest#dangXuatCoJwtCungNguoiDungThuHoiVaXoaCookie`
      - TC-F1.3.1-02c `AuthControllerTest#dangXuatCoJwtHetHanVanDoiChieuChuSoHuuCookie`
      - TC-F1.3.1-02d `AuthServiceTest#dangXuatThuHoiRefreshToken`
      - TC-F1.3.1-02e `AuthServiceTest#dangXuatVoiJwtThuHoiCookieKhiCungChuSoHuu`
      - TC-F1.3.1-02f `AuthSessionConcurrencyIntegrationTest#dangXuatBangJwtHetHanCuaTaiKhoanAVanGiuPhienCuaTaiKhoanB`
      - TC-F1.3.1-02g `auth/AuthProvider.test.tsx › TC-F1.3.1-02g: logout chỉ xóa phiên sau khi server xác nhận;`
    - AC-F1.3.1-03 Từ chối khi phiên không hợp lệ và xóa cookie (BR-F1-04)
      - TC-F1.3.1-03a `AuthControllerTest#lamMoiThieuCookieTra401ProblemDetailVaXoaCookie`
      - TC-F1.3.1-03b `AuthServiceTest#lamMoiTokenDaBiThuHoiThuHoiToanBoPhienVaNemUnauthorizedException`
      - TC-F1.3.1-03c `AuthServiceTest#lamMoiTokenHetHanNemUnauthorizedException`
      - TC-F1.3.1-03d `auth/AuthProvider.test.tsx › TC-F1.3.1-03d: bootstrap không có cookie kết thúc anonymous`
    - AC-F1.3.1-04 Đồng bộ làm mới phiên và đăng xuất giữa nhiều tab trình duyệt (BR-F1-04)
      - TC-F1.3.1-04a `AuthControllerTest#dangXuatCoJwtKhacChuCookieKhongXoaCookieChung`
      - TC-F1.3.1-04b `AuthControllerTest#dangXuatCoJwtHetHanVanDoiChieuChuSoHuuCookie`
      - TC-F1.3.1-04c `AuthServiceTest#dangXuatVoiJwtKhongThuHoiCookieCuaTaiKhoanKhac`
      - TC-F1.3.1-04d `AuthSessionConcurrencyIntegrationTest#dangXuatBangJwtCuaTaiKhoanAKhongThuHoiHoacXoaCookieCuaTaiKhoanB`
      - TC-F1.3.1-04e `AuthSessionConcurrencyIntegrationTest#dangXuatBangJwtHetHanCuaTaiKhoanAVanGiuPhienCuaTaiKhoanB`
      - TC-F1.3.1-04f `auth/account-change.test.tsx › TC-F1.3.1-04f: refresh khác tài khoản đóng trang bảo vệ và đ`
- **UC-F1.4** Đổi mật khẩu
  - **US-F1.4.1** Đổi mật khẩu (#120) ✅ mọi AC có TC
    - AC-F1.4.1-01 Đổi mật khẩu thành công, thu hồi toàn bộ phiên và yêu cầu đăng nhập lại (BR-F1-03, BR-F1-04)
      - TC-F1.4.1-01a `ChangePasswordIntegrationTest#doiMatKhauThanhCongMatKhauMoiDangNhapDuocMatKhauCuKhong`
      - TC-F1.4.1-01b `ChangePasswordIntegrationTest#doiMatKhauThuHoiMoiRefreshTokenCuaNguoiDung`
      - TC-F1.4.1-01c `AuthServiceTest#doiMatKhauThanhCongCapNhatPasswordHash`
      - TC-F1.4.1-01d `AuthServiceTest#doiMatKhauThuHoiMoiPhienCuaNguoiDung`
      - TC-F1.4.1-01e `features/auth/api/auth-api.test.ts › TC-F1.4.1-01e: changePassword gọi POST /auth/change-password`
      - TC-F1.4.1-01f `features/auth/pages/ChangePasswordPage.test.tsx › TC-F1.4.1-01f: Đổi mật khẩu thành công gọi API, xóa phiên tr`
      - TC-F1.4.1-01g `auth/AuthProvider.test.tsx › TC-F1.4.1-01g: completePasswordChange phát publishSessionCha`
      - TC-F1.4.1-01h `ChangePasswordIntegrationTest#concurrentPasswordChangesAcceptOldPasswordOnlyOnce`
      - TC-F1.4.1-01i `ChangePasswordIntegrationTest#passwordChangeRevokesInFlightRefreshSuccessor`
      - TC-F1.4.1-01j `features/auth/pages/ChangePasswordPage.test.tsx › TC-F1.4.1-01j: Phản hồi đổi mật khẩu đến muộn giữ phiên mới `
      - TC-F1.4.1-01k `auth/AuthProvider.test.tsx › TC-F1.4.1-01k: giữ lượt đăng nhập mới cùng tài khoản khi tab`
    - AC-F1.4.1-02 Từ chối khi mật khẩu hiện tại sai hoặc mật khẩu mới trùng mật khẩu cũ (BR-F1-07)
      - TC-F1.4.1-02a `AuthServiceTest#doiMatKhauHienTaiSaiHoacMatKhauMoiTrungCuNemBusinessRuleException`
      - TC-F1.4.1-02b `AuthControllerTest#doiMatKhauViPhamQuyTacNghiepVuTra422`
      - TC-F1.4.1-02c `features/auth/pages/ChangePasswordPage.test.tsx › TC-F1.4.1-02c: Lỗi 422 từ API hiển thị đúng thông báo và khô`
    - AC-F1.4.1-03 Từ chối khi dữ liệu đầu vào sai định dạng hoặc mật khẩu mới không đạt chuẩn bảo mật (BR-F1-03)
      - TC-F1.4.1-03a `AuthControllerTest#doiMatKhauSaiDinhDangTra400KemErrors`
      - TC-F1.4.1-03b `features/auth/pages/ChangePasswordPage.test.tsx › TC-F1.4.1-03b: Kiểm tra quy tắc mật khẩu S1, khớp mật khẩu n`
    - AC-F1.4.1-04 Chặn truy cập khi chưa đăng nhập và mở đúng khung giao diện cho mọi vai trò đã đăng nhập (BR-F1-05)
      - TC-F1.4.1-04a `AuthControllerTest#doiMatKhauKhongCoTokenTra401`
      - TC-F1.4.1-04b `features/auth/pages/ChangePasswordPage.test.tsx › TC-F1.4.1-04b: mở /doi-mat-khau đúng layout theo vai trò và `
      - TC-F1.4.1-04c `layouts/UserMenu.test.tsx › TC-F1.4.1-04c: UserMenu có mục Đổi mật khẩu cho mọi vai trò,`
      - TC-F1.4.1-04d `layouts/UserMenu.test.tsx › TC-F1.4.1-04d: ẩn chữ của nút trên màn hẹp 360px, giữ tên nú`
      - TC-F1.4.1-04e `AuthServiceTest#doiMatKhauTaiKhoanKhongActiveNemForbiddenException`
    - AC-F1.4.1-05 Nhập sai mật khẩu hiện tại dùng chung bộ đếm khóa tạm với đăng nhập (BR-F1-06)
      - TC-F1.4.1-05a `ChangePasswordIntegrationTest#saiMatKhauHienTaiNhieuLanThiKhoaTam`
      - TC-F1.4.1-05b `ChangePasswordIntegrationTest#dangNhapSaiVaDoiMatKhauSaiDungChungBoDem`
      - TC-F1.4.1-05c `features/auth/pages/ChangePasswordPage.test.tsx › TC-F1.4.1-05c: Tài khoản đang khóa tạm (403) thì hiển thị câ`
    - AC-F1.4.1-06 Đổi mật khẩu thành công đặt lại bộ đếm sai và khóa tạm (BR-F1-04, BR-F1-06)
      - TC-F1.4.1-06a `ChangePasswordIntegrationTest#doiMatKhauThanhCongDatLaiBoDemVaXoaCookie`
      - TC-F1.4.1-06b `ChangePasswordIntegrationTest#matKhauMoiTrungKhongTangBoDem`
- **UC-F1.5** Quên mật khẩu và đặt lại mật khẩu (Sprint 2)
  - **US-F1.5.1** Quên và đặt lại mật khẩu (#121) ✅ mọi AC có TC
    - AC-F1.5.1-01 Yêu cầu quên mật khẩu cho tài khoản ACTIVE tạo token băm SHA-256 hạn 30 phút, gửi email và trả 200 câu chung (BR-F1-01, BR-F1-08)
      - TC-F1.5.1-01a `PasswordResetServiceTest#emailActiveTaoPasswordResetBamHan30PhutVaGuiEmail`
      - TC-F1.5.1-01b `AuthControllerTest#quenMatKhauCongKhaiTra200CauChung`
      - TC-F1.5.1-01c `features/auth/pages/ForgotPasswordPage.test.tsx › TC-F1.5.1-01c: nhập email ở /quen-mat-khau gửi email chuẩn h`
      - TC-F1.5.1-01d `features/auth/pages/LoginPage.test.tsx › TC-F1.5.1-01d: LoginPage có liên kết Quên mật khẩu? tới /que`
      - TC-F1.5.1-01e `features/auth/api/auth-api.test.ts › TC-F1.5.1-01e: forgotPassword và resetPassword gọi API công `
      - TC-F1.5.1-01f `PasswordResetServiceTest#phatHanhTokenTheoUserIdVaThoiHan72GioChoS236`
    - AC-F1.5.1-02 Không lộ email khi email không tồn tại, tài khoản không ACTIVE hoặc gửi email gặp lỗi (BR-F1-08)
      - TC-F1.5.1-02a `PasswordResetServiceTest#khongLoEmailKhiKhongTonTaiHoacKhongActive`
      - TC-F1.5.1-02b `PasswordResetServiceTest#guiEmailLoiVanKhongNemNgoaiLeVaKhongGhiTokenRaLog`
    - AC-F1.5.1-03 Đặt lại mật khẩu với token hợp lệ cập nhật mật khẩu, ghi used_at, mở khóa tạm và thu hồi toàn bộ refresh token (BR-F1-03, BR-F1-04, BR-F1-06, BR-F1-08)
      - TC-F1.5.1-03a `PasswordResetServiceTest#datLaiMatKhauDungTokenKhoaUserGhiUsedAtXoaKhoaTamVaThuHoiPhien`
      - TC-F1.5.1-03b `AuthControllerTest#datLaiMatKhauHopLeCongKhaiTra204`
      - TC-F1.5.1-03c `PasswordResetIntegrationTest#luongTronVenQuenVaDatLaiMatKhau`
      - TC-F1.5.1-03d `features/auth/pages/ResetPasswordPage.test.tsx › TC-F1.5.1-03d: Trang Đặt mật khẩu gửi token và mật khẩu mới `
      - TC-F1.5.1-03e `features/auth/pages/ResetPasswordPage.test.tsx › TC-F1.5.1-03e: /quen-mat-khau và /dat-lai-mat-khau là trang `
      - TC-F1.5.1-03f `PasswordResetIntegrationTest#datLaiMatKhauVoHieuHoaTatCaLienKetQuenMatKhauKhacCuaCungUser`
    - AC-F1.5.1-04 Từ chối token sai, hết hạn sau 30 phút, đã dùng (kể cả gửi đồng thời) hoặc tài khoản không ACTIVE với 422 (BR-F1-08)
      - TC-F1.5.1-04a `PasswordResetServiceTest#tokenSaiDaDungHoacHetHanTra422`
      - TC-F1.5.1-04b `AuthControllerTest#datLaiMatKhauTokenLoiTra422`
      - TC-F1.5.1-04c `PasswordResetIntegrationTest#tokenHetHanSau30PhutTra422VaEmailKhongTonTaiTra200`
      - TC-F1.5.1-04d `PasswordResetIntegrationTest#datLaiMatKhauDongThoiCungMotTokenChiMotLanThanhCong`
      - TC-F1.5.1-04e `features/auth/pages/ResetPasswordPage.test.tsx › TC-F1.5.1-04e: lỗi 422 hết hạn hoặc đã dùng hiển thị đúng câ`
    - AC-F1.5.1-05 Từ chối dữ liệu đầu vào sai định dạng, thiếu token trên URL hoặc mật khẩu mới không đạt chuẩn S1 (BR-F1-01, BR-F1-03)
      - TC-F1.5.1-05a `AuthControllerTest#quenMatKhauEmailSaiDinhDangTra400`
      - TC-F1.5.1-05b `AuthControllerTest#datLaiMatKhauSaiChuanS1Tra400`
      - TC-F1.5.1-05c `features/auth/pages/ForgotPasswordPage.test.tsx › TC-F1.5.1-05c: email sai định dạng ở trình duyệt không gọi A`
      - TC-F1.5.1-05d `features/auth/pages/ResetPasswordPage.test.tsx › TC-F1.5.1-05d: thiếu hoặc rỗng token trên URL báo lỗi ngay, `
      - TC-F1.5.1-05e `features/auth/pages/ResetPasswordPage.test.tsx › TC-F1.5.1-05e: kiểm tra chuẩn S1, hai mật khẩu không khớp kh`
    - AC-F1.5.1-06 Gửi email qua API HTTPS của Brevo khi có cấu hình khóa API và chỉ ghi log ở môi trường phát triển khi khóa rỗng (BR-F1-08)
      - TC-F1.5.1-06a `BrevoEmailSenderTest#guiEmailQuaBrevoBangRestClientKhongGoiMangThat`
      - TC-F1.5.1-06b `BrevoEmailSenderTest#khoaBrevoRongThiBeanLaLogEmailSender`
      - TC-F1.5.1-06c `BrevoEmailSenderTest#coKhoaBrevoThiBeanLaBrevoEmailSender`
- **UC-F1.6** Quản lý trạng thái tài khoản & Phân quyền truy cập API
  - **US-F1.6.1** Trạng thái tài khoản và phân quyền (#122) ✅ mọi AC có TC
    - AC-F1.6.1-01 Chưa đăng nhập hoặc token không hợp lệ bị từ chối 401 tiếng Việt (BR-F1-04, BR-F1-05)
      - TC-F1.6.1-01a `AuthServiceTest#getCurrentUserDocThongTinTuJwtVaNem401KhiClaimKhongHopLe`
      - TC-F1.6.1-01b `JwtSecurityIntegrationTest#chuaGuiTokenTra401ProblemDetailTiengViet`
      - TC-F1.6.1-01c `JwtSecurityIntegrationTest#tokenSaiChuKyTra401ProblemDetailTiengViet`
      - TC-F1.6.1-01d `JwtSecurityIntegrationTest#tokenHetHanTra401ProblemDetailTiengViet`
      - TC-F1.6.1-01e `JwtSecurityIntegrationTest#tokenThieuClaimRoleBiChanVoi401KhiGoiApi`
      - TC-F1.6.1-01f `JwtSecurityIntegrationTest#tokenCoRoleLaHoacSubKhongPhaiSoTra401ThayVi500`
      - TC-F1.6.1-01g `routes/ProtectedRoute.test.tsx › TC-F1.6.1-01g: chuyển về /login khi chưa đăng nhập`
    - AC-F1.6.1-02 Chặn API khi sai vai trò và cho phép khi đúng vai trò (BR-F1-05)
      - TC-F1.6.1-02a `AuthControllerTest#layThongTinTaiKhoanHienTaiUyQuyenChoAuthService`
      - TC-F1.6.1-02b `JwtSecurityIntegrationTest#tokenHopLeLayThongTinTaiKhoanHienTaiThanhCong`
      - TC-F1.6.1-02c `JwtSecurityIntegrationTest#goiApiKhiDuVaiTroTra200`
      - TC-F1.6.1-02d `JwtSecurityIntegrationTest#goiApiKhiKhongDuVaiTroTra403ProblemDetailTiengViet`
      - TC-F1.6.1-02e `JwtSecurityIntegrationTest#goiApiNhanVienBangVaiTroTrainerKhongDuQuyenTra403`
      - TC-F1.6.1-02f `routes/ProtectedRoute.test.tsx › TC-F1.6.1-02f: chuyển về /403 khi sai vai trò`
      - TC-F1.6.1-02g `routes/ProtectedRoute.test.tsx › TC-F1.6.1-02g: hiển thị nội dung khi đúng vai trò`
    - AC-F1.6.1-03 Nhân viên chi nhánh phải gắn với chi nhánh đang hoạt động (BR-F1-05)
      - TC-F1.6.1-03a `F1RegistrationIntegrationTest#realReceptionistJwtWithoutStaffAssignmentCannotCreateOrListMembers`
      - TC-F1.6.1-03b `StaffBranchIntegrationTest#staffBranchComesFromThatUsersAssignmentRatherThanDefaultBranch`
      - TC-F1.6.1-03c `StaffBranchIntegrationTest#userWithoutStaffProfileIsDeniedRatherThanAssignedToCn01`
      - TC-F1.6.1-03d `StaffBranchIntegrationTest#inactiveStaffIsDenied`
      - TC-F1.6.1-03e `StaffBranchIntegrationTest#activeStaffInInactiveBranchIsDenied`
      - TC-F1.6.1-03f `StaffBranchIntegrationTest#invalidOrUnknownUserIdsNeverReceiveDefaultBranch`
    - AC-F1.6.1-04 Tài khoản ngừng hoạt động mất quyền và bị thu hồi phiên ngay (BR-F1-04, BR-F1-05)
      - TC-F1.6.1-04a `AccountServiceTest#disableAccountCapNhatDisabledVaThuHoiRefreshToken`
      - TC-F1.6.1-04b `F1RegistrationIntegrationTest#disablingRevokesAllMemberSessionsAndReactivationDoesNotRestoreOldTokens`

### F2

- **UC-F2.1** Tạo hồ sơ hội viên tại quầy
  - **US-F2.1.1** Tạo hồ sơ hội viên tại quầy (#123) ✅ mọi AC có TC
    - AC-F2.1.1-01 Tạo hồ sơ mới thành công, chuẩn hóa SĐT và tự sinh mã HV (BR-F2-05, BR-F2-06, BR-F2-07)
      - TC-F2.1.1-01a `F1RegistrationIntegrationTest#realReceptionistJwtCreatesAndManagesCounterProfileInAssignedBranch`
      - TC-F2.1.1-01b `MemberApiIntegrationTest#createNormalizesAndReturnsLocationAndAudit`
      - TC-F2.1.1-01c `MemberApiIntegrationTest#createAndUpdateAcceptPastOrAbsentBirthDate`
      - TC-F2.1.1-01d `MemberApiIntegrationTest#branchManagerCanCreateReadUpdateAndSearchWithinTheirBranch`
      - TC-F2.1.1-01e `MemberServiceTest#createsWithStaffBranchAndNormalizedPhone`
    - AC-F2.1.1-02 Từ chối khi số điện thoại sai định dạng hoặc đã tồn tại (kể cả tạo đồng thời) (BR-F2-06)
      - TC-F2.1.1-02a `MemberApiIntegrationTest#createAndUpdateRejectTodayOrFutureBirthDateWithoutChanges`
      - TC-F2.1.1-02b `MemberApiIntegrationTest#invalidNamesAreRejectedByRequestValidationOnCreateAndUpdate`
      - TC-F2.1.1-02c `MemberApiIntegrationTest#invalidBodiesAndPaginationAre400AndDuplicateIs409`
      - TC-F2.1.1-02d `MemberApiIntegrationTest#incompletePhoneCannotBeSavedOnCreateOrUpdate`
      - TC-F2.1.1-02e `MemberApiIntegrationTest#concurrentRequestsCannotCreateDuplicatePhone`
      - TC-F2.1.1-02f `MemberServiceTest#duplicatePhoneDoesNotConsumeSequence`
      - TC-F2.1.1-02g `MemberServiceTest#concurrentDuplicatePhoneStillGetsFrontDeskGuidance`
      - TC-F2.1.1-02h `features/members/components/MemberFormModal.test.tsx › TC-F2.1.1-02h: hiển thị lỗi validation do backend trả về nga`
      - TC-F2.1.1-02i `features/members/components/MemberFormModal.test.tsx › TC-F2.1.1-02i: giữ form và dữ liệu đã nhập khi server từ chố`
    - AC-F2.1.1-03 Chỉ lễ tân, quản lý chi nhánh (đã gắn chi nhánh) và chủ chuỗi được tạo hồ sơ (BR-F2-10)
      - TC-F2.1.1-03a `F1RegistrationIntegrationTest#realReceptionistJwtWithoutStaffAssignmentCannotCreateOrListMembers`
      - TC-F2.1.1-03b `MemberApiIntegrationTest#validatesEndpointAndRecordPermissions`
- **UC-F2.2** Tạo tài khoản đăng nhập cho hồ sơ hội viên có sẵn
  - **US-F2.2.1** Tạo tài khoản cho hồ sơ có sẵn (#124) ✅ mọi AC có TC
    - AC-F2.2.1-01 Tạo tài khoản và gửi email đặt mật khẩu hạn 72 giờ (BR-F2-06, BR-F2-11)
      - TC-F2.2.1-01a `features/members/components/MemberFormModal.test.tsx › TC-F2.2.1-01a: tạo tài khoản thành công báo đã gửi email, tả`
      - TC-F2.2.1-01b `features/members/pages/MembersPage.test.tsx › TC-F2.2.1-01b: chỉ tạo tài khoản cho hồ sơ ACTIVE chưa có em`
      - TC-F2.2.1-01c `AccountServiceTest#createMemberAccountChuanHoaEmailVaBamMatKhauNgauNhien`
      - TC-F2.2.1-01d `MemberServiceTest#linkAccountAttachesNewUserToActiveUnlinkedMember`
      - TC-F2.2.1-01e `MemberAccountServiceTest#createAccountIssues72HourTokenAndSendsActivationEmail`
      - TC-F2.2.1-01f `MemberAccountIntegrationTest#createAccountPersistsUserLinkTokenAndSendsActivationEmail`
    - AC-F2.2.1-02 Hội viên đặt mật khẩu lần đầu rồi đăng nhập; quá 72 giờ liên kết hết hạn (BR-F2-11)
      - TC-F2.2.1-02a `MemberAccountIntegrationTest#resetPasswordWithin72HoursAndLoginSucceedsWhileExpiredReturns422`
    - AC-F2.2.1-03 Từ chối khi hồ sơ đã có tài khoản (BR-F2-11)
      - TC-F2.2.1-03a `features/members/components/MemberFormModal.test.tsx › TC-F2.2.1-03a, TC-F2.2.1-05a: hồ sơ đã có tài khoản hiện ema`
      - TC-F2.2.1-03b `features/members/components/MemberFormModal.test.tsx › TC-F2.2.1-03b, TC-F2.2.1-04a, TC-F2.2.1-05b, TC-F2.2.1-07c: `
      - TC-F2.2.1-03c `MemberServiceTest#linkAccountRejectsAlreadyLinkedMemberWith409`
      - TC-F2.2.1-03d `MemberAccountIntegrationTest#memberAlreadyHasAccountReturns409`
      - TC-F2.2.1-03e `MemberAccountIntegrationTest#concurrentCreateAccountForSameMemberCreatesSingleUser`
    - AC-F2.2.1-04 Từ chối khi email đã được sử dụng (kể cả đồng thời) (BR-F2-06, BR-F2-11)
      - TC-F2.2.1-04a `features/members/components/MemberFormModal.test.tsx › TC-F2.2.1-03b, TC-F2.2.1-04a, TC-F2.2.1-05b, TC-F2.2.1-07c: `
      - TC-F2.2.1-04b `AccountServiceTest#createMemberAccountTrungEmailTra409`
      - TC-F2.2.1-04c `MemberAccountIntegrationTest#emailAlreadyUsedByAnotherAccountReturns409`
      - TC-F2.2.1-04d `MemberAccountIntegrationTest#concurrentCreateAccountWithSameEmailRejectsSecondWith409`
    - AC-F2.2.1-05 Từ chối khi hồ sơ đang ngừng hoạt động (BR-F2-11)
      - TC-F2.2.1-05a `features/members/components/MemberFormModal.test.tsx › TC-F2.2.1-03a, TC-F2.2.1-05a: hồ sơ đã có tài khoản hiện ema`
      - TC-F2.2.1-05b `features/members/components/MemberFormModal.test.tsx › TC-F2.2.1-03b, TC-F2.2.1-04a, TC-F2.2.1-05b, TC-F2.2.1-07c: `
      - TC-F2.2.1-05c `MemberServiceTest#linkAccountRejectsInactiveMemberWith422`
      - TC-F2.2.1-05d `MemberAccountIntegrationTest#inactiveMemberReturns422`
    - AC-F2.2.1-06 Gửi email gặp lỗi vẫn giữ tài khoản và ghi log không chứa token (BR-F2-11)
      - TC-F2.2.1-06a `MemberAccountServiceTest#emailFailureDoesNotFailAccountCreationAndDoesNotLogToken`
      - TC-F2.2.1-06b `MemberAccountIntegrationTest#emailProviderFailureStillReturns200AndCommitsAccount`
    - AC-F2.2.1-07 Kiểm tra quyền theo vai trò, chi nhánh và dữ liệu đầu vào (BR-F2-10, BR-F2-11)
      - TC-F2.2.1-07a `features/members/components/MemberFormModal.test.tsx › TC-F2.2.1-07a: vai trò %s không thấy nút tạo tài khoản`
      - TC-F2.2.1-07b `features/members/components/MemberFormModal.test.tsx › TC-F2.2.1-07b: kiểm tra định dạng email ở trình duyệt trước `
      - TC-F2.2.1-07c `features/members/components/MemberFormModal.test.tsx › TC-F2.2.1-03b, TC-F2.2.1-04a, TC-F2.2.1-05b, TC-F2.2.1-07c: `
      - TC-F2.2.1-07d `MemberAccountIntegrationTest#enforcesRoleAndBranchPermissions`
      - TC-F2.2.1-07e `MemberAccountIntegrationTest#invalidEmailOrNonPositiveMemberIdReturns400`
- **UC-F2.3** Tra cứu, lọc và xem chi tiết hồ sơ hội viên
  - **US-F2.3.1** Tra cứu và xem hồ sơ hội viên (#125) ✅ mọi AC có TC
    - AC-F2.3.1-01 Tìm kiếm, lọc, phân trang trong chi nhánh mình đạt hiệu năng dưới 2 giây (BR-F2-05, BR-F2-06, BR-F2-09, BR-F2-10)
      - TC-F2.3.1-01a `F1RegistrationIntegrationTest#listGetsBatchEmailsThroughRealF1AndIncludesUnlinkedProfile`
      - TC-F2.3.1-01b `MemberApiIntegrationTest#searchScopesBothRowsAndCountAndIncludesUnlinkedProfiles`
      - TC-F2.3.1-01c `MemberApiIntegrationTest#memberCodeSearchIsExactAndIgnoresCase`
      - TC-F2.3.1-01d `MemberApiIntegrationTest#phonePrefixSearchRespectsBranchStatusSoftDeletionAndPagination`
      - TC-F2.3.1-01e `MemberApiIntegrationTest#shortNumericKeywordsWithoutMatchingPrefixReturnAnEmptyPage`
      - TC-F2.3.1-01f `MemberApiIntegrationTest#longInvalidNumericKeywordsReturnAnEmptyPage`
      - TC-F2.3.1-01g `MemberApiIntegrationTest#completePhoneSearchStillNormalizesAndMatchesExactly`
      - TC-F2.3.1-01h `MemberApiIntegrationTest#escapesNameWildcardsAndFiltersStatus`
      - TC-F2.3.1-01i `MemberApiIntegrationTest#measuresSearchOnTenThousandProfiles`
      - TC-F2.3.1-01j `features/members/pages/MembersPage.test.tsx › TC-F2.3.1-01j: đổi trang gọi API từ 0, tìm kiếm mới trở về t`
      - TC-F2.3.1-01k `features/members/pages/MembersPage.test.tsx › TC-F2.3.1-01k: áp dụng từ khóa đang nhập khi đổi trạng thái `
      - TC-F2.3.1-01l `features/members/pages/MembersPage.test.tsx › TC-F2.3.1-01l, TC-F2.4.1-01f: giữ trang khi sửa và về trang `
      - TC-F2.3.1-01m `features/members/pages/MembersPage.test.tsx › TC-F2.3.1-01m: giữ bộ lọc và lùi về trang cuối khi số hội vi`
    - AC-F2.3.1-02 Chủ chuỗi tra cứu và xem chi tiết hồ sơ mọi chi nhánh (BR-F2-10)
      - TC-F2.3.1-02a `F1RegistrationIntegrationTest#listGetsBatchEmailsThroughRealF1AndIncludesUnlinkedProfile`
      - TC-F2.3.1-02b `MemberApiIntegrationTest#searchScopesBothRowsAndCountAndIncludesUnlinkedProfiles`
    - AC-F2.3.1-03 Xem chi tiết đúng phạm vi; ngoài phạm vi hoặc đã xóa mềm trả 404 (BR-F2-09, BR-F2-10)
      - TC-F2.3.1-03a `F1RegistrationIntegrationTest#realF1RegistrationCreatesProfileAndJwtCanReadOwnF2Profile`
      - TC-F2.3.1-03b `MemberApiIntegrationTest#validatesEndpointAndRecordPermissions`
      - TC-F2.3.1-03c `MemberServiceTest#memberCannotReadSomeoneElse`
    - AC-F2.3.1-04 Huấn luyện viên chỉ xem chi tiết học viên PT của mình và không được gọi danh sách (BR-F2-10)
      - TC-F2.3.1-04a `MemberApiIntegrationTest#validatesEndpointAndRecordPermissions`
- **UC-F2.4** Cập nhật hồ sơ, Ảnh đại diện & Ngừng hoạt động hội viên
  - **US-F2.4.1** Cập nhật và ngừng hoạt động hồ sơ (#126) ✅ mọi AC có TC
    - AC-F2.4.1-01 Cập nhật thông tin hồ sơ trong chi nhánh và chuẩn hóa số điện thoại (BR-F2-06, BR-F2-10)
      - TC-F2.4.1-01a `MemberApiIntegrationTest#createAndUpdateAcceptPastOrAbsentBirthDate`
      - TC-F2.4.1-01b `MemberApiIntegrationTest#branchManagerCanCreateReadUpdateAndSearchWithinTheirBranch`
      - TC-F2.4.1-01c `MemberApiIntegrationTest#updateSamePhoneAndDisableRevokeAndActivate`
      - TC-F2.4.1-01d `MemberServiceTest#editingProfileWithoutStatusTransitionDoesNotDisableOrActivateAccount`
      - TC-F2.4.1-01e `features/members/components/MemberFormModal.test.tsx › TC-F2.4.1-01e: sửa hồ sơ gửi đầy đủ trạng thái và giữ giá tr`
      - TC-F2.4.1-01f `features/members/pages/MembersPage.test.tsx › TC-F2.3.1-01l, TC-F2.4.1-01f: giữ trang khi sửa và về trang `
    - AC-F2.4.1-02 Từ chối trùng số điện thoại, thiếu trạng thái hoặc hồ sơ ngoài phạm vi (BR-F2-06, BR-F2-10)
      - TC-F2.4.1-02a `MemberApiIntegrationTest#createAndUpdateRejectTodayOrFutureBirthDateWithoutChanges`
      - TC-F2.4.1-02b `MemberApiIntegrationTest#invalidNamesAreRejectedByRequestValidationOnCreateAndUpdate`
      - TC-F2.4.1-02c `MemberApiIntegrationTest#missingUpdateStatusIsRejectedByRequestValidation`
      - TC-F2.4.1-02d `MemberApiIntegrationTest#incompletePhoneCannotBeSavedOnCreateOrUpdate`
      - TC-F2.4.1-02e `MemberApiIntegrationTest#duplicateUpdateIs409AndUnassignedStaffCannotAccess`
      - TC-F2.4.1-02f `MemberServiceTest#outsideBranchIsNotFoundAndDoesNotModifyAccount`
    - AC-F2.4.1-03 Ngừng hoạt động hồ sơ đồng thời khóa tài khoản và thu hồi mọi phiên trong cùng giao dịch (BR-F2-08, BR-F2-09)
      - TC-F2.4.1-03a `AccountServiceTest#disableAccountCapNhatDisabledVaThuHoiRefreshToken`
      - TC-F2.4.1-03b `F1RegistrationIntegrationTest#disablingRevokesAllMemberSessionsAndReactivationDoesNotRestoreOldTokens`
      - TC-F2.4.1-03c `F1RegistrationIntegrationTest#failureAfterRealF1DisableRollsBackMemberAccountAndTokenRevocation`
      - TC-F2.4.1-03d `F1RegistrationIntegrationTest#failureAfterSavingMemberRollsBackProfileAccountAndTokenRevocation`
      - TC-F2.4.1-03e `MemberApiIntegrationTest#updateSamePhoneAndDisableRevokeAndActivate`
      - TC-F2.4.1-03f `MemberApiIntegrationTest#failedAccountOperationRollsBackMemberUserAndTokens`
      - TC-F2.4.1-03g `MemberServiceTest#failedAccountTransitionDoesNotMutateNamePhoneOrStatus`
      - TC-F2.4.1-03h `features/members/components/MemberFormModal.test.tsx › TC-F2.4.1-03h: hiện cảnh báo khi ngừng hồ sơ đang hoạt động `
    - AC-F2.4.1-04 Kích hoạt lại hồ sơ khôi phục tài khoản nhưng không khôi phục token cũ và không gỡ khóa tạm (BR-F2-08)
      - TC-F2.4.1-04a `AccountServiceTest#activateAccountIfDisabledChiMoTaiKhoanDisabledKhongMoLocked`
      - TC-F2.4.1-04b `F1RegistrationIntegrationTest#disablingRevokesAllMemberSessionsAndReactivationDoesNotRestoreOldTokens`
      - TC-F2.4.1-04c `F1RegistrationIntegrationTest#activatingMemberDoesNotUnlockCurrentlyLockedAccount`
      - TC-F2.4.1-04d `F1RegistrationIntegrationTest#failureAfterRealF1ActivationRollsBackMemberAndAccount`
      - TC-F2.4.1-04e `MemberApiIntegrationTest#updateSamePhoneAndDisableRevokeAndActivate`
    - AC-F2.4.1-05 Cập nhật trạng thái đồng thời luôn giữ hồ sơ và tài khoản khớp nhau (BR-F2-08)
      - TC-F2.4.1-05a `MemberApiIntegrationTest#concurrentUpdatesKeepMemberAndAccountStatusesConsistent`
  - **US-F2.4.2** Ảnh đại diện hội viên (#127) ✅ mọi AC có TC
    - AC-F2.4.2-01 Tải và chuẩn hóa ảnh hợp lệ (BR-F2-01, BR-F2-02)
      - TC-F2.4.2-01a `MemberAvatarIntegrationTest#validImagesAreResizedAndStored`
      - TC-F2.4.2-01b `MemberAvatarIntegrationTest#smallTransparentImagesKeepDimensions`
      - TC-F2.4.2-01c `MemberAvatarIntegrationTest#acceptsDimensionBoundary`
      - TC-F2.4.2-01d `MemberAvatarIntegrationTest#acceptsUploadSizeBoundary`
      - TC-F2.4.2-01e `features/members/components/MemberFormModal.test.tsx › TC-F2.4.2-01e: chọn ảnh JPEG/PNG hợp lệ gọi API tải lên và t`
    - AC-F2.4.2-02 Thay ảnh trên cùng bản ghi (BR-F2-03)
      - TC-F2.4.2-02a `MemberAvatarIntegrationTest#overwritesSameRow`
      - TC-F2.4.2-02b `MemberAvatarIntegrationTest#concurrentInitialUploadsAreSerialized`
      - TC-F2.4.2-02c `MemberAvatarIntegrationTest#invalidFilesDoNotReplaceExistingAvatar`
    - AC-F2.4.2-03 Từ chối file không hợp lệ (BR-F2-01)
      - TC-F2.4.2-03a `MemberAvatarIntegrationTest#invalidFilesDoNotReplaceExistingAvatar`
      - TC-F2.4.2-03b `MemberAvatarIntegrationTest#servletRejectsOversizedMultipart`
      - TC-F2.4.2-03c `features/members/components/MemberFormModal.test.tsx › TC-F2.4.2-03c: báo lỗi sớm với file sai định dạng hoặc vượt `
      - TC-F2.4.2-03d `features/members/components/MemberFormModal.test.tsx › TC-F2.4.2-03d: lỗi 400 từ API hiển thị đúng câu errors.file `
    - AC-F2.4.2-04 Xem ảnh theo quyền hồ sơ (BR-F2-04)
      - TC-F2.4.2-04a `MemberAvatarIntegrationTest#authorizedReadersReceiveStoredJpeg`
      - TC-F2.4.2-04b `MemberAvatarIntegrationTest#otherReadersCannotSeeAvatar`
    - AC-F2.4.2-05 Chỉ nhân viên có quyền sửa mới đổi ảnh (BR-F2-04)
      - TC-F2.4.2-05a `MemberAvatarIntegrationTest#ownerMayUploadAcrossBranches`
      - TC-F2.4.2-05b `MemberAvatarIntegrationTest#deniedWritersDoNotMutateAvatar`
      - TC-F2.4.2-05c `MemberAvatarIntegrationTest#inactiveAssignmentsAreDenied`
      - TC-F2.4.2-05d `features/members/components/MemberFormModal.test.tsx › TC-F2.4.2-05d: hội viên không thấy nút đổi ảnh`
    - AC-F2.4.2-06 Chưa có ảnh hoặc không có hồ sơ (BR-F2-04)
      - TC-F2.4.2-06a `MemberAvatarIntegrationTest#missingAvatarIsNotFound`
      - TC-F2.4.2-06b `MemberAvatarIntegrationTest#missingOrDeletedProfilesAreNotFound`
    - AC-F2.4.2-07 Xác thực và kiểm tra request ảnh
      - TC-F2.4.2-07a `MemberAvatarIntegrationTest#unauthenticatedRequestsAreDenied`
      - TC-F2.4.2-07b `MemberAvatarIntegrationTest#invalidIdsAreRejected`
      - TC-F2.4.2-07c `MemberAvatarIntegrationTest#missingMultipartFileIsRejected`
    - AC-F2.4.2-08 Chưa có ảnh hoặc tải ảnh lỗi thì hiện chữ cái đầu của tên trên giao diện (BR-F2-04)
      - TC-F2.4.2-08a `MemberAvatarIntegrationTest#newProfileHasNoAvatar`
      - TC-F2.4.2-08a `features/members/components/MemberAvatar.test.tsx › TC-F2.4.2-08a: hiện chữ cái đầu của tên khi hasAvatar là fal`
      - TC-F2.4.2-08b `MemberAvatarIntegrationTest#profileResponsesReflectAvatarPresence`
      - TC-F2.4.2-08b `features/members/components/MemberFormModal.test.tsx › TC-F2.4.2-08b: mở hồ sơ chưa có ảnh thì hiện chữ cái đầu và `
- **UC-F2.5** Ghi nhận và xem lịch sử chỉ số cơ thể (`body_metrics`)
  - **US-F2.5.1** Chỉ số cơ thể (#128) ✅ mọi AC có TC
    - AC-F2.5.1-01 Ghi chỉ số cơ thể thành công với ít nhất một chỉ số (BR-F2-12)
      - TC-F2.5.1-01a `BodyMetricApiIntegrationTest#receptionistRecords`
      - TC-F2.5.1-01b `BodyMetricApiIntegrationTest#trainerRecordsForStudent`
      - TC-F2.5.1-01c `features/trainer/pages/TrainerStudentsPage.test.tsx › TC-F2.5.1-01c: xem lịch sử và thêm chỉ số cơ thể, lỗi 400 dư`
    - AC-F2.5.1-02 Từ chối dữ liệu chỉ số cơ thể không hợp lệ (BR-F2-12)
      - TC-F2.5.1-02a `BodyMetricApiIntegrationTest#noMetric`
      - TC-F2.5.1-02b `BodyMetricApiIntegrationTest#futureDate`
      - TC-F2.5.1-02c `BodyMetricApiIntegrationTest#invalidInput`
    - AC-F2.5.1-03 Xem lịch sử chỉ số cơ thể sắp xếp mới nhất trước (BR-F2-12)
      - TC-F2.5.1-03a `BodyMetricApiIntegrationTest#historySorted`
    - AC-F2.5.1-04 Phân quyền ghi và xem chỉ số cơ thể theo vai trò, chi nhánh và quan hệ PT (BR-F2-10, BR-F2-12)
      - TC-F2.5.1-04a `BodyMetricApiIntegrationTest#trainerNotTeaching`
      - TC-F2.5.1-04b `BodyMetricApiIntegrationTest#staffScope`
      - TC-F2.5.1-04c `BodyMetricApiIntegrationTest#memberSeesOnlyOwn`
      - TC-F2.5.1-04d `BodyMetricApiIntegrationTest#historyScopes`

### F3

- **UC-F3.1** Xem danh mục gói tập
  - **US-F3.1.1** Xem danh mục gói (nội bộ) (#129) ✅ mọi AC có TC
    - AC-F3.1.1-01 Nhân viên chi nhánh chỉ thấy gói của chi nhánh mình và gói toàn chuỗi (BR-F3-01)
      - TC-F3.1.1-01a `PackageCatalogIntegrationTest#scopesRowsAndCountAndIgnoresClientBranch`
      - TC-F3.1.1-01b `features/packages/pages/PackagesPage.test.tsx › TC-F3.1.1-01b: chỉ hiện danh mục rỗng sau khi tải xong`
      - TC-F3.1.1-01c `features/packages/pages/PackagesPage.test.tsx › TC-F3.1.1-01c: ở khung nhìn hẹp (360px), bỏ ghim phải cột Th`
    - AC-F3.1.1-02 Lọc, sắp xếp và phân trang
      - TC-F3.1.1-02a `PackageCatalogIntegrationTest#defaultActiveAndOrderingMatchContract`
      - TC-F3.1.1-02b `PackageCatalogIntegrationTest#inactiveFilterAndEmptyResults`
      - TC-F3.1.1-02c `PackageCatalogIntegrationTest#maximumSizeAndPagePastEndAreValid`
      - TC-F3.1.1-02d `PackageControllerTest#defaultContract`
      - TC-F3.1.1-02e `features/packages/pages/PackagesPage.test.tsx › TC-F3.1.1-02e: mặc định lấy gói đang bán; chọn loại PT giữ n`
      - TC-F3.1.1-02f `features/packages/api/packages.test.ts › TC-F3.1.1-02f: gửi bộ lọc và phân trang đúng endpoint đã đặc`
    - AC-F3.1.1-03 Lễ tân chỉ xem, không có thao tác quản lý trên giao diện
      - TC-F3.1.1-03a `features/packages/pages/PackagesPage.test.tsx › TC-F3.1.1-03a, TC-F18.6.1-04c: phân biệt quyền sửa gói riêng`
    - AC-F3.1.1-04 Chủ chuỗi xem gói mọi chi nhánh
      - TC-F3.1.1-04a `PackageCatalogIntegrationTest#ownerSeesOtherBranchesWithoutStaff`
      - TC-F3.1.1-04b `PackageCatalogServiceTest#ownerDoesNotRequireStaffAssignment`
    - AC-F3.1.1-05 Từ chối người không được xem
      - TC-F3.1.1-05a `PackageCatalogIntegrationTest#inactiveOrMissingStaffIsForbidden`
      - TC-F3.1.1-05b `PackageControllerTest#rejectsDeniedRole`
      - TC-F3.1.1-05c `PackageControllerTest#missingAndInvalidBearerAreUnauthorized`
      - TC-F3.1.1-05d `PackageCatalogServiceTest#missingAssignmentNeverFallsBackToAllBranches`
    - AC-F3.1.1-06 Tham số lọc sai
      - TC-F3.1.1-06a `PackageControllerTest#rejectsInvalidQueryWithFieldErrors`
  - **US-F3.1.2** Bảng giá công khai (#130) ✅ mọi AC có TC
    - AC-F3.1.2-01 Khách xem bảng giá không cần đăng nhập (BR-F3-01)
      - TC-F3.1.2-01a `PublicPackageIntegrationTest#guestSeesActiveBranchAndGlobalPackagesInDisplayOrder`
      - TC-F3.1.2-01b `features/packages/pages/PublicPricingPage.test.tsx › TC-F3.1.2-01b: hiện giá từ server, thời hạn hoặc số buổi, qu`
      - TC-F3.1.2-01c `features/packages/pages/PublicPricingPage.test.tsx › TC-F3.1.2-01c: gọi API công khai không kèm access token và k`
      - TC-F3.1.2-01d `PublicPackageIntegrationTest#staleOrForgedTokenIsIgnoredOnPublicRead`
    - AC-F3.1.2-02 Không hiện gói ngừng bán và gói chi nhánh khác (BR-F3-01)
      - TC-F3.1.2-02a `PublicPackageIntegrationTest#hidesInactiveAndOtherBranchPackages`
    - AC-F3.1.2-03 Không lộ trường nội bộ
      - TC-F3.1.2-03a `PublicPackageIntegrationTest#exposesOnlyDisplayFields`
    - AC-F3.1.2-04 Chưa có gói đang bán
      - TC-F3.1.2-04a `PublicPackageIntegrationTest#emptyCatalogReturnsEmptyList`
      - TC-F3.1.2-04b `features/packages/pages/PublicPricingPage.test.tsx › TC-F3.1.2-04b: chưa có gói đang bán thì báo trống, không hiệ`
    - AC-F3.1.2-05 Lỗi tải bảng giá
      - TC-F3.1.2-05a `features/packages/pages/PublicPricingPage.test.tsx › TC-F3.1.2-05a: lỗi tải thì báo lỗi, không hiện giá; bấm Thử `
    - AC-F3.1.2-06 Chi nhánh mặc định ngừng hoạt động
      - TC-F3.1.2-06a `PublicPackageIntegrationTest#inactiveDefaultBranchReturnsEmptyList`
- **UC-F3.2** Thêm gói tập mới
  - **US-F3.2.1** Thêm gói tập (#131) ✅ mọi AC có TC
    - AC-F3.2.1-01 Thêm gói hợp lệ của từng loại (BR-F3-02, BR-F3-03)
      - TC-F3.2.1-01a `PackageCreateIntegrationTest#createsAllTypesWithServerBranchAuditAndReadVisibility`
      - TC-F3.2.1-01b `features/packages/components/PackageFormModal.test.tsx › TC-F3.2.1-01b: Thêm gói TIME hợp lệ gửi đúng DTO không chứa `
      - TC-F3.2.1-01c `features/packages/pages/PackagesPage.test.tsx › TC-F3.2.1-01c: Tạo gói mới từ trang danh mục đóng hộp thoại `
      - TC-F3.2.1-01d `features/packages/components/PackageFormModal.test.tsx › TC-F3.2.1-01d: Thêm gói SESSION hợp lệ gửi đúng DTO có số bu`
      - TC-F3.2.1-01e `features/packages/components/PackageFormModal.test.tsx › TC-F3.2.1-01e: Thêm gói PT hợp lệ gửi đúng DTO có số buổi và`
    - AC-F3.2.1-02 Số buổi đúng theo loại gói (BR-F3-02)
      - TC-F3.2.1-02a `PackageCreateIntegrationTest#sessionsAreRequiredAndPositive`
      - TC-F3.2.1-02b `features/packages/components/PackageFormModal.test.tsx › TC-F3.2.1-02b: Gói TIME ẩn ô số buổi và không gửi sessionCou`
    - AC-F3.2.1-03 Dữ liệu sai bị từ chối, giá trị biên được nhận
      - TC-F3.2.1-03a `PackageCreateIntegrationTest#invalidInputsReturnFieldErrorsWithoutWrites`
      - TC-F3.2.1-03b `PackageCreateIntegrationTest#missingFieldsMalformedJsonAndLengthLimitsAreRejected`
      - TC-F3.2.1-03c `PackageCreateIntegrationTest#acceptsZeroPriceAndMaximumLengthsAndIntegers`
      - TC-F3.2.1-03d `features/packages/components/PackageFormModal.test.tsx › TC-F3.2.1-03d: Kiểm tra đầu vào, cho phép giá 0 đồng và gán `
    - AC-F3.2.1-04 Không nhận trường do server quản lý
      - TC-F3.2.1-04a `PackageCreateIntegrationTest#rejectsServerManagedAndUnknownFields`
      - TC-F3.2.1-04b `PackageCreateIntegrationTest#managerSendingOtherBranchIdIsIgnoredAndUsesStaffBranch`
    - AC-F3.2.1-05 Mã gói không trùng
      - TC-F3.2.1-05a `PackageCreateIntegrationTest#duplicateInactiveGlobalCodeIsConflict`
      - TC-F3.2.1-05b `PackageCreateIntegrationTest#concurrentDuplicateCodeCreatesOneAndRollsBackOther`
      - TC-F3.2.1-05c `features/packages/components/PackageFormModal.test.tsx › TC-F3.2.1-05c: Lỗi 409 trùng mã gói hiển thị thông báo tiếng`
    - AC-F3.2.1-06 Từ chối vai trò không có quyền thêm gói
      - TC-F3.2.1-06a `PackageCreateIntegrationTest#onlyManagerCanCreate`
      - TC-F3.2.1-06b `PackageCreateIntegrationTest#missingTokenOrInactiveStaffCannotCreate`
      - TC-F3.2.1-06d `features/packages/components/PackageFormModal.test.tsx › TC-F3.2.1-06d: Lỗi 403 khi tạo gói hiển thị thông báo tiếng `
- **UC-F3.3** Sửa thông tin gói tập
  - **US-F3.3.1** Sửa thông tin gói tập (#132) ✅ mọi AC có TC
    - AC-F3.3.1-01 Sửa giá; gói đã bán không đổi (BR-F3-06)
      - TC-F3.3.1-01a `PackageUpdateIntegrationTest#priceOnlyKeepsOmittedFieldsAndAudit`
      - TC-F3.3.1-01b `PackageUpdateIntegrationTest#historyIncludingPendingPurchaseRemainsIdentical`
      - TC-F3.3.1-01c `features/packages/components/PackageFormModal.test.tsx › TC-F3.3.1-01c, TC-F3.3.1-04c: Sửa gói giữ nguyên và không gử`
    - AC-F3.3.1-02 Sửa gói chi nhánh khác hoặc gói toàn chuỗi bị từ chối 403 (BR-F3-07)
      - TC-F3.3.1-02a `PackageUpdateIntegrationTest#outsideBranchAndGlobalAre403WithoutMutation`
    - AC-F3.3.1-03 Xóa mô tả và gửi body rỗng
      - TC-F3.3.1-03a `PackageUpdateIntegrationTest#explicitNullClearsDescriptionAndEmptyBodyDoesNotChangeAudit`
      - TC-F3.3.1-03b `features/packages/components/PackageFormModal.test.tsx › TC-F3.3.1-03b: Xóa trống mô tả khi sửa gửi description là nu`
    - AC-F3.3.1-04 Không đổi mã, loại và không xóa trường bắt buộc (BR-F3-05, BR-F3-02)
      - TC-F3.3.1-04a `PackageUpdateIntegrationTest#refusesImmutableAndUnknownFields`
      - TC-F3.3.1-04b `PackageUpdateIntegrationTest#sessionsMergeWithExistingTypeAndCannotBeCleared`
      - TC-F3.3.1-04c `features/packages/components/PackageFormModal.test.tsx › TC-F3.3.1-01c, TC-F3.3.1-04c: Sửa gói giữ nguyên và không gử`
    - AC-F3.3.1-05 Dữ liệu sai thì không đổi gì
      - TC-F3.3.1-05a `PackageUpdateIntegrationTest#invalidUpdateIsAtomicAndReturnsFieldError`
      - TC-F3.3.1-05b `PackageUpdateIntegrationTest#invalidIdIsBadRequest`
      - TC-F3.3.1-05c `PackageUpdateIntegrationTest#malformedBodyIsRejected`
      - TC-F3.3.1-05d `features/packages/components/PackageFormModal.test.tsx › TC-F3.3.1-05d, TC-F3.3.1-07b: Lỗi 400 theo trường hoặc 404 k`
    - AC-F3.3.1-06 Sửa gói đã ngừng bán không làm gói bán lại
      - TC-F3.3.1-06a `PackageUpdateIntegrationTest#acceptsBoundariesAndCanEditInactiveWithoutReactivation`
      - TC-F3.3.1-06b `features/packages/pages/PackagesPage.test.tsx › TC-F3.3.1-06b: Gói ngừng bán vẫn hiện nút Sửa cho quản lý ch`
    - AC-F3.3.1-07 Gói không tồn tại
      - TC-F3.3.1-07a `PackageUpdateIntegrationTest#missingPackageIs404WithoutMutation`
      - TC-F3.3.1-07b `features/packages/components/PackageFormModal.test.tsx › TC-F3.3.1-05d, TC-F3.3.1-07b: Lỗi 400 theo trường hoặc 404 k`
    - AC-F3.3.1-08 Từ chối vai trò không có quyền sửa gói
      - TC-F3.3.1-08a `PackageUpdateIntegrationTest#deniedRolesCannotUpdate`
      - TC-F3.3.1-08b `PackageUpdateIntegrationTest#noTokenOrInactiveMissingStaffCannotUpdate`
- **UC-F3.4** Ngừng bán gói tập
  - **US-F3.4.1** Ngừng bán gói tập (#133) ✅ mọi AC có TC
    - AC-F3.4.1-01 Ngừng bán gói đang bán (BR-F3-08)
      - TC-F3.4.1-01a `PackageDeactivateIntegrationTest#deactivatesWithNoBodyOrEmptyJsonWithoutChangingOtherFields`
      - TC-F3.4.1-01b `features/packages/pages/PackagesPage.test.tsx › TC-F3.4.1-01b, TC-F3.4.1-03b: Xác nhận ngừng bán gói ACTIVE `
    - AC-F3.4.1-02 Gói đã bán vẫn dùng được (BR-F3-08)
      - TC-F3.4.1-02a `PackageDeactivateIntegrationTest#preservesAllHistoricalRows`
    - AC-F3.4.1-03 Gói ngừng bán không bán mới được nhưng vẫn tra cứu được (BR-F3-09)
      - TC-F3.4.1-03a `PackageCatalogIntegrationTest#inactiveFilterAndEmptyResults`
      - TC-F3.4.1-03b `features/packages/pages/PackagesPage.test.tsx › TC-F3.4.1-01b, TC-F3.4.1-03b: Xác nhận ngừng bán gói ACTIVE `
    - AC-F3.4.1-04 Ngừng bán lần nữa bị từ chối
      - TC-F3.4.1-04a `PackageDeactivateIntegrationTest#repeatIs422WithoutFurtherAuditChange`
      - TC-F3.4.1-04b `PackageDeactivateIntegrationTest#simultaneousDeactivationHasOneSuccessAndOne422`
      - TC-F3.4.1-04c `features/packages/pages/PackagesPage.test.tsx › TC-F3.4.1-04c, TC-F3.4.1-06h: Lỗi 422, 403, 404 khi ngừng bá`
    - AC-F3.4.1-05 Sửa cùng lúc không làm gói bán lại
      - TC-F3.4.1-05a `PackageDeactivateIntegrationTest#concurrentEditCannotReactivatePackage`
    - AC-F3.4.1-06 Từ chối gói ngoài chi nhánh, gói không tồn tại và vai trò không có quyền (BR-F3-07)
      - TC-F3.4.1-06a `PackageDeactivateIntegrationTest#outsideBranchAndGlobalAre403EvenIfAlreadyInactive`
      - TC-F3.4.1-06b `PackageDeactivateIntegrationTest#deniedRolesCannotDeactivate`
      - TC-F3.4.1-06c `PackageDeactivateIntegrationTest#invalidIdIs400`
      - TC-F3.4.1-06d `PackageDeactivateIntegrationTest#missingAndBadTokenAre401`
      - TC-F3.4.1-06e `PackageDeactivateIntegrationTest#inactiveAndMissingStaffAre403`
      - TC-F3.4.1-06f `PackageDeactivateIntegrationTest#missingPackageIs404WithEmptyJsonBodyWithoutMutation`
      - TC-F3.4.1-06h `features/packages/pages/PackagesPage.test.tsx › TC-F3.4.1-04c, TC-F3.4.1-06h: Lỗi 422, 403, 404 khi ngừng bá`
- **UC-F3.5** Bán gói tập tại quầy (đăng ký mới / gia hạn)
  - **US-F3.5.1** Bán và gia hạn gói tại quầy (#134) ✅ mọi AC có TC
    - AC-F3.5.1-01 Bán gói tạo hóa đơn chờ và gói chờ, giá lấy ở server (BR-F3-04, BR-F3-13)
      - TC-F3.5.1-01a `InvoiceSaleIntegrationTest#sellCreatesPendingInvoiceAndMembershipWithServerPrice`
      - TC-F3.5.1-01b `InvoiceSaleIntegrationTest#sessionPackageCopiesSessionCount`
      - TC-F3.5.1-01c `InvoiceSaleIntegrationTest#membershipFailureRollsBackEntireSale`
      - TC-F3.5.1-01d `features/packages/api/package-sales.test.ts › TC-F3.5.1-01d: livePackageSalesApi gọi đúng GET /memberships`
      - TC-F3.5.1-01e `features/packages/pages/SellPackagePage.test.tsx › TC-F3.5.1-01e: Chọn hội viên và gói, chỉ gửi memberId và ite`
    - AC-F3.5.1-02 Gói chỉ hiệu lực sau khi hóa đơn PAID; ngày hết hạn tính đúng (BR-F3-12)
      - TC-F3.5.1-02a `MembershipListIntegrationTest#pendingSaleIsNotUsableBeforePayment`
      - TC-F3.5.1-02b `InvoicePaymentIntegrationTest#payActivatesWithDatesRecomputedAtPaymentTime`
    - AC-F3.5.1-03 Gia hạn khi gói cũ còn hiệu lực (BR-F3-11)
      - TC-F3.5.1-03a `InvoiceSaleIntegrationTest#renewalStartsDayAfterOldTimePackage`
      - TC-F3.5.1-03b `MembershipServiceTest#newOrTimeRenewal`
      - TC-F3.5.1-03c `InvoicePaymentIntegrationTest#payRenewalAfterActiveTimePackageIsUpcoming`
      - TC-F3.5.1-03c `MembershipServiceTest#ptRenewalWithSessionsLeft`
      - TC-F3.5.1-03d `features/packages/pages/SellPackagePage.test.tsx › TC-F3.5.1-03d: Hội viên có gói TIME ACTIVE cùng phạm vi thì `
    - AC-F3.5.1-04 Gia hạn khi gói SESSION cũ đã hết buổi (BR-F3-11)
      - TC-F3.5.1-04a `InvoiceSaleIntegrationTest#renewalAfterEmptySessionPackageStartsTomorrow`
      - TC-F3.5.1-04b `InvoiceSaleIntegrationTest#renewalAfterSessionPackageWithSessionsLeftStartsAfterEndDate`
      - TC-F3.5.1-04c `MembershipServiceTest#sessionRenewal`
      - TC-F3.5.1-04d `InvoicePaymentIntegrationTest#payRenewalAfterEmptySessionPackageStartsTomorrow`
      - TC-F3.5.1-04d `MembershipServiceTest#emptyPtDoesNotUseSessionTomorrowRule`
      - TC-F3.5.1-04e `features/packages/pages/SellPackagePage.test.tsx › TC-F3.5.1-04e: Hội viên có gói SESSION đã hết buổi hiển thị `
    - AC-F3.5.1-05 Giữ đồng thời nhiều loại gói (BR-F3-10)
      - TC-F3.5.1-05a `InvoiceSaleIntegrationTest#differentPackageTypesKeepExistingMembershipIntact`
      - TC-F3.5.1-05b `InvoicePaymentIntegrationTest#payPtWhileHoldingTimeActivatesPt`
    - AC-F3.5.1-06 Chỉ một gói chờ cho mỗi loại (BR-F3-11)
      - TC-F3.5.1-06a `InvoiceSaleIntegrationTest#secondWaitingPackageOfSameTypeIsRejected`
      - TC-F3.5.1-06b `InvoiceSaleIntegrationTest#pendingWithoutActiveAlsoBlocks`
      - TC-F3.5.1-06c `InvoiceSaleIntegrationTest#waitingPackageOfOtherTypeDoesNotBlock`
      - TC-F3.5.1-06d `features/packages/pages/SellPackagePage.test.tsx › TC-F3.5.1-06d: chặn lập hóa đơn khi đã có gói %s cùng phạm v`
    - AC-F3.5.1-07 Hai lễ tân bán cùng lúc cho một hội viên
      - TC-F3.5.1-07a `InvoiceSaleConcurrencyIntegrationTest#twoReceptionistsSellingAtOnceCreateExactlyOne`
    - AC-F3.5.1-08 Hội viên hoặc gói không hợp lệ (BR-F3-09)
      - TC-F3.5.1-08a `InvoiceSaleIntegrationTest#inactiveMemberIsRejected`
      - TC-F3.5.1-08b `InvoiceSaleIntegrationTest#inactivePackageIsRejected`
      - TC-F3.5.1-08c `InvoiceSaleIntegrationTest#otherBranchPackageIsRejected`
      - TC-F3.5.1-08d `InvoiceSaleIntegrationTest#unknownMemberOrPackageIsNotFound`
      - TC-F3.5.1-08e `InvoiceSaleIntegrationTest#memberOfOtherBranchIsHidden`
      - TC-F3.5.1-08f `InvoiceSaleConcurrencyIntegrationTest#saleWaitsForCatalogChangeAndReadsCommittedValues`
      - TC-F3.5.1-08g `features/packages/pages/SellPackagePage.test.tsx › TC-F3.5.1-08g: Lỗi 422 hoặc 404 khi hội viên ngừng hoạt động`
    - AC-F3.5.1-09 Hóa đơn tại quầy không tự hủy (BR-F3-14)
      - TC-F3.5.1-09a `PendingInvoiceExpiryIntegrationTest#counterInvoiceIsNeverAutoCancelled`
    - AC-F3.5.1-10 Tự kích hoạt gói nối tiếp đúng ngày (BR-F3-11)
      - TC-F3.5.1-10a `MembershipLifecycleIntegrationTest#expiresOldBeforeActivatingNext`
      - TC-F3.5.1-10b `MembershipLifecycleIntegrationTest#lastDeductionTodayRetainsAccess`
      - TC-F3.5.1-10c `MembershipLifecycleIntegrationTest#zeroSessionsFromYesterdayExpire`
      - TC-F3.5.1-10d `MembershipLifecycleIntegrationTest#repeatedRunDoesNotMutateAgain`
      - TC-F3.5.1-10e `MembershipLifecycleIntegrationTest#catchesUpAfterSeveralMissedDays`
      - TC-F3.5.1-10f `MembershipLifecycleIntegrationTest#endDateIsInclusive`
      - TC-F3.5.1-10g `MembershipLifecycleIntegrationTest#ignoresOtherStates`
      - TC-F3.5.1-10h `MembershipLifecycleIntegrationTest#frozenBlocksWithoutChangingWaitingPackage`
      - TC-F3.5.1-10i `MembershipLifecycleIntegrationTest#chainAndBranchAreIndependentGroups`
      - TC-F3.5.1-10j `MembershipLifecycleIntegrationTest#expiredPtKeepsRemainingSessions`
      - TC-F3.5.1-10k `MembershipLifecycleIntegrationTest#activationFailureRollsBackExpiration`
      - TC-F3.5.1-10l `MembershipLifecycleJobTest#annotations`
      - TC-F3.5.1-10m `MembershipLifecycleJobTest#passesVietnamDate`
      - TC-F3.5.1-10n `MembershipLifecycleJobTest#catchUpGoesThroughScheduler`
      - TC-F3.5.1-10o `MembershipLifecycleJobTest#retriesEveryFiveMinutesUntilSuccess`
      - TC-F3.5.1-10p `MembershipLifecycleJobTest#stopsRetryingOnNewDay`
    - AC-F3.5.1-11 Dữ liệu sai và vai trò khác bị từ chối
      - TC-F3.5.1-11a `InvoiceSaleIntegrationTest#invalidBodyIsBadRequest`
      - TC-F3.5.1-11b `InvoiceSaleIntegrationTest#otherRolesAreForbidden`
      - TC-F3.5.1-11c `InvoiceSaleIntegrationTest#missingTokenIsUnauthorized`
      - TC-F3.5.1-11d `InvoiceSaleIntegrationTest#missingFieldsAreNamed`
    - AC-F3.5.1-12 Xem gói đang giữ và ngày gia hạn dự kiến (BR-F3-11)
      - TC-F3.5.1-12a `MembershipListIntegrationTest#listsHeldMembershipsWithRenewalStartDate`
      - TC-F3.5.1-12b `MembershipListIntegrationTest#renewalStartDateMatchesSale`
      - TC-F3.5.1-12c `MembershipListIntegrationTest#scopeAndRoles`
      - TC-F3.5.1-12d `MembershipListIntegrationTest#invalidMemberIdIsRejected`
      - TC-F3.5.1-12e `MembershipServiceTest#neverBeforeToday`
    - AC-F3.5.1-13 Mã hóa đơn tự sinh và duy nhất
      - TC-F3.5.1-13a `InvoiceSaleIntegrationTest#invoiceCodesAreSequential`
      - TC-F3.5.1-13b `InvoiceCodeMigrationIntegrationTest#upgradesExistingDatabaseWithoutChangingInvoiceHistory`

### F4

- **UC-F4.1** Tra cứu hội viên và đối chiếu thông tin/ảnh tại quầy
  - **US-F4.1.1** Tra cứu và đối chiếu ảnh tại quầy (#135) ✅ mọi AC có TC
    - AC-F4.1.1-01 Tìm theo mã hội viên hoặc số điện thoại (BR-F4.6)
      - TC-F4.1.1-01a `CheckinApiIntegrationTest#searchByCode`
      - TC-F4.1.1-01b `CheckinApiIntegrationTest#searchNormalizesKeyword`
    - AC-F4.1.1-02 Hiển thị ảnh đại diện và thông tin lớp học sắp diễn ra
      - TC-F4.1.1-02a `CheckinApiIntegrationTest#searchShowsAvatarPresenceAndUpcomingClass`
      - TC-F4.1.1-02b `features/checkins/pages/CheckinPage.test.tsx › TC-F4.1.1-02b: KB1 – tìm hội viên hiện ảnh lớn khi hasAvatar`
      - TC-F4.1.1-02c `features/checkins/pages/CheckinPage.test.tsx › TC-F4.1.1-02c: KB1 – không gọi tải ảnh khi hasAvatar=false`
    - AC-F4.1.1-03 Từ khóa tìm kiếm sai định dạng
      - TC-F4.1.1-03a `CheckinApiIntegrationTest#searchRejectsBadKeyword`
      - TC-F4.1.1-03b `features/checkins/pages/CheckinPage.test.tsx › TC-F4.1.1-03b, TC-F4.1.1-04b: E1-E2 – hiển thị đúng câu lỗi `
    - AC-F4.1.1-04 Không tìm thấy hội viên hoặc hội viên thuộc chi nhánh khác
      - TC-F4.1.1-04a `CheckinApiIntegrationTest#searchNotFoundOrOtherBranch`
      - TC-F4.1.1-04b `features/checkins/pages/CheckinPage.test.tsx › TC-F4.1.1-03b, TC-F4.1.1-04b: E1-E2 – hiển thị đúng câu lỗi `
    - AC-F4.1.1-05 Hồ sơ hội viên ngừng hoạt động
      - TC-F4.1.1-05a `CheckinApiIntegrationTest#searchInactiveMember`
      - TC-F4.1.1-05b `features/checkins/pages/CheckinPage.test.tsx › TC-F4.1.1-05b: E3 – hồ sơ ngừng hoạt động hiện cảnh báo đỏ v`
    - AC-F4.1.1-06 Phân quyền truy cập chức năng tra cứu (BR-F4.6)
      - TC-F4.1.1-06a `CheckinApiIntegrationTest#onlyCounterStaff`
      - TC-F4.1.1-06b `CheckinApiIntegrationTest#staffWithoutBranchGetsSpecificForbiddenMessage`
      - TC-F4.1.1-06b `features/checkins/pages/CheckinPage.test.tsx › TC-F4.1.1-06b: S3 – route /checkins và menu Check-in (F4) ch`
- **UC-F4.2** Thực hiện check-in thủ công tại quầy
  - **US-F4.2.1** Check-in thủ công tại quầy (#136) ✅ mọi AC có TC
    - AC-F4.2.1-01 Check-in thành công với gói TIME (BR-F4.1, BR-F4.6)
      - TC-F4.2.1-01a `CheckinApiIntegrationTest#kb1Time`
      - TC-F4.2.1-01b `features/checkins/pages/CheckinPage.test.tsx › TC-F4.2.1-01b: KB1 – check-in thành công hiện thông báo xanh`
    - AC-F4.2.1-02 Xác định ngày check-in theo múi giờ Việt Nam (BR-F4.3)
      - TC-F4.2.1-02a `CheckinApiIntegrationTest#checkinDateIsVietnamDate`
    - AC-F4.2.1-03 Gói SESSION trừ đúng một buổi mỗi ngày dương lịch (BR-F4.3)
      - TC-F4.2.1-03a `CheckinApiIntegrationTest#kb2SessionFirst`
      - TC-F4.2.1-03b `CheckinApiIntegrationTest#kb3SessionSecond`
    - AC-F4.2.1-04 Ưu tiên gói TIME khi hội viên có cả TIME và SESSION (BR-F4.2)
      - TC-F4.2.1-04a `CheckinApiIntegrationTest#kb5TimeBeatsSession`
    - AC-F4.2.1-05 Buổi tập cuối của gói SESSION vẫn được tập không giới hạn hết ngày (BR-F4.3)
      - TC-F4.2.1-05a `CheckinApiIntegrationTest#kb6LastSessionThenReturn`
    - AC-F4.2.1-06 Trừ buổi cuối kéo gói gia hạn UPCOMING về ngày mai (BR-F4.7)
      - TC-F4.2.1-06a `CheckinApiIntegrationTest#kb8PullUpcoming`
      - TC-F4.2.1-06b `CheckinApiIntegrationTest#br47NoPullWhenNotZeroOrAlreadyTomorrow`
    - AC-F4.2.1-07 Check-in bằng gói PT đúng ngày có buổi tập hẹn trước (BR-F4.8)
      - TC-F4.2.1-07a `CheckinApiIntegrationTest#kb4PtOnlyNoSession`
      - TC-F4.2.1-07b `CheckinApiIntegrationTest#kb4bPtWithSessionToday`
      - TC-F4.2.1-07c `features/checkins/pages/CheckinPage.test.tsx › TC-F4.2.1-07c: E1-E5 – lỗi 422 hiển thị đúng nguyên văn câu `
    - AC-F4.2.1-08 Ràng buộc biên của quy tắc check-in gói PT (BR-F4.8)
      - TC-F4.2.1-08a `CheckinApiIntegrationTest#br48PtSessionMustBeBookedTodayHere`
      - TC-F4.2.1-08b `CheckinApiIntegrationTest#br48UsesVietnamDay`
      - TC-F4.2.1-08c `CheckinApiIntegrationTest#br48TimeBeatsPt`
      - TC-F4.2.1-08d `CheckinApiIntegrationTest#br48OnlyTheSessionsOwnPtPackage`
    - AC-F4.2.1-09 Phạm vi hiệu lực của gói toàn chuỗi và gói riêng chi nhánh (BR-F4.1)
      - TC-F4.2.1-09a `CheckinApiIntegrationTest#branchScope`
    - AC-F4.2.1-10 Từ chối khi không có gói tập nào hợp lệ
      - TC-F4.2.1-10a `CheckinApiIntegrationTest#e2NoActivePackage`
    - AC-F4.2.1-11 Từ chối khi gói SESSION hết buổi và hôm nay chưa trừ buổi
      - TC-F4.2.1-11a `CheckinApiIntegrationTest#e4NoSessionsLeft`
    - AC-F4.2.1-12 Từ chối khi gói tập đang bảo lưu
      - TC-F4.2.1-12a `CheckinApiIntegrationTest#e5Frozen`
    - AC-F4.2.1-13 Thứ tự ưu tiên thông báo lỗi khi có nhiều lý do vi phạm
      - TC-F4.2.1-13a `CheckinApiIntegrationTest#zeroSessionFallsBackToPtSession`
      - TC-F4.2.1-13b `CheckinApiIntegrationTest#frozenBeatsUsedUp`
    - AC-F4.2.1-14 Xử lý khi hội viên có nhiều gói SESSION cùng dùng được
      - TC-F4.2.1-14a `CheckinApiIntegrationTest#twoSessionPackagesDeductOncePerDay`
    - AC-F4.2.1-15 Từ chối khi hồ sơ hội viên INACTIVE hoặc ngoài phạm vi
      - TC-F4.2.1-15a `CheckinApiIntegrationTest#e7InactiveAndScope`
    - AC-F4.2.1-16 Kiểm tra giờ mở cửa phòng tập (BR-F4.4)
      - TC-F4.2.1-16a `CheckinApiIntegrationTest#e1OpeningHoursBoundaries`
      - TC-F4.2.1-16b `CheckinApiIntegrationTest#e1OddOpeningHours`
    - AC-F4.2.1-17 Xử lý cạnh tranh khi hai lễ tân cùng check-in một hội viên
      - TC-F4.2.1-17a `CheckinConcurrencyIntegrationTest#kb7SecondReceptionistGets409Immediately`
      - TC-F4.2.1-17b `CheckinConcurrencyIntegrationTest#e6UniqueIndexConflictThenRetry`
      - TC-F4.2.1-17c `features/checkins/pages/CheckinPage.test.tsx › TC-F4.2.1-17c: KB7 – lỗi 409 hiện nút Thử lại và bấm lại gọi`
    - AC-F4.2.1-18 Kiểm tra tính hợp lệ của dữ liệu đầu vào và nhân viên thao tác
      - TC-F4.2.1-18a `CheckinApiIntegrationTest#validation`
      - TC-F4.2.1-18b `CheckinConcurrencyIntegrationTest#ownerWithoutBranchIsDenied`
- **UC-F4.3** Tự động đánh dấu có mặt lớp học nhóm khi check-in
  - **US-F4.3.1** Tự đánh dấu đến lớp khi check-in (#137) ✅ mọi AC có TC
    - AC-F4.3.1-01 Ghi nhận thời điểm đến lớp trong khung giờ quy định
      - TC-F4.3.1-01a `CheckinApiIntegrationTest#arrivedAtWindowEdges`
    - AC-F4.3.1-02 Không ghi nhận thời điểm đến khi ngoài khung giờ hoặc sai chi nhánh
      - TC-F4.3.1-02a `CheckinApiIntegrationTest#arrivedAtOutsideWindow`
    - AC-F4.3.1-03 Chỗ đặt lớp đã điểm danh hoặc kết thúc giữ nguyên trạng thái
      - TC-F4.3.1-03a `CheckinApiIntegrationTest#arrivedAtNeverTouchesMarkedBookings`
    - AC-F4.3.1-04 Không ghi đè và không ghi nhận khi lượt check-in thất bại
      - TC-F4.3.1-04a `CheckinApiIntegrationTest#arrivedAtKeepsFirstAndNeedsSuccess`
- **UC-F4.4** Ghi nhận check-out cho hội viên
  - **US-F4.4.1** Check-out cho hội viên (#138) ✅ mọi AC có TC
    - AC-F4.4.1-01 Check-out thành công cho lượt tập đang diễn ra
      - TC-F4.4.1-01a `CheckinCheckoutHistoryIntegrationTest#checkoutSuccessAndManagerAllowed`
      - TC-F4.4.1-01b `features/checkins/pages/CheckinPage.test.tsx › TC-F4.4.1-01b: KB1 – danh sách đang tập hôm nay gọi check-ou`
    - AC-F4.4.1-02 Xử lý trường hợp hội viên có nhiều lượt check-in mở trong ngày
      - TC-F4.4.1-02a `CheckinCheckoutHistoryIntegrationTest#checkoutClosesOnlyTargetedOpenCheckin`
    - AC-F4.4.1-03 Từ chối khi không tìm thấy lượt tập đang mở hoặc khác chi nhánh
      - TC-F4.4.1-03a `CheckinCheckoutHistoryIntegrationTest#checkoutTwiceOtherBranchOrNotFoundIs404`
      - TC-F4.4.1-03b `features/checkins/pages/CheckinPage.test.tsx › TC-F4.4.1-03b: E1 (M3-L1) – check-out 404 vì lượt đã được ta`
    - AC-F4.4.1-04 Xử lý xung đột đồng thời khi hai nhân viên cùng check-out một lượt
      - TC-F4.4.1-04a `CheckinCheckoutConcurrencyIntegrationTest#twoReceptionistsCheckoutSameRowAtOnce`
      - TC-F4.4.1-04b `CheckinCheckoutConcurrencyIntegrationTest#rowLockPreventsOverwritingCheckout`
    - AC-F4.4.1-05 Phân quyền truy cập chức năng check-out
      - TC-F4.4.1-05a `CheckinCheckoutHistoryIntegrationTest#checkoutRoleAndValidation`
- **UC-F4.5** Xem lịch sử lượt check-in theo ngày tại quầy
  - **US-F4.5.1** Xem lịch sử check-in trong ngày (#139) ✅ mọi AC có TC
    - AC-F4.5.1-01 Mặc định hiển thị danh sách trong ngày hiện tại theo giờ Việt Nam (BR-F4.3)
      - TC-F4.5.1-01a `CheckinCheckoutHistoryIntegrationTest#historyDefaultTodayVietnamDateBoundaries`
    - AC-F4.5.1-02 Đầy đủ thông tin chi tiết của từng lượt check-in
      - TC-F4.5.1-02a `CheckinCheckoutHistoryIntegrationTest#historyFieldsAndHasAvatar`
    - AC-F4.5.1-03 Lọc trạng thái, phương thức và tìm kiếm theo tên hoặc mã hội viên
      - TC-F4.5.1-03a `CheckinCheckoutHistoryIntegrationTest#historyFilterByStatus`
      - TC-F4.5.1-03b `CheckinCheckoutHistoryIntegrationTest#historyFilterByMethodAndKeyword`
      - TC-F4.5.1-03c `CheckinCheckoutHistoryIntegrationTest#historyPagination`
      - TC-F4.5.1-03d `features/checkins/pages/CheckinPage.test.tsx › TC-F4.5.1-03d: KB1 – tab lịch sử lọc theo ngày, trạng thái, `
    - AC-F4.5.1-04 Phân quyền và phạm vi dữ liệu theo chi nhánh
      - TC-F4.5.1-04a `CheckinCheckoutHistoryIntegrationTest#historyBranchIsolationRoleAndValidation`

### F5

- **UC-F5.1** Sinh mã VietQR và xem chi tiết thanh toán hóa đơn
  - **US-F5.1.1** Mã VietQR cho hóa đơn (#140) ✅ mọi AC có TC
    - AC-F5.1.1-01 Sinh VietQR cho hóa đơn chờ bằng số tiền server (BR-F5-01, BR-F5-02)
      - TC-F5.1.1-01a `InvoiceDocumentIntegrationTest#vietQrForPendingInvoiceUsesServerTotalAndEncodesParams`
      - TC-F5.1.1-01b `features/invoices/api/invoices.test.ts › TC-F5.1.1-01b: vietqr gọi GET /invoices/{id}/vietqr`
      - TC-F5.1.1-01c `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.1.1-01c: chọn chuyển khoản gọi VietQR, hiện ảnh QR và `
      - TC-F5.1.1-01d `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.1.1-01d: ảnh QR lỗi vẫn giữ thông tin chuyển khoản và `
      - TC-F5.1.1-01e `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.1.1-01e: phản hồi QR cũ không ghi đè yêu cầu tải QR mớ`
      - TC-F5.1.1-01f `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.1.1-01f: thiếu Clipboard API không được báo sao chép t`
      - TC-F5.1.1-01g `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.1.1-01g: tải lại hóa đơn khi tổng đổi sẽ ẩn QR cũ và c`
    - AC-F5.1.1-02 Chỉ sinh VietQR khi hóa đơn PENDING
      - TC-F5.1.1-02a `InvoiceDocumentIntegrationTest#vietQrForNonPendingInvoiceIs422`
    - AC-F5.1.1-03 Cấu hình ngân hàng ưu tiên theo chi nhánh
      - TC-F5.1.1-03a `InvoiceDocumentIntegrationTest#vietQrBranchBankConfigOverridesChainConfig`
      - TC-F5.1.1-03b `InvoiceDocumentIntegrationTest#vietQrFallsBackForEachMissingBranchKey`
    - AC-F5.1.1-04 Từ chối chưa đăng nhập và sai vai trò
      - TC-F5.1.1-04a `InvoiceDocumentIntegrationTest#vietQrSecurityAndScope`
    - AC-F5.1.1-05 Hóa đơn ngoài chi nhánh được giấu như không tồn tại
      - TC-F5.1.1-05a `InvoiceDocumentIntegrationTest#vietQrSecurityAndScope`
    - AC-F5.1.1-06 Thiếu cấu hình ngân hàng không sinh VietQR
      - TC-F5.1.1-06a `InvoiceDocumentIntegrationTest#vietQrMissingBankConfigIs422`
      - TC-F5.1.1-06b `InvoiceDocumentIntegrationTest#blankBranchBankConfigIs422`
      - TC-F5.1.1-06c `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.1.1-06c: lỗi 422 khi tải VietQR hiện đúng câu detail c`
    - AC-F5.1.1-07 ID VietQR không hợp lệ
      - TC-F5.1.1-07a `InvoiceDocumentIntegrationTest#walkInPaidInvoicePdfAndInvalidId`
      - TC-F5.1.1-07b `InvoiceDocumentIntegrationTest#invalidDocumentIdsReturnFieldErrors`
    - AC-F5.1.1-08 Không sinh VietQR cho hóa đơn cổng hội viên quá hạn (BR-F5-07)
      - TC-F5.1.1-08a `InvoiceExpiryIntegrationTest#paymentAndVietQrRespectPortalDeadline`
      - TC-F5.1.1-08b `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.1.1-08b: hóa đơn portal quá hạn hiện lỗi VietQR và khô`
    - AC-F5.1.1-09 Không sinh VietQR cho hóa đơn 0 đồng (BR-F5-01)
      - TC-F5.1.1-09a `InvoiceDocumentIntegrationTest#vietQrForZeroTotalInvoiceIs422`
- **UC-F5.2** Ghi nhận thanh toán tại quầy và kích hoạt dịch vụ
  - **US-F5.2.1** Ghi nhận thanh toán, kích hoạt gói (#141) ✅ mọi AC có TC
    - AC-F5.2.1-01 Thu tiền mặt kích hoạt gói mới đúng ngày và giữ thời hạn đã chốt (BR-F5-03, BR-F5-04, BR-F3-06)
      - TC-F5.2.1-01a `InvoicePaymentIntegrationTest#payActivatesWithDatesRecomputedAtPaymentTime`
      - TC-F5.2.1-01b `InvoicePaymentIntegrationTest#payPtWhileHoldingTimeActivatesPt`
      - TC-F5.2.1-01c `InvoicePaymentIntegrationTest#paysPortalInvoiceAtCounter`
      - TC-F5.2.1-01d `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.2.1-01d: xác nhận thu tiền mặt gửi method CASH và khôn`
      - TC-F5.2.1-01e `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.2.1-01e: hiển thị ACTIVE từ server sau thu tiền`
      - TC-F5.2.1-01f `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.2.1-01f: hóa đơn nguồn %s vẫn thu được tại quầy`
    - AC-F5.2.1-02 Thu chuyển khoản cho gia hạn nối tiếp (BR-F5-04, BR-F3-11)
      - TC-F5.2.1-02a `InvoicePaymentIntegrationTest#payRenewalAfterActiveTimePackageIsUpcoming`
      - TC-F5.2.1-02b `InvoicePaymentIntegrationTest#payRenewalAfterFrozenPackageIsUpcoming`
      - TC-F5.2.1-02c `InvoicePaymentIntegrationTest#payRenewalAfterEmptySessionPackageStartsTomorrow`
      - TC-F5.2.1-02d `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.2.1-02d: hiển thị trạng thái UPCOMING và ngày hiệu lực`
    - AC-F5.2.1-03 Hóa đơn 0 đồng vẫn ghi phiếu thu và kích hoạt gói (BR-F5-04)
      - TC-F5.2.1-03a `InvoicePaymentIntegrationTest#zeroTotalInvoiceActivatesWithZeroPaymentRow`
      - TC-F5.2.1-03b `PaymentAmountMigrationIntegrationTest#upgradesExistingPaymentsWithoutChangingHistory`
      - TC-F5.2.1-03c `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.2.1-03c: cho phép xác nhận hóa đơn 0 đồng và hiển thị `
    - AC-F5.2.1-04 Chỉ Lễ tân và Quản lý chi nhánh được xác nhận thu (BR-F5-03)
      - TC-F5.2.1-04a `InvoicePaymentIntegrationTest#branchManagerCanPay`
      - TC-F5.2.1-04b `InvoicePaymentIntegrationTest#otherRolesAreForbidden`
      - TC-F5.2.1-04c `InvoicePaymentIntegrationTest#noTokenIs401`
      - TC-F5.2.1-04d `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.2.1-04d: %s không thấy chức năng thu tiền hoặc VietQR`
    - AC-F5.2.1-05 Dữ liệu thu tiền sai không làm thay đổi hóa đơn
      - TC-F5.2.1-05a `InvoicePaymentIntegrationTest#invalidMethodIs400`
      - TC-F5.2.1-05b `InvoicePaymentIntegrationTest#tooLongTransactionRefIs400`
      - TC-F5.2.1-05c `InvoicePaymentIntegrationTest#invalidPaymentIdIs400`
      - TC-F5.2.1-05d `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.2.1-05d: lỗi transactionRef 400 được hiển thị ngay dướ`
    - AC-F5.2.1-06 Thu tiền hóa đơn không tồn tại hoặc ngoài chi nhánh
      - TC-F5.2.1-06a `InvoicePaymentIntegrationTest#unknownInvoiceIs404`
      - TC-F5.2.1-06b `InvoicePaymentIntegrationTest#otherBranchIs404`
    - AC-F5.2.1-07 Hai nhân viên cùng thu một hóa đơn (BR-F5-05)
      - TC-F5.2.1-07a `InvoicePaymentConcurrencyIntegrationTest#twoReceptionistsPayingSameInvoice`
      - TC-F5.2.1-07b `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.2.1-07b: lỗi 409 hiện đúng câu detail của API và tải l`
      - TC-F5.2.1-07c `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.2.1-07c: bấm xác nhận lặp khi đang gửi chỉ gọi pay một`
    - AC-F5.2.1-08 Không thu lại hóa đơn đã xử lý
      - TC-F5.2.1-08a `InvoicePaymentIntegrationTest#payingTwiceIs422`
      - TC-F5.2.1-08b `InvoicePaymentIntegrationTest#payingCancelledInvoiceIs422`
      - TC-F5.2.1-08c `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.2.1-08c: lỗi 422 hiện đúng câu detail của API`
    - AC-F5.2.1-09 Kiểm tra lại gói UPCOMING ở thời điểm thu tiền (BR-F5-04, BR-F3-11)
      - TC-F5.2.1-09a `InvoicePaymentConcurrencyIntegrationTest#twoRenewalsPaidAtOnceYieldOneUpcoming`
      - TC-F5.2.1-09b `InvoicePaymentIntegrationTest#upcomingSameTypeBlocksActivation`
      - TC-F5.2.1-09c `InvoicePaymentIntegrationTest#upcomingOfOtherTypeOrScopeDoesNotBlock`
      - TC-F5.2.1-09d `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.2.1-09d: 422 do có UPCOMING tải lại PENDING, không báo`
    - AC-F5.2.1-10 Không sử dụng số tiền giả từ trình duyệt (BR-F5-01)
      - TC-F5.2.1-10a `InvoicePaymentIntegrationTest#ignoresClientSuppliedAmounts`
      - TC-F5.2.1-10b `features/invoices/api/invoices.test.ts › TC-F5.2.1-10b: pay gửi đúng method và không gửi số tiền lên `
      - TC-F5.2.1-10c `features/invoices/api/invoices.test.ts › TC-F5.2.1-10c: loại bỏ giá trị tiền gửi thêm và chuẩn hóa mã`
    - AC-F5.2.1-11 Gia hạn sau gói PT 0 buổi còn giữ trạng thái ACTIVE hoặc FROZEN (BR-F3-11)
      - TC-F5.2.1-11a `InvoicePaymentIntegrationTest#zeroSessionPtStillHeldSchedulesAfterOldEndDate`
    - AC-F5.2.1-12 Không thu tiền hóa đơn cổng hội viên quá hạn (BR-F5-07)
      - TC-F5.2.1-12a `InvoiceExpiryIntegrationTest#paymentAndVietQrRespectPortalDeadline`
      - TC-F5.2.1-12b `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.2.1-12b: hóa đơn portal quá hạn hiện lỗi server và khô`
    - AC-F5.2.1-13 Không thu tiền cho hội viên đã ngừng hoạt động hoặc xóa mềm
      - TC-F5.2.1-13a `InvoicePaymentIntegrationTest#inactiveMemberCannotPayPackage`
      - TC-F5.2.1-13b `InvoicePaymentIntegrationTest#deletedMemberCannotPayPackage`
      - TC-F5.2.1-13c `InvoicePaymentIntegrationTest#inactiveRecipientCannotPayTransferFee`
      - TC-F5.2.1-13d `InvoicePaymentIntegrationTest#deletedRecipientCannotPayTransferFee`
      - TC-F5.2.1-13e `InvoicePaymentIntegrationTest#activeRecipientCanPayTransferFee`
      - TC-F5.2.1-13f `InvoicePaymentIntegrationTest#walkInCustomerCanPay`
      - TC-F5.2.1-13g `InvoicePaymentConcurrencyIntegrationTest#payWaitsForMemberUpdateLockAndRejectsInactiveOrDeletedMember`
- **UC-F5.3** Tra cứu và quản lý hóa đơn tại quầy (và toàn chuỗi)
  - **US-F5.3.1** Tra cứu và hủy hóa đơn chờ (#142) ✅ mọi AC có TC
    - AC-F5.3.1-01 Danh sách hóa đơn theo chi nhánh của nhân viên (BR-F5-06)
      - TC-F5.3.1-01a `InvoiceQueryIntegrationTest#receptionistListsOwnBranchNewestFirstWithPaging`
      - TC-F5.3.1-01b `InvoiceQueryIntegrationTest#staffCannotOverrideBranchFilter`
      - TC-F5.3.1-01c `features/invoices/pages/InvoicesPage.test.tsx › TC-F5.3.1-01c: %s không tải danh mục hoặc chọn chi nhánh khá`
    - AC-F5.3.1-02 Lọc và tìm hóa đơn theo ngày Việt Nam (BR-F5-06)
      - TC-F5.3.1-02a `InvoiceQueryIntegrationTest#filterByStatusSourceAndKeyword`
      - TC-F5.3.1-02b `InvoiceQueryIntegrationTest#filterByVietnamDateRangeHalfOpen`
      - TC-F5.3.1-02c `features/invoices/pages/InvoicesPage.test.tsx › TC-F5.3.1-02c: lọc danh sách hóa đơn theo trạng thái, nguồn,`
      - TC-F5.3.1-02d `features/invoices/pages/InvoicesPage.test.tsx › TC-F5.3.1-02d: lỗi danh sách có thể tải lại và hiển thị trạn`
    - AC-F5.3.1-03 Hóa đơn có member_id rỗng vẫn tra cứu được (BR-F5-06)
      - TC-F5.3.1-03a `InvoiceQueryIntegrationTest#walkInInvoiceWithNullMemberIsVisibleInListAndDetail`
      - TC-F5.3.1-03b `features/invoices/pages/InvoicesPage.test.tsx › TC-F5.3.1-03b: hiển thị hóa đơn khách lẻ và tiền định dạng V`
    - AC-F5.3.1-04 Chủ chuỗi xem toàn chuỗi hoặc lọc chi nhánh (BR-F5-06)
      - TC-F5.3.1-04a `InvoiceQueryIntegrationTest#superAdminListsAllBranchesAndFiltersByBranchId`
      - TC-F5.3.1-04b `InvoiceQueryIntegrationTest#ownerListsBranchOptionsIncludingInactiveBranches`
      - TC-F5.3.1-04c `features/invoices/api/invoices.test.ts › TC-F5.3.1-04c: danh mục chi nhánh dùng endpoint hóa đơn dành`
      - TC-F5.3.1-04d `features/invoices/pages/InvoicesPage.test.tsx › TC-F5.3.1-04d: Chủ chuỗi lọc chi nhánh bằng danh mục toàn ch`
      - TC-F5.3.1-04e `features/invoices/pages/InvoicesPage.test.tsx › TC-F5.3.1-04e: lỗi danh mục chi nhánh có thể thử lại, danh s`
    - AC-F5.3.1-05 Chi tiết hóa đơn gồm dòng hóa đơn và lịch sử thu (BR-F5-06)
      - TC-F5.3.1-05a `InvoiceQueryIntegrationTest#detailReturnsItemsAndPaymentsWithReceiverName`
      - TC-F5.3.1-05b `features/invoices/api/invoices.test.ts › TC-F5.3.1-05b: list và detail gọi đúng endpoint và tham số l`
      - TC-F5.3.1-05c `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.3.1-05c: đổi mã hóa đơn trong route phải tải dữ liệu m`
    - AC-F5.3.1-06 Hủy hóa đơn chờ đồng thời hủy gói chờ (BR-F5-06, BR-F5-08)
      - TC-F5.3.1-06a `InvoiceCancelIntegrationTest#cancelPendingInvoiceCancelsMembership`
      - TC-F5.3.1-06b `InvoiceCancelIntegrationTest#cancelledInvoiceNoLongerBlocksSale`
      - TC-F5.3.1-06c `InvoiceCancelIntegrationTest#managerAndOwnerCanCancel`
      - TC-F5.3.1-06d `features/invoices/api/invoices.test.ts › TC-F5.3.1-06d: cancel gọi PUT /invoices/{id}/cancel`
      - TC-F5.3.1-06e `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.3.1-06e: hủy hóa đơn PENDING thành công và cập nhật tr`
    - AC-F5.3.1-07 Không hủy hóa đơn ngoài trạng thái PENDING
      - TC-F5.3.1-07a `InvoiceCancelIntegrationTest#cancelPaidInvoiceIs422`
      - TC-F5.3.1-07b `InvoiceCancelIntegrationTest#cancelTwiceIs422`
      - TC-F5.3.1-07c `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.3.1-07c: hủy gặp %s phải tải lại trạng thái mới`
    - AC-F5.3.1-08 Phân biệt sai vai trò với hóa đơn ngoài phạm vi (BR-F5-06)
      - TC-F5.3.1-08a `InvoiceCancelIntegrationTest#unknownInvoiceIs404`
      - TC-F5.3.1-08b `InvoiceCancelIntegrationTest#otherBranchIs404`
      - TC-F5.3.1-08c `InvoiceCancelIntegrationTest#otherRolesAreForbidden`
      - TC-F5.3.1-08d `InvoiceQueryIntegrationTest#detailOfOtherBranchOrUnknownIs404`
      - TC-F5.3.1-08e `InvoiceQueryIntegrationTest#trainerAndMemberAreForbidden`
      - TC-F5.3.1-08f `InvoiceQueryIntegrationTest#unauthenticatedRequestsAre401`
      - TC-F5.3.1-08g `InvoiceQueryIntegrationTest#nonOwnerCannotReadBranchOptions`
      - TC-F5.3.1-08h `InvoiceQueryIntegrationTest#anonymousCannotReadBranchOptions`
      - TC-F5.3.1-08i `layouts/staff-menu.test.ts › TC-F5.3.1-08i: menu Thanh toán bật đúng vai trò theo quyền r`
      - TC-F5.3.1-08j `routes/route-access.test.ts › TC-F5.3.1-08j: %s mở được danh sách và chi tiết hóa đơn`
      - TC-F5.3.1-08k `routes/route-access.test.ts › TC-F5.3.1-08k: %s không mở được trang hóa đơn của nhân viên`
    - AC-F5.3.1-09 Bộ lọc và phân trang không hợp lệ
      - TC-F5.3.1-09a `InvoiceQueryIntegrationTest#invalidQueryParamsAndIdReturn400`
      - TC-F5.3.1-09b `InvoiceCancelIntegrationTest#invalidCancelIdIs400`
      - TC-F5.3.1-09c `features/invoices/pages/InvoicesPage.test.tsx › TC-F5.3.1-09c: khoảng ngày ngược báo lỗi và không gửi bộ lọc`
      - TC-F5.3.1-09d `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.3.1-09d: mã route không hợp lệ %s không gọi API`
      - TC-F5.3.1-09e `InvoiceQueryIntegrationTest#keywordLengthBoundary100And101`
    - AC-F5.3.1-10 Nhân viên không có phân công chi nhánh hoạt động
      - TC-F5.3.1-10a `InvoiceQueryIntegrationTest#staffWithoutActiveBranchIs403`
- **UC-F5.4** In và xuất hóa đơn PDF
  - **US-F5.4.1** Hóa đơn PDF (#143) ✅ mọi AC có TC
    - AC-F5.4.1-01 Xuất PDF hóa đơn PAID hoặc REFUNDED
      - TC-F5.4.1-01a `InvoiceDocumentIntegrationTest#pdfForPaidAndRefundedInvoiceIsReadableWithVietnameseText`
      - TC-F5.4.1-01b `features/invoices/api/invoices.test.ts › TC-F5.4.1-01b: pdf gọi GET /invoices/{id}/pdf với responseTy`
      - TC-F5.4.1-01c `features/invoices/api/invoices.test.ts › TC-F5.4.1-01c: lỗi PDF không phải JSON vẫn giữ được lỗi HTTP`
      - TC-F5.4.1-01d `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.4.1-01d: hóa đơn PAID và REFUNDED tải PDF bằng Blob, m`
      - TC-F5.4.1-01e `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.4.1-01e: mở được tab PDF thì không tải file lần nữa; b`
      - TC-F5.4.1-01f `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.4.1-01f: rời trang khi PDF đang tải không tạo URL hoặc`
    - AC-F5.4.1-02 PDF giữ tên và giá ở thời điểm bán (BR-F5-09)
      - TC-F5.4.1-02a `InvoiceDocumentIntegrationTest#pdfUsesSnapshotPriceAndDescriptionFromInvoiceItems`
    - AC-F5.4.1-03 Không xuất PDF hóa đơn chưa thanh toán
      - TC-F5.4.1-03a `InvoiceDocumentIntegrationTest#pdfForPendingOrCancelledInvoiceIs422`
      - TC-F5.4.1-03b `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.4.1-03b: hóa đơn PENDING không hiển thị nút In / tải P`
    - AC-F5.4.1-04 Hội viên chỉ tải hóa đơn của mình; nhân viên đúng chi nhánh
      - TC-F5.4.1-04a `InvoiceDocumentIntegrationTest#pdfSecurityOwnershipAndScope`
      - TC-F5.4.1-04b `features/invoices/api/invoices.test.ts › TC-F5.4.1-04b: giữ status và detail của lỗi PDF Blob %s`
      - TC-F5.4.1-04c `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.4.1-04c: PDF 404 dạng Blob phải hiện detail server tha`
      - TC-F5.4.1-04d `features/invoices/pages/MemberInvoicePdfPage.test.tsx › TC-F5.4.1-04d: gọi API PDF trực tiếp, không cần quyền API ch`
      - TC-F5.4.1-04e `features/invoices/pages/MemberInvoicePdfPage.test.tsx › TC-F5.4.1-04e: hiển thị lỗi API %s, không tạo PDF từ dữ liệu`
      - TC-F5.4.1-04f `routes/route-access.test.ts › TC-F5.4.1-04f: chỉ MEMBER mở điểm vào PDF hội viên`
    - AC-F5.4.1-05 Vai trò không được tải PDF và chưa đăng nhập
      - TC-F5.4.1-05a `InvoiceDocumentIntegrationTest#pdfSecurityOwnershipAndScope`
      - TC-F5.4.1-05b `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.4.1-05b: Chủ chuỗi không thấy nút PDF dù hóa đơn PAID`
    - AC-F5.4.1-06 Xuất PDF hóa đơn khách lẻ đã có (BR-F5-09)
      - TC-F5.4.1-06a `InvoiceDocumentIntegrationTest#walkInPaidInvoicePdfAndInvalidId`
    - AC-F5.4.1-07 ID xuất PDF không hợp lệ
      - TC-F5.4.1-07a `InvoiceDocumentIntegrationTest#walkInPaidInvoicePdfAndInvalidId`
      - TC-F5.4.1-07b `InvoiceDocumentIntegrationTest#invalidDocumentIdsReturnFieldErrors`
      - TC-F5.4.1-07c `features/invoices/pages/MemberInvoicePdfPage.test.tsx › TC-F5.4.1-07c: ID %s bị chặn trước khi gọi tải PDF`
- **UC-F5.5** Hoàn tiền hóa đơn (Refund)
  - **US-F5.5.1** Hoàn tiền có kiểm soát (#144) ✅ mọi AC có TC
    - AC-F5.5.1-01 Hoàn toàn bộ hóa đơn có gói chưa dùng (BR-F5-11, BR-F5-12, BR-F5-13, BR-F5-14)
      - TC-F5.5.1-01a `RefundIntegrationTest#refundSucceeds`
      - TC-F5.5.1-01b `RefundIntegrationTest#refundUpcomingRenewal`
      - TC-F5.5.1-01c `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.5.1-01c: quản lý chi nhánh hoàn tiền hai bước thành cô`
      - TC-F5.5.1-01d `features/invoices/api/invoices.test.ts › TC-F5.5.1-01d: refund gửi POST /invoices/{id}/refund với ref`
      - TC-F5.5.1-01e `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.5.1-01e: tải lại trang hóa đơn đã hoàn vẫn hiện tên ng`
    - AC-F5.5.1-02 Không làm thay đổi gói nối tiếp mua bằng hóa đơn khác (BR-F5-13)
      - TC-F5.5.1-02a `RefundIntegrationTest#refundKeepsFollowingUpcomingUntouched`
    - AC-F5.5.1-03 Chỉ Quản lý chi nhánh được hoàn tiền (BR-F5-11)
      - TC-F5.5.1-03a `RefundIntegrationTest#receptionistIsForbidden`
      - TC-F5.5.1-03b `RefundIntegrationTest#otherRolesAreForbidden`
      - TC-F5.5.1-03c `RefundIntegrationTest#forbiddenComesBeforeValidation`
      - TC-F5.5.1-03d `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.5.1-03d: nút Hoàn tiền chỉ hiện cho BRANCH_MANAGER với`
    - AC-F5.5.1-04 Bắt buộc lý do hoàn tiền có nội dung
      - TC-F5.5.1-04a `RefundIntegrationTest#missingReasonIs400`
      - TC-F5.5.1-04b `RefundIntegrationTest#noBodyOrTooLongReasonIs400`
      - TC-F5.5.1-04c `RefundIntegrationTest#reasonLengthCountedAfterStrip`
      - TC-F5.5.1-04d `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.5.1-04d: để trống lý do hoàn tiền không gửi API và hiệ`
      - TC-F5.5.1-04e `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.5.1-04e: lỗi 400 từ API hiện đúng câu errors.refundRea`
    - AC-F5.5.1-05 Hóa đơn không tồn tại, ngoài chi nhánh và chưa đăng nhập (BR-F5-11)
      - TC-F5.5.1-05a `RefundIntegrationTest#anonymousIs401`
      - TC-F5.5.1-05b `RefundIntegrationTest#unknownInvoiceIs404`
      - TC-F5.5.1-05c `RefundIntegrationTest#otherBranchManagerIs404`
      - TC-F5.5.1-05d `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.5.1-05d: lỗi 403 và 404 khi hoàn tiền hiện đúng câu de`
    - AC-F5.5.1-06 Hai quản lý cùng hoàn một hóa đơn (BR-F5-12)
      - TC-F5.5.1-06a `RefundConcurrencyIntegrationTest#twoManagersRefundingSameInvoice`
      - TC-F5.5.1-06b `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.5.1-06b: lỗi 409 và 422 hóa đơn không PAID hiện đúng c`
    - AC-F5.5.1-07 Chỉ hoàn hóa đơn đang PAID
      - TC-F5.5.1-07a `RefundIntegrationTest#pendingInvoiceIs422`
      - TC-F5.5.1-07b `RefundIntegrationTest#cancelledInvoiceIs422`
      - TC-F5.5.1-07c `RefundIntegrationTest#refundTwiceIs422`
    - AC-F5.5.1-08 Gói ngoài ACTIVE hoặc UPCOMING không đủ điều kiện (BR-F5-14)
      - TC-F5.5.1-08a `RefundIntegrationTest#frozenMembershipIs422`
      - TC-F5.5.1-08b `RefundConcurrencyIntegrationTest#membershipExpiredByJobBetweenCheckAndCancel`
    - AC-F5.5.1-09 Gói đã có check-in không được hoàn (BR-F5-14)
      - TC-F5.5.1-09a `RefundIntegrationTest#checkedInMembershipIs422`
      - TC-F5.5.1-09b `RefundIntegrationTest#ptMembershipUsedForCheckinIs422`
    - AC-F5.5.1-10 Gói PT có buổi đặt kể cả đã hủy không được hoàn (BR-F5-14)
      - TC-F5.5.1-10a `RefundIntegrationTest#bookedPtSessionIs422`
      - TC-F5.5.1-10b `RefundIntegrationTest#cancelledPtSessionStillCounts`
    - AC-F5.5.1-11 Chỗ lớp BOOKED chưa kết thúc chặn hoàn gói TIME (BR-F5-14)
      - TC-F5.5.1-11a `RefundIntegrationTest#upcomingClassBookingIs422`
      - TC-F5.5.1-11b `RefundIntegrationTest#inProgressClassBookingIs422`
      - TC-F5.5.1-11c `RefundIntegrationTest#pastOrCancelledBookingDoesNotBlock`
      - TC-F5.5.1-11d `RefundIntegrationTest#classBookingDoesNotBlockPtRefund`
      - TC-F5.5.1-11e `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.5.1-11e: lỗi 422 gói đã dùng và còn chỗ đặt lớp hiện đ`
    - AC-F5.5.1-12 Lượt dùng gắn với gói khác không chặn hoàn gói chưa dùng (BR-F5-14)
      - TC-F5.5.1-12a `RefundIntegrationTest#otherMembershipUsageDoesNotBlock`

### F6

- **UC-F6.1** Xem số lượng hội viên đang có mặt tại phòng tập
  - **US-F6.1.1** Xem số người đang có mặt tại phòng tập (#145) ✅ mọi AC có TC
    - AC-F6.1.1-01 Đếm chính xác số hội viên duy nhất đang tập và tổng lượt check-in (BR-F6.1)
      - TC-F6.1.1-01a `DashboardApiIntegrationTest#currentlyInGymAndVietnamDateBoundary`
      - TC-F6.1.1-01b `DashboardApiIntegrationTest#singleMemberTwoOpenCheckinsCountsAsOneCurrentlyInGym`
      - TC-F6.1.1-01c `DashboardApiIntegrationTest#twoDistinctMembersWithOpenCheckinsCountAsTwo`
      - TC-F6.1.1-01d `DashboardApiIntegrationTest#checkedOutVisitsAreExcludedFromCurrentlyInGym`
      - TC-F6.1.1-01e `features/dashboard/pages/DashboardPage.test.tsx › TC-F6.1.1-01e: tự tải lại âm thầm mỗi 30 giây không làm nháy`
    - AC-F6.1.1-02 Chủ chuỗi bắt buộc phải chọn chi nhánh cụ thể
      - TC-F6.1.1-02a `DashboardApiIntegrationTest#branchScopeForOwnerAndStaff`
      - TC-F6.1.1-02b `features/dashboard/pages/DashboardPage.test.tsx › TC-F6.1.1-02b, TC-F18.4.1-02b: KB2 – chủ chuỗi dùng ô chọn c`
      - TC-F6.1.1-02c `features/dashboard/pages/DashboardPage.test.tsx › TC-F6.1.1-02c: E1 – lỗi một API khi chưa có số liệu thì ẩn c`
    - AC-F6.1.1-03 Nhân viên chi nhánh chỉ xem số liệu chi nhánh mình
      - TC-F6.1.1-03a `DashboardApiIntegrationTest#branchScopeForOwnerAndStaff`
      - TC-F6.1.1-03b `features/dashboard/pages/DashboardPage.test.tsx › TC-F6.1.1-03b: KB1 – lễ tân mở dashboard không thấy ô chọn c`
    - AC-F6.1.1-04 Phân quyền truy cập các chỉ số Dashboard
      - TC-F6.1.1-04a `DashboardApiIntegrationTest#roleAccessAndValidation`
      - TC-F6.1.1-04b `features/dashboard/pages/DashboardPage.test.tsx › TC-F6.1.1-04b: S3 – route /dashboard và menu Dashboard (F6) `
    - AC-F6.1.1-05 Chủ chuỗi xem số liệu của chi nhánh đã ngừng hoạt động
      - TC-F6.1.1-05a `DashboardApiIntegrationTest#branchesEndpointForOwnerOnlyIncludesInactive`
- **UC-F6.2** Xem tổng lượt check-in và biểu đồ phân bổ theo giờ
  - **US-F6.2.1** Lượt check-in theo giờ (#146) ✅ mọi AC có TC
    - AC-F6.2.1-01 Biểu đồ thể hiện đầy đủ các khung giờ trong giờ mở cửa (BR-F6.4)
      - TC-F6.2.1-01a `DashboardApiIntegrationTest#hourlyCheckinsDefaultHoursZeroFillAndSumMatchesTotal`
      - TC-F6.2.1-01b `features/dashboard/pages/DashboardPage.test.tsx › TC-F6.2.1-01b: KB1 – biểu đồ cột theo giờ bằng div/CSS hiển `
    - AC-F6.2.1-02 Xử lý khung giờ với chi nhánh có giờ mở cửa lẻ (BR-F6.4)
      - TC-F6.2.1-02a `DashboardApiIntegrationTest#hourlyCheckinsEarlyOpeningTimeAndVd13`
- **UC-F6.3** Xem tổng doanh thu trong ngày tại quầy
  - **US-F6.3.1** Doanh thu trong ngày (#147) ✅ mọi AC có TC
    - AC-F6.3.1-01 Doanh thu bao gồm cả khách lẻ và phân loại theo hình thức thanh toán (BR-F6.2, BR-F6.3)
      - TC-F6.3.1-01a `DashboardApiIntegrationTest#todayRevenueIncludesWalkInAndExcludesInvalidStatusesAndOtherDays`
    - AC-F6.3.1-02 Hiển thị tỷ lệ phần trăm tiền mặt và chuyển khoản (BR-F6.2)
      - TC-F6.3.1-02a `features/dashboard/pages/DashboardPage.test.tsx › TC-F6.3.1-02a: doanh thu bằng 0 hiển thị dấu — cho tỷ lệ tiề`
- **UC-F6.4** Xem danh sách cảnh báo gói tập sắp hết hạn
  - **US-F6.4.1** Gói sắp hết hạn (#148) ✅ mọi AC có TC
    - AC-F6.4.1-01 Lọc chính xác các gói hết hạn trong vòng 7 ngày tới (BR-F6.5)
      - TC-F6.4.1-01a `DashboardApiIntegrationTest#expiringMembershipsDateWindowAndConfigThreshold`
    - AC-F6.4.1-02 Cảnh báo gói SESSION sắp hết buổi theo cấu hình ngưỡng (BR-F6.5)
      - TC-F6.4.1-02a `DashboardApiIntegrationTest#expiringMembershipsDateWindowAndConfigThreshold`
    - AC-F6.4.1-03 Loại trừ hội viên đã mua gói gia hạn UPCOMING (BR-F6.5)
      - TC-F6.4.1-03a `DashboardApiIntegrationTest#expiringMembershipsExcludesUpcomingAndScopesChainPackagesToHomeBranch`
    - AC-F6.4.1-04 Gói toàn chuỗi chỉ hiển thị cảnh báo tại chi nhánh gốc (BR-F6.5)
      - TC-F6.4.1-04a `DashboardApiIntegrationTest#expiringMembershipsExcludesUpcomingAndScopesChainPackagesToHomeBranch`
    - AC-F6.4.1-05 Quy tắc sắp xếp, lý do cảnh báo, giới hạn phân trang và loại trừ hội viên xóa mềm
      - TC-F6.4.1-05a `DashboardApiIntegrationTest#expiringMembershipsOrderingReasonLimitAndAvatar`
    - AC-F6.4.1-06 Thao tác Gia hạn nhanh trên giao diện
      - TC-F6.4.1-06a `features/dashboard/pages/DashboardPage.test.tsx › TC-F6.4.1-06a: KB1 – bảng gói sắp hết hiển thị đúng lý do, s`
      - TC-F6.4.1-06b `features/dashboard/pages/DashboardPage.test.tsx › TC-F6.5.1-02b, TC-F6.4.1-06b: E1 – check-out nhanh lỗi hiện `
      - TC-F6.4.1-06c `features/packages/pages/SellPackagePage.test.tsx › TC-F6.4.1-06c: đọc prefillMember từ route state kể cả khi hộ`
    - AC-F6.4.1-07 Xem thêm danh sách gói sắp hết hạn tới 100 dòng
      - TC-F6.4.1-07a `features/dashboard/pages/DashboardPage.test.tsx › TC-F6.4.1-07a: khi số gói sắp hết hạn lớn hơn 10 thì hiện nú`
    - AC-F6.4.1-08 Loại trừ hội viên đã ngừng hoạt động khỏi cảnh báo gia hạn (BR-F6.5)
      - TC-F6.4.1-08a `DashboardApiIntegrationTest#excludesInactiveMembersFromExpiringListAndCount`
- **UC-F6.5** Xem danh sách lượt check-in mới nhất (Live Feed)
  - **US-F6.5.1** Lượt check-in mới nhất (Live Feed) (#149) ✅ mọi AC có TC
    - AC-F6.5.1-01 Danh sách các lượt check-in mới nhất trong ngày
      - TC-F6.5.1-01a `DashboardApiIntegrationTest#latestCheckinsTopTenWithHasAvatarAndNoAvatarUrl`
      - TC-F6.5.1-01b `features/dashboard/pages/DashboardPage.test.tsx › TC-F6.5.1-01b, TC-F6.5.1-02a: KB1 – bảng lượt check-in mới n`
    - AC-F6.5.1-02 Thao tác Check-out nhanh từ danh sách Live Feed
      - TC-F6.5.1-02a `features/dashboard/pages/DashboardPage.test.tsx › TC-F6.5.1-01b, TC-F6.5.1-02a: KB1 – bảng lượt check-in mới n`
      - TC-F6.5.1-02b `features/dashboard/pages/DashboardPage.test.tsx › TC-F6.5.1-02b, TC-F6.4.1-06b: E1 – check-out nhanh lỗi hiện `
      - TC-F6.5.1-02c `features/dashboard/pages/DashboardPage.test.tsx › TC-F6.5.1-02c: giữ nút Check-out khóa tới khi bảng tải lại x`

### F7

- **UC-F7.1** Xem gói tập
  - **US-F7.1.1** Xem gói của tôi (#150) ✅ mọi AC có TC
    - AC-F7.1.1-01 Hội viên thấy đủ thông tin các gói của mình (BR-F7.2)
      - TC-F7.1.1-01a `MemberPortalQueryIntegrationTest#membershipsReturnsAllOwnMembershipsWithDetails`
      - TC-F7.1.1-01b `features/member-portal/api/member-portal.test.ts › TC-F7.1.1-01b, TC-F7.1.1-02b: listMemberships gọi GET /me/me`
      - TC-F7.1.1-01c `features/member-portal/pages/MemberPortalPage.test.tsx › TC-F7.1.1-01c: hiển thị nhãn trạng thái tiếng Việt, số buổi `
    - AC-F7.1.1-02 Chỉ thấy gói của chính mình (BR-F7.1)
      - TC-F7.1.1-02a `MemberPortalQueryIntegrationTest#membershipsNeverLeaksOtherMembersData`
      - TC-F7.1.1-02b `features/member-portal/api/member-portal.test.ts › TC-F7.1.1-01b, TC-F7.1.1-02b: listMemberships gọi GET /me/me`
    - AC-F7.1.1-03 Hội viên chưa có gói nào
      - TC-F7.1.1-03a `MemberPortalQueryIntegrationTest#membershipsEmptyWhenMemberHasNone`
      - TC-F7.1.1-03b `features/member-portal/pages/MemberPortalPage.test.tsx › TC-F7.1.1-03b: chưa có gói tập hiện đúng câu "Bạn chưa có gó`
    - AC-F7.1.1-04 Gói đã hủy không có nút Gia hạn, gói hết hạn vẫn có (BR-F7.9)
      - TC-F7.1.1-04a `features/member-portal/pages/MemberPortalPage.test.tsx › TC-F7.1.1-04a, TC-F7.5.1-03b: gói Đã hủy không có nút Gia hạ`
    - AC-F7.1.1-05 Từ chối người không được xem
      - TC-F7.1.1-05a `MemberPortalQueryIntegrationTest#membershipsForbiddenForNonMemberRoles`
      - TC-F7.1.1-05b `MemberPortalQueryIntegrationTest#membershipsForbiddenWithoutProfileAndUnauthorizedWithoutToken`
- **UC-F7.2** Xem lịch sử check-in
  - **US-F7.2.1** Lịch sử check-in của tôi (#151) ✅ mọi AC có TC
    - AC-F7.2.1-01 Xem lịch sử mới nhất trước, có phân trang
      - TC-F7.2.1-01a `MemberPortalQueryIntegrationTest#checkinsPaginatedNewestFirstWithBranchAndTimes`
      - TC-F7.2.1-01b `features/member-portal/api/member-portal.test.ts › TC-F7.2.1-01b, TC-F7.2.1-03b: listCheckins gọi GET /me/check`
      - TC-F7.2.1-01c `features/member-portal/pages/MemberPortalPage.test.tsx › TC-F7.2.1-01c: tab Lịch sử check-in hiển thị giờ Việt Nam và`
    - AC-F7.2.1-02 Hội viên chưa check-in lần nào
      - TC-F7.2.1-02a `MemberPortalQueryIntegrationTest#checkinsEmptyWhenMemberHasNone`
      - TC-F7.2.1-02b `features/member-portal/pages/MemberPortalPage.test.tsx › TC-F7.2.1-02b: chưa có lượt check-in nào hiện đúng câu "Chưa`
    - AC-F7.2.1-03 Chỉ thấy lượt của chính mình (BR-F7.1)
      - TC-F7.2.1-03a `MemberPortalQueryIntegrationTest#checkinsNeverLeaksOtherMembersData`
      - TC-F7.2.1-03b `features/member-portal/api/member-portal.test.ts › TC-F7.2.1-01b, TC-F7.2.1-03b: listCheckins gọi GET /me/check`
    - AC-F7.2.1-04 Tham số phân trang
      - TC-F7.2.1-04a `MemberPortalQueryIntegrationTest#checkinsInvalidPagingReturns400`
    - AC-F7.2.1-05 Tải trang dưới 2 giây
      - TC-F7.2.1-05a `MemberPortalQueryIntegrationTest#checkinsRespondWithinTwoSecondsAtNf1Scale`
    - AC-F7.2.1-06 Từ chối người không được xem
      - TC-F7.2.1-06a `MemberPortalQueryIntegrationTest#checkinsForbiddenAndUnauthorized`
- **UC-F7.3** Xem hóa đơn
  - **US-F7.3.1** Hóa đơn của tôi (#152) ✅ mọi AC có TC
    - AC-F7.3.1-01 Xem hóa đơn của mình, mới nhất trước (BR-F7.3)
      - TC-F7.3.1-01a `MemberPortalQueryIntegrationTest#invoicesPaginatedNewestFirstWithExpiresAtOnlyForPendingPortal`
      - TC-F7.3.1-01b `features/member-portal/api/member-portal.test.ts › TC-F7.3.1-01b, TC-F7.3.1-03b: listInvoices gọi GET /me/invoi`
      - TC-F7.3.1-01c `features/member-portal/pages/MemberPortalPage.test.tsx › TC-F7.3.1-01c, TC-F7.3.1-02c: tab Hóa đơn hiện hạn tự hủy ch`
    - AC-F7.3.1-02 Hóa đơn chờ do cổng hội viên kèm hạn tự hủy (BR-F7.4)
      - TC-F7.3.1-02a `MemberPortalQueryIntegrationTest#invoicesPaginatedNewestFirstWithExpiresAtOnlyForPendingPortal`
      - TC-F7.3.1-02b `MemberPortalQueryIntegrationTest#invoicesExpiresAtUsesBranchConfigAndNullForPaidPortal`
      - TC-F7.3.1-02c `features/member-portal/pages/MemberPortalPage.test.tsx › TC-F7.3.1-01c, TC-F7.3.1-02c: tab Hóa đơn hiện hạn tự hủy ch`
    - AC-F7.3.1-03 Chỉ thấy hóa đơn của chính mình (BR-F7.1)
      - TC-F7.3.1-03a `MemberPortalQueryIntegrationTest#invoicesNeverLeaksOtherMembersOrWalkInInvoices`
      - TC-F7.3.1-03b `features/member-portal/api/member-portal.test.ts › TC-F7.3.1-01b, TC-F7.3.1-03b: listInvoices gọi GET /me/invoi`
    - AC-F7.3.1-04 Hội viên chưa có hóa đơn nào
      - TC-F7.3.1-04a `MemberPortalQueryIntegrationTest#invoicesEmptyWhenMemberHasNone`
      - TC-F7.3.1-04b `features/member-portal/pages/MemberPortalPage.test.tsx › TC-F7.3.1-04b: chưa có hóa đơn nào hiện đúng câu "Bạn chưa c`
    - AC-F7.3.1-05 Tham số phân trang
      - TC-F7.3.1-05a `MemberPortalQueryIntegrationTest#invoicesInvalidPagingReturns400`
    - AC-F7.3.1-06 Từ chối người không được xem
      - TC-F7.3.1-06a `MemberPortalQueryIntegrationTest#invoicesForbiddenAndUnauthorized`
- **UC-F7.4** Gửi yêu cầu mua gói
  - **US-F7.4.1** Gửi yêu cầu mua gói (#153) ✅ mọi AC có TC
    - AC-F7.4.1-01 Gửi yêu cầu mua tạo hóa đơn chờ và gói chờ, giá lấy ở server (BR-F7.5)
      - TC-F7.4.1-01a `PortalPurchaseIntegrationTest#purchaseCreatesPortalInvoice`
      - TC-F7.4.1-01b `features/member-portal/api/member-portal.test.ts › TC-F7.4.1-01b: requestPurchase chỉ gửi packageId lên POST /m`
      - TC-F7.4.1-01c `features/member-portal/api/member-portal.test.ts › TC-F7.4.1-01c, TC-F7.4.1-09b: listPublicPackages gọi GET /me`
      - TC-F7.4.1-01d `features/member-portal/pages/MemberPortalPage.test.tsx › TC-F7.4.1-01d: tab Mua gói tải bảng giá công khai, bấm Mua g`
    - AC-F7.4.1-02 Gói chỉ hiệu lực sau khi lễ tân thu tiền (BR-F7.6, BR-F7.7)
      - TC-F7.4.1-02a `PortalPurchaseIntegrationTest#membershipActivatesOnlyWhenReceptionPays`
    - AC-F7.4.1-03 Hóa đơn chờ tự hủy sau `PENDING_INVOICE_TTL_DAYS`, kéo theo gói chờ (BR-F7.5)
      - TC-F7.4.1-03a `PendingInvoiceExpiryIntegrationTest#cancelsPortalInvoiceExactlyAtTtl`
      - TC-F7.4.1-03b `PendingInvoiceExpiryIntegrationTest#runningTwiceChangesNothingMore`
      - TC-F7.4.1-03c `PendingInvoiceExpiryIntegrationTest#paidPortalInvoiceIsUntouched`
      - TC-F7.4.1-03d `PendingInvoiceExpiryIntegrationTest#canBuyAgainAfterAutoCancel`
      - TC-F7.4.1-03e `PendingInvoiceExpiryIntegrationTest#brokenInvoiceDoesNotBlockOthers`
      - TC-F7.4.1-03f `PendingInvoiceExpiryIntegrationTest#expiredOwnInvoiceIsCancelledOnNewRequest`
      - TC-F7.4.1-03g `PendingInvoiceExpiryIntegrationTest#notYetExpiredOwnInvoiceStillBlocks`
    - AC-F7.4.1-04 Số ngày tự hủy đọc từ cấu hình
      - TC-F7.4.1-04a `PortalPurchaseIntegrationTest#expiresAtUsesBranchTtl`
      - TC-F7.4.1-04b `PendingInvoiceExpiryIntegrationTest#ttlIsReadPerBranch`
    - AC-F7.4.1-05 Đã có gói cùng loại đang chờ (BR-F7.5)
      - TC-F7.4.1-05a `PortalPurchaseIntegrationTest#duplicatePendingForSamePackageIs422`
      - TC-F7.4.1-05b `PortalPurchaseIntegrationTest#counterPendingForSamePackageIs422`
      - TC-F7.4.1-05c `PortalPurchaseIntegrationTest#otherPackageOfSameTypePendingIs422`
      - TC-F7.4.1-05d `PortalPurchaseIntegrationTest#upcomingOfSameTypeIs422`
      - TC-F7.4.1-05e `PortalPurchaseIntegrationTest#inactiveMemberWithPendingIs422`
      - TC-F7.4.1-05f `features/member-portal/pages/MemberPortalPage.test.tsx › TC-F7.4.1-05f, TC-F7.4.1-07e: mua gói lỗi 409 và 422 hiện ng`
    - AC-F7.4.1-06 Hai yêu cầu gửi cùng lúc
      - TC-F7.4.1-06a `PortalPurchaseConcurrencyIntegrationTest#twoPurchasesAtOnceCreateExactlyOne`
    - AC-F7.4.1-07 Gói hoặc hồ sơ không hợp lệ để mua
      - TC-F7.4.1-07a `PortalPurchaseIntegrationTest#unknownPackageIs404`
      - TC-F7.4.1-07b `PortalPurchaseIntegrationTest#inactivePackageIs422`
      - TC-F7.4.1-07c `PortalPurchaseIntegrationTest#packageOfOtherBranchIs422`
      - TC-F7.4.1-07d `PortalPurchaseIntegrationTest#inactiveMemberIs422`
      - TC-F7.4.1-07e `features/member-portal/pages/MemberPortalPage.test.tsx › TC-F7.4.1-05f, TC-F7.4.1-07e: mua gói lỗi 409 và 422 hiện ng`
    - AC-F7.4.1-08 Dữ liệu sai và người không được gửi
      - TC-F7.4.1-08a `PortalPurchaseIntegrationTest#invalidPurchaseBodyIs400`
      - TC-F7.4.1-08b `PortalPurchaseIntegrationTest#nonMemberIs403`
      - TC-F7.4.1-08c `PortalPurchaseIntegrationTest#memberWithoutProfileIs403`
    - AC-F7.4.1-09 Danh sách gói mua được trên cổng hội viên lọc theo chi nhánh gốc (BR-F7.1, BR-F18-09)
      - TC-F7.4.1-09a `PortalPurchaseIntegrationTest#memberPackagesFilteredByHomeBranchAndChainWide`
      - TC-F7.4.1-09b `features/member-portal/api/member-portal.test.ts › TC-F7.4.1-01c, TC-F7.4.1-09b: listPublicPackages gọi GET /me`
    - AC-F7.4.1-10 Chặn mua và gia hạn khi chi nhánh gốc đã ngừng hoạt động (BR-F18-03)
      - TC-F7.4.1-10a `PortalPurchaseIntegrationTest#inactiveHomeBranchBlocksPurchaseAndRenewal`
- **UC-F7.5** Gửi yêu cầu gia hạn gói
  - **US-F7.5.1** Gửi yêu cầu gia hạn (#154) ✅ mọi AC có TC
    - AC-F7.5.1-01 Gia hạn gói còn hiệu lực: tạo gói mới chờ, gói cũ không đổi (BR-F7.8)
      - TC-F7.5.1-01a `PortalPurchaseIntegrationTest#renewCreatesNewPendingMembership`
      - TC-F7.5.1-01b `features/member-portal/api/member-portal.test.ts › TC-F7.5.1-01b: requestRenewal chỉ gửi membershipId lên POST `
      - TC-F7.5.1-01c `features/member-portal/pages/MemberPortalPage.test.tsx › TC-F7.5.1-01c, TC-F7.5.1-02b: bấm Gia hạn gọi renewal-reques`
    - AC-F7.5.1-02 Gói đã hết hạn vẫn gia hạn được (BR-F7.9)
      - TC-F7.5.1-02a `PortalPurchaseIntegrationTest#renewCancelledMembershipIs422`
      - TC-F7.5.1-02b `features/member-portal/pages/MemberPortalPage.test.tsx › TC-F7.5.1-01c, TC-F7.5.1-02b: bấm Gia hạn gọi renewal-reques`
    - AC-F7.5.1-03 Gói đã hủy không gia hạn được (BR-F7.9)
      - TC-F7.5.1-03a `PortalPurchaseIntegrationTest#renewCancelledMembershipIs422`
      - TC-F7.5.1-03b `features/member-portal/pages/MemberPortalPage.test.tsx › TC-F7.1.1-04a, TC-F7.5.1-03b: gói Đã hủy không có nút Gia hạ`
    - AC-F7.5.1-04 Gói của hội viên khác hoặc không tồn tại: cùng một câu trả lời
      - TC-F7.5.1-04a `PortalPurchaseIntegrationTest#renewOthersMembershipIs404`
      - TC-F7.5.1-04b `PortalPurchaseIntegrationTest#renewUnknownMembershipIs404`
    - AC-F7.5.1-05 Loại gói đã ngừng bán (BR-F7.8)
      - TC-F7.5.1-05a `PortalPurchaseIntegrationTest#renewInactivePackageIs422`
      - TC-F7.5.1-05b `features/member-portal/pages/MemberPortalPage.test.tsx › TC-F7.5.1-05b, TC-F7.5.1-06b: gia hạn lỗi 409 và 422 hiện ng`
    - AC-F7.5.1-06 Đã có gói cùng loại đang chờ (BR-F7.8)
      - TC-F7.5.1-06a `PortalPurchaseIntegrationTest#renewTwiceIs422`
      - TC-F7.5.1-06b `features/member-portal/pages/MemberPortalPage.test.tsx › TC-F7.5.1-05b, TC-F7.5.1-06b: gia hạn lỗi 409 và 422 hiện ng`
    - AC-F7.5.1-07 Hai yêu cầu gia hạn gửi cùng lúc
      - TC-F7.5.1-07a `PortalPurchaseConcurrencyIntegrationTest#twoRenewalsAtOnceCreateExactlyOne`
    - AC-F7.5.1-08 Hóa đơn gia hạn tự hủy kéo theo gói chờ (BR-F7.5)
      - TC-F7.5.1-08a `PendingInvoiceExpiryIntegrationTest#expiredRenewalCancelsOnlyNewMembership`
    - AC-F7.5.1-09 Dữ liệu sai và người không được gửi
      - TC-F7.5.1-09a `PortalPurchaseIntegrationTest#invalidRenewBodyIs400`

### F8

- **UC-F8.0** Xem lịch lớp học nhóm công khai
  - **US-F8.0.1** Xem lịch lớp công khai (#155) ✅ mọi AC có TC
    - AC-F8.0.1-01 Xem lịch không cần đăng nhập (BR-F8.0-01, BR-F8.0-02)
      - TC-F8.0.1-01a `ClassApiIntegrationTest#publicCalendarShowsOnlyPublicInformationWithVietnameseDates`
      - TC-F8.0.1-01b `features/classes/ClassCalendarPages.test.tsx › TC-F8.0.1-01b, TC-F8.0.1-04b: khách xem giờ Việt Nam và đăng`
    - AC-F8.0.1-02 Lịch rỗng (BR-F8.0-01)
      - TC-F8.0.1-02a `ClassApiIntegrationTest#publicCalendarShowsOnlyPublicInformationWithVietnameseDates`
      - TC-F8.0.1-02b `features/classes/ClassCalendarPages.test.tsx › TC-F8.0.1-02b, TC-F8.0.1-03b: lịch rỗng và bộ lọc từ chối kh`
    - AC-F8.0.1-03 Bộ lọc không hợp lệ (BR-F8.0-01)
      - TC-F8.0.1-03a `ClassApiIntegrationTest#publicCalendarShowsOnlyPublicInformationWithVietnameseDates`
      - TC-F8.0.1-03b `features/classes/ClassCalendarPages.test.tsx › TC-F8.0.1-02b, TC-F8.0.1-03b: lịch rỗng và bộ lọc từ chối kh`
    - AC-F8.0.1-04 Khách muốn đặt (BR-F8.0-01)
      - TC-F8.0.1-04a `ClassApiIntegrationTest#publicCalendarShowsOnlyPublicInformationWithVietnameseDates`
      - TC-F8.0.1-04b `features/classes/ClassCalendarPages.test.tsx › TC-F8.0.1-01b, TC-F8.0.1-04b: khách xem giờ Việt Nam và đăng`
- **UC-F8.1** Đặt chỗ lớp nhóm
  - **US-F8.1.1** Đặt chỗ lớp nhóm (#156) ✅ mọi AC có TC
    - AC-F8.1.1-01 Đặt khi còn chỗ và ghi người tạo (BR-F8.1-01, BR-F8.1-02, BR-F8.1-03, BR-F8-01)
      - TC-F8.1.1-01a `ClassApiIntegrationTest#apiAuthorizationValidationAndPersistence`
      - TC-F8.1.1-01b `ClassApiIntegrationTest#receptionistIsRecordedWhenBookingForMember`
      - TC-F8.1.1-01c `ClassApiIntegrationTest#memberCalendarReturnsOwnBookingAndAvailability`
      - TC-F8.1.1-01d `features/classes/ClassCalendarPages.test.tsx › TC-F8.1.1-01d, TC-F8.1.1-03d: đặt đúng hội viên, làm mới sĩ `
      - TC-F8.1.1-01e `features/classes/pages/ReceptionClassBookingPage.test.tsx › TC-F8.1.1-01e: lễ tân tìm hội viên, chọn buổi sắp tới, đặt h`
      - TC-F8.1.1-01f `features/classes/pages/ReceptionClassBookingPage.test.tsx › TC-F8.1.1-01f: thẻ Buổi lớp sắp tới cho phép xuống dòng phần`
    - AC-F8.1.1-02 Gói hoặc quyền đặt không hợp lệ (BR-F8.1-01, BR-F8.3-02)
      - TC-F8.1.1-02a `ClassApiIntegrationTest#rejectsIneligibleMemberships`
      - TC-F8.1.1-02b `features/classes/ClassCalendarPages.test.tsx › TC-F8.1.1-02b: hiển thị nguyên nhân server từ chối đặt chỗ`
    - AC-F8.1.1-03 Lớp đủ chỗ (BR-F8.1-03, BR-F8-01)
      - TC-F8.1.1-03a `ClassApiIntegrationTest#fullClassRejectsBookingAndCancellationReleasesSeat`
      - TC-F8.1.1-03b `ClassApiIntegrationTest#occupiedStatusesCountTowardsCapacity`
      - TC-F8.1.1-03c `ClassApiIntegrationTest#memberCalendarReturnsOwnBookingAndAvailability`
      - TC-F8.1.1-03d `features/classes/ClassCalendarPages.test.tsx › TC-F8.1.1-01d, TC-F8.1.1-03d: đặt đúng hội viên, làm mới sĩ `
    - AC-F8.1.1-04 Hai yêu cầu tranh chỗ cuối (BR-F8.1-03)
      - TC-F8.1.1-04a `ClassApiIntegrationTest#concurrentRequestsDoNotExceedCapacity`
    - AC-F8.1.1-05 Trùng buổi và trùng giờ (BR-F8.1-04)
      - TC-F8.1.1-05a `ClassApiIntegrationTest#concurrentOverlappingRequestsRespectMemberLock`
      - TC-F8.1.1-05b `ClassApiIntegrationTest#apiAuthorizationValidationAndPersistence`
    - AC-F8.1.1-06 Đặt lại sau khi hủy (BR-F8.1-04)
      - TC-F8.1.1-06a `ClassApiIntegrationTest#memberCanBookAgainAfterCancellation`
    - AC-F8.1.1-07 Biên cửa sổ theo ngày Việt Nam (BR-F8.1-02)
      - TC-F8.1.1-07a `ClassApiIntegrationTest#dayWindowUsesVietnamDatesAndBranchOverrides`
    - AC-F8.1.1-08 Đúng và dưới mốc đóng đặt (BR-F8.1-02, BR-F8-01)
      - TC-F8.1.1-08a `ClassApiIntegrationTest#cutoffBoundary`
      - TC-F8.1.1-08b `ClassApiIntegrationTest#afterCutoffCancellationReleasesSeatWithoutReopeningBooking`
    - AC-F8.1.1-09 Phạm vi đặt hộ (BR-F8-01)
      - TC-F8.1.1-09a `ClassApiIntegrationTest#apiAuthorizationValidationAndPersistence`
      - TC-F8.1.1-09b `ClassApiIntegrationTest#staffCannotCrossBranchesAndMemberCannotReadOrCancelOthersBookings`
      - TC-F8.1.1-09b `features/classes/pages/ReceptionClassBookingPage.test.tsx › TC-F8.1.1-09b: quản lý chi nhánh thấy nút Đặt hộ bị khóa cùn`
    - AC-F8.1.1-10 Cấu hình theo chi nhánh (BR-F8.1-02)
      - TC-F8.1.1-10a `ClassApiIntegrationTest#branchCutoffOverridesGlobalValue`
- **UC-F8.2** Đã bỏ (ADR 0014)
  - **US-F8.2.1** Đã bỏ (ADR 0014) (#157)
- **UC-F8.3** Hủy chỗ lớp nhóm
  - **US-F8.3.1** Hủy chỗ lớp nhóm (#158) ✅ mọi AC có TC
    - AC-F8.3.1-01 Hủy sớm hoặc đúng biên (BR-F8.3-01, BR-F8.3-04)
      - TC-F8.3.1-01a `ClassApiIntegrationTest#lateCancellationBoundary`
      - TC-F8.3.1-01b `ClassApiIntegrationTest#receptionistIsRecordedWhenBookingForMember`
      - TC-F8.3.1-01b `features/classes/pages/ReceptionClassBookingPage.test.tsx › TC-F8.3.1-01b, TC-F8.3.1-02b, TC-F8.3.1-08b: tra cứu trước r`
    - AC-F8.3.1-02 Hủy muộn đạt ngưỡng khóa (BR-F8.3-01, BR-F8.3-02)
      - TC-F8.3.1-02a `ClassApiIntegrationTest#violationsLockOnceAndExpiredLockDoesNotReuseOldViolations`
      - TC-F8.3.1-02b `features/classes/pages/ReceptionClassBookingPage.test.tsx › TC-F8.3.1-01b, TC-F8.3.1-02b, TC-F8.3.1-08b: tra cứu trước r`
      - TC-F8.3.1-02c `ClassApiIntegrationTest#lockAtOtherBranchIsLoggedUnderHomeBranch`
    - AC-F8.3.1-03 Hủy chỗ buổi đã đổi giờ (BR-F8.3-01, BR-F8-03)
      - TC-F8.3.1-03a `ClassApiIntegrationTest#cancellationAfterRescheduleIsNotLate`
      - TC-F8.3.1-03b `features/classes/ClassCalendarPages.test.tsx › TC-F8.3.1-03b: xác nhận hủy chỗ đã đổi giờ và hiển thị trạng`
    - AC-F8.3.1-04 Đặt suất vừa hủy (BR-F8.3-04, BR-F8.1-03)
      - TC-F8.3.1-04a `ClassApiIntegrationTest#fullClassRejectsBookingAndCancellationReleasesSeat`
    - AC-F8.3.1-05 Qua tháng Việt Nam (BR-F8.3-02)
      - TC-F8.3.1-05a `ClassApiIntegrationTest#oldCalendarMonthViolationsDoNotCountAtVietnamMidnight`
    - AC-F8.3.1-06 Hết khóa rồi có vi phạm mới (BR-F8.3-02)
      - TC-F8.3.1-06a `ClassApiIntegrationTest#violationsLockOnceAndExpiredLockDoesNotReuseOldViolations`
    - AC-F8.3.1-07 Hai yêu cầu hủy cùng chỗ (BR-F8.3-02, BR-F8.3-04)
      - TC-F8.3.1-07a `ClassApiIntegrationTest#doubleCancellationOnlyRecordsOneViolation`
    - AC-F8.3.1-08 Phạm vi và trạng thái hủy (BR-F8.3-04)
      - TC-F8.3.1-08a `ClassApiIntegrationTest#staffCannotCrossBranchesAndMemberCannotReadOrCancelOthersBookings`
      - TC-F8.3.1-08b `features/classes/pages/ReceptionClassBookingPage.test.tsx › TC-F8.3.1-01b, TC-F8.3.1-02b, TC-F8.3.1-08b: tra cứu trước r`
    - AC-F8.3.1-09 Hủy buổi từ phía quản lý (BR-F8.7-05)
      - TC-F8.3.1-09a `ClassApiIntegrationTest#changesPreserveBookingsUntilCancellationAndPublishRecipientSnapshot`
- **UC-F8.4** Đã bỏ (ADR 0014)
  - **US-F8.4.1** Đã bỏ (ADR 0014) (#159)
- **UC-F8.5** Xem lịch dạy lớp nhóm
  - **US-F8.5.1** Xem lịch dạy lớp nhóm (#160) ✅ mọi AC có TC
    - AC-F8.5.1-01 Lịch của người được phân công (BR-F8.5-01, BR-F8.5-02, BR-F8.5-03)
      - TC-F8.5.1-01a `ClassApiIntegrationTest#trainerCalendarUsesActualSessionAssignment`
      - TC-F8.5.1-01b `features/classes/ClassCalendarPages.test.tsx › TC-F8.5.1-01b, TC-F8.6.1-01b, TC-F8.6.1-03b: đi vào buổi đượ`
    - AC-F8.5.1-02 Buổi có người dạy thay (BR-F8.5-01)
      - TC-F8.5.1-02a `ClassApiIntegrationTest#trainerCalendarUsesActualSessionAssignment`
    - AC-F8.5.1-03 Không có lớp (BR-F8.5-01)
      - TC-F8.5.1-03a `ClassApiIntegrationTest#trainerCalendarUsesActualSessionAssignment`
    - AC-F8.5.1-04 Sai vai trò hoặc yêu cầu lịch người khác (BR-F8.5-02)
      - TC-F8.5.1-04a `ClassApiIntegrationTest#trainerCalendarUsesActualSessionAssignment`
- **UC-F8.6** Điểm danh học viên lớp học nhóm
  - **US-F8.6.1** Điểm danh học viên lớp học nhóm (#161) ✅ mọi AC có TC
    - AC-F8.6.1-01 Điểm danh lần đầu từ BOOKED (BR-F8.6-01, BR-F8.6-04, BR-F8.6-05)
      - TC-F8.6.1-01a `ClassApiIntegrationTest#attendanceHonorsAssignmentAndVietnameseDay`
      - TC-F8.6.1-01b `features/classes/ClassCalendarPages.test.tsx › TC-F8.5.1-01b, TC-F8.6.1-01b, TC-F8.6.1-03b: đi vào buổi đượ`
      - TC-F8.6.1-01c `ClassApiIntegrationTest#noShowOfSoftDeletedMemberIsRecordedWithoutPenalty`
    - AC-F8.6.1-02 Vắng mặt lần đầu đạt ngưỡng (BR-F8.6-03, BR-F8.3-02)
      - TC-F8.6.1-02a `ClassApiIntegrationTest#firstNoShowLocksAndCorrectionDoesNotReevaluateLock`
    - AC-F8.6.1-03 Check-in không thay điểm danh (BR-F8.6-02)
      - TC-F8.6.1-03a `ClassApiIntegrationTest#attendanceHonorsAssignmentAndVietnameseDay`
      - TC-F8.6.1-03b `features/classes/ClassCalendarPages.test.tsx › TC-F8.5.1-01b, TC-F8.6.1-01b, TC-F8.6.1-03b: đi vào buổi đượ`
    - AC-F8.6.1-04 Sai phân công hoặc chi nhánh (BR-F8.6-01)
      - TC-F8.6.1-04a `ClassApiIntegrationTest#attendanceHonorsAssignmentAndVietnameseDay`
    - AC-F8.6.1-05 Biên thời gian của huấn luyện viên (BR-F8.6-01, BR-F8.6-05)
      - TC-F8.6.1-05a `ClassApiIntegrationTest#attendanceHonorsAssignmentAndVietnameseDay`
    - AC-F8.6.1-06 Quản lý sửa sau hạn (BR-F8.6-01, BR-F8.6-05)
      - TC-F8.6.1-06a `ClassApiIntegrationTest#attendanceHonorsAssignmentAndVietnameseDay`
      - TC-F8.6.1-06b `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.6.1-06b: buổi đã qua ngày có liên kết sửa điểm danh, k`
      - TC-F8.6.1-06c `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.6.1-06c: buổi COMPLETED đã qua ngày vẫn mở được màn sử`
      - TC-F8.6.1-06d `ClassApiIntegrationTest#managementCalendarReturnsCompletedSessionsOfOwnBranch`
      - TC-F8.6.1-06e `ClassApiIntegrationTest#sharedCalendarsKeepHidingCompletedSessions`
      - TC-F8.6.1-06g `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.6.1-06g: M-04 tải buổi học từ API quản lý có đăng nhập`
      - TC-F8.6.1-06h `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.6.1-06h: API phòng lỗi (503) thì quản lý vẫn thấy lịch`
    - AC-F8.6.1-07 Sửa NO_SHOW không gỡ khóa (BR-F8.6-01, BR-F8.6-03)
      - TC-F8.6.1-07a `ClassApiIntegrationTest#firstNoShowLocksAndCorrectionDoesNotReevaluateLock`
    - AC-F8.6.1-08 Sửa ATTENDED không tạo hoặc kéo dài khóa (BR-F8.6-01, BR-F8.6-03)
      - TC-F8.6.1-08a `ClassApiIntegrationTest#firstNoShowLocksAndCorrectionDoesNotReevaluateLock`
    - AC-F8.6.1-09 Trạng thái không đủ điều kiện (BR-F8.6-05, BR-F8.6-06)
      - TC-F8.6.1-09a `ClassApiIntegrationTest#firstNoShowLocksAndCorrectionDoesNotReevaluateLock`
    - AC-F8.6.1-10 Gỡ khóa thủ công có audit (BR-F8-02)
      - TC-F8.6.1-10a `ClassApiIntegrationTest#firstNoShowLocksAndCorrectionDoesNotReevaluateLock`
      - TC-F8.6.1-10b `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.6.1-10b: tìm hội viên rồi xác nhận mới gỡ khóa đặt lớp`
      - TC-F8.6.1-10c `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.6.1-10c: đang chờ gỡ khóa mà rời trang rồi quay lại th`
      - TC-F8.6.1-10d `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-05m, TC-F8.6.1-10d: kết quả lưu, ngừng lịch lặp và`
    - AC-F8.6.1-11 Gỡ khóa sai quyền (BR-F8-02)
      - TC-F8.6.1-11a `ClassApiIntegrationTest#firstNoShowLocksAndCorrectionDoesNotReevaluateLock`
- **UC-F8.7** Quản lý lịch lặp lớp học và phân công huấn luyện viên
  - **US-F8.7.1** Quản lý lịch lặp và buổi riêng lẻ (#162) ✅ mọi AC có TC
    - AC-F8.7.1-01 Tạo lịch lặp hợp lệ (BR-F8.7-01, BR-F8.7-02, BR-F8.7-03, BR-F8-04)
      - TC-F8.7.1-01a `ClassApiIntegrationTest#scheduleApiCreatesReadsUpdatesDeactivatesAndChecksNumericFields`
      - TC-F8.7.1-01b `ClassApiIntegrationTest#managerListsClassTypes`
      - TC-F8.7.1-01c `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-01c: đang chờ tạo lịch lặp mà rời trang rồi quay l`
    - AC-F8.7.1-02 Sức chứa, giờ hoặc vai trò không hợp lệ (BR-F8.7-02)
      - TC-F8.7.1-02a `ClassApiIntegrationTest#validatesResourcesDatesCapacityAndRole`
      - TC-F8.7.1-02b `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-02b: thiếu dữ liệu thì không gửi yêu cầu tạo lịch`
      - TC-F8.7.1-02c `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-02c: giờ kết thúc không sửa là 18:00:00, sửa giờ b`
      - TC-F8.7.1-02d `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-02d: nhập năm 5 chữ số vào ngày của form lịch lặp `
    - AC-F8.7.1-03 Chặn xung đột thực tế (BR-F8.7-06)
      - TC-F8.7.1-03a `ClassApiIntegrationTest#recurringOverlapUsesActualWeekdaysNotJustIntersectingDateRanges`
      - TC-F8.7.1-03b `ClassApiIntegrationTest#recurringUpdateRejectsConflictWithItsOwnRescheduledSession`
      - TC-F8.7.1-03c `ClassApiIntegrationTest#scheduleRejectsConcreteRoomTrainerAndPtConflicts`
    - AC-F8.7.1-04 Cùng giờ nhưng khác ngày thực tế (BR-F8.7-06)
      - TC-F8.7.1-04a `ClassApiIntegrationTest#recurringOverlapUsesActualWeekdaysNotJustIntersectingDateRanges`
    - AC-F8.7.1-05 Sửa hoặc ngừng lịch không đổi buổi đã sinh (BR-F8.7-02, BR-F8.7-04)
      - TC-F8.7.1-05a `ClassApiIntegrationTest#scheduleGenerationIsIdempotentSnapshotsAndDeactivationPreserveSessions`
      - TC-F8.7.1-05b `ClassApiIntegrationTest#calendarsPreserveGeneratedClassTypeAfterScheduleEdit`
      - TC-F8.7.1-05c `ClassSessionTypeMigrationIntegrationTest#migrationBackfillsExistingSessionsAndAcceptsInsertsFromPreviousBackend`
      - TC-F8.7.1-05d `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-05d: sửa lịch lặp giữ loại lớp cũ và báo buổi đã s`
      - TC-F8.7.1-05e `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-05e: mở sửa lịch lặp khác khi đang chờ lưu thì lưu`
      - TC-F8.7.1-05f `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-05f: đang chờ lưu lịch lặp thì các ô của form đó k`
      - TC-F8.7.1-05g `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-05g: lịch lặp có giờ lẻ giây, chỉ sửa sức chứa thì`
      - TC-F8.7.1-05h `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-05h: ngừng lịch xong mà danh sách mới chưa về thì `
      - TC-F8.7.1-05i `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-05i: lưu lịch lặp xong mà danh sách tải lại lỗi th`
      - TC-F8.7.1-05j `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-05j: đang mở form sửa một lịch lặp mà ngừng chính `
      - TC-F8.7.1-05k `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-05k: lịch tải lại trong lúc form sửa lịch lặp đang`
      - TC-F8.7.1-05l `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-05l: sửa giờ bắt đầu rồi nhập lại đúng giờ đang hi`
      - TC-F8.7.1-05m `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-05m, TC-F8.6.1-10d: kết quả lưu, ngừng lịch lặp và`
    - AC-F8.7.1-06 Giảm sức chứa đúng biên (BR-F8.7-02, BR-F8.1-03)
      - TC-F8.7.1-06a `ClassApiIntegrationTest#changeCapacityRespectsOccupiedSeatsAndRoom`
    - AC-F8.7.1-07 Buổi không cho sửa sức chứa (BR-F8.7-02)
      - TC-F8.7.1-07a `ClassApiIntegrationTest#changeCapacityRejectsStartedCancelledOrForeignSessions`
      - TC-F8.7.1-07b `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-07b: sức chứa bị từ chối thì hiện nguyên câu của A`
      - TC-F8.7.1-07c `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-07c: đổi khoảng ngày khi đang chờ lưu thì tải lại `
      - TC-F8.7.1-07d `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-07d: đang chờ lưu sức chứa thì ô nhập của form đó `
      - TC-F8.7.1-07e `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-07e: lưu sức chứa xong mà lịch mới chưa về thì các`
      - TC-F8.7.1-07f `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-07f: sức chứa bị từ chối mà lịch mới chưa về thì f`
      - TC-F8.7.1-07g `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-07g: đang chờ lưu sức chứa mà rời trang rồi quay l`
      - TC-F8.7.1-07h `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-07h: đang chờ lưu sức chứa mà bấm Xem lịch lại thì`
      - TC-F8.7.1-07i `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-07i, TC-F8.7.1-11f: kết quả sửa sức chứa và hủy bu`
    - AC-F8.7.1-08 Quyền lịch lặp và buổi riêng lẻ (BR-F8-04)
      - TC-F8.7.1-08a `ClassApiIntegrationTest#staffCannotCrossBranchesAndMemberCannotReadOrCancelOthersBookings`
      - TC-F8.7.1-08b `ClassApiIntegrationTest#scheduleApiDistinguishesMissingOutOfScopeAndIneligibleResources`
      - TC-F8.7.1-08c `ClassApiIntegrationTest#changesPreserveBookingsUntilCancellationAndPublishRecipientSnapshot`
      - TC-F8.7.1-08d `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-08d: chủ chuỗi chỉ có phần buổi học, không có lịch`
      - TC-F8.7.1-08e `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-08e: chủ chuỗi đổi chi nhánh rồi quay lại khi yêu `
      - TC-F8.7.1-08f `ClassApiIntegrationTest#managementCalendarIsScopedByRoleAndBranch`
      - TC-F8.7.1-08g `ClassApiIntegrationTest#ownerCanFindAndCancelBookedSessionAfterBranchClosure`
    - AC-F8.7.1-09 Đổi phòng giữ chỗ (BR-F8.4-03, BR-F8.7-02, BR-F8.7-06)
      - TC-F8.7.1-09a `ClassApiIntegrationTest#changesPreserveBookingsUntilCancellationAndPublishRecipientSnapshot`
      - TC-F8.7.1-09b `ClassApiIntegrationTest#rejectsRoomCapacityAndActualTimeConflict`
    - AC-F8.7.1-10 Đổi giờ giữ chỗ (BR-F8-03, BR-F8.8-02)
      - TC-F8.7.1-10a `ClassApiIntegrationTest#changesPreserveBookingsUntilCancellationAndPublishRecipientSnapshot`
      - TC-F8.7.1-10b `ClassApiIntegrationTest#rejectsRoomCapacityAndActualTimeConflict`
      - TC-F8.7.1-10c `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-10c: đổi giờ gửi giờ Việt Nam và tải lại lịch`
      - TC-F8.7.1-10d `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-10d: mở form đổi buổi khác khi đang chờ lưu thì lư`
      - TC-F8.7.1-10e `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-10e: tải lại lịch lỗi (503) rồi bấm Thử lại thì fo`
      - TC-F8.7.1-10f `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-10f: buổi qua nửa đêm (23:30 đến 00:30 hôm sau) đổ`
      - TC-F8.7.1-10g `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-10g: buổi có giờ lẻ giây, chỉ sửa giờ kết thúc thì`
      - TC-F8.7.1-10h `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-10h: chỉ đổi ngày của buổi qua nửa đêm thì ngày kế`
      - TC-F8.7.1-10i `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-10i: giờ kết thúc không sau giờ bắt đầu, hoặc ngày`
      - TC-F8.7.1-10j `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-10j: mở form đổi giờ trước giờ bắt đầu nhưng bấm l`
      - TC-F8.7.1-10k `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-10k: lịch tải lại trong lúc form đổi giờ đang mở t`
      - TC-F8.7.1-10l `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-10l: sửa giờ bắt đầu rồi nhập lại đúng giờ đang hi`
      - TC-F8.7.1-10m `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-10m: nhập năm 5 chữ số vào ngày của form đổi giờ t`
    - AC-F8.7.1-11 Hủy buổi không phạt (BR-F8.7-05)
      - TC-F8.7.1-11a `ClassApiIntegrationTest#changesPreserveBookingsUntilCancellationAndPublishRecipientSnapshot`
      - TC-F8.7.1-11b `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-11b: hủy buổi phải xác nhận trước khi gửi`
      - TC-F8.7.1-11c `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-11c: hủy buổi xong mà lịch mới chưa về thì buổi đã`
      - TC-F8.7.1-11d `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-11d: mở hộp thoại hủy trước giờ bắt đầu nhưng bấm `
      - TC-F8.7.1-11e `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-11e: đang chờ hủy buổi mà rời trang rồi quay lại t`
      - TC-F8.7.1-11f `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-07i, TC-F8.7.1-11f: kết quả sửa sức chứa và hủy bu`
    - AC-F8.7.1-12 Lỗi xử lý thông báo không đảo ngược thay đổi (BR-F8.4-03, BR-F8-03, BR-F8.7-05)
      - TC-F8.7.1-12a `ClassApiIntegrationTest#notificationFailureIsIsolatedAndRollbackDoesNotPublish`
    - AC-F8.7.1-13 Màn quản lý hiện sĩ số và giới hạn sức chứa (BR-F8.7-02, BR-F8.1-03)
      - TC-F8.7.1-13a `ClassApiIntegrationTest#managementCalendarReturnsCapacityAndOccupiedWhilePublicAndTrainerStayScoped`
      - TC-F8.7.1-13b `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-13b: thẻ buổi hiện sĩ số và form sửa sức chứa điền`
- **UC-F8.8** Sinh buổi học từ lịch lặp
  - **US-F8.8.1** Sinh buổi học từ lịch lặp (#163) ✅ mọi AC có TC
    - AC-F8.8.1-01 Sinh đúng thứ, dữ liệu và múi giờ (BR-F8.8-01, BR-F8.8-03)
      - TC-F8.8.1-01a `ClassApiIntegrationTest#scheduleGenerationIsIdempotentSnapshotsAndDeactivationPreserveSessions`
    - AC-F8.8.1-02 Chạy lại hoặc chạy đồng thời (BR-F8.8-02)
      - TC-F8.8.1-02a `ClassApiIntegrationTest#concurrentGenerationAndChangedSessionDoNotCreateDuplicates`
    - AC-F8.8.1-03 Lịch ngoài hiệu lực hoặc đã ngừng (BR-F8.8-01)
      - TC-F8.8.1-03a `ClassApiIntegrationTest#generationSkipsInactiveAndOutOfValidityDates`
    - AC-F8.8.1-04 Sinh lại sau khi buổi đổi giờ (BR-F8.8-02)
      - TC-F8.8.1-04a `ClassApiIntegrationTest#concurrentGenerationAndChangedSessionDoNotCreateDuplicates`
    - AC-F8.8.1-05 Tài nguyên không còn dùng được (BR-F8.8-01, BR-F8.8-03, BR-F8.7-06)
      - TC-F8.8.1-05a `ClassApiIntegrationTest#generationRejectsInactiveRoomAndSkipsOnlyConflictingDate`

### F9

- **UC-F9.1** Khai báo lịch rảnh và xem lịch dạy
  - **US-F9.1.1** Lịch rảnh và lịch dạy (#164) ✅ mọi AC có TC
    - AC-F9.1.1-01 Khai báo khung rảnh hợp lệ (BR-F9.1)
      - TC-F9.1.1-01a `TrainerAvailabilityApiIntegrationTest#createAvailabilityTakesTrainerFromTokenAndPreservesVnTime`
      - TC-F9.1.1-01b `TrainerAvailabilityApiIntegrationTest#readSqlSeededTimeColumnWithoutTimezoneShift`
      - TC-F9.1.1-01c `features/trainer/pages/TrainerAvailabilityPage.test.tsx › TC-F9.1.1-01c: hiện khung rảnh theo thứ, thêm khung hợp lệ g`
      - TC-F9.1.1-01d `features/trainer/pages/TrainerAvailabilityPage.test.tsx › TC-F9.1.1-01d: đang thêm khung mà chuyển màn rồi quay lại th`
    - AC-F9.1.1-02 Dữ liệu sai bị từ chối
      - TC-F9.1.1-02a `TrainerAvailabilityApiIntegrationTest#invalidInputReturns400`
      - TC-F9.1.1-02b `features/trainer/pages/TrainerAvailabilityPage.test.tsx › TC-F9.1.1-02b: thiếu thứ hoặc giờ kết thúc không sau giờ bắt`
    - AC-F9.1.1-03 Hai khung của cùng một PT không chồng nhau (BR-F9.14)
      - TC-F9.1.1-03a `TrainerAvailabilityTest#overlapsHalfOpenSameDay`
      - TC-F9.1.1-03b `TrainerAvailabilityApiIntegrationTest#overlapSameTrainerIs422ButAdjacentOrOtherTrainerIs201`
      - TC-F9.1.1-03c `TrainerAvailabilityApiIntegrationTest#updateOverlapSameTrainerIs422`
      - TC-F9.1.1-03d `features/trainer/pages/TrainerAvailabilityPage.test.tsx › TC-F9.1.1-03d: khung chồng lên khung đã có thì hiện đúng câu`
      - TC-F9.1.1-03e `features/trainer/pages/TrainerAvailabilityPage.test.tsx › TC-F9.1.1-03e: đang thêm khung mà chuyển màn rồi quay lại, A`
    - AC-F9.1.1-04 Khung liền kề hoặc khác thứ không bị coi là chồng (BR-F9.14)
      - TC-F9.1.1-04a `TrainerAvailabilityTest#overlapsHalfOpenSameDay`
      - TC-F9.1.1-04b `TrainerAvailabilityApiIntegrationTest#overlapSameTrainerIs422ButAdjacentOrOtherTrainerIs201`
    - AC-F9.1.1-05 Hai PT khác nhau được trùng giờ (BR-F9.14)
      - TC-F9.1.1-05a `TrainerAvailabilityApiIntegrationTest#overlapSameTrainerIs422ButAdjacentOrOtherTrainerIs201`
    - AC-F9.1.1-06 Sửa khung rảnh của mình (BR-F9.1)
      - TC-F9.1.1-06a `TrainerAvailabilityApiIntegrationTest#updateOverlapSameTrainerIs422`
      - TC-F9.1.1-06b `TrainerAvailabilityApiIntegrationTest#updateNarrowBlockedByFutureBookedButWidenAllowed`
      - TC-F9.1.1-06c `features/trainer/pages/TrainerAvailabilityPage.test.tsx › TC-F9.1.1-06c: bấm Sửa điền sẵn khung, lưu gửi PUT đúng mã k`
      - TC-F9.1.1-06d `features/trainer/pages/TrainerAvailabilityPage.test.tsx › TC-F9.1.1-06d: đang lưu khung thì không mở sửa khung khác, đ`
      - TC-F9.1.1-06e `features/trainer/pages/TrainerAvailabilityPage.test.tsx › TC-F9.1.1-06e: đang lưu khung thì không xóa được khung đó`
      - TC-F9.1.1-06f `features/trainer/pages/TrainerAvailabilityPage.test.tsx › TC-F9.1.1-06f: sửa một giờ của khung có phần giây thì giờ kh`
      - TC-F9.1.1-06g `features/trainer/pages/TrainerAvailabilityPage.test.tsx › TC-F9.1.1-06g: khung có hai giờ chỉ lệch nhau phần giây, chỉ`
      - TC-F9.1.1-06h `features/trainer/pages/TrainerAvailabilityPage.test.tsx › TC-F9.1.1-06h: đang lưu khung mà chuyển màn rồi quay lại thì`
      - TC-F9.1.1-06i `features/trainer/pages/TrainerAvailabilityPage.test.tsx › TC-F9.1.1-06i: lưu khung bị API từ chối (422) lúc đang ở màn`
    - AC-F9.1.1-07 Không xóa hoặc thu hẹp khung đang có buổi đã đặt (BR-F9.15)
      - TC-F9.1.1-07a `TrainerAvailabilityTest#vnTimezoneBoundaryAtEarlyMorning`
      - TC-F9.1.1-07b `TrainerAvailabilityTest#adjacentSlotBoundaryDoesNotOverlap`
      - TC-F9.1.1-07c `TrainerAvailabilityApiIntegrationTest#deleteBlockedByFutureBookedOtherwiseHardDeletesAndAudits`
      - TC-F9.1.1-07d `TrainerAvailabilityApiIntegrationTest#updateNarrowBlockedByFutureBookedButWidenAllowed`
      - TC-F9.1.1-07e `TrainerAvailabilityApiIntegrationTest#vnTimezoneEarlyMorningBlocksCorrectVnWeekday`
      - TC-F9.1.1-07f `features/trainer/pages/TrainerAvailabilityPage.test.tsx › TC-F9.1.1-07f: xóa khung đang có hội viên đặt thì hiện đúng `
      - TC-F9.1.1-07g `features/trainer/pages/TrainerAvailabilityPage.test.tsx › TC-F9.1.1-07g: đang xóa khung mà chuyển màn rồi quay lại thì`
    - AC-F9.1.1-08 Buổi đã xong hoặc đã hủy không chặn việc xóa khung (BR-F9.15)
      - TC-F9.1.1-08a `TrainerAvailabilityApiIntegrationTest#pastOrNonBookedSessionsDoNotBlockDelete`
      - TC-F9.1.1-08b `features/trainer/pages/TrainerAvailabilityPage.test.tsx › TC-F9.1.1-08b: xóa khung không còn buổi đã đặt thì gọi DELET`
      - TC-F9.1.1-08c `features/trainer/pages/TrainerAvailabilityPage.test.tsx › TC-F9.1.1-08c: đang xóa khung thì không mở sửa khung đó, để `
      - TC-F9.1.1-08d `features/trainer/pages/TrainerAvailabilityPage.test.tsx › TC-F9.1.1-08d: đang xóa khung mà form sửa khung đó còn mở th`
      - TC-F9.1.1-08e `features/trainer/pages/TrainerAvailabilityPage.test.tsx › TC-F9.1.1-08e: xóa khung đã không còn trên máy chủ (404) thì`
      - TC-F9.1.1-08f `features/trainer/pages/TrainerAvailabilityPage.test.tsx › TC-F9.1.1-08f: xóa xong mà danh sách mới chưa về thì khung v`
      - TC-F9.1.1-08g `features/trainer/pages/TrainerAvailabilityPage.test.tsx › TC-F9.1.1-08g: lưu khung bị từ chối rồi xóa chính khung đó t`
    - AC-F9.1.1-09 Xem lịch dạy gồm khung rảnh, buổi PT và lớp nhóm (BR-F9.1)
      - TC-F9.1.1-09a `TrainerAvailabilityApiIntegrationTest#trainerScheduleReturnsAvailabilitiesPtAndAssignedClassSessionsInVnRange`
      - TC-F9.1.1-09b `features/trainer/pages/TrainerSchedulePage.test.tsx › TC-F9.1.1-09b: xem tuần hiện tại gồm khung rảnh, buổi PT và `
      - TC-F9.1.1-09c `features/trainer/pages/TrainerSchedulePage.test.tsx › TC-F9.1.1-09c: trang mở sẵn qua 00:00 thứ Hai thì nút Tuần n`
      - TC-F9.1.1-09d `features/trainer/pages/TrainerSchedulePage.test.tsx › TC-F9.1.1-09d: tải lại lịch lỗi sau khi xác nhận thì vẫn giữ`
      - TC-F9.1.1-09e `features/trainer/pages/TrainerAvailabilityPage.test.tsx › TC-F9.1.1-09e: khung rảnh lưu xong lúc đang xem Lịch dạy thì`
    - AC-F9.1.1-10 PT chỉ thao tác trên lịch của mình (BR-F9.1)
      - TC-F9.1.1-10a `TrainerAvailabilityApiIntegrationTest#otherTrainerIs403AndMissingSlotIs404`
    - AC-F9.1.1-11 Từ chối người không phải PT
      - TC-F9.1.1-11a `TrainerAvailabilityApiIntegrationTest#nonTrainerCannotAccessPtEndpoints`
      - TC-F9.1.1-11b `TrainerAvailabilityApiIntegrationTest#anonymousIs401AndInactiveTrainerIs403`
      - TC-F9.1.1-11c `features/trainer/pages/TrainerAvailabilityPage.test.tsx › TC-F9.1.1-11c: người không phải PT mở trang thì hiện đúng câ`
      - TC-F9.1.1-11d `features/trainer/pages/TrainerSchedulePage.test.tsx › TC-F9.1.1-11d: người không phải PT mở lịch dạy thì hiện đúng`
- **UC-F9.2** Đặt buổi PT
  - **US-F9.2.1** Đặt buổi PT (#165) ✅ mọi AC có TC
    - AC-F9.2.1-01 Đặt buổi hợp lệ chỉ giữ chỗ, không trừ buổi (BR-F9.5)
      - TC-F9.2.1-01a `PtSessionBookingApiIntegrationTest#bookSuccess`
      - TC-F9.2.1-01b `PtSessionBookingApiIntegrationTest#acceptsSrsDraftFieldNames`
      - TC-F9.2.1-01c `PtSessionBookingApiIntegrationTest#chainWidePtPackageIsUsable`
      - TC-F9.2.1-01d `PtSessionBookingApiIntegrationTest#sessionBranchIsTrainerBranch`
      - TC-F9.2.1-01e `features/trainer/pages/MemberPtPage.test.tsx › TC-F9.2.1-01e: đặt buổi gửi giờ Việt Nam và báo thành công`
      - TC-F9.2.1-01f `features/trainer/pages/MemberPtPage.test.tsx › TC-F9.2.1-01f: đặt xong sau khi đã chuyển tab thì Buổi của t`
      - TC-F9.2.1-01g `features/trainer/pages/MemberPtPage.test.tsx › TC-F9.2.1-01g: đổi giờ khi đang chờ đặt thì đặt xong không x`
      - TC-F9.2.1-01h `features/trainer/pages/MemberPtPage.test.tsx › TC-F9.2.1-01h: đổi ngày khi đang chờ đặt thì đặt xong vẫn gi`
      - TC-F9.2.1-01i `features/trainer/pages/MemberPtPage.test.tsx › TC-F9.2.1-01i: đặt xong lúc đang xem tab Tiến độ thì tab đó `
    - AC-F9.2.1-02 Chỉ đặt trong giờ PT rảnh (BR-F9.2)
      - TC-F9.2.1-02a `TrainerAvailabilityApiIntegrationTest#memberReadsTrainerAvailabilitiesAndInvalidCases`
      - TC-F9.2.1-02b `PtSessionBookingApiIntegrationTest#outsideAvailability`
      - TC-F9.2.1-02c `features/trainer/pages/MemberPtPage.test.tsx › TC-F9.2.1-02c: giờ rảnh có giây lẻ hiện cả giây, để giờ hiện`
    - AC-F9.2.1-03 Đặt sát giờ bị từ chối, đúng mốc thì được
      - TC-F9.2.1-03a `PtSessionBookingApiIntegrationTest#exactlyTwelveHoursAhead`
      - TC-F9.2.1-03b `PtSessionBookingApiIntegrationTest#elevenHoursFiftyNineMinutesAhead`
    - AC-F9.2.1-04 Số giờ tối thiểu đọc từ cấu hình
      - TC-F9.2.1-04a `PtSessionBookingApiIntegrationTest#leadHoursReadFromConfig`
    - AC-F9.2.1-05 Không trùng lịch của PT (BR-F9.3)
      - TC-F9.2.1-05a `PtSessionBookingApiIntegrationTest#overlapsTrainerPtSession`
      - TC-F9.2.1-05b `PtSessionBookingApiIntegrationTest#adjacentOrCancelledDoesNotBlock`
      - TC-F9.2.1-05c `PtSessionBookingApiIntegrationTest#overlapsTrainerClassSession`
      - TC-F9.2.1-05d `PtSessionBookingApiIntegrationTest#overlapsRescheduledClassSession`
      - TC-F9.2.1-05e `PtSessionBookingApiIntegrationTest#overlapsTrainerScheduleNotYetGenerated`
      - TC-F9.2.1-05f `PtSessionBookingApiIntegrationTest#skippedOccurrenceInsideGenerationWindowDoesNotBlock`
      - TC-F9.2.1-05g `PtSessionConcurrencyIntegrationTest#bookingRacesClassReschedule`
    - AC-F9.2.1-06 Không trùng lịch của hội viên (BR-F9.3)
      - TC-F9.2.1-06a `PtSessionBookingApiIntegrationTest#overlapsMemberPtSessionWithOtherTrainer`
      - TC-F9.2.1-06b `PtSessionBookingApiIntegrationTest#overlapsMemberClassBooking`
    - AC-F9.2.1-07 Phải có gói PT đang hiệu lực (BR-F9.4)
      - TC-F9.2.1-07a `PtSessionBookingApiIntegrationTest#noUsablePtPackage`
      - TC-F9.2.1-07b `PtSessionBookingApiIntegrationTest#inactiveMember`
    - AC-F9.2.1-08 Không đặt quá số buổi còn lại, kể cả buổi đã qua giờ chưa xác nhận (BR-F9.4)
      - TC-F9.2.1-08a `PtSessionBookingApiIntegrationTest#bookedEnoughSessions`
      - TC-F9.2.1-08b `PtSessionBookingApiIntegrationTest#pastUnconfirmedSessionBlocksBooking`
      - TC-F9.2.1-08c `PtSessionBookingApiIntegrationTest#vd23PastMorningBlocksEveningAndConfirmExpiresPackage`
      - TC-F9.2.1-08d `PtSessionBookingApiIntegrationTest#twoRemainingWithOnePastUnconfirmedAllowsExactlyOneMore`
      - TC-F9.2.1-08e `PtSessionConcurrencyIntegrationTest#lastSessionRace`
    - AC-F9.2.1-09 Còn chỗ khi số buổi `BOOKED` ít hơn số buổi còn lại (BR-F9.4)
      - TC-F9.2.1-09a `PtSessionBookingApiIntegrationTest#twoRemainingWithOnePastUnconfirmedAllowsExactlyOneMore`
      - TC-F9.2.1-09b `PtSessionBookingApiIntegrationTest#cancelOnTimeFreesQuotaForRebooking`
    - AC-F9.2.1-10 Hai yêu cầu cùng lúc cho một giờ
      - TC-F9.2.1-10a `PtSessionConcurrencyIntegrationTest#trainerSlotTakenWhileWaitingIs409`
      - TC-F9.2.1-10b `PtSessionConcurrencyIntegrationTest#memberSlotTakenWhileWaitingIs409`
      - TC-F9.2.1-10c `PtSessionConcurrencyIntegrationTest#twoMembersRaceForSameTrainerSlot`
      - TC-F9.2.1-10d `PtSessionConcurrencyIntegrationTest#sameMemberRacesTwoTrainers`
      - TC-F9.2.1-10e `PtSessionConcurrencyIntegrationTest#lastSessionRace`
      - TC-F9.2.1-10f `PtSessionConcurrencyIntegrationTest#bookingRacesClassReschedule`
      - TC-F9.2.1-10h `features/trainer/pages/MemberPtPage.test.tsx › TC-F9.2.1-10h: đang chờ đặt mà chuyển tab rồi quay lại thì f`
      - TC-F9.2.1-10i `features/trainer/pages/MemberPtPage.test.tsx › TC-F9.2.1-10i: đặt bị từ chối (409) lúc đang ở tab khác thì `
      - TC-F9.2.1-10j `features/trainer/pages/MemberPtPage.test.tsx › TC-F9.2.1-10j: đang chờ đặt mà rời trang rồi quay lại thì fo`
      - TC-F9.2.1-10k `features/trainer/pages/MemberPtPage.test.tsx › TC-F9.2.1-10k: đang chờ đặt mà đổi sang huấn luyện viên khác`
      - TC-F9.2.1-10l `features/trainer/pages/MemberPtPage.test.tsx › TC-F9.2.1-10l: đang chờ đặt mà rời trang, quay lại thì danh `
    - AC-F9.2.1-11 Dữ liệu sai, PT không tồn tại
      - TC-F9.2.1-11a `TrainerAvailabilityApiIntegrationTest#memberReadsTrainerAvailabilitiesAndInvalidCases`
      - TC-F9.2.1-11b `PtSessionBookingApiIntegrationTest#invalidInput`
      - TC-F9.2.1-11c `PtSessionBookingApiIntegrationTest#trainerNotFound`
      - TC-F9.2.1-11d `features/trainer/pages/MemberPtPage.test.tsx › TC-F9.2.1-11d: bấm Đặt buổi khi chưa nhập giờ thì nhắc nhập,`
      - TC-F9.2.1-11e `features/trainer/pages/MemberPtPage.test.tsx › TC-F9.2.1-11e: nhập năm 5 chữ số vào ngày tập thì báo ngày k`
    - AC-F9.2.1-12 Từ chối người không được đặt
      - TC-F9.2.1-12a `TrainerAvailabilityApiIntegrationTest#memberReadsTrainerAvailabilitiesAndInvalidCases`
      - TC-F9.2.1-12b `PtSessionBookingApiIntegrationTest#nonMemberIsForbidden`
      - TC-F9.2.1-12c `PtSessionBookingApiIntegrationTest#anonymousIs401`
    - AC-F9.2.1-13 Danh sách huấn luyện viên đang hoạt động theo chi nhánh
      - TC-F9.2.1-13a `PtAuxiliaryApiIntegrationTest#memberListsActiveTrainers`
      - TC-F9.2.1-13b `PtAuxiliaryApiIntegrationTest#branchManagerListsOwnBranchTrainersOnly`
      - TC-F9.2.1-13c `PtAuxiliaryApiIntegrationTest#superAdminListsAllOrFilteredTrainers`
    - AC-F9.2.1-14 Phân quyền và kiểm tra tham số danh sách huấn luyện viên
      - TC-F9.2.1-14a `PtAuxiliaryApiIntegrationTest#trainersEndpointRejectsUnauthorizedRoles`
      - TC-F9.2.1-14b `PtAuxiliaryApiIntegrationTest#trainersEndpointValidatesBranchId`
    - AC-F9.2.1-15 Chọn chi nhánh khi đặt buổi PT bằng gói toàn chuỗi (BR-F9.2, BR-F18-11)
      - TC-F9.2.1-15a `features/trainer/pages/MemberPtPage.test.tsx › TC-F9.2.1-15a: gói PT toàn chuỗi hiện ô chọn chi nhánh và ch`
- **UC-F9.3** Xác nhận buổi PT đã diễn ra
  - **US-F9.3.1** Xác nhận buổi PT đã diễn ra (#166) ✅ mọi AC có TC
    - AC-F9.3.1-01 Xác nhận buổi đã diễn ra, trừ một buổi (BR-F9.6)
      - TC-F9.3.1-01a `PtSessionCompletionApiIntegrationTest#confirmSuccess`
      - TC-F9.3.1-01b `PtSessionCompletionApiIntegrationTest#notFound`
      - TC-F9.3.1-01b `features/trainer/pages/StaffPtSessionsPage.test.tsx › TC-F9.3.1-11b, TC-F9.3.1-01b, TC-F9.3.1-08b: quản lý mở tab `
      - TC-F9.3.1-01c `features/trainer/pages/TrainerSchedulePage.test.tsx › TC-F9.3.1-01c: buổi PT đã tới giờ trong ngày có nút Đã diễn `
      - TC-F9.3.1-01e `features/trainer/pages/TrainerSchedulePage.test.tsx › TC-F9.3.1-01e: đổi tuần khi đang chờ xác nhận thì tải lại đú`
      - TC-F9.3.1-01f `features/trainer/pages/TrainerSchedulePage.test.tsx › TC-F9.3.1-01f: buổi A đang chờ xác nhận thì vẫn khóa dù buổi`
      - TC-F9.3.1-01g `features/trainer/pages/TrainerSchedulePage.test.tsx › TC-F9.3.1-01g: chuyển màn rồi quay lại khi đang chờ xác nhận`
    - AC-F9.3.1-02 Hoa hồng chốt lúc xác nhận và không đổi về sau (BR-F9.8)
      - TC-F9.3.1-02a `PtCommissionTest#formula`
      - TC-F9.3.1-02b `PtCommissionTest#missingDataGivesZero`
      - TC-F9.3.1-02c `PtCommissionTest#invalidTotalSessions`
      - TC-F9.3.1-02d `PtSessionCompletionApiIntegrationTest#confirmSuccess`
      - TC-F9.3.1-02e `PtSessionCompletionApiIntegrationTest#commissionRoundsHalfUpAndIsFrozen`
      - TC-F9.3.1-02f `PtSessionCompletionApiIntegrationTest#commissionUsesNetPrice`
      - TC-F9.3.1-02g `PtSessionCompletionApiIntegrationTest#nullRateGivesZeroCommission`
    - AC-F9.3.1-03 Chưa tới giờ bắt đầu thì không xác nhận được
      - TC-F9.3.1-03a `PtSessionCompletionApiIntegrationTest#beforeStartRejected`
      - TC-F9.3.1-03b `features/trainer/pages/TrainerSchedulePage.test.tsx › TC-F9.3.1-03b: buổi PT chưa tới giờ bắt đầu thì không hiện n`
      - TC-F9.3.1-03c `features/trainer/pages/TrainerSchedulePage.test.tsx › TC-F9.3.1-03c: trang mở sẵn tự hiện nút khi tới giờ bắt đầu `
    - AC-F9.3.1-04 Không xác nhận hai lần (BR-F9.6)
      - TC-F9.3.1-04a `PtSessionCompletionApiIntegrationTest#secondTimeRejected`
      - TC-F9.3.1-04b `PtSessionCompletionApiIntegrationTest#cancelledRejected`
      - TC-F9.3.1-04c `PtSessionCompletionApiIntegrationTest#leftoverSessionOnUsedUpPackage`
      - TC-F9.3.1-04d `features/trainer/pages/TrainerSchedulePage.test.tsx › TC-F9.3.1-04d: xác nhận xong mà lịch mới chưa về thì buổi đã`
    - AC-F9.3.1-05 Hai thao tác cùng lúc chỉ trừ một lần
      - TC-F9.3.1-05a `PtSessionCompletionConcurrencyIntegrationTest#sessionCompletedWhileWaitingIs409`
      - TC-F9.3.1-05b `PtSessionCompletionConcurrencyIntegrationTest#doubleConfirmRace`
      - TC-F9.3.1-05c `PtSessionCompletionConcurrencyIntegrationTest#confirmVersusNoShowRace`
      - TC-F9.3.1-05d `PtSessionCompletionConcurrencyIntegrationTest#lastSessionRace`
      - TC-F9.3.1-05e `PtSessionCompletionConcurrencyIntegrationTest#confirmLastRacesMemberCancellingFuture`
      - TC-F9.3.1-05f `features/trainer/pages/TrainerSchedulePage.test.tsx › TC-F9.3.1-05f: thao tác khác vừa cập nhật buổi (409) thì hiệ`
      - TC-F9.3.1-05g `features/trainer/pages/TrainerSchedulePage.test.tsx › TC-F9.3.1-05g: yêu cầu xác nhận bị từ chối (409) lúc đang ở `
      - TC-F9.3.1-05h `features/trainer/pages/TrainerSchedulePage.test.tsx › TC-F9.3.1-05h: xác nhận bị từ chối mà lịch mới chưa về thì b`
      - TC-F9.3.1-05i `features/trainer/pages/TrainerSchedulePage.test.tsx › TC-F9.3.1-05i: hai buổi cùng bị từ chối thì hiện đủ thông bá`
    - AC-F9.3.1-06 Buổi cuối thì gói hết hạn và gói nối tiếp được kích hoạt ngay (BR-F9.7)
      - TC-F9.3.1-06a `PtSessionCompletionApiIntegrationTest#lastSessionExpiresAndPullsNextPackage`
      - TC-F9.3.1-06b `PtSessionCompletionApiIntegrationTest#overdueUpcomingKeepsItsDates`
      - TC-F9.3.1-06c `PtSessionCompletionApiIntegrationTest#noShowOnLastSessionPullsNextPackage`
      - TC-F9.3.1-06d `PtSessionCompletionApiIntegrationTest#futureSessionsMoveToNextPackage`
      - TC-F9.3.1-06e `PtSessionCompletionApiIntegrationTest#extraSessionsCancelledWhenNextPackageTooSmall`
      - TC-F9.3.1-06f `PtSessionCompletionApiIntegrationTest#sessionsBeyondNextPackageEndAreCancelled`
      - TC-F9.3.1-06g `PtSessionCompletionApiIntegrationTest#pastUnconfirmedSessionLeftAlone`
      - TC-F9.3.1-06h `PtSessionCompletionApiIntegrationTest#otherMembersSessionsUntouched`
    - AC-F9.3.1-07 Buổi cuối nhưng không có gói nối tiếp
      - TC-F9.3.1-07a `PtSessionCompletionApiIntegrationTest#lastSessionWithoutNextPackage`
      - TC-F9.3.1-07b `PtSessionCompletionApiIntegrationTest#futureSessionsCancelledWithoutNextPackage`
    - AC-F9.3.1-08 Hội viên vắng mặt vẫn bị trừ buổi, không có hoa hồng (BR-F9.18, BR-F9.8)
      - TC-F9.3.1-08a `PtSessionCompletionApiIntegrationTest#noShowDeductsWithoutCommission`
      - TC-F9.3.1-08b `PtSessionCompletionApiIntegrationTest#noShowOnLastSessionPullsNextPackage`
      - TC-F9.3.1-08b `features/trainer/pages/StaffPtSessionsPage.test.tsx › TC-F9.3.1-11b, TC-F9.3.1-01b, TC-F9.3.1-08b: quản lý mở tab `
      - TC-F9.3.1-08c `PtSessionCompletionApiIntegrationTest#managerNoShowAfterDeadline`
      - TC-F9.3.1-08d `features/trainer/pages/TrainerSchedulePage.test.tsx › TC-F9.3.1-08d: nút Hội viên vắng gọi PATCH no-show và báo đã`
      - TC-F9.3.1-08e `features/trainer/pages/TrainerSchedulePage.test.tsx › TC-F9.3.1-08e: buổi A xong trong lúc hộp thoại ghi vắng của `
    - AC-F9.3.1-09 Hạn xác nhận 23:59 cùng ngày (BR-F9.19)
      - TC-F9.3.1-09a `PtSessionCompletionApiIntegrationTest#trainerAt2359Allowed`
      - TC-F9.3.1-09b `PtSessionCompletionApiIntegrationTest#trainerAtMidnightRejected`
      - TC-F9.3.1-09c `PtSessionCompletionApiIntegrationTest#managerAfterDeadlineAllowedWithAudit`
      - TC-F9.3.1-09d `PtSessionCompletionApiIntegrationTest#managerNoShowAfterDeadline`
      - TC-F9.3.1-09e `PtSessionCompletionApiIntegrationTest#managerConfirmsOnPackageExpiredByDate`
      - TC-F9.3.1-09f `features/trainer/pages/TrainerSchedulePage.test.tsx › TC-F9.3.1-09f: buổi PT BOOKED đã qua 23:59 ngày tập thì ẩn n`
      - TC-F9.3.1-09g `features/trainer/pages/TrainerSchedulePage.test.tsx › TC-F9.3.1-09g: hộp thoại xác nhận mở trước 00:00 mà bấm sau `
      - TC-F9.3.1-09h `features/trainer/pages/TrainerSchedulePage.test.tsx › TC-F9.3.1-09h: hộp thoại ghi vắng mở trước 00:00 mà bấm sau `
    - AC-F9.3.1-10 Chỉ PT được phân công mới xác nhận (BR-F9.9)
      - TC-F9.3.1-10a `PtSessionCompletionApiIntegrationTest#otherTrainerForbidden`
      - TC-F9.3.1-10b `PtSessionCompletionApiIntegrationTest#otherBranchManagerForbidden`
      - TC-F9.3.1-10c `PtSessionCompletionApiIntegrationTest#otherRolesForbidden`
    - AC-F9.3.1-11 Quản lý chi nhánh xem danh sách buổi PT quá hạn chưa xác nhận (BR-F9.19)
      - TC-F9.3.1-11a `PtAuxiliaryApiIntegrationTest#managerListsOverdueUnconfirmedPtSessions`
      - TC-F9.3.1-11b `PtAuxiliaryApiIntegrationTest#sameDaySessionBeforeMidnightIsNotOverdue`
      - TC-F9.3.1-11b `features/trainer/pages/StaffPtSessionsPage.test.tsx › TC-F9.3.1-11b, TC-F9.3.1-01b, TC-F9.3.1-08b: quản lý mở tab `
    - AC-F9.3.1-12 Chỉ quản lý chi nhánh được xem buổi PT quá hạn chưa xác nhận (BR-F9.19)
      - TC-F9.3.1-12a `PtAuxiliaryApiIntegrationTest#overdueEndpointRestrictsToBranchManager`
      - TC-F9.3.1-12b `features/trainer/pages/StaffPtSessionsPage.test.tsx › TC-F9.7.1-13b, TC-F9.7.1-04b, TC-F9.3.1-12b: lễ tân xem buổi`
- **UC-F9.4** Soạn giáo án
  - **US-F9.4.1** Soạn giáo án (#167) ✅ mọi AC có TC
    - AC-F9.4.1-01 Soạn giáo án cho học viên có buổi PT với mình (BR-F9.10)
      - TC-F9.4.1-01a `WorkoutPlanApiIntegrationTest#createSuccess`
      - TC-F9.4.1-01b `WorkoutPlanApiIntegrationTest#datesAreOptional`
      - TC-F9.4.1-01c `WorkoutPlanApiIntegrationTest#listPlans`
      - TC-F9.4.1-01d `TrainerStudentAccessIntegrationTest#ptSessionNotCancelledCounts`
      - TC-F9.4.1-01e `TrainerStudentAccessIntegrationTest#futureBookedPtSessionAllowsAccessAndListsStudent`
      - TC-F9.4.1-01f `TrainerStudentAccessIntegrationTest#otherBranchButTaughtIsAllowed`
      - TC-F9.4.1-01g `TrainerStudentAccessIntegrationTest#myStudents`
      - TC-F9.4.1-01h `features/trainer/pages/TrainerStudentsPage.test.tsx › TC-F9.4.1-01h: chọn học viên, xem và tạo giáo án, lỗi 400 dư`
      - TC-F9.4.1-01i `features/trainer/pages/TrainerStudentsPage.test.tsx › TC-F9.4.1-01i: phụ đề nói đúng phạm vi học viên là người có `
    - AC-F9.4.1-02 Soạn giáo án cho học viên có đặt chỗ lớp do mình dạy (BR-F9.10) _(đã bỏ)_
    - AC-F9.4.1-03 Không soạn cho học viên mình không dạy (BR-F9.10)
      - TC-F9.4.1-03a `WorkoutPlanApiIntegrationTest#notTeachingIs403`
      - TC-F9.4.1-03b `WorkoutPlanApiIntegrationTest#listForbidden`
      - TC-F9.4.1-03c `TrainerStudentAccessIntegrationTest#cancelledPtSessionDoesNotCount`
      - TC-F9.4.1-03d `TrainerStudentAccessIntegrationTest#classBookingDoesNotGrantAccess`
      - TC-F9.4.1-03e `TrainerStudentAccessIntegrationTest#substituteClassTeacherDoesNotGrantAccess`
      - TC-F9.4.1-03f `TrainerStudentAccessIntegrationTest#classOnlyStudentForbiddenAcrossAllHealthApis`
      - TC-F9.4.1-03g `TrainerStudentAccessIntegrationTest#otherTrainersStudentIsForbidden`
    - AC-F9.4.1-04 Hội viên không tồn tại
      - TC-F9.4.1-04a `WorkoutPlanApiIntegrationTest#notFoundAndOtherBranch`
      - TC-F9.4.1-04b `TrainerStudentAccessIntegrationTest#missingOrSoftDeletedIs404`
      - TC-F9.4.1-04c `TrainerStudentAccessIntegrationTest#otherBranchNotTaughtIs404`
    - AC-F9.4.1-05 Dữ liệu sai bị từ chối
      - TC-F9.4.1-05a `WorkoutPlanApiIntegrationTest#invalidInput`
      - TC-F9.4.1-05b `WorkoutPlanApiIntegrationTest#endBeforeStart`
    - AC-F9.4.1-06 Từ chối người không phải PT
      - TC-F9.4.1-06a `WorkoutPlanApiIntegrationTest#otherRolesForbidden`
      - TC-F9.4.1-06b `TrainerStudentAccessIntegrationTest#studentsEmptyAndRoles`
- **UC-F9.5** Ghi nhật ký tập và chỉ số cơ thể
  - **US-F9.5.1** Nhật ký tập (#168) ✅ mọi AC có TC
    - AC-F9.5.1-01 Ghi nhật ký tập cho học viên của mình (BR-F9.10, BR-F9.11)
      - TC-F9.5.1-01a `WorkoutLogApiIntegrationTest#createWithoutSession`
      - TC-F9.5.1-01b `WorkoutLogApiIntegrationTest#minimalValid`
      - TC-F9.5.1-01c `features/trainer/pages/TrainerStudentsPage.test.tsx › TC-F9.5.1-01c: thêm nhật ký tập, hiển thị lỗi 400 dưới đúng `
    - AC-F9.5.1-02 Ghi chỉ số cơ thể, người ghi lấy từ token (BR-F9.10)
      - TC-F9.5.1-02a `BodyMetricApiIntegrationTest#trainerRecordsIgnoringClientRecordedBy`
    - AC-F9.5.1-03 Nhật ký gắn buổi PT phải thuộc đúng PT và hội viên (BR-F9.10)
      - TC-F9.5.1-03a `WorkoutLogApiIntegrationTest#createWithDoneSessionSameVnDay`
      - TC-F9.5.1-03b `WorkoutLogApiIntegrationTest#sessionDateMismatch`
      - TC-F9.5.1-03c `WorkoutLogApiIntegrationTest#sessionNotDone`
      - TC-F9.5.1-03d `WorkoutLogApiIntegrationTest#sessionNotBelonging`
      - TC-F9.5.1-03e `features/trainer/pages/TrainerStudentsPage.test.tsx › TC-F9.5.1-03e: mở trang không truyền now thì chỉ tải lịch bu`
    - AC-F9.5.1-04 Dữ liệu sai bị từ chối
      - TC-F9.5.1-04a `WorkoutLogApiIntegrationTest#futureDate`
      - TC-F9.5.1-04b `WorkoutLogApiIntegrationTest#invalidInput`
    - AC-F9.5.1-05 Không ghi cho học viên mình không dạy, hội viên không tồn tại (BR-F9.10)
      - TC-F9.5.1-05a `WorkoutLogApiIntegrationTest#forbiddenAndNotFound`
    - AC-F9.5.1-06 Từ chối người không phải PT khi ghi nhật ký tập
      - TC-F9.5.1-06a `WorkoutLogApiIntegrationTest#otherRolesForbidden`
    - AC-F9.5.1-07 Xem lại nhật ký tập đã ghi trong tab Nhật ký tập (BR-F9.10)
      - TC-F9.5.1-07a `features/trainer/pages/TrainerStudentsPage.test.tsx › TC-F9.5.1-07a: mở tab Nhật ký tập hiện nhật ký 30 ngày gần n`
      - TC-F9.5.1-07b `features/trainer/pages/TrainerStudentsPage.test.tsx › TC-F9.5.1-07b: tab Nhật ký tập không có dữ liệu 30 ngày gần `
- **UC-F9.6** Xem tiến độ học viên
  - **US-F9.6.1** Xem tiến độ học viên (#169) ✅ mọi AC có TC
    - AC-F9.6.1-01 Hội viên xem tiến độ của chính mình (BR-F9.12)
      - TC-F9.6.1-01a `ProgressApiIntegrationTest#memberSeesOnlyOwn`
      - TC-F9.6.1-01b `features/trainer/pages/MemberPtPage.test.tsx › TC-F9.6.1-01b: tab tiến độ đọc tiến độ của chính hội viên`
    - AC-F9.6.1-02 PT xem tiến độ học viên mình dạy (BR-F9.10)
      - TC-F9.6.1-02a `ProgressApiIntegrationTest#trainerSeesStudentProgress`
      - TC-F9.6.1-02b `ProgressApiIntegrationTest#defaultRange`
    - AC-F9.6.1-03 Không xem tiến độ của người khác (BR-F9.10, BR-F9.12)
      - TC-F9.6.1-03a `ProgressApiIntegrationTest#trainerScope`
    - AC-F9.6.1-04 Chưa có dữ liệu
      - TC-F9.6.1-04a `ProgressApiIntegrationTest#emptyProgress`
      - TC-F9.6.1-04b `features/trainer/pages/TrainerStudentsPage.test.tsx › TC-F9.6.1-04b: biểu đồ tiến độ rỗng hiện chưa có dữ liệu, có`
    - AC-F9.6.1-05 Khoảng thời gian sai
      - TC-F9.6.1-05a `ProgressApiIntegrationTest#invalidRange`
      - TC-F9.6.1-05b `features/trainer/pages/TrainerStudentsPage.test.tsx › TC-F9.6.1-05b: khoảng ngày ngược hoặc quá dài hiện lỗi 400 d`
    - AC-F9.6.1-06 Chỉ dựa trên dữ liệu thực, không có gợi ý AI (BR-F9.13)
      - TC-F9.6.1-06a `ProgressApiIntegrationTest#rawDataOnly`
    - AC-F9.6.1-07 Từ chối người chưa đăng nhập hoặc vai trò khác
      - TC-F9.6.1-07a `ProgressApiIntegrationTest#otherRoles`
- **UC-F9.7** Hủy buổi PT
  - **US-F9.7.1** Hủy buổi PT (*(chưa có, cần trưởng nhóm tạo issue cho US-F9.7.1)*) ✅ mọi AC có TC
    - AC-F9.7.1-01 Hội viên hủy trước hạn, không mất buổi (BR-F9.16)
      - TC-F9.7.1-01a `PtSessionCancelApiIntegrationTest#memberCancelsAtExactlyTwelveHours`
      - TC-F9.7.1-01b `features/trainer/pages/MemberPtPage.test.tsx › TC-F9.7.1-01b: hủy buổi phải xác nhận rồi tải lại danh sách`
      - TC-F9.7.1-01c `features/trainer/pages/MemberPtPage.test.tsx › TC-F9.7.1-01c: đặt và hủy cùng đang chờ, đặt xong trước thì `
      - TC-F9.7.1-01d `features/trainer/pages/MemberPtPage.test.tsx › TC-F9.7.1-01d: rời tab rồi quay lại khi đang chờ hủy thì dan`
      - TC-F9.7.1-01e `features/trainer/pages/MemberPtPage.test.tsx › TC-F9.7.1-01e: buổi A hủy xong trong lúc hộp thoại hủy của b`
      - TC-F9.7.1-01f `features/trainer/pages/MemberPtPage.test.tsx › TC-F9.7.1-01f: hai buổi cùng đang chờ hủy thì mỗi buổi khóa `
    - AC-F9.7.1-02 Hủy sát giờ bị từ chối, đúng mốc thì được (BR-F9.16)
      - TC-F9.7.1-02a `PtSessionCancelApiIntegrationTest#memberCancelsAtExactlyTwelveHours`
      - TC-F9.7.1-02b `PtSessionCancelApiIntegrationTest#memberCancelsTooLate`
      - TC-F9.7.1-02c `PtSessionCancelApiIntegrationTest#lateCancelMessageDependsOnRole`
      - TC-F9.7.1-02d `features/trainer/pages/MemberPtPage.test.tsx › TC-F9.7.1-02d: hủy sát giờ hiện nguyên câu của API`
      - TC-F9.7.1-02e `features/trainer/pages/MemberPtPage.test.tsx › TC-F9.7.1-02e: hủy buổi A bị từ chối rồi gửi hủy buổi B thì `
      - TC-F9.7.1-02f `features/trainer/pages/MemberPtPage.test.tsx › TC-F9.7.1-02f: kết quả hủy của nhiều buổi thì mỗi câu ghi rõ`
    - AC-F9.7.1-03 Mốc hủy đọc từ cấu hình
      - TC-F9.7.1-03a `PtSessionCancelApiIntegrationTest#cancelLeadReadsBranchConfig`
    - AC-F9.7.1-04 Lễ tân hủy hộ theo đúng quy tắc của hội viên (BR-F9.16)
      - TC-F9.7.1-04a `PtSessionCancelApiIntegrationTest#receptionistCancelsOnBehalf`
      - TC-F9.7.1-04b `PtSessionCancelApiIntegrationTest#lateCancelMessageDependsOnRole`
      - TC-F9.7.1-04b `features/trainer/pages/StaffPtSessionsPage.test.tsx › TC-F9.7.1-13b, TC-F9.7.1-04b, TC-F9.3.1-12b: lễ tân xem buổi`
    - AC-F9.7.1-05 Quản lý chi nhánh hủy hộ, có lý do, có dấu vết (BR-F9.17)
      - TC-F9.7.1-05a `PtSessionCancelApiIntegrationTest#managerCancelsWithReason`
      - TC-F9.7.1-05b `features/trainer/pages/StaffPtSessionsPage.test.tsx › TC-F9.7.1-05b, TC-F9.7.1-06b: quản lý chi nhánh hủy hộ bắt b`
    - AC-F9.7.1-06 Quản lý hủy hộ phải nhập lý do (BR-F9.17)
      - TC-F9.7.1-06a `PtSessionCancelApiIntegrationTest#managerBlankReason`
      - TC-F9.7.1-06b `PtSessionCancelApiIntegrationTest#managerNoBody`
      - TC-F9.7.1-06b `features/trainer/pages/StaffPtSessionsPage.test.tsx › TC-F9.7.1-05b, TC-F9.7.1-06b: quản lý chi nhánh hủy hộ bắt b`
      - TC-F9.7.1-06c `PtSessionCancelApiIntegrationTest#managerWithoutReasonGetsNotFoundOrForbiddenFirst`
    - AC-F9.7.1-07 Quản lý không hủy buổi đã tới giờ bắt đầu
      - TC-F9.7.1-07a `PtSessionCancelApiIntegrationTest#managerAtStartTime`
    - AC-F9.7.1-08 Chỉ hủy được buổi đang `BOOKED`
      - TC-F9.7.1-08a `PtSessionCancelApiIntegrationTest#notBooked`
      - TC-F9.7.1-08b `features/trainer/pages/MemberPtPage.test.tsx › TC-F9.7.1-08b: hủy xong mà danh sách mới chưa về thì buổi đã`
    - AC-F9.7.1-09 PT không tự hủy buổi đã có khách (BR-F9.17)
      - TC-F9.7.1-09a `PtSessionCancelApiIntegrationTest#trainerAndOwnerForbidden`
    - AC-F9.7.1-10 Phân quyền theo chủ buổi và chi nhánh
      - TC-F9.7.1-10a `PtSessionCancelApiIntegrationTest#trainerAndOwnerForbidden`
      - TC-F9.7.1-10b `PtSessionCancelApiIntegrationTest#memberCannotCancelOthers`
      - TC-F9.7.1-10c `PtSessionCancelApiIntegrationTest#otherBranchStaffForbidden`
      - TC-F9.7.1-10d `PtSessionCancelApiIntegrationTest#notFound`
      - TC-F9.7.1-10e `PtSessionCancelApiIntegrationTest#managerWithoutReasonGetsNotFoundOrForbiddenFirst`
    - AC-F9.7.1-11 Hai yêu cầu hủy cùng lúc
      - TC-F9.7.1-11a `PtSessionConcurrencyIntegrationTest#doubleCancelRace`
      - TC-F9.7.1-11b `features/trainer/pages/MemberPtPage.test.tsx › TC-F9.7.1-11b: đang chờ hủy mà chuyển tab rồi quay lại thì b`
      - TC-F9.7.1-11c `features/trainer/pages/MemberPtPage.test.tsx › TC-F9.7.1-11c: đang chờ hủy mà rời trang rồi quay lại thì bu`
      - TC-F9.7.1-11d `features/trainer/pages/MemberPtPage.test.tsx › TC-F9.7.1-11d: hủy bị từ chối (409) mà danh sách mới chưa về`
    - AC-F9.7.1-12 Hội viên xem danh sách buổi PT của chính mình theo khoảng ngày
      - TC-F9.7.1-12a `PtAuxiliaryApiIntegrationTest#memberListsOwnPtSessionsWithOptionalDateRange`
      - TC-F9.7.1-12b `PtAuxiliaryApiIntegrationTest#memberPtSessionsValidatesDateRange`
      - TC-F9.7.1-12c `PtAuxiliaryApiIntegrationTest#memberPtSessionsRejectsNonMembers`
      - TC-F9.7.1-12d `features/trainer/pages/MemberPtPage.test.tsx › TC-F9.7.1-12d: tải lại danh sách lỗi sau khi hủy thì vẫn giữ`
    - AC-F9.7.1-13 Nhân viên xem danh sách buổi PT của một hội viên trong chi nhánh
      - TC-F9.7.1-13a `PtAuxiliaryApiIntegrationTest#staffListsMemberPtSessionsInBranch`
      - TC-F9.7.1-13b `PtAuxiliaryApiIntegrationTest#staffMemberPtSessionsChecksBranchAndValidation`
      - TC-F9.7.1-13b `features/trainer/pages/StaffPtSessionsPage.test.tsx › TC-F9.7.1-13b, TC-F9.7.1-04b, TC-F9.3.1-12b: lễ tân xem buổi`
      - TC-F9.7.1-13c `PtAuxiliaryApiIntegrationTest#staffMemberPtSessionsRejectsUnauthorizedRoles`

### F10

- **UC-F10.1** Gửi thông báo sắp hết hạn gói
  - **US-F10.1.1** Nhận thông báo khi gói tập sắp hết hạn hoặc sắp hết buổi ✅ mọi AC có TC
    - AC-F10.1.1-01 Thông báo khi gói TIME hoặc gói ACTIVE sắp hết hạn (BR-F10.1)
      - TC-F10.1.1-01a `NotificationReminderIntegrationTest#expiringWithinSevenDays`
      - TC-F10.1.1-01b `NotificationReminderIntegrationTest#chainWideMembershipUsesHomeBranch`
      - TC-F10.1.1-01c `MembershipExpiryReminderJobTest#annotationsAndCatchUp`
      - TC-F10.1.1-01d `MembershipExpiryReminderJobTest#retriesEveryFiveMinutesUntilSuccess`
      - TC-F10.1.1-01e `MembershipExpiryReminderJobTest#stopsRetryingOnNewDay`
      - TC-F10.1.1-01f `NotificationReminderIntegrationTest#branchConfigErrorDoesNotRollbackOtherBranch`
    - AC-F10.1.1-02 Thông báo khi gói SESSION sắp hết buổi
      - TC-F10.1.1-02a `NotificationReminderIntegrationTest#sessionThresholdFromConfig`
    - AC-F10.1.1-03 Không gửi thông báo trùng cho cùng một gói (BR-F10.2)
      - TC-F10.1.1-03a `NotificationReminderIntegrationTest#rerunDoesNotDuplicate`
    - AC-F10.1.1-04 Không gửi thông báo khi hội viên đã có gói nối tiếp
      - TC-F10.1.1-04a `NotificationReminderIntegrationTest#upcomingSameTypeSkips`
      - TC-F10.1.1-04b `EmailDispatchIntegrationTest#membershipReminderRecheckedAtDispatch`
    - AC-F10.1.1-05 Không tạo thông báo cho hội viên chưa có tài khoản
      - TC-F10.1.1-05a `NotificationReminderIntegrationTest#memberWithoutAccountSkipped`
    - AC-F10.1.1-06 Hiển thị thông báo trong web và gửi email đúng thời gian
      - TC-F10.1.1-06a `NotificationReminderIntegrationTest#createMakesTwoRows`
      - TC-F10.1.1-06b `NotificationReminderIntegrationTest#createRejectsInvalidArguments`
    - AC-F10.1.1-07 Hẹn gửi email khi phát sinh ngoài giờ mở cửa và xử lý lỗi gửi
      - TC-F10.1.1-07a `NotificationReminderIntegrationTest#createAfterCloseSchedulesNextOpening`
      - TC-F10.1.1-07b `EmailDispatchIntegrationTest#sendsOnlyWhenDue`
      - TC-F10.1.1-07c `EmailDispatchIntegrationTest#outsideHoursAtDispatchReschedules`
      - TC-F10.1.1-07d `EmailDispatchJobTest#runsOffSchedulerThreadAndSkipsOverlap`
      - TC-F10.1.1-07e `EmailDispatchIntegrationTest#sendErrorMarksFailed`
      - TC-F10.1.1-07f `EmailDispatchIntegrationTest#blockedAddressAndDisabledAccount`
      - TC-F10.1.1-07g `OpeningHoursTest#insideHoursSendsNow`
      - TC-F10.1.1-07h `OpeningHoursTest#afterCloseSendsNextMorning`
      - TC-F10.1.1-07i `OpeningHoursTest#beforeOpenSendsSameDay`
      - TC-F10.1.1-07j `OpeningHoursTest#boundaries`
      - TC-F10.1.1-07k `BrevoEmailSenderTest#luonGanRequestFactoryCoTimeoutLenBuilderCoSan`
      - TC-F10.1.1-07l `EmailDispatchServiceTest#errorBeforeSendMarksFailedInSeparateTransaction`
- **UC-F10.2** Gửi thông báo nhắc lịch lớp
  - **US-F10.2.1** Nhận thông báo nhắc lịch lớp học nhóm ✅ mọi AC có TC
    - AC-F10.2.1-01 Tạo thông báo nhắc cho lượt đặt chỗ BOOKED (BR-F10.4)
      - TC-F10.2.1-01a `NotificationReminderIntegrationTest#classWithin24Hours`
      - TC-F10.2.1-01b `NotificationReminderIntegrationTest#classReminderUsesSessionClassTypeNotSchedule`
    - AC-F10.2.1-02 Không gửi thông báo nhắc trùng cho cùng lượt đặt chỗ (BR-F10.4)
      - TC-F10.2.1-02a `NotificationReminderIntegrationTest#classReminderOnce`
    - AC-F10.2.1-03 Không gửi nhắc khi hội viên đã hủy chỗ hoặc lớp bị hủy
      - TC-F10.2.1-03a `NotificationReminderIntegrationTest#cancelledOrStartedNotReminded`
      - TC-F10.2.1-03b `EmailDispatchIntegrationTest#classReminderRecheckedAtDispatch`
    - AC-F10.2.1-04 Không tạo thông báo cho hội viên chưa có tài khoản
      - TC-F10.2.1-04a `NotificationReminderIntegrationTest#cancelledOrStartedNotReminded`
    - AC-F10.2.1-05 Hiển thị thông báo trong web và gửi email nhắc lịch
      - TC-F10.2.1-05a `EmailDispatchIntegrationTest#classReminderRebuildsContentWhenSessionRescheduledBeforeDispatch`
      - TC-F10.2.1-05f `features/notifications/api/notification-stream.test.ts › TC-F10.2.1-05f: dùng access token trong CONNECT, đăng ký kên`
    - AC-F10.2.1-06 Xử lý email phát sinh ngoài giờ và lỗi gửi email
      - TC-F10.2.1-06a `EmailDispatchIntegrationTest#branchDerivedFromRelatedEntity`
- **UC-F10.3** Đã bỏ (ADR 0014)
- **UC-F10.4** Gửi thông báo đổi giờ lớp
  - **US-F10.4.1** Nhận thông báo khi lịch lớp học nhóm thay đổi ✅ mọi AC có TC
    - AC-F10.4.1-01 Tạo thông báo khi nhận sự kiện đổi giờ từ F8 (BR-F10.6)
      - TC-F10.4.1-01a `NotificationEventListenerIntegrationTest#changeRoomCreatesNotificationsWithRoomNames`
      - TC-F10.4.1-01b `NotificationEventListenerIntegrationTest#cancelClassCreatesNotifications`
      - TC-F10.4.1-01c `NotificationEventListenerIntegrationTest#eventNotificationUsesSessionClassTypeNotSchedule`
    - AC-F10.4.1-02 Nội dung thông báo có giờ cũ và giờ mới (BR-F10.6)
      - TC-F10.4.1-02a `NotificationEventListenerIntegrationTest#rescheduleCreatesNotificationsWithOldAndNewVietnamTimes`
    - AC-F10.4.1-03 Không tạo thông báo khi buổi lớp không có hội viên đặt chỗ
      - TC-F10.4.1-03a `NotificationEventListenerIntegrationTest#rescheduleWithoutBookedSeatsCreatesNoNotification`
    - AC-F10.4.1-04 Chỉ báo hội viên còn giữ chỗ
      - TC-F10.4.1-04a `NotificationEventListenerIntegrationTest#nonBookedOrNoAccountMembersReceiveNothing`
    - AC-F10.4.1-05 Không tạo thông báo cho hội viên chưa có tài khoản
      - TC-F10.4.1-05a `NotificationEventListenerIntegrationTest#nonBookedOrNoAccountMembersReceiveNothing`
    - AC-F10.4.1-06 Gửi thông báo qua hai kênh và xử lý lỗi email
      - TC-F10.4.1-06a `NotificationEventListenerIntegrationTest#notificationFailureDoesNotRollbackF8OrBlockOtherRecipients`
      - TC-F10.4.1-06f `features/notifications/components/NotificationBell.test.tsx › TC-F10.4.1-06f: cập nhật chuông và danh sách đang mở khi nhậ`
- **UC-F10.5** Xem thông báo trong web
  - **US-F10.5.1** Xem và quản lý trạng thái đã đọc của thông báo ✅ mọi AC có TC
    - AC-F10.5.1-01 Xem danh sách thông báo của tài khoản đang đăng nhập (BR-F10.7)
      - TC-F10.5.1-01a `StompJwtChannelInterceptorTest#connectAndStompAuthenticateJwt`
      - TC-F10.5.1-01b `NotificationApiIntegrationTest#emptyNotificationsAndZeroUnreadCount`
      - TC-F10.5.1-01c `NotificationWebSocketIntegrationTest#stompConnectRejectsMissingOrInvalidTokens`
      - TC-F10.5.1-01d `NotificationWebSocketIntegrationTest#stomp12FrameRequiresValidJwt`
    - AC-F10.5.1-02 Sắp xếp và phân trang danh sách thông báo
      - TC-F10.5.1-02a `NotificationApiIntegrationTest#listReturnsOnlyOwnInAppNewestFirstPaginated`
      - TC-F10.5.1-02f `features/notifications/components/NotificationBell.test.tsx › TC-F10.5.1-02f: dùng trang bắt đầu từ 0 và phân trang 20 bản`
    - AC-F10.5.1-03 Hiển thị đầy đủ nội dung và trạng thái đã đọc
      - TC-F10.5.1-03a `NotificationWebSocketIntegrationTest#notificationPushedOnlyToIntendedUserAfterCommit`
      - TC-F10.5.1-03f `features/notifications/components/NotificationBell.test.tsx › TC-F10.5.1-03f, TC-F10.5.1-04f: mở nội dung, chuyển trạng th`
    - AC-F10.5.1-04 Đánh dấu thông báo đã đọc
      - TC-F10.5.1-04a `NotificationApiIntegrationTest#markReadSetsReadAtAndUpdatesUnreadCount`
      - TC-F10.5.1-04f `features/notifications/components/NotificationBell.test.tsx › TC-F10.5.1-03f, TC-F10.5.1-04f: mở nội dung, chuyển trạng th`
      - TC-F10.5.1-04g `features/notifications/components/NotificationBell.test.tsx › TC-F10.5.1-04g: giữ trạng thái chưa đọc khi máy chủ từ chối `
    - AC-F10.5.1-05 Không cho phép xem hoặc đánh dấu thông báo của người khác (BR-F10.7)
      - TC-F10.5.1-05a `StompJwtChannelInterceptorTest#subscribeAndSendRules`
      - TC-F10.5.1-05b `StompJwtChannelInterceptorTest#expiredSessionRejectsInboundAndDropsOutboundAndClosesSocket`
      - TC-F10.5.1-05c `NotificationApiIntegrationTest#markReadOfAnotherMemberIsForbidden`
      - TC-F10.5.1-05d `NotificationWebSocketIntegrationTest#stompSubscribeOutsideUserQueueIsRejected`
      - TC-F10.5.1-05e `NotificationWebSocketIntegrationTest#expiredTokenSessionDoesNotReceiveNotificationsAndCloses`
    - AC-F10.5.1-06 Xử lý dữ liệu đầu vào sai và thông báo không tồn tại
      - TC-F10.5.1-06a `NotificationApiIntegrationTest#markReadNotFoundOrEmailChannelReturns404`
      - TC-F10.5.1-06b `NotificationApiIntegrationTest#authAndValidationChecks`
      - TC-F10.5.1-06f `features/notifications/components/NotificationBell.test.tsx › TC-F10.5.1-06f: cho tải lại sau lỗi và chỉ hiện danh sách rỗ`

### F11

- **UC-F11.1** Xem danh sách thiết bị
  - **US-F11.1.1** Nhân viên xem thiết bị của chi nhánh (Không có issue riêng (ADR 0015)) ✅ mọi AC có TC
    - AC-F11.1.1-01 Danh sách mặc định (BR-F11-06)
      - TC-F11.1.1-01a `EquipmentListIntegrationTest#defaultListHidesRetiredAndIncludesOpenLog`
      - TC-F11.1.1-01b `features/equipment/pages/EquipmentPage.test.tsx › TC-F11.1.1-01b: gửi bộ lọc trạng thái mặc định rỗng và hiển `
    - AC-F11.1.1-02 Lọc theo phòng, trạng thái, từ khóa (BR-F11-01)
      - TC-F11.1.1-02a `EquipmentListIntegrationTest#filtersByRoomStatusAndKeyword`
      - TC-F11.1.1-02b `features/equipment/pages/EquipmentPage.test.tsx › TC-F11.1.1-02b: tìm theo từ khóa, phòng, trạng thái và đưa k`
      - TC-F11.1.1-02c `features/equipment/pages/EquipmentPage.test.tsx › TC-F11.1.1-02c: giữ bộ lọc và về trang còn dữ liệu sau khi t`
    - AC-F11.1.1-03 Xem thiết bị đã thanh lý (BR-F11-06)
      - TC-F11.1.1-03a `EquipmentListIntegrationTest#filterRetiredReturnsRetiredEquipment`
    - AC-F11.1.1-04 Phạm vi chi nhánh và phân quyền (BR-F11-01)
      - TC-F11.1.1-04a `EquipmentListIntegrationTest#branchScopeAndAuthorization`
      - TC-F11.1.1-04b `EquipmentListIntegrationTest#ownerCanReadClosedBranchButUnknownBranchReturnsNotFound`
- **UC-F11.2** Thêm, sửa, thanh lý thiết bị
  - **US-F11.2.1** Quản lý khai báo và thanh lý thiết bị ✅ mọi AC có TC
    - AC-F11.2.1-01 Thêm thiết bị hợp lệ (BR-F11-02)
      - TC-F11.2.1-01a `EquipmentManageIntegrationTest#managerCreatesEquipmentSuccessfully`
      - TC-F11.2.1-01b `features/equipment/pages/EquipmentPage.test.tsx › TC-F11.2.1-01b: quản lý thêm thiết bị bằng đúng dữ liệu API`
    - AC-F11.2.1-02 Mã tài sản trùng (BR-F11-03)
      - TC-F11.2.1-02a `EquipmentManageIntegrationTest#duplicateCodeRejectedAcrossBranchesAndRetiredWhileBlankCodesAllowed`
    - AC-F11.2.1-03 Phòng không hợp lệ (BR-F11-04)
      - TC-F11.2.1-03a `EquipmentManageIntegrationTest#invalidOrInactiveRoomRejected`
    - AC-F11.2.1-04 Ngày mua ở biên (BR-F11-03)
      - TC-F11.2.1-04a `EquipmentManageIntegrationTest#purchaseDateBoundary`
    - AC-F11.2.1-05 Sửa không đổi trạng thái (BR-F11-05)
      - TC-F11.2.1-05a `EquipmentManageIntegrationTest#updateIgnoresStatus`
    - AC-F11.2.1-06 Thanh lý (BR-F11-06, BR-F11-12)
      - TC-F11.2.1-06a `EquipmentManageIntegrationTest#retireWritesAuditLogAndKeepsRow`
    - AC-F11.2.1-07 Không thanh lý khi còn phiếu mở (BR-F11-06)
      - TC-F11.2.1-07a `EquipmentManageIntegrationTest#cannotRetireWithOpenLog`
    - AC-F11.2.1-08 Thiết bị đã thanh lý không sửa được (BR-F11-06)
      - TC-F11.2.1-08a `EquipmentManageIntegrationTest#cannotUpdateOrRetireAlreadyRetiredEquipment`
    - AC-F11.2.1-09 Phân quyền (BR-F11-01, BR-F11-02)
      - TC-F11.2.1-09a `EquipmentManageIntegrationTest#authorizationAndBranchBoundary`
    - AC-F11.2.1-10 Chủ chuỗi thêm thiết bị phải chọn chi nhánh (BR-F11-01)
      - TC-F11.2.1-10a `EquipmentManageIntegrationTest#superAdminMustChooseActiveBranchOnCreate`
      - TC-F11.2.1-10b `features/equipment/pages/EquipmentPage.test.tsx › TC-F11.2.1-10b: chủ chuỗi chọn chi nhánh trước khi tạo và tả`
    - AC-F11.2.1-11 Giữ phòng đã ngừng khi sửa thông tin khác (BR-F11-04)
      - TC-F11.2.1-11a `EquipmentManageIntegrationTest#updateKeepsExistingInactiveRoomButRejectsSwitchingToInactiveRoom`
- **UC-F11.3** Báo hỏng thiết bị
  - **US-F11.3.1** Nhân viên báo hỏng thiết bị ✅ mọi AC có TC
    - AC-F11.3.1-01 Báo hỏng hợp lệ (BR-F11-05, BR-F11-07)
      - TC-F11.3.1-01a `BreakdownIntegrationTest#receptionistReportsBreakdown`
    - AC-F11.3.1-02 Không báo trùng (BR-F11-07)
      - TC-F11.3.1-02a `BreakdownIntegrationTest#duplicateBreakdownRejected`
      - TC-F11.3.1-02b `features/equipment/pages/EquipmentPage.test.tsx › TC-F11.3.1-02b: lễ tân báo hỏng và thấy nguyên thông báo 409`
    - AC-F11.3.1-03 Báo hỏng đồng thời (BR-F11-11)
      - TC-F11.3.1-03a `BreakdownIntegrationTest#concurrentBreakdownsCreateSingleOpenLog`
    - AC-F11.3.1-04 Thiết bị đã thanh lý (BR-F11-06)
      - TC-F11.3.1-04a `BreakdownIntegrationTest#breakdownOnRetiredRejected`
    - AC-F11.3.1-05 Thiếu mô tả (BR-F11-07)
      - TC-F11.3.1-05a `BreakdownIntegrationTest#issueLengthBoundaries`
    - AC-F11.3.1-06 Phân quyền (BR-F11-01, BR-F11-02)
      - TC-F11.3.1-06a `BreakdownIntegrationTest#breakdownAuthorizationAndBranchScope`
    - AC-F11.3.1-07 Huấn luyện viên báo hỏng (BR-F11-02)
      - TC-F11.3.1-07a `BreakdownIntegrationTest#trainerCanReportBreakdown`
    - AC-F11.3.1-09 Thanh lý và báo hỏng cùng lúc (BR-F11-11)
      - TC-F11.3.1-09a `BreakdownIntegrationTest#concurrentRetireAndBreakdownNeverLeavesRetiredWithOpenLog`
    - AC-F11.3.1-08 Máy tốt đã có lịch hẹn thì gộp vào phiếu hẹn (BR-F11-07)
      - TC-F11.3.1-08a `BreakdownIntegrationTest#breakdownMergesIntoPlannedScheduleOnGoodEquipment`
- **UC-F11.4** Lên lịch và cập nhật bảo trì
  - **US-F11.4.1** Quản lý theo dõi việc sửa thiết bị ✅ mọi AC có TC
    - AC-F11.4.1-01 Hẹn ngày sửa (BR-F11-08)
      - TC-F11.4.1-01a `MaintenanceUpdateIntegrationTest#scheduleReportedLogKeepsEquipmentBroken`
    - AC-F11.4.1-02 Ngày hẹn ở biên (BR-F11-09)
      - TC-F11.4.1-02a `MaintenanceUpdateIntegrationTest#scheduleDateBoundary`
    - AC-F11.4.1-03 Dời ngày hẹn (BR-F11-08)
      - TC-F11.4.1-03a `MaintenanceUpdateIntegrationTest#rescheduleScheduledLog`
    - AC-F11.4.1-04 Bắt đầu sửa (BR-F11-05, BR-F11-08)
      - TC-F11.4.1-04a `MaintenanceUpdateIntegrationTest#startTransitionsLogAndEquipment`
    - AC-F11.4.1-05 Hoàn tất (BR-F11-05, BR-F11-09)
      - TC-F11.4.1-05a `MaintenanceUpdateIntegrationTest#completeTransitionsToDoneAndGood`
      - TC-F11.4.1-05b `features/equipment/pages/EquipmentPage.test.tsx › TC-F11.4.1-05b: quản lý hoàn tất phiếu với ngày và chi phí n`
    - AC-F11.4.1-06 Ngày hoàn tất ở biên (BR-F11-09)
      - TC-F11.4.1-06a `MaintenanceUpdateIntegrationTest#completedDateBoundaryUsesVietnamTimezone`
    - AC-F11.4.1-07 Chi phí (BR-F11-09)
      - TC-F11.4.1-07a `MaintenanceUpdateIntegrationTest#costValidationBoundaries`
      - TC-F11.4.1-07b `IntegerRequestTest#rejectsFractionsWithFieldName`
    - AC-F11.4.1-08 Bước chuyển không hợp lệ (BR-F11-08)
      - TC-F11.4.1-08a `MaintenanceUpdateIntegrationTest#invalidTransitionsReturn409`
    - AC-F11.4.1-09 Hai người cập nhật cùng lúc (BR-F11-11)
      - TC-F11.4.1-09a `MaintenanceUpdateIntegrationTest#concurrentCompleteYieldsOne200AndOne409`
    - AC-F11.4.1-10 Phân quyền (BR-F11-02)
      - TC-F11.4.1-10a `MaintenanceUpdateIntegrationTest#authorizationAndBranchBoundary`
    - AC-F11.4.1-11 Hoàn tất phiếu báo nhầm (BR-F11-05, BR-F11-09)
      - TC-F11.4.1-11a `MaintenanceUpdateIntegrationTest#completeFalseAlarmPrefixesIssueAndResetsEquipmentToGood`
      - TC-F11.4.1-11b `MaintenanceUpdateIntegrationTest#completeFalseAlarmWithNonZeroCostReturns422`
      - TC-F11.4.1-11c `MaintenanceUpdateIntegrationTest#completeWithoutFalseAlarmKeepsIssueUnchanged`
      - TC-F11.4.1-11d `features/equipment/pages/EquipmentPage.test.tsx › TC-F11.4.1-11d: quản lý hoàn tất phiếu báo nhầm với chi phí `
  - **US-F11.4.2** Quản lý tạo lịch bảo trì cho máy đang tốt ✅ mọi AC có TC
    - AC-F11.4.2-01 Tạo lịch hợp lệ (BR-F11-14)
      - TC-F11.4.2-01a `PlanMaintenanceIntegrationTest#managerPlansMaintenanceOnGoodEquipment`
    - AC-F11.4.2-02 Đã có phiếu mở (BR-F11-07)
      - TC-F11.4.2-02a `PlanMaintenanceIntegrationTest#planRejectedWhenOpenLogExists`
    - AC-F11.4.2-03 Ngày hẹn và thiết bị không hợp lệ (BR-F11-06, BR-F11-09)
      - TC-F11.4.2-03a `PlanMaintenanceIntegrationTest#planValidationAndRetiredGuards`
    - AC-F11.4.2-04 Bắt đầu và hoàn tất bảo trì đã hẹn (BR-F11-05)
      - TC-F11.4.2-04a `PlanMaintenanceIntegrationTest#startAndCompletePlannedMaintenance`
    - AC-F11.4.2-05 Phân quyền (BR-F11-02)
      - TC-F11.4.2-05a `PlanMaintenanceIntegrationTest#receptionistAndTrainerCannotPlanMaintenance`
- **UC-F11.5** Xem lịch và lịch sử bảo trì
  - **US-F11.5.1** Xem lịch và lịch sử bảo trì ✅ mọi AC có TC
    - AC-F11.5.1-01 Lịch bảo trì xếp theo ngày hẹn (BR-F11-10)
      - TC-F11.5.1-01a `MaintenanceQueryIntegrationTest#scheduleOrdersByScheduledDateNullsLastAndExcludesDone`
      - TC-F11.5.1-01b `features/equipment/pages/EquipmentPage.test.tsx › TC-F11.5.1-01b: lịch bảo trì giữ bộ lọc khi hoàn tất phiếu c`
    - AC-F11.5.1-02 Lịch sử một thiết bị (BR-F11-10)
      - TC-F11.5.1-02a `MaintenanceQueryIntegrationTest#equipmentHistoryNewestFirstWithReporterName`
    - AC-F11.5.1-03 Phạm vi chi nhánh (BR-F11-01)
      - TC-F11.5.1-03a `MaintenanceQueryIntegrationTest#historyBranchBoundaryAndMemberForbidden`
    - AC-F11.5.1-04 Ẩn chi phí với lễ tân, huấn luyện viên (BR-F11-15)
      - TC-F11.5.1-04a `MaintenanceQueryIntegrationTest#hidesCostForReceptionistAndTrainer`
      - TC-F11.5.1-04b `features/equipment/pages/EquipmentPage.test.tsx › TC-F11.5.1-04b: lịch sử của huấn luyện viên ẩn chi phí`
- **UC-F11.6** Xem danh sách phòng
  - **US-F11.6.1** Chọn phòng từ danh sách ✅ mọi AC có TC
    - AC-F11.6.1-01 Danh sách phòng đang dùng (BR-F11-13)
      - TC-F11.6.1-01a `RoomListIntegrationTest#managerSeesOnlyActiveRoomsOrderedByName`
      - TC-F11.6.1-01b `RoomListIntegrationTest#includeInactiveReturnsInactiveRoomsToo`
    - AC-F11.6.1-02 Phạm vi chi nhánh (BR-F11-01)
      - TC-F11.6.1-02a `RoomListIntegrationTest#branchStaffIgnoresOtherBranchIdParam`
      - TC-F11.6.1-02b `RoomListIntegrationTest#superAdminFiltersByBranchIdOrListsAll`
    - AC-F11.6.1-03 Phân quyền (BR-F11-01)
      - TC-F11.6.1-03a `RoomListIntegrationTest#rejectsMemberUnauthenticatedAndInactiveStaff`

### F12

- **UC-F12.1** Quản lý danh mục sản phẩm
  - **US-F12.1.1** Quản lý danh mục hàng bán tại quầy (Không có issue riêng (ADR 0015)) ✅ mọi AC có TC
    - AC-F12.1.1-01 Tạo sản phẩm hợp lệ (BR-F12-02)
      - TC-F12.1.1-01a `ProductIntegrationTest#tcF12_1_1_01a_createProductValid`
      - TC-F12.1.1-01b `features/sales/pages/InventoryPage.test.tsx › TC-F12.1.1-01b: chủ chuỗi tạo mới sản phẩm gửi đúng SKU và g`
    - AC-F12.1.1-02 Mã hàng trùng (BR-F12-01)
      - TC-F12.1.1-02a `ProductIntegrationTest#tcF12_1_1_02a_duplicateSkuReturns409`
    - AC-F12.1.1-03 Mã hàng sai định dạng (BR-F12-01)
      - TC-F12.1.1-03a `ProductIntegrationTest#tcF12_1_1_03a_invalidSkuFormatReturns400`
    - AC-F12.1.1-04 Biên giá bán (BR-F12-02)
      - TC-F12.1.1-04a `ProductIntegrationTest#tcF12_1_1_04a_priceBoundaries`
    - AC-F12.1.1-05 Đổi giá không làm đổi hóa đơn đã lập (BR-F12-03)
      - TC-F12.1.1-05a `PosPaymentIntegrationTest#tcF12_1_1_05a_priceChangeDoesNotAffectExistingPendingInvoice`
    - AC-F12.1.1-06 Sửa sản phẩm giữ nguyên mã hàng và trạng thái (BR-F12-01, BR-F12-02)
      - TC-F12.1.1-06a `ProductIntegrationTest#tcF12_1_1_06a_updateIgnoresSkuAndStatus`
      - TC-F12.1.1-06b `features/sales/pages/InventoryPage.test.tsx › TC-F12.1.1-06b: chủ chuỗi sửa sản phẩm khóa ô SKU và không g`
    - AC-F12.1.1-07 Ngừng bán và mở bán (BR-F12-15)
      - TC-F12.1.1-07a `ProductIntegrationTest#tcF12_1_1_07a_deactivateAndActivatePreservesInventory`
      - TC-F12.1.1-07b `features/sales/pages/InventoryPage.test.tsx › TC-F12.1.1-07b: chủ chuỗi xác nhận ngừng bán và mở bán lại s`
    - AC-F12.1.1-08 Ngừng hai lần (BR-F12-15)
      - TC-F12.1.1-08a `ProductIntegrationTest#tcF12_1_1_08a_duplicateStatusTransitionReturns422`
    - AC-F12.1.1-09 Phân quyền (BR-F12-13)
      - TC-F12.1.1-09a `ProductIntegrationTest#tcF12_1_1_09a_authorizationForProducts`
      - TC-F12.1.1-09b `features/sales/pages/InventoryPage.test.tsx › TC-F12.1.1-09b, TC-F12.4.1-05b: quản lý dùng kho chi nhánh m`
    - AC-F12.1.1-10 Ghi nhật ký đổi giá (BR-F12-14)
      - TC-F12.1.1-10a `ProductIntegrationTest#tcF12_1_1_10a_auditLogsOnUpdatePriceAndDeactivate`
- **UC-F12.2** Nhập hàng
  - **US-F12.2.1** Quản lý ghi hàng nhập về ✅ mọi AC có TC
    - AC-F12.2.1-01 Nhập lần đầu tạo dòng tồn (BR-F12-04)
      - TC-F12.2.1-01a `StockImportIntegrationTest#tcF12_2_1_01a_firstImportCreatesInventoryAndMovement`
      - TC-F12.2.1-01b `features/sales/pages/InventoryPage.test.tsx › TC-F12.2.1-01b, TC-F12.2.1-04b: nhập hàng cập nhật tồn và sả`
    - AC-F12.2.1-02 Nhập thêm cộng dồn (BR-F12-04)
      - TC-F12.2.1-02a `StockImportIntegrationTest#tcF12_2_1_02a_subsequentImportAccumulatesWithoutUnitCost`
    - AC-F12.2.1-03 Biên số lượng (BR-F12-04)
      - TC-F12.2.1-03a `StockImportIntegrationTest#tcF12_2_1_03a_quantityBoundaries`
    - AC-F12.2.1-04 Sản phẩm ngừng bán (BR-F12-04)
      - TC-F12.2.1-04a `StockImportIntegrationTest#tcF12_2_1_04a_inactiveProductReturns422`
      - TC-F12.2.1-04b `features/sales/pages/InventoryPage.test.tsx › TC-F12.2.1-01b, TC-F12.2.1-04b: nhập hàng cập nhật tồn và sả`
    - AC-F12.2.1-05 Phạm vi chi nhánh (BR-F12-13)
      - TC-F12.2.1-05a `StockImportIntegrationTest#tcF12_2_1_05a_branchScope`
    - AC-F12.2.1-06 Phân quyền (BR-F12-13)
      - TC-F12.2.1-06a `StockImportIntegrationTest#tcF12_2_1_06a_authorization`
    - AC-F12.2.1-07 Nhập trong lúc đang bán (BR-F12-12)
      - TC-F12.2.1-07a `StockConcurrencyIntegrationTest#tcF12_2_1_07a_concurrentImportAndDeduction`
- **UC-F12.3** Điều chỉnh kho và đặt mức cảnh báo
  - **US-F12.3.1** Quản lý điều chỉnh kho sau kiểm kê ✅ mọi AC có TC
    - AC-F12.3.1-01 Điều chỉnh giảm (BR-F12-05)
      - TC-F12.3.1-01a `StockAdjustmentIntegrationTest#tcF12_3_1_01a_adjustDecrease`
      - TC-F12.3.1-01b `features/sales/pages/InventoryPage.test.tsx › TC-F12.3.1-01b, TC-F12.3.1-02b, TC-F12.3.1-04b: ô điều chỉnh`
    - AC-F12.3.1-02 Điều chỉnh tăng (BR-F12-05)
      - TC-F12.3.1-02a `StockAdjustmentIntegrationTest#tcF12_3_1_02a_adjustIncrease`
      - TC-F12.3.1-02b `features/sales/pages/InventoryPage.test.tsx › TC-F12.3.1-01b, TC-F12.3.1-02b, TC-F12.3.1-04b: ô điều chỉnh`
    - AC-F12.3.1-03 Biên tồn âm (BR-F12-05)
      - TC-F12.3.1-03a `StockAdjustmentIntegrationTest#tcF12_3_1_03a_negativeResultBoundary`
      - TC-F12.3.1-03b `features/sales/pages/InventoryPage.test.tsx › TC-F12.3.1-03b: điều chỉnh hiển thị nguyên văn thông báo lỗi`
    - AC-F12.3.1-04 Số chênh lệch bằng 0 và thiếu lý do (BR-F12-05)
      - TC-F12.3.1-04a `StockAdjustmentIntegrationTest#tcF12_3_1_04a_zeroChangeAndBlankNote`
      - TC-F12.3.1-04b `features/sales/pages/InventoryPage.test.tsx › TC-F12.3.1-01b, TC-F12.3.1-02b, TC-F12.3.1-04b: ô điều chỉnh`
    - AC-F12.3.1-05 Điều chỉnh sản phẩm đã ngừng bán (BR-F12-05)
      - TC-F12.3.1-05a `StockAdjustmentIntegrationTest#tcF12_3_1_05a_inactiveProductAllowed`
    - AC-F12.3.1-06 Ghi nhật ký (BR-F12-14)
      - TC-F12.3.1-06a `StockAdjustmentIntegrationTest#tcF12_3_1_06a_auditLogRecorded`
    - AC-F12.3.1-07 Hoàn tiền không tự cộng kho (BR-F12-11)
      - TC-F12.3.1-07a `PosPaymentIntegrationTest#tcF12_3_1_07a_refundPaidPosInvoiceDoesNotRestoreStock`
    - AC-F12.3.1-08 Phân quyền và phạm vi (BR-F12-13)
      - TC-F12.3.1-08a `StockAdjustmentIntegrationTest#tcF12_3_1_08a_scopeAndAuthorization`
  - **US-F12.3.2** Quản lý đặt mức cảnh báo sắp hết ✅ mọi AC có TC
    - AC-F12.3.2-01 Đặt mức cảnh báo (BR-F12-06)
      - TC-F12.3.2-01a `MinQuantityIntegrationTest#tcF12_3_2_01a_setMinQuantityUpdatesStockStatus`
      - TC-F12.3.2-01b `features/sales/pages/InventoryPage.test.tsx › TC-F12.3.2-01b: đặt mức cảnh báo mới và cập nhật tình trạng `
    - AC-F12.3.2-02 Đặt mức cho sản phẩm chưa có dòng tồn (BR-F12-06)
      - TC-F12.3.2-02a `MinQuantityIntegrationTest#tcF12_3_2_02a_setMinQuantityWhenInventoryMissing`
    - AC-F12.3.2-03 Biên mức cảnh báo (BR-F12-06)
      - TC-F12.3.2-03a `MinQuantityIntegrationTest#tcF12_3_2_03a_minQuantityBoundaries`
    - AC-F12.3.2-04 Mức cảnh báo riêng từng chi nhánh (BR-F12-06, BR-F12-13)
      - TC-F12.3.2-04a `MinQuantityIntegrationTest#tcF12_3_2_04a_independentPerBranch`
- **UC-F12.4** Xem tồn kho, hàng sắp hết, lịch sử kho
  - **US-F12.4.1** Quản lý theo dõi tồn kho và hàng sắp hết ✅ mọi AC có TC
    - AC-F12.4.1-01 Tình trạng tồn (BR-F12-07)
      - TC-F12.4.1-01a `InventoryQueryIntegrationTest#tcF12_4_1_01a_stockStatusMappingAndMissingInventory`
      - TC-F12.4.1-01b `StockStatusTest#tcF12_4_1_01a_stockStatusBoundaries`
      - TC-F12.4.1-01b `features/sales/pages/InventoryPage.test.tsx › TC-F12.4.1-01b: hiển thị đúng nhãn tình trạng Còn hàng, Sắp `
      - TC-F12.4.1-01c `features/sales/pages/InventoryPage.test.tsx › TC-F12.4.1-01c: ở khung nhìn hẹp (360px), bỏ ghim phải cột T`
    - AC-F12.4.1-02 Số sản phẩm cần nhập (BR-F12-07)
      - TC-F12.4.1-02a `InventoryQueryIntegrationTest#tcF12_4_1_02a_summaryExcludesInactiveAndFilterLowOut`
      - TC-F12.4.1-02b `features/sales/pages/InventoryPage.test.tsx › TC-F12.4.1-02b, TC-F12.4.1-03b: hiện thẻ Cần nhập: N và gọi `
    - AC-F12.4.1-03 Tìm theo mã hoặc tên (BR-F12-07)
      - TC-F12.4.1-03a `InventoryQueryIntegrationTest#tcF12_4_1_03a_searchBySkuOrVietnameseName`
      - TC-F12.4.1-03b `features/sales/pages/InventoryPage.test.tsx › TC-F12.4.1-02b, TC-F12.4.1-03b: hiện thẻ Cần nhập: N và gọi `
    - AC-F12.4.1-04 Lịch sử kho (BR-F12-08)
      - TC-F12.4.1-04a `InventoryQueryIntegrationTest#tcF12_4_1_04a_movementsHistoryNewestFirst`
      - TC-F12.4.1-04b `features/sales/pages/InventoryPage.test.tsx › TC-F12.4.1-04b: mở ngăn kéo lịch sử kho hiện số có dấu, mã h`
    - AC-F12.4.1-05 Phạm vi chi nhánh (BR-F12-13)
      - TC-F12.4.1-05a `InventoryQueryIntegrationTest#tcF12_4_1_05a_branchScope`
      - TC-F12.4.1-05b `features/sales/pages/InventoryPage.test.tsx › TC-F12.1.1-09b, TC-F12.4.1-05b: quản lý dùng kho chi nhánh m`
      - TC-F12.4.1-05c `features/sales/pages/InventoryPage.test.tsx › TC-F12.4.1-05c: đổi chi nhánh đóng biểu mẫu cũ và thao tác k`
    - AC-F12.4.1-06 Lễ tân không vào màn kho (BR-F12-13)
      - TC-F12.4.1-06a `InventoryQueryIntegrationTest#tcF12_4_1_06a_receptionistForbidden`
      - TC-F12.4.1-06b `features/sales/pages/InventoryPage.test.tsx › TC-F12.4.1-06b: lễ tân không có mục Kho trong menu, không mở`
    - AC-F12.4.1-07 Lọc lịch sử kho sai (BR-F12-08)
      - TC-F12.4.1-07a `InventoryQueryIntegrationTest#tcF12_4_1_07a_invalidMovementFiltersReturn400`
    - AC-F12.4.1-08 Chọn Toàn chuỗi khi xem kho (BR-F18-14)
      - TC-F12.4.1-08a `features/sales/pages/InventoryPage.test.tsx › TC-F12.4.1-08a: Toàn chuỗi hiện lời nhắc và không gọi API kh`
- **UC-F12.5** Lập hóa đơn bán hàng tại quầy
  - **US-F12.5.1** Lễ tân bán hàng cho khách tại quầy ✅ mọi AC có TC
    - AC-F12.5.1-01 Khách lẻ mua hàng (BR-F12-16)
      - TC-F12.5.1-01a `PosInvoiceIntegrationTest#tcF12_5_1_01a_createPosInvoiceForWalkInCustomer`
      - TC-F12.5.1-01b `features/sales/api/pos-api.test.ts › TC-F12.5.1-01b: gọi đúng API hàng bán, lập hóa đơn chỉ gửi p`
    - AC-F12.5.1-02 Giá lấy từ server (BR-F12-03)
      - TC-F12.5.1-02a `PosInvoiceIntegrationTest#tcF12_5_1_02a_ignoresClientUnitPriceAndTotal`
      - TC-F12.5.1-02b `features/sales/pages/PosPage.test.tsx › TC-F12.5.1-08b, TC-F12.5.1-02b: món hết hàng hiện mờ và khôn`
      - TC-F12.5.1-02c `features/sales/pages/PosPage.test.tsx › TC-F12.5.1-02c: không thêm được món trong lúc đang lập hóa đ`
    - AC-F12.5.1-03 Không đủ hàng (BR-F12-10)
      - TC-F12.5.1-03a `PosInvoiceIntegrationTest#tcF12_5_1_03a_insufficientStockReturns422`
    - AC-F12.5.1-04 Lập hóa đơn không giữ hàng (BR-F12-09)
      - TC-F12.5.1-04a `PosInvoiceIntegrationTest#tcF12_5_1_04a_creatingPendingInvoiceDoesNotReserveStock`
    - AC-F12.5.1-05 Giỏ hàng sai (BR-F12-17)
      - TC-F12.5.1-05a `PosInvoiceIntegrationTest#tcF12_5_1_05a_invalidCartReturns400AndMissingProductReturns404`
      - TC-F12.5.1-05b `features/sales/pages/PosPage.test.tsx › TC-F12.5.1-05b: chặn thêm quá 30 dòng khác nhau vào giỏ hàng`
    - AC-F12.5.1-06 Sản phẩm ngừng bán (BR-F12-15)
      - TC-F12.5.1-06a `PosInvoiceIntegrationTest#tcF12_5_1_06a_inactiveProductReturns422`
    - AC-F12.5.1-07 Phân quyền (BR-F12-13)
      - TC-F12.5.1-07a `PosInvoiceIntegrationTest#tcF12_5_1_07a_authorizationForPosApis`
      - TC-F12.5.1-07b `features/sales/pages/PosPage.test.tsx › TC-F12.5.1-07b: chủ chuỗi và huấn luyện viên không có quyền `
    - AC-F12.5.1-08 Màn bán hàng hiện số tồn (BR-F12-13)
      - TC-F12.5.1-08a `PosInvoiceIntegrationTest#tcF12_5_1_08a_listSellableProductsWithBranchStock`
      - TC-F12.5.1-08b `features/sales/pages/PosPage.test.tsx › TC-F12.5.1-08b, TC-F12.5.1-02b: món hết hàng hiện mờ và khôn`
      - TC-F12.5.1-08c `features/sales/pages/PosPage.test.tsx › TC-F12.5.1-08c: sản phẩm không có đơn vị tính không hiện chữ`
    - AC-F12.5.1-09 Áp mã giảm giá lên hóa đơn bán hàng (BR-F14-14)
      - TC-F12.5.1-09a `PosPaymentIntegrationTest#tcF12_5_1_09a_applyPromotionToPosInvoiceDistributesDiscountAndKeepsStock`
      - TC-F12.5.1-09b `features/sales/pages/PosPage.test.tsx › TC-F12.5.1-09b, TC-F12.6.1-01b: áp và gỡ mã giảm giá qua M-1`
      - TC-F12.5.1-09c `features/sales/pages/PosPage.test.tsx › TC-F12.5.1-09c: mã VietQR tự tải lại theo tổng mới khi áp ho`
      - TC-F12.5.1-09d `features/sales/pages/PosPage.test.tsx › TC-F12.5.1-09d: tổng VietQR lệch tổng đang hiện thì tự tải l`
      - TC-F12.5.1-09e `features/sales/pages/PosPage.test.tsx › TC-F12.5.1-09e: lấy VietQR bị từ chối vì hóa đơn không còn c`
      - TC-F12.5.1-09f `features/sales/pages/PosPage.test.tsx › TC-F12.5.1-09f: áp mã bị 409 thì đọc lại hóa đơn`
    - AC-F12.5.1-10 Hủy hóa đơn chờ không đổi kho (BR-F12-10)
      - TC-F12.5.1-10a `PosInvoiceIntegrationTest#tcF12_5_1_10a_cancelPendingPosInvoiceDoesNotChangeStock`
      - TC-F12.5.1-10b `features/sales/pages/PosPage.test.tsx › TC-F12.6.1-03b, TC-F12.5.1-10b: lỗi 422 thiếu hàng hiện nguy`
      - TC-F12.5.1-10c `features/sales/pages/PosPage.test.tsx › TC-F12.5.1-10c: hủy bị từ chối vì hóa đơn đã thu ở nơi khác `
- **UC-F12.6** Thu tiền hóa đơn bán hàng và trừ kho
  - **US-F12.6.1** Lễ tân thu tiền và kho tự trừ ✅ mọi AC có TC
    - AC-F12.6.1-01 Thu tiền trừ kho (BR-F12-09)
      - TC-F12.6.1-01a `StockDeductionTest#tcF12_6_1_01a_deductCorrectlyAndRequiresTransaction`
      - TC-F12.6.1-01b `PosPaymentIntegrationTest#tcF12_6_1_01b_payPosInvoiceDeductsStockAndRecordsOutMovements`
      - TC-F12.6.1-01b `features/sales/pages/PosPage.test.tsx › TC-F12.5.1-09b, TC-F12.6.1-01b: áp và gỡ mã giảm giá qua M-1`
      - TC-F12.6.1-01c `features/sales/pages/PosPage.test.tsx › TC-F12.6.1-01c: hóa đơn mới lập sau khi thu tiền không giữ t`
      - TC-F12.6.1-01d `features/sales/pages/PosPage.test.tsx › TC-F12.6.1-01d: mất phản hồi khi thu tiền thì đọc lại hóa đơ`
    - AC-F12.6.1-02 Thu tiền trên trang chi tiết hóa đơn cũng trừ kho (BR-F12-09)
      - TC-F12.6.1-02a `PosPaymentIntegrationTest#tcF12_6_1_02a_payPreviousDayPendingPosInvoiceViaF5DeductsStock`
    - AC-F12.6.1-03 Thiếu hàng lúc thu tiền (BR-F12-09)
      - TC-F12.6.1-03a `PosPaymentIntegrationTest#tcF12_6_1_03a_insufficientStockAtPaymentReturns422AndKeepsPending`
      - TC-F12.6.1-03b `features/sales/pages/PosPage.test.tsx › TC-F12.6.1-03b, TC-F12.5.1-10b: lỗi 422 thiếu hàng hiện nguy`
      - TC-F12.6.1-03c `features/sales/pages/PosPage.test.tsx › TC-F12.6.1-03c: 422 vì hóa đơn đã bị hủy ở nơi khác thì khôn`
    - AC-F12.6.1-04 Một dòng thiếu thì không trừ dòng nào (BR-F12-09)
      - TC-F12.6.1-04a `StockDeductionTest#tcF12_6_1_04a_insufficientLineRollsBackAll`
      - TC-F12.6.1-04b `PosPaymentIntegrationTest#tcF12_6_1_04b_partialShortageRollsBackAllStockDeductions`
    - AC-F12.6.1-05 Hai quầy thu cùng lúc món cuối (BR-F12-12)
      - TC-F12.6.1-05a `StockDeductionTest#tcF12_6_1_05a_concurrentLastItemRace`
      - TC-F12.6.1-05b `PosPaymentIntegrationTest#tcF12_6_1_05b_concurrentPaymentForLastItemAllowsOnlyOne`
    - AC-F12.6.1-06 Hóa đơn 0 đồng vẫn trừ kho (BR-F12-09)
      - TC-F12.6.1-06a `PosPaymentIntegrationTest#tcF12_6_1_06a_zeroTotalPosInvoiceStillDeductsStock`
    - AC-F12.6.1-07 Hóa đơn bán gói không đụng kho (BR-F12-09)
      - TC-F12.6.1-07a `PosPaymentIntegrationTest#tcF12_6_1_07a_packageInvoicePaymentDoesNotTouchStock`

### F13

- **UC-F13.1** Xếp, sửa, bỏ ca làm
  - **US-F13.1.1** Xếp ca cho nhân viên (Không có issue riêng (ADR 0015)) ✅ mọi AC có TC
    - AC-F13.1.1-01 Xếp ca thành công (BR-F13-02)
      - TC-F13.1.1-01a `ShiftServiceIntegrationTest#createShiftSavesUtcAndAuditFields`
      - TC-F13.1.1-01b `features/hr/components/ShiftFormModal.test.tsx › TC-F13.1.1-01b: gửi đúng nhân viên, ngày, giờ bắt đầu và giờ`
    - AC-F13.1.1-02 Quản lý tự xếp ca cho mình (BR-F13-02)
      - TC-F13.1.1-02a `ShiftServiceIntegrationTest#managerCanScheduleShiftForSelf`
    - AC-F13.1.1-03 Từ chối nhân viên chi nhánh khác (BR-F13-01, BR-F13-02)
      - TC-F13.1.1-03a `ShiftServiceIntegrationTest#rejectsOtherBranchOrInactiveStaff`
    - AC-F13.1.1-04 Từ chối ca giờ kết thúc không sau giờ bắt đầu (BR-F13-02)
      - TC-F13.1.1-04a `ShiftServiceIntegrationTest#rejectsNonPositiveDuration`
      - TC-F13.1.1-04b `features/hr/components/ShiftFormModal.test.tsx › TC-F13.1.1-04b, TC-F13.1.1-05b: không gửi ca ngược giờ hoặc `
    - AC-F13.1.1-05 Từ chối ca đã bắt đầu hoặc đã qua (BR-F13-02)
      - TC-F13.1.1-05a `ShiftServiceIntegrationTest#rejectsShiftAlreadyStarted`
      - TC-F13.1.1-05b `features/hr/components/ShiftFormModal.test.tsx › TC-F13.1.1-04b, TC-F13.1.1-05b: không gửi ca ngược giờ hoặc `
    - AC-F13.1.1-06 Từ chối trùng giờ, chấp nhận ca nối tiếp (BR-F13-03)
      - TC-F13.1.1-06a `ShiftServiceIntegrationTest#rejectsOverlappingAllowsAdjacent`
    - AC-F13.1.1-07 Ca đã bỏ không tính khi kiểm trùng (BR-F13-03, BR-F13-04)
      - TC-F13.1.1-07a `ShiftServiceIntegrationTest#deletedShiftDoesNotBlockOverlap`
    - AC-F13.1.1-08 Hai quản lý xếp trùng cùng lúc chỉ một ca được lưu (BR-F13-03, BR-F13-17)
      - TC-F13.1.1-08a `ShiftConcurrencyIntegrationTest#concurrentShiftCreationPreventsDoubleBooking`
    - AC-F13.1.1-09 Lễ tân, huấn luyện viên, chủ chuỗi không xếp được ca (BR-F13-01)
      - TC-F13.1.1-09a `ShiftControllerTest#rejectsForbiddenRolesOnCreateShift`
      - TC-F13.1.1-09b `features/hr/pages/ShiftsPage.test.tsx › TC-F13.1.1-09b: chủ chuỗi chọn chi nhánh và chỉ xem lịch ca`
    - AC-F13.1.1-10 Xem lịch ca theo tuần (BR-F13-08)
      - TC-F13.1.1-10a `ShiftServiceIntegrationTest#listBranchShiftsFiltersAndSorts`
      - TC-F13.1.1-10b `features/hr/pages/ShiftsPage.test.tsx › TC-F13.1.1-10b: xem tuần hiện tại; nút theo ca đã bắt đầu ha`
      - TC-F13.1.1-10c `ShiftServiceIntegrationTest#sameTimeShiftsAreSortedByVietnameseName`
  - **US-F13.1.2** Sửa hoặc bỏ ca chưa diễn ra (Không có issue riêng (ADR 0015)) ✅ mọi AC có TC
    - AC-F13.1.2-01 Sửa giờ ca chưa bắt đầu (BR-F13-02)
      - TC-F13.1.2-01a `ShiftServiceIntegrationTest#updateShiftModifiesInPlace`
    - AC-F13.1.2-02 Đổi người, kiểm trùng với người mới (BR-F13-03)
      - TC-F13.1.2-02a `ShiftServiceIntegrationTest#updateReassignOverlapPreservesOriginalShift`
      - TC-F13.1.2-02b `features/hr/pages/ShiftsPage.test.tsx › TC-F13.1.2-02b: server từ chối thì form còn nguyên và hiện đ`
    - AC-F13.1.2-03 Bỏ ca chưa bắt đầu (BR-F13-04)
      - TC-F13.1.2-03a `ShiftServiceIntegrationTest#deleteShiftSoftDeletesAndLogsAudit`
      - TC-F13.1.2-03b `features/hr/pages/ShiftsPage.test.tsx › TC-F13.1.2-03b: bỏ ca phải xác nhận; ca biến khỏi lịch và có`
    - AC-F13.1.2-04 Không sửa, không bỏ ca đã bắt đầu (BR-F13-04)
      - TC-F13.1.2-04a `ShiftServiceIntegrationTest#cannotUpdateOrDeleteStartedShift`
      - TC-F13.1.2-04b `features/hr/pages/ShiftsPage.test.tsx › TC-F13.1.2-04b: ca vừa tới giờ lúc bấm xác nhận thì không gử`
    - AC-F13.1.2-05 Sửa, bỏ ca đã bỏ trả 404 (BR-F13-04)
      - TC-F13.1.2-05a `ShiftServiceIntegrationTest#deletedShiftReturns404`
    - AC-F13.1.2-06 Không sửa ca chi nhánh khác (BR-F13-01)
      - TC-F13.1.2-06a `ShiftServiceIntegrationTest#crossBranchUpdateOrDeleteReturns403`
- **UC-F13.2** Ghi ngoại lệ chấm công
  - **US-F13.2.1** Ghi vắng, đi muộn, về sớm (Không có issue riêng (ADR 0015)) ✅ mọi AC có TC
    - AC-F13.2.1-01 Ca không ghi gì là có mặt đúng giờ (BR-F13-05)
      - TC-F13.2.1-01a `ShiftDtoTest#unmarkedAndImplicitOnTime`
    - AC-F13.2.1-02 Ghi vắng (BR-F13-06)
      - TC-F13.2.1-02a `AttendanceServiceIntegrationTest#recordAbsentCreatesSingleRow`
      - TC-F13.2.1-02b `features/hr/pages/ShiftsPage.test.tsx › TC-F13.2.1-02b: ghi vắng xong thì lịch tải lại và hiện trạng`
    - AC-F13.2.1-03 Ghi đi muộn có giờ vào (BR-F13-06)
      - TC-F13.2.1-03a `AttendanceServiceIntegrationTest#recordLateStoresUtcTimestamp`
      - TC-F13.2.1-03b `features/hr/components/AttendanceModal.test.tsx › TC-F13.2.1-03b: ô giờ vào chỉ hiện khi đi muộn, giờ ra chỉ k`
    - AC-F13.2.1-04 Từ chối giờ vào ngoài ca (BR-F13-06)
      - TC-F13.2.1-04a `AttendanceServiceIntegrationTest#rejectsInvalidLateCheckInTime`
      - TC-F13.2.1-04b `features/hr/components/AttendanceModal.test.tsx › TC-F13.2.1-04b: không gửi giờ vào trống hoặc ngoài ca`
    - AC-F13.2.1-05 Ghi về sớm có giờ ra (BR-F13-06)
      - TC-F13.2.1-05a `AttendanceServiceIntegrationTest#recordEarlyLeaveAndRejectsBoundaryTimes`
    - AC-F13.2.1-06 Sửa ngoại lệ, không thêm dòng (BR-F13-06)
      - TC-F13.2.1-06a `AttendanceServiceIntegrationTest#updateAttendanceKeepsSingleRow`
      - TC-F13.2.1-06b `features/hr/components/AttendanceModal.test.tsx › TC-F13.2.1-06b: mở lại ca đã ghi thì giữ nguyên giờ đã lưu, `
    - AC-F13.2.1-07 Đặt lại đúng giờ (BR-F13-06)
      - TC-F13.2.1-07a `AttendanceServiceIntegrationTest#resetOnTimeClearsCheckTimes`
    - AC-F13.2.1-08 Chưa chấm công được ca chưa bắt đầu (BR-F13-07)
      - TC-F13.2.1-08a `AttendanceServiceIntegrationTest#cannotRecordFutureShift`
    - AC-F13.2.1-09 Ghi được ca đang diễn ra (BR-F13-07)
      - TC-F13.2.1-09a `AttendanceServiceIntegrationTest#canRecordOngoingShift`
    - AC-F13.2.1-10 Khóa chấm công khi bảng lương đã chốt (BR-F13-15)
      - TC-F13.2.1-10a `AttendanceServiceIntegrationTest#confirmedPayrollBlocksOnlyThatStaff`
    - AC-F13.2.1-11 Không chấm công ca chi nhánh khác, ca đã bỏ (BR-F13-01, BR-F13-04)
      - TC-F13.2.1-11a `AttendanceServiceIntegrationTest#crossBranchIs403AndDeletedIs404`
- **UC-F13.3** Xem ca và chấm công của mình
  - **US-F13.3.1** Nhân viên xem ca của mình (Không có issue riêng (ADR 0015)) ✅ mọi AC có TC
    - AC-F13.3.1-01 Chỉ thấy ca của mình (BR-F13-01, BR-F13-08)
      - TC-F13.3.1-01a `MyShiftIntegrationTest#returnsOnlyOwnNonDeletedShifts`
      - TC-F13.3.1-01b `features/hr/pages/MyShiftsPage.test.tsx › TC-F13.3.1-01b: chỉ xem, không có nút vào ca, ra ca hay sửa`
    - AC-F13.3.1-02 Hiện trạng thái chấm công (BR-F13-05)
      - TC-F13.3.1-02a `ShiftDtoTest#mapsAllAttendanceStatuses`
      - TC-F13.3.1-02b `MyShiftIntegrationTest#displaysAttendanceStatuses`
      - TC-F13.3.1-02c `features/hr/pages/MyShiftsPage.test.tsx › TC-F13.3.1-02c: mở tuần hiện tại và hiện đúng trạng thái chấ`
    - AC-F13.3.1-03 Chủ chuỗi, hội viên không dùng được (BR-F13-01)
      - TC-F13.3.1-03a `MyShiftIntegrationTest#rejectsOwnerAndMember`
    - AC-F13.3.1-04 Giới hạn khoảng ngày (BR-F13-08)
      - TC-F13.3.1-04a `MyShiftIntegrationTest#rejectsInvalidDateRange`
      - TC-F13.3.1-04b `ShiftControllerTest#propagatesUnprocessableEntityForInvalidRange`
      - TC-F13.3.1-04c `ShiftServiceIntegrationTest#rejectsMissingDate`
- **UC-F13.4** Xem nhân viên, sửa lương cứng và tỷ lệ hoa hồng
  - **US-F13.4.1** Sửa lương cứng và tỷ lệ hoa hồng (Không có issue riêng (ADR 0015)) ✅ mọi AC có TC
    - AC-F13.4.1-01 Danh sách nhân viên chi nhánh (BR-F13-09)
      - TC-F13.4.1-01a `StaffSalaryIntegrationTest#listStaffSortedWithEditFlags`
      - TC-F13.4.1-01b `features/hr/components/StaffSalaryTable.test.tsx › TC-F13.4.1-01b: hiện đủ cột, "—" khi không có hoa hồng, ẩn n`
    - AC-F13.4.1-02 Sửa lương cứng và tỷ lệ của huấn luyện viên (BR-F13-10, BR-F13-11)
      - TC-F13.4.1-02a `StaffSalaryIntegrationTest#updateSalaryAndCommissionWritesAuditLog`
      - TC-F13.4.1-02b `features/hr/components/StaffSalaryTable.test.tsx › TC-F13.4.1-02b: gửi lương cứng và tỷ lệ đúng như đã gõ, nhận`
      - TC-F13.4.1-02c `IntegerRequestTest#rejectsFractionsWithFieldName`
      - TC-F13.4.1-02d `IntegerRequestTest#acceptsDecimalCommissionAndWholeSalary`
    - AC-F13.4.1-03 Biên giá trị (BR-F13-11)
      - TC-F13.4.1-03a `StaffSalaryControllerTest#acceptsSalaryAndCommissionBoundaries`
      - TC-F13.4.1-03a `StaffSalaryControllerTest#rejectsInvalidSalaryAndCommissionBoundaries`
      - TC-F13.4.1-03b `features/hr/components/StaffSalaryTable.test.tsx › TC-F13.4.1-03b: chặn lương và tỷ lệ ngoài biên`
    - AC-F13.4.1-04 Không đặt tỷ lệ hoa hồng cho người không phải huấn luyện viên (BR-F13-11)
      - TC-F13.4.1-04a `StaffSalaryIntegrationTest#rejectsCommissionForNonTrainer`
      - TC-F13.4.1-04b `features/hr/components/StaffSalaryTable.test.tsx › TC-F13.4.1-04b: người không phải huấn luyện viên không có ô `
    - AC-F13.4.1-05 Quản lý không sửa lương của mình (BR-F13-10)
      - TC-F13.4.1-05a `StaffSalaryIntegrationTest#managerCannotEditSelfOrPeerManager`
    - AC-F13.4.1-06 Chủ chuỗi sửa lương quản lý (BR-F13-10)
      - TC-F13.4.1-06a `StaffSalaryIntegrationTest#ownerCanEditManagerSalary`
    - AC-F13.4.1-07 Không sửa nhân viên chi nhánh khác (BR-F13-10)
      - TC-F13.4.1-07a `StaffSalaryIntegrationTest#managerCannotEditOtherBranchStaff`
    - AC-F13.4.1-08 Đổi tỷ lệ không đổi hoa hồng đã chốt (BR-F13-11)
      - TC-F13.4.1-08a `StaffSalaryIntegrationTest#updatingCommissionRateDoesNotMutatePastPtSessions`
    - AC-F13.4.1-09 Lưu giá trị cũ không ghi nhật ký (BR-F13-11)
      - TC-F13.4.1-09a `StaffSalaryIntegrationTest#noOpSalaryUpdateDoesNotWriteAuditLog`
      - TC-F13.4.1-09b `features/hr/pages/ShiftsPage.test.tsx › TC-F13.4.1-09b: sửa lương ở tab Nhân viên, bảng tải lại sau `
    - AC-F13.4.1-10 Lễ tân, huấn luyện viên không xem được danh sách (BR-F13-01)
      - TC-F13.4.1-10a `StaffSalaryIntegrationTest#rejectsReceptionistAndTrainer`
    - AC-F13.4.1-11 Không sửa lương nhân viên đã ngừng làm việc (BR-F13-10)
      - TC-F13.4.1-11a `StaffSalaryIntegrationTest#rejectsInactiveStaff`
- **UC-F13.5** Tính, chốt và đánh dấu đã trả bảng lương tháng
  - **US-F13.5.1** Tính bảng lương tháng (Không có issue riêng (ADR 0015)) ✅ mọi AC có TC
    - AC-F13.5.1-01 Tính đúng công thức (BR-F13-12, BR-F13-13)
      - TC-F13.5.1-01a `PayrollServiceIntegrationTest#calculatesFullPayrollFormulaAndCounts`
      - TC-F13.5.1-01b `PayrollCalculatorTest#calculatesStandardFormula`
      - TC-F13.5.1-01c `features/hr/components/PayrollTable.test.tsx › TC-F13.5.1-01c: mỗi dòng đủ cột theo thứ tự, tiền định dạng `
      - TC-F13.5.1-01d `features/hr/pages/PayrollPage.test.tsx › TC-F13.5.1-01d, TC-F13.5.2-04b, TC-F13.5.2-06b: tháng chưa t`
    - AC-F13.5.1-02 Hoa hồng theo ngày tập, không theo ngày xác nhận (BR-F13-12)
      - TC-F13.5.1-02a `PayrollServiceIntegrationTest#commissionUsesSessionStartDateInVnTime`
    - AC-F13.5.1-03 Khấu trừ làm tròn đến đồng (BR-F13-13)
      - TC-F13.5.1-03a `PayrollCalculatorTest#roundsDeductionHalfUpToIntegerVnd`
      - TC-F13.5.1-03b `PayrollCalculatorTest#doesNotOverflowAtMaxBaseSalary`
    - AC-F13.5.1-04 Nhân viên không có ca, không có buổi PT (BR-F13-12, BR-F13-13)
      - TC-F13.5.1-04a `PayrollCalculatorTest#zeroScheduledShiftsYieldsZeroDeduction`
      - TC-F13.5.1-04b `PayrollServiceIntegrationTest#staffWithoutShiftsOrPtSessionsGetsBaseSalary`
    - AC-F13.5.1-05 Vắng hết ca thì tổng bằng hoa hồng (BR-F13-13)
      - TC-F13.5.1-05a `PayrollCalculatorTest#allShiftsAbsentLeavesOnlyCommission`
    - AC-F13.5.1-06 Ca đã bỏ, ca tháng khác không tính (BR-F13-13)
      - TC-F13.5.1-06a `PayrollServiceIntegrationTest#excludesDeletedAndOtherMonthShiftsIncludesLateNightVnShift`
    - AC-F13.5.1-07 Tính lại ghi đè bản nháp (BR-F13-14)
      - TC-F13.5.1-07a `PayrollServiceIntegrationTest#recalculateOverwritesDraftWithoutDuplicate`
      - TC-F13.5.1-07b `features/hr/pages/PayrollPage.test.tsx › TC-F13.5.1-07b: tính lại bản nháp thì bảng hiện số mới, vẫn `
    - AC-F13.5.1-08 Tính lại không đụng dòng đã chốt (BR-F13-14)
      - TC-F13.5.1-08a `PayrollServiceIntegrationTest#recalculateDoesNotTouchConfirmedRows`
      - TC-F13.5.1-08b `features/hr/pages/PayrollPage.test.tsx › TC-F13.5.1-08b: bảng đã chốt vẫn tính lại được và nói rõ số `
    - AC-F13.5.1-09 Chỉ tính tháng đã kết thúc (BR-F13-12)
      - TC-F13.5.1-09a `PayrollServiceIntegrationTest#rejectsCurrentAndFutureMonths`
      - TC-F13.5.1-09b `PayrollControllerTest#rejectsInvalidMonthOnGet`
      - TC-F13.5.1-09c `PayrollControllerTest#rejectsInvalidMonthOnPost`
      - TC-F13.5.1-09d `features/hr/pages/PayrollPage.test.tsx › TC-F13.5.1-09d: chỉ chọn được tháng đã kết thúc theo giờ Việ`
    - AC-F13.5.1-10 Chép chi nhánh vào bảng lương (BR-F13-12)
      - TC-F13.5.1-10a `PayrollServiceIntegrationTest#copiesBranchIdAndIsolatesByBranch`
      - TC-F13.5.1-10b `PayrollServiceIntegrationTest#calculateAtNewBranchDoesNotOverwriteOldBranchDraftAfterTransfer`
    - AC-F13.5.1-11 Lễ tân, huấn luyện viên không tính, không xem được (BR-F13-01)
      - TC-F13.5.1-11a `PayrollServiceIntegrationTest#rejectsReceptionistTrainerAndMember`
      - TC-F13.5.1-11b `PayrollControllerTest#forbidsNonManagerRoles`
  - **US-F13.5.2** Chốt và đánh dấu đã trả (Không có issue riêng (ADR 0015)) ✅ mọi AC có TC
    - AC-F13.5.2-01 Chốt bảng lương (BR-F13-15)
      - TC-F13.5.2-01a `PayrollServiceIntegrationTest#confirmLocksAllDraftRows`
      - TC-F13.5.2-01b `features/hr/pages/PayrollPage.test.tsx › TC-F13.5.2-01b: chốt phải xác nhận; chốt xong chỉ còn đánh d`
    - AC-F13.5.2-02 Chốt tính lại số mới nhất (BR-F13-15)
      - TC-F13.5.2-02a `PayrollServiceIntegrationTest#confirmRecalculatesLatestAttendanceBeforeLocking`
    - AC-F13.5.2-03 Chặn chốt khi còn buổi PT chưa xác nhận (BR-F13-15)
      - TC-F13.5.2-03a `PayrollServiceIntegrationTest#confirmBlockedWhenBookedPtSessionsRemain`
      - TC-F13.5.2-03b `features/hr/pages/PayrollPage.test.tsx › TC-F13.5.2-03b: còn buổi PT chưa xác nhận thì hiện đúng câu `
    - AC-F13.5.2-04 Chốt khi chưa tính (BR-F13-15)
      - TC-F13.5.2-04a `PayrollServiceIntegrationTest#confirmWithoutCalculateReturns422`
      - TC-F13.5.2-04b `features/hr/pages/PayrollPage.test.tsx › TC-F13.5.1-01d, TC-F13.5.2-04b, TC-F13.5.2-06b: tháng chưa t`
    - AC-F13.5.2-05 Đánh dấu đã trả (BR-F13-14)
      - TC-F13.5.2-05a `PayrollServiceIntegrationTest#markPaidTransitionsConfirmedToPaid`
      - TC-F13.5.2-05b `features/hr/pages/PayrollPage.test.tsx › TC-F13.5.2-05b: đánh dấu đã trả bảng đã chốt`
      - TC-F13.5.2-05c `features/hr/pages/PayrollPage.test.tsx › TC-F13.5.2-05c: bảng vừa có dòng nháp vừa có dòng đã chốt th`
    - AC-F13.5.2-06 Đánh dấu đã trả khi chưa chốt (BR-F13-14)
      - TC-F13.5.2-06a `PayrollServiceIntegrationTest#markPaidWhenNotConfirmedReturns422`
      - TC-F13.5.2-06b `features/hr/pages/PayrollPage.test.tsx › TC-F13.5.1-01d, TC-F13.5.2-04b, TC-F13.5.2-06b: tháng chưa t`
    - AC-F13.5.2-07 Không chốt hai lần cùng lúc (BR-F13-17)
      - TC-F13.5.2-07a `PayrollConcurrencyIntegrationTest#concurrentConfirmAllowsOnlyOneWinner`
    - AC-F13.5.2-08 Chủ chuỗi chỉ xem (BR-F13-01)
      - TC-F13.5.2-08a `PayrollServiceIntegrationTest#ownerCanViewSamePayrollButCannotMutate`
      - TC-F13.5.2-08b `PayrollControllerTest#rejectsOwnerWithoutBranchId`
      - TC-F13.5.2-08c `PayrollControllerTest#forbidsOwnerWriteOperations`
      - TC-F13.5.2-08d `features/hr/pages/PayrollPage.test.tsx › TC-F13.5.2-08d: chủ chuỗi chọn chi nhánh, xem cùng bảng lươn`
    - AC-F13.5.2-09 Bảng lương có dòng tổng (BR-F13-14)
      - TC-F13.5.2-09a `PayrollServiceIntegrationTest#sheetTotalsAggregateAllRowsAccurately`
      - TC-F13.5.2-09b `features/hr/components/PayrollTable.test.tsx › TC-F13.5.2-09b: có dòng tổng cộng bốn cột tiền và nhãn trạng`
    - AC-F13.5.2-10 Không đánh dấu đã trả theo bảng cũ (BR-F13-17)
      - TC-F13.5.2-10a `PayrollServiceIntegrationTest#markPaidWithStaleRowSetReturns422`
    - AC-F13.5.2-11 Chấm công và chốt cùng lúc không lệch số (BR-F13-15, BR-F13-17)
      - TC-F13.5.2-11a `PayrollConcurrencyIntegrationTest#confirmWaitsForAttendanceInFlight`
      - TC-F13.5.2-11b `PayrollConcurrencyIntegrationTest#attendanceWaitsForConfirmInFlight`

### F14

- **UC-F14.1** Tạo mã giảm giá
  - **US-F14.1.1** Quản lý tạo mã giảm giá (Không có issue riêng (ADR 0015)) ✅ mọi AC có TC
    - AC-F14.1.1-01 Tạo mã phần trăm hợp lệ (BR-F14-02)
      - TC-F14.1.1-01a `PromotionCreateIntegrationTest#createPercentPromotion`
      - TC-F14.1.1-01b `features/promotions/pages/PromotionsPage.test.tsx › TC-F14.1.1-01b: tạo mã phần trăm với thời gian giờ Việt Nam `
    - AC-F14.1.1-02 Tạo mã số tiền không giới hạn lượt (BR-F14-02)
      - TC-F14.1.1-02a `PromotionCreateIntegrationTest#createFixedUnlimitedPromotion`
      - TC-F14.1.1-02b `features/promotions/pages/PromotionsPage.test.tsx › TC-F14.1.1-02b: đổi sang giảm tiền cố định ẩn mức giảm tối đ`
    - AC-F14.1.1-03 Mã trùng (BR-F14-01)
      - TC-F14.1.1-03a `PromotionCreateIntegrationTest#duplicateCodeCaseInsensitiveRejected`
      - TC-F14.1.1-03b `features/promotions/pages/PromotionsPage.test.tsx › TC-F14.1.1-03b: mã trùng hiện nguyên văn thông báo tiếng Việ`
    - AC-F14.1.1-04 Biên phần trăm (BR-F14-02)
      - TC-F14.1.1-04a `PromotionCreateIntegrationTest#percentValueBoundaries`
      - TC-F14.1.1-04b `IntegerRequestTest#rejectsFractionsWithFieldName`
    - AC-F14.1.1-05 Biên số tiền và mức giảm tối đa (BR-F14-02)
      - TC-F14.1.1-05a `PromotionCreateIntegrationTest#fixedValueAndMaxDiscountBoundaries`
    - AC-F14.1.1-06 Thời gian sai (BR-F14-02)
      - TC-F14.1.1-06a `PromotionCreateIntegrationTest#invalidTimeRangeRejected`
      - TC-F14.1.1-06b `features/promotions/pages/PromotionsPage.test.tsx › TC-F14.1.1-06b: không gửi yêu cầu khi hai mốc thời gian bị đ`
    - AC-F14.1.1-07 Mã sai định dạng (BR-F14-01)
      - TC-F14.1.1-07a `PromotionCreateIntegrationTest#invalidCodeFormatReturns400`
    - AC-F14.1.1-08 Phạm vi chi nhánh khi tạo (BR-F14-09)
      - TC-F14.1.1-08a `PromotionCreateIntegrationTest#branchScopeOnCreate`
      - TC-F14.1.1-08b `features/promotions/pages/PromotionsPage.test.tsx › TC-F14.1.1-08b: chủ chuỗi có thể tạo mã cho một chi nhánh ho`
    - AC-F14.1.1-09 Phân quyền (BR-F14-09)
      - TC-F14.1.1-09a `PromotionCreateIntegrationTest#createAuthorization`
    - AC-F14.1.1-10 Ghi nhật ký (BR-F14-11)
      - TC-F14.1.1-10a `PromotionCreateIntegrationTest#createWritesAuditLog`
- **UC-F14.2** Sửa, ngừng, mở lại mã giảm giá
  - **US-F14.2.1** Quản lý sửa hoặc ngừng mã ✅ mọi AC có TC
    - AC-F14.2.1-01 Gia hạn và đổi số lượt (BR-F14-10)
      - TC-F14.2.1-01a `PromotionUpdateIntegrationTest#extendEndDateAndIncreaseUsageLimit`
      - TC-F14.2.1-01b `IntegerRequestTest#rejectsFractionsWithFieldName`
    - AC-F14.2.1-02 Số lượt tối đa nhỏ hơn số đã dùng (BR-F14-10)
      - TC-F14.2.1-02a `PromotionUpdateIntegrationTest#usageLimitCannotBeLessThanUsedCount`
      - TC-F14.2.1-02b `features/promotions/pages/PromotionsPage.test.tsx › TC-F14.2.1-02b: giữ form và hiện lỗi 422 khi giới hạn lượt q`
    - AC-F14.2.1-03 Khóa mức giảm khi mã đã có lượt dùng (BR-F14-10)
      - TC-F14.2.1-03a `PromotionUpdateIntegrationTest#discountLockedWhenUsedCountPositive`
      - TC-F14.2.1-03b `features/promotions/pages/PromotionsPage.test.tsx › TC-F14.2.1-03b, TC-F14.2.1-08b: giữ mức giảm và thời điểm ch`
    - AC-F14.2.1-04 Ngừng và mở lại (BR-F14-10)
      - TC-F14.2.1-04a `PromotionUpdateIntegrationTest#deactivateAndActivateTransitions`
      - TC-F14.2.1-04b `InvoicePromotionApplyIntegrationTest#minAmountUsageLimitBranchAndDeactivateGuards`
      - TC-F14.2.1-04c `features/promotions/pages/PromotionsPage.test.tsx › TC-F14.2.1-04c: ngừng và mở lại sau xác nhận, dựa vào trạng `
    - AC-F14.2.1-05 Phạm vi sửa (BR-F14-09)
      - TC-F14.2.1-05a `PromotionUpdateIntegrationTest#editScopeForManagerAndOwner`
      - TC-F14.2.1-05b `features/promotions/pages/PromotionsPage.test.tsx › TC-F14.2.1-05b: quản lý chỉ xem mã toàn chuỗi, chủ chuỗi có `
    - AC-F14.2.1-06 Hai người sửa cùng lúc (BR-F14-12)
      - TC-F14.2.1-06a `PromotionUpdateIntegrationTest#staleVersionReturns409`
      - TC-F14.2.1-06b `features/promotions/pages/PromotionsPage.test.tsx › TC-F14.2.1-06b: xung đột khóa lưu cho tới khi tải lại bản mớ`
    - AC-F14.2.1-07 Ghi nhật ký (BR-F14-11)
      - TC-F14.2.1-07a `PromotionUpdateIntegrationTest#updateAndDeactivateWriteAuditLogs`
      - TC-F14.2.1-07b `PromotionUpdateIntegrationTest#valueChangeAuditCarriesType`
    - AC-F14.2.1-08 Sửa mã đã hết hạn (BR-F14-10)
      - TC-F14.2.1-08a `PromotionUpdateIntegrationTest#editExpiredPromotionKeepsOldEndAtOrRejectsNewPastEndAt`
      - TC-F14.2.1-08b `features/promotions/pages/PromotionsPage.test.tsx › TC-F14.2.1-03b, TC-F14.2.1-08b: giữ mức giảm và thời điểm ch`
- **UC-F14.3** Xem danh sách mã giảm giá
  - **US-F14.3.1** Quản lý xem mã trong phạm vi ✅ mọi AC có TC
    - AC-F14.3.1-01 Phạm vi xem (BR-F14-09)
      - TC-F14.3.1-01a `PromotionListIntegrationTest#listAndDetailScope`
      - TC-F14.3.1-01b `features/promotions/pages/PromotionsPage.test.tsx › TC-F14.3.1-01b: lỗi tải danh sách hiện tiếng Việt và có thể `
    - AC-F14.3.1-02 Tình trạng hiển thị (BR-F14-13)
      - TC-F14.3.1-02a `PromotionDiscountTest#displayStatusPriorityWithFixedClock`
      - TC-F14.3.1-02b `PromotionListIntegrationTest#filterByDisplayStatusInDatabase`
      - TC-F14.3.1-02b `features/promotions/pages/PromotionsPage.test.tsx › TC-F14.3.1-02b, TC-F14.3.1-03b, TC-F18.4.1-01d: báo trạng th`
      - TC-F14.3.1-02c `features/promotions/pages/PromotionsPage.test.tsx › TC-F14.3.1-02c: giữ bộ lọc và về trang hợp lệ khi ngừng mã c`
    - AC-F14.3.1-03 Tìm theo mã (BR-F14-13)
      - TC-F14.3.1-03a `PromotionListIntegrationTest#searchByPartialCodeCaseInsensitive`
      - TC-F14.3.1-03b `features/promotions/pages/PromotionsPage.test.tsx › TC-F14.3.1-02b, TC-F14.3.1-03b, TC-F18.4.1-01d: báo trạng th`
- **UC-F14.4** Áp mã vào hóa đơn chờ thanh toán
  - **US-F14.4.1** Lễ tân áp mã giảm giá cho khách ✅ mọi AC có TC
    - AC-F14.4.1-01 Phần trăm có mức giảm tối đa (BR-F14-03)
      - TC-F14.4.1-01a `PromotionDiscountTest#percentCappedByMaxDiscount`
      - TC-F14.4.1-01b `InvoicePromotionApplyIntegrationTest#applyPercentWithMaxDiscountAndNormalizedInput`
      - TC-F14.4.1-01b `features/promotions/components/PromotionCodeInput.test.tsx › TC-F14.4.1-01b, TC-F14.4.1-16b: gửi mã và dùng tổng do serve`
      - TC-F14.4.1-01c `features/packages/pages/SellPackagePage.test.tsx › TC-F14.4.1-01c: hóa đơn vừa tạo hiện tổng mới sau khi áp mã`
    - AC-F14.4.1-02 Phần trăm làm tròn xuống (BR-F14-03)
      - TC-F14.4.1-02a `PromotionDiscountTest#percentFloorsFractionalVnd`
      - TC-F14.4.1-02b `InvoicePromotionApplyIntegrationTest#applyFloorAndCapAtSubtotalThenPayZero`
    - AC-F14.4.1-03 Số tiền lớn hơn tạm tính (BR-F14-03)
      - TC-F14.4.1-03a `PromotionDiscountTest#fixedCappedAtSubtotal`
      - TC-F14.4.1-03b `InvoicePromotionApplyIntegrationTest#applyFloorAndCapAtSubtotalThenPayZero`
    - AC-F14.4.1-04 Chia số tiền giảm xuống từng dòng (BR-F14-05)
      - TC-F14.4.1-04a `InvoicePromotionApplyIntegrationTest#allocateDiscountAcrossMultipleItemsAndRemainder`
    - AC-F14.4.1-05 Phần lẻ khi chia (BR-F14-05)
      - TC-F14.4.1-05a `InvoicePromotionApplyIntegrationTest#allocateDiscountAcrossMultipleItemsAndRemainder`
    - AC-F14.4.1-06 Biên thời gian (BR-F14-04)
      - TC-F14.4.1-06a `InvoicePromotionApplyIntegrationTest#timeWindowBoundaries`
      - TC-F14.4.1-06b `features/promotions/components/PromotionCodeInput.test.tsx › TC-F14.4.1-06b: hiện nguyên văn lỗi 422 và cho gửi lại mã`
    - AC-F14.4.1-07 Biên giá trị tối thiểu (BR-F14-04)
      - TC-F14.4.1-07a `InvoicePromotionApplyIntegrationTest#minAmountUsageLimitBranchAndDeactivateGuards`
    - AC-F14.4.1-08 Hết lượt và không giới hạn lượt (BR-F14-04, BR-F14-07)
      - TC-F14.4.1-08a `InvoicePromotionApplyIntegrationTest#minAmountUsageLimitBranchAndDeactivateGuards`
    - AC-F14.4.1-09 Phạm vi chi nhánh của mã (BR-F14-04)
      - TC-F14.4.1-09a `InvoicePromotionApplyIntegrationTest#minAmountUsageLimitBranchAndDeactivateGuards`
    - AC-F14.4.1-10 Mỗi hóa đơn một mã (BR-F14-04)
      - TC-F14.4.1-10a `InvoicePromotionApplyIntegrationTest#invoiceStateTransferFeeSinglePromoAndServerPrice`
    - AC-F14.4.1-11 Từ chối hóa đơn phí chuyển nhượng (BR-F14-04)
      - TC-F14.4.1-11a `InvoicePromotionApplyIntegrationTest#invoiceStateTransferFeeSinglePromoAndServerPrice`
    - AC-F14.4.1-12 Hóa đơn không còn chờ (BR-F14-04)
      - TC-F14.4.1-12a `InvoicePromotionApplyIntegrationTest#invoiceStateTransferFeeSinglePromoAndServerPrice`
    - AC-F14.4.1-13 Số tiền từ trình duyệt bị bỏ qua (BR-F14-03)
      - TC-F14.4.1-13a `InvoicePromotionApplyIntegrationTest#invoiceStateTransferFeeSinglePromoAndServerPrice`
    - AC-F14.4.1-14 Phân quyền (BR-F14-09)
      - TC-F14.4.1-14a `InvoicePromotionApplyIntegrationTest#applyAuthorizationAndBranchScope`
    - AC-F14.4.1-15 Hai hóa đơn tranh lượt cuối (BR-F14-12)
      - TC-F14.4.1-15a `InvoicePromotionConcurrencyIntegrationTest#twoInvoicesRaceForLastPromotionUse`
      - TC-F14.4.1-15b `InvoicePromotionConcurrencyIntegrationTest#twoDifferentPromotionsRaceOnSameInvoice`
      - TC-F14.4.1-15d `features/packages/pages/SellPackagePage.test.tsx › TC-F14.4.1-15d: tải lại hóa đơn vừa tạo khi áp mã gặp 409 và`
    - AC-F14.4.1-16 Nhập chữ thường, có khoảng trắng (BR-F14-01)
      - TC-F14.4.1-16a `InvoicePromotionApplyIntegrationTest#applyPercentWithMaxDiscountAndNormalizedInput`
      - TC-F14.4.1-16b `features/promotions/components/PromotionCodeInput.test.tsx › TC-F14.4.1-01b, TC-F14.4.1-16b: gửi mã và dùng tổng do serve`
      - TC-F14.4.1-16c `features/promotions/components/PromotionCodeInput.test.tsx › TC-F14.4.1-16c: báo lỗi mã dài 51 ký tự tính cả khoảng trắng`
    - AC-F14.4.1-17 Số tiền giảm chốt lúc áp (BR-F14-08)
      - TC-F14.4.1-17a `InvoicePromotionApplyIntegrationTest#lockedDiscountAfterDeactivateAndMemberPortalInvoice`
    - AC-F14.4.1-18 Hoa hồng PT dùng giá sau giảm (BR-F14-06)
      - TC-F14.4.1-18a `PromotionPtCommissionTest#ptCommissionUsesNetPriceAfterAllocatedDiscount`
    - AC-F14.4.1-19 Hiện mã trên hóa đơn (BR-F14-15)
      - TC-F14.4.1-19a `InvoicePromotionIntegrationTest#invoiceDetailAndPdfShowPromotionCodeWhenApplied`
      - TC-F14.4.1-19b `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F14.4.1-19b: chủ chuỗi thấy mã đã áp trên hóa đơn chờ`
      - TC-F14.4.1-19c `InvoicePromotionIntegrationTest#inactivePromotionStillDisplaysOnDetailAndPdfAndReleasesOnCancel`
    - AC-F14.4.1-20 Áp mã cho hóa đơn chờ do hội viên tạo ở F7 (BR-F14-14)
      - TC-F14.4.1-20a `InvoicePromotionApplyIntegrationTest#lockedDiscountAfterDeactivateAndMemberPortalInvoice`
      - TC-F14.4.1-20b `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F14.4.1-20b, TC-F14.5.1-01c: áp và gỡ mã hóa đơn hội viên`
- **UC-F14.5** Gỡ mã khỏi hóa đơn, trả lượt khi hóa đơn bị hủy
  - **US-F14.5.1** Lễ tân gỡ mã nhập nhầm ✅ mọi AC có TC
    - AC-F14.5.1-01 Gỡ mã (BR-F14-07)
      - TC-F14.5.1-01a `InvoicePromotionRemoveIntegrationTest#removePromotionRestoresTotalsAndAllowsReapply`
      - TC-F14.5.1-01b `features/promotions/components/PromotionCodeInput.test.tsx › TC-F14.5.1-01b: gỡ mã theo hóa đơn và cập nhật tổng từ phản `
      - TC-F14.5.1-01c `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F14.4.1-20b, TC-F14.5.1-01c: áp và gỡ mã hóa đơn hội viên`
    - AC-F14.5.1-02 Gỡ mã rồi áp mã khác (BR-F14-07)
      - TC-F14.5.1-02a `InvoicePromotionRemoveIntegrationTest#removePromotionRestoresTotalsAndAllowsReapply`
    - AC-F14.5.1-03 Gỡ mã sai trạng thái (BR-F14-06)
      - TC-F14.5.1-03a `InvoicePromotionRemoveIntegrationTest#removeInvalidStatusOrWithoutPromotionReturns422`
    - AC-F14.5.1-04 Hủy hóa đơn trả lượt (BR-F14-07)
      - TC-F14.5.1-04a `InvoicePromotionIntegrationTest#cancelPendingInvoiceAtCounterReleasesPromotionUsage`
      - TC-F14.5.1-04b `InvoicePromotionIntegrationTest#concurrentCancelOfSamePendingInvoiceReleasesPromotionOnce`
      - TC-F14.5.1-04c `InvoicePromotionIntegrationTest#inactivePromotionStillDisplaysOnDetailAndPdfAndReleasesOnCancel`
    - AC-F14.5.1-05 Tự hủy hóa đơn cổng hội viên trả lượt (BR-F14-07)
      - TC-F14.5.1-05a `InvoicePromotionIntegrationTest#expiredPortalInvoiceCancelReleasesPromotionUsage`
    - AC-F14.5.1-06 Gỡ mã đã ngừng hoặc hết hạn vẫn trả lượt (BR-F14-07)
      - TC-F14.5.1-06a `InvoicePromotionRemoveIntegrationTest#removeDeactivatedPromotionStillReleasesUsage`
    - AC-F14.5.1-07 Hoàn tiền hóa đơn có mã (BR-F14-07)
      - TC-F14.5.1-07a `InvoicePromotionRemoveIntegrationTest#refundPaidInvoiceDoesNotReleasePromotionUsage`

### F15

- **UC-F15.1** Tạo yêu cầu bảo lưu gói
  - **US-F15.1.1** Lễ tân tạo yêu cầu bảo lưu cho hội viên (Không có issue riêng (ADR 0015)) ✅ mọi AC có TC
    - AC-F15.1.1-01 Tạo yêu cầu hợp lệ (BR-F15-02)
      - TC-F15.1.1-01a `MembershipFreezeCreateIntegrationTest#createValidFreezeRequest`
      - TC-F15.1.1-01b `features/membership-changes/__tests__/MembershipChangesPage.test.tsx › TC-F15.1.1-01b: lễ tân tìm bằng số điện thoại rồi chọn gói đ`
      - TC-F15.1.1-01c `IntegerRequestTest#rejectsFractionsWithFieldName`
    - AC-F15.1.1-02 Số ngày ở biên (BR-F15-02)
      - TC-F15.1.1-02a `MembershipFreezeCreateIntegrationTest#freezeDaysBoundary`
    - AC-F15.1.1-03 Gói hết buổi bị từ chối (BR-F15-01)
      - TC-F15.1.1-03a `MembershipFreezeCreateIntegrationTest#rejectSessionPackageWithZeroRemaining`
    - AC-F15.1.1-04 Gói không đang dùng bị từ chối (BR-F15-01)
      - TC-F15.1.1-04a `MembershipFreezeCreateIntegrationTest#rejectNonActiveMembership`
    - AC-F15.1.1-05 Đã bảo lưu đủ số lần (BR-F15-03)
      - TC-F15.1.1-05a `MembershipFreezeCreateIntegrationTest#rejectMaxFreezeTimesReached`
    - AC-F15.1.1-06 Đã có yêu cầu chờ (BR-F15-03)
      - TC-F15.1.1-06a `MembershipFreezeCreateIntegrationTest#rejectDuplicatePendingFreeze`
    - AC-F15.1.1-07 Còn lịch đặt trong khoảng bảo lưu (BR-F15-05)
      - TC-F15.1.1-07a `MembershipFreezeCreateIntegrationTest#rejectWhenBookedScheduleInFreezeRange`
    - AC-F15.1.1-08 Ngày bắt đầu sai (BR-F15-02)
      - TC-F15.1.1-08a `MembershipFreezeCreateIntegrationTest#rejectInvalidFromDate`
      - TC-F15.1.1-08b `features/membership-changes/__tests__/MembershipChangesPage.test.tsx › TC-F15.1.1-08b: chặn ngày kết thúc trước ngày bắt đầu`
    - AC-F15.1.1-09 Phân quyền (BR-F15-12)
      - TC-F15.1.1-09a `MembershipFreezeCreateIntegrationTest#authorizationAndScope`
    - AC-F15.1.1-10 Còn bảo lưu đã duyệt chưa kết thúc (BR-F15-03)
      - TC-F15.1.1-10a `MembershipFreezeCreateIntegrationTest#rejectWhenApprovedFreezeNotYetEnded`
    - AC-F15.1.1-11 Chặn bảo lưu khi gói đang chờ chuyển nhượng (BR-F15-01)
      - TC-F15.1.1-11a `MembershipFreezeCreateIntegrationTest#rejectFreezeWhenPendingTransferExists`
- **UC-F15.2** Duyệt hoặc từ chối yêu cầu bảo lưu
  - **US-F15.2.1** Quản lý duyệt hoặc từ chối bảo lưu ✅ mọi AC có TC
    - AC-F15.2.1-01 Duyệt cộng ngày hết hạn (BR-F15-04)
      - TC-F15.2.1-01a `MembershipFreezeDecisionIntegrationTest#approveExtendsEndDate`
      - TC-F15.2.1-01b `features/membership-changes/__tests__/MembershipChangesPage.test.tsx › TC-F15.2.1-01b: quản lý xác nhận duyệt và gửi yêu cầu một lầ`
    - AC-F15.2.1-02 Dời gói nối tiếp (BR-F15-04)
      - TC-F15.2.1-02a `MembershipFreezeDecisionIntegrationTest#approveShiftsUpcomingMembership`
    - AC-F15.2.1-03 Bảo lưu bắt đầu hôm nay thì FROZEN ngay (BR-F15-04)
      - TC-F15.2.1-03a `MembershipFreezeDecisionIntegrationTest#approveStartingTodayFreezesImmediatelyAndBlocksCheckin`
    - AC-F15.2.1-04 Tác vụ nền đổi trạng thái đúng ngày (BR-F15-04)
      - TC-F15.2.1-04a `MembershipLifecycleIntegrationTest#freezeAndUnfreezeDailyLifecycle`
    - AC-F15.2.1-05 Kiểm lại lúc duyệt (BR-F15-01)
      - TC-F15.2.1-05a `MembershipFreezeDecisionIntegrationTest#revalidatesOnApprove`
    - AC-F15.2.1-06 Từ chối (BR-F15-12)
      - TC-F15.2.1-06a `MembershipFreezeDecisionIntegrationTest#rejectFreezeRequest`
      - TC-F15.2.1-06b `features/membership-changes/__tests__/MembershipChangesPage.test.tsx › TC-F15.2.1-06b: xác nhận %s và hiển thị lỗi API để thử lại`
    - AC-F15.2.1-07 Không duyệt hai lần (BR-F15-04)
      - TC-F15.2.1-07a `MembershipFreezeDecisionIntegrationTest#cannotDecideTwice`
      - TC-F15.2.1-07b `MembershipFreezeConcurrencyIntegrationTest#concurrentApproveOnlySucceedsOnce`
      - TC-F15.2.1-07b `features/membership-changes/__tests__/MembershipChangesPage.test.tsx › TC-F15.2.1-07b: đang chờ duyệt thì chỉ gửi một POST và giữ b`
      - TC-F15.2.1-07c `features/membership-changes/__tests__/MembershipChangesPage.test.tsx › TC-F15.2.1-07c: rời màn rồi quay lại vẫn khóa thao tác và nh`
    - AC-F15.2.1-08 Lễ tân không được duyệt (BR-F15-12)
      - TC-F15.2.1-08a `MembershipFreezeDecisionIntegrationTest#approveRejectAuthorization`
    - AC-F15.2.1-09 Ghi nhật ký (BR-F15-13)
      - TC-F15.2.1-09a `MembershipFreezeDecisionIntegrationTest#auditLogRecordedOnApproveAndReject`
    - AC-F15.2.1-10 Không đặt lịch mới trong kỳ bảo lưu đã duyệt (BR-F15-14)
      - TC-F15.2.1-10a `MembershipFreezeDecisionIntegrationTest#blocksBookingInsideApprovedFreezePeriod`
    - AC-F15.2.1-11 Gói SESSION hết buổi trước kỳ bảo lưu không bị đóng băng và không dời ngược gói nối tiếp (BR-F15-04, BR-F15-06)
      - TC-F15.2.1-11a `MembershipFreezeCancelIntegrationTest#cancelApprovedFreezeOnExhaustedSessionDoesNotShiftUpcoming`
      - TC-F15.2.1-11b `MembershipFreezeCancelIntegrationTest#dailyJobSkipsFreezingExhaustedSessionAndActivatesUpcoming`
- **UC-F15.3** Hủy yêu cầu bảo lưu, kết thúc bảo lưu sớm
  - **US-F15.3.1** Quản lý kết thúc bảo lưu sớm ✅ mọi AC có TC
    - AC-F15.3.1-01 Lễ tân hủy yêu cầu chờ (BR-F15-12)
      - TC-F15.3.1-01a `MembershipFreezeCancelIntegrationTest#receptionistCancelsPendingFreeze`
    - AC-F15.3.1-02 Kết thúc sớm trả lại ngày chưa dùng (BR-F15-06)
      - TC-F15.3.1-02a `MembershipFreezeCancelIntegrationTest#managerEndsOngoingFreezeEarly`
    - AC-F15.3.1-03 Kết thúc trước ngày bắt đầu (BR-F15-06)
      - TC-F15.3.1-03a `MembershipFreezeCancelIntegrationTest#managerCancelsApprovedFreezeBeforeStart`
    - AC-F15.3.1-04 Lễ tân không kết thúc sớm được (BR-F15-12)
      - TC-F15.3.1-04a `MembershipFreezeCancelIntegrationTest#receptionistCannotCancelApprovedFreeze`
      - TC-F15.3.1-04b `features/membership-changes/__tests__/MembershipChangesPage.test.tsx › TC-F15.3.1-04b: lễ tân không được kết thúc bảo lưu đã duyệt`
    - AC-F15.3.1-05 Kết thúc đúng ngày bắt đầu không vi phạm ràng buộc ngày (BR-F15-06)
      - TC-F15.3.1-05a `MembershipFreezeCancelIntegrationTest#managerEndsFreezeOnStartDateWithoutViolatingConstraint`
    - AC-F15.3.1-06 Gói đã hết hạn hoặc không còn hiệu lực trả 409 khi kết thúc bảo lưu (BR-F15-06)
      - TC-F15.3.1-06a `MembershipFreezeCancelIntegrationTest#cancelApprovedFreezeWhenMembershipExpiredReturns409`
- **UC-F15.4** Tạo yêu cầu chuyển nhượng và hóa đơn phí
  - **US-F15.4.1** Lễ tân tạo chuyển nhượng gói ✅ mọi AC có TC
    - AC-F15.4.1-01 Tạo hợp lệ (BR-F15-09)
      - TC-F15.4.1-01a `MembershipTransferCreateIntegrationTest#createValidTransfer`
      - TC-F15.4.1-01b `features/membership-changes/__tests__/MembershipChangesPage.test.tsx › TC-F15.4.1-01b: chọn người nhận theo mã HV và gửi đúng ID hộ`
      - TC-F15.4.1-01c `IntegerRequestTest#rejectsFractionsWithFieldName`
    - AC-F15.4.1-02 Biên số ngày còn lại (BR-F15-07)
      - TC-F15.4.1-02a `MembershipTransferCreateIntegrationTest#minDaysBoundary`
    - AC-F15.4.1-03 Gói hết buổi (BR-F15-07)
      - TC-F15.4.1-03a `MembershipTransferCreateIntegrationTest#rejectZeroRemainingSessions`
    - AC-F15.4.1-04 Gói đang bảo lưu hoặc còn lịch (BR-F15-07)
      - TC-F15.4.1-04a `MembershipTransferCreateIntegrationTest#rejectFrozenOrPendingFreezeOrBookedSchedule`
      - TC-F15.4.1-04b `MembershipTransferCreateIntegrationTest#pastBookedClassDoesNotBlockButUpcomingSameBranchClassBlocks`
    - AC-F15.4.1-05 Người nhận không hợp lệ (BR-F15-08)
      - TC-F15.4.1-05a `MembershipTransferCreateIntegrationTest#rejectInvalidRecipient`
      - TC-F15.4.1-05b `features/membership-changes/__tests__/MembershipChangesPage.test.tsx › TC-F15.4.1-05b: đổi hội viên chuyển xóa gói cũ và loại chính`
    - AC-F15.4.1-06 Phí do server tính (BR-F15-09)
      - TC-F15.4.1-06a `MembershipTransferCreateIntegrationTest#serverComputesFeeIgnoringClientFee`
    - AC-F15.4.1-07 Đã có chuyển nhượng chờ (BR-F15-07)
      - TC-F15.4.1-07a `MembershipTransferCreateIntegrationTest#rejectDuplicatePendingTransfer`
    - AC-F15.4.1-08 Không giảm giá phí chuyển nhượng (BR-F15-09)
      - TC-F15.4.1-08a `MembershipTransferCreateIntegrationTest#transferFeeInvoiceRejectsDiscount`
      - TC-F15.4.1-08b `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F15.4.1-08b: hóa đơn phí chuyển nhượng ẩn ô mã giảm giá k`
    - AC-F15.4.1-09 Chủ chuỗi không tạo chuyển nhượng, không thu phí (BR-F15-12, BR-F18-05)
      - TC-F15.4.1-09a `MembershipTransferCreateIntegrationTest#ownerForbiddenAndOutOfScopeNotFound`
      - TC-F15.4.1-09b `features/membership-changes/__tests__/MembershipChangesPage.test.tsx › TC-F15.4.1-09b: chủ chuỗi chỉ xem và quyết định, không có fo`
    - AC-F15.4.1-10 Gói riêng chi nhánh chỉ chuyển cho hội viên cùng chi nhánh (BR-F15-08)
      - TC-F15.4.1-10a `MembershipTransferCreateIntegrationTest#branchPackageRejectsOtherBranchRecipientButChainPackageAllows`
    - AC-F15.4.1-11 Chặn hai chuyển nhượng chờ cùng loại cho cùng người nhận (BR-F15-08)
      - TC-F15.4.1-11a `MembershipTransferCreateIntegrationTest#rejectSecondPendingTransferToSameRecipient`
- **UC-F15.5** Hoàn tất hoặc hủy chuyển nhượng theo hóa đơn phí
  - **US-F15.5.1** Thu phí xong thì gói chuyển sang người nhận ✅ mọi AC có TC
    - AC-F15.5.1-01 Hoàn tất khi PAID (BR-F15-10)
      - TC-F15.5.1-01a `MembershipTransferCompleteIntegrationTest#completesTransferWhenInvoicePaid`
      - TC-F15.5.1-01b `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F15.5.1-01b: thu phí chuyển nhượng xong hiện thông báo gó`
    - AC-F15.5.1-02 Hết buổi trước khi thu phí (BR-F15-10)
      - TC-F15.5.1-02a `MembershipTransferCompleteIntegrationTest#abortsTransferAndCancelsInvoiceInNewTransactionWhenSourceUsedUp`
      - TC-F15.5.1-02b `MembershipTransferCompleteIntegrationTest#expiredSourceEndDateAbortsTransferOnPay`
    - AC-F15.5.1-03 Hủy hóa đơn phí (BR-F15-11)
      - TC-F15.5.1-03a `MembershipTransferCompleteIntegrationTest#cancellingInvoiceCancelsTransfer`
    - AC-F15.5.1-04 Hoa hồng PT của gói nhận (BR-F15-10)
      - TC-F15.5.1-04a `PtSessionCompletionApiIntegrationTest#commissionFollowsMembershipTransferToOriginalInvoiceItem`
      - TC-F15.5.1-04b `PtSessionCompletionApiIntegrationTest#commissionFollowsMultiHopMembershipTransfer`
    - AC-F15.5.1-05 Hóa đơn phí tại quầy không tự hủy (BR-F15-11)
      - TC-F15.5.1-05a `MembershipTransferCompleteIntegrationTest#counterTransferInvoiceIsNotExpiredByPortalJob`
    - AC-F15.5.1-06 Người nhận ngừng hoạt động (BR-F15-11)
      - TC-F15.5.1-06a `MembershipTransferCompleteIntegrationTest#inactiveRecipientBlocksPayThenCancelInvoiceClearsTransfer`
      - TC-F15.5.1-06b `MembershipTransferCompleteIntegrationTest#recipientAcquiredSameTypeBeforePayReturns422`
    - AC-F15.5.1-07 Đặt thêm lịch trong lúc chờ thu phí (BR-F15-07, BR-F15-10)
      - TC-F15.5.1-07a `MembershipTransferCompleteIntegrationTest#upcomingClassBookedAfterTransferCreationBlocksPayment`
      - TC-F15.5.1-07b `MembershipTransferCompleteIntegrationTest#ptSessionBookedAfterTransferCreationBlocksPayment`
    - AC-F15.5.1-08 Không hoàn tiền hóa đơn phí chuyển nhượng (BR-F15-09)
      - TC-F15.5.1-08a `MembershipTransferCompleteIntegrationTest#rejectsRefundOnPaidTransferFeeInvoice`
- **UC-F15.6** Xem danh sách yêu cầu bảo lưu, chuyển nhượng
  - **US-F15.6.1** Xem yêu cầu trong chi nhánh ✅ mọi AC có TC
    - AC-F15.6.1-01 Lọc theo trạng thái và chi nhánh (BR-F15-12)
      - TC-F15.6.1-01a `MembershipChangeListIntegrationTest#listFreezesAndTransfersFilteredByScopeAndStatus`
      - TC-F15.6.1-01b `features/membership-changes/__tests__/MembershipChangesPage.test.tsx › TC-F15.6.1-01b: chủ chuỗi lọc bảo lưu theo hội viên và chi n`

### F16

- **UC-F16.1** Xem báo cáo doanh thu theo gói
  - **US-F16.1.1** Quản lý xem doanh thu theo gói (Không có issue riêng (ADR 0015)) ✅ mọi AC có TC
    - AC-F16.1.1-01 Gộp theo gói, trừ giảm giá (BR-F16-04)
      - TC-F16.1.1-01a `PackageReportIntegrationTest#aggregatesPackagesSubtractedDiscountSortedDesc`
    - AC-F16.1.1-02 Chỉ tính hóa đơn đã thanh toán (BR-F16-03)
      - TC-F16.1.1-02a `PackageReportIntegrationTest#ignoresNonPaidInvoices`
    - AC-F16.1.1-03 Tính theo ngày thanh toán, giờ Việt Nam (BR-F16-02, BR-F16-03)
      - TC-F16.1.1-03a `PackageReportIntegrationTest#respectsVietnamMidnightBoundary`
    - AC-F16.1.1-04 Dòng tổng theo loại, gồm khách lẻ (BR-F16-05)
      - TC-F16.1.1-04a `PackageReportIntegrationTest#includesWalkInProductAndTransferFeeTotals`
      - TC-F16.1.1-04b `features/reports/pages/ReportsPage.test.tsx › TC-F16.1.1-04b, TC-F16.1.1-07b: hiển thị bảng theo gói, 3 dò`
      - TC-F16.1.1-04c `features/reports/pages/ReportsPage.test.tsx › TC-F16.1.1-04c, TC-F16.1.1-07c: kỳ chỉ bán hàng hoặc chuyển `
    - AC-F16.1.1-05 Chỉ chi nhánh mình (BR-F16-01)
      - TC-F16.1.1-05a `ReportAccessIntegrationTest#managerBranchIdIgnored`
    - AC-F16.1.1-06 Gói ngừng bán và hóa đơn 0 đồng vẫn hiện (BR-F16-04)
      - TC-F16.1.1-06a `PackageReportIntegrationTest#includesInactiveAndZeroPricePackages`
    - AC-F16.1.1-07 Kỳ rỗng
      - TC-F16.1.1-07a `PackageReportIntegrationTest#emptyPeriodReturnsZeroTotals`
      - TC-F16.1.1-07b `features/reports/pages/ReportsPage.test.tsx › TC-F16.1.1-04b, TC-F16.1.1-07b: hiển thị bảng theo gói, 3 dò`
      - TC-F16.1.1-07c `features/reports/pages/ReportsPage.test.tsx › TC-F16.1.1-04c, TC-F16.1.1-07c: kỳ chỉ bán hàng hoặc chuyển `
    - AC-F16.1.1-08 Biểu đồ cột doanh thu theo gói (BR-F16-12)
      - TC-F16.1.1-08a `features/reports/pages/ReportsPage.test.tsx › TC-F16.1.1-08a: biểu đồ cột CSS hiển thị đúng thứ tự doanh t`
  - **US-F16.1.2** Lọc kỳ và chi nhánh dùng chung (Không có issue riêng (ADR 0015)) ✅ mọi AC có TC
    - AC-F16.1.2-01 Chủ chuỗi chọn chi nhánh (BR-F16-01)
      - TC-F16.1.2-01a `ReportAccessIntegrationTest#ownerCanSelectBranch`
      - TC-F16.1.2-01b `features/reports/pages/ReportsPage.test.tsx › TC-F16.1.2-01b, TC-F18.8.1-01b: báo cáo mặc định toàn chuỗi `
    - AC-F16.1.2-02 Chủ chuỗi bỏ trống chi nhánh xem toàn chuỗi; chi nhánh không tồn tại (BR-F16-01, BR-F18-12)
      - TC-F16.1.2-02a `ReportAccessIntegrationTest#ownerMissingOrUnknownBranch`
    - AC-F16.1.2-03 Vai trò không được xem (BR-F16-01)
      - TC-F16.1.2-03a `ReportAccessIntegrationTest#forbiddenAndUnauthorizedRoles`
      - TC-F16.1.2-03b `features/reports/pages/ReportsPage.test.tsx › TC-F16.1.2-03b: lễ tân không có mục Báo cáo trong menu và bị`
    - AC-F16.1.2-04 Biên kỳ báo cáo (BR-F16-02)
      - TC-F16.1.2-04a `ReportScopeResolverTest#periodBoundariesAndMessages`
      - TC-F16.1.2-04b `features/reports/pages/ReportsPage.test.tsx › TC-F16.1.2-04b: chặn ngày kết thúc sau hôm nay, ngày bắt đầu`
      - TC-F16.1.2-04c `ReportScopeResolverTest#multipleViolationsFollowRuleOrder`
    - AC-F16.1.2-05 Thiếu hoặc sai định dạng ngày (BR-F16-02)
      - TC-F16.1.2-05a `ReportAccessIntegrationTest#missingOrInvalidParameters`
      - TC-F16.1.2-05b `features/reports/pages/ReportsPage.test.tsx › TC-F16.1.2-05b: tải báo cáo lỗi (lần đầu hoặc khi tải lại) ẩ`
    - AC-F16.1.2-06 Chỉ đọc (BR-F16-10)
      - TC-F16.1.2-06a `ReportReadOnlyIntegrationTest#viewApisAreStrictlyReadOnly`
      - TC-F16.1.2-06b `ReportExportIntegrationTest#exportApiIsStrictlyReadOnly`
- **UC-F16.2** Xem báo cáo theo huấn luyện viên
  - **US-F16.2.1** Quản lý xem hoạt động của huấn luyện viên (Không có issue riêng (ADR 0015)) ✅ mọi AC có TC
    - AC-F16.2.1-01 Đếm buổi PT theo trạng thái và cộng hoa hồng (BR-F16-06, BR-F16-07)
      - TC-F16.2.1-01a `TrainerReportIntegrationTest#countsPtSessionsAndCommission`
      - TC-F16.2.1-01b `features/reports/pages/ReportsPage.test.tsx › TC-F16.2.1-01b, TC-F16.3.1-01b, TC-F16.3.1-04b: chuyển tab h`
      - TC-F16.2.1-01c `TrainerReportIntegrationTest#sortsTrainersWithSamePtCountByVietnameseName`
      - TC-F16.2.1-01d `ReportServiceSortingTest#trainersWithEqualPtDoneSortByVietnameseCollation`
    - AC-F16.2.1-02 Hoa hồng lấy đúng số đã chốt (BR-F16-07)
      - TC-F16.2.1-02a `TrainerReportIntegrationTest#commissionUsesSnapshottedAmount`
    - AC-F16.2.1-03 Buổi lớp và lượt đến lớp (BR-F16-06)
      - TC-F16.2.1-03a `TrainerReportIntegrationTest#countsClassSessionsAndAttendances`
    - AC-F16.2.1-04 Huấn luyện viên không có hoạt động
      - TC-F16.2.1-04a `TrainerReportIntegrationTest#activeTrainerWithoutActivityAppearsWithZeros`
    - AC-F16.2.1-05 Chỉ tính buổi ở chi nhánh đang xem (BR-F16-01, BR-F16-06)
      - TC-F16.2.1-05a `TrainerReportIntegrationTest#excludesSessionsFromOtherBranches`
    - AC-F16.2.1-06 Buổi PT theo ngày tập, giờ Việt Nam (BR-F16-02, BR-F16-06)
      - TC-F16.2.1-06a `TrainerReportIntegrationTest#respectsVietnamMidnightForPtStartAt`
    - AC-F16.2.1-07 Xác nhận muộn vẫn thuộc kỳ của ngày tập (BR-F16-06, BR-F16-07)
      - TC-F16.2.1-07a `TrainerReportIntegrationTest#lateConfirmationStillBelongsToSessionDate`
- **UC-F16.3** Xem báo cáo theo lớp
  - **US-F16.3.1** Quản lý xem mức lấp đầy của lớp (Không có issue riêng (ADR 0015)) ✅ mọi AC có TC
    - AC-F16.3.1-01 Gộp theo loại lớp và tính tỷ lệ (BR-F16-08)
      - TC-F16.3.1-01a `ClassReportIntegrationTest#aggregatesByClassTypeAndComputesRates`
      - TC-F16.3.1-01b `features/reports/pages/ReportsPage.test.tsx › TC-F16.2.1-01b, TC-F16.3.1-01b, TC-F16.3.1-04b: chuyển tab h`
      - TC-F16.3.1-01c `ClassReportIntegrationTest#sortsClassesWithEqualFillRateByVietnameseName`
      - TC-F16.3.1-01d `ReportServiceSortingTest#classesWithEqualFillRateSortByVietnameseCollation`
    - AC-F16.3.1-02 Buổi bị hủy và chỗ đã hủy (BR-F16-08)
      - TC-F16.3.1-02a `ClassReportIntegrationTest#cancelledSessionsAndCancelledBookingsHandled`
    - AC-F16.3.1-03 Buổi chưa kết thúc không tính (BR-F16-08)
      - TC-F16.3.1-03a `ClassReportIntegrationTest#excludesOngoingOrFutureSessions`
    - AC-F16.3.1-04 Không chia cho 0 (BR-F16-08)
      - TC-F16.3.1-04a `ClassReportIntegrationTest#zeroBookingsDoesNotDivideByZero`
      - TC-F16.3.1-04b `features/reports/pages/ReportsPage.test.tsx › TC-F16.2.1-01b, TC-F16.3.1-01b, TC-F16.3.1-04b: chuyển tab h`
    - AC-F16.3.1-05 Buổi có đổi giờ (BR-F16-08)
      - TC-F16.3.1-05a `ClassReportIntegrationTest#rescheduledSessionUsesActualStartAt`
- **UC-F16.4** Xem tỷ lệ giữ chân (tỷ lệ gia hạn)
  - **US-F16.4.1** Quản lý xem tỷ lệ gia hạn (Không có issue riêng (ADR 0015)) ✅ mọi AC có TC
    - AC-F16.4.1-01 Tính tỷ lệ gia hạn theo loại gói (BR-F16-09)
      - TC-F16.4.1-01a `RetentionReportIntegrationTest#computesRetentionRateByPackageType`
    - AC-F16.4.1-02 Biên 30 ngày (BR-F16-09)
      - TC-F16.4.1-02a `RetentionReportIntegrationTest#boundaryThirtyDays`
    - AC-F16.4.1-03 Gia hạn nối tiếp trước khi hết hạn (BR-F16-09)
      - TC-F16.4.1-03a `RetentionReportIntegrationTest#upcomingRenewalCountsAsRenewed`
    - AC-F16.4.1-04 Gói mới khác loại không tính (BR-F16-09)
      - TC-F16.4.1-04a `RetentionReportIntegrationTest#differentPackageTypeDoesNotCount`
    - AC-F16.4.1-05 Gói mới chưa thanh toán hoặc nhận chuyển nhượng không tính (BR-F16-09)
      - TC-F16.4.1-05a `RetentionReportIntegrationTest#pendingCancelledAndTransferredInDoNotCountAsRenewal`
    - AC-F16.4.1-06 Gói không tính vào mẫu số (BR-F16-09)
      - TC-F16.4.1-06a `RetentionReportIntegrationTest#transferredAndCancelledExcludedFromDenominator`
    - AC-F16.4.1-07 Gói bán ở chi nhánh khác (BR-F16-01, BR-F16-09)
      - TC-F16.4.1-07a `RetentionReportIntegrationTest#excludesPackagesSoldAtOtherBranch`
    - AC-F16.4.1-08 Không có gói hết hạn
      - TC-F16.4.1-08a `RetentionReportIntegrationTest#emptyPeriodReturnsThreeZeroRowsWithNullRate`
      - TC-F16.4.1-08b `features/reports/pages/ReportsPage.test.tsx › TC-F16.4.1-08b, TC-F16.4.1-09b: bảng giữ chân hiện ghi chú k`
    - AC-F16.4.1-09 Gói hết hạn chưa đủ 30 ngày (BR-F16-09)
      - TC-F16.4.1-09a `RetentionReportIntegrationTest#pendingWindowBoundary`
      - TC-F16.4.1-09b `features/reports/pages/ReportsPage.test.tsx › TC-F16.4.1-08b, TC-F16.4.1-09b: bảng giữ chân hiện ghi chú k`
    - AC-F16.4.1-10 Dòng tổng mọi loại gói (BR-F16-09)
      - TC-F16.4.1-10a `features/reports/pages/ReportsPage.test.tsx › TC-F16.4.1-10a: dòng tổng Tỷ lệ giữ chân hiện nhãn Tất cả lo`
- **UC-F16.5** Xuất báo cáo ra Excel và PDF
  - **US-F16.5.1** Quản lý xuất báo cáo (Không có issue riêng (ADR 0015)) ✅ mọi AC có TC
    - AC-F16.5.1-01 Xuất Excel khớp số trên màn hình (BR-F16-11)
      - TC-F16.5.1-01a `ReportExportIntegrationTest#exportPackagesXlsxMatchesViewApi`
      - TC-F16.5.1-01b `features/reports/api/reports-api.test.ts › TC-F16.5.1-01b: exportReport gọi đúng endpoint với responseT`
      - TC-F16.5.1-01c `ReportTableFactoryTest#excelWriterFormatsNumbersPercentNullAndEmptyReport`
      - TC-F16.5.1-01c `features/reports/pages/ReportsPage.test.tsx › TC-F16.5.1-01c: nút Xuất Excel và Xuất PDF gọi đúng loại tab`
    - AC-F16.5.1-02 Xuất PDF tiếng Việt (BR-F16-11)
      - TC-F16.5.1-02a `ReportExportIntegrationTest#exportClassesPdfRendersVietnameseAndRates`
      - TC-F16.5.1-02b `ReportTableFactoryTest#pdfWriterEmbedsVietnameseAndNotes`
    - AC-F16.5.1-03 Đủ bốn loại báo cáo (BR-F16-11)
      - TC-F16.5.1-03a `ReportExportIntegrationTest#exportsAllFourTypesInBothFormats`
      - TC-F16.5.1-03b `ReportTableFactoryTest#buildsTablesForAllFourReports`
      - TC-F16.5.1-03b `features/reports/api/reports-api.test.ts › TC-F16.5.1-03b: gọi đúng 4 API xem và 4 loại xuất báo cáo`
      - TC-F16.5.1-03c `ReportTableFactoryTest#buildsFilenamesAndRendersAllFourTypesInExcelAndPdf`
    - AC-F16.5.1-04 Tham số sai
      - TC-F16.5.1-04a `ReportExportIntegrationTest#invalidTypeOrFormatReturns400`
      - TC-F16.5.1-04b `ReportTableFactoryTest#parsesAndRejectsInvalidTypeAndFormat`
    - AC-F16.5.1-05 Phân quyền và kỳ áp cả khi xuất (BR-F16-01, BR-F16-02)
      - TC-F16.5.1-05a `ReportExportIntegrationTest#accessControlAndPeriodValidationApplyToExport`
      - TC-F16.5.1-05b `features/reports/api/reports-api.test.ts › TC-F16.5.1-05b: giải mã ProblemDetail JSON khi API xuất file`

### F17

- **UC-F17.1** Ghi nhật ký khi có thay đổi quan trọng
  - **US-F17.1.1** Mọi thay đổi quan trọng đều để lại dấu vết (Không có issue riêng (ADR 0015)) ✅ mọi AC có TC
    - AC-F17.1.1-01 Ghi đủ thông tin (BR-F17-03)
      - TC-F17.1.1-01a `AuditLogServiceTest#ghiDuCotVaLayIpTuXForwardedFor`
    - AC-F17.1.1-02 Cùng giao dịch – thao tác chính lỗi (BR-F17-02)
      - TC-F17.1.1-02a `AuditLogServiceTest#thaoTacLoi422SauKhiGhiThiRollbackKhongConDong`
      - TC-F17.1.1-02b `AuditLogServiceTest#dongVuaGhiDocDuocBangJdbcTrongCungGiaoDich`
    - AC-F17.1.1-03 Cùng giao dịch – ghi nhật ký lỗi (BR-F17-02)
      - TC-F17.1.1-03a `AuditLogServiceTest#thieuActionThiBaoLoiVaHuyThaoTacChinh`
    - AC-F17.1.1-04 Tác vụ nền (BR-F17-03)
      - TC-F17.1.1-04a `AuditLogServiceTest#khongDangNhapThiUserIdVaIpRong`
    - AC-F17.1.1-05 Không lưu dữ liệu nhạy cảm (BR-F17-05)
      - TC-F17.1.1-05a `AuditLogServiceTest#boKhoaNhayCamDeQuyVaMapRongSauLocLuuNull`
    - AC-F17.1.1-06 Gọi ngoài giao dịch bị chặn (BR-F17-02)
      - TC-F17.1.1-06a `AuditLogServiceTest#goiNgoaiGiaoDichThiBaoLoiVaKhongCoDong`
    - AC-F17.1.1-07 IP khi không có header chuyển tiếp (BR-F17-03)
      - TC-F17.1.1-07a `AuditLogServiceTest#khongCoHeaderThiDungRemoteAddrVaCatToiDa45KyTu`
    - AC-F17.1.1-08 Không đổi gì thì không ghi (BR-F17-03)
      - TC-F17.1.1-08a `AuditLogServiceTest#cuBangMoiThiKhongGhi`
  - **US-F17.1.2** Thay đổi S9 đang thiếu được bổ sung ghi nhật ký (Không có issue riêng (ADR 0015)) ✅ mọi AC có TC
    - AC-F17.1.2-01 Đổi giá gói (BR-F17-04)
      - TC-F17.1.2-01a `F17F3F5AuditLogIntegrationTest#updatePackageRecordsChangedFieldsOnly`
      - TC-F17.1.2-01b `F17F3F5AuditLogIntegrationTest#failedOperationsDoNotRecordAuditLogs`
    - AC-F17.1.2-02 Ngừng bán gói có dấu vết (BR-F17-04)
      - TC-F17.1.2-02a `F17F3F5AuditLogIntegrationTest#deactivatePackageRecordsAuditLog`
    - AC-F17.1.2-03 Hủy hóa đơn chờ có dấu vết (BR-F17-04)
      - TC-F17.1.2-03a `F17F3F5AuditLogIntegrationTest#cancelInvoiceRecordsAuditLog`
      - TC-F17.1.2-03b `F17F3F5AuditLogIntegrationTest#portalCancelExpiredDoesNotRecordAuditLog`
    - AC-F17.1.2-04 Nơi cũ chuyển sang hàm chung, giữ tên hành động (BR-F17-08, BR-F17-09)
      - TC-F17.1.2-04a `F17F3F5AuditLogIntegrationTest#refundRecordsAuditLogWithForwardedIp`
    - AC-F17.1.2-05 Nhật ký cũ vẫn đọc được (BR-F17-09)
      - TC-F17.1.2-05a `AuditLogQueryIntegrationTest#dongChenTheoDinhDangCuVanHienTrongDanhSachVaChiTiet`
- **UC-F17.2** Xem và lọc nhật ký hoạt động
  - **US-F17.2.1** Chủ chuỗi xem nhật ký toàn chuỗi (Không có issue riêng (ADR 0015)) ✅ mọi AC có TC
    - AC-F17.2.1-01 Thấy mọi chi nhánh, mới nhất trước (BR-F17-06)
      - TC-F17.2.1-01a `AuditLogQueryIntegrationTest#chuChuoiXemDu6DongMoiNhatTruocVaTacVuNenRongTen`
    - AC-F17.2.1-02 Lọc theo người, bảng, hành động (BR-F17-07)
      - TC-F17.2.1-02a `AuditLogQueryIntegrationTest#chuChuoiLocTheoUserIdVaEntity`
      - TC-F17.2.1-02b `features/audit-logs/__tests__/AuditLogPage.test.tsx › TC-F17.2.1-02b: phân trang, áp dụng bộ lọc về trang đầu và g`
      - TC-F17.2.1-02c `features/audit-logs/__tests__/AuditLogPage.test.tsx › TC-F17.2.1-02c: giữ người đã chọn khi khoảng mới vẫn có ngườ`
      - TC-F17.2.1-02d `features/audit-logs/__tests__/AuditLogPage.test.tsx › TC-F17.2.1-02d: chỉ bỏ người đã chọn khi danh sách khoảng mớ`
      - TC-F17.2.1-02e `features/audit-logs/__tests__/AuditLogPage.test.tsx › TC-F17.2.1-02e: giữ người đã chọn khi tải danh sách khoảng m`
      - TC-F17.2.1-02f `features/audit-logs/__tests__/AuditLogPage.test.tsx › TC-F17.2.1-02f: áp dụng qua nửa đêm chỉ giữ người còn trong `
      - TC-F17.2.1-02g `features/audit-logs/__tests__/AuditLogPage.test.tsx › TC-F17.2.1-02g: đổi ngày khi đang chờ người thao tác thì bỏ `
    - AC-F17.2.1-03 Lọc theo ngày Việt Nam, tính cả hai đầu (BR-F17-07)
      - TC-F17.2.1-03a `AuditLogQueryIntegrationTest#locTheoNgayVietNamTinhCaHaiDau`
    - AC-F17.2.1-04 Khoảng ngày sai (BR-F17-07)
      - TC-F17.2.1-04a `AuditLogControllerTest#khoangNgaySaiTra400Dung31NgayTra200`
      - TC-F17.2.1-04b `features/audit-logs/__tests__/AuditLogPage.test.tsx › TC-F17.2.1-04b: chặn 32 ngày và cho lọc đúng 31 ngày`
      - TC-F17.2.1-04c `features/audit-logs/__tests__/AuditLogPage.test.tsx › TC-F17.2.1-04c: bỏ cả hai ngày dùng 7 ngày gần nhất theo giờ`
      - TC-F17.2.1-04d `features/audit-logs/__tests__/AuditLogPage.test.tsx › TC-F17.2.1-04d: chỉ nhập đến ngày thì hai API lấy từ ngày đó`
      - TC-F17.2.1-04e `features/audit-logs/__tests__/AuditLogPage.test.tsx › TC-F17.2.1-04e: chỉ nhập từ ngày thì hai API lấy đến hôm nay`
      - TC-F17.2.1-04f `features/audit-logs/__tests__/AuditLogPage.test.tsx › TC-F17.2.1-04f: kiểm tra giới hạn 31 ngày cả khi suy ra ngày`
      - TC-F17.2.1-04g `features/audit-logs/__tests__/AuditLogPage.test.tsx › TC-F17.2.1-04g: hai đầu để trống dùng khoảng 7 ngày tại lúc `
      - TC-F17.2.1-04h `features/audit-logs/__tests__/AuditLogPage.test.tsx › TC-F17.2.1-04h: kiểm tra lại giới hạn 31 ngày khi qua nửa đê`
    - AC-F17.2.1-05 Phân trang (BR-F17-07)
      - TC-F17.2.1-05a `AuditLogQueryIntegrationTest#phanTrang45DongTrangThuBaTra5Dong`
      - TC-F17.2.1-05b `AuditLogControllerTest#thamSoPhanTrangHoacIdKhongHopLeTra400`
    - AC-F17.2.1-06 Hiển thị tên người và nhãn tiếng Việt (BR-F17-08, BR-F17-10)
      - TC-F17.2.1-06a `AuditLogControllerTest#actorNameVaChangedFieldsDung`
      - TC-F17.2.1-06b `features/audit-logs/__tests__/AuditLogPage.test.tsx › TC-F17.2.1-06b: hiển thị nhãn tiếng Việt, giờ Việt Nam, Hệ t`
      - TC-F17.2.1-06c `features/audit-logs/__tests__/labels.test.ts › TC-F17.2.1-06c: hành động %s hiện nhãn "%s"`
      - TC-F17.2.1-06d `features/audit-logs/__tests__/labels.test.ts › TC-F17.2.1-06d: bảng shifts hiện nhãn "Ca làm"`
  - **US-F17.2.2** Quản lý chi nhánh xem nhật ký chi nhánh mình ✅ mọi AC có TC
    - AC-F17.2.2-01 Chỉ thấy chi nhánh mình (BR-F17-06)
      - TC-F17.2.2-01a `AuditLogQueryIntegrationTest#quanLyChiNhanhAChiThayDongCuaA`
      - TC-F17.2.2-01b `AuditLogQueryIntegrationTest#actorsCuaQuanLyAKhongCoNguoiOB`
    - AC-F17.2.2-02 Lọc chi nhánh khác bị bỏ qua (BR-F17-06)
      - TC-F17.2.2-02a `AuditLogQueryIntegrationTest#quanLyAGuiBranchIdBVanChiTraDongCuaA`
      - TC-F17.2.2-02b `features/audit-logs/__tests__/AuditLogPage.test.tsx › TC-F17.2.2-02b: quản lý chi nhánh không có ô lọc và không tả`
    - AC-F17.2.2-03 Vai trò khác bị chặn (BR-F17-06)
      - TC-F17.2.2-03a `AuditLogControllerTest#vaiTroKhacBi403KhongTokenBi401`
    - AC-F17.2.2-04 Không sửa, không xóa được nhật ký (BR-F17-01)
      - TC-F17.2.2-04a `AuditLogControllerTest#putVaDeleteTra405VaDongKhongDoi`
- **UC-F17.3** Xem chi tiết một dòng nhật ký
  - **US-F17.3.1** Xem giá trị cũ và mới ✅ mọi AC có TC
    - AC-F17.3.1-01 So sánh cũ và mới (BR-F17-10)
      - TC-F17.3.1-01a `AuditLogQueryIntegrationTest#chiTietTraDuOldValueNewValueVaIp`
      - TC-F17.3.1-01b `features/audit-logs/__tests__/AuditLogPage.test.tsx › TC-F17.3.1-01b: tô nổi giá đã đổi, định dạng tiền và hiện dấ`
      - TC-F17.3.1-01c `features/audit-logs/__tests__/labels.test.ts › TC-F17.3.1-01c: thời điểm dạng %s hiện theo giờ Việt Nam`
      - TC-F17.3.1-01d `features/audit-logs/__tests__/labels.test.ts › TC-F17.3.1-01d: giá trị rỗng hiện dấu gạch, chữ và ngày thườ`
      - TC-F17.3.1-01e `features/audit-logs/__tests__/labels.test.ts › TC-F17.3.1-01e: lương và tiền giảm có dấu chấm; mức giảm phầ`
    - AC-F17.3.1-02 Ngoài phạm vi (BR-F17-06)
      - TC-F17.3.1-02a `AuditLogQueryIntegrationTest#quanLyAXemNgoaiPhamViHoacKhongTonTaiTra404`
    - AC-F17.3.1-03 Dòng tạo mới hoặc xóa (BR-F17-10)
      - TC-F17.3.1-03a `AuditLogQueryIntegrationTest#dongDeleteCoNewValueRong`

### F18

- **UC-F18.1** Xem danh sách và chi tiết chi nhánh
  - **US-F18.1.1** Chủ chuỗi xem các chi nhánh (Không có issue riêng (ADR 0015)) ✅ mọi AC có TC
    - AC-F18.1.1-01 Chủ chuỗi xem mọi chi nhánh (BR-F18-05)
      - TC-F18.1.1-01a `BranchQueryIntegrationTest#superAdminListsAllAndFiltersByStatus`
      - TC-F18.1.1-01b `features/branches/pages/BranchesPage.test.tsx › TC-F18.1.1-01b: danh sách chi nhánh có bộ lọc và nhãn Mặc đị`
    - AC-F18.1.1-02 Nhân viên chỉ thấy chi nhánh mình (BR-F18-04)
      - TC-F18.1.1-02a `BranchQueryIntegrationTest#staffSeesOwnBranchOnlyIgnoringStatus`
    - AC-F18.1.1-03 Nhân viên xem chi tiết chi nhánh khác (BR-F18-04)
      - TC-F18.1.1-03a `BranchQueryIntegrationTest#detailChecksBranchScope`
    - AC-F18.1.1-04 Phân quyền (BR-F18-04)
      - TC-F18.1.1-04a `BranchQueryIntegrationTest#rejectsMemberAndUnauthenticated`
- **UC-F18.2** Thêm, sửa chi nhánh
  - **US-F18.2.1** Chủ chuỗi thêm và sửa chi nhánh (Không có issue riêng (ADR 0015)) ✅ mọi AC có TC
    - AC-F18.2.1-01 Thêm chi nhánh hợp lệ (BR-F18-01)
      - TC-F18.2.1-01a `BranchCommandIntegrationTest#createBranchSuccessAndAuditLogged`
      - TC-F18.2.1-01b `features/branches/pages/BranchesPage.test.tsx › TC-F18.2.1-01b: thêm chi nhánh và hiển thị lỗi theo trường`
    - AC-F18.2.1-02 Mã trùng (BR-F18-01)
      - TC-F18.2.1-02a `BranchCommandIntegrationTest#duplicateCodeIncludingInactiveReturns409`
      - TC-F18.2.1-02b `BranchCommandIntegrationTest#concurrentCreateSameCodeYieldsOne201AndOne409`
    - AC-F18.2.1-03 Giờ và sức chứa ở biên (BR-F18-01)
      - TC-F18.2.1-03a `BranchCommandIntegrationTest#validationBoundaries`
      - TC-F18.2.1-03b `IntegerRequestTest#rejectsFractionsWithFieldName`
      - TC-F18.2.1-03b `features/branches/pages/BranchesPage.test.tsx › TC-F18.2.1-03b: giờ đóng sớm hơn hoặc bằng giờ mở thì báo lỗ`
    - AC-F18.2.1-04 Sửa không đổi mã (BR-F18-01)
      - TC-F18.2.1-04a `BranchCommandIntegrationTest#updateIgnoresCodeAndAuditsOnlyChanges`
      - TC-F18.2.1-04b `features/branches/pages/BranchesPage.test.tsx › TC-F18.2.1-04b: sửa từ chi tiết và không gửi mã chi nhánh`
    - AC-F18.2.1-05 Giờ mới áp dụng cho check-in (BR-F18-01)
      - TC-F18.2.1-05a `BranchHoursCheckinTest#updatedCloseTimeAppliesImmediatelyToCheckin`
    - AC-F18.2.1-06 Phân quyền (BR-F18-01)
      - TC-F18.2.1-06a `BranchCommandIntegrationTest#rejectsNonSuperAdminAndUnauthenticated`
- **UC-F18.3** Ngừng, mở lại chi nhánh
  - **US-F18.3.1** Chủ chuỗi ngừng và mở lại chi nhánh (Không có issue riêng (ADR 0015)) ✅ mọi AC có TC
    - AC-F18.3.1-01 Xem việc dở trước khi ngừng (BR-F18-02)
      - TC-F18.3.1-01a `BranchOpenItemsIntegrationTest#countsFiveOpenItemsAccurately`
      - TC-F18.3.1-01b `features/branches/pages/BranchesPage.test.tsx › TC-F18.3.1-01b: hiện năm mục việc dở rồi mới xác nhận ngừng`
      - TC-F18.3.1-01c `features/branches/pages/BranchesPage.test.tsx › TC-F18.3.1-01c: ngừng chi nhánh không còn việc dở (mọi số bằ`
    - AC-F18.3.1-02 Ngừng dù còn việc dở (BR-F18-02, BR-F18-03)
      - TC-F18.3.1-02a `BranchStatusIntegrationTest#deactivateKeepsExistingDataAndAudits`
    - AC-F18.3.1-03 Không ngừng được chi nhánh mặc định (BR-F18-02)
      - TC-F18.3.1-03a `BranchStatusIntegrationTest#cannotDeactivateDefaultBranch`
    - AC-F18.3.1-04 Hậu quả của chi nhánh ngừng (BR-F18-03)
      - TC-F18.3.1-04a `BranchStatusIntegrationTest#deactivateConsequencesAndReactivate`
      - TC-F18.3.1-04b `ClassApiIntegrationTest#managerInInactiveBranchCannotListClassTypes`
      - TC-F18.3.1-04c `ClassApiIntegrationTest#memberCannotBookSessionOfInactiveBranch`
    - AC-F18.3.1-05 Mở lại (BR-F18-03)
      - TC-F18.3.1-05a `BranchStatusIntegrationTest#deactivateConsequencesAndReactivate`
      - TC-F18.3.1-05b `features/branches/pages/BranchesPage.test.tsx › TC-F18.3.1-05b: chủ chuỗi có thể mở lại chi nhánh đã ngừng`
    - AC-F18.3.1-06 Trạng thái không hợp lệ (BR-F18-02)
      - TC-F18.3.1-06a `BranchStatusIntegrationTest#invalidStatusTransitionsReturn422`
      - TC-F18.3.1-06b `BranchStatusIntegrationTest#concurrentDeactivateYieldsOne200AndOne422`
    - AC-F18.3.1-07 Phân quyền (BR-F18-02)
      - TC-F18.3.1-07a `BranchStatusIntegrationTest#rejectsNonSuperAdminAndUnauthenticated`
- **UC-F18.4** Chọn chi nhánh đang xem (M-18b)
  - **US-F18.4.1** Chủ chuỗi chọn chi nhánh đang xem (Không có issue riêng (ADR 0015)) ✅ mọi AC có TC
    - AC-F18.4.1-01 Mặc định và đổi chi nhánh (BR-F18-14)
      - TC-F18.4.1-01a `layouts/BranchSwitcher.test.tsx › TC-F18.4.1-01a: chủ chuỗi đổi phạm vi và giữ lựa chọn khi tả`
      - TC-F18.4.1-01b `layouts/BranchSwitcher.test.tsx › TC-F18.4.1-01b: chi nhánh không còn tồn tại quay về Toàn chu`
      - TC-F18.4.1-01c `features/equipment/pages/EquipmentPage.test.tsx › TC-F18.4.1-01c: M-11 nạp danh sách theo chi nhánh trên thanh`
      - TC-F18.4.1-01d `features/promotions/pages/PromotionsPage.test.tsx › TC-F14.3.1-02b, TC-F14.3.1-03b, TC-F18.4.1-01d: báo trạng th`
      - TC-F18.4.1-01e `layouts/BranchSwitcher.test.tsx › TC-F18.4.1-01e: lỗi tải giữ lựa chọn đã lưu và chặn nội dung`
      - TC-F18.4.1-01f `features/classes/pages/ManagerClassesPage.test.tsx › TC-F18.4.1-01f, TC-F18.4.1-02b: M-04 của chủ chuỗi theo chi `
      - TC-F18.4.1-01g `features/membership-changes/__tests__/MembershipChangesPage.test.tsx › TC-F18.4.1-01g: bảo lưu và chuyển nhượng của chủ chuỗi theo `
    - AC-F18.4.1-02 Trang cần một chi nhánh (BR-F18-14)
      - TC-F18.4.1-02a `layouts/BranchSwitcher.test.tsx › TC-F18.4.1-02a: Toàn chuỗi không gắn nội dung của trang cần `
      - TC-F18.4.1-02b `features/classes/pages/ManagerClassesPage.test.tsx › TC-F18.4.1-01f, TC-F18.4.1-02b: M-04 của chủ chuỗi theo chi `
      - TC-F18.4.1-02b `features/dashboard/pages/DashboardPage.test.tsx › TC-F6.1.1-02b, TC-F18.4.1-02b: KB2 – chủ chuỗi dùng ô chọn c`
    - AC-F18.4.1-03 Nhân viên không chọn được (BR-F18-14)
      - TC-F18.4.1-03a `layouts/BranchSwitcher.test.tsx › TC-F18.4.1-03a: nhân viên thấy chi nhánh của mình và không c`
    - AC-F18.4.1-04 Đổi tài khoản trên cùng trình duyệt (BR-F18-14)
      - TC-F18.4.1-04a `layouts/BranchSwitcher.test.tsx › TC-F18.4.1-04a: đăng xuất rồi đăng nhập lại xóa lựa chọn cũ`
    - AC-F18.4.1-05 Màn hẹp (BR-F18-14)
      - TC-F18.4.1-05a `layouts/BranchSwitcher.test.tsx › TC-F18.4.1-05a: bộ chọn dùng được ở chiều rộng 360 px với tê`
- **UC-F18.5** Kiểm phạm vi chi nhánh trên mọi API
  - **US-F18.5.1** Nhân viên chỉ làm việc trong chi nhánh mình (Không có issue riêng (ADR 0015)) ✅ mọi AC có TC
    - AC-F18.5.1-01 Danh sách chỉ có dữ liệu chi nhánh mình (BR-F18-04)
      - TC-F18.5.1-01a `BranchScopeSampleIntegrationTest#branchStaffListsOnlyOwnBranchData`
    - AC-F18.5.1-02 Đọc, sửa theo id ngoài phạm vi (BR-F18-04)
      - TC-F18.5.1-02a `BranchScopeSampleIntegrationTest#crossBranchReadOrWriteByIdRejected`
    - AC-F18.5.1-03 Chủ chuỗi lọc theo chi nhánh (BR-F18-05)
      - TC-F18.5.1-03a `BranchScopeSampleIntegrationTest#superAdminFiltersInvoicesByBranchOrAll`
      - TC-F18.5.1-03b `VisitingMemberAvatarTest#ownerFiltersMembersByBranchIdAndStaffIgnored`
      - TC-F18.5.1-03c `MemberServiceTest#searchBranchFilterForOwnerAndStaff`
      - TC-F18.5.1-03d `features/members/pages/MembersPage.test.tsx › TC-F18.5.1-03d: chủ chuỗi chọn CN01, CN02 hoặc Toàn chuỗi ở `
    - AC-F18.5.1-04 Chủ chuỗi gửi chi nhánh không tồn tại hoặc thiếu chi nhánh (BR-F18-05)
      - TC-F18.5.1-04a `BranchScopeSampleIntegrationTest#superAdminDashboardMissingOrUnknownBranch`
    - AC-F18.5.1-05 Gói toàn chuỗi thuộc chi nhánh gốc của hội viên (BR-F18-06)
      - TC-F18.5.1-05a `BranchScopeSampleIntegrationTest#chainMembershipScopedToMemberHomeBranch`
    - AC-F18.5.1-06 Hội viên chỉ thấy dữ liệu của mình (BR-F18-04)
      - TC-F18.5.1-06a `BranchScopeSampleIntegrationTest#memberCannotReadOtherMember`
- **UC-F18.6** Quản lý gói toàn chuỗi
  - **US-F18.6.1** Chủ chuỗi tạo gói dùng toàn chuỗi (Không có issue riêng (ADR 0015)) ✅ mọi AC có TC
    - AC-F18.6.1-01 Tạo gói toàn chuỗi (BR-F18-08)
      - TC-F18.6.1-01a `ChainPackageIntegrationTest#ownerCreatesChainPackageVisibleToAllBranches`
      - TC-F18.6.1-01b `ChainPackageIntegrationTest#ownerCreatesChainPackageRecordsCreateAuditLog`
      - TC-F18.6.1-01b `features/packages/components/PackageFormModal.test.tsx › TC-F18.6.1-01b: chủ chuỗi tạo gói trong phạm vi %s`
      - TC-F18.6.1-01c `features/packages/pages/PackagesPage.test.tsx › TC-F18.6.1-01c: chủ chuỗi chọn CN01, CN02 hoặc Toàn chuỗi ở `
    - AC-F18.6.1-02 Tạo gói cho một chi nhánh (BR-F18-08)
      - TC-F18.6.1-02a `ChainPackageIntegrationTest#ownerCreatesBranchPackageValidatesActiveBranch`
      - TC-F18.6.1-02b `ChainPackageIntegrationTest#createForBranchHoldsShareLockBlockingConcurrentDeactivate`
    - AC-F18.6.1-03 Chủ chuỗi sửa giá, ngừng bán gói toàn chuỗi (BR-F18-08, BR-F18-13)
      - TC-F18.6.1-03a `ChainPackageIntegrationTest#ownerUpdatesAndDeactivatesChainPackagePreservingSoldHistoryAndAudit`
    - AC-F18.6.1-04 Quản lý không sửa gói toàn chuỗi (BR-F18-08)
      - TC-F18.6.1-04a `ChainPackageIntegrationTest#managerCanViewChainPackageButCannotModifyOrDeactivate`
      - TC-F18.6.1-04b `features/packages/components/PackageFormModal.test.tsx › TC-F18.6.1-04b: gói toàn chuỗi hiển thị phạm vi cố định khi `
      - TC-F18.6.1-04c `features/packages/pages/PackagesPage.test.tsx › TC-F3.1.1-03a, TC-F18.6.1-04c: phân biệt quyền sửa gói riêng`
    - AC-F18.6.1-05 Phân quyền tạo gói (BR-F18-08)
      - TC-F18.6.1-05a `ChainPackageIntegrationTest#receptionistAndUnauthenticatedCreateRejectedAndOwnerFiltersByBranch`
- **UC-F18.7** Bán và dùng gói toàn chuỗi ở mọi chi nhánh
  - **US-F18.7.1** Lễ tân bán gói toàn chuỗi (Không có issue riêng (ADR 0015)) ✅ mọi AC có TC
    - AC-F18.7.1-01 Bán gói toàn chuỗi (BR-F18-09)
      - TC-F18.7.1-01a `ChainPackageSaleIntegrationTest#receptionistSellsChainPackageWithNullBranchAndCn02SoldBranch`
    - AC-F18.7.1-02 Không bán gói riêng của chi nhánh khác (BR-F18-09)
      - TC-F18.7.1-02a `ChainPackageSaleIntegrationTest#receptionistCannotSellOtherBranchPrivatePackage`
    - AC-F18.7.1-03 Một gói mỗi loại trong mỗi phạm vi (BR-F18-10)
      - TC-F18.7.1-03a `ChainPackageSaleIntegrationTest#memberCanHoldActiveBranchPackageAndActiveChainPackageSimultaneously`
    - AC-F18.7.1-04 Gia hạn gói toàn chuỗi (BR-F18-10)
      - TC-F18.7.1-04a `ChainPackageSaleIntegrationTest#renewingChainPackageCreatesUpcomingAfterEndDate`
  - **US-F18.7.2** Hội viên dùng gói toàn chuỗi ở chi nhánh khác (Không có issue riêng (ADR 0015)) ✅ mọi AC có TC
    - AC-F18.7.2-01 Lễ tân chi nhánh khác tìm thấy hội viên (BR-F18-07)
      - TC-F18.7.2-01a `BranchAccessServiceTest#activeChainTimeOrSessionAllowed`
      - TC-F18.7.2-01b `VisitingMemberCheckinIntegrationTest#searchVisitingMemberReturnsOnlyChainPackages`
      - TC-F18.7.2-01c `CheckinServiceSearchTest#searchPopulatesHomeBranchNameOnlyWhenVisiting`
      - TC-F18.7.2-01d `features/checkins/pages/CheckinPage.test.tsx › TC-F18.7.2-01d: F18 – hiện nhãn "Hội viên chi nhánh <tên>" k`
    - AC-F18.7.2-02 Check-in ở chi nhánh khác (BR-F18-07, BR-F18-11)
      - TC-F18.7.2-02a `VisitingMemberCheckinIntegrationTest#checkinAndCheckoutVisitingMemberAtOtherBranch`
    - AC-F18.7.2-03 Không có gói toàn chuỗi thì không tìm thấy (BR-F18-07)
      - TC-F18.7.2-03a `BranchAccessServiceTest#branchOnlyOrNonActiveOrPtChainDenied`
      - TC-F18.7.2-03b `VisitingMemberCheckinIntegrationTest#visitingMemberWithoutActiveOrFrozenChainTimeOrSessionGets404`
    - AC-F18.7.2-04 Không mở rộng sang hồ sơ, bán gói (BR-F18-07)
      - TC-F18.7.2-04a `VisitingMemberAvatarTest#visitingMemberAvatarAllowedButProfileAndMetricsIsolated`
      - TC-F18.7.2-04b `MemberServiceTest#requireServableForCheckinAllowsVisitingMemberOnly`
    - AC-F18.7.2-05 Gói SESSION toàn chuỗi trừ một buổi mỗi ngày (BR-F18-11)
      - TC-F18.7.2-05a `ChainSessionDeductionTest#chainSessionDeductsOncePerDayAcrossBranches`
    - AC-F18.7.2-06 Đặt lớp ở chi nhánh khác (BR-F18-07, BR-F18-11)
      - TC-F18.7.2-06a `VisitingMemberBookingIntegrationTest#visitingMemberBookViewAndCancelAtOtherBranch`
      - TC-F18.7.2-06b `VisitingMemberBookingIntegrationTest#receptionistCannotBookOtherBranchSessionAndSessionOnlyMemberRejected`
      - TC-F18.7.2-06c `features/classes/pages/ReceptionClassBookingPage.test.tsx › TC-F18.7.2-06c: lễ tân CN02 chọn hội viên gói toàn chuỗi từ `
      - TC-F18.7.2-06d `features/classes/reception-booking-api.test.ts › TC-F18.7.2-06d: ưu tiên hội viên cùng chi nhánh và chỉ fallb`
      - TC-F18.7.2-06e `features/classes/reception-booking-api.test.ts › TC-F18.7.2-06e: chuẩn hóa mã HV có khoảng trắng, dấu gạch ho`
    - AC-F18.7.2-07 Gói toàn chuỗi đang bảo lưu (BR-F18-07)
      - TC-F18.7.2-07a `BranchAccessServiceTest#frozenChainTimeOrSessionAllowed`
      - TC-F18.7.2-07b `VisitingMemberCheckinIntegrationTest#frozenChainPackageFoundAndRejectedWithFreezeMessage`
    - AC-F18.7.2-08 Có cả gói riêng và gói toàn chuỗi cùng loại (BR-F18-11)
      - TC-F18.7.2-08a `ChainSessionDeductionTest#deductsEarlierExpiringSessionPackageBetweenBranchAndChain`
    - AC-F18.7.2-09 Chỉ có gói PT toàn chuỗi, hôm nay có buổi PT ở chi nhánh khác (BR-F18-07, BR-F4.8)
      - TC-F18.7.2-09a `VisitingMemberCheckinIntegrationTest#visitingMemberWithChainPtBookedTodayAtOtherBranchCanCheckinWithoutDeduction`
- **UC-F18.8** Xem báo cáo toàn chuỗi
  - **US-F18.8.1** Chủ chuỗi xem báo cáo cộng mọi chi nhánh (Không có issue riêng (ADR 0015)) ✅ mọi AC có TC
    - AC-F18.8.1-01 Doanh thu toàn chuỗi bằng tổng các chi nhánh (BR-F18-12)
      - TC-F18.8.1-01a `ChainReportIntegrationTest#chainPackageRevenueEqualsSumOfAllBranchesIncludingInactiveAndWalkIn`
      - TC-F18.8.1-01b `ReportScopeResolverTest#ownerWithoutBranchIdResolvesChainScope`
      - TC-F18.8.1-01b `features/reports/pages/ReportsPage.test.tsx › TC-F16.1.2-01b, TC-F18.8.1-01b: báo cáo mặc định toàn chuỗi `
    - AC-F18.8.1-02 Gói toàn chuỗi tính theo chi nhánh bán (BR-F18-12)
      - TC-F18.8.1-02a `ChainReportIntegrationTest#chainPackageCountedOncePerSaleBranchAndSummedInChain`
    - AC-F18.8.1-03 Gói đếm một lần trong tỷ lệ giữ chân (BR-F18-12)
      - TC-F18.8.1-03a `ChainReportIntegrationTest#chainRetentionSumsExpiredAndCountsCrossBranchRenewal`
    - AC-F18.8.1-04 Xuất file toàn chuỗi (BR-F18-12)
      - TC-F18.8.1-04a `ChainReportIntegrationTest#chainTrainerAndClassReportsSumBranchesAndUseChainDisplayLabel`
      - TC-F18.8.1-04b `ReportScopeResolverTest#displayBranchHelpersReturnChainLabelWhenNull`
    - AC-F18.8.1-05 Quản lý không xem được toàn chuỗi (BR-F18-12)
      - TC-F18.8.1-05a `ChainReportIntegrationTest#managerCannotViewChainScope`
      - TC-F18.8.1-05b `ReportScopeResolverTest#managerAlwaysLockedToOwnBranch`

### F19

- **UC-F19.1** Xét và cấp huy hiệu sau lượt check-in
  - **US-F19.1.1** Hệ thống tự cấp huy hiệu khi hội viên đạt điều kiện (Không có issue riêng (ADR 0015)) ✅ mọi AC có TC
    - AC-F19.1.1-01 Lượt check-in đầu tiên được huy hiệu "Lần đầu đi tập" (BR-F19-04)
      - TC-F19.1.1-01a `BadgeAwardServiceIntegrationTest#firstCheckinAwardsFirstBadgeWithCheckinTimestamp`
      - TC-F19.1.1-01b `BadgeAwardListenerIntegrationTest#successfulCheckinAutomaticallyAwardsFirstBadge`
    - AC-F19.1.1-02 Đạt chuỗi 7 ngày tập có nghỉ xen kẽ (BR-F19-02, BR-F19-04)
      - TC-F19.1.1-02a `StreakCalculatorTest#streakWithOneDayRestGapsCountsOnlyWorkoutDays`
      - TC-F19.1.1-02b `BadgeAwardServiceIntegrationTest#sevenDayStreakWithOneDayGapsAwardsStreakBadge`
    - AC-F19.1.1-03 Nghỉ 2 ngày liên tiếp làm đứt chuỗi (BR-F19-02)
      - TC-F19.1.1-03a `StreakCalculatorTest#twoConsecutiveRestDaysBreaksStreak`
      - TC-F19.1.1-03b `BadgeAwardServiceIntegrationTest#twoRestDaysBreaksStreakAndDoesNotAwardStreak7`
    - AC-F19.1.1-04 Check-in hai lần trong ngày chỉ tính một ngày (BR-F19-01, BR-F19-03)
      - TC-F19.1.1-04a `BadgeAwardServiceIntegrationTest#duplicateSameDayCheckinAcrossBranchesCountsAsOneDay`
    - AC-F19.1.1-05 Huy hiệu đã có không cấp lần hai (BR-F19-06)
      - TC-F19.1.1-05a `BadgeAwardServiceIntegrationTest#alreadyEarnedBadgeIsNotAwardedTwice`
    - AC-F19.1.1-06 Ngày bảo lưu không có ngoại lệ (BR-F19-02)
      - TC-F19.1.1-06a `StreakCalculatorTest#freezePeriodDoesNotPreserveStreak`
      - TC-F19.1.1-06b `BadgeAwardServiceIntegrationTest#freezePeriodBreaksStreakWhenEvaluatingBadges`
    - AC-F19.1.1-07 Huy hiệu ngừng dùng không được cấp (BR-F19-04)
      - TC-F19.1.1-07a `BadgeAwardServiceIntegrationTest#inactiveBadgeIsNotAwarded`
    - AC-F19.1.1-08 Lỗi xét huy hiệu không làm hỏng check-in (BR-F19-06)
      - TC-F19.1.1-08a `BadgeAwardListenerIntegrationTest#listenerExceptionDoesNotBreakCheckin`
    - AC-F19.1.1-09 Check-in bị từ chối không xét huy hiệu (BR-F19-01)
      - TC-F19.1.1-09a `BadgeAwardListenerIntegrationTest#rejectedCheckinDoesNotAwardAnyBadge`
- **UC-F19.2** Xem thành tích của tôi
  - **US-F19.2.1** Hội viên xem chuỗi ngày tập và huy hiệu (Không có issue riêng (ADR 0015)) ✅ mọi AC có TC
    - AC-F19.2.1-01 Số liệu đúng (BR-F19-02, BR-F19-03)
      - TC-F19.2.1-01a `StreakCalculatorTest#calculatesCurrentLongestTotalAndLastCheckinDate`
      - TC-F19.2.1-01b `AchievementApiIntegrationTest#returnsAccurateStreakAndTotals`
      - TC-F19.2.1-01c `features/gamification/pages/AchievementsPage.test.tsx › TC-F19.2.1-01c: hiện chuỗi hiện tại, chuỗi dài nhất và tổng `
      - TC-F19.2.1-01c `features/gamification/pages/AchievementsPage.test.tsx › TC-F19.2.1-01c: hiện dòng Ngày tập gần nhất khi có lastCheck`
    - AC-F19.2.1-02 Chuỗi còn giữ khi hôm nay chưa tập (BR-F19-02)
      - TC-F19.2.1-02a `StreakCalculatorTest#handlesAtRiskExpiredAndEmptyDates`
      - TC-F19.2.1-02b `AchievementApiIntegrationTest#returnsAtRiskAndExpiredStreakStatus`
      - TC-F19.2.1-02c `features/gamification/pages/AchievementsPage.test.tsx › TC-F19.2.1-02c: ngày tập gần nhất %s thì nhắc đúng câu`
    - AC-F19.2.1-03 Tiến độ huy hiệu chưa đạt (BR-F19-07)
      - TC-F19.2.1-03a `AchievementApiIntegrationTest#returnsInProgressBadgesSortedByCompletionDescending`
      - TC-F19.2.1-03b `features/gamification/pages/AchievementsPage.test.tsx › TC-F19.2.1-03b: huy hiệu chưa đạt có tiến độ hiện có trên cầ`
    - AC-F19.2.1-04 Huy hiệu đã đạt nay ngừng dùng vẫn hiện (BR-F19-07)
      - TC-F19.2.1-04a `AchievementApiIntegrationTest#inactiveBadgesShownIfEarnedAndHiddenIfUnearned`
    - AC-F19.2.1-05 Cấp bù huy hiệu mới thêm (BR-F19-05)
      - TC-F19.2.1-05a `AchievementApiIntegrationTest#catchUpAwardsNewlyAddedBadgeBasedOnLongestStreak`
    - AC-F19.2.1-06 Chỉ xem được của chính mình (BR-F19-09)
      - TC-F19.2.1-06a `AchievementApiIntegrationTest#enforcesMemberOnlyAuthorization`
    - AC-F19.2.1-07 Nhãn "Mới" cho huy hiệu vừa đạt (BR-F19-07)
      - TC-F19.2.1-07a `AchievementApiIntegrationTest#marksIsNewWithinSevenDaysAndCreatesNoNotifications`
      - TC-F19.2.1-07b `features/gamification/pages/AchievementsPage.test.tsx › TC-F19.2.1-07b: chỉ huy hiệu vừa đạt có nhãn "Mới"`
- **UC-F19.3** Xem bảng xếp hạng chi nhánh
  - **US-F19.3.1** Hội viên xem bảng xếp hạng chi nhánh trong tháng (Không có issue riêng (ADR 0015)) ✅ mọi AC có TC
    - AC-F19.3.1-01 Xếp theo số ngày tập trong tháng (BR-F19-08)
      - TC-F19.3.1-01a `LeaderboardApiIntegrationTest#ranksMembersByMonthlyWorkoutDaysDescending`
      - TC-F19.3.1-01b `features/gamification/pages/AchievementsPage.test.tsx › TC-F19.3.1-01b: dòng của mình trong top có nhãn "Bạn", không`
    - AC-F19.3.1-02 Bằng số ngày thì cùng hạng (BR-F19-08)
      - TC-F19.3.1-02a `LeaderboardApiIntegrationTest#tiesShareRankAndSkipNextRank`
    - AC-F19.3.1-03 Chỉ tính hội viên cùng chi nhánh nhà, tính cả lượt tập ở chi nhánh khác (BR-F19-08)
      - TC-F19.3.1-03a `LeaderboardApiIntegrationTest#filtersByHomeBranchAndIncludesCrossBranchCheckins`
    - AC-F19.3.1-04 Chỉ tính tháng hiện tại theo giờ Việt Nam (BR-F19-08)
      - TC-F19.3.1-04a `LeaderboardApiIntegrationTest#countsOnlyCurrentVietnamCalendarMonth`
    - AC-F19.3.1-05 Tối đa 10 dòng và luôn có dòng của mình (BR-F19-08)
      - TC-F19.3.1-05a `LeaderboardApiIntegrationTest#limitsTopToTenAndReturnsMyRankOutsideTopOrNullWhenZeroDays`
      - TC-F19.3.1-05b `features/gamification/pages/AchievementsPage.test.tsx › TC-F19.3.1-05b: đứng ngoài 10 dòng đầu vẫn thấy hạng của mìn`
    - AC-F19.3.1-06 Tên rút gọn, không lộ thông tin cá nhân (BR-F19-09)
      - TC-F19.3.1-06a `DisplayNamesTest#shortensVietnameseNamesCorrectly`
      - TC-F19.3.1-06b `LeaderboardApiIntegrationTest#hidesPersonalIdentifiersAndShortensNames`
    - AC-F19.3.1-07 Không tính hội viên ngừng hoạt động hoặc đã xóa (BR-F19-08)
      - TC-F19.3.1-07a `LeaderboardApiIntegrationTest#excludesInactiveAndSoftDeletedMembers`
    - AC-F19.3.1-08 Phân quyền (BR-F19-09)
      - TC-F19.3.1-08a `LeaderboardApiIntegrationTest#enforcesMemberOnlyAuthorizationOnLeaderboard`
    - AC-F19.3.1-09 Tính cả hội viên chưa có tài khoản (BR-F19-08)
      - TC-F19.3.1-09a `LeaderboardApiIntegrationTest#includesMembersWithoutLoginAccount`
- **UC-F19.4** Quản lý danh mục huy hiệu
  - **US-F19.4.1** Chủ chuỗi quản lý danh mục huy hiệu (Không có issue riêng (ADR 0015)) ✅ mọi AC có TC
    - AC-F19.4.1-01 Thêm huy hiệu hợp lệ (BR-F19-10)
      - TC-F19.4.1-01a `BadgeCatalogApiIntegrationTest#superAdminCreatesBadgeAndListsCatalog`
      - TC-F19.4.1-01b `features/gamification/pages/BadgeCatalogPage.test.tsx › TC-F19.4.1-01b: thêm huy hiệu gửi đúng các trường`
    - AC-F19.4.1-02 Mốc ở biên (BR-F19-10)
      - TC-F19.4.1-02a `BadgeCatalogApiIntegrationTest#enforcesThresholdBounds`
      - TC-F19.4.1-02b `features/gamification/pages/BadgeCatalogPage.test.tsx › TC-F19.4.1-02b, TC-F19.4.1-08b: chặn mã sai dạng và mốc ngoà`
    - AC-F19.4.1-03 Mã trùng (BR-F19-10)
      - TC-F19.4.1-03a `BadgeCatalogApiIntegrationTest#rejectsDuplicateBadgeCode`
      - TC-F19.4.1-03b `features/gamification/pages/BadgeCatalogPage.test.tsx › TC-F19.4.1-03b: mã trùng thì form thêm còn nguyên và hiện câ`
    - AC-F19.4.1-04 Trùng điều kiện với huy hiệu đang dùng (BR-F19-10)
      - TC-F19.4.1-04a `BadgeCatalogApiIntegrationTest#rejectsDuplicateActiveRuleOnCreateAndActivate`
      - TC-F19.4.1-04b `BadgeCatalogApiIntegrationTest#concurrentCreateWithSameActiveRuleAllowsOnlyOne`
      - TC-F19.4.1-04c `features/gamification/pages/BadgeCatalogPage.test.tsx › TC-F19.4.1-04c: trùng điều kiện thì form còn nguyên và hiện `
    - AC-F19.4.1-05 Không đổi điều kiện khi đã có người đạt (BR-F19-11)
      - TC-F19.4.1-05a `BadgeCatalogApiIntegrationTest#locksRuleWhenEarnedAllowsMetadataUpdate`
      - TC-F19.4.1-05b `features/gamification/pages/BadgeCatalogPage.test.tsx › TC-F19.4.1-05b: đã có người đạt thì khóa loại và mốc, vẫn sử`
    - AC-F19.4.1-06 Ngừng dùng giữ huy hiệu đã cấp (BR-F19-12)
      - TC-F19.4.1-06a `BadgeCatalogApiIntegrationTest#deactivatePreservesEarnedBadgesAndIsIdempotent`
      - TC-F19.4.1-06b `features/gamification/pages/BadgeCatalogPage.test.tsx › TC-F19.4.1-06b: ngừng dùng phải xác nhận; rời trang khi đang`
    - AC-F19.4.1-07 Phân quyền và không tồn tại (BR-F19-12)
      - TC-F19.4.1-07a `BadgeCatalogApiIntegrationTest#enforcesSuperAdminAuthorizationAndNotFound`
    - AC-F19.4.1-08 Dữ liệu sai (BR-F19-10)
      - TC-F19.4.1-08a `BadgeCatalogApiIntegrationTest#validatesBadgeRequestFields`
      - TC-F19.4.1-08b `features/gamification/pages/BadgeCatalogPage.test.tsx › TC-F19.4.1-02b, TC-F19.4.1-08b: chặn mã sai dạng và mốc ngoà`

## 5. Bảng ngược: TC → AC → US → UC → BR

Dùng khi một kiểm thử báo lỗi: tìm mã TC để biết nó vi phạm AC, US và quy tắc nghiệp vụ nào.

| TC | AC | US | UC | BR | Kiểm thử |
| --- | --- | --- | --- | --- | --- |
| TC-F1.1.1-01a | AC-F1.1.1-01 | US-F1.1.1 | UC-F1.1 | BR-F1-01, BR-F1-03, BR-F1-04, BR-F1-09, BR-F1-02 | `AuthControllerTest#dangKyThanhCongTra201KemCookieVaAccessToken` |
| TC-F1.1.1-01b | AC-F1.1.1-01 | US-F1.1.1 | UC-F1.1 | BR-F1-01, BR-F1-03, BR-F1-04, BR-F1-09, BR-F1-02 | `AuthServiceTest#dangKyThanhCongTaoUserVaGoiMemberService` |
| TC-F1.1.1-01c | AC-F1.1.1-01 | US-F1.1.1 | UC-F1.1 | BR-F1-01, BR-F1-03, BR-F1-04, BR-F1-09, BR-F1-02 | `F1RegistrationIntegrationTest#realF1RegistrationCreatesProfileAndJwtCanReadOwnF2Profile` |
| TC-F1.1.1-01d | AC-F1.1.1-01 | US-F1.1.1 | UC-F1.1 | BR-F1-01, BR-F1-03, BR-F1-04, BR-F1-09, BR-F1-02 | `features/auth/pages/RegisterPage.test.tsx › TC-F1.1.1-01d: chuẩn hóa dữ liệu, giữ họ tên tiếng Việt và t` |
| TC-F1.1.1-02a | AC-F1.1.1-02 | US-F1.1.1 | UC-F1.1 | BR-F1-02, BR-F1-01, BR-F1-03, BR-F1-04, BR-F1-09 | `F1RegistrationIntegrationTest#phoneAlreadyInRealMembersTableRejectsRegistrationAndRollsBackUser` |
| TC-F1.1.1-02b | AC-F1.1.1-02 | US-F1.1.1 | UC-F1.1 | BR-F1-02, BR-F1-01, BR-F1-03, BR-F1-04, BR-F1-09 | `MemberApiIntegrationTest#registrationPortJoinsCallerTransactionAndRollsBackOnDuplicate` |
| TC-F1.1.1-02c | AC-F1.1.1-02 | US-F1.1.1 | UC-F1.1 | BR-F1-02, BR-F1-01, BR-F1-03, BR-F1-04, BR-F1-09 | `MemberServiceTest#selfRegisterDuplicatePhoneDoesNotLeakMemberCode` |
| TC-F1.1.1-02d | AC-F1.1.1-02 | US-F1.1.1 | UC-F1.1 | BR-F1-02, BR-F1-01, BR-F1-03, BR-F1-04, BR-F1-09 | `features/auth/pages/RegisterPage.test.tsx › TC-F1.1.1-02d: lỗi 409 không có errors hiện chung, không suy` |
| TC-F1.1.1-03a | AC-F1.1.1-03 | US-F1.1.1 | UC-F1.1 | BR-F1-01, BR-F1-02, BR-F1-03, BR-F1-04, BR-F1-09 | `AuthServiceTest#dangKyEmailDaTonTaiNemConflictException` |
| TC-F1.1.1-03b | AC-F1.1.1-03 | US-F1.1.1 | UC-F1.1 | BR-F1-01, BR-F1-02, BR-F1-03, BR-F1-04, BR-F1-09 | `MemberApiIntegrationTest#registrationPortJoinsCallerTransactionAndRollsBackOnDuplicate` |
| TC-F1.1.1-03c | AC-F1.1.1-03 | US-F1.1.1 | UC-F1.1 | BR-F1-01, BR-F1-02, BR-F1-03, BR-F1-04, BR-F1-09 | `features/auth/pages/RegisterPage.test.tsx › TC-F1.1.1-03c: dùng tên trường lỗi thay vì suy từ câu báo lỗ` |
| TC-F1.1.1-04a | AC-F1.1.1-04 | US-F1.1.1 | UC-F1.1 | BR-F1-01, BR-F1-03, BR-F1-02, BR-F1-04, BR-F1-09 | `AuthControllerTest#dangKyThieuEmailTra400KemProblemDetailErrors` |
| TC-F1.1.1-04b | AC-F1.1.1-04 | US-F1.1.1 | UC-F1.1 | BR-F1-01, BR-F1-03, BR-F1-02, BR-F1-04, BR-F1-09 | `AuthControllerTest#dangKyMatKhauThieuChuSoTra400TheoS1` |
| TC-F1.1.1-04c | AC-F1.1.1-04 | US-F1.1.1 | UC-F1.1 | BR-F1-01, BR-F1-03, BR-F1-02, BR-F1-04, BR-F1-09 | `AuthControllerTest#dangKyMatKhauDaiHon72KyTuTra400ThayVi500` |
| TC-F1.1.1-04d | AC-F1.1.1-04 | US-F1.1.1 | UC-F1.1 | BR-F1-01, BR-F1-03, BR-F1-02, BR-F1-04, BR-F1-09 | `AuthControllerTest#dangKyMatKhauCoDau50KyTuVuot72ByteTra400ThayVi422` |
| TC-F1.1.1-04e | AC-F1.1.1-04 | US-F1.1.1 | UC-F1.1 | BR-F1-01, BR-F1-03, BR-F1-02, BR-F1-04, BR-F1-09 | `AuthControllerTest#dangKySoDienThoaiSaiDinhDangTra400` |
| TC-F1.1.1-04f | AC-F1.1.1-04 | US-F1.1.1 | UC-F1.1 | BR-F1-01, BR-F1-03, BR-F1-02, BR-F1-04, BR-F1-09 | `AuthControllerTest#dangKyNgaySinhTuongLaiTra400` |
| TC-F1.1.1-04g | AC-F1.1.1-04 | US-F1.1.1 | UC-F1.1 | BR-F1-01, BR-F1-03, BR-F1-02, BR-F1-04, BR-F1-09 | `AuthServiceTest#dangKySoDienThoaiSaiDinhDangNemBusinessRuleException` |
| TC-F1.1.1-04h | AC-F1.1.1-04 | US-F1.1.1 | UC-F1.1 | BR-F1-01, BR-F1-03, BR-F1-02, BR-F1-04, BR-F1-09 | `AuthServiceTest#dangKyMatKhauVuotQua72ByteUtf8NemBusinessRuleException` |
| TC-F1.1.1-04i | AC-F1.1.1-04 | US-F1.1.1 | UC-F1.1 | BR-F1-01, BR-F1-03, BR-F1-02, BR-F1-04, BR-F1-09 | `MemberApiIntegrationTest#directRegistrationUsesTheSameDtoConstraints` |
| TC-F1.1.1-04j | AC-F1.1.1-04 | US-F1.1.1 | UC-F1.1 | BR-F1-01, BR-F1-03, BR-F1-02, BR-F1-04, BR-F1-09 | `features/auth/pages/RegisterPage.test.tsx › TC-F1.1.1-04j: không gửi dữ liệu khi số điện thoại hoặc mật ` |
| TC-F1.1.1-04k | AC-F1.1.1-04 | US-F1.1.1 | UC-F1.1 | BR-F1-01, BR-F1-03, BR-F1-02, BR-F1-04, BR-F1-09 | `features/auth/api/validation.test.ts › TC-F1.1.1-04k: khớp quy tắc chữ ASCII và số của backend, vẫn` |
| TC-F1.1.1-04l | AC-F1.1.1-04 | US-F1.1.1 | UC-F1.1 | BR-F1-01, BR-F1-03, BR-F1-02, BR-F1-04, BR-F1-09 | `features/auth/api/validation.test.ts › TC-F1.1.1-04l: giới hạn đúng 72 byte UTF-8 thay vì đếm ký tự` |
| TC-F1.1.1-05a | AC-F1.1.1-05 | US-F1.1.1 | UC-F1.1 | BR-F1-09, BR-F1-01, BR-F1-02, BR-F1-03, BR-F1-04 | `F1RegistrationIntegrationTest#failureAfterPersistingProfileRollsBackBothUserAndMember` |
| TC-F1.1.1-05b | AC-F1.1.1-05 | US-F1.1.1 | UC-F1.1 | BR-F1-09, BR-F1-01, BR-F1-02, BR-F1-03, BR-F1-04 | `F1RegistrationIntegrationTest#inactiveDefaultBranchRejectsRealRegistrationAndRollsBackNewAccount` |
| TC-F1.1.1-05c | AC-F1.1.1-05 | US-F1.1.1 | UC-F1.1 | BR-F1-09, BR-F1-01, BR-F1-02, BR-F1-03, BR-F1-04 | `MemberApiIntegrationTest#registrationPortJoinsCallerTransactionAndRollsBackOnDuplicate` |
| TC-F1.1.1-05d | AC-F1.1.1-05 | US-F1.1.1 | UC-F1.1 | BR-F1-09, BR-F1-01, BR-F1-02, BR-F1-03, BR-F1-04 | `StaffBranchIntegrationTest#missingDefaultBranchIsNotFoundInsteadOfCreatingOne` |
| TC-F1.1.1-05e | AC-F1.1.1-05 | US-F1.1.1 | UC-F1.1 | BR-F1-09, BR-F1-01, BR-F1-02, BR-F1-03, BR-F1-04 | `StaffBranchIntegrationTest#inactiveDefaultBranchIsNotFound` |
| TC-F1.2.1-01a | AC-F1.2.1-01 | US-F1.2.1 | UC-F1.2 | BR-F1-01, BR-F1-03, BR-F1-06, BR-F1-04, BR-F1-05 | `AuthServiceTest#saiMatKhauLan1Den4Tra401CauChungVaTangBoDem` |
| TC-F1.2.1-01b | AC-F1.2.1-01 | US-F1.2.1 | UC-F1.2 | BR-F1-01, BR-F1-03, BR-F1-06, BR-F1-04, BR-F1-05 | `AuthServiceTest#khongLoEmailKhiEmailKhongTonTai` |
| TC-F1.2.1-01c | AC-F1.2.1-01 | US-F1.2.1 | UC-F1.2 | BR-F1-01, BR-F1-03, BR-F1-06, BR-F1-04, BR-F1-05 | `AuthServiceTest#taiKhoanDisabledNhapSaiMatKhauTra401KhongPhai403` |
| TC-F1.2.1-01d | AC-F1.2.1-01 | US-F1.2.1 | UC-F1.2 | BR-F1-01, BR-F1-03, BR-F1-06, BR-F1-04, BR-F1-05 | `AuthControllerTest#dangNhapSaiMatKhauTra401ProblemDetailTiengViet` |
| TC-F1.2.1-01e | AC-F1.2.1-01 | US-F1.2.1 | UC-F1.2 | BR-F1-01, BR-F1-03, BR-F1-06, BR-F1-04, BR-F1-05 | `AuthServiceTest#dangNhapSaiMatKhauNemUnauthorizedException` |
| TC-F1.2.1-01f | AC-F1.2.1-01 | US-F1.2.1 | UC-F1.2 | BR-F1-01, BR-F1-03, BR-F1-06, BR-F1-04, BR-F1-05 | `AuthServiceTest#dangNhapMatKhauVuotQua72ByteNemUnauthorizedExceptionKhongNem500` |
| TC-F1.2.1-01g | AC-F1.2.1-01 | US-F1.2.1 | UC-F1.2 | BR-F1-01, BR-F1-03, BR-F1-06, BR-F1-04, BR-F1-05 | `AuthServiceTest#dangNhapEmailKhongTonTaiVanChayPasswordEncoderMatchesDeChongDoanEmailQuaThoiGian` |
| TC-F1.2.1-02a | AC-F1.2.1-02 | US-F1.2.1 | UC-F1.2 | BR-F1-06, BR-F1-01, BR-F1-03, BR-F1-04, BR-F1-05 | `AuthServiceTest#lanSaiThu5Khoa15Phut` |
| TC-F1.2.1-02b | AC-F1.2.1-02 | US-F1.2.1 | UC-F1.2 | BR-F1-06, BR-F1-01, BR-F1-03, BR-F1-04, BR-F1-05 | `AuthSessionConcurrencyIntegrationTest#namRequestDangNhapSaiDongThoiTangBoDemDung5VaKhoaTaiKhoan` |
| TC-F1.2.1-03a | AC-F1.2.1-03 | US-F1.2.1 | UC-F1.2 | BR-F1-06, BR-F1-01, BR-F1-03, BR-F1-04, BR-F1-05 | `AuthServiceTest#dangKhoaNhapDungMatKhauVanTra403KemThoiGianConLai` |
| TC-F1.2.1-04a | AC-F1.2.1-04 | US-F1.2.1 | UC-F1.2 | BR-F1-01, BR-F1-04, BR-F1-06, BR-F1-03, BR-F1-05 | `AuthServiceTest#hetKhoaThiDangNhapLaiDuoc` |
| TC-F1.2.1-04b | AC-F1.2.1-04 | US-F1.2.1 | UC-F1.2 | BR-F1-01, BR-F1-04, BR-F1-06, BR-F1-03, BR-F1-05 | `AuthServiceTest#dangNhapDungDatLaiBoDemVe0VaXoaLockedUntil` |
| TC-F1.2.1-04c | AC-F1.2.1-04 | US-F1.2.1 | UC-F1.2 | BR-F1-01, BR-F1-04, BR-F1-06, BR-F1-03, BR-F1-05 | `AuthServiceTest#hetKhoaRoiNhapSaiThiBoDemTinhLaiTu1` |
| TC-F1.2.1-04d | AC-F1.2.1-04 | US-F1.2.1 | UC-F1.2 | BR-F1-01, BR-F1-04, BR-F1-06, BR-F1-03, BR-F1-05 | `AuthControllerTest#dangNhapThanhCongTra200KemCookieVaAccessToken` |
| TC-F1.2.1-04e | AC-F1.2.1-04 | US-F1.2.1 | UC-F1.2 | BR-F1-01, BR-F1-04, BR-F1-06, BR-F1-03, BR-F1-05 | `AuthServiceTest#dangNhapThanhCongCapTokenVaCapNhatLastLoginAt` |
| TC-F1.2.1-04f | AC-F1.2.1-04 | US-F1.2.1 | UC-F1.2 | BR-F1-01, BR-F1-04, BR-F1-06, BR-F1-03, BR-F1-05 | `JwtSecurityIntegrationTest#tokenHopLeLayThongTinTaiKhoanHienTaiThanhCong` |
| TC-F1.2.1-04g | AC-F1.2.1-04 | US-F1.2.1 | UC-F1.2 | BR-F1-01, BR-F1-04, BR-F1-06, BR-F1-03, BR-F1-05 | `features/auth/pages/LoginPage.test.tsx › TC-F1.2.1-04g: đăng nhập bằng email đã chuẩn hóa rồi mở tran` |
| TC-F1.2.1-05a | AC-F1.2.1-05 | US-F1.2.1 | UC-F1.2 | BR-F1-05, BR-F1-01, BR-F1-03, BR-F1-04, BR-F1-06 | `AuthControllerTest#dangNhapTaiKhoanBiKhoaTra403ProblemDetailTiengViet` |
| TC-F1.2.1-05b | AC-F1.2.1-05 | US-F1.2.1 | UC-F1.2 | BR-F1-05, BR-F1-01, BR-F1-03, BR-F1-04, BR-F1-06 | `AuthServiceTest#dangNhapTaiKhoanBiKhoaNemForbiddenException` |
| TC-F1.2.1-06a | AC-F1.2.1-06 | US-F1.2.1 | UC-F1.2 | BR-F1-01, BR-F1-03, BR-F1-04, BR-F1-05, BR-F1-06 | `AuthControllerTest#dangNhapSaiDinhDangTra400KemErrors` |
| TC-F1.3.1-01a | AC-F1.3.1-01 | US-F1.3.1 | UC-F1.3 | BR-F1-04 | `AuthControllerTest#lamMoiPhienThanhCongTra200KemCookieMoi` |
| TC-F1.3.1-01b | AC-F1.3.1-01 | US-F1.3.1 | UC-F1.3 | BR-F1-04 | `AuthServiceTest#lamMoiThanhCongXoayVongRefreshToken` |
| TC-F1.3.1-01c | AC-F1.3.1-01 | US-F1.3.1 | UC-F1.3 | BR-F1-04 | `AuthServiceTest#lamMoiTokenDaBiThuHoiThuHoiToanBoPhienVaNemUnauthorizedException` |
| TC-F1.3.1-01d | AC-F1.3.1-01 | US-F1.3.1 | UC-F1.3 | BR-F1-04 | `AuthSessionConcurrencyIntegrationTest#haiYeuCauRefreshDongThoiChiMotThanhCongVaMotNhan401` |
| TC-F1.3.1-01e | AC-F1.3.1-01 | US-F1.3.1 | UC-F1.3 | BR-F1-04 | `auth/AuthProvider.test.tsx › TC-F1.3.1-01e: bootstrap làm mới cookie rồi lấy user từ /me` |
| TC-F1.3.1-02a | AC-F1.3.1-02 | US-F1.3.1 | UC-F1.3 | BR-F1-04 | `AuthControllerTest#dangXuatThanhCongTra204VaXoaCookie` |
| TC-F1.3.1-02b | AC-F1.3.1-02 | US-F1.3.1 | UC-F1.3 | BR-F1-04 | `AuthControllerTest#dangXuatCoJwtCungNguoiDungThuHoiVaXoaCookie` |
| TC-F1.3.1-02c | AC-F1.3.1-02 | US-F1.3.1 | UC-F1.3 | BR-F1-04 | `AuthControllerTest#dangXuatCoJwtHetHanVanDoiChieuChuSoHuuCookie` |
| TC-F1.3.1-02d | AC-F1.3.1-02 | US-F1.3.1 | UC-F1.3 | BR-F1-04 | `AuthServiceTest#dangXuatThuHoiRefreshToken` |
| TC-F1.3.1-02e | AC-F1.3.1-02 | US-F1.3.1 | UC-F1.3 | BR-F1-04 | `AuthServiceTest#dangXuatVoiJwtThuHoiCookieKhiCungChuSoHuu` |
| TC-F1.3.1-02f | AC-F1.3.1-02 | US-F1.3.1 | UC-F1.3 | BR-F1-04 | `AuthSessionConcurrencyIntegrationTest#dangXuatBangJwtHetHanCuaTaiKhoanAVanGiuPhienCuaTaiKhoanB` |
| TC-F1.3.1-02g | AC-F1.3.1-02 | US-F1.3.1 | UC-F1.3 | BR-F1-04 | `auth/AuthProvider.test.tsx › TC-F1.3.1-02g: logout chỉ xóa phiên sau khi server xác nhận;` |
| TC-F1.3.1-03a | AC-F1.3.1-03 | US-F1.3.1 | UC-F1.3 | BR-F1-04 | `AuthControllerTest#lamMoiThieuCookieTra401ProblemDetailVaXoaCookie` |
| TC-F1.3.1-03b | AC-F1.3.1-03 | US-F1.3.1 | UC-F1.3 | BR-F1-04 | `AuthServiceTest#lamMoiTokenDaBiThuHoiThuHoiToanBoPhienVaNemUnauthorizedException` |
| TC-F1.3.1-03c | AC-F1.3.1-03 | US-F1.3.1 | UC-F1.3 | BR-F1-04 | `AuthServiceTest#lamMoiTokenHetHanNemUnauthorizedException` |
| TC-F1.3.1-03d | AC-F1.3.1-03 | US-F1.3.1 | UC-F1.3 | BR-F1-04 | `auth/AuthProvider.test.tsx › TC-F1.3.1-03d: bootstrap không có cookie kết thúc anonymous` |
| TC-F1.3.1-04a | AC-F1.3.1-04 | US-F1.3.1 | UC-F1.3 | BR-F1-04 | `AuthControllerTest#dangXuatCoJwtKhacChuCookieKhongXoaCookieChung` |
| TC-F1.3.1-04b | AC-F1.3.1-04 | US-F1.3.1 | UC-F1.3 | BR-F1-04 | `AuthControllerTest#dangXuatCoJwtHetHanVanDoiChieuChuSoHuuCookie` |
| TC-F1.3.1-04c | AC-F1.3.1-04 | US-F1.3.1 | UC-F1.3 | BR-F1-04 | `AuthServiceTest#dangXuatVoiJwtKhongThuHoiCookieCuaTaiKhoanKhac` |
| TC-F1.3.1-04d | AC-F1.3.1-04 | US-F1.3.1 | UC-F1.3 | BR-F1-04 | `AuthSessionConcurrencyIntegrationTest#dangXuatBangJwtCuaTaiKhoanAKhongThuHoiHoacXoaCookieCuaTaiKhoanB` |
| TC-F1.3.1-04e | AC-F1.3.1-04 | US-F1.3.1 | UC-F1.3 | BR-F1-04 | `AuthSessionConcurrencyIntegrationTest#dangXuatBangJwtHetHanCuaTaiKhoanAVanGiuPhienCuaTaiKhoanB` |
| TC-F1.3.1-04f | AC-F1.3.1-04 | US-F1.3.1 | UC-F1.3 | BR-F1-04 | `auth/account-change.test.tsx › TC-F1.3.1-04f: refresh khác tài khoản đóng trang bảo vệ và đ` |
| TC-F1.4.1-01a | AC-F1.4.1-01 | US-F1.4.1 | UC-F1.4 | BR-F1-03, BR-F1-04, BR-F1-05, BR-F1-06, BR-F1-07 | `ChangePasswordIntegrationTest#doiMatKhauThanhCongMatKhauMoiDangNhapDuocMatKhauCuKhong` |
| TC-F1.4.1-01b | AC-F1.4.1-01 | US-F1.4.1 | UC-F1.4 | BR-F1-03, BR-F1-04, BR-F1-05, BR-F1-06, BR-F1-07 | `ChangePasswordIntegrationTest#doiMatKhauThuHoiMoiRefreshTokenCuaNguoiDung` |
| TC-F1.4.1-01c | AC-F1.4.1-01 | US-F1.4.1 | UC-F1.4 | BR-F1-03, BR-F1-04, BR-F1-05, BR-F1-06, BR-F1-07 | `AuthServiceTest#doiMatKhauThanhCongCapNhatPasswordHash` |
| TC-F1.4.1-01d | AC-F1.4.1-01 | US-F1.4.1 | UC-F1.4 | BR-F1-03, BR-F1-04, BR-F1-05, BR-F1-06, BR-F1-07 | `AuthServiceTest#doiMatKhauThuHoiMoiPhienCuaNguoiDung` |
| TC-F1.4.1-01e | AC-F1.4.1-01 | US-F1.4.1 | UC-F1.4 | BR-F1-03, BR-F1-04, BR-F1-05, BR-F1-06, BR-F1-07 | `features/auth/api/auth-api.test.ts › TC-F1.4.1-01e: changePassword gọi POST /auth/change-password` |
| TC-F1.4.1-01f | AC-F1.4.1-01 | US-F1.4.1 | UC-F1.4 | BR-F1-03, BR-F1-04, BR-F1-05, BR-F1-06, BR-F1-07 | `features/auth/pages/ChangePasswordPage.test.tsx › TC-F1.4.1-01f: Đổi mật khẩu thành công gọi API, xóa phiên tr` |
| TC-F1.4.1-01g | AC-F1.4.1-01 | US-F1.4.1 | UC-F1.4 | BR-F1-03, BR-F1-04, BR-F1-05, BR-F1-06, BR-F1-07 | `auth/AuthProvider.test.tsx › TC-F1.4.1-01g: completePasswordChange phát publishSessionCha` |
| TC-F1.4.1-01h | AC-F1.4.1-01 | US-F1.4.1 | UC-F1.4 | BR-F1-03, BR-F1-04, BR-F1-05, BR-F1-06, BR-F1-07 | `ChangePasswordIntegrationTest#concurrentPasswordChangesAcceptOldPasswordOnlyOnce` |
| TC-F1.4.1-01i | AC-F1.4.1-01 | US-F1.4.1 | UC-F1.4 | BR-F1-03, BR-F1-04, BR-F1-05, BR-F1-06, BR-F1-07 | `ChangePasswordIntegrationTest#passwordChangeRevokesInFlightRefreshSuccessor` |
| TC-F1.4.1-01j | AC-F1.4.1-01 | US-F1.4.1 | UC-F1.4 | BR-F1-03, BR-F1-04, BR-F1-05, BR-F1-06, BR-F1-07 | `features/auth/pages/ChangePasswordPage.test.tsx › TC-F1.4.1-01j: Phản hồi đổi mật khẩu đến muộn giữ phiên mới ` |
| TC-F1.4.1-01k | AC-F1.4.1-01 | US-F1.4.1 | UC-F1.4 | BR-F1-03, BR-F1-04, BR-F1-05, BR-F1-06, BR-F1-07 | `auth/AuthProvider.test.tsx › TC-F1.4.1-01k: giữ lượt đăng nhập mới cùng tài khoản khi tab` |
| TC-F1.4.1-02a | AC-F1.4.1-02 | US-F1.4.1 | UC-F1.4 | BR-F1-07, BR-F1-03, BR-F1-04, BR-F1-05, BR-F1-06 | `AuthServiceTest#doiMatKhauHienTaiSaiHoacMatKhauMoiTrungCuNemBusinessRuleException` |
| TC-F1.4.1-02b | AC-F1.4.1-02 | US-F1.4.1 | UC-F1.4 | BR-F1-07, BR-F1-03, BR-F1-04, BR-F1-05, BR-F1-06 | `AuthControllerTest#doiMatKhauViPhamQuyTacNghiepVuTra422` |
| TC-F1.4.1-02c | AC-F1.4.1-02 | US-F1.4.1 | UC-F1.4 | BR-F1-07, BR-F1-03, BR-F1-04, BR-F1-05, BR-F1-06 | `features/auth/pages/ChangePasswordPage.test.tsx › TC-F1.4.1-02c: Lỗi 422 từ API hiển thị đúng thông báo và khô` |
| TC-F1.4.1-03a | AC-F1.4.1-03 | US-F1.4.1 | UC-F1.4 | BR-F1-03, BR-F1-04, BR-F1-05, BR-F1-06, BR-F1-07 | `AuthControllerTest#doiMatKhauSaiDinhDangTra400KemErrors` |
| TC-F1.4.1-03b | AC-F1.4.1-03 | US-F1.4.1 | UC-F1.4 | BR-F1-03, BR-F1-04, BR-F1-05, BR-F1-06, BR-F1-07 | `features/auth/pages/ChangePasswordPage.test.tsx › TC-F1.4.1-03b: Kiểm tra quy tắc mật khẩu S1, khớp mật khẩu n` |
| TC-F1.4.1-04a | AC-F1.4.1-04 | US-F1.4.1 | UC-F1.4 | BR-F1-05, BR-F1-03, BR-F1-04, BR-F1-06, BR-F1-07 | `AuthControllerTest#doiMatKhauKhongCoTokenTra401` |
| TC-F1.4.1-04b | AC-F1.4.1-04 | US-F1.4.1 | UC-F1.4 | BR-F1-05, BR-F1-03, BR-F1-04, BR-F1-06, BR-F1-07 | `features/auth/pages/ChangePasswordPage.test.tsx › TC-F1.4.1-04b: mở /doi-mat-khau đúng layout theo vai trò và ` |
| TC-F1.4.1-04c | AC-F1.4.1-04 | US-F1.4.1 | UC-F1.4 | BR-F1-05, BR-F1-03, BR-F1-04, BR-F1-06, BR-F1-07 | `layouts/UserMenu.test.tsx › TC-F1.4.1-04c: UserMenu có mục Đổi mật khẩu cho mọi vai trò,` |
| TC-F1.4.1-04d | AC-F1.4.1-04 | US-F1.4.1 | UC-F1.4 | BR-F1-05, BR-F1-03, BR-F1-04, BR-F1-06, BR-F1-07 | `layouts/UserMenu.test.tsx › TC-F1.4.1-04d: ẩn chữ của nút trên màn hẹp 360px, giữ tên nú` |
| TC-F1.4.1-04e | AC-F1.4.1-04 | US-F1.4.1 | UC-F1.4 | BR-F1-05, BR-F1-03, BR-F1-04, BR-F1-06, BR-F1-07 | `AuthServiceTest#doiMatKhauTaiKhoanKhongActiveNemForbiddenException` |
| TC-F1.4.1-05a | AC-F1.4.1-05 | US-F1.4.1 | UC-F1.4 | BR-F1-06, BR-F1-03, BR-F1-04, BR-F1-05, BR-F1-07 | `ChangePasswordIntegrationTest#saiMatKhauHienTaiNhieuLanThiKhoaTam` |
| TC-F1.4.1-05b | AC-F1.4.1-05 | US-F1.4.1 | UC-F1.4 | BR-F1-06, BR-F1-03, BR-F1-04, BR-F1-05, BR-F1-07 | `ChangePasswordIntegrationTest#dangNhapSaiVaDoiMatKhauSaiDungChungBoDem` |
| TC-F1.4.1-05c | AC-F1.4.1-05 | US-F1.4.1 | UC-F1.4 | BR-F1-06, BR-F1-03, BR-F1-04, BR-F1-05, BR-F1-07 | `features/auth/pages/ChangePasswordPage.test.tsx › TC-F1.4.1-05c: Tài khoản đang khóa tạm (403) thì hiển thị câ` |
| TC-F1.4.1-06a | AC-F1.4.1-06 | US-F1.4.1 | UC-F1.4 | BR-F1-04, BR-F1-06, BR-F1-03, BR-F1-05, BR-F1-07 | `ChangePasswordIntegrationTest#doiMatKhauThanhCongDatLaiBoDemVaXoaCookie` |
| TC-F1.4.1-06b | AC-F1.4.1-06 | US-F1.4.1 | UC-F1.4 | BR-F1-04, BR-F1-06, BR-F1-03, BR-F1-05, BR-F1-07 | `ChangePasswordIntegrationTest#matKhauMoiTrungKhongTangBoDem` |
| TC-F1.5.1-01a | AC-F1.5.1-01 | US-F1.5.1 | UC-F1.5 | BR-F1-01, BR-F1-08, BR-F1-03, BR-F1-04, BR-F1-06 | `PasswordResetServiceTest#emailActiveTaoPasswordResetBamHan30PhutVaGuiEmail` |
| TC-F1.5.1-01b | AC-F1.5.1-01 | US-F1.5.1 | UC-F1.5 | BR-F1-01, BR-F1-08, BR-F1-03, BR-F1-04, BR-F1-06 | `AuthControllerTest#quenMatKhauCongKhaiTra200CauChung` |
| TC-F1.5.1-01c | AC-F1.5.1-01 | US-F1.5.1 | UC-F1.5 | BR-F1-01, BR-F1-08, BR-F1-03, BR-F1-04, BR-F1-06 | `features/auth/pages/ForgotPasswordPage.test.tsx › TC-F1.5.1-01c: nhập email ở /quen-mat-khau gửi email chuẩn h` |
| TC-F1.5.1-01d | AC-F1.5.1-01 | US-F1.5.1 | UC-F1.5 | BR-F1-01, BR-F1-08, BR-F1-03, BR-F1-04, BR-F1-06 | `features/auth/pages/LoginPage.test.tsx › TC-F1.5.1-01d: LoginPage có liên kết Quên mật khẩu? tới /que` |
| TC-F1.5.1-01e | AC-F1.5.1-01 | US-F1.5.1 | UC-F1.5 | BR-F1-01, BR-F1-08, BR-F1-03, BR-F1-04, BR-F1-06 | `features/auth/api/auth-api.test.ts › TC-F1.5.1-01e: forgotPassword và resetPassword gọi API công ` |
| TC-F1.5.1-01f | AC-F1.5.1-01 | US-F1.5.1 | UC-F1.5 | BR-F1-01, BR-F1-08, BR-F1-03, BR-F1-04, BR-F1-06 | `PasswordResetServiceTest#phatHanhTokenTheoUserIdVaThoiHan72GioChoS236` |
| TC-F1.5.1-02a | AC-F1.5.1-02 | US-F1.5.1 | UC-F1.5 | BR-F1-08, BR-F1-01, BR-F1-03, BR-F1-04, BR-F1-06 | `PasswordResetServiceTest#khongLoEmailKhiKhongTonTaiHoacKhongActive` |
| TC-F1.5.1-02b | AC-F1.5.1-02 | US-F1.5.1 | UC-F1.5 | BR-F1-08, BR-F1-01, BR-F1-03, BR-F1-04, BR-F1-06 | `PasswordResetServiceTest#guiEmailLoiVanKhongNemNgoaiLeVaKhongGhiTokenRaLog` |
| TC-F1.5.1-03a | AC-F1.5.1-03 | US-F1.5.1 | UC-F1.5 | BR-F1-03, BR-F1-04, BR-F1-06, BR-F1-08, BR-F1-01 | `PasswordResetServiceTest#datLaiMatKhauDungTokenKhoaUserGhiUsedAtXoaKhoaTamVaThuHoiPhien` |
| TC-F1.5.1-03b | AC-F1.5.1-03 | US-F1.5.1 | UC-F1.5 | BR-F1-03, BR-F1-04, BR-F1-06, BR-F1-08, BR-F1-01 | `AuthControllerTest#datLaiMatKhauHopLeCongKhaiTra204` |
| TC-F1.5.1-03c | AC-F1.5.1-03 | US-F1.5.1 | UC-F1.5 | BR-F1-03, BR-F1-04, BR-F1-06, BR-F1-08, BR-F1-01 | `PasswordResetIntegrationTest#luongTronVenQuenVaDatLaiMatKhau` |
| TC-F1.5.1-03d | AC-F1.5.1-03 | US-F1.5.1 | UC-F1.5 | BR-F1-03, BR-F1-04, BR-F1-06, BR-F1-08, BR-F1-01 | `features/auth/pages/ResetPasswordPage.test.tsx › TC-F1.5.1-03d: Trang Đặt mật khẩu gửi token và mật khẩu mới ` |
| TC-F1.5.1-03e | AC-F1.5.1-03 | US-F1.5.1 | UC-F1.5 | BR-F1-03, BR-F1-04, BR-F1-06, BR-F1-08, BR-F1-01 | `features/auth/pages/ResetPasswordPage.test.tsx › TC-F1.5.1-03e: /quen-mat-khau và /dat-lai-mat-khau là trang ` |
| TC-F1.5.1-03f | AC-F1.5.1-03 | US-F1.5.1 | UC-F1.5 | BR-F1-03, BR-F1-04, BR-F1-06, BR-F1-08, BR-F1-01 | `PasswordResetIntegrationTest#datLaiMatKhauVoHieuHoaTatCaLienKetQuenMatKhauKhacCuaCungUser` |
| TC-F1.5.1-04a | AC-F1.5.1-04 | US-F1.5.1 | UC-F1.5 | BR-F1-08, BR-F1-01, BR-F1-03, BR-F1-04, BR-F1-06 | `PasswordResetServiceTest#tokenSaiDaDungHoacHetHanTra422` |
| TC-F1.5.1-04b | AC-F1.5.1-04 | US-F1.5.1 | UC-F1.5 | BR-F1-08, BR-F1-01, BR-F1-03, BR-F1-04, BR-F1-06 | `AuthControllerTest#datLaiMatKhauTokenLoiTra422` |
| TC-F1.5.1-04c | AC-F1.5.1-04 | US-F1.5.1 | UC-F1.5 | BR-F1-08, BR-F1-01, BR-F1-03, BR-F1-04, BR-F1-06 | `PasswordResetIntegrationTest#tokenHetHanSau30PhutTra422VaEmailKhongTonTaiTra200` |
| TC-F1.5.1-04d | AC-F1.5.1-04 | US-F1.5.1 | UC-F1.5 | BR-F1-08, BR-F1-01, BR-F1-03, BR-F1-04, BR-F1-06 | `PasswordResetIntegrationTest#datLaiMatKhauDongThoiCungMotTokenChiMotLanThanhCong` |
| TC-F1.5.1-04e | AC-F1.5.1-04 | US-F1.5.1 | UC-F1.5 | BR-F1-08, BR-F1-01, BR-F1-03, BR-F1-04, BR-F1-06 | `features/auth/pages/ResetPasswordPage.test.tsx › TC-F1.5.1-04e: lỗi 422 hết hạn hoặc đã dùng hiển thị đúng câ` |
| TC-F1.5.1-05a | AC-F1.5.1-05 | US-F1.5.1 | UC-F1.5 | BR-F1-01, BR-F1-03, BR-F1-04, BR-F1-06, BR-F1-08 | `AuthControllerTest#quenMatKhauEmailSaiDinhDangTra400` |
| TC-F1.5.1-05b | AC-F1.5.1-05 | US-F1.5.1 | UC-F1.5 | BR-F1-01, BR-F1-03, BR-F1-04, BR-F1-06, BR-F1-08 | `AuthControllerTest#datLaiMatKhauSaiChuanS1Tra400` |
| TC-F1.5.1-05c | AC-F1.5.1-05 | US-F1.5.1 | UC-F1.5 | BR-F1-01, BR-F1-03, BR-F1-04, BR-F1-06, BR-F1-08 | `features/auth/pages/ForgotPasswordPage.test.tsx › TC-F1.5.1-05c: email sai định dạng ở trình duyệt không gọi A` |
| TC-F1.5.1-05d | AC-F1.5.1-05 | US-F1.5.1 | UC-F1.5 | BR-F1-01, BR-F1-03, BR-F1-04, BR-F1-06, BR-F1-08 | `features/auth/pages/ResetPasswordPage.test.tsx › TC-F1.5.1-05d: thiếu hoặc rỗng token trên URL báo lỗi ngay, ` |
| TC-F1.5.1-05e | AC-F1.5.1-05 | US-F1.5.1 | UC-F1.5 | BR-F1-01, BR-F1-03, BR-F1-04, BR-F1-06, BR-F1-08 | `features/auth/pages/ResetPasswordPage.test.tsx › TC-F1.5.1-05e: kiểm tra chuẩn S1, hai mật khẩu không khớp kh` |
| TC-F1.5.1-06a | AC-F1.5.1-06 | US-F1.5.1 | UC-F1.5 | BR-F1-08, BR-F1-01, BR-F1-03, BR-F1-04, BR-F1-06 | `BrevoEmailSenderTest#guiEmailQuaBrevoBangRestClientKhongGoiMangThat` |
| TC-F1.5.1-06b | AC-F1.5.1-06 | US-F1.5.1 | UC-F1.5 | BR-F1-08, BR-F1-01, BR-F1-03, BR-F1-04, BR-F1-06 | `BrevoEmailSenderTest#khoaBrevoRongThiBeanLaLogEmailSender` |
| TC-F1.5.1-06c | AC-F1.5.1-06 | US-F1.5.1 | UC-F1.5 | BR-F1-08, BR-F1-01, BR-F1-03, BR-F1-04, BR-F1-06 | `BrevoEmailSenderTest#coKhoaBrevoThiBeanLaBrevoEmailSender` |
| TC-F1.6.1-01a | AC-F1.6.1-01 | US-F1.6.1 | UC-F1.6 | BR-F1-04, BR-F1-05 | `AuthServiceTest#getCurrentUserDocThongTinTuJwtVaNem401KhiClaimKhongHopLe` |
| TC-F1.6.1-01b | AC-F1.6.1-01 | US-F1.6.1 | UC-F1.6 | BR-F1-04, BR-F1-05 | `JwtSecurityIntegrationTest#chuaGuiTokenTra401ProblemDetailTiengViet` |
| TC-F1.6.1-01c | AC-F1.6.1-01 | US-F1.6.1 | UC-F1.6 | BR-F1-04, BR-F1-05 | `JwtSecurityIntegrationTest#tokenSaiChuKyTra401ProblemDetailTiengViet` |
| TC-F1.6.1-01d | AC-F1.6.1-01 | US-F1.6.1 | UC-F1.6 | BR-F1-04, BR-F1-05 | `JwtSecurityIntegrationTest#tokenHetHanTra401ProblemDetailTiengViet` |
| TC-F1.6.1-01e | AC-F1.6.1-01 | US-F1.6.1 | UC-F1.6 | BR-F1-04, BR-F1-05 | `JwtSecurityIntegrationTest#tokenThieuClaimRoleBiChanVoi401KhiGoiApi` |
| TC-F1.6.1-01f | AC-F1.6.1-01 | US-F1.6.1 | UC-F1.6 | BR-F1-04, BR-F1-05 | `JwtSecurityIntegrationTest#tokenCoRoleLaHoacSubKhongPhaiSoTra401ThayVi500` |
| TC-F1.6.1-01g | AC-F1.6.1-01 | US-F1.6.1 | UC-F1.6 | BR-F1-04, BR-F1-05 | `routes/ProtectedRoute.test.tsx › TC-F1.6.1-01g: chuyển về /login khi chưa đăng nhập` |
| TC-F1.6.1-02a | AC-F1.6.1-02 | US-F1.6.1 | UC-F1.6 | BR-F1-05, BR-F1-04 | `AuthControllerTest#layThongTinTaiKhoanHienTaiUyQuyenChoAuthService` |
| TC-F1.6.1-02b | AC-F1.6.1-02 | US-F1.6.1 | UC-F1.6 | BR-F1-05, BR-F1-04 | `JwtSecurityIntegrationTest#tokenHopLeLayThongTinTaiKhoanHienTaiThanhCong` |
| TC-F1.6.1-02c | AC-F1.6.1-02 | US-F1.6.1 | UC-F1.6 | BR-F1-05, BR-F1-04 | `JwtSecurityIntegrationTest#goiApiKhiDuVaiTroTra200` |
| TC-F1.6.1-02d | AC-F1.6.1-02 | US-F1.6.1 | UC-F1.6 | BR-F1-05, BR-F1-04 | `JwtSecurityIntegrationTest#goiApiKhiKhongDuVaiTroTra403ProblemDetailTiengViet` |
| TC-F1.6.1-02e | AC-F1.6.1-02 | US-F1.6.1 | UC-F1.6 | BR-F1-05, BR-F1-04 | `JwtSecurityIntegrationTest#goiApiNhanVienBangVaiTroTrainerKhongDuQuyenTra403` |
| TC-F1.6.1-02f | AC-F1.6.1-02 | US-F1.6.1 | UC-F1.6 | BR-F1-05, BR-F1-04 | `routes/ProtectedRoute.test.tsx › TC-F1.6.1-02f: chuyển về /403 khi sai vai trò` |
| TC-F1.6.1-02g | AC-F1.6.1-02 | US-F1.6.1 | UC-F1.6 | BR-F1-05, BR-F1-04 | `routes/ProtectedRoute.test.tsx › TC-F1.6.1-02g: hiển thị nội dung khi đúng vai trò` |
| TC-F1.6.1-03a | AC-F1.6.1-03 | US-F1.6.1 | UC-F1.6 | BR-F1-05, BR-F1-04 | `F1RegistrationIntegrationTest#realReceptionistJwtWithoutStaffAssignmentCannotCreateOrListMembers` |
| TC-F1.6.1-03b | AC-F1.6.1-03 | US-F1.6.1 | UC-F1.6 | BR-F1-05, BR-F1-04 | `StaffBranchIntegrationTest#staffBranchComesFromThatUsersAssignmentRatherThanDefaultBranch` |
| TC-F1.6.1-03c | AC-F1.6.1-03 | US-F1.6.1 | UC-F1.6 | BR-F1-05, BR-F1-04 | `StaffBranchIntegrationTest#userWithoutStaffProfileIsDeniedRatherThanAssignedToCn01` |
| TC-F1.6.1-03d | AC-F1.6.1-03 | US-F1.6.1 | UC-F1.6 | BR-F1-05, BR-F1-04 | `StaffBranchIntegrationTest#inactiveStaffIsDenied` |
| TC-F1.6.1-03e | AC-F1.6.1-03 | US-F1.6.1 | UC-F1.6 | BR-F1-05, BR-F1-04 | `StaffBranchIntegrationTest#activeStaffInInactiveBranchIsDenied` |
| TC-F1.6.1-03f | AC-F1.6.1-03 | US-F1.6.1 | UC-F1.6 | BR-F1-05, BR-F1-04 | `StaffBranchIntegrationTest#invalidOrUnknownUserIdsNeverReceiveDefaultBranch` |
| TC-F1.6.1-04a | AC-F1.6.1-04 | US-F1.6.1 | UC-F1.6 | BR-F1-04, BR-F1-05 | `AccountServiceTest#disableAccountCapNhatDisabledVaThuHoiRefreshToken` |
| TC-F1.6.1-04b | AC-F1.6.1-04 | US-F1.6.1 | UC-F1.6 | BR-F1-04, BR-F1-05 | `F1RegistrationIntegrationTest#disablingRevokesAllMemberSessionsAndReactivationDoesNotRestoreOldTokens` |
| TC-F2.1.1-01a | AC-F2.1.1-01 | US-F2.1.1 | UC-F2.1 | BR-F2-05, BR-F2-06, BR-F2-07, BR-F2-10 | `F1RegistrationIntegrationTest#realReceptionistJwtCreatesAndManagesCounterProfileInAssignedBranch` |
| TC-F2.1.1-01b | AC-F2.1.1-01 | US-F2.1.1 | UC-F2.1 | BR-F2-05, BR-F2-06, BR-F2-07, BR-F2-10 | `MemberApiIntegrationTest#createNormalizesAndReturnsLocationAndAudit` |
| TC-F2.1.1-01c | AC-F2.1.1-01 | US-F2.1.1 | UC-F2.1 | BR-F2-05, BR-F2-06, BR-F2-07, BR-F2-10 | `MemberApiIntegrationTest#createAndUpdateAcceptPastOrAbsentBirthDate` |
| TC-F2.1.1-01d | AC-F2.1.1-01 | US-F2.1.1 | UC-F2.1 | BR-F2-05, BR-F2-06, BR-F2-07, BR-F2-10 | `MemberApiIntegrationTest#branchManagerCanCreateReadUpdateAndSearchWithinTheirBranch` |
| TC-F2.1.1-01e | AC-F2.1.1-01 | US-F2.1.1 | UC-F2.1 | BR-F2-05, BR-F2-06, BR-F2-07, BR-F2-10 | `MemberServiceTest#createsWithStaffBranchAndNormalizedPhone` |
| TC-F2.1.1-02a | AC-F2.1.1-02 | US-F2.1.1 | UC-F2.1 | BR-F2-06, BR-F2-05, BR-F2-07, BR-F2-10 | `MemberApiIntegrationTest#createAndUpdateRejectTodayOrFutureBirthDateWithoutChanges` |
| TC-F2.1.1-02b | AC-F2.1.1-02 | US-F2.1.1 | UC-F2.1 | BR-F2-06, BR-F2-05, BR-F2-07, BR-F2-10 | `MemberApiIntegrationTest#invalidNamesAreRejectedByRequestValidationOnCreateAndUpdate` |
| TC-F2.1.1-02c | AC-F2.1.1-02 | US-F2.1.1 | UC-F2.1 | BR-F2-06, BR-F2-05, BR-F2-07, BR-F2-10 | `MemberApiIntegrationTest#invalidBodiesAndPaginationAre400AndDuplicateIs409` |
| TC-F2.1.1-02d | AC-F2.1.1-02 | US-F2.1.1 | UC-F2.1 | BR-F2-06, BR-F2-05, BR-F2-07, BR-F2-10 | `MemberApiIntegrationTest#incompletePhoneCannotBeSavedOnCreateOrUpdate` |
| TC-F2.1.1-02e | AC-F2.1.1-02 | US-F2.1.1 | UC-F2.1 | BR-F2-06, BR-F2-05, BR-F2-07, BR-F2-10 | `MemberApiIntegrationTest#concurrentRequestsCannotCreateDuplicatePhone` |
| TC-F2.1.1-02f | AC-F2.1.1-02 | US-F2.1.1 | UC-F2.1 | BR-F2-06, BR-F2-05, BR-F2-07, BR-F2-10 | `MemberServiceTest#duplicatePhoneDoesNotConsumeSequence` |
| TC-F2.1.1-02g | AC-F2.1.1-02 | US-F2.1.1 | UC-F2.1 | BR-F2-06, BR-F2-05, BR-F2-07, BR-F2-10 | `MemberServiceTest#concurrentDuplicatePhoneStillGetsFrontDeskGuidance` |
| TC-F2.1.1-02h | AC-F2.1.1-02 | US-F2.1.1 | UC-F2.1 | BR-F2-06, BR-F2-05, BR-F2-07, BR-F2-10 | `features/members/components/MemberFormModal.test.tsx › TC-F2.1.1-02h: hiển thị lỗi validation do backend trả về nga` |
| TC-F2.1.1-02i | AC-F2.1.1-02 | US-F2.1.1 | UC-F2.1 | BR-F2-06, BR-F2-05, BR-F2-07, BR-F2-10 | `features/members/components/MemberFormModal.test.tsx › TC-F2.1.1-02i: giữ form và dữ liệu đã nhập khi server từ chố` |
| TC-F2.1.1-03a | AC-F2.1.1-03 | US-F2.1.1 | UC-F2.1 | BR-F2-10, BR-F2-05, BR-F2-06, BR-F2-07 | `F1RegistrationIntegrationTest#realReceptionistJwtWithoutStaffAssignmentCannotCreateOrListMembers` |
| TC-F2.1.1-03b | AC-F2.1.1-03 | US-F2.1.1 | UC-F2.1 | BR-F2-10, BR-F2-05, BR-F2-06, BR-F2-07 | `MemberApiIntegrationTest#validatesEndpointAndRecordPermissions` |
| TC-F2.2.1-01a | AC-F2.2.1-01 | US-F2.2.1 | UC-F2.2 | BR-F2-06, BR-F2-11, BR-F2-10, BR-F1-01, BR-F1-03, BR-F1-08 | `features/members/components/MemberFormModal.test.tsx › TC-F2.2.1-01a: tạo tài khoản thành công báo đã gửi email, tả` |
| TC-F2.2.1-01b | AC-F2.2.1-01 | US-F2.2.1 | UC-F2.2 | BR-F2-06, BR-F2-11, BR-F2-10, BR-F1-01, BR-F1-03, BR-F1-08 | `features/members/pages/MembersPage.test.tsx › TC-F2.2.1-01b: chỉ tạo tài khoản cho hồ sơ ACTIVE chưa có em` |
| TC-F2.2.1-01c | AC-F2.2.1-01 | US-F2.2.1 | UC-F2.2 | BR-F2-06, BR-F2-11, BR-F2-10, BR-F1-01, BR-F1-03, BR-F1-08 | `AccountServiceTest#createMemberAccountChuanHoaEmailVaBamMatKhauNgauNhien` |
| TC-F2.2.1-01d | AC-F2.2.1-01 | US-F2.2.1 | UC-F2.2 | BR-F2-06, BR-F2-11, BR-F2-10, BR-F1-01, BR-F1-03, BR-F1-08 | `MemberServiceTest#linkAccountAttachesNewUserToActiveUnlinkedMember` |
| TC-F2.2.1-01e | AC-F2.2.1-01 | US-F2.2.1 | UC-F2.2 | BR-F2-06, BR-F2-11, BR-F2-10, BR-F1-01, BR-F1-03, BR-F1-08 | `MemberAccountServiceTest#createAccountIssues72HourTokenAndSendsActivationEmail` |
| TC-F2.2.1-01f | AC-F2.2.1-01 | US-F2.2.1 | UC-F2.2 | BR-F2-06, BR-F2-11, BR-F2-10, BR-F1-01, BR-F1-03, BR-F1-08 | `MemberAccountIntegrationTest#createAccountPersistsUserLinkTokenAndSendsActivationEmail` |
| TC-F2.2.1-02a | AC-F2.2.1-02 | US-F2.2.1 | UC-F2.2 | BR-F2-11, BR-F2-06, BR-F2-10, BR-F1-01, BR-F1-03, BR-F1-08 | `MemberAccountIntegrationTest#resetPasswordWithin72HoursAndLoginSucceedsWhileExpiredReturns422` |
| TC-F2.2.1-03a | AC-F2.2.1-03 | US-F2.2.1 | UC-F2.2 | BR-F2-11, BR-F2-06, BR-F2-10, BR-F1-01, BR-F1-03, BR-F1-08 | `features/members/components/MemberFormModal.test.tsx › TC-F2.2.1-03a, TC-F2.2.1-05a: hồ sơ đã có tài khoản hiện ema` |
| TC-F2.2.1-03b | AC-F2.2.1-03 | US-F2.2.1 | UC-F2.2 | BR-F2-11, BR-F2-06, BR-F2-10, BR-F1-01, BR-F1-03, BR-F1-08 | `features/members/components/MemberFormModal.test.tsx › TC-F2.2.1-03b, TC-F2.2.1-04a, TC-F2.2.1-05b, TC-F2.2.1-07c: ` |
| TC-F2.2.1-03c | AC-F2.2.1-03 | US-F2.2.1 | UC-F2.2 | BR-F2-11, BR-F2-06, BR-F2-10, BR-F1-01, BR-F1-03, BR-F1-08 | `MemberServiceTest#linkAccountRejectsAlreadyLinkedMemberWith409` |
| TC-F2.2.1-03d | AC-F2.2.1-03 | US-F2.2.1 | UC-F2.2 | BR-F2-11, BR-F2-06, BR-F2-10, BR-F1-01, BR-F1-03, BR-F1-08 | `MemberAccountIntegrationTest#memberAlreadyHasAccountReturns409` |
| TC-F2.2.1-03e | AC-F2.2.1-03 | US-F2.2.1 | UC-F2.2 | BR-F2-11, BR-F2-06, BR-F2-10, BR-F1-01, BR-F1-03, BR-F1-08 | `MemberAccountIntegrationTest#concurrentCreateAccountForSameMemberCreatesSingleUser` |
| TC-F2.2.1-04a | AC-F2.2.1-04 | US-F2.2.1 | UC-F2.2 | BR-F2-06, BR-F2-11, BR-F2-10, BR-F1-01, BR-F1-03, BR-F1-08 | `features/members/components/MemberFormModal.test.tsx › TC-F2.2.1-03b, TC-F2.2.1-04a, TC-F2.2.1-05b, TC-F2.2.1-07c: ` |
| TC-F2.2.1-04b | AC-F2.2.1-04 | US-F2.2.1 | UC-F2.2 | BR-F2-06, BR-F2-11, BR-F2-10, BR-F1-01, BR-F1-03, BR-F1-08 | `AccountServiceTest#createMemberAccountTrungEmailTra409` |
| TC-F2.2.1-04c | AC-F2.2.1-04 | US-F2.2.1 | UC-F2.2 | BR-F2-06, BR-F2-11, BR-F2-10, BR-F1-01, BR-F1-03, BR-F1-08 | `MemberAccountIntegrationTest#emailAlreadyUsedByAnotherAccountReturns409` |
| TC-F2.2.1-04d | AC-F2.2.1-04 | US-F2.2.1 | UC-F2.2 | BR-F2-06, BR-F2-11, BR-F2-10, BR-F1-01, BR-F1-03, BR-F1-08 | `MemberAccountIntegrationTest#concurrentCreateAccountWithSameEmailRejectsSecondWith409` |
| TC-F2.2.1-05a | AC-F2.2.1-05 | US-F2.2.1 | UC-F2.2 | BR-F2-11, BR-F2-06, BR-F2-10, BR-F1-01, BR-F1-03, BR-F1-08 | `features/members/components/MemberFormModal.test.tsx › TC-F2.2.1-03a, TC-F2.2.1-05a: hồ sơ đã có tài khoản hiện ema` |
| TC-F2.2.1-05b | AC-F2.2.1-05 | US-F2.2.1 | UC-F2.2 | BR-F2-11, BR-F2-06, BR-F2-10, BR-F1-01, BR-F1-03, BR-F1-08 | `features/members/components/MemberFormModal.test.tsx › TC-F2.2.1-03b, TC-F2.2.1-04a, TC-F2.2.1-05b, TC-F2.2.1-07c: ` |
| TC-F2.2.1-05c | AC-F2.2.1-05 | US-F2.2.1 | UC-F2.2 | BR-F2-11, BR-F2-06, BR-F2-10, BR-F1-01, BR-F1-03, BR-F1-08 | `MemberServiceTest#linkAccountRejectsInactiveMemberWith422` |
| TC-F2.2.1-05d | AC-F2.2.1-05 | US-F2.2.1 | UC-F2.2 | BR-F2-11, BR-F2-06, BR-F2-10, BR-F1-01, BR-F1-03, BR-F1-08 | `MemberAccountIntegrationTest#inactiveMemberReturns422` |
| TC-F2.2.1-06a | AC-F2.2.1-06 | US-F2.2.1 | UC-F2.2 | BR-F2-11, BR-F2-06, BR-F2-10, BR-F1-01, BR-F1-03, BR-F1-08 | `MemberAccountServiceTest#emailFailureDoesNotFailAccountCreationAndDoesNotLogToken` |
| TC-F2.2.1-06b | AC-F2.2.1-06 | US-F2.2.1 | UC-F2.2 | BR-F2-11, BR-F2-06, BR-F2-10, BR-F1-01, BR-F1-03, BR-F1-08 | `MemberAccountIntegrationTest#emailProviderFailureStillReturns200AndCommitsAccount` |
| TC-F2.2.1-07a | AC-F2.2.1-07 | US-F2.2.1 | UC-F2.2 | BR-F2-10, BR-F2-11, BR-F2-06, BR-F1-01, BR-F1-03, BR-F1-08 | `features/members/components/MemberFormModal.test.tsx › TC-F2.2.1-07a: vai trò %s không thấy nút tạo tài khoản` |
| TC-F2.2.1-07b | AC-F2.2.1-07 | US-F2.2.1 | UC-F2.2 | BR-F2-10, BR-F2-11, BR-F2-06, BR-F1-01, BR-F1-03, BR-F1-08 | `features/members/components/MemberFormModal.test.tsx › TC-F2.2.1-07b: kiểm tra định dạng email ở trình duyệt trước ` |
| TC-F2.2.1-07c | AC-F2.2.1-07 | US-F2.2.1 | UC-F2.2 | BR-F2-10, BR-F2-11, BR-F2-06, BR-F1-01, BR-F1-03, BR-F1-08 | `features/members/components/MemberFormModal.test.tsx › TC-F2.2.1-03b, TC-F2.2.1-04a, TC-F2.2.1-05b, TC-F2.2.1-07c: ` |
| TC-F2.2.1-07d | AC-F2.2.1-07 | US-F2.2.1 | UC-F2.2 | BR-F2-10, BR-F2-11, BR-F2-06, BR-F1-01, BR-F1-03, BR-F1-08 | `MemberAccountIntegrationTest#enforcesRoleAndBranchPermissions` |
| TC-F2.2.1-07e | AC-F2.2.1-07 | US-F2.2.1 | UC-F2.2 | BR-F2-10, BR-F2-11, BR-F2-06, BR-F1-01, BR-F1-03, BR-F1-08 | `MemberAccountIntegrationTest#invalidEmailOrNonPositiveMemberIdReturns400` |
| TC-F2.3.1-01a | AC-F2.3.1-01 | US-F2.3.1 | UC-F2.3 | BR-F2-05, BR-F2-06, BR-F2-09, BR-F2-10 | `F1RegistrationIntegrationTest#listGetsBatchEmailsThroughRealF1AndIncludesUnlinkedProfile` |
| TC-F2.3.1-01b | AC-F2.3.1-01 | US-F2.3.1 | UC-F2.3 | BR-F2-05, BR-F2-06, BR-F2-09, BR-F2-10 | `MemberApiIntegrationTest#searchScopesBothRowsAndCountAndIncludesUnlinkedProfiles` |
| TC-F2.3.1-01c | AC-F2.3.1-01 | US-F2.3.1 | UC-F2.3 | BR-F2-05, BR-F2-06, BR-F2-09, BR-F2-10 | `MemberApiIntegrationTest#memberCodeSearchIsExactAndIgnoresCase` |
| TC-F2.3.1-01d | AC-F2.3.1-01 | US-F2.3.1 | UC-F2.3 | BR-F2-05, BR-F2-06, BR-F2-09, BR-F2-10 | `MemberApiIntegrationTest#phonePrefixSearchRespectsBranchStatusSoftDeletionAndPagination` |
| TC-F2.3.1-01e | AC-F2.3.1-01 | US-F2.3.1 | UC-F2.3 | BR-F2-05, BR-F2-06, BR-F2-09, BR-F2-10 | `MemberApiIntegrationTest#shortNumericKeywordsWithoutMatchingPrefixReturnAnEmptyPage` |
| TC-F2.3.1-01f | AC-F2.3.1-01 | US-F2.3.1 | UC-F2.3 | BR-F2-05, BR-F2-06, BR-F2-09, BR-F2-10 | `MemberApiIntegrationTest#longInvalidNumericKeywordsReturnAnEmptyPage` |
| TC-F2.3.1-01g | AC-F2.3.1-01 | US-F2.3.1 | UC-F2.3 | BR-F2-05, BR-F2-06, BR-F2-09, BR-F2-10 | `MemberApiIntegrationTest#completePhoneSearchStillNormalizesAndMatchesExactly` |
| TC-F2.3.1-01h | AC-F2.3.1-01 | US-F2.3.1 | UC-F2.3 | BR-F2-05, BR-F2-06, BR-F2-09, BR-F2-10 | `MemberApiIntegrationTest#escapesNameWildcardsAndFiltersStatus` |
| TC-F2.3.1-01i | AC-F2.3.1-01 | US-F2.3.1 | UC-F2.3 | BR-F2-05, BR-F2-06, BR-F2-09, BR-F2-10 | `MemberApiIntegrationTest#measuresSearchOnTenThousandProfiles` |
| TC-F2.3.1-01j | AC-F2.3.1-01 | US-F2.3.1 | UC-F2.3 | BR-F2-05, BR-F2-06, BR-F2-09, BR-F2-10 | `features/members/pages/MembersPage.test.tsx › TC-F2.3.1-01j: đổi trang gọi API từ 0, tìm kiếm mới trở về t` |
| TC-F2.3.1-01k | AC-F2.3.1-01 | US-F2.3.1 | UC-F2.3 | BR-F2-05, BR-F2-06, BR-F2-09, BR-F2-10 | `features/members/pages/MembersPage.test.tsx › TC-F2.3.1-01k: áp dụng từ khóa đang nhập khi đổi trạng thái ` |
| TC-F2.3.1-01l | AC-F2.3.1-01 | US-F2.3.1 | UC-F2.3 | BR-F2-05, BR-F2-06, BR-F2-09, BR-F2-10 | `features/members/pages/MembersPage.test.tsx › TC-F2.3.1-01l, TC-F2.4.1-01f: giữ trang khi sửa và về trang ` |
| TC-F2.3.1-01m | AC-F2.3.1-01 | US-F2.3.1 | UC-F2.3 | BR-F2-05, BR-F2-06, BR-F2-09, BR-F2-10 | `features/members/pages/MembersPage.test.tsx › TC-F2.3.1-01m: giữ bộ lọc và lùi về trang cuối khi số hội vi` |
| TC-F2.3.1-02a | AC-F2.3.1-02 | US-F2.3.1 | UC-F2.3 | BR-F2-10, BR-F2-05, BR-F2-06, BR-F2-09 | `F1RegistrationIntegrationTest#listGetsBatchEmailsThroughRealF1AndIncludesUnlinkedProfile` |
| TC-F2.3.1-02b | AC-F2.3.1-02 | US-F2.3.1 | UC-F2.3 | BR-F2-10, BR-F2-05, BR-F2-06, BR-F2-09 | `MemberApiIntegrationTest#searchScopesBothRowsAndCountAndIncludesUnlinkedProfiles` |
| TC-F2.3.1-03a | AC-F2.3.1-03 | US-F2.3.1 | UC-F2.3 | BR-F2-09, BR-F2-10, BR-F2-05, BR-F2-06 | `F1RegistrationIntegrationTest#realF1RegistrationCreatesProfileAndJwtCanReadOwnF2Profile` |
| TC-F2.3.1-03b | AC-F2.3.1-03 | US-F2.3.1 | UC-F2.3 | BR-F2-09, BR-F2-10, BR-F2-05, BR-F2-06 | `MemberApiIntegrationTest#validatesEndpointAndRecordPermissions` |
| TC-F2.3.1-03c | AC-F2.3.1-03 | US-F2.3.1 | UC-F2.3 | BR-F2-09, BR-F2-10, BR-F2-05, BR-F2-06 | `MemberServiceTest#memberCannotReadSomeoneElse` |
| TC-F2.3.1-04a | AC-F2.3.1-04 | US-F2.3.1 | UC-F2.3 | BR-F2-10, BR-F2-05, BR-F2-06, BR-F2-09 | `MemberApiIntegrationTest#validatesEndpointAndRecordPermissions` |
| TC-F2.4.1-01a | AC-F2.4.1-01 | US-F2.4.1 | UC-F2.4 | BR-F2-06, BR-F2-10, BR-F2-08, BR-F2-09 | `MemberApiIntegrationTest#createAndUpdateAcceptPastOrAbsentBirthDate` |
| TC-F2.4.1-01b | AC-F2.4.1-01 | US-F2.4.1 | UC-F2.4 | BR-F2-06, BR-F2-10, BR-F2-08, BR-F2-09 | `MemberApiIntegrationTest#branchManagerCanCreateReadUpdateAndSearchWithinTheirBranch` |
| TC-F2.4.1-01c | AC-F2.4.1-01 | US-F2.4.1 | UC-F2.4 | BR-F2-06, BR-F2-10, BR-F2-08, BR-F2-09 | `MemberApiIntegrationTest#updateSamePhoneAndDisableRevokeAndActivate` |
| TC-F2.4.1-01d | AC-F2.4.1-01 | US-F2.4.1 | UC-F2.4 | BR-F2-06, BR-F2-10, BR-F2-08, BR-F2-09 | `MemberServiceTest#editingProfileWithoutStatusTransitionDoesNotDisableOrActivateAccount` |
| TC-F2.4.1-01e | AC-F2.4.1-01 | US-F2.4.1 | UC-F2.4 | BR-F2-06, BR-F2-10, BR-F2-08, BR-F2-09 | `features/members/components/MemberFormModal.test.tsx › TC-F2.4.1-01e: sửa hồ sơ gửi đầy đủ trạng thái và giữ giá tr` |
| TC-F2.4.1-01f | AC-F2.4.1-01 | US-F2.4.1 | UC-F2.4 | BR-F2-06, BR-F2-10, BR-F2-08, BR-F2-09 | `features/members/pages/MembersPage.test.tsx › TC-F2.3.1-01l, TC-F2.4.1-01f: giữ trang khi sửa và về trang ` |
| TC-F2.4.1-02a | AC-F2.4.1-02 | US-F2.4.1 | UC-F2.4 | BR-F2-06, BR-F2-10, BR-F2-08, BR-F2-09 | `MemberApiIntegrationTest#createAndUpdateRejectTodayOrFutureBirthDateWithoutChanges` |
| TC-F2.4.1-02b | AC-F2.4.1-02 | US-F2.4.1 | UC-F2.4 | BR-F2-06, BR-F2-10, BR-F2-08, BR-F2-09 | `MemberApiIntegrationTest#invalidNamesAreRejectedByRequestValidationOnCreateAndUpdate` |
| TC-F2.4.1-02c | AC-F2.4.1-02 | US-F2.4.1 | UC-F2.4 | BR-F2-06, BR-F2-10, BR-F2-08, BR-F2-09 | `MemberApiIntegrationTest#missingUpdateStatusIsRejectedByRequestValidation` |
| TC-F2.4.1-02d | AC-F2.4.1-02 | US-F2.4.1 | UC-F2.4 | BR-F2-06, BR-F2-10, BR-F2-08, BR-F2-09 | `MemberApiIntegrationTest#incompletePhoneCannotBeSavedOnCreateOrUpdate` |
| TC-F2.4.1-02e | AC-F2.4.1-02 | US-F2.4.1 | UC-F2.4 | BR-F2-06, BR-F2-10, BR-F2-08, BR-F2-09 | `MemberApiIntegrationTest#duplicateUpdateIs409AndUnassignedStaffCannotAccess` |
| TC-F2.4.1-02f | AC-F2.4.1-02 | US-F2.4.1 | UC-F2.4 | BR-F2-06, BR-F2-10, BR-F2-08, BR-F2-09 | `MemberServiceTest#outsideBranchIsNotFoundAndDoesNotModifyAccount` |
| TC-F2.4.1-03a | AC-F2.4.1-03 | US-F2.4.1 | UC-F2.4 | BR-F2-08, BR-F2-09, BR-F2-06, BR-F2-10 | `AccountServiceTest#disableAccountCapNhatDisabledVaThuHoiRefreshToken` |
| TC-F2.4.1-03b | AC-F2.4.1-03 | US-F2.4.1 | UC-F2.4 | BR-F2-08, BR-F2-09, BR-F2-06, BR-F2-10 | `F1RegistrationIntegrationTest#disablingRevokesAllMemberSessionsAndReactivationDoesNotRestoreOldTokens` |
| TC-F2.4.1-03c | AC-F2.4.1-03 | US-F2.4.1 | UC-F2.4 | BR-F2-08, BR-F2-09, BR-F2-06, BR-F2-10 | `F1RegistrationIntegrationTest#failureAfterRealF1DisableRollsBackMemberAccountAndTokenRevocation` |
| TC-F2.4.1-03d | AC-F2.4.1-03 | US-F2.4.1 | UC-F2.4 | BR-F2-08, BR-F2-09, BR-F2-06, BR-F2-10 | `F1RegistrationIntegrationTest#failureAfterSavingMemberRollsBackProfileAccountAndTokenRevocation` |
| TC-F2.4.1-03e | AC-F2.4.1-03 | US-F2.4.1 | UC-F2.4 | BR-F2-08, BR-F2-09, BR-F2-06, BR-F2-10 | `MemberApiIntegrationTest#updateSamePhoneAndDisableRevokeAndActivate` |
| TC-F2.4.1-03f | AC-F2.4.1-03 | US-F2.4.1 | UC-F2.4 | BR-F2-08, BR-F2-09, BR-F2-06, BR-F2-10 | `MemberApiIntegrationTest#failedAccountOperationRollsBackMemberUserAndTokens` |
| TC-F2.4.1-03g | AC-F2.4.1-03 | US-F2.4.1 | UC-F2.4 | BR-F2-08, BR-F2-09, BR-F2-06, BR-F2-10 | `MemberServiceTest#failedAccountTransitionDoesNotMutateNamePhoneOrStatus` |
| TC-F2.4.1-03h | AC-F2.4.1-03 | US-F2.4.1 | UC-F2.4 | BR-F2-08, BR-F2-09, BR-F2-06, BR-F2-10 | `features/members/components/MemberFormModal.test.tsx › TC-F2.4.1-03h: hiện cảnh báo khi ngừng hồ sơ đang hoạt động ` |
| TC-F2.4.1-04a | AC-F2.4.1-04 | US-F2.4.1 | UC-F2.4 | BR-F2-08, BR-F2-06, BR-F2-09, BR-F2-10 | `AccountServiceTest#activateAccountIfDisabledChiMoTaiKhoanDisabledKhongMoLocked` |
| TC-F2.4.1-04b | AC-F2.4.1-04 | US-F2.4.1 | UC-F2.4 | BR-F2-08, BR-F2-06, BR-F2-09, BR-F2-10 | `F1RegistrationIntegrationTest#disablingRevokesAllMemberSessionsAndReactivationDoesNotRestoreOldTokens` |
| TC-F2.4.1-04c | AC-F2.4.1-04 | US-F2.4.1 | UC-F2.4 | BR-F2-08, BR-F2-06, BR-F2-09, BR-F2-10 | `F1RegistrationIntegrationTest#activatingMemberDoesNotUnlockCurrentlyLockedAccount` |
| TC-F2.4.1-04d | AC-F2.4.1-04 | US-F2.4.1 | UC-F2.4 | BR-F2-08, BR-F2-06, BR-F2-09, BR-F2-10 | `F1RegistrationIntegrationTest#failureAfterRealF1ActivationRollsBackMemberAndAccount` |
| TC-F2.4.1-04e | AC-F2.4.1-04 | US-F2.4.1 | UC-F2.4 | BR-F2-08, BR-F2-06, BR-F2-09, BR-F2-10 | `MemberApiIntegrationTest#updateSamePhoneAndDisableRevokeAndActivate` |
| TC-F2.4.1-05a | AC-F2.4.1-05 | US-F2.4.1 | UC-F2.4 | BR-F2-08, BR-F2-06, BR-F2-09, BR-F2-10 | `MemberApiIntegrationTest#concurrentUpdatesKeepMemberAndAccountStatusesConsistent` |
| TC-F2.4.2-01a | AC-F2.4.2-01 | US-F2.4.2 | UC-F2.4 | BR-F2-01, BR-F2-02, BR-F2-03, BR-F2-04 | `MemberAvatarIntegrationTest#validImagesAreResizedAndStored` |
| TC-F2.4.2-01b | AC-F2.4.2-01 | US-F2.4.2 | UC-F2.4 | BR-F2-01, BR-F2-02, BR-F2-03, BR-F2-04 | `MemberAvatarIntegrationTest#smallTransparentImagesKeepDimensions` |
| TC-F2.4.2-01c | AC-F2.4.2-01 | US-F2.4.2 | UC-F2.4 | BR-F2-01, BR-F2-02, BR-F2-03, BR-F2-04 | `MemberAvatarIntegrationTest#acceptsDimensionBoundary` |
| TC-F2.4.2-01d | AC-F2.4.2-01 | US-F2.4.2 | UC-F2.4 | BR-F2-01, BR-F2-02, BR-F2-03, BR-F2-04 | `MemberAvatarIntegrationTest#acceptsUploadSizeBoundary` |
| TC-F2.4.2-01e | AC-F2.4.2-01 | US-F2.4.2 | UC-F2.4 | BR-F2-01, BR-F2-02, BR-F2-03, BR-F2-04 | `features/members/components/MemberFormModal.test.tsx › TC-F2.4.2-01e: chọn ảnh JPEG/PNG hợp lệ gọi API tải lên và t` |
| TC-F2.4.2-02a | AC-F2.4.2-02 | US-F2.4.2 | UC-F2.4 | BR-F2-03, BR-F2-01, BR-F2-02, BR-F2-04 | `MemberAvatarIntegrationTest#overwritesSameRow` |
| TC-F2.4.2-02b | AC-F2.4.2-02 | US-F2.4.2 | UC-F2.4 | BR-F2-03, BR-F2-01, BR-F2-02, BR-F2-04 | `MemberAvatarIntegrationTest#concurrentInitialUploadsAreSerialized` |
| TC-F2.4.2-02c | AC-F2.4.2-02 | US-F2.4.2 | UC-F2.4 | BR-F2-03, BR-F2-01, BR-F2-02, BR-F2-04 | `MemberAvatarIntegrationTest#invalidFilesDoNotReplaceExistingAvatar` |
| TC-F2.4.2-03a | AC-F2.4.2-03 | US-F2.4.2 | UC-F2.4 | BR-F2-01, BR-F2-02, BR-F2-03, BR-F2-04 | `MemberAvatarIntegrationTest#invalidFilesDoNotReplaceExistingAvatar` |
| TC-F2.4.2-03b | AC-F2.4.2-03 | US-F2.4.2 | UC-F2.4 | BR-F2-01, BR-F2-02, BR-F2-03, BR-F2-04 | `MemberAvatarIntegrationTest#servletRejectsOversizedMultipart` |
| TC-F2.4.2-03c | AC-F2.4.2-03 | US-F2.4.2 | UC-F2.4 | BR-F2-01, BR-F2-02, BR-F2-03, BR-F2-04 | `features/members/components/MemberFormModal.test.tsx › TC-F2.4.2-03c: báo lỗi sớm với file sai định dạng hoặc vượt ` |
| TC-F2.4.2-03d | AC-F2.4.2-03 | US-F2.4.2 | UC-F2.4 | BR-F2-01, BR-F2-02, BR-F2-03, BR-F2-04 | `features/members/components/MemberFormModal.test.tsx › TC-F2.4.2-03d: lỗi 400 từ API hiển thị đúng câu errors.file ` |
| TC-F2.4.2-04a | AC-F2.4.2-04 | US-F2.4.2 | UC-F2.4 | BR-F2-04, BR-F2-01, BR-F2-02, BR-F2-03 | `MemberAvatarIntegrationTest#authorizedReadersReceiveStoredJpeg` |
| TC-F2.4.2-04b | AC-F2.4.2-04 | US-F2.4.2 | UC-F2.4 | BR-F2-04, BR-F2-01, BR-F2-02, BR-F2-03 | `MemberAvatarIntegrationTest#otherReadersCannotSeeAvatar` |
| TC-F2.4.2-05a | AC-F2.4.2-05 | US-F2.4.2 | UC-F2.4 | BR-F2-04, BR-F2-01, BR-F2-02, BR-F2-03 | `MemberAvatarIntegrationTest#ownerMayUploadAcrossBranches` |
| TC-F2.4.2-05b | AC-F2.4.2-05 | US-F2.4.2 | UC-F2.4 | BR-F2-04, BR-F2-01, BR-F2-02, BR-F2-03 | `MemberAvatarIntegrationTest#deniedWritersDoNotMutateAvatar` |
| TC-F2.4.2-05c | AC-F2.4.2-05 | US-F2.4.2 | UC-F2.4 | BR-F2-04, BR-F2-01, BR-F2-02, BR-F2-03 | `MemberAvatarIntegrationTest#inactiveAssignmentsAreDenied` |
| TC-F2.4.2-05d | AC-F2.4.2-05 | US-F2.4.2 | UC-F2.4 | BR-F2-04, BR-F2-01, BR-F2-02, BR-F2-03 | `features/members/components/MemberFormModal.test.tsx › TC-F2.4.2-05d: hội viên không thấy nút đổi ảnh` |
| TC-F2.4.2-06a | AC-F2.4.2-06 | US-F2.4.2 | UC-F2.4 | BR-F2-04, BR-F2-01, BR-F2-02, BR-F2-03 | `MemberAvatarIntegrationTest#missingAvatarIsNotFound` |
| TC-F2.4.2-06b | AC-F2.4.2-06 | US-F2.4.2 | UC-F2.4 | BR-F2-04, BR-F2-01, BR-F2-02, BR-F2-03 | `MemberAvatarIntegrationTest#missingOrDeletedProfilesAreNotFound` |
| TC-F2.4.2-07a | AC-F2.4.2-07 | US-F2.4.2 | UC-F2.4 | BR-F2-01, BR-F2-02, BR-F2-03, BR-F2-04 | `MemberAvatarIntegrationTest#unauthenticatedRequestsAreDenied` |
| TC-F2.4.2-07b | AC-F2.4.2-07 | US-F2.4.2 | UC-F2.4 | BR-F2-01, BR-F2-02, BR-F2-03, BR-F2-04 | `MemberAvatarIntegrationTest#invalidIdsAreRejected` |
| TC-F2.4.2-07c | AC-F2.4.2-07 | US-F2.4.2 | UC-F2.4 | BR-F2-01, BR-F2-02, BR-F2-03, BR-F2-04 | `MemberAvatarIntegrationTest#missingMultipartFileIsRejected` |
| TC-F2.4.2-08a | AC-F2.4.2-08 | US-F2.4.2 | UC-F2.4 | BR-F2-04, BR-F2-01, BR-F2-02, BR-F2-03 | `MemberAvatarIntegrationTest#newProfileHasNoAvatar` |
| TC-F2.4.2-08a | AC-F2.4.2-08 | US-F2.4.2 | UC-F2.4 | BR-F2-04, BR-F2-01, BR-F2-02, BR-F2-03 | `features/members/components/MemberAvatar.test.tsx › TC-F2.4.2-08a: hiện chữ cái đầu của tên khi hasAvatar là fal` |
| TC-F2.4.2-08b | AC-F2.4.2-08 | US-F2.4.2 | UC-F2.4 | BR-F2-04, BR-F2-01, BR-F2-02, BR-F2-03 | `MemberAvatarIntegrationTest#profileResponsesReflectAvatarPresence` |
| TC-F2.4.2-08b | AC-F2.4.2-08 | US-F2.4.2 | UC-F2.4 | BR-F2-04, BR-F2-01, BR-F2-02, BR-F2-03 | `features/members/components/MemberFormModal.test.tsx › TC-F2.4.2-08b: mở hồ sơ chưa có ảnh thì hiện chữ cái đầu và ` |
| TC-F2.5.1-01a | AC-F2.5.1-01 | US-F2.5.1 | UC-F2.5 | BR-F2-12, BR-F2-10 | `BodyMetricApiIntegrationTest#receptionistRecords` |
| TC-F2.5.1-01b | AC-F2.5.1-01 | US-F2.5.1 | UC-F2.5 | BR-F2-12, BR-F2-10 | `BodyMetricApiIntegrationTest#trainerRecordsForStudent` |
| TC-F2.5.1-01c | AC-F2.5.1-01 | US-F2.5.1 | UC-F2.5 | BR-F2-12, BR-F2-10 | `features/trainer/pages/TrainerStudentsPage.test.tsx › TC-F2.5.1-01c: xem lịch sử và thêm chỉ số cơ thể, lỗi 400 dư` |
| TC-F2.5.1-02a | AC-F2.5.1-02 | US-F2.5.1 | UC-F2.5 | BR-F2-12, BR-F2-10 | `BodyMetricApiIntegrationTest#noMetric` |
| TC-F2.5.1-02b | AC-F2.5.1-02 | US-F2.5.1 | UC-F2.5 | BR-F2-12, BR-F2-10 | `BodyMetricApiIntegrationTest#futureDate` |
| TC-F2.5.1-02c | AC-F2.5.1-02 | US-F2.5.1 | UC-F2.5 | BR-F2-12, BR-F2-10 | `BodyMetricApiIntegrationTest#invalidInput` |
| TC-F2.5.1-03a | AC-F2.5.1-03 | US-F2.5.1 | UC-F2.5 | BR-F2-12, BR-F2-10 | `BodyMetricApiIntegrationTest#historySorted` |
| TC-F2.5.1-04a | AC-F2.5.1-04 | US-F2.5.1 | UC-F2.5 | BR-F2-10, BR-F2-12 | `BodyMetricApiIntegrationTest#trainerNotTeaching` |
| TC-F2.5.1-04b | AC-F2.5.1-04 | US-F2.5.1 | UC-F2.5 | BR-F2-10, BR-F2-12 | `BodyMetricApiIntegrationTest#staffScope` |
| TC-F2.5.1-04c | AC-F2.5.1-04 | US-F2.5.1 | UC-F2.5 | BR-F2-10, BR-F2-12 | `BodyMetricApiIntegrationTest#memberSeesOnlyOwn` |
| TC-F2.5.1-04d | AC-F2.5.1-04 | US-F2.5.1 | UC-F2.5 | BR-F2-10, BR-F2-12 | `BodyMetricApiIntegrationTest#historyScopes` |
| TC-F3.1.1-01a | AC-F3.1.1-01 | US-F3.1.1 | UC-F3.1 | BR-F3-01 | `PackageCatalogIntegrationTest#scopesRowsAndCountAndIgnoresClientBranch` |
| TC-F3.1.1-01b | AC-F3.1.1-01 | US-F3.1.1 | UC-F3.1 | BR-F3-01 | `features/packages/pages/PackagesPage.test.tsx › TC-F3.1.1-01b: chỉ hiện danh mục rỗng sau khi tải xong` |
| TC-F3.1.1-01c | AC-F3.1.1-01 | US-F3.1.1 | UC-F3.1 | BR-F3-01 | `features/packages/pages/PackagesPage.test.tsx › TC-F3.1.1-01c: ở khung nhìn hẹp (360px), bỏ ghim phải cột Th` |
| TC-F3.1.1-02a | AC-F3.1.1-02 | US-F3.1.1 | UC-F3.1 | BR-F3-01 | `PackageCatalogIntegrationTest#defaultActiveAndOrderingMatchContract` |
| TC-F3.1.1-02b | AC-F3.1.1-02 | US-F3.1.1 | UC-F3.1 | BR-F3-01 | `PackageCatalogIntegrationTest#inactiveFilterAndEmptyResults` |
| TC-F3.1.1-02c | AC-F3.1.1-02 | US-F3.1.1 | UC-F3.1 | BR-F3-01 | `PackageCatalogIntegrationTest#maximumSizeAndPagePastEndAreValid` |
| TC-F3.1.1-02d | AC-F3.1.1-02 | US-F3.1.1 | UC-F3.1 | BR-F3-01 | `PackageControllerTest#defaultContract` |
| TC-F3.1.1-02e | AC-F3.1.1-02 | US-F3.1.1 | UC-F3.1 | BR-F3-01 | `features/packages/pages/PackagesPage.test.tsx › TC-F3.1.1-02e: mặc định lấy gói đang bán; chọn loại PT giữ n` |
| TC-F3.1.1-02f | AC-F3.1.1-02 | US-F3.1.1 | UC-F3.1 | BR-F3-01 | `features/packages/api/packages.test.ts › TC-F3.1.1-02f: gửi bộ lọc và phân trang đúng endpoint đã đặc` |
| TC-F3.1.1-03a | AC-F3.1.1-03 | US-F3.1.1 | UC-F3.1 | BR-F3-01 | `features/packages/pages/PackagesPage.test.tsx › TC-F3.1.1-03a, TC-F18.6.1-04c: phân biệt quyền sửa gói riêng` |
| TC-F3.1.1-04a | AC-F3.1.1-04 | US-F3.1.1 | UC-F3.1 | BR-F3-01 | `PackageCatalogIntegrationTest#ownerSeesOtherBranchesWithoutStaff` |
| TC-F3.1.1-04b | AC-F3.1.1-04 | US-F3.1.1 | UC-F3.1 | BR-F3-01 | `PackageCatalogServiceTest#ownerDoesNotRequireStaffAssignment` |
| TC-F3.1.1-05a | AC-F3.1.1-05 | US-F3.1.1 | UC-F3.1 | BR-F3-01 | `PackageCatalogIntegrationTest#inactiveOrMissingStaffIsForbidden` |
| TC-F3.1.1-05b | AC-F3.1.1-05 | US-F3.1.1 | UC-F3.1 | BR-F3-01 | `PackageControllerTest#rejectsDeniedRole` |
| TC-F3.1.1-05c | AC-F3.1.1-05 | US-F3.1.1 | UC-F3.1 | BR-F3-01 | `PackageControllerTest#missingAndInvalidBearerAreUnauthorized` |
| TC-F3.1.1-05d | AC-F3.1.1-05 | US-F3.1.1 | UC-F3.1 | BR-F3-01 | `PackageCatalogServiceTest#missingAssignmentNeverFallsBackToAllBranches` |
| TC-F3.1.1-06a | AC-F3.1.1-06 | US-F3.1.1 | UC-F3.1 | BR-F3-01 | `PackageControllerTest#rejectsInvalidQueryWithFieldErrors` |
| TC-F3.1.2-01a | AC-F3.1.2-01 | US-F3.1.2 | UC-F3.1 | BR-F3-01 | `PublicPackageIntegrationTest#guestSeesActiveBranchAndGlobalPackagesInDisplayOrder` |
| TC-F3.1.2-01b | AC-F3.1.2-01 | US-F3.1.2 | UC-F3.1 | BR-F3-01 | `features/packages/pages/PublicPricingPage.test.tsx › TC-F3.1.2-01b: hiện giá từ server, thời hạn hoặc số buổi, qu` |
| TC-F3.1.2-01c | AC-F3.1.2-01 | US-F3.1.2 | UC-F3.1 | BR-F3-01 | `features/packages/pages/PublicPricingPage.test.tsx › TC-F3.1.2-01c: gọi API công khai không kèm access token và k` |
| TC-F3.1.2-01d | AC-F3.1.2-01 | US-F3.1.2 | UC-F3.1 | BR-F3-01 | `PublicPackageIntegrationTest#staleOrForgedTokenIsIgnoredOnPublicRead` |
| TC-F3.1.2-02a | AC-F3.1.2-02 | US-F3.1.2 | UC-F3.1 | BR-F3-01 | `PublicPackageIntegrationTest#hidesInactiveAndOtherBranchPackages` |
| TC-F3.1.2-03a | AC-F3.1.2-03 | US-F3.1.2 | UC-F3.1 | BR-F3-01 | `PublicPackageIntegrationTest#exposesOnlyDisplayFields` |
| TC-F3.1.2-04a | AC-F3.1.2-04 | US-F3.1.2 | UC-F3.1 | BR-F3-01 | `PublicPackageIntegrationTest#emptyCatalogReturnsEmptyList` |
| TC-F3.1.2-04b | AC-F3.1.2-04 | US-F3.1.2 | UC-F3.1 | BR-F3-01 | `features/packages/pages/PublicPricingPage.test.tsx › TC-F3.1.2-04b: chưa có gói đang bán thì báo trống, không hiệ` |
| TC-F3.1.2-05a | AC-F3.1.2-05 | US-F3.1.2 | UC-F3.1 | BR-F3-01 | `features/packages/pages/PublicPricingPage.test.tsx › TC-F3.1.2-05a: lỗi tải thì báo lỗi, không hiện giá; bấm Thử ` |
| TC-F3.1.2-06a | AC-F3.1.2-06 | US-F3.1.2 | UC-F3.1 | BR-F3-01 | `PublicPackageIntegrationTest#inactiveDefaultBranchReturnsEmptyList` |
| TC-F3.2.1-01a | AC-F3.2.1-01 | US-F3.2.1 | UC-F3.2 | BR-F3-02, BR-F3-03, BR-F3-04 | `PackageCreateIntegrationTest#createsAllTypesWithServerBranchAuditAndReadVisibility` |
| TC-F3.2.1-01b | AC-F3.2.1-01 | US-F3.2.1 | UC-F3.2 | BR-F3-02, BR-F3-03, BR-F3-04 | `features/packages/components/PackageFormModal.test.tsx › TC-F3.2.1-01b: Thêm gói TIME hợp lệ gửi đúng DTO không chứa ` |
| TC-F3.2.1-01c | AC-F3.2.1-01 | US-F3.2.1 | UC-F3.2 | BR-F3-02, BR-F3-03, BR-F3-04 | `features/packages/pages/PackagesPage.test.tsx › TC-F3.2.1-01c: Tạo gói mới từ trang danh mục đóng hộp thoại ` |
| TC-F3.2.1-01d | AC-F3.2.1-01 | US-F3.2.1 | UC-F3.2 | BR-F3-02, BR-F3-03, BR-F3-04 | `features/packages/components/PackageFormModal.test.tsx › TC-F3.2.1-01d: Thêm gói SESSION hợp lệ gửi đúng DTO có số bu` |
| TC-F3.2.1-01e | AC-F3.2.1-01 | US-F3.2.1 | UC-F3.2 | BR-F3-02, BR-F3-03, BR-F3-04 | `features/packages/components/PackageFormModal.test.tsx › TC-F3.2.1-01e: Thêm gói PT hợp lệ gửi đúng DTO có số buổi và` |
| TC-F3.2.1-02a | AC-F3.2.1-02 | US-F3.2.1 | UC-F3.2 | BR-F3-02, BR-F3-03, BR-F3-04 | `PackageCreateIntegrationTest#sessionsAreRequiredAndPositive` |
| TC-F3.2.1-02b | AC-F3.2.1-02 | US-F3.2.1 | UC-F3.2 | BR-F3-02, BR-F3-03, BR-F3-04 | `features/packages/components/PackageFormModal.test.tsx › TC-F3.2.1-02b: Gói TIME ẩn ô số buổi và không gửi sessionCou` |
| TC-F3.2.1-03a | AC-F3.2.1-03 | US-F3.2.1 | UC-F3.2 | BR-F3-02, BR-F3-03, BR-F3-04 | `PackageCreateIntegrationTest#invalidInputsReturnFieldErrorsWithoutWrites` |
| TC-F3.2.1-03b | AC-F3.2.1-03 | US-F3.2.1 | UC-F3.2 | BR-F3-02, BR-F3-03, BR-F3-04 | `PackageCreateIntegrationTest#missingFieldsMalformedJsonAndLengthLimitsAreRejected` |
| TC-F3.2.1-03c | AC-F3.2.1-03 | US-F3.2.1 | UC-F3.2 | BR-F3-02, BR-F3-03, BR-F3-04 | `PackageCreateIntegrationTest#acceptsZeroPriceAndMaximumLengthsAndIntegers` |
| TC-F3.2.1-03d | AC-F3.2.1-03 | US-F3.2.1 | UC-F3.2 | BR-F3-02, BR-F3-03, BR-F3-04 | `features/packages/components/PackageFormModal.test.tsx › TC-F3.2.1-03d: Kiểm tra đầu vào, cho phép giá 0 đồng và gán ` |
| TC-F3.2.1-04a | AC-F3.2.1-04 | US-F3.2.1 | UC-F3.2 | BR-F3-02, BR-F3-03, BR-F3-04 | `PackageCreateIntegrationTest#rejectsServerManagedAndUnknownFields` |
| TC-F3.2.1-04b | AC-F3.2.1-04 | US-F3.2.1 | UC-F3.2 | BR-F3-02, BR-F3-03, BR-F3-04 | `PackageCreateIntegrationTest#managerSendingOtherBranchIdIsIgnoredAndUsesStaffBranch` |
| TC-F3.2.1-05a | AC-F3.2.1-05 | US-F3.2.1 | UC-F3.2 | BR-F3-02, BR-F3-03, BR-F3-04 | `PackageCreateIntegrationTest#duplicateInactiveGlobalCodeIsConflict` |
| TC-F3.2.1-05b | AC-F3.2.1-05 | US-F3.2.1 | UC-F3.2 | BR-F3-02, BR-F3-03, BR-F3-04 | `PackageCreateIntegrationTest#concurrentDuplicateCodeCreatesOneAndRollsBackOther` |
| TC-F3.2.1-05c | AC-F3.2.1-05 | US-F3.2.1 | UC-F3.2 | BR-F3-02, BR-F3-03, BR-F3-04 | `features/packages/components/PackageFormModal.test.tsx › TC-F3.2.1-05c: Lỗi 409 trùng mã gói hiển thị thông báo tiếng` |
| TC-F3.2.1-06a | AC-F3.2.1-06 | US-F3.2.1 | UC-F3.2 | BR-F3-02, BR-F3-03, BR-F3-04 | `PackageCreateIntegrationTest#onlyManagerCanCreate` |
| TC-F3.2.1-06b | AC-F3.2.1-06 | US-F3.2.1 | UC-F3.2 | BR-F3-02, BR-F3-03, BR-F3-04 | `PackageCreateIntegrationTest#missingTokenOrInactiveStaffCannotCreate` |
| TC-F3.2.1-06d | AC-F3.2.1-06 | US-F3.2.1 | UC-F3.2 | BR-F3-02, BR-F3-03, BR-F3-04 | `features/packages/components/PackageFormModal.test.tsx › TC-F3.2.1-06d: Lỗi 403 khi tạo gói hiển thị thông báo tiếng ` |
| TC-F3.3.1-01a | AC-F3.3.1-01 | US-F3.3.1 | UC-F3.3 | BR-F3-06, BR-F3-05, BR-F3-07 | `PackageUpdateIntegrationTest#priceOnlyKeepsOmittedFieldsAndAudit` |
| TC-F3.3.1-01b | AC-F3.3.1-01 | US-F3.3.1 | UC-F3.3 | BR-F3-06, BR-F3-05, BR-F3-07 | `PackageUpdateIntegrationTest#historyIncludingPendingPurchaseRemainsIdentical` |
| TC-F3.3.1-01c | AC-F3.3.1-01 | US-F3.3.1 | UC-F3.3 | BR-F3-06, BR-F3-05, BR-F3-07 | `features/packages/components/PackageFormModal.test.tsx › TC-F3.3.1-01c, TC-F3.3.1-04c: Sửa gói giữ nguyên và không gử` |
| TC-F3.3.1-02a | AC-F3.3.1-02 | US-F3.3.1 | UC-F3.3 | BR-F3-07, BR-F3-05, BR-F3-06 | `PackageUpdateIntegrationTest#outsideBranchAndGlobalAre403WithoutMutation` |
| TC-F3.3.1-03a | AC-F3.3.1-03 | US-F3.3.1 | UC-F3.3 | BR-F3-05, BR-F3-06, BR-F3-07 | `PackageUpdateIntegrationTest#explicitNullClearsDescriptionAndEmptyBodyDoesNotChangeAudit` |
| TC-F3.3.1-03b | AC-F3.3.1-03 | US-F3.3.1 | UC-F3.3 | BR-F3-05, BR-F3-06, BR-F3-07 | `features/packages/components/PackageFormModal.test.tsx › TC-F3.3.1-03b: Xóa trống mô tả khi sửa gửi description là nu` |
| TC-F3.3.1-04a | AC-F3.3.1-04 | US-F3.3.1 | UC-F3.3 | BR-F3-05, BR-F3-02, BR-F3-06, BR-F3-07 | `PackageUpdateIntegrationTest#refusesImmutableAndUnknownFields` |
| TC-F3.3.1-04b | AC-F3.3.1-04 | US-F3.3.1 | UC-F3.3 | BR-F3-05, BR-F3-02, BR-F3-06, BR-F3-07 | `PackageUpdateIntegrationTest#sessionsMergeWithExistingTypeAndCannotBeCleared` |
| TC-F3.3.1-04c | AC-F3.3.1-04 | US-F3.3.1 | UC-F3.3 | BR-F3-05, BR-F3-02, BR-F3-06, BR-F3-07 | `features/packages/components/PackageFormModal.test.tsx › TC-F3.3.1-01c, TC-F3.3.1-04c: Sửa gói giữ nguyên và không gử` |
| TC-F3.3.1-05a | AC-F3.3.1-05 | US-F3.3.1 | UC-F3.3 | BR-F3-05, BR-F3-06, BR-F3-07 | `PackageUpdateIntegrationTest#invalidUpdateIsAtomicAndReturnsFieldError` |
| TC-F3.3.1-05b | AC-F3.3.1-05 | US-F3.3.1 | UC-F3.3 | BR-F3-05, BR-F3-06, BR-F3-07 | `PackageUpdateIntegrationTest#invalidIdIsBadRequest` |
| TC-F3.3.1-05c | AC-F3.3.1-05 | US-F3.3.1 | UC-F3.3 | BR-F3-05, BR-F3-06, BR-F3-07 | `PackageUpdateIntegrationTest#malformedBodyIsRejected` |
| TC-F3.3.1-05d | AC-F3.3.1-05 | US-F3.3.1 | UC-F3.3 | BR-F3-05, BR-F3-06, BR-F3-07 | `features/packages/components/PackageFormModal.test.tsx › TC-F3.3.1-05d, TC-F3.3.1-07b: Lỗi 400 theo trường hoặc 404 k` |
| TC-F3.3.1-06a | AC-F3.3.1-06 | US-F3.3.1 | UC-F3.3 | BR-F3-05, BR-F3-06, BR-F3-07 | `PackageUpdateIntegrationTest#acceptsBoundariesAndCanEditInactiveWithoutReactivation` |
| TC-F3.3.1-06b | AC-F3.3.1-06 | US-F3.3.1 | UC-F3.3 | BR-F3-05, BR-F3-06, BR-F3-07 | `features/packages/pages/PackagesPage.test.tsx › TC-F3.3.1-06b: Gói ngừng bán vẫn hiện nút Sửa cho quản lý ch` |
| TC-F3.3.1-07a | AC-F3.3.1-07 | US-F3.3.1 | UC-F3.3 | BR-F3-05, BR-F3-06, BR-F3-07 | `PackageUpdateIntegrationTest#missingPackageIs404WithoutMutation` |
| TC-F3.3.1-07b | AC-F3.3.1-07 | US-F3.3.1 | UC-F3.3 | BR-F3-05, BR-F3-06, BR-F3-07 | `features/packages/components/PackageFormModal.test.tsx › TC-F3.3.1-05d, TC-F3.3.1-07b: Lỗi 400 theo trường hoặc 404 k` |
| TC-F3.3.1-08a | AC-F3.3.1-08 | US-F3.3.1 | UC-F3.3 | BR-F3-05, BR-F3-06, BR-F3-07 | `PackageUpdateIntegrationTest#deniedRolesCannotUpdate` |
| TC-F3.3.1-08b | AC-F3.3.1-08 | US-F3.3.1 | UC-F3.3 | BR-F3-05, BR-F3-06, BR-F3-07 | `PackageUpdateIntegrationTest#noTokenOrInactiveMissingStaffCannotUpdate` |
| TC-F3.4.1-01a | AC-F3.4.1-01 | US-F3.4.1 | UC-F3.4 | BR-F3-08, BR-F3-07, BR-F3-09 | `PackageDeactivateIntegrationTest#deactivatesWithNoBodyOrEmptyJsonWithoutChangingOtherFields` |
| TC-F3.4.1-01b | AC-F3.4.1-01 | US-F3.4.1 | UC-F3.4 | BR-F3-08, BR-F3-07, BR-F3-09 | `features/packages/pages/PackagesPage.test.tsx › TC-F3.4.1-01b, TC-F3.4.1-03b: Xác nhận ngừng bán gói ACTIVE ` |
| TC-F3.4.1-02a | AC-F3.4.1-02 | US-F3.4.1 | UC-F3.4 | BR-F3-08, BR-F3-07, BR-F3-09 | `PackageDeactivateIntegrationTest#preservesAllHistoricalRows` |
| TC-F3.4.1-03a | AC-F3.4.1-03 | US-F3.4.1 | UC-F3.4 | BR-F3-09, BR-F3-07, BR-F3-08 | `PackageCatalogIntegrationTest#inactiveFilterAndEmptyResults` |
| TC-F3.4.1-03b | AC-F3.4.1-03 | US-F3.4.1 | UC-F3.4 | BR-F3-09, BR-F3-07, BR-F3-08 | `features/packages/pages/PackagesPage.test.tsx › TC-F3.4.1-01b, TC-F3.4.1-03b: Xác nhận ngừng bán gói ACTIVE ` |
| TC-F3.4.1-04a | AC-F3.4.1-04 | US-F3.4.1 | UC-F3.4 | BR-F3-07, BR-F3-08, BR-F3-09 | `PackageDeactivateIntegrationTest#repeatIs422WithoutFurtherAuditChange` |
| TC-F3.4.1-04b | AC-F3.4.1-04 | US-F3.4.1 | UC-F3.4 | BR-F3-07, BR-F3-08, BR-F3-09 | `PackageDeactivateIntegrationTest#simultaneousDeactivationHasOneSuccessAndOne422` |
| TC-F3.4.1-04c | AC-F3.4.1-04 | US-F3.4.1 | UC-F3.4 | BR-F3-07, BR-F3-08, BR-F3-09 | `features/packages/pages/PackagesPage.test.tsx › TC-F3.4.1-04c, TC-F3.4.1-06h: Lỗi 422, 403, 404 khi ngừng bá` |
| TC-F3.4.1-05a | AC-F3.4.1-05 | US-F3.4.1 | UC-F3.4 | BR-F3-07, BR-F3-08, BR-F3-09 | `PackageDeactivateIntegrationTest#concurrentEditCannotReactivatePackage` |
| TC-F3.4.1-06a | AC-F3.4.1-06 | US-F3.4.1 | UC-F3.4 | BR-F3-07, BR-F3-08, BR-F3-09 | `PackageDeactivateIntegrationTest#outsideBranchAndGlobalAre403EvenIfAlreadyInactive` |
| TC-F3.4.1-06b | AC-F3.4.1-06 | US-F3.4.1 | UC-F3.4 | BR-F3-07, BR-F3-08, BR-F3-09 | `PackageDeactivateIntegrationTest#deniedRolesCannotDeactivate` |
| TC-F3.4.1-06c | AC-F3.4.1-06 | US-F3.4.1 | UC-F3.4 | BR-F3-07, BR-F3-08, BR-F3-09 | `PackageDeactivateIntegrationTest#invalidIdIs400` |
| TC-F3.4.1-06d | AC-F3.4.1-06 | US-F3.4.1 | UC-F3.4 | BR-F3-07, BR-F3-08, BR-F3-09 | `PackageDeactivateIntegrationTest#missingAndBadTokenAre401` |
| TC-F3.4.1-06e | AC-F3.4.1-06 | US-F3.4.1 | UC-F3.4 | BR-F3-07, BR-F3-08, BR-F3-09 | `PackageDeactivateIntegrationTest#inactiveAndMissingStaffAre403` |
| TC-F3.4.1-06f | AC-F3.4.1-06 | US-F3.4.1 | UC-F3.4 | BR-F3-07, BR-F3-08, BR-F3-09 | `PackageDeactivateIntegrationTest#missingPackageIs404WithEmptyJsonBodyWithoutMutation` |
| TC-F3.4.1-06h | AC-F3.4.1-06 | US-F3.4.1 | UC-F3.4 | BR-F3-07, BR-F3-08, BR-F3-09 | `features/packages/pages/PackagesPage.test.tsx › TC-F3.4.1-04c, TC-F3.4.1-06h: Lỗi 422, 403, 404 khi ngừng bá` |
| TC-F3.5.1-01a | AC-F3.5.1-01 | US-F3.5.1 | UC-F3.5 | BR-F3-04, BR-F3-13, BR-F3-09, BR-F3-10, BR-F3-11, BR-F3-12, BR-F3-14 | `InvoiceSaleIntegrationTest#sellCreatesPendingInvoiceAndMembershipWithServerPrice` |
| TC-F3.5.1-01b | AC-F3.5.1-01 | US-F3.5.1 | UC-F3.5 | BR-F3-04, BR-F3-13, BR-F3-09, BR-F3-10, BR-F3-11, BR-F3-12, BR-F3-14 | `InvoiceSaleIntegrationTest#sessionPackageCopiesSessionCount` |
| TC-F3.5.1-01c | AC-F3.5.1-01 | US-F3.5.1 | UC-F3.5 | BR-F3-04, BR-F3-13, BR-F3-09, BR-F3-10, BR-F3-11, BR-F3-12, BR-F3-14 | `InvoiceSaleIntegrationTest#membershipFailureRollsBackEntireSale` |
| TC-F3.5.1-01d | AC-F3.5.1-01 | US-F3.5.1 | UC-F3.5 | BR-F3-04, BR-F3-13, BR-F3-09, BR-F3-10, BR-F3-11, BR-F3-12, BR-F3-14 | `features/packages/api/package-sales.test.ts › TC-F3.5.1-01d: livePackageSalesApi gọi đúng GET /memberships` |
| TC-F3.5.1-01e | AC-F3.5.1-01 | US-F3.5.1 | UC-F3.5 | BR-F3-04, BR-F3-13, BR-F3-09, BR-F3-10, BR-F3-11, BR-F3-12, BR-F3-14 | `features/packages/pages/SellPackagePage.test.tsx › TC-F3.5.1-01e: Chọn hội viên và gói, chỉ gửi memberId và ite` |
| TC-F3.5.1-02a | AC-F3.5.1-02 | US-F3.5.1 | UC-F3.5 | BR-F3-12, BR-F3-04, BR-F3-09, BR-F3-10, BR-F3-11, BR-F3-13, BR-F3-14 | `MembershipListIntegrationTest#pendingSaleIsNotUsableBeforePayment` |
| TC-F3.5.1-02b | AC-F3.5.1-02 | US-F3.5.1 | UC-F3.5 | BR-F3-12, BR-F3-04, BR-F3-09, BR-F3-10, BR-F3-11, BR-F3-13, BR-F3-14 | `InvoicePaymentIntegrationTest#payActivatesWithDatesRecomputedAtPaymentTime` |
| TC-F3.5.1-03a | AC-F3.5.1-03 | US-F3.5.1 | UC-F3.5 | BR-F3-11, BR-F3-04, BR-F3-09, BR-F3-10, BR-F3-12, BR-F3-13, BR-F3-14 | `InvoiceSaleIntegrationTest#renewalStartsDayAfterOldTimePackage` |
| TC-F3.5.1-03b | AC-F3.5.1-03 | US-F3.5.1 | UC-F3.5 | BR-F3-11, BR-F3-04, BR-F3-09, BR-F3-10, BR-F3-12, BR-F3-13, BR-F3-14 | `MembershipServiceTest#newOrTimeRenewal` |
| TC-F3.5.1-03c | AC-F3.5.1-03 | US-F3.5.1 | UC-F3.5 | BR-F3-11, BR-F3-04, BR-F3-09, BR-F3-10, BR-F3-12, BR-F3-13, BR-F3-14 | `InvoicePaymentIntegrationTest#payRenewalAfterActiveTimePackageIsUpcoming` |
| TC-F3.5.1-03c | AC-F3.5.1-03 | US-F3.5.1 | UC-F3.5 | BR-F3-11, BR-F3-04, BR-F3-09, BR-F3-10, BR-F3-12, BR-F3-13, BR-F3-14 | `MembershipServiceTest#ptRenewalWithSessionsLeft` |
| TC-F3.5.1-03d | AC-F3.5.1-03 | US-F3.5.1 | UC-F3.5 | BR-F3-11, BR-F3-04, BR-F3-09, BR-F3-10, BR-F3-12, BR-F3-13, BR-F3-14 | `features/packages/pages/SellPackagePage.test.tsx › TC-F3.5.1-03d: Hội viên có gói TIME ACTIVE cùng phạm vi thì ` |
| TC-F3.5.1-04a | AC-F3.5.1-04 | US-F3.5.1 | UC-F3.5 | BR-F3-11, BR-F3-04, BR-F3-09, BR-F3-10, BR-F3-12, BR-F3-13, BR-F3-14 | `InvoiceSaleIntegrationTest#renewalAfterEmptySessionPackageStartsTomorrow` |
| TC-F3.5.1-04b | AC-F3.5.1-04 | US-F3.5.1 | UC-F3.5 | BR-F3-11, BR-F3-04, BR-F3-09, BR-F3-10, BR-F3-12, BR-F3-13, BR-F3-14 | `InvoiceSaleIntegrationTest#renewalAfterSessionPackageWithSessionsLeftStartsAfterEndDate` |
| TC-F3.5.1-04c | AC-F3.5.1-04 | US-F3.5.1 | UC-F3.5 | BR-F3-11, BR-F3-04, BR-F3-09, BR-F3-10, BR-F3-12, BR-F3-13, BR-F3-14 | `MembershipServiceTest#sessionRenewal` |
| TC-F3.5.1-04d | AC-F3.5.1-04 | US-F3.5.1 | UC-F3.5 | BR-F3-11, BR-F3-04, BR-F3-09, BR-F3-10, BR-F3-12, BR-F3-13, BR-F3-14 | `InvoicePaymentIntegrationTest#payRenewalAfterEmptySessionPackageStartsTomorrow` |
| TC-F3.5.1-04d | AC-F3.5.1-04 | US-F3.5.1 | UC-F3.5 | BR-F3-11, BR-F3-04, BR-F3-09, BR-F3-10, BR-F3-12, BR-F3-13, BR-F3-14 | `MembershipServiceTest#emptyPtDoesNotUseSessionTomorrowRule` |
| TC-F3.5.1-04e | AC-F3.5.1-04 | US-F3.5.1 | UC-F3.5 | BR-F3-11, BR-F3-04, BR-F3-09, BR-F3-10, BR-F3-12, BR-F3-13, BR-F3-14 | `features/packages/pages/SellPackagePage.test.tsx › TC-F3.5.1-04e: Hội viên có gói SESSION đã hết buổi hiển thị ` |
| TC-F3.5.1-05a | AC-F3.5.1-05 | US-F3.5.1 | UC-F3.5 | BR-F3-10, BR-F3-04, BR-F3-09, BR-F3-11, BR-F3-12, BR-F3-13, BR-F3-14 | `InvoiceSaleIntegrationTest#differentPackageTypesKeepExistingMembershipIntact` |
| TC-F3.5.1-05b | AC-F3.5.1-05 | US-F3.5.1 | UC-F3.5 | BR-F3-10, BR-F3-04, BR-F3-09, BR-F3-11, BR-F3-12, BR-F3-13, BR-F3-14 | `InvoicePaymentIntegrationTest#payPtWhileHoldingTimeActivatesPt` |
| TC-F3.5.1-06a | AC-F3.5.1-06 | US-F3.5.1 | UC-F3.5 | BR-F3-11, BR-F3-04, BR-F3-09, BR-F3-10, BR-F3-12, BR-F3-13, BR-F3-14 | `InvoiceSaleIntegrationTest#secondWaitingPackageOfSameTypeIsRejected` |
| TC-F3.5.1-06b | AC-F3.5.1-06 | US-F3.5.1 | UC-F3.5 | BR-F3-11, BR-F3-04, BR-F3-09, BR-F3-10, BR-F3-12, BR-F3-13, BR-F3-14 | `InvoiceSaleIntegrationTest#pendingWithoutActiveAlsoBlocks` |
| TC-F3.5.1-06c | AC-F3.5.1-06 | US-F3.5.1 | UC-F3.5 | BR-F3-11, BR-F3-04, BR-F3-09, BR-F3-10, BR-F3-12, BR-F3-13, BR-F3-14 | `InvoiceSaleIntegrationTest#waitingPackageOfOtherTypeDoesNotBlock` |
| TC-F3.5.1-06d | AC-F3.5.1-06 | US-F3.5.1 | UC-F3.5 | BR-F3-11, BR-F3-04, BR-F3-09, BR-F3-10, BR-F3-12, BR-F3-13, BR-F3-14 | `features/packages/pages/SellPackagePage.test.tsx › TC-F3.5.1-06d: chặn lập hóa đơn khi đã có gói %s cùng phạm v` |
| TC-F3.5.1-07a | AC-F3.5.1-07 | US-F3.5.1 | UC-F3.5 | BR-F3-04, BR-F3-09, BR-F3-10, BR-F3-11, BR-F3-12, BR-F3-13, BR-F3-14 | `InvoiceSaleConcurrencyIntegrationTest#twoReceptionistsSellingAtOnceCreateExactlyOne` |
| TC-F3.5.1-08a | AC-F3.5.1-08 | US-F3.5.1 | UC-F3.5 | BR-F3-09, BR-F3-04, BR-F3-10, BR-F3-11, BR-F3-12, BR-F3-13, BR-F3-14 | `InvoiceSaleIntegrationTest#inactiveMemberIsRejected` |
| TC-F3.5.1-08b | AC-F3.5.1-08 | US-F3.5.1 | UC-F3.5 | BR-F3-09, BR-F3-04, BR-F3-10, BR-F3-11, BR-F3-12, BR-F3-13, BR-F3-14 | `InvoiceSaleIntegrationTest#inactivePackageIsRejected` |
| TC-F3.5.1-08c | AC-F3.5.1-08 | US-F3.5.1 | UC-F3.5 | BR-F3-09, BR-F3-04, BR-F3-10, BR-F3-11, BR-F3-12, BR-F3-13, BR-F3-14 | `InvoiceSaleIntegrationTest#otherBranchPackageIsRejected` |
| TC-F3.5.1-08d | AC-F3.5.1-08 | US-F3.5.1 | UC-F3.5 | BR-F3-09, BR-F3-04, BR-F3-10, BR-F3-11, BR-F3-12, BR-F3-13, BR-F3-14 | `InvoiceSaleIntegrationTest#unknownMemberOrPackageIsNotFound` |
| TC-F3.5.1-08e | AC-F3.5.1-08 | US-F3.5.1 | UC-F3.5 | BR-F3-09, BR-F3-04, BR-F3-10, BR-F3-11, BR-F3-12, BR-F3-13, BR-F3-14 | `InvoiceSaleIntegrationTest#memberOfOtherBranchIsHidden` |
| TC-F3.5.1-08f | AC-F3.5.1-08 | US-F3.5.1 | UC-F3.5 | BR-F3-09, BR-F3-04, BR-F3-10, BR-F3-11, BR-F3-12, BR-F3-13, BR-F3-14 | `InvoiceSaleConcurrencyIntegrationTest#saleWaitsForCatalogChangeAndReadsCommittedValues` |
| TC-F3.5.1-08g | AC-F3.5.1-08 | US-F3.5.1 | UC-F3.5 | BR-F3-09, BR-F3-04, BR-F3-10, BR-F3-11, BR-F3-12, BR-F3-13, BR-F3-14 | `features/packages/pages/SellPackagePage.test.tsx › TC-F3.5.1-08g: Lỗi 422 hoặc 404 khi hội viên ngừng hoạt động` |
| TC-F3.5.1-09a | AC-F3.5.1-09 | US-F3.5.1 | UC-F3.5 | BR-F3-14, BR-F3-04, BR-F3-09, BR-F3-10, BR-F3-11, BR-F3-12, BR-F3-13 | `PendingInvoiceExpiryIntegrationTest#counterInvoiceIsNeverAutoCancelled` |
| TC-F3.5.1-10a | AC-F3.5.1-10 | US-F3.5.1 | UC-F3.5 | BR-F3-11, BR-F3-04, BR-F3-09, BR-F3-10, BR-F3-12, BR-F3-13, BR-F3-14 | `MembershipLifecycleIntegrationTest#expiresOldBeforeActivatingNext` |
| TC-F3.5.1-10b | AC-F3.5.1-10 | US-F3.5.1 | UC-F3.5 | BR-F3-11, BR-F3-04, BR-F3-09, BR-F3-10, BR-F3-12, BR-F3-13, BR-F3-14 | `MembershipLifecycleIntegrationTest#lastDeductionTodayRetainsAccess` |
| TC-F3.5.1-10c | AC-F3.5.1-10 | US-F3.5.1 | UC-F3.5 | BR-F3-11, BR-F3-04, BR-F3-09, BR-F3-10, BR-F3-12, BR-F3-13, BR-F3-14 | `MembershipLifecycleIntegrationTest#zeroSessionsFromYesterdayExpire` |
| TC-F3.5.1-10d | AC-F3.5.1-10 | US-F3.5.1 | UC-F3.5 | BR-F3-11, BR-F3-04, BR-F3-09, BR-F3-10, BR-F3-12, BR-F3-13, BR-F3-14 | `MembershipLifecycleIntegrationTest#repeatedRunDoesNotMutateAgain` |
| TC-F3.5.1-10e | AC-F3.5.1-10 | US-F3.5.1 | UC-F3.5 | BR-F3-11, BR-F3-04, BR-F3-09, BR-F3-10, BR-F3-12, BR-F3-13, BR-F3-14 | `MembershipLifecycleIntegrationTest#catchesUpAfterSeveralMissedDays` |
| TC-F3.5.1-10f | AC-F3.5.1-10 | US-F3.5.1 | UC-F3.5 | BR-F3-11, BR-F3-04, BR-F3-09, BR-F3-10, BR-F3-12, BR-F3-13, BR-F3-14 | `MembershipLifecycleIntegrationTest#endDateIsInclusive` |
| TC-F3.5.1-10g | AC-F3.5.1-10 | US-F3.5.1 | UC-F3.5 | BR-F3-11, BR-F3-04, BR-F3-09, BR-F3-10, BR-F3-12, BR-F3-13, BR-F3-14 | `MembershipLifecycleIntegrationTest#ignoresOtherStates` |
| TC-F3.5.1-10h | AC-F3.5.1-10 | US-F3.5.1 | UC-F3.5 | BR-F3-11, BR-F3-04, BR-F3-09, BR-F3-10, BR-F3-12, BR-F3-13, BR-F3-14 | `MembershipLifecycleIntegrationTest#frozenBlocksWithoutChangingWaitingPackage` |
| TC-F3.5.1-10i | AC-F3.5.1-10 | US-F3.5.1 | UC-F3.5 | BR-F3-11, BR-F3-04, BR-F3-09, BR-F3-10, BR-F3-12, BR-F3-13, BR-F3-14 | `MembershipLifecycleIntegrationTest#chainAndBranchAreIndependentGroups` |
| TC-F3.5.1-10j | AC-F3.5.1-10 | US-F3.5.1 | UC-F3.5 | BR-F3-11, BR-F3-04, BR-F3-09, BR-F3-10, BR-F3-12, BR-F3-13, BR-F3-14 | `MembershipLifecycleIntegrationTest#expiredPtKeepsRemainingSessions` |
| TC-F3.5.1-10k | AC-F3.5.1-10 | US-F3.5.1 | UC-F3.5 | BR-F3-11, BR-F3-04, BR-F3-09, BR-F3-10, BR-F3-12, BR-F3-13, BR-F3-14 | `MembershipLifecycleIntegrationTest#activationFailureRollsBackExpiration` |
| TC-F3.5.1-10l | AC-F3.5.1-10 | US-F3.5.1 | UC-F3.5 | BR-F3-11, BR-F3-04, BR-F3-09, BR-F3-10, BR-F3-12, BR-F3-13, BR-F3-14 | `MembershipLifecycleJobTest#annotations` |
| TC-F3.5.1-10m | AC-F3.5.1-10 | US-F3.5.1 | UC-F3.5 | BR-F3-11, BR-F3-04, BR-F3-09, BR-F3-10, BR-F3-12, BR-F3-13, BR-F3-14 | `MembershipLifecycleJobTest#passesVietnamDate` |
| TC-F3.5.1-10n | AC-F3.5.1-10 | US-F3.5.1 | UC-F3.5 | BR-F3-11, BR-F3-04, BR-F3-09, BR-F3-10, BR-F3-12, BR-F3-13, BR-F3-14 | `MembershipLifecycleJobTest#catchUpGoesThroughScheduler` |
| TC-F3.5.1-10o | AC-F3.5.1-10 | US-F3.5.1 | UC-F3.5 | BR-F3-11, BR-F3-04, BR-F3-09, BR-F3-10, BR-F3-12, BR-F3-13, BR-F3-14 | `MembershipLifecycleJobTest#retriesEveryFiveMinutesUntilSuccess` |
| TC-F3.5.1-10p | AC-F3.5.1-10 | US-F3.5.1 | UC-F3.5 | BR-F3-11, BR-F3-04, BR-F3-09, BR-F3-10, BR-F3-12, BR-F3-13, BR-F3-14 | `MembershipLifecycleJobTest#stopsRetryingOnNewDay` |
| TC-F3.5.1-11a | AC-F3.5.1-11 | US-F3.5.1 | UC-F3.5 | BR-F3-04, BR-F3-09, BR-F3-10, BR-F3-11, BR-F3-12, BR-F3-13, BR-F3-14 | `InvoiceSaleIntegrationTest#invalidBodyIsBadRequest` |
| TC-F3.5.1-11b | AC-F3.5.1-11 | US-F3.5.1 | UC-F3.5 | BR-F3-04, BR-F3-09, BR-F3-10, BR-F3-11, BR-F3-12, BR-F3-13, BR-F3-14 | `InvoiceSaleIntegrationTest#otherRolesAreForbidden` |
| TC-F3.5.1-11c | AC-F3.5.1-11 | US-F3.5.1 | UC-F3.5 | BR-F3-04, BR-F3-09, BR-F3-10, BR-F3-11, BR-F3-12, BR-F3-13, BR-F3-14 | `InvoiceSaleIntegrationTest#missingTokenIsUnauthorized` |
| TC-F3.5.1-11d | AC-F3.5.1-11 | US-F3.5.1 | UC-F3.5 | BR-F3-04, BR-F3-09, BR-F3-10, BR-F3-11, BR-F3-12, BR-F3-13, BR-F3-14 | `InvoiceSaleIntegrationTest#missingFieldsAreNamed` |
| TC-F3.5.1-12a | AC-F3.5.1-12 | US-F3.5.1 | UC-F3.5 | BR-F3-11, BR-F3-04, BR-F3-09, BR-F3-10, BR-F3-12, BR-F3-13, BR-F3-14 | `MembershipListIntegrationTest#listsHeldMembershipsWithRenewalStartDate` |
| TC-F3.5.1-12b | AC-F3.5.1-12 | US-F3.5.1 | UC-F3.5 | BR-F3-11, BR-F3-04, BR-F3-09, BR-F3-10, BR-F3-12, BR-F3-13, BR-F3-14 | `MembershipListIntegrationTest#renewalStartDateMatchesSale` |
| TC-F3.5.1-12c | AC-F3.5.1-12 | US-F3.5.1 | UC-F3.5 | BR-F3-11, BR-F3-04, BR-F3-09, BR-F3-10, BR-F3-12, BR-F3-13, BR-F3-14 | `MembershipListIntegrationTest#scopeAndRoles` |
| TC-F3.5.1-12d | AC-F3.5.1-12 | US-F3.5.1 | UC-F3.5 | BR-F3-11, BR-F3-04, BR-F3-09, BR-F3-10, BR-F3-12, BR-F3-13, BR-F3-14 | `MembershipListIntegrationTest#invalidMemberIdIsRejected` |
| TC-F3.5.1-12e | AC-F3.5.1-12 | US-F3.5.1 | UC-F3.5 | BR-F3-11, BR-F3-04, BR-F3-09, BR-F3-10, BR-F3-12, BR-F3-13, BR-F3-14 | `MembershipServiceTest#neverBeforeToday` |
| TC-F3.5.1-13a | AC-F3.5.1-13 | US-F3.5.1 | UC-F3.5 | BR-F3-04, BR-F3-09, BR-F3-10, BR-F3-11, BR-F3-12, BR-F3-13, BR-F3-14 | `InvoiceSaleIntegrationTest#invoiceCodesAreSequential` |
| TC-F3.5.1-13b | AC-F3.5.1-13 | US-F3.5.1 | UC-F3.5 | BR-F3-04, BR-F3-09, BR-F3-10, BR-F3-11, BR-F3-12, BR-F3-13, BR-F3-14 | `InvoiceCodeMigrationIntegrationTest#upgradesExistingDatabaseWithoutChangingInvoiceHistory` |
| TC-F4.1.1-01a | AC-F4.1.1-01 | US-F4.1.1 | UC-F4.1 | BR-F4.6, BR-F4.1 | `CheckinApiIntegrationTest#searchByCode` |
| TC-F4.1.1-01b | AC-F4.1.1-01 | US-F4.1.1 | UC-F4.1 | BR-F4.6, BR-F4.1 | `CheckinApiIntegrationTest#searchNormalizesKeyword` |
| TC-F4.1.1-02a | AC-F4.1.1-02 | US-F4.1.1 | UC-F4.1 | BR-F4.1, BR-F4.6 | `CheckinApiIntegrationTest#searchShowsAvatarPresenceAndUpcomingClass` |
| TC-F4.1.1-02b | AC-F4.1.1-02 | US-F4.1.1 | UC-F4.1 | BR-F4.1, BR-F4.6 | `features/checkins/pages/CheckinPage.test.tsx › TC-F4.1.1-02b: KB1 – tìm hội viên hiện ảnh lớn khi hasAvatar` |
| TC-F4.1.1-02c | AC-F4.1.1-02 | US-F4.1.1 | UC-F4.1 | BR-F4.1, BR-F4.6 | `features/checkins/pages/CheckinPage.test.tsx › TC-F4.1.1-02c: KB1 – không gọi tải ảnh khi hasAvatar=false` |
| TC-F4.1.1-03a | AC-F4.1.1-03 | US-F4.1.1 | UC-F4.1 | BR-F4.1, BR-F4.6 | `CheckinApiIntegrationTest#searchRejectsBadKeyword` |
| TC-F4.1.1-03b | AC-F4.1.1-03 | US-F4.1.1 | UC-F4.1 | BR-F4.1, BR-F4.6 | `features/checkins/pages/CheckinPage.test.tsx › TC-F4.1.1-03b, TC-F4.1.1-04b: E1-E2 – hiển thị đúng câu lỗi ` |
| TC-F4.1.1-04a | AC-F4.1.1-04 | US-F4.1.1 | UC-F4.1 | BR-F4.1, BR-F4.6 | `CheckinApiIntegrationTest#searchNotFoundOrOtherBranch` |
| TC-F4.1.1-04b | AC-F4.1.1-04 | US-F4.1.1 | UC-F4.1 | BR-F4.1, BR-F4.6 | `features/checkins/pages/CheckinPage.test.tsx › TC-F4.1.1-03b, TC-F4.1.1-04b: E1-E2 – hiển thị đúng câu lỗi ` |
| TC-F4.1.1-05a | AC-F4.1.1-05 | US-F4.1.1 | UC-F4.1 | BR-F4.1, BR-F4.6 | `CheckinApiIntegrationTest#searchInactiveMember` |
| TC-F4.1.1-05b | AC-F4.1.1-05 | US-F4.1.1 | UC-F4.1 | BR-F4.1, BR-F4.6 | `features/checkins/pages/CheckinPage.test.tsx › TC-F4.1.1-05b: E3 – hồ sơ ngừng hoạt động hiện cảnh báo đỏ v` |
| TC-F4.1.1-06a | AC-F4.1.1-06 | US-F4.1.1 | UC-F4.1 | BR-F4.6, BR-F4.1 | `CheckinApiIntegrationTest#onlyCounterStaff` |
| TC-F4.1.1-06b | AC-F4.1.1-06 | US-F4.1.1 | UC-F4.1 | BR-F4.6, BR-F4.1 | `CheckinApiIntegrationTest#staffWithoutBranchGetsSpecificForbiddenMessage` |
| TC-F4.1.1-06b | AC-F4.1.1-06 | US-F4.1.1 | UC-F4.1 | BR-F4.6, BR-F4.1 | `features/checkins/pages/CheckinPage.test.tsx › TC-F4.1.1-06b: S3 – route /checkins và menu Check-in (F4) ch` |
| TC-F4.2.1-01a | AC-F4.2.1-01 | US-F4.2.1 | UC-F4.2 | BR-F4.1, BR-F4.6, BR-F4.2, BR-F4.3, BR-F4.4, BR-F4.7, BR-F4.8 | `CheckinApiIntegrationTest#kb1Time` |
| TC-F4.2.1-01b | AC-F4.2.1-01 | US-F4.2.1 | UC-F4.2 | BR-F4.1, BR-F4.6, BR-F4.2, BR-F4.3, BR-F4.4, BR-F4.7, BR-F4.8 | `features/checkins/pages/CheckinPage.test.tsx › TC-F4.2.1-01b: KB1 – check-in thành công hiện thông báo xanh` |
| TC-F4.2.1-02a | AC-F4.2.1-02 | US-F4.2.1 | UC-F4.2 | BR-F4.3, BR-F4.1, BR-F4.2, BR-F4.4, BR-F4.6, BR-F4.7, BR-F4.8 | `CheckinApiIntegrationTest#checkinDateIsVietnamDate` |
| TC-F4.2.1-03a | AC-F4.2.1-03 | US-F4.2.1 | UC-F4.2 | BR-F4.3, BR-F4.1, BR-F4.2, BR-F4.4, BR-F4.6, BR-F4.7, BR-F4.8 | `CheckinApiIntegrationTest#kb2SessionFirst` |
| TC-F4.2.1-03b | AC-F4.2.1-03 | US-F4.2.1 | UC-F4.2 | BR-F4.3, BR-F4.1, BR-F4.2, BR-F4.4, BR-F4.6, BR-F4.7, BR-F4.8 | `CheckinApiIntegrationTest#kb3SessionSecond` |
| TC-F4.2.1-04a | AC-F4.2.1-04 | US-F4.2.1 | UC-F4.2 | BR-F4.2, BR-F4.1, BR-F4.3, BR-F4.4, BR-F4.6, BR-F4.7, BR-F4.8 | `CheckinApiIntegrationTest#kb5TimeBeatsSession` |
| TC-F4.2.1-05a | AC-F4.2.1-05 | US-F4.2.1 | UC-F4.2 | BR-F4.3, BR-F4.1, BR-F4.2, BR-F4.4, BR-F4.6, BR-F4.7, BR-F4.8 | `CheckinApiIntegrationTest#kb6LastSessionThenReturn` |
| TC-F4.2.1-06a | AC-F4.2.1-06 | US-F4.2.1 | UC-F4.2 | BR-F4.7, BR-F4.1, BR-F4.2, BR-F4.3, BR-F4.4, BR-F4.6, BR-F4.8 | `CheckinApiIntegrationTest#kb8PullUpcoming` |
| TC-F4.2.1-06b | AC-F4.2.1-06 | US-F4.2.1 | UC-F4.2 | BR-F4.7, BR-F4.1, BR-F4.2, BR-F4.3, BR-F4.4, BR-F4.6, BR-F4.8 | `CheckinApiIntegrationTest#br47NoPullWhenNotZeroOrAlreadyTomorrow` |
| TC-F4.2.1-07a | AC-F4.2.1-07 | US-F4.2.1 | UC-F4.2 | BR-F4.8, BR-F4.1, BR-F4.2, BR-F4.3, BR-F4.4, BR-F4.6, BR-F4.7 | `CheckinApiIntegrationTest#kb4PtOnlyNoSession` |
| TC-F4.2.1-07b | AC-F4.2.1-07 | US-F4.2.1 | UC-F4.2 | BR-F4.8, BR-F4.1, BR-F4.2, BR-F4.3, BR-F4.4, BR-F4.6, BR-F4.7 | `CheckinApiIntegrationTest#kb4bPtWithSessionToday` |
| TC-F4.2.1-07c | AC-F4.2.1-07 | US-F4.2.1 | UC-F4.2 | BR-F4.8, BR-F4.1, BR-F4.2, BR-F4.3, BR-F4.4, BR-F4.6, BR-F4.7 | `features/checkins/pages/CheckinPage.test.tsx › TC-F4.2.1-07c: E1-E5 – lỗi 422 hiển thị đúng nguyên văn câu ` |
| TC-F4.2.1-08a | AC-F4.2.1-08 | US-F4.2.1 | UC-F4.2 | BR-F4.8, BR-F4.1, BR-F4.2, BR-F4.3, BR-F4.4, BR-F4.6, BR-F4.7 | `CheckinApiIntegrationTest#br48PtSessionMustBeBookedTodayHere` |
| TC-F4.2.1-08b | AC-F4.2.1-08 | US-F4.2.1 | UC-F4.2 | BR-F4.8, BR-F4.1, BR-F4.2, BR-F4.3, BR-F4.4, BR-F4.6, BR-F4.7 | `CheckinApiIntegrationTest#br48UsesVietnamDay` |
| TC-F4.2.1-08c | AC-F4.2.1-08 | US-F4.2.1 | UC-F4.2 | BR-F4.8, BR-F4.1, BR-F4.2, BR-F4.3, BR-F4.4, BR-F4.6, BR-F4.7 | `CheckinApiIntegrationTest#br48TimeBeatsPt` |
| TC-F4.2.1-08d | AC-F4.2.1-08 | US-F4.2.1 | UC-F4.2 | BR-F4.8, BR-F4.1, BR-F4.2, BR-F4.3, BR-F4.4, BR-F4.6, BR-F4.7 | `CheckinApiIntegrationTest#br48OnlyTheSessionsOwnPtPackage` |
| TC-F4.2.1-09a | AC-F4.2.1-09 | US-F4.2.1 | UC-F4.2 | BR-F4.1, BR-F4.2, BR-F4.3, BR-F4.4, BR-F4.6, BR-F4.7, BR-F4.8 | `CheckinApiIntegrationTest#branchScope` |
| TC-F4.2.1-10a | AC-F4.2.1-10 | US-F4.2.1 | UC-F4.2 | BR-F4.1, BR-F4.2, BR-F4.3, BR-F4.4, BR-F4.6, BR-F4.7, BR-F4.8 | `CheckinApiIntegrationTest#e2NoActivePackage` |
| TC-F4.2.1-11a | AC-F4.2.1-11 | US-F4.2.1 | UC-F4.2 | BR-F4.1, BR-F4.2, BR-F4.3, BR-F4.4, BR-F4.6, BR-F4.7, BR-F4.8 | `CheckinApiIntegrationTest#e4NoSessionsLeft` |
| TC-F4.2.1-12a | AC-F4.2.1-12 | US-F4.2.1 | UC-F4.2 | BR-F4.1, BR-F4.2, BR-F4.3, BR-F4.4, BR-F4.6, BR-F4.7, BR-F4.8 | `CheckinApiIntegrationTest#e5Frozen` |
| TC-F4.2.1-13a | AC-F4.2.1-13 | US-F4.2.1 | UC-F4.2 | BR-F4.1, BR-F4.2, BR-F4.3, BR-F4.4, BR-F4.6, BR-F4.7, BR-F4.8 | `CheckinApiIntegrationTest#zeroSessionFallsBackToPtSession` |
| TC-F4.2.1-13b | AC-F4.2.1-13 | US-F4.2.1 | UC-F4.2 | BR-F4.1, BR-F4.2, BR-F4.3, BR-F4.4, BR-F4.6, BR-F4.7, BR-F4.8 | `CheckinApiIntegrationTest#frozenBeatsUsedUp` |
| TC-F4.2.1-14a | AC-F4.2.1-14 | US-F4.2.1 | UC-F4.2 | BR-F4.1, BR-F4.2, BR-F4.3, BR-F4.4, BR-F4.6, BR-F4.7, BR-F4.8 | `CheckinApiIntegrationTest#twoSessionPackagesDeductOncePerDay` |
| TC-F4.2.1-15a | AC-F4.2.1-15 | US-F4.2.1 | UC-F4.2 | BR-F4.1, BR-F4.2, BR-F4.3, BR-F4.4, BR-F4.6, BR-F4.7, BR-F4.8 | `CheckinApiIntegrationTest#e7InactiveAndScope` |
| TC-F4.2.1-16a | AC-F4.2.1-16 | US-F4.2.1 | UC-F4.2 | BR-F4.4, BR-F4.1, BR-F4.2, BR-F4.3, BR-F4.6, BR-F4.7, BR-F4.8 | `CheckinApiIntegrationTest#e1OpeningHoursBoundaries` |
| TC-F4.2.1-16b | AC-F4.2.1-16 | US-F4.2.1 | UC-F4.2 | BR-F4.4, BR-F4.1, BR-F4.2, BR-F4.3, BR-F4.6, BR-F4.7, BR-F4.8 | `CheckinApiIntegrationTest#e1OddOpeningHours` |
| TC-F4.2.1-17a | AC-F4.2.1-17 | US-F4.2.1 | UC-F4.2 | BR-F4.1, BR-F4.2, BR-F4.3, BR-F4.4, BR-F4.6, BR-F4.7, BR-F4.8 | `CheckinConcurrencyIntegrationTest#kb7SecondReceptionistGets409Immediately` |
| TC-F4.2.1-17b | AC-F4.2.1-17 | US-F4.2.1 | UC-F4.2 | BR-F4.1, BR-F4.2, BR-F4.3, BR-F4.4, BR-F4.6, BR-F4.7, BR-F4.8 | `CheckinConcurrencyIntegrationTest#e6UniqueIndexConflictThenRetry` |
| TC-F4.2.1-17c | AC-F4.2.1-17 | US-F4.2.1 | UC-F4.2 | BR-F4.1, BR-F4.2, BR-F4.3, BR-F4.4, BR-F4.6, BR-F4.7, BR-F4.8 | `features/checkins/pages/CheckinPage.test.tsx › TC-F4.2.1-17c: KB7 – lỗi 409 hiện nút Thử lại và bấm lại gọi` |
| TC-F4.2.1-18a | AC-F4.2.1-18 | US-F4.2.1 | UC-F4.2 | BR-F4.1, BR-F4.2, BR-F4.3, BR-F4.4, BR-F4.6, BR-F4.7, BR-F4.8 | `CheckinApiIntegrationTest#validation` |
| TC-F4.2.1-18b | AC-F4.2.1-18 | US-F4.2.1 | UC-F4.2 | BR-F4.1, BR-F4.2, BR-F4.3, BR-F4.4, BR-F4.6, BR-F4.7, BR-F4.8 | `CheckinConcurrencyIntegrationTest#ownerWithoutBranchIsDenied` |
| TC-F4.3.1-01a | AC-F4.3.1-01 | US-F4.3.1 | UC-F4.3 | BR-F4.1 | `CheckinApiIntegrationTest#arrivedAtWindowEdges` |
| TC-F4.3.1-02a | AC-F4.3.1-02 | US-F4.3.1 | UC-F4.3 | BR-F4.1 | `CheckinApiIntegrationTest#arrivedAtOutsideWindow` |
| TC-F4.3.1-03a | AC-F4.3.1-03 | US-F4.3.1 | UC-F4.3 | BR-F4.1 | `CheckinApiIntegrationTest#arrivedAtNeverTouchesMarkedBookings` |
| TC-F4.3.1-04a | AC-F4.3.1-04 | US-F4.3.1 | UC-F4.3 | BR-F4.1 | `CheckinApiIntegrationTest#arrivedAtKeepsFirstAndNeedsSuccess` |
| TC-F4.4.1-01a | AC-F4.4.1-01 | US-F4.4.1 | UC-F4.4 | BR-F6.1 | `CheckinCheckoutHistoryIntegrationTest#checkoutSuccessAndManagerAllowed` |
| TC-F4.4.1-01b | AC-F4.4.1-01 | US-F4.4.1 | UC-F4.4 | BR-F6.1 | `features/checkins/pages/CheckinPage.test.tsx › TC-F4.4.1-01b: KB1 – danh sách đang tập hôm nay gọi check-ou` |
| TC-F4.4.1-02a | AC-F4.4.1-02 | US-F4.4.1 | UC-F4.4 | BR-F6.1 | `CheckinCheckoutHistoryIntegrationTest#checkoutClosesOnlyTargetedOpenCheckin` |
| TC-F4.4.1-03a | AC-F4.4.1-03 | US-F4.4.1 | UC-F4.4 | BR-F6.1 | `CheckinCheckoutHistoryIntegrationTest#checkoutTwiceOtherBranchOrNotFoundIs404` |
| TC-F4.4.1-03b | AC-F4.4.1-03 | US-F4.4.1 | UC-F4.4 | BR-F6.1 | `features/checkins/pages/CheckinPage.test.tsx › TC-F4.4.1-03b: E1 (M3-L1) – check-out 404 vì lượt đã được ta` |
| TC-F4.4.1-04a | AC-F4.4.1-04 | US-F4.4.1 | UC-F4.4 | BR-F6.1 | `CheckinCheckoutConcurrencyIntegrationTest#twoReceptionistsCheckoutSameRowAtOnce` |
| TC-F4.4.1-04b | AC-F4.4.1-04 | US-F4.4.1 | UC-F4.4 | BR-F6.1 | `CheckinCheckoutConcurrencyIntegrationTest#rowLockPreventsOverwritingCheckout` |
| TC-F4.4.1-05a | AC-F4.4.1-05 | US-F4.4.1 | UC-F4.4 | BR-F6.1 | `CheckinCheckoutHistoryIntegrationTest#checkoutRoleAndValidation` |
| TC-F4.5.1-01a | AC-F4.5.1-01 | US-F4.5.1 | UC-F4.5 | BR-F4.3, BR-F4.6 | `CheckinCheckoutHistoryIntegrationTest#historyDefaultTodayVietnamDateBoundaries` |
| TC-F4.5.1-02a | AC-F4.5.1-02 | US-F4.5.1 | UC-F4.5 | BR-F4.3, BR-F4.6 | `CheckinCheckoutHistoryIntegrationTest#historyFieldsAndHasAvatar` |
| TC-F4.5.1-03a | AC-F4.5.1-03 | US-F4.5.1 | UC-F4.5 | BR-F4.3, BR-F4.6 | `CheckinCheckoutHistoryIntegrationTest#historyFilterByStatus` |
| TC-F4.5.1-03b | AC-F4.5.1-03 | US-F4.5.1 | UC-F4.5 | BR-F4.3, BR-F4.6 | `CheckinCheckoutHistoryIntegrationTest#historyFilterByMethodAndKeyword` |
| TC-F4.5.1-03c | AC-F4.5.1-03 | US-F4.5.1 | UC-F4.5 | BR-F4.3, BR-F4.6 | `CheckinCheckoutHistoryIntegrationTest#historyPagination` |
| TC-F4.5.1-03d | AC-F4.5.1-03 | US-F4.5.1 | UC-F4.5 | BR-F4.3, BR-F4.6 | `features/checkins/pages/CheckinPage.test.tsx › TC-F4.5.1-03d: KB1 – tab lịch sử lọc theo ngày, trạng thái, ` |
| TC-F4.5.1-04a | AC-F4.5.1-04 | US-F4.5.1 | UC-F4.5 | BR-F4.3, BR-F4.6 | `CheckinCheckoutHistoryIntegrationTest#historyBranchIsolationRoleAndValidation` |
| TC-F5.1.1-01a | AC-F5.1.1-01 | US-F5.1.1 | UC-F5.1 | BR-F5-01, BR-F5-02, BR-F5-07 | `InvoiceDocumentIntegrationTest#vietQrForPendingInvoiceUsesServerTotalAndEncodesParams` |
| TC-F5.1.1-01b | AC-F5.1.1-01 | US-F5.1.1 | UC-F5.1 | BR-F5-01, BR-F5-02, BR-F5-07 | `features/invoices/api/invoices.test.ts › TC-F5.1.1-01b: vietqr gọi GET /invoices/{id}/vietqr` |
| TC-F5.1.1-01c | AC-F5.1.1-01 | US-F5.1.1 | UC-F5.1 | BR-F5-01, BR-F5-02, BR-F5-07 | `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.1.1-01c: chọn chuyển khoản gọi VietQR, hiện ảnh QR và ` |
| TC-F5.1.1-01d | AC-F5.1.1-01 | US-F5.1.1 | UC-F5.1 | BR-F5-01, BR-F5-02, BR-F5-07 | `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.1.1-01d: ảnh QR lỗi vẫn giữ thông tin chuyển khoản và ` |
| TC-F5.1.1-01e | AC-F5.1.1-01 | US-F5.1.1 | UC-F5.1 | BR-F5-01, BR-F5-02, BR-F5-07 | `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.1.1-01e: phản hồi QR cũ không ghi đè yêu cầu tải QR mớ` |
| TC-F5.1.1-01f | AC-F5.1.1-01 | US-F5.1.1 | UC-F5.1 | BR-F5-01, BR-F5-02, BR-F5-07 | `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.1.1-01f: thiếu Clipboard API không được báo sao chép t` |
| TC-F5.1.1-01g | AC-F5.1.1-01 | US-F5.1.1 | UC-F5.1 | BR-F5-01, BR-F5-02, BR-F5-07 | `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.1.1-01g: tải lại hóa đơn khi tổng đổi sẽ ẩn QR cũ và c` |
| TC-F5.1.1-02a | AC-F5.1.1-02 | US-F5.1.1 | UC-F5.1 | BR-F5-01, BR-F5-02, BR-F5-07 | `InvoiceDocumentIntegrationTest#vietQrForNonPendingInvoiceIs422` |
| TC-F5.1.1-03a | AC-F5.1.1-03 | US-F5.1.1 | UC-F5.1 | BR-F5-01, BR-F5-02, BR-F5-07 | `InvoiceDocumentIntegrationTest#vietQrBranchBankConfigOverridesChainConfig` |
| TC-F5.1.1-03b | AC-F5.1.1-03 | US-F5.1.1 | UC-F5.1 | BR-F5-01, BR-F5-02, BR-F5-07 | `InvoiceDocumentIntegrationTest#vietQrFallsBackForEachMissingBranchKey` |
| TC-F5.1.1-04a | AC-F5.1.1-04 | US-F5.1.1 | UC-F5.1 | BR-F5-01, BR-F5-02, BR-F5-07 | `InvoiceDocumentIntegrationTest#vietQrSecurityAndScope` |
| TC-F5.1.1-05a | AC-F5.1.1-05 | US-F5.1.1 | UC-F5.1 | BR-F5-01, BR-F5-02, BR-F5-07 | `InvoiceDocumentIntegrationTest#vietQrSecurityAndScope` |
| TC-F5.1.1-06a | AC-F5.1.1-06 | US-F5.1.1 | UC-F5.1 | BR-F5-01, BR-F5-02, BR-F5-07 | `InvoiceDocumentIntegrationTest#vietQrMissingBankConfigIs422` |
| TC-F5.1.1-06b | AC-F5.1.1-06 | US-F5.1.1 | UC-F5.1 | BR-F5-01, BR-F5-02, BR-F5-07 | `InvoiceDocumentIntegrationTest#blankBranchBankConfigIs422` |
| TC-F5.1.1-06c | AC-F5.1.1-06 | US-F5.1.1 | UC-F5.1 | BR-F5-01, BR-F5-02, BR-F5-07 | `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.1.1-06c: lỗi 422 khi tải VietQR hiện đúng câu detail c` |
| TC-F5.1.1-07a | AC-F5.1.1-07 | US-F5.1.1 | UC-F5.1 | BR-F5-01, BR-F5-02, BR-F5-07 | `InvoiceDocumentIntegrationTest#walkInPaidInvoicePdfAndInvalidId` |
| TC-F5.1.1-07b | AC-F5.1.1-07 | US-F5.1.1 | UC-F5.1 | BR-F5-01, BR-F5-02, BR-F5-07 | `InvoiceDocumentIntegrationTest#invalidDocumentIdsReturnFieldErrors` |
| TC-F5.1.1-08a | AC-F5.1.1-08 | US-F5.1.1 | UC-F5.1 | BR-F5-07, BR-F5-01, BR-F5-02 | `InvoiceExpiryIntegrationTest#paymentAndVietQrRespectPortalDeadline` |
| TC-F5.1.1-08b | AC-F5.1.1-08 | US-F5.1.1 | UC-F5.1 | BR-F5-07, BR-F5-01, BR-F5-02 | `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.1.1-08b: hóa đơn portal quá hạn hiện lỗi VietQR và khô` |
| TC-F5.1.1-09a | AC-F5.1.1-09 | US-F5.1.1 | UC-F5.1 | BR-F5-01, BR-F5-02, BR-F5-07 | `InvoiceDocumentIntegrationTest#vietQrForZeroTotalInvoiceIs422` |
| TC-F5.2.1-01a | AC-F5.2.1-01 | US-F5.2.1 | UC-F5.2 | BR-F5-03, BR-F5-04, BR-F3-06, BR-F5-05, BR-F5-07, BR-F3-11, BR-F3-12 | `InvoicePaymentIntegrationTest#payActivatesWithDatesRecomputedAtPaymentTime` |
| TC-F5.2.1-01b | AC-F5.2.1-01 | US-F5.2.1 | UC-F5.2 | BR-F5-03, BR-F5-04, BR-F3-06, BR-F5-05, BR-F5-07, BR-F3-11, BR-F3-12 | `InvoicePaymentIntegrationTest#payPtWhileHoldingTimeActivatesPt` |
| TC-F5.2.1-01c | AC-F5.2.1-01 | US-F5.2.1 | UC-F5.2 | BR-F5-03, BR-F5-04, BR-F3-06, BR-F5-05, BR-F5-07, BR-F3-11, BR-F3-12 | `InvoicePaymentIntegrationTest#paysPortalInvoiceAtCounter` |
| TC-F5.2.1-01d | AC-F5.2.1-01 | US-F5.2.1 | UC-F5.2 | BR-F5-03, BR-F5-04, BR-F3-06, BR-F5-05, BR-F5-07, BR-F3-11, BR-F3-12 | `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.2.1-01d: xác nhận thu tiền mặt gửi method CASH và khôn` |
| TC-F5.2.1-01e | AC-F5.2.1-01 | US-F5.2.1 | UC-F5.2 | BR-F5-03, BR-F5-04, BR-F3-06, BR-F5-05, BR-F5-07, BR-F3-11, BR-F3-12 | `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.2.1-01e: hiển thị ACTIVE từ server sau thu tiền` |
| TC-F5.2.1-01f | AC-F5.2.1-01 | US-F5.2.1 | UC-F5.2 | BR-F5-03, BR-F5-04, BR-F3-06, BR-F5-05, BR-F5-07, BR-F3-11, BR-F3-12 | `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.2.1-01f: hóa đơn nguồn %s vẫn thu được tại quầy` |
| TC-F5.2.1-02a | AC-F5.2.1-02 | US-F5.2.1 | UC-F5.2 | BR-F5-04, BR-F3-11, BR-F5-03, BR-F5-05, BR-F5-07, BR-F3-06, BR-F3-12 | `InvoicePaymentIntegrationTest#payRenewalAfterActiveTimePackageIsUpcoming` |
| TC-F5.2.1-02b | AC-F5.2.1-02 | US-F5.2.1 | UC-F5.2 | BR-F5-04, BR-F3-11, BR-F5-03, BR-F5-05, BR-F5-07, BR-F3-06, BR-F3-12 | `InvoicePaymentIntegrationTest#payRenewalAfterFrozenPackageIsUpcoming` |
| TC-F5.2.1-02c | AC-F5.2.1-02 | US-F5.2.1 | UC-F5.2 | BR-F5-04, BR-F3-11, BR-F5-03, BR-F5-05, BR-F5-07, BR-F3-06, BR-F3-12 | `InvoicePaymentIntegrationTest#payRenewalAfterEmptySessionPackageStartsTomorrow` |
| TC-F5.2.1-02d | AC-F5.2.1-02 | US-F5.2.1 | UC-F5.2 | BR-F5-04, BR-F3-11, BR-F5-03, BR-F5-05, BR-F5-07, BR-F3-06, BR-F3-12 | `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.2.1-02d: hiển thị trạng thái UPCOMING và ngày hiệu lực` |
| TC-F5.2.1-03a | AC-F5.2.1-03 | US-F5.2.1 | UC-F5.2 | BR-F5-04, BR-F5-03, BR-F5-05, BR-F5-07, BR-F3-06, BR-F3-11, BR-F3-12 | `InvoicePaymentIntegrationTest#zeroTotalInvoiceActivatesWithZeroPaymentRow` |
| TC-F5.2.1-03b | AC-F5.2.1-03 | US-F5.2.1 | UC-F5.2 | BR-F5-04, BR-F5-03, BR-F5-05, BR-F5-07, BR-F3-06, BR-F3-11, BR-F3-12 | `PaymentAmountMigrationIntegrationTest#upgradesExistingPaymentsWithoutChangingHistory` |
| TC-F5.2.1-03c | AC-F5.2.1-03 | US-F5.2.1 | UC-F5.2 | BR-F5-04, BR-F5-03, BR-F5-05, BR-F5-07, BR-F3-06, BR-F3-11, BR-F3-12 | `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.2.1-03c: cho phép xác nhận hóa đơn 0 đồng và hiển thị ` |
| TC-F5.2.1-04a | AC-F5.2.1-04 | US-F5.2.1 | UC-F5.2 | BR-F5-03, BR-F5-04, BR-F5-05, BR-F5-07, BR-F3-06, BR-F3-11, BR-F3-12 | `InvoicePaymentIntegrationTest#branchManagerCanPay` |
| TC-F5.2.1-04b | AC-F5.2.1-04 | US-F5.2.1 | UC-F5.2 | BR-F5-03, BR-F5-04, BR-F5-05, BR-F5-07, BR-F3-06, BR-F3-11, BR-F3-12 | `InvoicePaymentIntegrationTest#otherRolesAreForbidden` |
| TC-F5.2.1-04c | AC-F5.2.1-04 | US-F5.2.1 | UC-F5.2 | BR-F5-03, BR-F5-04, BR-F5-05, BR-F5-07, BR-F3-06, BR-F3-11, BR-F3-12 | `InvoicePaymentIntegrationTest#noTokenIs401` |
| TC-F5.2.1-04d | AC-F5.2.1-04 | US-F5.2.1 | UC-F5.2 | BR-F5-03, BR-F5-04, BR-F5-05, BR-F5-07, BR-F3-06, BR-F3-11, BR-F3-12 | `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.2.1-04d: %s không thấy chức năng thu tiền hoặc VietQR` |
| TC-F5.2.1-05a | AC-F5.2.1-05 | US-F5.2.1 | UC-F5.2 | BR-F5-03, BR-F5-04, BR-F5-05, BR-F5-07, BR-F3-06, BR-F3-11, BR-F3-12 | `InvoicePaymentIntegrationTest#invalidMethodIs400` |
| TC-F5.2.1-05b | AC-F5.2.1-05 | US-F5.2.1 | UC-F5.2 | BR-F5-03, BR-F5-04, BR-F5-05, BR-F5-07, BR-F3-06, BR-F3-11, BR-F3-12 | `InvoicePaymentIntegrationTest#tooLongTransactionRefIs400` |
| TC-F5.2.1-05c | AC-F5.2.1-05 | US-F5.2.1 | UC-F5.2 | BR-F5-03, BR-F5-04, BR-F5-05, BR-F5-07, BR-F3-06, BR-F3-11, BR-F3-12 | `InvoicePaymentIntegrationTest#invalidPaymentIdIs400` |
| TC-F5.2.1-05d | AC-F5.2.1-05 | US-F5.2.1 | UC-F5.2 | BR-F5-03, BR-F5-04, BR-F5-05, BR-F5-07, BR-F3-06, BR-F3-11, BR-F3-12 | `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.2.1-05d: lỗi transactionRef 400 được hiển thị ngay dướ` |
| TC-F5.2.1-06a | AC-F5.2.1-06 | US-F5.2.1 | UC-F5.2 | BR-F5-03, BR-F5-04, BR-F5-05, BR-F5-07, BR-F3-06, BR-F3-11, BR-F3-12 | `InvoicePaymentIntegrationTest#unknownInvoiceIs404` |
| TC-F5.2.1-06b | AC-F5.2.1-06 | US-F5.2.1 | UC-F5.2 | BR-F5-03, BR-F5-04, BR-F5-05, BR-F5-07, BR-F3-06, BR-F3-11, BR-F3-12 | `InvoicePaymentIntegrationTest#otherBranchIs404` |
| TC-F5.2.1-07a | AC-F5.2.1-07 | US-F5.2.1 | UC-F5.2 | BR-F5-05, BR-F5-03, BR-F5-04, BR-F5-07, BR-F3-06, BR-F3-11, BR-F3-12 | `InvoicePaymentConcurrencyIntegrationTest#twoReceptionistsPayingSameInvoice` |
| TC-F5.2.1-07b | AC-F5.2.1-07 | US-F5.2.1 | UC-F5.2 | BR-F5-05, BR-F5-03, BR-F5-04, BR-F5-07, BR-F3-06, BR-F3-11, BR-F3-12 | `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.2.1-07b: lỗi 409 hiện đúng câu detail của API và tải l` |
| TC-F5.2.1-07c | AC-F5.2.1-07 | US-F5.2.1 | UC-F5.2 | BR-F5-05, BR-F5-03, BR-F5-04, BR-F5-07, BR-F3-06, BR-F3-11, BR-F3-12 | `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.2.1-07c: bấm xác nhận lặp khi đang gửi chỉ gọi pay một` |
| TC-F5.2.1-08a | AC-F5.2.1-08 | US-F5.2.1 | UC-F5.2 | BR-F5-03, BR-F5-04, BR-F5-05, BR-F5-07, BR-F3-06, BR-F3-11, BR-F3-12 | `InvoicePaymentIntegrationTest#payingTwiceIs422` |
| TC-F5.2.1-08b | AC-F5.2.1-08 | US-F5.2.1 | UC-F5.2 | BR-F5-03, BR-F5-04, BR-F5-05, BR-F5-07, BR-F3-06, BR-F3-11, BR-F3-12 | `InvoicePaymentIntegrationTest#payingCancelledInvoiceIs422` |
| TC-F5.2.1-08c | AC-F5.2.1-08 | US-F5.2.1 | UC-F5.2 | BR-F5-03, BR-F5-04, BR-F5-05, BR-F5-07, BR-F3-06, BR-F3-11, BR-F3-12 | `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.2.1-08c: lỗi 422 hiện đúng câu detail của API` |
| TC-F5.2.1-09a | AC-F5.2.1-09 | US-F5.2.1 | UC-F5.2 | BR-F5-04, BR-F3-11, BR-F5-03, BR-F5-05, BR-F5-07, BR-F3-06, BR-F3-12 | `InvoicePaymentConcurrencyIntegrationTest#twoRenewalsPaidAtOnceYieldOneUpcoming` |
| TC-F5.2.1-09b | AC-F5.2.1-09 | US-F5.2.1 | UC-F5.2 | BR-F5-04, BR-F3-11, BR-F5-03, BR-F5-05, BR-F5-07, BR-F3-06, BR-F3-12 | `InvoicePaymentIntegrationTest#upcomingSameTypeBlocksActivation` |
| TC-F5.2.1-09c | AC-F5.2.1-09 | US-F5.2.1 | UC-F5.2 | BR-F5-04, BR-F3-11, BR-F5-03, BR-F5-05, BR-F5-07, BR-F3-06, BR-F3-12 | `InvoicePaymentIntegrationTest#upcomingOfOtherTypeOrScopeDoesNotBlock` |
| TC-F5.2.1-09d | AC-F5.2.1-09 | US-F5.2.1 | UC-F5.2 | BR-F5-04, BR-F3-11, BR-F5-03, BR-F5-05, BR-F5-07, BR-F3-06, BR-F3-12 | `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.2.1-09d: 422 do có UPCOMING tải lại PENDING, không báo` |
| TC-F5.2.1-10a | AC-F5.2.1-10 | US-F5.2.1 | UC-F5.2 | BR-F5-01, BR-F5-03, BR-F5-04, BR-F5-05, BR-F5-07, BR-F3-06, BR-F3-11, BR-F3-12 | `InvoicePaymentIntegrationTest#ignoresClientSuppliedAmounts` |
| TC-F5.2.1-10b | AC-F5.2.1-10 | US-F5.2.1 | UC-F5.2 | BR-F5-01, BR-F5-03, BR-F5-04, BR-F5-05, BR-F5-07, BR-F3-06, BR-F3-11, BR-F3-12 | `features/invoices/api/invoices.test.ts › TC-F5.2.1-10b: pay gửi đúng method và không gửi số tiền lên ` |
| TC-F5.2.1-10c | AC-F5.2.1-10 | US-F5.2.1 | UC-F5.2 | BR-F5-01, BR-F5-03, BR-F5-04, BR-F5-05, BR-F5-07, BR-F3-06, BR-F3-11, BR-F3-12 | `features/invoices/api/invoices.test.ts › TC-F5.2.1-10c: loại bỏ giá trị tiền gửi thêm và chuẩn hóa mã` |
| TC-F5.2.1-11a | AC-F5.2.1-11 | US-F5.2.1 | UC-F5.2 | BR-F3-11, BR-F5-03, BR-F5-04, BR-F5-05, BR-F5-07, BR-F3-06, BR-F3-12 | `InvoicePaymentIntegrationTest#zeroSessionPtStillHeldSchedulesAfterOldEndDate` |
| TC-F5.2.1-12a | AC-F5.2.1-12 | US-F5.2.1 | UC-F5.2 | BR-F5-07, BR-F5-03, BR-F5-04, BR-F5-05, BR-F3-06, BR-F3-11, BR-F3-12 | `InvoiceExpiryIntegrationTest#paymentAndVietQrRespectPortalDeadline` |
| TC-F5.2.1-12b | AC-F5.2.1-12 | US-F5.2.1 | UC-F5.2 | BR-F5-07, BR-F5-03, BR-F5-04, BR-F5-05, BR-F3-06, BR-F3-11, BR-F3-12 | `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.2.1-12b: hóa đơn portal quá hạn hiện lỗi server và khô` |
| TC-F5.2.1-13a | AC-F5.2.1-13 | US-F5.2.1 | UC-F5.2 | BR-F5-03, BR-F5-04, BR-F5-05, BR-F5-07, BR-F3-06, BR-F3-11, BR-F3-12 | `InvoicePaymentIntegrationTest#inactiveMemberCannotPayPackage` |
| TC-F5.2.1-13b | AC-F5.2.1-13 | US-F5.2.1 | UC-F5.2 | BR-F5-03, BR-F5-04, BR-F5-05, BR-F5-07, BR-F3-06, BR-F3-11, BR-F3-12 | `InvoicePaymentIntegrationTest#deletedMemberCannotPayPackage` |
| TC-F5.2.1-13c | AC-F5.2.1-13 | US-F5.2.1 | UC-F5.2 | BR-F5-03, BR-F5-04, BR-F5-05, BR-F5-07, BR-F3-06, BR-F3-11, BR-F3-12 | `InvoicePaymentIntegrationTest#inactiveRecipientCannotPayTransferFee` |
| TC-F5.2.1-13d | AC-F5.2.1-13 | US-F5.2.1 | UC-F5.2 | BR-F5-03, BR-F5-04, BR-F5-05, BR-F5-07, BR-F3-06, BR-F3-11, BR-F3-12 | `InvoicePaymentIntegrationTest#deletedRecipientCannotPayTransferFee` |
| TC-F5.2.1-13e | AC-F5.2.1-13 | US-F5.2.1 | UC-F5.2 | BR-F5-03, BR-F5-04, BR-F5-05, BR-F5-07, BR-F3-06, BR-F3-11, BR-F3-12 | `InvoicePaymentIntegrationTest#activeRecipientCanPayTransferFee` |
| TC-F5.2.1-13f | AC-F5.2.1-13 | US-F5.2.1 | UC-F5.2 | BR-F5-03, BR-F5-04, BR-F5-05, BR-F5-07, BR-F3-06, BR-F3-11, BR-F3-12 | `InvoicePaymentIntegrationTest#walkInCustomerCanPay` |
| TC-F5.2.1-13g | AC-F5.2.1-13 | US-F5.2.1 | UC-F5.2 | BR-F5-03, BR-F5-04, BR-F5-05, BR-F5-07, BR-F3-06, BR-F3-11, BR-F3-12 | `InvoicePaymentConcurrencyIntegrationTest#payWaitsForMemberUpdateLockAndRejectsInactiveOrDeletedMember` |
| TC-F5.3.1-01a | AC-F5.3.1-01 | US-F5.3.1 | UC-F5.3 | BR-F5-06, BR-F5-07, BR-F5-08 | `InvoiceQueryIntegrationTest#receptionistListsOwnBranchNewestFirstWithPaging` |
| TC-F5.3.1-01b | AC-F5.3.1-01 | US-F5.3.1 | UC-F5.3 | BR-F5-06, BR-F5-07, BR-F5-08 | `InvoiceQueryIntegrationTest#staffCannotOverrideBranchFilter` |
| TC-F5.3.1-01c | AC-F5.3.1-01 | US-F5.3.1 | UC-F5.3 | BR-F5-06, BR-F5-07, BR-F5-08 | `features/invoices/pages/InvoicesPage.test.tsx › TC-F5.3.1-01c: %s không tải danh mục hoặc chọn chi nhánh khá` |
| TC-F5.3.1-02a | AC-F5.3.1-02 | US-F5.3.1 | UC-F5.3 | BR-F5-06, BR-F5-07, BR-F5-08 | `InvoiceQueryIntegrationTest#filterByStatusSourceAndKeyword` |
| TC-F5.3.1-02b | AC-F5.3.1-02 | US-F5.3.1 | UC-F5.3 | BR-F5-06, BR-F5-07, BR-F5-08 | `InvoiceQueryIntegrationTest#filterByVietnamDateRangeHalfOpen` |
| TC-F5.3.1-02c | AC-F5.3.1-02 | US-F5.3.1 | UC-F5.3 | BR-F5-06, BR-F5-07, BR-F5-08 | `features/invoices/pages/InvoicesPage.test.tsx › TC-F5.3.1-02c: lọc danh sách hóa đơn theo trạng thái, nguồn,` |
| TC-F5.3.1-02d | AC-F5.3.1-02 | US-F5.3.1 | UC-F5.3 | BR-F5-06, BR-F5-07, BR-F5-08 | `features/invoices/pages/InvoicesPage.test.tsx › TC-F5.3.1-02d: lỗi danh sách có thể tải lại và hiển thị trạn` |
| TC-F5.3.1-03a | AC-F5.3.1-03 | US-F5.3.1 | UC-F5.3 | BR-F5-06, BR-F5-07, BR-F5-08 | `InvoiceQueryIntegrationTest#walkInInvoiceWithNullMemberIsVisibleInListAndDetail` |
| TC-F5.3.1-03b | AC-F5.3.1-03 | US-F5.3.1 | UC-F5.3 | BR-F5-06, BR-F5-07, BR-F5-08 | `features/invoices/pages/InvoicesPage.test.tsx › TC-F5.3.1-03b: hiển thị hóa đơn khách lẻ và tiền định dạng V` |
| TC-F5.3.1-04a | AC-F5.3.1-04 | US-F5.3.1 | UC-F5.3 | BR-F5-06, BR-F5-07, BR-F5-08 | `InvoiceQueryIntegrationTest#superAdminListsAllBranchesAndFiltersByBranchId` |
| TC-F5.3.1-04b | AC-F5.3.1-04 | US-F5.3.1 | UC-F5.3 | BR-F5-06, BR-F5-07, BR-F5-08 | `InvoiceQueryIntegrationTest#ownerListsBranchOptionsIncludingInactiveBranches` |
| TC-F5.3.1-04c | AC-F5.3.1-04 | US-F5.3.1 | UC-F5.3 | BR-F5-06, BR-F5-07, BR-F5-08 | `features/invoices/api/invoices.test.ts › TC-F5.3.1-04c: danh mục chi nhánh dùng endpoint hóa đơn dành` |
| TC-F5.3.1-04d | AC-F5.3.1-04 | US-F5.3.1 | UC-F5.3 | BR-F5-06, BR-F5-07, BR-F5-08 | `features/invoices/pages/InvoicesPage.test.tsx › TC-F5.3.1-04d: Chủ chuỗi lọc chi nhánh bằng danh mục toàn ch` |
| TC-F5.3.1-04e | AC-F5.3.1-04 | US-F5.3.1 | UC-F5.3 | BR-F5-06, BR-F5-07, BR-F5-08 | `features/invoices/pages/InvoicesPage.test.tsx › TC-F5.3.1-04e: lỗi danh mục chi nhánh có thể thử lại, danh s` |
| TC-F5.3.1-05a | AC-F5.3.1-05 | US-F5.3.1 | UC-F5.3 | BR-F5-06, BR-F5-07, BR-F5-08 | `InvoiceQueryIntegrationTest#detailReturnsItemsAndPaymentsWithReceiverName` |
| TC-F5.3.1-05b | AC-F5.3.1-05 | US-F5.3.1 | UC-F5.3 | BR-F5-06, BR-F5-07, BR-F5-08 | `features/invoices/api/invoices.test.ts › TC-F5.3.1-05b: list và detail gọi đúng endpoint và tham số l` |
| TC-F5.3.1-05c | AC-F5.3.1-05 | US-F5.3.1 | UC-F5.3 | BR-F5-06, BR-F5-07, BR-F5-08 | `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.3.1-05c: đổi mã hóa đơn trong route phải tải dữ liệu m` |
| TC-F5.3.1-06a | AC-F5.3.1-06 | US-F5.3.1 | UC-F5.3 | BR-F5-06, BR-F5-08, BR-F5-07 | `InvoiceCancelIntegrationTest#cancelPendingInvoiceCancelsMembership` |
| TC-F5.3.1-06b | AC-F5.3.1-06 | US-F5.3.1 | UC-F5.3 | BR-F5-06, BR-F5-08, BR-F5-07 | `InvoiceCancelIntegrationTest#cancelledInvoiceNoLongerBlocksSale` |
| TC-F5.3.1-06c | AC-F5.3.1-06 | US-F5.3.1 | UC-F5.3 | BR-F5-06, BR-F5-08, BR-F5-07 | `InvoiceCancelIntegrationTest#managerAndOwnerCanCancel` |
| TC-F5.3.1-06d | AC-F5.3.1-06 | US-F5.3.1 | UC-F5.3 | BR-F5-06, BR-F5-08, BR-F5-07 | `features/invoices/api/invoices.test.ts › TC-F5.3.1-06d: cancel gọi PUT /invoices/{id}/cancel` |
| TC-F5.3.1-06e | AC-F5.3.1-06 | US-F5.3.1 | UC-F5.3 | BR-F5-06, BR-F5-08, BR-F5-07 | `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.3.1-06e: hủy hóa đơn PENDING thành công và cập nhật tr` |
| TC-F5.3.1-07a | AC-F5.3.1-07 | US-F5.3.1 | UC-F5.3 | BR-F5-06, BR-F5-07, BR-F5-08 | `InvoiceCancelIntegrationTest#cancelPaidInvoiceIs422` |
| TC-F5.3.1-07b | AC-F5.3.1-07 | US-F5.3.1 | UC-F5.3 | BR-F5-06, BR-F5-07, BR-F5-08 | `InvoiceCancelIntegrationTest#cancelTwiceIs422` |
| TC-F5.3.1-07c | AC-F5.3.1-07 | US-F5.3.1 | UC-F5.3 | BR-F5-06, BR-F5-07, BR-F5-08 | `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.3.1-07c: hủy gặp %s phải tải lại trạng thái mới` |
| TC-F5.3.1-08a | AC-F5.3.1-08 | US-F5.3.1 | UC-F5.3 | BR-F5-06, BR-F5-07, BR-F5-08 | `InvoiceCancelIntegrationTest#unknownInvoiceIs404` |
| TC-F5.3.1-08b | AC-F5.3.1-08 | US-F5.3.1 | UC-F5.3 | BR-F5-06, BR-F5-07, BR-F5-08 | `InvoiceCancelIntegrationTest#otherBranchIs404` |
| TC-F5.3.1-08c | AC-F5.3.1-08 | US-F5.3.1 | UC-F5.3 | BR-F5-06, BR-F5-07, BR-F5-08 | `InvoiceCancelIntegrationTest#otherRolesAreForbidden` |
| TC-F5.3.1-08d | AC-F5.3.1-08 | US-F5.3.1 | UC-F5.3 | BR-F5-06, BR-F5-07, BR-F5-08 | `InvoiceQueryIntegrationTest#detailOfOtherBranchOrUnknownIs404` |
| TC-F5.3.1-08e | AC-F5.3.1-08 | US-F5.3.1 | UC-F5.3 | BR-F5-06, BR-F5-07, BR-F5-08 | `InvoiceQueryIntegrationTest#trainerAndMemberAreForbidden` |
| TC-F5.3.1-08f | AC-F5.3.1-08 | US-F5.3.1 | UC-F5.3 | BR-F5-06, BR-F5-07, BR-F5-08 | `InvoiceQueryIntegrationTest#unauthenticatedRequestsAre401` |
| TC-F5.3.1-08g | AC-F5.3.1-08 | US-F5.3.1 | UC-F5.3 | BR-F5-06, BR-F5-07, BR-F5-08 | `InvoiceQueryIntegrationTest#nonOwnerCannotReadBranchOptions` |
| TC-F5.3.1-08h | AC-F5.3.1-08 | US-F5.3.1 | UC-F5.3 | BR-F5-06, BR-F5-07, BR-F5-08 | `InvoiceQueryIntegrationTest#anonymousCannotReadBranchOptions` |
| TC-F5.3.1-08i | AC-F5.3.1-08 | US-F5.3.1 | UC-F5.3 | BR-F5-06, BR-F5-07, BR-F5-08 | `layouts/staff-menu.test.ts › TC-F5.3.1-08i: menu Thanh toán bật đúng vai trò theo quyền r` |
| TC-F5.3.1-08j | AC-F5.3.1-08 | US-F5.3.1 | UC-F5.3 | BR-F5-06, BR-F5-07, BR-F5-08 | `routes/route-access.test.ts › TC-F5.3.1-08j: %s mở được danh sách và chi tiết hóa đơn` |
| TC-F5.3.1-08k | AC-F5.3.1-08 | US-F5.3.1 | UC-F5.3 | BR-F5-06, BR-F5-07, BR-F5-08 | `routes/route-access.test.ts › TC-F5.3.1-08k: %s không mở được trang hóa đơn của nhân viên` |
| TC-F5.3.1-09a | AC-F5.3.1-09 | US-F5.3.1 | UC-F5.3 | BR-F5-06, BR-F5-07, BR-F5-08 | `InvoiceQueryIntegrationTest#invalidQueryParamsAndIdReturn400` |
| TC-F5.3.1-09b | AC-F5.3.1-09 | US-F5.3.1 | UC-F5.3 | BR-F5-06, BR-F5-07, BR-F5-08 | `InvoiceCancelIntegrationTest#invalidCancelIdIs400` |
| TC-F5.3.1-09c | AC-F5.3.1-09 | US-F5.3.1 | UC-F5.3 | BR-F5-06, BR-F5-07, BR-F5-08 | `features/invoices/pages/InvoicesPage.test.tsx › TC-F5.3.1-09c: khoảng ngày ngược báo lỗi và không gửi bộ lọc` |
| TC-F5.3.1-09d | AC-F5.3.1-09 | US-F5.3.1 | UC-F5.3 | BR-F5-06, BR-F5-07, BR-F5-08 | `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.3.1-09d: mã route không hợp lệ %s không gọi API` |
| TC-F5.3.1-09e | AC-F5.3.1-09 | US-F5.3.1 | UC-F5.3 | BR-F5-06, BR-F5-07, BR-F5-08 | `InvoiceQueryIntegrationTest#keywordLengthBoundary100And101` |
| TC-F5.3.1-10a | AC-F5.3.1-10 | US-F5.3.1 | UC-F5.3 | BR-F5-06, BR-F5-07, BR-F5-08 | `InvoiceQueryIntegrationTest#staffWithoutActiveBranchIs403` |
| TC-F5.4.1-01a | AC-F5.4.1-01 | US-F5.4.1 | UC-F5.4 | BR-F5-09, BR-F5-10 | `InvoiceDocumentIntegrationTest#pdfForPaidAndRefundedInvoiceIsReadableWithVietnameseText` |
| TC-F5.4.1-01b | AC-F5.4.1-01 | US-F5.4.1 | UC-F5.4 | BR-F5-09, BR-F5-10 | `features/invoices/api/invoices.test.ts › TC-F5.4.1-01b: pdf gọi GET /invoices/{id}/pdf với responseTy` |
| TC-F5.4.1-01c | AC-F5.4.1-01 | US-F5.4.1 | UC-F5.4 | BR-F5-09, BR-F5-10 | `features/invoices/api/invoices.test.ts › TC-F5.4.1-01c: lỗi PDF không phải JSON vẫn giữ được lỗi HTTP` |
| TC-F5.4.1-01d | AC-F5.4.1-01 | US-F5.4.1 | UC-F5.4 | BR-F5-09, BR-F5-10 | `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.4.1-01d: hóa đơn PAID và REFUNDED tải PDF bằng Blob, m` |
| TC-F5.4.1-01e | AC-F5.4.1-01 | US-F5.4.1 | UC-F5.4 | BR-F5-09, BR-F5-10 | `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.4.1-01e: mở được tab PDF thì không tải file lần nữa; b` |
| TC-F5.4.1-01f | AC-F5.4.1-01 | US-F5.4.1 | UC-F5.4 | BR-F5-09, BR-F5-10 | `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.4.1-01f: rời trang khi PDF đang tải không tạo URL hoặc` |
| TC-F5.4.1-02a | AC-F5.4.1-02 | US-F5.4.1 | UC-F5.4 | BR-F5-09, BR-F5-10 | `InvoiceDocumentIntegrationTest#pdfUsesSnapshotPriceAndDescriptionFromInvoiceItems` |
| TC-F5.4.1-03a | AC-F5.4.1-03 | US-F5.4.1 | UC-F5.4 | BR-F5-09, BR-F5-10 | `InvoiceDocumentIntegrationTest#pdfForPendingOrCancelledInvoiceIs422` |
| TC-F5.4.1-03b | AC-F5.4.1-03 | US-F5.4.1 | UC-F5.4 | BR-F5-09, BR-F5-10 | `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.4.1-03b: hóa đơn PENDING không hiển thị nút In / tải P` |
| TC-F5.4.1-04a | AC-F5.4.1-04 | US-F5.4.1 | UC-F5.4 | BR-F5-09, BR-F5-10 | `InvoiceDocumentIntegrationTest#pdfSecurityOwnershipAndScope` |
| TC-F5.4.1-04b | AC-F5.4.1-04 | US-F5.4.1 | UC-F5.4 | BR-F5-09, BR-F5-10 | `features/invoices/api/invoices.test.ts › TC-F5.4.1-04b: giữ status và detail của lỗi PDF Blob %s` |
| TC-F5.4.1-04c | AC-F5.4.1-04 | US-F5.4.1 | UC-F5.4 | BR-F5-09, BR-F5-10 | `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.4.1-04c: PDF 404 dạng Blob phải hiện detail server tha` |
| TC-F5.4.1-04d | AC-F5.4.1-04 | US-F5.4.1 | UC-F5.4 | BR-F5-09, BR-F5-10 | `features/invoices/pages/MemberInvoicePdfPage.test.tsx › TC-F5.4.1-04d: gọi API PDF trực tiếp, không cần quyền API ch` |
| TC-F5.4.1-04e | AC-F5.4.1-04 | US-F5.4.1 | UC-F5.4 | BR-F5-09, BR-F5-10 | `features/invoices/pages/MemberInvoicePdfPage.test.tsx › TC-F5.4.1-04e: hiển thị lỗi API %s, không tạo PDF từ dữ liệu` |
| TC-F5.4.1-04f | AC-F5.4.1-04 | US-F5.4.1 | UC-F5.4 | BR-F5-09, BR-F5-10 | `routes/route-access.test.ts › TC-F5.4.1-04f: chỉ MEMBER mở điểm vào PDF hội viên` |
| TC-F5.4.1-05a | AC-F5.4.1-05 | US-F5.4.1 | UC-F5.4 | BR-F5-09, BR-F5-10 | `InvoiceDocumentIntegrationTest#pdfSecurityOwnershipAndScope` |
| TC-F5.4.1-05b | AC-F5.4.1-05 | US-F5.4.1 | UC-F5.4 | BR-F5-09, BR-F5-10 | `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.4.1-05b: Chủ chuỗi không thấy nút PDF dù hóa đơn PAID` |
| TC-F5.4.1-06a | AC-F5.4.1-06 | US-F5.4.1 | UC-F5.4 | BR-F5-09, BR-F5-10 | `InvoiceDocumentIntegrationTest#walkInPaidInvoicePdfAndInvalidId` |
| TC-F5.4.1-07a | AC-F5.4.1-07 | US-F5.4.1 | UC-F5.4 | BR-F5-09, BR-F5-10 | `InvoiceDocumentIntegrationTest#walkInPaidInvoicePdfAndInvalidId` |
| TC-F5.4.1-07b | AC-F5.4.1-07 | US-F5.4.1 | UC-F5.4 | BR-F5-09, BR-F5-10 | `InvoiceDocumentIntegrationTest#invalidDocumentIdsReturnFieldErrors` |
| TC-F5.4.1-07c | AC-F5.4.1-07 | US-F5.4.1 | UC-F5.4 | BR-F5-09, BR-F5-10 | `features/invoices/pages/MemberInvoicePdfPage.test.tsx › TC-F5.4.1-07c: ID %s bị chặn trước khi gọi tải PDF` |
| TC-F5.5.1-01a | AC-F5.5.1-01 | US-F5.5.1 | UC-F5.5 | BR-F5-11, BR-F5-12, BR-F5-13, BR-F5-14 | `RefundIntegrationTest#refundSucceeds` |
| TC-F5.5.1-01b | AC-F5.5.1-01 | US-F5.5.1 | UC-F5.5 | BR-F5-11, BR-F5-12, BR-F5-13, BR-F5-14 | `RefundIntegrationTest#refundUpcomingRenewal` |
| TC-F5.5.1-01c | AC-F5.5.1-01 | US-F5.5.1 | UC-F5.5 | BR-F5-11, BR-F5-12, BR-F5-13, BR-F5-14 | `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.5.1-01c: quản lý chi nhánh hoàn tiền hai bước thành cô` |
| TC-F5.5.1-01d | AC-F5.5.1-01 | US-F5.5.1 | UC-F5.5 | BR-F5-11, BR-F5-12, BR-F5-13, BR-F5-14 | `features/invoices/api/invoices.test.ts › TC-F5.5.1-01d: refund gửi POST /invoices/{id}/refund với ref` |
| TC-F5.5.1-01e | AC-F5.5.1-01 | US-F5.5.1 | UC-F5.5 | BR-F5-11, BR-F5-12, BR-F5-13, BR-F5-14 | `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.5.1-01e: tải lại trang hóa đơn đã hoàn vẫn hiện tên ng` |
| TC-F5.5.1-02a | AC-F5.5.1-02 | US-F5.5.1 | UC-F5.5 | BR-F5-13, BR-F5-11, BR-F5-12, BR-F5-14 | `RefundIntegrationTest#refundKeepsFollowingUpcomingUntouched` |
| TC-F5.5.1-03a | AC-F5.5.1-03 | US-F5.5.1 | UC-F5.5 | BR-F5-11, BR-F5-12, BR-F5-13, BR-F5-14 | `RefundIntegrationTest#receptionistIsForbidden` |
| TC-F5.5.1-03b | AC-F5.5.1-03 | US-F5.5.1 | UC-F5.5 | BR-F5-11, BR-F5-12, BR-F5-13, BR-F5-14 | `RefundIntegrationTest#otherRolesAreForbidden` |
| TC-F5.5.1-03c | AC-F5.5.1-03 | US-F5.5.1 | UC-F5.5 | BR-F5-11, BR-F5-12, BR-F5-13, BR-F5-14 | `RefundIntegrationTest#forbiddenComesBeforeValidation` |
| TC-F5.5.1-03d | AC-F5.5.1-03 | US-F5.5.1 | UC-F5.5 | BR-F5-11, BR-F5-12, BR-F5-13, BR-F5-14 | `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.5.1-03d: nút Hoàn tiền chỉ hiện cho BRANCH_MANAGER với` |
| TC-F5.5.1-04a | AC-F5.5.1-04 | US-F5.5.1 | UC-F5.5 | BR-F5-11, BR-F5-12, BR-F5-13, BR-F5-14 | `RefundIntegrationTest#missingReasonIs400` |
| TC-F5.5.1-04b | AC-F5.5.1-04 | US-F5.5.1 | UC-F5.5 | BR-F5-11, BR-F5-12, BR-F5-13, BR-F5-14 | `RefundIntegrationTest#noBodyOrTooLongReasonIs400` |
| TC-F5.5.1-04c | AC-F5.5.1-04 | US-F5.5.1 | UC-F5.5 | BR-F5-11, BR-F5-12, BR-F5-13, BR-F5-14 | `RefundIntegrationTest#reasonLengthCountedAfterStrip` |
| TC-F5.5.1-04d | AC-F5.5.1-04 | US-F5.5.1 | UC-F5.5 | BR-F5-11, BR-F5-12, BR-F5-13, BR-F5-14 | `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.5.1-04d: để trống lý do hoàn tiền không gửi API và hiệ` |
| TC-F5.5.1-04e | AC-F5.5.1-04 | US-F5.5.1 | UC-F5.5 | BR-F5-11, BR-F5-12, BR-F5-13, BR-F5-14 | `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.5.1-04e: lỗi 400 từ API hiện đúng câu errors.refundRea` |
| TC-F5.5.1-05a | AC-F5.5.1-05 | US-F5.5.1 | UC-F5.5 | BR-F5-11, BR-F5-12, BR-F5-13, BR-F5-14 | `RefundIntegrationTest#anonymousIs401` |
| TC-F5.5.1-05b | AC-F5.5.1-05 | US-F5.5.1 | UC-F5.5 | BR-F5-11, BR-F5-12, BR-F5-13, BR-F5-14 | `RefundIntegrationTest#unknownInvoiceIs404` |
| TC-F5.5.1-05c | AC-F5.5.1-05 | US-F5.5.1 | UC-F5.5 | BR-F5-11, BR-F5-12, BR-F5-13, BR-F5-14 | `RefundIntegrationTest#otherBranchManagerIs404` |
| TC-F5.5.1-05d | AC-F5.5.1-05 | US-F5.5.1 | UC-F5.5 | BR-F5-11, BR-F5-12, BR-F5-13, BR-F5-14 | `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.5.1-05d: lỗi 403 và 404 khi hoàn tiền hiện đúng câu de` |
| TC-F5.5.1-06a | AC-F5.5.1-06 | US-F5.5.1 | UC-F5.5 | BR-F5-12, BR-F5-11, BR-F5-13, BR-F5-14 | `RefundConcurrencyIntegrationTest#twoManagersRefundingSameInvoice` |
| TC-F5.5.1-06b | AC-F5.5.1-06 | US-F5.5.1 | UC-F5.5 | BR-F5-12, BR-F5-11, BR-F5-13, BR-F5-14 | `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.5.1-06b: lỗi 409 và 422 hóa đơn không PAID hiện đúng c` |
| TC-F5.5.1-07a | AC-F5.5.1-07 | US-F5.5.1 | UC-F5.5 | BR-F5-11, BR-F5-12, BR-F5-13, BR-F5-14 | `RefundIntegrationTest#pendingInvoiceIs422` |
| TC-F5.5.1-07b | AC-F5.5.1-07 | US-F5.5.1 | UC-F5.5 | BR-F5-11, BR-F5-12, BR-F5-13, BR-F5-14 | `RefundIntegrationTest#cancelledInvoiceIs422` |
| TC-F5.5.1-07c | AC-F5.5.1-07 | US-F5.5.1 | UC-F5.5 | BR-F5-11, BR-F5-12, BR-F5-13, BR-F5-14 | `RefundIntegrationTest#refundTwiceIs422` |
| TC-F5.5.1-08a | AC-F5.5.1-08 | US-F5.5.1 | UC-F5.5 | BR-F5-14, BR-F5-11, BR-F5-12, BR-F5-13 | `RefundIntegrationTest#frozenMembershipIs422` |
| TC-F5.5.1-08b | AC-F5.5.1-08 | US-F5.5.1 | UC-F5.5 | BR-F5-14, BR-F5-11, BR-F5-12, BR-F5-13 | `RefundConcurrencyIntegrationTest#membershipExpiredByJobBetweenCheckAndCancel` |
| TC-F5.5.1-09a | AC-F5.5.1-09 | US-F5.5.1 | UC-F5.5 | BR-F5-14, BR-F5-11, BR-F5-12, BR-F5-13 | `RefundIntegrationTest#checkedInMembershipIs422` |
| TC-F5.5.1-09b | AC-F5.5.1-09 | US-F5.5.1 | UC-F5.5 | BR-F5-14, BR-F5-11, BR-F5-12, BR-F5-13 | `RefundIntegrationTest#ptMembershipUsedForCheckinIs422` |
| TC-F5.5.1-10a | AC-F5.5.1-10 | US-F5.5.1 | UC-F5.5 | BR-F5-14, BR-F5-11, BR-F5-12, BR-F5-13 | `RefundIntegrationTest#bookedPtSessionIs422` |
| TC-F5.5.1-10b | AC-F5.5.1-10 | US-F5.5.1 | UC-F5.5 | BR-F5-14, BR-F5-11, BR-F5-12, BR-F5-13 | `RefundIntegrationTest#cancelledPtSessionStillCounts` |
| TC-F5.5.1-11a | AC-F5.5.1-11 | US-F5.5.1 | UC-F5.5 | BR-F5-14, BR-F5-11, BR-F5-12, BR-F5-13 | `RefundIntegrationTest#upcomingClassBookingIs422` |
| TC-F5.5.1-11b | AC-F5.5.1-11 | US-F5.5.1 | UC-F5.5 | BR-F5-14, BR-F5-11, BR-F5-12, BR-F5-13 | `RefundIntegrationTest#inProgressClassBookingIs422` |
| TC-F5.5.1-11c | AC-F5.5.1-11 | US-F5.5.1 | UC-F5.5 | BR-F5-14, BR-F5-11, BR-F5-12, BR-F5-13 | `RefundIntegrationTest#pastOrCancelledBookingDoesNotBlock` |
| TC-F5.5.1-11d | AC-F5.5.1-11 | US-F5.5.1 | UC-F5.5 | BR-F5-14, BR-F5-11, BR-F5-12, BR-F5-13 | `RefundIntegrationTest#classBookingDoesNotBlockPtRefund` |
| TC-F5.5.1-11e | AC-F5.5.1-11 | US-F5.5.1 | UC-F5.5 | BR-F5-14, BR-F5-11, BR-F5-12, BR-F5-13 | `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F5.5.1-11e: lỗi 422 gói đã dùng và còn chỗ đặt lớp hiện đ` |
| TC-F5.5.1-12a | AC-F5.5.1-12 | US-F5.5.1 | UC-F5.5 | BR-F5-14, BR-F5-11, BR-F5-12, BR-F5-13 | `RefundIntegrationTest#otherMembershipUsageDoesNotBlock` |
| TC-F6.1.1-01a | AC-F6.1.1-01 | US-F6.1.1 | UC-F6.1 | BR-F6.1, BR-F6.4 | `DashboardApiIntegrationTest#currentlyInGymAndVietnamDateBoundary` |
| TC-F6.1.1-01b | AC-F6.1.1-01 | US-F6.1.1 | UC-F6.1 | BR-F6.1, BR-F6.4 | `DashboardApiIntegrationTest#singleMemberTwoOpenCheckinsCountsAsOneCurrentlyInGym` |
| TC-F6.1.1-01c | AC-F6.1.1-01 | US-F6.1.1 | UC-F6.1 | BR-F6.1, BR-F6.4 | `DashboardApiIntegrationTest#twoDistinctMembersWithOpenCheckinsCountAsTwo` |
| TC-F6.1.1-01d | AC-F6.1.1-01 | US-F6.1.1 | UC-F6.1 | BR-F6.1, BR-F6.4 | `DashboardApiIntegrationTest#checkedOutVisitsAreExcludedFromCurrentlyInGym` |
| TC-F6.1.1-01e | AC-F6.1.1-01 | US-F6.1.1 | UC-F6.1 | BR-F6.1, BR-F6.4 | `features/dashboard/pages/DashboardPage.test.tsx › TC-F6.1.1-01e: tự tải lại âm thầm mỗi 30 giây không làm nháy` |
| TC-F6.1.1-02a | AC-F6.1.1-02 | US-F6.1.1 | UC-F6.1 | BR-F6.1, BR-F6.4 | `DashboardApiIntegrationTest#branchScopeForOwnerAndStaff` |
| TC-F6.1.1-02b | AC-F6.1.1-02 | US-F6.1.1 | UC-F6.1 | BR-F6.1, BR-F6.4 | `features/dashboard/pages/DashboardPage.test.tsx › TC-F6.1.1-02b, TC-F18.4.1-02b: KB2 – chủ chuỗi dùng ô chọn c` |
| TC-F6.1.1-02c | AC-F6.1.1-02 | US-F6.1.1 | UC-F6.1 | BR-F6.1, BR-F6.4 | `features/dashboard/pages/DashboardPage.test.tsx › TC-F6.1.1-02c: E1 – lỗi một API khi chưa có số liệu thì ẩn c` |
| TC-F6.1.1-03a | AC-F6.1.1-03 | US-F6.1.1 | UC-F6.1 | BR-F6.1, BR-F6.4 | `DashboardApiIntegrationTest#branchScopeForOwnerAndStaff` |
| TC-F6.1.1-03b | AC-F6.1.1-03 | US-F6.1.1 | UC-F6.1 | BR-F6.1, BR-F6.4 | `features/dashboard/pages/DashboardPage.test.tsx › TC-F6.1.1-03b: KB1 – lễ tân mở dashboard không thấy ô chọn c` |
| TC-F6.1.1-04a | AC-F6.1.1-04 | US-F6.1.1 | UC-F6.1 | BR-F6.1, BR-F6.4 | `DashboardApiIntegrationTest#roleAccessAndValidation` |
| TC-F6.1.1-04b | AC-F6.1.1-04 | US-F6.1.1 | UC-F6.1 | BR-F6.1, BR-F6.4 | `features/dashboard/pages/DashboardPage.test.tsx › TC-F6.1.1-04b: S3 – route /dashboard và menu Dashboard (F6) ` |
| TC-F6.1.1-05a | AC-F6.1.1-05 | US-F6.1.1 | UC-F6.1 | BR-F6.1, BR-F6.4 | `DashboardApiIntegrationTest#branchesEndpointForOwnerOnlyIncludesInactive` |
| TC-F6.2.1-01a | AC-F6.2.1-01 | US-F6.2.1 | UC-F6.2 | BR-F6.4 | `DashboardApiIntegrationTest#hourlyCheckinsDefaultHoursZeroFillAndSumMatchesTotal` |
| TC-F6.2.1-01b | AC-F6.2.1-01 | US-F6.2.1 | UC-F6.2 | BR-F6.4 | `features/dashboard/pages/DashboardPage.test.tsx › TC-F6.2.1-01b: KB1 – biểu đồ cột theo giờ bằng div/CSS hiển ` |
| TC-F6.2.1-02a | AC-F6.2.1-02 | US-F6.2.1 | UC-F6.2 | BR-F6.4 | `DashboardApiIntegrationTest#hourlyCheckinsEarlyOpeningTimeAndVd13` |
| TC-F6.3.1-01a | AC-F6.3.1-01 | US-F6.3.1 | UC-F6.3 | BR-F6.2, BR-F6.3, BR-F6.4 | `DashboardApiIntegrationTest#todayRevenueIncludesWalkInAndExcludesInvalidStatusesAndOtherDays` |
| TC-F6.3.1-02a | AC-F6.3.1-02 | US-F6.3.1 | UC-F6.3 | BR-F6.2, BR-F6.3, BR-F6.4 | `features/dashboard/pages/DashboardPage.test.tsx › TC-F6.3.1-02a: doanh thu bằng 0 hiển thị dấu — cho tỷ lệ tiề` |
| TC-F6.4.1-01a | AC-F6.4.1-01 | US-F6.4.1 | UC-F6.4 | BR-F6.5 | `DashboardApiIntegrationTest#expiringMembershipsDateWindowAndConfigThreshold` |
| TC-F6.4.1-02a | AC-F6.4.1-02 | US-F6.4.1 | UC-F6.4 | BR-F6.5 | `DashboardApiIntegrationTest#expiringMembershipsDateWindowAndConfigThreshold` |
| TC-F6.4.1-03a | AC-F6.4.1-03 | US-F6.4.1 | UC-F6.4 | BR-F6.5 | `DashboardApiIntegrationTest#expiringMembershipsExcludesUpcomingAndScopesChainPackagesToHomeBranch` |
| TC-F6.4.1-04a | AC-F6.4.1-04 | US-F6.4.1 | UC-F6.4 | BR-F6.5 | `DashboardApiIntegrationTest#expiringMembershipsExcludesUpcomingAndScopesChainPackagesToHomeBranch` |
| TC-F6.4.1-05a | AC-F6.4.1-05 | US-F6.4.1 | UC-F6.4 | BR-F6.5 | `DashboardApiIntegrationTest#expiringMembershipsOrderingReasonLimitAndAvatar` |
| TC-F6.4.1-06a | AC-F6.4.1-06 | US-F6.4.1 | UC-F6.4 | BR-F6.5 | `features/dashboard/pages/DashboardPage.test.tsx › TC-F6.4.1-06a: KB1 – bảng gói sắp hết hiển thị đúng lý do, s` |
| TC-F6.4.1-06b | AC-F6.4.1-06 | US-F6.4.1 | UC-F6.4 | BR-F6.5 | `features/dashboard/pages/DashboardPage.test.tsx › TC-F6.5.1-02b, TC-F6.4.1-06b: E1 – check-out nhanh lỗi hiện ` |
| TC-F6.4.1-06c | AC-F6.4.1-06 | US-F6.4.1 | UC-F6.4 | BR-F6.5 | `features/packages/pages/SellPackagePage.test.tsx › TC-F6.4.1-06c: đọc prefillMember từ route state kể cả khi hộ` |
| TC-F6.4.1-07a | AC-F6.4.1-07 | US-F6.4.1 | UC-F6.4 | BR-F6.5 | `features/dashboard/pages/DashboardPage.test.tsx › TC-F6.4.1-07a: khi số gói sắp hết hạn lớn hơn 10 thì hiện nú` |
| TC-F6.4.1-08a | AC-F6.4.1-08 | US-F6.4.1 | UC-F6.4 | BR-F6.5 | `DashboardApiIntegrationTest#excludesInactiveMembersFromExpiringListAndCount` |
| TC-F6.5.1-01a | AC-F6.5.1-01 | US-F6.5.1 | UC-F6.5 | BR-F6.1, BR-F6.4 | `DashboardApiIntegrationTest#latestCheckinsTopTenWithHasAvatarAndNoAvatarUrl` |
| TC-F6.5.1-01b | AC-F6.5.1-01 | US-F6.5.1 | UC-F6.5 | BR-F6.1, BR-F6.4 | `features/dashboard/pages/DashboardPage.test.tsx › TC-F6.5.1-01b, TC-F6.5.1-02a: KB1 – bảng lượt check-in mới n` |
| TC-F6.5.1-02a | AC-F6.5.1-02 | US-F6.5.1 | UC-F6.5 | BR-F6.1, BR-F6.4 | `features/dashboard/pages/DashboardPage.test.tsx › TC-F6.5.1-01b, TC-F6.5.1-02a: KB1 – bảng lượt check-in mới n` |
| TC-F6.5.1-02b | AC-F6.5.1-02 | US-F6.5.1 | UC-F6.5 | BR-F6.1, BR-F6.4 | `features/dashboard/pages/DashboardPage.test.tsx › TC-F6.5.1-02b, TC-F6.4.1-06b: E1 – check-out nhanh lỗi hiện ` |
| TC-F6.5.1-02c | AC-F6.5.1-02 | US-F6.5.1 | UC-F6.5 | BR-F6.1, BR-F6.4 | `features/dashboard/pages/DashboardPage.test.tsx › TC-F6.5.1-02c: giữ nút Check-out khóa tới khi bảng tải lại x` |
| TC-F7.1.1-01a | AC-F7.1.1-01 | US-F7.1.1 | UC-F7.1 | BR-F7.2, BR-F7.1, BR-F7.9 | `MemberPortalQueryIntegrationTest#membershipsReturnsAllOwnMembershipsWithDetails` |
| TC-F7.1.1-01b | AC-F7.1.1-01 | US-F7.1.1 | UC-F7.1 | BR-F7.2, BR-F7.1, BR-F7.9 | `features/member-portal/api/member-portal.test.ts › TC-F7.1.1-01b, TC-F7.1.1-02b: listMemberships gọi GET /me/me` |
| TC-F7.1.1-01c | AC-F7.1.1-01 | US-F7.1.1 | UC-F7.1 | BR-F7.2, BR-F7.1, BR-F7.9 | `features/member-portal/pages/MemberPortalPage.test.tsx › TC-F7.1.1-01c: hiển thị nhãn trạng thái tiếng Việt, số buổi ` |
| TC-F7.1.1-02a | AC-F7.1.1-02 | US-F7.1.1 | UC-F7.1 | BR-F7.1, BR-F7.2, BR-F7.9 | `MemberPortalQueryIntegrationTest#membershipsNeverLeaksOtherMembersData` |
| TC-F7.1.1-02b | AC-F7.1.1-02 | US-F7.1.1 | UC-F7.1 | BR-F7.1, BR-F7.2, BR-F7.9 | `features/member-portal/api/member-portal.test.ts › TC-F7.1.1-01b, TC-F7.1.1-02b: listMemberships gọi GET /me/me` |
| TC-F7.1.1-03a | AC-F7.1.1-03 | US-F7.1.1 | UC-F7.1 | BR-F7.1, BR-F7.2, BR-F7.9 | `MemberPortalQueryIntegrationTest#membershipsEmptyWhenMemberHasNone` |
| TC-F7.1.1-03b | AC-F7.1.1-03 | US-F7.1.1 | UC-F7.1 | BR-F7.1, BR-F7.2, BR-F7.9 | `features/member-portal/pages/MemberPortalPage.test.tsx › TC-F7.1.1-03b: chưa có gói tập hiện đúng câu "Bạn chưa có gó` |
| TC-F7.1.1-04a | AC-F7.1.1-04 | US-F7.1.1 | UC-F7.1 | BR-F7.9, BR-F7.1, BR-F7.2 | `features/member-portal/pages/MemberPortalPage.test.tsx › TC-F7.1.1-04a, TC-F7.5.1-03b: gói Đã hủy không có nút Gia hạ` |
| TC-F7.1.1-05a | AC-F7.1.1-05 | US-F7.1.1 | UC-F7.1 | BR-F7.1, BR-F7.2, BR-F7.9 | `MemberPortalQueryIntegrationTest#membershipsForbiddenForNonMemberRoles` |
| TC-F7.1.1-05b | AC-F7.1.1-05 | US-F7.1.1 | UC-F7.1 | BR-F7.1, BR-F7.2, BR-F7.9 | `MemberPortalQueryIntegrationTest#membershipsForbiddenWithoutProfileAndUnauthorizedWithoutToken` |
| TC-F7.2.1-01a | AC-F7.2.1-01 | US-F7.2.1 | UC-F7.2 | BR-F7.1 | `MemberPortalQueryIntegrationTest#checkinsPaginatedNewestFirstWithBranchAndTimes` |
| TC-F7.2.1-01b | AC-F7.2.1-01 | US-F7.2.1 | UC-F7.2 | BR-F7.1 | `features/member-portal/api/member-portal.test.ts › TC-F7.2.1-01b, TC-F7.2.1-03b: listCheckins gọi GET /me/check` |
| TC-F7.2.1-01c | AC-F7.2.1-01 | US-F7.2.1 | UC-F7.2 | BR-F7.1 | `features/member-portal/pages/MemberPortalPage.test.tsx › TC-F7.2.1-01c: tab Lịch sử check-in hiển thị giờ Việt Nam và` |
| TC-F7.2.1-02a | AC-F7.2.1-02 | US-F7.2.1 | UC-F7.2 | BR-F7.1 | `MemberPortalQueryIntegrationTest#checkinsEmptyWhenMemberHasNone` |
| TC-F7.2.1-02b | AC-F7.2.1-02 | US-F7.2.1 | UC-F7.2 | BR-F7.1 | `features/member-portal/pages/MemberPortalPage.test.tsx › TC-F7.2.1-02b: chưa có lượt check-in nào hiện đúng câu "Chưa` |
| TC-F7.2.1-03a | AC-F7.2.1-03 | US-F7.2.1 | UC-F7.2 | BR-F7.1 | `MemberPortalQueryIntegrationTest#checkinsNeverLeaksOtherMembersData` |
| TC-F7.2.1-03b | AC-F7.2.1-03 | US-F7.2.1 | UC-F7.2 | BR-F7.1 | `features/member-portal/api/member-portal.test.ts › TC-F7.2.1-01b, TC-F7.2.1-03b: listCheckins gọi GET /me/check` |
| TC-F7.2.1-04a | AC-F7.2.1-04 | US-F7.2.1 | UC-F7.2 | BR-F7.1 | `MemberPortalQueryIntegrationTest#checkinsInvalidPagingReturns400` |
| TC-F7.2.1-05a | AC-F7.2.1-05 | US-F7.2.1 | UC-F7.2 | BR-F7.1 | `MemberPortalQueryIntegrationTest#checkinsRespondWithinTwoSecondsAtNf1Scale` |
| TC-F7.2.1-06a | AC-F7.2.1-06 | US-F7.2.1 | UC-F7.2 | BR-F7.1 | `MemberPortalQueryIntegrationTest#checkinsForbiddenAndUnauthorized` |
| TC-F7.3.1-01a | AC-F7.3.1-01 | US-F7.3.1 | UC-F7.3 | BR-F7.3, BR-F7.1, BR-F7.4 | `MemberPortalQueryIntegrationTest#invoicesPaginatedNewestFirstWithExpiresAtOnlyForPendingPortal` |
| TC-F7.3.1-01b | AC-F7.3.1-01 | US-F7.3.1 | UC-F7.3 | BR-F7.3, BR-F7.1, BR-F7.4 | `features/member-portal/api/member-portal.test.ts › TC-F7.3.1-01b, TC-F7.3.1-03b: listInvoices gọi GET /me/invoi` |
| TC-F7.3.1-01c | AC-F7.3.1-01 | US-F7.3.1 | UC-F7.3 | BR-F7.3, BR-F7.1, BR-F7.4 | `features/member-portal/pages/MemberPortalPage.test.tsx › TC-F7.3.1-01c, TC-F7.3.1-02c: tab Hóa đơn hiện hạn tự hủy ch` |
| TC-F7.3.1-02a | AC-F7.3.1-02 | US-F7.3.1 | UC-F7.3 | BR-F7.4, BR-F7.1, BR-F7.3 | `MemberPortalQueryIntegrationTest#invoicesPaginatedNewestFirstWithExpiresAtOnlyForPendingPortal` |
| TC-F7.3.1-02b | AC-F7.3.1-02 | US-F7.3.1 | UC-F7.3 | BR-F7.4, BR-F7.1, BR-F7.3 | `MemberPortalQueryIntegrationTest#invoicesExpiresAtUsesBranchConfigAndNullForPaidPortal` |
| TC-F7.3.1-02c | AC-F7.3.1-02 | US-F7.3.1 | UC-F7.3 | BR-F7.4, BR-F7.1, BR-F7.3 | `features/member-portal/pages/MemberPortalPage.test.tsx › TC-F7.3.1-01c, TC-F7.3.1-02c: tab Hóa đơn hiện hạn tự hủy ch` |
| TC-F7.3.1-03a | AC-F7.3.1-03 | US-F7.3.1 | UC-F7.3 | BR-F7.1, BR-F7.3, BR-F7.4 | `MemberPortalQueryIntegrationTest#invoicesNeverLeaksOtherMembersOrWalkInInvoices` |
| TC-F7.3.1-03b | AC-F7.3.1-03 | US-F7.3.1 | UC-F7.3 | BR-F7.1, BR-F7.3, BR-F7.4 | `features/member-portal/api/member-portal.test.ts › TC-F7.3.1-01b, TC-F7.3.1-03b: listInvoices gọi GET /me/invoi` |
| TC-F7.3.1-04a | AC-F7.3.1-04 | US-F7.3.1 | UC-F7.3 | BR-F7.1, BR-F7.3, BR-F7.4 | `MemberPortalQueryIntegrationTest#invoicesEmptyWhenMemberHasNone` |
| TC-F7.3.1-04b | AC-F7.3.1-04 | US-F7.3.1 | UC-F7.3 | BR-F7.1, BR-F7.3, BR-F7.4 | `features/member-portal/pages/MemberPortalPage.test.tsx › TC-F7.3.1-04b: chưa có hóa đơn nào hiện đúng câu "Bạn chưa c` |
| TC-F7.3.1-05a | AC-F7.3.1-05 | US-F7.3.1 | UC-F7.3 | BR-F7.1, BR-F7.3, BR-F7.4 | `MemberPortalQueryIntegrationTest#invoicesInvalidPagingReturns400` |
| TC-F7.3.1-06a | AC-F7.3.1-06 | US-F7.3.1 | UC-F7.3 | BR-F7.1, BR-F7.3, BR-F7.4 | `MemberPortalQueryIntegrationTest#invoicesForbiddenAndUnauthorized` |
| TC-F7.4.1-01a | AC-F7.4.1-01 | US-F7.4.1 | UC-F7.4 | BR-F7.5, BR-F7.6, BR-F7.7 | `PortalPurchaseIntegrationTest#purchaseCreatesPortalInvoice` |
| TC-F7.4.1-01b | AC-F7.4.1-01 | US-F7.4.1 | UC-F7.4 | BR-F7.5, BR-F7.6, BR-F7.7 | `features/member-portal/api/member-portal.test.ts › TC-F7.4.1-01b: requestPurchase chỉ gửi packageId lên POST /m` |
| TC-F7.4.1-01c | AC-F7.4.1-01 | US-F7.4.1 | UC-F7.4 | BR-F7.5, BR-F7.6, BR-F7.7 | `features/member-portal/api/member-portal.test.ts › TC-F7.4.1-01c, TC-F7.4.1-09b: listPublicPackages gọi GET /me` |
| TC-F7.4.1-01d | AC-F7.4.1-01 | US-F7.4.1 | UC-F7.4 | BR-F7.5, BR-F7.6, BR-F7.7 | `features/member-portal/pages/MemberPortalPage.test.tsx › TC-F7.4.1-01d: tab Mua gói tải bảng giá công khai, bấm Mua g` |
| TC-F7.4.1-02a | AC-F7.4.1-02 | US-F7.4.1 | UC-F7.4 | BR-F7.6, BR-F7.7, BR-F7.5 | `PortalPurchaseIntegrationTest#membershipActivatesOnlyWhenReceptionPays` |
| TC-F7.4.1-03a | AC-F7.4.1-03 | US-F7.4.1 | UC-F7.4 | BR-F7.5, BR-F7.6, BR-F7.7 | `PendingInvoiceExpiryIntegrationTest#cancelsPortalInvoiceExactlyAtTtl` |
| TC-F7.4.1-03b | AC-F7.4.1-03 | US-F7.4.1 | UC-F7.4 | BR-F7.5, BR-F7.6, BR-F7.7 | `PendingInvoiceExpiryIntegrationTest#runningTwiceChangesNothingMore` |
| TC-F7.4.1-03c | AC-F7.4.1-03 | US-F7.4.1 | UC-F7.4 | BR-F7.5, BR-F7.6, BR-F7.7 | `PendingInvoiceExpiryIntegrationTest#paidPortalInvoiceIsUntouched` |
| TC-F7.4.1-03d | AC-F7.4.1-03 | US-F7.4.1 | UC-F7.4 | BR-F7.5, BR-F7.6, BR-F7.7 | `PendingInvoiceExpiryIntegrationTest#canBuyAgainAfterAutoCancel` |
| TC-F7.4.1-03e | AC-F7.4.1-03 | US-F7.4.1 | UC-F7.4 | BR-F7.5, BR-F7.6, BR-F7.7 | `PendingInvoiceExpiryIntegrationTest#brokenInvoiceDoesNotBlockOthers` |
| TC-F7.4.1-03f | AC-F7.4.1-03 | US-F7.4.1 | UC-F7.4 | BR-F7.5, BR-F7.6, BR-F7.7 | `PendingInvoiceExpiryIntegrationTest#expiredOwnInvoiceIsCancelledOnNewRequest` |
| TC-F7.4.1-03g | AC-F7.4.1-03 | US-F7.4.1 | UC-F7.4 | BR-F7.5, BR-F7.6, BR-F7.7 | `PendingInvoiceExpiryIntegrationTest#notYetExpiredOwnInvoiceStillBlocks` |
| TC-F7.4.1-04a | AC-F7.4.1-04 | US-F7.4.1 | UC-F7.4 | BR-F7.5, BR-F7.6, BR-F7.7 | `PortalPurchaseIntegrationTest#expiresAtUsesBranchTtl` |
| TC-F7.4.1-04b | AC-F7.4.1-04 | US-F7.4.1 | UC-F7.4 | BR-F7.5, BR-F7.6, BR-F7.7 | `PendingInvoiceExpiryIntegrationTest#ttlIsReadPerBranch` |
| TC-F7.4.1-05a | AC-F7.4.1-05 | US-F7.4.1 | UC-F7.4 | BR-F7.5, BR-F7.6, BR-F7.7 | `PortalPurchaseIntegrationTest#duplicatePendingForSamePackageIs422` |
| TC-F7.4.1-05b | AC-F7.4.1-05 | US-F7.4.1 | UC-F7.4 | BR-F7.5, BR-F7.6, BR-F7.7 | `PortalPurchaseIntegrationTest#counterPendingForSamePackageIs422` |
| TC-F7.4.1-05c | AC-F7.4.1-05 | US-F7.4.1 | UC-F7.4 | BR-F7.5, BR-F7.6, BR-F7.7 | `PortalPurchaseIntegrationTest#otherPackageOfSameTypePendingIs422` |
| TC-F7.4.1-05d | AC-F7.4.1-05 | US-F7.4.1 | UC-F7.4 | BR-F7.5, BR-F7.6, BR-F7.7 | `PortalPurchaseIntegrationTest#upcomingOfSameTypeIs422` |
| TC-F7.4.1-05e | AC-F7.4.1-05 | US-F7.4.1 | UC-F7.4 | BR-F7.5, BR-F7.6, BR-F7.7 | `PortalPurchaseIntegrationTest#inactiveMemberWithPendingIs422` |
| TC-F7.4.1-05f | AC-F7.4.1-05 | US-F7.4.1 | UC-F7.4 | BR-F7.5, BR-F7.6, BR-F7.7 | `features/member-portal/pages/MemberPortalPage.test.tsx › TC-F7.4.1-05f, TC-F7.4.1-07e: mua gói lỗi 409 và 422 hiện ng` |
| TC-F7.4.1-06a | AC-F7.4.1-06 | US-F7.4.1 | UC-F7.4 | BR-F7.5, BR-F7.6, BR-F7.7 | `PortalPurchaseConcurrencyIntegrationTest#twoPurchasesAtOnceCreateExactlyOne` |
| TC-F7.4.1-07a | AC-F7.4.1-07 | US-F7.4.1 | UC-F7.4 | BR-F7.5, BR-F7.6, BR-F7.7 | `PortalPurchaseIntegrationTest#unknownPackageIs404` |
| TC-F7.4.1-07b | AC-F7.4.1-07 | US-F7.4.1 | UC-F7.4 | BR-F7.5, BR-F7.6, BR-F7.7 | `PortalPurchaseIntegrationTest#inactivePackageIs422` |
| TC-F7.4.1-07c | AC-F7.4.1-07 | US-F7.4.1 | UC-F7.4 | BR-F7.5, BR-F7.6, BR-F7.7 | `PortalPurchaseIntegrationTest#packageOfOtherBranchIs422` |
| TC-F7.4.1-07d | AC-F7.4.1-07 | US-F7.4.1 | UC-F7.4 | BR-F7.5, BR-F7.6, BR-F7.7 | `PortalPurchaseIntegrationTest#inactiveMemberIs422` |
| TC-F7.4.1-07e | AC-F7.4.1-07 | US-F7.4.1 | UC-F7.4 | BR-F7.5, BR-F7.6, BR-F7.7 | `features/member-portal/pages/MemberPortalPage.test.tsx › TC-F7.4.1-05f, TC-F7.4.1-07e: mua gói lỗi 409 và 422 hiện ng` |
| TC-F7.4.1-08a | AC-F7.4.1-08 | US-F7.4.1 | UC-F7.4 | BR-F7.5, BR-F7.6, BR-F7.7 | `PortalPurchaseIntegrationTest#invalidPurchaseBodyIs400` |
| TC-F7.4.1-08b | AC-F7.4.1-08 | US-F7.4.1 | UC-F7.4 | BR-F7.5, BR-F7.6, BR-F7.7 | `PortalPurchaseIntegrationTest#nonMemberIs403` |
| TC-F7.4.1-08c | AC-F7.4.1-08 | US-F7.4.1 | UC-F7.4 | BR-F7.5, BR-F7.6, BR-F7.7 | `PortalPurchaseIntegrationTest#memberWithoutProfileIs403` |
| TC-F7.4.1-09a | AC-F7.4.1-09 | US-F7.4.1 | UC-F7.4 | BR-F7.1, BR-F18-09, BR-F7.5, BR-F7.6, BR-F7.7 | `PortalPurchaseIntegrationTest#memberPackagesFilteredByHomeBranchAndChainWide` |
| TC-F7.4.1-09b | AC-F7.4.1-09 | US-F7.4.1 | UC-F7.4 | BR-F7.1, BR-F18-09, BR-F7.5, BR-F7.6, BR-F7.7 | `features/member-portal/api/member-portal.test.ts › TC-F7.4.1-01c, TC-F7.4.1-09b: listPublicPackages gọi GET /me` |
| TC-F7.4.1-10a | AC-F7.4.1-10 | US-F7.4.1 | UC-F7.4 | BR-F18-03, BR-F7.5, BR-F7.6, BR-F7.7 | `PortalPurchaseIntegrationTest#inactiveHomeBranchBlocksPurchaseAndRenewal` |
| TC-F7.5.1-01a | AC-F7.5.1-01 | US-F7.5.1 | UC-F7.5 | BR-F7.8, BR-F7.5, BR-F7.9 | `PortalPurchaseIntegrationTest#renewCreatesNewPendingMembership` |
| TC-F7.5.1-01b | AC-F7.5.1-01 | US-F7.5.1 | UC-F7.5 | BR-F7.8, BR-F7.5, BR-F7.9 | `features/member-portal/api/member-portal.test.ts › TC-F7.5.1-01b: requestRenewal chỉ gửi membershipId lên POST ` |
| TC-F7.5.1-01c | AC-F7.5.1-01 | US-F7.5.1 | UC-F7.5 | BR-F7.8, BR-F7.5, BR-F7.9 | `features/member-portal/pages/MemberPortalPage.test.tsx › TC-F7.5.1-01c, TC-F7.5.1-02b: bấm Gia hạn gọi renewal-reques` |
| TC-F7.5.1-02a | AC-F7.5.1-02 | US-F7.5.1 | UC-F7.5 | BR-F7.9, BR-F7.5, BR-F7.8 | `PortalPurchaseIntegrationTest#renewCancelledMembershipIs422` |
| TC-F7.5.1-02b | AC-F7.5.1-02 | US-F7.5.1 | UC-F7.5 | BR-F7.9, BR-F7.5, BR-F7.8 | `features/member-portal/pages/MemberPortalPage.test.tsx › TC-F7.5.1-01c, TC-F7.5.1-02b: bấm Gia hạn gọi renewal-reques` |
| TC-F7.5.1-03a | AC-F7.5.1-03 | US-F7.5.1 | UC-F7.5 | BR-F7.9, BR-F7.5, BR-F7.8 | `PortalPurchaseIntegrationTest#renewCancelledMembershipIs422` |
| TC-F7.5.1-03b | AC-F7.5.1-03 | US-F7.5.1 | UC-F7.5 | BR-F7.9, BR-F7.5, BR-F7.8 | `features/member-portal/pages/MemberPortalPage.test.tsx › TC-F7.1.1-04a, TC-F7.5.1-03b: gói Đã hủy không có nút Gia hạ` |
| TC-F7.5.1-04a | AC-F7.5.1-04 | US-F7.5.1 | UC-F7.5 | BR-F7.5, BR-F7.8, BR-F7.9 | `PortalPurchaseIntegrationTest#renewOthersMembershipIs404` |
| TC-F7.5.1-04b | AC-F7.5.1-04 | US-F7.5.1 | UC-F7.5 | BR-F7.5, BR-F7.8, BR-F7.9 | `PortalPurchaseIntegrationTest#renewUnknownMembershipIs404` |
| TC-F7.5.1-05a | AC-F7.5.1-05 | US-F7.5.1 | UC-F7.5 | BR-F7.8, BR-F7.5, BR-F7.9 | `PortalPurchaseIntegrationTest#renewInactivePackageIs422` |
| TC-F7.5.1-05b | AC-F7.5.1-05 | US-F7.5.1 | UC-F7.5 | BR-F7.8, BR-F7.5, BR-F7.9 | `features/member-portal/pages/MemberPortalPage.test.tsx › TC-F7.5.1-05b, TC-F7.5.1-06b: gia hạn lỗi 409 và 422 hiện ng` |
| TC-F7.5.1-06a | AC-F7.5.1-06 | US-F7.5.1 | UC-F7.5 | BR-F7.8, BR-F7.5, BR-F7.9 | `PortalPurchaseIntegrationTest#renewTwiceIs422` |
| TC-F7.5.1-06b | AC-F7.5.1-06 | US-F7.5.1 | UC-F7.5 | BR-F7.8, BR-F7.5, BR-F7.9 | `features/member-portal/pages/MemberPortalPage.test.tsx › TC-F7.5.1-05b, TC-F7.5.1-06b: gia hạn lỗi 409 và 422 hiện ng` |
| TC-F7.5.1-07a | AC-F7.5.1-07 | US-F7.5.1 | UC-F7.5 | BR-F7.5, BR-F7.8, BR-F7.9 | `PortalPurchaseConcurrencyIntegrationTest#twoRenewalsAtOnceCreateExactlyOne` |
| TC-F7.5.1-08a | AC-F7.5.1-08 | US-F7.5.1 | UC-F7.5 | BR-F7.5, BR-F7.8, BR-F7.9 | `PendingInvoiceExpiryIntegrationTest#expiredRenewalCancelsOnlyNewMembership` |
| TC-F7.5.1-09a | AC-F7.5.1-09 | US-F7.5.1 | UC-F7.5 | BR-F7.5, BR-F7.8, BR-F7.9 | `PortalPurchaseIntegrationTest#invalidRenewBodyIs400` |
| TC-F8.0.1-01a | AC-F8.0.1-01 | US-F8.0.1 | UC-F8.0 | BR-F8.0-01, BR-F8.0-02 | `ClassApiIntegrationTest#publicCalendarShowsOnlyPublicInformationWithVietnameseDates` |
| TC-F8.0.1-01b | AC-F8.0.1-01 | US-F8.0.1 | UC-F8.0 | BR-F8.0-01, BR-F8.0-02 | `features/classes/ClassCalendarPages.test.tsx › TC-F8.0.1-01b, TC-F8.0.1-04b: khách xem giờ Việt Nam và đăng` |
| TC-F8.0.1-02a | AC-F8.0.1-02 | US-F8.0.1 | UC-F8.0 | BR-F8.0-01, BR-F8.0-02 | `ClassApiIntegrationTest#publicCalendarShowsOnlyPublicInformationWithVietnameseDates` |
| TC-F8.0.1-02b | AC-F8.0.1-02 | US-F8.0.1 | UC-F8.0 | BR-F8.0-01, BR-F8.0-02 | `features/classes/ClassCalendarPages.test.tsx › TC-F8.0.1-02b, TC-F8.0.1-03b: lịch rỗng và bộ lọc từ chối kh` |
| TC-F8.0.1-03a | AC-F8.0.1-03 | US-F8.0.1 | UC-F8.0 | BR-F8.0-01, BR-F8.0-02 | `ClassApiIntegrationTest#publicCalendarShowsOnlyPublicInformationWithVietnameseDates` |
| TC-F8.0.1-03b | AC-F8.0.1-03 | US-F8.0.1 | UC-F8.0 | BR-F8.0-01, BR-F8.0-02 | `features/classes/ClassCalendarPages.test.tsx › TC-F8.0.1-02b, TC-F8.0.1-03b: lịch rỗng và bộ lọc từ chối kh` |
| TC-F8.0.1-04a | AC-F8.0.1-04 | US-F8.0.1 | UC-F8.0 | BR-F8.0-01, BR-F8.0-02 | `ClassApiIntegrationTest#publicCalendarShowsOnlyPublicInformationWithVietnameseDates` |
| TC-F8.0.1-04b | AC-F8.0.1-04 | US-F8.0.1 | UC-F8.0 | BR-F8.0-01, BR-F8.0-02 | `features/classes/ClassCalendarPages.test.tsx › TC-F8.0.1-01b, TC-F8.0.1-04b: khách xem giờ Việt Nam và đăng` |
| TC-F8.1.1-01a | AC-F8.1.1-01 | US-F8.1.1 | UC-F8.1 | BR-F8.1-01, BR-F8.1-02, BR-F8.1-03, BR-F8-01, BR-F8.3-02, BR-F8.1-04 | `ClassApiIntegrationTest#apiAuthorizationValidationAndPersistence` |
| TC-F8.1.1-01b | AC-F8.1.1-01 | US-F8.1.1 | UC-F8.1 | BR-F8.1-01, BR-F8.1-02, BR-F8.1-03, BR-F8-01, BR-F8.3-02, BR-F8.1-04 | `ClassApiIntegrationTest#receptionistIsRecordedWhenBookingForMember` |
| TC-F8.1.1-01c | AC-F8.1.1-01 | US-F8.1.1 | UC-F8.1 | BR-F8.1-01, BR-F8.1-02, BR-F8.1-03, BR-F8-01, BR-F8.3-02, BR-F8.1-04 | `ClassApiIntegrationTest#memberCalendarReturnsOwnBookingAndAvailability` |
| TC-F8.1.1-01d | AC-F8.1.1-01 | US-F8.1.1 | UC-F8.1 | BR-F8.1-01, BR-F8.1-02, BR-F8.1-03, BR-F8-01, BR-F8.3-02, BR-F8.1-04 | `features/classes/ClassCalendarPages.test.tsx › TC-F8.1.1-01d, TC-F8.1.1-03d: đặt đúng hội viên, làm mới sĩ ` |
| TC-F8.1.1-01e | AC-F8.1.1-01 | US-F8.1.1 | UC-F8.1 | BR-F8.1-01, BR-F8.1-02, BR-F8.1-03, BR-F8-01, BR-F8.3-02, BR-F8.1-04 | `features/classes/pages/ReceptionClassBookingPage.test.tsx › TC-F8.1.1-01e: lễ tân tìm hội viên, chọn buổi sắp tới, đặt h` |
| TC-F8.1.1-01f | AC-F8.1.1-01 | US-F8.1.1 | UC-F8.1 | BR-F8.1-01, BR-F8.1-02, BR-F8.1-03, BR-F8-01, BR-F8.3-02, BR-F8.1-04 | `features/classes/pages/ReceptionClassBookingPage.test.tsx › TC-F8.1.1-01f: thẻ Buổi lớp sắp tới cho phép xuống dòng phần` |
| TC-F8.1.1-02a | AC-F8.1.1-02 | US-F8.1.1 | UC-F8.1 | BR-F8.1-01, BR-F8.3-02, BR-F8.1-02, BR-F8.1-03, BR-F8-01, BR-F8.1-04 | `ClassApiIntegrationTest#rejectsIneligibleMemberships` |
| TC-F8.1.1-02b | AC-F8.1.1-02 | US-F8.1.1 | UC-F8.1 | BR-F8.1-01, BR-F8.3-02, BR-F8.1-02, BR-F8.1-03, BR-F8-01, BR-F8.1-04 | `features/classes/ClassCalendarPages.test.tsx › TC-F8.1.1-02b: hiển thị nguyên nhân server từ chối đặt chỗ` |
| TC-F8.1.1-03a | AC-F8.1.1-03 | US-F8.1.1 | UC-F8.1 | BR-F8.1-03, BR-F8-01, BR-F8.1-01, BR-F8.1-02, BR-F8.3-02, BR-F8.1-04 | `ClassApiIntegrationTest#fullClassRejectsBookingAndCancellationReleasesSeat` |
| TC-F8.1.1-03b | AC-F8.1.1-03 | US-F8.1.1 | UC-F8.1 | BR-F8.1-03, BR-F8-01, BR-F8.1-01, BR-F8.1-02, BR-F8.3-02, BR-F8.1-04 | `ClassApiIntegrationTest#occupiedStatusesCountTowardsCapacity` |
| TC-F8.1.1-03c | AC-F8.1.1-03 | US-F8.1.1 | UC-F8.1 | BR-F8.1-03, BR-F8-01, BR-F8.1-01, BR-F8.1-02, BR-F8.3-02, BR-F8.1-04 | `ClassApiIntegrationTest#memberCalendarReturnsOwnBookingAndAvailability` |
| TC-F8.1.1-03d | AC-F8.1.1-03 | US-F8.1.1 | UC-F8.1 | BR-F8.1-03, BR-F8-01, BR-F8.1-01, BR-F8.1-02, BR-F8.3-02, BR-F8.1-04 | `features/classes/ClassCalendarPages.test.tsx › TC-F8.1.1-01d, TC-F8.1.1-03d: đặt đúng hội viên, làm mới sĩ ` |
| TC-F8.1.1-04a | AC-F8.1.1-04 | US-F8.1.1 | UC-F8.1 | BR-F8.1-03, BR-F8.1-01, BR-F8.1-02, BR-F8-01, BR-F8.3-02, BR-F8.1-04 | `ClassApiIntegrationTest#concurrentRequestsDoNotExceedCapacity` |
| TC-F8.1.1-05a | AC-F8.1.1-05 | US-F8.1.1 | UC-F8.1 | BR-F8.1-04, BR-F8.1-01, BR-F8.1-02, BR-F8.1-03, BR-F8-01, BR-F8.3-02 | `ClassApiIntegrationTest#concurrentOverlappingRequestsRespectMemberLock` |
| TC-F8.1.1-05b | AC-F8.1.1-05 | US-F8.1.1 | UC-F8.1 | BR-F8.1-04, BR-F8.1-01, BR-F8.1-02, BR-F8.1-03, BR-F8-01, BR-F8.3-02 | `ClassApiIntegrationTest#apiAuthorizationValidationAndPersistence` |
| TC-F8.1.1-06a | AC-F8.1.1-06 | US-F8.1.1 | UC-F8.1 | BR-F8.1-04, BR-F8.1-01, BR-F8.1-02, BR-F8.1-03, BR-F8-01, BR-F8.3-02 | `ClassApiIntegrationTest#memberCanBookAgainAfterCancellation` |
| TC-F8.1.1-07a | AC-F8.1.1-07 | US-F8.1.1 | UC-F8.1 | BR-F8.1-02, BR-F8.1-01, BR-F8.1-03, BR-F8-01, BR-F8.3-02, BR-F8.1-04 | `ClassApiIntegrationTest#dayWindowUsesVietnamDatesAndBranchOverrides` |
| TC-F8.1.1-08a | AC-F8.1.1-08 | US-F8.1.1 | UC-F8.1 | BR-F8.1-02, BR-F8-01, BR-F8.1-01, BR-F8.1-03, BR-F8.3-02, BR-F8.1-04 | `ClassApiIntegrationTest#cutoffBoundary` |
| TC-F8.1.1-08b | AC-F8.1.1-08 | US-F8.1.1 | UC-F8.1 | BR-F8.1-02, BR-F8-01, BR-F8.1-01, BR-F8.1-03, BR-F8.3-02, BR-F8.1-04 | `ClassApiIntegrationTest#afterCutoffCancellationReleasesSeatWithoutReopeningBooking` |
| TC-F8.1.1-09a | AC-F8.1.1-09 | US-F8.1.1 | UC-F8.1 | BR-F8-01, BR-F8.1-01, BR-F8.1-02, BR-F8.1-03, BR-F8.3-02, BR-F8.1-04 | `ClassApiIntegrationTest#apiAuthorizationValidationAndPersistence` |
| TC-F8.1.1-09b | AC-F8.1.1-09 | US-F8.1.1 | UC-F8.1 | BR-F8-01, BR-F8.1-01, BR-F8.1-02, BR-F8.1-03, BR-F8.3-02, BR-F8.1-04 | `ClassApiIntegrationTest#staffCannotCrossBranchesAndMemberCannotReadOrCancelOthersBookings` |
| TC-F8.1.1-09b | AC-F8.1.1-09 | US-F8.1.1 | UC-F8.1 | BR-F8-01, BR-F8.1-01, BR-F8.1-02, BR-F8.1-03, BR-F8.3-02, BR-F8.1-04 | `features/classes/pages/ReceptionClassBookingPage.test.tsx › TC-F8.1.1-09b: quản lý chi nhánh thấy nút Đặt hộ bị khóa cùn` |
| TC-F8.1.1-10a | AC-F8.1.1-10 | US-F8.1.1 | UC-F8.1 | BR-F8.1-02, BR-F8.1-01, BR-F8.1-03, BR-F8-01, BR-F8.3-02, BR-F8.1-04 | `ClassApiIntegrationTest#branchCutoffOverridesGlobalValue` |
| TC-F8.3.1-01a | AC-F8.3.1-01 | US-F8.3.1 | UC-F8.3 | BR-F8.3-01, BR-F8.3-04, BR-F8.3-02, BR-F8-03, BR-F8.1-03, BR-F8.7-05 | `ClassApiIntegrationTest#lateCancellationBoundary` |
| TC-F8.3.1-01b | AC-F8.3.1-01 | US-F8.3.1 | UC-F8.3 | BR-F8.3-01, BR-F8.3-04, BR-F8.3-02, BR-F8-03, BR-F8.1-03, BR-F8.7-05 | `ClassApiIntegrationTest#receptionistIsRecordedWhenBookingForMember` |
| TC-F8.3.1-01b | AC-F8.3.1-01 | US-F8.3.1 | UC-F8.3 | BR-F8.3-01, BR-F8.3-04, BR-F8.3-02, BR-F8-03, BR-F8.1-03, BR-F8.7-05 | `features/classes/pages/ReceptionClassBookingPage.test.tsx › TC-F8.3.1-01b, TC-F8.3.1-02b, TC-F8.3.1-08b: tra cứu trước r` |
| TC-F8.3.1-02a | AC-F8.3.1-02 | US-F8.3.1 | UC-F8.3 | BR-F8.3-01, BR-F8.3-02, BR-F8.3-04, BR-F8-03, BR-F8.1-03, BR-F8.7-05 | `ClassApiIntegrationTest#violationsLockOnceAndExpiredLockDoesNotReuseOldViolations` |
| TC-F8.3.1-02b | AC-F8.3.1-02 | US-F8.3.1 | UC-F8.3 | BR-F8.3-01, BR-F8.3-02, BR-F8.3-04, BR-F8-03, BR-F8.1-03, BR-F8.7-05 | `features/classes/pages/ReceptionClassBookingPage.test.tsx › TC-F8.3.1-01b, TC-F8.3.1-02b, TC-F8.3.1-08b: tra cứu trước r` |
| TC-F8.3.1-02c | AC-F8.3.1-02 | US-F8.3.1 | UC-F8.3 | BR-F8.3-01, BR-F8.3-02, BR-F8.3-04, BR-F8-03, BR-F8.1-03, BR-F8.7-05 | `ClassApiIntegrationTest#lockAtOtherBranchIsLoggedUnderHomeBranch` |
| TC-F8.3.1-03a | AC-F8.3.1-03 | US-F8.3.1 | UC-F8.3 | BR-F8.3-01, BR-F8-03, BR-F8.3-04, BR-F8.3-02, BR-F8.1-03, BR-F8.7-05 | `ClassApiIntegrationTest#cancellationAfterRescheduleIsNotLate` |
| TC-F8.3.1-03b | AC-F8.3.1-03 | US-F8.3.1 | UC-F8.3 | BR-F8.3-01, BR-F8-03, BR-F8.3-04, BR-F8.3-02, BR-F8.1-03, BR-F8.7-05 | `features/classes/ClassCalendarPages.test.tsx › TC-F8.3.1-03b: xác nhận hủy chỗ đã đổi giờ và hiển thị trạng` |
| TC-F8.3.1-04a | AC-F8.3.1-04 | US-F8.3.1 | UC-F8.3 | BR-F8.3-04, BR-F8.1-03, BR-F8.3-01, BR-F8.3-02, BR-F8-03, BR-F8.7-05 | `ClassApiIntegrationTest#fullClassRejectsBookingAndCancellationReleasesSeat` |
| TC-F8.3.1-05a | AC-F8.3.1-05 | US-F8.3.1 | UC-F8.3 | BR-F8.3-02, BR-F8.3-01, BR-F8.3-04, BR-F8-03, BR-F8.1-03, BR-F8.7-05 | `ClassApiIntegrationTest#oldCalendarMonthViolationsDoNotCountAtVietnamMidnight` |
| TC-F8.3.1-06a | AC-F8.3.1-06 | US-F8.3.1 | UC-F8.3 | BR-F8.3-02, BR-F8.3-01, BR-F8.3-04, BR-F8-03, BR-F8.1-03, BR-F8.7-05 | `ClassApiIntegrationTest#violationsLockOnceAndExpiredLockDoesNotReuseOldViolations` |
| TC-F8.3.1-07a | AC-F8.3.1-07 | US-F8.3.1 | UC-F8.3 | BR-F8.3-02, BR-F8.3-04, BR-F8.3-01, BR-F8-03, BR-F8.1-03, BR-F8.7-05 | `ClassApiIntegrationTest#doubleCancellationOnlyRecordsOneViolation` |
| TC-F8.3.1-08a | AC-F8.3.1-08 | US-F8.3.1 | UC-F8.3 | BR-F8.3-04, BR-F8.3-01, BR-F8.3-02, BR-F8-03, BR-F8.1-03, BR-F8.7-05 | `ClassApiIntegrationTest#staffCannotCrossBranchesAndMemberCannotReadOrCancelOthersBookings` |
| TC-F8.3.1-08b | AC-F8.3.1-08 | US-F8.3.1 | UC-F8.3 | BR-F8.3-04, BR-F8.3-01, BR-F8.3-02, BR-F8-03, BR-F8.1-03, BR-F8.7-05 | `features/classes/pages/ReceptionClassBookingPage.test.tsx › TC-F8.3.1-01b, TC-F8.3.1-02b, TC-F8.3.1-08b: tra cứu trước r` |
| TC-F8.3.1-09a | AC-F8.3.1-09 | US-F8.3.1 | UC-F8.3 | BR-F8.7-05, BR-F8.3-01, BR-F8.3-04, BR-F8.3-02, BR-F8-03, BR-F8.1-03 | `ClassApiIntegrationTest#changesPreserveBookingsUntilCancellationAndPublishRecipientSnapshot` |
| TC-F8.5.1-01a | AC-F8.5.1-01 | US-F8.5.1 | UC-F8.5 | BR-F8.5-01, BR-F8.5-02, BR-F8.5-03 | `ClassApiIntegrationTest#trainerCalendarUsesActualSessionAssignment` |
| TC-F8.5.1-01b | AC-F8.5.1-01 | US-F8.5.1 | UC-F8.5 | BR-F8.5-01, BR-F8.5-02, BR-F8.5-03 | `features/classes/ClassCalendarPages.test.tsx › TC-F8.5.1-01b, TC-F8.6.1-01b, TC-F8.6.1-03b: đi vào buổi đượ` |
| TC-F8.5.1-02a | AC-F8.5.1-02 | US-F8.5.1 | UC-F8.5 | BR-F8.5-01, BR-F8.5-02, BR-F8.5-03 | `ClassApiIntegrationTest#trainerCalendarUsesActualSessionAssignment` |
| TC-F8.5.1-03a | AC-F8.5.1-03 | US-F8.5.1 | UC-F8.5 | BR-F8.5-01, BR-F8.5-02, BR-F8.5-03 | `ClassApiIntegrationTest#trainerCalendarUsesActualSessionAssignment` |
| TC-F8.5.1-04a | AC-F8.5.1-04 | US-F8.5.1 | UC-F8.5 | BR-F8.5-02, BR-F8.5-01, BR-F8.5-03 | `ClassApiIntegrationTest#trainerCalendarUsesActualSessionAssignment` |
| TC-F8.6.1-01a | AC-F8.6.1-01 | US-F8.6.1 | UC-F8.6 | BR-F8.6-01, BR-F8.6-04, BR-F8.6-05, BR-F8.6-03, BR-F8.3-02, BR-F8.6-02, BR-F8.6-06, BR-F8-02 | `ClassApiIntegrationTest#attendanceHonorsAssignmentAndVietnameseDay` |
| TC-F8.6.1-01b | AC-F8.6.1-01 | US-F8.6.1 | UC-F8.6 | BR-F8.6-01, BR-F8.6-04, BR-F8.6-05, BR-F8.6-03, BR-F8.3-02, BR-F8.6-02, BR-F8.6-06, BR-F8-02 | `features/classes/ClassCalendarPages.test.tsx › TC-F8.5.1-01b, TC-F8.6.1-01b, TC-F8.6.1-03b: đi vào buổi đượ` |
| TC-F8.6.1-01c | AC-F8.6.1-01 | US-F8.6.1 | UC-F8.6 | BR-F8.6-01, BR-F8.6-04, BR-F8.6-05, BR-F8.6-03, BR-F8.3-02, BR-F8.6-02, BR-F8.6-06, BR-F8-02 | `ClassApiIntegrationTest#noShowOfSoftDeletedMemberIsRecordedWithoutPenalty` |
| TC-F8.6.1-02a | AC-F8.6.1-02 | US-F8.6.1 | UC-F8.6 | BR-F8.6-03, BR-F8.3-02, BR-F8.6-01, BR-F8.6-04, BR-F8.6-05, BR-F8.6-02, BR-F8.6-06, BR-F8-02 | `ClassApiIntegrationTest#firstNoShowLocksAndCorrectionDoesNotReevaluateLock` |
| TC-F8.6.1-03a | AC-F8.6.1-03 | US-F8.6.1 | UC-F8.6 | BR-F8.6-02, BR-F8.6-01, BR-F8.6-04, BR-F8.6-05, BR-F8.6-03, BR-F8.3-02, BR-F8.6-06, BR-F8-02 | `ClassApiIntegrationTest#attendanceHonorsAssignmentAndVietnameseDay` |
| TC-F8.6.1-03b | AC-F8.6.1-03 | US-F8.6.1 | UC-F8.6 | BR-F8.6-02, BR-F8.6-01, BR-F8.6-04, BR-F8.6-05, BR-F8.6-03, BR-F8.3-02, BR-F8.6-06, BR-F8-02 | `features/classes/ClassCalendarPages.test.tsx › TC-F8.5.1-01b, TC-F8.6.1-01b, TC-F8.6.1-03b: đi vào buổi đượ` |
| TC-F8.6.1-04a | AC-F8.6.1-04 | US-F8.6.1 | UC-F8.6 | BR-F8.6-01, BR-F8.6-04, BR-F8.6-05, BR-F8.6-03, BR-F8.3-02, BR-F8.6-02, BR-F8.6-06, BR-F8-02 | `ClassApiIntegrationTest#attendanceHonorsAssignmentAndVietnameseDay` |
| TC-F8.6.1-05a | AC-F8.6.1-05 | US-F8.6.1 | UC-F8.6 | BR-F8.6-01, BR-F8.6-05, BR-F8.6-04, BR-F8.6-03, BR-F8.3-02, BR-F8.6-02, BR-F8.6-06, BR-F8-02 | `ClassApiIntegrationTest#attendanceHonorsAssignmentAndVietnameseDay` |
| TC-F8.6.1-06a | AC-F8.6.1-06 | US-F8.6.1 | UC-F8.6 | BR-F8.6-01, BR-F8.6-05, BR-F8.6-04, BR-F8.6-03, BR-F8.3-02, BR-F8.6-02, BR-F8.6-06, BR-F8-02 | `ClassApiIntegrationTest#attendanceHonorsAssignmentAndVietnameseDay` |
| TC-F8.6.1-06b | AC-F8.6.1-06 | US-F8.6.1 | UC-F8.6 | BR-F8.6-01, BR-F8.6-05, BR-F8.6-04, BR-F8.6-03, BR-F8.3-02, BR-F8.6-02, BR-F8.6-06, BR-F8-02 | `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.6.1-06b: buổi đã qua ngày có liên kết sửa điểm danh, k` |
| TC-F8.6.1-06c | AC-F8.6.1-06 | US-F8.6.1 | UC-F8.6 | BR-F8.6-01, BR-F8.6-05, BR-F8.6-04, BR-F8.6-03, BR-F8.3-02, BR-F8.6-02, BR-F8.6-06, BR-F8-02 | `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.6.1-06c: buổi COMPLETED đã qua ngày vẫn mở được màn sử` |
| TC-F8.6.1-06d | AC-F8.6.1-06 | US-F8.6.1 | UC-F8.6 | BR-F8.6-01, BR-F8.6-05, BR-F8.6-04, BR-F8.6-03, BR-F8.3-02, BR-F8.6-02, BR-F8.6-06, BR-F8-02 | `ClassApiIntegrationTest#managementCalendarReturnsCompletedSessionsOfOwnBranch` |
| TC-F8.6.1-06e | AC-F8.6.1-06 | US-F8.6.1 | UC-F8.6 | BR-F8.6-01, BR-F8.6-05, BR-F8.6-04, BR-F8.6-03, BR-F8.3-02, BR-F8.6-02, BR-F8.6-06, BR-F8-02 | `ClassApiIntegrationTest#sharedCalendarsKeepHidingCompletedSessions` |
| TC-F8.6.1-06g | AC-F8.6.1-06 | US-F8.6.1 | UC-F8.6 | BR-F8.6-01, BR-F8.6-05, BR-F8.6-04, BR-F8.6-03, BR-F8.3-02, BR-F8.6-02, BR-F8.6-06, BR-F8-02 | `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.6.1-06g: M-04 tải buổi học từ API quản lý có đăng nhập` |
| TC-F8.6.1-06h | AC-F8.6.1-06 | US-F8.6.1 | UC-F8.6 | BR-F8.6-01, BR-F8.6-05, BR-F8.6-04, BR-F8.6-03, BR-F8.3-02, BR-F8.6-02, BR-F8.6-06, BR-F8-02 | `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.6.1-06h: API phòng lỗi (503) thì quản lý vẫn thấy lịch` |
| TC-F8.6.1-07a | AC-F8.6.1-07 | US-F8.6.1 | UC-F8.6 | BR-F8.6-01, BR-F8.6-03, BR-F8.6-04, BR-F8.6-05, BR-F8.3-02, BR-F8.6-02, BR-F8.6-06, BR-F8-02 | `ClassApiIntegrationTest#firstNoShowLocksAndCorrectionDoesNotReevaluateLock` |
| TC-F8.6.1-08a | AC-F8.6.1-08 | US-F8.6.1 | UC-F8.6 | BR-F8.6-01, BR-F8.6-03, BR-F8.6-04, BR-F8.6-05, BR-F8.3-02, BR-F8.6-02, BR-F8.6-06, BR-F8-02 | `ClassApiIntegrationTest#firstNoShowLocksAndCorrectionDoesNotReevaluateLock` |
| TC-F8.6.1-09a | AC-F8.6.1-09 | US-F8.6.1 | UC-F8.6 | BR-F8.6-05, BR-F8.6-06, BR-F8.6-01, BR-F8.6-04, BR-F8.6-03, BR-F8.3-02, BR-F8.6-02, BR-F8-02 | `ClassApiIntegrationTest#firstNoShowLocksAndCorrectionDoesNotReevaluateLock` |
| TC-F8.6.1-10a | AC-F8.6.1-10 | US-F8.6.1 | UC-F8.6 | BR-F8-02, BR-F8.6-01, BR-F8.6-04, BR-F8.6-05, BR-F8.6-03, BR-F8.3-02, BR-F8.6-02, BR-F8.6-06 | `ClassApiIntegrationTest#firstNoShowLocksAndCorrectionDoesNotReevaluateLock` |
| TC-F8.6.1-10b | AC-F8.6.1-10 | US-F8.6.1 | UC-F8.6 | BR-F8-02, BR-F8.6-01, BR-F8.6-04, BR-F8.6-05, BR-F8.6-03, BR-F8.3-02, BR-F8.6-02, BR-F8.6-06 | `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.6.1-10b: tìm hội viên rồi xác nhận mới gỡ khóa đặt lớp` |
| TC-F8.6.1-10c | AC-F8.6.1-10 | US-F8.6.1 | UC-F8.6 | BR-F8-02, BR-F8.6-01, BR-F8.6-04, BR-F8.6-05, BR-F8.6-03, BR-F8.3-02, BR-F8.6-02, BR-F8.6-06 | `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.6.1-10c: đang chờ gỡ khóa mà rời trang rồi quay lại th` |
| TC-F8.6.1-10d | AC-F8.6.1-10 | US-F8.6.1 | UC-F8.6 | BR-F8-02, BR-F8.6-01, BR-F8.6-04, BR-F8.6-05, BR-F8.6-03, BR-F8.3-02, BR-F8.6-02, BR-F8.6-06 | `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-05m, TC-F8.6.1-10d: kết quả lưu, ngừng lịch lặp và` |
| TC-F8.6.1-11a | AC-F8.6.1-11 | US-F8.6.1 | UC-F8.6 | BR-F8-02, BR-F8.6-01, BR-F8.6-04, BR-F8.6-05, BR-F8.6-03, BR-F8.3-02, BR-F8.6-02, BR-F8.6-06 | `ClassApiIntegrationTest#firstNoShowLocksAndCorrectionDoesNotReevaluateLock` |
| TC-F8.7.1-01a | AC-F8.7.1-01 | US-F8.7.1 | UC-F8.7 | BR-F8.7-01, BR-F8.7-02, BR-F8.7-03, BR-F8-04, BR-F8.7-06, BR-F8.7-04, BR-F8.1-03, BR-F8.4-03, BR-F8-03, BR-F8.8-02, BR-F8.7-05 | `ClassApiIntegrationTest#scheduleApiCreatesReadsUpdatesDeactivatesAndChecksNumericFields` |
| TC-F8.7.1-01b | AC-F8.7.1-01 | US-F8.7.1 | UC-F8.7 | BR-F8.7-01, BR-F8.7-02, BR-F8.7-03, BR-F8-04, BR-F8.7-06, BR-F8.7-04, BR-F8.1-03, BR-F8.4-03, BR-F8-03, BR-F8.8-02, BR-F8.7-05 | `ClassApiIntegrationTest#managerListsClassTypes` |
| TC-F8.7.1-01c | AC-F8.7.1-01 | US-F8.7.1 | UC-F8.7 | BR-F8.7-01, BR-F8.7-02, BR-F8.7-03, BR-F8-04, BR-F8.7-06, BR-F8.7-04, BR-F8.1-03, BR-F8.4-03, BR-F8-03, BR-F8.8-02, BR-F8.7-05 | `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-01c: đang chờ tạo lịch lặp mà rời trang rồi quay l` |
| TC-F8.7.1-02a | AC-F8.7.1-02 | US-F8.7.1 | UC-F8.7 | BR-F8.7-02, BR-F8.7-01, BR-F8.7-03, BR-F8-04, BR-F8.7-06, BR-F8.7-04, BR-F8.1-03, BR-F8.4-03, BR-F8-03, BR-F8.8-02, BR-F8.7-05 | `ClassApiIntegrationTest#validatesResourcesDatesCapacityAndRole` |
| TC-F8.7.1-02b | AC-F8.7.1-02 | US-F8.7.1 | UC-F8.7 | BR-F8.7-02, BR-F8.7-01, BR-F8.7-03, BR-F8-04, BR-F8.7-06, BR-F8.7-04, BR-F8.1-03, BR-F8.4-03, BR-F8-03, BR-F8.8-02, BR-F8.7-05 | `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-02b: thiếu dữ liệu thì không gửi yêu cầu tạo lịch` |
| TC-F8.7.1-02c | AC-F8.7.1-02 | US-F8.7.1 | UC-F8.7 | BR-F8.7-02, BR-F8.7-01, BR-F8.7-03, BR-F8-04, BR-F8.7-06, BR-F8.7-04, BR-F8.1-03, BR-F8.4-03, BR-F8-03, BR-F8.8-02, BR-F8.7-05 | `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-02c: giờ kết thúc không sửa là 18:00:00, sửa giờ b` |
| TC-F8.7.1-02d | AC-F8.7.1-02 | US-F8.7.1 | UC-F8.7 | BR-F8.7-02, BR-F8.7-01, BR-F8.7-03, BR-F8-04, BR-F8.7-06, BR-F8.7-04, BR-F8.1-03, BR-F8.4-03, BR-F8-03, BR-F8.8-02, BR-F8.7-05 | `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-02d: nhập năm 5 chữ số vào ngày của form lịch lặp ` |
| TC-F8.7.1-03a | AC-F8.7.1-03 | US-F8.7.1 | UC-F8.7 | BR-F8.7-06, BR-F8.7-01, BR-F8.7-02, BR-F8.7-03, BR-F8-04, BR-F8.7-04, BR-F8.1-03, BR-F8.4-03, BR-F8-03, BR-F8.8-02, BR-F8.7-05 | `ClassApiIntegrationTest#recurringOverlapUsesActualWeekdaysNotJustIntersectingDateRanges` |
| TC-F8.7.1-03b | AC-F8.7.1-03 | US-F8.7.1 | UC-F8.7 | BR-F8.7-06, BR-F8.7-01, BR-F8.7-02, BR-F8.7-03, BR-F8-04, BR-F8.7-04, BR-F8.1-03, BR-F8.4-03, BR-F8-03, BR-F8.8-02, BR-F8.7-05 | `ClassApiIntegrationTest#recurringUpdateRejectsConflictWithItsOwnRescheduledSession` |
| TC-F8.7.1-03c | AC-F8.7.1-03 | US-F8.7.1 | UC-F8.7 | BR-F8.7-06, BR-F8.7-01, BR-F8.7-02, BR-F8.7-03, BR-F8-04, BR-F8.7-04, BR-F8.1-03, BR-F8.4-03, BR-F8-03, BR-F8.8-02, BR-F8.7-05 | `ClassApiIntegrationTest#scheduleRejectsConcreteRoomTrainerAndPtConflicts` |
| TC-F8.7.1-04a | AC-F8.7.1-04 | US-F8.7.1 | UC-F8.7 | BR-F8.7-06, BR-F8.7-01, BR-F8.7-02, BR-F8.7-03, BR-F8-04, BR-F8.7-04, BR-F8.1-03, BR-F8.4-03, BR-F8-03, BR-F8.8-02, BR-F8.7-05 | `ClassApiIntegrationTest#recurringOverlapUsesActualWeekdaysNotJustIntersectingDateRanges` |
| TC-F8.7.1-05a | AC-F8.7.1-05 | US-F8.7.1 | UC-F8.7 | BR-F8.7-02, BR-F8.7-04, BR-F8.7-01, BR-F8.7-03, BR-F8-04, BR-F8.7-06, BR-F8.1-03, BR-F8.4-03, BR-F8-03, BR-F8.8-02, BR-F8.7-05 | `ClassApiIntegrationTest#scheduleGenerationIsIdempotentSnapshotsAndDeactivationPreserveSessions` |
| TC-F8.7.1-05b | AC-F8.7.1-05 | US-F8.7.1 | UC-F8.7 | BR-F8.7-02, BR-F8.7-04, BR-F8.7-01, BR-F8.7-03, BR-F8-04, BR-F8.7-06, BR-F8.1-03, BR-F8.4-03, BR-F8-03, BR-F8.8-02, BR-F8.7-05 | `ClassApiIntegrationTest#calendarsPreserveGeneratedClassTypeAfterScheduleEdit` |
| TC-F8.7.1-05c | AC-F8.7.1-05 | US-F8.7.1 | UC-F8.7 | BR-F8.7-02, BR-F8.7-04, BR-F8.7-01, BR-F8.7-03, BR-F8-04, BR-F8.7-06, BR-F8.1-03, BR-F8.4-03, BR-F8-03, BR-F8.8-02, BR-F8.7-05 | `ClassSessionTypeMigrationIntegrationTest#migrationBackfillsExistingSessionsAndAcceptsInsertsFromPreviousBackend` |
| TC-F8.7.1-05d | AC-F8.7.1-05 | US-F8.7.1 | UC-F8.7 | BR-F8.7-02, BR-F8.7-04, BR-F8.7-01, BR-F8.7-03, BR-F8-04, BR-F8.7-06, BR-F8.1-03, BR-F8.4-03, BR-F8-03, BR-F8.8-02, BR-F8.7-05 | `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-05d: sửa lịch lặp giữ loại lớp cũ và báo buổi đã s` |
| TC-F8.7.1-05e | AC-F8.7.1-05 | US-F8.7.1 | UC-F8.7 | BR-F8.7-02, BR-F8.7-04, BR-F8.7-01, BR-F8.7-03, BR-F8-04, BR-F8.7-06, BR-F8.1-03, BR-F8.4-03, BR-F8-03, BR-F8.8-02, BR-F8.7-05 | `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-05e: mở sửa lịch lặp khác khi đang chờ lưu thì lưu` |
| TC-F8.7.1-05f | AC-F8.7.1-05 | US-F8.7.1 | UC-F8.7 | BR-F8.7-02, BR-F8.7-04, BR-F8.7-01, BR-F8.7-03, BR-F8-04, BR-F8.7-06, BR-F8.1-03, BR-F8.4-03, BR-F8-03, BR-F8.8-02, BR-F8.7-05 | `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-05f: đang chờ lưu lịch lặp thì các ô của form đó k` |
| TC-F8.7.1-05g | AC-F8.7.1-05 | US-F8.7.1 | UC-F8.7 | BR-F8.7-02, BR-F8.7-04, BR-F8.7-01, BR-F8.7-03, BR-F8-04, BR-F8.7-06, BR-F8.1-03, BR-F8.4-03, BR-F8-03, BR-F8.8-02, BR-F8.7-05 | `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-05g: lịch lặp có giờ lẻ giây, chỉ sửa sức chứa thì` |
| TC-F8.7.1-05h | AC-F8.7.1-05 | US-F8.7.1 | UC-F8.7 | BR-F8.7-02, BR-F8.7-04, BR-F8.7-01, BR-F8.7-03, BR-F8-04, BR-F8.7-06, BR-F8.1-03, BR-F8.4-03, BR-F8-03, BR-F8.8-02, BR-F8.7-05 | `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-05h: ngừng lịch xong mà danh sách mới chưa về thì ` |
| TC-F8.7.1-05i | AC-F8.7.1-05 | US-F8.7.1 | UC-F8.7 | BR-F8.7-02, BR-F8.7-04, BR-F8.7-01, BR-F8.7-03, BR-F8-04, BR-F8.7-06, BR-F8.1-03, BR-F8.4-03, BR-F8-03, BR-F8.8-02, BR-F8.7-05 | `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-05i: lưu lịch lặp xong mà danh sách tải lại lỗi th` |
| TC-F8.7.1-05j | AC-F8.7.1-05 | US-F8.7.1 | UC-F8.7 | BR-F8.7-02, BR-F8.7-04, BR-F8.7-01, BR-F8.7-03, BR-F8-04, BR-F8.7-06, BR-F8.1-03, BR-F8.4-03, BR-F8-03, BR-F8.8-02, BR-F8.7-05 | `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-05j: đang mở form sửa một lịch lặp mà ngừng chính ` |
| TC-F8.7.1-05k | AC-F8.7.1-05 | US-F8.7.1 | UC-F8.7 | BR-F8.7-02, BR-F8.7-04, BR-F8.7-01, BR-F8.7-03, BR-F8-04, BR-F8.7-06, BR-F8.1-03, BR-F8.4-03, BR-F8-03, BR-F8.8-02, BR-F8.7-05 | `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-05k: lịch tải lại trong lúc form sửa lịch lặp đang` |
| TC-F8.7.1-05l | AC-F8.7.1-05 | US-F8.7.1 | UC-F8.7 | BR-F8.7-02, BR-F8.7-04, BR-F8.7-01, BR-F8.7-03, BR-F8-04, BR-F8.7-06, BR-F8.1-03, BR-F8.4-03, BR-F8-03, BR-F8.8-02, BR-F8.7-05 | `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-05l: sửa giờ bắt đầu rồi nhập lại đúng giờ đang hi` |
| TC-F8.7.1-05m | AC-F8.7.1-05 | US-F8.7.1 | UC-F8.7 | BR-F8.7-02, BR-F8.7-04, BR-F8.7-01, BR-F8.7-03, BR-F8-04, BR-F8.7-06, BR-F8.1-03, BR-F8.4-03, BR-F8-03, BR-F8.8-02, BR-F8.7-05 | `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-05m, TC-F8.6.1-10d: kết quả lưu, ngừng lịch lặp và` |
| TC-F8.7.1-06a | AC-F8.7.1-06 | US-F8.7.1 | UC-F8.7 | BR-F8.7-02, BR-F8.1-03, BR-F8.7-01, BR-F8.7-03, BR-F8-04, BR-F8.7-06, BR-F8.7-04, BR-F8.4-03, BR-F8-03, BR-F8.8-02, BR-F8.7-05 | `ClassApiIntegrationTest#changeCapacityRespectsOccupiedSeatsAndRoom` |
| TC-F8.7.1-07a | AC-F8.7.1-07 | US-F8.7.1 | UC-F8.7 | BR-F8.7-02, BR-F8.7-01, BR-F8.7-03, BR-F8-04, BR-F8.7-06, BR-F8.7-04, BR-F8.1-03, BR-F8.4-03, BR-F8-03, BR-F8.8-02, BR-F8.7-05 | `ClassApiIntegrationTest#changeCapacityRejectsStartedCancelledOrForeignSessions` |
| TC-F8.7.1-07b | AC-F8.7.1-07 | US-F8.7.1 | UC-F8.7 | BR-F8.7-02, BR-F8.7-01, BR-F8.7-03, BR-F8-04, BR-F8.7-06, BR-F8.7-04, BR-F8.1-03, BR-F8.4-03, BR-F8-03, BR-F8.8-02, BR-F8.7-05 | `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-07b: sức chứa bị từ chối thì hiện nguyên câu của A` |
| TC-F8.7.1-07c | AC-F8.7.1-07 | US-F8.7.1 | UC-F8.7 | BR-F8.7-02, BR-F8.7-01, BR-F8.7-03, BR-F8-04, BR-F8.7-06, BR-F8.7-04, BR-F8.1-03, BR-F8.4-03, BR-F8-03, BR-F8.8-02, BR-F8.7-05 | `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-07c: đổi khoảng ngày khi đang chờ lưu thì tải lại ` |
| TC-F8.7.1-07d | AC-F8.7.1-07 | US-F8.7.1 | UC-F8.7 | BR-F8.7-02, BR-F8.7-01, BR-F8.7-03, BR-F8-04, BR-F8.7-06, BR-F8.7-04, BR-F8.1-03, BR-F8.4-03, BR-F8-03, BR-F8.8-02, BR-F8.7-05 | `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-07d: đang chờ lưu sức chứa thì ô nhập của form đó ` |
| TC-F8.7.1-07e | AC-F8.7.1-07 | US-F8.7.1 | UC-F8.7 | BR-F8.7-02, BR-F8.7-01, BR-F8.7-03, BR-F8-04, BR-F8.7-06, BR-F8.7-04, BR-F8.1-03, BR-F8.4-03, BR-F8-03, BR-F8.8-02, BR-F8.7-05 | `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-07e: lưu sức chứa xong mà lịch mới chưa về thì các` |
| TC-F8.7.1-07f | AC-F8.7.1-07 | US-F8.7.1 | UC-F8.7 | BR-F8.7-02, BR-F8.7-01, BR-F8.7-03, BR-F8-04, BR-F8.7-06, BR-F8.7-04, BR-F8.1-03, BR-F8.4-03, BR-F8-03, BR-F8.8-02, BR-F8.7-05 | `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-07f: sức chứa bị từ chối mà lịch mới chưa về thì f` |
| TC-F8.7.1-07g | AC-F8.7.1-07 | US-F8.7.1 | UC-F8.7 | BR-F8.7-02, BR-F8.7-01, BR-F8.7-03, BR-F8-04, BR-F8.7-06, BR-F8.7-04, BR-F8.1-03, BR-F8.4-03, BR-F8-03, BR-F8.8-02, BR-F8.7-05 | `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-07g: đang chờ lưu sức chứa mà rời trang rồi quay l` |
| TC-F8.7.1-07h | AC-F8.7.1-07 | US-F8.7.1 | UC-F8.7 | BR-F8.7-02, BR-F8.7-01, BR-F8.7-03, BR-F8-04, BR-F8.7-06, BR-F8.7-04, BR-F8.1-03, BR-F8.4-03, BR-F8-03, BR-F8.8-02, BR-F8.7-05 | `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-07h: đang chờ lưu sức chứa mà bấm Xem lịch lại thì` |
| TC-F8.7.1-07i | AC-F8.7.1-07 | US-F8.7.1 | UC-F8.7 | BR-F8.7-02, BR-F8.7-01, BR-F8.7-03, BR-F8-04, BR-F8.7-06, BR-F8.7-04, BR-F8.1-03, BR-F8.4-03, BR-F8-03, BR-F8.8-02, BR-F8.7-05 | `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-07i, TC-F8.7.1-11f: kết quả sửa sức chứa và hủy bu` |
| TC-F8.7.1-08a | AC-F8.7.1-08 | US-F8.7.1 | UC-F8.7 | BR-F8-04, BR-F8.7-01, BR-F8.7-02, BR-F8.7-03, BR-F8.7-06, BR-F8.7-04, BR-F8.1-03, BR-F8.4-03, BR-F8-03, BR-F8.8-02, BR-F8.7-05 | `ClassApiIntegrationTest#staffCannotCrossBranchesAndMemberCannotReadOrCancelOthersBookings` |
| TC-F8.7.1-08b | AC-F8.7.1-08 | US-F8.7.1 | UC-F8.7 | BR-F8-04, BR-F8.7-01, BR-F8.7-02, BR-F8.7-03, BR-F8.7-06, BR-F8.7-04, BR-F8.1-03, BR-F8.4-03, BR-F8-03, BR-F8.8-02, BR-F8.7-05 | `ClassApiIntegrationTest#scheduleApiDistinguishesMissingOutOfScopeAndIneligibleResources` |
| TC-F8.7.1-08c | AC-F8.7.1-08 | US-F8.7.1 | UC-F8.7 | BR-F8-04, BR-F8.7-01, BR-F8.7-02, BR-F8.7-03, BR-F8.7-06, BR-F8.7-04, BR-F8.1-03, BR-F8.4-03, BR-F8-03, BR-F8.8-02, BR-F8.7-05 | `ClassApiIntegrationTest#changesPreserveBookingsUntilCancellationAndPublishRecipientSnapshot` |
| TC-F8.7.1-08d | AC-F8.7.1-08 | US-F8.7.1 | UC-F8.7 | BR-F8-04, BR-F8.7-01, BR-F8.7-02, BR-F8.7-03, BR-F8.7-06, BR-F8.7-04, BR-F8.1-03, BR-F8.4-03, BR-F8-03, BR-F8.8-02, BR-F8.7-05 | `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-08d: chủ chuỗi chỉ có phần buổi học, không có lịch` |
| TC-F8.7.1-08e | AC-F8.7.1-08 | US-F8.7.1 | UC-F8.7 | BR-F8-04, BR-F8.7-01, BR-F8.7-02, BR-F8.7-03, BR-F8.7-06, BR-F8.7-04, BR-F8.1-03, BR-F8.4-03, BR-F8-03, BR-F8.8-02, BR-F8.7-05 | `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-08e: chủ chuỗi đổi chi nhánh rồi quay lại khi yêu ` |
| TC-F8.7.1-08f | AC-F8.7.1-08 | US-F8.7.1 | UC-F8.7 | BR-F8-04, BR-F8.7-01, BR-F8.7-02, BR-F8.7-03, BR-F8.7-06, BR-F8.7-04, BR-F8.1-03, BR-F8.4-03, BR-F8-03, BR-F8.8-02, BR-F8.7-05 | `ClassApiIntegrationTest#managementCalendarIsScopedByRoleAndBranch` |
| TC-F8.7.1-08g | AC-F8.7.1-08 | US-F8.7.1 | UC-F8.7 | BR-F8-04, BR-F8.7-01, BR-F8.7-02, BR-F8.7-03, BR-F8.7-06, BR-F8.7-04, BR-F8.1-03, BR-F8.4-03, BR-F8-03, BR-F8.8-02, BR-F8.7-05 | `ClassApiIntegrationTest#ownerCanFindAndCancelBookedSessionAfterBranchClosure` |
| TC-F8.7.1-09a | AC-F8.7.1-09 | US-F8.7.1 | UC-F8.7 | BR-F8.4-03, BR-F8.7-02, BR-F8.7-06, BR-F8.7-01, BR-F8.7-03, BR-F8-04, BR-F8.7-04, BR-F8.1-03, BR-F8-03, BR-F8.8-02, BR-F8.7-05 | `ClassApiIntegrationTest#changesPreserveBookingsUntilCancellationAndPublishRecipientSnapshot` |
| TC-F8.7.1-09b | AC-F8.7.1-09 | US-F8.7.1 | UC-F8.7 | BR-F8.4-03, BR-F8.7-02, BR-F8.7-06, BR-F8.7-01, BR-F8.7-03, BR-F8-04, BR-F8.7-04, BR-F8.1-03, BR-F8-03, BR-F8.8-02, BR-F8.7-05 | `ClassApiIntegrationTest#rejectsRoomCapacityAndActualTimeConflict` |
| TC-F8.7.1-10a | AC-F8.7.1-10 | US-F8.7.1 | UC-F8.7 | BR-F8-03, BR-F8.8-02, BR-F8.7-01, BR-F8.7-02, BR-F8.7-03, BR-F8-04, BR-F8.7-06, BR-F8.7-04, BR-F8.1-03, BR-F8.4-03, BR-F8.7-05 | `ClassApiIntegrationTest#changesPreserveBookingsUntilCancellationAndPublishRecipientSnapshot` |
| TC-F8.7.1-10b | AC-F8.7.1-10 | US-F8.7.1 | UC-F8.7 | BR-F8-03, BR-F8.8-02, BR-F8.7-01, BR-F8.7-02, BR-F8.7-03, BR-F8-04, BR-F8.7-06, BR-F8.7-04, BR-F8.1-03, BR-F8.4-03, BR-F8.7-05 | `ClassApiIntegrationTest#rejectsRoomCapacityAndActualTimeConflict` |
| TC-F8.7.1-10c | AC-F8.7.1-10 | US-F8.7.1 | UC-F8.7 | BR-F8-03, BR-F8.8-02, BR-F8.7-01, BR-F8.7-02, BR-F8.7-03, BR-F8-04, BR-F8.7-06, BR-F8.7-04, BR-F8.1-03, BR-F8.4-03, BR-F8.7-05 | `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-10c: đổi giờ gửi giờ Việt Nam và tải lại lịch` |
| TC-F8.7.1-10d | AC-F8.7.1-10 | US-F8.7.1 | UC-F8.7 | BR-F8-03, BR-F8.8-02, BR-F8.7-01, BR-F8.7-02, BR-F8.7-03, BR-F8-04, BR-F8.7-06, BR-F8.7-04, BR-F8.1-03, BR-F8.4-03, BR-F8.7-05 | `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-10d: mở form đổi buổi khác khi đang chờ lưu thì lư` |
| TC-F8.7.1-10e | AC-F8.7.1-10 | US-F8.7.1 | UC-F8.7 | BR-F8-03, BR-F8.8-02, BR-F8.7-01, BR-F8.7-02, BR-F8.7-03, BR-F8-04, BR-F8.7-06, BR-F8.7-04, BR-F8.1-03, BR-F8.4-03, BR-F8.7-05 | `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-10e: tải lại lịch lỗi (503) rồi bấm Thử lại thì fo` |
| TC-F8.7.1-10f | AC-F8.7.1-10 | US-F8.7.1 | UC-F8.7 | BR-F8-03, BR-F8.8-02, BR-F8.7-01, BR-F8.7-02, BR-F8.7-03, BR-F8-04, BR-F8.7-06, BR-F8.7-04, BR-F8.1-03, BR-F8.4-03, BR-F8.7-05 | `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-10f: buổi qua nửa đêm (23:30 đến 00:30 hôm sau) đổ` |
| TC-F8.7.1-10g | AC-F8.7.1-10 | US-F8.7.1 | UC-F8.7 | BR-F8-03, BR-F8.8-02, BR-F8.7-01, BR-F8.7-02, BR-F8.7-03, BR-F8-04, BR-F8.7-06, BR-F8.7-04, BR-F8.1-03, BR-F8.4-03, BR-F8.7-05 | `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-10g: buổi có giờ lẻ giây, chỉ sửa giờ kết thúc thì` |
| TC-F8.7.1-10h | AC-F8.7.1-10 | US-F8.7.1 | UC-F8.7 | BR-F8-03, BR-F8.8-02, BR-F8.7-01, BR-F8.7-02, BR-F8.7-03, BR-F8-04, BR-F8.7-06, BR-F8.7-04, BR-F8.1-03, BR-F8.4-03, BR-F8.7-05 | `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-10h: chỉ đổi ngày của buổi qua nửa đêm thì ngày kế` |
| TC-F8.7.1-10i | AC-F8.7.1-10 | US-F8.7.1 | UC-F8.7 | BR-F8-03, BR-F8.8-02, BR-F8.7-01, BR-F8.7-02, BR-F8.7-03, BR-F8-04, BR-F8.7-06, BR-F8.7-04, BR-F8.1-03, BR-F8.4-03, BR-F8.7-05 | `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-10i: giờ kết thúc không sau giờ bắt đầu, hoặc ngày` |
| TC-F8.7.1-10j | AC-F8.7.1-10 | US-F8.7.1 | UC-F8.7 | BR-F8-03, BR-F8.8-02, BR-F8.7-01, BR-F8.7-02, BR-F8.7-03, BR-F8-04, BR-F8.7-06, BR-F8.7-04, BR-F8.1-03, BR-F8.4-03, BR-F8.7-05 | `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-10j: mở form đổi giờ trước giờ bắt đầu nhưng bấm l` |
| TC-F8.7.1-10k | AC-F8.7.1-10 | US-F8.7.1 | UC-F8.7 | BR-F8-03, BR-F8.8-02, BR-F8.7-01, BR-F8.7-02, BR-F8.7-03, BR-F8-04, BR-F8.7-06, BR-F8.7-04, BR-F8.1-03, BR-F8.4-03, BR-F8.7-05 | `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-10k: lịch tải lại trong lúc form đổi giờ đang mở t` |
| TC-F8.7.1-10l | AC-F8.7.1-10 | US-F8.7.1 | UC-F8.7 | BR-F8-03, BR-F8.8-02, BR-F8.7-01, BR-F8.7-02, BR-F8.7-03, BR-F8-04, BR-F8.7-06, BR-F8.7-04, BR-F8.1-03, BR-F8.4-03, BR-F8.7-05 | `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-10l: sửa giờ bắt đầu rồi nhập lại đúng giờ đang hi` |
| TC-F8.7.1-10m | AC-F8.7.1-10 | US-F8.7.1 | UC-F8.7 | BR-F8-03, BR-F8.8-02, BR-F8.7-01, BR-F8.7-02, BR-F8.7-03, BR-F8-04, BR-F8.7-06, BR-F8.7-04, BR-F8.1-03, BR-F8.4-03, BR-F8.7-05 | `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-10m: nhập năm 5 chữ số vào ngày của form đổi giờ t` |
| TC-F8.7.1-11a | AC-F8.7.1-11 | US-F8.7.1 | UC-F8.7 | BR-F8.7-05, BR-F8.7-01, BR-F8.7-02, BR-F8.7-03, BR-F8-04, BR-F8.7-06, BR-F8.7-04, BR-F8.1-03, BR-F8.4-03, BR-F8-03, BR-F8.8-02 | `ClassApiIntegrationTest#changesPreserveBookingsUntilCancellationAndPublishRecipientSnapshot` |
| TC-F8.7.1-11b | AC-F8.7.1-11 | US-F8.7.1 | UC-F8.7 | BR-F8.7-05, BR-F8.7-01, BR-F8.7-02, BR-F8.7-03, BR-F8-04, BR-F8.7-06, BR-F8.7-04, BR-F8.1-03, BR-F8.4-03, BR-F8-03, BR-F8.8-02 | `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-11b: hủy buổi phải xác nhận trước khi gửi` |
| TC-F8.7.1-11c | AC-F8.7.1-11 | US-F8.7.1 | UC-F8.7 | BR-F8.7-05, BR-F8.7-01, BR-F8.7-02, BR-F8.7-03, BR-F8-04, BR-F8.7-06, BR-F8.7-04, BR-F8.1-03, BR-F8.4-03, BR-F8-03, BR-F8.8-02 | `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-11c: hủy buổi xong mà lịch mới chưa về thì buổi đã` |
| TC-F8.7.1-11d | AC-F8.7.1-11 | US-F8.7.1 | UC-F8.7 | BR-F8.7-05, BR-F8.7-01, BR-F8.7-02, BR-F8.7-03, BR-F8-04, BR-F8.7-06, BR-F8.7-04, BR-F8.1-03, BR-F8.4-03, BR-F8-03, BR-F8.8-02 | `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-11d: mở hộp thoại hủy trước giờ bắt đầu nhưng bấm ` |
| TC-F8.7.1-11e | AC-F8.7.1-11 | US-F8.7.1 | UC-F8.7 | BR-F8.7-05, BR-F8.7-01, BR-F8.7-02, BR-F8.7-03, BR-F8-04, BR-F8.7-06, BR-F8.7-04, BR-F8.1-03, BR-F8.4-03, BR-F8-03, BR-F8.8-02 | `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-11e: đang chờ hủy buổi mà rời trang rồi quay lại t` |
| TC-F8.7.1-11f | AC-F8.7.1-11 | US-F8.7.1 | UC-F8.7 | BR-F8.7-05, BR-F8.7-01, BR-F8.7-02, BR-F8.7-03, BR-F8-04, BR-F8.7-06, BR-F8.7-04, BR-F8.1-03, BR-F8.4-03, BR-F8-03, BR-F8.8-02 | `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-07i, TC-F8.7.1-11f: kết quả sửa sức chứa và hủy bu` |
| TC-F8.7.1-12a | AC-F8.7.1-12 | US-F8.7.1 | UC-F8.7 | BR-F8.4-03, BR-F8-03, BR-F8.7-05, BR-F8.7-01, BR-F8.7-02, BR-F8.7-03, BR-F8-04, BR-F8.7-06, BR-F8.7-04, BR-F8.1-03, BR-F8.8-02 | `ClassApiIntegrationTest#notificationFailureIsIsolatedAndRollbackDoesNotPublish` |
| TC-F8.7.1-13a | AC-F8.7.1-13 | US-F8.7.1 | UC-F8.7 | BR-F8.7-02, BR-F8.1-03, BR-F8.7-01, BR-F8.7-03, BR-F8-04, BR-F8.7-06, BR-F8.7-04, BR-F8.4-03, BR-F8-03, BR-F8.8-02, BR-F8.7-05 | `ClassApiIntegrationTest#managementCalendarReturnsCapacityAndOccupiedWhilePublicAndTrainerStayScoped` |
| TC-F8.7.1-13b | AC-F8.7.1-13 | US-F8.7.1 | UC-F8.7 | BR-F8.7-02, BR-F8.1-03, BR-F8.7-01, BR-F8.7-03, BR-F8-04, BR-F8.7-06, BR-F8.7-04, BR-F8.4-03, BR-F8-03, BR-F8.8-02, BR-F8.7-05 | `features/classes/pages/ManagerClassesPage.test.tsx › TC-F8.7.1-13b: thẻ buổi hiện sĩ số và form sửa sức chứa điền` |
| TC-F8.8.1-01a | AC-F8.8.1-01 | US-F8.8.1 | UC-F8.8 | BR-F8.8-01, BR-F8.8-03, BR-F8.8-02, BR-F8.7-06 | `ClassApiIntegrationTest#scheduleGenerationIsIdempotentSnapshotsAndDeactivationPreserveSessions` |
| TC-F8.8.1-02a | AC-F8.8.1-02 | US-F8.8.1 | UC-F8.8 | BR-F8.8-02, BR-F8.8-01, BR-F8.8-03, BR-F8.7-06 | `ClassApiIntegrationTest#concurrentGenerationAndChangedSessionDoNotCreateDuplicates` |
| TC-F8.8.1-03a | AC-F8.8.1-03 | US-F8.8.1 | UC-F8.8 | BR-F8.8-01, BR-F8.8-03, BR-F8.8-02, BR-F8.7-06 | `ClassApiIntegrationTest#generationSkipsInactiveAndOutOfValidityDates` |
| TC-F8.8.1-04a | AC-F8.8.1-04 | US-F8.8.1 | UC-F8.8 | BR-F8.8-02, BR-F8.8-01, BR-F8.8-03, BR-F8.7-06 | `ClassApiIntegrationTest#concurrentGenerationAndChangedSessionDoNotCreateDuplicates` |
| TC-F8.8.1-05a | AC-F8.8.1-05 | US-F8.8.1 | UC-F8.8 | BR-F8.8-01, BR-F8.8-03, BR-F8.7-06, BR-F8.8-02 | `ClassApiIntegrationTest#generationRejectsInactiveRoomAndSkipsOnlyConflictingDate` |
| TC-F9.1.1-01a | AC-F9.1.1-01 | US-F9.1.1 | UC-F9.1 | BR-F9.1, BR-F9.2, BR-F9.14, BR-F9.15 | `TrainerAvailabilityApiIntegrationTest#createAvailabilityTakesTrainerFromTokenAndPreservesVnTime` |
| TC-F9.1.1-01b | AC-F9.1.1-01 | US-F9.1.1 | UC-F9.1 | BR-F9.1, BR-F9.2, BR-F9.14, BR-F9.15 | `TrainerAvailabilityApiIntegrationTest#readSqlSeededTimeColumnWithoutTimezoneShift` |
| TC-F9.1.1-01c | AC-F9.1.1-01 | US-F9.1.1 | UC-F9.1 | BR-F9.1, BR-F9.2, BR-F9.14, BR-F9.15 | `features/trainer/pages/TrainerAvailabilityPage.test.tsx › TC-F9.1.1-01c: hiện khung rảnh theo thứ, thêm khung hợp lệ g` |
| TC-F9.1.1-01d | AC-F9.1.1-01 | US-F9.1.1 | UC-F9.1 | BR-F9.1, BR-F9.2, BR-F9.14, BR-F9.15 | `features/trainer/pages/TrainerAvailabilityPage.test.tsx › TC-F9.1.1-01d: đang thêm khung mà chuyển màn rồi quay lại th` |
| TC-F9.1.1-02a | AC-F9.1.1-02 | US-F9.1.1 | UC-F9.1 | BR-F9.1, BR-F9.2, BR-F9.14, BR-F9.15 | `TrainerAvailabilityApiIntegrationTest#invalidInputReturns400` |
| TC-F9.1.1-02b | AC-F9.1.1-02 | US-F9.1.1 | UC-F9.1 | BR-F9.1, BR-F9.2, BR-F9.14, BR-F9.15 | `features/trainer/pages/TrainerAvailabilityPage.test.tsx › TC-F9.1.1-02b: thiếu thứ hoặc giờ kết thúc không sau giờ bắt` |
| TC-F9.1.1-03a | AC-F9.1.1-03 | US-F9.1.1 | UC-F9.1 | BR-F9.14, BR-F9.1, BR-F9.2, BR-F9.15 | `TrainerAvailabilityTest#overlapsHalfOpenSameDay` |
| TC-F9.1.1-03b | AC-F9.1.1-03 | US-F9.1.1 | UC-F9.1 | BR-F9.14, BR-F9.1, BR-F9.2, BR-F9.15 | `TrainerAvailabilityApiIntegrationTest#overlapSameTrainerIs422ButAdjacentOrOtherTrainerIs201` |
| TC-F9.1.1-03c | AC-F9.1.1-03 | US-F9.1.1 | UC-F9.1 | BR-F9.14, BR-F9.1, BR-F9.2, BR-F9.15 | `TrainerAvailabilityApiIntegrationTest#updateOverlapSameTrainerIs422` |
| TC-F9.1.1-03d | AC-F9.1.1-03 | US-F9.1.1 | UC-F9.1 | BR-F9.14, BR-F9.1, BR-F9.2, BR-F9.15 | `features/trainer/pages/TrainerAvailabilityPage.test.tsx › TC-F9.1.1-03d: khung chồng lên khung đã có thì hiện đúng câu` |
| TC-F9.1.1-03e | AC-F9.1.1-03 | US-F9.1.1 | UC-F9.1 | BR-F9.14, BR-F9.1, BR-F9.2, BR-F9.15 | `features/trainer/pages/TrainerAvailabilityPage.test.tsx › TC-F9.1.1-03e: đang thêm khung mà chuyển màn rồi quay lại, A` |
| TC-F9.1.1-04a | AC-F9.1.1-04 | US-F9.1.1 | UC-F9.1 | BR-F9.14, BR-F9.1, BR-F9.2, BR-F9.15 | `TrainerAvailabilityTest#overlapsHalfOpenSameDay` |
| TC-F9.1.1-04b | AC-F9.1.1-04 | US-F9.1.1 | UC-F9.1 | BR-F9.14, BR-F9.1, BR-F9.2, BR-F9.15 | `TrainerAvailabilityApiIntegrationTest#overlapSameTrainerIs422ButAdjacentOrOtherTrainerIs201` |
| TC-F9.1.1-05a | AC-F9.1.1-05 | US-F9.1.1 | UC-F9.1 | BR-F9.14, BR-F9.1, BR-F9.2, BR-F9.15 | `TrainerAvailabilityApiIntegrationTest#overlapSameTrainerIs422ButAdjacentOrOtherTrainerIs201` |
| TC-F9.1.1-06a | AC-F9.1.1-06 | US-F9.1.1 | UC-F9.1 | BR-F9.1, BR-F9.2, BR-F9.14, BR-F9.15 | `TrainerAvailabilityApiIntegrationTest#updateOverlapSameTrainerIs422` |
| TC-F9.1.1-06b | AC-F9.1.1-06 | US-F9.1.1 | UC-F9.1 | BR-F9.1, BR-F9.2, BR-F9.14, BR-F9.15 | `TrainerAvailabilityApiIntegrationTest#updateNarrowBlockedByFutureBookedButWidenAllowed` |
| TC-F9.1.1-06c | AC-F9.1.1-06 | US-F9.1.1 | UC-F9.1 | BR-F9.1, BR-F9.2, BR-F9.14, BR-F9.15 | `features/trainer/pages/TrainerAvailabilityPage.test.tsx › TC-F9.1.1-06c: bấm Sửa điền sẵn khung, lưu gửi PUT đúng mã k` |
| TC-F9.1.1-06d | AC-F9.1.1-06 | US-F9.1.1 | UC-F9.1 | BR-F9.1, BR-F9.2, BR-F9.14, BR-F9.15 | `features/trainer/pages/TrainerAvailabilityPage.test.tsx › TC-F9.1.1-06d: đang lưu khung thì không mở sửa khung khác, đ` |
| TC-F9.1.1-06e | AC-F9.1.1-06 | US-F9.1.1 | UC-F9.1 | BR-F9.1, BR-F9.2, BR-F9.14, BR-F9.15 | `features/trainer/pages/TrainerAvailabilityPage.test.tsx › TC-F9.1.1-06e: đang lưu khung thì không xóa được khung đó` |
| TC-F9.1.1-06f | AC-F9.1.1-06 | US-F9.1.1 | UC-F9.1 | BR-F9.1, BR-F9.2, BR-F9.14, BR-F9.15 | `features/trainer/pages/TrainerAvailabilityPage.test.tsx › TC-F9.1.1-06f: sửa một giờ của khung có phần giây thì giờ kh` |
| TC-F9.1.1-06g | AC-F9.1.1-06 | US-F9.1.1 | UC-F9.1 | BR-F9.1, BR-F9.2, BR-F9.14, BR-F9.15 | `features/trainer/pages/TrainerAvailabilityPage.test.tsx › TC-F9.1.1-06g: khung có hai giờ chỉ lệch nhau phần giây, chỉ` |
| TC-F9.1.1-06h | AC-F9.1.1-06 | US-F9.1.1 | UC-F9.1 | BR-F9.1, BR-F9.2, BR-F9.14, BR-F9.15 | `features/trainer/pages/TrainerAvailabilityPage.test.tsx › TC-F9.1.1-06h: đang lưu khung mà chuyển màn rồi quay lại thì` |
| TC-F9.1.1-06i | AC-F9.1.1-06 | US-F9.1.1 | UC-F9.1 | BR-F9.1, BR-F9.2, BR-F9.14, BR-F9.15 | `features/trainer/pages/TrainerAvailabilityPage.test.tsx › TC-F9.1.1-06i: lưu khung bị API từ chối (422) lúc đang ở màn` |
| TC-F9.1.1-07a | AC-F9.1.1-07 | US-F9.1.1 | UC-F9.1 | BR-F9.15, BR-F9.1, BR-F9.2, BR-F9.14 | `TrainerAvailabilityTest#vnTimezoneBoundaryAtEarlyMorning` |
| TC-F9.1.1-07b | AC-F9.1.1-07 | US-F9.1.1 | UC-F9.1 | BR-F9.15, BR-F9.1, BR-F9.2, BR-F9.14 | `TrainerAvailabilityTest#adjacentSlotBoundaryDoesNotOverlap` |
| TC-F9.1.1-07c | AC-F9.1.1-07 | US-F9.1.1 | UC-F9.1 | BR-F9.15, BR-F9.1, BR-F9.2, BR-F9.14 | `TrainerAvailabilityApiIntegrationTest#deleteBlockedByFutureBookedOtherwiseHardDeletesAndAudits` |
| TC-F9.1.1-07d | AC-F9.1.1-07 | US-F9.1.1 | UC-F9.1 | BR-F9.15, BR-F9.1, BR-F9.2, BR-F9.14 | `TrainerAvailabilityApiIntegrationTest#updateNarrowBlockedByFutureBookedButWidenAllowed` |
| TC-F9.1.1-07e | AC-F9.1.1-07 | US-F9.1.1 | UC-F9.1 | BR-F9.15, BR-F9.1, BR-F9.2, BR-F9.14 | `TrainerAvailabilityApiIntegrationTest#vnTimezoneEarlyMorningBlocksCorrectVnWeekday` |
| TC-F9.1.1-07f | AC-F9.1.1-07 | US-F9.1.1 | UC-F9.1 | BR-F9.15, BR-F9.1, BR-F9.2, BR-F9.14 | `features/trainer/pages/TrainerAvailabilityPage.test.tsx › TC-F9.1.1-07f: xóa khung đang có hội viên đặt thì hiện đúng ` |
| TC-F9.1.1-07g | AC-F9.1.1-07 | US-F9.1.1 | UC-F9.1 | BR-F9.15, BR-F9.1, BR-F9.2, BR-F9.14 | `features/trainer/pages/TrainerAvailabilityPage.test.tsx › TC-F9.1.1-07g: đang xóa khung mà chuyển màn rồi quay lại thì` |
| TC-F9.1.1-08a | AC-F9.1.1-08 | US-F9.1.1 | UC-F9.1 | BR-F9.15, BR-F9.1, BR-F9.2, BR-F9.14 | `TrainerAvailabilityApiIntegrationTest#pastOrNonBookedSessionsDoNotBlockDelete` |
| TC-F9.1.1-08b | AC-F9.1.1-08 | US-F9.1.1 | UC-F9.1 | BR-F9.15, BR-F9.1, BR-F9.2, BR-F9.14 | `features/trainer/pages/TrainerAvailabilityPage.test.tsx › TC-F9.1.1-08b: xóa khung không còn buổi đã đặt thì gọi DELET` |
| TC-F9.1.1-08c | AC-F9.1.1-08 | US-F9.1.1 | UC-F9.1 | BR-F9.15, BR-F9.1, BR-F9.2, BR-F9.14 | `features/trainer/pages/TrainerAvailabilityPage.test.tsx › TC-F9.1.1-08c: đang xóa khung thì không mở sửa khung đó, để ` |
| TC-F9.1.1-08d | AC-F9.1.1-08 | US-F9.1.1 | UC-F9.1 | BR-F9.15, BR-F9.1, BR-F9.2, BR-F9.14 | `features/trainer/pages/TrainerAvailabilityPage.test.tsx › TC-F9.1.1-08d: đang xóa khung mà form sửa khung đó còn mở th` |
| TC-F9.1.1-08e | AC-F9.1.1-08 | US-F9.1.1 | UC-F9.1 | BR-F9.15, BR-F9.1, BR-F9.2, BR-F9.14 | `features/trainer/pages/TrainerAvailabilityPage.test.tsx › TC-F9.1.1-08e: xóa khung đã không còn trên máy chủ (404) thì` |
| TC-F9.1.1-08f | AC-F9.1.1-08 | US-F9.1.1 | UC-F9.1 | BR-F9.15, BR-F9.1, BR-F9.2, BR-F9.14 | `features/trainer/pages/TrainerAvailabilityPage.test.tsx › TC-F9.1.1-08f: xóa xong mà danh sách mới chưa về thì khung v` |
| TC-F9.1.1-08g | AC-F9.1.1-08 | US-F9.1.1 | UC-F9.1 | BR-F9.15, BR-F9.1, BR-F9.2, BR-F9.14 | `features/trainer/pages/TrainerAvailabilityPage.test.tsx › TC-F9.1.1-08g: lưu khung bị từ chối rồi xóa chính khung đó t` |
| TC-F9.1.1-09a | AC-F9.1.1-09 | US-F9.1.1 | UC-F9.1 | BR-F9.1, BR-F9.2, BR-F9.14, BR-F9.15 | `TrainerAvailabilityApiIntegrationTest#trainerScheduleReturnsAvailabilitiesPtAndAssignedClassSessionsInVnRange` |
| TC-F9.1.1-09b | AC-F9.1.1-09 | US-F9.1.1 | UC-F9.1 | BR-F9.1, BR-F9.2, BR-F9.14, BR-F9.15 | `features/trainer/pages/TrainerSchedulePage.test.tsx › TC-F9.1.1-09b: xem tuần hiện tại gồm khung rảnh, buổi PT và ` |
| TC-F9.1.1-09c | AC-F9.1.1-09 | US-F9.1.1 | UC-F9.1 | BR-F9.1, BR-F9.2, BR-F9.14, BR-F9.15 | `features/trainer/pages/TrainerSchedulePage.test.tsx › TC-F9.1.1-09c: trang mở sẵn qua 00:00 thứ Hai thì nút Tuần n` |
| TC-F9.1.1-09d | AC-F9.1.1-09 | US-F9.1.1 | UC-F9.1 | BR-F9.1, BR-F9.2, BR-F9.14, BR-F9.15 | `features/trainer/pages/TrainerSchedulePage.test.tsx › TC-F9.1.1-09d: tải lại lịch lỗi sau khi xác nhận thì vẫn giữ` |
| TC-F9.1.1-09e | AC-F9.1.1-09 | US-F9.1.1 | UC-F9.1 | BR-F9.1, BR-F9.2, BR-F9.14, BR-F9.15 | `features/trainer/pages/TrainerAvailabilityPage.test.tsx › TC-F9.1.1-09e: khung rảnh lưu xong lúc đang xem Lịch dạy thì` |
| TC-F9.1.1-10a | AC-F9.1.1-10 | US-F9.1.1 | UC-F9.1 | BR-F9.1, BR-F9.2, BR-F9.14, BR-F9.15 | `TrainerAvailabilityApiIntegrationTest#otherTrainerIs403AndMissingSlotIs404` |
| TC-F9.1.1-11a | AC-F9.1.1-11 | US-F9.1.1 | UC-F9.1 | BR-F9.1, BR-F9.2, BR-F9.14, BR-F9.15 | `TrainerAvailabilityApiIntegrationTest#nonTrainerCannotAccessPtEndpoints` |
| TC-F9.1.1-11b | AC-F9.1.1-11 | US-F9.1.1 | UC-F9.1 | BR-F9.1, BR-F9.2, BR-F9.14, BR-F9.15 | `TrainerAvailabilityApiIntegrationTest#anonymousIs401AndInactiveTrainerIs403` |
| TC-F9.1.1-11c | AC-F9.1.1-11 | US-F9.1.1 | UC-F9.1 | BR-F9.1, BR-F9.2, BR-F9.14, BR-F9.15 | `features/trainer/pages/TrainerAvailabilityPage.test.tsx › TC-F9.1.1-11c: người không phải PT mở trang thì hiện đúng câ` |
| TC-F9.1.1-11d | AC-F9.1.1-11 | US-F9.1.1 | UC-F9.1 | BR-F9.1, BR-F9.2, BR-F9.14, BR-F9.15 | `features/trainer/pages/TrainerSchedulePage.test.tsx › TC-F9.1.1-11d: người không phải PT mở lịch dạy thì hiện đúng` |
| TC-F9.2.1-01a | AC-F9.2.1-01 | US-F9.2.1 | UC-F9.2 | BR-F9.5, BR-F9.2, BR-F9.3, BR-F9.4 | `PtSessionBookingApiIntegrationTest#bookSuccess` |
| TC-F9.2.1-01b | AC-F9.2.1-01 | US-F9.2.1 | UC-F9.2 | BR-F9.5, BR-F9.2, BR-F9.3, BR-F9.4 | `PtSessionBookingApiIntegrationTest#acceptsSrsDraftFieldNames` |
| TC-F9.2.1-01c | AC-F9.2.1-01 | US-F9.2.1 | UC-F9.2 | BR-F9.5, BR-F9.2, BR-F9.3, BR-F9.4 | `PtSessionBookingApiIntegrationTest#chainWidePtPackageIsUsable` |
| TC-F9.2.1-01d | AC-F9.2.1-01 | US-F9.2.1 | UC-F9.2 | BR-F9.5, BR-F9.2, BR-F9.3, BR-F9.4 | `PtSessionBookingApiIntegrationTest#sessionBranchIsTrainerBranch` |
| TC-F9.2.1-01e | AC-F9.2.1-01 | US-F9.2.1 | UC-F9.2 | BR-F9.5, BR-F9.2, BR-F9.3, BR-F9.4 | `features/trainer/pages/MemberPtPage.test.tsx › TC-F9.2.1-01e: đặt buổi gửi giờ Việt Nam và báo thành công` |
| TC-F9.2.1-01f | AC-F9.2.1-01 | US-F9.2.1 | UC-F9.2 | BR-F9.5, BR-F9.2, BR-F9.3, BR-F9.4 | `features/trainer/pages/MemberPtPage.test.tsx › TC-F9.2.1-01f: đặt xong sau khi đã chuyển tab thì Buổi của t` |
| TC-F9.2.1-01g | AC-F9.2.1-01 | US-F9.2.1 | UC-F9.2 | BR-F9.5, BR-F9.2, BR-F9.3, BR-F9.4 | `features/trainer/pages/MemberPtPage.test.tsx › TC-F9.2.1-01g: đổi giờ khi đang chờ đặt thì đặt xong không x` |
| TC-F9.2.1-01h | AC-F9.2.1-01 | US-F9.2.1 | UC-F9.2 | BR-F9.5, BR-F9.2, BR-F9.3, BR-F9.4 | `features/trainer/pages/MemberPtPage.test.tsx › TC-F9.2.1-01h: đổi ngày khi đang chờ đặt thì đặt xong vẫn gi` |
| TC-F9.2.1-01i | AC-F9.2.1-01 | US-F9.2.1 | UC-F9.2 | BR-F9.5, BR-F9.2, BR-F9.3, BR-F9.4 | `features/trainer/pages/MemberPtPage.test.tsx › TC-F9.2.1-01i: đặt xong lúc đang xem tab Tiến độ thì tab đó ` |
| TC-F9.2.1-02a | AC-F9.2.1-02 | US-F9.2.1 | UC-F9.2 | BR-F9.2, BR-F9.3, BR-F9.4, BR-F9.5 | `TrainerAvailabilityApiIntegrationTest#memberReadsTrainerAvailabilitiesAndInvalidCases` |
| TC-F9.2.1-02b | AC-F9.2.1-02 | US-F9.2.1 | UC-F9.2 | BR-F9.2, BR-F9.3, BR-F9.4, BR-F9.5 | `PtSessionBookingApiIntegrationTest#outsideAvailability` |
| TC-F9.2.1-02c | AC-F9.2.1-02 | US-F9.2.1 | UC-F9.2 | BR-F9.2, BR-F9.3, BR-F9.4, BR-F9.5 | `features/trainer/pages/MemberPtPage.test.tsx › TC-F9.2.1-02c: giờ rảnh có giây lẻ hiện cả giây, để giờ hiện` |
| TC-F9.2.1-03a | AC-F9.2.1-03 | US-F9.2.1 | UC-F9.2 | BR-F9.2, BR-F9.3, BR-F9.4, BR-F9.5 | `PtSessionBookingApiIntegrationTest#exactlyTwelveHoursAhead` |
| TC-F9.2.1-03b | AC-F9.2.1-03 | US-F9.2.1 | UC-F9.2 | BR-F9.2, BR-F9.3, BR-F9.4, BR-F9.5 | `PtSessionBookingApiIntegrationTest#elevenHoursFiftyNineMinutesAhead` |
| TC-F9.2.1-04a | AC-F9.2.1-04 | US-F9.2.1 | UC-F9.2 | BR-F9.2, BR-F9.3, BR-F9.4, BR-F9.5 | `PtSessionBookingApiIntegrationTest#leadHoursReadFromConfig` |
| TC-F9.2.1-05a | AC-F9.2.1-05 | US-F9.2.1 | UC-F9.2 | BR-F9.3, BR-F9.2, BR-F9.4, BR-F9.5 | `PtSessionBookingApiIntegrationTest#overlapsTrainerPtSession` |
| TC-F9.2.1-05b | AC-F9.2.1-05 | US-F9.2.1 | UC-F9.2 | BR-F9.3, BR-F9.2, BR-F9.4, BR-F9.5 | `PtSessionBookingApiIntegrationTest#adjacentOrCancelledDoesNotBlock` |
| TC-F9.2.1-05c | AC-F9.2.1-05 | US-F9.2.1 | UC-F9.2 | BR-F9.3, BR-F9.2, BR-F9.4, BR-F9.5 | `PtSessionBookingApiIntegrationTest#overlapsTrainerClassSession` |
| TC-F9.2.1-05d | AC-F9.2.1-05 | US-F9.2.1 | UC-F9.2 | BR-F9.3, BR-F9.2, BR-F9.4, BR-F9.5 | `PtSessionBookingApiIntegrationTest#overlapsRescheduledClassSession` |
| TC-F9.2.1-05e | AC-F9.2.1-05 | US-F9.2.1 | UC-F9.2 | BR-F9.3, BR-F9.2, BR-F9.4, BR-F9.5 | `PtSessionBookingApiIntegrationTest#overlapsTrainerScheduleNotYetGenerated` |
| TC-F9.2.1-05f | AC-F9.2.1-05 | US-F9.2.1 | UC-F9.2 | BR-F9.3, BR-F9.2, BR-F9.4, BR-F9.5 | `PtSessionBookingApiIntegrationTest#skippedOccurrenceInsideGenerationWindowDoesNotBlock` |
| TC-F9.2.1-05g | AC-F9.2.1-05 | US-F9.2.1 | UC-F9.2 | BR-F9.3, BR-F9.2, BR-F9.4, BR-F9.5 | `PtSessionConcurrencyIntegrationTest#bookingRacesClassReschedule` |
| TC-F9.2.1-06a | AC-F9.2.1-06 | US-F9.2.1 | UC-F9.2 | BR-F9.3, BR-F9.2, BR-F9.4, BR-F9.5 | `PtSessionBookingApiIntegrationTest#overlapsMemberPtSessionWithOtherTrainer` |
| TC-F9.2.1-06b | AC-F9.2.1-06 | US-F9.2.1 | UC-F9.2 | BR-F9.3, BR-F9.2, BR-F9.4, BR-F9.5 | `PtSessionBookingApiIntegrationTest#overlapsMemberClassBooking` |
| TC-F9.2.1-07a | AC-F9.2.1-07 | US-F9.2.1 | UC-F9.2 | BR-F9.4, BR-F9.2, BR-F9.3, BR-F9.5 | `PtSessionBookingApiIntegrationTest#noUsablePtPackage` |
| TC-F9.2.1-07b | AC-F9.2.1-07 | US-F9.2.1 | UC-F9.2 | BR-F9.4, BR-F9.2, BR-F9.3, BR-F9.5 | `PtSessionBookingApiIntegrationTest#inactiveMember` |
| TC-F9.2.1-08a | AC-F9.2.1-08 | US-F9.2.1 | UC-F9.2 | BR-F9.4, BR-F9.2, BR-F9.3, BR-F9.5 | `PtSessionBookingApiIntegrationTest#bookedEnoughSessions` |
| TC-F9.2.1-08b | AC-F9.2.1-08 | US-F9.2.1 | UC-F9.2 | BR-F9.4, BR-F9.2, BR-F9.3, BR-F9.5 | `PtSessionBookingApiIntegrationTest#pastUnconfirmedSessionBlocksBooking` |
| TC-F9.2.1-08c | AC-F9.2.1-08 | US-F9.2.1 | UC-F9.2 | BR-F9.4, BR-F9.2, BR-F9.3, BR-F9.5 | `PtSessionBookingApiIntegrationTest#vd23PastMorningBlocksEveningAndConfirmExpiresPackage` |
| TC-F9.2.1-08d | AC-F9.2.1-08 | US-F9.2.1 | UC-F9.2 | BR-F9.4, BR-F9.2, BR-F9.3, BR-F9.5 | `PtSessionBookingApiIntegrationTest#twoRemainingWithOnePastUnconfirmedAllowsExactlyOneMore` |
| TC-F9.2.1-08e | AC-F9.2.1-08 | US-F9.2.1 | UC-F9.2 | BR-F9.4, BR-F9.2, BR-F9.3, BR-F9.5 | `PtSessionConcurrencyIntegrationTest#lastSessionRace` |
| TC-F9.2.1-09a | AC-F9.2.1-09 | US-F9.2.1 | UC-F9.2 | BR-F9.4, BR-F9.2, BR-F9.3, BR-F9.5 | `PtSessionBookingApiIntegrationTest#twoRemainingWithOnePastUnconfirmedAllowsExactlyOneMore` |
| TC-F9.2.1-09b | AC-F9.2.1-09 | US-F9.2.1 | UC-F9.2 | BR-F9.4, BR-F9.2, BR-F9.3, BR-F9.5 | `PtSessionBookingApiIntegrationTest#cancelOnTimeFreesQuotaForRebooking` |
| TC-F9.2.1-10a | AC-F9.2.1-10 | US-F9.2.1 | UC-F9.2 | BR-F9.2, BR-F9.3, BR-F9.4, BR-F9.5 | `PtSessionConcurrencyIntegrationTest#trainerSlotTakenWhileWaitingIs409` |
| TC-F9.2.1-10b | AC-F9.2.1-10 | US-F9.2.1 | UC-F9.2 | BR-F9.2, BR-F9.3, BR-F9.4, BR-F9.5 | `PtSessionConcurrencyIntegrationTest#memberSlotTakenWhileWaitingIs409` |
| TC-F9.2.1-10c | AC-F9.2.1-10 | US-F9.2.1 | UC-F9.2 | BR-F9.2, BR-F9.3, BR-F9.4, BR-F9.5 | `PtSessionConcurrencyIntegrationTest#twoMembersRaceForSameTrainerSlot` |
| TC-F9.2.1-10d | AC-F9.2.1-10 | US-F9.2.1 | UC-F9.2 | BR-F9.2, BR-F9.3, BR-F9.4, BR-F9.5 | `PtSessionConcurrencyIntegrationTest#sameMemberRacesTwoTrainers` |
| TC-F9.2.1-10e | AC-F9.2.1-10 | US-F9.2.1 | UC-F9.2 | BR-F9.2, BR-F9.3, BR-F9.4, BR-F9.5 | `PtSessionConcurrencyIntegrationTest#lastSessionRace` |
| TC-F9.2.1-10f | AC-F9.2.1-10 | US-F9.2.1 | UC-F9.2 | BR-F9.2, BR-F9.3, BR-F9.4, BR-F9.5 | `PtSessionConcurrencyIntegrationTest#bookingRacesClassReschedule` |
| TC-F9.2.1-10h | AC-F9.2.1-10 | US-F9.2.1 | UC-F9.2 | BR-F9.2, BR-F9.3, BR-F9.4, BR-F9.5 | `features/trainer/pages/MemberPtPage.test.tsx › TC-F9.2.1-10h: đang chờ đặt mà chuyển tab rồi quay lại thì f` |
| TC-F9.2.1-10i | AC-F9.2.1-10 | US-F9.2.1 | UC-F9.2 | BR-F9.2, BR-F9.3, BR-F9.4, BR-F9.5 | `features/trainer/pages/MemberPtPage.test.tsx › TC-F9.2.1-10i: đặt bị từ chối (409) lúc đang ở tab khác thì ` |
| TC-F9.2.1-10j | AC-F9.2.1-10 | US-F9.2.1 | UC-F9.2 | BR-F9.2, BR-F9.3, BR-F9.4, BR-F9.5 | `features/trainer/pages/MemberPtPage.test.tsx › TC-F9.2.1-10j: đang chờ đặt mà rời trang rồi quay lại thì fo` |
| TC-F9.2.1-10k | AC-F9.2.1-10 | US-F9.2.1 | UC-F9.2 | BR-F9.2, BR-F9.3, BR-F9.4, BR-F9.5 | `features/trainer/pages/MemberPtPage.test.tsx › TC-F9.2.1-10k: đang chờ đặt mà đổi sang huấn luyện viên khác` |
| TC-F9.2.1-10l | AC-F9.2.1-10 | US-F9.2.1 | UC-F9.2 | BR-F9.2, BR-F9.3, BR-F9.4, BR-F9.5 | `features/trainer/pages/MemberPtPage.test.tsx › TC-F9.2.1-10l: đang chờ đặt mà rời trang, quay lại thì danh ` |
| TC-F9.2.1-11a | AC-F9.2.1-11 | US-F9.2.1 | UC-F9.2 | BR-F9.2, BR-F9.3, BR-F9.4, BR-F9.5 | `TrainerAvailabilityApiIntegrationTest#memberReadsTrainerAvailabilitiesAndInvalidCases` |
| TC-F9.2.1-11b | AC-F9.2.1-11 | US-F9.2.1 | UC-F9.2 | BR-F9.2, BR-F9.3, BR-F9.4, BR-F9.5 | `PtSessionBookingApiIntegrationTest#invalidInput` |
| TC-F9.2.1-11c | AC-F9.2.1-11 | US-F9.2.1 | UC-F9.2 | BR-F9.2, BR-F9.3, BR-F9.4, BR-F9.5 | `PtSessionBookingApiIntegrationTest#trainerNotFound` |
| TC-F9.2.1-11d | AC-F9.2.1-11 | US-F9.2.1 | UC-F9.2 | BR-F9.2, BR-F9.3, BR-F9.4, BR-F9.5 | `features/trainer/pages/MemberPtPage.test.tsx › TC-F9.2.1-11d: bấm Đặt buổi khi chưa nhập giờ thì nhắc nhập,` |
| TC-F9.2.1-11e | AC-F9.2.1-11 | US-F9.2.1 | UC-F9.2 | BR-F9.2, BR-F9.3, BR-F9.4, BR-F9.5 | `features/trainer/pages/MemberPtPage.test.tsx › TC-F9.2.1-11e: nhập năm 5 chữ số vào ngày tập thì báo ngày k` |
| TC-F9.2.1-12a | AC-F9.2.1-12 | US-F9.2.1 | UC-F9.2 | BR-F9.2, BR-F9.3, BR-F9.4, BR-F9.5 | `TrainerAvailabilityApiIntegrationTest#memberReadsTrainerAvailabilitiesAndInvalidCases` |
| TC-F9.2.1-12b | AC-F9.2.1-12 | US-F9.2.1 | UC-F9.2 | BR-F9.2, BR-F9.3, BR-F9.4, BR-F9.5 | `PtSessionBookingApiIntegrationTest#nonMemberIsForbidden` |
| TC-F9.2.1-12c | AC-F9.2.1-12 | US-F9.2.1 | UC-F9.2 | BR-F9.2, BR-F9.3, BR-F9.4, BR-F9.5 | `PtSessionBookingApiIntegrationTest#anonymousIs401` |
| TC-F9.2.1-13a | AC-F9.2.1-13 | US-F9.2.1 | UC-F9.2 | BR-F9.2, BR-F9.3, BR-F9.4, BR-F9.5 | `PtAuxiliaryApiIntegrationTest#memberListsActiveTrainers` |
| TC-F9.2.1-13b | AC-F9.2.1-13 | US-F9.2.1 | UC-F9.2 | BR-F9.2, BR-F9.3, BR-F9.4, BR-F9.5 | `PtAuxiliaryApiIntegrationTest#branchManagerListsOwnBranchTrainersOnly` |
| TC-F9.2.1-13c | AC-F9.2.1-13 | US-F9.2.1 | UC-F9.2 | BR-F9.2, BR-F9.3, BR-F9.4, BR-F9.5 | `PtAuxiliaryApiIntegrationTest#superAdminListsAllOrFilteredTrainers` |
| TC-F9.2.1-14a | AC-F9.2.1-14 | US-F9.2.1 | UC-F9.2 | BR-F9.2, BR-F9.3, BR-F9.4, BR-F9.5 | `PtAuxiliaryApiIntegrationTest#trainersEndpointRejectsUnauthorizedRoles` |
| TC-F9.2.1-14b | AC-F9.2.1-14 | US-F9.2.1 | UC-F9.2 | BR-F9.2, BR-F9.3, BR-F9.4, BR-F9.5 | `PtAuxiliaryApiIntegrationTest#trainersEndpointValidatesBranchId` |
| TC-F9.2.1-15a | AC-F9.2.1-15 | US-F9.2.1 | UC-F9.2 | BR-F9.2, BR-F18-11, BR-F9.3, BR-F9.4, BR-F9.5 | `features/trainer/pages/MemberPtPage.test.tsx › TC-F9.2.1-15a: gói PT toàn chuỗi hiện ô chọn chi nhánh và ch` |
| TC-F9.3.1-01a | AC-F9.3.1-01 | US-F9.3.1 | UC-F9.3 | BR-F9.6, BR-F9.7, BR-F9.8, BR-F9.9, BR-F9.18, BR-F9.19 | `PtSessionCompletionApiIntegrationTest#confirmSuccess` |
| TC-F9.3.1-01b | AC-F9.3.1-01 | US-F9.3.1 | UC-F9.3 | BR-F9.6, BR-F9.7, BR-F9.8, BR-F9.9, BR-F9.18, BR-F9.19 | `PtSessionCompletionApiIntegrationTest#notFound` |
| TC-F9.3.1-01b | AC-F9.3.1-01 | US-F9.3.1 | UC-F9.3 | BR-F9.6, BR-F9.7, BR-F9.8, BR-F9.9, BR-F9.18, BR-F9.19 | `features/trainer/pages/StaffPtSessionsPage.test.tsx › TC-F9.3.1-11b, TC-F9.3.1-01b, TC-F9.3.1-08b: quản lý mở tab ` |
| TC-F9.3.1-01c | AC-F9.3.1-01 | US-F9.3.1 | UC-F9.3 | BR-F9.6, BR-F9.7, BR-F9.8, BR-F9.9, BR-F9.18, BR-F9.19 | `features/trainer/pages/TrainerSchedulePage.test.tsx › TC-F9.3.1-01c: buổi PT đã tới giờ trong ngày có nút Đã diễn ` |
| TC-F9.3.1-01e | AC-F9.3.1-01 | US-F9.3.1 | UC-F9.3 | BR-F9.6, BR-F9.7, BR-F9.8, BR-F9.9, BR-F9.18, BR-F9.19 | `features/trainer/pages/TrainerSchedulePage.test.tsx › TC-F9.3.1-01e: đổi tuần khi đang chờ xác nhận thì tải lại đú` |
| TC-F9.3.1-01f | AC-F9.3.1-01 | US-F9.3.1 | UC-F9.3 | BR-F9.6, BR-F9.7, BR-F9.8, BR-F9.9, BR-F9.18, BR-F9.19 | `features/trainer/pages/TrainerSchedulePage.test.tsx › TC-F9.3.1-01f: buổi A đang chờ xác nhận thì vẫn khóa dù buổi` |
| TC-F9.3.1-01g | AC-F9.3.1-01 | US-F9.3.1 | UC-F9.3 | BR-F9.6, BR-F9.7, BR-F9.8, BR-F9.9, BR-F9.18, BR-F9.19 | `features/trainer/pages/TrainerSchedulePage.test.tsx › TC-F9.3.1-01g: chuyển màn rồi quay lại khi đang chờ xác nhận` |
| TC-F9.3.1-02a | AC-F9.3.1-02 | US-F9.3.1 | UC-F9.3 | BR-F9.8, BR-F9.6, BR-F9.7, BR-F9.9, BR-F9.18, BR-F9.19 | `PtCommissionTest#formula` |
| TC-F9.3.1-02b | AC-F9.3.1-02 | US-F9.3.1 | UC-F9.3 | BR-F9.8, BR-F9.6, BR-F9.7, BR-F9.9, BR-F9.18, BR-F9.19 | `PtCommissionTest#missingDataGivesZero` |
| TC-F9.3.1-02c | AC-F9.3.1-02 | US-F9.3.1 | UC-F9.3 | BR-F9.8, BR-F9.6, BR-F9.7, BR-F9.9, BR-F9.18, BR-F9.19 | `PtCommissionTest#invalidTotalSessions` |
| TC-F9.3.1-02d | AC-F9.3.1-02 | US-F9.3.1 | UC-F9.3 | BR-F9.8, BR-F9.6, BR-F9.7, BR-F9.9, BR-F9.18, BR-F9.19 | `PtSessionCompletionApiIntegrationTest#confirmSuccess` |
| TC-F9.3.1-02e | AC-F9.3.1-02 | US-F9.3.1 | UC-F9.3 | BR-F9.8, BR-F9.6, BR-F9.7, BR-F9.9, BR-F9.18, BR-F9.19 | `PtSessionCompletionApiIntegrationTest#commissionRoundsHalfUpAndIsFrozen` |
| TC-F9.3.1-02f | AC-F9.3.1-02 | US-F9.3.1 | UC-F9.3 | BR-F9.8, BR-F9.6, BR-F9.7, BR-F9.9, BR-F9.18, BR-F9.19 | `PtSessionCompletionApiIntegrationTest#commissionUsesNetPrice` |
| TC-F9.3.1-02g | AC-F9.3.1-02 | US-F9.3.1 | UC-F9.3 | BR-F9.8, BR-F9.6, BR-F9.7, BR-F9.9, BR-F9.18, BR-F9.19 | `PtSessionCompletionApiIntegrationTest#nullRateGivesZeroCommission` |
| TC-F9.3.1-03a | AC-F9.3.1-03 | US-F9.3.1 | UC-F9.3 | BR-F9.6, BR-F9.7, BR-F9.8, BR-F9.9, BR-F9.18, BR-F9.19 | `PtSessionCompletionApiIntegrationTest#beforeStartRejected` |
| TC-F9.3.1-03b | AC-F9.3.1-03 | US-F9.3.1 | UC-F9.3 | BR-F9.6, BR-F9.7, BR-F9.8, BR-F9.9, BR-F9.18, BR-F9.19 | `features/trainer/pages/TrainerSchedulePage.test.tsx › TC-F9.3.1-03b: buổi PT chưa tới giờ bắt đầu thì không hiện n` |
| TC-F9.3.1-03c | AC-F9.3.1-03 | US-F9.3.1 | UC-F9.3 | BR-F9.6, BR-F9.7, BR-F9.8, BR-F9.9, BR-F9.18, BR-F9.19 | `features/trainer/pages/TrainerSchedulePage.test.tsx › TC-F9.3.1-03c: trang mở sẵn tự hiện nút khi tới giờ bắt đầu ` |
| TC-F9.3.1-04a | AC-F9.3.1-04 | US-F9.3.1 | UC-F9.3 | BR-F9.6, BR-F9.7, BR-F9.8, BR-F9.9, BR-F9.18, BR-F9.19 | `PtSessionCompletionApiIntegrationTest#secondTimeRejected` |
| TC-F9.3.1-04b | AC-F9.3.1-04 | US-F9.3.1 | UC-F9.3 | BR-F9.6, BR-F9.7, BR-F9.8, BR-F9.9, BR-F9.18, BR-F9.19 | `PtSessionCompletionApiIntegrationTest#cancelledRejected` |
| TC-F9.3.1-04c | AC-F9.3.1-04 | US-F9.3.1 | UC-F9.3 | BR-F9.6, BR-F9.7, BR-F9.8, BR-F9.9, BR-F9.18, BR-F9.19 | `PtSessionCompletionApiIntegrationTest#leftoverSessionOnUsedUpPackage` |
| TC-F9.3.1-04d | AC-F9.3.1-04 | US-F9.3.1 | UC-F9.3 | BR-F9.6, BR-F9.7, BR-F9.8, BR-F9.9, BR-F9.18, BR-F9.19 | `features/trainer/pages/TrainerSchedulePage.test.tsx › TC-F9.3.1-04d: xác nhận xong mà lịch mới chưa về thì buổi đã` |
| TC-F9.3.1-05a | AC-F9.3.1-05 | US-F9.3.1 | UC-F9.3 | BR-F9.6, BR-F9.7, BR-F9.8, BR-F9.9, BR-F9.18, BR-F9.19 | `PtSessionCompletionConcurrencyIntegrationTest#sessionCompletedWhileWaitingIs409` |
| TC-F9.3.1-05b | AC-F9.3.1-05 | US-F9.3.1 | UC-F9.3 | BR-F9.6, BR-F9.7, BR-F9.8, BR-F9.9, BR-F9.18, BR-F9.19 | `PtSessionCompletionConcurrencyIntegrationTest#doubleConfirmRace` |
| TC-F9.3.1-05c | AC-F9.3.1-05 | US-F9.3.1 | UC-F9.3 | BR-F9.6, BR-F9.7, BR-F9.8, BR-F9.9, BR-F9.18, BR-F9.19 | `PtSessionCompletionConcurrencyIntegrationTest#confirmVersusNoShowRace` |
| TC-F9.3.1-05d | AC-F9.3.1-05 | US-F9.3.1 | UC-F9.3 | BR-F9.6, BR-F9.7, BR-F9.8, BR-F9.9, BR-F9.18, BR-F9.19 | `PtSessionCompletionConcurrencyIntegrationTest#lastSessionRace` |
| TC-F9.3.1-05e | AC-F9.3.1-05 | US-F9.3.1 | UC-F9.3 | BR-F9.6, BR-F9.7, BR-F9.8, BR-F9.9, BR-F9.18, BR-F9.19 | `PtSessionCompletionConcurrencyIntegrationTest#confirmLastRacesMemberCancellingFuture` |
| TC-F9.3.1-05f | AC-F9.3.1-05 | US-F9.3.1 | UC-F9.3 | BR-F9.6, BR-F9.7, BR-F9.8, BR-F9.9, BR-F9.18, BR-F9.19 | `features/trainer/pages/TrainerSchedulePage.test.tsx › TC-F9.3.1-05f: thao tác khác vừa cập nhật buổi (409) thì hiệ` |
| TC-F9.3.1-05g | AC-F9.3.1-05 | US-F9.3.1 | UC-F9.3 | BR-F9.6, BR-F9.7, BR-F9.8, BR-F9.9, BR-F9.18, BR-F9.19 | `features/trainer/pages/TrainerSchedulePage.test.tsx › TC-F9.3.1-05g: yêu cầu xác nhận bị từ chối (409) lúc đang ở ` |
| TC-F9.3.1-05h | AC-F9.3.1-05 | US-F9.3.1 | UC-F9.3 | BR-F9.6, BR-F9.7, BR-F9.8, BR-F9.9, BR-F9.18, BR-F9.19 | `features/trainer/pages/TrainerSchedulePage.test.tsx › TC-F9.3.1-05h: xác nhận bị từ chối mà lịch mới chưa về thì b` |
| TC-F9.3.1-05i | AC-F9.3.1-05 | US-F9.3.1 | UC-F9.3 | BR-F9.6, BR-F9.7, BR-F9.8, BR-F9.9, BR-F9.18, BR-F9.19 | `features/trainer/pages/TrainerSchedulePage.test.tsx › TC-F9.3.1-05i: hai buổi cùng bị từ chối thì hiện đủ thông bá` |
| TC-F9.3.1-06a | AC-F9.3.1-06 | US-F9.3.1 | UC-F9.3 | BR-F9.7, BR-F9.6, BR-F9.8, BR-F9.9, BR-F9.18, BR-F9.19 | `PtSessionCompletionApiIntegrationTest#lastSessionExpiresAndPullsNextPackage` |
| TC-F9.3.1-06b | AC-F9.3.1-06 | US-F9.3.1 | UC-F9.3 | BR-F9.7, BR-F9.6, BR-F9.8, BR-F9.9, BR-F9.18, BR-F9.19 | `PtSessionCompletionApiIntegrationTest#overdueUpcomingKeepsItsDates` |
| TC-F9.3.1-06c | AC-F9.3.1-06 | US-F9.3.1 | UC-F9.3 | BR-F9.7, BR-F9.6, BR-F9.8, BR-F9.9, BR-F9.18, BR-F9.19 | `PtSessionCompletionApiIntegrationTest#noShowOnLastSessionPullsNextPackage` |
| TC-F9.3.1-06d | AC-F9.3.1-06 | US-F9.3.1 | UC-F9.3 | BR-F9.7, BR-F9.6, BR-F9.8, BR-F9.9, BR-F9.18, BR-F9.19 | `PtSessionCompletionApiIntegrationTest#futureSessionsMoveToNextPackage` |
| TC-F9.3.1-06e | AC-F9.3.1-06 | US-F9.3.1 | UC-F9.3 | BR-F9.7, BR-F9.6, BR-F9.8, BR-F9.9, BR-F9.18, BR-F9.19 | `PtSessionCompletionApiIntegrationTest#extraSessionsCancelledWhenNextPackageTooSmall` |
| TC-F9.3.1-06f | AC-F9.3.1-06 | US-F9.3.1 | UC-F9.3 | BR-F9.7, BR-F9.6, BR-F9.8, BR-F9.9, BR-F9.18, BR-F9.19 | `PtSessionCompletionApiIntegrationTest#sessionsBeyondNextPackageEndAreCancelled` |
| TC-F9.3.1-06g | AC-F9.3.1-06 | US-F9.3.1 | UC-F9.3 | BR-F9.7, BR-F9.6, BR-F9.8, BR-F9.9, BR-F9.18, BR-F9.19 | `PtSessionCompletionApiIntegrationTest#pastUnconfirmedSessionLeftAlone` |
| TC-F9.3.1-06h | AC-F9.3.1-06 | US-F9.3.1 | UC-F9.3 | BR-F9.7, BR-F9.6, BR-F9.8, BR-F9.9, BR-F9.18, BR-F9.19 | `PtSessionCompletionApiIntegrationTest#otherMembersSessionsUntouched` |
| TC-F9.3.1-07a | AC-F9.3.1-07 | US-F9.3.1 | UC-F9.3 | BR-F9.6, BR-F9.7, BR-F9.8, BR-F9.9, BR-F9.18, BR-F9.19 | `PtSessionCompletionApiIntegrationTest#lastSessionWithoutNextPackage` |
| TC-F9.3.1-07b | AC-F9.3.1-07 | US-F9.3.1 | UC-F9.3 | BR-F9.6, BR-F9.7, BR-F9.8, BR-F9.9, BR-F9.18, BR-F9.19 | `PtSessionCompletionApiIntegrationTest#futureSessionsCancelledWithoutNextPackage` |
| TC-F9.3.1-08a | AC-F9.3.1-08 | US-F9.3.1 | UC-F9.3 | BR-F9.18, BR-F9.8, BR-F9.6, BR-F9.7, BR-F9.9, BR-F9.19 | `PtSessionCompletionApiIntegrationTest#noShowDeductsWithoutCommission` |
| TC-F9.3.1-08b | AC-F9.3.1-08 | US-F9.3.1 | UC-F9.3 | BR-F9.18, BR-F9.8, BR-F9.6, BR-F9.7, BR-F9.9, BR-F9.19 | `PtSessionCompletionApiIntegrationTest#noShowOnLastSessionPullsNextPackage` |
| TC-F9.3.1-08b | AC-F9.3.1-08 | US-F9.3.1 | UC-F9.3 | BR-F9.18, BR-F9.8, BR-F9.6, BR-F9.7, BR-F9.9, BR-F9.19 | `features/trainer/pages/StaffPtSessionsPage.test.tsx › TC-F9.3.1-11b, TC-F9.3.1-01b, TC-F9.3.1-08b: quản lý mở tab ` |
| TC-F9.3.1-08c | AC-F9.3.1-08 | US-F9.3.1 | UC-F9.3 | BR-F9.18, BR-F9.8, BR-F9.6, BR-F9.7, BR-F9.9, BR-F9.19 | `PtSessionCompletionApiIntegrationTest#managerNoShowAfterDeadline` |
| TC-F9.3.1-08d | AC-F9.3.1-08 | US-F9.3.1 | UC-F9.3 | BR-F9.18, BR-F9.8, BR-F9.6, BR-F9.7, BR-F9.9, BR-F9.19 | `features/trainer/pages/TrainerSchedulePage.test.tsx › TC-F9.3.1-08d: nút Hội viên vắng gọi PATCH no-show và báo đã` |
| TC-F9.3.1-08e | AC-F9.3.1-08 | US-F9.3.1 | UC-F9.3 | BR-F9.18, BR-F9.8, BR-F9.6, BR-F9.7, BR-F9.9, BR-F9.19 | `features/trainer/pages/TrainerSchedulePage.test.tsx › TC-F9.3.1-08e: buổi A xong trong lúc hộp thoại ghi vắng của ` |
| TC-F9.3.1-09a | AC-F9.3.1-09 | US-F9.3.1 | UC-F9.3 | BR-F9.19, BR-F9.6, BR-F9.7, BR-F9.8, BR-F9.9, BR-F9.18 | `PtSessionCompletionApiIntegrationTest#trainerAt2359Allowed` |
| TC-F9.3.1-09b | AC-F9.3.1-09 | US-F9.3.1 | UC-F9.3 | BR-F9.19, BR-F9.6, BR-F9.7, BR-F9.8, BR-F9.9, BR-F9.18 | `PtSessionCompletionApiIntegrationTest#trainerAtMidnightRejected` |
| TC-F9.3.1-09c | AC-F9.3.1-09 | US-F9.3.1 | UC-F9.3 | BR-F9.19, BR-F9.6, BR-F9.7, BR-F9.8, BR-F9.9, BR-F9.18 | `PtSessionCompletionApiIntegrationTest#managerAfterDeadlineAllowedWithAudit` |
| TC-F9.3.1-09d | AC-F9.3.1-09 | US-F9.3.1 | UC-F9.3 | BR-F9.19, BR-F9.6, BR-F9.7, BR-F9.8, BR-F9.9, BR-F9.18 | `PtSessionCompletionApiIntegrationTest#managerNoShowAfterDeadline` |
| TC-F9.3.1-09e | AC-F9.3.1-09 | US-F9.3.1 | UC-F9.3 | BR-F9.19, BR-F9.6, BR-F9.7, BR-F9.8, BR-F9.9, BR-F9.18 | `PtSessionCompletionApiIntegrationTest#managerConfirmsOnPackageExpiredByDate` |
| TC-F9.3.1-09f | AC-F9.3.1-09 | US-F9.3.1 | UC-F9.3 | BR-F9.19, BR-F9.6, BR-F9.7, BR-F9.8, BR-F9.9, BR-F9.18 | `features/trainer/pages/TrainerSchedulePage.test.tsx › TC-F9.3.1-09f: buổi PT BOOKED đã qua 23:59 ngày tập thì ẩn n` |
| TC-F9.3.1-09g | AC-F9.3.1-09 | US-F9.3.1 | UC-F9.3 | BR-F9.19, BR-F9.6, BR-F9.7, BR-F9.8, BR-F9.9, BR-F9.18 | `features/trainer/pages/TrainerSchedulePage.test.tsx › TC-F9.3.1-09g: hộp thoại xác nhận mở trước 00:00 mà bấm sau ` |
| TC-F9.3.1-09h | AC-F9.3.1-09 | US-F9.3.1 | UC-F9.3 | BR-F9.19, BR-F9.6, BR-F9.7, BR-F9.8, BR-F9.9, BR-F9.18 | `features/trainer/pages/TrainerSchedulePage.test.tsx › TC-F9.3.1-09h: hộp thoại ghi vắng mở trước 00:00 mà bấm sau ` |
| TC-F9.3.1-10a | AC-F9.3.1-10 | US-F9.3.1 | UC-F9.3 | BR-F9.9, BR-F9.6, BR-F9.7, BR-F9.8, BR-F9.18, BR-F9.19 | `PtSessionCompletionApiIntegrationTest#otherTrainerForbidden` |
| TC-F9.3.1-10b | AC-F9.3.1-10 | US-F9.3.1 | UC-F9.3 | BR-F9.9, BR-F9.6, BR-F9.7, BR-F9.8, BR-F9.18, BR-F9.19 | `PtSessionCompletionApiIntegrationTest#otherBranchManagerForbidden` |
| TC-F9.3.1-10c | AC-F9.3.1-10 | US-F9.3.1 | UC-F9.3 | BR-F9.9, BR-F9.6, BR-F9.7, BR-F9.8, BR-F9.18, BR-F9.19 | `PtSessionCompletionApiIntegrationTest#otherRolesForbidden` |
| TC-F9.3.1-11a | AC-F9.3.1-11 | US-F9.3.1 | UC-F9.3 | BR-F9.19, BR-F9.6, BR-F9.7, BR-F9.8, BR-F9.9, BR-F9.18 | `PtAuxiliaryApiIntegrationTest#managerListsOverdueUnconfirmedPtSessions` |
| TC-F9.3.1-11b | AC-F9.3.1-11 | US-F9.3.1 | UC-F9.3 | BR-F9.19, BR-F9.6, BR-F9.7, BR-F9.8, BR-F9.9, BR-F9.18 | `PtAuxiliaryApiIntegrationTest#sameDaySessionBeforeMidnightIsNotOverdue` |
| TC-F9.3.1-11b | AC-F9.3.1-11 | US-F9.3.1 | UC-F9.3 | BR-F9.19, BR-F9.6, BR-F9.7, BR-F9.8, BR-F9.9, BR-F9.18 | `features/trainer/pages/StaffPtSessionsPage.test.tsx › TC-F9.3.1-11b, TC-F9.3.1-01b, TC-F9.3.1-08b: quản lý mở tab ` |
| TC-F9.3.1-12a | AC-F9.3.1-12 | US-F9.3.1 | UC-F9.3 | BR-F9.19, BR-F9.6, BR-F9.7, BR-F9.8, BR-F9.9, BR-F9.18 | `PtAuxiliaryApiIntegrationTest#overdueEndpointRestrictsToBranchManager` |
| TC-F9.3.1-12b | AC-F9.3.1-12 | US-F9.3.1 | UC-F9.3 | BR-F9.19, BR-F9.6, BR-F9.7, BR-F9.8, BR-F9.9, BR-F9.18 | `features/trainer/pages/StaffPtSessionsPage.test.tsx › TC-F9.7.1-13b, TC-F9.7.1-04b, TC-F9.3.1-12b: lễ tân xem buổi` |
| TC-F9.4.1-01a | AC-F9.4.1-01 | US-F9.4.1 | UC-F9.4 | BR-F9.10 | `WorkoutPlanApiIntegrationTest#createSuccess` |
| TC-F9.4.1-01b | AC-F9.4.1-01 | US-F9.4.1 | UC-F9.4 | BR-F9.10 | `WorkoutPlanApiIntegrationTest#datesAreOptional` |
| TC-F9.4.1-01c | AC-F9.4.1-01 | US-F9.4.1 | UC-F9.4 | BR-F9.10 | `WorkoutPlanApiIntegrationTest#listPlans` |
| TC-F9.4.1-01d | AC-F9.4.1-01 | US-F9.4.1 | UC-F9.4 | BR-F9.10 | `TrainerStudentAccessIntegrationTest#ptSessionNotCancelledCounts` |
| TC-F9.4.1-01e | AC-F9.4.1-01 | US-F9.4.1 | UC-F9.4 | BR-F9.10 | `TrainerStudentAccessIntegrationTest#futureBookedPtSessionAllowsAccessAndListsStudent` |
| TC-F9.4.1-01f | AC-F9.4.1-01 | US-F9.4.1 | UC-F9.4 | BR-F9.10 | `TrainerStudentAccessIntegrationTest#otherBranchButTaughtIsAllowed` |
| TC-F9.4.1-01g | AC-F9.4.1-01 | US-F9.4.1 | UC-F9.4 | BR-F9.10 | `TrainerStudentAccessIntegrationTest#myStudents` |
| TC-F9.4.1-01h | AC-F9.4.1-01 | US-F9.4.1 | UC-F9.4 | BR-F9.10 | `features/trainer/pages/TrainerStudentsPage.test.tsx › TC-F9.4.1-01h: chọn học viên, xem và tạo giáo án, lỗi 400 dư` |
| TC-F9.4.1-01i | AC-F9.4.1-01 | US-F9.4.1 | UC-F9.4 | BR-F9.10 | `features/trainer/pages/TrainerStudentsPage.test.tsx › TC-F9.4.1-01i: phụ đề nói đúng phạm vi học viên là người có ` |
| TC-F9.4.1-03a | AC-F9.4.1-03 | US-F9.4.1 | UC-F9.4 | BR-F9.10 | `WorkoutPlanApiIntegrationTest#notTeachingIs403` |
| TC-F9.4.1-03b | AC-F9.4.1-03 | US-F9.4.1 | UC-F9.4 | BR-F9.10 | `WorkoutPlanApiIntegrationTest#listForbidden` |
| TC-F9.4.1-03c | AC-F9.4.1-03 | US-F9.4.1 | UC-F9.4 | BR-F9.10 | `TrainerStudentAccessIntegrationTest#cancelledPtSessionDoesNotCount` |
| TC-F9.4.1-03d | AC-F9.4.1-03 | US-F9.4.1 | UC-F9.4 | BR-F9.10 | `TrainerStudentAccessIntegrationTest#classBookingDoesNotGrantAccess` |
| TC-F9.4.1-03e | AC-F9.4.1-03 | US-F9.4.1 | UC-F9.4 | BR-F9.10 | `TrainerStudentAccessIntegrationTest#substituteClassTeacherDoesNotGrantAccess` |
| TC-F9.4.1-03f | AC-F9.4.1-03 | US-F9.4.1 | UC-F9.4 | BR-F9.10 | `TrainerStudentAccessIntegrationTest#classOnlyStudentForbiddenAcrossAllHealthApis` |
| TC-F9.4.1-03g | AC-F9.4.1-03 | US-F9.4.1 | UC-F9.4 | BR-F9.10 | `TrainerStudentAccessIntegrationTest#otherTrainersStudentIsForbidden` |
| TC-F9.4.1-04a | AC-F9.4.1-04 | US-F9.4.1 | UC-F9.4 | BR-F9.10 | `WorkoutPlanApiIntegrationTest#notFoundAndOtherBranch` |
| TC-F9.4.1-04b | AC-F9.4.1-04 | US-F9.4.1 | UC-F9.4 | BR-F9.10 | `TrainerStudentAccessIntegrationTest#missingOrSoftDeletedIs404` |
| TC-F9.4.1-04c | AC-F9.4.1-04 | US-F9.4.1 | UC-F9.4 | BR-F9.10 | `TrainerStudentAccessIntegrationTest#otherBranchNotTaughtIs404` |
| TC-F9.4.1-05a | AC-F9.4.1-05 | US-F9.4.1 | UC-F9.4 | BR-F9.10 | `WorkoutPlanApiIntegrationTest#invalidInput` |
| TC-F9.4.1-05b | AC-F9.4.1-05 | US-F9.4.1 | UC-F9.4 | BR-F9.10 | `WorkoutPlanApiIntegrationTest#endBeforeStart` |
| TC-F9.4.1-06a | AC-F9.4.1-06 | US-F9.4.1 | UC-F9.4 | BR-F9.10 | `WorkoutPlanApiIntegrationTest#otherRolesForbidden` |
| TC-F9.4.1-06b | AC-F9.4.1-06 | US-F9.4.1 | UC-F9.4 | BR-F9.10 | `TrainerStudentAccessIntegrationTest#studentsEmptyAndRoles` |
| TC-F9.5.1-01a | AC-F9.5.1-01 | US-F9.5.1 | UC-F9.5 | BR-F9.10, BR-F9.11 | `WorkoutLogApiIntegrationTest#createWithoutSession` |
| TC-F9.5.1-01b | AC-F9.5.1-01 | US-F9.5.1 | UC-F9.5 | BR-F9.10, BR-F9.11 | `WorkoutLogApiIntegrationTest#minimalValid` |
| TC-F9.5.1-01c | AC-F9.5.1-01 | US-F9.5.1 | UC-F9.5 | BR-F9.10, BR-F9.11 | `features/trainer/pages/TrainerStudentsPage.test.tsx › TC-F9.5.1-01c: thêm nhật ký tập, hiển thị lỗi 400 dưới đúng ` |
| TC-F9.5.1-02a | AC-F9.5.1-02 | US-F9.5.1 | UC-F9.5 | BR-F9.10, BR-F9.11 | `BodyMetricApiIntegrationTest#trainerRecordsIgnoringClientRecordedBy` |
| TC-F9.5.1-03a | AC-F9.5.1-03 | US-F9.5.1 | UC-F9.5 | BR-F9.10, BR-F9.11 | `WorkoutLogApiIntegrationTest#createWithDoneSessionSameVnDay` |
| TC-F9.5.1-03b | AC-F9.5.1-03 | US-F9.5.1 | UC-F9.5 | BR-F9.10, BR-F9.11 | `WorkoutLogApiIntegrationTest#sessionDateMismatch` |
| TC-F9.5.1-03c | AC-F9.5.1-03 | US-F9.5.1 | UC-F9.5 | BR-F9.10, BR-F9.11 | `WorkoutLogApiIntegrationTest#sessionNotDone` |
| TC-F9.5.1-03d | AC-F9.5.1-03 | US-F9.5.1 | UC-F9.5 | BR-F9.10, BR-F9.11 | `WorkoutLogApiIntegrationTest#sessionNotBelonging` |
| TC-F9.5.1-03e | AC-F9.5.1-03 | US-F9.5.1 | UC-F9.5 | BR-F9.10, BR-F9.11 | `features/trainer/pages/TrainerStudentsPage.test.tsx › TC-F9.5.1-03e: mở trang không truyền now thì chỉ tải lịch bu` |
| TC-F9.5.1-04a | AC-F9.5.1-04 | US-F9.5.1 | UC-F9.5 | BR-F9.10, BR-F9.11 | `WorkoutLogApiIntegrationTest#futureDate` |
| TC-F9.5.1-04b | AC-F9.5.1-04 | US-F9.5.1 | UC-F9.5 | BR-F9.10, BR-F9.11 | `WorkoutLogApiIntegrationTest#invalidInput` |
| TC-F9.5.1-05a | AC-F9.5.1-05 | US-F9.5.1 | UC-F9.5 | BR-F9.10, BR-F9.11 | `WorkoutLogApiIntegrationTest#forbiddenAndNotFound` |
| TC-F9.5.1-06a | AC-F9.5.1-06 | US-F9.5.1 | UC-F9.5 | BR-F9.10, BR-F9.11 | `WorkoutLogApiIntegrationTest#otherRolesForbidden` |
| TC-F9.5.1-07a | AC-F9.5.1-07 | US-F9.5.1 | UC-F9.5 | BR-F9.10, BR-F9.11 | `features/trainer/pages/TrainerStudentsPage.test.tsx › TC-F9.5.1-07a: mở tab Nhật ký tập hiện nhật ký 30 ngày gần n` |
| TC-F9.5.1-07b | AC-F9.5.1-07 | US-F9.5.1 | UC-F9.5 | BR-F9.10, BR-F9.11 | `features/trainer/pages/TrainerStudentsPage.test.tsx › TC-F9.5.1-07b: tab Nhật ký tập không có dữ liệu 30 ngày gần ` |
| TC-F9.6.1-01a | AC-F9.6.1-01 | US-F9.6.1 | UC-F9.6 | BR-F9.12, BR-F9.10, BR-F9.13 | `ProgressApiIntegrationTest#memberSeesOnlyOwn` |
| TC-F9.6.1-01b | AC-F9.6.1-01 | US-F9.6.1 | UC-F9.6 | BR-F9.12, BR-F9.10, BR-F9.13 | `features/trainer/pages/MemberPtPage.test.tsx › TC-F9.6.1-01b: tab tiến độ đọc tiến độ của chính hội viên` |
| TC-F9.6.1-02a | AC-F9.6.1-02 | US-F9.6.1 | UC-F9.6 | BR-F9.10, BR-F9.12, BR-F9.13 | `ProgressApiIntegrationTest#trainerSeesStudentProgress` |
| TC-F9.6.1-02b | AC-F9.6.1-02 | US-F9.6.1 | UC-F9.6 | BR-F9.10, BR-F9.12, BR-F9.13 | `ProgressApiIntegrationTest#defaultRange` |
| TC-F9.6.1-03a | AC-F9.6.1-03 | US-F9.6.1 | UC-F9.6 | BR-F9.10, BR-F9.12, BR-F9.13 | `ProgressApiIntegrationTest#trainerScope` |
| TC-F9.6.1-04a | AC-F9.6.1-04 | US-F9.6.1 | UC-F9.6 | BR-F9.10, BR-F9.12, BR-F9.13 | `ProgressApiIntegrationTest#emptyProgress` |
| TC-F9.6.1-04b | AC-F9.6.1-04 | US-F9.6.1 | UC-F9.6 | BR-F9.10, BR-F9.12, BR-F9.13 | `features/trainer/pages/TrainerStudentsPage.test.tsx › TC-F9.6.1-04b: biểu đồ tiến độ rỗng hiện chưa có dữ liệu, có` |
| TC-F9.6.1-05a | AC-F9.6.1-05 | US-F9.6.1 | UC-F9.6 | BR-F9.10, BR-F9.12, BR-F9.13 | `ProgressApiIntegrationTest#invalidRange` |
| TC-F9.6.1-05b | AC-F9.6.1-05 | US-F9.6.1 | UC-F9.6 | BR-F9.10, BR-F9.12, BR-F9.13 | `features/trainer/pages/TrainerStudentsPage.test.tsx › TC-F9.6.1-05b: khoảng ngày ngược hoặc quá dài hiện lỗi 400 d` |
| TC-F9.6.1-06a | AC-F9.6.1-06 | US-F9.6.1 | UC-F9.6 | BR-F9.13, BR-F9.10, BR-F9.12 | `ProgressApiIntegrationTest#rawDataOnly` |
| TC-F9.6.1-07a | AC-F9.6.1-07 | US-F9.6.1 | UC-F9.6 | BR-F9.10, BR-F9.12, BR-F9.13 | `ProgressApiIntegrationTest#otherRoles` |
| TC-F9.7.1-01a | AC-F9.7.1-01 | US-F9.7.1 | UC-F9.7 | BR-F9.16, BR-F9.17 | `PtSessionCancelApiIntegrationTest#memberCancelsAtExactlyTwelveHours` |
| TC-F9.7.1-01b | AC-F9.7.1-01 | US-F9.7.1 | UC-F9.7 | BR-F9.16, BR-F9.17 | `features/trainer/pages/MemberPtPage.test.tsx › TC-F9.7.1-01b: hủy buổi phải xác nhận rồi tải lại danh sách` |
| TC-F9.7.1-01c | AC-F9.7.1-01 | US-F9.7.1 | UC-F9.7 | BR-F9.16, BR-F9.17 | `features/trainer/pages/MemberPtPage.test.tsx › TC-F9.7.1-01c: đặt và hủy cùng đang chờ, đặt xong trước thì ` |
| TC-F9.7.1-01d | AC-F9.7.1-01 | US-F9.7.1 | UC-F9.7 | BR-F9.16, BR-F9.17 | `features/trainer/pages/MemberPtPage.test.tsx › TC-F9.7.1-01d: rời tab rồi quay lại khi đang chờ hủy thì dan` |
| TC-F9.7.1-01e | AC-F9.7.1-01 | US-F9.7.1 | UC-F9.7 | BR-F9.16, BR-F9.17 | `features/trainer/pages/MemberPtPage.test.tsx › TC-F9.7.1-01e: buổi A hủy xong trong lúc hộp thoại hủy của b` |
| TC-F9.7.1-01f | AC-F9.7.1-01 | US-F9.7.1 | UC-F9.7 | BR-F9.16, BR-F9.17 | `features/trainer/pages/MemberPtPage.test.tsx › TC-F9.7.1-01f: hai buổi cùng đang chờ hủy thì mỗi buổi khóa ` |
| TC-F9.7.1-02a | AC-F9.7.1-02 | US-F9.7.1 | UC-F9.7 | BR-F9.16, BR-F9.17 | `PtSessionCancelApiIntegrationTest#memberCancelsAtExactlyTwelveHours` |
| TC-F9.7.1-02b | AC-F9.7.1-02 | US-F9.7.1 | UC-F9.7 | BR-F9.16, BR-F9.17 | `PtSessionCancelApiIntegrationTest#memberCancelsTooLate` |
| TC-F9.7.1-02c | AC-F9.7.1-02 | US-F9.7.1 | UC-F9.7 | BR-F9.16, BR-F9.17 | `PtSessionCancelApiIntegrationTest#lateCancelMessageDependsOnRole` |
| TC-F9.7.1-02d | AC-F9.7.1-02 | US-F9.7.1 | UC-F9.7 | BR-F9.16, BR-F9.17 | `features/trainer/pages/MemberPtPage.test.tsx › TC-F9.7.1-02d: hủy sát giờ hiện nguyên câu của API` |
| TC-F9.7.1-02e | AC-F9.7.1-02 | US-F9.7.1 | UC-F9.7 | BR-F9.16, BR-F9.17 | `features/trainer/pages/MemberPtPage.test.tsx › TC-F9.7.1-02e: hủy buổi A bị từ chối rồi gửi hủy buổi B thì ` |
| TC-F9.7.1-02f | AC-F9.7.1-02 | US-F9.7.1 | UC-F9.7 | BR-F9.16, BR-F9.17 | `features/trainer/pages/MemberPtPage.test.tsx › TC-F9.7.1-02f: kết quả hủy của nhiều buổi thì mỗi câu ghi rõ` |
| TC-F9.7.1-03a | AC-F9.7.1-03 | US-F9.7.1 | UC-F9.7 | BR-F9.16, BR-F9.17 | `PtSessionCancelApiIntegrationTest#cancelLeadReadsBranchConfig` |
| TC-F9.7.1-04a | AC-F9.7.1-04 | US-F9.7.1 | UC-F9.7 | BR-F9.16, BR-F9.17 | `PtSessionCancelApiIntegrationTest#receptionistCancelsOnBehalf` |
| TC-F9.7.1-04b | AC-F9.7.1-04 | US-F9.7.1 | UC-F9.7 | BR-F9.16, BR-F9.17 | `PtSessionCancelApiIntegrationTest#lateCancelMessageDependsOnRole` |
| TC-F9.7.1-04b | AC-F9.7.1-04 | US-F9.7.1 | UC-F9.7 | BR-F9.16, BR-F9.17 | `features/trainer/pages/StaffPtSessionsPage.test.tsx › TC-F9.7.1-13b, TC-F9.7.1-04b, TC-F9.3.1-12b: lễ tân xem buổi` |
| TC-F9.7.1-05a | AC-F9.7.1-05 | US-F9.7.1 | UC-F9.7 | BR-F9.17, BR-F9.16 | `PtSessionCancelApiIntegrationTest#managerCancelsWithReason` |
| TC-F9.7.1-05b | AC-F9.7.1-05 | US-F9.7.1 | UC-F9.7 | BR-F9.17, BR-F9.16 | `features/trainer/pages/StaffPtSessionsPage.test.tsx › TC-F9.7.1-05b, TC-F9.7.1-06b: quản lý chi nhánh hủy hộ bắt b` |
| TC-F9.7.1-06a | AC-F9.7.1-06 | US-F9.7.1 | UC-F9.7 | BR-F9.17, BR-F9.16 | `PtSessionCancelApiIntegrationTest#managerBlankReason` |
| TC-F9.7.1-06b | AC-F9.7.1-06 | US-F9.7.1 | UC-F9.7 | BR-F9.17, BR-F9.16 | `PtSessionCancelApiIntegrationTest#managerNoBody` |
| TC-F9.7.1-06b | AC-F9.7.1-06 | US-F9.7.1 | UC-F9.7 | BR-F9.17, BR-F9.16 | `features/trainer/pages/StaffPtSessionsPage.test.tsx › TC-F9.7.1-05b, TC-F9.7.1-06b: quản lý chi nhánh hủy hộ bắt b` |
| TC-F9.7.1-06c | AC-F9.7.1-06 | US-F9.7.1 | UC-F9.7 | BR-F9.17, BR-F9.16 | `PtSessionCancelApiIntegrationTest#managerWithoutReasonGetsNotFoundOrForbiddenFirst` |
| TC-F9.7.1-07a | AC-F9.7.1-07 | US-F9.7.1 | UC-F9.7 | BR-F9.16, BR-F9.17 | `PtSessionCancelApiIntegrationTest#managerAtStartTime` |
| TC-F9.7.1-08a | AC-F9.7.1-08 | US-F9.7.1 | UC-F9.7 | BR-F9.16, BR-F9.17 | `PtSessionCancelApiIntegrationTest#notBooked` |
| TC-F9.7.1-08b | AC-F9.7.1-08 | US-F9.7.1 | UC-F9.7 | BR-F9.16, BR-F9.17 | `features/trainer/pages/MemberPtPage.test.tsx › TC-F9.7.1-08b: hủy xong mà danh sách mới chưa về thì buổi đã` |
| TC-F9.7.1-09a | AC-F9.7.1-09 | US-F9.7.1 | UC-F9.7 | BR-F9.17, BR-F9.16 | `PtSessionCancelApiIntegrationTest#trainerAndOwnerForbidden` |
| TC-F9.7.1-10a | AC-F9.7.1-10 | US-F9.7.1 | UC-F9.7 | BR-F9.16, BR-F9.17 | `PtSessionCancelApiIntegrationTest#trainerAndOwnerForbidden` |
| TC-F9.7.1-10b | AC-F9.7.1-10 | US-F9.7.1 | UC-F9.7 | BR-F9.16, BR-F9.17 | `PtSessionCancelApiIntegrationTest#memberCannotCancelOthers` |
| TC-F9.7.1-10c | AC-F9.7.1-10 | US-F9.7.1 | UC-F9.7 | BR-F9.16, BR-F9.17 | `PtSessionCancelApiIntegrationTest#otherBranchStaffForbidden` |
| TC-F9.7.1-10d | AC-F9.7.1-10 | US-F9.7.1 | UC-F9.7 | BR-F9.16, BR-F9.17 | `PtSessionCancelApiIntegrationTest#notFound` |
| TC-F9.7.1-10e | AC-F9.7.1-10 | US-F9.7.1 | UC-F9.7 | BR-F9.16, BR-F9.17 | `PtSessionCancelApiIntegrationTest#managerWithoutReasonGetsNotFoundOrForbiddenFirst` |
| TC-F9.7.1-11a | AC-F9.7.1-11 | US-F9.7.1 | UC-F9.7 | BR-F9.16, BR-F9.17 | `PtSessionConcurrencyIntegrationTest#doubleCancelRace` |
| TC-F9.7.1-11b | AC-F9.7.1-11 | US-F9.7.1 | UC-F9.7 | BR-F9.16, BR-F9.17 | `features/trainer/pages/MemberPtPage.test.tsx › TC-F9.7.1-11b: đang chờ hủy mà chuyển tab rồi quay lại thì b` |
| TC-F9.7.1-11c | AC-F9.7.1-11 | US-F9.7.1 | UC-F9.7 | BR-F9.16, BR-F9.17 | `features/trainer/pages/MemberPtPage.test.tsx › TC-F9.7.1-11c: đang chờ hủy mà rời trang rồi quay lại thì bu` |
| TC-F9.7.1-11d | AC-F9.7.1-11 | US-F9.7.1 | UC-F9.7 | BR-F9.16, BR-F9.17 | `features/trainer/pages/MemberPtPage.test.tsx › TC-F9.7.1-11d: hủy bị từ chối (409) mà danh sách mới chưa về` |
| TC-F9.7.1-12a | AC-F9.7.1-12 | US-F9.7.1 | UC-F9.7 | BR-F9.16, BR-F9.17 | `PtAuxiliaryApiIntegrationTest#memberListsOwnPtSessionsWithOptionalDateRange` |
| TC-F9.7.1-12b | AC-F9.7.1-12 | US-F9.7.1 | UC-F9.7 | BR-F9.16, BR-F9.17 | `PtAuxiliaryApiIntegrationTest#memberPtSessionsValidatesDateRange` |
| TC-F9.7.1-12c | AC-F9.7.1-12 | US-F9.7.1 | UC-F9.7 | BR-F9.16, BR-F9.17 | `PtAuxiliaryApiIntegrationTest#memberPtSessionsRejectsNonMembers` |
| TC-F9.7.1-12d | AC-F9.7.1-12 | US-F9.7.1 | UC-F9.7 | BR-F9.16, BR-F9.17 | `features/trainer/pages/MemberPtPage.test.tsx › TC-F9.7.1-12d: tải lại danh sách lỗi sau khi hủy thì vẫn giữ` |
| TC-F9.7.1-13a | AC-F9.7.1-13 | US-F9.7.1 | UC-F9.7 | BR-F9.16, BR-F9.17 | `PtAuxiliaryApiIntegrationTest#staffListsMemberPtSessionsInBranch` |
| TC-F9.7.1-13b | AC-F9.7.1-13 | US-F9.7.1 | UC-F9.7 | BR-F9.16, BR-F9.17 | `PtAuxiliaryApiIntegrationTest#staffMemberPtSessionsChecksBranchAndValidation` |
| TC-F9.7.1-13b | AC-F9.7.1-13 | US-F9.7.1 | UC-F9.7 | BR-F9.16, BR-F9.17 | `features/trainer/pages/StaffPtSessionsPage.test.tsx › TC-F9.7.1-13b, TC-F9.7.1-04b, TC-F9.3.1-12b: lễ tân xem buổi` |
| TC-F9.7.1-13c | AC-F9.7.1-13 | US-F9.7.1 | UC-F9.7 | BR-F9.16, BR-F9.17 | `PtAuxiliaryApiIntegrationTest#staffMemberPtSessionsRejectsUnauthorizedRoles` |
| TC-F10.1.1-01a | AC-F10.1.1-01 | US-F10.1.1 | UC-F10.1 | BR-F10.1, BR-F10.2, BR-F10.3 | `NotificationReminderIntegrationTest#expiringWithinSevenDays` |
| TC-F10.1.1-01b | AC-F10.1.1-01 | US-F10.1.1 | UC-F10.1 | BR-F10.1, BR-F10.2, BR-F10.3 | `NotificationReminderIntegrationTest#chainWideMembershipUsesHomeBranch` |
| TC-F10.1.1-01c | AC-F10.1.1-01 | US-F10.1.1 | UC-F10.1 | BR-F10.1, BR-F10.2, BR-F10.3 | `MembershipExpiryReminderJobTest#annotationsAndCatchUp` |
| TC-F10.1.1-01d | AC-F10.1.1-01 | US-F10.1.1 | UC-F10.1 | BR-F10.1, BR-F10.2, BR-F10.3 | `MembershipExpiryReminderJobTest#retriesEveryFiveMinutesUntilSuccess` |
| TC-F10.1.1-01e | AC-F10.1.1-01 | US-F10.1.1 | UC-F10.1 | BR-F10.1, BR-F10.2, BR-F10.3 | `MembershipExpiryReminderJobTest#stopsRetryingOnNewDay` |
| TC-F10.1.1-01f | AC-F10.1.1-01 | US-F10.1.1 | UC-F10.1 | BR-F10.1, BR-F10.2, BR-F10.3 | `NotificationReminderIntegrationTest#branchConfigErrorDoesNotRollbackOtherBranch` |
| TC-F10.1.1-02a | AC-F10.1.1-02 | US-F10.1.1 | UC-F10.1 | BR-F10.1, BR-F10.2, BR-F10.3 | `NotificationReminderIntegrationTest#sessionThresholdFromConfig` |
| TC-F10.1.1-03a | AC-F10.1.1-03 | US-F10.1.1 | UC-F10.1 | BR-F10.2, BR-F10.1, BR-F10.3 | `NotificationReminderIntegrationTest#rerunDoesNotDuplicate` |
| TC-F10.1.1-04a | AC-F10.1.1-04 | US-F10.1.1 | UC-F10.1 | BR-F10.1, BR-F10.2, BR-F10.3 | `NotificationReminderIntegrationTest#upcomingSameTypeSkips` |
| TC-F10.1.1-04b | AC-F10.1.1-04 | US-F10.1.1 | UC-F10.1 | BR-F10.1, BR-F10.2, BR-F10.3 | `EmailDispatchIntegrationTest#membershipReminderRecheckedAtDispatch` |
| TC-F10.1.1-05a | AC-F10.1.1-05 | US-F10.1.1 | UC-F10.1 | BR-F10.1, BR-F10.2, BR-F10.3 | `NotificationReminderIntegrationTest#memberWithoutAccountSkipped` |
| TC-F10.1.1-06a | AC-F10.1.1-06 | US-F10.1.1 | UC-F10.1 | BR-F10.1, BR-F10.2, BR-F10.3 | `NotificationReminderIntegrationTest#createMakesTwoRows` |
| TC-F10.1.1-06b | AC-F10.1.1-06 | US-F10.1.1 | UC-F10.1 | BR-F10.1, BR-F10.2, BR-F10.3 | `NotificationReminderIntegrationTest#createRejectsInvalidArguments` |
| TC-F10.1.1-07a | AC-F10.1.1-07 | US-F10.1.1 | UC-F10.1 | BR-F10.1, BR-F10.2, BR-F10.3 | `NotificationReminderIntegrationTest#createAfterCloseSchedulesNextOpening` |
| TC-F10.1.1-07b | AC-F10.1.1-07 | US-F10.1.1 | UC-F10.1 | BR-F10.1, BR-F10.2, BR-F10.3 | `EmailDispatchIntegrationTest#sendsOnlyWhenDue` |
| TC-F10.1.1-07c | AC-F10.1.1-07 | US-F10.1.1 | UC-F10.1 | BR-F10.1, BR-F10.2, BR-F10.3 | `EmailDispatchIntegrationTest#outsideHoursAtDispatchReschedules` |
| TC-F10.1.1-07d | AC-F10.1.1-07 | US-F10.1.1 | UC-F10.1 | BR-F10.1, BR-F10.2, BR-F10.3 | `EmailDispatchJobTest#runsOffSchedulerThreadAndSkipsOverlap` |
| TC-F10.1.1-07e | AC-F10.1.1-07 | US-F10.1.1 | UC-F10.1 | BR-F10.1, BR-F10.2, BR-F10.3 | `EmailDispatchIntegrationTest#sendErrorMarksFailed` |
| TC-F10.1.1-07f | AC-F10.1.1-07 | US-F10.1.1 | UC-F10.1 | BR-F10.1, BR-F10.2, BR-F10.3 | `EmailDispatchIntegrationTest#blockedAddressAndDisabledAccount` |
| TC-F10.1.1-07g | AC-F10.1.1-07 | US-F10.1.1 | UC-F10.1 | BR-F10.1, BR-F10.2, BR-F10.3 | `OpeningHoursTest#insideHoursSendsNow` |
| TC-F10.1.1-07h | AC-F10.1.1-07 | US-F10.1.1 | UC-F10.1 | BR-F10.1, BR-F10.2, BR-F10.3 | `OpeningHoursTest#afterCloseSendsNextMorning` |
| TC-F10.1.1-07i | AC-F10.1.1-07 | US-F10.1.1 | UC-F10.1 | BR-F10.1, BR-F10.2, BR-F10.3 | `OpeningHoursTest#beforeOpenSendsSameDay` |
| TC-F10.1.1-07j | AC-F10.1.1-07 | US-F10.1.1 | UC-F10.1 | BR-F10.1, BR-F10.2, BR-F10.3 | `OpeningHoursTest#boundaries` |
| TC-F10.1.1-07k | AC-F10.1.1-07 | US-F10.1.1 | UC-F10.1 | BR-F10.1, BR-F10.2, BR-F10.3 | `BrevoEmailSenderTest#luonGanRequestFactoryCoTimeoutLenBuilderCoSan` |
| TC-F10.1.1-07l | AC-F10.1.1-07 | US-F10.1.1 | UC-F10.1 | BR-F10.1, BR-F10.2, BR-F10.3 | `EmailDispatchServiceTest#errorBeforeSendMarksFailedInSeparateTransaction` |
| TC-F10.2.1-01a | AC-F10.2.1-01 | US-F10.2.1 | UC-F10.2 | BR-F10.4, BR-F10.1, BR-F10.3 | `NotificationReminderIntegrationTest#classWithin24Hours` |
| TC-F10.2.1-01b | AC-F10.2.1-01 | US-F10.2.1 | UC-F10.2 | BR-F10.4, BR-F10.1, BR-F10.3 | `NotificationReminderIntegrationTest#classReminderUsesSessionClassTypeNotSchedule` |
| TC-F10.2.1-02a | AC-F10.2.1-02 | US-F10.2.1 | UC-F10.2 | BR-F10.4, BR-F10.1, BR-F10.3 | `NotificationReminderIntegrationTest#classReminderOnce` |
| TC-F10.2.1-03a | AC-F10.2.1-03 | US-F10.2.1 | UC-F10.2 | BR-F10.1, BR-F10.3, BR-F10.4 | `NotificationReminderIntegrationTest#cancelledOrStartedNotReminded` |
| TC-F10.2.1-03b | AC-F10.2.1-03 | US-F10.2.1 | UC-F10.2 | BR-F10.1, BR-F10.3, BR-F10.4 | `EmailDispatchIntegrationTest#classReminderRecheckedAtDispatch` |
| TC-F10.2.1-04a | AC-F10.2.1-04 | US-F10.2.1 | UC-F10.2 | BR-F10.1, BR-F10.3, BR-F10.4 | `NotificationReminderIntegrationTest#cancelledOrStartedNotReminded` |
| TC-F10.2.1-05a | AC-F10.2.1-05 | US-F10.2.1 | UC-F10.2 | BR-F10.1, BR-F10.3, BR-F10.4 | `EmailDispatchIntegrationTest#classReminderRebuildsContentWhenSessionRescheduledBeforeDispatch` |
| TC-F10.2.1-05f | AC-F10.2.1-05 | US-F10.2.1 | UC-F10.2 | BR-F10.1, BR-F10.3, BR-F10.4 | `features/notifications/api/notification-stream.test.ts › TC-F10.2.1-05f: dùng access token trong CONNECT, đăng ký kên` |
| TC-F10.2.1-06a | AC-F10.2.1-06 | US-F10.2.1 | UC-F10.2 | BR-F10.1, BR-F10.3, BR-F10.4 | `EmailDispatchIntegrationTest#branchDerivedFromRelatedEntity` |
| TC-F10.4.1-01a | AC-F10.4.1-01 | US-F10.4.1 | UC-F10.4 | BR-F10.6, BR-F10.1, BR-F10.3 | `NotificationEventListenerIntegrationTest#changeRoomCreatesNotificationsWithRoomNames` |
| TC-F10.4.1-01b | AC-F10.4.1-01 | US-F10.4.1 | UC-F10.4 | BR-F10.6, BR-F10.1, BR-F10.3 | `NotificationEventListenerIntegrationTest#cancelClassCreatesNotifications` |
| TC-F10.4.1-01c | AC-F10.4.1-01 | US-F10.4.1 | UC-F10.4 | BR-F10.6, BR-F10.1, BR-F10.3 | `NotificationEventListenerIntegrationTest#eventNotificationUsesSessionClassTypeNotSchedule` |
| TC-F10.4.1-02a | AC-F10.4.1-02 | US-F10.4.1 | UC-F10.4 | BR-F10.6, BR-F10.1, BR-F10.3 | `NotificationEventListenerIntegrationTest#rescheduleCreatesNotificationsWithOldAndNewVietnamTimes` |
| TC-F10.4.1-03a | AC-F10.4.1-03 | US-F10.4.1 | UC-F10.4 | BR-F10.1, BR-F10.3, BR-F10.6 | `NotificationEventListenerIntegrationTest#rescheduleWithoutBookedSeatsCreatesNoNotification` |
| TC-F10.4.1-04a | AC-F10.4.1-04 | US-F10.4.1 | UC-F10.4 | BR-F10.1, BR-F10.3, BR-F10.6 | `NotificationEventListenerIntegrationTest#nonBookedOrNoAccountMembersReceiveNothing` |
| TC-F10.4.1-05a | AC-F10.4.1-05 | US-F10.4.1 | UC-F10.4 | BR-F10.1, BR-F10.3, BR-F10.6 | `NotificationEventListenerIntegrationTest#nonBookedOrNoAccountMembersReceiveNothing` |
| TC-F10.4.1-06a | AC-F10.4.1-06 | US-F10.4.1 | UC-F10.4 | BR-F10.1, BR-F10.3, BR-F10.6 | `NotificationEventListenerIntegrationTest#notificationFailureDoesNotRollbackF8OrBlockOtherRecipients` |
| TC-F10.4.1-06f | AC-F10.4.1-06 | US-F10.4.1 | UC-F10.4 | BR-F10.1, BR-F10.3, BR-F10.6 | `features/notifications/components/NotificationBell.test.tsx › TC-F10.4.1-06f: cập nhật chuông và danh sách đang mở khi nhậ` |
| TC-F10.5.1-01a | AC-F10.5.1-01 | US-F10.5.1 | UC-F10.5 | BR-F10.7, BR-F10.8 | `StompJwtChannelInterceptorTest#connectAndStompAuthenticateJwt` |
| TC-F10.5.1-01b | AC-F10.5.1-01 | US-F10.5.1 | UC-F10.5 | BR-F10.7, BR-F10.8 | `NotificationApiIntegrationTest#emptyNotificationsAndZeroUnreadCount` |
| TC-F10.5.1-01c | AC-F10.5.1-01 | US-F10.5.1 | UC-F10.5 | BR-F10.7, BR-F10.8 | `NotificationWebSocketIntegrationTest#stompConnectRejectsMissingOrInvalidTokens` |
| TC-F10.5.1-01d | AC-F10.5.1-01 | US-F10.5.1 | UC-F10.5 | BR-F10.7, BR-F10.8 | `NotificationWebSocketIntegrationTest#stomp12FrameRequiresValidJwt` |
| TC-F10.5.1-02a | AC-F10.5.1-02 | US-F10.5.1 | UC-F10.5 | BR-F10.7, BR-F10.8 | `NotificationApiIntegrationTest#listReturnsOnlyOwnInAppNewestFirstPaginated` |
| TC-F10.5.1-02f | AC-F10.5.1-02 | US-F10.5.1 | UC-F10.5 | BR-F10.7, BR-F10.8 | `features/notifications/components/NotificationBell.test.tsx › TC-F10.5.1-02f: dùng trang bắt đầu từ 0 và phân trang 20 bản` |
| TC-F10.5.1-03a | AC-F10.5.1-03 | US-F10.5.1 | UC-F10.5 | BR-F10.7, BR-F10.8 | `NotificationWebSocketIntegrationTest#notificationPushedOnlyToIntendedUserAfterCommit` |
| TC-F10.5.1-03f | AC-F10.5.1-03 | US-F10.5.1 | UC-F10.5 | BR-F10.7, BR-F10.8 | `features/notifications/components/NotificationBell.test.tsx › TC-F10.5.1-03f, TC-F10.5.1-04f: mở nội dung, chuyển trạng th` |
| TC-F10.5.1-04a | AC-F10.5.1-04 | US-F10.5.1 | UC-F10.5 | BR-F10.7, BR-F10.8 | `NotificationApiIntegrationTest#markReadSetsReadAtAndUpdatesUnreadCount` |
| TC-F10.5.1-04f | AC-F10.5.1-04 | US-F10.5.1 | UC-F10.5 | BR-F10.7, BR-F10.8 | `features/notifications/components/NotificationBell.test.tsx › TC-F10.5.1-03f, TC-F10.5.1-04f: mở nội dung, chuyển trạng th` |
| TC-F10.5.1-04g | AC-F10.5.1-04 | US-F10.5.1 | UC-F10.5 | BR-F10.7, BR-F10.8 | `features/notifications/components/NotificationBell.test.tsx › TC-F10.5.1-04g: giữ trạng thái chưa đọc khi máy chủ từ chối ` |
| TC-F10.5.1-05a | AC-F10.5.1-05 | US-F10.5.1 | UC-F10.5 | BR-F10.7, BR-F10.8 | `StompJwtChannelInterceptorTest#subscribeAndSendRules` |
| TC-F10.5.1-05b | AC-F10.5.1-05 | US-F10.5.1 | UC-F10.5 | BR-F10.7, BR-F10.8 | `StompJwtChannelInterceptorTest#expiredSessionRejectsInboundAndDropsOutboundAndClosesSocket` |
| TC-F10.5.1-05c | AC-F10.5.1-05 | US-F10.5.1 | UC-F10.5 | BR-F10.7, BR-F10.8 | `NotificationApiIntegrationTest#markReadOfAnotherMemberIsForbidden` |
| TC-F10.5.1-05d | AC-F10.5.1-05 | US-F10.5.1 | UC-F10.5 | BR-F10.7, BR-F10.8 | `NotificationWebSocketIntegrationTest#stompSubscribeOutsideUserQueueIsRejected` |
| TC-F10.5.1-05e | AC-F10.5.1-05 | US-F10.5.1 | UC-F10.5 | BR-F10.7, BR-F10.8 | `NotificationWebSocketIntegrationTest#expiredTokenSessionDoesNotReceiveNotificationsAndCloses` |
| TC-F10.5.1-06a | AC-F10.5.1-06 | US-F10.5.1 | UC-F10.5 | BR-F10.7, BR-F10.8 | `NotificationApiIntegrationTest#markReadNotFoundOrEmailChannelReturns404` |
| TC-F10.5.1-06b | AC-F10.5.1-06 | US-F10.5.1 | UC-F10.5 | BR-F10.7, BR-F10.8 | `NotificationApiIntegrationTest#authAndValidationChecks` |
| TC-F10.5.1-06f | AC-F10.5.1-06 | US-F10.5.1 | UC-F10.5 | BR-F10.7, BR-F10.8 | `features/notifications/components/NotificationBell.test.tsx › TC-F10.5.1-06f: cho tải lại sau lỗi và chỉ hiện danh sách rỗ` |
| TC-F11.1.1-01a | AC-F11.1.1-01 | US-F11.1.1 | UC-F11.1 | BR-F11-06, BR-F11-01 | `EquipmentListIntegrationTest#defaultListHidesRetiredAndIncludesOpenLog` |
| TC-F11.1.1-01b | AC-F11.1.1-01 | US-F11.1.1 | UC-F11.1 | BR-F11-06, BR-F11-01 | `features/equipment/pages/EquipmentPage.test.tsx › TC-F11.1.1-01b: gửi bộ lọc trạng thái mặc định rỗng và hiển ` |
| TC-F11.1.1-02a | AC-F11.1.1-02 | US-F11.1.1 | UC-F11.1 | BR-F11-01, BR-F11-06 | `EquipmentListIntegrationTest#filtersByRoomStatusAndKeyword` |
| TC-F11.1.1-02b | AC-F11.1.1-02 | US-F11.1.1 | UC-F11.1 | BR-F11-01, BR-F11-06 | `features/equipment/pages/EquipmentPage.test.tsx › TC-F11.1.1-02b: tìm theo từ khóa, phòng, trạng thái và đưa k` |
| TC-F11.1.1-02c | AC-F11.1.1-02 | US-F11.1.1 | UC-F11.1 | BR-F11-01, BR-F11-06 | `features/equipment/pages/EquipmentPage.test.tsx › TC-F11.1.1-02c: giữ bộ lọc và về trang còn dữ liệu sau khi t` |
| TC-F11.1.1-03a | AC-F11.1.1-03 | US-F11.1.1 | UC-F11.1 | BR-F11-06, BR-F11-01 | `EquipmentListIntegrationTest#filterRetiredReturnsRetiredEquipment` |
| TC-F11.1.1-04a | AC-F11.1.1-04 | US-F11.1.1 | UC-F11.1 | BR-F11-01, BR-F11-06 | `EquipmentListIntegrationTest#branchScopeAndAuthorization` |
| TC-F11.1.1-04b | AC-F11.1.1-04 | US-F11.1.1 | UC-F11.1 | BR-F11-01, BR-F11-06 | `EquipmentListIntegrationTest#ownerCanReadClosedBranchButUnknownBranchReturnsNotFound` |
| TC-F11.2.1-01a | AC-F11.2.1-01 | US-F11.2.1 | UC-F11.2 | BR-F11-02, BR-F11-06, BR-F11-12 | `EquipmentManageIntegrationTest#managerCreatesEquipmentSuccessfully` |
| TC-F11.2.1-01b | AC-F11.2.1-01 | US-F11.2.1 | UC-F11.2 | BR-F11-02, BR-F11-06, BR-F11-12 | `features/equipment/pages/EquipmentPage.test.tsx › TC-F11.2.1-01b: quản lý thêm thiết bị bằng đúng dữ liệu API` |
| TC-F11.2.1-02a | AC-F11.2.1-02 | US-F11.2.1 | UC-F11.2 | BR-F11-03, BR-F11-02, BR-F11-06, BR-F11-12 | `EquipmentManageIntegrationTest#duplicateCodeRejectedAcrossBranchesAndRetiredWhileBlankCodesAllowed` |
| TC-F11.2.1-03a | AC-F11.2.1-03 | US-F11.2.1 | UC-F11.2 | BR-F11-04, BR-F11-02, BR-F11-06, BR-F11-12 | `EquipmentManageIntegrationTest#invalidOrInactiveRoomRejected` |
| TC-F11.2.1-04a | AC-F11.2.1-04 | US-F11.2.1 | UC-F11.2 | BR-F11-03, BR-F11-02, BR-F11-06, BR-F11-12 | `EquipmentManageIntegrationTest#purchaseDateBoundary` |
| TC-F11.2.1-05a | AC-F11.2.1-05 | US-F11.2.1 | UC-F11.2 | BR-F11-05, BR-F11-02, BR-F11-06, BR-F11-12 | `EquipmentManageIntegrationTest#updateIgnoresStatus` |
| TC-F11.2.1-06a | AC-F11.2.1-06 | US-F11.2.1 | UC-F11.2 | BR-F11-06, BR-F11-12, BR-F11-02 | `EquipmentManageIntegrationTest#retireWritesAuditLogAndKeepsRow` |
| TC-F11.2.1-07a | AC-F11.2.1-07 | US-F11.2.1 | UC-F11.2 | BR-F11-06, BR-F11-02, BR-F11-12 | `EquipmentManageIntegrationTest#cannotRetireWithOpenLog` |
| TC-F11.2.1-08a | AC-F11.2.1-08 | US-F11.2.1 | UC-F11.2 | BR-F11-06, BR-F11-02, BR-F11-12 | `EquipmentManageIntegrationTest#cannotUpdateOrRetireAlreadyRetiredEquipment` |
| TC-F11.2.1-09a | AC-F11.2.1-09 | US-F11.2.1 | UC-F11.2 | BR-F11-01, BR-F11-02, BR-F11-06, BR-F11-12 | `EquipmentManageIntegrationTest#authorizationAndBranchBoundary` |
| TC-F11.2.1-10a | AC-F11.2.1-10 | US-F11.2.1 | UC-F11.2 | BR-F11-01, BR-F11-02, BR-F11-06, BR-F11-12 | `EquipmentManageIntegrationTest#superAdminMustChooseActiveBranchOnCreate` |
| TC-F11.2.1-10b | AC-F11.2.1-10 | US-F11.2.1 | UC-F11.2 | BR-F11-01, BR-F11-02, BR-F11-06, BR-F11-12 | `features/equipment/pages/EquipmentPage.test.tsx › TC-F11.2.1-10b: chủ chuỗi chọn chi nhánh trước khi tạo và tả` |
| TC-F11.2.1-11a | AC-F11.2.1-11 | US-F11.2.1 | UC-F11.2 | BR-F11-04, BR-F11-02, BR-F11-06, BR-F11-12 | `EquipmentManageIntegrationTest#updateKeepsExistingInactiveRoomButRejectsSwitchingToInactiveRoom` |
| TC-F11.3.1-01a | AC-F11.3.1-01 | US-F11.3.1 | UC-F11.3 | BR-F11-05, BR-F11-07, BR-F11-06, BR-F11-11 | `BreakdownIntegrationTest#receptionistReportsBreakdown` |
| TC-F11.3.1-02a | AC-F11.3.1-02 | US-F11.3.1 | UC-F11.3 | BR-F11-07, BR-F11-05, BR-F11-06, BR-F11-11 | `BreakdownIntegrationTest#duplicateBreakdownRejected` |
| TC-F11.3.1-02b | AC-F11.3.1-02 | US-F11.3.1 | UC-F11.3 | BR-F11-07, BR-F11-05, BR-F11-06, BR-F11-11 | `features/equipment/pages/EquipmentPage.test.tsx › TC-F11.3.1-02b: lễ tân báo hỏng và thấy nguyên thông báo 409` |
| TC-F11.3.1-03a | AC-F11.3.1-03 | US-F11.3.1 | UC-F11.3 | BR-F11-11, BR-F11-05, BR-F11-06, BR-F11-07 | `BreakdownIntegrationTest#concurrentBreakdownsCreateSingleOpenLog` |
| TC-F11.3.1-04a | AC-F11.3.1-04 | US-F11.3.1 | UC-F11.3 | BR-F11-06, BR-F11-05, BR-F11-07, BR-F11-11 | `BreakdownIntegrationTest#breakdownOnRetiredRejected` |
| TC-F11.3.1-05a | AC-F11.3.1-05 | US-F11.3.1 | UC-F11.3 | BR-F11-07, BR-F11-05, BR-F11-06, BR-F11-11 | `BreakdownIntegrationTest#issueLengthBoundaries` |
| TC-F11.3.1-06a | AC-F11.3.1-06 | US-F11.3.1 | UC-F11.3 | BR-F11-01, BR-F11-02, BR-F11-05, BR-F11-06, BR-F11-07, BR-F11-11 | `BreakdownIntegrationTest#breakdownAuthorizationAndBranchScope` |
| TC-F11.3.1-07a | AC-F11.3.1-07 | US-F11.3.1 | UC-F11.3 | BR-F11-02, BR-F11-05, BR-F11-06, BR-F11-07, BR-F11-11 | `BreakdownIntegrationTest#trainerCanReportBreakdown` |
| TC-F11.3.1-08a | AC-F11.3.1-08 | US-F11.3.1 | UC-F11.3 | BR-F11-07, BR-F11-05, BR-F11-06, BR-F11-11 | `BreakdownIntegrationTest#breakdownMergesIntoPlannedScheduleOnGoodEquipment` |
| TC-F11.3.1-09a | AC-F11.3.1-09 | US-F11.3.1 | UC-F11.3 | BR-F11-11, BR-F11-05, BR-F11-06, BR-F11-07 | `BreakdownIntegrationTest#concurrentRetireAndBreakdownNeverLeavesRetiredWithOpenLog` |
| TC-F11.4.1-01a | AC-F11.4.1-01 | US-F11.4.1 | UC-F11.4 | BR-F11-08, BR-F11-05, BR-F11-09, BR-F11-11 | `MaintenanceUpdateIntegrationTest#scheduleReportedLogKeepsEquipmentBroken` |
| TC-F11.4.1-02a | AC-F11.4.1-02 | US-F11.4.1 | UC-F11.4 | BR-F11-09, BR-F11-05, BR-F11-08, BR-F11-11 | `MaintenanceUpdateIntegrationTest#scheduleDateBoundary` |
| TC-F11.4.1-03a | AC-F11.4.1-03 | US-F11.4.1 | UC-F11.4 | BR-F11-08, BR-F11-05, BR-F11-09, BR-F11-11 | `MaintenanceUpdateIntegrationTest#rescheduleScheduledLog` |
| TC-F11.4.1-04a | AC-F11.4.1-04 | US-F11.4.1 | UC-F11.4 | BR-F11-05, BR-F11-08, BR-F11-09, BR-F11-11 | `MaintenanceUpdateIntegrationTest#startTransitionsLogAndEquipment` |
| TC-F11.4.1-05a | AC-F11.4.1-05 | US-F11.4.1 | UC-F11.4 | BR-F11-05, BR-F11-09, BR-F11-08, BR-F11-11 | `MaintenanceUpdateIntegrationTest#completeTransitionsToDoneAndGood` |
| TC-F11.4.1-05b | AC-F11.4.1-05 | US-F11.4.1 | UC-F11.4 | BR-F11-05, BR-F11-09, BR-F11-08, BR-F11-11 | `features/equipment/pages/EquipmentPage.test.tsx › TC-F11.4.1-05b: quản lý hoàn tất phiếu với ngày và chi phí n` |
| TC-F11.4.1-06a | AC-F11.4.1-06 | US-F11.4.1 | UC-F11.4 | BR-F11-09, BR-F11-05, BR-F11-08, BR-F11-11 | `MaintenanceUpdateIntegrationTest#completedDateBoundaryUsesVietnamTimezone` |
| TC-F11.4.1-07a | AC-F11.4.1-07 | US-F11.4.1 | UC-F11.4 | BR-F11-09, BR-F11-05, BR-F11-08, BR-F11-11 | `MaintenanceUpdateIntegrationTest#costValidationBoundaries` |
| TC-F11.4.1-07b | AC-F11.4.1-07 | US-F11.4.1 | UC-F11.4 | BR-F11-09, BR-F11-05, BR-F11-08, BR-F11-11 | `IntegerRequestTest#rejectsFractionsWithFieldName` |
| TC-F11.4.1-08a | AC-F11.4.1-08 | US-F11.4.1 | UC-F11.4 | BR-F11-08, BR-F11-05, BR-F11-09, BR-F11-11 | `MaintenanceUpdateIntegrationTest#invalidTransitionsReturn409` |
| TC-F11.4.1-09a | AC-F11.4.1-09 | US-F11.4.1 | UC-F11.4 | BR-F11-11, BR-F11-05, BR-F11-08, BR-F11-09 | `MaintenanceUpdateIntegrationTest#concurrentCompleteYieldsOne200AndOne409` |
| TC-F11.4.1-10a | AC-F11.4.1-10 | US-F11.4.1 | UC-F11.4 | BR-F11-02, BR-F11-05, BR-F11-08, BR-F11-09, BR-F11-11 | `MaintenanceUpdateIntegrationTest#authorizationAndBranchBoundary` |
| TC-F11.4.1-11a | AC-F11.4.1-11 | US-F11.4.1 | UC-F11.4 | BR-F11-05, BR-F11-09, BR-F11-08, BR-F11-11 | `MaintenanceUpdateIntegrationTest#completeFalseAlarmPrefixesIssueAndResetsEquipmentToGood` |
| TC-F11.4.1-11b | AC-F11.4.1-11 | US-F11.4.1 | UC-F11.4 | BR-F11-05, BR-F11-09, BR-F11-08, BR-F11-11 | `MaintenanceUpdateIntegrationTest#completeFalseAlarmWithNonZeroCostReturns422` |
| TC-F11.4.1-11c | AC-F11.4.1-11 | US-F11.4.1 | UC-F11.4 | BR-F11-05, BR-F11-09, BR-F11-08, BR-F11-11 | `MaintenanceUpdateIntegrationTest#completeWithoutFalseAlarmKeepsIssueUnchanged` |
| TC-F11.4.1-11d | AC-F11.4.1-11 | US-F11.4.1 | UC-F11.4 | BR-F11-05, BR-F11-09, BR-F11-08, BR-F11-11 | `features/equipment/pages/EquipmentPage.test.tsx › TC-F11.4.1-11d: quản lý hoàn tất phiếu báo nhầm với chi phí ` |
| TC-F11.4.2-01a | AC-F11.4.2-01 | US-F11.4.2 | UC-F11.4 | BR-F11-14, BR-F11-06, BR-F11-07, BR-F11-09 | `PlanMaintenanceIntegrationTest#managerPlansMaintenanceOnGoodEquipment` |
| TC-F11.4.2-02a | AC-F11.4.2-02 | US-F11.4.2 | UC-F11.4 | BR-F11-07, BR-F11-06, BR-F11-09, BR-F11-14 | `PlanMaintenanceIntegrationTest#planRejectedWhenOpenLogExists` |
| TC-F11.4.2-03a | AC-F11.4.2-03 | US-F11.4.2 | UC-F11.4 | BR-F11-06, BR-F11-09, BR-F11-07, BR-F11-14 | `PlanMaintenanceIntegrationTest#planValidationAndRetiredGuards` |
| TC-F11.4.2-04a | AC-F11.4.2-04 | US-F11.4.2 | UC-F11.4 | BR-F11-05, BR-F11-06, BR-F11-07, BR-F11-09, BR-F11-14 | `PlanMaintenanceIntegrationTest#startAndCompletePlannedMaintenance` |
| TC-F11.4.2-05a | AC-F11.4.2-05 | US-F11.4.2 | UC-F11.4 | BR-F11-02, BR-F11-06, BR-F11-07, BR-F11-09, BR-F11-14 | `PlanMaintenanceIntegrationTest#receptionistAndTrainerCannotPlanMaintenance` |
| TC-F11.5.1-01a | AC-F11.5.1-01 | US-F11.5.1 | UC-F11.5 | BR-F11-10, BR-F11-01 | `MaintenanceQueryIntegrationTest#scheduleOrdersByScheduledDateNullsLastAndExcludesDone` |
| TC-F11.5.1-01b | AC-F11.5.1-01 | US-F11.5.1 | UC-F11.5 | BR-F11-10, BR-F11-01 | `features/equipment/pages/EquipmentPage.test.tsx › TC-F11.5.1-01b: lịch bảo trì giữ bộ lọc khi hoàn tất phiếu c` |
| TC-F11.5.1-02a | AC-F11.5.1-02 | US-F11.5.1 | UC-F11.5 | BR-F11-10, BR-F11-01 | `MaintenanceQueryIntegrationTest#equipmentHistoryNewestFirstWithReporterName` |
| TC-F11.5.1-03a | AC-F11.5.1-03 | US-F11.5.1 | UC-F11.5 | BR-F11-01, BR-F11-10 | `MaintenanceQueryIntegrationTest#historyBranchBoundaryAndMemberForbidden` |
| TC-F11.5.1-04a | AC-F11.5.1-04 | US-F11.5.1 | UC-F11.5 | BR-F11-15, BR-F11-01, BR-F11-10 | `MaintenanceQueryIntegrationTest#hidesCostForReceptionistAndTrainer` |
| TC-F11.5.1-04b | AC-F11.5.1-04 | US-F11.5.1 | UC-F11.5 | BR-F11-15, BR-F11-01, BR-F11-10 | `features/equipment/pages/EquipmentPage.test.tsx › TC-F11.5.1-04b: lịch sử của huấn luyện viên ẩn chi phí` |
| TC-F11.6.1-01a | AC-F11.6.1-01 | US-F11.6.1 | UC-F11.6 | BR-F11-13, BR-F11-01 | `RoomListIntegrationTest#managerSeesOnlyActiveRoomsOrderedByName` |
| TC-F11.6.1-01b | AC-F11.6.1-01 | US-F11.6.1 | UC-F11.6 | BR-F11-13, BR-F11-01 | `RoomListIntegrationTest#includeInactiveReturnsInactiveRoomsToo` |
| TC-F11.6.1-02a | AC-F11.6.1-02 | US-F11.6.1 | UC-F11.6 | BR-F11-01, BR-F11-13 | `RoomListIntegrationTest#branchStaffIgnoresOtherBranchIdParam` |
| TC-F11.6.1-02b | AC-F11.6.1-02 | US-F11.6.1 | UC-F11.6 | BR-F11-01, BR-F11-13 | `RoomListIntegrationTest#superAdminFiltersByBranchIdOrListsAll` |
| TC-F11.6.1-03a | AC-F11.6.1-03 | US-F11.6.1 | UC-F11.6 | BR-F11-01, BR-F11-13 | `RoomListIntegrationTest#rejectsMemberUnauthenticatedAndInactiveStaff` |
| TC-F12.1.1-01a | AC-F12.1.1-01 | US-F12.1.1 | UC-F12.1 | BR-F12-02, BR-F12-01, BR-F12-03, BR-F12-13, BR-F12-14, BR-F12-15 | `ProductIntegrationTest#tcF12_1_1_01a_createProductValid` |
| TC-F12.1.1-01b | AC-F12.1.1-01 | US-F12.1.1 | UC-F12.1 | BR-F12-02, BR-F12-01, BR-F12-03, BR-F12-13, BR-F12-14, BR-F12-15 | `features/sales/pages/InventoryPage.test.tsx › TC-F12.1.1-01b: chủ chuỗi tạo mới sản phẩm gửi đúng SKU và g` |
| TC-F12.1.1-02a | AC-F12.1.1-02 | US-F12.1.1 | UC-F12.1 | BR-F12-01, BR-F12-02, BR-F12-03, BR-F12-13, BR-F12-14, BR-F12-15 | `ProductIntegrationTest#tcF12_1_1_02a_duplicateSkuReturns409` |
| TC-F12.1.1-03a | AC-F12.1.1-03 | US-F12.1.1 | UC-F12.1 | BR-F12-01, BR-F12-02, BR-F12-03, BR-F12-13, BR-F12-14, BR-F12-15 | `ProductIntegrationTest#tcF12_1_1_03a_invalidSkuFormatReturns400` |
| TC-F12.1.1-04a | AC-F12.1.1-04 | US-F12.1.1 | UC-F12.1 | BR-F12-02, BR-F12-01, BR-F12-03, BR-F12-13, BR-F12-14, BR-F12-15 | `ProductIntegrationTest#tcF12_1_1_04a_priceBoundaries` |
| TC-F12.1.1-05a | AC-F12.1.1-05 | US-F12.1.1 | UC-F12.1 | BR-F12-03, BR-F12-01, BR-F12-02, BR-F12-13, BR-F12-14, BR-F12-15 | `PosPaymentIntegrationTest#tcF12_1_1_05a_priceChangeDoesNotAffectExistingPendingInvoice` |
| TC-F12.1.1-06a | AC-F12.1.1-06 | US-F12.1.1 | UC-F12.1 | BR-F12-01, BR-F12-02, BR-F12-03, BR-F12-13, BR-F12-14, BR-F12-15 | `ProductIntegrationTest#tcF12_1_1_06a_updateIgnoresSkuAndStatus` |
| TC-F12.1.1-06b | AC-F12.1.1-06 | US-F12.1.1 | UC-F12.1 | BR-F12-01, BR-F12-02, BR-F12-03, BR-F12-13, BR-F12-14, BR-F12-15 | `features/sales/pages/InventoryPage.test.tsx › TC-F12.1.1-06b: chủ chuỗi sửa sản phẩm khóa ô SKU và không g` |
| TC-F12.1.1-07a | AC-F12.1.1-07 | US-F12.1.1 | UC-F12.1 | BR-F12-15, BR-F12-01, BR-F12-02, BR-F12-03, BR-F12-13, BR-F12-14 | `ProductIntegrationTest#tcF12_1_1_07a_deactivateAndActivatePreservesInventory` |
| TC-F12.1.1-07b | AC-F12.1.1-07 | US-F12.1.1 | UC-F12.1 | BR-F12-15, BR-F12-01, BR-F12-02, BR-F12-03, BR-F12-13, BR-F12-14 | `features/sales/pages/InventoryPage.test.tsx › TC-F12.1.1-07b: chủ chuỗi xác nhận ngừng bán và mở bán lại s` |
| TC-F12.1.1-08a | AC-F12.1.1-08 | US-F12.1.1 | UC-F12.1 | BR-F12-15, BR-F12-01, BR-F12-02, BR-F12-03, BR-F12-13, BR-F12-14 | `ProductIntegrationTest#tcF12_1_1_08a_duplicateStatusTransitionReturns422` |
| TC-F12.1.1-09a | AC-F12.1.1-09 | US-F12.1.1 | UC-F12.1 | BR-F12-13, BR-F12-01, BR-F12-02, BR-F12-03, BR-F12-14, BR-F12-15 | `ProductIntegrationTest#tcF12_1_1_09a_authorizationForProducts` |
| TC-F12.1.1-09b | AC-F12.1.1-09 | US-F12.1.1 | UC-F12.1 | BR-F12-13, BR-F12-01, BR-F12-02, BR-F12-03, BR-F12-14, BR-F12-15 | `features/sales/pages/InventoryPage.test.tsx › TC-F12.1.1-09b, TC-F12.4.1-05b: quản lý dùng kho chi nhánh m` |
| TC-F12.1.1-10a | AC-F12.1.1-10 | US-F12.1.1 | UC-F12.1 | BR-F12-14, BR-F12-01, BR-F12-02, BR-F12-03, BR-F12-13, BR-F12-15 | `ProductIntegrationTest#tcF12_1_1_10a_auditLogsOnUpdatePriceAndDeactivate` |
| TC-F12.2.1-01a | AC-F12.2.1-01 | US-F12.2.1 | UC-F12.2 | BR-F12-04, BR-F12-12, BR-F12-13 | `StockImportIntegrationTest#tcF12_2_1_01a_firstImportCreatesInventoryAndMovement` |
| TC-F12.2.1-01b | AC-F12.2.1-01 | US-F12.2.1 | UC-F12.2 | BR-F12-04, BR-F12-12, BR-F12-13 | `features/sales/pages/InventoryPage.test.tsx › TC-F12.2.1-01b, TC-F12.2.1-04b: nhập hàng cập nhật tồn và sả` |
| TC-F12.2.1-02a | AC-F12.2.1-02 | US-F12.2.1 | UC-F12.2 | BR-F12-04, BR-F12-12, BR-F12-13 | `StockImportIntegrationTest#tcF12_2_1_02a_subsequentImportAccumulatesWithoutUnitCost` |
| TC-F12.2.1-03a | AC-F12.2.1-03 | US-F12.2.1 | UC-F12.2 | BR-F12-04, BR-F12-12, BR-F12-13 | `StockImportIntegrationTest#tcF12_2_1_03a_quantityBoundaries` |
| TC-F12.2.1-04a | AC-F12.2.1-04 | US-F12.2.1 | UC-F12.2 | BR-F12-04, BR-F12-12, BR-F12-13 | `StockImportIntegrationTest#tcF12_2_1_04a_inactiveProductReturns422` |
| TC-F12.2.1-04b | AC-F12.2.1-04 | US-F12.2.1 | UC-F12.2 | BR-F12-04, BR-F12-12, BR-F12-13 | `features/sales/pages/InventoryPage.test.tsx › TC-F12.2.1-01b, TC-F12.2.1-04b: nhập hàng cập nhật tồn và sả` |
| TC-F12.2.1-05a | AC-F12.2.1-05 | US-F12.2.1 | UC-F12.2 | BR-F12-13, BR-F12-04, BR-F12-12 | `StockImportIntegrationTest#tcF12_2_1_05a_branchScope` |
| TC-F12.2.1-06a | AC-F12.2.1-06 | US-F12.2.1 | UC-F12.2 | BR-F12-13, BR-F12-04, BR-F12-12 | `StockImportIntegrationTest#tcF12_2_1_06a_authorization` |
| TC-F12.2.1-07a | AC-F12.2.1-07 | US-F12.2.1 | UC-F12.2 | BR-F12-12, BR-F12-04, BR-F12-13 | `StockConcurrencyIntegrationTest#tcF12_2_1_07a_concurrentImportAndDeduction` |
| TC-F12.3.1-01a | AC-F12.3.1-01 | US-F12.3.1 | UC-F12.3 | BR-F12-05, BR-F12-11, BR-F12-12, BR-F12-13, BR-F12-14 | `StockAdjustmentIntegrationTest#tcF12_3_1_01a_adjustDecrease` |
| TC-F12.3.1-01b | AC-F12.3.1-01 | US-F12.3.1 | UC-F12.3 | BR-F12-05, BR-F12-11, BR-F12-12, BR-F12-13, BR-F12-14 | `features/sales/pages/InventoryPage.test.tsx › TC-F12.3.1-01b, TC-F12.3.1-02b, TC-F12.3.1-04b: ô điều chỉnh` |
| TC-F12.3.1-02a | AC-F12.3.1-02 | US-F12.3.1 | UC-F12.3 | BR-F12-05, BR-F12-11, BR-F12-12, BR-F12-13, BR-F12-14 | `StockAdjustmentIntegrationTest#tcF12_3_1_02a_adjustIncrease` |
| TC-F12.3.1-02b | AC-F12.3.1-02 | US-F12.3.1 | UC-F12.3 | BR-F12-05, BR-F12-11, BR-F12-12, BR-F12-13, BR-F12-14 | `features/sales/pages/InventoryPage.test.tsx › TC-F12.3.1-01b, TC-F12.3.1-02b, TC-F12.3.1-04b: ô điều chỉnh` |
| TC-F12.3.1-03a | AC-F12.3.1-03 | US-F12.3.1 | UC-F12.3 | BR-F12-05, BR-F12-11, BR-F12-12, BR-F12-13, BR-F12-14 | `StockAdjustmentIntegrationTest#tcF12_3_1_03a_negativeResultBoundary` |
| TC-F12.3.1-03b | AC-F12.3.1-03 | US-F12.3.1 | UC-F12.3 | BR-F12-05, BR-F12-11, BR-F12-12, BR-F12-13, BR-F12-14 | `features/sales/pages/InventoryPage.test.tsx › TC-F12.3.1-03b: điều chỉnh hiển thị nguyên văn thông báo lỗi` |
| TC-F12.3.1-04a | AC-F12.3.1-04 | US-F12.3.1 | UC-F12.3 | BR-F12-05, BR-F12-11, BR-F12-12, BR-F12-13, BR-F12-14 | `StockAdjustmentIntegrationTest#tcF12_3_1_04a_zeroChangeAndBlankNote` |
| TC-F12.3.1-04b | AC-F12.3.1-04 | US-F12.3.1 | UC-F12.3 | BR-F12-05, BR-F12-11, BR-F12-12, BR-F12-13, BR-F12-14 | `features/sales/pages/InventoryPage.test.tsx › TC-F12.3.1-01b, TC-F12.3.1-02b, TC-F12.3.1-04b: ô điều chỉnh` |
| TC-F12.3.1-05a | AC-F12.3.1-05 | US-F12.3.1 | UC-F12.3 | BR-F12-05, BR-F12-11, BR-F12-12, BR-F12-13, BR-F12-14 | `StockAdjustmentIntegrationTest#tcF12_3_1_05a_inactiveProductAllowed` |
| TC-F12.3.1-06a | AC-F12.3.1-06 | US-F12.3.1 | UC-F12.3 | BR-F12-14, BR-F12-05, BR-F12-11, BR-F12-12, BR-F12-13 | `StockAdjustmentIntegrationTest#tcF12_3_1_06a_auditLogRecorded` |
| TC-F12.3.1-07a | AC-F12.3.1-07 | US-F12.3.1 | UC-F12.3 | BR-F12-11, BR-F12-05, BR-F12-12, BR-F12-13, BR-F12-14 | `PosPaymentIntegrationTest#tcF12_3_1_07a_refundPaidPosInvoiceDoesNotRestoreStock` |
| TC-F12.3.1-08a | AC-F12.3.1-08 | US-F12.3.1 | UC-F12.3 | BR-F12-13, BR-F12-05, BR-F12-11, BR-F12-12, BR-F12-14 | `StockAdjustmentIntegrationTest#tcF12_3_1_08a_scopeAndAuthorization` |
| TC-F12.3.2-01a | AC-F12.3.2-01 | US-F12.3.2 | UC-F12.3 | BR-F12-06, BR-F12-13 | `MinQuantityIntegrationTest#tcF12_3_2_01a_setMinQuantityUpdatesStockStatus` |
| TC-F12.3.2-01b | AC-F12.3.2-01 | US-F12.3.2 | UC-F12.3 | BR-F12-06, BR-F12-13 | `features/sales/pages/InventoryPage.test.tsx › TC-F12.3.2-01b: đặt mức cảnh báo mới và cập nhật tình trạng ` |
| TC-F12.3.2-02a | AC-F12.3.2-02 | US-F12.3.2 | UC-F12.3 | BR-F12-06, BR-F12-13 | `MinQuantityIntegrationTest#tcF12_3_2_02a_setMinQuantityWhenInventoryMissing` |
| TC-F12.3.2-03a | AC-F12.3.2-03 | US-F12.3.2 | UC-F12.3 | BR-F12-06, BR-F12-13 | `MinQuantityIntegrationTest#tcF12_3_2_03a_minQuantityBoundaries` |
| TC-F12.3.2-04a | AC-F12.3.2-04 | US-F12.3.2 | UC-F12.3 | BR-F12-06, BR-F12-13 | `MinQuantityIntegrationTest#tcF12_3_2_04a_independentPerBranch` |
| TC-F12.4.1-01a | AC-F12.4.1-01 | US-F12.4.1 | UC-F12.4 | BR-F12-07, BR-F12-08, BR-F12-13, BR-F18-14 | `InventoryQueryIntegrationTest#tcF12_4_1_01a_stockStatusMappingAndMissingInventory` |
| TC-F12.4.1-01b | AC-F12.4.1-01 | US-F12.4.1 | UC-F12.4 | BR-F12-07, BR-F12-08, BR-F12-13, BR-F18-14 | `StockStatusTest#tcF12_4_1_01a_stockStatusBoundaries` |
| TC-F12.4.1-01b | AC-F12.4.1-01 | US-F12.4.1 | UC-F12.4 | BR-F12-07, BR-F12-08, BR-F12-13, BR-F18-14 | `features/sales/pages/InventoryPage.test.tsx › TC-F12.4.1-01b: hiển thị đúng nhãn tình trạng Còn hàng, Sắp ` |
| TC-F12.4.1-01c | AC-F12.4.1-01 | US-F12.4.1 | UC-F12.4 | BR-F12-07, BR-F12-08, BR-F12-13, BR-F18-14 | `features/sales/pages/InventoryPage.test.tsx › TC-F12.4.1-01c: ở khung nhìn hẹp (360px), bỏ ghim phải cột T` |
| TC-F12.4.1-02a | AC-F12.4.1-02 | US-F12.4.1 | UC-F12.4 | BR-F12-07, BR-F12-08, BR-F12-13, BR-F18-14 | `InventoryQueryIntegrationTest#tcF12_4_1_02a_summaryExcludesInactiveAndFilterLowOut` |
| TC-F12.4.1-02b | AC-F12.4.1-02 | US-F12.4.1 | UC-F12.4 | BR-F12-07, BR-F12-08, BR-F12-13, BR-F18-14 | `features/sales/pages/InventoryPage.test.tsx › TC-F12.4.1-02b, TC-F12.4.1-03b: hiện thẻ Cần nhập: N và gọi ` |
| TC-F12.4.1-03a | AC-F12.4.1-03 | US-F12.4.1 | UC-F12.4 | BR-F12-07, BR-F12-08, BR-F12-13, BR-F18-14 | `InventoryQueryIntegrationTest#tcF12_4_1_03a_searchBySkuOrVietnameseName` |
| TC-F12.4.1-03b | AC-F12.4.1-03 | US-F12.4.1 | UC-F12.4 | BR-F12-07, BR-F12-08, BR-F12-13, BR-F18-14 | `features/sales/pages/InventoryPage.test.tsx › TC-F12.4.1-02b, TC-F12.4.1-03b: hiện thẻ Cần nhập: N và gọi ` |
| TC-F12.4.1-04a | AC-F12.4.1-04 | US-F12.4.1 | UC-F12.4 | BR-F12-08, BR-F12-07, BR-F12-13, BR-F18-14 | `InventoryQueryIntegrationTest#tcF12_4_1_04a_movementsHistoryNewestFirst` |
| TC-F12.4.1-04b | AC-F12.4.1-04 | US-F12.4.1 | UC-F12.4 | BR-F12-08, BR-F12-07, BR-F12-13, BR-F18-14 | `features/sales/pages/InventoryPage.test.tsx › TC-F12.4.1-04b: mở ngăn kéo lịch sử kho hiện số có dấu, mã h` |
| TC-F12.4.1-05a | AC-F12.4.1-05 | US-F12.4.1 | UC-F12.4 | BR-F12-13, BR-F12-07, BR-F12-08, BR-F18-14 | `InventoryQueryIntegrationTest#tcF12_4_1_05a_branchScope` |
| TC-F12.4.1-05b | AC-F12.4.1-05 | US-F12.4.1 | UC-F12.4 | BR-F12-13, BR-F12-07, BR-F12-08, BR-F18-14 | `features/sales/pages/InventoryPage.test.tsx › TC-F12.1.1-09b, TC-F12.4.1-05b: quản lý dùng kho chi nhánh m` |
| TC-F12.4.1-05c | AC-F12.4.1-05 | US-F12.4.1 | UC-F12.4 | BR-F12-13, BR-F12-07, BR-F12-08, BR-F18-14 | `features/sales/pages/InventoryPage.test.tsx › TC-F12.4.1-05c: đổi chi nhánh đóng biểu mẫu cũ và thao tác k` |
| TC-F12.4.1-06a | AC-F12.4.1-06 | US-F12.4.1 | UC-F12.4 | BR-F12-13, BR-F12-07, BR-F12-08, BR-F18-14 | `InventoryQueryIntegrationTest#tcF12_4_1_06a_receptionistForbidden` |
| TC-F12.4.1-06b | AC-F12.4.1-06 | US-F12.4.1 | UC-F12.4 | BR-F12-13, BR-F12-07, BR-F12-08, BR-F18-14 | `features/sales/pages/InventoryPage.test.tsx › TC-F12.4.1-06b: lễ tân không có mục Kho trong menu, không mở` |
| TC-F12.4.1-07a | AC-F12.4.1-07 | US-F12.4.1 | UC-F12.4 | BR-F12-08, BR-F12-07, BR-F12-13, BR-F18-14 | `InventoryQueryIntegrationTest#tcF12_4_1_07a_invalidMovementFiltersReturn400` |
| TC-F12.4.1-08a | AC-F12.4.1-08 | US-F12.4.1 | UC-F12.4 | BR-F18-14, BR-F12-07, BR-F12-08, BR-F12-13 | `features/sales/pages/InventoryPage.test.tsx › TC-F12.4.1-08a: Toàn chuỗi hiện lời nhắc và không gọi API kh` |
| TC-F12.5.1-01a | AC-F12.5.1-01 | US-F12.5.1 | UC-F12.5 | BR-F12-16, BR-F12-03, BR-F12-09, BR-F12-10, BR-F12-13, BR-F12-17 | `PosInvoiceIntegrationTest#tcF12_5_1_01a_createPosInvoiceForWalkInCustomer` |
| TC-F12.5.1-01b | AC-F12.5.1-01 | US-F12.5.1 | UC-F12.5 | BR-F12-16, BR-F12-03, BR-F12-09, BR-F12-10, BR-F12-13, BR-F12-17 | `features/sales/api/pos-api.test.ts › TC-F12.5.1-01b: gọi đúng API hàng bán, lập hóa đơn chỉ gửi p` |
| TC-F12.5.1-02a | AC-F12.5.1-02 | US-F12.5.1 | UC-F12.5 | BR-F12-03, BR-F12-09, BR-F12-10, BR-F12-13, BR-F12-16, BR-F12-17 | `PosInvoiceIntegrationTest#tcF12_5_1_02a_ignoresClientUnitPriceAndTotal` |
| TC-F12.5.1-02b | AC-F12.5.1-02 | US-F12.5.1 | UC-F12.5 | BR-F12-03, BR-F12-09, BR-F12-10, BR-F12-13, BR-F12-16, BR-F12-17 | `features/sales/pages/PosPage.test.tsx › TC-F12.5.1-08b, TC-F12.5.1-02b: món hết hàng hiện mờ và khôn` |
| TC-F12.5.1-02c | AC-F12.5.1-02 | US-F12.5.1 | UC-F12.5 | BR-F12-03, BR-F12-09, BR-F12-10, BR-F12-13, BR-F12-16, BR-F12-17 | `features/sales/pages/PosPage.test.tsx › TC-F12.5.1-02c: không thêm được món trong lúc đang lập hóa đ` |
| TC-F12.5.1-03a | AC-F12.5.1-03 | US-F12.5.1 | UC-F12.5 | BR-F12-10, BR-F12-03, BR-F12-09, BR-F12-13, BR-F12-16, BR-F12-17 | `PosInvoiceIntegrationTest#tcF12_5_1_03a_insufficientStockReturns422` |
| TC-F12.5.1-04a | AC-F12.5.1-04 | US-F12.5.1 | UC-F12.5 | BR-F12-09, BR-F12-03, BR-F12-10, BR-F12-13, BR-F12-16, BR-F12-17 | `PosInvoiceIntegrationTest#tcF12_5_1_04a_creatingPendingInvoiceDoesNotReserveStock` |
| TC-F12.5.1-05a | AC-F12.5.1-05 | US-F12.5.1 | UC-F12.5 | BR-F12-17, BR-F12-03, BR-F12-09, BR-F12-10, BR-F12-13, BR-F12-16 | `PosInvoiceIntegrationTest#tcF12_5_1_05a_invalidCartReturns400AndMissingProductReturns404` |
| TC-F12.5.1-05b | AC-F12.5.1-05 | US-F12.5.1 | UC-F12.5 | BR-F12-17, BR-F12-03, BR-F12-09, BR-F12-10, BR-F12-13, BR-F12-16 | `features/sales/pages/PosPage.test.tsx › TC-F12.5.1-05b: chặn thêm quá 30 dòng khác nhau vào giỏ hàng` |
| TC-F12.5.1-06a | AC-F12.5.1-06 | US-F12.5.1 | UC-F12.5 | BR-F12-15, BR-F12-03, BR-F12-09, BR-F12-10, BR-F12-13, BR-F12-16, BR-F12-17 | `PosInvoiceIntegrationTest#tcF12_5_1_06a_inactiveProductReturns422` |
| TC-F12.5.1-07a | AC-F12.5.1-07 | US-F12.5.1 | UC-F12.5 | BR-F12-13, BR-F12-03, BR-F12-09, BR-F12-10, BR-F12-16, BR-F12-17 | `PosInvoiceIntegrationTest#tcF12_5_1_07a_authorizationForPosApis` |
| TC-F12.5.1-07b | AC-F12.5.1-07 | US-F12.5.1 | UC-F12.5 | BR-F12-13, BR-F12-03, BR-F12-09, BR-F12-10, BR-F12-16, BR-F12-17 | `features/sales/pages/PosPage.test.tsx › TC-F12.5.1-07b: chủ chuỗi và huấn luyện viên không có quyền ` |
| TC-F12.5.1-08a | AC-F12.5.1-08 | US-F12.5.1 | UC-F12.5 | BR-F12-13, BR-F12-03, BR-F12-09, BR-F12-10, BR-F12-16, BR-F12-17 | `PosInvoiceIntegrationTest#tcF12_5_1_08a_listSellableProductsWithBranchStock` |
| TC-F12.5.1-08b | AC-F12.5.1-08 | US-F12.5.1 | UC-F12.5 | BR-F12-13, BR-F12-03, BR-F12-09, BR-F12-10, BR-F12-16, BR-F12-17 | `features/sales/pages/PosPage.test.tsx › TC-F12.5.1-08b, TC-F12.5.1-02b: món hết hàng hiện mờ và khôn` |
| TC-F12.5.1-08c | AC-F12.5.1-08 | US-F12.5.1 | UC-F12.5 | BR-F12-13, BR-F12-03, BR-F12-09, BR-F12-10, BR-F12-16, BR-F12-17 | `features/sales/pages/PosPage.test.tsx › TC-F12.5.1-08c: sản phẩm không có đơn vị tính không hiện chữ` |
| TC-F12.5.1-09a | AC-F12.5.1-09 | US-F12.5.1 | UC-F12.5 | BR-F14-14, BR-F12-03, BR-F12-09, BR-F12-10, BR-F12-13, BR-F12-16, BR-F12-17 | `PosPaymentIntegrationTest#tcF12_5_1_09a_applyPromotionToPosInvoiceDistributesDiscountAndKeepsStock` |
| TC-F12.5.1-09b | AC-F12.5.1-09 | US-F12.5.1 | UC-F12.5 | BR-F14-14, BR-F12-03, BR-F12-09, BR-F12-10, BR-F12-13, BR-F12-16, BR-F12-17 | `features/sales/pages/PosPage.test.tsx › TC-F12.5.1-09b, TC-F12.6.1-01b: áp và gỡ mã giảm giá qua M-1` |
| TC-F12.5.1-09c | AC-F12.5.1-09 | US-F12.5.1 | UC-F12.5 | BR-F14-14, BR-F12-03, BR-F12-09, BR-F12-10, BR-F12-13, BR-F12-16, BR-F12-17 | `features/sales/pages/PosPage.test.tsx › TC-F12.5.1-09c: mã VietQR tự tải lại theo tổng mới khi áp ho` |
| TC-F12.5.1-09d | AC-F12.5.1-09 | US-F12.5.1 | UC-F12.5 | BR-F14-14, BR-F12-03, BR-F12-09, BR-F12-10, BR-F12-13, BR-F12-16, BR-F12-17 | `features/sales/pages/PosPage.test.tsx › TC-F12.5.1-09d: tổng VietQR lệch tổng đang hiện thì tự tải l` |
| TC-F12.5.1-09e | AC-F12.5.1-09 | US-F12.5.1 | UC-F12.5 | BR-F14-14, BR-F12-03, BR-F12-09, BR-F12-10, BR-F12-13, BR-F12-16, BR-F12-17 | `features/sales/pages/PosPage.test.tsx › TC-F12.5.1-09e: lấy VietQR bị từ chối vì hóa đơn không còn c` |
| TC-F12.5.1-09f | AC-F12.5.1-09 | US-F12.5.1 | UC-F12.5 | BR-F14-14, BR-F12-03, BR-F12-09, BR-F12-10, BR-F12-13, BR-F12-16, BR-F12-17 | `features/sales/pages/PosPage.test.tsx › TC-F12.5.1-09f: áp mã bị 409 thì đọc lại hóa đơn` |
| TC-F12.5.1-10a | AC-F12.5.1-10 | US-F12.5.1 | UC-F12.5 | BR-F12-10, BR-F12-03, BR-F12-09, BR-F12-13, BR-F12-16, BR-F12-17 | `PosInvoiceIntegrationTest#tcF12_5_1_10a_cancelPendingPosInvoiceDoesNotChangeStock` |
| TC-F12.5.1-10b | AC-F12.5.1-10 | US-F12.5.1 | UC-F12.5 | BR-F12-10, BR-F12-03, BR-F12-09, BR-F12-13, BR-F12-16, BR-F12-17 | `features/sales/pages/PosPage.test.tsx › TC-F12.6.1-03b, TC-F12.5.1-10b: lỗi 422 thiếu hàng hiện nguy` |
| TC-F12.5.1-10c | AC-F12.5.1-10 | US-F12.5.1 | UC-F12.5 | BR-F12-10, BR-F12-03, BR-F12-09, BR-F12-13, BR-F12-16, BR-F12-17 | `features/sales/pages/PosPage.test.tsx › TC-F12.5.1-10c: hủy bị từ chối vì hóa đơn đã thu ở nơi khác ` |
| TC-F12.6.1-01a | AC-F12.6.1-01 | US-F12.6.1 | UC-F12.6 | BR-F12-09, BR-F12-10, BR-F12-11, BR-F12-12 | `StockDeductionTest#tcF12_6_1_01a_deductCorrectlyAndRequiresTransaction` |
| TC-F12.6.1-01b | AC-F12.6.1-01 | US-F12.6.1 | UC-F12.6 | BR-F12-09, BR-F12-10, BR-F12-11, BR-F12-12 | `PosPaymentIntegrationTest#tcF12_6_1_01b_payPosInvoiceDeductsStockAndRecordsOutMovements` |
| TC-F12.6.1-01b | AC-F12.6.1-01 | US-F12.6.1 | UC-F12.6 | BR-F12-09, BR-F12-10, BR-F12-11, BR-F12-12 | `features/sales/pages/PosPage.test.tsx › TC-F12.5.1-09b, TC-F12.6.1-01b: áp và gỡ mã giảm giá qua M-1` |
| TC-F12.6.1-01c | AC-F12.6.1-01 | US-F12.6.1 | UC-F12.6 | BR-F12-09, BR-F12-10, BR-F12-11, BR-F12-12 | `features/sales/pages/PosPage.test.tsx › TC-F12.6.1-01c: hóa đơn mới lập sau khi thu tiền không giữ t` |
| TC-F12.6.1-01d | AC-F12.6.1-01 | US-F12.6.1 | UC-F12.6 | BR-F12-09, BR-F12-10, BR-F12-11, BR-F12-12 | `features/sales/pages/PosPage.test.tsx › TC-F12.6.1-01d: mất phản hồi khi thu tiền thì đọc lại hóa đơ` |
| TC-F12.6.1-02a | AC-F12.6.1-02 | US-F12.6.1 | UC-F12.6 | BR-F12-09, BR-F12-10, BR-F12-11, BR-F12-12 | `PosPaymentIntegrationTest#tcF12_6_1_02a_payPreviousDayPendingPosInvoiceViaF5DeductsStock` |
| TC-F12.6.1-03a | AC-F12.6.1-03 | US-F12.6.1 | UC-F12.6 | BR-F12-09, BR-F12-10, BR-F12-11, BR-F12-12 | `PosPaymentIntegrationTest#tcF12_6_1_03a_insufficientStockAtPaymentReturns422AndKeepsPending` |
| TC-F12.6.1-03b | AC-F12.6.1-03 | US-F12.6.1 | UC-F12.6 | BR-F12-09, BR-F12-10, BR-F12-11, BR-F12-12 | `features/sales/pages/PosPage.test.tsx › TC-F12.6.1-03b, TC-F12.5.1-10b: lỗi 422 thiếu hàng hiện nguy` |
| TC-F12.6.1-03c | AC-F12.6.1-03 | US-F12.6.1 | UC-F12.6 | BR-F12-09, BR-F12-10, BR-F12-11, BR-F12-12 | `features/sales/pages/PosPage.test.tsx › TC-F12.6.1-03c: 422 vì hóa đơn đã bị hủy ở nơi khác thì khôn` |
| TC-F12.6.1-04a | AC-F12.6.1-04 | US-F12.6.1 | UC-F12.6 | BR-F12-09, BR-F12-10, BR-F12-11, BR-F12-12 | `StockDeductionTest#tcF12_6_1_04a_insufficientLineRollsBackAll` |
| TC-F12.6.1-04b | AC-F12.6.1-04 | US-F12.6.1 | UC-F12.6 | BR-F12-09, BR-F12-10, BR-F12-11, BR-F12-12 | `PosPaymentIntegrationTest#tcF12_6_1_04b_partialShortageRollsBackAllStockDeductions` |
| TC-F12.6.1-05a | AC-F12.6.1-05 | US-F12.6.1 | UC-F12.6 | BR-F12-12, BR-F12-09, BR-F12-10, BR-F12-11 | `StockDeductionTest#tcF12_6_1_05a_concurrentLastItemRace` |
| TC-F12.6.1-05b | AC-F12.6.1-05 | US-F12.6.1 | UC-F12.6 | BR-F12-12, BR-F12-09, BR-F12-10, BR-F12-11 | `PosPaymentIntegrationTest#tcF12_6_1_05b_concurrentPaymentForLastItemAllowsOnlyOne` |
| TC-F12.6.1-06a | AC-F12.6.1-06 | US-F12.6.1 | UC-F12.6 | BR-F12-09, BR-F12-10, BR-F12-11, BR-F12-12 | `PosPaymentIntegrationTest#tcF12_6_1_06a_zeroTotalPosInvoiceStillDeductsStock` |
| TC-F12.6.1-07a | AC-F12.6.1-07 | US-F12.6.1 | UC-F12.6 | BR-F12-09, BR-F12-10, BR-F12-11, BR-F12-12 | `PosPaymentIntegrationTest#tcF12_6_1_07a_packageInvoicePaymentDoesNotTouchStock` |
| TC-F13.1.1-01a | AC-F13.1.1-01 | US-F13.1.1 | UC-F13.1 | BR-F13-02, BR-F13-01, BR-F13-03, BR-F13-08 | `ShiftServiceIntegrationTest#createShiftSavesUtcAndAuditFields` |
| TC-F13.1.1-01b | AC-F13.1.1-01 | US-F13.1.1 | UC-F13.1 | BR-F13-02, BR-F13-01, BR-F13-03, BR-F13-08 | `features/hr/components/ShiftFormModal.test.tsx › TC-F13.1.1-01b: gửi đúng nhân viên, ngày, giờ bắt đầu và giờ` |
| TC-F13.1.1-02a | AC-F13.1.1-02 | US-F13.1.1 | UC-F13.1 | BR-F13-02, BR-F13-01, BR-F13-03, BR-F13-08 | `ShiftServiceIntegrationTest#managerCanScheduleShiftForSelf` |
| TC-F13.1.1-03a | AC-F13.1.1-03 | US-F13.1.1 | UC-F13.1 | BR-F13-01, BR-F13-02, BR-F13-03, BR-F13-08 | `ShiftServiceIntegrationTest#rejectsOtherBranchOrInactiveStaff` |
| TC-F13.1.1-04a | AC-F13.1.1-04 | US-F13.1.1 | UC-F13.1 | BR-F13-02, BR-F13-01, BR-F13-03, BR-F13-08 | `ShiftServiceIntegrationTest#rejectsNonPositiveDuration` |
| TC-F13.1.1-04b | AC-F13.1.1-04 | US-F13.1.1 | UC-F13.1 | BR-F13-02, BR-F13-01, BR-F13-03, BR-F13-08 | `features/hr/components/ShiftFormModal.test.tsx › TC-F13.1.1-04b, TC-F13.1.1-05b: không gửi ca ngược giờ hoặc ` |
| TC-F13.1.1-05a | AC-F13.1.1-05 | US-F13.1.1 | UC-F13.1 | BR-F13-02, BR-F13-01, BR-F13-03, BR-F13-08 | `ShiftServiceIntegrationTest#rejectsShiftAlreadyStarted` |
| TC-F13.1.1-05b | AC-F13.1.1-05 | US-F13.1.1 | UC-F13.1 | BR-F13-02, BR-F13-01, BR-F13-03, BR-F13-08 | `features/hr/components/ShiftFormModal.test.tsx › TC-F13.1.1-04b, TC-F13.1.1-05b: không gửi ca ngược giờ hoặc ` |
| TC-F13.1.1-06a | AC-F13.1.1-06 | US-F13.1.1 | UC-F13.1 | BR-F13-03, BR-F13-01, BR-F13-02, BR-F13-08 | `ShiftServiceIntegrationTest#rejectsOverlappingAllowsAdjacent` |
| TC-F13.1.1-07a | AC-F13.1.1-07 | US-F13.1.1 | UC-F13.1 | BR-F13-03, BR-F13-04, BR-F13-01, BR-F13-02, BR-F13-08 | `ShiftServiceIntegrationTest#deletedShiftDoesNotBlockOverlap` |
| TC-F13.1.1-08a | AC-F13.1.1-08 | US-F13.1.1 | UC-F13.1 | BR-F13-03, BR-F13-17, BR-F13-01, BR-F13-02, BR-F13-08 | `ShiftConcurrencyIntegrationTest#concurrentShiftCreationPreventsDoubleBooking` |
| TC-F13.1.1-09a | AC-F13.1.1-09 | US-F13.1.1 | UC-F13.1 | BR-F13-01, BR-F13-02, BR-F13-03, BR-F13-08 | `ShiftControllerTest#rejectsForbiddenRolesOnCreateShift` |
| TC-F13.1.1-09b | AC-F13.1.1-09 | US-F13.1.1 | UC-F13.1 | BR-F13-01, BR-F13-02, BR-F13-03, BR-F13-08 | `features/hr/pages/ShiftsPage.test.tsx › TC-F13.1.1-09b: chủ chuỗi chọn chi nhánh và chỉ xem lịch ca` |
| TC-F13.1.1-10a | AC-F13.1.1-10 | US-F13.1.1 | UC-F13.1 | BR-F13-08, BR-F13-01, BR-F13-02, BR-F13-03 | `ShiftServiceIntegrationTest#listBranchShiftsFiltersAndSorts` |
| TC-F13.1.1-10b | AC-F13.1.1-10 | US-F13.1.1 | UC-F13.1 | BR-F13-08, BR-F13-01, BR-F13-02, BR-F13-03 | `features/hr/pages/ShiftsPage.test.tsx › TC-F13.1.1-10b: xem tuần hiện tại; nút theo ca đã bắt đầu ha` |
| TC-F13.1.1-10c | AC-F13.1.1-10 | US-F13.1.1 | UC-F13.1 | BR-F13-08, BR-F13-01, BR-F13-02, BR-F13-03 | `ShiftServiceIntegrationTest#sameTimeShiftsAreSortedByVietnameseName` |
| TC-F13.1.2-01a | AC-F13.1.2-01 | US-F13.1.2 | UC-F13.1 | BR-F13-02, BR-F13-03, BR-F13-04 | `ShiftServiceIntegrationTest#updateShiftModifiesInPlace` |
| TC-F13.1.2-02a | AC-F13.1.2-02 | US-F13.1.2 | UC-F13.1 | BR-F13-03, BR-F13-02, BR-F13-04 | `ShiftServiceIntegrationTest#updateReassignOverlapPreservesOriginalShift` |
| TC-F13.1.2-02b | AC-F13.1.2-02 | US-F13.1.2 | UC-F13.1 | BR-F13-03, BR-F13-02, BR-F13-04 | `features/hr/pages/ShiftsPage.test.tsx › TC-F13.1.2-02b: server từ chối thì form còn nguyên và hiện đ` |
| TC-F13.1.2-03a | AC-F13.1.2-03 | US-F13.1.2 | UC-F13.1 | BR-F13-04, BR-F13-02, BR-F13-03 | `ShiftServiceIntegrationTest#deleteShiftSoftDeletesAndLogsAudit` |
| TC-F13.1.2-03b | AC-F13.1.2-03 | US-F13.1.2 | UC-F13.1 | BR-F13-04, BR-F13-02, BR-F13-03 | `features/hr/pages/ShiftsPage.test.tsx › TC-F13.1.2-03b: bỏ ca phải xác nhận; ca biến khỏi lịch và có` |
| TC-F13.1.2-04a | AC-F13.1.2-04 | US-F13.1.2 | UC-F13.1 | BR-F13-04, BR-F13-02, BR-F13-03 | `ShiftServiceIntegrationTest#cannotUpdateOrDeleteStartedShift` |
| TC-F13.1.2-04b | AC-F13.1.2-04 | US-F13.1.2 | UC-F13.1 | BR-F13-04, BR-F13-02, BR-F13-03 | `features/hr/pages/ShiftsPage.test.tsx › TC-F13.1.2-04b: ca vừa tới giờ lúc bấm xác nhận thì không gử` |
| TC-F13.1.2-05a | AC-F13.1.2-05 | US-F13.1.2 | UC-F13.1 | BR-F13-04, BR-F13-02, BR-F13-03 | `ShiftServiceIntegrationTest#deletedShiftReturns404` |
| TC-F13.1.2-06a | AC-F13.1.2-06 | US-F13.1.2 | UC-F13.1 | BR-F13-01, BR-F13-02, BR-F13-03, BR-F13-04 | `ShiftServiceIntegrationTest#crossBranchUpdateOrDeleteReturns403` |
| TC-F13.2.1-01a | AC-F13.2.1-01 | US-F13.2.1 | UC-F13.2 | BR-F13-05, BR-F13-06, BR-F13-07, BR-F13-15 | `ShiftDtoTest#unmarkedAndImplicitOnTime` |
| TC-F13.2.1-02a | AC-F13.2.1-02 | US-F13.2.1 | UC-F13.2 | BR-F13-06, BR-F13-05, BR-F13-07, BR-F13-15 | `AttendanceServiceIntegrationTest#recordAbsentCreatesSingleRow` |
| TC-F13.2.1-02b | AC-F13.2.1-02 | US-F13.2.1 | UC-F13.2 | BR-F13-06, BR-F13-05, BR-F13-07, BR-F13-15 | `features/hr/pages/ShiftsPage.test.tsx › TC-F13.2.1-02b: ghi vắng xong thì lịch tải lại và hiện trạng` |
| TC-F13.2.1-03a | AC-F13.2.1-03 | US-F13.2.1 | UC-F13.2 | BR-F13-06, BR-F13-05, BR-F13-07, BR-F13-15 | `AttendanceServiceIntegrationTest#recordLateStoresUtcTimestamp` |
| TC-F13.2.1-03b | AC-F13.2.1-03 | US-F13.2.1 | UC-F13.2 | BR-F13-06, BR-F13-05, BR-F13-07, BR-F13-15 | `features/hr/components/AttendanceModal.test.tsx › TC-F13.2.1-03b: ô giờ vào chỉ hiện khi đi muộn, giờ ra chỉ k` |
| TC-F13.2.1-04a | AC-F13.2.1-04 | US-F13.2.1 | UC-F13.2 | BR-F13-06, BR-F13-05, BR-F13-07, BR-F13-15 | `AttendanceServiceIntegrationTest#rejectsInvalidLateCheckInTime` |
| TC-F13.2.1-04b | AC-F13.2.1-04 | US-F13.2.1 | UC-F13.2 | BR-F13-06, BR-F13-05, BR-F13-07, BR-F13-15 | `features/hr/components/AttendanceModal.test.tsx › TC-F13.2.1-04b: không gửi giờ vào trống hoặc ngoài ca` |
| TC-F13.2.1-05a | AC-F13.2.1-05 | US-F13.2.1 | UC-F13.2 | BR-F13-06, BR-F13-05, BR-F13-07, BR-F13-15 | `AttendanceServiceIntegrationTest#recordEarlyLeaveAndRejectsBoundaryTimes` |
| TC-F13.2.1-06a | AC-F13.2.1-06 | US-F13.2.1 | UC-F13.2 | BR-F13-06, BR-F13-05, BR-F13-07, BR-F13-15 | `AttendanceServiceIntegrationTest#updateAttendanceKeepsSingleRow` |
| TC-F13.2.1-06b | AC-F13.2.1-06 | US-F13.2.1 | UC-F13.2 | BR-F13-06, BR-F13-05, BR-F13-07, BR-F13-15 | `features/hr/components/AttendanceModal.test.tsx › TC-F13.2.1-06b: mở lại ca đã ghi thì giữ nguyên giờ đã lưu, ` |
| TC-F13.2.1-07a | AC-F13.2.1-07 | US-F13.2.1 | UC-F13.2 | BR-F13-06, BR-F13-05, BR-F13-07, BR-F13-15 | `AttendanceServiceIntegrationTest#resetOnTimeClearsCheckTimes` |
| TC-F13.2.1-08a | AC-F13.2.1-08 | US-F13.2.1 | UC-F13.2 | BR-F13-07, BR-F13-05, BR-F13-06, BR-F13-15 | `AttendanceServiceIntegrationTest#cannotRecordFutureShift` |
| TC-F13.2.1-09a | AC-F13.2.1-09 | US-F13.2.1 | UC-F13.2 | BR-F13-07, BR-F13-05, BR-F13-06, BR-F13-15 | `AttendanceServiceIntegrationTest#canRecordOngoingShift` |
| TC-F13.2.1-10a | AC-F13.2.1-10 | US-F13.2.1 | UC-F13.2 | BR-F13-15, BR-F13-05, BR-F13-06, BR-F13-07 | `AttendanceServiceIntegrationTest#confirmedPayrollBlocksOnlyThatStaff` |
| TC-F13.2.1-11a | AC-F13.2.1-11 | US-F13.2.1 | UC-F13.2 | BR-F13-01, BR-F13-04, BR-F13-05, BR-F13-06, BR-F13-07, BR-F13-15 | `AttendanceServiceIntegrationTest#crossBranchIs403AndDeletedIs404` |
| TC-F13.3.1-01a | AC-F13.3.1-01 | US-F13.3.1 | UC-F13.3 | BR-F13-01, BR-F13-08, BR-F13-05 | `MyShiftIntegrationTest#returnsOnlyOwnNonDeletedShifts` |
| TC-F13.3.1-01b | AC-F13.3.1-01 | US-F13.3.1 | UC-F13.3 | BR-F13-01, BR-F13-08, BR-F13-05 | `features/hr/pages/MyShiftsPage.test.tsx › TC-F13.3.1-01b: chỉ xem, không có nút vào ca, ra ca hay sửa` |
| TC-F13.3.1-02a | AC-F13.3.1-02 | US-F13.3.1 | UC-F13.3 | BR-F13-05, BR-F13-01, BR-F13-08 | `ShiftDtoTest#mapsAllAttendanceStatuses` |
| TC-F13.3.1-02b | AC-F13.3.1-02 | US-F13.3.1 | UC-F13.3 | BR-F13-05, BR-F13-01, BR-F13-08 | `MyShiftIntegrationTest#displaysAttendanceStatuses` |
| TC-F13.3.1-02c | AC-F13.3.1-02 | US-F13.3.1 | UC-F13.3 | BR-F13-05, BR-F13-01, BR-F13-08 | `features/hr/pages/MyShiftsPage.test.tsx › TC-F13.3.1-02c: mở tuần hiện tại và hiện đúng trạng thái chấ` |
| TC-F13.3.1-03a | AC-F13.3.1-03 | US-F13.3.1 | UC-F13.3 | BR-F13-01, BR-F13-05, BR-F13-08 | `MyShiftIntegrationTest#rejectsOwnerAndMember` |
| TC-F13.3.1-04a | AC-F13.3.1-04 | US-F13.3.1 | UC-F13.3 | BR-F13-08, BR-F13-01, BR-F13-05 | `MyShiftIntegrationTest#rejectsInvalidDateRange` |
| TC-F13.3.1-04b | AC-F13.3.1-04 | US-F13.3.1 | UC-F13.3 | BR-F13-08, BR-F13-01, BR-F13-05 | `ShiftControllerTest#propagatesUnprocessableEntityForInvalidRange` |
| TC-F13.3.1-04c | AC-F13.3.1-04 | US-F13.3.1 | UC-F13.3 | BR-F13-08, BR-F13-01, BR-F13-05 | `ShiftServiceIntegrationTest#rejectsMissingDate` |
| TC-F13.4.1-01a | AC-F13.4.1-01 | US-F13.4.1 | UC-F13.4 | BR-F13-09, BR-F13-10, BR-F13-11 | `StaffSalaryIntegrationTest#listStaffSortedWithEditFlags` |
| TC-F13.4.1-01b | AC-F13.4.1-01 | US-F13.4.1 | UC-F13.4 | BR-F13-09, BR-F13-10, BR-F13-11 | `features/hr/components/StaffSalaryTable.test.tsx › TC-F13.4.1-01b: hiện đủ cột, "—" khi không có hoa hồng, ẩn n` |
| TC-F13.4.1-02a | AC-F13.4.1-02 | US-F13.4.1 | UC-F13.4 | BR-F13-10, BR-F13-11, BR-F13-09 | `StaffSalaryIntegrationTest#updateSalaryAndCommissionWritesAuditLog` |
| TC-F13.4.1-02b | AC-F13.4.1-02 | US-F13.4.1 | UC-F13.4 | BR-F13-10, BR-F13-11, BR-F13-09 | `features/hr/components/StaffSalaryTable.test.tsx › TC-F13.4.1-02b: gửi lương cứng và tỷ lệ đúng như đã gõ, nhận` |
| TC-F13.4.1-02c | AC-F13.4.1-02 | US-F13.4.1 | UC-F13.4 | BR-F13-10, BR-F13-11, BR-F13-09 | `IntegerRequestTest#rejectsFractionsWithFieldName` |
| TC-F13.4.1-02d | AC-F13.4.1-02 | US-F13.4.1 | UC-F13.4 | BR-F13-10, BR-F13-11, BR-F13-09 | `IntegerRequestTest#acceptsDecimalCommissionAndWholeSalary` |
| TC-F13.4.1-03a | AC-F13.4.1-03 | US-F13.4.1 | UC-F13.4 | BR-F13-11, BR-F13-09, BR-F13-10 | `StaffSalaryControllerTest#acceptsSalaryAndCommissionBoundaries` |
| TC-F13.4.1-03a | AC-F13.4.1-03 | US-F13.4.1 | UC-F13.4 | BR-F13-11, BR-F13-09, BR-F13-10 | `StaffSalaryControllerTest#rejectsInvalidSalaryAndCommissionBoundaries` |
| TC-F13.4.1-03b | AC-F13.4.1-03 | US-F13.4.1 | UC-F13.4 | BR-F13-11, BR-F13-09, BR-F13-10 | `features/hr/components/StaffSalaryTable.test.tsx › TC-F13.4.1-03b: chặn lương và tỷ lệ ngoài biên` |
| TC-F13.4.1-04a | AC-F13.4.1-04 | US-F13.4.1 | UC-F13.4 | BR-F13-11, BR-F13-09, BR-F13-10 | `StaffSalaryIntegrationTest#rejectsCommissionForNonTrainer` |
| TC-F13.4.1-04b | AC-F13.4.1-04 | US-F13.4.1 | UC-F13.4 | BR-F13-11, BR-F13-09, BR-F13-10 | `features/hr/components/StaffSalaryTable.test.tsx › TC-F13.4.1-04b: người không phải huấn luyện viên không có ô ` |
| TC-F13.4.1-05a | AC-F13.4.1-05 | US-F13.4.1 | UC-F13.4 | BR-F13-10, BR-F13-09, BR-F13-11 | `StaffSalaryIntegrationTest#managerCannotEditSelfOrPeerManager` |
| TC-F13.4.1-06a | AC-F13.4.1-06 | US-F13.4.1 | UC-F13.4 | BR-F13-10, BR-F13-09, BR-F13-11 | `StaffSalaryIntegrationTest#ownerCanEditManagerSalary` |
| TC-F13.4.1-07a | AC-F13.4.1-07 | US-F13.4.1 | UC-F13.4 | BR-F13-10, BR-F13-09, BR-F13-11 | `StaffSalaryIntegrationTest#managerCannotEditOtherBranchStaff` |
| TC-F13.4.1-08a | AC-F13.4.1-08 | US-F13.4.1 | UC-F13.4 | BR-F13-11, BR-F13-09, BR-F13-10 | `StaffSalaryIntegrationTest#updatingCommissionRateDoesNotMutatePastPtSessions` |
| TC-F13.4.1-09a | AC-F13.4.1-09 | US-F13.4.1 | UC-F13.4 | BR-F13-11, BR-F13-09, BR-F13-10 | `StaffSalaryIntegrationTest#noOpSalaryUpdateDoesNotWriteAuditLog` |
| TC-F13.4.1-09b | AC-F13.4.1-09 | US-F13.4.1 | UC-F13.4 | BR-F13-11, BR-F13-09, BR-F13-10 | `features/hr/pages/ShiftsPage.test.tsx › TC-F13.4.1-09b: sửa lương ở tab Nhân viên, bảng tải lại sau ` |
| TC-F13.4.1-10a | AC-F13.4.1-10 | US-F13.4.1 | UC-F13.4 | BR-F13-01, BR-F13-09, BR-F13-10, BR-F13-11 | `StaffSalaryIntegrationTest#rejectsReceptionistAndTrainer` |
| TC-F13.4.1-11a | AC-F13.4.1-11 | US-F13.4.1 | UC-F13.4 | BR-F13-10, BR-F13-09, BR-F13-11 | `StaffSalaryIntegrationTest#rejectsInactiveStaff` |
| TC-F13.5.1-01a | AC-F13.5.1-01 | US-F13.5.1 | UC-F13.5 | BR-F13-12, BR-F13-13, BR-F13-14 | `PayrollServiceIntegrationTest#calculatesFullPayrollFormulaAndCounts` |
| TC-F13.5.1-01b | AC-F13.5.1-01 | US-F13.5.1 | UC-F13.5 | BR-F13-12, BR-F13-13, BR-F13-14 | `PayrollCalculatorTest#calculatesStandardFormula` |
| TC-F13.5.1-01c | AC-F13.5.1-01 | US-F13.5.1 | UC-F13.5 | BR-F13-12, BR-F13-13, BR-F13-14 | `features/hr/components/PayrollTable.test.tsx › TC-F13.5.1-01c: mỗi dòng đủ cột theo thứ tự, tiền định dạng ` |
| TC-F13.5.1-01d | AC-F13.5.1-01 | US-F13.5.1 | UC-F13.5 | BR-F13-12, BR-F13-13, BR-F13-14 | `features/hr/pages/PayrollPage.test.tsx › TC-F13.5.1-01d, TC-F13.5.2-04b, TC-F13.5.2-06b: tháng chưa t` |
| TC-F13.5.1-02a | AC-F13.5.1-02 | US-F13.5.1 | UC-F13.5 | BR-F13-12, BR-F13-13, BR-F13-14 | `PayrollServiceIntegrationTest#commissionUsesSessionStartDateInVnTime` |
| TC-F13.5.1-03a | AC-F13.5.1-03 | US-F13.5.1 | UC-F13.5 | BR-F13-13, BR-F13-12, BR-F13-14 | `PayrollCalculatorTest#roundsDeductionHalfUpToIntegerVnd` |
| TC-F13.5.1-03b | AC-F13.5.1-03 | US-F13.5.1 | UC-F13.5 | BR-F13-13, BR-F13-12, BR-F13-14 | `PayrollCalculatorTest#doesNotOverflowAtMaxBaseSalary` |
| TC-F13.5.1-04a | AC-F13.5.1-04 | US-F13.5.1 | UC-F13.5 | BR-F13-12, BR-F13-13, BR-F13-14 | `PayrollCalculatorTest#zeroScheduledShiftsYieldsZeroDeduction` |
| TC-F13.5.1-04b | AC-F13.5.1-04 | US-F13.5.1 | UC-F13.5 | BR-F13-12, BR-F13-13, BR-F13-14 | `PayrollServiceIntegrationTest#staffWithoutShiftsOrPtSessionsGetsBaseSalary` |
| TC-F13.5.1-05a | AC-F13.5.1-05 | US-F13.5.1 | UC-F13.5 | BR-F13-13, BR-F13-12, BR-F13-14 | `PayrollCalculatorTest#allShiftsAbsentLeavesOnlyCommission` |
| TC-F13.5.1-06a | AC-F13.5.1-06 | US-F13.5.1 | UC-F13.5 | BR-F13-13, BR-F13-12, BR-F13-14 | `PayrollServiceIntegrationTest#excludesDeletedAndOtherMonthShiftsIncludesLateNightVnShift` |
| TC-F13.5.1-07a | AC-F13.5.1-07 | US-F13.5.1 | UC-F13.5 | BR-F13-14, BR-F13-12, BR-F13-13 | `PayrollServiceIntegrationTest#recalculateOverwritesDraftWithoutDuplicate` |
| TC-F13.5.1-07b | AC-F13.5.1-07 | US-F13.5.1 | UC-F13.5 | BR-F13-14, BR-F13-12, BR-F13-13 | `features/hr/pages/PayrollPage.test.tsx › TC-F13.5.1-07b: tính lại bản nháp thì bảng hiện số mới, vẫn ` |
| TC-F13.5.1-08a | AC-F13.5.1-08 | US-F13.5.1 | UC-F13.5 | BR-F13-14, BR-F13-12, BR-F13-13 | `PayrollServiceIntegrationTest#recalculateDoesNotTouchConfirmedRows` |
| TC-F13.5.1-08b | AC-F13.5.1-08 | US-F13.5.1 | UC-F13.5 | BR-F13-14, BR-F13-12, BR-F13-13 | `features/hr/pages/PayrollPage.test.tsx › TC-F13.5.1-08b: bảng đã chốt vẫn tính lại được và nói rõ số ` |
| TC-F13.5.1-09a | AC-F13.5.1-09 | US-F13.5.1 | UC-F13.5 | BR-F13-12, BR-F13-13, BR-F13-14 | `PayrollServiceIntegrationTest#rejectsCurrentAndFutureMonths` |
| TC-F13.5.1-09b | AC-F13.5.1-09 | US-F13.5.1 | UC-F13.5 | BR-F13-12, BR-F13-13, BR-F13-14 | `PayrollControllerTest#rejectsInvalidMonthOnGet` |
| TC-F13.5.1-09c | AC-F13.5.1-09 | US-F13.5.1 | UC-F13.5 | BR-F13-12, BR-F13-13, BR-F13-14 | `PayrollControllerTest#rejectsInvalidMonthOnPost` |
| TC-F13.5.1-09d | AC-F13.5.1-09 | US-F13.5.1 | UC-F13.5 | BR-F13-12, BR-F13-13, BR-F13-14 | `features/hr/pages/PayrollPage.test.tsx › TC-F13.5.1-09d: chỉ chọn được tháng đã kết thúc theo giờ Việ` |
| TC-F13.5.1-10a | AC-F13.5.1-10 | US-F13.5.1 | UC-F13.5 | BR-F13-12, BR-F13-13, BR-F13-14 | `PayrollServiceIntegrationTest#copiesBranchIdAndIsolatesByBranch` |
| TC-F13.5.1-10b | AC-F13.5.1-10 | US-F13.5.1 | UC-F13.5 | BR-F13-12, BR-F13-13, BR-F13-14 | `PayrollServiceIntegrationTest#calculateAtNewBranchDoesNotOverwriteOldBranchDraftAfterTransfer` |
| TC-F13.5.1-11a | AC-F13.5.1-11 | US-F13.5.1 | UC-F13.5 | BR-F13-01, BR-F13-12, BR-F13-13, BR-F13-14 | `PayrollServiceIntegrationTest#rejectsReceptionistTrainerAndMember` |
| TC-F13.5.1-11b | AC-F13.5.1-11 | US-F13.5.1 | UC-F13.5 | BR-F13-01, BR-F13-12, BR-F13-13, BR-F13-14 | `PayrollControllerTest#forbidsNonManagerRoles` |
| TC-F13.5.2-01a | AC-F13.5.2-01 | US-F13.5.2 | UC-F13.5 | BR-F13-15, BR-F13-14 | `PayrollServiceIntegrationTest#confirmLocksAllDraftRows` |
| TC-F13.5.2-01b | AC-F13.5.2-01 | US-F13.5.2 | UC-F13.5 | BR-F13-15, BR-F13-14 | `features/hr/pages/PayrollPage.test.tsx › TC-F13.5.2-01b: chốt phải xác nhận; chốt xong chỉ còn đánh d` |
| TC-F13.5.2-02a | AC-F13.5.2-02 | US-F13.5.2 | UC-F13.5 | BR-F13-15, BR-F13-14 | `PayrollServiceIntegrationTest#confirmRecalculatesLatestAttendanceBeforeLocking` |
| TC-F13.5.2-03a | AC-F13.5.2-03 | US-F13.5.2 | UC-F13.5 | BR-F13-15, BR-F13-14 | `PayrollServiceIntegrationTest#confirmBlockedWhenBookedPtSessionsRemain` |
| TC-F13.5.2-03b | AC-F13.5.2-03 | US-F13.5.2 | UC-F13.5 | BR-F13-15, BR-F13-14 | `features/hr/pages/PayrollPage.test.tsx › TC-F13.5.2-03b: còn buổi PT chưa xác nhận thì hiện đúng câu ` |
| TC-F13.5.2-04a | AC-F13.5.2-04 | US-F13.5.2 | UC-F13.5 | BR-F13-15, BR-F13-14 | `PayrollServiceIntegrationTest#confirmWithoutCalculateReturns422` |
| TC-F13.5.2-04b | AC-F13.5.2-04 | US-F13.5.2 | UC-F13.5 | BR-F13-15, BR-F13-14 | `features/hr/pages/PayrollPage.test.tsx › TC-F13.5.1-01d, TC-F13.5.2-04b, TC-F13.5.2-06b: tháng chưa t` |
| TC-F13.5.2-05a | AC-F13.5.2-05 | US-F13.5.2 | UC-F13.5 | BR-F13-14, BR-F13-15 | `PayrollServiceIntegrationTest#markPaidTransitionsConfirmedToPaid` |
| TC-F13.5.2-05b | AC-F13.5.2-05 | US-F13.5.2 | UC-F13.5 | BR-F13-14, BR-F13-15 | `features/hr/pages/PayrollPage.test.tsx › TC-F13.5.2-05b: đánh dấu đã trả bảng đã chốt` |
| TC-F13.5.2-05c | AC-F13.5.2-05 | US-F13.5.2 | UC-F13.5 | BR-F13-14, BR-F13-15 | `features/hr/pages/PayrollPage.test.tsx › TC-F13.5.2-05c: bảng vừa có dòng nháp vừa có dòng đã chốt th` |
| TC-F13.5.2-06a | AC-F13.5.2-06 | US-F13.5.2 | UC-F13.5 | BR-F13-14, BR-F13-15 | `PayrollServiceIntegrationTest#markPaidWhenNotConfirmedReturns422` |
| TC-F13.5.2-06b | AC-F13.5.2-06 | US-F13.5.2 | UC-F13.5 | BR-F13-14, BR-F13-15 | `features/hr/pages/PayrollPage.test.tsx › TC-F13.5.1-01d, TC-F13.5.2-04b, TC-F13.5.2-06b: tháng chưa t` |
| TC-F13.5.2-07a | AC-F13.5.2-07 | US-F13.5.2 | UC-F13.5 | BR-F13-17, BR-F13-14, BR-F13-15 | `PayrollConcurrencyIntegrationTest#concurrentConfirmAllowsOnlyOneWinner` |
| TC-F13.5.2-08a | AC-F13.5.2-08 | US-F13.5.2 | UC-F13.5 | BR-F13-01, BR-F13-14, BR-F13-15 | `PayrollServiceIntegrationTest#ownerCanViewSamePayrollButCannotMutate` |
| TC-F13.5.2-08b | AC-F13.5.2-08 | US-F13.5.2 | UC-F13.5 | BR-F13-01, BR-F13-14, BR-F13-15 | `PayrollControllerTest#rejectsOwnerWithoutBranchId` |
| TC-F13.5.2-08c | AC-F13.5.2-08 | US-F13.5.2 | UC-F13.5 | BR-F13-01, BR-F13-14, BR-F13-15 | `PayrollControllerTest#forbidsOwnerWriteOperations` |
| TC-F13.5.2-08d | AC-F13.5.2-08 | US-F13.5.2 | UC-F13.5 | BR-F13-01, BR-F13-14, BR-F13-15 | `features/hr/pages/PayrollPage.test.tsx › TC-F13.5.2-08d: chủ chuỗi chọn chi nhánh, xem cùng bảng lươn` |
| TC-F13.5.2-09a | AC-F13.5.2-09 | US-F13.5.2 | UC-F13.5 | BR-F13-14, BR-F13-15 | `PayrollServiceIntegrationTest#sheetTotalsAggregateAllRowsAccurately` |
| TC-F13.5.2-09b | AC-F13.5.2-09 | US-F13.5.2 | UC-F13.5 | BR-F13-14, BR-F13-15 | `features/hr/components/PayrollTable.test.tsx › TC-F13.5.2-09b: có dòng tổng cộng bốn cột tiền và nhãn trạng` |
| TC-F13.5.2-10a | AC-F13.5.2-10 | US-F13.5.2 | UC-F13.5 | BR-F13-17, BR-F13-14, BR-F13-15 | `PayrollServiceIntegrationTest#markPaidWithStaleRowSetReturns422` |
| TC-F13.5.2-11a | AC-F13.5.2-11 | US-F13.5.2 | UC-F13.5 | BR-F13-15, BR-F13-17, BR-F13-14 | `PayrollConcurrencyIntegrationTest#confirmWaitsForAttendanceInFlight` |
| TC-F13.5.2-11b | AC-F13.5.2-11 | US-F13.5.2 | UC-F13.5 | BR-F13-15, BR-F13-17, BR-F13-14 | `PayrollConcurrencyIntegrationTest#attendanceWaitsForConfirmInFlight` |
| TC-F14.1.1-01a | AC-F14.1.1-01 | US-F14.1.1 | UC-F14.1 | BR-F14-02, BR-F14-01, BR-F14-09, BR-F14-11 | `PromotionCreateIntegrationTest#createPercentPromotion` |
| TC-F14.1.1-01b | AC-F14.1.1-01 | US-F14.1.1 | UC-F14.1 | BR-F14-02, BR-F14-01, BR-F14-09, BR-F14-11 | `features/promotions/pages/PromotionsPage.test.tsx › TC-F14.1.1-01b: tạo mã phần trăm với thời gian giờ Việt Nam ` |
| TC-F14.1.1-02a | AC-F14.1.1-02 | US-F14.1.1 | UC-F14.1 | BR-F14-02, BR-F14-01, BR-F14-09, BR-F14-11 | `PromotionCreateIntegrationTest#createFixedUnlimitedPromotion` |
| TC-F14.1.1-02b | AC-F14.1.1-02 | US-F14.1.1 | UC-F14.1 | BR-F14-02, BR-F14-01, BR-F14-09, BR-F14-11 | `features/promotions/pages/PromotionsPage.test.tsx › TC-F14.1.1-02b: đổi sang giảm tiền cố định ẩn mức giảm tối đ` |
| TC-F14.1.1-03a | AC-F14.1.1-03 | US-F14.1.1 | UC-F14.1 | BR-F14-01, BR-F14-02, BR-F14-09, BR-F14-11 | `PromotionCreateIntegrationTest#duplicateCodeCaseInsensitiveRejected` |
| TC-F14.1.1-03b | AC-F14.1.1-03 | US-F14.1.1 | UC-F14.1 | BR-F14-01, BR-F14-02, BR-F14-09, BR-F14-11 | `features/promotions/pages/PromotionsPage.test.tsx › TC-F14.1.1-03b: mã trùng hiện nguyên văn thông báo tiếng Việ` |
| TC-F14.1.1-04a | AC-F14.1.1-04 | US-F14.1.1 | UC-F14.1 | BR-F14-02, BR-F14-01, BR-F14-09, BR-F14-11 | `PromotionCreateIntegrationTest#percentValueBoundaries` |
| TC-F14.1.1-04b | AC-F14.1.1-04 | US-F14.1.1 | UC-F14.1 | BR-F14-02, BR-F14-01, BR-F14-09, BR-F14-11 | `IntegerRequestTest#rejectsFractionsWithFieldName` |
| TC-F14.1.1-05a | AC-F14.1.1-05 | US-F14.1.1 | UC-F14.1 | BR-F14-02, BR-F14-01, BR-F14-09, BR-F14-11 | `PromotionCreateIntegrationTest#fixedValueAndMaxDiscountBoundaries` |
| TC-F14.1.1-06a | AC-F14.1.1-06 | US-F14.1.1 | UC-F14.1 | BR-F14-02, BR-F14-01, BR-F14-09, BR-F14-11 | `PromotionCreateIntegrationTest#invalidTimeRangeRejected` |
| TC-F14.1.1-06b | AC-F14.1.1-06 | US-F14.1.1 | UC-F14.1 | BR-F14-02, BR-F14-01, BR-F14-09, BR-F14-11 | `features/promotions/pages/PromotionsPage.test.tsx › TC-F14.1.1-06b: không gửi yêu cầu khi hai mốc thời gian bị đ` |
| TC-F14.1.1-07a | AC-F14.1.1-07 | US-F14.1.1 | UC-F14.1 | BR-F14-01, BR-F14-02, BR-F14-09, BR-F14-11 | `PromotionCreateIntegrationTest#invalidCodeFormatReturns400` |
| TC-F14.1.1-08a | AC-F14.1.1-08 | US-F14.1.1 | UC-F14.1 | BR-F14-09, BR-F14-01, BR-F14-02, BR-F14-11 | `PromotionCreateIntegrationTest#branchScopeOnCreate` |
| TC-F14.1.1-08b | AC-F14.1.1-08 | US-F14.1.1 | UC-F14.1 | BR-F14-09, BR-F14-01, BR-F14-02, BR-F14-11 | `features/promotions/pages/PromotionsPage.test.tsx › TC-F14.1.1-08b: chủ chuỗi có thể tạo mã cho một chi nhánh ho` |
| TC-F14.1.1-09a | AC-F14.1.1-09 | US-F14.1.1 | UC-F14.1 | BR-F14-09, BR-F14-01, BR-F14-02, BR-F14-11 | `PromotionCreateIntegrationTest#createAuthorization` |
| TC-F14.1.1-10a | AC-F14.1.1-10 | US-F14.1.1 | UC-F14.1 | BR-F14-11, BR-F14-01, BR-F14-02, BR-F14-09 | `PromotionCreateIntegrationTest#createWritesAuditLog` |
| TC-F14.2.1-01a | AC-F14.2.1-01 | US-F14.2.1 | UC-F14.2 | BR-F14-10, BR-F14-02, BR-F14-08, BR-F14-09, BR-F14-11 | `PromotionUpdateIntegrationTest#extendEndDateAndIncreaseUsageLimit` |
| TC-F14.2.1-01b | AC-F14.2.1-01 | US-F14.2.1 | UC-F14.2 | BR-F14-10, BR-F14-02, BR-F14-08, BR-F14-09, BR-F14-11 | `IntegerRequestTest#rejectsFractionsWithFieldName` |
| TC-F14.2.1-02a | AC-F14.2.1-02 | US-F14.2.1 | UC-F14.2 | BR-F14-10, BR-F14-02, BR-F14-08, BR-F14-09, BR-F14-11 | `PromotionUpdateIntegrationTest#usageLimitCannotBeLessThanUsedCount` |
| TC-F14.2.1-02b | AC-F14.2.1-02 | US-F14.2.1 | UC-F14.2 | BR-F14-10, BR-F14-02, BR-F14-08, BR-F14-09, BR-F14-11 | `features/promotions/pages/PromotionsPage.test.tsx › TC-F14.2.1-02b: giữ form và hiện lỗi 422 khi giới hạn lượt q` |
| TC-F14.2.1-03a | AC-F14.2.1-03 | US-F14.2.1 | UC-F14.2 | BR-F14-10, BR-F14-02, BR-F14-08, BR-F14-09, BR-F14-11 | `PromotionUpdateIntegrationTest#discountLockedWhenUsedCountPositive` |
| TC-F14.2.1-03b | AC-F14.2.1-03 | US-F14.2.1 | UC-F14.2 | BR-F14-10, BR-F14-02, BR-F14-08, BR-F14-09, BR-F14-11 | `features/promotions/pages/PromotionsPage.test.tsx › TC-F14.2.1-03b, TC-F14.2.1-08b: giữ mức giảm và thời điểm ch` |
| TC-F14.2.1-04a | AC-F14.2.1-04 | US-F14.2.1 | UC-F14.2 | BR-F14-10, BR-F14-02, BR-F14-08, BR-F14-09, BR-F14-11 | `PromotionUpdateIntegrationTest#deactivateAndActivateTransitions` |
| TC-F14.2.1-04b | AC-F14.2.1-04 | US-F14.2.1 | UC-F14.2 | BR-F14-10, BR-F14-02, BR-F14-08, BR-F14-09, BR-F14-11 | `InvoicePromotionApplyIntegrationTest#minAmountUsageLimitBranchAndDeactivateGuards` |
| TC-F14.2.1-04c | AC-F14.2.1-04 | US-F14.2.1 | UC-F14.2 | BR-F14-10, BR-F14-02, BR-F14-08, BR-F14-09, BR-F14-11 | `features/promotions/pages/PromotionsPage.test.tsx › TC-F14.2.1-04c: ngừng và mở lại sau xác nhận, dựa vào trạng ` |
| TC-F14.2.1-05a | AC-F14.2.1-05 | US-F14.2.1 | UC-F14.2 | BR-F14-09, BR-F14-02, BR-F14-08, BR-F14-10, BR-F14-11 | `PromotionUpdateIntegrationTest#editScopeForManagerAndOwner` |
| TC-F14.2.1-05b | AC-F14.2.1-05 | US-F14.2.1 | UC-F14.2 | BR-F14-09, BR-F14-02, BR-F14-08, BR-F14-10, BR-F14-11 | `features/promotions/pages/PromotionsPage.test.tsx › TC-F14.2.1-05b: quản lý chỉ xem mã toàn chuỗi, chủ chuỗi có ` |
| TC-F14.2.1-06a | AC-F14.2.1-06 | US-F14.2.1 | UC-F14.2 | BR-F14-12, BR-F14-02, BR-F14-08, BR-F14-09, BR-F14-10, BR-F14-11 | `PromotionUpdateIntegrationTest#staleVersionReturns409` |
| TC-F14.2.1-06b | AC-F14.2.1-06 | US-F14.2.1 | UC-F14.2 | BR-F14-12, BR-F14-02, BR-F14-08, BR-F14-09, BR-F14-10, BR-F14-11 | `features/promotions/pages/PromotionsPage.test.tsx › TC-F14.2.1-06b: xung đột khóa lưu cho tới khi tải lại bản mớ` |
| TC-F14.2.1-07a | AC-F14.2.1-07 | US-F14.2.1 | UC-F14.2 | BR-F14-11, BR-F14-02, BR-F14-08, BR-F14-09, BR-F14-10 | `PromotionUpdateIntegrationTest#updateAndDeactivateWriteAuditLogs` |
| TC-F14.2.1-07b | AC-F14.2.1-07 | US-F14.2.1 | UC-F14.2 | BR-F14-11, BR-F14-02, BR-F14-08, BR-F14-09, BR-F14-10 | `PromotionUpdateIntegrationTest#valueChangeAuditCarriesType` |
| TC-F14.2.1-08a | AC-F14.2.1-08 | US-F14.2.1 | UC-F14.2 | BR-F14-10, BR-F14-02, BR-F14-08, BR-F14-09, BR-F14-11 | `PromotionUpdateIntegrationTest#editExpiredPromotionKeepsOldEndAtOrRejectsNewPastEndAt` |
| TC-F14.2.1-08b | AC-F14.2.1-08 | US-F14.2.1 | UC-F14.2 | BR-F14-10, BR-F14-02, BR-F14-08, BR-F14-09, BR-F14-11 | `features/promotions/pages/PromotionsPage.test.tsx › TC-F14.2.1-03b, TC-F14.2.1-08b: giữ mức giảm và thời điểm ch` |
| TC-F14.3.1-01a | AC-F14.3.1-01 | US-F14.3.1 | UC-F14.3 | BR-F14-09, BR-F14-13 | `PromotionListIntegrationTest#listAndDetailScope` |
| TC-F14.3.1-01b | AC-F14.3.1-01 | US-F14.3.1 | UC-F14.3 | BR-F14-09, BR-F14-13 | `features/promotions/pages/PromotionsPage.test.tsx › TC-F14.3.1-01b: lỗi tải danh sách hiện tiếng Việt và có thể ` |
| TC-F14.3.1-02a | AC-F14.3.1-02 | US-F14.3.1 | UC-F14.3 | BR-F14-13, BR-F14-09 | `PromotionDiscountTest#displayStatusPriorityWithFixedClock` |
| TC-F14.3.1-02b | AC-F14.3.1-02 | US-F14.3.1 | UC-F14.3 | BR-F14-13, BR-F14-09 | `PromotionListIntegrationTest#filterByDisplayStatusInDatabase` |
| TC-F14.3.1-02b | AC-F14.3.1-02 | US-F14.3.1 | UC-F14.3 | BR-F14-13, BR-F14-09 | `features/promotions/pages/PromotionsPage.test.tsx › TC-F14.3.1-02b, TC-F14.3.1-03b, TC-F18.4.1-01d: báo trạng th` |
| TC-F14.3.1-02c | AC-F14.3.1-02 | US-F14.3.1 | UC-F14.3 | BR-F14-13, BR-F14-09 | `features/promotions/pages/PromotionsPage.test.tsx › TC-F14.3.1-02c: giữ bộ lọc và về trang hợp lệ khi ngừng mã c` |
| TC-F14.3.1-03a | AC-F14.3.1-03 | US-F14.3.1 | UC-F14.3 | BR-F14-13, BR-F14-09 | `PromotionListIntegrationTest#searchByPartialCodeCaseInsensitive` |
| TC-F14.3.1-03b | AC-F14.3.1-03 | US-F14.3.1 | UC-F14.3 | BR-F14-13, BR-F14-09 | `features/promotions/pages/PromotionsPage.test.tsx › TC-F14.3.1-02b, TC-F14.3.1-03b, TC-F18.4.1-01d: báo trạng th` |
| TC-F14.4.1-01a | AC-F14.4.1-01 | US-F14.4.1 | UC-F14.4 | BR-F14-03, BR-F14-01, BR-F14-09, BR-F14-12, BR-F14-14, BR-F14-15 | `PromotionDiscountTest#percentCappedByMaxDiscount` |
| TC-F14.4.1-01b | AC-F14.4.1-01 | US-F14.4.1 | UC-F14.4 | BR-F14-03, BR-F14-01, BR-F14-09, BR-F14-12, BR-F14-14, BR-F14-15 | `InvoicePromotionApplyIntegrationTest#applyPercentWithMaxDiscountAndNormalizedInput` |
| TC-F14.4.1-01b | AC-F14.4.1-01 | US-F14.4.1 | UC-F14.4 | BR-F14-03, BR-F14-01, BR-F14-09, BR-F14-12, BR-F14-14, BR-F14-15 | `features/promotions/components/PromotionCodeInput.test.tsx › TC-F14.4.1-01b, TC-F14.4.1-16b: gửi mã và dùng tổng do serve` |
| TC-F14.4.1-01c | AC-F14.4.1-01 | US-F14.4.1 | UC-F14.4 | BR-F14-03, BR-F14-01, BR-F14-09, BR-F14-12, BR-F14-14, BR-F14-15 | `features/packages/pages/SellPackagePage.test.tsx › TC-F14.4.1-01c: hóa đơn vừa tạo hiện tổng mới sau khi áp mã` |
| TC-F14.4.1-02a | AC-F14.4.1-02 | US-F14.4.1 | UC-F14.4 | BR-F14-03, BR-F14-01, BR-F14-09, BR-F14-12, BR-F14-14, BR-F14-15 | `PromotionDiscountTest#percentFloorsFractionalVnd` |
| TC-F14.4.1-02b | AC-F14.4.1-02 | US-F14.4.1 | UC-F14.4 | BR-F14-03, BR-F14-01, BR-F14-09, BR-F14-12, BR-F14-14, BR-F14-15 | `InvoicePromotionApplyIntegrationTest#applyFloorAndCapAtSubtotalThenPayZero` |
| TC-F14.4.1-03a | AC-F14.4.1-03 | US-F14.4.1 | UC-F14.4 | BR-F14-03, BR-F14-01, BR-F14-09, BR-F14-12, BR-F14-14, BR-F14-15 | `PromotionDiscountTest#fixedCappedAtSubtotal` |
| TC-F14.4.1-03b | AC-F14.4.1-03 | US-F14.4.1 | UC-F14.4 | BR-F14-03, BR-F14-01, BR-F14-09, BR-F14-12, BR-F14-14, BR-F14-15 | `InvoicePromotionApplyIntegrationTest#applyFloorAndCapAtSubtotalThenPayZero` |
| TC-F14.4.1-04a | AC-F14.4.1-04 | US-F14.4.1 | UC-F14.4 | BR-F14-05, BR-F14-01, BR-F14-03, BR-F14-09, BR-F14-12, BR-F14-14, BR-F14-15 | `InvoicePromotionApplyIntegrationTest#allocateDiscountAcrossMultipleItemsAndRemainder` |
| TC-F14.4.1-05a | AC-F14.4.1-05 | US-F14.4.1 | UC-F14.4 | BR-F14-05, BR-F14-01, BR-F14-03, BR-F14-09, BR-F14-12, BR-F14-14, BR-F14-15 | `InvoicePromotionApplyIntegrationTest#allocateDiscountAcrossMultipleItemsAndRemainder` |
| TC-F14.4.1-06a | AC-F14.4.1-06 | US-F14.4.1 | UC-F14.4 | BR-F14-04, BR-F14-01, BR-F14-03, BR-F14-09, BR-F14-12, BR-F14-14, BR-F14-15 | `InvoicePromotionApplyIntegrationTest#timeWindowBoundaries` |
| TC-F14.4.1-06b | AC-F14.4.1-06 | US-F14.4.1 | UC-F14.4 | BR-F14-04, BR-F14-01, BR-F14-03, BR-F14-09, BR-F14-12, BR-F14-14, BR-F14-15 | `features/promotions/components/PromotionCodeInput.test.tsx › TC-F14.4.1-06b: hiện nguyên văn lỗi 422 và cho gửi lại mã` |
| TC-F14.4.1-07a | AC-F14.4.1-07 | US-F14.4.1 | UC-F14.4 | BR-F14-04, BR-F14-01, BR-F14-03, BR-F14-09, BR-F14-12, BR-F14-14, BR-F14-15 | `InvoicePromotionApplyIntegrationTest#minAmountUsageLimitBranchAndDeactivateGuards` |
| TC-F14.4.1-08a | AC-F14.4.1-08 | US-F14.4.1 | UC-F14.4 | BR-F14-04, BR-F14-07, BR-F14-01, BR-F14-03, BR-F14-09, BR-F14-12, BR-F14-14, BR-F14-15 | `InvoicePromotionApplyIntegrationTest#minAmountUsageLimitBranchAndDeactivateGuards` |
| TC-F14.4.1-09a | AC-F14.4.1-09 | US-F14.4.1 | UC-F14.4 | BR-F14-04, BR-F14-01, BR-F14-03, BR-F14-09, BR-F14-12, BR-F14-14, BR-F14-15 | `InvoicePromotionApplyIntegrationTest#minAmountUsageLimitBranchAndDeactivateGuards` |
| TC-F14.4.1-10a | AC-F14.4.1-10 | US-F14.4.1 | UC-F14.4 | BR-F14-04, BR-F14-01, BR-F14-03, BR-F14-09, BR-F14-12, BR-F14-14, BR-F14-15 | `InvoicePromotionApplyIntegrationTest#invoiceStateTransferFeeSinglePromoAndServerPrice` |
| TC-F14.4.1-11a | AC-F14.4.1-11 | US-F14.4.1 | UC-F14.4 | BR-F14-04, BR-F14-01, BR-F14-03, BR-F14-09, BR-F14-12, BR-F14-14, BR-F14-15 | `InvoicePromotionApplyIntegrationTest#invoiceStateTransferFeeSinglePromoAndServerPrice` |
| TC-F14.4.1-12a | AC-F14.4.1-12 | US-F14.4.1 | UC-F14.4 | BR-F14-04, BR-F14-01, BR-F14-03, BR-F14-09, BR-F14-12, BR-F14-14, BR-F14-15 | `InvoicePromotionApplyIntegrationTest#invoiceStateTransferFeeSinglePromoAndServerPrice` |
| TC-F14.4.1-13a | AC-F14.4.1-13 | US-F14.4.1 | UC-F14.4 | BR-F14-03, BR-F14-01, BR-F14-09, BR-F14-12, BR-F14-14, BR-F14-15 | `InvoicePromotionApplyIntegrationTest#invoiceStateTransferFeeSinglePromoAndServerPrice` |
| TC-F14.4.1-14a | AC-F14.4.1-14 | US-F14.4.1 | UC-F14.4 | BR-F14-09, BR-F14-01, BR-F14-03, BR-F14-12, BR-F14-14, BR-F14-15 | `InvoicePromotionApplyIntegrationTest#applyAuthorizationAndBranchScope` |
| TC-F14.4.1-15a | AC-F14.4.1-15 | US-F14.4.1 | UC-F14.4 | BR-F14-12, BR-F14-01, BR-F14-03, BR-F14-09, BR-F14-14, BR-F14-15 | `InvoicePromotionConcurrencyIntegrationTest#twoInvoicesRaceForLastPromotionUse` |
| TC-F14.4.1-15b | AC-F14.4.1-15 | US-F14.4.1 | UC-F14.4 | BR-F14-12, BR-F14-01, BR-F14-03, BR-F14-09, BR-F14-14, BR-F14-15 | `InvoicePromotionConcurrencyIntegrationTest#twoDifferentPromotionsRaceOnSameInvoice` |
| TC-F14.4.1-15d | AC-F14.4.1-15 | US-F14.4.1 | UC-F14.4 | BR-F14-12, BR-F14-01, BR-F14-03, BR-F14-09, BR-F14-14, BR-F14-15 | `features/packages/pages/SellPackagePage.test.tsx › TC-F14.4.1-15d: tải lại hóa đơn vừa tạo khi áp mã gặp 409 và` |
| TC-F14.4.1-16a | AC-F14.4.1-16 | US-F14.4.1 | UC-F14.4 | BR-F14-01, BR-F14-03, BR-F14-09, BR-F14-12, BR-F14-14, BR-F14-15 | `InvoicePromotionApplyIntegrationTest#applyPercentWithMaxDiscountAndNormalizedInput` |
| TC-F14.4.1-16b | AC-F14.4.1-16 | US-F14.4.1 | UC-F14.4 | BR-F14-01, BR-F14-03, BR-F14-09, BR-F14-12, BR-F14-14, BR-F14-15 | `features/promotions/components/PromotionCodeInput.test.tsx › TC-F14.4.1-01b, TC-F14.4.1-16b: gửi mã và dùng tổng do serve` |
| TC-F14.4.1-16c | AC-F14.4.1-16 | US-F14.4.1 | UC-F14.4 | BR-F14-01, BR-F14-03, BR-F14-09, BR-F14-12, BR-F14-14, BR-F14-15 | `features/promotions/components/PromotionCodeInput.test.tsx › TC-F14.4.1-16c: báo lỗi mã dài 51 ký tự tính cả khoảng trắng` |
| TC-F14.4.1-17a | AC-F14.4.1-17 | US-F14.4.1 | UC-F14.4 | BR-F14-08, BR-F14-01, BR-F14-03, BR-F14-09, BR-F14-12, BR-F14-14, BR-F14-15 | `InvoicePromotionApplyIntegrationTest#lockedDiscountAfterDeactivateAndMemberPortalInvoice` |
| TC-F14.4.1-18a | AC-F14.4.1-18 | US-F14.4.1 | UC-F14.4 | BR-F14-06, BR-F14-01, BR-F14-03, BR-F14-09, BR-F14-12, BR-F14-14, BR-F14-15 | `PromotionPtCommissionTest#ptCommissionUsesNetPriceAfterAllocatedDiscount` |
| TC-F14.4.1-19a | AC-F14.4.1-19 | US-F14.4.1 | UC-F14.4 | BR-F14-15, BR-F14-01, BR-F14-03, BR-F14-09, BR-F14-12, BR-F14-14 | `InvoicePromotionIntegrationTest#invoiceDetailAndPdfShowPromotionCodeWhenApplied` |
| TC-F14.4.1-19b | AC-F14.4.1-19 | US-F14.4.1 | UC-F14.4 | BR-F14-15, BR-F14-01, BR-F14-03, BR-F14-09, BR-F14-12, BR-F14-14 | `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F14.4.1-19b: chủ chuỗi thấy mã đã áp trên hóa đơn chờ` |
| TC-F14.4.1-19c | AC-F14.4.1-19 | US-F14.4.1 | UC-F14.4 | BR-F14-15, BR-F14-01, BR-F14-03, BR-F14-09, BR-F14-12, BR-F14-14 | `InvoicePromotionIntegrationTest#inactivePromotionStillDisplaysOnDetailAndPdfAndReleasesOnCancel` |
| TC-F14.4.1-20a | AC-F14.4.1-20 | US-F14.4.1 | UC-F14.4 | BR-F14-14, BR-F14-01, BR-F14-03, BR-F14-09, BR-F14-12, BR-F14-15 | `InvoicePromotionApplyIntegrationTest#lockedDiscountAfterDeactivateAndMemberPortalInvoice` |
| TC-F14.4.1-20b | AC-F14.4.1-20 | US-F14.4.1 | UC-F14.4 | BR-F14-14, BR-F14-01, BR-F14-03, BR-F14-09, BR-F14-12, BR-F14-15 | `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F14.4.1-20b, TC-F14.5.1-01c: áp và gỡ mã hóa đơn hội viên` |
| TC-F14.5.1-01a | AC-F14.5.1-01 | US-F14.5.1 | UC-F14.5 | BR-F14-07, BR-F14-06, BR-F14-09, BR-F14-11 | `InvoicePromotionRemoveIntegrationTest#removePromotionRestoresTotalsAndAllowsReapply` |
| TC-F14.5.1-01b | AC-F14.5.1-01 | US-F14.5.1 | UC-F14.5 | BR-F14-07, BR-F14-06, BR-F14-09, BR-F14-11 | `features/promotions/components/PromotionCodeInput.test.tsx › TC-F14.5.1-01b: gỡ mã theo hóa đơn và cập nhật tổng từ phản ` |
| TC-F14.5.1-01c | AC-F14.5.1-01 | US-F14.5.1 | UC-F14.5 | BR-F14-07, BR-F14-06, BR-F14-09, BR-F14-11 | `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F14.4.1-20b, TC-F14.5.1-01c: áp và gỡ mã hóa đơn hội viên` |
| TC-F14.5.1-02a | AC-F14.5.1-02 | US-F14.5.1 | UC-F14.5 | BR-F14-07, BR-F14-06, BR-F14-09, BR-F14-11 | `InvoicePromotionRemoveIntegrationTest#removePromotionRestoresTotalsAndAllowsReapply` |
| TC-F14.5.1-03a | AC-F14.5.1-03 | US-F14.5.1 | UC-F14.5 | BR-F14-06, BR-F14-07, BR-F14-09, BR-F14-11 | `InvoicePromotionRemoveIntegrationTest#removeInvalidStatusOrWithoutPromotionReturns422` |
| TC-F14.5.1-04a | AC-F14.5.1-04 | US-F14.5.1 | UC-F14.5 | BR-F14-07, BR-F14-06, BR-F14-09, BR-F14-11 | `InvoicePromotionIntegrationTest#cancelPendingInvoiceAtCounterReleasesPromotionUsage` |
| TC-F14.5.1-04b | AC-F14.5.1-04 | US-F14.5.1 | UC-F14.5 | BR-F14-07, BR-F14-06, BR-F14-09, BR-F14-11 | `InvoicePromotionIntegrationTest#concurrentCancelOfSamePendingInvoiceReleasesPromotionOnce` |
| TC-F14.5.1-04c | AC-F14.5.1-04 | US-F14.5.1 | UC-F14.5 | BR-F14-07, BR-F14-06, BR-F14-09, BR-F14-11 | `InvoicePromotionIntegrationTest#inactivePromotionStillDisplaysOnDetailAndPdfAndReleasesOnCancel` |
| TC-F14.5.1-05a | AC-F14.5.1-05 | US-F14.5.1 | UC-F14.5 | BR-F14-07, BR-F14-06, BR-F14-09, BR-F14-11 | `InvoicePromotionIntegrationTest#expiredPortalInvoiceCancelReleasesPromotionUsage` |
| TC-F14.5.1-06a | AC-F14.5.1-06 | US-F14.5.1 | UC-F14.5 | BR-F14-07, BR-F14-06, BR-F14-09, BR-F14-11 | `InvoicePromotionRemoveIntegrationTest#removeDeactivatedPromotionStillReleasesUsage` |
| TC-F14.5.1-07a | AC-F14.5.1-07 | US-F14.5.1 | UC-F14.5 | BR-F14-07, BR-F14-06, BR-F14-09, BR-F14-11 | `InvoicePromotionRemoveIntegrationTest#refundPaidInvoiceDoesNotReleasePromotionUsage` |
| TC-F15.1.1-01a | AC-F15.1.1-01 | US-F15.1.1 | UC-F15.1 | BR-F15-02, BR-F15-01, BR-F15-03, BR-F15-05, BR-F15-12 | `MembershipFreezeCreateIntegrationTest#createValidFreezeRequest` |
| TC-F15.1.1-01b | AC-F15.1.1-01 | US-F15.1.1 | UC-F15.1 | BR-F15-02, BR-F15-01, BR-F15-03, BR-F15-05, BR-F15-12 | `features/membership-changes/__tests__/MembershipChangesPage.test.tsx › TC-F15.1.1-01b: lễ tân tìm bằng số điện thoại rồi chọn gói đ` |
| TC-F15.1.1-01c | AC-F15.1.1-01 | US-F15.1.1 | UC-F15.1 | BR-F15-02, BR-F15-01, BR-F15-03, BR-F15-05, BR-F15-12 | `IntegerRequestTest#rejectsFractionsWithFieldName` |
| TC-F15.1.1-02a | AC-F15.1.1-02 | US-F15.1.1 | UC-F15.1 | BR-F15-02, BR-F15-01, BR-F15-03, BR-F15-05, BR-F15-12 | `MembershipFreezeCreateIntegrationTest#freezeDaysBoundary` |
| TC-F15.1.1-03a | AC-F15.1.1-03 | US-F15.1.1 | UC-F15.1 | BR-F15-01, BR-F15-02, BR-F15-03, BR-F15-05, BR-F15-12 | `MembershipFreezeCreateIntegrationTest#rejectSessionPackageWithZeroRemaining` |
| TC-F15.1.1-04a | AC-F15.1.1-04 | US-F15.1.1 | UC-F15.1 | BR-F15-01, BR-F15-02, BR-F15-03, BR-F15-05, BR-F15-12 | `MembershipFreezeCreateIntegrationTest#rejectNonActiveMembership` |
| TC-F15.1.1-05a | AC-F15.1.1-05 | US-F15.1.1 | UC-F15.1 | BR-F15-03, BR-F15-01, BR-F15-02, BR-F15-05, BR-F15-12 | `MembershipFreezeCreateIntegrationTest#rejectMaxFreezeTimesReached` |
| TC-F15.1.1-06a | AC-F15.1.1-06 | US-F15.1.1 | UC-F15.1 | BR-F15-03, BR-F15-01, BR-F15-02, BR-F15-05, BR-F15-12 | `MembershipFreezeCreateIntegrationTest#rejectDuplicatePendingFreeze` |
| TC-F15.1.1-07a | AC-F15.1.1-07 | US-F15.1.1 | UC-F15.1 | BR-F15-05, BR-F15-01, BR-F15-02, BR-F15-03, BR-F15-12 | `MembershipFreezeCreateIntegrationTest#rejectWhenBookedScheduleInFreezeRange` |
| TC-F15.1.1-08a | AC-F15.1.1-08 | US-F15.1.1 | UC-F15.1 | BR-F15-02, BR-F15-01, BR-F15-03, BR-F15-05, BR-F15-12 | `MembershipFreezeCreateIntegrationTest#rejectInvalidFromDate` |
| TC-F15.1.1-08b | AC-F15.1.1-08 | US-F15.1.1 | UC-F15.1 | BR-F15-02, BR-F15-01, BR-F15-03, BR-F15-05, BR-F15-12 | `features/membership-changes/__tests__/MembershipChangesPage.test.tsx › TC-F15.1.1-08b: chặn ngày kết thúc trước ngày bắt đầu` |
| TC-F15.1.1-09a | AC-F15.1.1-09 | US-F15.1.1 | UC-F15.1 | BR-F15-12, BR-F15-01, BR-F15-02, BR-F15-03, BR-F15-05 | `MembershipFreezeCreateIntegrationTest#authorizationAndScope` |
| TC-F15.1.1-10a | AC-F15.1.1-10 | US-F15.1.1 | UC-F15.1 | BR-F15-03, BR-F15-01, BR-F15-02, BR-F15-05, BR-F15-12 | `MembershipFreezeCreateIntegrationTest#rejectWhenApprovedFreezeNotYetEnded` |
| TC-F15.1.1-11a | AC-F15.1.1-11 | US-F15.1.1 | UC-F15.1 | BR-F15-01, BR-F15-02, BR-F15-03, BR-F15-05, BR-F15-12 | `MembershipFreezeCreateIntegrationTest#rejectFreezeWhenPendingTransferExists` |
| TC-F15.2.1-01a | AC-F15.2.1-01 | US-F15.2.1 | UC-F15.2 | BR-F15-04, BR-F15-01, BR-F15-05, BR-F15-12, BR-F15-13 | `MembershipFreezeDecisionIntegrationTest#approveExtendsEndDate` |
| TC-F15.2.1-01b | AC-F15.2.1-01 | US-F15.2.1 | UC-F15.2 | BR-F15-04, BR-F15-01, BR-F15-05, BR-F15-12, BR-F15-13 | `features/membership-changes/__tests__/MembershipChangesPage.test.tsx › TC-F15.2.1-01b: quản lý xác nhận duyệt và gửi yêu cầu một lầ` |
| TC-F15.2.1-02a | AC-F15.2.1-02 | US-F15.2.1 | UC-F15.2 | BR-F15-04, BR-F15-01, BR-F15-05, BR-F15-12, BR-F15-13 | `MembershipFreezeDecisionIntegrationTest#approveShiftsUpcomingMembership` |
| TC-F15.2.1-03a | AC-F15.2.1-03 | US-F15.2.1 | UC-F15.2 | BR-F15-04, BR-F15-01, BR-F15-05, BR-F15-12, BR-F15-13 | `MembershipFreezeDecisionIntegrationTest#approveStartingTodayFreezesImmediatelyAndBlocksCheckin` |
| TC-F15.2.1-04a | AC-F15.2.1-04 | US-F15.2.1 | UC-F15.2 | BR-F15-04, BR-F15-01, BR-F15-05, BR-F15-12, BR-F15-13 | `MembershipLifecycleIntegrationTest#freezeAndUnfreezeDailyLifecycle` |
| TC-F15.2.1-05a | AC-F15.2.1-05 | US-F15.2.1 | UC-F15.2 | BR-F15-01, BR-F15-05, BR-F15-12, BR-F15-13 | `MembershipFreezeDecisionIntegrationTest#revalidatesOnApprove` |
| TC-F15.2.1-06a | AC-F15.2.1-06 | US-F15.2.1 | UC-F15.2 | BR-F15-12, BR-F15-01, BR-F15-05, BR-F15-13 | `MembershipFreezeDecisionIntegrationTest#rejectFreezeRequest` |
| TC-F15.2.1-06b | AC-F15.2.1-06 | US-F15.2.1 | UC-F15.2 | BR-F15-12, BR-F15-01, BR-F15-05, BR-F15-13 | `features/membership-changes/__tests__/MembershipChangesPage.test.tsx › TC-F15.2.1-06b: xác nhận %s và hiển thị lỗi API để thử lại` |
| TC-F15.2.1-07a | AC-F15.2.1-07 | US-F15.2.1 | UC-F15.2 | BR-F15-04, BR-F15-01, BR-F15-05, BR-F15-12, BR-F15-13 | `MembershipFreezeDecisionIntegrationTest#cannotDecideTwice` |
| TC-F15.2.1-07b | AC-F15.2.1-07 | US-F15.2.1 | UC-F15.2 | BR-F15-04, BR-F15-01, BR-F15-05, BR-F15-12, BR-F15-13 | `MembershipFreezeConcurrencyIntegrationTest#concurrentApproveOnlySucceedsOnce` |
| TC-F15.2.1-07b | AC-F15.2.1-07 | US-F15.2.1 | UC-F15.2 | BR-F15-04, BR-F15-01, BR-F15-05, BR-F15-12, BR-F15-13 | `features/membership-changes/__tests__/MembershipChangesPage.test.tsx › TC-F15.2.1-07b: đang chờ duyệt thì chỉ gửi một POST và giữ b` |
| TC-F15.2.1-07c | AC-F15.2.1-07 | US-F15.2.1 | UC-F15.2 | BR-F15-04, BR-F15-01, BR-F15-05, BR-F15-12, BR-F15-13 | `features/membership-changes/__tests__/MembershipChangesPage.test.tsx › TC-F15.2.1-07c: rời màn rồi quay lại vẫn khóa thao tác và nh` |
| TC-F15.2.1-08a | AC-F15.2.1-08 | US-F15.2.1 | UC-F15.2 | BR-F15-12, BR-F15-01, BR-F15-05, BR-F15-13 | `MembershipFreezeDecisionIntegrationTest#approveRejectAuthorization` |
| TC-F15.2.1-09a | AC-F15.2.1-09 | US-F15.2.1 | UC-F15.2 | BR-F15-13, BR-F15-01, BR-F15-05, BR-F15-12 | `MembershipFreezeDecisionIntegrationTest#auditLogRecordedOnApproveAndReject` |
| TC-F15.2.1-10a | AC-F15.2.1-10 | US-F15.2.1 | UC-F15.2 | BR-F15-14, BR-F15-01, BR-F15-05, BR-F15-12, BR-F15-13 | `MembershipFreezeDecisionIntegrationTest#blocksBookingInsideApprovedFreezePeriod` |
| TC-F15.2.1-11a | AC-F15.2.1-11 | US-F15.2.1 | UC-F15.2 | BR-F15-04, BR-F15-06, BR-F15-01, BR-F15-05, BR-F15-12, BR-F15-13 | `MembershipFreezeCancelIntegrationTest#cancelApprovedFreezeOnExhaustedSessionDoesNotShiftUpcoming` |
| TC-F15.2.1-11b | AC-F15.2.1-11 | US-F15.2.1 | UC-F15.2 | BR-F15-04, BR-F15-06, BR-F15-01, BR-F15-05, BR-F15-12, BR-F15-13 | `MembershipFreezeCancelIntegrationTest#dailyJobSkipsFreezingExhaustedSessionAndActivatesUpcoming` |
| TC-F15.3.1-01a | AC-F15.3.1-01 | US-F15.3.1 | UC-F15.3 | BR-F15-12, BR-F15-06, BR-F15-13 | `MembershipFreezeCancelIntegrationTest#receptionistCancelsPendingFreeze` |
| TC-F15.3.1-02a | AC-F15.3.1-02 | US-F15.3.1 | UC-F15.3 | BR-F15-06, BR-F15-12, BR-F15-13 | `MembershipFreezeCancelIntegrationTest#managerEndsOngoingFreezeEarly` |
| TC-F15.3.1-03a | AC-F15.3.1-03 | US-F15.3.1 | UC-F15.3 | BR-F15-06, BR-F15-12, BR-F15-13 | `MembershipFreezeCancelIntegrationTest#managerCancelsApprovedFreezeBeforeStart` |
| TC-F15.3.1-04a | AC-F15.3.1-04 | US-F15.3.1 | UC-F15.3 | BR-F15-12, BR-F15-06, BR-F15-13 | `MembershipFreezeCancelIntegrationTest#receptionistCannotCancelApprovedFreeze` |
| TC-F15.3.1-04b | AC-F15.3.1-04 | US-F15.3.1 | UC-F15.3 | BR-F15-12, BR-F15-06, BR-F15-13 | `features/membership-changes/__tests__/MembershipChangesPage.test.tsx › TC-F15.3.1-04b: lễ tân không được kết thúc bảo lưu đã duyệt` |
| TC-F15.3.1-05a | AC-F15.3.1-05 | US-F15.3.1 | UC-F15.3 | BR-F15-06, BR-F15-12, BR-F15-13 | `MembershipFreezeCancelIntegrationTest#managerEndsFreezeOnStartDateWithoutViolatingConstraint` |
| TC-F15.3.1-06a | AC-F15.3.1-06 | US-F15.3.1 | UC-F15.3 | BR-F15-06, BR-F15-12, BR-F15-13 | `MembershipFreezeCancelIntegrationTest#cancelApprovedFreezeWhenMembershipExpiredReturns409` |
| TC-F15.4.1-01a | AC-F15.4.1-01 | US-F15.4.1 | UC-F15.4 | BR-F15-09, BR-F15-07, BR-F15-08, BR-F15-12 | `MembershipTransferCreateIntegrationTest#createValidTransfer` |
| TC-F15.4.1-01b | AC-F15.4.1-01 | US-F15.4.1 | UC-F15.4 | BR-F15-09, BR-F15-07, BR-F15-08, BR-F15-12 | `features/membership-changes/__tests__/MembershipChangesPage.test.tsx › TC-F15.4.1-01b: chọn người nhận theo mã HV và gửi đúng ID hộ` |
| TC-F15.4.1-01c | AC-F15.4.1-01 | US-F15.4.1 | UC-F15.4 | BR-F15-09, BR-F15-07, BR-F15-08, BR-F15-12 | `IntegerRequestTest#rejectsFractionsWithFieldName` |
| TC-F15.4.1-02a | AC-F15.4.1-02 | US-F15.4.1 | UC-F15.4 | BR-F15-07, BR-F15-08, BR-F15-09, BR-F15-12 | `MembershipTransferCreateIntegrationTest#minDaysBoundary` |
| TC-F15.4.1-03a | AC-F15.4.1-03 | US-F15.4.1 | UC-F15.4 | BR-F15-07, BR-F15-08, BR-F15-09, BR-F15-12 | `MembershipTransferCreateIntegrationTest#rejectZeroRemainingSessions` |
| TC-F15.4.1-04a | AC-F15.4.1-04 | US-F15.4.1 | UC-F15.4 | BR-F15-07, BR-F15-08, BR-F15-09, BR-F15-12 | `MembershipTransferCreateIntegrationTest#rejectFrozenOrPendingFreezeOrBookedSchedule` |
| TC-F15.4.1-04b | AC-F15.4.1-04 | US-F15.4.1 | UC-F15.4 | BR-F15-07, BR-F15-08, BR-F15-09, BR-F15-12 | `MembershipTransferCreateIntegrationTest#pastBookedClassDoesNotBlockButUpcomingSameBranchClassBlocks` |
| TC-F15.4.1-05a | AC-F15.4.1-05 | US-F15.4.1 | UC-F15.4 | BR-F15-08, BR-F15-07, BR-F15-09, BR-F15-12 | `MembershipTransferCreateIntegrationTest#rejectInvalidRecipient` |
| TC-F15.4.1-05b | AC-F15.4.1-05 | US-F15.4.1 | UC-F15.4 | BR-F15-08, BR-F15-07, BR-F15-09, BR-F15-12 | `features/membership-changes/__tests__/MembershipChangesPage.test.tsx › TC-F15.4.1-05b: đổi hội viên chuyển xóa gói cũ và loại chính` |
| TC-F15.4.1-06a | AC-F15.4.1-06 | US-F15.4.1 | UC-F15.4 | BR-F15-09, BR-F15-07, BR-F15-08, BR-F15-12 | `MembershipTransferCreateIntegrationTest#serverComputesFeeIgnoringClientFee` |
| TC-F15.4.1-07a | AC-F15.4.1-07 | US-F15.4.1 | UC-F15.4 | BR-F15-07, BR-F15-08, BR-F15-09, BR-F15-12 | `MembershipTransferCreateIntegrationTest#rejectDuplicatePendingTransfer` |
| TC-F15.4.1-08a | AC-F15.4.1-08 | US-F15.4.1 | UC-F15.4 | BR-F15-09, BR-F15-07, BR-F15-08, BR-F15-12 | `MembershipTransferCreateIntegrationTest#transferFeeInvoiceRejectsDiscount` |
| TC-F15.4.1-08b | AC-F15.4.1-08 | US-F15.4.1 | UC-F15.4 | BR-F15-09, BR-F15-07, BR-F15-08, BR-F15-12 | `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F15.4.1-08b: hóa đơn phí chuyển nhượng ẩn ô mã giảm giá k` |
| TC-F15.4.1-09a | AC-F15.4.1-09 | US-F15.4.1 | UC-F15.4 | BR-F15-12, BR-F18-05, BR-F15-07, BR-F15-08, BR-F15-09 | `MembershipTransferCreateIntegrationTest#ownerForbiddenAndOutOfScopeNotFound` |
| TC-F15.4.1-09b | AC-F15.4.1-09 | US-F15.4.1 | UC-F15.4 | BR-F15-12, BR-F18-05, BR-F15-07, BR-F15-08, BR-F15-09 | `features/membership-changes/__tests__/MembershipChangesPage.test.tsx › TC-F15.4.1-09b: chủ chuỗi chỉ xem và quyết định, không có fo` |
| TC-F15.4.1-10a | AC-F15.4.1-10 | US-F15.4.1 | UC-F15.4 | BR-F15-08, BR-F15-07, BR-F15-09, BR-F15-12 | `MembershipTransferCreateIntegrationTest#branchPackageRejectsOtherBranchRecipientButChainPackageAllows` |
| TC-F15.4.1-11a | AC-F15.4.1-11 | US-F15.4.1 | UC-F15.4 | BR-F15-08, BR-F15-07, BR-F15-09, BR-F15-12 | `MembershipTransferCreateIntegrationTest#rejectSecondPendingTransferToSameRecipient` |
| TC-F15.5.1-01a | AC-F15.5.1-01 | US-F15.5.1 | UC-F15.5 | BR-F15-10, BR-F15-11, BR-F15-13 | `MembershipTransferCompleteIntegrationTest#completesTransferWhenInvoicePaid` |
| TC-F15.5.1-01b | AC-F15.5.1-01 | US-F15.5.1 | UC-F15.5 | BR-F15-10, BR-F15-11, BR-F15-13 | `features/invoices/pages/InvoiceDetailPage.test.tsx › TC-F15.5.1-01b: thu phí chuyển nhượng xong hiện thông báo gó` |
| TC-F15.5.1-02a | AC-F15.5.1-02 | US-F15.5.1 | UC-F15.5 | BR-F15-10, BR-F15-11, BR-F15-13 | `MembershipTransferCompleteIntegrationTest#abortsTransferAndCancelsInvoiceInNewTransactionWhenSourceUsedUp` |
| TC-F15.5.1-02b | AC-F15.5.1-02 | US-F15.5.1 | UC-F15.5 | BR-F15-10, BR-F15-11, BR-F15-13 | `MembershipTransferCompleteIntegrationTest#expiredSourceEndDateAbortsTransferOnPay` |
| TC-F15.5.1-03a | AC-F15.5.1-03 | US-F15.5.1 | UC-F15.5 | BR-F15-11, BR-F15-10, BR-F15-13 | `MembershipTransferCompleteIntegrationTest#cancellingInvoiceCancelsTransfer` |
| TC-F15.5.1-04a | AC-F15.5.1-04 | US-F15.5.1 | UC-F15.5 | BR-F15-10, BR-F15-11, BR-F15-13 | `PtSessionCompletionApiIntegrationTest#commissionFollowsMembershipTransferToOriginalInvoiceItem` |
| TC-F15.5.1-04b | AC-F15.5.1-04 | US-F15.5.1 | UC-F15.5 | BR-F15-10, BR-F15-11, BR-F15-13 | `PtSessionCompletionApiIntegrationTest#commissionFollowsMultiHopMembershipTransfer` |
| TC-F15.5.1-05a | AC-F15.5.1-05 | US-F15.5.1 | UC-F15.5 | BR-F15-11, BR-F15-10, BR-F15-13 | `MembershipTransferCompleteIntegrationTest#counterTransferInvoiceIsNotExpiredByPortalJob` |
| TC-F15.5.1-06a | AC-F15.5.1-06 | US-F15.5.1 | UC-F15.5 | BR-F15-11, BR-F15-10, BR-F15-13 | `MembershipTransferCompleteIntegrationTest#inactiveRecipientBlocksPayThenCancelInvoiceClearsTransfer` |
| TC-F15.5.1-06b | AC-F15.5.1-06 | US-F15.5.1 | UC-F15.5 | BR-F15-11, BR-F15-10, BR-F15-13 | `MembershipTransferCompleteIntegrationTest#recipientAcquiredSameTypeBeforePayReturns422` |
| TC-F15.5.1-07a | AC-F15.5.1-07 | US-F15.5.1 | UC-F15.5 | BR-F15-07, BR-F15-10, BR-F15-11, BR-F15-13 | `MembershipTransferCompleteIntegrationTest#upcomingClassBookedAfterTransferCreationBlocksPayment` |
| TC-F15.5.1-07b | AC-F15.5.1-07 | US-F15.5.1 | UC-F15.5 | BR-F15-07, BR-F15-10, BR-F15-11, BR-F15-13 | `MembershipTransferCompleteIntegrationTest#ptSessionBookedAfterTransferCreationBlocksPayment` |
| TC-F15.5.1-08a | AC-F15.5.1-08 | US-F15.5.1 | UC-F15.5 | BR-F15-09, BR-F15-10, BR-F15-11, BR-F15-13 | `MembershipTransferCompleteIntegrationTest#rejectsRefundOnPaidTransferFeeInvoice` |
| TC-F15.6.1-01a | AC-F15.6.1-01 | US-F15.6.1 | UC-F15.6 | BR-F15-12 | `MembershipChangeListIntegrationTest#listFreezesAndTransfersFilteredByScopeAndStatus` |
| TC-F15.6.1-01b | AC-F15.6.1-01 | US-F15.6.1 | UC-F15.6 | BR-F15-12 | `features/membership-changes/__tests__/MembershipChangesPage.test.tsx › TC-F15.6.1-01b: chủ chuỗi lọc bảo lưu theo hội viên và chi n` |
| TC-F16.1.1-01a | AC-F16.1.1-01 | US-F16.1.1 | UC-F16.1 | BR-F16-04, BR-F16-01, BR-F16-05, BR-F16-10, BR-F16-12 | `PackageReportIntegrationTest#aggregatesPackagesSubtractedDiscountSortedDesc` |
| TC-F16.1.1-02a | AC-F16.1.1-02 | US-F16.1.1 | UC-F16.1 | BR-F16-03, BR-F16-01, BR-F16-05, BR-F16-10, BR-F16-12 | `PackageReportIntegrationTest#ignoresNonPaidInvoices` |
| TC-F16.1.1-03a | AC-F16.1.1-03 | US-F16.1.1 | UC-F16.1 | BR-F16-02, BR-F16-03, BR-F16-01, BR-F16-05, BR-F16-10, BR-F16-12 | `PackageReportIntegrationTest#respectsVietnamMidnightBoundary` |
| TC-F16.1.1-04a | AC-F16.1.1-04 | US-F16.1.1 | UC-F16.1 | BR-F16-05, BR-F16-01, BR-F16-10, BR-F16-12 | `PackageReportIntegrationTest#includesWalkInProductAndTransferFeeTotals` |
| TC-F16.1.1-04b | AC-F16.1.1-04 | US-F16.1.1 | UC-F16.1 | BR-F16-05, BR-F16-01, BR-F16-10, BR-F16-12 | `features/reports/pages/ReportsPage.test.tsx › TC-F16.1.1-04b, TC-F16.1.1-07b: hiển thị bảng theo gói, 3 dò` |
| TC-F16.1.1-04c | AC-F16.1.1-04 | US-F16.1.1 | UC-F16.1 | BR-F16-05, BR-F16-01, BR-F16-10, BR-F16-12 | `features/reports/pages/ReportsPage.test.tsx › TC-F16.1.1-04c, TC-F16.1.1-07c: kỳ chỉ bán hàng hoặc chuyển ` |
| TC-F16.1.1-05a | AC-F16.1.1-05 | US-F16.1.1 | UC-F16.1 | BR-F16-01, BR-F16-05, BR-F16-10, BR-F16-12 | `ReportAccessIntegrationTest#managerBranchIdIgnored` |
| TC-F16.1.1-06a | AC-F16.1.1-06 | US-F16.1.1 | UC-F16.1 | BR-F16-04, BR-F16-01, BR-F16-05, BR-F16-10, BR-F16-12 | `PackageReportIntegrationTest#includesInactiveAndZeroPricePackages` |
| TC-F16.1.1-07a | AC-F16.1.1-07 | US-F16.1.1 | UC-F16.1 | BR-F16-01, BR-F16-05, BR-F16-10, BR-F16-12 | `PackageReportIntegrationTest#emptyPeriodReturnsZeroTotals` |
| TC-F16.1.1-07b | AC-F16.1.1-07 | US-F16.1.1 | UC-F16.1 | BR-F16-01, BR-F16-05, BR-F16-10, BR-F16-12 | `features/reports/pages/ReportsPage.test.tsx › TC-F16.1.1-04b, TC-F16.1.1-07b: hiển thị bảng theo gói, 3 dò` |
| TC-F16.1.1-07c | AC-F16.1.1-07 | US-F16.1.1 | UC-F16.1 | BR-F16-01, BR-F16-05, BR-F16-10, BR-F16-12 | `features/reports/pages/ReportsPage.test.tsx › TC-F16.1.1-04c, TC-F16.1.1-07c: kỳ chỉ bán hàng hoặc chuyển ` |
| TC-F16.1.1-08a | AC-F16.1.1-08 | US-F16.1.1 | UC-F16.1 | BR-F16-12, BR-F16-01, BR-F16-05, BR-F16-10 | `features/reports/pages/ReportsPage.test.tsx › TC-F16.1.1-08a: biểu đồ cột CSS hiển thị đúng thứ tự doanh t` |
| TC-F16.1.2-01a | AC-F16.1.2-01 | US-F16.1.2 | UC-F16.1 | BR-F16-01, BR-F16-02, BR-F18-12 | `ReportAccessIntegrationTest#ownerCanSelectBranch` |
| TC-F16.1.2-01b | AC-F16.1.2-01 | US-F16.1.2 | UC-F16.1 | BR-F16-01, BR-F16-02, BR-F18-12 | `features/reports/pages/ReportsPage.test.tsx › TC-F16.1.2-01b, TC-F18.8.1-01b: báo cáo mặc định toàn chuỗi ` |
| TC-F16.1.2-02a | AC-F16.1.2-02 | US-F16.1.2 | UC-F16.1 | BR-F16-01, BR-F18-12, BR-F16-02 | `ReportAccessIntegrationTest#ownerMissingOrUnknownBranch` |
| TC-F16.1.2-03a | AC-F16.1.2-03 | US-F16.1.2 | UC-F16.1 | BR-F16-01, BR-F16-02, BR-F18-12 | `ReportAccessIntegrationTest#forbiddenAndUnauthorizedRoles` |
| TC-F16.1.2-03b | AC-F16.1.2-03 | US-F16.1.2 | UC-F16.1 | BR-F16-01, BR-F16-02, BR-F18-12 | `features/reports/pages/ReportsPage.test.tsx › TC-F16.1.2-03b: lễ tân không có mục Báo cáo trong menu và bị` |
| TC-F16.1.2-04a | AC-F16.1.2-04 | US-F16.1.2 | UC-F16.1 | BR-F16-02, BR-F16-01, BR-F18-12 | `ReportScopeResolverTest#periodBoundariesAndMessages` |
| TC-F16.1.2-04b | AC-F16.1.2-04 | US-F16.1.2 | UC-F16.1 | BR-F16-02, BR-F16-01, BR-F18-12 | `features/reports/pages/ReportsPage.test.tsx › TC-F16.1.2-04b: chặn ngày kết thúc sau hôm nay, ngày bắt đầu` |
| TC-F16.1.2-04c | AC-F16.1.2-04 | US-F16.1.2 | UC-F16.1 | BR-F16-02, BR-F16-01, BR-F18-12 | `ReportScopeResolverTest#multipleViolationsFollowRuleOrder` |
| TC-F16.1.2-05a | AC-F16.1.2-05 | US-F16.1.2 | UC-F16.1 | BR-F16-02, BR-F16-01, BR-F18-12 | `ReportAccessIntegrationTest#missingOrInvalidParameters` |
| TC-F16.1.2-05b | AC-F16.1.2-05 | US-F16.1.2 | UC-F16.1 | BR-F16-02, BR-F16-01, BR-F18-12 | `features/reports/pages/ReportsPage.test.tsx › TC-F16.1.2-05b: tải báo cáo lỗi (lần đầu hoặc khi tải lại) ẩ` |
| TC-F16.1.2-06a | AC-F16.1.2-06 | US-F16.1.2 | UC-F16.1 | BR-F16-10, BR-F16-01, BR-F16-02, BR-F18-12 | `ReportReadOnlyIntegrationTest#viewApisAreStrictlyReadOnly` |
| TC-F16.1.2-06b | AC-F16.1.2-06 | US-F16.1.2 | UC-F16.1 | BR-F16-10, BR-F16-01, BR-F16-02, BR-F18-12 | `ReportExportIntegrationTest#exportApiIsStrictlyReadOnly` |
| TC-F16.2.1-01a | AC-F16.2.1-01 | US-F16.2.1 | UC-F16.2 | BR-F16-06, BR-F16-07, BR-F16-01, BR-F16-02, BR-F16-10 | `TrainerReportIntegrationTest#countsPtSessionsAndCommission` |
| TC-F16.2.1-01b | AC-F16.2.1-01 | US-F16.2.1 | UC-F16.2 | BR-F16-06, BR-F16-07, BR-F16-01, BR-F16-02, BR-F16-10 | `features/reports/pages/ReportsPage.test.tsx › TC-F16.2.1-01b, TC-F16.3.1-01b, TC-F16.3.1-04b: chuyển tab h` |
| TC-F16.2.1-01c | AC-F16.2.1-01 | US-F16.2.1 | UC-F16.2 | BR-F16-06, BR-F16-07, BR-F16-01, BR-F16-02, BR-F16-10 | `TrainerReportIntegrationTest#sortsTrainersWithSamePtCountByVietnameseName` |
| TC-F16.2.1-01d | AC-F16.2.1-01 | US-F16.2.1 | UC-F16.2 | BR-F16-06, BR-F16-07, BR-F16-01, BR-F16-02, BR-F16-10 | `ReportServiceSortingTest#trainersWithEqualPtDoneSortByVietnameseCollation` |
| TC-F16.2.1-02a | AC-F16.2.1-02 | US-F16.2.1 | UC-F16.2 | BR-F16-07, BR-F16-01, BR-F16-02, BR-F16-06, BR-F16-10 | `TrainerReportIntegrationTest#commissionUsesSnapshottedAmount` |
| TC-F16.2.1-03a | AC-F16.2.1-03 | US-F16.2.1 | UC-F16.2 | BR-F16-06, BR-F16-01, BR-F16-02, BR-F16-07, BR-F16-10 | `TrainerReportIntegrationTest#countsClassSessionsAndAttendances` |
| TC-F16.2.1-04a | AC-F16.2.1-04 | US-F16.2.1 | UC-F16.2 | BR-F16-01, BR-F16-02, BR-F16-06, BR-F16-07, BR-F16-10 | `TrainerReportIntegrationTest#activeTrainerWithoutActivityAppearsWithZeros` |
| TC-F16.2.1-05a | AC-F16.2.1-05 | US-F16.2.1 | UC-F16.2 | BR-F16-01, BR-F16-06, BR-F16-02, BR-F16-07, BR-F16-10 | `TrainerReportIntegrationTest#excludesSessionsFromOtherBranches` |
| TC-F16.2.1-06a | AC-F16.2.1-06 | US-F16.2.1 | UC-F16.2 | BR-F16-02, BR-F16-06, BR-F16-01, BR-F16-07, BR-F16-10 | `TrainerReportIntegrationTest#respectsVietnamMidnightForPtStartAt` |
| TC-F16.2.1-07a | AC-F16.2.1-07 | US-F16.2.1 | UC-F16.2 | BR-F16-06, BR-F16-07, BR-F16-01, BR-F16-02, BR-F16-10 | `TrainerReportIntegrationTest#lateConfirmationStillBelongsToSessionDate` |
| TC-F16.3.1-01a | AC-F16.3.1-01 | US-F16.3.1 | UC-F16.3 | BR-F16-08, BR-F16-01, BR-F16-02, BR-F16-10 | `ClassReportIntegrationTest#aggregatesByClassTypeAndComputesRates` |
| TC-F16.3.1-01b | AC-F16.3.1-01 | US-F16.3.1 | UC-F16.3 | BR-F16-08, BR-F16-01, BR-F16-02, BR-F16-10 | `features/reports/pages/ReportsPage.test.tsx › TC-F16.2.1-01b, TC-F16.3.1-01b, TC-F16.3.1-04b: chuyển tab h` |
| TC-F16.3.1-01c | AC-F16.3.1-01 | US-F16.3.1 | UC-F16.3 | BR-F16-08, BR-F16-01, BR-F16-02, BR-F16-10 | `ClassReportIntegrationTest#sortsClassesWithEqualFillRateByVietnameseName` |
| TC-F16.3.1-01d | AC-F16.3.1-01 | US-F16.3.1 | UC-F16.3 | BR-F16-08, BR-F16-01, BR-F16-02, BR-F16-10 | `ReportServiceSortingTest#classesWithEqualFillRateSortByVietnameseCollation` |
| TC-F16.3.1-02a | AC-F16.3.1-02 | US-F16.3.1 | UC-F16.3 | BR-F16-08, BR-F16-01, BR-F16-02, BR-F16-10 | `ClassReportIntegrationTest#cancelledSessionsAndCancelledBookingsHandled` |
| TC-F16.3.1-03a | AC-F16.3.1-03 | US-F16.3.1 | UC-F16.3 | BR-F16-08, BR-F16-01, BR-F16-02, BR-F16-10 | `ClassReportIntegrationTest#excludesOngoingOrFutureSessions` |
| TC-F16.3.1-04a | AC-F16.3.1-04 | US-F16.3.1 | UC-F16.3 | BR-F16-08, BR-F16-01, BR-F16-02, BR-F16-10 | `ClassReportIntegrationTest#zeroBookingsDoesNotDivideByZero` |
| TC-F16.3.1-04b | AC-F16.3.1-04 | US-F16.3.1 | UC-F16.3 | BR-F16-08, BR-F16-01, BR-F16-02, BR-F16-10 | `features/reports/pages/ReportsPage.test.tsx › TC-F16.2.1-01b, TC-F16.3.1-01b, TC-F16.3.1-04b: chuyển tab h` |
| TC-F16.3.1-05a | AC-F16.3.1-05 | US-F16.3.1 | UC-F16.3 | BR-F16-08, BR-F16-01, BR-F16-02, BR-F16-10 | `ClassReportIntegrationTest#rescheduledSessionUsesActualStartAt` |
| TC-F16.4.1-01a | AC-F16.4.1-01 | US-F16.4.1 | UC-F16.4 | BR-F16-09, BR-F16-01, BR-F16-02, BR-F16-10 | `RetentionReportIntegrationTest#computesRetentionRateByPackageType` |
| TC-F16.4.1-02a | AC-F16.4.1-02 | US-F16.4.1 | UC-F16.4 | BR-F16-09, BR-F16-01, BR-F16-02, BR-F16-10 | `RetentionReportIntegrationTest#boundaryThirtyDays` |
| TC-F16.4.1-03a | AC-F16.4.1-03 | US-F16.4.1 | UC-F16.4 | BR-F16-09, BR-F16-01, BR-F16-02, BR-F16-10 | `RetentionReportIntegrationTest#upcomingRenewalCountsAsRenewed` |
| TC-F16.4.1-04a | AC-F16.4.1-04 | US-F16.4.1 | UC-F16.4 | BR-F16-09, BR-F16-01, BR-F16-02, BR-F16-10 | `RetentionReportIntegrationTest#differentPackageTypeDoesNotCount` |
| TC-F16.4.1-05a | AC-F16.4.1-05 | US-F16.4.1 | UC-F16.4 | BR-F16-09, BR-F16-01, BR-F16-02, BR-F16-10 | `RetentionReportIntegrationTest#pendingCancelledAndTransferredInDoNotCountAsRenewal` |
| TC-F16.4.1-06a | AC-F16.4.1-06 | US-F16.4.1 | UC-F16.4 | BR-F16-09, BR-F16-01, BR-F16-02, BR-F16-10 | `RetentionReportIntegrationTest#transferredAndCancelledExcludedFromDenominator` |
| TC-F16.4.1-07a | AC-F16.4.1-07 | US-F16.4.1 | UC-F16.4 | BR-F16-01, BR-F16-09, BR-F16-02, BR-F16-10 | `RetentionReportIntegrationTest#excludesPackagesSoldAtOtherBranch` |
| TC-F16.4.1-08a | AC-F16.4.1-08 | US-F16.4.1 | UC-F16.4 | BR-F16-01, BR-F16-02, BR-F16-09, BR-F16-10 | `RetentionReportIntegrationTest#emptyPeriodReturnsThreeZeroRowsWithNullRate` |
| TC-F16.4.1-08b | AC-F16.4.1-08 | US-F16.4.1 | UC-F16.4 | BR-F16-01, BR-F16-02, BR-F16-09, BR-F16-10 | `features/reports/pages/ReportsPage.test.tsx › TC-F16.4.1-08b, TC-F16.4.1-09b: bảng giữ chân hiện ghi chú k` |
| TC-F16.4.1-09a | AC-F16.4.1-09 | US-F16.4.1 | UC-F16.4 | BR-F16-09, BR-F16-01, BR-F16-02, BR-F16-10 | `RetentionReportIntegrationTest#pendingWindowBoundary` |
| TC-F16.4.1-09b | AC-F16.4.1-09 | US-F16.4.1 | UC-F16.4 | BR-F16-09, BR-F16-01, BR-F16-02, BR-F16-10 | `features/reports/pages/ReportsPage.test.tsx › TC-F16.4.1-08b, TC-F16.4.1-09b: bảng giữ chân hiện ghi chú k` |
| TC-F16.4.1-10a | AC-F16.4.1-10 | US-F16.4.1 | UC-F16.4 | BR-F16-09, BR-F16-01, BR-F16-02, BR-F16-10 | `features/reports/pages/ReportsPage.test.tsx › TC-F16.4.1-10a: dòng tổng Tỷ lệ giữ chân hiện nhãn Tất cả lo` |
| TC-F16.5.1-01a | AC-F16.5.1-01 | US-F16.5.1 | UC-F16.5 | BR-F16-11, BR-F16-01, BR-F16-02, BR-F16-10 | `ReportExportIntegrationTest#exportPackagesXlsxMatchesViewApi` |
| TC-F16.5.1-01b | AC-F16.5.1-01 | US-F16.5.1 | UC-F16.5 | BR-F16-11, BR-F16-01, BR-F16-02, BR-F16-10 | `features/reports/api/reports-api.test.ts › TC-F16.5.1-01b: exportReport gọi đúng endpoint với responseT` |
| TC-F16.5.1-01c | AC-F16.5.1-01 | US-F16.5.1 | UC-F16.5 | BR-F16-11, BR-F16-01, BR-F16-02, BR-F16-10 | `ReportTableFactoryTest#excelWriterFormatsNumbersPercentNullAndEmptyReport` |
| TC-F16.5.1-01c | AC-F16.5.1-01 | US-F16.5.1 | UC-F16.5 | BR-F16-11, BR-F16-01, BR-F16-02, BR-F16-10 | `features/reports/pages/ReportsPage.test.tsx › TC-F16.5.1-01c: nút Xuất Excel và Xuất PDF gọi đúng loại tab` |
| TC-F16.5.1-02a | AC-F16.5.1-02 | US-F16.5.1 | UC-F16.5 | BR-F16-11, BR-F16-01, BR-F16-02, BR-F16-10 | `ReportExportIntegrationTest#exportClassesPdfRendersVietnameseAndRates` |
| TC-F16.5.1-02b | AC-F16.5.1-02 | US-F16.5.1 | UC-F16.5 | BR-F16-11, BR-F16-01, BR-F16-02, BR-F16-10 | `ReportTableFactoryTest#pdfWriterEmbedsVietnameseAndNotes` |
| TC-F16.5.1-03a | AC-F16.5.1-03 | US-F16.5.1 | UC-F16.5 | BR-F16-11, BR-F16-01, BR-F16-02, BR-F16-10 | `ReportExportIntegrationTest#exportsAllFourTypesInBothFormats` |
| TC-F16.5.1-03b | AC-F16.5.1-03 | US-F16.5.1 | UC-F16.5 | BR-F16-11, BR-F16-01, BR-F16-02, BR-F16-10 | `ReportTableFactoryTest#buildsTablesForAllFourReports` |
| TC-F16.5.1-03b | AC-F16.5.1-03 | US-F16.5.1 | UC-F16.5 | BR-F16-11, BR-F16-01, BR-F16-02, BR-F16-10 | `features/reports/api/reports-api.test.ts › TC-F16.5.1-03b: gọi đúng 4 API xem và 4 loại xuất báo cáo` |
| TC-F16.5.1-03c | AC-F16.5.1-03 | US-F16.5.1 | UC-F16.5 | BR-F16-11, BR-F16-01, BR-F16-02, BR-F16-10 | `ReportTableFactoryTest#buildsFilenamesAndRendersAllFourTypesInExcelAndPdf` |
| TC-F16.5.1-04a | AC-F16.5.1-04 | US-F16.5.1 | UC-F16.5 | BR-F16-01, BR-F16-02, BR-F16-10, BR-F16-11 | `ReportExportIntegrationTest#invalidTypeOrFormatReturns400` |
| TC-F16.5.1-04b | AC-F16.5.1-04 | US-F16.5.1 | UC-F16.5 | BR-F16-01, BR-F16-02, BR-F16-10, BR-F16-11 | `ReportTableFactoryTest#parsesAndRejectsInvalidTypeAndFormat` |
| TC-F16.5.1-05a | AC-F16.5.1-05 | US-F16.5.1 | UC-F16.5 | BR-F16-01, BR-F16-02, BR-F16-10, BR-F16-11 | `ReportExportIntegrationTest#accessControlAndPeriodValidationApplyToExport` |
| TC-F16.5.1-05b | AC-F16.5.1-05 | US-F16.5.1 | UC-F16.5 | BR-F16-01, BR-F16-02, BR-F16-10, BR-F16-11 | `features/reports/api/reports-api.test.ts › TC-F16.5.1-05b: giải mã ProblemDetail JSON khi API xuất file` |
| TC-F17.1.1-01a | AC-F17.1.1-01 | US-F17.1.1 | UC-F17.1 | BR-F17-03, BR-F17-01, BR-F17-02, BR-F17-05 | `AuditLogServiceTest#ghiDuCotVaLayIpTuXForwardedFor` |
| TC-F17.1.1-02a | AC-F17.1.1-02 | US-F17.1.1 | UC-F17.1 | BR-F17-02, BR-F17-01, BR-F17-03, BR-F17-05 | `AuditLogServiceTest#thaoTacLoi422SauKhiGhiThiRollbackKhongConDong` |
| TC-F17.1.1-02b | AC-F17.1.1-02 | US-F17.1.1 | UC-F17.1 | BR-F17-02, BR-F17-01, BR-F17-03, BR-F17-05 | `AuditLogServiceTest#dongVuaGhiDocDuocBangJdbcTrongCungGiaoDich` |
| TC-F17.1.1-03a | AC-F17.1.1-03 | US-F17.1.1 | UC-F17.1 | BR-F17-02, BR-F17-01, BR-F17-03, BR-F17-05 | `AuditLogServiceTest#thieuActionThiBaoLoiVaHuyThaoTacChinh` |
| TC-F17.1.1-04a | AC-F17.1.1-04 | US-F17.1.1 | UC-F17.1 | BR-F17-03, BR-F17-01, BR-F17-02, BR-F17-05 | `AuditLogServiceTest#khongDangNhapThiUserIdVaIpRong` |
| TC-F17.1.1-05a | AC-F17.1.1-05 | US-F17.1.1 | UC-F17.1 | BR-F17-05, BR-F17-01, BR-F17-02, BR-F17-03 | `AuditLogServiceTest#boKhoaNhayCamDeQuyVaMapRongSauLocLuuNull` |
| TC-F17.1.1-06a | AC-F17.1.1-06 | US-F17.1.1 | UC-F17.1 | BR-F17-02, BR-F17-01, BR-F17-03, BR-F17-05 | `AuditLogServiceTest#goiNgoaiGiaoDichThiBaoLoiVaKhongCoDong` |
| TC-F17.1.1-07a | AC-F17.1.1-07 | US-F17.1.1 | UC-F17.1 | BR-F17-03, BR-F17-01, BR-F17-02, BR-F17-05 | `AuditLogServiceTest#khongCoHeaderThiDungRemoteAddrVaCatToiDa45KyTu` |
| TC-F17.1.1-08a | AC-F17.1.1-08 | US-F17.1.1 | UC-F17.1 | BR-F17-03, BR-F17-01, BR-F17-02, BR-F17-05 | `AuditLogServiceTest#cuBangMoiThiKhongGhi` |
| TC-F17.1.2-01a | AC-F17.1.2-01 | US-F17.1.2 | UC-F17.1 | BR-F17-04, BR-F17-08, BR-F17-09 | `F17F3F5AuditLogIntegrationTest#updatePackageRecordsChangedFieldsOnly` |
| TC-F17.1.2-01b | AC-F17.1.2-01 | US-F17.1.2 | UC-F17.1 | BR-F17-04, BR-F17-08, BR-F17-09 | `F17F3F5AuditLogIntegrationTest#failedOperationsDoNotRecordAuditLogs` |
| TC-F17.1.2-02a | AC-F17.1.2-02 | US-F17.1.2 | UC-F17.1 | BR-F17-04, BR-F17-08, BR-F17-09 | `F17F3F5AuditLogIntegrationTest#deactivatePackageRecordsAuditLog` |
| TC-F17.1.2-03a | AC-F17.1.2-03 | US-F17.1.2 | UC-F17.1 | BR-F17-04, BR-F17-08, BR-F17-09 | `F17F3F5AuditLogIntegrationTest#cancelInvoiceRecordsAuditLog` |
| TC-F17.1.2-03b | AC-F17.1.2-03 | US-F17.1.2 | UC-F17.1 | BR-F17-04, BR-F17-08, BR-F17-09 | `F17F3F5AuditLogIntegrationTest#portalCancelExpiredDoesNotRecordAuditLog` |
| TC-F17.1.2-04a | AC-F17.1.2-04 | US-F17.1.2 | UC-F17.1 | BR-F17-08, BR-F17-09, BR-F17-04 | `F17F3F5AuditLogIntegrationTest#refundRecordsAuditLogWithForwardedIp` |
| TC-F17.1.2-05a | AC-F17.1.2-05 | US-F17.1.2 | UC-F17.1 | BR-F17-09, BR-F17-04, BR-F17-08 | `AuditLogQueryIntegrationTest#dongChenTheoDinhDangCuVanHienTrongDanhSachVaChiTiet` |
| TC-F17.2.1-01a | AC-F17.2.1-01 | US-F17.2.1 | UC-F17.2 | BR-F17-06, BR-F17-07, BR-F17-10 | `AuditLogQueryIntegrationTest#chuChuoiXemDu6DongMoiNhatTruocVaTacVuNenRongTen` |
| TC-F17.2.1-02a | AC-F17.2.1-02 | US-F17.2.1 | UC-F17.2 | BR-F17-07, BR-F17-06, BR-F17-10 | `AuditLogQueryIntegrationTest#chuChuoiLocTheoUserIdVaEntity` |
| TC-F17.2.1-02b | AC-F17.2.1-02 | US-F17.2.1 | UC-F17.2 | BR-F17-07, BR-F17-06, BR-F17-10 | `features/audit-logs/__tests__/AuditLogPage.test.tsx › TC-F17.2.1-02b: phân trang, áp dụng bộ lọc về trang đầu và g` |
| TC-F17.2.1-02c | AC-F17.2.1-02 | US-F17.2.1 | UC-F17.2 | BR-F17-07, BR-F17-06, BR-F17-10 | `features/audit-logs/__tests__/AuditLogPage.test.tsx › TC-F17.2.1-02c: giữ người đã chọn khi khoảng mới vẫn có ngườ` |
| TC-F17.2.1-02d | AC-F17.2.1-02 | US-F17.2.1 | UC-F17.2 | BR-F17-07, BR-F17-06, BR-F17-10 | `features/audit-logs/__tests__/AuditLogPage.test.tsx › TC-F17.2.1-02d: chỉ bỏ người đã chọn khi danh sách khoảng mớ` |
| TC-F17.2.1-02e | AC-F17.2.1-02 | US-F17.2.1 | UC-F17.2 | BR-F17-07, BR-F17-06, BR-F17-10 | `features/audit-logs/__tests__/AuditLogPage.test.tsx › TC-F17.2.1-02e: giữ người đã chọn khi tải danh sách khoảng m` |
| TC-F17.2.1-02f | AC-F17.2.1-02 | US-F17.2.1 | UC-F17.2 | BR-F17-07, BR-F17-06, BR-F17-10 | `features/audit-logs/__tests__/AuditLogPage.test.tsx › TC-F17.2.1-02f: áp dụng qua nửa đêm chỉ giữ người còn trong ` |
| TC-F17.2.1-02g | AC-F17.2.1-02 | US-F17.2.1 | UC-F17.2 | BR-F17-07, BR-F17-06, BR-F17-10 | `features/audit-logs/__tests__/AuditLogPage.test.tsx › TC-F17.2.1-02g: đổi ngày khi đang chờ người thao tác thì bỏ ` |
| TC-F17.2.1-03a | AC-F17.2.1-03 | US-F17.2.1 | UC-F17.2 | BR-F17-07, BR-F17-06, BR-F17-10 | `AuditLogQueryIntegrationTest#locTheoNgayVietNamTinhCaHaiDau` |
| TC-F17.2.1-04a | AC-F17.2.1-04 | US-F17.2.1 | UC-F17.2 | BR-F17-07, BR-F17-06, BR-F17-10 | `AuditLogControllerTest#khoangNgaySaiTra400Dung31NgayTra200` |
| TC-F17.2.1-04b | AC-F17.2.1-04 | US-F17.2.1 | UC-F17.2 | BR-F17-07, BR-F17-06, BR-F17-10 | `features/audit-logs/__tests__/AuditLogPage.test.tsx › TC-F17.2.1-04b: chặn 32 ngày và cho lọc đúng 31 ngày` |
| TC-F17.2.1-04c | AC-F17.2.1-04 | US-F17.2.1 | UC-F17.2 | BR-F17-07, BR-F17-06, BR-F17-10 | `features/audit-logs/__tests__/AuditLogPage.test.tsx › TC-F17.2.1-04c: bỏ cả hai ngày dùng 7 ngày gần nhất theo giờ` |
| TC-F17.2.1-04d | AC-F17.2.1-04 | US-F17.2.1 | UC-F17.2 | BR-F17-07, BR-F17-06, BR-F17-10 | `features/audit-logs/__tests__/AuditLogPage.test.tsx › TC-F17.2.1-04d: chỉ nhập đến ngày thì hai API lấy từ ngày đó` |
| TC-F17.2.1-04e | AC-F17.2.1-04 | US-F17.2.1 | UC-F17.2 | BR-F17-07, BR-F17-06, BR-F17-10 | `features/audit-logs/__tests__/AuditLogPage.test.tsx › TC-F17.2.1-04e: chỉ nhập từ ngày thì hai API lấy đến hôm nay` |
| TC-F17.2.1-04f | AC-F17.2.1-04 | US-F17.2.1 | UC-F17.2 | BR-F17-07, BR-F17-06, BR-F17-10 | `features/audit-logs/__tests__/AuditLogPage.test.tsx › TC-F17.2.1-04f: kiểm tra giới hạn 31 ngày cả khi suy ra ngày` |
| TC-F17.2.1-04g | AC-F17.2.1-04 | US-F17.2.1 | UC-F17.2 | BR-F17-07, BR-F17-06, BR-F17-10 | `features/audit-logs/__tests__/AuditLogPage.test.tsx › TC-F17.2.1-04g: hai đầu để trống dùng khoảng 7 ngày tại lúc ` |
| TC-F17.2.1-04h | AC-F17.2.1-04 | US-F17.2.1 | UC-F17.2 | BR-F17-07, BR-F17-06, BR-F17-10 | `features/audit-logs/__tests__/AuditLogPage.test.tsx › TC-F17.2.1-04h: kiểm tra lại giới hạn 31 ngày khi qua nửa đê` |
| TC-F17.2.1-05a | AC-F17.2.1-05 | US-F17.2.1 | UC-F17.2 | BR-F17-07, BR-F17-06, BR-F17-10 | `AuditLogQueryIntegrationTest#phanTrang45DongTrangThuBaTra5Dong` |
| TC-F17.2.1-05b | AC-F17.2.1-05 | US-F17.2.1 | UC-F17.2 | BR-F17-07, BR-F17-06, BR-F17-10 | `AuditLogControllerTest#thamSoPhanTrangHoacIdKhongHopLeTra400` |
| TC-F17.2.1-06a | AC-F17.2.1-06 | US-F17.2.1 | UC-F17.2 | BR-F17-08, BR-F17-10, BR-F17-06, BR-F17-07 | `AuditLogControllerTest#actorNameVaChangedFieldsDung` |
| TC-F17.2.1-06b | AC-F17.2.1-06 | US-F17.2.1 | UC-F17.2 | BR-F17-08, BR-F17-10, BR-F17-06, BR-F17-07 | `features/audit-logs/__tests__/AuditLogPage.test.tsx › TC-F17.2.1-06b: hiển thị nhãn tiếng Việt, giờ Việt Nam, Hệ t` |
| TC-F17.2.1-06c | AC-F17.2.1-06 | US-F17.2.1 | UC-F17.2 | BR-F17-08, BR-F17-10, BR-F17-06, BR-F17-07 | `features/audit-logs/__tests__/labels.test.ts › TC-F17.2.1-06c: hành động %s hiện nhãn "%s"` |
| TC-F17.2.1-06d | AC-F17.2.1-06 | US-F17.2.1 | UC-F17.2 | BR-F17-08, BR-F17-10, BR-F17-06, BR-F17-07 | `features/audit-logs/__tests__/labels.test.ts › TC-F17.2.1-06d: bảng shifts hiện nhãn "Ca làm"` |
| TC-F17.2.2-01a | AC-F17.2.2-01 | US-F17.2.2 | UC-F17.2 | BR-F17-06, BR-F17-01 | `AuditLogQueryIntegrationTest#quanLyChiNhanhAChiThayDongCuaA` |
| TC-F17.2.2-01b | AC-F17.2.2-01 | US-F17.2.2 | UC-F17.2 | BR-F17-06, BR-F17-01 | `AuditLogQueryIntegrationTest#actorsCuaQuanLyAKhongCoNguoiOB` |
| TC-F17.2.2-02a | AC-F17.2.2-02 | US-F17.2.2 | UC-F17.2 | BR-F17-06, BR-F17-01 | `AuditLogQueryIntegrationTest#quanLyAGuiBranchIdBVanChiTraDongCuaA` |
| TC-F17.2.2-02b | AC-F17.2.2-02 | US-F17.2.2 | UC-F17.2 | BR-F17-06, BR-F17-01 | `features/audit-logs/__tests__/AuditLogPage.test.tsx › TC-F17.2.2-02b: quản lý chi nhánh không có ô lọc và không tả` |
| TC-F17.2.2-03a | AC-F17.2.2-03 | US-F17.2.2 | UC-F17.2 | BR-F17-06, BR-F17-01 | `AuditLogControllerTest#vaiTroKhacBi403KhongTokenBi401` |
| TC-F17.2.2-04a | AC-F17.2.2-04 | US-F17.2.2 | UC-F17.2 | BR-F17-01, BR-F17-06 | `AuditLogControllerTest#putVaDeleteTra405VaDongKhongDoi` |
| TC-F17.3.1-01a | AC-F17.3.1-01 | US-F17.3.1 | UC-F17.3 | BR-F17-10, BR-F17-06 | `AuditLogQueryIntegrationTest#chiTietTraDuOldValueNewValueVaIp` |
| TC-F17.3.1-01b | AC-F17.3.1-01 | US-F17.3.1 | UC-F17.3 | BR-F17-10, BR-F17-06 | `features/audit-logs/__tests__/AuditLogPage.test.tsx › TC-F17.3.1-01b: tô nổi giá đã đổi, định dạng tiền và hiện dấ` |
| TC-F17.3.1-01c | AC-F17.3.1-01 | US-F17.3.1 | UC-F17.3 | BR-F17-10, BR-F17-06 | `features/audit-logs/__tests__/labels.test.ts › TC-F17.3.1-01c: thời điểm dạng %s hiện theo giờ Việt Nam` |
| TC-F17.3.1-01d | AC-F17.3.1-01 | US-F17.3.1 | UC-F17.3 | BR-F17-10, BR-F17-06 | `features/audit-logs/__tests__/labels.test.ts › TC-F17.3.1-01d: giá trị rỗng hiện dấu gạch, chữ và ngày thườ` |
| TC-F17.3.1-01e | AC-F17.3.1-01 | US-F17.3.1 | UC-F17.3 | BR-F17-10, BR-F17-06 | `features/audit-logs/__tests__/labels.test.ts › TC-F17.3.1-01e: lương và tiền giảm có dấu chấm; mức giảm phầ` |
| TC-F17.3.1-02a | AC-F17.3.1-02 | US-F17.3.1 | UC-F17.3 | BR-F17-06, BR-F17-10 | `AuditLogQueryIntegrationTest#quanLyAXemNgoaiPhamViHoacKhongTonTaiTra404` |
| TC-F17.3.1-03a | AC-F17.3.1-03 | US-F17.3.1 | UC-F17.3 | BR-F17-10, BR-F17-06 | `AuditLogQueryIntegrationTest#dongDeleteCoNewValueRong` |
| TC-F18.1.1-01a | AC-F18.1.1-01 | US-F18.1.1 | UC-F18.1 | BR-F18-05, BR-F18-04 | `BranchQueryIntegrationTest#superAdminListsAllAndFiltersByStatus` |
| TC-F18.1.1-01b | AC-F18.1.1-01 | US-F18.1.1 | UC-F18.1 | BR-F18-05, BR-F18-04 | `features/branches/pages/BranchesPage.test.tsx › TC-F18.1.1-01b: danh sách chi nhánh có bộ lọc và nhãn Mặc đị` |
| TC-F18.1.1-02a | AC-F18.1.1-02 | US-F18.1.1 | UC-F18.1 | BR-F18-04, BR-F18-05 | `BranchQueryIntegrationTest#staffSeesOwnBranchOnlyIgnoringStatus` |
| TC-F18.1.1-03a | AC-F18.1.1-03 | US-F18.1.1 | UC-F18.1 | BR-F18-04, BR-F18-05 | `BranchQueryIntegrationTest#detailChecksBranchScope` |
| TC-F18.1.1-04a | AC-F18.1.1-04 | US-F18.1.1 | UC-F18.1 | BR-F18-04, BR-F18-05 | `BranchQueryIntegrationTest#rejectsMemberAndUnauthenticated` |
| TC-F18.2.1-01a | AC-F18.2.1-01 | US-F18.2.1 | UC-F18.2 | BR-F18-01, BR-F18-13 | `BranchCommandIntegrationTest#createBranchSuccessAndAuditLogged` |
| TC-F18.2.1-01b | AC-F18.2.1-01 | US-F18.2.1 | UC-F18.2 | BR-F18-01, BR-F18-13 | `features/branches/pages/BranchesPage.test.tsx › TC-F18.2.1-01b: thêm chi nhánh và hiển thị lỗi theo trường` |
| TC-F18.2.1-02a | AC-F18.2.1-02 | US-F18.2.1 | UC-F18.2 | BR-F18-01, BR-F18-13 | `BranchCommandIntegrationTest#duplicateCodeIncludingInactiveReturns409` |
| TC-F18.2.1-02b | AC-F18.2.1-02 | US-F18.2.1 | UC-F18.2 | BR-F18-01, BR-F18-13 | `BranchCommandIntegrationTest#concurrentCreateSameCodeYieldsOne201AndOne409` |
| TC-F18.2.1-03a | AC-F18.2.1-03 | US-F18.2.1 | UC-F18.2 | BR-F18-01, BR-F18-13 | `BranchCommandIntegrationTest#validationBoundaries` |
| TC-F18.2.1-03b | AC-F18.2.1-03 | US-F18.2.1 | UC-F18.2 | BR-F18-01, BR-F18-13 | `IntegerRequestTest#rejectsFractionsWithFieldName` |
| TC-F18.2.1-03b | AC-F18.2.1-03 | US-F18.2.1 | UC-F18.2 | BR-F18-01, BR-F18-13 | `features/branches/pages/BranchesPage.test.tsx › TC-F18.2.1-03b: giờ đóng sớm hơn hoặc bằng giờ mở thì báo lỗ` |
| TC-F18.2.1-04a | AC-F18.2.1-04 | US-F18.2.1 | UC-F18.2 | BR-F18-01, BR-F18-13 | `BranchCommandIntegrationTest#updateIgnoresCodeAndAuditsOnlyChanges` |
| TC-F18.2.1-04b | AC-F18.2.1-04 | US-F18.2.1 | UC-F18.2 | BR-F18-01, BR-F18-13 | `features/branches/pages/BranchesPage.test.tsx › TC-F18.2.1-04b: sửa từ chi tiết và không gửi mã chi nhánh` |
| TC-F18.2.1-05a | AC-F18.2.1-05 | US-F18.2.1 | UC-F18.2 | BR-F18-01, BR-F18-13 | `BranchHoursCheckinTest#updatedCloseTimeAppliesImmediatelyToCheckin` |
| TC-F18.2.1-06a | AC-F18.2.1-06 | US-F18.2.1 | UC-F18.2 | BR-F18-01, BR-F18-13 | `BranchCommandIntegrationTest#rejectsNonSuperAdminAndUnauthenticated` |
| TC-F18.3.1-01a | AC-F18.3.1-01 | US-F18.3.1 | UC-F18.3 | BR-F18-02, BR-F18-03, BR-F18-13 | `BranchOpenItemsIntegrationTest#countsFiveOpenItemsAccurately` |
| TC-F18.3.1-01b | AC-F18.3.1-01 | US-F18.3.1 | UC-F18.3 | BR-F18-02, BR-F18-03, BR-F18-13 | `features/branches/pages/BranchesPage.test.tsx › TC-F18.3.1-01b: hiện năm mục việc dở rồi mới xác nhận ngừng` |
| TC-F18.3.1-01c | AC-F18.3.1-01 | US-F18.3.1 | UC-F18.3 | BR-F18-02, BR-F18-03, BR-F18-13 | `features/branches/pages/BranchesPage.test.tsx › TC-F18.3.1-01c: ngừng chi nhánh không còn việc dở (mọi số bằ` |
| TC-F18.3.1-02a | AC-F18.3.1-02 | US-F18.3.1 | UC-F18.3 | BR-F18-02, BR-F18-03, BR-F18-13 | `BranchStatusIntegrationTest#deactivateKeepsExistingDataAndAudits` |
| TC-F18.3.1-03a | AC-F18.3.1-03 | US-F18.3.1 | UC-F18.3 | BR-F18-02, BR-F18-03, BR-F18-13 | `BranchStatusIntegrationTest#cannotDeactivateDefaultBranch` |
| TC-F18.3.1-04a | AC-F18.3.1-04 | US-F18.3.1 | UC-F18.3 | BR-F18-03, BR-F18-02, BR-F18-13 | `BranchStatusIntegrationTest#deactivateConsequencesAndReactivate` |
| TC-F18.3.1-04b | AC-F18.3.1-04 | US-F18.3.1 | UC-F18.3 | BR-F18-03, BR-F18-02, BR-F18-13 | `ClassApiIntegrationTest#managerInInactiveBranchCannotListClassTypes` |
| TC-F18.3.1-04c | AC-F18.3.1-04 | US-F18.3.1 | UC-F18.3 | BR-F18-03, BR-F18-02, BR-F18-13 | `ClassApiIntegrationTest#memberCannotBookSessionOfInactiveBranch` |
| TC-F18.3.1-05a | AC-F18.3.1-05 | US-F18.3.1 | UC-F18.3 | BR-F18-03, BR-F18-02, BR-F18-13 | `BranchStatusIntegrationTest#deactivateConsequencesAndReactivate` |
| TC-F18.3.1-05b | AC-F18.3.1-05 | US-F18.3.1 | UC-F18.3 | BR-F18-03, BR-F18-02, BR-F18-13 | `features/branches/pages/BranchesPage.test.tsx › TC-F18.3.1-05b: chủ chuỗi có thể mở lại chi nhánh đã ngừng` |
| TC-F18.3.1-06a | AC-F18.3.1-06 | US-F18.3.1 | UC-F18.3 | BR-F18-02, BR-F18-03, BR-F18-13 | `BranchStatusIntegrationTest#invalidStatusTransitionsReturn422` |
| TC-F18.3.1-06b | AC-F18.3.1-06 | US-F18.3.1 | UC-F18.3 | BR-F18-02, BR-F18-03, BR-F18-13 | `BranchStatusIntegrationTest#concurrentDeactivateYieldsOne200AndOne422` |
| TC-F18.3.1-07a | AC-F18.3.1-07 | US-F18.3.1 | UC-F18.3 | BR-F18-02, BR-F18-03, BR-F18-13 | `BranchStatusIntegrationTest#rejectsNonSuperAdminAndUnauthenticated` |
| TC-F18.4.1-01a | AC-F18.4.1-01 | US-F18.4.1 | UC-F18.4 | BR-F18-14 | `layouts/BranchSwitcher.test.tsx › TC-F18.4.1-01a: chủ chuỗi đổi phạm vi và giữ lựa chọn khi tả` |
| TC-F18.4.1-01b | AC-F18.4.1-01 | US-F18.4.1 | UC-F18.4 | BR-F18-14 | `layouts/BranchSwitcher.test.tsx › TC-F18.4.1-01b: chi nhánh không còn tồn tại quay về Toàn chu` |
| TC-F18.4.1-01c | AC-F18.4.1-01 | US-F18.4.1 | UC-F18.4 | BR-F18-14 | `features/equipment/pages/EquipmentPage.test.tsx › TC-F18.4.1-01c: M-11 nạp danh sách theo chi nhánh trên thanh` |
| TC-F18.4.1-01d | AC-F18.4.1-01 | US-F18.4.1 | UC-F18.4 | BR-F18-14 | `features/promotions/pages/PromotionsPage.test.tsx › TC-F14.3.1-02b, TC-F14.3.1-03b, TC-F18.4.1-01d: báo trạng th` |
| TC-F18.4.1-01e | AC-F18.4.1-01 | US-F18.4.1 | UC-F18.4 | BR-F18-14 | `layouts/BranchSwitcher.test.tsx › TC-F18.4.1-01e: lỗi tải giữ lựa chọn đã lưu và chặn nội dung` |
| TC-F18.4.1-01f | AC-F18.4.1-01 | US-F18.4.1 | UC-F18.4 | BR-F18-14 | `features/classes/pages/ManagerClassesPage.test.tsx › TC-F18.4.1-01f, TC-F18.4.1-02b: M-04 của chủ chuỗi theo chi ` |
| TC-F18.4.1-01g | AC-F18.4.1-01 | US-F18.4.1 | UC-F18.4 | BR-F18-14 | `features/membership-changes/__tests__/MembershipChangesPage.test.tsx › TC-F18.4.1-01g: bảo lưu và chuyển nhượng của chủ chuỗi theo ` |
| TC-F18.4.1-02a | AC-F18.4.1-02 | US-F18.4.1 | UC-F18.4 | BR-F18-14 | `layouts/BranchSwitcher.test.tsx › TC-F18.4.1-02a: Toàn chuỗi không gắn nội dung của trang cần ` |
| TC-F18.4.1-02b | AC-F18.4.1-02 | US-F18.4.1 | UC-F18.4 | BR-F18-14 | `features/classes/pages/ManagerClassesPage.test.tsx › TC-F18.4.1-01f, TC-F18.4.1-02b: M-04 của chủ chuỗi theo chi ` |
| TC-F18.4.1-02b | AC-F18.4.1-02 | US-F18.4.1 | UC-F18.4 | BR-F18-14 | `features/dashboard/pages/DashboardPage.test.tsx › TC-F6.1.1-02b, TC-F18.4.1-02b: KB2 – chủ chuỗi dùng ô chọn c` |
| TC-F18.4.1-03a | AC-F18.4.1-03 | US-F18.4.1 | UC-F18.4 | BR-F18-14 | `layouts/BranchSwitcher.test.tsx › TC-F18.4.1-03a: nhân viên thấy chi nhánh của mình và không c` |
| TC-F18.4.1-04a | AC-F18.4.1-04 | US-F18.4.1 | UC-F18.4 | BR-F18-14 | `layouts/BranchSwitcher.test.tsx › TC-F18.4.1-04a: đăng xuất rồi đăng nhập lại xóa lựa chọn cũ` |
| TC-F18.4.1-05a | AC-F18.4.1-05 | US-F18.4.1 | UC-F18.4 | BR-F18-14 | `layouts/BranchSwitcher.test.tsx › TC-F18.4.1-05a: bộ chọn dùng được ở chiều rộng 360 px với tê` |
| TC-F18.5.1-01a | AC-F18.5.1-01 | US-F18.5.1 | UC-F18.5 | BR-F18-04, BR-F18-05, BR-F18-06 | `BranchScopeSampleIntegrationTest#branchStaffListsOnlyOwnBranchData` |
| TC-F18.5.1-02a | AC-F18.5.1-02 | US-F18.5.1 | UC-F18.5 | BR-F18-04, BR-F18-05, BR-F18-06 | `BranchScopeSampleIntegrationTest#crossBranchReadOrWriteByIdRejected` |
| TC-F18.5.1-03a | AC-F18.5.1-03 | US-F18.5.1 | UC-F18.5 | BR-F18-05, BR-F18-04, BR-F18-06 | `BranchScopeSampleIntegrationTest#superAdminFiltersInvoicesByBranchOrAll` |
| TC-F18.5.1-03b | AC-F18.5.1-03 | US-F18.5.1 | UC-F18.5 | BR-F18-05, BR-F18-04, BR-F18-06 | `VisitingMemberAvatarTest#ownerFiltersMembersByBranchIdAndStaffIgnored` |
| TC-F18.5.1-03c | AC-F18.5.1-03 | US-F18.5.1 | UC-F18.5 | BR-F18-05, BR-F18-04, BR-F18-06 | `MemberServiceTest#searchBranchFilterForOwnerAndStaff` |
| TC-F18.5.1-03d | AC-F18.5.1-03 | US-F18.5.1 | UC-F18.5 | BR-F18-05, BR-F18-04, BR-F18-06 | `features/members/pages/MembersPage.test.tsx › TC-F18.5.1-03d: chủ chuỗi chọn CN01, CN02 hoặc Toàn chuỗi ở ` |
| TC-F18.5.1-04a | AC-F18.5.1-04 | US-F18.5.1 | UC-F18.5 | BR-F18-05, BR-F18-04, BR-F18-06 | `BranchScopeSampleIntegrationTest#superAdminDashboardMissingOrUnknownBranch` |
| TC-F18.5.1-05a | AC-F18.5.1-05 | US-F18.5.1 | UC-F18.5 | BR-F18-06, BR-F18-04, BR-F18-05 | `BranchScopeSampleIntegrationTest#chainMembershipScopedToMemberHomeBranch` |
| TC-F18.5.1-06a | AC-F18.5.1-06 | US-F18.5.1 | UC-F18.5 | BR-F18-04, BR-F18-05, BR-F18-06 | `BranchScopeSampleIntegrationTest#memberCannotReadOtherMember` |
| TC-F18.6.1-01a | AC-F18.6.1-01 | US-F18.6.1 | UC-F18.6 | BR-F18-08, BR-F18-13 | `ChainPackageIntegrationTest#ownerCreatesChainPackageVisibleToAllBranches` |
| TC-F18.6.1-01b | AC-F18.6.1-01 | US-F18.6.1 | UC-F18.6 | BR-F18-08, BR-F18-13 | `ChainPackageIntegrationTest#ownerCreatesChainPackageRecordsCreateAuditLog` |
| TC-F18.6.1-01b | AC-F18.6.1-01 | US-F18.6.1 | UC-F18.6 | BR-F18-08, BR-F18-13 | `features/packages/components/PackageFormModal.test.tsx › TC-F18.6.1-01b: chủ chuỗi tạo gói trong phạm vi %s` |
| TC-F18.6.1-01c | AC-F18.6.1-01 | US-F18.6.1 | UC-F18.6 | BR-F18-08, BR-F18-13 | `features/packages/pages/PackagesPage.test.tsx › TC-F18.6.1-01c: chủ chuỗi chọn CN01, CN02 hoặc Toàn chuỗi ở ` |
| TC-F18.6.1-02a | AC-F18.6.1-02 | US-F18.6.1 | UC-F18.6 | BR-F18-08, BR-F18-13 | `ChainPackageIntegrationTest#ownerCreatesBranchPackageValidatesActiveBranch` |
| TC-F18.6.1-02b | AC-F18.6.1-02 | US-F18.6.1 | UC-F18.6 | BR-F18-08, BR-F18-13 | `ChainPackageIntegrationTest#createForBranchHoldsShareLockBlockingConcurrentDeactivate` |
| TC-F18.6.1-03a | AC-F18.6.1-03 | US-F18.6.1 | UC-F18.6 | BR-F18-08, BR-F18-13 | `ChainPackageIntegrationTest#ownerUpdatesAndDeactivatesChainPackagePreservingSoldHistoryAndAudit` |
| TC-F18.6.1-04a | AC-F18.6.1-04 | US-F18.6.1 | UC-F18.6 | BR-F18-08, BR-F18-13 | `ChainPackageIntegrationTest#managerCanViewChainPackageButCannotModifyOrDeactivate` |
| TC-F18.6.1-04b | AC-F18.6.1-04 | US-F18.6.1 | UC-F18.6 | BR-F18-08, BR-F18-13 | `features/packages/components/PackageFormModal.test.tsx › TC-F18.6.1-04b: gói toàn chuỗi hiển thị phạm vi cố định khi ` |
| TC-F18.6.1-04c | AC-F18.6.1-04 | US-F18.6.1 | UC-F18.6 | BR-F18-08, BR-F18-13 | `features/packages/pages/PackagesPage.test.tsx › TC-F3.1.1-03a, TC-F18.6.1-04c: phân biệt quyền sửa gói riêng` |
| TC-F18.6.1-05a | AC-F18.6.1-05 | US-F18.6.1 | UC-F18.6 | BR-F18-08, BR-F18-13 | `ChainPackageIntegrationTest#receptionistAndUnauthenticatedCreateRejectedAndOwnerFiltersByBranch` |
| TC-F18.7.1-01a | AC-F18.7.1-01 | US-F18.7.1 | UC-F18.7 | BR-F18-09, BR-F18-10 | `ChainPackageSaleIntegrationTest#receptionistSellsChainPackageWithNullBranchAndCn02SoldBranch` |
| TC-F18.7.1-02a | AC-F18.7.1-02 | US-F18.7.1 | UC-F18.7 | BR-F18-09, BR-F18-10 | `ChainPackageSaleIntegrationTest#receptionistCannotSellOtherBranchPrivatePackage` |
| TC-F18.7.1-03a | AC-F18.7.1-03 | US-F18.7.1 | UC-F18.7 | BR-F18-10, BR-F18-09 | `ChainPackageSaleIntegrationTest#memberCanHoldActiveBranchPackageAndActiveChainPackageSimultaneously` |
| TC-F18.7.1-04a | AC-F18.7.1-04 | US-F18.7.1 | UC-F18.7 | BR-F18-10, BR-F18-09 | `ChainPackageSaleIntegrationTest#renewingChainPackageCreatesUpcomingAfterEndDate` |
| TC-F18.7.2-01a | AC-F18.7.2-01 | US-F18.7.2 | UC-F18.7 | BR-F18-07, BR-F18-11 | `BranchAccessServiceTest#activeChainTimeOrSessionAllowed` |
| TC-F18.7.2-01b | AC-F18.7.2-01 | US-F18.7.2 | UC-F18.7 | BR-F18-07, BR-F18-11 | `VisitingMemberCheckinIntegrationTest#searchVisitingMemberReturnsOnlyChainPackages` |
| TC-F18.7.2-01c | AC-F18.7.2-01 | US-F18.7.2 | UC-F18.7 | BR-F18-07, BR-F18-11 | `CheckinServiceSearchTest#searchPopulatesHomeBranchNameOnlyWhenVisiting` |
| TC-F18.7.2-01d | AC-F18.7.2-01 | US-F18.7.2 | UC-F18.7 | BR-F18-07, BR-F18-11 | `features/checkins/pages/CheckinPage.test.tsx › TC-F18.7.2-01d: F18 – hiện nhãn "Hội viên chi nhánh <tên>" k` |
| TC-F18.7.2-02a | AC-F18.7.2-02 | US-F18.7.2 | UC-F18.7 | BR-F18-07, BR-F18-11 | `VisitingMemberCheckinIntegrationTest#checkinAndCheckoutVisitingMemberAtOtherBranch` |
| TC-F18.7.2-03a | AC-F18.7.2-03 | US-F18.7.2 | UC-F18.7 | BR-F18-07, BR-F18-11 | `BranchAccessServiceTest#branchOnlyOrNonActiveOrPtChainDenied` |
| TC-F18.7.2-03b | AC-F18.7.2-03 | US-F18.7.2 | UC-F18.7 | BR-F18-07, BR-F18-11 | `VisitingMemberCheckinIntegrationTest#visitingMemberWithoutActiveOrFrozenChainTimeOrSessionGets404` |
| TC-F18.7.2-04a | AC-F18.7.2-04 | US-F18.7.2 | UC-F18.7 | BR-F18-07, BR-F18-11 | `VisitingMemberAvatarTest#visitingMemberAvatarAllowedButProfileAndMetricsIsolated` |
| TC-F18.7.2-04b | AC-F18.7.2-04 | US-F18.7.2 | UC-F18.7 | BR-F18-07, BR-F18-11 | `MemberServiceTest#requireServableForCheckinAllowsVisitingMemberOnly` |
| TC-F18.7.2-05a | AC-F18.7.2-05 | US-F18.7.2 | UC-F18.7 | BR-F18-11, BR-F18-07 | `ChainSessionDeductionTest#chainSessionDeductsOncePerDayAcrossBranches` |
| TC-F18.7.2-06a | AC-F18.7.2-06 | US-F18.7.2 | UC-F18.7 | BR-F18-07, BR-F18-11 | `VisitingMemberBookingIntegrationTest#visitingMemberBookViewAndCancelAtOtherBranch` |
| TC-F18.7.2-06b | AC-F18.7.2-06 | US-F18.7.2 | UC-F18.7 | BR-F18-07, BR-F18-11 | `VisitingMemberBookingIntegrationTest#receptionistCannotBookOtherBranchSessionAndSessionOnlyMemberRejected` |
| TC-F18.7.2-06c | AC-F18.7.2-06 | US-F18.7.2 | UC-F18.7 | BR-F18-07, BR-F18-11 | `features/classes/pages/ReceptionClassBookingPage.test.tsx › TC-F18.7.2-06c: lễ tân CN02 chọn hội viên gói toàn chuỗi từ ` |
| TC-F18.7.2-06d | AC-F18.7.2-06 | US-F18.7.2 | UC-F18.7 | BR-F18-07, BR-F18-11 | `features/classes/reception-booking-api.test.ts › TC-F18.7.2-06d: ưu tiên hội viên cùng chi nhánh và chỉ fallb` |
| TC-F18.7.2-06e | AC-F18.7.2-06 | US-F18.7.2 | UC-F18.7 | BR-F18-07, BR-F18-11 | `features/classes/reception-booking-api.test.ts › TC-F18.7.2-06e: chuẩn hóa mã HV có khoảng trắng, dấu gạch ho` |
| TC-F18.7.2-07a | AC-F18.7.2-07 | US-F18.7.2 | UC-F18.7 | BR-F18-07, BR-F18-11 | `BranchAccessServiceTest#frozenChainTimeOrSessionAllowed` |
| TC-F18.7.2-07b | AC-F18.7.2-07 | US-F18.7.2 | UC-F18.7 | BR-F18-07, BR-F18-11 | `VisitingMemberCheckinIntegrationTest#frozenChainPackageFoundAndRejectedWithFreezeMessage` |
| TC-F18.7.2-08a | AC-F18.7.2-08 | US-F18.7.2 | UC-F18.7 | BR-F18-11, BR-F18-07 | `ChainSessionDeductionTest#deductsEarlierExpiringSessionPackageBetweenBranchAndChain` |
| TC-F18.7.2-09a | AC-F18.7.2-09 | US-F18.7.2 | UC-F18.7 | BR-F18-07, BR-F4.8, BR-F18-11 | `VisitingMemberCheckinIntegrationTest#visitingMemberWithChainPtBookedTodayAtOtherBranchCanCheckinWithoutDeduction` |
| TC-F18.8.1-01a | AC-F18.8.1-01 | US-F18.8.1 | UC-F18.8 | BR-F18-12 | `ChainReportIntegrationTest#chainPackageRevenueEqualsSumOfAllBranchesIncludingInactiveAndWalkIn` |
| TC-F18.8.1-01b | AC-F18.8.1-01 | US-F18.8.1 | UC-F18.8 | BR-F18-12 | `ReportScopeResolverTest#ownerWithoutBranchIdResolvesChainScope` |
| TC-F18.8.1-01b | AC-F18.8.1-01 | US-F18.8.1 | UC-F18.8 | BR-F18-12 | `features/reports/pages/ReportsPage.test.tsx › TC-F16.1.2-01b, TC-F18.8.1-01b: báo cáo mặc định toàn chuỗi ` |
| TC-F18.8.1-02a | AC-F18.8.1-02 | US-F18.8.1 | UC-F18.8 | BR-F18-12 | `ChainReportIntegrationTest#chainPackageCountedOncePerSaleBranchAndSummedInChain` |
| TC-F18.8.1-03a | AC-F18.8.1-03 | US-F18.8.1 | UC-F18.8 | BR-F18-12 | `ChainReportIntegrationTest#chainRetentionSumsExpiredAndCountsCrossBranchRenewal` |
| TC-F18.8.1-04a | AC-F18.8.1-04 | US-F18.8.1 | UC-F18.8 | BR-F18-12 | `ChainReportIntegrationTest#chainTrainerAndClassReportsSumBranchesAndUseChainDisplayLabel` |
| TC-F18.8.1-04b | AC-F18.8.1-04 | US-F18.8.1 | UC-F18.8 | BR-F18-12 | `ReportScopeResolverTest#displayBranchHelpersReturnChainLabelWhenNull` |
| TC-F18.8.1-05a | AC-F18.8.1-05 | US-F18.8.1 | UC-F18.8 | BR-F18-12 | `ChainReportIntegrationTest#managerCannotViewChainScope` |
| TC-F18.8.1-05b | AC-F18.8.1-05 | US-F18.8.1 | UC-F18.8 | BR-F18-12 | `ReportScopeResolverTest#managerAlwaysLockedToOwnBranch` |
| TC-F19.1.1-01a | AC-F19.1.1-01 | US-F19.1.1 | UC-F19.1 | BR-F19-04, BR-F19-01, BR-F19-06 | `BadgeAwardServiceIntegrationTest#firstCheckinAwardsFirstBadgeWithCheckinTimestamp` |
| TC-F19.1.1-01b | AC-F19.1.1-01 | US-F19.1.1 | UC-F19.1 | BR-F19-04, BR-F19-01, BR-F19-06 | `BadgeAwardListenerIntegrationTest#successfulCheckinAutomaticallyAwardsFirstBadge` |
| TC-F19.1.1-02a | AC-F19.1.1-02 | US-F19.1.1 | UC-F19.1 | BR-F19-02, BR-F19-04, BR-F19-01, BR-F19-06 | `StreakCalculatorTest#streakWithOneDayRestGapsCountsOnlyWorkoutDays` |
| TC-F19.1.1-02b | AC-F19.1.1-02 | US-F19.1.1 | UC-F19.1 | BR-F19-02, BR-F19-04, BR-F19-01, BR-F19-06 | `BadgeAwardServiceIntegrationTest#sevenDayStreakWithOneDayGapsAwardsStreakBadge` |
| TC-F19.1.1-03a | AC-F19.1.1-03 | US-F19.1.1 | UC-F19.1 | BR-F19-02, BR-F19-01, BR-F19-06 | `StreakCalculatorTest#twoConsecutiveRestDaysBreaksStreak` |
| TC-F19.1.1-03b | AC-F19.1.1-03 | US-F19.1.1 | UC-F19.1 | BR-F19-02, BR-F19-01, BR-F19-06 | `BadgeAwardServiceIntegrationTest#twoRestDaysBreaksStreakAndDoesNotAwardStreak7` |
| TC-F19.1.1-04a | AC-F19.1.1-04 | US-F19.1.1 | UC-F19.1 | BR-F19-01, BR-F19-03, BR-F19-06 | `BadgeAwardServiceIntegrationTest#duplicateSameDayCheckinAcrossBranchesCountsAsOneDay` |
| TC-F19.1.1-05a | AC-F19.1.1-05 | US-F19.1.1 | UC-F19.1 | BR-F19-06, BR-F19-01 | `BadgeAwardServiceIntegrationTest#alreadyEarnedBadgeIsNotAwardedTwice` |
| TC-F19.1.1-06a | AC-F19.1.1-06 | US-F19.1.1 | UC-F19.1 | BR-F19-02, BR-F19-01, BR-F19-06 | `StreakCalculatorTest#freezePeriodDoesNotPreserveStreak` |
| TC-F19.1.1-06b | AC-F19.1.1-06 | US-F19.1.1 | UC-F19.1 | BR-F19-02, BR-F19-01, BR-F19-06 | `BadgeAwardServiceIntegrationTest#freezePeriodBreaksStreakWhenEvaluatingBadges` |
| TC-F19.1.1-07a | AC-F19.1.1-07 | US-F19.1.1 | UC-F19.1 | BR-F19-04, BR-F19-01, BR-F19-06 | `BadgeAwardServiceIntegrationTest#inactiveBadgeIsNotAwarded` |
| TC-F19.1.1-08a | AC-F19.1.1-08 | US-F19.1.1 | UC-F19.1 | BR-F19-06, BR-F19-01 | `BadgeAwardListenerIntegrationTest#listenerExceptionDoesNotBreakCheckin` |
| TC-F19.1.1-09a | AC-F19.1.1-09 | US-F19.1.1 | UC-F19.1 | BR-F19-01, BR-F19-06 | `BadgeAwardListenerIntegrationTest#rejectedCheckinDoesNotAwardAnyBadge` |
| TC-F19.2.1-01a | AC-F19.2.1-01 | US-F19.2.1 | UC-F19.2 | BR-F19-02, BR-F19-03, BR-F19-05, BR-F19-07, BR-F19-09 | `StreakCalculatorTest#calculatesCurrentLongestTotalAndLastCheckinDate` |
| TC-F19.2.1-01b | AC-F19.2.1-01 | US-F19.2.1 | UC-F19.2 | BR-F19-02, BR-F19-03, BR-F19-05, BR-F19-07, BR-F19-09 | `AchievementApiIntegrationTest#returnsAccurateStreakAndTotals` |
| TC-F19.2.1-01c | AC-F19.2.1-01 | US-F19.2.1 | UC-F19.2 | BR-F19-02, BR-F19-03, BR-F19-05, BR-F19-07, BR-F19-09 | `features/gamification/pages/AchievementsPage.test.tsx › TC-F19.2.1-01c: hiện chuỗi hiện tại, chuỗi dài nhất và tổng ` |
| TC-F19.2.1-01c | AC-F19.2.1-01 | US-F19.2.1 | UC-F19.2 | BR-F19-02, BR-F19-03, BR-F19-05, BR-F19-07, BR-F19-09 | `features/gamification/pages/AchievementsPage.test.tsx › TC-F19.2.1-01c: hiện dòng Ngày tập gần nhất khi có lastCheck` |
| TC-F19.2.1-02a | AC-F19.2.1-02 | US-F19.2.1 | UC-F19.2 | BR-F19-02, BR-F19-03, BR-F19-05, BR-F19-07, BR-F19-09 | `StreakCalculatorTest#handlesAtRiskExpiredAndEmptyDates` |
| TC-F19.2.1-02b | AC-F19.2.1-02 | US-F19.2.1 | UC-F19.2 | BR-F19-02, BR-F19-03, BR-F19-05, BR-F19-07, BR-F19-09 | `AchievementApiIntegrationTest#returnsAtRiskAndExpiredStreakStatus` |
| TC-F19.2.1-02c | AC-F19.2.1-02 | US-F19.2.1 | UC-F19.2 | BR-F19-02, BR-F19-03, BR-F19-05, BR-F19-07, BR-F19-09 | `features/gamification/pages/AchievementsPage.test.tsx › TC-F19.2.1-02c: ngày tập gần nhất %s thì nhắc đúng câu` |
| TC-F19.2.1-03a | AC-F19.2.1-03 | US-F19.2.1 | UC-F19.2 | BR-F19-07, BR-F19-02, BR-F19-03, BR-F19-05, BR-F19-09 | `AchievementApiIntegrationTest#returnsInProgressBadgesSortedByCompletionDescending` |
| TC-F19.2.1-03b | AC-F19.2.1-03 | US-F19.2.1 | UC-F19.2 | BR-F19-07, BR-F19-02, BR-F19-03, BR-F19-05, BR-F19-09 | `features/gamification/pages/AchievementsPage.test.tsx › TC-F19.2.1-03b: huy hiệu chưa đạt có tiến độ hiện có trên cầ` |
| TC-F19.2.1-04a | AC-F19.2.1-04 | US-F19.2.1 | UC-F19.2 | BR-F19-07, BR-F19-02, BR-F19-03, BR-F19-05, BR-F19-09 | `AchievementApiIntegrationTest#inactiveBadgesShownIfEarnedAndHiddenIfUnearned` |
| TC-F19.2.1-05a | AC-F19.2.1-05 | US-F19.2.1 | UC-F19.2 | BR-F19-05, BR-F19-02, BR-F19-03, BR-F19-07, BR-F19-09 | `AchievementApiIntegrationTest#catchUpAwardsNewlyAddedBadgeBasedOnLongestStreak` |
| TC-F19.2.1-06a | AC-F19.2.1-06 | US-F19.2.1 | UC-F19.2 | BR-F19-09, BR-F19-02, BR-F19-03, BR-F19-05, BR-F19-07 | `AchievementApiIntegrationTest#enforcesMemberOnlyAuthorization` |
| TC-F19.2.1-07a | AC-F19.2.1-07 | US-F19.2.1 | UC-F19.2 | BR-F19-07, BR-F19-02, BR-F19-03, BR-F19-05, BR-F19-09 | `AchievementApiIntegrationTest#marksIsNewWithinSevenDaysAndCreatesNoNotifications` |
| TC-F19.2.1-07b | AC-F19.2.1-07 | US-F19.2.1 | UC-F19.2 | BR-F19-07, BR-F19-02, BR-F19-03, BR-F19-05, BR-F19-09 | `features/gamification/pages/AchievementsPage.test.tsx › TC-F19.2.1-07b: chỉ huy hiệu vừa đạt có nhãn "Mới"` |
| TC-F19.3.1-01a | AC-F19.3.1-01 | US-F19.3.1 | UC-F19.3 | BR-F19-08, BR-F19-01, BR-F19-09 | `LeaderboardApiIntegrationTest#ranksMembersByMonthlyWorkoutDaysDescending` |
| TC-F19.3.1-01b | AC-F19.3.1-01 | US-F19.3.1 | UC-F19.3 | BR-F19-08, BR-F19-01, BR-F19-09 | `features/gamification/pages/AchievementsPage.test.tsx › TC-F19.3.1-01b: dòng của mình trong top có nhãn "Bạn", không` |
| TC-F19.3.1-02a | AC-F19.3.1-02 | US-F19.3.1 | UC-F19.3 | BR-F19-08, BR-F19-01, BR-F19-09 | `LeaderboardApiIntegrationTest#tiesShareRankAndSkipNextRank` |
| TC-F19.3.1-03a | AC-F19.3.1-03 | US-F19.3.1 | UC-F19.3 | BR-F19-08, BR-F19-01, BR-F19-09 | `LeaderboardApiIntegrationTest#filtersByHomeBranchAndIncludesCrossBranchCheckins` |
| TC-F19.3.1-04a | AC-F19.3.1-04 | US-F19.3.1 | UC-F19.3 | BR-F19-08, BR-F19-01, BR-F19-09 | `LeaderboardApiIntegrationTest#countsOnlyCurrentVietnamCalendarMonth` |
| TC-F19.3.1-05a | AC-F19.3.1-05 | US-F19.3.1 | UC-F19.3 | BR-F19-08, BR-F19-01, BR-F19-09 | `LeaderboardApiIntegrationTest#limitsTopToTenAndReturnsMyRankOutsideTopOrNullWhenZeroDays` |
| TC-F19.3.1-05b | AC-F19.3.1-05 | US-F19.3.1 | UC-F19.3 | BR-F19-08, BR-F19-01, BR-F19-09 | `features/gamification/pages/AchievementsPage.test.tsx › TC-F19.3.1-05b: đứng ngoài 10 dòng đầu vẫn thấy hạng của mìn` |
| TC-F19.3.1-06a | AC-F19.3.1-06 | US-F19.3.1 | UC-F19.3 | BR-F19-09, BR-F19-01, BR-F19-08 | `DisplayNamesTest#shortensVietnameseNamesCorrectly` |
| TC-F19.3.1-06b | AC-F19.3.1-06 | US-F19.3.1 | UC-F19.3 | BR-F19-09, BR-F19-01, BR-F19-08 | `LeaderboardApiIntegrationTest#hidesPersonalIdentifiersAndShortensNames` |
| TC-F19.3.1-07a | AC-F19.3.1-07 | US-F19.3.1 | UC-F19.3 | BR-F19-08, BR-F19-01, BR-F19-09 | `LeaderboardApiIntegrationTest#excludesInactiveAndSoftDeletedMembers` |
| TC-F19.3.1-08a | AC-F19.3.1-08 | US-F19.3.1 | UC-F19.3 | BR-F19-09, BR-F19-01, BR-F19-08 | `LeaderboardApiIntegrationTest#enforcesMemberOnlyAuthorizationOnLeaderboard` |
| TC-F19.3.1-09a | AC-F19.3.1-09 | US-F19.3.1 | UC-F19.3 | BR-F19-08, BR-F19-01, BR-F19-09 | `LeaderboardApiIntegrationTest#includesMembersWithoutLoginAccount` |
| TC-F19.4.1-01a | AC-F19.4.1-01 | US-F19.4.1 | UC-F19.4 | BR-F19-10, BR-F19-04, BR-F19-05, BR-F19-11, BR-F19-12 | `BadgeCatalogApiIntegrationTest#superAdminCreatesBadgeAndListsCatalog` |
| TC-F19.4.1-01b | AC-F19.4.1-01 | US-F19.4.1 | UC-F19.4 | BR-F19-10, BR-F19-04, BR-F19-05, BR-F19-11, BR-F19-12 | `features/gamification/pages/BadgeCatalogPage.test.tsx › TC-F19.4.1-01b: thêm huy hiệu gửi đúng các trường` |
| TC-F19.4.1-02a | AC-F19.4.1-02 | US-F19.4.1 | UC-F19.4 | BR-F19-10, BR-F19-04, BR-F19-05, BR-F19-11, BR-F19-12 | `BadgeCatalogApiIntegrationTest#enforcesThresholdBounds` |
| TC-F19.4.1-02b | AC-F19.4.1-02 | US-F19.4.1 | UC-F19.4 | BR-F19-10, BR-F19-04, BR-F19-05, BR-F19-11, BR-F19-12 | `features/gamification/pages/BadgeCatalogPage.test.tsx › TC-F19.4.1-02b, TC-F19.4.1-08b: chặn mã sai dạng và mốc ngoà` |
| TC-F19.4.1-03a | AC-F19.4.1-03 | US-F19.4.1 | UC-F19.4 | BR-F19-10, BR-F19-04, BR-F19-05, BR-F19-11, BR-F19-12 | `BadgeCatalogApiIntegrationTest#rejectsDuplicateBadgeCode` |
| TC-F19.4.1-03b | AC-F19.4.1-03 | US-F19.4.1 | UC-F19.4 | BR-F19-10, BR-F19-04, BR-F19-05, BR-F19-11, BR-F19-12 | `features/gamification/pages/BadgeCatalogPage.test.tsx › TC-F19.4.1-03b: mã trùng thì form thêm còn nguyên và hiện câ` |
| TC-F19.4.1-04a | AC-F19.4.1-04 | US-F19.4.1 | UC-F19.4 | BR-F19-10, BR-F19-04, BR-F19-05, BR-F19-11, BR-F19-12 | `BadgeCatalogApiIntegrationTest#rejectsDuplicateActiveRuleOnCreateAndActivate` |
| TC-F19.4.1-04b | AC-F19.4.1-04 | US-F19.4.1 | UC-F19.4 | BR-F19-10, BR-F19-04, BR-F19-05, BR-F19-11, BR-F19-12 | `BadgeCatalogApiIntegrationTest#concurrentCreateWithSameActiveRuleAllowsOnlyOne` |
| TC-F19.4.1-04c | AC-F19.4.1-04 | US-F19.4.1 | UC-F19.4 | BR-F19-10, BR-F19-04, BR-F19-05, BR-F19-11, BR-F19-12 | `features/gamification/pages/BadgeCatalogPage.test.tsx › TC-F19.4.1-04c: trùng điều kiện thì form còn nguyên và hiện ` |
| TC-F19.4.1-05a | AC-F19.4.1-05 | US-F19.4.1 | UC-F19.4 | BR-F19-11, BR-F19-04, BR-F19-05, BR-F19-10, BR-F19-12 | `BadgeCatalogApiIntegrationTest#locksRuleWhenEarnedAllowsMetadataUpdate` |
| TC-F19.4.1-05b | AC-F19.4.1-05 | US-F19.4.1 | UC-F19.4 | BR-F19-11, BR-F19-04, BR-F19-05, BR-F19-10, BR-F19-12 | `features/gamification/pages/BadgeCatalogPage.test.tsx › TC-F19.4.1-05b: đã có người đạt thì khóa loại và mốc, vẫn sử` |
| TC-F19.4.1-06a | AC-F19.4.1-06 | US-F19.4.1 | UC-F19.4 | BR-F19-12, BR-F19-04, BR-F19-05, BR-F19-10, BR-F19-11 | `BadgeCatalogApiIntegrationTest#deactivatePreservesEarnedBadgesAndIsIdempotent` |
| TC-F19.4.1-06b | AC-F19.4.1-06 | US-F19.4.1 | UC-F19.4 | BR-F19-12, BR-F19-04, BR-F19-05, BR-F19-10, BR-F19-11 | `features/gamification/pages/BadgeCatalogPage.test.tsx › TC-F19.4.1-06b: ngừng dùng phải xác nhận; rời trang khi đang` |
| TC-F19.4.1-07a | AC-F19.4.1-07 | US-F19.4.1 | UC-F19.4 | BR-F19-12, BR-F19-04, BR-F19-05, BR-F19-10, BR-F19-11 | `BadgeCatalogApiIntegrationTest#enforcesSuperAdminAuthorizationAndNotFound` |
| TC-F19.4.1-08a | AC-F19.4.1-08 | US-F19.4.1 | UC-F19.4 | BR-F19-10, BR-F19-04, BR-F19-05, BR-F19-11, BR-F19-12 | `BadgeCatalogApiIntegrationTest#validatesBadgeRequestFields` |
| TC-F19.4.1-08b | AC-F19.4.1-08 | US-F19.4.1 | UC-F19.4 | BR-F19-10, BR-F19-04, BR-F19-05, BR-F19-11, BR-F19-12 | `features/gamification/pages/BadgeCatalogPage.test.tsx › TC-F19.4.1-02b, TC-F19.4.1-08b: chặn mã sai dạng và mốc ngoà` |

## 6. Kiểm thử chưa mang mã TC

Có 371 kiểm thử chưa mang mã TC. Gồm kiểm thử thuần kỹ thuật (JWT, cấu hình, ràng buộc database; được phép ghi mã `S…` hay `BR-…` thay mã TC) và kiểm thử của chức năng chưa gắn mã.

| File | Số kiểm thử |
| --- | --- |
| `backend/src/test/java/vn/edu/hust/nhom6/gym/common/exception/GlobalExceptionHandlerTest.java` | 9 |
| `backend/src/test/java/vn/edu/hust/nhom6/gym/common/exception/InvalidRequestExceptionTest.java` | 2 |
| `backend/src/test/java/vn/edu/hust/nhom6/gym/common/mail/EmailSenderTest.java` | 4 |
| `backend/src/test/java/vn/edu/hust/nhom6/gym/common/scheduling/SchedulingConfigTest.java` | 4 |
| `backend/src/test/java/vn/edu/hust/nhom6/gym/common/security/CurrentUserTest.java` | 6 |
| `backend/src/test/java/vn/edu/hust/nhom6/gym/common/time/VnTimeTest.java` | 6 |
| `backend/src/test/java/vn/edu/hust/nhom6/gym/common/util/PhoneUtilsTest.java` | 2 |
| `backend/src/test/java/vn/edu/hust/nhom6/gym/DatabaseCleanerTest.java` | 3 |
| `backend/src/test/java/vn/edu/hust/nhom6/gym/DatabaseConstraintsTest.java` | 21 |
| `backend/src/test/java/vn/edu/hust/nhom6/gym/feature/auth/AuthControllerTest.java` | 1 |
| `backend/src/test/java/vn/edu/hust/nhom6/gym/feature/auth/AuthServiceTest.java` | 1 |
| `backend/src/test/java/vn/edu/hust/nhom6/gym/feature/auth/JwtTokenServiceTest.java` | 5 |
| `backend/src/test/java/vn/edu/hust/nhom6/gym/feature/branch/BranchAuthorizationMatrixIntegrationTest.java` | 6 |
| `backend/src/test/java/vn/edu/hust/nhom6/gym/feature/branch/BranchServiceUnitTest.java` | 6 |
| `backend/src/test/java/vn/edu/hust/nhom6/gym/feature/checkin/CheckinRecordedEventIntegrationTest.java` | 4 |
| `backend/src/test/java/vn/edu/hust/nhom6/gym/feature/facility/EquipmentAndMaintenanceUnitTest.java` | 6 |
| `backend/src/test/java/vn/edu/hust/nhom6/gym/feature/facility/FacilityScopeTest.java` | 4 |
| `backend/src/test/java/vn/edu/hust/nhom6/gym/feature/facility/MaintenanceLogTransitionTest.java` | 5 |
| `backend/src/test/java/vn/edu/hust/nhom6/gym/feature/facility/RoomServiceTest.java` | 1 |
| `backend/src/test/java/vn/edu/hust/nhom6/gym/feature/gamification/BadgeMigrationIntegrationTest.java` | 3 |
| `backend/src/test/java/vn/edu/hust/nhom6/gym/feature/gamification/GamificationServiceUnitTest.java` | 7 |
| `backend/src/test/java/vn/edu/hust/nhom6/gym/feature/groupclass/ClassApiIntegrationTest.java` | 2 |
| `backend/src/test/java/vn/edu/hust/nhom6/gym/feature/hr/HrScopeTest.java` | 5 |
| `backend/src/test/java/vn/edu/hust/nhom6/gym/feature/hr/PayrollCalculatorTest.java` | 1 |
| `backend/src/test/java/vn/edu/hust/nhom6/gym/feature/hr/ShiftControllerTest.java` | 2 |
| `backend/src/test/java/vn/edu/hust/nhom6/gym/feature/hr/StaffSalaryControllerTest.java` | 1 |
| `backend/src/test/java/vn/edu/hust/nhom6/gym/feature/invoice/entity/InvoiceDiscountTest.java` | 9 |
| `backend/src/test/java/vn/edu/hust/nhom6/gym/feature/invoice/InvoiceMultipleItemsIntegrationTest.java` | 8 |
| `backend/src/test/java/vn/edu/hust/nhom6/gym/feature/invoice/InvoiceSaleIntegrationTest.java` | 2 |
| `backend/src/test/java/vn/edu/hust/nhom6/gym/feature/member/F1RegistrationIntegrationTest.java` | 1 |
| `backend/src/test/java/vn/edu/hust/nhom6/gym/feature/member/MemberApiIntegrationTest.java` | 2 |
| `backend/src/test/java/vn/edu/hust/nhom6/gym/feature/member/MemberPhoneSupportTest.java` | 6 |
| `backend/src/test/java/vn/edu/hust/nhom6/gym/feature/member/MemberServiceTest.java` | 4 |
| `backend/src/test/java/vn/edu/hust/nhom6/gym/feature/member/StaffBranchIntegrationTest.java` | 1 |
| `backend/src/test/java/vn/edu/hust/nhom6/gym/feature/membership/MembershipListIntegrationTest.java` | 1 |
| `backend/src/test/java/vn/edu/hust/nhom6/gym/feature/packagecatalog/PackageCatalogServiceTest.java` | 1 |
| `backend/src/test/java/vn/edu/hust/nhom6/gym/feature/packagecatalog/PackageMapperTest.java` | 1 |
| `backend/src/test/java/vn/edu/hust/nhom6/gym/feature/packagecatalog/PublicPackageIntegrationTest.java` | 1 |
| `backend/src/test/java/vn/edu/hust/nhom6/gym/feature/promotion/InvoicePromotionApplyIntegrationTest.java` | 1 |
| `backend/src/test/java/vn/edu/hust/nhom6/gym/feature/promotion/PromotionServiceUnitTest.java` | 5 |
| `backend/src/test/java/vn/edu/hust/nhom6/gym/feature/report/ReportRatesTest.java` | 1 |
| `backend/src/test/java/vn/edu/hust/nhom6/gym/feature/sales/StockConcurrencyIntegrationTest.java` | 1 |
| `backend/src/test/java/vn/edu/hust/nhom6/gym/feature/staff/StaffServiceTest.java` | 6 |
| `backend/src/test/java/vn/edu/hust/nhom6/gym/feature/systemconfig/SystemConfigServiceTest.java` | 4 |
| `backend/src/test/java/vn/edu/hust/nhom6/gym/feature/trainer/PtSessionBookingApiIntegrationTest.java` | 1 |
| `backend/src/test/java/vn/edu/hust/nhom6/gym/feature/trainer/PtSessionQueryServiceTest.java` | 6 |
| `backend/src/test/java/vn/edu/hust/nhom6/gym/feature/trainer/TrainerAvailabilityApiIntegrationTest.java` | 1 |
| `backend/src/test/java/vn/edu/hust/nhom6/gym/PerformanceNf1Nf3IntegrationTest.java` | 1 |
| `backend/src/test/java/vn/edu/hust/nhom6/gym/SeedDataMigrationIntegrationTest.java` | 1 |
| `frontend/src/app/router.test.ts` | 3 |
| `frontend/src/auth/AuthProvider.test.tsx` | 6 |
| `frontend/src/auth/cookie-operation-queue.test.ts` | 5 |
| `frontend/src/auth/redirect.test.ts` | 11 |
| `frontend/src/auth/session-coordination.test.ts` | 6 |
| `frontend/src/auth/session-store.test.ts` | 4 |
| `frontend/src/features/auth/api/auth-api.test.ts` | 7 |
| `frontend/src/features/auth/api/validation.test.ts` | 1 |
| `frontend/src/features/auth/pages/ChangePasswordPage.test.tsx` | 1 |
| `frontend/src/features/auth/pages/ForgotPasswordPage.test.tsx` | 1 |
| `frontend/src/features/auth/pages/LoginPage.test.tsx` | 5 |
| `frontend/src/features/auth/pages/RegisterPage.test.tsx` | 1 |
| `frontend/src/features/auth/pages/ResetPasswordPage.test.tsx` | 2 |
| `frontend/src/features/checkins/api/checkins.test.ts` | 1 |
| `frontend/src/features/checkins/pages/CheckinPage.test.tsx` | 1 |
| `frontend/src/features/classes/class-actions.test.ts` | 7 |
| `frontend/src/features/classes/pages/ReceptionClassBookingPage.test.tsx` | 1 |
| `frontend/src/features/classes/session-change.test.ts` | 6 |
| `frontend/src/features/classes/TrainerAttendancePage.test.tsx` | 2 |
| `frontend/src/features/dashboard/api/dashboard.test.ts` | 1 |
| `frontend/src/features/gamification/api/gamification-api.test.ts` | 2 |
| `frontend/src/features/gamification/pages/AchievementsPage.test.tsx` | 3 |
| `frontend/src/features/gamification/pages/BadgeCatalogPage.test.tsx` | 1 |
| `frontend/src/features/hr/api/hr-api.test.ts` | 4 |
| `frontend/src/features/hr/pages/MyShiftsPage.test.tsx` | 1 |
| `frontend/src/features/hr/pages/PayrollPage.test.tsx` | 8 |
| `frontend/src/features/hr/pages/ShiftsPage.test.tsx` | 2 |
| `frontend/src/features/invoices/api/invoices.test.ts` | 1 |
| `frontend/src/features/invoices/pages/InvoiceDetailPage.test.tsx` | 5 |
| `frontend/src/features/invoices/pages/InvoicesPage.test.tsx` | 1 |
| `frontend/src/features/invoices/pages/MemberInvoicePdfPage.test.tsx` | 2 |
| `frontend/src/features/members/api/members.test.ts` | 7 |
| `frontend/src/features/members/components/MemberAvatar.test.tsx` | 2 |
| `frontend/src/features/members/components/MemberFormModal.test.tsx` | 3 |
| `frontend/src/features/members/pages/MembersPage.test.tsx` | 4 |
| `frontend/src/features/packages/api/packages.test.ts` | 2 |
| `frontend/src/features/packages/pages/SellPackagePage.test.tsx` | 3 |
| `frontend/src/features/reports/api/reports-api.test.ts` | 1 |
| `frontend/src/features/sales/api/sales-api.test.ts` | 4 |
| `frontend/src/features/sales/pages/PosPage.test.tsx` | 1 |
| `frontend/src/features/trainer/member-pt-actions.test.ts` | 9 |
| `frontend/src/features/trainer/pages/MemberPtPage.test.tsx` | 2 |
| `frontend/src/features/trainer/trainer-actions.test.ts` | 8 |
| `frontend/src/layouts/member-menu.test.ts` | 2 |
| `frontend/src/layouts/staff-menu.test.ts` | 5 |
| `frontend/src/layouts/StaffLayout.test.tsx` | 1 |
| `frontend/src/layouts/UserMenu.test.tsx` | 3 |
| `frontend/src/pages/home/RoleHomePage.test.tsx` | 3 |
| `frontend/src/routes/ProtectedRoute.test.tsx` | 2 |
| `frontend/src/routes/route-access.test.ts` | 9 |
| `frontend/src/services/http.test.ts` | 12 |
| `frontend/src/services/time-text.test.ts` | 2 |
| `frontend/src/services/use-remote-query.test.ts` | 2 |
