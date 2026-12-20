package vn.edu.hust.nhom6.gym.feature.facility.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import tools.jackson.databind.annotation.JsonDeserialize;
import vn.edu.hust.nhom6.gym.common.json.StrictIntegerDeserializer;

/**
 * Dữ liệu hoàn tất phiếu bảo trì kèm chi phí tùy chọn và cờ báo nhầm (F11 T030, S3-58, contracts/api.md mục 12,
 * BR-F11-09). Không gửi {@code falseAlarm} thì mặc định {@code false} để tương thích ngược.
 */
public record CompleteRequest(
        @NotNull(message = "Ngày hoàn tất không được để trống.")
        LocalDate completedDate,

        @Min(value = 0, message = "Chi phí bảo trì không được âm.")
        @JsonDeserialize(using = StrictIntegerDeserializer.class)
        Integer cost,

        Boolean falseAlarm) {

    public CompleteRequest(LocalDate completedDate, Integer cost) {
        this(completedDate, cost, false);
    }

    public boolean isFalseAlarm() {
        return Boolean.TRUE.equals(falseAlarm);
    }
}
