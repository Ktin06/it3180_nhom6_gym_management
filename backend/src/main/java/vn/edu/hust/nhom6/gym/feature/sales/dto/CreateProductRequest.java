package vn.edu.hust.nhom6.gym.feature.sales.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import tools.jackson.databind.annotation.JsonDeserialize;

/** Request tạo sản phẩm mới ({@code POST /api/v1/products}). */
public record CreateProductRequest(
        @NotBlank(message = "Mã sản phẩm không được để trống.")
        @Size(max = 50, message = "Mã sản phẩm tối đa 50 ký tự.")
        String sku,

        @NotBlank(message = "Tên sản phẩm không được để trống.")
        @Size(max = 255, message = "Tên sản phẩm tối đa 255 ký tự.")
        String name,

        @Size(max = 20, message = "Đơn vị tính tối đa 20 ký tự.")
        String unit,

        @NotNull(message = "Giá bán không được để trống.")
        @JsonDeserialize(using = SalesJsonValues.IntegerValue.class)
        Integer price
) {}
