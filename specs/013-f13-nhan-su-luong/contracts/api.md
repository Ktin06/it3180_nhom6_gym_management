# API contract: F13 – Nhân sự và lương

File này là **mục G** của SRS. Mọi API có `Authorization: Bearer <access_token>`, lỗi trả `ProblemDetail` tiếng Việt.

Vai trò viết tắt: QL = Quản lý chi nhánh, CC = Chủ chuỗi, LT = Lễ tân, HLV = Huấn luyện viên. Hội viên nhận `403` trên mọi API dưới đây.

| # | Phương thức và đường dẫn | Vai trò | UC | Màn hình |
| --- | --- | --- | --- | --- |
| 1 | `GET /api/v1/hr/shifts` | QL, CC | UC-F13.1 | M-13a |
| 2 | `POST /api/v1/hr/shifts` | QL | UC-F13.1 | M-13a |
| 3 | `PUT /api/v1/hr/shifts/{id}` | QL | UC-F13.1 | M-13a |
| 4 | `DELETE /api/v1/hr/shifts/{id}` | QL | UC-F13.1 | M-13a |
| 5 | `PUT /api/v1/hr/shifts/{id}/attendance` | QL | UC-F13.2 | M-13a |
| 6 | `GET /api/v1/hr/my-shifts` | LT, HLV, QL | UC-F13.3 | M-13c |
| 7 | `GET /api/v1/hr/staff` | QL, CC | UC-F13.4 | M-13a |
| 8 | `PUT /api/v1/hr/staff/{id}/salary` | QL, CC | UC-F13.4 | M-13a |
| 9 | `GET /api/v1/hr/payrolls` | QL, CC | UC-F13.5 | M-13b |
| 10 | `POST /api/v1/hr/payrolls/calculate` | QL | UC-F13.5 | M-13b |
| 11 | `POST /api/v1/hr/payrolls/confirm` | QL | UC-F13.5 | M-13b |
| 12 | `POST /api/v1/hr/payrolls/mark-paid` | QL | UC-F13.5 | M-13b |
| — | `GET /api/v1/dashboard/branches` (có sẵn, F6) | CC | — | Chọn chi nhánh trên M-13a, M-13b |

**Tham số `branchId`** (API 1, 7, 9): CC bắt buộc (thiếu: `400` *"Chủ chuỗi cần chọn chi nhánh."*; không tồn tại: `404` *"Không tìm thấy chi nhánh."*); QL bỏ qua, luôn là chi nhánh của mình (research R11).

**Đối tượng ca** (dùng ở API 1–6):

```json
{
  "id": 51,
  "staffId": 4,
  "staffCode": "NV004",
  "staffName": "Trần Văn An",
  "role": "TRAINER",
  "date": "2026-12-10",
  "startTime": "06:00",
  "endTime": "14:00",
  "startAt": "2026-12-09T23:00:00Z",
  "endAt": "2026-12-10T07:00:00Z",
  "attendance": {
    "status": "LATE",
    "checkInAt": "2026-12-09T23:25:00Z",
    "checkOutAt": null
  },
  "started": true
}
```

`attendance.status` là `NOT_STARTED` (ca chưa bắt đầu, không có trong DB), `ON_TIME` (kể cả ca không có dòng `attendances`), `LATE`, `EARLY_LEAVE`, `ABSENT`. `date`, `startTime`, `endTime` theo giờ Việt Nam.

## 1. Xem lịch ca của chi nhánh

`GET /api/v1/hr/shifts?from=2026-12-07&to=2026-12-13&staffId=4&branchId=1`

| Tham số | Bắt buộc | Kiểm |
| --- | --- | --- |
| `from`, `to` | Có | `YYYY-MM-DD`, sai: `400`; `from > to` hoặc quá 31 ngày: `422` *"Khoảng ngày không hợp lệ (tối đa 31 ngày)."* |
| `staffId` | Không | Lọc một nhân viên |

`200 OK`: `{ "branch": { "id": 1, "name": "Chi nhánh Bách Khoa" }, "from": "…", "to": "…", "shifts": [ <đối tượng ca> ] }`, sắp xếp `startAt`, rồi họ tên (BR-F13-08). Ca đã bỏ không có.

## 2. Xếp ca

`POST /api/v1/hr/shifts`

```json
{ "staffId": 4, "date": "2026-12-10", "startTime": "06:00", "endTime": "14:00" }
```

| Trường | Kiểm |
| --- | --- |
| `staffId` | `@NotNull @Positive` |
| `date` | `@NotNull`, `YYYY-MM-DD` |
| `startTime`, `endTime` | `@NotNull`, `HH:mm` (00:00–23:59) |

