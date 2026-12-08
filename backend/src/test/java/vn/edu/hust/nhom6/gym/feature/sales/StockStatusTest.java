package vn.edu.hust.nhom6.gym.feature.sales;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.edu.hust.nhom6.gym.feature.sales.entity.StockStatus;

class StockStatusTest {

    @Test
    @DisplayName("TC-F12.4.1-01b: Biên tình trạng tồn: tồn = mức là OK, tồn 0 mức 0 là OUT, tồn < mức là LOW")
    void tcF12_4_1_01a_stockStatusBoundaries() {
        assertThat(StockStatus.of(0, 0)).isEqualTo(StockStatus.OUT);
        assertThat(StockStatus.of(0, 5)).isEqualTo(StockStatus.OUT);
        assertThat(StockStatus.of(4, 5)).isEqualTo(StockStatus.LOW);
        assertThat(StockStatus.of(5, 5)).isEqualTo(StockStatus.OK);
        assertThat(StockStatus.of(10, 5)).isEqualTo(StockStatus.OK);
    }
}
