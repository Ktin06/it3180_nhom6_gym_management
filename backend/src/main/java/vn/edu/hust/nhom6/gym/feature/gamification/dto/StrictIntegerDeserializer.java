package vn.edu.hust.nhom6.gym.feature.gamification.dto;

import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.ValueDeserializer;

/**
 * Bộ giải mã số nguyên nghiêm ngặt cho {@code threshold}: chỉ chấp nhận số nguyên JSON ({@link JsonToken#VALUE_NUMBER_INT}),
 * từ chối số thực như {@code 7.9} hoặc chuỗi như {@code "7"} để trả {@code 400 Bad Request} đúng contracts §4.
 */
public final class StrictIntegerDeserializer extends ValueDeserializer<Integer> {

    @Override
    public Integer deserialize(JsonParser parser, DeserializationContext context) {
        if (!parser.hasToken(JsonToken.VALUE_NUMBER_INT)) {
            return context.reportInputMismatch(Integer.class, "Mốc huy hiệu phải là số nguyên.");
        }
        return parser.getIntValue();
    }
}
