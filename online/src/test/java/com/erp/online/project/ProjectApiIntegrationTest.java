package com.erp.online.project;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class ProjectApiIntegrationTest {
    @Autowired private MockMvc mvc;
    @Autowired private JdbcTemplate jdbc;

    @Test
    void listsProjectsAndLoadsDetailWithBusinessTableSummaries() throws Exception {
        Long projectId = jdbc.queryForObject("SELECT TOP (1) Project_ID FROM dbo.M_Project ORDER BY Project_ID DESC", Long.class);
        mvc.perform(get("/api/projects").param("size", "1"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content").isArray());
        mvc.perform(get("/api/projects/{projectId}/detail", projectId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.project.projectId").value(projectId))
            .andExpect(jsonPath("$.quantitySummary.orderedQuantity").isNumber())
            .andExpect(jsonPath("$.tabs.length()").value(5));
        mvc.perform(get("/api/metadata/layouts/PROJECT_LIST"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.definition.layoutKey").value("PROJECT_LIST"));
        mvc.perform(get("/api/metadata/layouts/PROJECT_DETAIL"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.definition.layoutKey").value("PROJECT_DETAIL"));
    }
}
