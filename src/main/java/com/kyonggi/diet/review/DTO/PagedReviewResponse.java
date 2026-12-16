package com.kyonggi.diet.review.DTO;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.domain.Page;

import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Schema(description = "리뷰 페이징 조회 응답")
public class PagedReviewResponse {

    @Schema(description = "베스트 리뷰 목록 (도움돼요 3개 이상이고 최다인 리뷰)")
    private List<ReviewDTO> bestReviews;

    @Schema(description = "리뷰 페이지 (베스트 리뷰 제외)")
    private Page<ReviewDTO> reviews;
}
