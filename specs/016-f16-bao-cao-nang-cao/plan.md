# Implementation Plan: F16 – Báo cáo nâng cao

**Branch**: `016-f16-bao-cao-nang-cao` (nhánh thật khi code: `feature/F16-bao-cao-api`, `feature/F16-bao-cao-giao-dien`) | **Date**: 2026-12-02 | **Spec**: [spec.md](spec.md)

## Summary

Thêm gói chức năng `report` (backend) và `reports` (frontend) cho màn M-16 `/bao-cao`. Bốn API xem chỉ đọc (theo gói, theo huấn luyện viên, theo lớp, tỷ lệ gia hạn) dùng truy vấn native trong gói `feature/report`; một API xuất file dùng lại đúng dữ liệu đó, ghi ra Excel (Apache POI, qua N4) hoặc PDF (OpenPDF có sẵn). Không có migration mới, không sửa mã của chức năng khác.

## Technical Context

**Language/Version**: Java 21 (Spring Boot), TypeScript (React, Vite)
**Primary Dependencies**: Spring Data JPA (`EntityManager`, SQL native), Bean Validation, springdoc; OpenPDF 2.2.4 (có sẵn); Apache POI `poi-ooxml` (thêm qua N4, S3-13); giao diện dùng `services/http.ts`
**Storage**: PostgreSQL; chỉ đọc; không migration (R1)
**Testing**: JUnit 5 + Testcontainers (`./mvnw -B verify`, cần `JAVA_TOOL_OPTIONS=-Duser.timezone=Asia/Ho_Chi_Minh`); Vitest; Postman collection riêng `postman/f16-bao-cao-nang-cao.postman_collection.json`
**Target Platform**: máy chủ staging của nhóm; trình duyệt Chrome, Edge, Firefox, rộng từ 360px
**Project Type**: ứng dụng web (backend + frontend)
**Performance Goals**: NF1 – mỗi API xem dưới 2 giây với kỳ 31 ngày (R12)
**Constraints**: S3 phân quyền và chi nhánh ở backend; ngày nghiệp vụ theo `Asia/Ho_Chi_Minh` (`VnTime`, R3); tiền số nguyên (R4); không thêm hàm vào repository của người khác (kế hoạch Sprint 3 mục 7)
**Scale/Scope**: 5 API mới, 1 trang 4 tab, 40 AC

## Constitution Check

*Kiểm trước Phase 0, kiểm lại sau Phase 1.*

| Nguyên tắc | Kết quả | Ghi chú |
| --- | --- | --- |
| I. `specs/` là bản chuẩn | Đạt | `spec.md` + `data-model.md` (mục F) + `contracts/api.md` (mục G); không tạo file SRS trước 08/12 |
| II. Không thêm ngoài phạm vi | Đạt | Không báo cáo sản phẩm chi tiết, không toàn chuỗi (F18), không dự báo |
| III. Truy vết được | Đạt | 40 AC có mã; quickstart trỏ AC |
| IV. Bảo mật và tiền | Đạt | Mọi API kiểm vai trò, chi nhánh; tiền số nguyên; ngày Việt Nam; hai hằng số không có dấu `*` (R1) |
| V. Dữ liệu | Đạt | Chỉ đọc, không migration |
| VI. Ngôn ngữ | Đạt | Thông báo lỗi tiếng Việt; PDF nhúng font tiếng Việt |

Không có vi phạm cần biện minh.

## Project Structure

### Documentation (this feature)

```text
specs/016-f16-bao-cao-nang-cao/
├── spec.md              # nghiệp vụ (mục 1–3, A–E, H)
├── plan.md              # file này
├── research.md          # R1–R12
├── data-model.md        # mục F
├── contracts/api.md     # mục G
├── quickstart.md        # kịch bản chạy thử, khung Postman
├── checklists/          # requirements.md (specify) + nghiep-vu.md (bước checklist)
└── tasks.md             # bước tasks
```

### Source Code (repository root)

```text
backend/src/main/java/vn/edu/hust/nhom6/gym/feature/report/      # MỚI – Minh Quân
├── controller/ReportController.java          # 5 API, @PreAuthorize BRANCH_MANAGER, SUPER_ADMIN
├── dto/ (ReportPeriodRequest, ReportBranchDto, PackageReportDto, PackageReportRow, RevenueTotals,
│        TrainerReportDto, TrainerReportRow, ClassReportDto, ClassReportRow,
│        RetentionReportDto, RetentionRow, ReportType, ExportFormat)
├── repository/ReportQueryRepository.java     # SQL native chỉ đọc (R2)
├── service/ReportScopeResolver.java          # kỳ + chi nhánh (BR-F16-01, 02; R3, R6)
├── service/ReportService.java                # 4 báo cáo, tính tỷ lệ (R5)
└── export/ (ReportTable, ReportTableFactory, ReportExcelWriter, ReportPdfWriter, ReportExportService)

backend/src/test/java/vn/edu/hust/nhom6/gym/feature/report/      # kiểm thử mang mã TC-F16.x.x-nn
postman/f16-bao-cao-nang-cao.postman_collection.json

frontend/src/features/reports/
├── api/reports-api.ts                        # 4 hàm xem + hàm tải file (R8)
├── components/ (ReportFilter, PackageRevenueChart, PackageReportTable, TrainerReportTable, ClassReportTable,
│               RetentionReportTable, ExportButtons)
├── pages/ReportsPage.tsx                     # thay trang tạm của N1
└── types/reports.ts
```

**Structure Decision**: gói chức năng mới `report` theo ADR 0007. Không sửa file ngoài gói; `pom.xml` do Phú Trọng thêm POI trong N4.

## Phụ thuộc và thứ tự

1. **S3-26 (API, 03–04/12):** chỉ cần dữ liệu mẫu N4 để chạy thử tay; kiểm thử tự tạo dữ liệu nên không chờ. Làm theo thứ tự: phạm vi chung → theo gói → huấn luyện viên → lớp → giữ chân.
2. **N4 (S3-13) gộp 03/12:** có POI trong `pom.xml`. Phần xuất Excel nằm ở S3-27 (05/12), nên N4 trễ một ngày vẫn kịp.
3. **N1 (S3-10) gộp 02/12:** có route `/bao-cao` và trang tạm.
4. **S3-27 (giao diện + xuất file, 05/12):** cần S3-26 gộp.
5. **S3-28 (F18, 08/12):** thêm toàn chuỗi trên `ReportScopeResolver`; cần S3-30.

## Rủi ro

| Rủi ro | Cách giảm |
| --- | --- |
| Lệch ngày ở mốc nửa đêm giờ Việt Nam | Khoảng nửa mở từ `VnTime` (R3); AC-F16.1.1-03, AC-F16.2.1-06 kiểm hai phía mốc |
| Excel và PDF khác số với màn hình | Một mô hình `ReportTable` dùng chung, tạo từ đúng DTO của API xem (R7); kiểm thử so số trong file với DTO |
| S3-27 chỉ có một ngày (05/12) cho giao diện và hai định dạng file | Phần xuất file ở backend có thể làm cuối S3-26 nếu xong sớm; giao diện chỉ có một biểu đồ cột vẽ bằng CSS như F6 (BR-F16-12), không thêm thư viện |
| Hoa hồng thiếu do lỗi G1 | Không sửa ở F16 (R11); task nhắc kiểm issue F9 đã đăng |
| Tổng tiền tràn `int` | `long` cho tổng (R4) |

## Complexity Tracking

Không có vi phạm hiến pháp.
