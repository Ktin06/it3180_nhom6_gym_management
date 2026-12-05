package vn.edu.hust.nhom6.gym.feature.hr.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import vn.edu.hust.nhom6.gym.common.entity.BaseEntity;

/**
 * Bảng lương tháng của nhân viên (bảng {@code payrolls}, V7_04, F13).
 *
 * <p>S3-29a dùng entity và {@code PayrollRepository} để chặn ghi/sửa chấm công khi bảng lương tháng của nhân viên
 * đã chốt ({@code CONFIRMED} hoặc {@code PAID}, BR-F13-15).
 */
@Entity
@Table(name = "payrolls")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Payroll extends BaseEntity {

    @Column(name = "staff_id", nullable = false)
    private Long staffId;

    @Column(name = "branch_id", nullable = false)
    private Long branchId;

    @Column(name = "month", nullable = false, length = 7)
    private String month;

    @Column(name = "base_amount", nullable = false)
    private Integer baseAmount;

    @Column(name = "commission_amount", nullable = false)
    private Integer commissionAmount;

    @Column(name = "deduction", nullable = false)
    private Integer deduction;

    @Column(name = "total", nullable = false)
    private Integer total;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private PayrollStatus status;
}
