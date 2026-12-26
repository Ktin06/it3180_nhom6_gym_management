# Báo cáo Kiểm thử Tổng hợp — Hệ thống Web quản lý chuỗi phòng tập gym

- **Dự án:** Web quản lý chuỗi phòng tập gym — IT3180 Nhóm 6 (Đại học Bách khoa Hà Nội)
- **Mốc mã nguồn kiểm kê:** nhánh `main` tại commit `d97d4a4` (21/12/2026). Số file, số ca và số lỗi trong báo cáo đếm tại mốc này; kết quả đo hiệu năng, bảo mật, nghiệm thu giữ theo ngày chạy ghi ở từng mục
- **Cách đếm file kiểm thử:** backend đếm mọi file `.java` trong `backend/src/test/java/` (212), trong đó file tên kết thúc bằng `Test`, `Tests` hoặc `IT` là lớp kiểm thử (188), còn lại là lớp nền và lớp hỗ trợ; frontend đếm file `*.test.ts`, `*.test.tsx` trong `frontend/src/` (85)
- **Phạm vi kiểm thử:** 19/20 chức năng (`F1–F19`, đủ v1–v4), yêu cầu phi chức năng (`NF1, NF3, NF4, NF5, NF6`) và bảo mật (`S1–S7, S9–S10`). Chức năng `F20` (v5 — nhận diện khuôn mặt, kèm `NF2` và `S8`) hoãn theo kế hoạch quản trị rủi ro tiến độ.
- **Tài liệu gốc đối chiếu:** [Bản chốt phạm vi](../requirements/ban-chot-pham-vi.md) · [SRS tổng quan](../requirements/srs/srs-tong-quan.md) · [Quy chuẩn kiểm thử & mã truy vết](README.md) · [ADR 0012](../decisions/0012-quy-uoc-ma-truy-vet.md) · [Nghiệm thu chéo #374](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/374) · [Ảnh minh chứng #375](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/375)

---

## 1. Tóm tắt kết quả kiểm thử toàn dự án

| Hạng mục kiểm thử | Quy mô / Tiêu chí | Kết quả thực tế | Bằng chứng nguồn |
| --- | --- | --- | --- |
| **Truy vết yêu cầu (`UC → US → AC → TC`)** | 105 UC · 114 US · 815 AC | **815/815 AC có TC (100%)**, **1.927 TC**, 0 lỗi truy vết | [ma-tran-truy-vet.md](ma-tran-truy-vet.md) ([PR #540](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/540)) |
| **Kiểm thử tự động Backend (JUnit 5)** | Unit + Integration (Testcontainers PostgreSQL 16) | **212 file Java**, trong đó **188 lớp kiểm thử** (`./mvnw -B verify` xanh trên CI) | [`backend/src/test/java/`](../../backend/src/test/java/) |
| **Kiểm thử tự động Frontend (Vitest + E2E)** | Unit/UI + E2E Playwright phiên nhiều tab | **85 file Vitest** (791 ca) + **3 kịch bản E2E Playwright** | [`frontend/src/`](../../frontend/src/) · [`frontend/e2e/`](../../frontend/e2e/) |
| **Kiểm thử API (Postman / Newman)** | Phủ đủ F1–F19 | **20 collection** (**472 request**) + 1 environment + fixture S3-13 | [`postman/`](../../postman/) ([PR #427](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/427), [PR #460](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/460)) |
| **Hiệu năng & Tải (`NF1`, `NF3`)** | 10k HV, 100k `audit_logs`, 100 CCU (`p95 < 2.000 ms`) | **Đạt:** NF1 `p95 = 7–38 ms`; NF3 **100/100 HTTP 200**, `p95 = 211 ms` | [do-hieu-nang-nf1-nf3.md](do-hieu-nang-nf1-nf3.md) ([PR #461](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/461)) |
| **Giao diện Responsive (`NF4`)** | Khung `360×780` trên Chromium, Firefox, Edge | **Đạt:** Không cuộn ngang toàn trang; đã sửa **3/3 lỗi** | [kiem-giao-dien-nf4.md](kiem-giao-dien-nf4.md) ([PR #445](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/445)–[#447](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/447)) |
| **Sao lưu CSDL hằng ngày (`NF5`)** | Tự động hằng ngày + kiểm tra toàn vẹn | **Đạt:** Workflow 18:00 VN hằng ngày + `pg_restore --list` & SHA-256 | [nf5-neon-backup.md](nf5-neon-backup.md) ([PR #458](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/458)) |
| **Phân quyền & Cô lập chi nhánh (`S3`, `F18`)** | 4 trục kiểm tra trên toàn bộ F1–F19 | **Đạt 162/162 API (100%)** sau khi sửa 4/4 lỗi | [kiem-thu-phan-quyen-chi-nhanh.md](kiem-thu-phan-quyen-chi-nhanh.md) ([PR #439](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/439)) |
| **Quét bảo mật (`S10`)** | `npm audit`, OWASP Dependency-Check, Header | **Đạt*:** Frontend **0 lỗ hổng**, đủ CSP/DENY/nosniff; BE còn 2 CVE trong Swagger UI, chưa có bản vá ([#457](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/457)) | [PR #449](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/449) |
| **Tổng hợp lỗi (`type:bug`)** | Toàn bộ vòng đời dự án | **22/22 bug đã sửa và đóng** (**0 bug mở**) | [Danh sách bug trên GitHub](https://github.com/Ktin06/it3180_nhom6_gym_management/issues?q=is%3Aissue+label%3Atype%3Abug) |
| **Nghiệm thu chéo & Minh chứng Staging** | F1–F19 trên staging chung | **Hoàn tất:** Issue [#374](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/374) & [#375](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/375) (105 ảnh) đều đã **ĐÓNG** 14/12 | [s3-50-phan-cong-nghiem-thu.md](s3-50-phan-cong-nghiem-thu.md) · [`docs/guides/evidence/`](../guides/evidence/) |

---

## 2. Chiến lược kiểm thử, Công cụ & Dữ liệu mẫu

### 2.1. Bốn tầng kiểm thử tự động & Pipeline CI
- **Tầng 1 — Kiểm thử đơn vị Backend (JUnit 5 + Mockito):** Kiểm thử tách lớp các quy tắc nghiệp vụ, validation, chuyển trạng thái, tính lương/hoa hồng, tính chuỗi ngày tập (streak) và xử lý ngoại lệ.
- **Tầng 2 — Kiểm thử tích hợp Backend (Testcontainers PostgreSQL 16):** Chạy trên CSDL PostgreSQL 16 thật cùng toàn bộ 48 migration Flyway (`ddl-auto: validate`), xác minh ràng buộc `CHECK`, chỉ mục duy nhất `NULLS NOT DISTINCT`, khóa lạc quan `@Version` và khóa bi quan `SELECT ... FOR UPDATE` (`NF6`).
- **Tầng 3 — Kiểm thử giao diện & E2E (Vitest 5 + Testing Library + Playwright):** 85 file Vitest kiểm tra hiển thị theo vai trò, form validation và xử lý phiên; 3 kịch bản Playwright kiểm thử đồng bộ phiên đăng nhập/đăng xuất giữa nhiều tab trình duyệt thật (chạy tự động trong job `auth-tabs` của [`.github/workflows/ci.yml`](../../.github/workflows/ci.yml)).
- **Tầng 4 — Kiểm thử API & Staging (Postman + Newman):** 20 bộ collection (472 request) trong [`postman/`](../../postman/) chạy qua [`scripts/test-postman.ps1`](../../scripts/test-postman.ps1).

### 2.2. Nguồn dữ liệu kiểm thử (Test Data)
1. **Seed chuẩn theo môi trường:** [`backend/src/main/resources/db/seed/`](../../backend/src/main/resources/db/seed/) (gồm `R__08_nghiem_thu_374.sql` cung cấp đủ tài khoản mẫu cho 6 vai trò và 2 chi nhánh `CN01`/`CN02`).
2. **Dữ liệu đo tải NF1/NF3:** [`scripts/seed-nf1-members.sql`](../../scripts/seed-nf1-members.sql) (10.000 hội viên `HV970000`–`HV979999`, 100.000 dòng `audit_logs`, 100 JWT độc lập).
3. **Fixture bổ sung Postman:** [`postman/fixtures/s3-13-missing-cases.sql`](../../postman/fixtures/s3-13-missing-cases.sql) (nạp dữ liệu biên F13, F19 và 6 ca bổ sung).
4. **Dữ liệu giả lập Frontend:** Mock API dùng trong giai đoạn phát triển song song theo hợp đồng `specs/*/contracts/api.md`.

---

## 3. Kết quả Ma trận truy vết yêu cầu (`UC → US → AC → TC`)

Trích xuất tự động từ [`docs/testing/ma-tran-truy-vet.md`](ma-tran-truy-vet.md) bằng lệnh `node scripts/export-truy-vet.cjs --check` tại mốc `d97d4a4` ngày 21/12/2026 ([PR #540](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/540)):

| Nhóm Version | Chức năng | Số UC | Số US | Tổng AC | AC đã có TC | AC chưa có TC | Tổng TC |
| --- | --- | ---: | ---: | ---: | ---: | ---: | ---: |
| **v1** (Vận hành quầy) | F1–F6 | 31 | 33 | 214 | 214 | 0 | 674 |
| **v2** (Hội viên, Lớp, PT, Thông báo) | F7–F10 | 26 | 25 | 187 | 187 | 0 | 553 |
| **v3** (Vận hành nâng cao) | F11–F17 | 36 | 43 | 330 | 330 | 0 | 551 |
| **v4** (Đa chi nhánh & Gamification) | F18–F19 | 12 | 13 | 84 | 84 | 0 | 149 |
| **Tổng cộng** | **F1–F19 (19/20)** | **105** | **114** | **815** | **815 (100%)** | **0** | **1.927** |

- **Kiểm tra toàn vẹn truy vết:** `0` TC trỏ sai AC, `0` mã AC bị trùng trong SRS, `0` US không thuộc UC nào.

---

## 4. Kết quả Kiểm thử Phi chức năng (`NF1–NF6`)

### 4.1. Đo hiệu năng & tải đồng thời (`NF1`, `NF3`)
Nguồn chi tiết: [do-hieu-nang-nf1-nf3.md](do-hieu-nang-nf1-nf3.md) · Mã kiểm thử: [`PerformanceNf1Nf3IntegrationTest.java`](../../backend/src/test/java/vn/edu/hust/nhom6/gym/PerformanceNf1Nf3IntegrationTest.java) · Môi trường: GitHub Actions (`4 vCPU`, Java 21, PostgreSQL 16 Testcontainers).

| Hạng mục | Kịch bản đo | Số mẫu | Trung bình | p50 | p95 | Max | Tiêu chí | Kết luận |
| --- | --- | ---: | ---: | ---: | ---: | ---: | --- | --- |
| **NF1** | Tải danh sách 10.000 hội viên (`size=20`, page đầu/giữa/cuối) | 18 | 16,6 ms | 14 ms | **38 ms** | 38 ms | `p95 < 2.000 ms` | **Đạt** |
| **NF1** | Tra cứu hội viên theo mã HV / SĐT (10k) | 20 | 6,3 ms | 6 ms | **7 ms** | 11 ms | `p95 < 2.000 ms` | **Đạt** |
| **NF1** | Tra cứu quầy check-in (`search-member`, 10k) | 20 | 8,1 ms | 7 ms | **10 ms** | 34 ms | `p95 < 2.000 ms` | **Đạt** |
| **NF1** | Check-in thủ công (`POST /api/v1/checkins`) | 20 | 17,0 ms | 11 ms | **16 ms** | 114 ms | `p95 < 2.000 ms` | **Đạt** |
| **NF1** | Lọc 100.000 dòng `audit_logs` kỳ 31 ngày (F17) | 20 | 15,1 ms | 15 ms | **19 ms** | 20 ms | `p95 < 2.000 ms` | **Đạt** |
| **NF1** | Thành tích & Bảng xếp hạng hội viên (F19, 10k) | 20 | 7,1 ms | 6 ms | **8 ms** | 36 ms | `p95 < 2.000 ms` | **Đạt** |
| **NF3** | **100 người dùng đồng thời** (100 tài khoản & 100 JWT độc lập) | 100 | 100,5 ms | 95 ms | **211 ms** | 249 ms | 100% HTTP 200, 0 lỗi | **Đạt** (batch 347 ms) |

### 4.2. Các yêu cầu phi chức năng khác (`NF2`, `NF4`, `NF5`, `NF6`)
- **`NF2` (Nhận diện khuôn mặt `< 3s`):** Chưa nghiệm thu do `F20` (v5) được hoãn theo kế hoạch.
- **`NF4` (Responsive từ `360px`):** Đã kiểm tra toàn bộ màn hình cho đủ 6 vai trò ở khung `360×780` trên Chromium 158, Firefox 159 và Edge 158 ([kiem-giao-dien-nf4.md](kiem-giao-dien-nf4.md)). Không có màn hình nào cuộn ngang toàn trang; cả 3 lỗi phát hiện (`#435`, `#436`, `#437`) đều đã được sửa và merge ([PR #445](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/445), [PR #446](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/446), [PR #447](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/447)).
- **`NF5` (Sao lưu CSDL tự động hằng ngày):** Đã triển khai workflow [`.github/workflows/neon-backup.yml`](../../.github/workflows/neon-backup.yml) chạy lúc **18:00 giờ Việt Nam** mỗi ngày, xuất `pg_dump` lên Neon Object Storage, kiểm tra danh mục bằng `pg_restore --list` và đối chiếu checksum SHA-256 ([nf5-neon-backup.md](nf5-neon-backup.md)).
- **`NF6` (Khóa giao dịch chống vượt sĩ số & trùng lịch):** Đã kiểm chứng qua kiểm thử tích hợp đa luồng Testcontainers sử dụng `@Version` và `SELECT ... FOR UPDATE` khóa theo thứ tự cố định `members → class_sessions/staff`.

---

## 5. Kết quả Kiểm thử Bảo mật (`S1–S10`) & Phân quyền Chi nhánh (`S3-55`)

### 5.1. Ma trận phân quyền theo chi nhánh & hội viên (`S3-55`)
Nguồn chi tiết: [kiem-thu-phan-quyen-chi-nhanh.md](kiem-thu-phan-quyen-chi-nhanh.md) · Mã kiểm thử: [`BranchAuthorizationMatrixIntegrationTest.java`](../../backend/src/test/java/vn/edu/hust/nhom6/gym/feature/branch/BranchAuthorizationMatrixIntegrationTest.java) ([PR #439](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/439)).

- **Phạm vi:** Rà soát toàn bộ **162/162 API endpoint** của `F1–F19` theo 4 trục: (1) Nhân viên CN B truy cập dữ liệu CN A; (2) Nhân viên giả mạo tham số `branchId`; (3) Quyền Chủ chuỗi `SUPER_ADMIN`; (4) Cô lập giữa các hội viên & chi nhánh ngừng hoạt động (`BR-F18-03`).
- **Kết quả:** Đạt **162/162 API (100%)** sau khi phát hiện và sửa triệt để 4 lỗi (`#440`–`#443` qua [PR #444](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/444), [PR #451](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/451), [PR #452](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/452)). Ngoại lệ phục vụ liên chi nhánh (`BR-F18-07`) được khóa chặt đúng 3 điểm: xem ảnh đại diện (`F2`), check-in (`F4`) và đặt/xem/hủy lớp hộ (`F8`).

### 5.2. Quét lỗ hổng bảo mật (`S10`) & Kiểm soát an toàn (`S1–S9`)
- **`S1–S7, S9`:** Đều đạt và có kiểm thử tự động chứng minh (bcrypt, JWT 15p + cookie `HttpOnly; Secure; SameSite=Strict`, khóa 15p sau 5 lần sai, Bean Validation + JPA tham số hóa, bí mật qua biến môi trường, tính tiền phía server, ghi `audit_logs`). `S8` gắn với `F20` (v5).
- **`S10` ([PR #449](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/449)):**
  - **Frontend:** Nâng cấp `cross-spawn` và `minimatch` → `npm audit` và `npm audit --omit=dev` báo **0 lỗ hổng**.
  - **Header HTTP bảo mật:** Đã bổ sung `Content-Security-Policy`, `X-Frame-Options: DENY` và `X-Content-Type-Options: nosniff` trong [`frontend/vercel.json`](../../frontend/vercel.json).
  - **Backend (OWASP Dependency-Check):** Nâng Springdoc lên `3.2.1` giảm từ 5 xuống còn **2 CVE** (`CVE-2026-144292` High, `CVE-2026-140391` Medium) thuộc bundle `DOMPurify 3.4.17` trong Swagger UI WebJar. Swagger UI đang bật ở mọi môi trường (local và staging), không chỉ staging. Hai CVE này **chưa có bản vá**: Springdoc mới nhất `3.3.0` (Swagger UI `5.36.0`) vẫn chứa DOMPurify `3.4.17` ([rà lại 21/12 ở #457](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/457#issuecomment-7890853681)). Theo dõi trong [`backend/pom.xml`](../../backend/pom.xml) và [#457](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/457); nếu chạy production trước khi có bản vá thì tắt Swagger UI.

---

## 6. Tổng hợp Lỗi (`type:bug`) đã phát hiện & khắc phục

Toàn bộ **22/22 issue lỗi** (`type:bug`) trên GitHub đã được xử lý, bổ sung kiểm thử hồi quy và đóng (**0 lỗi mở** tại mốc `d97d4a4`):

| Issue | Phân hệ | Mô tả lỗi | Mức độ | PR khắc phục | Trạng thái |
| --- | --- | --- | :---: | --- | :---: |
| [#104](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/104) | F1 | Refresh token dùng được 2 lần khi gửi đồng thời | Medium | Đã sửa & kiểm thử đồng thời | Đóng |
| [#112](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/112) | F1 | Hai tab cùng làm mới phiên bị đăng xuất cả hai | Medium | [PR #235](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/235) (+ E2E Playwright) | Đóng |
| [#113](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/113) | F1 | Một số điểm nhỏ giao diện đăng ký/đăng nhập sau review #80 | Low | Đã sửa | Đóng |
| [#435](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/435) | F12 | Bảng kho `M-12a` bị cột Thao tác che ở `360px` | Medium | [PR #445](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/445) | Đóng |
| [#436](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/436) | F3 | Bảng gói tập `/packages` bị cột Thao tác che ở `360px` | Low | [PR #446](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/446) | Đóng |
| [#437](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/437) | F8 | Tiêu đề danh sách buổi lớp ở `M-05` bị cắt ở `360px` | Low | [PR #447](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/447) | Đóng |
| [#440](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/440) | F8 | `GET /api/v1/class-types` chưa chặn `403` với quản lý chi nhánh `INACTIVE` | Medium | [PR #452](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/452) | Đóng |
| [#441](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/441) | F8 | Hội viên tự đặt lớp chưa chặn chi nhánh `INACTIVE` | Medium | [PR #452](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/452) | Đóng |
| [#442](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/442) | F9 | Hội viên vẫn xem lịch rảnh & đặt PT với HLV chi nhánh `INACTIVE` / `DISABLED` | Medium | [PR #444](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/444) | Đóng |
| [#443](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/443) | F13 | Tính lương tháng ghi đè dòng `DRAFT` của chi nhánh cũ sau khi chuyển chi nhánh | Low | [PR #451](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/451) | Đóng |
| [#455](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/455) | F8/F18 | Màn `M-05` chưa cho lễ tân CN02 tìm & đặt lớp hộ hội viên CN01 có gói toàn chuỗi | Medium | [PR #456](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/456) | Đóng |
| [#457](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/457) | S10 | Theo dõi nâng cấp `DOMPurify` trong Swagger UI sau đợt quét S3-52 | Low | [PR #449](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/449) (đã ghi chú theo dõi) | Đóng |
| [#468](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/468) | F16 | Tab Tỷ lệ giữ chân: dòng tổng trống nhãn Loại gói | Medium | [PR #475](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/475) | Đóng |
| [#473](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/473) | F8 | Thẻ buổi học và form sửa sức chứa ở `M-04` không cho quản lý thấy sĩ số hiện tại | Low | [PR #481](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/481) | Đóng |
| [#474](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/474) | F9 | Tab Nhật ký tập không hiện lại nhật ký đã ghi sau khi tải lại trang | Low | [PR #479](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/479) | Đóng |
| [#483](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/483) | F3/F4/F5/F15 | Bảo lưu, chuyển nhượng, trang hóa đơn và câu báo chi nhánh | High | [PR #503](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/503), [PR #504](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/504), [PR #505](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/505), [PR #506](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/506), [PR #521](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/521), [PR #525](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/525) | Đóng |
| [#484](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/484) | F1/F2/F9/F13/F17 | Hồ sơ hội viên, câu báo lỗi, ca làm, lương và nhật ký | High | [PR #507](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/507), [PR #508](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/508), [PR #509](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/509), [PR #510](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/510), [PR #511](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/511), [PR #512](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/512), [PR #513](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/513) | Đóng |
| [#485](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/485) | F7/F9/F18/F19 | Buổi tập với huấn luyện viên, cổng hội viên và trang theo chi nhánh | High | [PR #522](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/522), [PR #523](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/523), [PR #524](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/524), [PR #526](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/526), [PR #527](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/527), [PR #529](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/529), [PR #531](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/531) | Đóng |
| [#486](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/486) | F6/F16 | Dashboard, nút Gia hạn và báo cáo | High | [PR #501](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/501), [PR #502](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/502), [PR #530](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/530), [PR #535](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/535) | Đóng |
| [#491](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/491) | F11/F18 | Trang lớp và bảo lưu theo ô chọn chi nhánh; SRS F11 và Postman | Medium | [PR #516](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/516), [PR #520](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/520), [PR #532](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/532) | Đóng |
| [#492](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/492) | F12 | Trang kho theo ô chọn chi nhánh; SRS F12 và mã kiểm thử trùng | Medium | [PR #518](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/518), [PR #528](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/528), [PR #540](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/540) | Đóng |
| [#493](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/493) | F8/F11/F14 | Số lẻ bị cắt, lịch lớp và chi nhánh đã ngừng | Medium | [PR #496](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/496), [PR #497](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/497), [PR #498](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/498), [PR #499](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/499) | Đóng |

*(Ngoài ra đã xử lý bổ sung timeout & trạng thái `FAILED` cho `BrevoEmailSender` F10 tại [PR #287](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/287) và cập nhật assertion scope Postman F16 tại [PR #460](https://github.com/Ktin06/it3180_nhom6_gym_management/pull/460).)*

---

## 7. Bằng chứng thực thi, Nghiệm thu chéo & Kiểm tra hồi quy

- **Nghiệm thu chéo trên Staging (`S3-50`):** Thực hiện theo bảng phân công [s3-50-phan-cong-nghiem-thu.md](s3-50-phan-cong-nghiem-thu.md) cho cả 8 thành viên trên môi trường staging chung; issue điều phối [#374](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/374) đã **ĐÓNG** ngày 14/12/2026.
- **Gửi email thật qua Brevo (F1, F2, F10):** người nghiệm thu nhận được thư thật trên hộp thư cá nhân từ staging: thư đặt lại mật khẩu ([#121, Thái Hùng Lân, 13/12](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/121#issuecomment-7658297688), AC-F1.5.1-01, 06), thư kích hoạt tài khoản ([#124, Thái Hùng Lân](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/124#issuecomment-7658306953); [#124, Phạm Gia Bảo, 14/12](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/124#issuecomment-7696097881)), thư nhắc gói sắp hết hạn gửi lúc 05:31 sau giờ mở cửa CN01 ([#170, Thái Hùng Lân](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/170#issuecomment-7658318224)). Bằng chứng là bình luận ghi giờ gửi, giờ nhận; không có ảnh chụp thư vì thư chứa email cá nhân và liên kết có token.
- **Bộ ảnh minh chứng Staging (`S3-40`):** **105 ảnh chụp toàn màn hình** kèm mốc thời gian Việt Nam cho đầy đủ luồng nghiệp vụ `F1–F19` lưu tại issue [#375](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/375) (đã **ĐÓNG** ngày 14/12/2026).
- **Bằng chứng tích hợp F2–F3 & Sprint 1:** 5 tệp JSON kết quả chạy staging/live ngày 15/11 tại [`docs/guides/evidence/`](../guides/evidence/) và báo cáo bàn giao [`report/BaoCaoSprint1/ban-giao-sprint-1.md`](../../report/BaoCaoSprint1/ban-giao-sprint-1.md).
- **Tài liệu chuẩn bị hồi quy (Regression Checklist):**
  1. Checklist tự review PR: [`docs/guides/checklist-review.md`](../guides/checklist-review.md)
  2. Ma trận truy vết 815 AC / 1.927 TC: [`docs/testing/ma-tran-truy-vet.md`](ma-tran-truy-vet.md)
  3. Kịch bản chạy thử `quickstart.md` trong 9 bộ Spec Kit: [`specs/`](../../specs/)

---

## 8. Kết luận & Kiến nghị

1. **Kết luận:** Hệ thống đạt đầy đủ tiêu chuẩn chất lượng để bàn giao và bảo vệ cuối kỳ đối với toàn bộ phạm vi cam kết **19/20 chức năng (`F1–F19`)**: **100% độ phủ AC (815/815)**, **0 lỗi truy vết**, **0 lỗi `type:bug` còn mở**, **162/162 API cô lập chi nhánh**, hiệu năng `NF1/NF3` vượt xa ngưỡng (`p95` 7–211 ms vs 2.000 ms), responsive `360px` (`NF4`) và sao lưu tự động hằng ngày (`NF5`).
2. **Kiến nghị vận hành tiếp theo:**
   - Tắt Swagger UI trên môi trường production (hoặc nâng Springdoc ngay khi có bản chứa `DOMPurify >= 3.5.0`).
   - Diễn tập khôi phục định kỳ từ tệp `.dump` sao lưu Neon (`NF5`) theo hướng dẫn tại [nf5-neon-backup.md](nf5-neon-backup.md).
   - Bổ sung kiểm thử `NF2` và `S8` khi nhóm triển khai phiên bản v5 (`F20` — nhận diện khuôn mặt).
