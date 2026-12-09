package vn.edu.hust.nhom6.gym.feature.facility.service;

import java.time.LocalDate;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import vn.edu.hust.nhom6.gym.common.dto.PageResponse;
import vn.edu.hust.nhom6.gym.common.exception.BusinessRuleException;
import vn.edu.hust.nhom6.gym.common.exception.ConflictException;
import vn.edu.hust.nhom6.gym.common.exception.InvalidRequestException;
import vn.edu.hust.nhom6.gym.common.exception.NotFoundException;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.common.time.VnTime;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.facility.dto.BreakdownRequest;
import vn.edu.hust.nhom6.gym.feature.facility.dto.CompleteRequest;
import vn.edu.hust.nhom6.gym.feature.facility.dto.MaintenanceLogDto;
import vn.edu.hust.nhom6.gym.feature.facility.dto.PlanMaintenanceRequest;
import vn.edu.hust.nhom6.gym.feature.facility.dto.ScheduleRequest;
import vn.edu.hust.nhom6.gym.feature.facility.entity.Equipment;
import vn.edu.hust.nhom6.gym.feature.facility.entity.EquipmentStatus;
import vn.edu.hust.nhom6.gym.feature.facility.entity.MaintenanceLog;
import vn.edu.hust.nhom6.gym.feature.facility.entity.MaintenanceStatus;
import vn.edu.hust.nhom6.gym.feature.facility.repository.EquipmentQueryRepository;
import vn.edu.hust.nhom6.gym.feature.facility.repository.EquipmentRepository;
import vn.edu.hust.nhom6.gym.feature.facility.repository.MaintenanceLogRepository;

