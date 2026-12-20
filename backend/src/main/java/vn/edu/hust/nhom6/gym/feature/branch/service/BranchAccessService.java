package vn.edu.hust.nhom6.gym.feature.branch.service;

import java.time.LocalDate;
import java.time.OffsetDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import vn.edu.hust.nhom6.gym.common.time.VnTime;

/**
 * Hàm nội bộ dùng chung xác định hội viên có chi nhánh gốc khác có được phục vụ tại chi nhánh hiện tại hay không
 * (F18 T005, BR-F18-07, BR-F4.8, research R5, contracts/api.md mục 12).
 *
 * <p>Ba nơi được phép gọi:
 * <ol>
 *   <li>{@code CheckinService} (F4): tìm kiếm và check-in hội viên chi nhánh khác (gồm trường hợp có buổi PT
 *       {@code BOOKED} hôm nay tại chi nhánh đang thao tác).</li>
 *   <li>{@code MemberService} (F2): xem ảnh đại diện ({@code GET /api/v1/members/{id}/avatar}) để nhận diện tại quầy.</li>
 *   <li>{@code ClassBookingService} (F8): lễ tân đặt, xem và hủy chỗ lớp hộ hội viên chi nhánh khác (chỉ gói TIME/SESSION
 *       toàn chuỗi).</li>
 * </ol>
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BranchAccessService {
    private final EntityManager entities;
    private final VnTime time;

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

    /**
     * Trả {@code true} khi hội viên chi nhánh khác được phục vụ check-in / đối chiếu ảnh tại {@code branchId}:
     * thỏa {@link #canServeVisitingMember(Long)}, <b>hoặc</b> hôm nay (giờ Việt Nam) có buổi PT {@code BOOKED} tại
     * chính {@code branchId} bằng gói PT {@code ACTIVE} dùng được ở chi nhánh đó (BR-F18-07, BR-F4.8).
     */
    public boolean canServeVisitingMemberAt(Long memberId, Long branchId) {
        if (canServeVisitingMember(memberId)) {
            return true;
        }
        if (memberId == null || memberId <= 0 || branchId == null || branchId <= 0) {
            return false;
        }
        LocalDate today = time.today();
        OffsetDateTime dayStart = time.dayStart(today);
        OffsetDateTime dayEnd = time.dayEnd(today);
        Object exists = entities.createNativeQuery("""
            SELECT EXISTS (
                SELECT 1
                FROM pt_sessions ps
                JOIN memberships m ON m.id = ps.membership_id
                WHERE ps.member_id = :memberId
                  AND ps.branch_id = :branchId
                  AND ps.status = 'BOOKED'
                  AND ps.start_at >= :dayStart
                  AND ps.start_at < :dayEnd
                  AND m.package_type = 'PT'
                  AND m.status = 'ACTIVE'
                  AND (m.branch_id IS NULL OR m.branch_id = :branchId)
                  AND :today BETWEEN m.start_date AND m.end_date
                  AND COALESCE(m.remaining_sessions, 0) > 0
            )""")
            .setParameter("memberId", memberId)
            .setParameter("branchId", branchId)
            .setParameter("dayStart", dayStart)
            .setParameter("dayEnd", dayEnd)
            .setParameter("today", today)
            .getSingleResult();
        return Boolean.TRUE.equals(exists);
    }
}
