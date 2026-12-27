package com.p3ngSPA.backend.controllers;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import com.p3ngSPA.backend.exception.GlobalExceptionHandler;
import com.p3ngSPA.backend.models.Category;
import com.p3ngSPA.backend.services.CategoryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class CategoryControllerTests {
    @Mock
    private CategoryService categoryService;

    @InjectMocks
    private CategoryController categoryController;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(categoryController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void getCategoriesReturnsList() throws Exception {
        when(categoryService.findAllProducts()).thenReturn(List.of(category(1L, "Books")));

        mockMvc.perform(get("/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Books"));
    }

    @Test
    void getCategoryByIdReturnsCategory() throws Exception {
        when(categoryService.findProductById(1L)).thenReturn(category(1L, "Books"));

        mockMvc.perform(get("/categories/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Books"));
    }

    @Test
    void createCategoryReturnsCreatedCategory() throws Exception {
        when(categoryService.createNewProduct("Books")).thenReturn(category(1L, "Books"));

        mockMvc.perform(post("/categories")
                        .contentType("application/json")
                        .content("{\"name\":\"Books\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Books"));

        verify(categoryService).createNewProduct("Books");
    }

    @Test
    void updateCategoryReturnsUpdatedCategory() throws Exception {
        when(categoryService.updateCategory(org.mockito.ArgumentMatchers.eq(1L), any()))
                .thenReturn(category(1L, "Games"));

        mockMvc.perform(patch("/categories/1")
                        .contentType("application/json")
                        .content("{\"name\":\"Games\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Games"));
    }

    @Test
    void deleteCategoryReturnsNoContent() throws Exception {
        mockMvc.perform(delete("/categories/1"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(categoryService).deleteCategory(1L);
    }

    private static Category category(Long id, String name) {
        Category category = new Category();
        category.setId(id);
        category.setName(name);
        return category;
    }
}
