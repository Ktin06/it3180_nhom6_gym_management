# Implementation Plan: F17 – Nhật ký hoạt động

**Branch**: `017-f17-nhat-ky-hoat-dong` (nhánh thật khi code: `feature/N3-audit-log-service` cho S3-12, `feature/F17-nhat-ky-hoat-dong` cho S3-20) | **Date**: 2026-12-02 | **Spec**: [spec.md](spec.md)

## Summary

Thêm gói chức năng `auditlog` (backend) và `audit-logs` (frontend, màn M-17 `/nhat-ky`). Hai phần, hai PR:

1. **N3 (S3-12):** `AuditLogService.record(...)` ghi `audit_logs` trong cùng giao dịch; tự lấy người thao tác, IP; lọc khóa nhạy cảm; bỏ qua khi không đổi gì. Gộp sớm vì F11–F15, F18 cần.
2. **S3-20:** ba API chỉ đọc (danh sách, chi tiết, người thao tác) và màn M-17.

Ngoài ra là việc của người giữ mã: chuyển nơi ghi nhật ký hoàn tiền (`RefundAuditRepository`) sang `AuditLogService` (BR-F17-09; ba nơi ghi cũ của F8, F9 giữ nguyên, chốt lại 02/12), và bổ sung ghi nhật ký cho sửa gói, ngừng bán gói, hủy hóa đơn chờ (BR-F17-04 b). Không có migration mới.

## Technical Context

**Language/Version**: Java 21 (Spring Boot 4.1, Hibernate 7, Jackson 3), TypeScript (React, Vite)
**Primary Dependencies**: Spring Data JPA, Bean Validation, Spring Security, springdoc; giao diện dùng `services/http.ts` có sẵn
**Storage**: PostgreSQL; bảng `audit_logs` có sẵn (V1_04, V8_03); `ddl-auto = validate`
**Testing**: JUnit 5 + Testcontainers (`./mvnw -B verify`, cần `JAVA_TOOL_OPTIONS=-Duser.timezone=Asia/Ho_Chi_Minh`); Vitest cho giao diện; Postman collection riêng
**Target Platform**: staging (Vercel → Render); trình duyệt Chrome, Edge, Firefox, rộng từ 360px
**Project Type**: ứng dụng web (backend + frontend)
**Performance Goals**: NF1 – danh sách dưới 2 giây với 100.000 dòng nhật ký (dùng chỉ mục có sẵn, khoảng ngày tối đa 31 ngày)
**Constraints**: S3 phân quyền ở backend; S9 truy vết; nhật ký chỉ thêm (BR-F17-01); ngày lọc theo `Asia/Ho_Chi_Minh` (`VnTime`); IP theo `X-Forwarded-For` (ADR 0008)
**Scale/Scope**: 1 hàm dùng chung, 3 API mới, 1 trang, 26 AC; 3 issue cho người giữ mã

## Constitution Check

*Kiểm trước Phase 0, kiểm lại sau Phase 1.*

| Nguyên tắc | Kết quả | Ghi chú |
| --- | --- | --- |
| I. `specs/` là bản chuẩn | Đạt | Không tạo file SRS F17 trước code freeze; ghép bằng `ghep_srs.py` ngày 08/12 |
| II. Không thêm ngoài phạm vi | Đạt | Không xuất file, không sửa/xóa nhật ký, không cảnh báo thời gian thực |
| III. Truy vết được | Đạt | 26 AC có mã; quickstart trỏ AC |
| IV. Bảo mật và tiền | Đạt | Mọi API kiểm vai trò và chi nhánh ở backend; quản lý ngoài phạm vi trả 404; không lưu mật khẩu, token (BR-F17-05) |
| V. Dữ liệu | Đạt | Không xóa cứng; không migration mới (R1); thời gian UTC |
| VI. Ngôn ngữ | Đạt | Thông báo lỗi và nhãn giao diện tiếng Việt |
| Lỗi ở mã người khác | Đạt | Không sửa trong F17; thành issue cho người giữ mã (tasks.md giai đoạn 6) |

