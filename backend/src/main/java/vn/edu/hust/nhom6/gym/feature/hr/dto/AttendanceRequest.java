package vn.edu.hust.nhom6.gym.feature.hr.dto;

import java.time.LocalTime;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import jakarta.validation.constraints.NotNull;
import vn.edu.hust.nhom6.gym.feature.hr.entity.AttendanceStatus;

/** Dữ liệu ghi ngoại lệ chấm công hoặc đặt lại đúng giờ (F13 T020, contracts §5). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record AttendanceRequest(
        @NotNull(message = "Trạng thái chấm công không được để trống.")
        AttendanceStatus status,

        LocalTime checkInTime,

        LocalTime checkOutTime) { }
