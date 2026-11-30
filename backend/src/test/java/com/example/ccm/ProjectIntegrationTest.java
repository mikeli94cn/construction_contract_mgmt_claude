package com.example.ccm;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

class ProjectIntegrationTest extends AbstractIntegrationTest {

    private static String admin;
    private static String pm;
    private static String pm2;
    private static String outsider;
    private static long pmId;
    private static long pm2Id;
    private static long outsiderId;
    private static int seq;

    private void setup() throws Exception {
        if (admin != null) return;
        admin = login("admin", ADMIN_PASSWORD);
        pmId = createUser(admin, "pm1", "PROJECT_MANAGER");
        pm2Id = createUser(admin, "pm2", "PROJECT_MANAGER");
        outsiderId = createUser(admin, "outsider", "VIEWER");
        pm = login("pm1", "Passw0rd#1");
        pm2 = login("pm2", "Passw0rd#1");
        outsider = login("outsider", "Passw0rd#1");
    }

    private ResultActions call(MockHttpServletRequestBuilder b, String token, String body) throws Exception {
        b.header("Authorization", "Bearer " + token);
        if (body != null) b.contentType(MediaType.APPLICATION_JSON).content(body);
        return mvc.perform(b);
    }

    private long createProject(String token, String code, String budget) throws Exception {
        String body = call(post("/api/v1/projects"), token,
            "{\"code\":\"" + code + "\",\"name\":\"Project " + code + "\",\"budget\":" + budget + "}")
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(body).get("id").asLong();
    }

    private String uniqueCode() { return "P" + (++seq) + "-" + System.nanoTime() % 100000; }

    private long version(String token, long id) throws Exception {
        String body = call(get("/api/v1/projects/" + id), token, null).andReturn().getResponse().getContentAsString();
        return json.readTree(body).get("version").asLong();
    }

    @Test
    void creatorBecomesManagerAndBudgetKeepsExactDecimal() throws Exception {
        setup();
        long id = createProject(pm, uniqueCode(), "1234567.89");
        call(get("/api/v1/projects/" + id), pm, null)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.budget").value(1234567.89))
            .andExpect(jsonPath("$.status").value("PLANNING"));
        call(get("/api/v1/projects/" + id + "/members"), pm, null)
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].projectRole").value("MANAGER"));
    }

    @Test
    void onlyAdminOrProjectManagerRoleCanCreate() throws Exception {
        setup();
        call(post("/api/v1/projects"), outsider, "{\"code\":\"X1\",\"name\":\"n\",\"budget\":1}")
            .andExpect(status().isForbidden());
    }

    @Test
    void invalidInputIsRejected() throws Exception {
        setup();
        String code = uniqueCode();
        createProject(pm, code, "10.00");
        call(post("/api/v1/projects"), pm, "{\"code\":\"" + code + "\",\"name\":\"dup\",\"budget\":1}")
            .andExpect(status().isUnprocessableEntity());
        call(post("/api/v1/projects"), pm, "{\"code\":\"" + uniqueCode() + "\",\"name\":\"neg\",\"budget\":-1}")
            .andExpect(status().isBadRequest());
        call(post("/api/v1/projects"), pm, "{\"code\":\"" + uniqueCode()
            + "\",\"name\":\"dates\",\"budget\":1,\"startDate\":\"2026-05-01\",\"endDate\":\"2026-04-01\"}")
            .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void nonMembersCannotSeeProjectButAdminCan() throws Exception {
        setup();
        long id = createProject(pm, uniqueCode(), "5");
        call(get("/api/v1/projects/" + id), pm2, null).andExpect(status().isForbidden());
        call(get("/api/v1/projects/" + id + "/members"), pm2, null).andExpect(status().isForbidden());
        call(get("/api/v1/projects/" + id), admin, null).andExpect(status().isOk());

        String list = call(get("/api/v1/projects?size=100"), pm2, null).andReturn().getResponse().getContentAsString();
        org.junit.jupiter.api.Assertions.assertFalse(list.contains("\"id\":" + id + ","));
        call(get("/api/v1/projects?size=100"), pm, null).andExpect(jsonPath("$.content[?(@.id==" + id + ")]").exists());
    }

    @Test
    void membershipRolesControlWriteAccess() throws Exception {
        setup();
        long id = createProject(pm, uniqueCode(), "5");
        call(put("/api/v1/projects/" + id + "/members"), pm,
            "{\"userId\":" + pm2Id + ",\"projectRole\":\"MEMBER\"}").andExpect(status().isOk());
        call(put("/api/v1/projects/" + id + "/members"), pm2,
            "{\"userId\":" + outsiderId + ",\"projectRole\":\"VIEWER\"}").andExpect(status().isForbidden());

        long v = version(pm2, id);
        String upd = "{\"name\":\"Renamed\",\"budget\":7.50,\"version\":" + v + "}";
        call(put("/api/v1/projects/" + id), pm2, upd).andExpect(status().isForbidden());

        call(put("/api/v1/projects/" + id + "/members"), pm,
            "{\"userId\":" + pm2Id + ",\"projectRole\":\"MANAGER\"}").andExpect(status().isOk());
        call(put("/api/v1/projects/" + id), pm2, upd)
            .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Renamed"));
    }

    @Test
    void staleVersionIsRejectedWithConflict() throws Exception {
        setup();
        long id = createProject(pm, uniqueCode(), "5");
        long v = version(pm, id);
        call(put("/api/v1/projects/" + id), pm, "{\"name\":\"A\",\"budget\":1,\"version\":" + v + "}")
            .andExpect(status().isOk());
        call(put("/api/v1/projects/" + id), pm, "{\"name\":\"B\",\"budget\":1,\"version\":" + v + "}")
            .andExpect(status().isConflict());
    }

    @Test
    void statusTransitionsAreEnforced() throws Exception {
        setup();
        long id = createProject(pm, uniqueCode(), "5");
        call(post("/api/v1/projects/" + id + "/status"), pm,
            "{\"status\":\"COMPLETED\",\"version\":" + version(pm, id) + "}").andExpect(status().isUnprocessableEntity());
        call(post("/api/v1/projects/" + id + "/status"), pm,
            "{\"status\":\"CANCELLED\",\"version\":" + version(pm, id) + "}")
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED"));
        call(put("/api/v1/projects/" + id), pm,
            "{\"name\":\"x\",\"budget\":1,\"version\":" + version(pm, id) + "}").andExpect(status().isUnprocessableEntity());
    }

    @Test
    void lastManagerCannotBeRemovedOrDemoted() throws Exception {
        setup();
        long id = createProject(pm, uniqueCode(), "5");
        call(delete("/api/v1/projects/" + id + "/members/" + pmId), pm, null).andExpect(status().isUnprocessableEntity());
        call(put("/api/v1/projects/" + id + "/members"), pm,
            "{\"userId\":" + pmId + ",\"projectRole\":\"VIEWER\"}").andExpect(status().isUnprocessableEntity());
        call(put("/api/v1/projects/" + id + "/members"), pm,
            "{\"userId\":" + pm2Id + ",\"projectRole\":\"MANAGER\"}").andExpect(status().isOk());
        call(delete("/api/v1/projects/" + id + "/members/" + pmId), pm, null).andExpect(status().isNoContent());
    }
}
