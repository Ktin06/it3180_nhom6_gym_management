# Implementation Plan: F12 – Bán hàng tại quầy (POS) và kho

**Branch**: `012-f12-ban-hang-kho` (nhánh thật khi code: `feature/F12-kho`, `feature/F12-ban-hang`) | **Date**: 2026-12-02 | **Spec**: [spec.md](spec.md)

## Summary

Thêm gói `sales` (backend và frontend, Nguyễn Phú Trọng). Hai PR theo hai issue:

- **S3-35 kho (03–04/12):** danh mục sản phẩm, nhập hàng, điều chỉnh, mức cảnh báo, tồn kho, lịch sử kho; màn M-12a `/kho`. Không cần N2.
- **S3-36 bán hàng (05–07/12):** danh sách hàng đang bán kèm tồn, lập hóa đơn chờ chỉ có dòng `PRODUCT` qua hàm của N2; màn M-12b `/ban-hang` có bước thanh toán gắn ô nhập mã M-14b (F14) và gọi API thu tiền, VietQR, hủy có sẵn của F5. Hàm trừ kho `InventoryService.deductForPaidInvoice` nằm trong PR S3-35; Thái Hùng Lân gọi nó trong `InvoiceService.pay()` (R4).

Không có migration mới (R1).

## Technical Context

**Language/Version**: Java 21 (Spring Boot 3), TypeScript (React, Vite, Ant Design)
**Primary Dependencies**: Spring Data JPA, Bean Validation, springdoc; giao diện dùng `services/http.ts`, `features/invoices/api` có sẵn
**Storage**: PostgreSQL; Flyway, `ddl-auto = validate`; bảng `products` (`V6_01`), `inventories` (`V6_02`), `stock_movements` (`V6_03`), khóa ngoại chi nhánh, hóa đơn, người tạo (`V8_03`)
**Testing**: JUnit 5 + Testcontainers (`./mvnw -B verify`, cần `JAVA_TOOL_OPTIONS=-Duser.timezone=Asia/Ho_Chi_Minh`); Vitest cho giao diện; Postman collection riêng
**Target Platform**: máy chủ staging của nhóm; Chrome, Edge, Firefox, rộng từ 360px (màn bán hàng dùng được trên máy tính bảng ở quầy)
**Project Type**: ứng dụng web (backend + frontend)
**Performance Goals**: NF1 – mỗi API dưới 2 giây; vài trăm sản phẩm, vài chục nghìn dòng lịch sử kho mỗi chi nhánh
**Constraints**: S3 phân quyền và chi nhánh ở backend; S7 giá lấy từ `products.price` ở server; NF6 khóa dòng `inventories` khi đổi tồn (R5); thời gian lưu UTC, lọc theo ngày Việt Nam
**Scale/Scope**: 12 API mới, 1 chỗ gọi trong `InvoiceService.pay()` (Hùng Lân), 2 trang, 53 AC

## Constitution Check

*Kiểm trước Phase 0, kiểm lại sau Phase 1.*

| Nguyên tắc | Kết quả | Ghi chú |
| --- | --- | --- |
| I. `specs/` là bản chuẩn | Đạt | `spec.md` + `data-model.md` (mục F) + `contracts/api.md` (mục G) ghép thành `docs/requirements/srs/dac-ta-use-case-f12-ban-hang-va-kho.md` ở code freeze |
| II. Không thêm ngoài phạm vi | Đạt | Không mã vạch, không nhà cung cấp, không chuyển kho, không thanh toán online, không thông báo F10 |
| III. Truy vết được | Đạt | 53 AC có mã; quickstart trỏ AC |
| IV. Bảo mật và tiền | Đạt | Request lập hóa đơn chỉ có `productId`, `quantity`; giá lấy ở server; số nguyên VND; mọi API `@PreAuthorize` + kiểm chi nhánh ở service |
| V. Dữ liệu | Đạt | Không xóa cứng (ngừng bán = `INACTIVE`; lịch sử kho chỉ thêm); không migration mới; trạng thái `varchar` + `CHECK` có sẵn |
| VI. Ngôn ngữ | Đạt | Thông báo lỗi tiếng Việt trong spec |

Không có vi phạm cần biện minh. Kiểm lại sau Phase 1: vẫn đạt. `data-model.md` không thêm bảng, cột. `contracts/api.md` không có trường giá hay tổng tiền do client gửi; `unitCost` lúc nhập hàng là số quản lý ghi lại, không dùng để tính tiền.

## Project Structure

### Documentation (this feature)

```text
specs/012-f12-ban-hang-kho/
├── spec.md              # nghiệp vụ (mục 1–3, A–E, H)
├── plan.md              # file này
├── research.md          # R1–R10
├── data-model.md        # mục F
├── contracts/api.md     # mục G
├── quickstart.md        # kịch bản chạy thử, khung Postman
├── checklists/          # requirements.md (specify) + nghiep-vu.md (bước checklist)
└── tasks.md             # bước tasks
```

### Source Code (repository root)

