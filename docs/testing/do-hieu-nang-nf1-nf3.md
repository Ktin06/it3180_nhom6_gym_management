# Báo cáo đo hiệu năng phi chức năng NF1 & NF3 (S3-53)

- **Issue theo dõi:** [#341](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/341) (`S3-53 — Đo hiệu năng NF1, NF3`, gồm `F17 T049` và `F19 T044`)
- **Người thực hiện:** Bùi Trần Đức Việt (`@VietBTD306`)
- **Ngày đo:** 13/12/2026
- **Mã nguồn kiểm thử tự động:** `backend/src/test/java/vn/edu/hust/nhom6/gym/PerformanceNf1Nf3IntegrationTest.java`
- **Bằng chứng CI thực thi:** [GitHub Actions Run #49057458604 · Job Backend #150900940258](https://github.com/Ktin06/it3180_nhom6_gym_management/actions/runs/49057458604/job/150900940258) (`PASS`)

---

## 1. Cấu hình môi trường đo

| Thành phần | Thông số thực tế |
| --- | --- |
| Máy chủ chạy đo | GitHub Actions Runner (`ubuntu-latest`, `Linux amd64`) |
| CPU / Bộ nhớ JVM | `4 vCPU` · `MaxHeap = 3.996 MB` |
| Runtime | Java `21.0.13.1` · Spring Boot `4.1.2` |
| Cơ sở dữ liệu | PostgreSQL `16` (Docker container qua Testcontainers) |
| Tập dữ liệu nền | • **10.000 hội viên** (`HV970000`–`HV979999`, theo đúng dải `scripts/seed-nf1-members.sql`)<br>• **500 gói TIME** đang `ACTIVE` kèm lịch sử check-in phân bố cho bảng xếp hạng F19<br>• **100.000 dòng `audit_logs`** sinh bằng `generate_series`, rải đều 60 ngày gần nhất (`ANALYZE` đầy đủ) |
| Phương pháp đo | Khởi động làm nóng JVM/HikariCP (`warm-up`), đo bằng `System.nanoTime()` qua toàn bộ tầng Spring Security + Controller + Service + JPA/JDBC + PostgreSQL 16 (MockMvc). |

---

## 2. Kết quả đo NF1 & NF3

| Hạng mục | API / Kịch bản | Số mẫu (`n`) | Trung bình | p50 | p95 | Max | Ngưỡng yêu cầu | Kết luận |
| --- | --- | ---: | ---: | ---: | ---: | ---: | --- | --- |
| **NF1 · Tra cứu hội viên (10k)** | `GET /api/v1/members?keyword=...` (mã HV & SĐT) | 20 | 11,3 ms | 11 ms | 14 ms | 15 ms | `< 2.000 ms` | **Đạt** |
| **NF1 · Tra cứu quầy check-in (10k)** | `GET /api/v1/checkins/search-member?keyword=...` | 20 | 12,2 ms | 11 ms | 12 ms | 44 ms | `< 2.000 ms` | **Đạt** |
| **NF1 · Check-in thủ công (10k)** | `POST /api/v1/checkins` (trừ/kiểm gói + ghi lượt) | 20 | 25,4 ms | 19 ms | 32 ms | 134 ms | `< 2.000 ms` | **Đạt** |
| **NF1 · F17 T049 (100k `audit_logs`)** | `GET /api/v1/audit-logs` kỳ 31 ngày (token `SUPER_ADMIN`, `size=20`) | 20 | 17,2 ms | 17 ms | 19 ms | 22 ms | `< 2.000 ms` | **Đạt** |
| **NF1 · F19 T044 · Thành tích (10k)** | `GET /api/v1/me/achievements` (token `MEMBER`) | 20 | 12,0 ms | 10 ms | 16 ms | 37 ms | `< 2.000 ms` | **Đạt** |
| **NF1 · F19 T044 · Bảng xếp hạng (10k)** | `GET /api/v1/me/leaderboard` (token `MEMBER`) | 20 | 12,8 ms | 12 ms | 18 ms | 28 ms | `< 2.000 ms` | **Đạt** |
| **NF3 · 100 người dùng đồng thời** | 100 luồng bắn đồng thời (`CountDownLatch`) hỗn hợp `members`, `audit-logs`, `achievements`, `leaderboard` | 100 | 76,4 ms | 70 ms | 126 ms | 227 ms | 100% HTTP `200`, 0 lỗi, `< 2.000 ms` | **Đạt** (`100/100`, tổng thời gian hoàn thành cả batch `503 ms`) |

---

## 3. Nhận xét & Cách chạy lại

- Tất cả các chỉ số NF1 đều đạt xa dưới ngưỡng **2.000 ms** (p95 từ **12 ms đến 32 ms**, max cao nhất là check-in thủ công **134 ms**).
- Kịch bản NF3 với **100 người dùng gửi yêu cầu đồng thời** đạt tỷ lệ thành công **100/100 (HTTP 200, 0 lỗi)**, p95 = **126 ms**, max = **227 ms**, hoàn tất toàn bộ 100 request trong **503 ms**.
- **Chạy lại độc lập trên máy có Docker:**
  ```bash
  cd backend
  ./mvnw -B test -Dtest=PerformanceNf1Nf3IntegrationTest
  ```
