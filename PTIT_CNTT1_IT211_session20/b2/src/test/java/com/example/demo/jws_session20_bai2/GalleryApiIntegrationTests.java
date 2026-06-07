package com.example.demo.jws_session20_bai2;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.stream.StreamSupport;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
class GalleryApiIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void adminCanSeeAllArtworks() throws Exception {
        JsonNode tokens = login("admin", "admin123");
        JsonNode artworks = getArtworks(tokens.get("accessToken").asText());

        assertThat(artworks).hasSize(5);
    }

    @Test
    void artistSeesPublicArtworksAndOwnHiddenArtwork() throws Exception {
        JsonNode tokens = login("alice", "artist123");
        JsonNode artworks = getArtworks(tokens.get("accessToken").asText());

        List<String> titles = StreamSupport.stream(artworks.spliterator(), false)
                .map(artwork -> artwork.get("title").asText())
                .toList();

        assertThat(titles).containsAll(List.of("Morning Gallery", "Private Sketchbook", "Open Marble"));
        assertThat(titles).doesNotContain("Closed Installation", "Curator Draft");
    }

    @Test
    void missingAccessTokenReturnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/gallery/artworks"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void logoutRevokesOldAccessToken() throws Exception {
        JsonNode tokens = login("alice", "artist123");
        String accessToken = tokens.get("accessToken").asText();
        String refreshToken = tokens.get("refreshToken").asText();

        mockMvc.perform(post("/api/gallery/auth/logout")
                        .header(HttpHeaders.AUTHORIZATION, bearer(accessToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + refreshToken + "\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/gallery/artworks")
                        .header(HttpHeaders.AUTHORIZATION, bearer(accessToken)))
                .andExpect(status().isUnauthorized());
    }

    private JsonNode login(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/gallery/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn();

        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private JsonNode getArtworks(String accessToken) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/gallery/artworks")
                        .header(HttpHeaders.AUTHORIZATION, bearer(accessToken)))
                .andExpect(status().isOk())
                .andReturn();

        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
