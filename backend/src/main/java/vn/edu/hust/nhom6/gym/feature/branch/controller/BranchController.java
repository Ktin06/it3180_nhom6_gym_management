package vn.edu.hust.nhom6.gym.feature.branch.controller;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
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
import jakarta.validation.constraints.Positive;
import jakarta.validation.groups.Default;
import lombok.RequiredArgsConstructor;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.feature.branch.dto.BranchDto;
import vn.edu.hust.nhom6.gym.feature.branch.dto.BranchOpenItemsDto;
import vn.edu.hust.nhom6.gym.feature.branch.dto.BranchRequest;
import vn.edu.hust.nhom6.gym.feature.branch.entity.BranchStatus;
import vn.edu.hust.nhom6.gym.feature.branch.service.BranchService;

/** API quản lý chi nhánh (F18, UC-F18.1 đến UC-F18.3, S3-30 #380). */
@RestController
@RequestMapping("/api/v1/branches")
@Tag(name = "F18 – Đa chi nhánh")
@RequiredArgsConstructor
public class BranchController {
    private final BranchService branches;

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','BRANCH_MANAGER','RECEPTIONIST','TRAINER')")
    @Operation(summary = "Danh sách chi nhánh (UC-F18.1, UC-F18.4)",
        description = "Chủ chuỗi xem mọi chi nhánh (lọc tùy chọn theo status), sắp theo mã; nhân viên chi nhánh chỉ "
            + "nhận mảng một phần tử là chi nhánh mình (bỏ qua status).")
    @ApiResponse(responseCode = "200", description = "Danh sách chi nhánh")
    @ApiResponse(responseCode = "400", description = "Tham số status không hợp lệ")
    @ApiResponse(responseCode = "401", description = "Chưa đăng nhập")
    @ApiResponse(responseCode = "403", description = "Hội viên hoặc nhân viên chi nhánh đã ngừng hoạt động")
    public List<BranchDto> list(Authentication auth, @RequestParam(required = false) BranchStatus status) {
        return branches.list(CurrentUser.from(auth), status);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','BRANCH_MANAGER','RECEPTIONIST','TRAINER')")
    @Operation(summary = "Chi tiết một chi nhánh (UC-F18.1)",
        description = "Chủ chuỗi xem mọi chi nhánh; nhân viên chỉ xem chi nhánh mình, chi nhánh khác trả 404.")
    @ApiResponse(responseCode = "200", description = "Thông tin chi nhánh")
    @ApiResponse(responseCode = "401", description = "Chưa đăng nhập")
    @ApiResponse(responseCode = "403", description = "Hội viên hoặc nhân viên chi nhánh đã ngừng hoạt động")
    @ApiResponse(responseCode = "404", description = "Không tìm thấy chi nhánh hoặc ngoài phạm vi nhân viên")
    public BranchDto detail(Authentication auth,
            @PathVariable @Positive(message = "Mã chi nhánh phải lớn hơn 0.") Long id) {
        return branches.detail(CurrentUser.from(auth), id);
    }

    @PostMapping
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Operation(summary = "Chủ chuỗi thêm chi nhánh mới (UC-F18.2)",
        description = "Tạo chi nhánh ở trạng thái ACTIVE, mã duy nhất 2–20 ký tự in hoa/số, ghi nhật ký CREATE.")
    @ApiResponse(responseCode = "201", description = "Đã tạo chi nhánh")
    @ApiResponse(responseCode = "400", description = "Dữ liệu không hợp lệ")
    @ApiResponse(responseCode = "401", description = "Chưa đăng nhập")
    @ApiResponse(responseCode = "403", description = "Không phải chủ chuỗi")
    @ApiResponse(responseCode = "409", description = "Mã chi nhánh đã tồn tại")
    public ResponseEntity<BranchDto> create(@Validated(BranchRequest.OnCreate.class) @RequestBody BranchRequest request) {
        BranchDto created = branches.create(request);
        return ResponseEntity.created(URI.create("/api/v1/branches/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Operation(summary = "Chủ chuỗi sửa thông tin chi nhánh (UC-F18.2)",
        description = "Bỏ qua code nếu gửi kèm; giờ mới áp dụng ngay cho check-in; ghi nhật ký UPDATE các trường đổi.")
    @ApiResponse(responseCode = "200", description = "Đã cập nhật chi nhánh")
    @ApiResponse(responseCode = "400", description = "Dữ liệu không hợp lệ")
    @ApiResponse(responseCode = "401", description = "Chưa đăng nhập")
    @ApiResponse(responseCode = "403", description = "Không phải chủ chuỗi")
    @ApiResponse(responseCode = "404", description = "Không tìm thấy chi nhánh")
    public BranchDto update(
            @PathVariable @Positive(message = "Mã chi nhánh phải lớn hơn 0.") Long id,
            @Validated(Default.class) @RequestBody BranchRequest request) {
        return branches.update(id, request);
    }

    @GetMapping("/{id}/open-items")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Operation(summary = "Chủ chuỗi xem 5 con số việc còn dở của chi nhánh trước khi ngừng (UC-F18.3, BR-F18-02)")
    @ApiResponse(responseCode = "200", description = "Số liệu việc còn dở")
    @ApiResponse(responseCode = "401", description = "Chưa đăng nhập")
    @ApiResponse(responseCode = "403", description = "Không phải chủ chuỗi")
    @ApiResponse(responseCode = "404", description = "Không tìm thấy chi nhánh")
    public BranchOpenItemsDto openItems(
            @PathVariable @Positive(message = "Mã chi nhánh phải lớn hơn 0.") Long id) {
        return branches.openItems(id);
    }

    @PutMapping("/{id}/deactivate")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Operation(summary = "Chủ chuỗi ngừng hoạt động chi nhánh (UC-F18.3, BR-F18-02, BR-F18-03)",
        description = "Không xóa cứng; không ngừng được chi nhánh mặc định CN01; dữ liệu gói/lịch/hóa đơn giữ nguyên.")
    @ApiResponse(responseCode = "200", description = "Đã ngừng hoạt động chi nhánh")
    @ApiResponse(responseCode = "401", description = "Chưa đăng nhập")
    @ApiResponse(responseCode = "403", description = "Không phải chủ chuỗi")
    @ApiResponse(responseCode = "404", description = "Không tìm thấy chi nhánh")
    @ApiResponse(responseCode = "422", description = "Chi nhánh mặc định CN01 hoặc đã ngừng hoạt động")
    public BranchDto deactivate(@PathVariable @Positive(message = "Mã chi nhánh phải lớn hơn 0.") Long id) {
        return branches.deactivate(id);
    }

    @PutMapping("/{id}/activate")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Operation(summary = "Chủ chuỗi mở lại chi nhánh đang ngừng hoạt động (UC-F18.3 A1)")
    @ApiResponse(responseCode = "200", description = "Đã mở lại chi nhánh")
    @ApiResponse(responseCode = "401", description = "Chưa đăng nhập")
    @ApiResponse(responseCode = "403", description = "Không phải chủ chuỗi")
    @ApiResponse(responseCode = "404", description = "Không tìm thấy chi nhánh")
    @ApiResponse(responseCode = "422", description = "Chi nhánh đang hoạt động")
    public BranchDto activate(@PathVariable @Positive(message = "Mã chi nhánh phải lớn hơn 0.") Long id) {
        return branches.activate(id);
    }
}
