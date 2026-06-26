package com.spacebook.coworking.auth;

import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.spacebook.coworking.auth.dto.LoginRequest;
import com.spacebook.coworking.auth.dto.RegisterRequest;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthControllerIntegrationTest {

  @Autowired
  private MockMvc mockMvc;

  @Autowired
  private ObjectMapper objectMapper;

  @Test
  void registerLoginAndMeHappyPath() throws Exception {
    String email = "user-" + UUID.randomUUID() + "@example.com";
    RegisterRequest registerRequest = new RegisterRequest("Jane Doe", email, "Password123");

    MvcResult registerResult = mockMvc.perform(post("/api/v1/auth/register")
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(registerRequest)))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.accessToken", notNullValue()))
        .andExpect(jsonPath("$.tokenType", equalTo("Bearer")))
        .andExpect(jsonPath("$.user.email", equalTo(email)))
        .andExpect(jsonPath("$.user.role", equalTo("CUSTOMER")))
        .andReturn();

    JsonNode registerJson = objectMapper.readTree(registerResult.getResponse().getContentAsString());
    String registerToken = registerJson.get("accessToken").asText();

    mockMvc.perform(get("/api/v1/auth/me")
            .header("Authorization", "Bearer " + registerToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.email", equalTo(email)))
        .andExpect(jsonPath("$.role", equalTo("CUSTOMER")));

    LoginRequest loginRequest = new LoginRequest(email, "Password123");

    mockMvc.perform(post("/api/v1/auth/login")
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(loginRequest)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.accessToken", notNullValue()))
        .andExpect(jsonPath("$.tokenType", equalTo("Bearer")))
        .andExpect(jsonPath("$.user.email", equalTo(email)));
  }

  @Test
  void meReturnsUnauthorizedWithoutToken() throws Exception {
    mockMvc.perform(get("/api/v1/auth/me"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.status", equalTo(401)))
        .andExpect(jsonPath("$.error", equalTo("Unauthorized")));
  }

  @Test
  void registerRejectsDuplicateEmail() throws Exception {
    String email = "duplicate-" + UUID.randomUUID() + "@example.com";
    RegisterRequest request = new RegisterRequest("Jane Doe", email, "Password123");

    mockMvc.perform(post("/api/v1/auth/register")
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isCreated());

    mockMvc.perform(post("/api/v1/auth/register")
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.status", equalTo(409)))
        .andExpect(jsonPath("$.message", equalTo("Email is already registered")));
  }
}
