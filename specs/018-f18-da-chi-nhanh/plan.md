# Implementation Plan: F18 – Đa chi nhánh

**Branch**: `018-f18-da-chi-nhanh` (nhánh thật khi code: `feature/F18-chi-nhanh` cho S3-30, `feature/F18-goi-toan-chuoi` cho S3-25, `feature/F18-bao-cao-toan-chuoi` cho S3-28, `feature/F18-giao-dien` cho S3-42) | **Date**: 2026-12-02 | **Spec**: [spec.md](spec.md)

## Summary

F18 có bốn PR theo bốn người, cộng hai issue cho người giữ mã:

1. **S3-30 (Trọng Việt):** API quản lý chi nhánh (7 API mới trong `feature/branch`), hàm dùng chung `BranchAccessService.canServeVisitingMember`. Không sửa `BranchLookupService` có sẵn.
2. **S3-25 (Hùng Lân):** chủ chuỗi tạo, sửa, ngừng bán gói toàn chuỗi trong `packagecatalog`; kiểm thử chứng minh luồng bán, gia hạn, dùng gói toàn chuỗi (mã đã đúng, research R7).
3. **S3-28 (Minh Quân):** `ReportScopeResolver` của F16 cho chủ chuỗi bỏ trống `branchId` = toàn chuỗi.
4. **S3-42 (Anh Tú):** màn M-18a `/branches`, ô chọn M-18b, hook `useSelectedBranch`.
5. **Issue F4 (Minh Quân, phần F2 của Đức Việt)** và **issue F8 (Gia Bảo):** phục vụ hội viên chi nhánh khác có gói toàn chuỗi (research R5).

Không có migration mới. Phân quyền trên mọi API không viết lại; S3-55 kiểm theo danh sách trong `tasks.md`.

## Technical Context

**Language/Version**: Java 21 (Spring Boot 3), TypeScript (React, Vite)
**Primary Dependencies**: Spring Data JPA, Bean Validation, springdoc; giao diện dùng `services/http.ts`, `auth/` có sẵn
**Storage**: PostgreSQL; Flyway, `ddl-auto = validate`; bảng có sẵn từ V2_01, V3_04, V3_05
**Testing**: JUnit 5 + Testcontainers (`./mvnw -B verify`, cần `JAVA_TOOL_OPTIONS=-Duser.timezone=Asia/Ho_Chi_Minh`); Vitest cho giao diện; Postman collection riêng `postman/f18-da-chi-nhanh.postman_collection.json`
**Target Platform**: máy chủ staging của nhóm; trình duyệt Chrome, Edge, Firefox, rộng từ 360px
**Project Type**: ứng dụng web (backend + frontend)
**Performance Goals**: NF1 – mỗi API dưới 2 giây với 10.000 hội viên
**Constraints**: S3 phân quyền backend; NF6 chống thao tác trùng (khóa dòng `branches`); không đổi chữ ký hàm dùng chung có sẵn; code freeze 23:59 08/12
**Scale/Scope**: 7 API mới, đổi quyền 4 API F3, đổi phạm vi 4 API F4/F2, 3 API F8, 5 API F16; 1 trang, 1 ô chọn, 1 hook; 50 AC

## Constitution Check

*Kiểm trước Phase 0, kiểm lại sau Phase 1.*

| Nguyên tắc | Kết quả | Ghi chú |
| --- | --- | --- |
| I. `specs/` là bản chuẩn | Đạt | `spec.md` + `data-model.md` (mục F) + `contracts/api.md` (mục G); chưa tạo file SRS F18 |
| II. Không thêm ngoài phạm vi | Đạt | Không chuyển nhân viên, không đổi chi nhánh gốc, không gộp API chi nhánh (mục 1 spec) |
| III. Truy vết được | Đạt | 50 AC có mã; quickstart trỏ AC |
| IV. Bảo mật và tiền | Đạt | Mọi API mới kiểm vai trò; hội viên chi nhánh khác chỉ mở đúng 4 thao tác (BR-F18-07); không có tiền mới |
| V. Dữ liệu | Đạt | Không xóa chi nhánh (`INACTIVE`); không migration mới (R1) |
| VI. Ngôn ngữ | Đạt | Thông báo lỗi tiếng Việt trong spec và contracts |

Không có vi phạm cần biện minh. Kiểm lại sau Phase 1: vẫn đạt.

## Project Structure

### Documentation (this feature)

