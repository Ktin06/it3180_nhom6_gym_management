package vn.edu.hust.nhom6.gym.feature.member.controller;

import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import java.net.URI;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import vn.edu.hust.nhom6.gym.common.dto.PageResponse;
import vn.edu.hust.nhom6.gym.feature.member.dto.*;
import vn.edu.hust.nhom6.gym.feature.member.entity.MemberStatus;
import vn.edu.hust.nhom6.gym.feature.member.service.*;

@RestController
@RequestMapping("/api/v1/members")
@Tag(name = "F2 – Hồ sơ hội viên")
@RequiredArgsConstructor
public class MemberController {
    private final MemberService members;
    private final MemberAvatarService avatars;
    private final MemberAccountService memberAccounts;

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','BRANCH_MANAGER','RECEPTIONIST')")
    @Operation(summary = "Tạo hồ sơ hội viên tại quầy, chưa có ảnh đại diện")
    public ResponseEntity<MemberDetailResponse> create(Authentication auth, @Valid @RequestBody CreateMemberRequest request) {
        var result = members.create(CurrentUser.from(auth), request);
        return ResponseEntity.created(URI.create("/api/v1/members/" + result.id())).body(result);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','BRANCH_MANAGER','RECEPTIONIST')")
    @Operation(summary = "Tìm hội viên theo mã, điện thoại hoặc tiền tố họ tên trong phạm vi chi nhánh",
        description = "Mã HV + 6 chữ số không phân biệt hoa/thường; điện thoại đầy đủ hoặc tiền tố đầu 0 (ví dụ 0912). "
            + "Dãy số không khớp (ngắn như 5678, 84912 hoặc dài nhưng không phải số điện thoại hợp lệ) thì trả trang rỗng. "
            + "Số đầy đủ hỗ trợ chuẩn hóa +84; page từ 0; size từ 1 đến 100, mặc định 20; "
            + "sắp xếp id giảm dần. Loại hồ sơ đã xóa mềm. "
            + "Chủ chuỗi có thể lọc theo branchId (bỏ trống = mọi chi nhánh, chi nhánh không tồn tại trả 404); "
            + "nhân viên gửi branchId bị bỏ qua.")
    public PageResponse<MemberSummaryResponse> search(Authentication auth,
            @RequestParam(required = false) String keyword, @RequestParam(required = false) MemberStatus status,
            @RequestParam(required = false) @Positive(message = "ID chi nhánh phải lớn hơn 0.") Long branchId,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "Trang phải từ 0") int page,
            @RequestParam(defaultValue = "20") @Min(value = 1, message = "Kích thước trang từ 1 đến 100")
            @Max(value = 100, message = "Kích thước trang từ 1 đến 100") int size) {
        return members.search(CurrentUser.from(auth), keyword, status, branchId, page, size);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','BRANCH_MANAGER','RECEPTIONIST','TRAINER','MEMBER')")
    @Operation(summary = "Xem hồ sơ hội viên; ngoài phạm vi trả 404, TRAINER chỉ xem học viên mình dạy (cùng CN không dạy 403, khác CN 404)")
    public MemberDetailResponse detail(Authentication auth,
            @PathVariable @Positive(message = "ID hội viên phải lớn hơn 0") Long id) {
        return members.detail(CurrentUser.from(auth), id);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','BRANCH_MANAGER','RECEPTIONIST')")
    @Operation(summary = "Cập nhật đầy đủ thông tin được phép và trạng thái hội viên")
    public MemberDetailResponse update(Authentication auth,
            @PathVariable @Positive(message = "ID hội viên phải lớn hơn 0") Long id,
            @Valid @RequestBody UpdateMemberRequest request) {
        return members.update(CurrentUser.from(auth), id, request);
    }

    @GetMapping(value = "/{id}/avatar", produces = MediaType.IMAGE_JPEG_VALUE)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','BRANCH_MANAGER','RECEPTIONIST','TRAINER','MEMBER')")
    @Operation(summary = "Xem ảnh đại diện hội viên (image/jpeg); cho phép lễ tân/quản lý chi nhánh khác xem khi hội viên có gói toàn chuỗi (BR-F18-07) và huấn luyện viên xem ảnh học viên mình dạy, chưa có ảnh trả 404")
    public ResponseEntity<byte[]> getAvatar(Authentication auth,
            @PathVariable @Positive(message = "ID hội viên phải lớn hơn 0") Long id) {
        byte[] content = avatars.getAvatar(CurrentUser.from(auth), id);
        return ResponseEntity.ok().contentType(MediaType.IMAGE_JPEG).body(content);
    }

    @PutMapping(value = "/{id}/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','BRANCH_MANAGER','RECEPTIONIST')")
    @Operation(summary = "Tải lên hoặc ghi đè ảnh đại diện hội viên (JPEG/PNG tối đa 5 MB, thu nhỏ tối đa 256 px)")
    public ResponseEntity<Void> uploadAvatar(Authentication auth,
            @PathVariable @Positive(message = "ID hội viên phải lớn hơn 0") Long id,
            @RequestParam("file") MultipartFile file) {
        avatars.uploadAvatar(CurrentUser.from(auth), id, file);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{id}/account")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','BRANCH_MANAGER','RECEPTIONIST')")
    @Operation(summary = "Tạo tài khoản đăng nhập cho hồ sơ hội viên có sẵn và gửi email đặt mật khẩu")
    public CreateMemberAccountResponse createAccount(Authentication auth,
            @PathVariable @Positive(message = "ID hội viên phải lớn hơn 0") Long id,
            @Valid @RequestBody CreateMemberAccountRequest request) {
        return memberAccounts.createAccount(CurrentUser.from(auth), id, request);
    }
    // --- Chỉ số cơ thể (UC-F2.5, S2-20.1). Thêm ở cuối file, không sửa endpoint có sẵn. ---

    private final BodyMetricService bodyMetrics;

    @GetMapping("/{id}/body-metrics")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','BRANCH_MANAGER','RECEPTIONIST','TRAINER','MEMBER')")
    @Operation(summary = "Xem lịch sử chỉ số cơ thể, mới nhất trước",
        description = "Cùng phạm vi với xem hồ sơ: nhân viên trong chi nhánh, chủ chuỗi mọi chi nhánh, hội viên chỉ của "
            + "mình (người khác 404). PT chỉ xem học viên mình dạy (không dạy, cùng chi nhánh 403).")
    public java.util.List<BodyMetricDto> bodyMetricHistory(Authentication auth,
            @PathVariable @Positive(message = "ID hội viên phải lớn hơn 0") Long id) {
        return bodyMetrics.history(CurrentUser.from(auth), id);
    }

    @PostMapping("/{id}/body-metrics")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','BRANCH_MANAGER','RECEPTIONIST','TRAINER')")
    @Operation(summary = "Ghi một lần đo chỉ số cơ thể; người ghi lấy từ token",
        description = "Phải có ít nhất một chỉ số; ngày đo không sau hôm nay (giờ Việt Nam). PT chỉ ghi cho học viên "
            + "mình dạy; nhân viên chỉ trong chi nhánh của mình.")
    public ResponseEntity<BodyMetricDto> recordBodyMetric(Authentication auth,
            @PathVariable @Positive(message = "ID hội viên phải lớn hơn 0") Long id,
            @Valid @RequestBody BodyMetricRequest request) {
        // Không gửi Location: chưa có API xem một lần đo theo id.
        return ResponseEntity.status(org.springframework.http.HttpStatus.CREATED)
            .body(bodyMetrics.record(CurrentUser.from(auth), id, request));
    }
}
