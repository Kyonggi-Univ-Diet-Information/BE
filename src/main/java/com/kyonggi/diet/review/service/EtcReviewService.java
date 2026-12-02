package com.kyonggi.diet.review.service;

import com.kyonggi.diet.Food.eumer.RestaurantType;
import com.kyonggi.diet.member.CustomUserDetails;
import com.kyonggi.diet.review.DTO.RecentReviewDTO;
import com.kyonggi.diet.review.image.ReviewImageCommitService;
import com.kyonggi.diet.review.image.dto.ReviewImageDTO;
import com.kyonggi.diet.review.image.repository.ESquareFoodReviewImageRepository;
import com.kyonggi.diet.review.image.repository.KyongsulFoodReviewImageRepository;
import com.kyonggi.diet.review.image.repository.SallyBoxFoodReviewImageRepository;
import com.kyonggi.diet.review.moderation.block.BlockService;
import com.kyonggi.diet.review.repository.EtcReviewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EtcReviewService {

    private final EtcReviewRepository etcReviewRepository;
    private final BlockService blockService;
    private final KyongsulFoodReviewImageRepository kyongsulImageRepository;
    private final ESquareFoodReviewImageRepository esquareImageRepository;
    private final SallyBoxFoodReviewImageRepository sallyBoxImageRepository;
    private final ReviewImageCommitService reviewImageCommitService;

    public List<RecentReviewDTO> getRecentPaged(CustomUserDetails user, int pageNo) {

        List<RecentReviewDTO> reviews;

        // 비로그인
        if (user == null) {
            reviews = etcReviewRepository.findRecentReviews(pageNo);
        } else {
            // 로그인
            List<Long> blockedIds = blockService.getBlockedMemberIds(user.getMemberId());
            reviews = blockedIds.isEmpty()
                    ? etcReviewRepository.findRecentReviews(pageNo)
                    : etcReviewRepository.findRecentReviewsExcludeBlocked(blockedIds, pageNo);
        }

        return enrichWithImages(reviews);
    }

    private List<RecentReviewDTO> enrichWithImages(List<RecentReviewDTO> reviews) {
        reviews.forEach(review -> review.setImages(loadImages(review.getRestaurantType(), review.getReviewId())));
        return reviews;
    }

    private List<ReviewImageDTO> loadImages(RestaurantType type, Long reviewId) {
        return switch (type) {
            case KYONGSUL -> kyongsulImageRepository.findAllByReview_IdOrderBySortOrderAsc(reviewId)
                    .stream()
                    .map(img -> ReviewImageDTO.builder()
                            .id(img.getId())
                            .url(reviewImageCommitService.generateViewUrl(img.getImageKey()))
                            .build())
                    .toList();
            case E_SQUARE -> esquareImageRepository.findAllByReview_IdOrderBySortOrderAsc(reviewId)
                    .stream()
                    .map(img -> ReviewImageDTO.builder()
                            .id(img.getId())
                            .url(reviewImageCommitService.generateViewUrl(img.getImageKey()))
                            .build())
                    .toList();
            case SALLY_BOX -> sallyBoxImageRepository.findAllByReview_IdOrderBySortOrderAsc(reviewId)
                    .stream()
                    .map(img -> ReviewImageDTO.builder()
                            .id(img.getId())
                            .url(reviewImageCommitService.generateViewUrl(img.getImageKey()))
                            .build())
                    .toList();
            default -> throw new IllegalStateException("이미지 조회가 지원되지 않는 RestaurantType: " + type);
        };
    }
}