```text
specs/018-f18-da-chi-nhanh/
├── spec.md              # nghiệp vụ (mục 1–3, A–E, H)
├── plan.md              # file này
├── research.md          # R1–R12
├── data-model.md        # mục F
├── contracts/api.md     # mục G
├── quickstart.md        # kịch bản chạy thử, khung Postman
├── checklists/          # requirements.md (specify) + nghiep-vu.md (bước checklist)
└── tasks.md             # bước tasks; có "Đầu vào S3-55"
```

### Source Code (repository root)

```text
backend/src/main/java/vn/edu/hust/nhom6/gym/feature/
├── branch/                                  # Trọng Việt (S3-30)
│   ├── controller/BranchController.java     # MỚI – 7 API
│   ├── dto/ (BranchDto, BranchRequest, BranchOpenItemsDto)   # MỚI
│   ├── entity/ (Branch, BranchStatus)       # MỚI
│   ├── repository/BranchRepository.java     # MỚI – JPA, findForUpdate
│   ├── repository/BranchOpenItemsRepository.java  # MỚI – đếm chỉ đọc (R4)
│   ├── repository/BranchLookupRepository.java     # GIỮ NGUYÊN
│   ├── service/BranchService.java           # MỚI – thêm, sửa, ngừng, mở lại, nhật ký
│   ├── service/BranchAccessService.java     # MỚI – canServeVisitingMember (R5)
│   └── service/BranchLookupService.java     # GIỮ NGUYÊN
├── packagecatalog/                          # Hùng Lân (S3-25): PackageController, PackageCatalogService, CreatePackageRequest
├── checkin/service/CheckinService.java      # Minh Quân (issue F4)
├── member/service/MemberService.java        # Đức Việt (issue F4, phần ảnh đại diện)
├── groupclass/service/ClassBookingService.java  # Gia Bảo (issue F8)
└── report/service/ReportScopeResolver.java  # Minh Quân (S3-28)

backend/src/test/java/.../feature/branch/    # kiểm thử TC-F18.x.x-nn
postman/f18-da-chi-nhanh.postman_collection.json

frontend/src/
├── features/branches/                       # Anh Tú (S3-42)
│   ├── api/branches-api.ts
│   ├── components/ (BranchFormModal, DeactivateBranchDialog)
│   ├── pages/BranchesPage.tsx               # trang tạm có sẵn từ N1
│   └── types/branch.ts
├── layouts/BranchProvider.tsx               # MỚI – context chi nhánh đang chọn
├── layouts/BranchSwitcher.tsx               # trang tạm từ N1 – M-18b
├── hooks/useSelectedBranch.ts               # MỚI – hook dùng chung
└── components/RequireSingleBranch.tsx       # MỚI – lời nhắc khi đang chọn "Toàn chuỗi"
```

**Structure Decision**: mọi lớp mới của S3-30 nằm trong `feature/branch` theo ADR 0007. Mỗi chỗ sửa ngoài gói do đúng người giữ mã làm (kế hoạch Sprint 3 mục 2.2, mục 7).

## Phụ thuộc và thứ tự

1. **Họp 04/12** quyết làm hay cắt F18. Cắt thì dừng mọi việc dưới đây; đặc tả giữ nguyên.
2. N3 (S3-12, `AuditLogService`) gộp trước S3-30 và S3-25 (BR-F18-13).
3. **S3-30 gộp 06/12.** S3-25, S3-28, S3-42 và hai issue người giữ mã đều chờ: S3-42 cần `GET /branches`; issue F4, F8 cần `BranchAccessService`.
4. 07–08/12: S3-25, S3-42, issue F4, issue F8 song song; S3-28 ngày 08/12 (sau F16 S3-26, S3-27).
5. 09–10/12: S3-55 kiểm phân quyền mọi API.

## Rủi ro

| Rủi ro | Cách giảm |
| --- | --- |
| S3-30 trễ 06/12 kéo bốn việc khác | `BranchAccessService` làm và gộp trước trong cùng PR, phần CRUD sau; nếu trễ trưa 07/12 thì cắt F18 theo thứ tự cắt |
| Mở phục vụ chéo làm lộ hồ sơ sang chi nhánh khác | Một hàm duy nhất `canServeVisitingMember`; chỉ 4 chỗ gọi (R5); AC-F18.7.2-04 và S3-55 kiểm các API còn lại vẫn `404` |
| Ngừng chi nhánh làm hội viên kẹt gói | Hộp xác nhận hiện số gói (BR-F18-02); chủ chuỗi mở lại được bất cứ lúc nào |
| Truy vấn toàn chuỗi chậm | Dùng chỉ mục `(branch_id, created_at)` sẵn có của `invoices`; đo trong NF1 (Đức Việt, 09–11/12) |

## Complexity Tracking

Không có vi phạm hiến pháp.
