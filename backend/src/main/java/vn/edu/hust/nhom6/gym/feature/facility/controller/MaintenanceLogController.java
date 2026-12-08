package vn.edu.hust.nhom6.gym.feature.facility.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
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
import lombok.RequiredArgsConstructor;
import vn.edu.hust.nhom6.gym.common.dto.PageResponse;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.feature.facility.dto.CompleteRequest;
import vn.edu.hust.nhom6.gym.feature.facility.dto.MaintenanceLogDto;
import vn.edu.hust.nhom6.gym.feature.facility.dto.ScheduleRequest;
import vn.edu.hust.nhom6.gym.feature.facility.entity.MaintenanceStatus;
import vn.edu.hust.nhom6.gym.feature.facility.service.MaintenanceService;

/**
 * API lịch bảo trì chi nhánh và cập nhật trạng thái phiếu bảo trì (F11 T032, T037, UC-F11.4, UC-F11.5; S3-32b #349).
 */
@RestController
@RequestMapping("/api/v1/maintenance-logs")
@Tag(name = "F11 – Lịch và phiếu bảo trì")
@RequiredArgsConstructor
public class MaintenanceLogController {
    private final MaintenanceService maintenance;

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','BRANCH_MANAGER','RECEPTIONIST','TRAINER')")
    @Operation(summary = "Lịch bảo trì của chi nhánh (UC-F11.5)",
        description = "Mặc định trả mọi phiếu mở (REPORTED, SCHEDULED, IN_PROGRESS), xếp theo scheduledDate tăng dần "
            + "(chưa hẹn ở cuối), rồi createdAt. Ẩn cost với lễ tân và huấn luyện viên (BR-F11-15).")
    @ApiResponse(responseCode = "200", description = "Danh sách phiếu bảo trì phân trang")
    @ApiResponse(responseCode = "400", description = "from sau to hoặc tham số lọc sai")
    @ApiResponse(responseCode = "401", description = "Chưa đăng nhập")
    @ApiResponse(responseCode = "403", description = "Không có quyền")
    public PageResponse<MaintenanceLogDto> scheduleList(Authentication auth,
            @RequestParam(required = false) @Positive(message = "ID chi nhánh phải lớn hơn 0.") Long branchId,
            @RequestParam(required = false) MaintenanceStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "Trang phải từ 0.") int page,
            @RequestParam(defaultValue = "20") @Min(value = 1, message = "Kích thước trang từ 1 đến 100.")
            @Max(value = 100, message = "Kích thước trang từ 1 đến 100.") int size) {
        return maintenance.scheduleList(CurrentUser.from(auth), branchId, status, from, to, page, size);
    }

    @PostMapping("/{id}/schedule")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','BRANCH_MANAGER')")
    @Operation(summary = "Hẹn ngày hoặc dời ngày hẹn bảo trì (UC-F11.4, BR-F11-08, BR-F11-09)")
    @ApiResponse(responseCode = "200", description = "Phiếu SCHEDULED kèm equipmentStatus")
    @ApiResponse(responseCode = "400", description = "Thiếu ngày hẹn")
    @ApiResponse(responseCode = "403", description = "Không có quyền")
    @ApiResponse(responseCode = "404", description = "Không tìm thấy phiếu hoặc ngoài chi nhánh")
    @ApiResponse(responseCode = "409", description = "Phiếu đã IN_PROGRESS hoặc DONE")
    @ApiResponse(responseCode = "422", description = "Ngày hẹn trước hôm nay")
    public MaintenanceLogDto schedule(Authentication auth,
            @PathVariable @Positive(message = "ID phiếu bảo trì phải lớn hơn 0.") Long id,
            @Valid @RequestBody ScheduleRequest request) {
        return maintenance.schedule(CurrentUser.from(auth), id, request);
    }

    @PostMapping("/{id}/start")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','BRANCH_MANAGER')")
    @Operation(summary = "Bắt đầu sửa thiết bị (UC-F11.4, BR-F11-05, BR-F11-08)",
        description = "Chuyển phiếu sang IN_PROGRESS và thiết bị sang MAINTENANCE.")
    @ApiResponse(responseCode = "200", description = "Phiếu IN_PROGRESS, thiết bị MAINTENANCE")
    @ApiResponse(responseCode = "403", description = "Không có quyền")
    @ApiResponse(responseCode = "404", description = "Không tìm thấy phiếu hoặc ngoài chi nhánh")
    @ApiResponse(responseCode = "409", description = "Phiếu đã IN_PROGRESS hoặc DONE")
    public MaintenanceLogDto start(Authentication auth,
            @PathVariable @Positive(message = "ID phiếu bảo trì phải lớn hơn 0.") Long id) {
        return maintenance.start(CurrentUser.from(auth), id);
    }

    @PostMapping("/{id}/complete")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','BRANCH_MANAGER')")
    @Operation(summary = "Hoàn tất phiếu bảo trì (UC-F11.4, BR-F11-05, BR-F11-09)",
        description = "Chuyển phiếu sang DONE và thiết bị về GOOD; ngày hoàn tất trong [ngày báo hỏng (VN), hôm nay]. "
            + "Truyền falseAlarm=true cho phiếu báo nhầm: bắt buộc chi phí bằng 0 và server tự thêm tiền tố 'Báo nhầm: ' vào issue.")
    @ApiResponse(responseCode = "200", description = "Phiếu DONE, thiết bị GOOD")
    @ApiResponse(responseCode = "400", description = "Thiếu ngày hoàn tất hoặc chi phí âm")
    @ApiResponse(responseCode = "403", description = "Không có quyền")
    @ApiResponse(responseCode = "404", description = "Không tìm thấy phiếu hoặc ngoài chi nhánh")
    @ApiResponse(responseCode = "409", description = "Phiếu đã DONE hoặc cập nhật đồng thời")
    @ApiResponse(responseCode = "422", description = "Ngày hoàn tất ngoài khoảng hợp lệ hoặc phiếu báo nhầm có chi phí khác 0")
    public MaintenanceLogDto complete(Authentication auth,
            @PathVariable @Positive(message = "ID phiếu bảo trì phải lớn hơn 0.") Long id,
            @Valid @RequestBody CompleteRequest request) {
        return maintenance.complete(CurrentUser.from(auth), id, request);
    }
}
