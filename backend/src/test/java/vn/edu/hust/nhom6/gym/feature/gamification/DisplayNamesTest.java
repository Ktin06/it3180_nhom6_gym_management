package vn.edu.hust.nhom6.gym.feature.gamification;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.edu.hust.nhom6.gym.feature.gamification.service.DisplayNames;

/**
 * Kiểm thử đơn vị thuần cho {@link DisplayNames} (T010, BR-F19-09).
 */
class DisplayNamesTest {

    @Test
    @DisplayName("TC-F19.3.1-06a: Rút gọn tên đầy đủ sang dạng 'Tên H.Đ.', giữ nguyên tên một từ và bỏ khoảng trắng thừa")
    void shortensVietnameseNamesCorrectly() {
        assertThat(DisplayNames.shorten("Nguyễn Anh Tú")).isEqualTo("Tú N.A.");
        assertThat(DisplayNames.shorten("Trần Thị Hà")).isEqualTo("Hà T.T.");
        assertThat(DisplayNames.shorten("  Lê   Phước   Minh   Quân  ")).isEqualTo("Quân L.P.M.");
        assertThat(DisplayNames.shorten("An")).isEqualTo("An");
        assertThat(DisplayNames.shorten("   Bình   ")).isEqualTo("Bình");
        assertThat(DisplayNames.shorten("đỗ văn nam")).isEqualTo("nam Đ.V.");
        assertThat(DisplayNames.shorten("")).isEmpty();
        assertThat(DisplayNames.shorten(null)).isEmpty();
    }
}
