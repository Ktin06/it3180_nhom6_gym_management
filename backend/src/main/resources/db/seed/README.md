# Dữ liệu mẫu cho demo

Thư mục này chứa dữ liệu giả để chạy thử và demo: tài khoản cho 5 vai trò có đăng nhập, hội viên, gói tập, lịch lớp. Chỉ profile `local` và `staging` đọc thư mục này (`spring.flyway.locations` trong `application-local.yml` và `application-staging.yml`). Kiểm thử và mọi môi trường khác chỉ chạy `db/migration`.

Dữ liệu cần có ở mọi môi trường (chi nhánh mặc định, giá trị mặc định của `system_configs`) **không** để ở đây mà là migration bình thường (xem [db/migration/README.md](../migration/README.md)).

## Quy tắc

1. **Dùng migration lặp lại** của Flyway, đặt tên `R__<số>_<mo_ta>.sql`, ví dụ `R__01_tai_khoan.sql`, `R__02_hoi_vien.sql`. Flyway chạy các file này sau mọi migration có số phiên bản, theo thứ tự tên, và chạy lại khi nội dung file thay đổi. Không dùng tên `V...` ở đây, vì số phiên bản của dữ liệu mẫu sẽ chặn migration schema về sau.
2. **Chạy lại nhiều lần không lỗi, không sinh dòng trùng:** mọi câu `INSERT` có `ON CONFLICT (...) DO NOTHING` trên một cột duy nhất (email, mã hội viên, mã gói...). Không dùng id cố định; tra id bằng truy vấn con theo cột duy nhất.
3. **Không ghi mật khẩu trong file.** Mật khẩu tài khoản mẫu là mã băm bcrypt lấy từ biến môi trường qua placeholder của Flyway, ví dụ `${seed_password_hash}`. Khi viết file đầu tiên cần mật khẩu, khai báo `spring.flyway.placeholders.seed_password_hash: ${SEED_PASSWORD_HASH}` trong hai profile và thêm biến `SEED_PASSWORD_HASH` vào `.env.example` và Render. Tạo mã băm bcrypt bằng Docker (máy nào cũng có): `docker run --rm httpd:2.4-alpine htpasswd -bnBC 10 "" <mat-khau> | tr -d ':
'`. Kết quả dạng `$2y$10$...`, Spring Security đọc được. Trong `.env`, không đặt trong dấu nháy. Docker Compose có thể in cảnh báo, bỏ qua.
4. Dữ liệu là dữ liệu giả: tên, số điện thoại, email không thuộc người thật (dùng tên miền `example.com`). Repo công khai.
5. Có ít nhất một kiểm thử tích hợp chạy Flyway với cả `db/seed` để CI phát hiện lỗi SQL trong dữ liệu mẫu.

## Demo F15

Yêu cầu bảo lưu mẫu của hóa đơn `HD999002` do lễ tân tạo. Trước khi demo duyệt trên
staging, kiểm tra yêu cầu còn `PENDING`, gói còn `ACTIVE` và ngày bắt đầu bảo lưu
từ hôm nay (giờ Việt Nam) đến ngày hết hạn gói. Flyway chỉ nạp lại khi seed đổi.
Nếu ngày bắt đầu đã qua, quản lý từ chối yêu cầu cũ rồi lễ tân tạo yêu cầu mới
với ngày hợp lệ. Nếu gói đã hết hạn, chọn một gói đang hoạt động còn hạn.

## Demo F19

Đăng nhập bằng `an.f19@example.com` và mật khẩu demo của môi trường. An và Chi (CN01)
tập đủ 63 ngày tới hôm qua theo giờ Việt Nam. Dũng nghỉ các ngày 1, 14 và 15 hằng tháng, Hà tập
ngày chẵn, Lan tập ngày chia hết cho 3. Chi có hồ sơ hội viên chưa liên kết tài khoản.
Bình ở CN02 tập cách ngày. Ngày đầu tháng có thể xem tháng trước để thử đồng hạng 1, 1, 3.

