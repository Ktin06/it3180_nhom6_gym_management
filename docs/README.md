# Tài liệu dự án

Mục lục thư mục `docs/`. Khi các tài liệu mâu thuẫn nhau, thứ tự ưu tiên là: bản chốt phạm vi (nghiệp vụ) → `erd-v2.dbml` (dữ liệu) → ADR (quyết định) → các tài liệu khác.

## Yêu cầu – [requirements/](requirements/)

| Tài liệu | Nội dung |
| --- | --- |
| [ban-chot-pham-vi.md](requirements/ban-chot-pham-vi.md) | **Bản chuẩn** về phạm vi, 20 chức năng, 5 version, quy tắc nghiệp vụ, yêu cầu phi chức năng |
| [boi-canh-de-tai.md](requirements/boi-canh-de-tai.md) | Tóm tắt đề tài, thành viên, các quyết định chính |
| [srs/srs-tong-quan.md](requirements/srs/srs-tong-quan.md) | SRS tổng quan: bối cảnh và quy trình hiện tại, phạm vi, 6 vai trò, NF1–NF6, S1–S10 và nguồn tham khảo |
| [srs/](requirements/srs/) | Đặc tả use case chi tiết theo chức năng và mẫu dùng chung |
| [Bảng truy vết yêu cầu](requirements/srs/bang-truy-vet-yeu-cau.md) | Truy vết hai chiều giữa chức năng, use case và bảng ERD, kèm trạng thái các điểm cần đồng bộ |

## Thiết kế – [design/](design/)

| Tài liệu | Nội dung |
| --- | --- |
| [erd/erd-v2.dbml](design/erd/erd-v2.dbml) | **Bản chuẩn** của ERD (40 bảng, 8 nhóm); dán vào dbdiagram.io để xem sơ đồ |
| [erd/thiet-ke-du-lieu.md](design/erd/thiet-ke-du-lieu.md) | Giải thích thiết kế dữ liệu, quy ước, ràng buộc cần kiểm thử |
| [erd/tu-dien-du-lieu.md](design/erd/tu-dien-du-lieu.md) | Từ điển đủ 40 bảng, 426 cột, khóa, chỉ mục và ghi chú từ DBML |
| [erd/xuat-ban-erd.md](design/erd/xuat-ban-erd.md) | Bản xuất dbdiagram.io PDF/PNG và hình theo nhóm; cách tái tạo và đưa vào báo cáo LaTeX |
| [function/](design/function/) | Sơ đồ phân cấp chức năng ([ADR 0009](decisions/0009-bo-so-do-phan-tich-thiet-ke.md)): bản tổng quát (hệ thống → 5 version → F1–F20) và bốn bản chi tiết v1, v2, v3, v4–v5 tới từng use case |
| [use-case/](design/use-case/) | 7 sơ đồ use case: bản tổng quát và một bản cho mỗi vai trò |
| [class/](design/class/) | Sơ đồ lớp phân tích F1–F10 và bộ 11 sơ đồ lớp thiết kế theo gói backend F1–F19 (khớp mã nguồn đã đóng băng) |
| [sequence/](design/sequence/) | Sơ đồ tuần tự cho 5 luồng chính: đăng nhập, bán gói tại quầy, check-in tại quầy, đặt chỗ lớp nhóm, đặt buổi PT |
| [activity/](design/activity/) | Sơ đồ hoạt động cho 3 luồng: check-in, đặt chỗ lớp nhóm, đặt lịch PT |
| [wireframe/](design/wireframe/) | Wireframe các màn F1–F9 và [quy ước giao diện](design/wireframe/quy-uoc-giao-dien.md) |

Sơ đồ UML và wireframe vẽ bằng draw.io (trong VS Code dùng tiện ích *Draw.io Integration*), lưu dạng `.drawio.svg` trong thư mục tương ứng, tên file chữ thường không dấu nối gạch ngang (ví dụ `wireframe/check-in-tai-quay.drawio.svg`). File này vừa mở ra sửa được bằng draw.io, vừa xem ngay trên GitHub và chèn được vào báo cáo LaTeX.

## Quyết định kiến trúc (ADR) – [decisions/](decisions/)

