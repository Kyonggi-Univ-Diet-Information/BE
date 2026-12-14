package com.kyonggi.diet.favoriteFood.service;

import com.kyonggi.diet.Food.eumer.RestaurantType;
import com.kyonggi.diet.favoriteFood.dto.FavoriteFoodDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface FavoriteFoodService {

    RestaurantType getRestaurantType();

    boolean toggle(Long memberId, Long foodId);

    boolean isFavorited(Long memberId, Long foodId);

    Page<FavoriteFoodDTO> findByMember(Long memberId, Pageable pageable);

    List<FavoriteFoodDTO> findAllByMember(Long memberId);
}
