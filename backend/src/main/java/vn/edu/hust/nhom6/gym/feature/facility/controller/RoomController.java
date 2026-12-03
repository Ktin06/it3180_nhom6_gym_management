package vn.edu.hust.nhom6.gym.feature.facility.controller;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.feature.facility.dto.RoomDto;
import vn.edu.hust.nhom6.gym.feature.facility.service.RoomService;

/**
 * API danh sách phòng chỉ đọc cho M-11 (F11 thiết bị) và M-04 (F8 lịch lớp nhóm; UC-F11.6, S3-32a #348).
 */
@RestController
@RequestMapping("/api/v1/rooms")
@Tag(name = "F11 – Cơ sở vật chất và thiết bị")
@RequiredArgsConstructor
public class RoomController {
    private final RoomService rooms;

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','BRANCH_MANAGER','RECEPTIONIST','TRAINER')")
    @Operation(summary = "Danh sách phòng của chi nhánh (UC-F11.6)",
        description = "Mặc định chỉ trả phòng ACTIVE, xếp theo branchId rồi name. branchId chỉ áp dụng cho "
            + "SUPER_ADMIN; nhân viên chi nhánh luôn nhận phòng chi nhánh mình.")
    @ApiResponse(responseCode = "200", description = "Danh sách phòng")
    @ApiResponse(responseCode = "400", description = "Tham số branchId không hợp lệ")
    @ApiResponse(responseCode = "401", description = "Chưa đăng nhập")
    @ApiResponse(responseCode = "403", description = "Hội viên hoặc nhân viên không có hồ sơ hoạt động")
    public List<RoomDto> list(Authentication auth,
            @RequestParam(required = false) @Positive(message = "Mã chi nhánh phải lớn hơn 0.") Long branchId,
            @RequestParam(defaultValue = "false") boolean includeInactive) {
        return rooms.list(CurrentUser.from(auth), branchId, includeInactive);
    }
}
