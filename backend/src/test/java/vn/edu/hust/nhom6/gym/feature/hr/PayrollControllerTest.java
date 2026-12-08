package vn.edu.hust.nhom6.gym.feature.hr;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import vn.edu.hust.nhom6.gym.common.exception.GlobalExceptionHandler;
import vn.edu.hust.nhom6.gym.common.exception.InvalidRequestException;
import vn.edu.hust.nhom6.gym.config.SecurityConfig;
import vn.edu.hust.nhom6.gym.feature.hr.controller.PayrollController;
import vn.edu.hust.nhom6.gym.feature.hr.service.PayrollService;

@WebMvcTest(PayrollController.class)
@ContextConfiguration(classes = {PayrollController.class, GlobalExceptionHandler.class, SecurityConfig.class})
class PayrollControllerTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    PayrollService payrollService;

    @ParameterizedTest
    @ValueSource(strings = {"2026-13", "2026-00", "2026/11", "26-11", "abc"})
    @DisplayName("TC-F13.5.1-09b: GET bảng lương với tháng sai định dạng YYYY-MM trả 400")
    void rejectsInvalidMonthOnGet(String badMonth) throws Exception {
        mvc.perform(get("/api/v1/hr/payrolls")
                        .param("month", badMonth)
                        .with(jwt().jwt(j -> j.subject("1"))
                                .authorities(new SimpleGrantedAuthority("ROLE_BRANCH_MANAGER"))))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"));
        verifyNoInteractions(payrollService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"2026-13", "2026-00", "2026/11", ""})
    @DisplayName("TC-F13.5.1-09c: POST tính/chốt/đánh dấu đã trả với tháng sai định dạng trả 400")
    void rejectsInvalidMonthOnPost(String badMonth) throws Exception {
        String body = "{\"month\": \"" + badMonth + "\"}";
        for (String path : new String[]{"/api/v1/hr/payrolls/calculate", "/api/v1/hr/payrolls/confirm", "/api/v1/hr/payrolls/mark-paid"}) {
            mvc.perform(post(path)
                            .with(jwt().jwt(j -> j.subject("1"))
                                    .authorities(new SimpleGrantedAuthority("ROLE_BRANCH_MANAGER")))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().contentTypeCompatibleWith("application/problem+json"));
        }
        verifyNoInteractions(payrollService);
    }

    @Test
    @DisplayName("TC-F13.5.2-08b: Chủ chuỗi gọi GET bảng lương thiếu branchId trả 400")
    void rejectsOwnerWithoutBranchId() throws Exception {
        when(payrollService.get(any(), eq("2026-11"), isNull()))
                .thenThrow(new InvalidRequestException("Chủ chuỗi cần chọn chi nhánh."));

        mvc.perform(get("/api/v1/hr/payrolls")
                        .param("month", "2026-11")
                        .with(jwt().jwt(j -> j.subject("1"))
                                .authorities(new SimpleGrantedAuthority("ROLE_SUPER_ADMIN"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Chủ chuỗi cần chọn chi nhánh."));
    }

    @Test
    @DisplayName("TC-F13.5.2-08c: Chủ chuỗi gọi API tính, chốt, đánh dấu đã trả bị 403")
    void forbidsOwnerWriteOperations() throws Exception {
        for (String path : new String[]{"/api/v1/hr/payrolls/calculate", "/api/v1/hr/payrolls/confirm", "/api/v1/hr/payrolls/mark-paid"}) {
            mvc.perform(post(path)
                            .with(jwt().jwt(j -> j.subject("1"))
                                    .authorities(new SimpleGrantedAuthority("ROLE_SUPER_ADMIN")))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"month\": \"2026-11\", \"payrollIds\": [1]}"))
                    .andExpect(status().isForbidden());
        }
        verifyNoInteractions(payrollService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"ROLE_RECEPTIONIST", "ROLE_TRAINER", "ROLE_MEMBER"})
    @DisplayName("TC-F13.5.1-11b: Lễ tân, huấn luyện viên, hội viên không xem và không tính được bảng lương (403)")
    void forbidsNonManagerRoles(String role) throws Exception {
        mvc.perform(get("/api/v1/hr/payrolls")
                        .param("month", "2026-11")
                        .with(jwt().jwt(j -> j.subject("2"))
                                .authorities(new SimpleGrantedAuthority(role))))
                .andExpect(status().isForbidden());

        mvc.perform(post("/api/v1/hr/payrolls/calculate")
                        .with(jwt().jwt(j -> j.subject("2"))
                                .authorities(new SimpleGrantedAuthority(role)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"month\": \"2026-11\"}"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(payrollService);
    }
}
