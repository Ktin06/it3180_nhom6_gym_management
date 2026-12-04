package vn.edu.hust.nhom6.gym.feature.branch.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;

/**
 * Hàm nội bộ dùng chung xác định hội viên có chi nhánh gốc khác có được phục vụ tại chi nhánh hiện tại hay không
 * (F18 T005, BR-F18-07, research R5, contracts/api.md mục 12).
 *
 * <p>Ba nơi được phép gọi:
 * <ol>
 *   <li>{@code CheckinService} (F4): tìm kiếm và check-in hội viên chi nhánh khác.</li>
 *   <li>{@code MemberService} (F2): xem ảnh đại diện ({@code GET /api/v1/members/{id}/avatar}) để nhận diện tại quầy.</li>
 *   <li>{@code ClassBookingService} (F8): lễ tân đặt, xem và hủy chỗ lớp hộ hội viên chi nhánh khác.</li>
 * </ol>
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BranchAccessService {
    private final EntityManager entities;

    /**
     * Trả {@code true} khi hội viên có ít nhất một gói toàn chuỗi ({@code memberships.branch_id IS NULL}) loại
     * {@code TIME} hoặc {@code SESSION} ở trạng thái {@code ACTIVE} hoặc {@code FROZEN} (BR-F18-07).
     */
    public boolean canServeVisitingMember(Long memberId) {
        if (memberId == null || memberId <= 0) {
            return false;
        }
        Object exists = entities.createNativeQuery("""
            SELECT EXISTS (
                SELECT 1
                FROM memberships m
                WHERE m.member_id = :memberId
                  AND m.branch_id IS NULL
                  AND m.package_type IN ('TIME', 'SESSION')
                  AND m.status IN ('ACTIVE', 'FROZEN')
            )""")
            .setParameter("memberId", memberId)
            .getSingleResult();
        return Boolean.TRUE.equals(exists);
    }
}
