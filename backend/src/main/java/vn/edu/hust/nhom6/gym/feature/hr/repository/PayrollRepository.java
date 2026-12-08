package vn.edu.hust.nhom6.gym.feature.hr.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import vn.edu.hust.nhom6.gym.feature.hr.entity.Payroll;

/** Kho truy vấn bảng lương {@code payrolls} (F13 T006, T048). */
public interface PayrollRepository extends JpaRepository<Payroll, Long> {

    Optional<Payroll> findByStaffIdAndMonth(Long staffId, String month);

    List<Payroll> findByBranchIdAndMonth(Long branchId, String month);

    List<Payroll> findByStaffIdInAndMonth(Collection<Long> staffIds, String month);
}
