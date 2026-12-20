package vn.edu.hust.nhom6.gym.feature.membershipchange.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import tools.jackson.databind.annotation.JsonDeserialize;
import vn.edu.hust.nhom6.gym.common.json.StrictLongDeserializer;

/** Yêu cầu tạo bảo lưu gói tập (UC-F15.1, data-model.md mục 4). */
public record CreateFreezeRequest(
    @NotNull(message = "Mã gói tập không được để trống.")
    @Positive(message = "Mã gói tập không hợp lệ.")
    @JsonDeserialize(using = StrictLongDeserializer.class)
    Long membershipId,

    @NotNull(message = "Ngày bắt đầu bảo lưu không được để trống.")
    LocalDate fromDate,

    @NotNull(message = "Ngày kết thúc bảo lưu không được để trống.")
    LocalDate toDate,

    @Size(max = 500, message = "Lý do bảo lưu tối đa 500 ký tự.")
    String reason
) { }