| Số | Quyết định |
| --- | --- |
| [0000](decisions/0000-mau-adr.md) | Mẫu ADR |
| [0001](decisions/0001-cong-nghe.md) | Công nghệ: React + Spring Boot + PostgreSQL + Flyway, kèm phiên bản |
| [0002](decisions/0002-phat-trien-tang-dan-5-version.md) | Phát triển tăng dần theo 5 version |
| [0003](decisions/0003-danh-sach-cho-tu-dong-dua-vao-lop.md) | Danh sách chờ tự động đưa vào lớp (đã thay thế bởi 0010) |
| [0004](decisions/0004-thanh-toan-chi-tai-quay.md) | Thanh toán chỉ tại quầy |
| [0005](decisions/0005-erd-v2.md) | Thiết kế dữ liệu ERD bản 2 |
| [0006](decisions/0006-git-workflow.md) | Quy trình Git: main + nhánh tính năng, squash merge |
| [0007](decisions/0007-cau-truc-ma-nguon.md) | Cấu trúc mã nguồn: đóng gói theo chức năng |
| [0008](decisions/0008-goi-api-cung-domain.md) | Gọi API cùng domain qua proxy của Vercel (cookie refresh token) |
| [0009](decisions/0009-bo-so-do-phan-tich-thiet-ke.md) | Bộ 8 loại sơ đồ UML cho phân tích và thiết kế, không dùng DFD |
| [0010](decisions/0010-danh-sach-cho-tu-dong-dua-vao-lop-ban-2.md) | Danh sách chờ tự động đưa vào lớp, bản 2 (đã thay thế bởi 0014) |
| [0011](decisions/0011-anh-dai-dien-luu-trong-postgresql.md) | Ảnh đại diện hội viên lưu trong PostgreSQL |
| [0012](decisions/0012-quy-uoc-ma-truy-vet.md) | Quy ước mã truy vết Chức năng → UC → US → AC → TC |
| [0013](decisions/0013-gui-email-qua-brevo.md) | Gửi email qua API HTTPS của Brevo |
| [0014](decisions/0014-bo-danh-sach-cho-lop-hoc-nhom.md) | Bỏ danh sách chờ lớp học nhóm: còn chỗ thì đặt, đầy là hết chỗ |
| [0015](decisions/0015-sprint-3-khong-tao-issue-user-story.md) | Sprint 3 không tạo issue user story; user story F11–F19 nằm trong `specs/` |

## Khác

| Thư mục | Nội dung |
| --- | --- |
| [meetings/](meetings/) | Biên bản họp ([mẫu](meetings/0000-mau-bien-ban.md)) |
| [plans/](plans/) | Kế hoạch và tiến độ: [Sprint 1](plans/sprint-1-tien-do.md), [Sprint 2](plans/sprint-2-ke-hoach.md), [Sprint 3](plans/sprint-3-ke-hoach.md) |
| [testing/](testing/) | **[Báo cáo kiểm thử tổng hợp](testing/bao-cao-kiem-thu-tong-hop.md)**, [quy ước mã kiểm thử](testing/README.md), [ma trận truy vết](testing/ma-tran-truy-vet.md), kết quả đo [hiệu năng](testing/do-hieu-nang-nf1-nf3.md), [giao diện 360px](testing/kiem-giao-dien-nf4.md), [phân quyền chi nhánh](testing/kiem-thu-phan-quyen-chi-nhanh.md) và [sao lưu](testing/nf5-neon-backup.md) |
| [guides/cai-dat-moi-truong.md](guides/cai-dat-moi-truong.md) | Hướng dẫn cài đặt môi trường cho Windows và macOS |
| [guides/quy-tac-ma-nguon.md](guides/quy-tac-ma-nguon.md) | Quy tắc mã nguồn bắt buộc, quy tắc nghiệp vụ dễ làm sai, quy trình làm một chức năng |
| [guides/huong-dan-spec-kit.md](guides/huong-dan-spec-kit.md) | Làm chức năng Sprint 3 bằng Spec Kit: thư mục `specs/` là bản chuẩn đến code freeze, cách chạy implement và converge |

Slide báo cáo từng sprint và mẫu slide LaTeX nằm ở thư mục [`report/`](../report/).
