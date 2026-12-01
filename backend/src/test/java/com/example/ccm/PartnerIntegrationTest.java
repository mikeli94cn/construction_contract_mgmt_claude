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

class PartnerIntegrationTest extends AbstractIntegrationTest {

    private static String admin;
    private static String cm;
    private static String finance;
    private static String viewer;
    private static int seq;

    private void setup() throws Exception {
        if (admin != null) return;
        admin = login("admin", ADMIN_PASSWORD);
        createUser(admin, "cm1", "CONTRACT_MANAGER");
        createUser(admin, "fin1", "FINANCE");
        createUser(admin, "view1", "VIEWER");
        cm = login("cm1", "Passw0rd#1");
        finance = login("fin1", "Passw0rd#1");
        viewer = login("view1", "Passw0rd#1");
    }

    private ResultActions call(MockHttpServletRequestBuilder b, String token, String body) throws Exception {
        b.header("Authorization", "Bearer " + token);
        if (body != null) b.contentType(MediaType.APPLICATION_JSON).content(body);
        return mvc.perform(b);
    }

    private String code() { return "BP" + (++seq) + "-" + System.nanoTime() % 100000; }

    private long create(String token, String code, String taxNo) throws Exception {
        String tax = taxNo == null ? "" : ",\"taxNo\":\"" + taxNo + "\"";
        String body = call(post("/api/v1/partners"), token,
            "{\"code\":\"" + code + "\",\"name\":\"Acme " + code + "\",\"type\":\"CONTRACTOR\"" + tax + "}")
            .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("ACTIVE"))
            .andReturn().getResponse().getContentAsString();
        return json.readTree(body).get("id").asLong();
    }

    private long version(String token, long id) throws Exception {
        return json.readTree(call(get("/api/v1/partners/" + id), token, null)
            .andReturn().getResponse().getContentAsString()).get("version").asLong();
    }

    @Test
    void writeAccessIsLimitedToAdminAndContractManager() throws Exception {
        setup();
        call(post("/api/v1/partners"), viewer, "{\"code\":\"Z\",\"name\":\"n\",\"type\":\"SUPPLIER\"}")
            .andExpect(status().isForbidden());
        call(post("/api/v1/partners"), finance, "{\"code\":\"Z\",\"name\":\"n\",\"type\":\"SUPPLIER\"}")
            .andExpect(status().isForbidden());
        long id = create(cm, code(), null);
        call(get("/api/v1/partners/" + id), viewer, null).andExpect(status().isOk());
    }

    @Test
    void duplicateCodeAndTaxNumberAreRejected() throws Exception {
        setup();
        String c = code();
        String tax = "TAX-" + System.nanoTime();
        create(cm, c, tax);
        call(post("/api/v1/partners"), cm, "{\"code\":\"" + c + "\",\"name\":\"n\",\"type\":\"SUPPLIER\"}")
            .andExpect(status().isUnprocessableEntity());
        call(post("/api/v1/partners"), cm,
            "{\"code\":\"" + code() + "\",\"name\":\"n\",\"type\":\"SUPPLIER\",\"taxNo\":\"" + tax + "\"}")
            .andExpect(status().isUnprocessableEntity());
        // partners without a tax number must not collide with each other
        create(cm, code(), null);
        create(cm, code(), null);
    }

    @Test
    void invalidEmailAndMissingFieldsAreRejected() throws Exception {
        setup();
        call(post("/api/v1/partners"), cm,
            "{\"code\":\"" + code() + "\",\"name\":\"n\",\"type\":\"SUPPLIER\",\"email\":\"nope\"}")
            .andExpect(status().isBadRequest());
        call(post("/api/v1/partners"), cm, "{\"code\":\"" + code() + "\",\"name\":\"n\"}")
            .andExpect(status().isBadRequest());
    }

    @Test
    void updateUsesOptimisticLockingAndTaxUniqueness() throws Exception {
        setup();
        long a = create(cm, code(), "T-A-" + System.nanoTime());
        String taxB = "T-B-" + System.nanoTime();
        long b = create(cm, code(), taxB);
        long v = version(cm, a);
        String upd = "{\"name\":\"Renamed\",\"type\":\"SUPPLIER\",\"version\":" + v + "}";
        call(put("/api/v1/partners/" + a), cm, upd).andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Renamed"));
        call(put("/api/v1/partners/" + a), cm, upd).andExpect(status().isConflict());
        call(put("/api/v1/partners/" + a), cm,
            "{\"name\":\"x\",\"type\":\"SUPPLIER\",\"taxNo\":\"" + taxB + "\",\"version\":" + version(cm, a) + "}")
            .andExpect(status().isUnprocessableEntity());
        call(get("/api/v1/partners/" + b), cm, null).andExpect(status().isOk());
    }

    @Test
    void searchFiltersByTextTypeAndStatus() throws Exception {
        setup();
        String marker = "Zyx" + System.nanoTime();
        call(post("/api/v1/partners"), cm,
            "{\"code\":\"" + code() + "\",\"name\":\"" + marker + " Builders\",\"type\":\"CONSULTANT\"}")
            .andExpect(status().isCreated());
        call(get("/api/v1/partners?q=" + marker.toLowerCase()), viewer, null)
            .andExpect(jsonPath("$.content", hasSize(1)));
        call(get("/api/v1/partners?q=" + marker + "&type=SUPPLIER"), viewer, null)
            .andExpect(jsonPath("$.content", hasSize(0)));
        call(get("/api/v1/partners?q=" + marker + "&status=INACTIVE"), viewer, null)
            .andExpect(jsonPath("$.content", hasSize(0)));
    }

    @Test
    void blacklistingIsAdminOnly() throws Exception {
        setup();
        long id = create(cm, code(), null);
        call(post("/api/v1/partners/" + id + "/status"), cm,
            "{\"status\":\"INACTIVE\",\"version\":" + version(cm, id) + "}")
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("INACTIVE"));
        call(post("/api/v1/partners/" + id + "/status"), cm,
            "{\"status\":\"BLACKLISTED\",\"version\":" + version(cm, id) + "}").andExpect(status().isForbidden());
        call(post("/api/v1/partners/" + id + "/status"), admin,
            "{\"status\":\"BLACKLISTED\",\"version\":" + version(admin, id) + "}")
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("BLACKLISTED"));
        call(post("/api/v1/partners/" + id + "/status"), cm,
            "{\"status\":\"ACTIVE\",\"version\":" + version(cm, id) + "}").andExpect(status().isForbidden());
        call(post("/api/v1/partners/" + id + "/status"), admin,
            "{\"status\":\"BLACKLISTED\",\"version\":" + version(admin, id) + "}")
            .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void bankAccountsAreRestrictedAndUnique() throws Exception {
        setup();
        long id = create(cm, code(), null);
        String acct = "{\"bankName\":\"B\",\"accountNo\":\"6222-0001\",\"accountName\":\"Acme\"}";
        call(get("/api/v1/partners/" + id + "/bank-accounts"), viewer, null).andExpect(status().isForbidden());
        call(post("/api/v1/partners/" + id + "/bank-accounts"), finance, acct).andExpect(status().isCreated());
        call(post("/api/v1/partners/" + id + "/bank-accounts"), cm, acct).andExpect(status().isUnprocessableEntity());
        String list = call(get("/api/v1/partners/" + id + "/bank-accounts"), cm, null)
            .andExpect(jsonPath("$", hasSize(1))).andReturn().getResponse().getContentAsString();
        long accountId = json.readTree(list).get(0).get("id").asLong();
        call(delete("/api/v1/partners/" + id + "/bank-accounts/" + accountId), cm, null).andExpect(status().isNoContent());
        call(get("/api/v1/partners/" + id + "/bank-accounts"), cm, null).andExpect(jsonPath("$", hasSize(0)));
    }
}
