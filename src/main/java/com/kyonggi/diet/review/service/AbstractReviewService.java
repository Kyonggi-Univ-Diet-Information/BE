package com.kyonggi.diet.review.service;

import com.kyonggi.diet.review.keyword.KeywordLevel;
import com.kyonggi.diet.member.CustomUserDetails;
import com.kyonggi.diet.member.MemberEntity;
import com.kyonggi.diet.member.service.MemberService;
import com.kyonggi.diet.review.DTO.ForTopReviewDTO;
import com.kyonggi.diet.review.DTO.ReviewDTO;
import com.kyonggi.diet.review.domain.Review;
import com.kyonggi.diet.review.image.dto.ReviewImageDTO;
import com.kyonggi.diet.review.ReviewSortType;
import lombok.NoArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.*;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 리뷰 관련 서비스의 공통 로직 상위 클래스
 * - Review → ReviewDTO 매핑
 * - 평균 평점 계산
 * - 평점별 카운트 계산
 * - 페이징 공통 처리
 * - TOP5 공통 매핑 처리
 */
@Transactional(readOnly = true)
@NoArgsConstructor(force = true)
public abstract class AbstractReviewService<R extends Review, ID> {

    protected final MemberService memberService;
    protected final ModelMapper modelMapper;

    protected AbstractReviewService(MemberService memberService, ModelMapper modelMapper) {
        this.memberService = memberService;
        this.modelMapper = modelMapper;
    }
    protected abstract ID extractId(R review);

    /**
     * 키워드 검증: 4개 카테고리 중 최소 1개는 선택되어야 한다.
     * (카테고리당 최대 1개는 필드 구조상 항상 보장된다)
     */
    protected void requireAtLeastOneKeyword(KeywordLevel salt, KeywordLevel spicy,
                                            KeywordLevel portion, KeywordLevel value) {
        if (salt == null && spicy == null && portion == null && value == null) {
            throw new IllegalArgumentException("키워드를 최소 1개 이상 선택해야 합니다.");
        }
    }

    /** 하위 클래스에서 Repository 주입 */
    protected abstract JpaRepository<R, Long> getRepository();

    /**
     * 하위 클래스에서 Member 기준 조회 구현
     */
    protected abstract List<R> findAllReviewsByMember(MemberEntity member);
    protected abstract List<R> extractFavoritedReviews(MemberEntity member);

    /** 하위 클래스에서 리뷰에 등록된 이미지(조회용 URL 포함) 목록 조회 구현 */
    protected abstract List<ReviewImageDTO> loadImages(R review);

    /**
     * Review -> ReviewDTO
     * @param review (Review)
     * @return ReviewDTO
     */
    protected ReviewDTO mapToReviewDTO(R review, CustomUserDetails user) {
        ReviewDTO dto = Objects.requireNonNull(modelMapper).map(review, ReviewDTO.class);

        if (user != null) {
            dto.setMyReview(
                    review.getMember().getId().equals(user.getMemberId())
            );
        }

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm");
        if (review.getCreatedAt() != null) {
            dto.setCreatedAt(review.getCreatedAt().toLocalDateTime().format(formatter));
        }
        if (review.getUpdatedAt() != null) {
            dto.setUpdatedAt(review.getUpdatedAt().toLocalDateTime().format(formatter));
        }
        dto.setImages(loadImages(review));
        return dto;
    }

    protected ReviewDTO mapToReviewDTO(R review) {
        ReviewDTO dto = Objects.requireNonNull(modelMapper).map(review, ReviewDTO.class);

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm");
        if (review.getCreatedAt() != null) {
            dto.setCreatedAt(review.getCreatedAt().toLocalDateTime().format(formatter));
        }
        if (review.getUpdatedAt() != null) {
            dto.setUpdatedAt(review.getUpdatedAt().toLocalDateTime().format(formatter));
        }
        dto.setImages(loadImages(review));
        return dto;
    }

    /**
     * 공통 평점 평균 계산 메서드
     */
    protected Double calculateAverage(Double average) {
        try {
            return Math.floor(average * 10) / 10.0;
        } catch (NullPointerException e) {
            return 0.0;
        }
    }

    /**
     * 공통 평점 카운팅 Map
     */
    protected Map<Integer, Long> mergeRatingCounts(List<Object[]> results) {
        Map<Integer, Long> ratingCountMap = new HashMap<>();
        for (int i = 1; i <= 5; i++) ratingCountMap.put(i, 0L);

        for (Object[] result : results) {
            Double rating = (Double) result[0];
            Long count = (Long) result[1];
            ratingCountMap.put(rating.intValue(), count);
        }
        return ratingCountMap;
    }

    /**
    * 정렬 기준에 맞는 Pageable 생성 (페이지당 10개 고정)
     * sort가 null(파라미터 없음/인식 불가)이면 기존 기본 정렬(id desc) 그대로 유지
     * 평점 동률일 땐 최신순으로 2차 정렬
     */
    protected Pageable buildPageable(int pageNo, ReviewSortType sort) {
        if (sort == null) {
            return PageRequest.of(pageNo, 10, Sort.by(Sort.Direction.DESC, "id"));
        }
        Sort sortOrder = switch (sort) {
            case RECENT -> Sort.by(Sort.Direction.DESC, "createdAt");
            case RATING_DESC -> Sort.by(Sort.Order.desc("rating"), Sort.Order.desc("createdAt"));
            case RATING_ASC -> Sort.by(Sort.Order.asc("rating"), Sort.Order.desc("createdAt"));
        };
        return PageRequest.of(pageNo, 10, sortOrder);
    }

