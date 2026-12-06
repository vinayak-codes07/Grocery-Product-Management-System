package com.grocery.productmanagement.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class ProductControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    private static String json(String name, String category, String price, String qty) {
        return String.format("{\"productName\":\"%s\",\"category\":\"%s\",\"price\":%s,\"quantity\":%s}",
                name, category, price, qty);
    }

    @Test
    void crudLifecycle() throws Exception {
        String location = mockMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("Test Item", "Dairy", "12.50", "3")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.lowStock", is(true)))
                .andReturn().getResponse().getHeader("Location");

        mockMvc.perform(get(location))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.productName", is("Test Item")));

        mockMvc.perform(put(location)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("Test Item", "Dairy", "15.00", "50")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity", is(50)))
                .andExpect(jsonPath("$.lowStock", is(false)));

        mockMvc.perform(delete(location)).andExpect(status().isNoContent());
        mockMvc.perform(get(location)).andExpect(status().isNotFound());
    }

    @Test
    void rejectsInvalidPriceAndQuantity() throws Exception {
        mockMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("Bad", "Cat", "0", "-1")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.price").exists())
                .andExpect(jsonPath("$.fieldErrors.quantity").exists());
    }

    @Test
    void categoryReportIsCaseInsensitive() throws Exception {
        mockMvc.perform(get("/api/v1/products/reports/category").param("category", "dAiRy"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].category", is("Dairy")));
    }

    @Test
    void priceReportReturnsOnlyItemsAtOrAboveMinimum() throws Exception {
        mockMvc.perform(get("/api/v1/products/reports/price").param("minPrice", "600"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].productName", is("Basmati Rice 5kg")));
    }

    @Test
    void topStockReturnsRequestedNumberSortedDescending() throws Exception {
        mockMvc.perform(get("/api/v1/products/reports/top-stock").param("limit", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].productName", is("Full Cream Milk 1L")));
    }

    @Test
    void categoriesEndpointReturnsTheFixedList() throws Exception {
        mockMvc.perform(get("/api/v1/products/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(10)))
                .andExpect(jsonPath("$[0]", is("Bakery")));
    }

    @Test
    void rejectsCategoryOutsideTheList() throws Exception {
        mockMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("Phone", "Electronics", "100.00", "5")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void reportsValidateParameters() throws Exception {
        mockMvc.perform(get("/api/v1/products/reports/price")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/v1/products/reports/top-stock").param("limit", "0"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/v1/products/reports/price").param("minPrice", "abc"))
                .andExpect(status().isBadRequest());
    }
}
