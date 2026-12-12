package com.dsu.plugin_catalog;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ApiFailureTest {

    @Autowired
    private MockMvc mvc;

    private static String basic(String username) {
        String pair = username + ":" + username + "1234";
        return "Basic " + Base64.getEncoder()
                .encodeToString(pair.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void noLoginCannotCreateReview() throws Exception {
        mvc.perform(post("/api/plugins/3/reviews")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        { "rating": 8, "comment": "A useful plugin for work." }
                        """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("login required"));
    }

    @Test
    void userCannotCreatePlugin() throws Exception {
        mvc.perform(post("/api/plugins")
                .header("Authorization", basic("mina"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(pluginBody("New Plugin")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("admin role required"));
    }

    @Test
    void invalidReviewBodyIs400() throws Exception {
        mvc.perform(post("/api/plugins/999/reviews")
                .header("Authorization", basic("mina"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{ \"rating\": 11 }"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("must be less than or equal to 10"));
    }

    @Test
    void lowRatingNeedsLongComment() throws Exception {
        mvc.perform(post("/api/plugins/3/reviews")
                .header("Authorization", basic("mina"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        { "rating": 1, "comment": "too short" }
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(
                        "a rating of 1 or 2 needs a comment of at least 20 characters"));
    }

    @Test
    void deprecatedPluginRefusesReview() throws Exception {
        mvc.perform(post("/api/plugins/4/reviews")
                .header("Authorization", basic("mina"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        { "rating": 8, "comment": "An acceptable comment." }
                        """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(
                        "plugin 4 is deprecated and no longer accepts reviews"));
    }

    @Test
    void duplicateReviewIs409() throws Exception {
        mvc.perform(post("/api/plugins/1/reviews")
                .header("Authorization", basic("mina"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        { "rating": 8, "comment": "A useful plugin for work." }
                        """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("you have already reviewed plugin 1"));
    }

    @Test
    void anotherUserCannotReadReview() throws Exception {
        mvc.perform(get("/api/reviews/1")
                .header("Authorization", basic("omar")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("review 1 belongs to another user"));
    }

    @Test
    void adminCannotUpdateAnotherUsersReview() throws Exception {
        mvc.perform(put("/api/reviews/1")
                .header("Authorization", basic("admin"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        { "rating": 1, "comment": "short" }
                        """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("review 1 belongs to another user"));
    }

    @Test
    void updateChecksRuleBBeforeDeprecatedRuleA() throws Exception {
        mvc.perform(put("/api/reviews/3")
                .header("Authorization", basic("mina"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        { "rating": 1, "comment": "short" }
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(
                        "a rating of 1 or 2 needs a comment of at least 20 characters"));
    }

    @Test
    void updateRefusesDeprecatedPlugin() throws Exception {
        mvc.perform(put("/api/reviews/3")
                .header("Authorization", basic("mina"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        { "rating": 8, "comment": "An acceptable comment." }
                        """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(
                        "plugin 4 is deprecated and no longer accepts reviews"));
    }

    @Test
    void pluginWithReviewsCannotBeDeleted() throws Exception {
        mvc.perform(delete("/api/plugins/1")
                .header("Authorization", basic("admin")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Plugin 1 has reviews"));
    }

    private static String pluginBody(String name) {
        return """
                { "name": "%s", "author": "someone", "description": "A small plugin.",
                  "type": "WIDGET", "releasedOn": "2026-11-01", "deprecated": false }
                """.formatted(name);
    }
}
