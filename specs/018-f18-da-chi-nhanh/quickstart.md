# Quickstart: chạy thử F18

Kịch bản chứng minh F18 chạy đúng từ đầu đến cuối. Dùng làm khung cho collection Postman `postman/f18-da-chi-nhanh.postman_collection.json` và nghiệm thu chéo (S3-50). Kiểm phân quyền trên **mọi** API là S3-55, theo danh sách ở `tasks.md`.

## Chuẩn bị

- Backend chạy profile `local` (`docker compose up -d`, `./mvnw spring-boot:run -Dspring-boot.run.profiles=local`).
- Dữ liệu mẫu (S3-13): `CN01`, `CN02` đều `ACTIVE`, mỗi chi nhánh một quản lý, một lễ tân. Hội viên A chi nhánh gốc `CN01` có gói TIME toàn chuỗi `ACTIVE`; hội viên B chi nhánh gốc `CN01` chỉ có gói TIME riêng `CN01`; hội viên C có gói SESSION toàn chuỗi còn 5 buổi. Một buổi lớp của `CN02` hôm nay còn chỗ.
- Token: chủ chuỗi, quản lý `CN01`, lễ tân `CN01`, lễ tân `CN02`, hội viên A.

## Kịch bản quản lý chi nhánh (S3-30)

| # | Thao tác | Kết quả mong đợi | Chứng minh |
| --- | --- | --- | --- |
| 1 | CC `POST /branches` mã `CN03`, mở 06:00, đóng 22:00 | `201`, `ACTIVE`; nhật ký `CREATE` | AC-F18.2.1-01 |
| 2 | CC thêm lại `CN03` | `409` | AC-F18.2.1-02 |
| 3 | QL `CN01` `POST /branches` | `403` | AC-F18.2.1-06 |
| 4 | LT `CN02` `GET /branches` | Một phần tử `CN02` | AC-F18.1.1-02 |
| 5 | CC `GET /branches/{CN03}/open-items` | Mọi con số 0 | AC-F18.3.1-01 |
| 6 | CC `PUT /branches/{CN01}/deactivate` | `422` | AC-F18.3.1-03 |
| 7 | CC ngừng `CN03`, rồi ngừng lại lần nữa | `200`, rồi `422` | AC-F18.3.1-02, -06 |
| 8 | CC mở lại `CN03` | `200`, `ACTIVE` | AC-F18.3.1-05 |

## Kịch bản gói toàn chuỗi (S3-25)

| # | Thao tác | Kết quả mong đợi | Chứng minh |
| --- | --- | --- | --- |
| 1 | CC `POST /packages` `TC-TIME-30`, `branchId: null` | `201`, `branchId = null` | AC-F18.6.1-01 |
| 2 | QL `CN01` `PUT /packages/{TC-TIME-30}` | `403` | AC-F18.6.1-04 |
| 3 | LT `CN02` bán `TC-TIME-30` cho hội viên `CN02`, thu tiền | Gói `ACTIVE`, `branchId = null`, `soldBranchId = CN02` | AC-F18.7.1-01 |
| 4 | LT `CN02` lập hóa đơn với gói riêng `CN01` | `422` | AC-F18.7.1-02 |

## Kịch bản hội viên đến chi nhánh khác (issue F4, F8)

| # | Thao tác | Kết quả mong đợi | Chứng minh |
| --- | --- | --- | --- |
| 1 | LT `CN02` `GET /checkins/search-member?keyword=<mã A>` | `200`; chỉ có gói toàn chuỗi | AC-F18.7.2-01 |
| 2 | LT `CN02` `POST /checkins` cho A | `201`, `branchId = CN02` | AC-F18.7.2-02 |
| 3 | LT `CN02` tìm B | `404` | AC-F18.7.2-03 |
| 4 | LT `CN02` `GET /members/{A}` | `404` | AC-F18.7.2-04 |
| 5 | C check-in `CN01` rồi `CN02` cùng ngày | Còn 4 buổi; lượt `CN02` không trừ | AC-F18.7.2-05 |
| 6 | LT `CN02` đặt chỗ cho A vào buổi lớp `CN02`, rồi hủy | `201`, rồi `200` | AC-F18.7.2-06 |

## Kịch bản báo cáo toàn chuỗi (S3-28)

| # | Thao tác | Kết quả mong đợi | Chứng minh |
| --- | --- | --- | --- |
| 1 | CC `GET /reports/packages?from=&to=` không `branchId` | `scope = CHAIN`; tổng bằng tổng từng chi nhánh | AC-F18.8.1-01 |
| 2 | QL `CN01` gọi với `branchId` của `CN02` | Số liệu `CN01` | AC-F18.8.1-05 |

## Giao diện (S3-42)

Đăng nhập CC, mở `/branches`: thêm, sửa, ngừng (thấy hộp xác nhận có năm con số), mở lại. Đổi ô chọn trên thanh trên sang `CN02`, mở `/bao-cao`: số liệu đổi; tải lại trang vẫn giữ `CN02`; chọn "Toàn chuỗi" rồi mở dashboard: thấy lời nhắc. Đăng xuất, đăng nhập QL: thanh trên hiện tên chi nhánh, không có ô chọn. Thử ở màn rộng 360px. (AC-F18.4.1-01 đến -05)

## Kiểm thử tự động

```bash
cd backend
JAVA_TOOL_OPTIONS=-Duser.timezone=Asia/Ho_Chi_Minh ./mvnw test -Dtest='Branch*Test,*ChainPackage*Test,*VisitingMember*Test,*ChainReport*Test'
cd ../frontend
npm test -- --run src/features/branches src/layouts/BranchSwitcher
```

Kiểm thử mang mã TC ở đầu `@DisplayName` hoặc `it(...)`, ví dụ `TC-F18.3.1-02a`.
