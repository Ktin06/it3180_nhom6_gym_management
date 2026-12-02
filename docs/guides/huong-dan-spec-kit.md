# Hướng dẫn làm chức năng Sprint 3 bằng Spec Kit

Dành cho thành viên nhận task code chức năng Sprint 3 (F11–F19). Đọc hết một lần trước khi bắt đầu, mất khoảng 10 phút.

## 1. Spec Kit là gì, nhóm dùng thế nào

[Spec Kit](https://github.com/github/spec-kit) là bộ lệnh cho công cụ AI lập trình, đi theo chuỗi: viết đặc tả → lập kế hoạch kỹ thuật → chia việc → viết mã. Mỗi bước sinh ra một file Markdown, bước sau đọc file của bước trước. Nhờ vậy AI viết mã theo đúng đặc tả đã chốt, không tự đoán.

Nhóm chia việc như sau:

| Bước | Lệnh | Ai làm | Đầu ra |
| --- | --- | --- | --- |
| 1 | `specify` | Hoàng Kim Tiến | `spec.md`: nghiệp vụ, UC, US, AC, BR |
| 2 | `clarify` | Hoàng Kim Tiến | Mục "Clarifications" trong `spec.md`: các điểm đã chốt |
| 3 | `plan` | Hoàng Kim Tiến | `plan.md`, `research.md`, `data-model.md`, `contracts/api.md`, `quickstart.md` |
| 4 | `tasks` | Hoàng Kim Tiến | `tasks.md`: danh sách việc, mỗi việc ghi người làm |
| 5 | `analyze` | Hoàng Kim Tiến | Rà chéo các file trên, sửa chỗ mâu thuẫn |
| 6 | `implement` | **Thành viên** | Mã và kiểm thử cho các task được giao |
| 7 | `converge` | **Thành viên** | So mã với đặc tả, thêm task còn thiếu vào `tasks.md` |

Tên lệnh tùy công cụ: `/speckit-implement` hoặc `/speckit.implement`.

## 2. Thư mục `specs/`: đâu là bản chuẩn

Mỗi chức năng một thư mục, tên là `<số F ba chữ số>-f<số F>-<tên>`, ví dụ `specs/015-f15-bao-luu-va-chuyen-nhuong/`.

| File | Nội dung | Ai được sửa |
| --- | --- | --- |
| `spec.md` | Nghiệp vụ, UC, US, AC (Given/When/Then), BR. Giống các mục 1–3, A–E, H của file SRS | Chỉ trưởng nhóm |
| `data-model.md` | Bảng, cột, chuyển trạng thái. Giống mục F của SRS | Chỉ trưởng nhóm |
| `contracts/api.md` | API: đường dẫn, vai trò, request, response, mã lỗi. Giống mục G của SRS | Chỉ trưởng nhóm |
| `plan.md` | Cách làm kỹ thuật: gói Java, lớp, màn hình, thứ tự | Chỉ trưởng nhóm |
| `research.md` | Lý do các quyết định kỹ thuật (R1, R2…) | Chỉ trưởng nhóm |
| `quickstart.md` | Cách chạy thử chức năng bằng tay | Chỉ trưởng nhóm |
| `tasks.md` | Danh sách việc T001, T002… | Thành viên đánh dấu `[x]` **task của mình** |

**Quy tắc quan trọng nhất:** với chức năng Sprint 3, thư mục `specs/` **thay cho file SRS** cho đến code freeze (23:59 08/12). Trong `docs/requirements/srs/` sẽ chưa có file SRS của các chức năng này, và đó là chủ ý. Lý do: nếu có cả hai bản thì sớm muộn sẽ lệch nhau, và không ai biết bản nào đúng.

- Thấy đặc tả sai hoặc thiếu: **báo Hoàng Kim Tiến**, đừng tự sửa `spec.md` hay tự tạo file SRS.
- Đến code freeze, trưởng nhóm ghép `spec.md` + `data-model.md` + `contracts/api.md` thành file SRS. Từ lúc đó file SRS là bản chuẩn.
- Chức năng F1–F10 không đổi gì: SRS vẫn là bản chuẩn.

Mã AC và TC vẫn theo [ADR 0012](../decisions/0012-quy-uoc-ma-truy-vet.md). Script `node scripts/export-truy-vet.cjs` đã đọc được AC trong `specs/*/spec.md`, nên ma trận truy vết vẫn đúng.

## 3. Cài đặt (một lần)

1. Cài [uv](https://docs.astral.sh/uv/getting-started/installation/), rồi cài Spec Kit:

   ```bash
   uv tool install specify-cli --from git+https://github.com/github/spec-kit.git
   ```

2. Ở gốc repo, cài lệnh Spec Kit cho công cụ AI của mình. Xem danh sách tên bằng `specify integration list`, ví dụ `copilot`, `cursor-agent`, `gemini`, `codex`:

   ```bash
   specify integration install <tên-công-cụ> --script ps   # Windows
   specify integration install <tên-công-cụ> --script sh   # macOS, Linux
   ```

   Nếu lệnh báo dự án chưa khởi tạo, chạy `specify init --here --ai <tên-công-cụ> --script <ps|sh>`.

3. **Chạy `git status` ngay sau khi cài.** Lệnh cài có thể ghi đè file chung của nhóm. Nếu thấy file trong `.specify/memory/`, `.specify/templates/` hoặc `specs/` bị sửa, hoàn lại:

   ```bash
   git restore .specify/ specs/
   ```

   Các file lệnh sinh riêng cho công cụ của bạn (ví dụ `.github/prompts/`, `.cursor/`) đã được `.gitignore` bỏ qua. Đừng commit chúng, vì mỗi người dùng một công cụ khác nhau.

## 4. Làm task được giao

Ví dụ: Phú Trọng nhận issue S3-xx, ứng với task T010–T018 của F15.

1. **Tạo nhánh** từ `main` mới nhất, đặt tên như cũ: `git switch -c feature/F15-bao-luu`.
2. **Đọc trước khi chạy:** `spec.md` (các AC của user story mình làm), `plan.md` và các task được giao trong `tasks.md`. Không hiểu task nào thì hỏi trước, đừng để AI đoán.
3. **Chỉ định chức năng đang làm.** Spec Kit nhớ chức năng qua file `.specify/feature.json` trên máy bạn. Đặt một lần cho mỗi chức năng:

   ```powershell
   $env:SPECIFY_FEATURE_DIRECTORY = "specs/015-f15-bao-luu-va-chuyen-nhuong"   # Windows PowerShell
   ```

   ```bash
   export SPECIFY_FEATURE_DIRECTORY=specs/015-f15-bao-luu-va-chuyen-nhuong    # macOS, Linux
   ```

4. **Chạy implement, giới hạn đúng phạm vi:**

   ```text
   /speckit-implement Chỉ làm T010–T018 trong specs/015-f15-bao-luu-va-chuyen-nhuong/tasks.md.
   Không làm task khác. Viết kiểm thử trước, chạy thấy đỏ rồi mới viết mã.
   ```

   Giới hạn phạm vi là bắt buộc. Nếu không, AI sẽ làm cả task của người khác, và hai PR sẽ đè lên nhau.

5. **Đọc lại mã AI viết.** Bạn phải giải thích được từng phần lúc demo và vấn đáp. Đối chiếu với [checklist tự review](checklist-review.md) như mọi PR khác.
6. **Đánh dấu `[x]`** cho các task đã xong trong `tasks.md`, trong cùng PR.
7. **Chạy converge** để AI so mã với đặc tả. Nếu nó thêm task mới vào `tasks.md`, **gửi Hoàng Kim Tiến duyệt trước khi làm**, vì converge có thể thêm việc ngoài phạm vi.
8. **Chạy kiểm thử** như cũ: `./mvnw -B verify`, `npm run lint && npm test -- --run && npm run build`. Thêm request Postman cho API mới.
9. **Mở PR** theo [CONTRIBUTING.md](../../CONTRIBUTING.md). Trong mô tả PR ghi thêm dòng `Task: T010–T018 (specs/015-f15-bao-luu-va-chuyen-nhuong/tasks.md)`.

## 5. Những thứ không đổi

Mọi quy tắc trong [quy-tac-ma-nguon.md](quy-tac-ma-nguon.md) vẫn áp dụng:

- tên nhánh `feature/F<số>-...`, commit theo Conventional Commits;
- kiểm thử mang mã TC ở đầu tên, ví dụ `@DisplayName("TC-F15.1.1-01a: …")`;
- migration mới dùng dải `V9_xx`;
- không commit lên `main`, không `--no-verify`.

Spec Kit chỉ đổi chỗ bạn lấy đầu vào (thư mục `specs/` thay vì tự đọc SRS rồi lên kế hoạch) và cách viết mã (AI viết theo task, bạn kiểm lại).

## 6. Lỗi hay gặp

| Hiện tượng | Nguyên nhân | Cách xử lý |
| --- | --- | --- |
| Lệnh báo *"Feature directory not found"* | Chưa chỉ định chức năng | Làm bước 4.3 |
| AI đọc nhầm chức năng khác | `.specify/feature.json` còn trỏ chức năng cũ | Đặt lại `SPECIFY_FEATURE_DIRECTORY` |
| `git status` thấy `.specify/templates/` bị sửa | Lệnh cài đã ghi đè | `git restore .specify/` |
| Script `.ps1` không chạy trên macOS | Repo mới có bản PowerShell | Cài với `--script sh` (mục 3) |
| AC trong `spec.md` có vẻ sai | Đặc tả cần sửa | Báo Hoàng Kim Tiến, không tự sửa |
