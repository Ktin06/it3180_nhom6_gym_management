package vn.edu.hust.nhom6.gym.feature.auditlog.service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import tools.jackson.databind.json.JsonMapper;
import vn.edu.hust.nhom6.gym.common.exception.UnauthorizedException;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.common.time.VnTime;
import vn.edu.hust.nhom6.gym.feature.auditlog.repository.AuditLogRepository;

/**
 * Dịch vụ ghi nhật ký hoạt động chung vào bảng {@code audit_logs} (S9, nền cho F17).
 *
 * <p>Các quy tắc cốt lõi:
 * <ul>
 *   <li><b>Bắt buộc trong giao dịch</b> ({@link Propagation#MANDATORY}): gọi ngoài giao dịch sẽ ném
 *       {@link org.springframework.transaction.IllegalTransactionStateException}. Khi thao tác chính lỗi và rollback,
 *       dòng nhật ký cũng bị hủy theo.</li>
 *   <li><b>Tự lấy người thao tác và IP</b>: {@code user_id} đọc từ {@link SecurityContextHolder} qua
 *       {@link CurrentUser#from(Authentication)} (rỗng nếu tác vụ nền / chưa đăng nhập); {@code ip} lấy phần tử đầu
 *       của header {@code X-Forwarded-For} (ADR 0008), không có thì dùng {@link HttpServletRequest#getRemoteAddr()}
 *       (rỗng nếu không có request), cắt tối đa 45 ký tự.</li>
 *   <li><b>Tự lọc khóa nhạy cảm</b> (đệ quy, không phân biệt hoa thường): {@code password}, {@code passwordHash},
 *       {@code token}, {@code refreshToken}, {@code resetToken}. {@code Map} rỗng sau khi lọc sẽ lưu {@code null}.</li>
 *   <li><b>Không đổi gì thì không ghi</b>: nếu {@code oldValue} và {@code newValue} đều khác {@code null} và bằng nhau
 *       ({@code equals}) thì bỏ qua, không thêm dòng.</li>
 *   <li><b>Ghi và flush ngay</b>: dòng nhật ký có thể đọc được ngay qua JDBC trong cùng giao dịch.</li>
 *   <li><b>Quy tắc {@code branch_id}</b>: <b>bắt buộc điền</b> khi dữ liệu bị thay đổi thuộc một chi nhánh, vì quản lý
 *       chi nhánh chỉ xem được nhật ký có {@code branch_id} của chi nhánh mình; chỉ để {@code null} khi dữ liệu mang
 *       phạm vi toàn chuỗi.</li>
 * </ul>
 *
 * <h3>Ví dụ 1: Ghi nhật ký trong thao tác người dùng (F11 thanh lý máy chạy)</h3>
 * <pre>{@code
 * @Transactional
 * public void retireEquipment(CurrentUser actor, Long equipmentId) {
 *     Equipment eq = ...;
 *     String oldStatus = eq.getStatus().name();
 *     eq.retire();
 *     equipmentRepository.save(eq);
 *
 *     auditLogService.record(
 *         "RETIRE",
 *         "equipment",
 *         eq.getId(),
 *         eq.getBranchId(),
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
 *     auditLogService.record(
 *         AuditLogService.UPDATE,
 *         "memberships",
 *         membership.getId(),
 *         membership.getBranchId(),
 *         Map.of("status", "ACTIVE"),
 *         Map.of("status", "EXPIRED")
 *     );
 * }
 * }</pre>
 */
@Service
@RequiredArgsConstructor
public class AuditLogService {

    public static final String CREATE = "CREATE";
    public static final String UPDATE = "UPDATE";
    public static final String DELETE = "DELETE";
    public static final String DEACTIVATE = "DEACTIVATE";
    public static final String CANCEL = "CANCEL";

    static final int MAX_ACTION_LENGTH = 50;
    static final int MAX_ENTITY_LENGTH = 50;
    static final int MAX_IP_LENGTH = 45;

