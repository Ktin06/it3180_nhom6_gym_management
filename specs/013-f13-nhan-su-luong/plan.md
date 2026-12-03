# Implementation Plan: F13 – Nhân sự và lương

**Branch**: `013-f13-nhan-su-luong` (nhánh thật khi code: `feature/F13-ca-lam-cham-cong`, `feature/F13-bang-luong`) | **Date**: 2026-12-02 | **Spec**: [spec.md](spec.md)

## Summary

Thêm gói chức năng `hr` (backend) và `hr` (frontend) cho ba màn M-13a `/nhan-su/ca-lam`, M-13b `/nhan-su/luong`, M-13c `/ca-cua-toi`. Ba bảng của F13 (`shifts`, `attendances`, `payrolls`) có entity JPA riêng; `staff`, `pt_sessions` chỉ đọc bằng SQL native trong `feature/hr`, trừ hai cột lương của `staff` được sửa. Một migration thêm `shifts.deleted_at` (xóa mềm ca). Nhật ký sửa lương, bỏ ca qua `AuditLogService` (N3). Lương = lương cứng + tổng hoa hồng đã chốt (theo ngày tập) − khấu trừ ca vắng.

## Technical Context

**Language/Version**: Java 21 (Spring Boot), TypeScript (React, Vite, Ant Design)
**Primary Dependencies**: Spring Data JPA, `EntityManager` (SQL native), Bean Validation, Spring Security (`@PreAuthorize`), springdoc; `AuditLogService` (N3); `StaffService.requireBranchId`, `requireActiveStaff`, `BranchLookupService`, `VnTime` có sẵn; giao diện dùng `services/http.ts`
**Storage**: PostgreSQL; ghi `shifts`, `attendances`, `payrolls`, hai cột `staff`; một migration `V9_xx` (R1)
**Testing**: JUnit 5 + Testcontainers (`./mvnw -B verify`, cần `JAVA_TOOL_OPTIONS=-Duser.timezone=Asia/Ho_Chi_Minh`); kiểm thử đơn vị `PayrollCalculator` không cần DB; Vitest; Postman `postman/f13-nhan-su-luong.postman_collection.json`
**Target Platform**: máy chủ staging; Chrome, Edge, Firefox, rộng từ 360px
**Project Type**: ứng dụng web (backend + frontend)
**Performance Goals**: NF1 – mỗi API xem dưới 2 giây (R13)
**Constraints**: S3 phân quyền và chi nhánh ở backend; S7 tiền tính ở server; tiền số nguyên (R5); ngày Việt Nam qua `VnTime` (R4); NF6 khóa dòng cha (R7); không thêm hàm vào mã của Nguyễn Trọng Việt (R2)
**Scale/Scope**: 12 API, 3 trang, 61 AC

## Constitution Check

*Kiểm trước Phase 0, kiểm lại sau Phase 1.*

| Nguyên tắc | Kết quả | Ghi chú |
| --- | --- | --- |
| I. `specs/` là bản chuẩn | Đạt | `spec.md` + `data-model.md` (mục F) + `contracts/api.md` (mục G); không tạo file SRS trước 08/12 |
| II. Không thêm ngoài phạm vi | Đạt | Không thêm nhân viên, không vân tay, không thuế, không lương theo giờ; nhân viên không tự vào ca |
| III. Truy vết được | Đạt | 61 AC có mã; quickstart trỏ AC |
| IV. Bảo mật và tiền | Đạt | Mọi API kiểm vai trò, chi nhánh; quản lý không tự sửa lương (BR-F13-10); tiền số nguyên tính ở server; không có tham số `*` |
| V. Dữ liệu | Đạt | Bỏ ca là xóa mềm (`deleted_at`, migration `V9_xx` mới, không sửa `V7_02`); trạng thái `varchar` + CHECK có sẵn |
| VI. Ngôn ngữ | Đạt | Thông báo lỗi tiếng Việt trong spec và contract |

Không có vi phạm cần biện minh.

## Project Structure

### Documentation (this feature)

```text
specs/013-f13-nhan-su-luong/
├── spec.md              # nghiệp vụ (mục 1–3, A–E, H)
├── plan.md              # file này
├── research.md          # R1–R13
├── data-model.md        # mục F
├── contracts/api.md     # mục G
├── quickstart.md        # kịch bản chạy thử
├── checklists/          # requirements.md (specify) + nghiep-vu.md (bước checklist)
└── tasks.md             # bước tasks
```

### Source Code (repository root)

