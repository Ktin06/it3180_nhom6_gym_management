# API contract: F17 – Nhật ký hoạt động

File này là **mục G** của SRS. Mọi API có `Authorization: Bearer <access_token>`, lỗi trả `ProblemDetail` tiếng Việt.

Vai trò viết tắt: QL = Quản lý chi nhánh (`BRANCH_MANAGER`), CC = Chủ chuỗi (`SUPER_ADMIN`). Vai trò khác nhận `403`.

| # | Phương thức và đường dẫn | Vai trò | UC |
| --- | --- | --- | --- |
| 1 | `GET /api/v1/audit-logs` | QL, CC | UC-F17.2 |
| 2 | `GET /api/v1/audit-logs/{id}` | QL, CC | UC-F17.3 |
| 3 | `GET /api/v1/audit-logs/actors` | QL, CC | UC-F17.2 (ô chọn người) |
| — | `AuditLogService.record(...)` (hàm Java dùng chung, không phải API HTTP) | — | UC-F17.1 |

Không có API `POST`, `PUT`, `PATCH`, `DELETE` cho nhật ký (BR-F17-01).

## 1. Danh sách nhật ký

`GET /api/v1/audit-logs?fromDate=2026-12-01&toDate=2026-12-07&userId=7&entity=packages&action=UPDATE&branchId=1&page=0&size=20`

Mọi tham số không bắt buộc. Thiếu khoảng ngày thì lấy 7 ngày gần nhất tính cả hôm nay (BR-F17-07). `branchId` chỉ có tác dụng với CC; QL gửi thì bị bỏ qua (spec UC-F17.2 A2).

`200 OK` – `PageResponse`, sắp `createdAt` giảm dần, cùng thời điểm thì `id` giảm dần:

```json
{
  "content": [
    {
      "id": 1042,
      "createdAt": "2026-12-03T07:05:12Z",
      "userId": 7,
      "actorName": "Nguyễn Văn A",
      "actorRole": "BRANCH_MANAGER",
      "branchId": 1,
      "branchName": "Cầu Giấy",
      "action": "UPDATE",
      "entity": "packages",
      "entityId": 12,
      "changedFields": ["price"]
    },
    {
      "id": 1040,
      "createdAt": "2026-12-02T17:00:03Z",
      "userId": 9,
      "actorName": "Lê Văn C",
      "actorRole": "BRANCH_MANAGER",
      "branchId": 1,
      "branchName": "Cầu Giấy",
      "action": "CLASS_BOOKING_UNLOCK",
      "entity": "members",
      "entityId": 88,
      "changedFields": ["lockedUntil"]
    }
  ],
  "page": 0, "size": 20, "totalElements": 2, "totalPages": 1
}
```

- `createdAt` là UTC; giao diện đổi sang giờ Việt Nam (BR-F17-10).
- `changedFields`: các khóa có giá trị khác nhau giữa `old_value` và `new_value` (hợp hai bên), để giao diện tóm tắt mà không phải tải JSON đầy đủ.
- `userId` rỗng (tác vụ nền): `actorName`, `actorRole` cũng rỗng; giao diện hiện "Hệ thống".

Lỗi: `400` (sai ngày, khoảng quá 31 ngày, `size` ngoài 1–100); `401`; `403`.

## 2. Chi tiết một dòng

`GET /api/v1/audit-logs/{id}`

`200 OK`:

```json
{
  "id": 1042,
  "createdAt": "2026-12-03T07:05:12Z",
  "userId": 7,
  "actorName": "Nguyễn Văn A",
  "actorRole": "BRANCH_MANAGER",
  "branchId": 1,
  "branchName": "Cầu Giấy",
  "action": "UPDATE",
  "entity": "packages",
  "entityId": 12,
  "oldValue": { "price": 1500000 },
  "newValue": { "price": 1200000 },
  "ip": "203.0.113.5"
}
```

Lỗi: `400` (`id` không dương); `401`; `403`; `404` *"Nhật ký không tồn tại trên hệ thống."* (không tồn tại, hoặc QL xem dòng của chi nhánh khác hay dòng `branch_id` rỗng).

## 3. Danh sách người thao tác (cho ô lọc)

`GET /api/v1/audit-logs/actors?fromDate=2026-12-01&toDate=2026-12-07`

`200 OK` – những người có ít nhất một dòng nhật ký trong phạm vi được xem và khoảng ngày, sắp theo tên:

```json
[
  { "userId": 7, "name": "Nguyễn Văn A", "role": "BRANCH_MANAGER" },
  { "userId": 15, "name": "Trần Thị B", "role": "RECEPTIONIST" }
]
```

Không gồm dòng tác vụ nền. Lỗi: như API 1.

## 4. Hàm ghi dùng chung (N3, S3-12)

```java
// vn.edu.hust.nhom6.gym.feature.auditlog.service.AuditLogService
@Transactional(propagation = Propagation.MANDATORY)
public void record(String action, String entity, Long entityId, Long branchId,
                   Map<String, ?> oldValue, Map<String, ?> newValue)
```

Ví dụ gọi trong `PackageCatalogService.update` (F3):

```java
Map<String, Object> before = new LinkedHashMap<>(), after = new LinkedHashMap<>();
if (!Objects.equals(oldPrice, item.getPrice())) { before.put("price", oldPrice); after.put("price", item.getPrice()); }
if (!after.isEmpty()) {
    audit.record(AuditLogService.UPDATE, "packages", item.getId(), item.getBranchId(), before, after);
}
```

| Tham số | Bắt buộc | Ghi chú |
| --- | --- | --- |
| `action` | Có | Hằng số `CREATE`, `UPDATE`, `DELETE`, `DEACTIVATE`, `CANCEL` hoặc tên riêng in hoa (BR-F17-08) |
| `entity` | Có | Tên bảng |
| `entityId` | Không | Khóa chính dòng bị đổi |
| `branchId` | Không | Chi nhánh của dữ liệu; rỗng thì chỉ CC thấy dòng này |
| `oldValue`, `newValue` | Không | Chỉ trường đã đổi; khóa camelCase; hai bên bằng nhau thì không ghi |

Tự điền: `user_id` (phiên đăng nhập), `ip` (request), `created_at` (UTC). Gọi ngoài giao dịch: `IllegalTransactionStateException`.
