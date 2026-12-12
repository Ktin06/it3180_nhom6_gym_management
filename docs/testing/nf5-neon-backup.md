# NF5 · Sao lưu Neon staging hằng ngày

Workflow **NF5 - Sao lưu Neon staging** được lên lịch lúc **18:00 giờ Việt Nam hằng ngày** (11:00 UTC) sau khi có trên nhánh mặc định. GitHub Actions có thể bắt đầu muộn hơn khi tải cao vào đầu giờ. Có thể dùng **Run workflow** để chạy thử. [Lịch chạy GitHub Actions](https://docs.github.com/en/actions/reference/workflows-and-actions/events-that-trigger-workflows#schedule)

Mỗi lượt tạo một tệp `pg_dump` định dạng custom trong bucket riêng tư, kiểm tra danh mục đối tượng bằng `pg_restore --list` và đối chiếu kích thước cùng metadata SHA-256 sau khi tải lên. GitHub Actions lưu thời điểm, khóa đối tượng và SHA-256 trong phần Summary. [Issue #372](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/372) · [Workflow](../../.github/workflows/neon-backup.yml)

## Cấu hình

1. Tạo bucket `private` trong Neon Object Storage. Tạo credential có scope `storage:write` trên nhánh của bucket. Lấy endpoint S3, region, access key ID và secret access key. [Neon Object Storage](https://neon.com/docs/storage/buckets) · [Xác thực](https://neon.com/docs/storage/authentication)
2. Trong Neon Console, lấy chuỗi kết nối trực tiếp của database staging trên nhánh `production`. Tắt **Connection pooling** trong hộp thoại Connect. Dùng role có quyền đọc toàn bộ schema và dữ liệu cần sao lưu, kèm các tham số TLS từ Neon. [Sao lưu Neon bằng pg_dump](https://neon.com/docs/manage/backup-pg-dump)
3. Trong GitHub, vào **Settings → Secrets and variables → Actions** và đặt các giá trị sau.

| Loại | Tên | Giá trị |
| --- | --- | --- |
| Secret | `NEON_BACKUP_DATABASE_URL` | Chuỗi kết nối trực tiếp của database nguồn |
| Secret | `NEON_BACKUP_S3_ACCESS_KEY_ID` | Access key ID của credential bucket |
| Secret | `NEON_BACKUP_S3_SECRET_ACCESS_KEY` | Secret access key của credential bucket |
| Variable | `NEON_BACKUP_S3_ENDPOINT` | URL endpoint S3 theo nhánh của bucket |
| Variable | `NEON_BACKUP_S3_REGION` | Region từ cấu hình S3 của Neon |
| Variable | `NEON_BACKUP_S3_BUCKET` | Tên bucket riêng tư |

Workflow giữ các bản đã tạo. Theo dõi dung lượng bucket và thống nhất thời hạn lưu với nhóm. Neon Object Storage hiện chưa thực thi quy tắc hết hạn qua S3 Lifecycle. [Tương thích S3](https://neon.com/docs/storage/s3-compatibility)

## Nghiệm thu

1. Chạy thử workflow và kiểm tra Summary. Sau đó lưu link một lượt chạy thành công có sự kiện `schedule`, cùng giờ chạy, khóa đối tượng và SHA-256.
2. Tải chính tệp `.dump` của lượt `schedule` từ bucket. Đối chiếu SHA-256 trên tệp tải về với Summary.
3. Tạo database thử trống. Đặt `NF5_RESTORE_DATABASE_URL` thành chuỗi kết nối của database thử, rồi khôi phục bằng PostgreSQL client tương thích với bản sao lưu.

   ```bash
   pg_restore --exit-on-error --single-transaction --no-owner --no-acl \
     --dbname="$NF5_RESTORE_DATABASE_URL" backup.dump
   ```

4. Ghi lại kết quả `pg_restore`, phiên bản Flyway và số dòng các bảng nghiệp vụ. Đối chiếu với dữ liệu kỳ vọng ở thời điểm tạo bản sao và bổ sung vào báo cáo #372. [Tiêu chí NF5](../requirements/srs/srs-tong-quan.md)
