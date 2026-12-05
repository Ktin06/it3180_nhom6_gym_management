package vn.edu.hust.nhom6.gym.feature.sales.service;

import java.util.Locale;
import java.util.regex.Pattern;
import vn.edu.hust.nhom6.gym.common.exception.InvalidRequestException;

/** Chuẩn hóa và kiểm tra mã sản phẩm ({@code products.sku}, BR-F12-01, research R2). */
public final class ProductSkus {

    private static final Pattern SKU_PATTERN = Pattern.compile("^[A-Z0-9-]{1,50}$");

    private ProductSkus() {}

    public static String normalize(String raw) {
        if (raw == null) {
            throw new InvalidRequestException("Mã sản phẩm (sku) không được để trống.");
        }
        String normalized = raw.trim().toUpperCase(Locale.ROOT);
        if (!SKU_PATTERN.matcher(normalized).matches()) {
            throw new InvalidRequestException(
                    "Mã sản phẩm chỉ gồm chữ cái in hoa, chữ số và dấu gạch ngang (-), tối đa 50 ký tự.");
        }
        return normalized;
    }
}
