package vn.edu.hust.nhom6.gym.feature.auditlog.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import tools.jackson.databind.json.JsonMapper;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.common.time.VnTime;
import vn.edu.hust.nhom6.gym.feature.auditlog.repository.AuditLogRepository;

/**
 * Dịch vụ ghi nhật ký hoạt động chung vào bảng {@code audit_logs} (S9, nền cho F17).
 *
 * <p>Mọi lệnh ghi chạy <b>trong cùng giao dịch</b> ({@link Propagation#REQUIRED}) với thao tác nghiệp vụ chính:
 * nếu thao tác chính lỗi và rollback thì dòng nhật ký cũng bị hủy theo, tránh sinh nhật ký cho thay đổi không xảy ra.
 *
 * <p>Quy tắc cột {@code branch_id}: <b>bắt buộc điền</b> khi dữ liệu bị thay đổi thuộc một chi nhánh, vì quản lý
 * chi nhánh chỉ xem được nhật ký có {@code branch_id} của chi nhánh mình; chỉ để {@code null} khi dữ liệu mang
 * phạm vi toàn chuỗi.
 *
 * <h3>Ví dụ 1: Ghi nhật ký trong thao tác của người dùng (F11 thanh lý máy chạy)</h3>
 * <pre>{@code
 * @Transactional
 * public void retireEquipment(CurrentUser actor, Long equipmentId) {
 *     Equipment eq = ...;
 *     String oldStatus = eq.getStatus().name();
 *     eq.retire();
 *     equipmentRepository.save(eq);
 *
 *     auditLogService.record(
 *         actor,
 *         eq.getBranchId(),
 *         "RETIRE",
 *         "equipment",
 *         eq.getId(),
 *         Map.of("status", oldStatus),
 *         Map.of("status", "RETIRED")
 *     );
 * }
 * }</pre>
 *
 * <h3>Ví dụ 2: Ghi nhật ký từ tác vụ nền (ví dụ job 00:00, không có người đăng nhập và IP)</h3>
 * <pre>{@code
 * @Transactional
 * public void expireMembership(Membership membership) {
 *     membership.markExpired();
 *     membershipRepository.save(membership);
 *
 *     auditLogService.recordSystem(
 *         membership.getBranchId(),
 *         "EXPIRE",
 *         "memberships",
 *         membership.getId(),
 *         Map.of("status", "ACTIVE"),
 *         Map.of("status", "EXPIRED")
 *     );
 * }
 * }</pre>
 */
@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.REQUIRED)
public class AuditLogService {

    static final int MAX_ACTION_LENGTH = 50;
    static final int MAX_ENTITY_LENGTH = 50;
    static final int MAX_IP_LENGTH = 45;

    private final AuditLogRepository repository;
    private final JsonMapper jsonMapper;
    private final VnTime time;

    /**
     * Ghi một dòng nhật ký cho thao tác của người dùng đang đăng nhập.
     *
     * <p>Địa chỉ IP được tự động đọc từ request HTTP hiện tại (ưu tiên IP đầu tiên trong {@code X-Forwarded-For}
     * theo ADR 0008, sau đó tới {@link HttpServletRequest#getRemoteAddr()}); nếu không có ngữ cảnh HTTP thì để
     * {@code null}.
     *
     * @param actor người thực hiện (có thể {@code null} nếu hệ thống gọi)
     * @param branchId mã chi nhánh của dữ liệu bị thay đổi; bắt buộc điền khi dữ liệu thuộc một chi nhánh
     * @param action hành động, tối đa 50 ký tự (ví dụ {@code CREATE}, {@code UPDATE}, {@code RETIRE}, {@code APPROVE})
     * @param entity tên bảng bị tác động, tối đa 50 ký tự (ví dụ {@code equipment}, {@code payrolls})
     * @param entityId mã dòng bị thay đổi (có thể {@code null})
     * @param oldValue giá trị trước khi thay đổi, sẽ chuyển thành {@code jsonb} (có thể {@code null})
     * @param newValue giá trị sau khi thay đổi, sẽ chuyển thành {@code jsonb} (có thể {@code null})
     */
    public void record(CurrentUser actor, Long branchId, String action, String entity, Long entityId,
            Object oldValue, Object newValue) {
        Long userId = actor == null ? null : actor.userId();
        insert(userId, branchId, action, entity, entityId, oldValue, newValue, resolveCurrentRequestIp());
    }

