package vn.edu.hust.nhom6.gym.feature.auditlog.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import vn.edu.hust.nhom6.gym.common.dto.PageResponse;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.feature.auditlog.dto.AuditActorDto;
import vn.edu.hust.nhom6.gym.feature.auditlog.dto.AuditLogDetailDto;
import vn.edu.hust.nhom6.gym.feature.auditlog.dto.AuditLogFilter;
import vn.edu.hust.nhom6.gym.feature.auditlog.dto.AuditLogSummaryDto;
import vn.edu.hust.nhom6.gym.feature.auditlog.service.AuditLogQueryService;

/**
 * API chỉ đọc xem, lọc và xem chi tiết nhật ký hoạt động (F17: UC-F17.2, UC-F17.3).
 * Không cung cấp phương thức POST, PUT, PATCH, DELETE (BR-F17-01).
 */
@RestController
@Validated
@RequestMapping("/api/v1/audit-logs")
@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'BRANCH_MANAGER')")
@Tag(name = "F17 – Nhật ký hoạt động")
@RequiredArgsConstructor
public class AuditLogController {

    private final AuditLogQueryService queryService;

    @GetMapping
    @Operation(summary = "Danh sách nhật ký hoạt động có lọc và phân trang (UC-F17.2)",
        description = "Mặc định 7 ngày gần nhất theo giờ Việt Nam, tối đa 31 ngày. Chủ chuỗi xem toàn chuỗi và lọc "
            + "được theo branchId; quản lý chi nhánh chỉ xem chi nhánh của mình (branchId gửi lên bị bỏ qua).")
    @ApiResponse(responseCode = "200", description = "Danh sách nhật ký phân trang, sắp mới nhất trước")
    @ApiResponse(responseCode = "400", description = "Sai định dạng ngày, khoảng quá 31 ngày hoặc tham số không hợp lệ")
    @ApiResponse(responseCode = "401", description = "Chưa xác thực hoặc JWT không hợp lệ")
    @ApiResponse(responseCode = "403", description = "Không phải chủ chuỗi hoặc quản lý chi nhánh")
    public PageResponse<AuditLogSummaryDto> list(
            Authentication auth,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(required = false) @Positive(message = "ID người thao tác phải lớn hơn 0.") Long userId,
            @RequestParam(required = false) @Positive(message = "ID chi nhánh phải lớn hơn 0.") Long branchId,
            @RequestParam(required = false) @Size(max = 50, message = "Tên bảng không được vượt quá 50 ký tự.") String entity,
            @RequestParam(required = false) @Size(max = 50, message = "Tên hành động không được vượt quá 50 ký tự.") String action,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "Số trang phải lớn hơn hoặc bằng 0.") int page,
            @RequestParam(defaultValue = "20")
            @Min(value = 1, message = "Kích thước trang phải từ 1 đến 100.")
            @Max(value = 100, message = "Kích thước trang phải từ 1 đến 100.") int size) {
        AuditLogFilter filter = new AuditLogFilter(fromDate, toDate, userId, branchId, entity, action, page, size);
        return queryService.list(CurrentUser.from(auth), filter);
    }

    @GetMapping("/actors")
    @Operation(summary = "Danh sách người thao tác đã có nhật ký trong phạm vi và khoảng ngày (UC-F17.2)",
        description = "Dùng cho ô chọn người thao tác trên bộ lọc. Không gồm dòng tác vụ nền.")
    @ApiResponse(responseCode = "200", description = "Danh sách người thao tác sắp theo tên")
    @ApiResponse(responseCode = "400", description = "Sai định dạng ngày hoặc khoảng quá 31 ngày")
    @ApiResponse(responseCode = "401", description = "Chưa xác thực hoặc JWT không hợp lệ")
    @ApiResponse(responseCode = "403", description = "Không phải chủ chuỗi hoặc quản lý chi nhánh")
    public List<AuditActorDto> actors(
            Authentication auth,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) {
        return queryService.actors(CurrentUser.from(auth), fromDate, toDate);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Chi tiết một dòng nhật ký hoạt động gồm giá trị cũ, mới và IP (UC-F17.3)",
        description = "Quản lý chi nhánh xem dòng thuộc chi nhánh khác hoặc dòng branch_id rỗng nhận 404.")
    @ApiResponse(responseCode = "200", description = "Chi tiết dòng nhật ký")
    @ApiResponse(responseCode = "400", description = "ID không dương")
    @ApiResponse(responseCode = "401", description = "Chưa xác thực hoặc JWT không hợp lệ")
    @ApiResponse(responseCode = "403", description = "Không phải chủ chuỗi hoặc quản lý chi nhánh")
    @ApiResponse(responseCode = "404", description = "Nhật ký không tồn tại hoặc ngoài phạm vi chi nhánh")
    public AuditLogDetailDto detail(
            Authentication auth,
            @PathVariable @Positive(message = "ID nhật ký phải lớn hơn 0.") Long id) {
        return queryService.detail(CurrentUser.from(auth), id);
    }
}
