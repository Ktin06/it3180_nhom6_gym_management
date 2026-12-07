package vn.edu.hust.nhom6.gym.feature.facility.controller;

import java.net.URI;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import vn.edu.hust.nhom6.gym.common.dto.PageResponse;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.feature.facility.dto.BreakdownRequest;
import vn.edu.hust.nhom6.gym.feature.facility.dto.EquipmentDto;
import vn.edu.hust.nhom6.gym.feature.facility.dto.EquipmentRequest;
import vn.edu.hust.nhom6.gym.feature.facility.dto.EquipmentUpdateRequest;
import vn.edu.hust.nhom6.gym.feature.facility.dto.MaintenanceLogDto;
import vn.edu.hust.nhom6.gym.feature.facility.dto.PlanMaintenanceRequest;
import vn.edu.hust.nhom6.gym.feature.facility.entity.EquipmentStatus;
import vn.edu.hust.nhom6.gym.feature.facility.service.EquipmentService;
import vn.edu.hust.nhom6.gym.feature.facility.service.MaintenanceService;

/**
 * API quản lý thiết bị, báo hỏng, tạo lịch bảo trì và xem lịch sử bảo trì một thiết bị (F11, S3-32b #349).
 */
@RestController
@RequestMapping("/api/v1/equipment")
@Tag(name = "F11 – Thiết bị")
@RequiredArgsConstructor
public class EquipmentController {
    private final EquipmentService equipment;
    private final MaintenanceService maintenance;

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','BRANCH_MANAGER','RECEPTIONIST','TRAINER')")
    @Operation(summary = "Danh sách thiết bị phân trang (UC-F11.1)",
        description = "Mặc định ẩn thiết bị RETIRED khi không lọc status; nhân viên thường bỏ qua branchId.")
    @ApiResponse(responseCode = "200", description = "Danh sách thiết bị kèm phiếu bảo trì đang mở")
    @ApiResponse(responseCode = "400", description = "Bộ lọc hoặc phân trang không hợp lệ")
    @ApiResponse(responseCode = "401", description = "Chưa đăng nhập")
    @ApiResponse(responseCode = "403", description = "Không có quyền")
    public PageResponse<EquipmentDto> list(Authentication auth,
            @RequestParam(required = false) @Positive(message = "ID chi nhánh phải lớn hơn 0.") Long branchId,
            @RequestParam(required = false) @Positive(message = "ID phòng phải lớn hơn 0.") Long roomId,
            @RequestParam(required = false) EquipmentStatus status,
            @RequestParam(required = false) @Size(max = 100, message = "Từ khóa tối đa 100 ký tự.") String q,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "Trang phải từ 0.") int page,
            @RequestParam(defaultValue = "20") @Min(value = 1, message = "Kích thước trang từ 1 đến 100.")
            @Max(value = 100, message = "Kích thước trang từ 1 đến 100.") int size) {
        return equipment.list(CurrentUser.from(auth), branchId, roomId, status, q, page, size);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','BRANCH_MANAGER')")
    @Operation(summary = "Thêm thiết bị mới (UC-F11.2)",
        description = "Tạo thiết bị ở trạng thái GOOD; chủ chuỗi bắt buộc branchId, quản lý dùng chi nhánh mình.")
    @ApiResponse(responseCode = "201", description = "Đã thêm thiết bị")
    @ApiResponse(responseCode = "400", description = "Dữ liệu không hợp lệ hoặc chủ chuỗi thiếu branchId")
    @ApiResponse(responseCode = "401", description = "Chưa đăng nhập")
    @ApiResponse(responseCode = "403", description = "Không có quyền")
    @ApiResponse(responseCode = "409", description = "Mã tài sản trùng")
    @ApiResponse(responseCode = "422", description = "Phòng, ngày mua hoặc chi nhánh không hợp lệ")
    public ResponseEntity<EquipmentDto> create(Authentication auth, @Valid @RequestBody EquipmentRequest request) {
        EquipmentDto created = equipment.create(CurrentUser.from(auth), request);
        return ResponseEntity.created(URI.create("/api/v1/equipment/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','BRANCH_MANAGER')")
    @Operation(summary = "Sửa thông tin thiết bị (UC-F11.2)",
        description = "Không đổi status/branchId (bỏ qua nếu gửi kèm); giữ nguyên phòng cũ kể cả phòng đã INACTIVE.")
    @ApiResponse(responseCode = "200", description = "Đã cập nhật thiết bị")
    @ApiResponse(responseCode = "400", description = "Dữ liệu không hợp lệ")
    @ApiResponse(responseCode = "403", description = "Không có quyền")
    @ApiResponse(responseCode = "404", description = "Không tìm thấy thiết bị hoặc ngoài chi nhánh")
    @ApiResponse(responseCode = "409", description = "Mã tài sản trùng")
    @ApiResponse(responseCode = "422", description = "Thiết bị đã thanh lý, phòng mới hoặc ngày mua không hợp lệ")
    public EquipmentDto update(Authentication auth,
            @PathVariable @Positive(message = "ID thiết bị phải lớn hơn 0.") Long id,
            @Valid @RequestBody EquipmentUpdateRequest request) {
        return equipment.update(CurrentUser.from(auth), id, request);
    }

    @PostMapping("/{id}/retire")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','BRANCH_MANAGER')")
    @Operation(summary = "Thanh lý thiết bị (UC-F11.2 A1, BR-F11-06, BR-F11-12)",
        description = "Chuyển trạng thái sang RETIRED (không xóa cứng) và ghi nhật ký qua AuditLogService.")
    @ApiResponse(responseCode = "200", description = "Đã thanh lý thiết bị")
    @ApiResponse(responseCode = "403", description = "Không có quyền")
    @ApiResponse(responseCode = "404", description = "Không tìm thấy thiết bị hoặc ngoài chi nhánh")
    @ApiResponse(responseCode = "422", description = "Thiết bị đã thanh lý hoặc còn phiếu bảo trì mở")
    public EquipmentDto retire(Authentication auth,
            @PathVariable @Positive(message = "ID thiết bị phải lớn hơn 0.") Long id) {
        return equipment.retire(CurrentUser.from(auth), id);
    }

    @PostMapping("/{id}/breakdowns")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','BRANCH_MANAGER','RECEPTIONIST','TRAINER')")
    @Operation(summary = "Nhân viên báo hỏng thiết bị (UC-F11.3, BR-F11-07)",
        description = "Trả 201 khi tạo phiếu REPORTED mới; trả 200 khi gộp vào phiếu SCHEDULED hẹn trước (A1). "
            + "Ẩn cost với lễ tân và huấn luyện viên.")
    @ApiResponse(responseCode = "200", description = "Đã gộp báo hỏng vào phiếu SCHEDULED hẹn trước")
    @ApiResponse(responseCode = "201", description = "Đã tạo phiếu báo hỏng REPORTED")
    @ApiResponse(responseCode = "400", description = "Thiếu hoặc mô tả lỗi quá 1.000 ký tự")
    @ApiResponse(responseCode = "401", description = "Chưa đăng nhập")
    @ApiResponse(responseCode = "403", description = "Không có quyền")
    @ApiResponse(responseCode = "404", description = "Không tìm thấy thiết bị hoặc ngoài chi nhánh")
    @ApiResponse(responseCode = "409", description = "Thiết bị đã báo hỏng hoặc đang bảo trì")
    @ApiResponse(responseCode = "422", description = "Thiết bị đã thanh lý")
    public ResponseEntity<MaintenanceLogDto> reportBreakdown(Authentication auth,
            @PathVariable @Positive(message = "ID thiết bị phải lớn hơn 0.") Long id,
            @Valid @RequestBody BreakdownRequest request) {
        MaintenanceService.BreakdownResult result = maintenance.reportBreakdown(CurrentUser.from(auth), id, request);
        if (result.created()) {
            return ResponseEntity.status(HttpStatus.CREATED)
                .location(URI.create("/api/v1/maintenance-logs/" + result.log().id()))
                .body(result.log());
        }
        return ResponseEntity.ok(result.log());
    }

    @PostMapping("/{id}/maintenance-logs")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','BRANCH_MANAGER')")
    @Operation(summary = "Quản lý tạo lịch bảo trì cho máy đang tốt (UC-F11.4 A2, BR-F11-14)",
        description = "Tạo phiếu SCHEDULED, giữ nguyên trạng thái GOOD của thiết bị đến khi bắt đầu sửa.")
    @ApiResponse(responseCode = "201", description = "Đã tạo phiếu lịch bảo trì SCHEDULED")
    @ApiResponse(responseCode = "400", description = "Thiếu nội dung hoặc ngày hẹn")
    @ApiResponse(responseCode = "403", description = "Không có quyền")
    @ApiResponse(responseCode = "404", description = "Không tìm thấy thiết bị hoặc ngoài chi nhánh")
    @ApiResponse(responseCode = "409", description = "Thiết bị đã có phiếu mở")
    @ApiResponse(responseCode = "422", description = "Ngày hẹn trước hôm nay hoặc thiết bị đã thanh lý")
    public ResponseEntity<MaintenanceLogDto> planMaintenance(Authentication auth,
            @PathVariable @Positive(message = "ID thiết bị phải lớn hơn 0.") Long id,
            @Valid @RequestBody PlanMaintenanceRequest request) {
        MaintenanceLogDto created = maintenance.plan(CurrentUser.from(auth), id, request);
        return ResponseEntity.created(URI.create("/api/v1/maintenance-logs/" + created.id())).body(created);
    }

    @GetMapping("/{id}/maintenance-logs")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','BRANCH_MANAGER','RECEPTIONIST','TRAINER')")
    @Operation(summary = "Lịch sử bảo trì của một thiết bị (UC-F11.5)",
        description = "Sắp xếp mới nhất trước; ẩn cost với lễ tân và huấn luyện viên (BR-F11-15).")
    @ApiResponse(responseCode = "200", description = "Danh sách phiếu bảo trì phân trang")
    @ApiResponse(responseCode = "401", description = "Chưa đăng nhập")
    @ApiResponse(responseCode = "403", description = "Không có quyền")
    @ApiResponse(responseCode = "404", description = "Không tìm thấy thiết bị hoặc ngoài chi nhánh")
    public PageResponse<MaintenanceLogDto> history(Authentication auth,
            @PathVariable @Positive(message = "ID thiết bị phải lớn hơn 0.") Long id,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "Trang phải từ 0.") int page,
            @RequestParam(defaultValue = "20") @Min(value = 1, message = "Kích thước trang từ 1 đến 100.")
            @Max(value = 100, message = "Kích thước trang từ 1 đến 100.") int size) {
        return maintenance.history(CurrentUser.from(auth), id, page, size);
    }
}
