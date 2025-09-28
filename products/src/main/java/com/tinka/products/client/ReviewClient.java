package com.tinka.products.client;

import com.tinka.products.dto.ReviewSummaryResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "reviews", url = "${REVIEWS_URL:http://reviews:8006}")
public interface ReviewClient {

    @GetMapping("/api/reviews/product/{productId}/summary")
    ReviewSummaryResponse getReviewSummary(@PathVariable("productId") String productId);
}
