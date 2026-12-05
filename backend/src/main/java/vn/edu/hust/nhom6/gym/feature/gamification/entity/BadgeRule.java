package vn.edu.hust.nhom6.gym.feature.gamification.entity;

import java.util.Objects;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Điều kiện đạt huy hiệu lưu trong cột {@code badges.rule} dạng JSONB (BR-F19-04, BR-F19-10):
 * {@code {"type":"STREAK","days":N}} hoặc {@code {"type":"CHECKIN_COUNT","count":N}}.
 */
public record BadgeRule(RuleType type, int threshold) {
    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    public BadgeRule {
        Objects.requireNonNull(type, "Loại điều kiện huy hiệu không được rỗng.");
    }

    /** Chuyển sang chuỗi JSON chuẩn khớp ràng buộc CHECK {@code ck_badges_rule} ở cơ sở dữ liệu. */
    public String toJson() {
        return switch (type) {
            case STREAK -> "{\"type\":\"STREAK\",\"days\":" + threshold + "}";
            case CHECKIN_COUNT -> "{\"type\":\"CHECKIN_COUNT\",\"count\":" + threshold + "}";
        };
    }

    /** Đọc điều kiện huy hiệu từ chuỗi JSONB đã lưu trong cột {@code badges.rule}. */
    public static BadgeRule fromJson(String json) {
        if (json == null || json.isBlank()) {
            throw new IllegalArgumentException("Chuỗi rule của huy hiệu không được rỗng.");
        }
        JsonNode node = MAPPER.readTree(json);
        JsonNode typeNode = node.get("type");
        if (typeNode == null || typeNode.isNull()) {
            throw new IllegalArgumentException("Thiếu trường type trong rule của huy hiệu: " + json);
        }
        RuleType ruleType = RuleType.valueOf(typeNode.asString());
        String key = ruleType == RuleType.STREAK ? "days" : "count";
        JsonNode valueNode = node.get(key);
        if (valueNode == null || !valueNode.isNumber()) {
            throw new IllegalArgumentException("Thiếu hoặc sai trường " + key + " trong rule của huy hiệu: " + json);
        }
        return new BadgeRule(ruleType, valueNode.asInt());
    }
}
