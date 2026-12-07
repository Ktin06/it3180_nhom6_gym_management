package vn.edu.hust.nhom6.gym.feature.hr.repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import vn.edu.hust.nhom6.gym.feature.hr.entity.Shift;

/** Kho lưu trữ ca làm việc {@code shifts} (F13 T004). Mọi truy vấn bỏ qua ca đã xóa mềm ({@code deleted_at IS NOT NULL}). */
public interface ShiftRepository extends JpaRepository<Shift, Long> {

    Optional<Shift> findByIdAndDeletedAtIsNull(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Shift s WHERE s.id = :id AND s.deletedAt IS NULL")
    Optional<Shift> findByIdForUpdate(@Param("id") Long id);

    @Query("""
        SELECT s FROM Shift s
        WHERE s.branchId = :branchId
          AND s.deletedAt IS NULL
          AND (:staffId IS NULL OR s.staffId = :staffId)
          AND s.startAt >= :fromInstant
          AND s.startAt < :toInstantExclusive
        ORDER BY s.startAt ASC, s.id ASC""")
    List<Shift> findBranchShifts(
            @Param("branchId") Long branchId,
            @Param("staffId") Long staffId,
            @Param("fromInstant") OffsetDateTime fromInstant,
            @Param("toInstantExclusive") OffsetDateTime toInstantExclusive);

    @Query("""
        SELECT s FROM Shift s
        WHERE s.staffId = :staffId
          AND s.deletedAt IS NULL
          AND s.startAt >= :fromInstant
          AND s.startAt < :toInstantExclusive
        ORDER BY s.startAt ASC, s.id ASC""")
    List<Shift> findStaffShifts(
            @Param("staffId") Long staffId,
            @Param("fromInstant") OffsetDateTime fromInstant,
            @Param("toInstantExclusive") OffsetDateTime toInstantExclusive);

    /** Tìm các ca chưa bỏ của cùng nhân viên giao với khoảng {@code [startAt, endAt)} (chạm đầu cuối không trùng). */
    @Query("""
        SELECT s FROM Shift s
        WHERE s.staffId = :staffId
          AND s.deletedAt IS NULL
          AND s.startAt < :endAt
          AND s.endAt > :startAt
          AND (:excludeId IS NULL OR s.id <> :excludeId)
        ORDER BY s.startAt ASC, s.id ASC""")
    List<Shift> findOverlapping(
            @Param("staffId") Long staffId,
            @Param("startAt") OffsetDateTime startAt,
            @Param("endAt") OffsetDateTime endAt,
            @Param("excludeId") Long excludeId);
}
