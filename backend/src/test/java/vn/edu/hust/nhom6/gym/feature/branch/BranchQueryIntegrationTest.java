package vn.edu.hust.nhom6.gym.feature.branch;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import vn.edu.hust.nhom6.gym.TestcontainersConfiguration;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.auth.service.JwtTokenService;
import vn.edu.hust.nhom6.gym.feature.invoice.SaleFixtures;

/**
 * Kiểm thử tích hợp {@code GET /api/v1/branches} và {@code GET /api/v1/branches/{id}} (F18 T006, UC-F18.1, US-F18.1.1).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class BranchQueryIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired JwtTokenService tokens;

    SaleFixtures sale;
    Long cn01;
    Long cn02;
    Long cn03;

    @BeforeEach
    void setUp() {
        sale = new SaleFixtures(jdbc, tokens);
        sale.reset();
        jdbc.update("DELETE FROM branches WHERE code NOT IN ('CN01', 'CN02')");
        jdbc.update("UPDATE branches SET open_time = '05:30', close_time = '22:00', status = 'ACTIVE' WHERE code = 'CN01'");
        jdbc.update("UPDATE branches SET status = 'ACTIVE' WHERE code = 'CN02'");
        cn01 = sale.cn01;
        cn02 = sale.cn02;
        cn03 = jdbc.queryForObject("""
            INSERT INTO branches (code, name, open_time, close_time, status)
            VALUES ('CN03', 'Chi nhánh Mỹ Đình', '06:00', '22:00', 'INACTIVE') RETURNING id""", Long.class);
    }

    @AfterEach
    void tearDown() {
        jdbc.update("DELETE FROM staff WHERE branch_id IN (SELECT id FROM branches WHERE code NOT IN ('CN01', 'CN02'))");
        jdbc.update("DELETE FROM branches WHERE code NOT IN ('CN01', 'CN02')");
    }

    @Test
    @DisplayName("TC-F18.1.1-01a: chủ chuỗi xem cả 3 chi nhánh sắp theo mã, có isDefault và giờ HH:mm; lọc theo status=ACTIVE")
    void superAdminListsAllAndFiltersByStatus() throws Exception {
        Long owner = sale.staff("cc.bq1@example.com", UserRole.SUPER_ADMIN, null);

        mvc.perform(get("/api/v1/branches").with(sale.bearer(owner, UserRole.SUPER_ADMIN)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(3)))
            .andExpect(jsonPath("$[*].code", contains("CN01", "CN02", "CN03")))
            .andExpect(jsonPath("$[0].isDefault").value(true))
            .andExpect(jsonPath("$[0].openTime").value("05:30"))
            .andExpect(jsonPath("$[0].closeTime").value("22:00"))
            .andExpect(jsonPath("$[1].isDefault").value(false))
            .andExpect(jsonPath("$[2].status").value("INACTIVE"));

        mvc.perform(get("/api/v1/branches").param("status", "ACTIVE")
                .with(sale.bearer(owner, UserRole.SUPER_ADMIN)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(2)))
            .andExpect(jsonPath("$[*].code", contains("CN01", "CN02")));

        mvc.perform(get("/api/v1/branches").param("status", "INVALID")
                .with(sale.bearer(owner, UserRole.SUPER_ADMIN)))
            .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("TC-F18.1.1-02a: lễ tân CN02 nhận đúng một phần tử CN02 kể cả khi gửi status=INACTIVE; nhân viên chi nhánh INACTIVE bị 403")
    void staffSeesOwnBranchOnlyIgnoringStatus() throws Exception {
        Long receptionistCn02 = sale.staff("lt.cn02.bq@example.com", UserRole.RECEPTIONIST, cn02);
        Long inactiveBranchStaff = sale.staff("lt.cn03.bq@example.com", UserRole.RECEPTIONIST, cn03);

        mvc.perform(get("/api/v1/branches").param("status", "INACTIVE")
                .with(sale.bearer(receptionistCn02, UserRole.RECEPTIONIST)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].id").value(cn02))
            .andExpect(jsonPath("$[0].code").value("CN02"));

        mvc.perform(get("/api/v1/branches").with(sale.bearer(inactiveBranchStaff, UserRole.RECEPTIONIST)))
            .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("TC-F18.1.1-03a: quản lý CN01 xem chi tiết CN02 → 404; xem CN01 → 200; chủ chuỗi xem CN02 → 200")
    void detailChecksBranchScope() throws Exception {
        Long managerCn01 = sale.staff("ql.cn01.bq@example.com", UserRole.BRANCH_MANAGER, cn01);
        Long owner = sale.staff("cc.bq3@example.com", UserRole.SUPER_ADMIN, null);

        mvc.perform(get("/api/v1/branches/{id}", cn02).with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER)))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.detail").value("Không tìm thấy chi nhánh."));

        mvc.perform(get("/api/v1/branches/{id}", cn01).with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value("CN01"));

        mvc.perform(get("/api/v1/branches/{id}", cn02).with(sale.bearer(owner, UserRole.SUPER_ADMIN)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value("CN02"));

        mvc.perform(get("/api/v1/branches/{id}", 999_999L).with(sale.bearer(owner, UserRole.SUPER_ADMIN)))
            .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("TC-F18.1.1-04a: hội viên gọi GET /api/v1/branches → 403; không gửi token → 401")
    void rejectsMemberAndUnauthenticated() throws Exception {
        Long member = sale.staff("hv.bq@example.com", UserRole.MEMBER, null);

        mvc.perform(get("/api/v1/branches")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/branches").with(sale.bearer(member, UserRole.MEMBER)))
            .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/branches/{id}", cn01).with(sale.bearer(member, UserRole.MEMBER)))
            .andExpect(status().isForbidden());
    }
}
