package vn.edu.hust.nhom6.gym.feature.report.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.feature.report.dto.ClassReportDto;
import vn.edu.hust.nhom6.gym.feature.report.dto.PackageReportDto;
import vn.edu.hust.nhom6.gym.feature.report.dto.RetentionReportDto;
import vn.edu.hust.nhom6.gym.feature.report.dto.TrainerReportDto;
import vn.edu.hust.nhom6.gym.feature.report.service.ReportService;

/**
 * Bốn API xem báo cáo nâng cao chỉ đọc của F16 (UC-F16.1–UC-F16.4).
 * Chỉ {@code BRANCH_MANAGER} và {@code SUPER_ADMIN} được gọi; lễ tân, huấn luyện viên, hội viên bị 403.
 */
@RestController
@Validated
@RequestMapping("/api/v1/reports")
@PreAuthorize("hasAnyRole('BRANCH_MANAGER', 'SUPER_ADMIN')")
@Tag(name = "F16 – Báo cáo nâng cao")
@RequiredArgsConstructor
public class ReportController {
    private final ReportService reports;

    @GetMapping("/packages")
    @Operation(summary = "Báo cáo doanh thu theo gói tập (UC-F16.1)",
        description = "Gộp dòng PACKAGE của hóa đơn PAID theo ngày thanh toán Việt Nam, kèm tổng theo 3 loại dòng "
            + "(gồm hóa đơn khách lẻ).")
    @ApiResponse(responseCode = "200", description = "Số liệu doanh thu theo gói và tổng thu kỳ")
    @ApiResponse(responseCode = "400", description = "Thiếu/sai định dạng from, to, branchId hoặc chủ chuỗi thiếu branchId")
    @ApiResponse(responseCode = "401", description = "Chưa xác thực hoặc JWT sai")
    @ApiResponse(responseCode = "403", description = "Không phải quản lý chi nhánh hoặc chủ chuỗi")
    @ApiResponse(responseCode = "404", description = "Chi nhánh không tồn tại")
    @ApiResponse(responseCode = "422", description = "Kỳ báo cáo không hợp lệ (from > to, to > hôm nay, quá 366 ngày)")
    public PackageReportDto packages(
            Authentication auth,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) @Positive(message = "ID chi nhánh phải lớn hơn 0.") Long branchId) {
        return reports.packages(CurrentUser.from(auth), branchId, from, to);
    }

    @GetMapping("/trainers")
    @Operation(summary = "Báo cáo hoạt động và hoa hồng huấn luyện viên (UC-F16.2)",
        description = "Đếm buổi PT theo trạng thái (theo ngày tập), cộng hoa hồng đã chốt, và số buổi lớp đã diễn ra.")
    @ApiResponse(responseCode = "200", description = "Danh sách hoạt động của huấn luyện viên trong kỳ")
    @ApiResponse(responseCode = "400", description = "Thiếu/sai định dạng from, to, branchId hoặc chủ chuỗi thiếu branchId")
    @ApiResponse(responseCode = "401", description = "Chưa xác thực hoặc JWT sai")
    @ApiResponse(responseCode = "403", description = "Không phải quản lý chi nhánh hoặc chủ chuỗi")
    @ApiResponse(responseCode = "404", description = "Chi nhánh không tồn tại")
    @ApiResponse(responseCode = "422", description = "Kỳ báo cáo không hợp lệ (from > to, to > hôm nay, quá 366 ngày)")
    public TrainerReportDto trainers(
            Authentication auth,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) @Positive(message = "ID chi nhánh phải lớn hơn 0.") Long branchId) {
        return reports.trainers(CurrentUser.from(auth), branchId, from, to);
    }

    @GetMapping("/classes")
    @Operation(summary = "Báo cáo mức lấp đầy và có mặt theo loại lớp (UC-F16.3)",
        description = "Gộp buổi lớp đã kết thúc theo loại lớp, tính tỷ lệ lấp đầy và tỷ lệ có mặt, đếm riêng buổi bị hủy.")
    @ApiResponse(responseCode = "200", description = "Danh sách số liệu theo loại lớp trong kỳ")
    @ApiResponse(responseCode = "400", description = "Thiếu/sai định dạng from, to, branchId hoặc chủ chuỗi thiếu branchId")
    @ApiResponse(responseCode = "401", description = "Chưa xác thực hoặc JWT sai")
    @ApiResponse(responseCode = "403", description = "Không phải quản lý chi nhánh hoặc chủ chuỗi")
    @ApiResponse(responseCode = "404", description = "Chi nhánh không tồn tại")
    @ApiResponse(responseCode = "422", description = "Kỳ báo cáo không hợp lệ (from > to, to > hôm nay, quá 366 ngày)")
    public ClassReportDto classes(
            Authentication auth,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) @Positive(message = "ID chi nhánh phải lớn hơn 0.") Long branchId) {
        return reports.classes(CurrentUser.from(auth), branchId, from, to);
    }

    @GetMapping("/retention")
    @Operation(summary = "Báo cáo tỷ lệ giữ chân / tỷ lệ gia hạn (UC-F16.4)",
        description = "Tỷ lệ gói hết hạn trong kỳ được gia hạn trong vòng 30 ngày, tách theo TIME, SESSION, PT và tổng.")
    @ApiResponse(responseCode = "200", description = "Số liệu tỷ lệ gia hạn theo loại gói")
    @ApiResponse(responseCode = "400", description = "Thiếu/sai định dạng from, to, branchId hoặc chủ chuỗi thiếu branchId")
    @ApiResponse(responseCode = "401", description = "Chưa xác thực hoặc JWT sai")
    @ApiResponse(responseCode = "403", description = "Không phải quản lý chi nhánh hoặc chủ chuỗi")
    @ApiResponse(responseCode = "404", description = "Chi nhánh không tồn tại")
    @ApiResponse(responseCode = "422", description = "Kỳ báo cáo không hợp lệ (from > to, to > hôm nay, quá 366 ngày)")
    public RetentionReportDto retention(
            Authentication auth,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) @Positive(message = "ID chi nhánh phải lớn hơn 0.") Long branchId) {
        return reports.retention(CurrentUser.from(auth), branchId, from, to);
    }
}