Không có vi phạm cần biện minh.

## Project Structure

### Documentation (this feature)

```text
specs/017-f17-nhat-ky-hoat-dong/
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
backend/src/main/java/vn/edu/hust/nhom6/gym/feature/auditlog/     # MỚI – Đức Việt
├── entity/AuditLog.java                       # N3: jsonb bằng SqlTypes.JSON, không setter (R6)
├── repository/AuditLogRepository.java         # N3: JpaRepository, chỉ save
├── service/AuditLogService.java               # N3: record(...), MANDATORY, actor, IP, lọc khóa (R2–R6)
├── repository/AuditLogQueryRepository.java    # S3-20: truy vấn native chỉ đọc (R8)
├── service/AuditLogQueryService.java          # S3-20: phạm vi theo vai trò, khoảng ngày (R8)
├── controller/AuditLogController.java         # S3-20: 3 API GET
└── dto/ (AuditLogSummaryDto, AuditLogDetailDto, AuditActorDto, AuditLogFilter)

backend/src/test/java/.../feature/auditlog/     # AuditLogServiceTest (N3), AuditLogQueryServiceTest, AuditLogControllerTest (S3-20)
postman/f17-nhat-ky-hoat-dong.postman_collection.json

frontend/src/features/audit-logs/               # S3-20 – trang tạm có sẵn từ N1
├── api/audit-logs-api.ts
├── components/ (AuditLogFilters.tsx, AuditLogTable.tsx, AuditLogDetailDialog.tsx)
├── pages/AuditLogPage.tsx
├── labels.ts                                   # nhãn action, entity (R10)
└── types/audit-logs.ts
```

**Structure Decision**: gói chức năng mới `auditlog` theo ADR 0007 (không đặt ở `common/` vì có controller, entity, truy vấn riêng). F17 chỉ **đọc** `users`, `staff`, `members`, `branches` bằng truy vấn trong gói mình; gọi `StaffService.requireBranchId` và `VnTime` có sẵn. Không sửa file của người khác.

## Phụ thuộc và thứ tự

1. **N3 (S3-12) gộp trước hết, ngày 02/12** — chỉ cần entity + service + kiểm thử. Không có API, không có giao diện.
2. Sau N3: F11 (Gia Bảo), F15 (Hùng Lân), F13 (Đức Việt), F12, F14, F18 gọi `record(...)`. Ba issue của người giữ mã (giai đoạn 6 trong tasks.md) cũng bắt đầu được.
3. N1 (S3-10) gộp: có route `/nhat-ky`, mục menu cho `SUPER_ADMIN`, `BRANCH_MANAGER`, trang tạm.
4. S3-20 (03–04/12): API rồi giao diện. Không chờ các issue chuyển nơi cũ: dòng cũ và dòng mới cùng bảng.

## Rủi ro

| Rủi ro | Cách giảm |
| --- | --- |
| Chuyển `ClassRepository` làm hỏng khóa đặt lớp (`latestLock` đọc `CLASS_BOOKING_LOCK`) | Không chuyển trong Sprint 3 (BR-F17-09, chốt lại 02/12). `record` vẫn flush ngay (R5) để chức năng mới gọi chung giao dịch với F8 không lệch |
| N3 trễ làm F11, F15 phải chờ | N3 nhỏ (3 lớp); làm và gộp trong 02/12; nếu trễ, F11, F15 làm phần ghi nhật ký sau cùng, không tự viết `INSERT` riêng |
| `X-Forwarded-For` bị giả khi gọi thẳng Render | Ghi giới hạn vào báo cáo; IP chỉ để tham khảo (R4) |
| Quản lý thấy nhật ký chi nhánh khác qua chi tiết | API chi tiết trả 404 ngoài phạm vi; kiểm thử AC-F17.3.1-02 |
| Truy vấn chậm khi nhật ký nhiều | Khoảng ngày tối đa 31 ngày; đo NF1 với 100.000 dòng sinh bằng `generate_series` trong kiểm thử hiệu năng của Đức Việt |

## Complexity Tracking

Không có vi phạm hiến pháp.
