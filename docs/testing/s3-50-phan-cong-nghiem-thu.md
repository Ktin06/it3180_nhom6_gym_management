# S3-50 · Checklist điều phối nghiệm thu chéo

[Issue #374](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/374) · [Staging](https://it3180-nhom6-gym-git-main-ktin06.vercel.app/login) · [Kế hoạch Sprint 3, mục 10](../plans/sprint-3-ke-hoach.md#10-duyệt-pr-và-nghiệm-thu-chéo)

**Ưu tiên** [#162](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/162), [#164](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/164) và [#165](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/165). Anh Tú và Đức Việt chạy các dòng đánh dấu **Ưu tiên** trước. Khi một US xuất hiện ở nhiều bảng, mỗi người chỉ xác nhận phần được giao ở dòng của mình. Nghiệm thu theo câu **User story** và các tiêu chí chấp nhận (AC) trong [SRS F1–F19](../requirements/srs/).

## Cách ghi kết quả

- `Đạt` khi các AC thuộc phần được giao đã đạt trên staging. `Lỗi #<số issue>` khi có AC không đạt, kể cả khi còn AC chưa chạy. Dẫn issue lỗi đã có hoặc mở issue `type:bug`, ghi mã AC, thao tác và kết quả thực tế. Dùng `Chưa chạy` khi còn AC chưa kiểm và các AC đã kiểm đều đạt. Ghi rõ điều kiện còn thiếu.
- Cột **US và issue nhận kết quả** dẫn tới nơi đăng bình luận. Với F1–F10, ghi trên issue US. Với F11–F19, ghi trên issue task giao diện, kể cả khi đã đóng. Riêng `US-F9.7.1` chưa có issue riêng, dùng các task #347, #361 và #366 theo phần kiểm. [ADR 0015](../decisions/0015-sprint-3-khong-tao-issue-user-story.md) · [SRS F9](../requirements/srs/dac-ta-use-case-f9-huan-luyen-vien.md#us-f971-hủy-buổi-pt)
- Bình luận ghi ngày chạy, tài khoản/vai trò, chi nhánh và kết quả theo AC. Chỉ đóng issue US khi đã đáp ứng đủ điều kiện về task, kiểm thử tự động và nghiệm thu chéo. Ảnh hoặc bảng từng bước có thể đính kèm để đối chiếu. [CONTRIBUTING, mục 5](../../CONTRIBUTING.md#5-định-nghĩa-hoàn-thành)
- [#157](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/157), [#159](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/159) và [#172](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/172) đã bỏ theo [ADR 0014](../decisions/0014-bo-danh-sach-cho-lop-hoc-nhom.md). Các ca đổi phòng hoặc đổi giờ lớp còn hiệu lực nằm ở [#162](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/162).

## Cách chọn tài khoản

Mỗi dòng ghi **vai trò trong câu US** và **tài khoản dùng để thực hiện phần được giao**. Với US cho phép nhiều vai trò thay thế nhau, bảng chọn một tài khoản phù hợp. Ví dụ, US-F2.3.1 ghi “Là Lễ tân” nên chỉ dùng `receptionist@example.com` để tìm hồ sơ. Hội viên được tìm là dữ liệu tra cứu.

Mỗi bảng xếp tính năng từ F1 đến F19. Trong cùng tính năng, các dòng dùng chung tài khoản nằm cạnh nhau. Email là tài khoản mẫu trong [seed staging](../../backend/src/main/resources/db/seed/README.md). “Hội viên QA” là tài khoản hội viên nhóm chuẩn bị với đúng gói, lịch hoặc hộp thư ghi trong dòng đó. Có thể dùng lại cùng tài khoản cho nhiều US khi đáp ứng đủ điều kiện. Với ca đổi mật khẩu, khóa tài khoản hoặc làm thay đổi gói, dùng dữ liệu QA riêng cho lượt chạy.

Một số phần việc được giao là thao tác tại quầy cho hội viên hoặc kiểm một AC dành riêng cho vai trò khác. Cột tài khoản ghi rõ **ai đăng nhập** cho thao tác đó. Khi AC yêu cầu hai người, kiểm quyền bị từ chối hoặc kiểm dữ liệu khác chi nhánh, ghi riêng mã AC và kết quả đối chứng trong bình luận. Chỉ đánh dấu Đạt khi đã kiểm đủ AC thuộc phần được giao.

<details>
<summary>Tra cứu tài khoản mẫu theo vai trò và chi nhánh</summary>

| Vai trò hoặc dữ liệu | Email đăng nhập | Dùng khi |
| --- | --- | --- |
| Khách | — | Mở cửa sổ riêng tư cho bảng giá, lịch lớp công khai hoặc ca chưa đăng nhập. |
| Chủ chuỗi | `admin@example.com` | Chọn chi nhánh khi màn yêu cầu, dùng phạm vi **Toàn chuỗi** cho báo cáo và nhật ký tương ứng. |
| Quản lý CN01 / CN02 | `manager@example.com` / `manager2@example.com` | Dùng đúng chi nhánh cho nghiệp vụ. Dùng tài khoản chi nhánh còn lại khi AC yêu cầu đối chiếu phạm vi. |
| Lễ tân CN01 / CN02 | `receptionist@example.com` / `receptionist2@example.com` | Thao tác tại quầy, bán và thu tiền, check-in, đặt/hủy hộ theo AC. |
| HLV CN01 | `trainer1@example.com` (`PT999001`) / `trainer2@example.com` (`PT999002`) | Chọn HLV được phân cho lớp hoặc buổi PT. Seed gán HLV 1 cho Yoga Cơ bản và HLV 2 cho Zumba Dance. |
| Hội viên CN01 | `member1@example.com` (`HV999001`) / `member2@example.com` (`HV999002`) | Chọn một tài khoản cho dữ liệu của mình, tài khoản kia khi AC cần phân biệt hai chủ sở hữu. |
| Hội viên CN02 | `member3@example.com` (`HV999012`) | Đối chiếu dữ liệu thuộc CN02 trong ca đa chi nhánh. |
| Hội viên có gói mẫu | `member4@example.com` (`HV999004`, TIME và SESSION) / `member6@example.com` (`HV999006`, PT) / `member7@example.com` (`HV999007`, TIME sắp hết hạn theo seed) | Dùng khi trạng thái hiện tại vẫn khớp AC. Có thể thay bằng hội viên QA có gói tương đương. |
| Hội viên có hóa đơn chờ mẫu | `member11@example.com` (`HV999011`, `HD999011`) | Dùng để đối chiếu nếu hóa đơn vẫn `PENDING`. Dùng hóa đơn QA riêng cho các lượt thu tiền hoặc hủy làm đổi trạng thái. |
| Hội viên có dữ liệu F19 | `an.f19@example.com` (`HV998001`, CN01) | Xem chuỗi ngày tập, huy hiệu và bảng xếp hạng; kiểm lại tháng có dữ liệu. |
| Tài khoản QA theo lượt chạy | Email nhóm kiểm thử chuẩn bị | Dùng email truy cập được hộp thư cho đăng ký, quên/đặt lại mật khẩu và nhận thư. Dùng tài khoản QA riêng cho ca đổi mật khẩu, khóa đăng nhập hoặc ngừng hoạt động. |

</details>

## Lưu ý trước khi nghiệm thu

**Email thật cho F1, F2 và F10.** Hùng Lân và Gia Bảo mỗi người dùng hộp thư cá nhân mình đọc được, tự nhập địa chỉ vào staging và tự mở thư. Tạo mật khẩu riêng cho tài khoản gym. Khi thử đăng ký mới (F1.1.1) hoặc cấp tài khoản cho hồ sơ có sẵn (F2.2.1), mỗi luồng cần một địa chỉ chưa gắn tài khoản. Có thể dùng hai bí danh nhận về cùng hộp thư nếu nhà cung cấp hỗ trợ. Với F1.5.1, dùng lại địa chỉ đã đăng ký để đặt lại mật khẩu. Với F10, dùng hội viên có hộp thư đó và gói sắp hết hoặc chỗ lớp sắp đến giờ. Kiểm cả mục thư rác. Ghi giờ yêu cầu, giờ nhận và kết quả mở liên kết. Che email cá nhân và toàn bộ liên kết chứa token trong ảnh hoặc bình luận.

**Dữ liệu #374** dùng được sau khi backend của môi trường đã nạp [seed nghiệm thu](../../backend/src/main/resources/db/seed/R__08_nghiem_thu_374.sql). Tài khoản mẫu dùng mật khẩu demo được nhóm cấp riêng. Xác nhận đúng chi nhánh, trạng thái gói và ngày giờ Việt Nam trước khi chạy.

| Ca | Tài khoản, hồ sơ và thứ tự chạy |
| --- | --- |
| F5.5.1 · Kim Tiến | Hai quản lý `manager@example.com` và `manager.qa374@example.com` cùng CN01. Mở hai phiên trình duyệt riêng, cùng mở hóa đơn **HD997374** của **HV997374** khi còn `PAID` và gói chưa dùng. Dành hóa đơn này cho AC-06. Các ca hoàn khác dùng hóa đơn riêng. Khi chạy lại AC-06, bán và thu một gói mới chưa dùng rồi ghi mã hóa đơn mới. |
| F9.3.1 · Đức Việt, Anh Tú, Gia Bảo | HLV `pt.qa374@example.com` (**PT997371**, CN01), học viên **HV997373**. Đức Việt dùng buổi **08:00** để xác nhận và **09:00** để ghi vắng qua API. Anh Tú làm tương tự tại **10:00** và **11:00** qua giao diện. Mỗi buổi phải đã bắt đầu và còn trong ngày. Gia Bảo dùng quản lý CN01 cho buổi **13:00 ngày hôm trước**. Kiểm trạng thái `BOOKED` trước khi thao tác. Nếu ngày nghiệm thu khác ngày nạp seed, người phụ trách dữ liệu chạy `CALL prepare_s3_50_pt();` trên CSDL local/staging của lượt chạy. Thủ tục giữ kết quả đã xử lý và cần gói PT còn đủ lượt. |
| F9.2.1 · danh sách HLV | **PT997371** hoạt động tại CN01, **PT997372** đã ngừng hoạt động tại CN01, **PT997373** hoạt động tại CN02. So sánh danh sách HLV theo chi nhánh và trạng thái trong AC-13. |
| F18.7.2 · check-in và đặt lớp chéo | **HV997371** (`cross.qa374@example.com`, CN01) có TIME toàn chuỗi. **HV997372** chỉ có TIME riêng CN01 để đối chứng. Check-in/out bằng `receptionist2@example.com` tại CN02. Đặt lớp bằng hội viên tại CN02, chọn **Yoga Cơ bản, Studio QA 374, thứ Hai 18:00**, HLV **PT997373**. Chọn buổi trong cửa sổ đặt và còn chỗ. Các bạn thử lần lượt, check-out hoặc hủy chỗ thử trước khi bàn giao cùng hồ sơ cho người tiếp theo. |
| F7.2.1 · Đức Việt | Với AC-05, bài `TC-F7.2.1-05a` trong [commit của #373](https://github.com/Ktin06/it3180_nhom6_gym_management/commit/0c507c157828ffc99fc148ead780464faf5d3824) tạo 10.000 hội viên và 50.020 lượt check-in trên PostgreSQL kiểm thử riêng. Tại thư mục `backend` của phiên bản có commit đó, chạy `.\mvnw.cmd "-Duser.timezone=Asia/Ho_Chi_Minh" "-Dtest=MemberPortalQueryIntegrationTest#checkinsRespondWithinTwoSecondsAtNf1Scale" test` với Docker. Ghi số bản ghi, mã HTTP, thời gian đo và môi trường. Các AC chức năng còn lại kiểm trên staging. |

Nếu chưa mở được hộp thư, chưa nạp seed hoặc dữ liệu đã được người khác sử dụng, ghi AC nào còn **Chưa chạy** và điều kiện cần chuẩn bị. Nếu hộp thư nhận thư bình thường, đã kiểm cả thư rác và tái hiện được lỗi gửi thư với dữ liệu hợp lệ, ghi **Lỗi #…** kèm thời điểm thử.

## Checklist theo thành viên

[Thái Hùng Lân](#thái-hùng-lân) · [Nguyễn Trọng Việt](#nguyễn-trọng-việt) · [Bùi Trần Đức Việt](#bùi-trần-đức-việt) · [Nguyễn Anh Tú](#nguyễn-anh-tú) · [Phạm Gia Bảo](#phạm-gia-bảo) · [Hoàng Kim Tiến](#hoàng-kim-tiến) · [Lê Phước Minh Quân](#lê-phước-minh-quân) · [Nguyễn Phú Trọng](#nguyễn-phú-trọng)

### Thái Hùng Lân

@hunglan25

| US và issue nhận kết quả | Vai trò trong US | Tài khoản dùng cho phần được giao | Công việc cần làm | Kết quả nghiệm thu |
| --- | --- | --- | --- | --- |
| `US-F1.1.1` · [#117](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/117) | Khách | Phiên khách, chưa đăng nhập (email mới) | Dùng email QA mới để đăng ký, rồi kiểm tài khoản và hồ sơ hội viên vừa được liên kết. | Chưa chạy |
| `US-F1.2.1` · [#118](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/118) | Người dùng có tài khoản | Hội viên QA riêng | Đăng nhập bằng email, kiểm trang đích của vai trò. Dùng tài khoản QA riêng cho ca khóa do nhập sai và ca ngừng hoạt động. | Chưa chạy |
| `US-F1.3.1` · [#119](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/119) | Người dùng đã đăng nhập | Hội viên QA riêng | Kiểm làm mới phiên, đăng xuất và phiên sau khi đăng xuất qua API. | Chưa chạy |
| `US-F1.4.1` · [#120](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/120) | Người dùng đã đăng nhập | Hội viên QA riêng | Kiểm đổi mật khẩu và đăng nhập lại bằng mật khẩu mới. | Chưa chạy |
| `US-F1.5.1` · [#121](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/121) | Người dùng quên mật khẩu | Tài khoản QA đã đăng ký bằng hộp thư của Hùng Lân | Từ màn quên mật khẩu, nhập email của tài khoản QA, mở thư, đặt mật khẩu mới rồi đăng nhập lại. | Chưa chạy |
| `US-F1.6.1` · [#122](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/122) | Quản lý chi nhánh | `manager@example.com` | Kiểm quyền truy cập của quản lý với dữ liệu CN01 và CN02. Đối với AC nêu vai trò, chủ sở hữu hoặc trạng thái khác, dùng đúng danh tính trong AC đó. | Chưa chạy |
| `US-F2.1.1` · [#123](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/123) | Lễ tân | `receptionist@example.com` | Tạo hồ sơ hội viên tại quầy bằng dữ liệu QA. | Chưa chạy |
| `US-F2.2.1` · [#124](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/124) | Lễ tân | `receptionist@example.com` | Tạo tài khoản cho hồ sơ QA có sẵn và kiểm thư thiết lập tài khoản. Dùng email nhận thư của người chạy, chưa gắn với tài khoản. | Chưa chạy |
| `US-F2.3.1` · [#125](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/125) | Lễ tân | `receptionist@example.com` | Tìm cùng một hồ sơ CN01 lần lượt bằng mã hội viên, số điện thoại và tiền tố họ tên. Mở kết quả và đối chiếu với hồ sơ mẫu. | Chưa chạy |
| `US-F2.4.1` · [#126](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/126) | Lễ tân | `receptionist@example.com` | Sửa thông tin một hồ sơ QA, đánh dấu ngừng hoạt động và kiểm tra trạng thái cùng lịch sử đã lưu. | Chưa chạy |
| `US-F3.1.2` · [#130](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/130) | Khách | Phiên khách, chưa đăng nhập | Kiểm API bảng giá công khai với danh sách gói đang bán. | Chưa chạy |
| `US-F10.1.1` · [#170](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/170) | Hội viên | Hội viên QA (gói sắp hết, có hộp thư) | Dùng hội viên có gói sắp hết hạn hoặc sắp hết buổi, kiểm chuông và thư nhắc sau khi tác vụ chạy. Ca email cần hộp thư QA đọc được. | Chưa chạy |
| `US-F10.2.1` · [#171](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/171) | Hội viên | Hội viên QA (đã đặt lớp, có hộp thư) | Dùng hội viên đã đặt lớp trong khung được nhắc, kiểm nội dung và thời điểm nhận thông báo. Ca email cần hộp thư QA đọc được. | Chưa chạy |
| `US-F10.4.1` · [#173](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/173) | Hội viên đã đặt chỗ lớp học nhóm | `member4@example.com` (đã đặt buổi có đổi giờ) | Mở thông báo của hội viên đã đặt chỗ sau khi buổi lớp đổi giờ. Đối chiếu tên lớp, giờ cũ và giờ mới. | Chưa chạy |
| `US-F10.5.1` · [#174](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/174) | Hội viên | `member4@example.com` (có thông báo chưa đọc) | Đọc danh sách của mình qua API, đánh dấu đã đọc và đối chiếu số thông báo chưa đọc. | Chưa chạy |
| `US-F13.1.1` · [#362](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/362) | Quản lý chi nhánh | `manager@example.com` | Xếp ca QA cho lễ tân hoặc HLV, kiểm khung giờ và chi nhánh theo AC. | Chưa chạy |
| `US-F13.1.2` · [#362](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/362) | Quản lý chi nhánh | `manager@example.com` | Sửa giờ, đổi người hoặc bỏ một ca chưa diễn ra. Mở lại lịch chi nhánh để kiểm tra thay đổi. | Chưa chạy |
| `US-F13.2.1` · [#362](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/362) | Quản lý chi nhánh | `manager@example.com` | Ghi vắng, đi muộn và về sớm, kiểm phạm vi theo chi nhánh. | Chưa chạy |
| `US-F13.4.1` · [#362](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/362) | Quản lý chi nhánh | `manager@example.com` | Kiểm sửa lương cứng và tỷ lệ hoa hồng trong phạm vi được phép. | Chưa chạy |
| `US-F13.5.1` · [#364](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/364) | Quản lý chi nhánh | `manager@example.com` | Tính bảng lương của kỳ QA sau khi xử lý các buổi PT quá hạn. Đối chiếu lương cứng, hoa hồng và khấu trừ. | Chưa chạy |
| `US-F13.5.2` · [#364](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/364) | Quản lý chi nhánh | `manager@example.com` | Chốt bảng lương của kỳ QA riêng, đánh dấu đã trả và kiểm lại trạng thái kỳ. | Chưa chạy |
| `US-F13.3.1` · [#362](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/362) | Lễ tân, huấn luyện viên hoặc quản lý | `receptionist@example.com` (lễ tân đã được xếp ca) | Mở Ca của tôi với tài khoản đã có ca, đối chiếu lịch trực và kết quả chấm công cá nhân. | Chưa chạy |
| `US-F16.1.1` · [#368](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/368) | Quản lý chi nhánh | `manager@example.com` | Đối chiếu doanh thu theo gói, giảm giá và hóa đơn đã thanh toán trong kỳ. | Chưa chạy |
| `US-F16.2.1` · [#368](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/368) | Quản lý chi nhánh | `manager@example.com` | Đối chiếu số buổi PT, lượt đến lớp và hoa hồng theo kỳ. | Chưa chạy |
| `US-F16.3.1` · [#368](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/368) | Quản lý chi nhánh | `manager@example.com` | Đối chiếu số lớp, số chỗ và tỷ lệ lấp đầy. | Chưa chạy |
| `US-F16.4.1` · [#368](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/368) | Quản lý chi nhánh | `manager@example.com` | Đối chiếu cách đếm gia hạn theo kỳ và chi nhánh. | Chưa chạy |
| `US-F16.5.1` · [#368](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/368) | Quản lý chi nhánh | `manager@example.com` | Mở tệp Excel/PDF và đối chiếu kỳ, phạm vi và số liệu. | Chưa chạy |
| `US-F16.1.2` · [#368](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/368) | Chủ chuỗi | `admin@example.com` | Chọn kỳ và chi nhánh trên màn báo cáo, lần lượt mở các tab và kiểm tất cả dùng đúng bộ lọc đã chọn. | Chưa chạy |
| `US-F17.1.1` · [#353](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/353) | Chủ chuỗi | `admin@example.com` | Chọn một thay đổi QA thuộc nhóm sự kiện S9, mở nhật ký và đối chiếu hành động, người thực hiện, thời điểm và chi nhánh. | Chưa chạy |
| `US-F17.2.1` · [#353](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/353) | Chủ chuỗi | `admin@example.com` | Kiểm lọc nhật ký toàn chuỗi theo thời gian, người thao tác và chi nhánh. | Chưa chạy |
| `US-F17.3.1` · [#353](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/353) | Chủ chuỗi | `admin@example.com` | Đối chiếu giá trị cũ và mới của một thay đổi QA. | Chưa chạy |
| `US-F17.1.2` · [#353](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/353) | Trưởng nhóm | Không cần đăng nhập staging để rà bằng chứng | Đối chiếu kiểm thử hoàn tiền và bằng chứng chủ chuỗi đọc nhật ký cũ theo AC-F17.1.2-04/05. Nếu cần chạy lại bước đọc, dùng `admin@example.com`. Ghi phần S9 còn thiếu cho người giữ mã. | Chưa chạy |
| `US-F17.2.2` · [#353](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/353) | Quản lý chi nhánh | `manager@example.com` | Đối chiếu danh sách nhật ký chi nhánh đang đăng nhập. | Chưa chạy |
| `US-F18.7.2` · [#384](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/384) | Hội viên có gói toàn chuỗi | `receptionist2@example.com` (lễ tân thao tác tại CN02) | Dùng hồ sơ hội viên CN01 có gói toàn chuỗi. Kiểm lễ tân CN02 tìm được người này khi check-in nhưng không mở được hồ sơ ngoài chi nhánh theo AC-F18.7.2-04. | Chưa chạy |
| `US-F18.8.1` · [#384](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/384) | Chủ chuỗi | `admin@example.com` | Chọn cùng kỳ, đối chiếu tổng báo cáo toàn chuỗi với số liệu từng chi nhánh. | Chưa chạy |

### Nguyễn Trọng Việt

@vietnguyen72

| US và issue nhận kết quả | Vai trò trong US | Tài khoản dùng cho phần được giao | Công việc cần làm | Kết quả nghiệm thu |
| --- | --- | --- | --- | --- |
| `US-F2.4.2` · [#127](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/127) | Lễ tân | `receptionist@example.com` | Tải rồi thay ảnh đại diện trên hồ sơ QA. Mở lại hồ sơ và đối chiếu ảnh mới. | Chưa chạy |
| `US-F3.1.1` · [#129](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/129) | Lễ tân | `receptionist@example.com` | Lọc danh mục tại quầy theo trạng thái đang bán và đã ngừng bán, đối chiếu các gói tìm được. | Chưa chạy |
| `US-F3.5.1` · [#134](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/134) | Lễ tân | `receptionist@example.com` | Bán và gia hạn gói tại quầy cho hồ sơ QA. | Chưa chạy |
| `US-F3.2.1` · [#131](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/131) | Quản lý chi nhánh | `manager@example.com` | Tạo gói tập QA của CN01 và kiểm dữ liệu đầu vào. | Chưa chạy |
| `US-F3.3.1` · [#132](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/132) | Quản lý chi nhánh | `manager@example.com` | Sửa thông tin gói QA, đối chiếu trường thay đổi. | Chưa chạy |
| `US-F3.4.1` · [#133](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/133) | Quản lý chi nhánh | `manager@example.com` | Ngừng bán một gói QA và kiểm trạng thái trong danh mục. Đối chiếu hiệu lực của gói đã bán trước đó. | Chưa chạy |
| `US-F5.1.1` · [#140](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/140) | Lễ tân | `receptionist@example.com` | Tạo VietQR cho hóa đơn QA đang chờ và đối chiếu số tiền. | Chưa chạy |
| `US-F5.2.1` · [#141](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/141) | Lễ tân | `receptionist@example.com` | Xác nhận đã thu tiền, đối chiếu phiếu thu và trạng thái gói. | Chưa chạy |
| `US-F5.3.1` · [#142](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/142) | Lễ tân | `receptionist@example.com` | Tra cứu và hủy một hóa đơn QA đang chờ theo quyền. | Chưa chạy |
| `US-F5.4.1` · [#143](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/143) | Lễ tân | `receptionist@example.com` | Mở hóa đơn đã thanh toán tại quầy, tải hoặc in PDF và đối chiếu số hóa đơn, số tiền trên chứng từ. | Chưa chạy |
| `US-F12.1.1` · [#367](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/367) | Chủ chuỗi | `admin@example.com` | Tạo SKU QA trong danh mục chung, đổi giá, ngừng rồi mở bán lại và kiểm trạng thái. | Chưa chạy |
| `US-F12.2.1` · [#367](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/367) | Quản lý chi nhánh | `manager@example.com` | Nhập hàng QA đúng chi nhánh và kiểm số tồn. | Chưa chạy |
| `US-F12.3.1` · [#367](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/367) | Quản lý chi nhánh | `manager@example.com` | Điều chỉnh tồn của SKU QA và đối chiếu lịch sử biến động. | Chưa chạy |
| `US-F12.3.2` · [#367](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/367) | Quản lý chi nhánh | `manager@example.com` | Đặt ngưỡng sắp hết theo chi nhánh và kiểm cảnh báo. | Chưa chạy |
| `US-F12.4.1` · [#367](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/367) | Quản lý chi nhánh | `manager@example.com` | Xem danh sách tồn của CN01, đối chiếu số lượng và cảnh báo sắp hết/hết hàng với ngưỡng của SKU. | Chưa chạy |
| `US-F12.5.1` · [#369](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/369) | Lễ tân | `receptionist@example.com` | Lập hóa đơn POS cho khách lẻ, chọn SKU và số lượng, áp mã hợp lệ rồi đối chiếu tổng tiền khi hóa đơn còn chờ. | Chưa chạy |
| `US-F12.6.1` · [#369](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/369) | Lễ tân | `receptionist@example.com` | Thu tiền hóa đơn POS QA. Đối chiếu chênh lệch tồn trước/sau theo SKU và số lượng đã bán bằng chứng từ hoặc dữ liệu kho của lượt chạy. | Chưa chạy |
| `US-F14.4.1` · [#355](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/355) | Lễ tân | `receptionist@example.com` | Áp mã vào hóa đơn QA đang chờ. Đối chiếu mức giảm và số tiền phải thu trên hóa đơn, rồi kiểm chứng từ sau thanh toán. | Chưa chạy |
| `US-F14.5.1` · [#355](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/355) | Lễ tân | `receptionist@example.com` | Gỡ mã hoặc hủy hóa đơn QA đang chờ theo AC. Đối chiếu lượt đã dùng của mã ở #346. | Chưa chạy |
| `US-F15.1.1` · [#356](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/356) | Lễ tân | `receptionist@example.com` | Tạo yêu cầu bảo lưu cho gói QA đang hoạt động và còn hạn. | Chưa chạy |
| `US-F15.4.1` · [#356](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/356) | Lễ tân | `receptionist@example.com` | Tạo chuyển nhượng giữa hai hồ sơ QA và đối chiếu hóa đơn phí. | Chưa chạy |
| `US-F15.5.1` · [#356](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/356) | Lễ tân | `receptionist@example.com` | Xác nhận thu phí, đối chiếu gói của người nhận và trạng thái chuyển nhượng. | Chưa chạy |
| `US-F15.2.1` · [#356](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/356) | Quản lý chi nhánh | `manager@example.com` | Duyệt và từ chối trên các yêu cầu QA riêng, kiểm trạng thái yêu cầu/gói. | Chưa chạy |
| `US-F15.3.1` · [#356](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/356) | Quản lý chi nhánh | `manager@example.com` | Kết thúc sớm một bảo lưu đang có hiệu lực, kiểm trạng thái gói và thời gian tập còn lại. | Chưa chạy |
| `US-F15.6.1` · [#356](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/356) | Quản lý chi nhánh | `manager@example.com` | Xem yêu cầu bảo lưu/chuyển nhượng trong phạm vi chi nhánh. | Chưa chạy |
| `US-F17.1.2` · [#353](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/353) | Trưởng nhóm | Không cần đăng nhập staging để rà bằng chứng | Rà bằng chứng #342 cho đổi giá, ngừng bán, hủy hóa đơn chờ và hoàn tiền. Đối chiếu bản ghi S9, ghi phần còn thiếu và dẫn issue xử lý. | Chưa chạy |
| `US-F18.6.1` · [#384](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/384) | Chủ chuỗi | `admin@example.com` | Tạo gói tập dùng toàn chuỗi, mở lại và kiểm phạm vi áp dụng tại các chi nhánh. | Chưa chạy |
| `US-F18.7.1` · [#384](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/384) | Lễ tân | `receptionist@example.com` | Bán gói toàn chuỗi cho hội viên QA tại CN01 và đối chiếu phạm vi gói được cấp. | Chưa chạy |

### Bùi Trần Đức Việt

@VietBTD306

| US và issue nhận kết quả | Vai trò trong US | Tài khoản dùng cho phần được giao | Công việc cần làm | Kết quả nghiệm thu |
| --- | --- | --- | --- | --- |
| `US-F2.5.1` · [#128](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/128) | Huấn luyện viên | `trainer1@example.com` (HLV được phân cho dữ liệu thử) | Ghi chỉ số cơ thể cho học viên có buổi PT do mình phụ trách, rồi mở lịch sử của học viên để đối chiếu giá trị và ngày đo. | Chưa chạy |
| `US-F7.1.1` · [#150](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/150) | Hội viên | `member4@example.com` | Mở Gói của tôi, đối chiếu trạng thái, ngày hiệu lực và số buổi còn lại với các gói của chính tài khoản. | Chưa chạy |
| `US-F7.2.1` · [#151](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/151) | Hội viên | `member4@example.com` (cần có lượt check-in) | Mở lịch sử check-in và đối chiếu ngày, giờ vào/ra với lượt tập đã ghi cho chính hội viên này. | Chưa chạy |
| `US-F7.3.1` · [#152](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/152) | Hội viên | `member4@example.com` (cần có hóa đơn chờ) | Mở danh sách hóa đơn của mình và đối chiếu trạng thái, gồm cả hóa đơn đang chờ. | Chưa chạy |
| `US-F7.4.1` · [#153](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/153) | Hội viên | `member4@example.com` | Gửi yêu cầu mua gói và đối chiếu hóa đơn/gói đang chờ. | Chưa chạy |
| `US-F7.5.1` · [#154](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/154) | Hội viên | `member4@example.com` | Chọn gói của mình đang dùng hoặc đã hết hạn để gửi yêu cầu gia hạn, rồi đối chiếu hóa đơn chờ và ngày nối tiếp theo AC. | Chưa chạy |
| `US-F9.1.1` · [#164](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/164) | PT | `trainer1@example.com` (HLV được phân cho dữ liệu thử) | **Ưu tiên.** Kiểm API tạo/sửa khung rảnh và xem lịch dạy của chính HLV. | Chưa chạy |
| `US-F9.4.1` · [#167](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/167) | PT | `trainer1@example.com` (HLV được phân cho dữ liệu thử) | Soạn và xem giáo án của học viên được phân. | Chưa chạy |
| `US-F9.5.1` · [#168](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/168) | PT | `trainer1@example.com` (HLV được phân cho dữ liệu thử) | Ghi nhật ký cho lượt PT đủ điều kiện và đối chiếu bản ghi. | Chưa chạy |
| `US-F9.6.1` · [#169](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/169) | PT hoặc Hội viên | `trainer1@example.com` (HLV được phân cho dữ liệu thử) | Đọc API tiến độ của học viên được phân, đối chiếu biểu đồ với nhật ký tập và số đo thực tế. | Chưa chạy |
| `US-F9.2.1` · [#165](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/165) | Hội viên | `member6@example.com` (gói PT còn hạn và còn buổi) | **Ưu tiên.** Kiểm API #347 bằng hội viên có gói PT còn buổi. Chọn HLV đang hoạt động cùng chi nhánh, đặt trong khung rảnh và đối chiếu buổi đã đặt. Đối chiếu danh sách HLV và quyền truy cập riêng theo AC-13, AC-14. | Chưa chạy |
| `US-F9.7.1` · [#347](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/347) | Hội viên hoặc Quản lý chi nhánh | `member6@example.com` (có buổi PT đã đặt) | Trên API #347, lấy danh sách buổi PT của mình, đối chiếu người sở hữu, trạng thái và thời gian của buổi có thể hủy. | Chưa chạy |
| `US-F9.3.1` · [#166](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/166) | PT | `pt.qa374@example.com` (PT997371) | Qua API, xác nhận buổi PT được phân đã diễn ra hoặc ghi vắng. Kiểm số buổi bị trừ và hạn xác nhận. Đối chiếu phần quản lý quá hạn theo AC. | Chưa chạy |
| `US-F11.1.1` · [#354](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/354) | Nhân viên chi nhánh | `receptionist@example.com` (lễ tân CN01) | Lọc thiết bị theo phòng và trạng thái tại chi nhánh đang làm việc, đối chiếu máy tốt và máy hỏng. | Chưa chạy |
| `US-F11.3.1` · [#354](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/354) | Lễ tân | `receptionist@example.com` | Báo hỏng thiết bị, kiểm phiếu và trạng thái thiết bị. | Chưa chạy |
| `US-F11.2.1` · [#354](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/354) | Quản lý chi nhánh | `manager@example.com` | Khai báo/cập nhật/thanh lý một thiết bị QA. | Chưa chạy |
| `US-F11.4.1` · [#354](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/354) | Quản lý chi nhánh | `manager@example.com` | Hẹn sửa cho máy hỏng, ghi lúc bắt đầu và hoàn tất cùng chi phí, đối chiếu phiếu và trạng thái máy. Kiểm trường hợp báo nhầm. | Chưa chạy |
| `US-F11.4.2` · [#354](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/354) | Quản lý chi nhánh | `manager@example.com` | Tạo lịch bảo trì cho một thiết bị đang tốt. | Chưa chạy |
| `US-F11.5.1` · [#354](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/354) | Quản lý chi nhánh | `manager@example.com` | Xem lịch sửa sắp tới và đối chiếu lịch sử sửa của một thiết bị tại CN01. | Chưa chạy |
| `US-F11.6.1` · [#354](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/354) | Quản lý chi nhánh | `manager@example.com` | Đối chiếu API chọn phòng đúng chi nhánh. | Chưa chạy |
| `US-F14.1.1` · [#357](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/357) | Quản lý chi nhánh | `manager@example.com` | Tạo mã QA theo phạm vi được phép. | Chưa chạy |
| `US-F14.2.1` · [#357](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/357) | Quản lý chi nhánh | `manager@example.com` | Sửa hạn dùng, số lượt hoặc ngừng mã QA thuộc CN01. Mở lại mã và kiểm thông tin đã lưu. | Chưa chạy |
| `US-F14.3.1` · [#357](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/357) | Quản lý chi nhánh | `manager@example.com` | Xem mã đang chạy tại CN01 và đối chiếu số lượt còn lại với lượt đã sử dụng. | Chưa chạy |
| `US-F14.4.1` · [#355](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/355) | Lễ tân | `receptionist@example.com` | Áp mã vào hóa đơn QA đang chờ, kiểm phạm vi và hiệu lực theo AC. | Chưa chạy |
| `US-F14.5.1` · [#355](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/355) | Lễ tân | `receptionist@example.com` | Gỡ mã trên hóa đơn QA đang chờ và đối chiếu lại tổng tiền. | Chưa chạy |
| `US-F18.1.1` · [#384](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/384) | Chủ chuỗi | `admin@example.com` | Xem danh sách toàn bộ chi nhánh, đối chiếu mã, tên và trạng thái từng cơ sở. | Chưa chạy |
| `US-F18.2.1` · [#384](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/384) | Chủ chuỗi | `admin@example.com` | Thêm hoặc sửa một chi nhánh QA. | Chưa chạy |
| `US-F18.3.1` · [#384](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/384) | Chủ chuỗi | `admin@example.com` | Ngừng và mở lại một chi nhánh QA có trạng thái phù hợp. | Chưa chạy |
| `US-F18.5.1` · [#384](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/384) | Chủ chuỗi | `admin@example.com` | Chọn CN01 rồi CN02 để đối chiếu bộ lọc dữ liệu của chủ chuỗi. Kiểm riêng giới hạn của nhân viên và hội viên bằng danh tính nêu trong từng AC. | Chưa chạy |
| `US-F18.7.2` · [#384](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/384) | Hội viên có gói toàn chuỗi | `cross.qa374@example.com` (HV997371) | Đặt/hủy lớp ở CN02 bằng hội viên. Với phần API check-in/out #383, lễ tân CN02 quét chính hồ sơ này. Đối chiếu với hồ sơ chỉ có gói CN01. | Chưa chạy |
| `US-F19.1.1` · [#363](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/363) | Hội viên | Hội viên QA (sắp đạt một mốc huy hiệu) | Dùng hồ sơ QA còn thiếu một lượt để đạt mốc. Sau check-in hợp lệ, mở thành tích của chính hội viên và kiểm huy hiệu được cấp đúng một lần. | Chưa chạy |
| `US-F19.2.1` · [#363](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/363) | Hội viên | `an.f19@example.com` | Kiểm API chuỗi ngày tập, huy hiệu đã đạt và đang tiến tới. | Chưa chạy |
| `US-F19.3.1` · [#363](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/363) | Hội viên | `an.f19@example.com` | Đối chiếu API bảng xếp hạng của chi nhánh nhà theo tháng có lượt tập, kiểm số ngày và thứ hạng. | Chưa chạy |
| `US-F19.4.1` · [#363](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/363) | Chủ chuỗi | `admin@example.com` | Tạo/sửa/ngừng/mở lại huy hiệu QA theo đặc tả. | Chưa chạy |

### Nguyễn Anh Tú

@natus26

| US và issue nhận kết quả | Vai trò trong US | Tài khoản dùng cho phần được giao | Công việc cần làm | Kết quả nghiệm thu |
| --- | --- | --- | --- | --- |
| `US-F1.3.1` · [#119](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/119) | Người dùng đã đăng nhập | Hội viên QA riêng | Đăng nhập cùng tài khoản trên hai tab, kiểm đồng bộ phiên khi làm mới và đăng xuất theo #216. | Chưa chạy |
| `US-F8.0.1` · [#155](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/155) | Khách | Phiên khách, chưa đăng nhập | Mở lịch lớp công khai và kiểm phần hiển thị của khách. | Chưa chạy |
| `US-F8.1.1` · [#156](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/156) | Hội viên có gói TIME | `member4@example.com` (gói TIME còn hiệu lực) | Đặt một chỗ bằng gói TIME còn hiệu lực trên lớp còn chỗ. Kiểm trạng thái đã đặt và sức chứa còn lại. | Chưa chạy |
| `US-F8.3.1` · [#158](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/158) | Hội viên | `member4@example.com` (có chỗ đã đặt) | Hủy chỗ bằng tài khoản hội viên, kiểm việc trả chỗ và quy tắc hủy. | Chưa chạy |
| `US-F8.5.1` · [#160](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/160) | Huấn luyện viên | `trainer1@example.com` (HLV được phân cho dữ liệu thử) | Mở lịch dạy của mình và đối chiếu danh sách buổi với lịch lớp được phân công. | Chưa chạy |
| `US-F8.6.1` · [#161](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/161) | Huấn luyện viên | `trainer1@example.com` (HLV được phân cho dữ liệu thử) | Điểm danh lớp được phân, kiểm sửa điểm danh và gỡ khóa đặt lớp ở phần #360. | Chưa chạy |
| `US-F8.7.1` · [#162](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/162) | Quản lý chi nhánh | `manager@example.com` | **Ưu tiên.** Trên màn #360, tạo lịch lặp, phân phòng và HLV, rồi đổi hoặc hủy một buổi. Kiểm các buổi còn lại. | Chưa chạy |
| `US-F8.8.1` · [#163](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/163) | Quản lý chi nhánh | `manager@example.com` | Tạo lịch lặp QA và đối chiếu ngày, giờ, phòng, HLV của các buổi hệ thống tự sinh. | Chưa chạy |
| `US-F9.1.1` · [#164](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/164) | PT | `trainer1@example.com` (HLV được phân cho dữ liệu thử) | **Ưu tiên.** Chạy giao diện lịch rảnh và lịch dạy #359, kiểm lịch của HLV đăng nhập. | Chưa chạy |
| `US-F9.2.1` · [#165](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/165) | Hội viên | `member6@example.com` (gói PT còn hạn và còn buổi) | **Ưu tiên.** Chọn HLV có khung rảnh rồi đặt buổi trên màn hội viên #361. Kiểm thông tin buổi được tạo. | Chưa chạy |
| `US-F9.6.1` · [#169](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/169) | PT hoặc Hội viên | `member6@example.com` (có số đo hoặc nhật ký) | Mở tab tiến độ trên màn hội viên #361, đối chiếu dữ liệu hiển thị. | Chưa chạy |
| `US-F9.7.1` · [#361](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/361) | Hội viên hoặc Quản lý chi nhánh | `member6@example.com` (có buổi PT đã đặt) | Mở danh sách buổi PT của mình và thử hủy buổi phù hợp qua giao diện hội viên. | Chưa chạy |
| `US-F9.3.1` · [#166](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/166) | PT | `pt.qa374@example.com` (PT997371) | Trên màn lịch dạy #359, xác nhận đã diễn ra hoặc ghi vắng với buổi đủ điều kiện. | Chưa chạy |
| `US-F13.1.1` · [#362](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/362) | Quản lý chi nhánh | `manager@example.com` | Xếp ca trên giao diện nhân sự cho lễ tân QA. | Chưa chạy |
| `US-F13.1.2` · [#362](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/362) | Quản lý chi nhánh | `manager@example.com` | Sửa giờ, đổi người hoặc bỏ một ca chưa diễn ra. Mở lại lịch chi nhánh để kiểm tra thay đổi. | Chưa chạy |
| `US-F13.2.1` · [#362](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/362) | Quản lý chi nhánh | `manager@example.com` | Chấm công trên ca QA đủ điều kiện, đối chiếu vắng, đi muộn, về sớm. | Chưa chạy |
| `US-F13.4.1` · [#362](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/362) | Quản lý chi nhánh | `manager@example.com` | Kiểm màn sửa lương cứng và tỷ lệ hoa hồng theo quyền. | Chưa chạy |
| `US-F13.5.1` · [#364](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/364) | Quản lý chi nhánh | `manager@example.com` | Tính bảng lương của kỳ QA sau khi xử lý các buổi PT quá hạn. Đối chiếu lương cứng, hoa hồng và khấu trừ. | Chưa chạy |
| `US-F13.5.2` · [#364](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/364) | Quản lý chi nhánh | `manager@example.com` | Chốt bảng lương của kỳ QA riêng, đánh dấu đã trả và kiểm lại trạng thái kỳ. | Chưa chạy |
| `US-F13.3.1` · [#362](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/362) | Lễ tân, huấn luyện viên hoặc quản lý | `receptionist@example.com` (lễ tân đã được xếp ca) | Mở Ca của tôi với tài khoản đã có ca, đối chiếu lịch trực và kết quả chấm công cá nhân. | Chưa chạy |
| `US-F18.7.2` · [#384](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/384) | Hội viên có gói toàn chuỗi | `receptionist2@example.com` (lễ tân thao tác tại CN02) | Kiểm nhãn chi nhánh gốc ở màn check-in #431 cho một hội viên CN01 có gói toàn chuỗi. So sánh với nhãn của hội viên CN02. | Chưa chạy |
| `US-F19.2.1` · [#363](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/363) | Hội viên | `an.f19@example.com` | Mở thành tích hội viên, xem chuỗi ngày và huy hiệu. | Chưa chạy |
| `US-F19.3.1` · [#363](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/363) | Hội viên | `an.f19@example.com` | Mở bảng xếp hạng ở tháng có dữ liệu, đối chiếu phạm vi chi nhánh và thứ hạng. | Chưa chạy |
| `US-F19.4.1` · [#363](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/363) | Chủ chuỗi | `admin@example.com` | Kiểm giao diện quản lý danh mục huy hiệu QA. | Chưa chạy |

### Phạm Gia Bảo

@GamBug

| US và issue nhận kết quả | Vai trò trong US | Tài khoản dùng cho phần được giao | Công việc cần làm | Kết quả nghiệm thu |
| --- | --- | --- | --- | --- |
| `US-F2.2.1` · [#124](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/124) | Lễ tân | `receptionist@example.com` | Tạo tài khoản từ hồ sơ QA có sẵn trên giao diện và kiểm thư thiết lập. Dùng email nhận thư của người chạy, chưa gắn với tài khoản. | Chưa chạy |
| `US-F2.4.2` · [#127](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/127) | Lễ tân | `receptionist@example.com` | Tải rồi thay ảnh đại diện trên hồ sơ QA. Mở lại hồ sơ và đối chiếu ảnh mới. | Chưa chạy |
| `US-F3.1.2` · [#130](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/130) | Khách | Phiên khách, chưa đăng nhập | Mở bảng giá công khai và đối chiếu thông tin gói đang bán. | Chưa chạy |
| `US-F3.2.1` · [#131](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/131) | Quản lý chi nhánh | `manager@example.com` | Thêm gói QA từ danh mục. | Chưa chạy |
| `US-F3.3.1` · [#132](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/132) | Quản lý chi nhánh | `manager@example.com` | Sửa gói QA và kiểm thông tin hiển thị lại. | Chưa chạy |
| `US-F3.4.1` · [#133](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/133) | Quản lý chi nhánh | `manager@example.com` | Ngừng bán một gói QA và kiểm trạng thái trong danh mục. Đối chiếu hiệu lực của gói đã bán trước đó. | Chưa chạy |
| `US-F3.5.1` · [#134](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/134) | Lễ tân | `receptionist@example.com` | Bán và gia hạn cho hồ sơ QA từ màn tại quầy. | Chưa chạy |
| `US-F4.1.1` · [#135](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/135) | Lễ tân hoặc Quản lý chi nhánh | `receptionist@example.com` | Tra cứu và đối chiếu ảnh hồ sơ QA tại quầy. | Chưa chạy |
| `US-F4.2.1` · [#136](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/136) | Lễ tân hoặc Quản lý chi nhánh | `receptionist@example.com` | Check-in hồ sơ QA có gói đang hiệu lực, đối chiếu thông báo và số buổi. | Chưa chạy |
| `US-F4.3.1` · [#137](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/137) | Hệ thống | `receptionist@example.com` (lễ tân kích hoạt bằng check-in) | Check-in hội viên QA đã đặt lớp trong khung phù hợp, kiểm trạng thái đến lớp. | Chưa chạy |
| `US-F4.4.1` · [#138](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/138) | Lễ tân hoặc Quản lý chi nhánh | `receptionist@example.com` | Check-out người đang ở phòng tập và đối chiếu trạng thái. | Chưa chạy |
| `US-F4.5.1` · [#139](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/139) | Lễ tân hoặc Quản lý chi nhánh | `receptionist@example.com` | Mở lịch sử check-in trong ngày và đối chiếu dữ liệu chi nhánh. | Chưa chạy |
| `US-F6.1.1` · [#145](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/145) | Lễ tân, Quản lý chi nhánh hoặc Chủ chuỗi | `manager@example.com` | Đối chiếu số người đang có mặt và tổng lượt check-in hôm nay với các lượt vào/ra tại CN01. | Chưa chạy |
| `US-F6.2.1` · [#146](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/146) | Lễ tân, Quản lý chi nhánh hoặc Chủ chuỗi | `manager@example.com` | Đối chiếu lượt check-in theo khung giờ. | Chưa chạy |
| `US-F6.3.1` · [#147](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/147) | Lễ tân, Quản lý chi nhánh hoặc Chủ chuỗi | `manager@example.com` | Đối chiếu doanh thu hôm nay tại CN01, gồm tổng tiền, tiền mặt và chuyển khoản. | Chưa chạy |
| `US-F6.4.1` · [#148](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/148) | Lễ tân hoặc Quản lý chi nhánh | `manager@example.com` | Đối chiếu danh sách gói sắp hết hạn. | Chưa chạy |
| `US-F6.5.1` · [#149](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/149) | Lễ tân hoặc Quản lý chi nhánh | `manager@example.com` | Kiểm lượt vào/ra mới hiển thị trên dashboard. | Chưa chạy |
| `US-F8.1.1` · [#156](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/156) | Hội viên có gói TIME | `receptionist@example.com` (lễ tân đặt hộ) | Trên #366, đặt hộ hội viên có gói TIME hợp lệ. Đối chiếu người được đặt và số chỗ còn lại theo AC-F8.1.1-09. | Chưa chạy |
| `US-F8.3.1` · [#158](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/158) | Hội viên | `receptionist@example.com` (lễ tân hủy hộ) | Trên #366, hủy hộ chỗ đã đặt của hội viên, kiểm trạng thái chỗ và phạm vi hủy theo AC-F8.3.1-08. | Chưa chạy |
| `US-F9.3.1` · [#166](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/166) | PT | `manager@example.com` (AC quá hạn, quản lý xử lý) | Mở danh sách buổi PT quá hạn chưa xác nhận tại #366. Xử lý một buổi quá hạn của CN01 và đối chiếu nhật ký. HLV xác nhận trong hạn ở phần #359. | Chưa chạy |
| `US-F9.7.1` · [#366](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/366) | Hội viên hoặc Quản lý chi nhánh | `manager@example.com` (quản lý hủy hộ) | Trên màn #366, hủy hộ một buổi sắp diễn ra khi PT bận, nhập lý do và đối chiếu trạng thái theo AC-F9.7.1-05/06. | Chưa chạy |
| `US-F10.5.1` · [#174](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/174) | Hội viên | `member4@example.com` (có thông báo chưa đọc) | Mở chuông, đọc thông báo và đối chiếu số chưa đọc. | Chưa chạy |
| `US-F11.1.1` · [#354](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/354) | Nhân viên chi nhánh | `receptionist@example.com` (lễ tân CN01) | Lọc thiết bị theo phòng và trạng thái tại chi nhánh đang làm việc, đối chiếu máy tốt và máy hỏng. | Chưa chạy |
| `US-F11.3.1` · [#354](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/354) | Lễ tân | `receptionist@example.com` | Báo hỏng thiết bị và đối chiếu phiếu hiển thị. | Chưa chạy |
| `US-F11.2.1` · [#354](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/354) | Quản lý chi nhánh | `manager@example.com` | Khai báo/cập nhật/thanh lý thiết bị QA trên giao diện. | Chưa chạy |
| `US-F11.4.1` · [#354](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/354) | Quản lý chi nhánh | `manager@example.com` | Hẹn sửa cho máy hỏng, ghi lúc bắt đầu và hoàn tất cùng chi phí, đối chiếu phiếu và trạng thái máy. Kiểm trường hợp báo nhầm. | Chưa chạy |
| `US-F11.4.2` · [#354](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/354) | Quản lý chi nhánh | `manager@example.com` | Tạo lịch bảo trì trên giao diện cho máy đang tốt. | Chưa chạy |
| `US-F11.5.1` · [#354](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/354) | Quản lý chi nhánh | `manager@example.com` | Xem lịch sửa sắp tới và đối chiếu lịch sử sửa của một thiết bị tại CN01. | Chưa chạy |
| `US-F11.6.1` · [#354](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/354) | Quản lý chi nhánh | `manager@example.com` | Kiểm chọn phòng đúng chi nhánh từ màn thiết bị. | Chưa chạy |
| `US-F12.1.1` · [#367](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/367) | Chủ chuỗi | `admin@example.com` | Tạo SKU QA trong danh mục chung, đổi giá, ngừng rồi mở bán lại và kiểm trạng thái. | Chưa chạy |
| `US-F12.2.1` · [#367](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/367) | Quản lý chi nhánh | `manager@example.com` | Nhập hàng QA và kiểm tồn sau giao dịch. | Chưa chạy |
| `US-F12.3.1` · [#367](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/367) | Quản lý chi nhánh | `manager@example.com` | Điều chỉnh tồn và đối chiếu lịch sử trên màn kho. | Chưa chạy |
| `US-F12.3.2` · [#367](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/367) | Quản lý chi nhánh | `manager@example.com` | Đặt ngưỡng cảnh báo của SKU QA và kiểm hiển thị. | Chưa chạy |
| `US-F12.4.1` · [#367](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/367) | Quản lý chi nhánh | `manager@example.com` | Xem danh sách tồn của CN01, đối chiếu số lượng và cảnh báo sắp hết/hết hàng với ngưỡng của SKU. | Chưa chạy |
| `US-F12.5.1` · [#369](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/369) | Lễ tân | `receptionist@example.com` | Lập hóa đơn POS cho khách lẻ, chọn SKU và số lượng, áp mã hợp lệ rồi đối chiếu tổng tiền khi hóa đơn còn chờ. | Chưa chạy |
| `US-F12.6.1` · [#369](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/369) | Lễ tân | `receptionist@example.com` | Thu tiền hóa đơn POS QA. Đối chiếu chênh lệch tồn trước/sau theo SKU và số lượng đã bán bằng chứng từ hoặc dữ liệu kho của lượt chạy. | Chưa chạy |
| `US-F14.1.1` · [#357](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/357) | Quản lý chi nhánh | `manager@example.com` | Tạo mã QA trên màn khuyến mãi theo phạm vi. | Chưa chạy |
| `US-F14.2.1` · [#357](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/357) | Quản lý chi nhánh | `manager@example.com` | Sửa hạn dùng, số lượt hoặc ngừng mã QA thuộc CN01. Mở lại mã và kiểm thông tin đã lưu. | Chưa chạy |
| `US-F14.3.1` · [#357](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/357) | Quản lý chi nhánh | `manager@example.com` | Xem mã đang chạy tại CN01 và đối chiếu số lượt còn lại với lượt đã sử dụng. | Chưa chạy |
| `US-F14.4.1` · [#355](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/355) | Lễ tân | `receptionist@example.com` | Áp mã vào hóa đơn QA đang chờ và đối chiếu tổng tiền. | Chưa chạy |
| `US-F14.5.1` · [#355](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/355) | Lễ tân | `receptionist@example.com` | Gỡ mã trên giao diện và đối chiếu lại tổng tiền hoặc VietQR nếu đã mở. | Chưa chạy |
| `US-F15.1.1` · [#356](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/356) | Lễ tân | `receptionist@example.com` | Tạo yêu cầu bảo lưu từ hồ sơ có gói QA đủ điều kiện. | Chưa chạy |
| `US-F15.4.1` · [#356](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/356) | Lễ tân | `receptionist@example.com` | Tạo chuyển nhượng giữa hai hồ sơ QA và kiểm hóa đơn phí. | Chưa chạy |
| `US-F15.5.1` · [#356](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/356) | Lễ tân | `receptionist@example.com` | Thu phí, rồi đối chiếu gói chuyển sang người nhận. | Chưa chạy |
| `US-F15.2.1` · [#356](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/356) | Quản lý chi nhánh | `manager@example.com` | Duyệt/từ chối yêu cầu từ tài khoản có quyền. | Chưa chạy |
| `US-F15.3.1` · [#356](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/356) | Quản lý chi nhánh | `manager@example.com` | Kết thúc sớm một bảo lưu đang có hiệu lực, kiểm trạng thái gói và thời gian tập còn lại. | Chưa chạy |
| `US-F15.6.1` · [#356](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/356) | Quản lý chi nhánh | `manager@example.com` | Mở danh sách yêu cầu theo phạm vi được phép. | Chưa chạy |
| `US-F16.1.1` · [#368](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/368) | Quản lý chi nhánh | `manager@example.com` | Mở tab Theo gói và đối chiếu biểu đồ với bảng. | Chưa chạy |
| `US-F16.2.1` · [#368](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/368) | Quản lý chi nhánh | `manager@example.com` | Mở tab Theo huấn luyện viên, đối chiếu số buổi và hoa hồng. | Chưa chạy |
| `US-F16.3.1` · [#368](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/368) | Quản lý chi nhánh | `manager@example.com` | Mở tab Theo lớp và đối chiếu tỷ lệ lấp đầy. | Chưa chạy |
| `US-F16.4.1` · [#368](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/368) | Quản lý chi nhánh | `manager@example.com` | Mở tab tỷ lệ gia hạn/giữ chân và đối chiếu kỳ đã chọn. | Chưa chạy |
| `US-F16.5.1` · [#368](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/368) | Quản lý chi nhánh | `manager@example.com` | Xuất Excel/PDF và đối chiếu nội dung tệp với màn hình. | Chưa chạy |
| `US-F16.1.2` · [#368](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/368) | Chủ chuỗi | `admin@example.com` | Chọn kỳ và chi nhánh trên màn báo cáo, lần lượt mở các tab và kiểm tất cả dùng đúng bộ lọc đã chọn. | Chưa chạy |
| `US-F17.2.1` · [#353](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/353) | Chủ chuỗi | `admin@example.com` | Mở nhật ký toàn chuỗi, thử đổi ngày, chi nhánh và người thao tác. | Chưa chạy |
| `US-F17.3.1` · [#353](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/353) | Chủ chuỗi | `admin@example.com` | Mở chi tiết và đối chiếu giá trị cũ/mới. | Chưa chạy |
| `US-F17.2.2` · [#353](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/353) | Quản lý chi nhánh | `manager@example.com` | Đối chiếu nhật ký hiển thị theo chi nhánh. | Chưa chạy |
| `US-F18.1.1` · [#384](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/384) | Chủ chuỗi | `admin@example.com` | Xem danh sách toàn bộ chi nhánh, đối chiếu mã, tên và trạng thái từng cơ sở. | Chưa chạy |
| `US-F18.2.1` · [#384](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/384) | Chủ chuỗi | `admin@example.com` | Thêm/sửa một chi nhánh QA trên giao diện. | Chưa chạy |
| `US-F18.3.1` · [#384](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/384) | Chủ chuỗi | `admin@example.com` | Ngừng/mở lại một chi nhánh QA và kiểm lại danh sách. | Chưa chạy |
| `US-F18.4.1` · [#384](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/384) | Chủ chuỗi | `admin@example.com` | Trên thanh điều hướng, chọn một chi nhánh rồi chọn toàn chuỗi, đối chiếu phạm vi đang xem khi chuyển trang. | Chưa chạy |
| `US-F18.6.1` · [#384](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/384) | Chủ chuỗi | `admin@example.com` | Tạo gói tập dùng toàn chuỗi, mở lại và kiểm phạm vi áp dụng tại các chi nhánh. | Chưa chạy |
| `US-F18.8.1` · [#384](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/384) | Chủ chuỗi | `admin@example.com` | Chọn cùng kỳ, đối chiếu tổng báo cáo toàn chuỗi với số liệu từng chi nhánh. | Chưa chạy |
| `US-F18.7.2` · [#384](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/384) | Hội viên có gói toàn chuỗi | `receptionist2@example.com` (lễ tân thao tác tại CN02) | Trên #384, tìm hội viên CN01 có gói toàn chuỗi và thực hiện check-in tại CN02. Đối chiếu kết quả với hồ sơ chỉ có gói tại CN01. | Chưa chạy |

### Hoàng Kim Tiến

@Ktin06

| US và issue nhận kết quả | Vai trò trong US | Tài khoản dùng cho phần được giao | Công việc cần làm | Kết quả nghiệm thu |
| --- | --- | --- | --- | --- |
| `US-F5.5.1` · [#144](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/144) | Quản lý chi nhánh | `manager@example.com` · `manager.qa374@example.com` (AC-06) | Hoàn toàn bộ hóa đơn QA đã thu, có gói chưa dùng. Kiểm lý do, trạng thái và nhật ký. Riêng AC-F5.5.1-06 cần hai quản lý cùng CN01 thao tác trên cùng hóa đơn HD997374. | Chưa chạy |

### Lê Phước Minh Quân

@minhquan1608

| US và issue nhận kết quả | Vai trò trong US | Tài khoản dùng cho phần được giao | Công việc cần làm | Kết quả nghiệm thu |
| --- | --- | --- | --- | --- |
| `US-F18.7.2` · [#384](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/384) | Hội viên có gói toàn chuỗi | `receptionist2@example.com` (lễ tân thao tác tại CN02) | Đối chiếu #383 và #384. Check-in và check-out tại CN02 cho hồ sơ CN01 có gói toàn chuỗi. Kiểm lượt nằm trong lịch sử CN02. Khi đối chiếu lịch sử CN01, dùng lễ tân CN01. | Chưa chạy |

### Nguyễn Phú Trọng

@trongnp-hust

| US và issue nhận kết quả | Vai trò trong US | Tài khoản dùng cho phần được giao | Công việc cần làm | Kết quả nghiệm thu |
| --- | --- | --- | --- | --- |
| `S3-50` · [#374](https://github.com/Ktin06/it3180_nhom6_gym_management/issues/374) | Điều phối | Theo ca cần kiểm lại | Theo dõi bình luận, nhắc các mục chưa chạy, đối chiếu issue lỗi và tổng hợp kết quả theo người nghiệm thu. | Chưa chạy |
