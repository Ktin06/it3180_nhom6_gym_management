# S3-54 – Kiểm giao diện NF4 ở bề rộng 360px

Issue #365. Ngày kiểm: 10/12/2026. Mã nguồn: `main` tại `ff62615`.

## Cách kiểm

- Chạy thật trên máy cục bộ: PostgreSQL 16, backend profile `local` với dữ liệu mẫu, giao diện Vite.
- Khung nhìn 360 × 780, đủ vai trò khách, hội viên, huấn luyện viên, lễ tân, quản lý và chủ chuỗi.
- Duyệt mọi màn và tab, đo tràn ngang, mở thử hộp thoại và trang chi tiết, xem lại ảnh chụp trên Chromium và một phần ảnh trên Firefox, Edge.
- Trình duyệt do Playwright điều khiển: Chromium 158.0.8127.18 (đại diện cho Chrome), Firefox 159.0 và Microsoft Edge 158.0.4370.61.
- Chrome bản phát hành chưa kiểm riêng.

## Kết quả chung

Không màn nào làm cả trang bị cuộn ngang. Các hộp thoại và ngăn kéo đã mở đều nằm trong khung 360px. Ba lỗi dưới đây xuất hiện giống nhau trên Chromium, Firefox và Edge.

## Lỗi

| Màn | Đường dẫn | Vai trò | Mô tả | Mức | Issue |
| --- | --- | --- | --- | --- | --- |
| M-12a | `/kho` | QL, SA | Cột "Thao tác" ghim phải rộng hơn bảng (320px với QL, 430px với SA, bảng 294px) nên không thể xem mã hàng, tên, tồn kho, kể cả khi cuộn ngang. Không biết đang nhập hay điều chỉnh sản phẩm nào cho đến khi hộp thoại mở. | medium | #435 |
| Gói tập (F3) | `/packages` | QL, SA | Cột "Thao tác" ghim phải rộng 200px, chỉ còn khoảng 94px để xem dữ liệu; cột mô tả bị bóp thành chữ dọc. | low | #436 |
| M-05 | `/classes/dat-ho` | LT, QL | Tiêu đề thẻ "Buổi lớp sắp tới" bị cắt còn "Buổi…" khi chưa chọn hội viên. | low | #437 |

Ghi nhận thêm, không mở issue: tiêu đề thẻ "Mật độ check-in…" (`/dashboard`) và "Biểu đồ doanh thu th…" (`/bao-cao`) bị rút gọn bằng dấu ba chấm.

## Từng màn

| Màn | Đường dẫn | Kết quả |
| --- | --- | --- |
| Trang công khai | `/`, `/bang-gia`, `/lich-lop`, `/403`, 404 | Đạt |
| Tài khoản | `/login`, `/register`, `/quen-mat-khau`, `/dat-lai-mat-khau`, `/doi-mat-khau` | Đạt |
| Hội viên (hồ sơ) | `/members` | Đạt, bảng cần cuộn ngang |
| Gói tập, bán gói | `/packages`, `/ban-goi` | `/packages` lỗi (bảng trên); `/ban-goi` đạt, đã tạo hóa đơn |
| Check-in | `/checkins` | Đạt, đã check-in |
| Hóa đơn | `/hoa-don`, `/hoa-don/:id` | Đạt, bảng cần cuộn ngang |
| Dashboard | `/dashboard` | Đạt |
| Cổng hội viên | `/member`, `/member/memberships`, `/member/classes`, `/member/invoices/:id/pdf` | Đạt, đã đặt chỗ lớp |
| Lớp học | `/classes`, `/trainer/classes`, trang điểm danh | Đạt (buổi mở thử chưa có hội viên đặt chỗ) |
| M-01, M-02 | `/pt/lich-ranh`, `/pt/lich-day` | Đạt |
| M-03 | `/member/pt` | Đạt, đã đặt một buổi |
| M-05 | `/classes/dat-ho` | Lỗi nhỏ (bảng trên); đặt hộ chạy được |
| M-06 | `/pt/buoi-tap-hoi-vien` | Đạt |
| Học viên của HLV | `/pt/hoc-vien` | Đạt |
| M-11 | `/thiet-bi` | Đạt |
| M-12a | `/kho` | **Lỗi** |
| M-12b | `/ban-hang` | Đạt, đã lập hóa đơn |
| M-13a, M-13b, M-13c | `/nhan-su/ca-lam`, `/nhan-su/luong`, `/ca-cua-toi` | Đạt (bảng lương chỉ xem trạng thái chưa tính) |
| M-14 | `/khuyen-mai` | Đạt |
| M-15 | `/bao-luu-chuyen-nhuong` | Đạt |
| M-16 | `/bao-cao` | Đạt |
| M-17 | `/nhat-ky` | Đạt (chỉ xem trạng thái không có bản ghi) |
| M-18a, M-18b | `/branches`, ô chọn chi nhánh | Đạt |
| M-19, M-19b | `/member/thanh-tich`, `/huy-hieu` | Đạt |

## Chưa kiểm

Thu tiền, tính và chốt lương, gửi yêu cầu bảo lưu hoặc chuyển nhượng, xác nhận buổi PT, và việc lưu trong phần lớn hộp thoại (chỉ mở để xem bố cục).
