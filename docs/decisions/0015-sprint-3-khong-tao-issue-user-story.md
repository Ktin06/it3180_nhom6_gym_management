# ADR 0015: Sprint 3 không tạo issue user story; user story nằm trong `specs/`

- **Ngày:** 03/12/2026
- **Người quyết định:** Hoàng Kim Tiến (trưởng nhóm)
- **Trạng thái:** Đã chấp nhận. Sửa một phần [ADR 0012](0012-quy-uoc-ma-truy-vet.md) mục 4, chỉ áp dụng cho chức năng F11–F19

## Bối cảnh

[ADR 0012](0012-quy-uoc-ma-truy-vet.md) mục 4 quy định mỗi user story (US) là một issue. Issue US chỉ ghi mã US, mã AC và đường dẫn tới SRS, không chép nội dung. Issue US làm ba việc:

1. cho biết US đã xong chưa (mở hay đóng);
2. là chỗ ghi kết quả nghiệm thu từng AC trên staging ([CONTRIBUTING.md](../../CONTRIBUTING.md) mục 5);
3. là nơi PR ghi `Refs`.

Sprint 3 khác Sprint 1–2 ở ba điểm:

- **Đặc tả F11–F19 viết bằng Spec Kit** trong `specs/<chức năng>/`. Mỗi chức năng có sẵn `spec.md` (US, AC), `tasks.md` (từng việc nhỏ, đánh dấu `[x]` khi xong). Lệnh `/speckit-converge` so mã với đặc tả và báo phần còn thiếu.
- **F11–F19 có 56 US.** Tạo issue cho từng US thì bảng project có thêm 56 issue, cạnh khoảng 45 issue task, trong 5 ngày code. Thành viên dễ nhầm hai loại issue; trưởng nhóm phải giữ hai danh sách khớp nhau (task trong issue US, US trong issue task) và đóng tay từng issue.
- **Nhóm có người kiểm thử riêng** (Nguyễn Phú Trọng) điều phối nghiệm thu.

## Quyết định

Chức năng F11–F19 **không tạo issue user story**.

| Việc issue US từng làm | Sprint 3 làm ở đâu |
| --- | --- |
| Nội dung US, AC | `specs/<chức năng>/spec.md` (bản chuẩn đến code freeze 08/12, sau đó là file SRS) |
| Code đã xong chưa | Ô checklist trong issue task; `[x]` trong `tasks.md`; chạy `/speckit-converge` trước khi mở PR |
| AC nào đã có kiểm thử | Bảng truy vết `docs/testing/ma-tran-truy-vet.md` (đã đọc `specs/*/spec.md`) |
| Kết quả nghiệm thu trên staging | **Một bình luận trong issue task giao diện của chức năng đó**, theo mẫu ở dưới |
| PR liên kết US | PR ghi `Closes` issue task, ghi thêm mã US trong mô tả (không có số issue để `Refs`) |

Mẫu bình luận nghiệm thu:

> Nghiệm thu 09/12 trên staging, tài khoản `manager@example.com`.
> US-F12.4.1: đạt. US-F12.5.1: AC-F12.5.1-03 lỗi → #<số issue lỗi>.

Chức năng F1–F10 giữ nguyên ADR 0012: issue US đã có thì vẫn dùng. Ví dụ #162, #164, #165 mở lại vì thiếu màn hình và đóng khi nghiệm thu đạt.

## Phương án đã cân nhắc

| Phương án | Ưu điểm | Nhược điểm |
| --- | --- | --- |
| A. Không tạo issue US, user story nằm trong `specs/` (đã chọn) | Ít issue; một nguồn duy nhất cho nghiệp vụ; không phải giữ hai danh sách khớp nhau | Bảng project không còn thấy user story của Sprint 3; nghiệm thu nằm trong issue task |
| B. Mỗi US một issue, không gán người, chỉ người kiểm thử dùng | Đúng ADR 0012, giống Sprint 1–2 | Thêm 56 issue; vẫn phải giữ danh sách task khớp; đóng tay cuối sprint |
| C. Mỗi chức năng một issue, checklist các US và AC | Còn 9 issue; vẫn thấy được trên bảng | Lại thêm một loại issue mới; vẫn phải giữ khớp với `spec.md` |

## Hệ quả

- Dòng "**Issue:** (điền sau)" của từng US trong `spec.md` không điền. Khi ghép SRS (S3-06), dòng này ghi "Không có issue riêng (ADR 0015)".
- Issue task F11–F19 ghi "Thuộc user story" bằng mã US kèm đường dẫn tới `spec.md`, không bằng số issue.
- Người nghiệm thu (S3-50) bình luận vào issue task giao diện, kể cả khi issue đã đóng.
- Báo cáo cuối kỳ nêu: Sprint 3 quản lý backlog user story trong `specs/` bằng Spec Kit; bảng project theo dõi task.
- Rủi ro: người xem bảng project không thấy user story Sprint 3. Khi trình bày với giảng viên, mở `specs/` và bảng truy vết để thay.
