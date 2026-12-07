package vn.edu.hust.nhom6.gym.feature.promotion.controller;

import java.net.URI;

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
import vn.edu.hust.nhom6.gym.feature.promotion.dto.CreatePromotionRequest;
import vn.edu.hust.nhom6.gym.feature.promotion.dto.PromotionDto;
import vn.edu.hust.nhom6.gym.feature.promotion.dto.UpdatePromotionRequest;
import vn.edu.hust.nhom6.gym.feature.promotion.entity.PromotionDisplayStatus;
import vn.edu.hust.nhom6.gym.feature.promotion.service.PromotionService;

/** API quản lý mã giảm giá (F14 T013, T019, T022; UC-F14.1 đến UC-F14.3; S3-33 #350). */
@RestController
@RequestMapping("/api/v1/promotions")
@PreAuthorize("hasAnyRole('SUPER_ADMIN','BRANCH_MANAGER')")
@Tag(name = "F14 – Khuyến mãi")
@RequiredArgsConstructor
public class PromotionController {
    private final PromotionService promotions;

    @PostMapping
    @Operation(summary = "Tạo mã giảm giá mới (UC-F14.1)",
        description = "Quản lý chi nhánh tạo cho chi nhánh mình (bỏ qua branchId); chủ chuỗi chọn chi nhánh hoặc rỗng (toàn chuỗi).")
    @ApiResponse(responseCode = "201", description = "Đã tạo mã giảm giá")
    @ApiResponse(responseCode = "400", description = "Dữ liệu không hợp lệ hoặc mã sai định dạng")
    @ApiResponse(responseCode = "401", description = "Chưa đăng nhập")
    @ApiResponse(responseCode = "403", description = "Không phải quản lý chi nhánh hoặc chủ chuỗi")
    @ApiResponse(responseCode = "409", description = "Mã khuyến mãi đã tồn tại")
    @ApiResponse(responseCode = "422", description = "Vi phạm quy tắc giá trị, thời gian, lượt dùng hoặc chi nhánh")
    public ResponseEntity<PromotionDto> create(Authentication auth, @Valid @RequestBody CreatePromotionRequest request) {
        PromotionDto created = promotions.create(CurrentUser.from(auth), request);
        return ResponseEntity.created(URI.create("/api/v1/promotions/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Sửa mã giảm giá (UC-F14.2)",
        description = "Kiểm khóa lạc quan version; khi usedCount > 0 không đổi được loại/giá trị/trần/mức tối thiểu.")
    @ApiResponse(responseCode = "200", description = "Đã cập nhật mã")
    @ApiResponse(responseCode = "400", description = "Dữ liệu không hợp lệ")
    @ApiResponse(responseCode = "403", description = "Quản lý sửa mã toàn chuỗi")
    @ApiResponse(responseCode = "404", description = "Không tìm thấy mã hoặc thuộc chi nhánh khác")
    @ApiResponse(responseCode = "409", description = "Xung đột phiên bản dữ liệu (version)")
    @ApiResponse(responseCode = "422", description = "Vi phạm quy tắc nghiệp vụ")
    public PromotionDto update(Authentication auth,
            @PathVariable @Positive(message = "ID mã khuyến mãi phải lớn hơn 0.") Long id,
            @Valid @RequestBody UpdatePromotionRequest request) {
        return promotions.update(CurrentUser.from(auth), id, request);
    }

    @PutMapping("/{id}/deactivate")
    @Operation(summary = "Ngừng mã giảm giá (UC-F14.2)")
    @ApiResponse(responseCode = "200", description = "Đã ngừng mã")
    @ApiResponse(responseCode = "403", description = "Quản lý ngừng mã toàn chuỗi")
    @ApiResponse(responseCode = "404", description = "Không tìm thấy mã hoặc thuộc chi nhánh khác")
    @ApiResponse(responseCode = "422", description = "Mã đã ở trạng thái INACTIVE")
    public PromotionDto deactivate(Authentication auth,
            @PathVariable @Positive(message = "ID mã khuyến mãi phải lớn hơn 0.") Long id) {
        return promotions.deactivate(CurrentUser.from(auth), id);
    }

    @PutMapping("/{id}/activate")
    @Operation(summary = "Mở lại mã giảm giá (UC-F14.2)")
    @ApiResponse(responseCode = "200", description = "Đã mở lại mã")
    @ApiResponse(responseCode = "403", description = "Quản lý mở lại mã toàn chuỗi")
    @ApiResponse(responseCode = "404", description = "Không tìm thấy mã hoặc thuộc chi nhánh khác")
    @ApiResponse(responseCode = "422", description = "Mã đã ở trạng thái ACTIVE")
    public PromotionDto activate(Authentication auth,
            @PathVariable @Positive(message = "ID mã khuyến mãi phải lớn hơn 0.") Long id) {
        return promotions.activate(CurrentUser.from(auth), id);
    }

    @GetMapping
    @Operation(summary = "Danh sách mã giảm giá phân trang (UC-F14.3)",
        description = "Quản lý thấy mã chi nhánh mình và mã toàn chuỗi (bỏ qua branchId); chủ chuỗi thấy mọi mã và lọc theo branchId.")
    @ApiResponse(responseCode = "200", description = "Danh sách mã phân trang, mới tạo trước")
    @ApiResponse(responseCode = "400", description = "Tham số lọc không hợp lệ")
    @ApiResponse(responseCode = "401", description = "Chưa đăng nhập")
    @ApiResponse(responseCode = "403", description = "Không phải quản lý chi nhánh hoặc chủ chuỗi")
    public PageResponse<PromotionDto> list(Authentication auth,
            @RequestParam(required = false) PromotionDisplayStatus status,
            @RequestParam(required = false) @Size(max = 50, message = "Từ khóa tối đa 50 ký tự.") String q,
            @RequestParam(required = false) @Positive(message = "ID chi nhánh phải lớn hơn 0.") Long branchId,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "Trang phải từ 0.") int page,
            @RequestParam(defaultValue = "20") @Min(value = 1, message = "Kích thước trang từ 1 đến 100.")
            @Max(value = 100, message = "Kích thước trang từ 1 đến 100.") int size) {
        return promotions.list(CurrentUser.from(auth), status, q, branchId, page, size);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Xem chi tiết một mã giảm giá (UC-F14.2, UC-F14.3)")
    @ApiResponse(responseCode = "200", description = "Thông tin mã giảm giá")
    @ApiResponse(responseCode = "403", description = "Không phải quản lý chi nhánh hoặc chủ chuỗi")
    @ApiResponse(responseCode = "404", description = "Không tìm thấy mã hoặc thuộc chi nhánh khác")
    public PromotionDto detail(Authentication auth,
            @PathVariable @Positive(message = "ID mã khuyến mãi phải lớn hơn 0.") Long id) {
        return promotions.detail(CurrentUser.from(auth), id);
    }
}