```text
backend/src/main/java/vn/edu/hust/nhom6/gym/feature/
├── sales/                                         # MỚI – Phú Trọng
│   ├── controller/ProductController.java          # /api/v1/products/**            (S3-35)
│   ├── controller/InventoryController.java        # /api/v1/inventories/**         (S3-35)
│   ├── controller/PosController.java              # /api/v1/pos/**                 (S3-36)
│   ├── dto/ (CreateProductRequest, UpdateProductRequest, ProductDto, InventoryRowDto, InventorySummaryDto,
│   │        StockImportRequest, StockAdjustmentRequest, MinQuantityRequest, StockMovementDto,
│   │        PosProductDto, CreatePosInvoiceRequest, PosInvoiceItemRequest, PosInvoiceDto)
│   ├── entity/ (Product, ProductStatus, Inventory, StockMovement, StockMovementType, StockStatus)
│   ├── repository/ (ProductRepository, InventoryRepository, StockMovementRepository)
│   └── service/ (ProductService, InventoryService, StockMovementQueryService, PosService)
└── invoice/                                       # Hùng Lân giữ – KHÔNG sửa trong PR của F12
    ├── service/InvoiceService.java                # N2: hàm lập hóa đơn nhiều dòng (R3); pay() gọi deductForPaidInvoice (R4)
    └── (cancel(), RefundService không đổi cho F12: BR-F12-10, BR-F12-11)

backend/src/test/java/vn/edu/hust/nhom6/gym/feature/sales/      # kiểm thử mang mã TC-F12.x.x-nn
postman/f12-ban-hang-kho.postman_collection.json

frontend/src/features/sales/
├── api/ (products-api.ts, inventories-api.ts, pos-api.ts)
├── components/ (ProductFormModal, StockImportModal, StockAdjustModal, MinQuantityModal, StockMovementDrawer,
│                PosProductGrid, PosCart, PosCheckoutPanel)
├── pages/ (InventoryPage.tsx  # M-12a, thay trang tạm của N1
│           PosPage.tsx        # M-12b)
└── types/sales.ts
```

**Structure Decision**: gói chức năng mới `sales` theo ADR 0007 và tên file đã ghi ở kế hoạch Sprint 3 mục 8 (`sales/pages/InventoryPage.tsx`, `sales/pages/PosPage.tsx`). API lập hóa đơn bán hàng đặt ở `/api/v1/pos/invoices` trong gói `sales`, để PR của Phú Trọng không sửa `InvoiceController` của Hùng Lân. Thu tiền, VietQR, hủy, chi tiết hóa đơn, PDF dùng lại API F5 có sẵn (R7).

## Phụ thuộc và thứ tự

1. N1 (S3-10) gộp: route `/kho`, `/ban-hang`, menu, trang tạm.
2. N3 (S3-12) gộp: `AuditLogService.record(...)`.
3. **S3-35 (03–04/12):** UC-F12.1–4 và hàm `InventoryService.deductForPaidInvoice` (chưa ai gọi, có kiểm thử riêng). Không cần N2.
4. N2 (S3-11, hạn 03/12) gộp, có hàm lập hóa đơn nhận dòng `PRODUCT` đã có giá do service gọi truyền vào (R3).
5. Hùng Lân thêm một dòng gọi `deductForPaidInvoice` trong `pay()` (R4), sau khi S3-35 gộp. Issue riêng cho Hùng Lân (`HKT/spec-kit/issue-nhap-f12.md`).
6. Ô nhập mã M-14b (S3-39, Anh Tú) gộp 05/12.
7. **S3-36 (05–07/12):** UC-F12.5, màn M-12b, gắn M-14b, bước thanh toán; kiểm thử đầu cuối UC-F12.6 (cần bước 5).

## Rủi ro

| Rủi ro | Cách giảm |
| --- | --- |
| N2 đọc giá từ `products` bằng repository của F12, trong khi F12 chưa gộp | R3: N2 nhận dòng `PRODUCT` đã có `description`, `unitPrice` do `PosService` đọc ở server; ghi vào bình luận cho #293 |
| `pay()` chưa gọi trừ kho đến 07/12 thì bán hàng không trừ kho | Hàm trừ kho gộp sớm trong S3-35 (04/12); issue cho Hùng Lân tạo ngay sau analyze; S3-36 có kiểm thử đầu cuối AC-F12.6.1-01 sẽ đỏ nếu thiếu |
| Hai quầy bán món cuối, tồn âm | `SELECT ... FOR UPDATE` dòng tồn theo `product_id` tăng dần (R5); CHECK `quantity >= 0` là lớp chặn cuối; kiểm thử AC-F12.6.1-05 chạy hai luồng thật |
| Vòng phụ thuộc bean: `InvoiceService` gọi `InventoryService`, `PosService` gọi `InvoiceService` | `InventoryService` không phụ thuộc gói `invoice` (R4); chỉ `PosService` gọi `InvoiceService` |
| F12 đứng cuối thứ tự cắt (kế hoạch Sprint 3 mục 1) | S3-35 (kho) tự đứng được, demo được dù S3-36 bị cắt |

## Complexity Tracking

Không có vi phạm hiến pháp.
