package com.p3ngSPA.backend.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import com.p3ngSPA.backend.dto.CategoryRequest;
import com.p3ngSPA.backend.exception.CategoryNotFoundException;
import com.p3ngSPA.backend.models.Category;
import com.p3ngSPA.backend.repository.CategoryRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTests {
    @Mock
    private CategoryRepository categoryRepository;

    @InjectMocks
    private CategoryService categoryService;

    @Test
    void findAllProductsReturnsRepositoryResults() {
        List<Category> categories = List.of(category(1L, "Books"));
        when(categoryRepository.findAll()).thenReturn(categories);

        assertSame(categories, categoryService.findAllProducts());
    }

    @Test
    void findProductByIdReturnsCategory() {
        Category expected = category(1L, "Books");
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(expected));

        assertSame(expected, categoryService.findProductById(1L));
    }

    @Test
    void findProductByIdThrowsWhenMissing() {
        when(categoryRepository.findById(42L)).thenReturn(Optional.empty());

        assertThrows(CategoryNotFoundException.class, () -> categoryService.findProductById(42L));
    }

    @Test
    void createNewProductSavesCategoryWithRequestedName() {
        when(categoryRepository.saveAndFlush(any(Category.class))).thenAnswer(invocation -> {
            Category saved = invocation.getArgument(0);
            saved.setId(3L);
            return saved;
        });

        Category saved = categoryService.createNewProduct("Games");

        assertEquals(3L, saved.getId());
        assertEquals("Games", saved.getName());
        verify(categoryRepository).saveAndFlush(any(Category.class));
    }

    @Test
    void updateCategoryChangesAndSavesName() {
        Category existing = category(1L, "Old");
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(categoryRepository.saveAndFlush(existing)).thenReturn(existing);

        Category updated = categoryService.updateCategory(1L, new CategoryRequest("New"));

        assertSame(existing, updated);
        assertEquals("New", updated.getName());
        verify(categoryRepository).saveAndFlush(existing);
    }

    @Test
    void deleteCategoryDeletesExistingCategory() {
        when(categoryRepository.existsById(1L)).thenReturn(true);

        categoryService.deleteCategory(1L);

        verify(categoryRepository).deleteById(1L);
    }

    @Test
    void deleteCategoryThrowsWhenMissing() {
        when(categoryRepository.existsById(42L)).thenReturn(false);

        assertThrows(CategoryNotFoundException.class, () -> categoryService.deleteCategory(42L));
    }

    private static Category category(Long id, String name) {
        Category category = new Category();
        category.setId(id);
        category.setName(name);
        return category;
    }
}
