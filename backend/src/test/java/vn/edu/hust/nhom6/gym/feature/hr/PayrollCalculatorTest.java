package vn.edu.hust.nhom6.gym.feature.hr;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.edu.hust.nhom6.gym.feature.hr.service.PayrollCalculator;
import vn.edu.hust.nhom6.gym.feature.hr.service.PayrollCalculator.Result;

class PayrollCalculatorTest {

    @Test
    @DisplayName("TC-F13.5.1-01b: Tính đúng công thức 6.000.000 × 2 ÷ 24 = 500.000, cộng hoa hồng 300.000 ra 5.800.000")
    void calculatesStandardFormula() {
        Result result = PayrollCalculator.calculate(6_000_000, 300_000L, 24, 2);

        assertThat(result.baseAmount()).isEqualTo(6_000_000);
        assertThat(result.commissionAmount()).isEqualTo(300_000);
        assertThat(result.deduction()).isEqualTo(500_000);
        assertThat(result.total()).isEqualTo(5_800_000);
    }

    @Test
    @DisplayName("TC-F13.5.1-03a: Khấu trừ 5.000.000 × 1 ÷ 26 làm tròn nửa lên đến đồng thành 192.308")
    void roundsDeductionHalfUpToIntegerVnd() {
        Result result = PayrollCalculator.calculate(5_000_000, 0L, 26, 1);

        assertThat(result.deduction()).isEqualTo(192_308);
        assertThat(result.total()).isEqualTo(4_807_692);

        // Kiểm biên đúng 0,5 làm tròn lên và < 0,5 làm tròn xuống
        assertThat(PayrollCalculator.calculate(1, 0L, 2, 1).deduction()).isEqualTo(1);
        assertThat(PayrollCalculator.calculate(1, 0L, 3, 1).deduction()).isZero();
    }

    @Test
    @DisplayName("TC-F13.5.1-04a: Không có ca nào (S = 0) thì khấu trừ bằng 0")
    void zeroScheduledShiftsYieldsZeroDeduction() {
        Result result = PayrollCalculator.calculate(5_000_000, 0L, 0, 0);

        assertThat(result.deduction()).isZero();
        assertThat(result.total()).isEqualTo(5_000_000);
    }

    @Test
    @DisplayName("TC-F13.5.1-05a: Vắng hết ca thì khấu trừ bằng lương cứng và tổng bằng hoa hồng")
    void allShiftsAbsentLeavesOnlyCommission() {
        Result result = PayrollCalculator.calculate(6_000_000, 60_000L, 2, 2);

        assertThat(result.deduction()).isEqualTo(6_000_000);
        assertThat(result.total()).isEqualTo(60_000);
    }

    @Test
    @DisplayName("TC-F13.5.1-03b: Lương biên 1.000.000.000 × 31 ÷ 31 không tràn số nguyên")
    void doesNotOverflowAtMaxBaseSalary() {
        Result result = PayrollCalculator.calculate(1_000_000_000, 50_000_000L, 31, 31);

        assertThat(result.deduction()).isEqualTo(1_000_000_000);
        assertThat(result.total()).isEqualTo(50_000_000);
    }

    @Test
    @DisplayName("Tham số âm hoặc số ca vắng lớn hơn tổng số ca bị từ chối")
    void rejectsInvalidArguments() {
        assertThatThrownBy(() -> PayrollCalculator.calculate(-1, 0L, 10, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> PayrollCalculator.calculate(5_000_000, -1L, 10, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> PayrollCalculator.calculate(5_000_000, 0L, 10, 11))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> PayrollCalculator.calculate(5_000_000, (long) Integer.MAX_VALUE + 1L, 10, 0))
                .isInstanceOf(IllegalStateException.class);
    }
}
