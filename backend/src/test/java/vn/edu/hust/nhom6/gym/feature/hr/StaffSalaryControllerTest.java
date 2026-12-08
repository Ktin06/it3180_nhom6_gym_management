package vn.edu.hust.nhom6.gym.feature.hr;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import vn.edu.hust.nhom6.gym.common.exception.GlobalExceptionHandler;
import vn.edu.hust.nhom6.gym.config.SecurityConfig;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.hr.controller.StaffSalaryController;
import vn.edu.hust.nhom6.gym.feature.hr.dto.StaffSalaryDto;
import vn.edu.hust.nhom6.gym.feature.hr.service.StaffSalaryService;

@WebMvcTest(StaffSalaryController.class)
@ContextConfiguration(classes = {StaffSalaryController.class, GlobalExceptionHandler.class, SecurityConfig.class})
class StaffSalaryControllerTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    StaffSalaryService staffSalaryService;

    @ParameterizedTest
    @CsvSource({
        "0, 0",
        "0, 100"
    })
    @DisplayName("TC-F13.4.1-03a: Giá trị biên lương 0 và tỷ lệ 0/100 được chấp nhận 200")
    void acceptsSalaryAndCommissionBoundaries(int baseSalary, String commissionPercent) throws Exception {
        when(staffSalaryService.update(any(), eq(5L), any())).thenReturn(new StaffSalaryDto(
                5L, "HLV01", "HLV Test", UserRole.TRAINER, "0901234567",
                baseSalary, new BigDecimal(commissionPercent), true));

        mvc.perform(put("/api/v1/hr/staff/5/salary")
                        .with(jwt().jwt(j -> j.subject("1"))
                                .authorities(new SimpleGrantedAuthority("ROLE_SUPER_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format(
                                "{\"baseSalary\": %d, \"commissionPercent\": %s}",
                                baseSalary, commissionPercent)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.baseSalary").value(baseSalary));
    }

    @ParameterizedTest
    @CsvSource({
        "-1, 10",
        "5000000, -0.01",
        "5000000, 100.01",
        "5000000, 12.345"
    })
    @DisplayName("TC-F13.4.1-03a: Giá trị biên sai lương âm, tỷ lệ âm, vượt 100 hoặc quá 2 chữ số thập phân trả 400")
    void rejectsInvalidSalaryAndCommissionBoundaries(int baseSalary, String commissionPercent) throws Exception {
        mvc.perform(put("/api/v1/hr/staff/5/salary")
                        .with(jwt().jwt(j -> j.subject("1"))
                                .authorities(new SimpleGrantedAuthority("ROLE_SUPER_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format(
                                "{\"baseSalary\": %d, \"commissionPercent\": %s}",
                                baseSalary, commissionPercent)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"));
        verifyNoInteractions(staffSalaryService);
    }

    @Test
    @DisplayName("Kiểm thử lương vượt giới hạn 1 tỷ trả 400")
    void rejectsExcessiveBaseSalary() throws Exception {
        mvc.perform(put("/api/v1/hr/staff/5/salary")
                        .with(jwt().jwt(j -> j.subject("1"))
                                .authorities(new SimpleGrantedAuthority("ROLE_SUPER_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"baseSalary": 1000000001, "commissionPercent": null}
                                """))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(staffSalaryService);
    }
}
