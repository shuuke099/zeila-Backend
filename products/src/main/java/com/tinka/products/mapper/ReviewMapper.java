package com.tinka.products.mapper;

import com.tinka.products.dto.ReviewSummaryDto;
import com.tinka.products.dto.ReviewSummaryResponse;
import org.springframework.stereotype.Component;

@Component
public class ReviewMapper {

    public ReviewSummaryDto toDto(ReviewSummaryResponse response) {
        if (response == null) {
            return new ReviewSummaryDto(0.0, 0);
        }
        return new ReviewSummaryDto(
                response.getAverage(),
                response.getCount()
        );
    }
}