    private static final Set<String> SENSITIVE_KEYS = Set.of(
        "password",
        "passwordhash",
        "token",
        "refreshtoken",
        "resettoken"
    );

    private final AuditLogRepository repository;
    private final JsonMapper jsonMapper;
    private final VnTime time;

    /**
     * Ghi một dòng nhật ký vào {@code audit_logs} trong giao dịch đang mở ({@link Propagation#MANDATORY}).
     *
     * @param action hành động, chữ in hoa, tối đa 50 ký tự (dùng hằng số {@link #CREATE}, {@link #UPDATE},
     *               {@link #DELETE}, {@link #DEACTIVATE}, {@link #CANCEL} hoặc tên riêng như {@code RETIRE},
     *               {@code REFUND}, {@code APPROVE})
     * @param entity tên bảng bị tác động, tối đa 50 ký tự (ví dụ {@code equipment}, {@code payrolls})
     * @param entityId mã dòng bị thay đổi (có thể {@code null})
     * @param branchId mã chi nhánh của dữ liệu bị thay đổi; bắt buộc điền khi dữ liệu thuộc một chi nhánh
     * @param oldValue giá trị trước khi thay đổi (có thể {@code null}); tự bỏ khóa nhạy cảm
     * @param newValue giá trị sau khi thay đổi (có thể {@code null}); tự bỏ khóa nhạy cảm
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void record(String action, String entity, Long entityId, Long branchId,
            Map<String, ?> oldValue, Map<String, ?> newValue) {
        String normalizedAction = requireBoundedText(action, "action", MAX_ACTION_LENGTH);
        String normalizedEntity = requireBoundedText(entity, "entity", MAX_ENTITY_LENGTH);

        Map<String, Object> sanitizedOld = sanitizeTopLevel(oldValue);
        Map<String, Object> sanitizedNew = sanitizeTopLevel(newValue);

        if (sanitizedOld != null && sanitizedNew != null && sanitizedOld.equals(sanitizedNew)) {
            return;
        }

        Long userId = resolveCurrentUserId();
        String ip = resolveCurrentRequestIp();
        String oldJson = sanitizedOld == null ? null : jsonMapper.writeValueAsString(sanitizedOld);
        String newJson = sanitizedNew == null ? null : jsonMapper.writeValueAsString(sanitizedNew);

        repository.insert(userId, branchId, normalizedAction, normalizedEntity, entityId,
            oldJson, newJson, ip, time.now());
    }

    private static Map<String, Object> sanitizeTopLevel(Map<String, ?> raw) {
        if (raw == null) {
            return null;
        }
        Map<String, Object> cleaned = sanitizeMap(raw);
        return cleaned.isEmpty() ? null : cleaned;
    }

    private static Map<String, Object> sanitizeMap(Map<?, ?> raw) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (Map.Entry<?, ?> entry : raw.entrySet()) {
            Object rawKey = entry.getKey();
            if (rawKey == null) {
                continue;
            }
            String key = rawKey.toString();
            if (isSensitiveKey(key)) {
                continue;
            }
            result.put(key, sanitizeValue(entry.getValue()));
        }
        return result;
    }

    private static Object sanitizeValue(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Map<?, ?> nestedMap) {
            return sanitizeMap(nestedMap);
        }
        if (value instanceof Collection<?> collection) {
            List<Object> sanitized = new ArrayList<>(collection.size());
            for (Object item : collection) {
                sanitized.add(sanitizeValue(item));
            }
            return sanitized;
        }
        if (value instanceof Object[] array) {
            List<Object> sanitized = new ArrayList<>(array.length);
            for (Object item : array) {
                sanitized.add(sanitizeValue(item));
            }
            return sanitized;
        }
        return value;
    }

    private static boolean isSensitiveKey(String key) {
        return SENSITIVE_KEYS.contains(key.toLowerCase(Locale.ROOT));
    }

    private static Long resolveCurrentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            return null;
        }
        try {
            return CurrentUser.from(auth).userId();
        } catch (UnauthorizedException ex) {
            return null;
        }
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
}