    /**
     * Ghi một dòng nhật ký từ tác vụ nền (scheduled job): {@code user_id} và {@code ip} luôn để {@code null}.
     *
     * @param branchId mã chi nhánh của dữ liệu bị thay đổi; bắt buộc điền khi dữ liệu thuộc một chi nhánh
     * @param action hành động, tối đa 50 ký tự (ví dụ {@code EXPIRE}, {@code AUTO_CANCEL})
     * @param entity tên bảng bị tác động, tối đa 50 ký tự (ví dụ {@code memberships})
     * @param entityId mã dòng bị thay đổi (có thể {@code null})
     * @param oldValue giá trị trước khi thay đổi, sẽ chuyển thành {@code jsonb} (có thể {@code null})
     * @param newValue giá trị sau khi thay đổi, sẽ chuyển thành {@code jsonb} (có thể {@code null})
     */
    public void recordSystem(Long branchId, String action, String entity, Long entityId,
            Object oldValue, Object newValue) {
        insert(null, branchId, action, entity, entityId, oldValue, newValue, null);
    }

    /**
     * Ghi một dòng nhật ký với {@code user_id} và {@code ip} truyền tường minh.
     *
     * @param userId mã tài khoản thực hiện ({@code null} nếu tác vụ nền)
     * @param branchId mã chi nhánh của dữ liệu bị thay đổi; bắt buộc điền khi dữ liệu thuộc một chi nhánh
     * @param action hành động, tối đa 50 ký tự
     * @param entity tên bảng bị tác động, tối đa 50 ký tự
     * @param entityId mã dòng bị thay đổi (có thể {@code null})
     * @param oldValue giá trị trước khi thay đổi, sẽ chuyển thành {@code jsonb} (có thể {@code null})
     * @param newValue giá trị sau khi thay đổi, sẽ chuyển thành {@code jsonb} (có thể {@code null})
     * @param ip địa chỉ IP của request ({@code null} nếu tác vụ nền)
     */
    public void record(Long userId, Long branchId, String action, String entity, Long entityId,
            Object oldValue, Object newValue, String ip) {
        insert(userId, branchId, action, entity, entityId, oldValue, newValue, normalizeIp(ip));
    }

    private void insert(Long userId, Long branchId, String action, String entity, Long entityId,
            Object oldValue, Object newValue, String ip) {
        String normalizedAction = requireBoundedText(action, "action", MAX_ACTION_LENGTH);
        String normalizedEntity = requireBoundedText(entity, "entity", MAX_ENTITY_LENGTH);
        String oldJson = toJson(oldValue);
        String newJson = toJson(newValue);

        repository.insert(userId, branchId, normalizedAction, normalizedEntity, entityId,
            oldJson, newJson, ip, time.now());
    }

    private String toJson(Object value) {
        if (value == null) {
            return null;
        }
        return jsonMapper.writeValueAsString(value);
    }

    private static String requireBoundedText(String raw, String field, int maxLength) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Trường " + field + " không được để trống.");
        }
        String trimmed = raw.trim();
        if (trimmed.length() > maxLength) {
            throw new IllegalArgumentException(
                "Trường " + field + " không được vượt quá " + maxLength + " ký tự.");
        }
        return trimmed;
    }

    private static String resolveCurrentRequestIp() {
        RequestAttributes attrs = RequestContextHolder.getRequestAttributes();
        if (!(attrs instanceof ServletRequestAttributes servletAttrs)) {
            return null;
        }
        HttpServletRequest request = servletAttrs.getRequest();
        if (request == null) {
            return null;
        }
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            int comma = forwarded.indexOf(',');
            String first = comma >= 0 ? forwarded.substring(0, comma) : forwarded;
            String normalized = normalizeIp(first);
            if (normalized != null) {
                return normalized;
            }
        }
        return normalizeIp(request.getRemoteAddr());
    }

    private static String normalizeIp(String ip) {
        if (ip == null) {
            return null;
        }
        String trimmed = ip.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        return trimmed.length() > MAX_IP_LENGTH ? trimmed.substring(0, MAX_IP_LENGTH) : trimmed;
    }
}