    /**
     * 공통 페이징 변환 메서드
     */
    protected Page<ReviewDTO> toPagedDTO(Page<R> page, int pageNo, CustomUserDetails user) {
        if (page.isEmpty()) {
            Pageable pageable = PageRequest.of(pageNo, 10);
            return Page.empty(pageable);
        }
        return page.map(r -> mapToReviewDTO(r, user));
    }

    /**
     * candidates: [reviewId, favoriteCount] 행 목록 (HAVING count >= 3, ORDER BY count DESC)
     * 최다 count와 동일한 모든 리뷰 ID를 best로 반환 (동률 처리)
     */
    protected Set<Long> resolveBestReviewIds(List<Object[]> candidates) {
        if (candidates.isEmpty()) return Set.of();
        long maxCount = ((Number) candidates.get(0)[1]).longValue();
        return candidates.stream()
                .filter(row -> ((Number) row[1]).longValue() == maxCount)
                .map(row -> ((Number) row[0]).longValue())
                .collect(Collectors.toUnmodifiableSet());
    }

    protected Page<ReviewDTO> toPagedDTO(Page<R> page, int pageNo, CustomUserDetails user,
                                         Set<Long> bestReviewIds, boolean bestFirst) {
        if (page.isEmpty()) {
            return Page.empty(PageRequest.of(pageNo, 10));
        }
        List<ReviewDTO> dtos = page.getContent().stream()
                .map(r -> {
                    ReviewDTO dto = mapToReviewDTO(r, user);
                    dto.setBestReview(!bestReviewIds.isEmpty() && bestReviewIds.contains(extractId(r)));
                    return dto;
                })
                .collect(Collectors.toList());
        if (bestFirst && !bestReviewIds.isEmpty()) {
            dtos.sort(Comparator.comparing(ReviewDTO::isBestReview).reversed());
        }
        return new PageImpl<>(dtos, page.getPageable(), page.getTotalElements());
    }

    protected Page<ReviewDTO> toPagedDTO(Page<R> page, int pageNo) {
        if (page.isEmpty()) {
            Pageable pageable = PageRequest.of(pageNo, 10);
            return Page.empty(pageable);
        }
        return page.map(this::mapToReviewDTO);
    }

    /**
     * 리뷰 TOP 5 조회 공통 매핑 로직
     * - Object[] 결과를 ForTopReviewDTO로 변환
     * - 각 행은 [foodId, reviewId, rating, title, content, memberId(, favoriteCount)] 순서
     */
    protected List<ForTopReviewDTO> mapTopReviewResults(List<Object[]> results) {
        return results.stream()
                .map(row -> {
                    Long memberId = ((Number) row[5]).longValue();
                    String memberName = Objects.requireNonNull(memberService).getNameById(memberId);

                    // 기본 필드 공통 매핑
                    ForTopReviewDTO.ForTopReviewDTOBuilder builder = ForTopReviewDTO.builder()
                            .foodId(((Number) row[0]).longValue())
                            .reviewId(((Number) row[1]).longValue())
                            .rating(((Number) row[2]).doubleValue())
                            .title((String) row[3])
                            .content((String) row[4])
                            .memberName(memberName);

                    if (row.length > 6 && row[6] != null) {
                        builder.favoriteCount(((Number) row[6]).longValue());
                    } else {
                        builder.favoriteCount(null);
                    }

                    return builder.build();
                })
                .collect(Collectors.toList());
    }

    /**
     * Review 엔티티를 ReviewDTO로 변환 (좋아요 목록용)
     */
    protected ReviewDTO mapFavoriteReviewToDTO(R review, String memberName) {
        if (review == null) return null;

        return ReviewDTO.builder()
                .id((Long) extractId(review))
                .title(review.getTitle())
                .content(review.getContent())
                .rating(review.getRating())
                .saltLevel(review.getSaltLevel())
                .spicyLevel(review.getSpicyLevel())
                .portionLevel(review.getPortionLevel())
                .valueLevel(review.getValueLevel())
                .memberName(memberName)
                .createdAt(String.valueOf(review.getCreatedAt()))
                .updatedAt(String.valueOf(review.getUpdatedAt()))
                .images(loadImages(review))
                .build();
    }

    /**
     * 멤버별 리뷰 조회 (공통)
     */
    public List<ReviewDTO> findAllByMember(MemberEntity member) {
        if (member == null) throw new IllegalArgumentException("Member cannot be null");

        List<R> reviews;
        reviews = findAllReviewsByMember(member);

        if (reviews.isEmpty()) return Collections.emptyList();

        return reviews.stream()
                .map(this::mapToReviewDTO)
                .collect(Collectors.toList());
    }

    /**
     * 즐겨찾기 리뷰 조회 (공통 구현)
     */
    public List<ReviewDTO> findAllByMemberFavorited(MemberEntity member) {
        if (member == null) throw new IllegalArgumentException("Member cannot be null");
        List<R> reviews = extractFavoritedReviews(member);
        if (reviews == null || reviews.isEmpty()) return Collections.emptyList();
        return reviews.stream()
                .map(r -> mapFavoriteReviewToDTO(r, member.getName()))
                .collect(Collectors.toList());
    }
}
