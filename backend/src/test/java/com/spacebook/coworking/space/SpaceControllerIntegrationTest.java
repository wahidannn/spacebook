package com.spacebook.coworking.space;

import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.spacebook.coworking.security.JwtService;
import com.spacebook.coworking.space.dto.SpaceRequest;
import com.spacebook.coworking.user.Role;
import com.spacebook.coworking.user.User;
import com.spacebook.coworking.user.UserRepository;
import com.spacebook.coworking.user.UserStatus;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SpaceControllerIntegrationTest {

  @Autowired
  private MockMvc mockMvc;

  @Autowired
  private ObjectMapper objectMapper;

  @Autowired
  private SpaceRepository spaceRepository;

  @Autowired
  private UserRepository userRepository;

  @Autowired
  private PasswordEncoder passwordEncoder;

  @Autowired
  private JwtService jwtService;

  @BeforeEach
  void setUp() {
    spaceRepository.deleteAll();
    userRepository.deleteAll();
  }

  @Test
  void publicListOnlyShowsActiveSpaces() throws Exception {
    spaceRepository.save(space("Meeting Room A", SpaceStatus.ACTIVE));
    spaceRepository.save(space("Studio Room", SpaceStatus.INACTIVE));

    mockMvc.perform(get("/api/v1/spaces"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(1)))
        .andExpect(jsonPath("$[0].name", equalTo("Meeting Room A")))
        .andExpect(jsonPath("$[0].status", equalTo("ACTIVE")));
  }

  @Test
  void publicDetailShowsActiveSpace() throws Exception {
    Space space = spaceRepository.save(space("Meeting Room A", SpaceStatus.ACTIVE));

    mockMvc.perform(get("/api/v1/spaces/{id}", space.getId()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id", equalTo(space.getId().toString())))
        .andExpect(jsonPath("$.name", equalTo("Meeting Room A")));
  }

  @Test
  void publicDetailReturnsNotFoundForInactiveSpace() throws Exception {
    Space space = spaceRepository.save(space("Meeting Room A", SpaceStatus.INACTIVE));

    mockMvc.perform(get("/api/v1/spaces/{id}", space.getId()))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.status", equalTo(404)))
        .andExpect(jsonPath("$.message", equalTo("Space not found")));
  }

  @Test
  void customerCannotCreateAdminSpace() throws Exception {
    String customerToken = tokenFor(Role.CUSTOMER);

    mockMvc.perform(post("/api/v1/admin/spaces")
            .header("Authorization", "Bearer " + customerToken)
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(validRequest("Meeting Room A"))))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.status", equalTo(403)));
  }

  @Test
  void adminCanCreateUpdateAndSoftDeleteSpace() throws Exception {
    String adminToken = tokenFor(Role.ADMIN);

    MvcResult createResult = mockMvc.perform(post("/api/v1/admin/spaces")
            .header("Authorization", "Bearer " + adminToken)
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(validRequest("Meeting Room A"))))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id", notNullValue()))
        .andExpect(jsonPath("$.name", equalTo("Meeting Room A")))
        .andExpect(jsonPath("$.type", equalTo("MEETING_ROOM")))
        .andExpect(jsonPath("$.status", equalTo("ACTIVE")))
        .andReturn();

    JsonNode createJson = objectMapper.readTree(createResult.getResponse().getContentAsString());
    UUID spaceId = UUID.fromString(createJson.get("id").asText());

    SpaceRequest updateRequest = new SpaceRequest(
        "Studio Room",
        SpaceType.STUDIO_ROOM,
        "Recording studio",
        4,
        new BigDecimal("200000.00"),
        "https://example.com/studio.jpg",
        SpaceStatus.ACTIVE
    );

    mockMvc.perform(put("/api/v1/admin/spaces/{id}", spaceId)
            .header("Authorization", "Bearer " + adminToken)
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(updateRequest)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.name", equalTo("Studio Room")))
        .andExpect(jsonPath("$.type", equalTo("STUDIO_ROOM")));

    mockMvc.perform(delete("/api/v1/admin/spaces/{id}", spaceId)
            .header("Authorization", "Bearer " + adminToken))
        .andExpect(status().isNoContent());

    mockMvc.perform(get("/api/v1/spaces/{id}", spaceId))
        .andExpect(status().isNotFound());
  }

  @Test
  void invalidAdminRequestReturnsBadRequest() throws Exception {
    String adminToken = tokenFor(Role.ADMIN);
    SpaceRequest invalidRequest = new SpaceRequest(
        "",
        null,
        null,
        0,
        new BigDecimal("-1.00"),
        null,
        null
    );

    mockMvc.perform(post("/api/v1/admin/spaces")
            .header("Authorization", "Bearer " + adminToken)
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(invalidRequest)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.status", equalTo(400)));
  }

  private String tokenFor(Role role) {
    User user = userRepository.save(new User(
        role.name() + " User",
        role.name().toLowerCase() + "-" + UUID.randomUUID() + "@example.com",
        passwordEncoder.encode("Password123"),
        role,
        UserStatus.ACTIVE
    ));

    return jwtService.generateToken(user);
  }

  private Space space(String name, SpaceStatus status) {
    return new Space(
        name,
        SpaceType.MEETING_ROOM,
        "Room for small team meetings",
        8,
        new BigDecimal("150000.00"),
        "https://example.com/room-a.jpg",
        status
    );
  }

  private SpaceRequest validRequest(String name) {
    return new SpaceRequest(
        name,
        SpaceType.MEETING_ROOM,
        "Room for small team meetings",
        8,
        new BigDecimal("150000.00"),
        "https://example.com/room-a.jpg",
        SpaceStatus.ACTIVE
    );
  }
}
