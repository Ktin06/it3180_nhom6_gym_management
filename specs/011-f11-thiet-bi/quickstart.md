# Quickstart: chạy thử F11

Kịch bản chứng minh F11 chạy đúng từ đầu đến cuối. Dùng làm khung cho collection Postman `postman/f11-thiet-bi.postman_collection.json` và nghiệm thu chéo (Anh Tú duyệt API của Gia Bảo, Gia Bảo duyệt giao diện của Anh Tú).

## Chuẩn bị

- Backend chạy profile `local` (`docker compose up -d`, `./mvnw spring-boot:run -Dspring-boot.run.profiles=local`).
- Dữ liệu mẫu (S3-13) có: phòng "Khu Gym", "Studio Yoga" (CN01), "Khu Gym CN02"; khoảng 10 thiết bị ở CN01 và 2 ở CN02, đủ 4 trạng thái; phiếu bảo trì đủ 4 trạng thái.
- Token của lễ tân, huấn luyện viên, quản lý CN01, quản lý CN02 (nếu có), chủ chuỗi, một hội viên.

## Kịch bản phòng (gộp trước, cho S3-45)

| # | Thao tác | Kết quả mong đợi | Chứng minh |
| --- | --- | --- | --- |
| 1 | Quản lý CN01 `GET /rooms` | 2 phòng `ACTIVE` của CN01, xếp theo tên | AC-F11.6.1-01 |
| 2 | Lễ tân CN01 `GET /rooms?branchId=<CN02>` | Vẫn 2 phòng CN01 | AC-F11.6.1-02 |
| 3 | Chủ chuỗi `GET /rooms?branchId=<CN02>` | 1 phòng CN02 | AC-F11.6.1-02 |
| 4 | Hội viên `GET /rooms` | `403` | AC-F11.6.1-03 |

## Kịch bản thiết bị và bảo trì

| # | Thao tác | Kết quả mong đợi | Chứng minh |
| --- | --- | --- | --- |
| 1 | Quản lý `POST /equipment` "Máy chạy bộ T9", mã "TB-099", phòng Khu Gym | `201`, `GOOD` | AC-F11.2.1-01 |
| 2 | Quản lý thêm máy khác mã "TB-099" | `409` | AC-F11.2.1-02 |
| 3 | Lễ tân `POST /equipment` | `403` | AC-F11.2.1-09 |
| 4 | Huấn luyện viên `POST /equipment/{T9}/breakdowns` | `201`, phiếu `REPORTED`; máy `BROKEN` | AC-F11.3.1-07 |
| 5 | Lễ tân báo hỏng T9 lần nữa | `409` | AC-F11.3.1-02 |
| 6 | Quản lý `POST /maintenance-logs/{id}/schedule` ngày mai | `200`, `SCHEDULED` | AC-F11.4.1-01 |
| 7 | Lễ tân gọi `start` | `403` | AC-F11.4.1-10 |
| 8 | Quản lý `start` | `IN_PROGRESS`; máy `MAINTENANCE` | AC-F11.4.1-04 |
| 9 | Quản lý `complete` hôm nay, chi phí 350000 | `DONE`; máy `GOOD` | AC-F11.4.1-05 |
| 10 | `GET /equipment/{T9}/maintenance-logs` | 1 phiếu `DONE`, tên người báo là huấn luyện viên | AC-F11.5.1-02 |
| 11 | Quản lý `POST /equipment/{T9}/maintenance-logs` tra dầu ngày 15/12 | `201`, `SCHEDULED`; máy vẫn `GOOD` | AC-F11.4.2-01 |
| 12 | `GET /maintenance-logs` | Phiếu ở bước 11 xếp theo ngày hẹn | AC-F11.5.1-01 |
| 13 | Quản lý `retire` T9 | `422` (còn phiếu mở) | AC-F11.2.1-07 |
| 14 | Quản lý `complete` phiếu bước 11, rồi `retire` | `200`, `RETIRED`; có dòng `audit_logs` | AC-F11.2.1-06 |
| 15 | `GET /equipment` không lọc | Không có T9; lọc `status=RETIRED` thì có | AC-F11.1.1-01, -03 |

## Giao diện (M-11, S3-38)

- Đăng nhập lễ tân: thấy bảng thiết bị, nút "Báo hỏng"; không thấy "Thêm", "Thanh lý", "Hẹn ngày".
- Đăng nhập quản lý: đủ nút; làm lại bước 1, 4, 6, 8, 9 trên giao diện.
- Thu cửa sổ về 360px: bảng chuyển thành thẻ, nút vẫn bấm được (NF4).

## Kiểm thử tự động

```bash
cd backend
JAVA_TOOL_OPTIONS=-Duser.timezone=Asia/Ho_Chi_Minh ./mvnw test -Dtest='Room*Test,Equipment*Test,Maintenance*Test'
cd ../frontend && npm test -- --run src/features/equipment
```

Kiểm thử mang mã TC ở đầu `@DisplayName` / `it(...)`, ví dụ `TC-F11.3.1-03a`.
