# Trang tiến độ Sprint 3

Trang đồ thị chờ, đường găng và lịch theo người cho 54 việc Sprint 3 (49 issue task #336–#384 và 5 PR nền N1–N5).

**Link:** https://ktin06.github.io/it3180_nhom6_gym_management/

## Trang tự cập nhật thế nào

Workflow [tien-do.yml](../../.github/workflows/tien-do.yml) chạy `build.cjs` rồi đăng kết quả lên GitHub Pages:

- mỗi 30 phút (GitHub có thể chạy trễ vài phút);
- ngay khi một issue hoặc PR được mở, đóng, gộp;
- khi bấm **Run workflow** ở tab Actions.

Trạng thái một việc lấy từ GitHub: issue đóng hoặc PR đã gộp là xong; PR bị yêu cầu sửa là cần sửa; PR đang mở là chờ duyệt. Ngày trễ hạn được tính theo giờ Việt Nam lúc mở trang.

## Các file

| File | Là gì | Khi nào sửa |
| --- | --- | --- |
| `deps.json` | 49 việc: người làm, ngày bắt đầu, hạn, việc phải chờ, số issue | Khi kế hoạch đổi (đổi người, hạn, việc chờ) |
| `template.html` | Giao diện và cách tính (đường găng, lan truyền trễ) | Khi đổi giao diện |
| `build.cjs` | Lấy trạng thái từ GitHub, ghép vào `template.html`, ghi `index.html` | Hiếm khi |

Kế hoạch đổi thì sửa `deps.json` qua PR như mọi thay đổi khác; gộp vào `main` là trang dựng lại.

## Xem trên máy

```bash
node tools/tien-do/build.cjs .     # chạy ở gốc repo, cần gh đã đăng nhập
```

Lệnh ghi `tools/tien-do/index.html` (đã bỏ qua trong Git) và in tóm tắt việc cần xử lý.
