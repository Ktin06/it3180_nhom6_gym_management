package vn.edu.hust.nhom6.gym.common.exception;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.mock.http.MockHttpInputMessage;
import vn.edu.hust.nhom6.gym.feature.facility.dto.CompleteRequest;
import vn.edu.hust.nhom6.gym.feature.hr.dto.StaffSalaryRequest;
import vn.edu.hust.nhom6.gym.feature.promotion.dto.CreatePromotionRequest;
import vn.edu.hust.nhom6.gym.feature.promotion.dto.UpdatePromotionRequest;
import vn.edu.hust.nhom6.gym.feature.membershipchange.dto.CreateFreezeRequest;
import vn.edu.hust.nhom6.gym.feature.membershipchange.dto.CreateTransferRequest;
import vn.edu.hust.nhom6.gym.feature.branch.dto.BranchRequest;

class IntegerRequestTest {
    static Stream<Arguments> fields() {
        return Stream.of(
            Arguments.of(CompleteRequest.class, "cost"),
            Arguments.of(StaffSalaryRequest.class, "baseSalary"),
            Arguments.of(CreatePromotionRequest.class, "value"),
            Arguments.of(CreatePromotionRequest.class, "maxDiscount"),
            Arguments.of(CreatePromotionRequest.class, "minAmount"),
            Arguments.of(CreatePromotionRequest.class, "usageLimit"),
            Arguments.of(CreatePromotionRequest.class, "branchId"),
            Arguments.of(UpdatePromotionRequest.class, "value"),
            Arguments.of(UpdatePromotionRequest.class, "maxDiscount"),
            Arguments.of(UpdatePromotionRequest.class, "minAmount"),
            Arguments.of(UpdatePromotionRequest.class, "usageLimit"),
            Arguments.of(UpdatePromotionRequest.class, "version"),
            Arguments.of(CreateFreezeRequest.class, "membershipId"),
            Arguments.of(CreateTransferRequest.class, "fromMembershipId"),
            Arguments.of(CreateTransferRequest.class, "toMemberId"),
            Arguments.of(BranchRequest.class, "capacity"));
    }

    @DisplayName("TC-F13.4.1-02d: Giữ phần lẻ của tỷ lệ hoa hồng")
    @Test
    void acceptsDecimalCommissionAndWholeSalary() throws Exception {
        var input = new MockHttpInputMessage("""
            {"baseSalary":100,"commissionPercent":12.5}
            """.getBytes());
        var salary = (StaffSalaryRequest) new JacksonJsonHttpMessageConverter().read(StaffSalaryRequest.class, input);
        assertThat(salary.baseSalary()).isEqualTo(100);
        assertThat(salary.commissionPercent()).isEqualByComparingTo("12.5");
    }

    @DisplayName("TC-F11.4.1-07b, TC-F13.4.1-02c, TC-F14.1.1-04b, TC-F14.2.1-01b, TC-F15.1.1-01c, TC-F15.4.1-01c, TC-F18.2.1-03b: Từ chối số lẻ và chỉ rõ tên trường")
    @ParameterizedTest
    @MethodSource("fields")
    void rejectsFractionsWithFieldName(Class<?> dto, String field) {
        var converter = new JacksonJsonHttpMessageConverter();
        for (String value : new String[]{"100.5", "-0.9"}) {
            var input = new MockHttpInputMessage(("{\"" + field + "\":" + value + "}").getBytes());
            var error = assertThrows(HttpMessageNotReadableException.class, () -> converter.read(dto, input));
            var response = new GlobalExceptionHandler().handleHttpMessageNotReadable(
                error, new HttpHeaders(), HttpStatus.BAD_REQUEST, null);
            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
            var problem = (ProblemDetail) response.getBody();
            assertThat(((java.util.Map<?, ?>) problem.getProperties().get("errors")).containsKey(field)).isTrue();
        }
    }
}
