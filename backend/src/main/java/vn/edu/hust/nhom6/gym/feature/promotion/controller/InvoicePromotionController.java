package vn.edu.hust.nhom6.gym.feature.promotion.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.feature.promotion.dto.ApplyPromotionRequest;
import vn.edu.hust.nhom6.gym.feature.promotion.dto.InvoiceDiscountDto;
import vn.edu.hust.nhom6.gym.feature.promotion.service.InvoicePromotionService;

/**
 * API áp và gỡ mã khuyến mãi trên hóa đơn chờ thanh toán (F14 T028, T032; UC-F14.4, UC-F14.5; research R8; S3-33 #350).
 */
@RestController
@RequestMapping("/api/v1/invoices/{invoiceId}/promotion")
@PreAuthorize("hasAnyRole('SUPER_ADMIN','BRANCH_MANAGER','RECEPTIONIST')")
@Tag(name = "F14 – Áp và gỡ mã trên hóa đơn")
@RequiredArgsConstructor
public class InvoicePromotionController {
    private final InvoicePromotionService invoicePromotions;

    @PostMapping
    @Operation(summary = "Áp mã giảm giá vào hóa đơn chờ (UC-F14.4)",
        description = "Server chuẩn hóa mã, kiểm điều kiện hóa đơn và mã (khóa dòng mã), tính số tiền giảm, "
            + "chia xuống từng dòng qua N2 và giữ 1 lượt dùng.")
    @ApiResponse(responseCode = "200", description = "Đã áp mã và cập nhật hóa đơn")
    @ApiResponse(responseCode = "400", description = "Mã rỗng hoặc quá 50 ký tự")
    @ApiResponse(responseCode = "401", description = "Chưa đăng nhập")
    @ApiResponse(responseCode = "403", description = "Không phải lễ tân, quản lý chi nhánh hoặc chủ chuỗi")
    @ApiResponse(responseCode = "404", description = "Không tìm thấy hóa đơn hoặc ngoài chi nhánh")
    @ApiResponse(responseCode = "409", description = "Hóa đơn vừa được cập nhật bởi thao tác khác")
    @ApiResponse(responseCode = "422", description = "Vi phạm điều kiện hóa đơn hoặc mã khuyến mãi (BR-F14-04)")
    public InvoiceDiscountDto apply(Authentication auth,
            @PathVariable @Positive(message = "ID hóa đơn phải lớn hơn 0.") Long invoiceId,
            @Valid @RequestBody ApplyPromotionRequest request) {
        return invoicePromotions.apply(CurrentUser.from(auth), invoiceId, request.code());
    }

    @DeleteMapping
    @Operation(summary = "Gỡ mã giảm giá khỏi hóa đơn chờ (UC-F14.5)",
        description = "Đưa discount về 0, trả lại 1 lượt dùng cho mã (kể cả khi mã đã ngừng hoặc hết hạn).")
    @ApiResponse(responseCode = "200", description = "Đã gỡ mã và trả lượt dùng")
    @ApiResponse(responseCode = "401", description = "Chưa đăng nhập")
    @ApiResponse(responseCode = "403", description = "Không phải lễ tân, quản lý chi nhánh hoặc chủ chuỗi")
    @ApiResponse(responseCode = "404", description = "Không tìm thấy hóa đơn hoặc ngoài chi nhánh")
    @ApiResponse(responseCode = "409", description = "Hóa đơn vừa được cập nhật bởi thao tác khác")
    @ApiResponse(responseCode = "422", description = "Hóa đơn không PENDING hoặc chưa áp mã")
    public InvoiceDiscountDto remove(Authentication auth,
            @PathVariable @Positive(message = "ID hóa đơn phải lớn hơn 0.") Long invoiceId) {
        return invoicePromotions.remove(CurrentUser.from(auth), invoiceId);
    }
}
