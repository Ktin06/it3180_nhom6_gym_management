package vn.edu.hust.nhom6.gym.feature.sales.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import tools.jackson.databind.annotation.JsonDeserialize;

/** Request điều chỉnh tồn kho sau kiểm kê ({@code POST /api/v1/inventories/adjustments}). */
public record StockAdjustmentRequest(
        Long branchId,

        @NotNull(message = "Sản phẩm không được để trống.")
        @Positive(message = "Mã sản phẩm không hợp lệ.")
        Long productId,

        @NotNull(message = "Số lượng điều chỉnh không được để trống.")
        @JsonDeserialize(using = SalesJsonValues.IntegerValue.class)
        Integer change,

        @NotBlank(message = "Lý do điều chỉnh không được để trống.")
        @Size(max = 500, message = "Lý do tối đa 500 ký tự.")
        String note
) {}
