package vn.edu.hust.nhom6.gym.feature.membershipchange.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import tools.jackson.databind.annotation.JsonDeserialize;
import vn.edu.hust.nhom6.gym.common.json.StrictLongDeserializer;

/** Yêu cầu tạo chuyển nhượng gói tập (UC-F15.4, không có trường fee – S7). */
public record CreateTransferRequest(
    @NotNull(message = "Mã gói tập nguồn không được để trống.")
    @Positive(message = "Mã gói tập nguồn không hợp lệ.")
    @JsonDeserialize(using = StrictLongDeserializer.class)
    Long fromMembershipId,

    @NotNull(message = "Mã hội viên nhận không được để trống.")
    @Positive(message = "Mã hội viên nhận không hợp lệ.")
    @JsonDeserialize(using = StrictLongDeserializer.class)
    Long toMemberId
) { }
