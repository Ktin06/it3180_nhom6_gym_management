package vn.edu.hust.nhom6.gym.feature.facility.repository;

import java.util.List;

import org.hibernate.query.NativeQuery;
import org.hibernate.type.StandardBasicTypes;
import org.springframework.stereotype.Repository;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import vn.edu.hust.nhom6.gym.feature.facility.dto.RoomDto;

/**
 * Truy vấn chỉ đọc danh sách phòng từ bảng {@code rooms} (F11, UC-F11.6, BR-F11-13, T006).
 */
@Repository
@RequiredArgsConstructor
public class RoomQueryRepository {
    private final EntityManager entities;

    /**
     * Danh sách phòng theo {@code branchId} ({@code null} = mọi chi nhánh), chỉ lấy {@code ACTIVE} trừ khi
     * {@code includeInactive = true}, sắp theo {@code branch_id}, rồi {@code name}.
     */
    public List<RoomDto> findAll(Long branchId, boolean includeInactive) {
        StringBuilder sql = new StringBuilder("""
            SELECT r.id, r.branch_id, r.name, r.type, r.capacity, r.status
            FROM rooms r
            WHERE 1 = 1
            """);
        if (branchId != null) {
            sql.append(" AND r.branch_id = :branchId");
        }
        if (!includeInactive) {
            sql.append(" AND r.status = 'ACTIVE'");
        }
        sql.append(" ORDER BY r.branch_id ASC, r.name ASC, r.id ASC");

        @SuppressWarnings("unchecked")
        NativeQuery<Object[]> query = entities.createNativeQuery(sql.toString())
            .unwrap(NativeQuery.class)
            .addScalar("id", StandardBasicTypes.LONG)
            .addScalar("branch_id", StandardBasicTypes.LONG)
            .addScalar("name", StandardBasicTypes.STRING)
            .addScalar("type", StandardBasicTypes.STRING)
            .addScalar("capacity", StandardBasicTypes.INTEGER)
            .addScalar("status", StandardBasicTypes.STRING);
        if (branchId != null) {
            query.setParameter("branchId", branchId);
        }
        return query.getResultList().stream()
            .map(r -> new RoomDto(
                (Long) r[0],
                (Long) r[1],
                (String) r[2],
                (String) r[3],
                (Integer) r[4],
                (String) r[5]))
            .toList();
    }
}
