package vn.edu.hust.nhom6.gym.feature.sales.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import tools.jackson.databind.annotation.JsonDeserialize;

/** Request nhập hàng vào kho chi nhánh ({@code POST /api/v1/inventories/imports}). */
public record StockImportRequest(
        Long branchId,

        @NotNull(message = "Sản phẩm không được để trống.")
        @Positive(message = "Mã sản phẩm không hợp lệ.")
        Long productId,

        @NotNull(message = "Số lượng nhập không được để trống.")
        @JsonDeserialize(using = SalesJsonValues.IntegerValue.class)
        Integer quantity,

        @JsonDeserialize(using = SalesJsonValues.IntegerValue.class)
        Integer unitCost,

        @Size(max = 500, message = "Ghi chú tối đa 500 ký tự.")
        String note
) {}
