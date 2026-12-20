package vn.edu.hust.nhom6.gym.feature.branch.dto;

import java.time.LocalTime;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import jakarta.validation.groups.Default;
import tools.jackson.databind.annotation.JsonDeserialize;
import vn.edu.hust.nhom6.gym.common.json.StrictIntegerDeserializer;
import vn.edu.hust.nhom6.gym.common.validation.ValidPhone;

/**
 * Dữ liệu thêm hoặc sửa chi nhánh (F18 T016, contracts/api.md mục 3, 4).
 *
 * <p>{@code code} chỉ kiểm tra và dùng khi tạo mới (nhóm {@link OnCreate}); khi sửa (nhóm {@link Default}), mọi giá trị
 * {@code code} gửi kèm đều bị bỏ qua theo BR-F18-01.
 */
public record BranchRequest(
        @NotBlank(groups = OnCreate.class, message = "Mã chi nhánh gồm 2–20 chữ in hoa hoặc số.")
        @Pattern(groups = OnCreate.class, regexp = "^[A-Z0-9]{2,20}$",
            message = "Mã chi nhánh gồm 2–20 chữ in hoa hoặc số.")
        String code,

        @NotBlank(message = "Tên chi nhánh không được để trống.")
        @Size(max = 255, message = "Tên chi nhánh tối đa 255 ký tự.")
        String name,

        @Size(max = 255, message = "Địa chỉ tối đa 255 ký tự.")
        String address,

        @ValidPhone
        String phone,

        @NotNull(message = "Giờ mở cửa không được để trống.")
        LocalTime openTime,

        @NotNull(message = "Giờ đóng cửa không được để trống.")
        LocalTime closeTime,

        @Positive(message = "Sức chứa phải lớn hơn 0.")
        @JsonDeserialize(using = StrictIntegerDeserializer.class)
        Integer capacity) {

    /** Nhóm kiểm tra khi tạo mới chi nhánh (bao gồm toàn bộ ràng buộc mặc định và mã chi nhánh). */
    public interface OnCreate extends Default { }

    @AssertTrue(message = "Giờ đóng cửa phải sau giờ mở cửa.")
    public boolean isValidOpeningHours() {
        if (openTime == null || closeTime == null) {
            return true;
        }
        return closeTime.isAfter(openTime);
    }
}
