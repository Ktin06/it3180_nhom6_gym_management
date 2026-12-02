# Implementation Plan: F14 – Khuyến mãi

**Branch**: `014-f14-khuyen-mai` (nhánh thật khi code: `feature/F14-api-khuyen-mai`, `feature/F14-o-nhap-ma`, `feature/F14-giao-dien-khuyen-mai`) | **Date**: 2026-12-02 | **Spec**: [spec.md](spec.md)

## Summary

Thêm gói `promotion` (backend, Phạm Gia Bảo, S3-33) và `promotions` (frontend, Nguyễn Anh Tú, S3-39). Gồm quản lý mã (tạo, sửa, ngừng, mở lại, xem) cho màn M-14 `/khuyen-mai`, và API áp, gỡ mã trên hóa đơn chờ cho ô dùng chung M-14b. Số tiền giảm tính ở F14, việc ghi xuống hóa đơn và chia cho từng dòng đi qua hàm của N2 (Thái Hùng Lân). Trả lượt khi hủy hóa đơn do Hùng Lân gọi một hàm nhỏ của F14. Không có migration mới.

## Technical Context

**Language/Version**: Java 21 (Spring Boot 3), TypeScript (React, Vite, Ant Design)
**Primary Dependencies**: Spring Data JPA, Bean Validation, springdoc; giao diện dùng `services/http.ts` có sẵn
**Storage**: PostgreSQL; Flyway, `ddl-auto = validate`; bảng `promotions` có từ `V6_04`, khóa ngoại chi nhánh từ `V8_03`
**Testing**: JUnit 5 + Testcontainers (`./mvnw -B verify`, cần `JAVA_TOOL_OPTIONS=-Duser.timezone=Asia/Ho_Chi_Minh`); Vitest cho giao diện; Postman collection riêng
**Target Platform**: máy chủ staging của nhóm; Chrome, Edge, Firefox, rộng từ 360px
**Project Type**: ứng dụng web (backend + frontend)
**Performance Goals**: NF1 – mỗi API dưới 2 giây; vài chục mã mỗi chi nhánh
**Constraints**: S3 phân quyền và chi nhánh ở backend; S7 số tiền giảm tính ở server; NF6 khóa dòng mã khi áp (R5); thời điểm lưu UTC, hiển thị giờ Việt Nam
**Scale/Scope**: 8 API mới, sửa 2 đầu ra F5 (chi tiết hóa đơn, PDF), 1 trang, 1 component dùng chung gắn vào 3 chỗ, 48 AC

## Constitution Check

*Kiểm trước Phase 0, kiểm lại sau Phase 1.*

| Nguyên tắc | Kết quả | Ghi chú |
| --- | --- | --- |
| I. `specs/` là bản chuẩn | Đạt | `spec.md` + `data-model.md` (mục F) + `contracts/api.md` (mục G) ghép thành `docs/requirements/srs/dac-ta-use-case-f14-khuyen-mai.md` ở code freeze |
| II. Không thêm ngoài phạm vi | Đạt | Không cộng dồn mã, không mã theo gói hay hội viên, hội viên không nhập mã, không thanh toán online |
| III. Truy vết được | Đạt | 48 AC có mã; quickstart trỏ AC |
| IV. Bảo mật và tiền | Đạt | Request áp mã chỉ có `code`; số tiền giảm tính ở server, `floor`, số nguyên VND; mọi API `@PreAuthorize` + kiểm chi nhánh ở service |
| V. Dữ liệu | Đạt | Không xóa cứng (ngừng = `INACTIVE`); không migration mới (R1); trạng thái `varchar` + `CHECK` có sẵn |
| VI. Ngôn ngữ | Đạt | Thông báo lỗi tiếng Việt trong spec |

Không có vi phạm cần biện minh. Kiểm lại sau Phase 1: vẫn đạt. `data-model.md` không thêm bảng, cột. `contracts/api.md` không có trường tiền do client quyết; các trường tiền của mã (`value`, `maxDiscount`, `minAmount`) là cấu hình do quản lý nhập, không phải giá bán.

## Project Structure

### Documentation (this feature)

