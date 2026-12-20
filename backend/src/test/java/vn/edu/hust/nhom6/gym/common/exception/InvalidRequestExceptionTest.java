package vn.edu.hust.nhom6.gym.common.exception;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.ProblemDetail;

class InvalidRequestExceptionTest {
    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    @DisplayName("InvalidRequestException kèm lỗi theo trường trả về errors trong ProblemDetail 400")
    void returnsFieldErrorsInProblemDetail() {
        InvalidRequestException ex = InvalidRequestException.ofField(
            "measuredAt", "Ngày đo không được sau hôm nay.");

        ProblemDetail problem = handler.handleInvalidRequest(ex);

        assertThat(problem.getStatus()).isEqualTo(400);
        assertThat(problem.getDetail()).isEqualTo("Ngày đo không được sau hôm nay.");
        assertThat(problem.getProperties())
            .containsEntry("errors", Map.of("measuredAt", "Ngày đo không được sau hôm nay."));
    }

    @Test
    @DisplayName("InvalidRequestException không kèm lỗi theo trường vẫn giữ tương thích cũ")
    void omitsErrorsWhenNoFieldErrors() {
        ProblemDetail problem = handler.handleInvalidRequest(new InvalidRequestException("Lỗi chung."));

        assertThat(problem.getStatus()).isEqualTo(400);
        assertThat(problem.getDetail()).isEqualTo("Lỗi chung.");
        assertThat(problem.getProperties() == null || !problem.getProperties().containsKey("errors")).isTrue();
    }
}
