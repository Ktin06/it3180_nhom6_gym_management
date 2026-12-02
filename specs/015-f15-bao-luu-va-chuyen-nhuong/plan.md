# Implementation Plan: F15 – Bảo lưu và chuyển nhượng gói

**Branch**: `015-f15-bao-luu-va-chuyen-nhuong` (nhánh thật khi code: `feature/F15-bao-luu-chuyen-nhuong`) | **Date**: 2026-12-01 | **Spec**: [spec.md](spec.md)

## Summary

Thêm gói chức năng `membershipchange` (backend) và `membership-changes` (frontend) cho màn M-15. Bảo lưu: tạo, duyệt, từ chối, hủy, kết thúc sớm; tác vụ 00:00 đổi `ACTIVE` ↔ `FROZEN`. Chuyển nhượng: tạo yêu cầu và hóa đơn phí qua N2; hoàn tất hoặc hủy bên trong luồng thu tiền, hủy hóa đơn có sẵn của F5. Không có migration mới.

## Technical Context

**Language/Version**: Java 21 (Spring Boot 3), TypeScript (React, Vite)
**Primary Dependencies**: Spring Data JPA, Bean Validation, springdoc; phía giao diện dùng `services/http.ts` có sẵn
**Storage**: PostgreSQL; Flyway, `ddl-auto = validate`; bảng có sẵn từ V3_06, V3_07
**Testing**: JUnit 5 + Testcontainers (`./mvnw -B verify`, cần `JAVA_TOOL_OPTIONS=-Duser.timezone=Asia/Ho_Chi_Minh`); Vitest cho giao diện; Postman collection riêng
**Target Platform**: máy chủ staging của nhóm; trình duyệt Chrome, Edge, Firefox, rộng từ 360px
**Project Type**: ứng dụng web (backend + frontend)
**Performance Goals**: NF1 – mỗi API dưới 2 giây với 10.000 hội viên
**Constraints**: S3 phân quyền backend; S7 phí tính ở server; NF6 chống thao tác trùng; ngày nghiệp vụ theo `Asia/Ho_Chi_Minh` (`VnTime`)
**Scale/Scope**: 7 API mới, sửa 2 API F5, 1 trang hai thẻ, 40 AC

## Constitution Check

*Kiểm trước Phase 0, kiểm lại sau Phase 1.*

| Nguyên tắc | Kết quả | Ghi chú |
| --- | --- | --- |
| I. Đặc tả là file SRS của nhóm | Đạt | `spec.md` + `data-model.md` (mục F) + `contracts/api.md` (mục G) ghép thành `docs/requirements/srs/dac-ta-use-case-f15-...md` |
| II. Không thêm ngoài phạm vi | Đạt | Không có màn hội viên; không thanh toán online |
| III. Truy vết được | Đạt | 40 AC có mã; quickstart trỏ AC |
| IV. Bảo mật và tiền | Đạt | Phí đọc `system_configs`, request không có trường phí; mọi API kiểm vai trò, chi nhánh |
| V. Dữ liệu | Đạt | Không xóa cứng; không migration mới (R1); trạng thái `varchar` + `CHECK` có sẵn |
| VI. Ngôn ngữ | Đạt | Thông báo lỗi tiếng Việt trong spec |

Không có vi phạm cần biện minh.

## Project Structure

### Documentation (this feature)

```text
specs/015-f15-bao-luu-va-chuyen-nhuong/
├── spec.md              # nghiệp vụ (mục 1–3, A–E, H)
├── plan.md              # file này
├── research.md          # R1–R10
├── data-model.md        # mục F
├── contracts/api.md     # mục G
├── quickstart.md        # kịch bản chạy thử, khung Postman
├── checklists/          # requirements.md (specify) + checklist (bước 4)
└── tasks.md             # bước tasks
```

### Source Code (repository root)

```text
backend/src/main/java/vn/edu/hust/nhom6/gym/feature/
├── membershipchange/                      # MỚI – Hùng Lân
│   ├── controller/MembershipFreezeController.java
│   ├── controller/MembershipTransferController.java
│   ├── dto/ (CreateFreezeRequest, FreezeDto, FreezeDecisionDto, CreateTransferRequest, TransferDto)
│   ├── entity/ (MembershipFreeze, FreezeStatus, MembershipTransfer, TransferStatus)
│   ├── repository/ (MembershipFreezeRepository, MembershipTransferRepository, ScheduleLookupRepository – chỉ đọc, R6)
│   └── service/ (MembershipFreezeService, MembershipTransferService)
├── membership/                            # SỬA – Hùng Lân giữ
│   ├── entity/Membership.java             # thêm freeze(), unfreeze(), extendBy(n), markTransferred()
│   └── service/MembershipLifecycleService.java   # thêm 2 bước bảo lưu đầu runDaily (R5)
└── invoice/service/InvoiceService.java    # SỬA – Hùng Lân giữ: nhánh TRANSFER_FEE trong pay(), cancel() (R3, R4)

backend/src/test/java/.../feature/membershipchange/   # kiểm thử mang mã TC-F15.x.x-nn
postman/f15-bao-luu-chuyen-nhuong.postman_collection.json

frontend/src/features/membership-changes/
├── api/membership-changes-api.ts
├── components/ (FreezeTable, FreezeForm, TransferForm, TransferTable)
├── pages/MembershipChangesPage.tsx         # trang tạm có sẵn từ N1
└── types/membership-changes.ts
```

**Structure Decision**: gói chức năng mới `membershipchange` theo ADR 0007. Phần sửa ngoài gói chỉ ở `membership` và `invoice`, đều do Hùng Lân giữ (kế hoạch Sprint 3, mục 4), nên không phải nhờ người khác.

## Phụ thuộc và thứ tự

1. N2 (S3-11) gộp: cần hàm tạo hóa đơn có dòng `TRANSFER_FEE`.
2. N3 (S3-12) gộp: cần `AuditLogService.record(...)`.
3. N1 (S3-10) gộp: có route `/bao-luu-chuyen-nhuong` và trang tạm.
4. Bảo lưu (UC-F15.1–3, 6) làm trước, vì chỉ cần N3. Chuyển nhượng (UC-F15.4–5) sau khi N2 gộp.

## Rủi ro

| Rủi ro | Cách giảm |
| --- | --- |
| Gói hết buổi lúc thu phí: việc hủy bị hoàn tác cùng lỗi 422 | Giao dịch riêng `REQUIRES_NEW` (R4); kiểm thử AC-F15.5.1-02 kiểm hóa đơn thật sự `CANCELLED` sau khi API trả 422 |
| Tác vụ 00:00 sai thứ tự với `EXPIRED` | Hai bước bảo lưu đặt đầu `runDaily` (R5); kiểm thử AC-F15.2.1-04 chạy hai lần cùng ngày |
| Hai khoảng bảo lưu chồng nhau | R7: thêm vào BR-F15-03 và một AC |

## Complexity Tracking

Không có vi phạm hiến pháp.
