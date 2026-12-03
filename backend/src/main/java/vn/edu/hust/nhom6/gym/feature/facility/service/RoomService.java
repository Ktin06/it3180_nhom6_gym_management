package vn.edu.hust.nhom6.gym.feature.facility.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.feature.facility.dto.RoomDto;
import vn.edu.hust.nhom6.gym.feature.facility.repository.RoomQueryRepository;

/**
 * Nghiệp vụ đọc danh sách phòng của chi nhánh (F11, UC-F11.6, BR-F11-01, BR-F11-13, research R10).
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RoomService {
    private final FacilityScope scope;
    private final RoomQueryRepository rooms;

    /**
     * Trả danh sách phòng theo phạm vi chi nhánh người gọi: nhân viên chi nhánh luôn nhận chi nhánh mình (bỏ qua
     * {@code branchId}); chủ chuỗi lọc theo {@code branchId} hoặc xem toàn chuỗi khi bỏ trống.
     */
    public List<RoomDto> list(CurrentUser me, Long branchId, boolean includeInactive) {
        Long resolvedBranchId = scope.resolveBranch(me, branchId);
        return rooms.findAll(resolvedBranchId, includeInactive);
    }
}
