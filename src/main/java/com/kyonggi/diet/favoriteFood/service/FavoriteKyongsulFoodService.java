package com.kyonggi.diet.favoriteFood.service;

import com.kyonggi.diet.Food.domain.KyongsulFood;
import com.kyonggi.diet.Food.eumer.RestaurantType;
import com.kyonggi.diet.Food.repository.KyongsulFoodRepository;
import com.kyonggi.diet.favoriteFood.domain.FavoriteKyongsulFood;
import com.kyonggi.diet.favoriteFood.dto.FavoriteFoodDTO;
import com.kyonggi.diet.favoriteFood.repository.FavoriteKyongsulFoodRepository;
import com.kyonggi.diet.member.MemberEntity;
import com.kyonggi.diet.member.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FavoriteKyongsulFoodService implements FavoriteFoodService {

    private final FavoriteKyongsulFoodRepository repository;
    private final KyongsulFoodRepository kyongsulFoodRepository;
    private final MemberRepository memberRepository;

    @Override
    public RestaurantType getRestaurantType() {
        return RestaurantType.KYONGSUL;
    }

    @Override
    @Transactional
    public boolean toggle(Long memberId, Long foodId) {
        MemberEntity member = findMember(memberId);
        Optional<FavoriteKyongsulFood> existing = repository.findByMemberAndFoodId(member, foodId);

        if (existing.isPresent()) {
            repository.delete(existing.get());
            return false;
        }

        KyongsulFood food = kyongsulFoodRepository.findById(foodId)
                .orElseThrow(() -> new NoSuchElementException("음식을 찾을 수 없습니다: " + foodId));

        repository.save(FavoriteKyongsulFood.builder()
                .member(member)
                .kyongsulFood(food)
                .build());
        return true;
    }

    @Override
    public boolean isFavorited(Long memberId, Long foodId) {
        MemberEntity member = findMember(memberId);
        return repository.findByMemberAndFoodId(member, foodId).isPresent();
    }

    @Override
    public Page<FavoriteFoodDTO> findByMember(Long memberId, Pageable pageable) {
        MemberEntity member = findMember(memberId);
        return repository.findAllByMemberOrderByFavoritedAtDesc(member, pageable)
                .map(this::toDTO);
    }

    @Override
    public List<FavoriteFoodDTO> findAllByMember(Long memberId) {
        MemberEntity member = findMember(memberId);
        return repository.findAllByMemberFetchFood(member)
                .stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    private FavoriteFoodDTO toDTO(FavoriteKyongsulFood fav) {
        KyongsulFood food = fav.getKyongsulFood();
        return new FavoriteFoodDTO(
                food.getId(),
                RestaurantType.KYONGSUL,
                food.getSubRestaurant(),
                food.getName(),
                food.getPrice(),
                food.getCuisine(),
                food.getFoodType(),
                fav.getFavoritedAt()
        );
    }

    private MemberEntity findMember(Long memberId) {
        return memberRepository.findById(memberId)
                .orElseThrow(() -> new NoSuchElementException("멤버를 찾을 수 없습니다: " + memberId));
    }
}
