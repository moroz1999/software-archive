package com.archive.backend.publicapi.web;

import static com.archive.backend.publicapi.PublicApiRows.GAMES;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.archive.backend.IntegrationTest;
import com.archive.backend.publicapi.PublicApiRows;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

/** The tree of categories, as the public API gives it: the tree the migrations bring. */
@IntegrationTest
class PublicCategoriesIT {

    private static final UUID ADVENTURE = UUID.fromString("b5e37aaa-60ea-52fe-a587-c399dab174d5");

    @Autowired
    private MockMvc mvc;

    @Test
    void givesTheWholeTreeInItsOrderWithNamesInEveryLanguage() throws Exception {
        mvc.perform(get("/api/public/v1/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(GAMES.toString()))
                .andExpect(jsonPath("$[0].names.en").value("Games"))
                .andExpect(jsonPath("$[0].names.ru").value("Игры"))
                .andExpect(jsonPath("$[0].children[0].id").value(ADVENTURE.toString()))
                .andExpect(jsonPath("$[0].children[0].names.en").value("Adventure"));
    }

    @Test
    void givesACategoryWithItsParentAndItsSubcategories() throws Exception {
        mvc.perform(get("/api/public/v1/categories/{id}", ADVENTURE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(ADVENTURE.toString()))
                .andExpect(jsonPath("$.names.en").value("Adventure"))
                .andExpect(jsonPath("$.parentId").value(GAMES.toString()));

        mvc.perform(get("/api/public/v1/categories/{id}", GAMES))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.parentId").value(nullValue()))
                .andExpect(jsonPath("$.children[*].id").value(hasItem(ADVENTURE.toString())));
    }

    @Test
    void answersNotFoundForACategoryTheArchiveDoesNotHave() throws Exception {
        mvc.perform(get("/api/public/v1/categories/{id}", PublicApiRows.id("00b5", 99)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("category.not-found"));
    }

    @Test
    void refusesAnIdThatIsNoId() throws Exception {
        mvc.perform(get("/api/public/v1/categories/{id}", "games")).andExpect(status().isBadRequest());
    }
}
