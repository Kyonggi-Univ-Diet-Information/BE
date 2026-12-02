package com.kyonggi.diet.favoriteFood.repository;

import com.kyonggi.diet.favoriteFood.domain.FavoriteSallyBoxFood;
import com.kyonggi.diet.member.MemberEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface FavoriteSallyBoxFoodRepository extends JpaRepository<FavoriteSallyBoxFood, Long> {

    @Query("SELECT f FROM FavoriteSallyBoxFood f WHERE f.member = :member AND f.sallyBoxFood.id = :foodId")
    Optional<FavoriteSallyBoxFood> findByMemberAndFoodId(@Param("member") MemberEntity member,
                                                          @Param("foodId") Long foodId);

    @Query(value = "SELECT f FROM FavoriteSallyBoxFood f JOIN FETCH f.sallyBoxFood WHERE f.member = :member ORDER BY f.favoritedAt DESC",
           countQuery = "SELECT COUNT(f) FROM FavoriteSallyBoxFood f WHERE f.member = :member")
    Page<FavoriteSallyBoxFood> findAllByMemberOrderByFavoritedAtDesc(@Param("member") MemberEntity member,
                                                                      Pageable pageable);

    @Query("SELECT f FROM FavoriteSallyBoxFood f JOIN FETCH f.sallyBoxFood WHERE f.member = :member ORDER BY f.favoritedAt DESC")
    List<FavoriteSallyBoxFood> findAllByMemberFetchFood(@Param("member") MemberEntity member);
}
