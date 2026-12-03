package com.kyonggi.diet.review.service;

import com.kyonggi.diet.Food.eumer.RestaurantType;
import com.kyonggi.diet.member.CustomUserDetails;
import com.kyonggi.diet.member.MemberEntity;
import com.kyonggi.diet.review.DTO.CreateReviewDTO;
import com.kyonggi.diet.review.DTO.ForTopReviewDTO;
import com.kyonggi.diet.review.DTO.PagedReviewResponse;
import com.kyonggi.diet.review.DTO.ReviewDTO;
import com.kyonggi.diet.review.domain.KyongsulFoodReview;
import com.kyonggi.diet.review.domain.Review;
import org.springframework.data.domain.Page;
import com.kyonggi.diet.review.ReviewSortType;

import java.util.List;
import java.util.Map;

/**
 * 식당 리뷰 서비스 공통 인터페이스
 * 각 식당별 구현체(Diet, Kyongsul 등)는 RestaurantType을 명시해야 함.
 */
public interface ReviewService<R extends Review> {

    RestaurantType getRestaurantType(); // 어떤 식당용 서비스인지 구분

    void createReview(ReviewDTO dto, Long foodId, String email);

    ReviewDTO findReviewDTO(Long reviewId, CustomUserDetails user);

    PagedReviewResponse getAllReviewsByFoodIdPaged(Long foodId, int pageNo, ReviewSortType sort, CustomUserDetails user, boolean hasImage);

    void modifyReview(Long reviewId, CreateReviewDTO dto);

    void deleteReview(Long reviewId);

    boolean verifyMember(Long reviewId, String email);

    Double getAverageRating(Long foodId);

    Map<Integer, Long> getCountEachRating(Long foodId);

    int getReviewCount(Long foodId);

    int getImageReviewCount(Long foodId);

    List<ForTopReviewDTO> getRecentPaged(int pageNo);

    List<ForTopReviewDTO> getTop5ByRating();

    List<ReviewDTO> findAllByMember(MemberEntity member);

    List<ReviewDTO> findAllByMemberFavorited(MemberEntity member);

    Page<ReviewDTO> findAllByMemberPaged(MemberEntity member, int pageNo);

    Page<ReviewDTO> findAllByMemberFavoritedPaged(MemberEntity member, int pageNo);

    R getReview(Long reviewId);

    /** 리뷰에 등록된 이미지 key 목록을 sortOrder 순으로 반환 (없으면 빈 리스트) */
    List<String> getImageKeys(Long reviewId);
}
