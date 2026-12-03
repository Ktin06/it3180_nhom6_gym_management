package vn.edu.hust.nhom6.gym.feature.trainer.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.feature.trainer.dto.PtSessionListItemDto;
import vn.edu.hust.nhom6.gym.feature.trainer.dto.TrainerOptionDto;
import vn.edu.hust.nhom6.gym.feature.trainer.service.PtSessionQueryService;

/**
 * Các API tra cứu phụ trợ giao diện F9 (S3-44a #347): danh sách huấn luyện viên đang hoạt động, buổi PT của hội viên
 * và danh sách buổi PT quá hạn chưa xác nhận của chi nhánh.
 */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "F9 – Buổi PT")
@RequiredArgsConstructor
public class PtSessionQueryController {
    private final PtSessionQueryService queries;

    @GetMapping("/trainers")
    @PreAuthorize("hasAnyRole('MEMBER','BRANCH_MANAGER','SUPER_ADMIN')")
    @Operation(summary = "Danh sách huấn luyện viên đang hoạt động (mã, họ tên, chuyên môn; M-03, M-04)",
        description = "MEMBER mặc định theo chi nhánh gốc và có thể truyền branchId; BRANCH_MANAGER luôn lấy theo chi "
            + "nhánh mình (bỏ qua branchId gửi lên); SUPER_ADMIN lọc theo branchId hoặc toàn chuỗi nếu bỏ trống.")
    @ApiResponse(responseCode = "200", description = "Danh sách huấn luyện viên đang hoạt động")
    @ApiResponse(responseCode = "400", description = "branchId không phải số nguyên dương")
    @ApiResponse(responseCode = "401", description = "Chưa đăng nhập")
    @ApiResponse(responseCode = "403", description = "Vai trò không được phép")
    public List<TrainerOptionDto> listTrainers(Authentication auth,
            @RequestParam(required = false) @Positive(message = "Mã chi nhánh phải lớn hơn 0.") Long branchId) {
        return queries.listActiveTrainers(CurrentUser.from(auth), branchId);
    }

    @GetMapping("/members/me/pt-sessions")
    @PreAuthorize("hasRole('MEMBER')")
    @Operation(summary = "Hội viên xem danh sách buổi PT của chính mình (M-03)",
        description = "Mã hội viên lấy từ token. from và to là ngày Việt Nam (YYYY-MM-DD), tính cả hai đầu; bỏ trống "
            + "trả toàn bộ buổi PT của hội viên, mới nhất trước.")
    @ApiResponse(responseCode = "200", description = "Danh sách buổi PT của hội viên")
    @ApiResponse(responseCode = "400", description = "from sau to hoặc sai định dạng ngày")
    @ApiResponse(responseCode = "401", description = "Chưa đăng nhập")
    @ApiResponse(responseCode = "403", description = "Không phải hội viên hoặc tài khoản chưa gắn hồ sơ")
    public List<PtSessionListItemDto> myPtSessions(Authentication auth,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return queries.listMyPtSessions(CurrentUser.from(auth), from, to);
    }

    @GetMapping("/members/{id}/pt-sessions")
    @PreAuthorize("hasAnyRole('RECEPTIONIST','BRANCH_MANAGER')")
    @Operation(summary = "Nhân viên xem danh sách buổi PT của một hội viên trong chi nhánh (M-06)",
        description = "Kiểm tra hội viên thuộc chi nhánh của nhân viên; ngoài chi nhánh hoặc không tồn tại trả 404.")
    @ApiResponse(responseCode = "200", description = "Danh sách buổi PT của hội viên tại chi nhánh nhân viên")
    @ApiResponse(responseCode = "400", description = "Mã hội viên không hợp lệ, from sau to hoặc sai định dạng ngày")
    @ApiResponse(responseCode = "401", description = "Chưa đăng nhập")
    @ApiResponse(responseCode = "403", description = "Không phải lễ tân hoặc quản lý chi nhánh")
    @ApiResponse(responseCode = "404", description = "Hội viên không tồn tại, đã xóa mềm hoặc ngoài chi nhánh")
    public List<PtSessionListItemDto> memberPtSessions(Authentication auth,
            @PathVariable @Positive(message = "ID hội viên phải lớn hơn 0.") Long id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return queries.listMemberPtSessions(CurrentUser.from(auth), id, from, to);
    }

    @GetMapping("/pt-sessions/overdue")
    @PreAuthorize("hasRole('BRANCH_MANAGER')")
    @Operation(summary = "Quản lý chi nhánh xem buổi PT quá hạn chưa xác nhận của chi nhánh (M-06, BR-F9.19)",
        description = "Các buổi BOOKED thuộc chi nhánh quản lý có ngày tập giờ Việt Nam đã qua 23:59 (start_at < 00:00 "
            + "hôm nay giờ Việt Nam), sắp cũ nhất trước.")
    @ApiResponse(responseCode = "200", description = "Danh sách buổi PT quá hạn chưa xác nhận")
    @ApiResponse(responseCode = "401", description = "Chưa đăng nhập")
    @ApiResponse(responseCode = "403", description = "Không phải quản lý chi nhánh")
    public List<PtSessionListItemDto> overduePtSessions(Authentication auth) {
        return queries.listOverdueUnconfirmed(CurrentUser.from(auth));
    }
}
