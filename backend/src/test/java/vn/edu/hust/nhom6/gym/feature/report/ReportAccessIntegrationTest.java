package vn.edu.hust.nhom6.gym.feature.report;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import vn.edu.hust.nhom6.gym.TestcontainersConfiguration;
import vn.edu.hust.nhom6.gym.common.time.MutableClock;
import vn.edu.hust.nhom6.gym.common.time.MutableClockConfiguration;
import vn.edu.hust.nhom6.gym.feature.auth.service.JwtTokenService;

/**
 * Kiểm thử tích hợp phân quyền, lọc chi nhánh và tham số ngày dùng chung cho 4 API xem F16 (T007, US-F16.1.2).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
class ReportAccessIntegrationTest {
    private static final String FROM = "2026-11-01";
    private static final String TO = "2026-11-30";

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired JwtTokenService tokens;
    @Autowired MutableClock clock;

    ReportFixtures f;

    @BeforeEach
    void setUp() {
        clock.setVn(LocalDateTime.of(2026, 12, 2, 10, 0));
        f = new ReportFixtures(jdbc, tokens);
        f.reset();
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "/api/v1/reports/packages",
        "/api/v1/reports/trainers",
        "/api/v1/reports/classes",
        "/api/v1/reports/retention"
    })
    @DisplayName("TC-F16.1.2-01a: chủ chuỗi chọn branchId=2 trả 200 đúng chi nhánh 2 (kể cả INACTIVE)")
    void ownerCanSelectBranch(String endpoint) throws Exception {
        mvc.perform(get(endpoint).with(f.owner())
                .param("from", FROM)
                .param("to", TO)
                .param("branchId", String.valueOf(f.cn02)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.scope").value("BRANCH"))
            .andExpect(jsonPath("$.branch.id").value(f.cn02))
            .andExpect(jsonPath("$.branch.code").value("CN02"))
            .andExpect(jsonPath("$.from").value(FROM))
            .andExpect(jsonPath("$.to").value(TO))
            .andExpect(jsonPath("$.generatedAt").isNotEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "/api/v1/reports/packages",
        "/api/v1/reports/trainers",
        "/api/v1/reports/classes",
        "/api/v1/reports/retention"
    })
    @DisplayName("TC-F16.1.2-02a: chủ chuỗi bỏ trống branchId trả 200 phạm vi CHAIN (BR-F18-12); branchId không tồn tại trả 404")
    void ownerMissingOrUnknownBranch(String endpoint) throws Exception {
        mvc.perform(get(endpoint).with(f.owner())
                .param("from", FROM)
                .param("to", TO))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.scope").value("CHAIN"))
            .andExpect(jsonPath("$.branch").isEmpty());

        mvc.perform(get(endpoint).with(f.owner())
                .param("from", FROM)
                .param("to", TO)
                .param("branchId", "999999"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.detail").value("Không tìm thấy chi nhánh."));
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "/api/v1/reports/packages",
        "/api/v1/reports/trainers",
        "/api/v1/reports/classes",
        "/api/v1/reports/retention"
    })
    @DisplayName("TC-F16.1.2-03a: lễ tân, huấn luyện viên, hội viên trả 403; không token trả 401")
    void forbiddenAndUnauthorizedRoles(String endpoint) throws Exception {
        mvc.perform(get(endpoint).with(f.receptionist()).param("from", FROM).param("to", TO))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.detail").value("Bạn không có quyền thực hiện thao tác này."));

        mvc.perform(get(endpoint).with(f.trainer()).param("from", FROM).param("to", TO))
            .andExpect(status().isForbidden());

        mvc.perform(get(endpoint).with(f.memberRole()).param("from", FROM).param("to", TO))
            .andExpect(status().isForbidden());

        mvc.perform(get(endpoint).param("from", FROM).param("to", TO))
            .andExpect(status().isUnauthorized());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "/api/v1/reports/packages",
        "/api/v1/reports/trainers",
        "/api/v1/reports/classes",
        "/api/v1/reports/retention"
    })
    @DisplayName("TC-F16.1.2-05a: thiếu from hoặc sai định dạng to hoặc branchId không dương trả 400")
    void missingOrInvalidParameters(String endpoint) throws Exception {
        mvc.perform(get(endpoint).with(f.managerCn01()).param("to", TO))
            .andExpect(status().isBadRequest());

        mvc.perform(get(endpoint).with(f.managerCn01()).param("from", FROM).param("to", "30/11/2026"))
            .andExpect(status().isBadRequest());

        mvc.perform(get(endpoint).with(f.owner()).param("from", FROM).param("to", TO).param("branchId", "0"))
            .andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "/api/v1/reports/packages",
        "/api/v1/reports/trainers",
        "/api/v1/reports/classes",
        "/api/v1/reports/retention"
    })
    @DisplayName("TC-F16.1.1-05a: quản lý chi nhánh 1 gửi branchId=2 bị bỏ qua, vẫn trả chi nhánh 1")
    void managerBranchIdIgnored(String endpoint) throws Exception {
        mvc.perform(get(endpoint).with(f.managerCn01())
                .param("from", FROM)
                .param("to", TO)
                .param("branchId", String.valueOf(f.cn02)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.scope").value("BRANCH"))
            .andExpect(jsonPath("$.branch.id").value(f.cn01))
            .andExpect(jsonPath("$.branch.code").value("CN01"));
    }
}
