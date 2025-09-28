package com.tinka.products.service;

import com.tinka.products.client.ReviewClient;
import com.tinka.products.dto.ProductRequest;
import com.tinka.products.dto.ProductResponse;
import com.tinka.products.dto.ReviewSummaryDto;
import com.tinka.products.dto.ReviewSummaryResponse;
import com.tinka.products.entity.Product;
import com.tinka.products.entity.ProductStatus;
import com.tinka.products.exception.ResourceNotFoundException;
import com.tinka.products.mapper.ProductMapper;
import com.tinka.products.mapper.ReviewMapper;
import com.tinka.products.repository.ProductRepository;
import com.tinka.products.util.MapperUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final ProductMapper productMapper;
    private final ReviewClient reviewClient;   // 🔹 Feign client for reviews
    private final ReviewMapper reviewMapper;   // 🔹 Converts ReviewSummaryResponse → ReviewSummaryDto

    @Override
    public ProductResponse createProduct(ProductRequest request, String sellerId) {
        Product product = productMapper.toEntity(request);
        product.setSellerId(sellerId);
        product.setSlug(MapperUtil.toSlug(sellerId + "-" + System.currentTimeMillis()));
        product.setStatus(ProductStatus.PENDING);

        Product saved = productRepository.save(product);
        return enrichWithReviews(productMapper.toResponse(saved));
    }

    @Override
    public ProductResponse getProductById(Long id) {
        return enrichWithReviews(productMapper.toResponse(findProductOrThrow(id)));
    }

    @Override
    public Page<ProductResponse> getAllProducts(Pageable pageable) {
        return productRepository.findAll(pageable)
                .map(productMapper::toResponse)
                .map(this::enrichWithReviews);
    }

    @Override
    public ProductResponse updateProduct(Long id, ProductRequest request, String sellerId) {
        Product product = findProductOrThrow(id);

        if (!product.getSellerId().equals(sellerId)) {
            throw new SecurityException("You are not allowed to update this product.");
        }

        productMapper.updateEntity(product, request);
        Product updated = productRepository.save(product);

        return enrichWithReviews(productMapper.toResponse(updated));
    }

    @Override
    public void deleteProduct(Long id, String sellerId) {
        Product product = findProductOrThrow(id);

        if (!product.getSellerId().equals(sellerId)) {
            throw new SecurityException("You are not allowed to delete this product.");
        }

        productRepository.delete(product);
    }

    @Override
    public Page<ProductResponse> getProductsBySeller(String sellerId, Pageable pageable) {
        return productRepository.findBySellerId(sellerId, pageable)
                .map(productMapper::toResponse)
                .map(this::enrichWithReviews);
    }

    @Override
    public Page<ProductResponse> searchProducts(String keyword, Pageable pageable) {
        return productRepository.searchByKeyword(keyword, pageable)
                .map(productMapper::toResponse)
                .map(this::enrichWithReviews);
    }

    @Override
    public Page<ProductResponse> getProductsByCategory(String category, Pageable pageable) {
        return productRepository.findByCategory(category, ProductStatus.PUBLISHED, pageable)
                .map(productMapper::toResponse)
                .map(this::enrichWithReviews);
    }

    @Override
    public Page<ProductResponse> getProductsByCountry(String country, Pageable pageable) {
        return productRepository.findByLocationCountry(country, pageable)
                .map(productMapper::toResponse)
                .map(this::enrichWithReviews);
    }

    @Override
    public Page<ProductResponse> getProductsByStatus(ProductStatus status, Pageable pageable) {
        return productRepository.findByStatus(status, pageable)
                .map(productMapper::toResponse)
                .map(this::enrichWithReviews);
    }

    @Override
    public Page<ProductResponse> getFeaturedProducts(Pageable pageable) {
        return productRepository.findByMarketing_FeaturedTrueAndStatus(ProductStatus.PUBLISHED, pageable)
                .map(productMapper::toResponse)
                .map(this::enrichWithReviews);
    }

    @Override
    public Page<ProductResponse> getVerifiedProducts(Pageable pageable) {
        return productRepository.findByStatus(ProductStatus.PUBLISHED, pageable)
                .map(productMapper::toResponse)
                .map(this::enrichWithReviews);
    }

    private Product findProductOrThrow(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
    }

    /**
     * 🔹 Helper method to call Reviews service and attach review summary.
     */
    private ProductResponse enrichWithReviews(ProductResponse response) {
        try {
            ReviewSummaryResponse summary = reviewClient.getReviewSummary(response.getId());
            response.setReviews(reviewMapper.toDto(summary));
        } catch (Exception e) {
            response.setReviews(new ReviewSummaryDto(0.0, 0)); // fallback
        }
        return response;
    }
}
