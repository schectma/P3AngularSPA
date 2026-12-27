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

import com.p3ngSPA.backend.models.Category;
import com.p3ngSPA.backend.models.Product;
import com.p3ngSPA.backend.services.ProductService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class ProductControllerTests {
    @Mock
    private ProductService productService;

    @InjectMocks
    private ProductController productController;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(productController).build();
    }

    @Test
    void getProductsReturnsList() throws Exception {
        when(productService.findAllProducts()).thenReturn(List.of(product(1L, "Novel")));

        mockMvc.perform(get("/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Novel"));
    }

    @Test
    void getProductByIdReturnsProduct() throws Exception {
        when(productService.findProductById(1L)).thenReturn(product(1L, "Novel"));

        mockMvc.perform(get("/products/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Novel"));
    }

    @Test
    void createProductUsesCategoryQueryParameter() throws Exception {
        when(productService.createNewProduct(any(), org.mockito.ArgumentMatchers.eq(2L)))
                .thenReturn(product(1L, "Novel"));

        mockMvc.perform(post("/products")
                        .param("categoryId", "2")
                        .contentType("application/json")
                        .content("{\"name\":\"Novel\",\"categoryId\":2}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Novel"));

        verify(productService).createNewProduct(any(), org.mockito.ArgumentMatchers.eq(2L));
    }

    @Test
    void updateProductReturnsUpdatedProduct() throws Exception {
        when(productService.updateProduct(org.mockito.ArgumentMatchers.eq(1L), any()))
                .thenReturn(product(1L, "Updated novel"));

        mockMvc.perform(patch("/products/1")
                        .contentType("application/json")
                        .content("{\"name\":\"Updated novel\",\"categoryId\":2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated novel"));
    }

    @Test
    void deleteProductReturnsNoContent() throws Exception {
        mockMvc.perform(delete("/products/1"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(productService).deleteProduct(1L);
    }

    private static Product product(Long id, String name) {
        Category category = new Category();
        category.setId(2L);
        category.setName("Books");
        Product product = new Product();
        product.setId(id);
        product.setName(name);
        product.setCategory(category);
        return product;
    }
}
