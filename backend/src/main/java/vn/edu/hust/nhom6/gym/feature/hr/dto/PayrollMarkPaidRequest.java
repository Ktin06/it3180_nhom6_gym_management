package vn.edu.hust.nhom6.gym.feature.hr.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/** Yêu cầu đánh dấu đã trả: tháng và các dòng đã chốt mà người bấm đang thấy (F13, contracts §12). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PayrollMarkPaidRequest(
        @NotNull(message = "Tháng không được để trống.")
        @Pattern(regexp = "^[0-9]{4}-(0[1-9]|1[0-2])$", message = "Tháng phải đúng định dạng YYYY-MM.")
        String month,
        @NotEmpty(message = "Danh sách dòng lương không được để trống.")
        List<@NotNull(message = "Mã dòng lương không được để trống.") Long> payrollIds) { }