`201 Created`: đối tượng ca. Lỗi:
- `404` *"Không tìm thấy nhân viên."* – `staffId` không có.
- `422` *"Nhân viên không thuộc chi nhánh hoặc đã ngừng làm việc."*
- `422` *"Ca làm phải kết thúc sau giờ bắt đầu và trong cùng một ngày."* – `endTime ≤ startTime`.
- `422` *"Chỉ xếp ca chưa bắt đầu."*
- `422` *"Nhân viên đã có ca từ 06:00 đến 14:00 ngày 10/12/2026."*

## 3. Sửa ca

`PUT /api/v1/hr/shifts/{id}` – thân như API 2 (gửi đủ cả bốn trường). `200 OK`: đối tượng ca.

Lỗi như API 2, thêm: `404` *"Không tìm thấy ca làm."* (không có hoặc đã bỏ); `403` ca chi nhánh khác; `422` *"Ca đã bắt đầu, không sửa hoặc bỏ được."*

## 4. Bỏ ca

`DELETE /api/v1/hr/shifts/{id}` – không có thân. `200 OK`: `{ "id": 51, "deletedAt": "2026-12-05T01:00:00Z" }`. Gán `deleted_at`, ghi `audit_logs` (`DELETE`, `shifts`).

Lỗi: `404`, `403`, `422` như API 3.

## 5. Ghi chấm công

`PUT /api/v1/hr/shifts/{id}/attendance`

```json
{ "status": "LATE", "checkInTime": "06:25", "checkOutTime": null }
```

| Trường | Kiểm |
| --- | --- |
| `status` | `@NotNull`, một trong `ON_TIME`, `LATE`, `EARLY_LEAVE`, `ABSENT` |
| `checkInTime` | `HH:mm`; bắt buộc khi `LATE`, bị bỏ qua với trạng thái khác |
| `checkOutTime` | `HH:mm`; bắt buộc khi `EARLY_LEAVE`, bị bỏ qua với trạng thái khác |

Giờ ghép với ngày của ca theo giờ Việt Nam. `200 OK`: đối tượng ca với `attendance` mới.

Lỗi: `404` ca không có, đã bỏ; `403` chi nhánh khác; `422`:
- *"Ca chưa bắt đầu, chưa chấm công được."*
- *"Giờ vào thực tế phải sau giờ bắt đầu và trước giờ kết thúc ca."*
- *"Giờ ra thực tế phải sau giờ bắt đầu và trước giờ kết thúc ca."*
- *"Bảng lương tháng 11/2026 của nhân viên đã chốt, không sửa chấm công được."*

## 6. Ca của tôi

`GET /api/v1/hr/my-shifts?from=2026-11-30&to=2026-12-06`

Tham số và lỗi khoảng ngày như API 1. Không nhận `staffId`: luôn là người đăng nhập. CC, hội viên: `403`. `200 OK`: `{ "from": "…", "to": "…", "shifts": [ <đối tượng ca> ] }`.

## 7. Danh sách nhân viên

`GET /api/v1/hr/staff?branchId=1`

`200 OK`:

```json
{
  "branch": { "id": 1, "name": "Chi nhánh Bách Khoa" },
  "staff": [
    { "id": 1, "staffCode": "NV001", "fullName": "Lê Thu Hà", "role": "BRANCH_MANAGER", "phone": "0901234567",
      "baseSalary": 12000000, "commissionPercent": null, "canEditSalary": false },
    { "id": 4, "staffCode": "NV004", "fullName": "Trần Văn An", "role": "TRAINER", "phone": "0907654321",
      "baseSalary": 6000000, "commissionPercent": 10.00, "canEditSalary": true }
  ]
}
```

`canEditSalary` theo BR-F13-10 với người đang xem (QL: `false` ở dòng `BRANCH_MANAGER`; CC: luôn `true`). Sắp xếp: `BRANCH_MANAGER`, `RECEPTIONIST`, `TRAINER`, rồi họ tên.

## 8. Sửa lương cứng và tỷ lệ hoa hồng

`PUT /api/v1/hr/staff/{id}/salary`

```json
{ "baseSalary": 6500000, "commissionPercent": 12.5 }
```

| Trường | Kiểm |
| --- | --- |
| `baseSalary` | `@NotNull`, số nguyên, `@Min(0)`, `@Max(1000000000)` |
| `commissionPercent` | Có thể `null` (không có hoa hồng); `@DecimalMin("0")`, `@DecimalMax("100")`, `@Digits(integer=3, fraction=2)` |

