# Implementation Plan: F11 – Thiết bị

**Branch**: `011-f11-thiet-bi` (nhánh thật khi code: `feature/F11-api-phong`, `feature/F11-thiet-bi`, `feature/F11-giao-dien-thiet-bi`) | **Date**: 2026-12-02 | **Spec**: [spec.md](spec.md)

## Summary

Thêm gói `facility` (backend, Phạm Gia Bảo, S3-32) và `equipment` (frontend, Nguyễn Anh Tú, S3-38) cho màn M-11 `/thiet-bi`. Gồm API danh sách phòng (gộp trước 03/12 cho S3-45), danh sách thiết bị, thêm, sửa, thanh lý, báo hỏng, tạo lịch bảo trì, hẹn ngày, bắt đầu, hoàn tất, xem lịch và lịch sử. Không có migration mới; không sửa mã của người khác.

## Technical Context

**Language/Version**: Java 21 (Spring Boot 3), TypeScript (React, Vite)
**Primary Dependencies**: Spring Data JPA, Bean Validation, springdoc; phía giao diện dùng `services/http.ts` có sẵn
**Storage**: PostgreSQL; Flyway, `ddl-auto = validate`; bảng có sẵn từ V2_02, V2_03, V2_04
**Testing**: JUnit 5 + Testcontainers (`./mvnw -B verify`, cần `JAVA_TOOL_OPTIONS=-Duser.timezone=Asia/Ho_Chi_Minh`); Vitest cho giao diện; Postman collection riêng
**Target Platform**: máy chủ staging của nhóm; trình duyệt Chrome, Edge, Firefox, rộng từ 360px
**Project Type**: ứng dụng web (backend + frontend)
**Performance Goals**: NF1 – mỗi API dưới 2 giây; dữ liệu vài chục thiết bị mỗi chi nhánh
**Constraints**: S3 phân quyền và chi nhánh ở backend; NF6 khóa dòng thiết bị (R2); ngày nghiệp vụ theo `Asia/Ho_Chi_Minh` (`VnTime`); tiền `integer` VND
**Scale/Scope**: 12 API mới, 1 trang, 46 AC

## Constitution Check

*Kiểm trước Phase 0, kiểm lại sau Phase 1.*

| Nguyên tắc | Kết quả | Ghi chú |
| --- | --- | --- |
| I. Đặc tả là file SRS của nhóm | Đạt | `spec.md` + `data-model.md` (mục F) + `contracts/api.md` (mục G) ghép thành `docs/requirements/srs/dac-ta-use-case-f11-thiet-bi.md` |
| II. Không thêm ngoài phạm vi | Đạt | Không quản lý phòng, không bảo trì tự lặp, không thông báo, không IoT (chốt 02/12) |
| III. Truy vết được | Đạt | 46 AC có mã; quickstart trỏ AC |
| IV. Bảo mật và tiền | Đạt | Mọi API `@PreAuthorize` + kiểm chi nhánh ở service; chi phí `integer ≥ 0`; ngày theo giờ Việt Nam |
| V. Dữ liệu | Đạt | Không xóa cứng (thanh lý = `RETIRED`); không migration mới (R1); trạng thái `varchar` + `CHECK` có sẵn |
| VI. Ngôn ngữ | Đạt | Thông báo lỗi tiếng Việt trong spec |

Không có vi phạm cần biện minh. Kiểm lại sau Phase 1: vẫn đạt (data-model không thêm bảng, cột; contract không có trường tiền do client quyết ngoài chi phí sửa chữa — chi phí là số người dùng ghi lại, không phải giá bán, nên S7 không áp).

## Project Structure

### Documentation (this feature)

```text
specs/011-f11-thiet-bi/
├── spec.md              # nghiệp vụ (mục 1–3, A–E, H)
├── plan.md              # file này
├── research.md          # R1–R11
├── data-model.md        # mục F
├── contracts/api.md     # mục G
├── quickstart.md        # kịch bản chạy thử, khung Postman
├── checklists/          # requirements.md (specify) + nghiep-vu.md (bước checklist)
└── tasks.md             # bước tasks
```

### Source Code (repository root)

```text
backend/src/main/java/vn/edu/hust/nhom6/gym/feature/facility/      # MỚI – Gia Bảo
├── controller/ (RoomController, EquipmentController, MaintenanceLogController)
├── dto/ (RoomDto, EquipmentDto, EquipmentRequest, OpenLogDto, BreakdownRequest, PlanMaintenanceRequest,
│         MaintenanceLogDto, ScheduleRequest, CompleteRequest)
├── entity/ (Equipment, EquipmentStatus, MaintenanceLog, MaintenanceStatus)
├── repository/ (RoomQueryRepository – chỉ đọc, EquipmentRepository, MaintenanceLogRepository,
│                EquipmentQueryRepository – truy vấn danh sách, lịch, lịch sử)
└── service/ (RoomService, EquipmentService, MaintenanceService, FacilityScope – xác định chi nhánh người gọi)

backend/src/test/java/.../feature/facility/        # kiểm thử mang mã TC-F11.x.x-nn
postman/f11-thiet-bi.postman_collection.json

frontend/src/features/equipment/                    # Anh Tú
├── api/equipment-api.ts
├── components/ (EquipmentTable, EquipmentForm, BreakdownDialog, MaintenanceSchedule,
│                MaintenanceHistoryDrawer, MaintenanceActionDialog)
├── pages/EquipmentPage.tsx                         # trang tạm có sẵn từ N1
└── types/equipment.ts
```

**Structure Decision**: gói mới `facility` theo ADR 0007 (R3). Chỉ **gọi** `StaffService.requireActiveStaff`, `BranchLookupService.isActive`, `VnTime`, `AuditLogService` (N3); không sửa file của người khác. Không đụng `ClassRepository.room()` của F8.

## Phụ thuộc và thứ tự

1. **PR 1 – API phòng (S3-32a, 02–03/12):** `GET /api/v1/rooms` + kiểm thử. Gộp trước 03/12 để S3-45 (F8, M-04) dùng từ 04/12.
2. **PR 2 – API thiết bị (S3-32b, 02–03/12):** mọi API còn lại. Thanh lý cần N3 (S3-12); N3 trễ thì làm thanh lý sau cùng.
3. **PR 3 – Giao diện (S3-38, 03–04/12):** cần N1 (S3-10) có route `/thiet-bi`; cần PR 2 gộp, hoặc làm trước với dữ liệu giả theo `contracts/api.md`.
4. Dữ liệu mẫu (S3-13, Phú Trọng): thiết bị, phiếu bảo trì — yêu cầu ghi ở spec mục 6 giả định 6.

## Rủi ro

| Rủi ro | Cách giảm |
| --- | --- |
| Hai người báo hỏng cùng lúc tạo hai phiếu mở | Khóa dòng thiết bị (R2); kiểm thử AC-F11.3.1-03 chạy hai luồng song song |
| Sai biên "ngày báo hỏng" do `created_at` là UTC | Đổi bằng `VnTime.toVnDate` (R8); AC-F11.4.1-06 có ca báo lúc sáng sớm giờ Việt Nam |
| API phòng trễ làm kẹt S3-45 | Tách PR 1 riêng, nhỏ, gộp trước |
| Route M-11 thiếu vai trò HLV | Bảng màn hình đã ghi QL, LT, HLV; Anh Tú chỉ bỏ chữ "chờ SRS" |

## Complexity Tracking

Không có vi phạm hiến pháp.
