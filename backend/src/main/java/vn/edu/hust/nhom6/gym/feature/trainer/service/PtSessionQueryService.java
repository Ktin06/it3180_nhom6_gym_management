package vn.edu.hust.nhom6.gym.feature.trainer.service;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import vn.edu.hust.nhom6.gym.common.exception.ForbiddenException;
import vn.edu.hust.nhom6.gym.common.exception.InvalidRequestException;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.common.time.VnTime;
import vn.edu.hust.nhom6.gym.feature.member.entity.Member;
import vn.edu.hust.nhom6.gym.feature.member.service.MemberService;
import vn.edu.hust.nhom6.gym.feature.staff.service.StaffService;
import vn.edu.hust.nhom6.gym.feature.trainer.dto.PtSessionListItemDto;
import vn.edu.hust.nhom6.gym.feature.trainer.dto.TrainerOptionDto;
import vn.edu.hust.nhom6.gym.feature.trainer.repository.PtSessionQueryRepository;

/**
 * Nghiệp vụ tra cứu phụ trợ giao diện F9 (S3-44a #347):
 * <ul>
 *   <li>Danh sách huấn luyện viên đang hoạt động theo chi nhánh (M-03, M-04).</li>
 *   <li>Buổi PT của hội viên đang đăng nhập theo khoảng ngày Việt Nam (M-03).</li>
 *   <li>Buổi PT của một hội viên cho lễ tân/quản lý trong cùng chi nhánh (M-06).</li>
 *   <li>Buổi PT quá hạn chưa xác nhận của chi nhánh cho quản lý chi nhánh (M-06, BR-F9.19).</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PtSessionQueryService {
    private final PtSessionQueryRepository queries;
    private final MemberService members;
    private final StaffService staffService;
    private final VnTime vnTime;

    /**
     * Danh sách huấn luyện viên đang hoạt động (mã, họ tên, chuyên môn):
     * <ul>
     *   <li>{@code MEMBER}: lọc theo {@code requestedBranchId} nếu truyền, mặc định chi nhánh gốc của hội viên.</li>
     *   <li>{@code BRANCH_MANAGER}: luôn trả huấn luyện viên chi nhánh mình, bỏ qua {@code requestedBranchId}.</li>
     *   <li>{@code SUPER_ADMIN}: lọc theo {@code requestedBranchId} nếu truyền, bỏ trống thì toàn chuỗi.</li>
     * </ul>
     */
    public List<TrainerOptionDto> listActiveTrainers(CurrentUser me, Long requestedBranchId) {
        Long branchId = switch (me.role()) {
            case MEMBER -> {
                Member member = members.requireByUserId(me.userId());
                yield requestedBranchId != null ? requestedBranchId : member.getHomeBranchId();
            }
            case BRANCH_MANAGER -> staffService.requireBranchId(me.userId());
            case SUPER_ADMIN -> requestedBranchId;
            default -> throw new ForbiddenException("Bạn không có quyền xem danh sách huấn luyện viên.");
        };
        return queries.findActiveTrainers(branchId);
    }

    /** Hội viên đang đăng nhập xem các buổi PT của chính mình; mã hội viên lấy từ token. */
    public List<PtSessionListItemDto> listMyPtSessions(CurrentUser me, LocalDate from, LocalDate to) {
        validateDateRange(from, to);
        Member member = members.requireByUserId(me.userId());
        return queries.findMemberPtSessions(member.getId(), null,
            from == null ? null : vnTime.dayStart(from),
            to == null ? null : vnTime.dayEnd(to));
    }

    /**
     * Lễ tân hoặc quản lý chi nhánh xem các buổi PT của một hội viên thuộc chi nhánh mình. Hội viên ngoài chi nhánh,
     * không tồn tại hoặc đã xóa mềm trả {@code 404} giống quy tắc F2 ({@link MemberService#requireInStaffScope}).
     */
    public List<PtSessionListItemDto> listMemberPtSessions(CurrentUser me, Long memberId,
            LocalDate from, LocalDate to) {
        validateDateRange(from, to);
        Long staffBranchId = staffService.requireBranchId(me.userId());
        Member member = members.requireInStaffScope(me, memberId);
        return queries.findMemberPtSessions(member.getId(), staffBranchId,
            from == null ? null : vnTime.dayStart(from),
            to == null ? null : vnTime.dayEnd(to));
    }

    /**
     * Quản lý chi nhánh xem các buổi PT {@code BOOKED} thuộc chi nhánh mình có ngày tập theo giờ Việt Nam đã qua 23:59
     * (tức {@code start_at < 00:00} hôm nay giờ Việt Nam, khớp ngưỡng quá hạn của {@link PtSessionCompletionService}).
     */
    public List<PtSessionListItemDto> listOverdueUnconfirmed(CurrentUser me) {
        Long branchId = staffService.requireBranchId(me.userId());
        OffsetDateTime todayStart = vnTime.dayStart(vnTime.today());
        return queries.findOverdueUnconfirmed(branchId, todayStart);
    }

    private static void validateDateRange(LocalDate from, LocalDate to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new InvalidRequestException("Ngày bắt đầu không được sau ngày kết thúc.");
        }
    }
}
