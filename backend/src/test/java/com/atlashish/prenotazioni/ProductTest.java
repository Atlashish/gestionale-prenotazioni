package com.atlashish.prenotazioni;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ProductTest extends IntegrationTest {

    private static final String POMADE = """
            {"name": "Pomata", "category": "STYLING", "packaging": "JAR", "sizeLabel": "100 ml",
             "priceCents": 1800, "inStock": true, "active": true}""";

    @Test
    void customersSeeProductsUntilTheAdminHidesThem() throws Exception {
        String created = mvc.perform(json(post("/api/admin/products"), POMADE).with(as(ADMIN)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        mvc.perform(get("/api/public/products")).andExpect(jsonPath("$[0].name").value("Pomata"));

        int id = JsonPath.read(created, "$.id");
        mvc.perform(json(put("/api/admin/products/{id}", id), POMADE.replace("\"active\": true", "\"active\": false"))
                .with(as(ADMIN))).andExpect(status().isOk());
        mvc.perform(get("/api/public/products")).andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get("/api/admin/products").with(as(ADMIN))).andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void onlyTheAdminManagesProducts() throws Exception {
        mvc.perform(json(post("/api/admin/products"), POMADE)).andExpect(status().isUnauthorized());
        mvc.perform(json(post("/api/admin/products"), POMADE).with(as(ANNA_LOGIN))).andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/products").with(as(ANNA_LOGIN))).andExpect(status().isForbidden());
    }

    @Test
    void missingNameIsReported() throws Exception {
        mvc.perform(json(post("/api/admin/products"), POMADE.replace("Pomata", " ")).with(as(ADMIN)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fields.name").exists());
    }
}
