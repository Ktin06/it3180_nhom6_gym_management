package vn.edu.hust.nhom6.gym.feature.hr.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/** Yêu cầu chọn tháng cho API tính, chốt và đánh dấu đã trả bảng lương (F13 T047, contracts §10–12). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PayrollMonthRequest(
        @NotNull(message = "Tháng không được để trống.")
        @Pattern(regexp = "^[0-9]{4}-(0[1-9]|1[0-2])$", message = "Tháng phải đúng định dạng YYYY-MM.")
        String month) { }
