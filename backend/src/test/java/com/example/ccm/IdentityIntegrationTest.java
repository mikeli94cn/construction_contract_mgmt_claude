package com.example.ccm;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class IdentityIntegrationTest extends AbstractIntegrationTest {

    @Test
    void loginRejectsBadPassword() throws Exception {
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"admin\",\"password\":\"wrong\"}"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void userDirectoryIsAvailableToAnyUserAndHidesSensitiveFields() throws Exception {
        String admin = login("admin", ADMIN_PASSWORD);
        createUser(admin, "dirviewer", "VIEWER");
        String token = login("dirviewer", "Passw0rd#1");
        mvc.perform(get("/api/v1/user-directory").header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[?(@.username=='dirviewer')]").exists())
            .andExpect(jsonPath("$[0].passwordHash").doesNotExist())
            .andExpect(jsonPath("$[0].roles").doesNotExist());
        mvc.perform(get("/api/v1/user-directory")).andExpect(status().isUnauthorized());
    }

    @Test
    void protectedEndpointRequiresToken() throws Exception {
        mvc.perform(get("/api/v1/users")).andExpect(status().isUnauthorized());
    }

    @Test
    void adminCanCreateUserAndNonAdminIsForbidden() throws Exception {
        String admin = login("admin", ADMIN_PASSWORD);
        mvc.perform(post("/api/v1/users").header("Authorization", "Bearer " + admin)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"viewer1\",\"password\":\"Viewer#1234\",\"fullName\":\"V One\",\"roles\":[\"VIEWER\"]}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.roles[0]").value("VIEWER"));

        mvc.perform(post("/api/v1/users").header("Authorization", "Bearer " + admin)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"viewer1\",\"password\":\"Viewer#1234\",\"fullName\":\"Dup\"}"))
            .andExpect(status().isUnprocessableEntity());

        String viewer = login("viewer1", "Viewer#1234");
        mvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + viewer))
            .andExpect(status().isOk()).andExpect(jsonPath("$.username").value("viewer1"));
        mvc.perform(get("/api/v1/users").header("Authorization", "Bearer " + viewer))
            .andExpect(status().isForbidden());
    }
}
