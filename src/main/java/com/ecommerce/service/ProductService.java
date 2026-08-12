//package com.ecommerce.service;
//
//import com.ecommerce.dto.ProductRequest;
//import com.ecommerce.dto.ProductResponse;
//import com.ecommerce.entity.Category;
//import com.ecommerce.entity.Product;
//import com.ecommerce.exception.ResourceNotFoundException;
//import com.ecommerce.mapper.ProductMapper;
//import com.ecommerce.repository.CategoryRepository;
//import com.ecommerce.repository.ProductRepository;
//import jakarta.persistence.criteria.Predicate;
//import lombok.RequiredArgsConstructor;
//import org.springframework.cache.annotation.CacheEvict;
//import org.springframework.cache.annotation.Cacheable;
//import org.springframework.data.domain.Page;
//import org.springframework.data.domain.Pageable;
//import org.springframework.data.jpa.domain.Specification;
//import org.springframework.stereotype.Service;
//import org.springframework.transaction.annotation.Transactional;
//
//import java.math.BigDecimal;
//import java.util.ArrayList;
//import java.util.List;
//
//@Service
//@RequiredArgsConstructor
//@Transactional(readOnly = true)
//public class ProductService {
//
//    private final ProductRepository productRepository;
//    private final CategoryRepository categoryRepository;
//    private final ProductMapper productMapper;
//
//    public Page<ProductResponse> search(String keyword, Long categoryId,
//                                         BigDecimal minPrice, BigDecimal maxPrice,
//                                         Pageable pageable) {
//        Specification<Product> spec = buildSpecification(keyword, categoryId, minPrice, maxPrice);
//        return productRepository.findAll(spec, pageable).map(productMapper::toResponse);
//    }
//
////    @Cacheable(value = "products", key = "#id")
//    public ProductResponse getById(Long id) {
//        Product product = productRepository.findById(id)
//                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
//        return productMapper.toResponse(product);
//    }
//
//    @CacheEvict(value = "products", allEntries = true)
//    public ProductResponse create(ProductRequest request) {
//        Category category = categoryRepository.findById(request.getCategoryId())
//                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + request.getCategoryId()));
//
//        Product product = Product.builder()
//                .name(request.getName())
//                .description(request.getDescription())
//                .price(request.getPrice())
//                .stock(request.getStock())
//                .imageUrl(request.getImageUrl())
//                .category(category)
//                .build();
//
//        return productMapper.toResponse(productRepository.save(product));
//    }
//
//    @CacheEvict(value = "products", allEntries = true)
//    public ProductResponse update(Long id, ProductRequest request) {
//        Product product = productRepository.findById(id)
//                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
//        Category category = categoryRepository.findById(request.getCategoryId())
//                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + request.getCategoryId()));
//
//        product.setName(request.getName());
//        product.setDescription(request.getDescription());
//        product.setPrice(request.getPrice());
//        product.setStock(request.getStock());
//        product.setImageUrl(request.getImageUrl());
//        product.setCategory(category);
//
//        return productMapper.toResponse(productRepository.save(product));
//    }
//
//    @CacheEvict(value = "products", allEntries = true)
//    public void delete(Long id) {
//        Product product = productRepository.findById(id)
//                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
//        // Soft delete keeps historical OrderItem snapshots valid
//        product.setActive(false);
//        productRepository.save(product);
//    }
//
//    private Specification<Product> buildSpecification(String keyword, Long categoryId,
//                                                        BigDecimal minPrice, BigDecimal maxPrice) {
//        return (root, query, cb) -> {
//            List<Predicate> predicates = new ArrayList<>();
//            predicates.add(cb.isTrue(root.get("active")));
//
//            if (keyword != null && !keyword.isBlank()) {
//                String pattern = "%" + keyword.toLowerCase() + "%";
//                predicates.add(cb.or(
//                        cb.like(cb.lower(root.get("name")), pattern),
//                        cb.like(cb.lower(root.get("description")), pattern)
//                ));
//            }
//            if (categoryId != null) {
//                predicates.add(cb.equal(root.get("category").get("id"), categoryId));
//            }
//            if (minPrice != null) {
//                predicates.add(cb.greaterThanOrEqualTo(root.get("price"), minPrice));
//            }
//            if (maxPrice != null) {
//                predicates.add(cb.lessThanOrEqualTo(root.get("price"), maxPrice));
//            }
//            return cb.and(predicates.toArray(new Predicate[0]));
//        };
//    }
//}


package com.ecommerce.service;

import com.ecommerce.dto.ProductRequest;
import com.ecommerce.dto.ProductResponse;
import com.ecommerce.entity.Category;
import com.ecommerce.entity.Product;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.mapper.ProductMapper;
import com.ecommerce.repository.CategoryRepository;
import com.ecommerce.repository.ProductRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final ProductMapper productMapper;

    public Page<ProductResponse> search(
            String keyword,
            Long categoryId,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            Pageable pageable) {

        Specification<Product> spec =
                buildSpecification(keyword, categoryId, minPrice, maxPrice);

        return productRepository.findAll(spec, pageable)
                .map(productMapper::toResponse);
    }

    public ProductResponse getById(Long id) {

        Product product = productRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Product not found with id: " + id));

        return productMapper.toResponse(product);
    }

    @Transactional
    public ProductResponse create(ProductRequest request) {

        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Category not found with id: " + request.getCategoryId()));

        Product product = Product.builder()
                .name(request.getName())
                .description(request.getDescription())
                .price(request.getPrice())
                .stock(request.getStock())
                .imageUrl(request.getImageUrl())
                .category(category)
                .build();

        return productMapper.toResponse(productRepository.save(product));
    }

    @Transactional
    public ProductResponse update(Long id, ProductRequest request) {

        Product product = productRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Product not found with id: " + id));

        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Category not found with id: " + request.getCategoryId()));

        product.setName(request.getName());
        product.setDescription(request.getDescription());
        product.setPrice(request.getPrice());
        product.setStock(request.getStock());
        product.setImageUrl(request.getImageUrl());
        product.setCategory(category);

        return productMapper.toResponse(productRepository.save(product));
    }

    @Transactional
    public void delete(Long id) {

        Product product = productRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Product not found with id: " + id));

        // Soft delete
        product.setActive(false);
        productRepository.save(product);
    }

    private Specification<Product> buildSpecification(
            String keyword,
            Long categoryId,
            BigDecimal minPrice,
            BigDecimal maxPrice) {

        return (root, query, cb) -> {

            List<Predicate> predicates = new ArrayList<>();

            predicates.add(cb.isTrue(root.get("active")));

            if (keyword != null && !keyword.isBlank()) {
                String pattern = "%" + keyword.toLowerCase() + "%";

                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("name")), pattern),
                        cb.like(cb.lower(root.get("description")), pattern)
                ));
            }

            if (categoryId != null) {
                predicates.add(cb.equal(root.get("category").get("id"), categoryId));
            }

            if (minPrice != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("price"), minPrice));
            }

            if (maxPrice != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("price"), maxPrice));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}