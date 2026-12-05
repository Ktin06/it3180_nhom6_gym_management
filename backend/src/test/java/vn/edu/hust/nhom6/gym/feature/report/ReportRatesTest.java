package vn.edu.hust.nhom6.gym.feature.report;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.edu.hust.nhom6.gym.feature.report.service.ReportRates;

/** Kiểm thử đơn vị hàm tính tỷ lệ phần trăm dùng chung F16 (T004, research R5). */
class ReportRatesTest {

    @Test
    @DisplayName("ReportRates: mẫu số 0 hoặc âm trả null; 60/80 = 75.0; 2/3 = 66.7; 1/8 = 12.5; 0/40 = 0.0")
    void computesRoundedPercentOrNull() {
        assertThat(ReportRates.percent(0, 0)).isNull();
        assertThat(ReportRates.percent(5, 0)).isNull();
        assertThat(ReportRates.percent(1, -2)).isNull();
        assertThat(ReportRates.percent(60, 80)).isEqualByComparingTo(new BigDecimal("75.0"));
        assertThat(ReportRates.percent(2, 3)).isEqualByComparingTo(new BigDecimal("66.7"));
        assertThat(ReportRates.percent(1, 8)).isEqualByComparingTo(new BigDecimal("12.5"));
        assertThat(ReportRates.percent(0, 40)).isEqualByComparingTo(new BigDecimal("0.0"));
    }
}