Flyway nạp lịch theo ngày chạy seed. Trên database local/staging đã nạp seed, chạy từ
thư mục gốc trước buổi demo để cập nhật lịch (thay thông tin kết nối theo môi trường):

```sh
psql -h localhost -U gym -d gym_management -v ON_ERROR_STOP=1 -c "CALL refresh_f19_demo_checkins()"
```

Huy hiệu mẫu `BADGE_DEMO_DAYS_014` đã ngừng dùng. An vẫn thấy huy hiệu trong mục **Đã đạt**. Tài khoản hội viên chưa được cấp sẽ không thấy huy hiệu này trong mục đang tiến tới huy hiệu.

## Demo F13

Ca 08:00–16:00 ngày 18/11/2026 (giờ Việt Nam) của lễ tân `NV999002` tại `CN01` đã bị bỏ trước giờ bắt đầu. Ca này còn trong cơ sở dữ liệu để đối chiếu, nhưng không xuất hiện trong lịch ca hay ca của lễ tân.

## Nghiệm thu #374

**Nguyễn Phú Trọng (@trongnp-hust)** phụ trách chuẩn bị buổi PT trên staging. Sau khi
Flyway nạp `R__08_nghiem_thu_374.sql`, Trọng chạy lệnh dưới đây **vào ngày nghiệm thu
theo giờ Việt Nam**, ưu tiên trước buổi đầu lúc 08:00. Nếu chạy muộn, vẫn chuẩn bị
được dữ liệu trong ngày trước khi nhóm nghiệm thu. Ví dụ, nếu nạp seed tối 11/12
và nghiệm thu ngày 12/12 thì chạy lại sáng 12/12. Đổi host, user và tên database
theo cấu hình backend staging trên Render. `psql` sẽ nhắc nhập mật khẩu database.

```powershell
$env:PGSSLMODE = "require"
psql -h "<DB_HOST>" -p 5432 -U "<DB_USERNAME>" -d "<DB_NAME>" -W -v ON_ERROR_STOP=1 -c "CALL prepare_s3_50_pt();"
```

Mở lịch của `PT997371` và xác nhận hồ sơ `HV997373` có bốn buổi `BOOKED` lúc
08:00, 09:00, 10:00, 11:00 trong ngày. Đối chiếu thêm buổi `BOOKED` 13:00 ngày hôm
trước trong danh sách quá hạn của quản lý CN01. Trọng ghi ngày và mã buổi vào
checklist hoặc #374 để Đức Việt, Anh Tú và Gia Bảo chọn đúng dữ liệu. HLV chạy
sau khi buổi của mình đã bắt đầu và trước khi hết ngày.

Mỗi lượt theo ngày có thể tạo tối đa 5 buổi. Buổi cũ còn `BOOKED` tiếp tục giữ
lượt của gói PT. Khi gặp lỗi “gói PT thiếu buổi trống”, kiểm các buổi QA còn
`BOOKED` của `HV997373`. Hủy buổi chưa đến giờ nếu không cần dùng. Với buổi cũ
đã quá hạn, quản lý CN01 xử lý bằng ca xác nhận hoặc ghi vắng phù hợp. Nếu số
buổi trống vẫn dưới 5, chuẩn bị gói PT kế tiếp đang `ACTIVE` cho `HV997373`,
còn ít nhất 5 lượt trống và có hiệu lực từ ngày trước ngày chạy để có ca quá hạn.
Nếu gói cũ còn hiệu lực, kiểm tra gói mới đã được kích hoạt trước khi hẹn ngày
nghiệm thu. Sau đó chạy lại lệnh. Thủ tục giữ các buổi đã ghi kết quả.

Hóa đơn PT mẫu `HD997373` có cùng giờ tạo và giờ thanh toán là 07:00 ngày trước
khi nạp seed. Giao dịch QA này được tính vào doanh thu của ngày thanh toán.
Khi dùng staging cho buổi demo, Trọng và nhóm chốt dữ liệu #374 cần giữ để đối
chiếu. Dùng mã hội viên và ghi chú có nhãn QA để nhận diện các bản ghi của lượt thử.
