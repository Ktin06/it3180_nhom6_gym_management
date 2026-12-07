package vn.edu.hust.nhom6.gym.feature.hr.dto;

import java.time.LocalDate;
import java.time.LocalTime;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** Dữ liệu xếp ca mới hoặc sửa ca chưa bắt đầu (F13 T013, contracts §2, §3). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ShiftRequest(
        @NotNull(message = "Nhân viên không được để trống.")
        @Positive(message = "ID nhân viên phải lớn hơn 0.")
        Long staffId,

        @NotNull(message = "Ngày làm việc không được để trống.")
        LocalDate date,

        @NotNull(message = "Giờ bắt đầu không được để trống.")
        LocalTime startTime,

        @NotNull(message = "Giờ kết thúc không được để trống.")
        LocalTime endTime) { }
