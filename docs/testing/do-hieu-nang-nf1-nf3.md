# Báo cáo đo hiệu năng phi chức năng NF1 & NF3 (S3-53)

- **Issue theo dõi:** [#341](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/341) (`S3-53 — Đo hiệu năng NF1, NF3`, gồm `F17 T049` và `F19 T044`)
- **Người thực hiện:** Bùi Trần Đức Việt (`@VietBTD306`)
- **Ngày đo:** 13/12/2026
- **Mã nguồn kiểm thử tự động:** `backend/src/test/java/vn/edu/hust/nhom6/gym/PerformanceNf1Nf3IntegrationTest.java`
- **Bằng chứng CI thực thi:** [GitHub Actions Run #49075734345 · Job Backend #150959257353](https://github.com/Ktin06/it3180_nhom6_gym_management/actions/runs/49075734345/job/150959257353) (`PASS`, toàn bộ workflow CI xanh)

---

## 1. Cấu hình môi trường đo

| Thành phần | Thông số thực tế |
| --- | --- |
| Máy chủ chạy đo | GitHub Actions Runner (`ubuntu-latest`, `Linux amd64`) |
| CPU / Bộ nhớ JVM | `4 vCPU` · `MaxHeap = 3.996 MB` |
| Runtime | Java `21.0.13.1` · Spring Boot `4.1.2` |
| Cơ sở dữ liệu | PostgreSQL `16` (Docker container qua Testcontainers) |
| Tập dữ liệu nền | • **10.000 hội viên** (`HV970000`–`HV979999`, theo đúng dải `scripts/seed-nf1-members.sql`)<br>• **100 tài khoản độc lập** (`10 SUPER_ADMIN`, `20 RECEPTIONIST`, `70 MEMBER` gắn 70 hồ sơ khác nhau) với **100 JWT token riêng biệt**<br>• **500 gói TIME** đang `ACTIVE` kèm lịch sử check-in phân bố cho bảng xếp hạng F19<br>• **100.000 dòng `audit_logs`** sinh bằng `generate_series`, rải đều 60 ngày gần nhất (`ANALYZE` đầy đủ) |
| Phương pháp đo & tiêu chí | Khởi động làm nóng JVM/HikariCP (`warm-up`), đo bằng `System.nanoTime()` qua toàn bộ tầng Spring Security + Controller + Service + JPA/JDBC + PostgreSQL 16 (MockMvc). Tiêu chí đánh giá thống nhất giữa mã kiểm thử và báo cáo: **`p95 < 2.000 ms`** cho mọi kịch bản NF1 và NF3 (kèm theo dõi `max` thực đo và tỷ lệ lỗi `0%`). |

---

## 2. Kết quả đo NF1 & NF3

| Hạng mục | API / Kịch bản | Số mẫu (`n`) | Trung bình | p50 | p95 | Max | Tiêu chí | Kết luận |
| --- | --- | ---: | ---: | ---: | ---: | ---: | --- | --- |
| **NF1 · Tải trang danh sách hội viên (10k)** | `GET /api/v1/members?page=0/250/499&size=20` (không `keyword`, kiểm `totalElements=10.000`, `content.length=20`) | 18 | 16,6 ms | 14 ms | 38 ms | 38 ms | `p95 < 2.000 ms` | **Đạt** |
| **NF1 · Tra cứu hội viên (10k)** | `GET /api/v1/members?keyword=...` (mã HV & SĐT) | 20 | 6,3 ms | 6 ms | 7 ms | 11 ms | `p95 < 2.000 ms` | **Đạt** |
| **NF1 · Tra cứu quầy check-in (10k)** | `GET /api/v1/checkins/search-member?keyword=...` | 20 | 8,1 ms | 7 ms | 10 ms | 34 ms | `p95 < 2.000 ms` | **Đạt** |
| **NF1 · Check-in thủ công (10k)** | `POST /api/v1/checkins` (trừ/kiểm gói + ghi lượt) | 20 | 17,0 ms | 11 ms | 16 ms | 114 ms | `p95 < 2.000 ms` | **Đạt** |
| **NF1 · F17 T049 (100k `audit_logs`)** | `GET /api/v1/audit-logs` kỳ 31 ngày (token `SUPER_ADMIN`, `size=20`) | 20 | 15,1 ms | 15 ms | 19 ms | 20 ms | `p95 < 2.000 ms` | **Đạt** |
| **NF1 · F19 T044 · Thành tích (10k)** | `GET /api/v1/me/achievements` (token `MEMBER`) | 20 | 7,5 ms | 6 ms | 8 ms | 36 ms | `p95 < 2.000 ms` | **Đạt** |
| **NF1 · F19 T044 · Bảng xếp hạng (10k)** | `GET /api/v1/me/leaderboard` (token `MEMBER`) | 20 | 6,6 ms | 6 ms | 8 ms | 10 ms | `p95 < 2.000 ms` | **Đạt** |
| **NF3 · 100 người dùng độc lập đồng thời** | 100 luồng với 100 tài khoản & 100 JWT token riêng biệt (`CountDownLatch`, timeout `30s`) hỗn hợp `members` (phân trang + tra cứu), `audit-logs`, `achievements`, `leaderboard` | 100 | 100,5 ms | 95 ms | 211 ms | 249 ms | 100% HTTP `200`, 0 lỗi, `p95 < 2.000 ms` | **Đạt** (`100/100`, tổng thời gian hoàn thành cả batch `347 ms`) |

---

## 3. Nhận xét & Cách chạy lại

- Tất cả các kịch bản NF1 (gồm cả tải trang đầu/giữa/cuối danh sách 10.000 hội viên không truyền `keyword`, tra cứu, check-in thủ công, 100.000 dòng `audit_logs` 31 ngày và F19) đều đạt xa dưới ngưỡng `p95 < 2.000 ms` (`p95` từ **7 ms đến 38 ms**, `max` cao nhất là check-in thủ công **114 ms**).
- Kịch bản NF3 với **100 người dùng độc lập đồng thời** (100 tài khoản & 100 JWT token khác nhau) đạt **100/100 HTTP 200 (0 lỗi)**, `p95 = 211 ms`, `max = 249 ms`, hoàn tất cả 100 request trong **347 ms**.
- **Chạy lại độc lập trên máy có Docker:**
  ```bash
  cd backend
  ./mvnw -B test -Dtest=PerformanceNf1Nf3IntegrationTest
  ```
