package vn.edu.hust.nhom6.gym.feature.sales.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.feature.sales.dto.CreatePosInvoiceRequest;
import vn.edu.hust.nhom6.gym.feature.sales.dto.PosInvoiceDto;
import vn.edu.hust.nhom6.gym.feature.sales.dto.PosProductDto;
import vn.edu.hust.nhom6.gym.feature.sales.service.PosService;

/** API bán hàng tại quầy (POS) cho lễ tân và quản lý chi nhánh (F12, UC-F12.5). */
@RestController
@RequestMapping("/api/v1/pos")
@Tag(name = "F12 – Bán hàng tại quầy (POS)")
@RequiredArgsConstructor
public class PosController {

    private final PosService posService;

    @GetMapping("/products")
    @PreAuthorize("hasAnyRole('RECEPTIONIST','BRANCH_MANAGER')")
    @Operation(summary = "Danh sách sản phẩm đang bán kèm số tồn tại chi nhánh (UC-F12.5, API 11)")
    @ApiResponse(responseCode = "200", description = "Danh sách sản phẩm đang bán kèm tồn chi nhánh")
    @ApiResponse(responseCode = "401", description = "Chưa đăng nhập")
    @ApiResponse(responseCode = "403", description = "Không có quyền bán hàng tại quầy")
    public List<PosProductDto> listSellableProducts(
            Authentication auth, @RequestParam(required = false) String q) {
        return posService.sellableProducts(CurrentUser.from(auth), q);
    }

    @PostMapping("/invoices")
    @PreAuthorize("hasAnyRole('RECEPTIONIST','BRANCH_MANAGER')")
    @Operation(summary = "Lập hóa đơn bán hàng tại quầy cho khách lẻ (UC-F12.5, API 12)")
    @ApiResponse(responseCode = "201", description = "Đã lập hóa đơn chờ thanh toán")
    @ApiResponse(responseCode = "400", description = "Giỏ hàng rỗng, quá 30 dòng, trùng sản phẩm hoặc số lượng ngoài 1–999")
    @ApiResponse(responseCode = "401", description = "Chưa đăng nhập")
    @ApiResponse(responseCode = "403", description = "Không có quyền bán hàng tại quầy")
    @ApiResponse(responseCode = "404", description = "Sản phẩm không tồn tại")
    @ApiResponse(responseCode = "422", description = "Sản phẩm đã ngừng bán hoặc không đủ hàng")
    public ResponseEntity<PosInvoiceDto> createInvoice(
            Authentication auth, @Valid @RequestBody CreatePosInvoiceRequest request) {
        PosInvoiceDto created = posService.createInvoice(CurrentUser.from(auth), request);
        return ResponseEntity.created(URI.create("/api/v1/invoices/" + created.invoiceId())).body(created);
    }
}
