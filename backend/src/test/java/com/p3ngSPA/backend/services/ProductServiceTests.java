package com.p3ngSPA.backend.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import com.p3ngSPA.backend.dto.ProductRequest;
import com.p3ngSPA.backend.exception.CategoryNotFoundException;
import com.p3ngSPA.backend.exception.ProductNotFoundException;
import com.p3ngSPA.backend.models.Category;
import com.p3ngSPA.backend.models.Product;
import com.p3ngSPA.backend.repository.CategoryRepository;
import com.p3ngSPA.backend.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ProductServiceTests {
    @Mock
    private ProductRepository productRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @InjectMocks
    private ProductService productService;

    @Test
    void findAllProductsReturnsRepositoryResults() {
        List<Product> products = List.of(product(1L, "Novel", category(2L, "Books")));
        when(productRepository.findAll()).thenReturn(products);

        assertSame(products, productService.findAllProducts());
    }

    @Test
    void findProductByIdReturnsProduct() {
        Product expected = product(1L, "Novel", category(2L, "Books"));
        when(productRepository.findById(1L)).thenReturn(Optional.of(expected));

        assertSame(expected, productService.findProductById(1L));
    }

    @Test
    void findProductByIdThrowsWhenMissing() {
        when(productRepository.findById(42L)).thenReturn(Optional.empty());

        assertThrows(ProductNotFoundException.class, () -> productService.findProductById(42L));
    }

    @Test
    void createNewProductAssociatesCategoryAndSaves() {
        Category category = category(2L, "Books");
        when(categoryRepository.findById(2L)).thenReturn(Optional.of(category));
        when(productRepository.saveAndFlush(any(Product.class))).thenAnswer(invocation -> {
            Product saved = invocation.getArgument(0);
            saved.setId(5L);
            return saved;
        });

        Product saved = productService.createNewProduct(new ProductRequest("Novel", 2L), 2L);

        assertEquals(5L, saved.getId());
        assertEquals("Novel", saved.getName());
        assertSame(category, saved.getCategory());
    }

    @Test
    void createNewProductThrowsWhenCategoryMissing() {
        when(categoryRepository.findById(2L)).thenReturn(Optional.empty());

        assertThrows(CategoryNotFoundException.class,
                () -> productService.createNewProduct(new ProductRequest("Novel", 2L), 2L));
    }

    @Test
    void updateProductChangesOnlyProvidedFields() {
        Category oldCategory = category(2L, "Books");
        Category newCategory = category(3L, "Comics");
        Product existing = product(5L, "Novel", oldCategory);
        when(productRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(categoryRepository.findById(3L)).thenReturn(Optional.of(newCategory));
        when(productRepository.saveAndFlush(existing)).thenReturn(existing);

        Product updated = productService.updateProduct(5L, new ProductRequest("Graphic novel", 3L));

        assertSame(existing, updated);
        assertEquals("Graphic novel", updated.getName());
        assertSame(newCategory, updated.getCategory());
    }

    @Test
    void updateProductPreservesFieldsWhenPatchValuesAreNull() {
        Category oldCategory = category(2L, "Books");
        Product existing = product(5L, "Novel", oldCategory);
        when(productRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(productRepository.saveAndFlush(existing)).thenReturn(existing);

        productService.updateProduct(5L, new ProductRequest(null, null));

        assertEquals("Novel", existing.getName());
        assertSame(oldCategory, existing.getCategory());
    }

    @Test
    void deleteProductDeletesExistingProduct() {
        when(productRepository.existsById(5L)).thenReturn(true);

        productService.deleteProduct(5L);

        verify(productRepository).deleteById(5L);
    }

    @Test
    void deleteProductThrowsWhenMissing() {
        when(productRepository.existsById(42L)).thenReturn(false);

        assertThrows(ProductNotFoundException.class, () -> productService.deleteProduct(42L));
    }

    private static Category category(Long id, String name) {
        Category category = new Category();
        category.setId(id);
        category.setName(name);
        return category;
    }

    private static Product product(Long id, String name, Category category) {
        Product product = new Product();
        product.setId(id);
        product.setName(name);
        product.setCategory(category);
        return product;
    }
}
