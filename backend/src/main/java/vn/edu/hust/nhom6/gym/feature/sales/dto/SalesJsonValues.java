package vn.edu.hust.nhom6.gym.feature.sales.dto;

import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.ValueDeserializer;

/** Không ép chuỗi hoặc số thực thành số nguyên trong các request F12. */
public final class SalesJsonValues {

    private SalesJsonValues() {}

    public static class IntegerValue extends ValueDeserializer<Integer> {
        @Override
        public Integer deserialize(JsonParser parser, DeserializationContext context) {
            if (!parser.hasToken(JsonToken.VALUE_NUMBER_INT)) {
                return context.reportInputMismatch(Integer.class, "Giá trị phải là số nguyên.");
            }
            return parser.getIntValue();
        }
    }
}