```text
backend/src/main/resources/db/migration/V9_xx__shifts_deleted_at.sql   # MỚI (R1)

backend/src/main/java/vn/edu/hust/nhom6/gym/feature/hr/                # MỚI – Đức Việt
├── controller/ShiftController.java          # API 1–5 (QL; CC chỉ GET)
├── controller/MyShiftController.java        # API 6 (LT, HLV, QL)
├── controller/StaffSalaryController.java    # API 7–8 (QL, CC)
├── controller/PayrollController.java        # API 9–12 (QL; CC chỉ GET)
├── dto/ (ShiftRequest, ShiftDto, AttendanceRequest, AttendanceDto, ShiftListDto,
│        StaffSalaryRequest, StaffSalaryDto, StaffListDto, PayrollMonthRequest, PayrollRowDto, PayrollSheetDto)
├── entity/ (Shift, Attendance, Payroll, AttendanceStatus, PayrollStatus)
├── repository/ (ShiftRepository, AttendanceRepository, PayrollRepository,
│               HrStaffRepository, HrPtSessionRepository, HrPayrollLockRepository)   # 3 cái sau: SQL native (R2, R7)
└── service/ (HrScope, ShiftService, AttendanceService, StaffSalaryService, PayrollCalculator, PayrollService)

backend/src/test/java/vn/edu/hust/nhom6/gym/feature/hr/          # kiểm thử mang mã TC-F13.x.x-nn
postman/f13-nhan-su-luong.postman_collection.json

frontend/src/features/hr/
├── api/hr-api.ts
├── components/ (WeekNavigator, ShiftWeekTable, ShiftFormModal, AttendanceModal, StaffSalaryTable,
│               SalaryFormModal, PayrollTable)
├── pages/ShiftsPage.tsx                     # M-13a, hai tab
├── pages/PayrollPage.tsx                    # M-13b
├── pages/MyShiftsPage.tsx                   # M-13c
└── types/hr.ts
```

**Structure Decision**: gói chức năng mới `hr` theo ADR 0007 và kế hoạch Sprint 3 mục 8 (đường dẫn `hr/pages/…`). Ngoài gói chỉ thêm migration, sửa ERD, thiết kế dữ liệu, Postman. Route và menu do N1 (S3-10) tạo; F13 thay trang tạm.

## Phụ thuộc và thứ tự

1. **N3 (S3-12, chính Đức Việt) gộp trước 05/12:** `AuditLogService`. Trễ thì làm ca, chấm công trước, sửa lương và bỏ ca sau.
2. **N1 (S3-10, Nguyễn Anh Tú):** route ba màn; **cần thêm `SUPER_ADMIN` vào `/nhan-su/ca-lam`** (kế hoạch mục 8 ghi chỉ QL) để chủ chuỗi sửa lương quản lý.
3. **S3-29 (05–06/12):** migration (giữ số ở #110) → ca (API 1–4) → chấm công (API 5) → ca của tôi (API 6) → nhân viên, sửa lương (API 7–8) → giao diện M-13a, M-13c.
4. **S3-31 (07–08/12):** `PayrollCalculator` → API 9–12 → M-13b. Cần S3-29 gộp và dữ liệu mẫu N4.
5. **F9 lỗi G1:** không chặn F13; chỉ làm hoa hồng gói chuyển nhượng ra 0 tới khi F9 sửa.

## Rủi ro

| Rủi ro | Cách giảm |
| --- | --- |
| S3-31 chỉ hai ngày, sát code freeze 08/12; F13 đứng thứ ba trong thứ tự cắt | Công thức tách thành hàm thuần `PayrollCalculator` kiểm thử trước; chốt và trả dùng chung khóa, chung truy vấn |
| Lệch ngày ở mốc nửa đêm giờ Việt Nam | Ghép ngày + giờ bằng `VnTime.at` (R4); AC-F13.5.1-02, AC-F13.5.1-06 kiểm hai phía mốc |
| Hoa hồng lệch với F16 | Cùng mốc `start_at`; quickstart bước 14 so hai nơi |
| Trùng số migration với người khác | Giữ số ở #110 trước khi tạo file |
| Hoa hồng thiếu do lỗi G1 | Không sửa ở F13 (R12); task nhắc kiểm issue F9 |
| Chủ chuỗi không vào được M-13a vì N1 chỉ cho QL | Task nhắc Anh Tú (hoặc Đức Việt tự thêm vai trò vào route trong PR S3-29) |

## Complexity Tracking

Không có vi phạm hiến pháp.
