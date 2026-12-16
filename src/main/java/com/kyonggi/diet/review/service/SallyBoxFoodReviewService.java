package com.kyonggi.diet.review.service;

import com.kyonggi.diet.Food.domain.SallyBoxFood;
import com.kyonggi.diet.Food.eumer.RestaurantType;
import com.kyonggi.diet.Food.repository.SallyBoxFoodRepository;
import com.kyonggi.diet.member.CustomUserDetails;
import com.kyonggi.diet.member.MemberEntity;
import com.kyonggi.diet.member.service.MemberService;
import com.kyonggi.diet.review.DTO.CreateReviewDTO;
import com.kyonggi.diet.review.DTO.ForTopReviewDTO;
import com.kyonggi.diet.review.DTO.PagedReviewResponse;
import com.kyonggi.diet.review.DTO.ReviewDTO;
import com.kyonggi.diet.review.ReviewSortType;
import com.kyonggi.diet.review.domain.ESquareFoodReview;
import com.kyonggi.diet.review.domain.SallyBoxFoodReview;
import com.kyonggi.diet.review.favoriteReview.domain.FavoriteSallyBoxFoodReview;
import com.kyonggi.diet.review.favoriteReview.repository.FavoriteSallyBoxFoodReviewRepository;
import com.kyonggi.diet.review.image.ReviewImageCommitService;
import com.kyonggi.diet.review.image.domain.SallyBoxFoodReviewImage;
import com.kyonggi.diet.review.image.dto.ReviewImageDTO;
import com.kyonggi.diet.review.image.repository.SallyBoxFoodReviewImageRepository;
import com.kyonggi.diet.review.moderation.block.BlockService;
import com.kyonggi.diet.review.repository.SallyBoxFoodReviewRepository;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class SallyBoxFoodReviewService
        extends AbstractReviewService<SallyBoxFoodReview, Long> implements ReviewService<SallyBoxFoodReview> {

    private final SallyBoxFoodReviewRepository sallyBoxFoodReviewRepository;
    private final SallyBoxFoodRepository sallyBoxFoodRepository;
    private final FavoriteSallyBoxFoodReviewRepository favoriteSallyBoxFoodReviewRepository;
    private final BlockService blockService;
    private final SallyBoxFoodReviewImageRepository sallyBoxFoodReviewImageRepository;
    private final ReviewImageCommitService reviewImageCommitService;

    SallyBoxFoodReviewService(
            ModelMapper modelMapper,
            MemberService memberService,
            SallyBoxFoodReviewRepository sallyBoxFoodReviewRepository,
            SallyBoxFoodRepository sallyBoxFoodRepository,
            FavoriteSallyBoxFoodReviewRepository favoriteSallyBoxFoodReviewRepository,
            BlockService blockService,
            SallyBoxFoodReviewImageRepository sallyBoxFoodReviewImageRepository,
            ReviewImageCommitService reviewImageCommitService) {
        super(memberService, modelMapper);
        this.sallyBoxFoodReviewRepository = sallyBoxFoodReviewRepository;
        this.sallyBoxFoodRepository = sallyBoxFoodRepository;
        this.favoriteSallyBoxFoodReviewRepository = favoriteSallyBoxFoodReviewRepository;
        this.blockService = blockService;
        this.sallyBoxFoodReviewImageRepository = sallyBoxFoodReviewImageRepository;
        this.reviewImageCommitService = reviewImageCommitService;
    }

    public SallyBoxFoodReview getReview(Long reviewId) {
        return sallyBoxFoodReviewRepository.findById(reviewId).orElseThrow(
                () -> new NoSuchElementException("해당 id에 대한 리뷰가 없습니다: " + reviewId));
    }

    @Override
    protected JpaRepository<SallyBoxFoodReview, Long> getRepository() {
        return sallyBoxFoodReviewRepository;
    }

    @Override
    protected List<SallyBoxFoodReview> findAllReviewsByMember(MemberEntity member) {
        return sallyBoxFoodReviewRepository.findAllByMember(member);
    }

    @Override
    protected List<SallyBoxFoodReview> extractFavoritedReviews(MemberEntity member) {
        return favoriteSallyBoxFoodReviewRepository.findAllByMember(member).stream()
                .map(FavoriteSallyBoxFoodReview::getSallyBoxFoodReview)
                .filter(Objects::nonNull)
                .toList();
    }

    @Override
    public RestaurantType getRestaurantType() {
        return RestaurantType.SALLY_BOX;
    }

    @Override
    @Transactional
    public void createReview(ReviewDTO dto, Long foodId, String email) {
        requireAtLeastOneKeyword(dto.getSaltLevel(), dto.getSpicyLevel(), dto.getPortionLevel(), dto.getValueLevel());
        SallyBoxFood food = sallyBoxFoodRepository.findById(foodId)
                .orElseThrow(() -> new NoSuchElementException("No found E-Square Food"));
        MemberEntity member = Objects.requireNonNull(memberService).getMemberByEmail(email);

        SallyBoxFoodReview review = SallyBoxFoodReview.builder()
                .title(dto.getTitle())
                .content(dto.getContent())
                .rating(dto.getRating())
                .saltLevel(dto.getSaltLevel())
                .spicyLevel(dto.getSpicyLevel())
                .portionLevel(dto.getPortionLevel())
                .valueLevel(dto.getValueLevel())
                .sallyBoxFood(food)
                .member(member)
                .build();

        sallyBoxFoodReviewRepository.save(review);
        food.getSallyBoxFoodReviews().add(review);

        saveNewImages(review, dto.getImageKeys());
    }

    private void saveNewImages(SallyBoxFoodReview review, List<String> tmpKeys) {
        List<String> committedKeys = reviewImageCommitService.commitTmpImages(tmpKeys);
        if (committedKeys.isEmpty()) return;

        List<SallyBoxFoodReviewImage> existing =
                sallyBoxFoodReviewImageRepository.findAllByReview_IdOrderBySortOrderAsc(review.getId());
        int startSortOrder = existing.isEmpty()
                ? 0
                : existing.get(existing.size() - 1).getSortOrder() + 1;

        List<SallyBoxFoodReviewImage> images = new ArrayList<>();
        for (int i = 0; i < committedKeys.size(); i++) {
            images.add(SallyBoxFoodReviewImage.builder()
                    .review(review)
                    .imageKey(committedKeys.get(i))
                    .sortOrder(startSortOrder + i)
                    .build());
        }
        sallyBoxFoodReviewImageRepository.saveAll(images);
    }

    @Override
    public ReviewDTO findReviewDTO(Long id, CustomUserDetails user) {
        SallyBoxFoodReview review = sallyBoxFoodReviewRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Review not found: " + id));
        return super.mapToReviewDTO(review, user);
    }

    @Override
    @Transactional
    public void modifyReview(Long reviewId, CreateReviewDTO dto) {
        requireAtLeastOneKeyword(dto.getSaltLevel(), dto.getSpicyLevel(), dto.getPortionLevel(), dto.getValueLevel());
        SallyBoxFoodReview review = sallyBoxFoodReviewRepository.findById(reviewId)
                .orElseThrow(() -> new NoSuchElementException("No review found"));
        review.updateReview(dto.getRating(), dto.getTitle(), dto.getContent());
        review.updateKeywords(dto.getSaltLevel(), dto.getSpicyLevel(), dto.getPortionLevel(), dto.getValueLevel());

        deleteRemovedImages(reviewId, dto.getKeepImageIds());
        saveNewImages(review, dto.getImageKeys());
    }

    private void deleteRemovedImages(Long reviewId, List<Long> keepImageIds) {
        List<SallyBoxFoodReviewImage> existing =
                sallyBoxFoodReviewImageRepository.findAllByReview_IdOrderBySortOrderAsc(reviewId);

        Set<Long> keepIds = keepImageIds == null ? Set.of() : new HashSet<>(keepImageIds);
        List<SallyBoxFoodReviewImage> toDelete = existing.stream()
                .filter(image -> !keepIds.contains(image.getId()))
                .toList();
        if (toDelete.isEmpty()) return;

        reviewImageCommitService.deleteReviewImages(
                toDelete.stream().map(SallyBoxFoodReviewImage::getImageKey).toList());
        sallyBoxFoodReviewImageRepository.deleteAllInBatch(toDelete);
    }

    @Override
    protected List<ReviewImageDTO> loadImages(SallyBoxFoodReview review) {
        return sallyBoxFoodReviewImageRepository.findAllByReview_IdOrderBySortOrderAsc(review.getId()).stream()
                .map(image -> ReviewImageDTO.builder()
                        .id(image.getId())
                        .url(reviewImageCommitService.generateViewUrl(image.getImageKey()))
                        .build())
                .toList();
    }

    @Override
    public List<String> getImageKeys(Long reviewId) {
        return sallyBoxFoodReviewImageRepository.findAllByReview_IdOrderBySortOrderAsc(reviewId).stream()
                .map(SallyBoxFoodReviewImage::getImageKey)
                .toList();
    }

    @Override
    @Transactional
    public void deleteReview(Long reviewId) {
        List<SallyBoxFoodReviewImage> images =
                sallyBoxFoodReviewImageRepository.findAllByReview_IdOrderBySortOrderAsc(reviewId);
        reviewImageCommitService.deleteReviewImages(
                images.stream().map(SallyBoxFoodReviewImage::getImageKey).toList());

        sallyBoxFoodReviewRepository.deleteById(reviewId);
    }

    @Override
    public boolean verifyMember(Long reviewId, String email) {
        MemberEntity member = Objects.requireNonNull(memberService).getMemberByEmail(email);
        SallyBoxFoodReview review = sallyBoxFoodReviewRepository.findById(reviewId)
                .orElseThrow(() -> new NoSuchElementException("No review found"));
        return member.getId().equals(review.getMember().getId());
    }

    @Override
    public Double getAverageRating(Long foodId) {
        return super.calculateAverage(sallyBoxFoodReviewRepository.findAverageRatingBySallyBoxFoodId(foodId));
    }

    @Override
    public Map<Integer, Long> getCountEachRating(Long foodId) {
        return super.mergeRatingCounts(sallyBoxFoodReviewRepository.findRatingCountBySallyBoxFoodId(foodId));
    }

    @Override
    public int getReviewCount(Long foodId) {
        return sallyBoxFoodReviewRepository.getSallyBoxReviewCount(foodId);
    }

    @Override
    public int getImageReviewCount(Long foodId) {
        return sallyBoxFoodReviewRepository.getSallyBoxImageReviewCount(foodId);
    }

    @Override
    public List<ForTopReviewDTO> getRecentPaged(int pageNo) {
        return super.mapTopReviewResults(sallyBoxFoodReviewRepository.find5SallyBoxFoodReviewsRecent(PageRequest.of(pageNo, 10)));
    }

    @Override
    public List<ForTopReviewDTO> getTop5ByRating() {
        return super.mapTopReviewResults(favoriteSallyBoxFoodReviewRepository.findTop5SallyBoxByMostFavorited(PageRequest.of(0, 5)));
    }

    @Override
    public Long extractId(SallyBoxFoodReview review) {
        return review.getId();
    }

    @Override
    public Page<ReviewDTO> findAllByMemberPaged(MemberEntity member, int pageNo) {
        Pageable pageable = PageRequest.of(pageNo, 10, Sort.by(Sort.Direction.DESC, "id"));
        Page<SallyBoxFoodReview> reviews = sallyBoxFoodReviewRepository.findAllByMember(member, pageable);
        return super.toPagedDTO(reviews, pageNo);
    }

    @Override
    public Page<ReviewDTO> findAllByMemberFavoritedPaged(MemberEntity member, int pageNo) {
        Pageable pageable = PageRequest.of(pageNo, 10, Sort.by(Sort.Direction.DESC, "id"));
        Page<FavoriteSallyBoxFoodReview> favorites =
                favoriteSallyBoxFoodReviewRepository.findAllByMember(member, pageable);

        Page<SallyBoxFoodReview> reviews = favorites.map(FavoriteSallyBoxFoodReview::getSallyBoxFoodReview);
        return super.toPagedDTO(reviews, pageNo);
    }

    @Override
    public PagedReviewResponse getAllReviewsByFoodIdPaged(Long foodId, int pageNo, ReviewSortType sort, CustomUserDetails user, boolean hasImage) {
        Pageable pageable = super.buildPageable(pageNo, sort);
        List<Long> bestReviewIds = super.resolveBestReviewIds(
                favoriteSallyBoxFoodReviewRepository.findBestReviewCandidatesBySallyBoxFoodId(foodId));
        List<ReviewDTO> bestReviews = (pageNo == 0) ? super.buildBestReviews(bestReviewIds, user) : List.of();

        List<Long> blockedIds = (user == null) ? List.of() : blockService.getBlockedMemberIds(user.getMemberId());

        Page<SallyBoxFoodReview> reviews;
        if (bestReviewIds.isEmpty()) {
            if (hasImage) {
                reviews = blockedIds.isEmpty()
                        ? sallyBoxFoodReviewRepository.findAllBySallyBoxFoodIdWithImage(foodId, pageable)
                        : sallyBoxFoodReviewRepository.findAllExcludeBlockedWithImage(foodId, blockedIds, pageable);
            } else {
                reviews = blockedIds.isEmpty()
                        ? sallyBoxFoodReviewRepository.findAllBySallyBoxFoodId(foodId, pageable)
                        : sallyBoxFoodReviewRepository.findAllExcludeBlocked(foodId, blockedIds, pageable);
            }
        } else {
            if (hasImage) {
                reviews = blockedIds.isEmpty()
                        ? sallyBoxFoodReviewRepository.findAllBySallyBoxFoodIdWithImageExcluding(foodId, bestReviewIds, pageable)
                        : sallyBoxFoodReviewRepository.findAllExcludeBlockedWithImageExcluding(foodId, bestReviewIds, blockedIds, pageable);
            } else {
                reviews = blockedIds.isEmpty()
                        ? sallyBoxFoodReviewRepository.findAllBySallyBoxFoodIdExcluding(foodId, bestReviewIds, pageable)
                        : sallyBoxFoodReviewRepository.findAllExcludeBlockedExcluding(foodId, bestReviewIds, blockedIds, pageable);
            }
        }
        return new PagedReviewResponse(bestReviews, super.toPagedDTO(reviews, pageNo, user));
    }
}
