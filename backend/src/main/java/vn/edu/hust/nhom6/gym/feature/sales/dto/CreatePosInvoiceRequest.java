package vn.edu.hust.nhom6.gym.feature.sales.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Yêu cầu lập hóa đơn bán hàng tại quầy (UC-F12.5, API 12). Không nhận giá, tổng tiền, hội viên hay mã giảm giá. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CreatePosInvoiceRequest(
        @NotEmpty(message = "Giỏ hàng không được rỗng.")
        @Size(max = 30, message = "Hóa đơn bán hàng tối đa 30 dòng.")
        List<@NotNull(message = "Dòng sản phẩm không được rỗng.") @Valid PosInvoiceItemRequest> items) {}
