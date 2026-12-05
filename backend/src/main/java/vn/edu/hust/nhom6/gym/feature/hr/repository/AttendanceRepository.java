package vn.edu.hust.nhom6.gym.feature.hr.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import vn.edu.hust.nhom6.gym.feature.hr.entity.Attendance;

/** Kho lưu trữ bản ghi chấm công {@code attendances} (F13 T005). */
public interface AttendanceRepository extends JpaRepository<Attendance, Long> {

    Optional<Attendance> findByShiftId(Long shiftId);

    List<Attendance> findByShiftIdIn(Collection<Long> shiftIds);
}