/**
 * Nghiệp vụ báo hỏng, lập lịch, cập nhật và tra cứu phiếu bảo trì (F11 T027, T031, T034, T036; UC-F11.3 đến UC-F11.5).
 *
 * <p>Mọi thao tác ghi khóa dòng {@code equipment} ({@code PESSIMISTIC_WRITE}, research R2) trước khi đọc hoặc đổi phiếu
 * bảo trì để đảm bảo NF6 (BR-F11-11). Chi phí chỉ trả cho {@code BRANCH_MANAGER} và {@code SUPER_ADMIN} (BR-F11-15).
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MaintenanceService {
    static final String LOG_NOT_FOUND = "Phiếu bảo trì không tồn tại trên hệ thống.";
    static final String ALREADY_REPORTED = "Thiết bị đã được báo hỏng và đang chờ xử lý.";
    static final String ALREADY_HAS_OPEN_LOG = "Thiết bị đang có phiếu bảo trì chưa hoàn tất.";
    static final String INVALID_SCHEDULE_DATE = "Ngày hẹn bảo trì phải từ hôm nay trở đi.";
    static final String INVALID_COMPLETED_DATE = "Ngày hoàn tất phải từ ngày báo hỏng đến hôm nay.";
    static final String INVALID_FALSE_ALARM_COST = "Phiếu báo nhầm phải có chi phí bằng 0.";
    static final String INVALID_DATE_RANGE = "Ngày bắt đầu không được sau ngày kết thúc.";

    private final EquipmentRepository equipmentRepo;
    private final MaintenanceLogRepository logRepo;
    private final EquipmentQueryRepository query;
    private final FacilityScope scope;
    private final VnTime vnTime;

    /** Kết quả báo hỏng: {@code created = true} (201) khi tạo phiếu mới; {@code false} (200) khi gộp phiếu hẹn (A1). */
    public record BreakdownResult(MaintenanceLogDto log, boolean created) { }

    /**
     * Nhân viên báo hỏng thiết bị (UC-F11.3, BR-F11-05, BR-F11-07, BR-F11-11).
     * Máy đang {@code GOOD} có phiếu {@code SCHEDULED} hẹn trước thì gộp vào phiếu hẹn (UC-F11.3 A1) và trả {@code 200}.
     */
    @Transactional
    public BreakdownResult reportBreakdown(CurrentUser me, Long equipmentId, BreakdownRequest request) {
        Equipment eq = loadLockedEquipmentInScope(me, equipmentId);
        if (eq.isRetired()) {
            throw new BusinessRuleException(EquipmentService.ALREADY_RETIRED);
        }
        if (eq.getStatus() == EquipmentStatus.BROKEN || eq.getStatus() == EquipmentStatus.MAINTENANCE) {
            throw new ConflictException(ALREADY_REPORTED);
        }
        String description = request.issue().trim();
        Optional<MaintenanceLog> openOpt = logRepo.findOpenByEquipmentId(eq.getId());
        if (openOpt.isPresent()) {
            MaintenanceLog open = openOpt.get();
            if (open.getStatus() != MaintenanceStatus.SCHEDULED) {
                throw new ConflictException(ALREADY_REPORTED);
            }
            String reporterName = query.findReporterName(me.userId());
            open.appendBreakdown(vnTime.today(), reporterName, description);
            eq.markBroken();
            logRepo.saveAndFlush(open);
            equipmentRepo.saveAndFlush(eq);
            return new BreakdownResult(loadLogDto(open.getId(), me), false);
        }

        MaintenanceLog created = logRepo.saveAndFlush(MaintenanceLog.report(eq.getId(), me.userId(), description));
        eq.markBroken();
        equipmentRepo.saveAndFlush(eq);
        return new BreakdownResult(loadLogDto(created.getId(), me), true);
    }

    /** Quản lý tạo lịch bảo trì cho thiết bị chưa thanh lý và chưa có phiếu mở (UC-F11.4 A2, BR-F11-14). */
    @Transactional
    public MaintenanceLogDto plan(CurrentUser me, Long equipmentId, PlanMaintenanceRequest request) {
        Equipment eq = loadLockedEquipmentInScope(me, equipmentId);
        if (eq.isRetired()) {
            throw new BusinessRuleException(EquipmentService.ALREADY_RETIRED);
        }
        validateScheduleDate(request.scheduledDate());
        if (logRepo.findOpenByEquipmentId(eq.getId()).isPresent()) {
            throw new ConflictException(ALREADY_HAS_OPEN_LOG);
        }
        MaintenanceLog saved = logRepo.saveAndFlush(
            MaintenanceLog.plan(eq.getId(), me.userId(), request.issue().trim(), request.scheduledDate()));
        return loadLogDto(saved.getId(), me);
    }

    /** Quản lý hẹn ngày hoặc dời ngày hẹn cho phiếu đang {@code REPORTED}/{@code SCHEDULED} (UC-F11.4, BR-F11-08). */
    @Transactional
    public MaintenanceLogDto schedule(CurrentUser me, Long logId, ScheduleRequest request) {
        LockedLog ctx = lockEquipmentAndLoadLog(me, logId);
        validateScheduleDate(request.scheduledDate());
        ctx.log().schedule(request.scheduledDate());
        logRepo.saveAndFlush(ctx.log());
        return loadLogDto(ctx.log().getId(), me);
    }

    /** Quản lý bắt đầu sửa: phiếu {@code IN_PROGRESS}, thiết bị {@code MAINTENANCE} (UC-F11.4, BR-F11-05, BR-F11-08). */
    @Transactional
    public MaintenanceLogDto start(CurrentUser me, Long logId) {
        LockedLog ctx = lockEquipmentAndLoadLog(me, logId);
        ctx.log().start();
        ctx.equipment().markMaintenance();
        logRepo.saveAndFlush(ctx.log());
        equipmentRepo.saveAndFlush(ctx.equipment());
        return loadLogDto(ctx.log().getId(), me);
    }

    /**
     * Quản lý hoàn tất phiếu bảo trì: phiếu {@code DONE}, thiết bị {@code GOOD} (UC-F11.4, BR-F11-05, BR-F11-09).
     * Ngày báo hỏng tính theo giờ Việt Nam từ {@code created_at} (research R8).
     */
    @Transactional
    public MaintenanceLogDto complete(CurrentUser me, Long logId, CompleteRequest request) {
        LockedLog ctx = lockEquipmentAndLoadLog(me, logId);
        if (ctx.log().getStatus() == MaintenanceStatus.DONE) {
            throw new ConflictException(MaintenanceLog.INVALID_TRANSITION_MESSAGE);
        }
        LocalDate reportedDate = vnTime.toVnDate(ctx.log().getCreatedAt());
        LocalDate today = vnTime.today();
        if (request.completedDate().isBefore(reportedDate) || request.completedDate().isAfter(today)) {
            throw new BusinessRuleException(INVALID_COMPLETED_DATE);
        }
        boolean falseAlarm = request.isFalseAlarm();
        Integer cost = request.cost();
        if (falseAlarm) {
            if (cost != null && cost != 0) {
                throw new BusinessRuleException(INVALID_FALSE_ALARM_COST);
            }
            cost = 0;
        }
        ctx.log().complete(request.completedDate(), cost, falseAlarm);
        ctx.equipment().markGood();
        logRepo.saveAndFlush(ctx.log());
        equipmentRepo.saveAndFlush(ctx.equipment());
        return loadLogDto(ctx.log().getId(), me);
    }

    /** Lịch sử bảo trì của một thiết bị, mới nhất trước (UC-F11.5, BR-F11-10, BR-F11-15). */
    public PageResponse<MaintenanceLogDto> history(CurrentUser me, Long equipmentId, int page, int size) {
        Equipment eq = equipmentRepo.findById(equipmentId)
            .orElseThrow(() -> new NotFoundException(EquipmentService.EQUIPMENT_NOT_FOUND));
        requireInScope(me, eq.getBranchId(), EquipmentService.EQUIPMENT_NOT_FOUND);
        return query.history(equipmentId, page, size, canViewCost(me));
    }

    /** Lịch bảo trì của chi nhánh (UC-F11.5, BR-F11-10, BR-F11-15). */
    public PageResponse<MaintenanceLogDto> scheduleList(CurrentUser me, Long branchId, MaintenanceStatus status,
            LocalDate from, LocalDate to, int page, int size) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new InvalidRequestException(INVALID_DATE_RANGE);
        }
        Long effectiveBranchId = scope.resolveBranch(me, branchId);
        return query.schedule(effectiveBranchId, status, from, to, page, size, canViewCost(me));
    }

    private record LockedLog(Equipment equipment, MaintenanceLog log) { }

    /**
     * Lấy {@code equipment_id} bằng truy vấn thuần rồi khóa dòng {@code equipment} trước khi nạp entity
     * {@code MaintenanceLog}, tránh Hibernate L1 cache đọc dữ liệu cũ khi hai quản lý cập nhật đồng thời (R2, NF6).
     */
    private LockedLog lockEquipmentAndLoadLog(CurrentUser me, Long logId) {
        Long equipmentId = query.findEquipmentIdOfLog(logId)
            .orElseThrow(() -> new NotFoundException(LOG_NOT_FOUND));
        Equipment eq = equipmentRepo.findLockedById(equipmentId)
            .orElseThrow(() -> new NotFoundException(LOG_NOT_FOUND));
        requireInScope(me, eq.getBranchId(), LOG_NOT_FOUND);
        MaintenanceLog log = logRepo.findById(logId)
            .orElseThrow(() -> new NotFoundException(LOG_NOT_FOUND));
        return new LockedLog(eq, log);
    }

    private Equipment loadLockedEquipmentInScope(CurrentUser me, Long equipmentId) {
        Equipment eq = equipmentRepo.findLockedById(equipmentId)
            .orElseThrow(() -> new NotFoundException(EquipmentService.EQUIPMENT_NOT_FOUND));
        requireInScope(me, eq.getBranchId(), EquipmentService.EQUIPMENT_NOT_FOUND);
        return eq;
    }

    private void requireInScope(CurrentUser me, Long branchId, String notFoundMessage) {
        try {
            scope.requireInScope(me, branchId);
        } catch (NotFoundException ex) {
            throw new NotFoundException(notFoundMessage);
        }
    }

    private void validateScheduleDate(LocalDate scheduledDate) {
        if (scheduledDate.isBefore(vnTime.today())) {
            throw new BusinessRuleException(INVALID_SCHEDULE_DATE);
        }
    }

    private MaintenanceLogDto loadLogDto(Long logId, CurrentUser me) {
        return query.findMaintenanceLogDto(logId, canViewCost(me)).orElseThrow();
    }

    private static boolean canViewCost(CurrentUser me) {
        return me.role() == UserRole.SUPER_ADMIN || me.role() == UserRole.BRANCH_MANAGER;
    }
}
