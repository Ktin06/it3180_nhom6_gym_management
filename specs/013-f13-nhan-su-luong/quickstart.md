# Quickstart: chạy thử F13 – Nhân sự và lương

Kịch bản kiểm tay sau khi gộp S3-29, S3-31. Chi tiết API ở [contracts/api.md](contracts/api.md), bảng ở [data-model.md](data-model.md).

## Chuẩn bị

1. Gốc repo: `docker compose up -d`.
2. `backend/`: `JAVA_TOOL_OPTIONS=-Duser.timezone=Asia/Ho_Chi_Minh ./mvnw spring-boot:run -Dspring-boot.run.profiles=local` (Flyway chạy cả migration `V9_xx__shifts_deleted_at.sql`).
3. `frontend/`: `npm ci && npm run dev`.
4. Dữ liệu mẫu N4 (S3-13): nhân viên chi nhánh 1 có `base_salary` khác 0; huấn luyện viên có `commission_rate`; ca tháng 11 có ca vắng, đi muộn; buổi PT tháng 11 `DONE` có `commission_amount`, một buổi `BOOKED` đã qua giờ.
5. Postman: `postman/f13-nhan-su-luong.postman_collection.json`, biến `baseUrl`, đăng nhập lấy token QL, CC, LT, HLV.

## Kịch bản

| # | Làm | Mong đợi | AC |
| --- | --- | --- | --- |
| 1 | QL mở `/nhan-su/ca-lam`, xếp ca cho lễ tân ngày mai 06:00–14:00 | Ca hiện trên lịch tuần | AC-F13.1.1-01 |
| 2 | Xếp thêm 13:00–18:00 cùng ngày cho cùng người; rồi 14:00–18:00 | Lần đầu báo trùng giờ; lần sau được | AC-F13.1.1-06 |
| 3 | Bỏ ca 14:00–18:00 | Ca biến mất; `/nhat-ky` (F17) có dòng `DELETE shifts` | AC-F13.1.2-03 |
| 4 | Chấm công một ca hôm qua: "Đi muộn", giờ vào 06:25 | Ca hiện "Đi muộn – vào 06:25" | AC-F13.2.1-03 |
| 5 | Đăng nhập lễ tân đó, mở `/ca-cua-toi` | Thấy ca của mình và trạng thái, không có nút vào ca | AC-F13.3.1-01, -02 |
| 6 | QL tab "Nhân viên": sửa tỷ lệ huấn luyện viên 12,5% | Lưu được; F17 có dòng `UPDATE staff` | AC-F13.4.1-02 |
| 7 | QL thử sửa lương của chính mình (gọi API 8 bằng Postman) | `403`; giao diện không có nút | AC-F13.4.1-05 |
| 8 | QL mở `/nhan-su/luong`, tháng 11, bấm "Tính lương" | Bảng có mọi nhân viên, số khớp công thức | AC-F13.5.1-01 |
| 9 | Bấm "Chốt bảng lương" khi còn buổi PT `BOOKED` tháng 11 | Báo còn N buổi chưa xác nhận | AC-F13.5.2-03 |
| 10 | Xác nhận buổi PT đó (F9, QL xác nhận hộ), chốt lại | Bảng chuyển "Đã chốt"; hoa hồng gồm buổi vừa xác nhận | AC-F13.5.2-01, -02 |
| 11 | Chấm công một ca tháng 11 sau khi chốt | Báo bảng lương đã chốt | AC-F13.2.1-10 |
| 12 | "Đánh dấu đã trả" | Bảng "Đã trả" | AC-F13.5.2-05 |
| 13 | CC mở `/nhan-su/luong`, chọn chi nhánh 1 | Thấy cùng số, không có nút | AC-F13.5.2-08 |
| 14 | So hoa hồng tháng 11 của một huấn luyện viên ở `/bao-cao` (F16) và bảng lương | Bằng nhau | AC-F13.5.1-02 |
| 15 | Thu màn hình 360px ở M-13a, M-13c | Lịch tuần thành danh sách theo ngày, không tràn ngang | NF4 |

## Kiểm tự động

```bash
cd backend && JAVA_TOOL_OPTIONS=-Duser.timezone=Asia/Ho_Chi_Minh ./mvnw test -Dtest='*Shift*Test,*Attendance*Test,*Payroll*Test,*StaffSalary*Test'
cd frontend && npm run lint && npm test -- --run && npm run build
node scripts/export-truy-vet.cjs --check
```
