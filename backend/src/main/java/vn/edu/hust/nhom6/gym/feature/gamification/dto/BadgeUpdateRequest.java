package vn.edu.hust.nhom6.gym.feature.gamification.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import tools.jackson.databind.annotation.JsonDeserialize;
import vn.edu.hust.nhom6.gym.common.json.StrictIntegerDeserializer;
import vn.edu.hust.nhom6.gym.feature.gamification.entity.RuleType;

/**
 * Dữ liệu sửa huy hiệu ({@code PUT /api/v1/badges/{id}}, contracts §5). Không có trường {@code code} vì mã huy hiệu
 * không được sửa sau khi tạo (BR-F19-10).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record BadgeUpdateRequest(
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
