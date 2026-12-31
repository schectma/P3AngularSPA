package com.p3ngSPA.backend.services;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.p3ngSPA.backend.dto.ProductRequest;
import com.p3ngSPA.backend.exception.CategoryNotFoundException;
import com.p3ngSPA.backend.exception.ProductNotFoundException;
import com.p3ngSPA.backend.models.Category;
import com.p3ngSPA.backend.models.Product;
import com.p3ngSPA.backend.repository.CategoryRepository;
import com.p3ngSPA.backend.repository.ListingRepository;
import com.p3ngSPA.backend.repository.ProductRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductService {
    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final ListingRepository listingRepository;

    public List<Product> findAllProducts(){
        return productRepository.findAll();
    }

    public Product findProductById(Long id){
        return productRepository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException(id));
    }

    @Transactional
    public Product createNewProduct(ProductRequest req, Long categoryId){
        Category category = categoryRepository.findById(categoryId)
                            .orElseThrow(() -> new CategoryNotFoundException(categoryId));
        Product product = new Product();
        product.setCategory(category);
        product.setName(req.name());

        Product saved = productRepository.saveAndFlush(product);
        return saved;
    }

    @Transactional
    public Product updateProduct(Long id, ProductRequest req){
        Product product = productRepository.findById(id)
                            .orElseThrow(() -> new ProductNotFoundException(id));
        if(req.categoryId() != null){
            Category category = categoryRepository.findById(req.categoryId())
                                .orElseThrow(() -> new CategoryNotFoundException(id));
            product.setCategory(category);
        }
        if(req.name() != null)
            product.setName(req.name());
        return productRepository.saveAndFlush(product);
    }

    @Transactional
    public void deleteProduct(Long id){
        if(!productRepository.existsById(id)){
            throw new ProductNotFoundException(id);
        }
        productRepository.deleteById(id);
    }

    @Transactional
    public void clearListings(Long productId) {
        listingRepository.deleteByProductId(productId);
    }
}
