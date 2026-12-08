package vn.edu.hust.nhom6.gym.feature.sales.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import tools.jackson.databind.annotation.JsonDeserialize;

/** Một dòng sản phẩm trong giỏ lập hóa đơn bán hàng (UC-F12.5, không nhận giá từ client – S7). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PosInvoiceItemRequest(
        @NotNull(message = "Thiếu mã sản phẩm.")
        @Positive(message = "Mã sản phẩm phải lớn hơn 0.")
        Long productId,

        @NotNull(message = "Thiếu số lượng.")
        @Min(value = 1, message = "Số lượng mỗi dòng phải từ 1 đến 999.")
        @Max(value = 999, message = "Số lượng mỗi dòng phải từ 1 đến 999.")
        @JsonDeserialize(using = SalesJsonValues.IntegerValue.class)
        Integer quantity) {}