Gửi đủ cả hai trường (thay thế). `200 OK`: một dòng như API 7. Ghi `audit_logs` (`UPDATE`, `staff`, khóa `baseSalary`, `commissionRate`) khi có thay đổi.

Lỗi: `404` *"Không tìm thấy nhân viên."*; `403` QL sửa chính mình, sửa `BRANCH_MANAGER` khác, sửa chi nhánh khác; `422` *"Chỉ huấn luyện viên có tỷ lệ hoa hồng."*

## 9. Xem bảng lương tháng

`GET /api/v1/hr/payrolls?month=2026-11&branchId=1`

`month`: `@NotNull`, `YYYY-MM` (sai: `400`). Tháng chưa tính trả `rows` rỗng.

`200 OK`:

```json
{
  "branch": { "id": 1, "name": "Chi nhánh Bách Khoa" },
  "month": "2026-11",
  "status": "DRAFT",
  "rows": [
    { "payrollId": 31, "staffId": 4, "staffCode": "NV004", "fullName": "Trần Văn An", "role": "TRAINER",
      "scheduledShifts": 24, "absentShifts": 2, "lateShifts": 1, "earlyLeaveShifts": 0, "ptSessionsDone": 10,
      "baseAmount": 6000000, "commissionAmount": 300000, "deduction": 500000, "total": 5800000,
      "status": "DRAFT" }
  ],
  "totals": { "baseAmount": 6000000, "commissionAmount": 300000, "deduction": 500000, "total": 5800000 }
}
```

`status` của bảng: `null` khi chưa tính; `DRAFT` nếu còn dòng `DRAFT`; `CONFIRMED` nếu mọi dòng đã chốt và còn dòng chưa trả; `PAID` nếu mọi dòng đã trả. Các cột tiền lấy từ `payrolls`; các cột đếm tính lúc xem. Tổng dùng kiểu `long`.

## 10. Tính lương

`POST /api/v1/hr/payrolls/calculate` – thân `{ "month": "2026-11" }`. `200 OK`: như API 9.

Lỗi: `400` sai định dạng tháng; `422` *"Chỉ tính lương cho tháng đã kết thúc."*

## 11. Chốt bảng lương

`POST /api/v1/hr/payrolls/confirm` – thân `{ "month": "2026-11" }`. `200 OK`: như API 9.

Lỗi `422`:
- *"Chưa tính lương tháng 11/2026."*
- *"Bảng lương tháng 11/2026 đã chốt."*
- *"Còn 2 buổi PT trong tháng 11/2026 chưa xác nhận hoặc ghi vắng. Xác nhận hết trước khi chốt lương."*

## 12. Đánh dấu đã trả

`POST /api/v1/hr/payrolls/mark-paid` – thân `{ "month": "2026-11", "payrollIds": [31, 32] }`. `payrollIds` là các dòng `CONFIRMED` người bấm đang thấy. `200 OK`: như API 9.

Lỗi: `400` thiếu `payrollIds`; `422`:
- *"Bảng lương tháng 11/2026 chưa chốt."* (không có dòng `CONFIRMED`).
- *"Bảng lương tháng 11/2026 đã thay đổi. Kiểm tra lại bảng rồi đánh dấu đã trả."* (`payrollIds` khác tập dòng `CONFIRMED` hiện tại).

## Giao diện

| Màn hình | Đường dẫn | Vai trò | Nội dung |
| --- | --- | --- | --- |
| M-13a | `/nhan-su/ca-lam` | QL; CC (chỉ tab "Nhân viên" có nút sửa, tab "Ca làm" chỉ xem) | Tab "Ca làm": lịch tuần (bảng theo ngày), nút "Xếp ca", mỗi ca có menu Sửa, Bỏ ca, Chấm công; ô lọc nhân viên; chuyển tuần. Tab "Nhân viên": bảng API 7, nút "Sửa lương" mở hộp thoại hai ô (lương cứng VND; tỷ lệ % chỉ hiện với huấn luyện viên) |
| M-13b | `/nhan-su/luong` | QL, CC | Chọn tháng (mặc định tháng trước); bảng API 9 có dòng tổng; nút "Tính lương", "Chốt bảng lương" (hộp xác nhận), "Đánh dấu đã trả" theo trạng thái; CC không có nút |
| M-13c | `/ca-cua-toi` | LT, HLV, QL | Lịch ca tuần của mình, trạng thái chấm công, chuyển tuần. Không có nút vào ca, ra ca |

Rộng từ 360px (NF4): lịch tuần chuyển thành danh sách theo ngày khi màn hình hẹp.
