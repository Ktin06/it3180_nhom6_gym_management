package vn.edu.hust.nhom6.gym.feature.sales.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import tools.jackson.databind.annotation.JsonDeserialize;

/** Request đặt mức cảnh báo tồn tối thiểu ({@code PUT /api/v1/inventories/min-quantity}). */
public record MinQuantityRequest(
        Long branchId,

        @NotNull(message = "Sản phẩm không được để trống.")
        @Positive(message = "Mã sản phẩm không hợp lệ.")
        Long productId,

        @NotNull(message = "Mức cảnh báo không được để trống.")
        @JsonDeserialize(using = SalesJsonValues.IntegerValue.class)
        Integer minQuantity
) {}
