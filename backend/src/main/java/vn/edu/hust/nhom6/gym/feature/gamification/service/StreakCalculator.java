package vn.edu.hust.nhom6.gym.feature.gamification.service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;

/**
 * Bộ tính chuỗi ngày tập thuần (không phụ thuộc Spring hay cơ sở dữ liệu, BR-F19-02 và BR-F19-03).
 *
 * <p>Quy tắc:
 * <ul>
 *   <li>Đầu vào là danh sách {@link LocalDate} tăng dần, không trùng (ngày tập theo giờ Việt Nam).</li>
 *   <li>Hai ngày tập liên tiếp trong danh sách thuộc cùng một chuỗi nếu cách nhau tối đa 2 ngày lịch
 *       (tức nghỉ tối đa 1 ngày ở giữa). Độ dài chuỗi là số ngày tập, không tính ngày nghỉ.</li>
 *   <li>Ngày bảo lưu gói tập, ngày lễ hay ngày đóng cửa không có ngoại lệ.</li>
 *   <li>Chuỗi hiện tại bằng độ dài chuỗi chứa ngày tập gần nhất nếu ngày đó cách {@code today} tối đa 2 ngày;
 *       ngược lại bằng 0.</li>
 *   <li>Trạng thái nhắc giữ chuỗi ({@link StreakStatus}): {@code NONE} khi chuỗi hiện tại bằng 0; {@code AT_RISK}
 *       khi ngày tập gần nhất là hôm kia (cách {@code today} đúng 2 ngày); {@code SAFE} khi đã tập hôm nay hoặc
 *       hôm qua (cách 0 hoặc 1 ngày).</li>
 * </ul>
 */
public final class StreakCalculator {

    private StreakCalculator() {
    }

    /** Trạng thái giữ chuỗi hiển thị cho hội viên (contracts §1). */
    public enum StreakStatus {
        NONE,
        SAFE,
        AT_RISK
    }

    /** Kết quả tính chuỗi và tổng số ngày tập từ lịch sử check-in. */
    public record StreakSummary(
            int currentStreak,
            int longestStreak,
            int totalDays,
            LocalDate lastCheckinDate,
            StreakStatus streakStatus) { }

    /**
     * Tính chuỗi hiện tại, chuỗi dài nhất, tổng số ngày tập và trạng thái nhắc giữ chuỗi tại ngày {@code today}.
     *
     * @param distinctDatesAsc danh sách ngày tập phân biệt, đã xếp tăng dần (lọc bỏ ngày sau {@code today} nếu có)
     * @param today ngày hiện tại theo giờ Việt Nam
     */
    public static StreakSummary calculate(List<LocalDate> distinctDatesAsc, LocalDate today) {
        Objects.requireNonNull(today, "Ngày hiện tại không được rỗng.");
        if (distinctDatesAsc == null || distinctDatesAsc.isEmpty()) {
            return new StreakSummary(0, 0, 0, null, StreakStatus.NONE);
        }

        // Phòng thủ: chuẩn hóa tăng dần, duy nhất và không vượt quá today.
        List<LocalDate> dates = distinctDatesAsc.stream()
            .filter(Objects::nonNull)
            .filter(d -> !d.isAfter(today))
            .distinct()
            .sorted()
            .toList();

        if (dates.isEmpty()) {
            return new StreakSummary(0, 0, 0, null, StreakStatus.NONE);
        }

        int longest = 1;
        int run = 1;
        for (int i = 1; i < dates.size(); i++) {
            long gap = ChronoUnit.DAYS.between(dates.get(i - 1), dates.get(i));
            if (gap <= 2) {
                run++;
            } else {
                run = 1;
            }
            if (run > longest) {
                longest = run;
            }
        }

        LocalDate last = dates.getLast();
        long daysSinceLast = ChronoUnit.DAYS.between(last, today);
        int current;
        StreakStatus status;
        if (daysSinceLast <= 1) {
            current = run;
            status = StreakStatus.SAFE;
        } else if (daysSinceLast == 2) {
            current = run;
            status = StreakStatus.AT_RISK;
        } else {
            current = 0;
            status = StreakStatus.NONE;
        }

        return new StreakSummary(current, longest, dates.size(), last, status);
    }
}
