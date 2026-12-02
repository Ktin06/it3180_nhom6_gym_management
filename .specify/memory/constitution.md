# Hiến pháp dự án: Web quản lý chuỗi phòng tập gym (IT3180, Nhóm 6)

Bản này chỉ trỏ tới nguồn chuẩn, không chép lại nội dung. Khi mâu thuẫn, nguồn chuẩn đúng.

## Nguồn chuẩn (thứ tự ưu tiên)

1. Nghiệp vụ: `docs/requirements/ban-chot-pham-vi.md`
2. Dữ liệu: `docs/design/erd/erd-v2.dbml`, giải thích ở `docs/design/erd/thiet-ke-du-lieu.md`
3. Quyết định kiến trúc: `docs/decisions/` (đặc biệt ADR 0005 ERD, ADR 0012 mã truy vết)
4. Quy tắc mã: `docs/guides/quy-tac-ma-nguon.md`, checklist: `docs/guides/checklist-review.md`
5. Kế hoạch sprint hiện tại: `docs/plans/sprint-3-ke-hoach.md`, màn hình: mục 8 của cùng file

## Phải đọc trước khi specify một chức năng F<x>

Không đoán "theo chuẩn ngành". Đọc đủ các nguồn sau, điều gì không có thì đánh dấu [NEEDS CLARIFICATION]:

1. Dòng của F<x> trong bảng chức năng và mọi đoạn nhắc F<x> trong `docs/requirements/ban-chot-pham-vi.md` (grep "F<x>" và từ khóa nghiệp vụ).
2. Các bảng ERD của F<x> (`docs/design/erd/thiet-ke-du-lieu.md` mục bảng → `erd-v2.dbml`), kể cả ghi chú `note:` của từng cột; migration tương ứng trong `backend/src/main/resources/db/migration/`; tham số trong `V1_06__create_system_configs.sql`.
3. ADR nhắc tới F<x> hoặc tới các bảng đó (`grep -l` trong `docs/decisions/`).
4. SRS của các chức năng mà F<x> đụng tới (`docs/requirements/srs/`, `bang-truy-vet-yeu-cau.md` cột "Bảng").
5. **Mã đang có** đụng tới các bảng đó (`grep -rn "<tên bảng>\|<TRẠNG_THÁI>" backend/src/main/java`), đặc biệt thông báo lỗi đã hứa với người dùng.
6. Trong `docs/plans/sprint-3-ke-hoach.md`: dòng của F<x> ở mục 8 (màn hình, vai trò) và mục 7 (ai giữ file nào).

## Chia việc giữa các bước

- `specify`: chỉ nghiệp vụ (mục 1–3, A–E, H của mẫu nhóm). Không viết mục F, G.
- `plan`: `data-model.md` = mục F, `contracts/api.md` = mục G.
- Bắt buộc có kiểm thử (quy tắc mã số 14); vai trò dùng đúng tên trong mã: `SUPER_ADMIN`, `BRANCH_MANAGER`, `RECEPTIONIST`, `TRAINER`, `MEMBER`.
- Lỗi phát hiện trong mã của người khác: không sửa, báo trưởng nhóm và thêm việc "mở issue cho người giữ mã" vào `tasks.md`.
- `implement` và `converge` do thành viên chạy, chỉ trong khoảng task được giao (ví dụ T010–T018). Task mới do
  `converge` thêm phải được trưởng nhóm duyệt trước khi làm.

## Nguyên tắc

### I. `specs/` là bản chuẩn đến code freeze, SRS dựng lại từ `specs/`
Chức năng có thư mục `specs/<số>-f<số F>-<ten>/` thì thư mục đó là bản chuẩn: `spec.md` (mục 1–3, A–E, H của
`docs/requirements/srs/mau-dac-ta-use-case.md`), `data-model.md` (mục F), `contracts/api.md` (mục G, bảng tóm tắt
có cột UC). Sửa nghiệp vụ, bảng hay API thì sửa ở đây. Trong lúc làm, **không** có file SRS của chức năng đó trong
`docs/requirements/srs/`, để mỗi thông tin chỉ có một bản.

Đến code freeze (23:59 08/12/2026) trưởng nhóm ghép ba file trên thành
`docs/requirements/srs/dac-ta-use-case-f<số>-<ten>.md`. Từ lúc đó file SRS là bản chuẩn và không sửa `specs/` nữa.
Chức năng F1–F10 không có `specs/`, SRS vẫn là bản chuẩn như cũ.

### II. Không thêm ngoài phạm vi
Không thanh toán online, không AI ngoài F20 (F20 đã bỏ), không đăng nhập bằng số điện thoại. Điều gì không có
trong bản chốt phạm vi thì đánh dấu [NEEDS CLARIFICATION], không tự đoán.

### III. Truy vết được
Mỗi AC có mã theo ADR 0012, viết Given/When/Then, gồm cả trường hợp bị từ chối và giá trị biên. Mỗi AC sau này được
chứng minh bằng kiểm thử mang mã TC.

### IV. Bảo mật và tiền
Giá và số tiền tính ở server (S7). Vai trò và chi nhánh kiểm ở backend trên mọi API (S3). Tiền là số nguyên VND.
Thời gian lưu UTC, quy tắc theo ngày Việt Nam dùng cột `date`. Tham số có dấu * đọc từ `system_configs`.

### V. Dữ liệu
Không xóa cứng dữ liệu nghiệp vụ. Trạng thái là `varchar` + `CHECK`. Không sửa migration đã gộp; migration mới dùng
dải `V9_xx`. Mỗi thông tin chỉ lưu một nơi.

### VI. Ngôn ngữ
Tài liệu tiếng Việt có dấu. Thông báo lỗi `ProblemDetail` tiếng Việt.

**Version**: 1.1.0 | **Ratified**: 2026-12-01 | **Last Amended**: 2026-12-02
