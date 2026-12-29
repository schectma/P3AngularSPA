package com.p3ngSPA.backend.services;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.p3ngSPA.backend.dto.CategoryRequest;
import com.p3ngSPA.backend.exception.CategoryNotFoundException;
import com.p3ngSPA.backend.models.Category;
import com.p3ngSPA.backend.repository.CategoryRepository;
import com.p3ngSPA.backend.repository.ProductRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CategoryService {
    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;

    public List<Category> findAllProducts(){
        return categoryRepository.findAll();
    }

    public Category findProductById(Long id){
        return categoryRepository.findById(id)
                .orElseThrow(() -> new CategoryNotFoundException(id));
    }

    @Transactional
    public Category createNewProduct(String name){
        Category category = new Category();
        category.setName(name);

        Category saved = categoryRepository.saveAndFlush(category);
        return saved;
    }

    @Transactional
    public Category updateCategory(Long id, CategoryRequest req){
        Category category = categoryRepository.findById(id)
                            .orElseThrow(() -> new CategoryNotFoundException(id));
        category.setName(req.name());
        return categoryRepository.saveAndFlush(category);
    }

    @Transactional
    public void deleteCategory(Long id){
        if(!categoryRepository.existsById(id)){
            throw new CategoryNotFoundException(id);
        }
        categoryRepository.deleteById(id);
    }

    @Transactional
    public void clearProducts(Long categoryId) {
        productRepository.deleteByCategoryId(categoryId);
    }
}
