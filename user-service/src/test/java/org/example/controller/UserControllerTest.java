package org.example.controller;

import tools.jackson.databind.ObjectMapper;
import org.example.dto.UserRequest;
import org.example.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.kafka.core.KafkaTemplate;
import org.mockito.ArgumentCaptor;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:users;DB_CLOSE_DELAY=-1;MODE=PostgreSQL",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class UserControllerTest {
    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired UserRepository userRepository;
    @MockitoBean KafkaTemplate<String, String> kafkaTemplate;

    @BeforeEach
    void cleanDatabase() {
        userRepository.deleteAll();
    }

    @Test
    void createThenGetReturnsDto() throws Exception {
        String body = objectMapper.writeValueAsString(new UserRequest("Pavel", 22, "pavel@example.com"));

        String response = mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", startsWith("/api/users/")))
                .andExpect(jsonPath("$.userId", greaterThan(0)))
                .andExpect(jsonPath("$.name").value("Pavel"))
                .andExpect(jsonPath("$.age").value(22))
                .andExpect(jsonPath("$.email").value("pavel@example.com"))
                .andExpect(jsonPath("$.createdAt", notNullValue()))
                .andReturn().getResponse().getContentAsString();

        long id = objectMapper.readTree(response).get("userId").asLong();
        mockMvc.perform(get("/api/users/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Pavel"));
    }

    @Test
    void updateChangesExistingUser() throws Exception {
        long id = createUser();
        String body = objectMapper.writeValueAsString(new UserRequest("Anna", 25, "anna@example.com"));

        mockMvc.perform(put("/api/users/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(id))
                .andExpect(jsonPath("$.name").value("Anna"))
                .andExpect(jsonPath("$.age").value(25))
                .andExpect(jsonPath("$.email").value("anna@example.com"));
    }

    @Test
    void deleteRemovesUser() throws Exception {
        long id = createUser();

        mockMvc.perform(delete("/api/users/{id}", id)).andExpect(status().isNoContent());
        mockMvc.perform(get("/api/users/{id}", id)).andExpect(status().isNotFound());
    }

    @Test
    void createAndDeletePublishLifecycleEvents() throws Exception {
        long id = createUser();
        mockMvc.perform(delete("/api/users/{id}", id)).andExpect(status().isNoContent());

        ArgumentCaptor<String> payloads = ArgumentCaptor.forClass(String.class);
        verify(kafkaTemplate, times(2)).send(eq("user-lifecycle-events"), eq("pavel@example.com"), payloads.capture());
        assertEquals("CREATED", objectMapper.readTree(payloads.getAllValues().get(0)).get("operation").asString());
        assertEquals("DELETED", objectMapper.readTree(payloads.getAllValues().get(1)).get("operation").asString());
    }

    @Test
    void getMissingUserReturnsNotFound() throws Exception {
        mockMvc.perform(get("/api/users/9999")).andExpect(status().isNotFound());
    }

    @Test
    void invalidRequestReturnsBadRequest() throws Exception {
        String body = "{\"name\":\"\",\"age\":-1,\"email\":\"bad\"}";

        mockMvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
    }

    private long createUser() throws Exception {
        String body = objectMapper.writeValueAsString(new UserRequest("Pavel", 22, "pavel@example.com"));
        String response = mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("userId").asLong();
    }
}
