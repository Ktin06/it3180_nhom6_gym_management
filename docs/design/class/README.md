# Bộ sơ đồ lớp (UML Class Diagrams)

Theo [ADR 0009](../../decisions/0009-bo-so-do-phan-tich-thiet-ke.md) và [Issue #370 (S2-28)](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/370), thư mục này chứa sơ đồ lớp phân tích và bộ sơ đồ lớp thiết kế theo từng gói chức năng trong `backend/src/main/java/vn/edu/hust/nhom6/gym/feature/`.

## Sơ đồ lớp phân tích

- [`so-do-lop-phan-tich-f1-f10.drawio.svg`](./so-do-lop-phan-tich-f1-f10.drawio.svg) — Các lớp nghiệp vụ và quan hệ chính phạm vi F1–F10.

## Sơ đồ lớp thiết kế (khớp mã backend đã đóng băng F1–F19)

| Tệp sơ đồ | Gói chức năng (`feature.*`) | Nội dung chính |
| --- | --- | --- |
| [`so-do-lop-thiet-ke-f1-auth-staff-config.drawio.svg`](./so-do-lop-thiet-ke-f1-auth-staff-config.drawio.svg) | `auth`, `staff`, `systemconfig` | Xác thực JWT/RefreshToken, đặt lại mật khẩu (F1), định danh nhân viên, cấu hình hệ thống |
| [`so-do-lop-thiet-ke-f2-f18-branch-member.drawio.svg`](./so-do-lop-thiet-ke-f2-f18-branch-member.drawio.svg) | `branch`, `member` | Quản lý chi nhánh, quyền liên chi nhánh `BranchAccessService` (F18), hồ sơ, ảnh đại diện, chỉ số cơ thể (F2) |
| [`so-do-lop-thiet-ke-f3-f15-package-membership.drawio.svg`](./so-do-lop-thiet-ke-f3-f15-package-membership.drawio.svg) | `packagecatalog`, `membership`, `membershipchange` | Danh mục gói (F3), vòng đời gói hội viên (F3/F18), bảo lưu và chuyển nhượng gói (F15) |
| [`so-do-lop-thiet-ke-f4-f6-f7-checkin-portal.drawio.svg`](./so-do-lop-thiet-ke-f4-f6-f7-checkin-portal.drawio.svg) | `checkin`, `dashboard`, `memberportal` | Check-in/check-out & tra cứu liên chi nhánh (F4/F18), thống kê Dashboard (F6), cổng hội viên (F7) |
| [`so-do-lop-thiet-ke-f5-f14-invoice-promotion.drawio.svg`](./so-do-lop-thiet-ke-f5-f14-invoice-promotion.drawio.svg) | `invoice`, `promotion` | Lập hóa đơn, thu tiền, VietQR/PDF, hoàn tiền (F5), mã khuyến mãi và áp/gỡ giảm giá (F14) |
| [`so-do-lop-thiet-ke-f8-groupclass.drawio.svg`](./so-do-lop-thiet-ke-f8-groupclass.drawio.svg) | `groupclass` | Lịch lặp, sinh buổi tự động, đặt/hủy chỗ lớp nhóm và điểm danh (F8) |
| [`so-do-lop-thiet-ke-f9-trainer.drawio.svg`](./so-do-lop-thiet-ke-f9-trainer.drawio.svg) | `trainer` | Lịch rảnh PT, đặt/hủy/xác nhận buổi PT, hoa hồng, giáo án, nhật ký tập & tiến độ (F9) |
| [`so-do-lop-thiet-ke-f10-f19-notification-gamification.drawio.svg`](./so-do-lop-thiet-ke-f10-f19-notification-gamification.drawio.svg) | `notification`, `gamification` | Nhắc gói/nhắc lớp, gửi email Brevo, WebSocket In-App (F10), chuỗi ngày, huy hiệu & bảng xếp hạng (F19) |
| [`so-do-lop-thiet-ke-f11-f12-facility-sales.drawio.svg`](./so-do-lop-thiet-ke-f11-f12-facility-sales.drawio.svg) | `facility`, `sales` | Phòng tập, thiết bị, phiếu báo hỏng/bảo trì (F11), sản phẩm, tồn kho & POS (F12) |
| [`so-do-lop-thiet-ke-f13-hr.drawio.svg`](./so-do-lop-thiet-ke-f13-hr.drawio.svg) | `hr` | Ca làm việc, chấm công, sửa lương cứng/hoa hồng & tính/chốt/trả bảng lương tháng (F13) |
| [`so-do-lop-thiet-ke-f16-f17-report-audit.drawio.svg`](./so-do-lop-thiet-ke-f16-f17-report-audit.drawio.svg) | `report`, `auditlog` | Báo cáo doanh thu/HLV/lớp/giữ chân & xuất Excel/PDF (F16/F18), ghi & tra cứu nhật ký (F17) |

## Quy ước đọc

- Mỗi gói chia theo 4 lớp kiến trúc trái sang phải: `«Controller»` / `«Job»` / `«Listener»` → `«Service»` / `«Export»` / `«Utility»` / `«Constants»` → `«Repository»` → `«Entity»` / `«Event»` / `«Enum»`.
- Ký hiệu quan hệ: `◆─` (hợp thành `1` – `1..*`); mũi tên nét liền (phụ thuộc / tham chiếu trực tiếp `DI`); mũi tên nét đứt (sử dụng tiện ích, phát/nghe sự kiện trong cùng sơ đồ, hoặc ánh xạ JPA Entity / enum).
- Thanh cuối mỗi khung ghi rõ các lớp dùng chung hoặc phụ thuộc chéo ngoài gói (`Phụ thuộc ngoài gói (DI/DTO)`).
- Tệp `.drawio.svg` nhúng sẵn XML `<mxfile>` để mở sửa trực tiếp trong VS Code (*Draw.io Integration*) hoặc app.diagrams.net, đồng thời hiển thị SVG chuẩn trên GitHub và LaTeX.
