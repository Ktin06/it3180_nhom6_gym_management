package vn.edu.hust.nhom6.gym.feature.hr.dto;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import tools.jackson.databind.annotation.JsonDeserialize;
import vn.edu.hust.nhom6.gym.common.json.StrictIntegerDeserializer;

/** Dữ liệu cập nhật lương cứng và tỷ lệ hoa hồng PT (F13 T027, contracts §8, BR-F13-11). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record StaffSalaryRequest(
        @NotNull(message = "Lương cứng không được để trống.")
        @Min(value = 0, message = "Lương cứng không được âm.")
        @Max(value = 1_000_000_000L, message = "Lương cứng không được vượt quá 1.000.000.000 đ.")
        @JsonDeserialize(using = StrictIntegerDeserializer.class)
        Integer baseSalary,

        @DecimalMin(value = "0", message = "Tỷ lệ hoa hồng phải từ 0 đến 100%.")
        @DecimalMax(value = "100", message = "Tỷ lệ hoa hồng phải từ 0 đến 100%.")
        @Digits(integer = 3, fraction = 2, message = "Tỷ lệ hoa hồng tối đa 2 chữ số thập phân.")
        BigDecimal commissionPercent) { }
