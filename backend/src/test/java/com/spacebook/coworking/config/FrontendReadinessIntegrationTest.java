package com.spacebook.coworking.config;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FrontendReadinessIntegrationTest {

  @Autowired
  private MockMvc mockMvc;

  @Test
  void allowedFrontendOriginCanSendCorsPreflight() throws Exception {
    mockMvc.perform(options("/api/v1/auth/me")
            .header("Origin", "http://localhost:5173")
            .header("Access-Control-Request-Method", "GET")
            .header("Access-Control-Request-Headers", "Authorization,Content-Type"))
        .andExpect(status().isOk())
        .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"))
        .andExpect(header().string("Access-Control-Allow-Methods", containsString("GET")))
        .andExpect(header().string("Access-Control-Allow-Headers", containsString("Authorization")));
  }

  @Test
  void disallowedFrontendOriginCannotSendCorsPreflight() throws Exception {
    mockMvc.perform(options("/api/v1/auth/me")
            .header("Origin", "http://localhost:9999")
            .header("Access-Control-Request-Method", "GET")
            .header("Access-Control-Request-Headers", "Authorization,Content-Type"))
        .andExpect(status().isForbidden());
  }

  @Test
  void openApiDocsArePublic() throws Exception {
    mockMvc.perform(get("/v3/api-docs"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.info.title", equalTo("CoWorkly API")))
        .andExpect(jsonPath("$.components.securitySchemes.bearerAuth", notNullValue()));
  }

  @Test
  void swaggerUiIsPublic() throws Exception {
    mockMvc.perform(get("/swagger-ui.html"))
        .andExpect(status().is3xxRedirection());
  }

  @Test
  void protectedEndpointStillRequiresAuthentication() throws Exception {
    mockMvc.perform(get("/api/v1/auth/me"))
        .andExpect(status().isUnauthorized());
  }
}
