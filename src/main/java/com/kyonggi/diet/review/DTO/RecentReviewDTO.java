package com.kyonggi.diet.review.DTO;

import com.kyonggi.diet.Food.eumer.RestaurantType;
import com.kyonggi.diet.review.image.dto.ReviewImageDTO;
import com.kyonggi.diet.review.keyword.KeywordLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class RecentReviewDTO {
    private Long foodId;
    private Long reviewId;
    private RestaurantType restaurantType;
    private String memberName;
    private double rating;
    private String title;
    private String content;
    private String createdAt;
    private KeywordLevel saltLevel;
    private KeywordLevel spicyLevel;
    private KeywordLevel portionLevel;
    private KeywordLevel valueLevel;
    private List<ReviewImageDTO> images;
}
