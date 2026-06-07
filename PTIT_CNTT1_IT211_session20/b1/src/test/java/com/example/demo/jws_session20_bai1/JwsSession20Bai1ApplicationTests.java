package com.example.demo.jws_session20_bai1;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.example.demo.jws_session20_bai1.dto.AccessTokenResponse;
import com.example.demo.jws_session20_bai1.dto.AuthResponse;
import com.example.demo.jws_session20_bai1.dto.RefreshTokenRequest;

import jakarta.servlet.Filter;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@ActiveProfiles("test")
class JwsSession20Bai1ApplicationTests {

    private final WebApplicationContext webApplicationContext;
    private final Filter springSecurityFilterChain;
    private final ObjectMapper objectMapper;

    private MockMvc mockMvc;

    @Autowired
    JwsSession20Bai1ApplicationTests(
        WebApplicationContext webApplicationContext,
        @Qualifier("springSecurityFilterChain") Filter springSecurityFilterChain,
        ObjectMapper objectMapper
    ) {
        this.webApplicationContext = webApplicationContext;
        this.springSecurityFilterChain = springSecurityFilterChain;
        this.objectMapper = objectMapper;
    }

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
            .addFilters(springSecurityFilterChain)
            .build();
    }

    @Test
    void loginRefreshAndLogoutFlow() throws Exception {
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "username": "admin",
                      "password": "admin123"
                    }
                    """))
            .andExpect(status().isOk())
            .andReturn();

        AuthResponse login = objectMapper.readValue(
            loginResult.getResponse().getContentAsString(),
            AuthResponse.class
        );
        assertThat(login.accessToken()).isNotBlank();
        assertThat(login.refreshToken()).isNotBlank();

        mockMvc.perform(get("/api/employees/me")
                .header(HttpHeaders.AUTHORIZATION, bearer(login.accessToken())))
            .andExpect(status().isOk());

        MvcResult refreshResult = mockMvc.perform(post("/api/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RefreshTokenRequest(login.refreshToken()))))
            .andExpect(status().isOk())
            .andReturn();

        AccessTokenResponse refreshed = objectMapper.readValue(
            refreshResult.getResponse().getContentAsString(),
            AccessTokenResponse.class
        );
        assertThat(refreshed.accessToken()).isNotBlank();

        mockMvc.perform(post("/api/auth/logout")
                .header(HttpHeaders.AUTHORIZATION, bearer(refreshed.accessToken())))
            .andExpect(status().isOk());

        mockMvc.perform(get("/api/employees/me")
                .header(HttpHeaders.AUTHORIZATION, bearer(refreshed.accessToken())))
            .andExpect(status().isUnauthorized());
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
