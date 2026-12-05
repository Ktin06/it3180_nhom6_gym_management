package vn.edu.hust.nhom6.gym.feature.report.dto;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonInclude;

import vn.edu.hust.nhom6.gym.feature.packagecatalog.entity.PackageType;

/** Một dòng tỷ lệ giữ chân (gia hạn) theo loại gói, hoặc dòng tổng ({@code packageType = null}, BR-F16-09). */
public record RetentionRow(
        @JsonInclude(JsonInclude.Include.NON_NULL)
        PackageType packageType,
        long expired,
        long renewed,
        BigDecimal rate) {
}
