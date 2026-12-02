# Kế hoạch Sprint 3 (01/12 – 13/12/2026), sprint cuối

- **Trạng thái:** chia việc theo vai trò cố định, lập ngày 03/12/2026. Các điểm còn chờ chốt ở [mục 11](#11-chờ-trưởng-nhóm-chốt)
- **Người lập:** Hoàng Kim Tiến
- **Nguồn:** [bản chốt phạm vi](../requirements/ban-chot-pham-vi.md), [ERD](../design/erd/erd-v2.dbml), đặc tả F11–F19 trong [specs/](../../specs/), [hướng dẫn Spec Kit](../guides/huong-dan-spec-kit.md), mã trên `main` tại `a79896dd`

**Đọc nhanh:**
- Mình làm vai trò gì, giữ phần nào: [mục 2](#2-vai-trò-và-phần-sở-hữu).
- Hôm nay làm gì: [mục 4](#4-lịch-theo-ngày).
- Issue của mình, task Spec Kit nào, chờ ai, ai chờ mình: [mục 5](#5-issue-của-từng-người).
- Màn hình của mình ở route nào: [mục 8](#8-bảng-màn-hình).

**Cách đọc:**
- **Mã việc** (S3-xx) là mã issue task trên GitHub. Hậu tố `a` là phần backend (BE), `b` là phần giao diện (FE) của cùng một việc.
- **Mã màn** (M-xx) là mã màn hình ở mục 8.
- **Mã task** (T001, T002…) là dòng trong `specs/<chức năng>/tasks.md`. Mỗi issue ghi đúng khoảng task được giao.
- **Hạn** nghĩa là **PR đã được gộp vào `main`** trước 23:59 ngày đó. Chỉ mở PR thì chưa tính.
- **PR nền** (N1–N5): PR nhỏ sửa các file dùng chung **một lần cho cả nhóm** (route, menu, hóa đơn, nhật ký, check-in). Nhiều việc phải chờ PR nền gộp.
- **Code freeze** (23:59 ngày 08/12): sau giờ này chỉ gộp PR sửa lỗi, không thêm tính năng.
- **Staging**: bản chạy thử trên máy chủ chung, có dữ liệu mẫu, để cả nhóm thử như người dùng thật.
- **Hợp đồng API**: file `specs/<chức năng>/contracts/api.md`, mô tả đường dẫn, dữ liệu gửi và nhận. FE làm theo file này, dùng dữ liệu giả (mock) khi BE chưa gộp.
- **Vai trò người dùng:** `SA` chủ chuỗi (SUPER_ADMIN), `QL` quản lý chi nhánh (BRANCH_MANAGER), `LT` lễ tân (RECEPTIONIST), `HLV` huấn luyện viên (TRAINER), `HV` hội viên (MEMBER).

## 1. Phạm vi

| Giai đoạn | Ngày | Làm gì |
| --- | --- | --- |
| **Code** | 01/12 – 23:59 ngày 08/12 | PR nền N1–N5, F11–F19, các màn F8, F9 còn thiếu từ Sprint 2 |
| **Kiểm thử và hoàn thiện** | 09/12 – 23:59 ngày 13/12 | Nghiệm thu chéo, sửa lỗi, quét bảo mật, đo hiệu năng, sơ đồ lớp, ảnh bằng chứng, báo cáo. **Không thêm tính năng** |

- **v3:** F11–F17. **v4:** F18, F19. **F20 không làm**; báo cáo ghi là chưa làm, không xóa khỏi SRS.
- **Đặc tả F11–F19 nằm trong `specs/`** đến code freeze. Ngày 09–10/12 trưởng nhóm ghép thành file SRS; từ đó SRS là bản chuẩn. Không ai tự tạo file SRS F11–F19.
- **F11–F19 không có issue user story** ([ADR 0015](../decisions/0015-sprint-3-khong-tao-issue-user-story.md)). Chỉ có issue task. Tiến độ xem ở ô checklist của issue task, `[x]` trong `tasks.md` và bảng truy vết.
- **Màn F8, F9 còn thiếu** (API đã có từ Sprint 2 nhưng chưa có giao diện) làm trong Sprint 3: S3-43, S3-44b, S3-45, S3-46. Mở lại ngay #162 (US-F8.7.1, quản lý lịch lặp), #164 (US-F9.1.1, lịch rảnh huấn luyện viên), #165 (US-F9.2.1, hội viên đặt buổi PT) vì thiếu màn hình.
- **Việc Sprint 2 còn mở** vẫn ở milestone Sprint 2, không tính vào Sprint 3.
- **Báo cáo cuối:** trưởng nhóm viết. Ngày 12/12 mỗi thành viên đọc soát phần chức năng của mình, khoảng 30 phút.

**Thứ tự cắt nếu trễ:** F18 → F19 → F13 → F12. Họp giữa sprint đã chốt **giữ F18**. Cắt thêm chỉ quyết ở mốc cắt 12:00 ngày 07/12. Chức năng bị cắt thì báo cáo ghi là chưa làm, không xóa khỏi đặc tả. **Màn F8, F9 và F16 không nằm trong thứ tự cắt.**

## 2. Vai trò và phần sở hữu

Mỗi người giữ **một vai trò cố định** trong cả sprint: BE chỉ viết mã `backend/`, FE chỉ viết mã `frontend/`. Lý do: Sprint 2 có nhiều người vừa làm API vừa làm giao diện vừa lo hạ tầng, nên việc nào cũng trễ một chút.

| Vai trò | Người | GitHub | Phần sở hữu trong Sprint 3 |
| --- | --- | --- | --- |
| Trưởng nhóm (PM, Tech Lead) | Hoàng Kim Tiến | `Ktin06` | Đặc tả `specs/`, tạo issue, duyệt và gộp PR, quyết định cắt, ghép SRS, báo cáo, nộp bài |
| BE #1: lõi, nhân sự, báo cáo | Bùi Trần Đức Việt | `VietBTD306` | N3 nhật ký chung; API F17, F13, F16; F18 phần báo cáo toàn chuỗi; đo hiệu năng |
| BE #2: tài chính, giao dịch | Thái Hùng Lân | `hunglan25` | N2 hóa đơn nhiều dòng; API F15, F12; F5 bổ sung cho F14, F17; F18 phần gói toàn chuỗi. Mọi thay đổi ở `InvoiceService`, `MembershipService` |
| BE #3: nghiệp vụ, đa chi nhánh | Nguyễn Trọng Việt | `vietnguyen72` | API phụ trợ F9; API F11, F14, F19; API F18 chính; kiểm thử phân quyền chi nhánh |
| FE #1: khung giao diện | Nguyễn Anh Tú | `natus26` | N1 khung route, menu; màn F11, F14, F15, F17, F18; sinh lại bảng truy vết |
| FE #2: giao diện, duyệt FE | Phạm Gia Bảo | `GamBug` | Màn F8, F9 còn thiếu; màn F13; màn F19; duyệt chính PR FE; kiểm giao diện NF4 |
| FE #3: giao diện nghiệp vụ | Lê Phước Minh Quân | `minhquan1608` | N5 sự kiện check-in (rồi chỉ làm FE); màn F16, F12, thao tác hộ F8/F9; sơ đồ lớp |
| QA, kiểm thử + hạ tầng, dữ liệu | Nguyễn Phú Trọng | `trongnp-hust` | N4 nền backend, dữ liệu mẫu; staging; kiểm thử cuốn chiếu; nghiệm thu chéo; quét bảo mật; rà AC thiếu kiểm thử; ảnh bằng chứng |

**Mã cũ của người nay làm FE.** Gói `feature/checkin` (Minh Quân viết) và `feature/groupclass` (Gia Bảo viết) đôi khi phải sửa ở backend. Người BE của chức năng đang cần sửa sẽ làm. Người viết mã cũ **duyệt thêm** PR đó, vì họ hiểu mã nhất. Ví dụ: F15 cần chặn đặt lớp trong kỳ bảo lưu, nên Hùng Lân sửa `ClassBookingService`, Gia Bảo duyệt thêm.

## 3. Mốc chung

| Ngày | Mốc | Vì sao quan trọng |
| --- | --- | --- |
| **T5 03/12** | Gộp đủ 5 PR nền N1–N5 (#296, #297, #294, #295, #298); gộp API phụ trợ F9 (S3-44a) và API phòng (S3-32a) | Gần như mọi việc khác chờ các PR này |
| **T6 04/12** | Staging lần 1; mỗi người tự kiểm màn của mình | Thiếu dữ liệu mẫu thì báo #289 (S3-13) ngay |
| **CN 06/12** | API F18 chính (S3-30) gộp | Bốn việc F18 còn lại chờ nó |
| **T2 07/12, 12:00** | Mốc cắt cuối | Việc khó kịp 08/12 thì trưởng nhóm quyết định cắt |
| **T3 08/12, 23:59** | **Code freeze**; staging lần 2 | PR mở sau 18:00 có thể không kịp duyệt |
| T4 09/12 – T5 10/12 | Nghiệm thu chéo, quét bảo mật, đo hiệu năng, kiểm thử phân quyền; ghép `specs/` thành SRS | — |
| **T7 12/12** | Ngày cuối gộp PR sửa lỗi; mọi người đọc soát báo cáo | — |
| **CN 13/12, 23:59** | **Nộp bài** | Ngày dự phòng, không lên việc mới |

## 4. Lịch theo ngày

Mỗi ô là việc người đó làm trong ngày. **Chữ đậm** là việc có hạn gộp ngay hôm đó. *(nhỏ)* là việc từ 7 task trở xuống, được ghép chung ngày với một việc lớn.

| Ngày | Đức Việt (BE) | Hùng Lân (BE) | Trọng Việt (BE) | Anh Tú (FE) | Gia Bảo (FE) | Minh Quân (FE) | Phú Trọng (QA) | Kim Tiến |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| T5 03/12 | **N3** (#294); S3-20a | **N2** (#297) | **S3-44a**; **S3-32a** *(nhỏ)* | **N1** (#296) | S3-43 | **N5** (#298) | **N4** (#295) | Đăng issue; duyệt PR nền |
| T6 04/12 | **S3-20a** | **S3-47** *(nhỏ)*; S3-35a | **S3-32b** | **S3-41** lần 1; S3-20b | **S3-43** | S3-46 | Staging lần 1; S3-37 | Duyệt PR |
| T7 05/12 | **S3-26** | **S3-35a** | **S3-33** | **S3-20b** | **S3-45** | **S3-46** | S3-37 | Duyệt PR |
| CN 06/12 | **S3-29a** | **S3-23** | **S3-30** | **S3-38**; **S3-39a** *(nhỏ)* | **S3-44b** | **S3-35b** | S3-37 | Duyệt PR |
| T2 07/12 | **S3-27a** *(nhỏ)*; S3-31a | **S3-36a**; **S3-48** *(nhỏ)* | **S3-34a** | **S3-24**; **S3-39b** *(nhỏ)* | **S3-29b** | **S3-27b** | S3-37 | 12:00 mốc cắt |
| T3 08/12 | **S3-31a**; **S3-28a** | **S3-25** | **S3-57**; sửa PR F18 theo review | **S3-42** | **S3-34b**; **S3-31b** *(nhỏ)* | **S3-36b** | Tối: staging lần 2 | Code freeze |
| T4 09/12 | S3-50; S3-53 | S3-50 | S3-50; S3-55 | S3-50; **S3-41** lần 2 | S3-50; S3-54 | S3-50; S2-28 | Điều phối S3-50; S3-52; S3-56 | S3-06 ghép SRS |
| T5 10/12 | **S3-50**; S3-51 | **S3-50**; S3-51 | **S3-50**, **S3-55**; S3-51 | **S3-50**; S3-51 | **S3-50**, **S3-54**; S3-51 | **S3-50**; S3-51 | **S3-52**, **S3-56**; S3-40 | **S3-06** |
| T6 11/12 | **S3-53**; S3-51 | S3-51 | S3-51 | S3-51 | S3-51 | **S2-28**; S3-51 | S3-40 | S3-07 báo cáo |
| T7 12/12 | **S3-51**; đọc báo cáo | **S3-51**; đọc báo cáo | **S3-51**; đọc báo cáo | **S3-41** lần cuối; đọc báo cáo | **S3-51**; đọc báo cáo | **S3-51**; đọc báo cáo | **S3-40** | S3-07 |
| CN 13/12 | Dự phòng | Dự phòng | Dự phòng | Dự phòng | Dự phòng | Dự phòng | Staging lần cuối | **S3-07**, **S3-09** nộp bài |

**Quy tắc lịch:**
- FE có hạn **sau** API mà nó gọi ít nhất một ngày (trừ S3-31b, xem mục 10). Trong lúc chờ, FE làm theo hợp đồng API với dữ liệu giả.
- Nếu mốc cắt 12:00 ngày 07/12 **cắt F18** (ví dụ S3-30 chưa gộp): S3-25, S3-28a, S3-42, S3-57 bỏ. Anh Tú, Hùng Lân, Đức Việt, Trọng Việt dùng ngày 08/12 để sửa lỗi và hỗ trợ.

## 5. Issue của từng người

Cột **Spec Kit** ghi thư mục và khoảng task được giao. Cột **Chờ** là việc phải xong trước. Cột **Duyệt** là người duyệt chính (theo [mục 10](#10-duyệt-pr-và-nghiệm-thu-chéo)), cộng người duyệt thêm nếu PR đụng mã của họ.

> **Tên người và mã PR ghi trong `tasks.md` có thể là bản cũ.** Khi khác bảng dưới, **bảng dưới đúng**. Task "mở PR", "chạy verify", "tự review" ở cuối mỗi phase thì người nào nhận phase đó làm cho PR của mình.

### Bùi Trần Đức Việt (BE #1)

| Mã | Việc | Spec Kit | Màn dùng | Chờ | Duyệt | Hạn |
| --- | --- | --- | --- | --- | --- | --- |
| S3-12 (#291) | N3: `AuditLogService.record(...)` | `specs/017` T001–T012 | — | — | Hùng Lân; Kim Tiến | **03/12** |
| S3-20a (#336) | F17: API xem, lọc, chi tiết nhật ký | `specs/017` T013–T027 | M-17 | S3-12 | Hùng Lân | 04/12 |
| S3-26 (#337) | F16: API báo cáo theo gói, huấn luyện viên, lớp, tỷ lệ gia hạn | `specs/016` T001–T034 | M-16 | S3-13 (dữ liệu mẫu) | Hùng Lân | 05/12 |
| S3-29a (#338) | F13: API ca làm, chấm công, ca của tôi, sửa lương cứng và tỷ lệ hoa hồng (có migration `shifts.deleted_at`, giữ số ở #110) | `specs/013` T001–T029 | M-13a, M-13c | S3-12 | Hùng Lân; Trọng Việt (đọc `staff`, `pt_sessions`) | 06/12 |
| S3-27a (#339) | F16: API xuất Excel, PDF | `specs/016` T035–T041 | M-16 | S3-26, S3-13 (`poi-ooxml`) | Hùng Lân | 07/12 |
| S3-31a (#340) | F13: API tính, chốt, đánh dấu đã trả bảng lương | `specs/013` T041–T053 | M-13b | S3-29a | Hùng Lân; Trọng Việt | 08/12 |
| S3-28a (#382) | F18: báo cáo toàn chuỗi; hội viên chi nhánh khác ở phần hồ sơ (ảnh, lọc danh sách cho chủ chuỗi). | `specs/018` T043–T045, T052–T055, T057–T058 | M-16 | S3-30 | Hùng Lân; Kim Tiến | 08/12 |
| S3-53 (#341) | Đo hiệu năng NF1, NF3 (10.000 hội viên, 100.000 dòng nhật ký, API F19) | `specs/017` T049, `specs/019` T044 | — | Code freeze | Kim Tiến | 11/12 |

Sau khi S3-47 gộp: chạy `specs/017` T044–T046 (kiểm chỉ còn F8, F9 tự `INSERT INTO audit_logs`, đúng BR-F17-09) trong một PR nhỏ trước 08/12. F8, F9 **không** chuyển sang `AuditLogService` trong Sprint 3 (`specs/017` T040–T043 đã bỏ).

### Thái Hùng Lân (BE #2)

| Mã | Việc | Spec Kit | Màn dùng | Chờ | Duyệt | Hạn |
| --- | --- | --- | --- | --- | --- | --- |
| S3-11 (#293) | N2: hóa đơn nhiều dòng, phân bổ giảm giá | Mô tả trong issue | — | — | Trọng Việt; Kim Tiến | **03/12** |
| S3-47 (#342) | F17 ở mã F3, F5: ghi nhật ký khi đổi giá gói, ngừng gói, hủy hóa đơn, hoàn tiền | `specs/017` T036–T039 | — | S3-12 | Trọng Việt | 04/12 |
| S3-35a (#343) | F12: API sản phẩm, nhập hàng, điều chỉnh, mức cảnh báo, tồn kho; hàm trừ kho và gọi nó trong `InvoiceService.pay()` | `specs/012` T001–T025, T027, T034–T037, T055 | M-12a | S3-11, S3-12 | Trọng Việt | 05/12 |
| S3-23 (#344) | F15: API bảo lưu có duyệt, chuyển nhượng có phí; chặn đặt lớp và đặt buổi PT trong kỳ bảo lưu | `specs/015` T001–T037, T049, T050 | M-15 | S3-11, S3-12 | Trọng Việt; Gia Bảo (sửa `ClassBookingService`) | 06/12 |
| S3-36a (#345) | F12: API bán hàng tại quầy (POS), kiểm thử thu tiền qua F5 | `specs/012` T039, T041–T043, T048–T051 | M-12b | S3-35a | Trọng Việt | 07/12 |
| S3-48 (#346) | F5 cho F14: hóa đơn và PDF hiện mã giảm giá; trả lượt dùng mã khi hủy hóa đơn | `specs/014` T044–T045 | M-14b | S3-33 | Trọng Việt | 07/12 |
| S3-25 (#381) | F18: gói toàn chuỗi ở danh mục và khi bán gói. | `specs/018` T028–T032, T035–T038 | M-18a | S3-30 | Trọng Việt; Kim Tiến | 08/12 |

### Nguyễn Trọng Việt (BE #3)

| Mã | Việc | Spec Kit | Màn dùng | Chờ | Duyệt | Hạn |
| --- | --- | --- | --- | --- | --- | --- |
| S3-44a (#347) | F9: API phụ trợ (danh sách huấn luyện viên, buổi PT của tôi, buổi PT của một hội viên, buổi PT quá hạn chưa xác nhận của chi nhánh); sửa G1 tra hoa hồng qua `membership_transfers` | Mô tả trong issue + `specs/013` T059, `specs/015` T048 | M-03, M-04, M-06 | S3-12 | Đức Việt; Gia Bảo (FE dùng) | **03/12** |
| S3-32a (#348) | F11: API danh sách phòng `GET /api/v1/rooms` | `specs/011` T001–T009 | M-04, M-11 | — | Đức Việt | **03/12** |
| S3-32b (#349) | F11: API thiết bị, báo hỏng, lịch và lịch sử bảo trì | `specs/011` T010–T038 | M-11 | S3-32a, S3-12 | Đức Việt | 04/12 |
| S3-33 (#350) | F14: API mã giảm giá; áp, gỡ mã trên hóa đơn chờ | `specs/014` T001–T032 | M-14, M-14b | S3-11, S3-12 | Đức Việt; Hùng Lân (hóa đơn) | 05/12 |
| S3-30 (#380) | F18: API chi nhánh, `BranchAccessService`, phân quyền mẫu. | `specs/018` T001–T027 | M-18a, M-18b | S3-12 | Đức Việt; Kim Tiến | 06/12 |
| S3-34a (#351) | F19: API chuỗi ngày tập, huy hiệu, bảng xếp hạng, danh mục huy hiệu (có migration `badges.status`, giữ số ở #110) | `specs/019` T001–T029 | M-19, M-19b | S3-14 | Đức Việt; Kim Tiến (migration) | 07/12 |
| S3-57 (#383) | F18: hội viên chi nhánh khác ở check-in và đặt lớp (sửa `CheckinService`, `ClassBookingService`). | `specs/018` T040–T042, T048–T051 | `/checkins`, M-05 | S3-30 | Đức Việt; Minh Quân, Gia Bảo (mã cũ) | 08/12 |
| S3-55 (#352) | Kiểm thử phân quyền theo chi nhánh trên mọi API | `specs/018` US5; `specs/013` T063 | — | Code freeze | Kim Tiến | 10/12 |

Thứ tự: S3-44a trước S3-32a, vì danh sách huấn luyện viên chặn ba màn FE (M-03, M-04, M-06).

### Nguyễn Anh Tú (FE #1)

| Mã | Việc | Spec Kit | Màn | Chờ | Duyệt | Hạn |
| --- | --- | --- | --- | --- | --- | --- |
| S3-10 (#290) | N1: route, quyền, menu chia nhóm, trang tạm cho mọi màn ở mục 8 (gồm M-19b `/huy-hieu`, mở `/nhan-su/ca-lam` cho SA) | Mô tả trong issue | Tất cả | — | Gia Bảo; Kim Tiến | **03/12** |
| S3-20b (#353) | F17: màn xem, lọc nhật ký và hộp chi tiết cũ/mới | `specs/017` T028–T034 | M-17 | S3-10, S3-20a | Gia Bảo | 05/12 |
| S3-38 (#354) | F11: màn thiết bị, báo hỏng, bảo trì | `specs/011` T039–T048 | M-11 | S3-10, S3-32b | Gia Bảo | 06/12 |
| S3-39a (#355) | F14: ô nhập mã dùng chung, gắn vào `/ban-goi` và `/hoa-don/{id}`. **Gộp sớm** để Minh Quân gắn vào POS | `specs/014` T033–T037 | M-14b | S3-10, S3-33 | Gia Bảo; Hùng Lân (thu tiền hóa đơn) | 06/12 |
| S3-24 (#356) | F15: màn bảo lưu và chuyển nhượng | `specs/015` T038–T043 | M-15 | S3-10, S3-23 | Gia Bảo | 07/12 |
| S3-39b (#357) | F14: màn quản lý mã giảm giá | `specs/014` T038–T042 | M-14 | S3-10, S3-33 | Gia Bảo | 07/12 |
| S3-42 (#384) | F18: màn chi nhánh, ô chọn chi nhánh, hook `useSelectedBranch`; ô phạm vi gói toàn chuỗi; nhãn hội viên chi nhánh khác ở `/checkins`; M-16 đọc chi nhánh qua hook. | `specs/018` T059–T069, T033–T034, T046, T056 | M-18a, M-18b | S3-30 | Gia Bảo; Minh Quân (T046, T056 sửa trang của Quân) | 08/12 |
| S3-41 (#358) | Sinh lại bảng truy vết `ma-tran-truy-vet.md` | `node scripts/export-truy-vet.cjs` | — | — | Gia Bảo | 04/12, 09/12, 12/12 |

### Phạm Gia Bảo (FE #2)

| Mã | Việc | Spec Kit | Màn | Chờ | Duyệt | Hạn |
| --- | --- | --- | --- | --- | --- | --- |
| S3-43 (#359) | F9: màn lịch rảnh và lịch dạy, xác nhận buổi PT cho huấn luyện viên (API đã có trên `main`) | Mô tả trong issue | M-01, M-02 | S3-10 | Anh Tú | 04/12 |
| S3-45 (#360) | F8: màn quản lý lịch lặp, đổi giờ, phòng, sức chứa, hủy buổi; gỡ khóa đặt lớp; sửa điểm danh | Mô tả trong issue | M-04, M-04b | S3-10, S3-44a, S3-32a | Anh Tú | 05/12 |
| S3-44b (#361) | F9: màn hội viên chọn huấn luyện viên, đặt, xem, hủy buổi PT, xem tiến độ | Mô tả trong issue | M-03 | S3-10, S3-44a | Anh Tú | 06/12 |
| S3-29b (#362) | F13: màn ca làm, chấm công, sửa lương cứng; màn ca của tôi | `specs/013` T030–T037 | M-13a, M-13c | S3-10, S3-29a | Anh Tú | 07/12 |
| S3-34b (#363) | F19: màn thành tích hội viên; màn danh mục huy hiệu (cắt M-19b trước nếu trễ) | `specs/019` T030–T035 | M-19, M-19b | S3-10, S3-34a | Anh Tú | 08/12 |
| S3-31b (#364) | F13: màn bảng lương tháng | `specs/013` T054–T056 | M-13b | S3-29b, S3-31a | Anh Tú | 08/12 |
| S3-54 (#365) | Kiểm giao diện NF4: luồng chính ở 360px, trên Chrome, Edge, Firefox; mở issue lỗi theo mã màn | — | — | Code freeze | Kim Tiến | 10/12 |

### Lê Phước Minh Quân (FE #3)

| Mã | Việc | Spec Kit | Màn | Chờ | Duyệt | Hạn |
| --- | --- | --- | --- | --- | --- | --- |
| S3-14 (#292) | N5: phát `CheckinRecordedEvent` sau mỗi lượt check-in (việc BE cuối cùng của Quân) | Mô tả trong issue | — | — | Đức Việt; Kim Tiến | **03/12** |
| S3-46 (#366) | F8, F9: lễ tân đặt và hủy lớp hộ; hủy buổi PT hộ (quản lý phải nhập lý do); tab buổi PT quá hạn cho quản lý | Mô tả trong issue | M-05, M-06 | S3-10, S3-44a | Gia Bảo | 05/12 |
| S3-35b (#367) | F12: màn kho, sản phẩm, nhập hàng, điều chỉnh, lịch sử | `specs/012` T026, T028–T033 | M-12a | S3-10, S3-35a | Gia Bảo | 06/12 |
| S3-27b (#368) | F16: màn báo cáo 4 tab, biểu đồ, nút xuất Excel, PDF | `specs/016` T042–T051 (+ phần FE của T052) | M-16 | S3-10, S3-26, S3-27a | Gia Bảo | 07/12 |
| S3-36b (#369) | F12: màn bán hàng tại quầy, gắn ô nhập mã giảm giá | `specs/012` T040, T044–T047 (dự phòng T052) | M-12b | S3-36a, S3-39a | Gia Bảo; Hùng Lân (thu tiền) | 08/12 |
| S2-28 (#370) | Sơ đồ lớp thiết kế khớp mã đã đóng băng (ADR 0009) | — | — | Code freeze; mỗi người gửi phần lớp của mình | Kim Tiến | 11/12 |

S3-27b: nút xuất (T050) làm theo hợp đồng API, gộp sau khi S3-27a gộp cùng ngày 07/12.

### Nguyễn Phú Trọng (QA)

| Mã | Việc | Chờ | Duyệt | Hạn |
| --- | --- | --- | --- | --- |
| S3-13 (#289) | N4: `pom.xml` (`poi-ooxml`), cấu hình, dữ liệu mẫu `R__06_v3_v4.sql`, script 10.000 hội viên (PR #295). Đợt 2 (06–07/12): dữ liệu cho cột mới của migration F13, F19 sau khi các migration đó gộp. Sửa `baseUrl`, `testTimeout` trong collection Postman cũ. Canh #110 (giữ số migration) | Yêu cầu dữ liệu trong `specs/<chức năng>` | Kim Tiến | **03/12** (đợt 1); 07/12 (đợt 2) |
| S3-37 (#371) | Staging và kiểm thử cuốn chiếu: mỗi tối 21:00 đẩy bản mới lên staging, chạy `quickstart.md` của chức năng vừa gộp và toàn bộ Postman, lệch AC thì mở issue `type:bug` cho người viết mã. Ghi kết quả từng tối vào issue này | — | Kim Tiến | 04/12 – 08/12 |
| S3-52 (#372) | Quét bảo mật S10 (`npm audit`, OWASP Dependency-Check, OWASP ZAP trên staging); kiểm sao lưu tự động NF5; ghi vào `docs/testing/` | Code freeze | Kim Tiến | 10/12 |
| S3-56 (#373) | Rà AC chưa có kiểm thử: chạy `export-truy-vet.cjs`, liệt kê AC chưa có TC, chia cho người viết mã bổ sung | Code freeze | Kim Tiến | 10/12 |
| S3-50 (#374) | Điều phối nghiệm thu chéo (mục 9) | Staging lần 2 | Kim Tiến | 10/12 |
| S3-40 (#375) | Ảnh bằng chứng: chụp luồng chính trên staging cùng một bộ dữ liệu mẫu | Staging lần 2 | Kim Tiến | 12/12 |

### Hoàng Kim Tiến (trưởng nhóm)

| Mã | Việc | Hạn |
| --- | --- | --- |
| S3-01 | Đặc tả F11–F19 trong `specs/` (đã đủ 9 chức năng) | Xong |
| S3-02 | Sửa `specs/` khi thành viên báo sai | Đến code freeze |
| S3-03 | Đăng issue theo mục 5: #336–#384 (F18: #380–#384); mở lại #162, #164, #165 | Xong |
| S3-04 (#376) | Họp giữa sprint: chốt giữ F18 | Xong |
| S3-05 | Duyệt và gộp PR, rải đều trong ngày | 13/12 |
| S3-06 (#377) | Ghép `specs/` F11–F19 thành SRS | 10/12 |
| S3-07 (#378) | Báo cáo cuối | 13/12 |
| S3-09 (#379) | Nộp bài: staging lần cuối (cùng Phú Trọng), gắn tag phiên bản nộp, đóng milestone | 13/12, 23:59 |

### Câu lệnh Spec Kit dán vào cuối mỗi issue

Xem đủ các bước trong [hướng dẫn Spec Kit](../guides/huong-dan-spec-kit.md). Ví dụ cho S3-35a (BE) và S3-35b (FE):

```powershell
$env:SPECIFY_FEATURE_DIRECTORY = "specs/012-f12-ban-hang-kho"
```

```text
/speckit-implement Chỉ làm T001–T025, T027, T034–T037, T055 trong specs/012-f12-ban-hang-kho/tasks.md.
Không sửa file trong frontend/. Không làm task giao diện (T026, T028–T033).
Giữ đúng specs/012-f12-ban-hang-kho/contracts/api.md. Viết kiểm thử JUnit mang mã TC trước rồi mới viết mã.
Tên người và mã PR trong tasks.md có thể cũ: PR này là S3-35a, người duyệt Nguyễn Trọng Việt.
```

```text
/speckit-implement Chỉ làm T026, T028–T033 trong specs/012-f12-ban-hang-kho/tasks.md.
Không sửa file trong backend/, router.tsx, route-access.ts, staff-menu.tsx, member-menu.tsx.
Gọi API đúng specs/012-f12-ban-hang-kho/contracts/api.md, dùng dữ liệu giả nếu API chưa gộp. Kiểm thử Vitest mang mã TC; kiểm bề rộng 360px.
Tên người và mã PR trong tasks.md có thể cũ: PR này là S3-35b, người duyệt Phạm Gia Bảo.
```

**Tên nhánh:** BE và FE của cùng chức năng dùng hai nhánh khác nhau, ví dụ `feature/F12-kho-api` và `feature/F12-kho-giao-dien`.

## 6. PR nền: sửa file dùng chung một lần

Ở Sprint 2, `router.tsx`, `route-access.ts`, các file menu, `MembershipService`, `InvoiceService` bị 3–7 người cùng sửa, gây xung đột liên tục. Sprint 3 sửa các file này **một lần** trong 5 PR nền:

| Mã | PR nền | Người làm | PR | Ai cần |
| --- | --- | --- | --- | --- |
| N1 (S3-10) | **Khung giao diện:** route, quyền, mục menu, trang tạm cho mọi màn ở mục 8. Trang tạm chỉ hiện "Đang làm". Menu nhân viên chia nhóm; thanh dưới hội viên tối đa 5 mục | Anh Tú | #296 | Mọi FE |
| N2 (S3-11) | **Hóa đơn nhiều dòng:** `InvoiceService` nhận nhiều dòng (gói, sản phẩm, phí chuyển nhượng) và số tiền giảm. Server tính tiền, phân bổ `discount_amount` xuống từng dòng | Hùng Lân | #297 | F12, F14, F15 |
| N3 (S3-12) | **Nhật ký chung:** `AuditLogService.record(...)` ghi `audit_logs` trong cùng giao dịch với thao tác chính | Đức Việt | #294 | F11–F15, F18 |
| N4 (S3-13) | **Nền backend:** thư viện, cấu hình, dữ liệu mẫu | Phú Trọng | #295 | Mọi người |
| N5 (S3-14) | **Check-in:** phát `CheckinRecordedEvent` sau mỗi lượt check-in thành công | Minh Quân | #298 | F19 |

**Không cần khóa cấu hình mới cho v3–v4:** số ngày, số lần bảo lưu, phí chuyển nhượng đã có trong `system_configs` (`FREEZE_*`, `TRANSFER_*`); tỷ lệ hoa hồng là `staff.commission_rate`; ngưỡng hết hàng là `inventories.min_quantity`.

**Dữ liệu mẫu cần cho staging** (Phú Trọng, S3-13). Cột mới của migration `V9_xx` chỉ thêm sau khi migration đó gộp, nếu không Flyway lỗi khi khởi động.

| Dữ liệu | Vì sao cần | Ai cần |
| --- | --- | --- |
| Buổi PT tháng 11, 12: đã đặt, đã xác nhận (có `commission_amount`), vắng; vài buổi `BOOKED` đã quá hạn | Màn F9, lương F13, báo cáo F16, tab buổi quá hạn | Gia Bảo, Minh Quân, Đức Việt |
| Lượt check-in trải ít nhất 60 ngày, có người tập liên tiếp nhiều ngày | F19, tỷ lệ gia hạn F16 | Gia Bảo, Đức Việt |
| Hóa đơn đã thanh toán trải 3 tháng, cả hai chi nhánh, có hóa đơn khách lẻ | F16, F18 | Đức Việt |
| Ca làm, chấm công tháng 11; `base_salary` mọi nhân viên | F13 | Đức Việt, Gia Bảo |
| Thiết bị, phiếu bảo trì; tồn kho có món dưới `min_quantity`; mã khuyến mãi | F11, F12, F14 | Trọng Việt, Hùng Lân, Anh Tú, Minh Quân |
| Một yêu cầu bảo lưu đang chờ duyệt | F15 | Hùng Lân, Anh Tú |
| Chi nhánh thứ ba `CN02`, gói toàn chuỗi | F18 | Trọng Việt |
| 10.000 hội viên (script riêng trong `scripts/`, **không** đưa vào dữ liệu mẫu mặc định) | Đo NF1 | Đức Việt |

## 7. Quy tắc file dùng chung

| File, thư mục | Ai được sửa | Người khác làm gì |
| --- | --- | --- |
| `router.tsx`, `route-access.ts`, `staff-menu.tsx`, `member-menu.tsx`, `menu.ts`, `layouts/` | Chỉ Anh Tú | Thay trang tạm trong thư mục chức năng của mình. Thiếu route thì nhờ Anh Tú |
| `SellPackagePage.tsx` (`/ban-goi`), `MembersPage.tsx` | Anh Tú | Cần chỗ gắn thì nhờ Anh Tú |
| `CheckinPage.tsx` (`/checkins`) | Minh Quân (S3-42 sửa nhãn, Quân duyệt) | — |
| `InvoiceService`, `Invoice`, `Payment`, `Membership`, `MembershipService` | Hùng Lân | Gọi hàm của N2; thiếu gì thì nhờ Hùng Lân |
| `CheckinService` (BE) | Người BE của chức năng cần sửa; Minh Quân duyệt thêm | F19 dùng sự kiện N5, không sửa `CheckinService` |
| Gói `feature/groupclass` (BE) | Người BE của chức năng cần sửa; Gia Bảo duyệt thêm | — |
| Gói `feature/trainer` (BE), `StaffService` | Trọng Việt | F13 đọc `staff`, `pt_sessions` bằng truy vấn chỉ đọc trong `feature/hr` |
| `MemberService`, `MemberController` | Đức Việt | — |
| Repository của chức năng khác | Người giữ chức năng đó | F16 viết truy vấn trong `feature/report`, không thêm hàm vào repository người khác |
| `pom.xml`, `application.yml`, `.env.example`, `SecurityConfig`, `GlobalExceptionHandler`, `db/seed/R__*.sql` | Chỉ Phú Trọng | Ghi yêu cầu vào S3-13 |
| Migration `V9_xx` | Người giữ số ở #110 | Giữ số trước khi tạo file |
| `docs/testing/ma-tran-truy-vet.md` | Chỉ Anh Tú (S3-41) | PR chức năng **không** đưa file này vào; chỉ chạy `node scripts/export-truy-vet.cjs --check` |
| `postman/` | Mỗi chức năng một collection | Không sửa collection người khác |
| `specs/` | Trưởng nhóm; thành viên chỉ đánh dấu `[x]` task của mình | Thấy đặc tả sai thì báo trưởng nhóm |
| `erd-v2.dbml`, `thiet-ke-du-lieu.md` | Người viết migration, trong cùng PR | Báo ở #110 khi giữ số |

**Gộp `main` sớm:** sau mỗi lần PR nền gộp, mọi nhánh đang mở gộp `main` vào trong ngày. Không để nhánh lệch `main` quá 1 ngày.

## 8. Bảng màn hình

Mục này liệt kê **mọi màn hình** cần có, để không còn API nào thiếu giao diện như Sprint 2. Khi duyệt PR, người duyệt soát theo bảng này.

- **Trang tạm:** N1 tạo file, chỉ hiện chữ "Đang làm", bật mục menu. Người làm màn thay nội dung file đó, **không sửa** file route, menu.
- **Đường dẫn mới:** tiếng Việt không dấu, nối gạch ngang. Đường dẫn trang tạm tính từ `frontend/src/features/`.

### 8.1 Màn F8, F9 còn thiếu từ Sprint 2

| Mã | Đường dẫn | Vai trò | Trang tạm | Nội dung, API gọi | Việc |
| --- | --- | --- | --- | --- | --- |
| M-01 | `/pt/lich-ranh` | HLV | `trainer/pages/TrainerAvailabilityPage.tsx` | Thêm, sửa, xóa khung rảnh `POST/PUT/DELETE /api/v1/pt/availabilities` (UC-F9.1) | S3-43 Gia Bảo |
| M-02 | `/pt/lich-day` | HLV | `trainer/pages/TrainerSchedulePage.tsx` | Lịch tuần `GET /api/v1/pt/schedule`; xác nhận, báo vắng `PATCH /api/v1/pt-sessions/{id}/confirm`, `/no-show` (UC-F9.3) | S3-43 Gia Bảo |
| M-03 | `/member/pt` | HV | `trainer/pages/MemberPtPage.tsx` | Ba tab: đặt buổi (UC-F9.2), buổi của tôi và hủy (UC-F9.7), tiến độ `GET /api/v1/me/progress` | API S3-44a Trọng Việt; màn S3-44b Gia Bảo |
| M-04 | `/classes` | QL, SA | `classes/pages/ManagerClassesPage.tsx` | Lịch lặp `GET/POST/PUT /api/v1/class-schedules`, `.../deactivate`; từng buổi đổi giờ, phòng, sức chứa, hủy; gỡ khóa đặt lớp (UC-F8.7, AC-F8.6.1-10) | S3-45 Gia Bảo |
| M-04b | `/classes/:sessionId/diem-danh` | QL | Dùng lại `classes/TrainerAttendancePage.tsx` | Quản lý sửa điểm danh sau hạn | S3-45 Gia Bảo |
| M-05 | `/classes/dat-ho` | LT, QL | `classes/pages/ReceptionClassBookingPage.tsx` | Đặt chỗ hộ, hủy hộ (UC-F8.1, UC-F8.3, AC-F8.1.1-09) | S3-46 Minh Quân |
| M-06 | `/pt/buoi-tap-hoi-vien` | LT, QL | `trainer/pages/StaffPtSessionsPage.tsx` | Xem buổi PT của một hội viên, hủy hộ (quản lý phải nhập lý do, AC-F9.7.1-04, -05). Tab "Buổi PT chưa xác nhận" (chỉ QL): buổi `BOOKED` đã qua ngày tập, nút "Đã diễn ra", "Hội viên vắng" (BR-F9.19) | API S3-44a; màn S3-46 Minh Quân |

### 8.2 Màn v3 (F11–F17)

| Mã | Đường dẫn | Vai trò | Trang tạm | Nội dung | Việc |
| --- | --- | --- | --- | --- | --- |
| M-11 | `/thiet-bi` | QL, SA toàn quyền; LT, HLV xem và báo hỏng | `equipment/pages/EquipmentPage.tsx` | Thiết bị theo phòng, báo hỏng, lịch và lịch sử bảo trì | API S3-32a/b Trọng Việt; màn S3-38 Anh Tú |
| M-12a | `/kho` | QL, SA (LT không vào) | `sales/pages/InventoryPage.tsx` | Sản phẩm, nhập hàng, điều chỉnh, tồn kho, hàng sắp hết theo `min_quantity` | API S3-35a Hùng Lân; màn S3-35b Minh Quân |
| M-12b | `/ban-hang` | LT, QL | `sales/pages/PosPage.tsx` | Bán tại quầy, khách lẻ không cần hồ sơ, hiện số tồn, gắn M-14b | API S3-36a Hùng Lân; màn S3-36b Minh Quân |
| M-13a | `/nhan-su/ca-lam` | QL, SA | `hr/pages/ShiftsPage.tsx` | Xếp ca; ghi ngoại lệ chấm công (vắng, đi muộn); danh sách nhân viên, sửa lương cứng và tỷ lệ hoa hồng | API S3-29a Đức Việt; màn S3-29b Gia Bảo |
| M-13b | `/nhan-su/luong` | QL, SA | `hr/pages/PayrollPage.tsx` | Bảng lương tháng: lương cứng, hoa hồng PT, khấu trừ, tổng; chốt, đã trả | API S3-31a Đức Việt; màn S3-31b Gia Bảo |
| M-13c | `/ca-cua-toi` | LT, HLV, QL | `hr/pages/MyShiftsPage.tsx` | Nhân viên xem ca và chấm công của mình, chỉ xem | API S3-29a; màn S3-29b Gia Bảo |
| M-14 | `/khuyen-mai` | QL, SA | `promotions/pages/PromotionsPage.tsx` | Tạo, sửa, ngừng, mở lại mã giảm giá | API S3-33 Trọng Việt; màn S3-39b Anh Tú |
| M-14b | (không có route) | LT, QL | `promotions/components/PromotionCodeInput.tsx` | Ô nhập mã dùng chung, áp lên hóa đơn chờ. Anh Tú gắn vào `/ban-goi`, `/hoa-don/{id}`; Minh Quân gắn vào `/ban-hang` | API S3-33; màn S3-39a Anh Tú |
| M-15 | `/bao-luu-chuyen-nhuong` | LT tạo yêu cầu; QL, SA duyệt | `membership-changes/pages/MembershipChangesPage.tsx` | Bảo lưu, chuyển nhượng, tạo hóa đơn phí | API S3-23 Hùng Lân; màn S3-24 Anh Tú |
| M-16 | `/bao-cao` | QL, SA | `reports/pages/ReportsPage.tsx` | 4 tab: theo gói, huấn luyện viên, lớp, tỷ lệ gia hạn; xuất Excel, PDF | API S3-26, S3-27a Đức Việt; màn S3-27b Minh Quân |
| M-17 | `/nhat-ky` | SA mọi chi nhánh; QL chi nhánh mình | `audit-logs/pages/AuditLogPage.tsx` | Lọc theo người, bảng, khoảng thời gian; xem chi tiết cũ/mới | API S3-20a Đức Việt; màn S3-20b Anh Tú |

### 8.3 Màn v4 (F18, F19)

| Mã | Đường dẫn | Vai trò | Trang tạm | Nội dung | Việc |
| --- | --- | --- | --- | --- | --- |
| M-18a | `/branches` | SA | `branches/pages/BranchesPage.tsx` | Thêm, sửa, ngừng, mở lại chi nhánh | API S3-30 Trọng Việt; màn S3-42 Anh Tú |
| M-18b | (thanh trên của nhân viên) | SA | `layouts/BranchSwitcher.tsx` | Ô chọn chi nhánh đang xem; các trang đọc qua hook `useSelectedBranch` | S3-42 Anh Tú |
| M-19 | `/member/thanh-tich` | HV | `gamification/pages/AchievementsPage.tsx` | Chuỗi ngày tập, huy hiệu, bảng xếp hạng trong chi nhánh | API S3-34a Trọng Việt; màn S3-34b Gia Bảo |
| M-19b | `/huy-hieu` | SA | `gamification/pages/BadgeCatalogPage.tsx` | Danh mục huy hiệu: thêm, sửa, ngừng dùng | API S3-34a; màn S3-34b Gia Bảo |

### 8.4 API mà giao diện cần, trước đây chưa có

| API | Dùng ở | Việc | Gộp trước |
| --- | --- | --- | --- |
| `GET /api/v1/trainers?branchId=` | M-03, M-04 | S3-44a | 03/12 |
| `GET /api/v1/members/me/pt-sessions?from=&to=` | M-03 | S3-44a | 03/12 |
| `GET /api/v1/members/{id}/pt-sessions` | M-06 | S3-44a | 03/12 |
| Buổi PT quá hạn chưa xác nhận của chi nhánh | M-06 | S3-44a | 03/12 |
| `GET /api/v1/rooms?branchId=` | M-04, M-11 | S3-32a | 03/12 |
| `POST`, `DELETE /api/v1/invoices/{id}/promotion` | M-14b | S3-33 | 05/12 |
| Danh sách nhân viên kèm lương cứng, tỷ lệ hoa hồng | M-13a | S3-29a | 06/12 |
| `GET /api/v1/branches` | M-18a, M-18b | S3-30 | 06/12 |

### 8.5 Menu

**Thanh dưới của hội viên tối đa 5 mục** (màn 360px không chứa nổi hơn): Trang chủ, Gói tập, Lớp học, PT, Thành tích.

**Menu nhân viên chia nhóm:**

| Nhóm | Mục |
| --- | --- |
| Quầy | Hội viên, Bán gói, Bán hàng, Check-in, Thanh toán, Bảo lưu và chuyển nhượng, Đặt lớp hộ, Buổi PT của hội viên |
| Lớp và PT | Lớp học (quản lý), Lịch dạy lớp nhóm, Lịch rảnh, Lịch dạy PT, Học viên |
| Vận hành | Gói tập, Khuyến mãi, Thiết bị, Kho, Ca làm, Lương, Ca của tôi |
| Báo cáo | Dashboard, Báo cáo, Nhật ký hoạt động |
| Chuỗi | Chi nhánh, Huy hiệu |

### 8.6 Không làm trong Sprint 3

- **Thêm nhân viên, tạo tài khoản nhân viên:** không làm. F13 chỉ cho sửa lương cứng và tỷ lệ hoa hồng. Báo cáo ghi là hướng phát triển.
- **Màn sửa cấu hình hệ thống (`system_configs`):** không làm. Tham số vẫn đọc từ `system_configs`, đổi bằng dữ liệu mẫu hoặc SQL.
- **Gộp ba API danh sách chi nhánh cũ** (`/dashboard/branches`, `/invoices/branches`, `/public/class-branches`): không làm, để tránh đụng mã người khác.

## 9. Giai đoạn kiểm thử và hoàn thiện (09/12 – 13/12)

Từ 00:00 ngày 09/12 **chỉ gộp PR sửa lỗi**. Mỗi PR sửa lỗi trỏ tới một issue `type:bug` và ghi rõ AC bị sai.

| Mã | Việc | Người làm | Hạn |
| --- | --- | --- | --- |
| S3-50 (#374) | **Nghiệm thu chéo trên staging:** mỗi người nghiệm thu US của người mình duyệt theo từng AC. Sprint 2 (F1–F10): bình luận vào issue US, đạt thì đóng. Sprint 3 (F11–F19): bình luận vào issue task giao diện của chức năng (ADR 0015). Lỗi thì mở `type:bug` | Mọi người; Phú Trọng điều phối | 10/12 |
| S3-51 | **Sửa lỗi:** ai viết mã thì sửa; lỗi nặng trước. Không kịp trước 12/12 thì báo cáo ghi là hạn chế đã biết | Mọi người | 12/12 |
| S3-52 (#372) | Quét bảo mật, kiểm sao lưu | Phú Trọng | 10/12 |
| S3-53 (#341) | Đo hiệu năng NF1, NF3 | Đức Việt | 11/12 |
| S3-54 (#365) | Kiểm giao diện NF4 | Gia Bảo | 10/12 |
| S3-55 (#352) | Kiểm thử phân quyền theo chi nhánh | Trọng Việt | 10/12 |
| S3-56 (#373) | Rà AC chưa có kiểm thử | Phú Trọng | 10/12 |
| S2-28 (#370) | Sơ đồ lớp thiết kế | Minh Quân | 11/12 |
| S3-06 (#377) | Ghép `specs/` thành SRS | Kim Tiến | 10/12 |
| S3-40 (#375) | Ảnh bằng chứng | Phú Trọng | 12/12 |
| S3-41 (#358) | Sinh lại bảng truy vết lần 2, lần cuối | Anh Tú | 12/12 |

## 10. Duyệt PR và nghiệm thu chéo

**Người duyệt chính** (cũng là người nghiệm thu chéo ở S3-50):

| PR của | Người duyệt chính | Vì sao |
| --- | --- | --- |
| Đức Việt (BE) | Hùng Lân | BE duyệt BE, xoay vòng để không ai duyệt quá nhiều |
| Hùng Lân (BE) | Trọng Việt | — |
| Trọng Việt (BE) | Đức Việt | — |
| Anh Tú (FE), Minh Quân (FE) | Gia Bảo | Duyệt FE chính |
| Gia Bảo (FE) | Anh Tú | — |
| Phú Trọng (N4, tài liệu kiểm thử) | Kim Tiến | — |

**Duyệt thêm** khi PR đụng mã người khác:

| PR | Duyệt thêm |
| --- | --- |
| Có tạo, thu tiền, hủy hóa đơn (F12, F14, F15, M-14b, M-12b) | Hùng Lân |
| Sửa `feature/groupclass` (S3-23, S3-57) | Gia Bảo |
| Sửa `feature/checkin` hoặc `CheckinPage` (S3-57, S3-42) | Minh Quân |
| F13 (đọc `staff`, `pt_sessions`) | Trọng Việt |
| API phụ trợ F9 (S3-44a) | Gia Bảo (người dùng API) |
| PR nền, migration `V9_xx`, F18 | Kim Tiến |

**Phú Trọng không duyệt mã** mà kiểm PR **sau khi gộp** trên staging (S3-37): chạy `quickstart.md` của chức năng đó và Postman, lệch AC thì mở `type:bug`.

**Người duyệt phản hồi trong ngày.** PR mở trước 18:00 phải có phản hồi trước 23:00.

## Rủi ro

1. **Ba BE gánh toàn bộ backend F11–F19.** Ước lượng theo số task Spec Kit: Trọng Việt khoảng 150, Đức Việt khoảng 110, Hùng Lân khoảng 95. Trọng Việt làm mỗi ngày một chức năng từ 03/12 đến 07/12. Trễ một ngày là F18 trễ theo, nên F18 đứng đầu thứ tự cắt.
2. **03/12: 5 PR nền chưa gộp** (hạn cũ của N1, N3, N5 là 02/12). Người duyệt ưu tiên gộp hết trong ngày 03/12.
3. **06/12: S3-30 (F18 chính).** Bốn việc F18 còn lại chờ nó, đều hạn 08/12.
4. **S3-31b (màn bảng lương) chờ S3-31a gộp cùng ngày 08/12.** Gia Bảo làm trước theo hợp đồng API. S3-31a không gộp trước 18:00 ngày 08/12 thì cắt S3-31b đầu tiên.
5. **Ngày 07–08/12 dồn nhiều PR.** Mở PR nhỏ và sớm, không đợi xong cả chức năng.
6. **Thiếu dữ liệu mẫu làm màn trông như hỏng.** Mỗi người tự kiểm màn của mình trên staging ngày 04/12.
7. **`tasks.md` còn ghi người và mã PR cũ.** Mục 5 là đúng; câu lệnh Spec Kit phải ghi rõ mã PR và người duyệt.

## 11. Chờ trưởng nhóm chốt

1. **Giữ hay cắt F18:** đã chốt **giữ** ở họp giữa sprint (#376). Mốc cắt 12:00 ngày 07/12 vẫn áp dụng (cuối mục 4).
2. **Hình thức nộp ngày 13/12** (nộp gì, ở đâu, có cần slide không): hỏi cô trước 09/12.
3. **PR chỉ có tài liệu** (sơ đồ, bảng truy vết): có cho người duyệt chính tự gộp không, hay vẫn chờ trưởng nhóm.
