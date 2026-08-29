package com.referral.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityConfigTest {
    @Autowired
    private MockMvc mockMvc;

    @Test
    void protectedAuthOperationsRequireAuthentication() throws Exception {
        mockMvc.perform(post("/api/auth/sign")).andExpect(status().isForbidden());
        mockMvc.perform(post("/api/auth/change-password")).andExpect(status().isForbidden());
    }

    @Test
    void h2ConsoleIsNotPublic() throws Exception {
        mockMvc.perform(get("/h2-console/")).andExpect(status().isForbidden());
    }

    @Test
    void patientSpaRouteCanBeRefreshedWithoutAuthentication() throws Exception {
        mockMvc.perform(get("/patient/records"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", org.hamcrest.Matchers.containsString("text/html")));
    }

    @Test
    void corsAllowsConfiguredOriginOnly() throws Exception {
        mockMvc.perform(options("/api/hospitals")
                .header("Origin", "https://admin.test.example")
                .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "https://admin.test.example"));

        mockMvc.perform(options("/api/hospitals")
                .header("Origin", "https://evil.example")
                .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isForbidden());
    }
}