```text
specs/014-f14-khuyen-mai/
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
backend/src/main/java/vn/edu/hust/nhom6/gym/feature/
├── promotion/                                   # MỚI – Gia Bảo
│   ├── controller/PromotionController.java        # /api/v1/promotions/**
│   ├── controller/InvoicePromotionController.java # /api/v1/invoices/{id}/promotion
│   ├── dto/ (CreatePromotionRequest, UpdatePromotionRequest, PromotionDto, ApplyPromotionRequest, InvoiceDiscountDto)
│   ├── entity/ (Promotion, PromotionType, PromotionStatus, PromotionDisplayStatus)
│   ├── repository/PromotionRepository.java
│   └── service/ (PromotionService, PromotionDiscount, InvoicePromotionService, PromotionUsageService)
└── invoice/                                     # Hùng Lân giữ – KHÔNG sửa trong PR của F14
    ├── entity/Invoice.java                      # N2: applyDiscount / clearDiscount, chia discount_amount (R3)
    └── service/InvoiceService.java, PortalInvoiceService.java  # gọi PromotionUsageService.release khi hủy (R4)

backend/src/test/java/vn/edu/hust/nhom6/gym/feature/promotion/   # kiểm thử mang mã TC-F14.x.x-nn
postman/f14-khuyen-mai.postman_collection.json

frontend/src/features/promotions/
├── api/promotions-api.ts
├── components/ (PromotionTable, PromotionForm, PromotionCodeInput)   # PromotionCodeInput = M-14b
├── pages/PromotionsPage.tsx                    # thay trang tạm của N1
└── types/promotion.ts
```

**Structure Decision**: gói chức năng mới `promotion` theo ADR 0007. API áp mã nằm dưới đường dẫn `/api/v1/invoices/{id}/promotion` (vì thao tác trên hóa đơn) nhưng controller đặt trong gói `promotion`, để PR của Gia Bảo không sửa `InvoiceController` của Hùng Lân (R8). Phần sửa ở gói `invoice` là việc của Hùng Lân (kế hoạch Sprint 3 mục 7).

## Phụ thuộc và thứ tự

1. N1 (S3-10) gộp: route `/khuyen-mai`, menu, trang tạm.
2. N3 (S3-12) gộp: `AuditLogService.record(...)`.
3. UC-F14.1–3 (quản lý mã) làm ngay 03/12, không cần N2.
4. N2 (S3-11, hạn 03/12) gộp, **có hai hàm ở R3**: rồi mới làm UC-F14.4–5 (áp, gỡ mã).
5. Hùng Lân gọi `PromotionUsageService.release` trong luồng hủy (R4). Hàm này nằm trong PR API của Gia Bảo; gộp xong thì Hùng Lân mới gọi được.
6. API áp mã gộp 04/12, rồi Anh Tú làm M-14b, gộp sớm 05/12. Sau đó Phú Trọng gắn vào `/ban-hang` (S3-36).

## Rủi ro

| Rủi ro | Cách giảm |
| --- | --- |
| N2 gộp mà thiếu hàm ghi số tiền giảm | Ghi rõ hai chữ ký hàm ở R3 vào issue N2 ngay 02/12; Hùng Lân duyệt thêm PR F14 |
| Vòng phụ thuộc bean: F14 gọi `InvoiceService`, `InvoiceService` gọi F14 | `PromotionUsageService` chỉ phụ thuộc `PromotionRepository`, không gọi `InvoiceService` (R4) |
| Hai hóa đơn tranh lượt cuối | Khóa bi quan dòng mã (R5); kiểm thử AC-F14.4.1-15 chạy hai luồng thật |
| Phần lẻ khi chia làm tổng dòng lệch tổng hóa đơn | BR-F14-05 cố định cách chia; kiểm thử AC-F14.4.1-05 so tổng |
| M-14b chưa có chỗ gắn cho hóa đơn chờ F7 | R9: Anh Tú gắn thêm vào `InvoiceDetailPage` (trang thu tiền) trong S3-39, Hùng Lân duyệt thêm (chốt 02/12) |

## Complexity Tracking

Không có vi phạm hiến pháp.
