package vn.edu.hust.nhom6.gym.feature.sales.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.hust.nhom6.gym.common.dto.PageResponse;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.feature.sales.dto.InventoryRowDto;
import vn.edu.hust.nhom6.gym.feature.sales.dto.InventorySummaryDto;
import vn.edu.hust.nhom6.gym.feature.sales.dto.MinQuantityRequest;
import vn.edu.hust.nhom6.gym.feature.sales.dto.StockAdjustmentRequest;
import vn.edu.hust.nhom6.gym.feature.sales.dto.StockImportRequest;
import vn.edu.hust.nhom6.gym.feature.sales.dto.StockMovementDto;
import vn.edu.hust.nhom6.gym.feature.sales.entity.ProductStatus;
import vn.edu.hust.nhom6.gym.feature.sales.entity.StockMovementType;
import vn.edu.hust.nhom6.gym.feature.sales.entity.StockStatus;
import vn.edu.hust.nhom6.gym.feature.sales.service.InventoryService;
import vn.edu.hust.nhom6.gym.feature.sales.service.StockMovementQueryService;

/** API quản lý tồn kho theo chi nhánh (F12, UC-F12.2, UC-F12.3, UC-F12.4). */
@RestController
@RequestMapping("/api/v1/inventories")
@Tag(name = "F12 – Sản phẩm và kho")
@RequiredArgsConstructor
public class InventoryController {

    private final InventoryService inventoryService;
    private final StockMovementQueryService queryService;

    @GetMapping
    @PreAuthorize("hasAnyRole('BRANCH_MANAGER','SUPER_ADMIN')")
    @Operation(summary = "Bảng tồn kho theo chi nhánh (UC-F12.4)")
    public PageResponse<InventoryRowDto> listInventories(
            Authentication auth,
            @RequestParam(required = false) Long branchId,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) List<StockStatus> stockStatus,
            @RequestParam(required = false) ProductStatus productStatus,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return queryService.listInventories(
                CurrentUser.from(auth), branchId, q, stockStatus, productStatus, page, size);
    }

    @GetMapping("/summary")
    @PreAuthorize("hasAnyRole('BRANCH_MANAGER','SUPER_ADMIN')")
    @Operation(summary = "Số sản phẩm cần nhập của chi nhánh (UC-F12.4)")
    public InventorySummaryDto summarize(
            Authentication auth, @RequestParam(required = false) Long branchId) {
        return queryService.summarize(CurrentUser.from(auth), branchId);
    }

    @GetMapping("/movements")
    @PreAuthorize("hasAnyRole('BRANCH_MANAGER','SUPER_ADMIN')")
    @Operation(summary = "Lịch sử biến động kho của một sản phẩm (UC-F12.4)")
    public PageResponse<StockMovementDto> listMovements(
            Authentication auth,
            @RequestParam(required = false) Long branchId,
            @RequestParam Long productId,
            @RequestParam(required = false) StockMovementType type,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return queryService.listMovements(
                CurrentUser.from(auth), branchId, productId, type, fromDate, toDate, page, size);
    }

    @PostMapping("/imports")
    @PreAuthorize("hasAnyRole('BRANCH_MANAGER','SUPER_ADMIN')")
    @Operation(summary = "Nhập hàng vào kho chi nhánh (UC-F12.2)")
    @ApiResponse(responseCode = "201", description = "Đã ghi nhận nhập hàng")
    @ApiResponse(responseCode = "400", description = "Dữ liệu không hợp lệ hoặc chủ chuỗi thiếu branchId")
    @ApiResponse(responseCode = "401", description = "Chưa đăng nhập")
    @ApiResponse(responseCode = "403", description = "Không có quyền thao tác kho")
    @ApiResponse(responseCode = "404", description = "Không tìm thấy sản phẩm hoặc chi nhánh")
    @ApiResponse(responseCode = "422", description = "Sản phẩm ngừng bán hoặc số lượng ngoài 1–100.000")
    public ResponseEntity<StockMovementDto> importStock(
            Authentication auth, @Valid @RequestBody StockImportRequest request) {
        StockMovementDto created = inventoryService.importStock(CurrentUser.from(auth), request);
        return ResponseEntity.created(URI.create("/api/v1/inventories/movements/" + created.id())).body(created);
    }

    @PostMapping("/adjustments")
    @PreAuthorize("hasAnyRole('BRANCH_MANAGER','SUPER_ADMIN')")
    @Operation(summary = "Điều chỉnh tồn kho sau kiểm kê (UC-F12.3)")
    @ApiResponse(responseCode = "201", description = "Đã ghi nhận điều chỉnh kho")
    @ApiResponse(responseCode = "400", description = "Thiếu lý do hoặc dữ liệu không hợp lệ")
    @ApiResponse(responseCode = "401", description = "Chưa đăng nhập")
    @ApiResponse(responseCode = "403", description = "Không có quyền thao tác kho")
    @ApiResponse(responseCode = "404", description = "Không tìm thấy sản phẩm hoặc chi nhánh")
    @ApiResponse(responseCode = "422", description = "Số điều chỉnh bằng 0, vượt giới hạn, hoặc tồn sau âm")
    public ResponseEntity<StockMovementDto> adjust(
            Authentication auth, @Valid @RequestBody StockAdjustmentRequest request) {
        StockMovementDto created = inventoryService.adjust(CurrentUser.from(auth), request);
        return ResponseEntity.created(URI.create("/api/v1/inventories/movements/" + created.id())).body(created);
    }

    @PutMapping("/min-quantity")
    @PreAuthorize("hasAnyRole('BRANCH_MANAGER','SUPER_ADMIN')")
    @Operation(summary = "Đặt mức cảnh báo tồn tối thiểu (UC-F12.3)")
    @ApiResponse(responseCode = "200", description = "Đã cập nhật mức cảnh báo")
    @ApiResponse(responseCode = "400", description = "Dữ liệu không hợp lệ hoặc chủ chuỗi thiếu branchId")
    @ApiResponse(responseCode = "401", description = "Chưa đăng nhập")
    @ApiResponse(responseCode = "403", description = "Không có quyền thao tác kho")
    @ApiResponse(responseCode = "404", description = "Không tìm thấy sản phẩm hoặc chi nhánh")
    @ApiResponse(responseCode = "422", description = "Mức cảnh báo ngoài 0–100.000")
    public InventoryRowDto setMinQuantity(
            Authentication auth, @Valid @RequestBody MinQuantityRequest request) {
        return inventoryService.setMinQuantity(CurrentUser.from(auth), request);
    }
}
