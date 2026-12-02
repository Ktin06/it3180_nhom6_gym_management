# Quickstart: chạy thử F19 – Gamification

## Chuẩn bị

1. `docker compose up -d` ở gốc repo; backend chạy profile `local` (có dữ liệu mẫu `db/seed`):
   `JAVA_TOOL_OPTIONS=-Duser.timezone=Asia/Ho_Chi_Minh ./mvnw spring-boot:run -Dspring-boot.run.profiles=local`
2. `npm run dev` trong `frontend/`.
3. Tài khoản: một hội viên có tài khoản (ví dụ hội viên mẫu `HV999001`), lễ tân `receptionist@example.com`, một chủ chuỗi.
4. Dữ liệu check-in trải ít nhất 60 ngày, có người tập nghỉ xen kẽ (S3-13, N4). Thiếu thì chèn tay vài dòng `checkins` với `checkin_date` khác nhau.

## Kịch bản

| # | Làm gì | Mong đợi | AC |
| --- | --- | --- | --- |
| 1 | Hội viên mới chưa tập; lễ tân check-in cho hội viên ở `/checkins` | Check-in thành công như cũ; `member_badges` có `BADGE_CHECKIN_FIRST` | AC-F19.1.1-01 |
| 2 | Lễ tân check-in lần hai cùng ngày | Không có huy hiệu mới, không lỗi | AC-F19.1.1-04 |
| 3 | Hội viên đăng nhập, mở `/member/thanh-tich` | Thấy chuỗi hiện tại, chuỗi dài nhất, tổng số ngày, lời nhắc giữ chuỗi, huy hiệu đã đạt và tiến độ | AC-F19.2.1-01, -03 |
| 4 | Chèn ngày tập 01, 02, 04, 05, 07, 09/12 rồi check-in ngày 10/12 (hoặc kiểm thử với `VnTime` giả) | Chuỗi 7, có `BADGE_STREAK_07` | AC-F19.1.1-02 |
| 5 | Mở thẻ Bảng xếp hạng | Tối đa 10 dòng, tên dạng "Tú N.A.", dòng của mình có nhãn "Bạn" | AC-F19.3.1-01, -05, -06 |
| 6 | Mở DevTools, xem phản hồi `GET /api/v1/me/leaderboard` | Không có `memberId`, mã hội viên, số điện thoại, tên đầy đủ của người khác | AC-F19.3.1-06 |
| 7 | Chủ chuỗi mở `/huy-hieu`, thêm `BADGE_STREAK_14`, mốc 14 | Thêm được; thử mốc 0 và 366 bị từ chối | AC-F19.4.1-01, -02 |
| 8 | Sửa mốc của `BADGE_CHECKIN_FIRST` (đã có người đạt) | Bị từ chối `422`; sửa tên thì được | AC-F19.4.1-05 |
| 9 | Ngừng dùng `BADGE_STREAK_30`; hội viên đã đạt mở M-19 | Vẫn thấy ở mục đã đạt; hội viên chưa đạt không thấy nữa | AC-F19.2.1-04, AC-F19.4.1-06 |
| 10 | Thêm huy hiệu `STREAK` có mốc nhỏ hơn chuỗi dài nhất của một hội viên; hội viên mở M-19 | Huy hiệu mới ở mục đã đạt (cấp bù) | AC-F19.2.1-05 |
| 11 | Lễ tân gọi `GET /api/v1/me/achievements`; hội viên gọi `GET /api/v1/badges` | Cả hai `403` | AC-F19.2.1-06, AC-F19.4.1-07 |
| 12 | Mở M-19 ở bề rộng 360px | Không vỡ bố cục, bảng xếp hạng không tràn ngang | NF (giao diện) |

## Lệnh kiểm

```bash
cd backend && JAVA_TOOL_OPTIONS=-Duser.timezone=Asia/Ho_Chi_Minh ./mvnw -B verify
cd frontend && npm run lint && npm test -- --run && npm run build
node scripts/export-truy-vet.cjs --check
```

Postman: `postman/f19-gamification.postman_collection.json`, mỗi API một request, có biến `memberToken`, `adminToken`.
