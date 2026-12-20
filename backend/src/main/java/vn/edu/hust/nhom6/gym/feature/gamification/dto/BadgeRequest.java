package vn.edu.hust.nhom6.gym.feature.gamification.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import tools.jackson.databind.annotation.JsonDeserialize;
import vn.edu.hust.nhom6.gym.common.json.StrictIntegerDeserializer;
import vn.edu.hust.nhom6.gym.feature.gamification.entity.RuleType;

/**
 * Dữ liệu tạo mới huy hiệu ({@code POST /api/v1/badges}, contracts §4).
 *
 * <p>Khoảng mốc 1–365 được kiểm ở service để trả {@code 422} đúng quy tắc AC-F19.4.1-02 thay vì {@code 400}.
 */
public record BadgeRequest(
        @NotBlank(message = "Mã huy hiệu không được để trống.")
        @Pattern(regexp = "^[A-Z0-9_]{3,50}$",
            message = "Mã huy hiệu chỉ gồm chữ in hoa, số, dấu gạch dưới và dài từ 3 đến 50 ký tự.")
        String code,

        @NotBlank(message = "Tên huy hiệu không được để trống.")
        @Size(max = 100, message = "Tên huy hiệu tối đa 100 ký tự.")
        String name,

        @Size(max = 500, message = "Mô tả huy hiệu tối đa 500 ký tự.")
        String description,

        @Pattern(regexp = "^(|rocket|star|trophy|crown|fire|thunderbolt|heart|smile)$",
            message = "Biểu tượng huy hiệu phải thuộc danh sách rocket, star, trophy, crown, fire, thunderbolt, heart hoặc smile.")
        String icon,

        @NotNull(message = "Loại điều kiện huy hiệu không được để trống.")
        RuleType ruleType,

        @NotNull(message = "Mốc huy hiệu không được để trống.")
        @JsonDeserialize(using = StrictIntegerDeserializer.class)
        Integer threshold) { }
