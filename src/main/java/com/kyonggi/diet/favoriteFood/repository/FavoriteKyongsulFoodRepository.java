package com.kyonggi.diet.favoriteFood.repository;

import com.kyonggi.diet.favoriteFood.domain.FavoriteKyongsulFood;
import com.kyonggi.diet.member.MemberEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface FavoriteKyongsulFoodRepository extends JpaRepository<FavoriteKyongsulFood, Long> {

    @Query("SELECT f FROM FavoriteKyongsulFood f WHERE f.member = :member AND f.kyongsulFood.id = :foodId")
    Optional<FavoriteKyongsulFood> findByMemberAndFoodId(@Param("member") MemberEntity member,
                                                          @Param("foodId") Long foodId);

    @Query(value = "SELECT f FROM FavoriteKyongsulFood f JOIN FETCH f.kyongsulFood WHERE f.member = :member ORDER BY f.favoritedAt DESC",
           countQuery = "SELECT COUNT(f) FROM FavoriteKyongsulFood f WHERE f.member = :member")
    Page<FavoriteKyongsulFood> findAllByMemberOrderByFavoritedAtDesc(@Param("member") MemberEntity member,
                                                                      Pageable pageable);

    @Query("SELECT f FROM FavoriteKyongsulFood f JOIN FETCH f.kyongsulFood WHERE f.member = :member ORDER BY f.favoritedAt DESC")
    List<FavoriteKyongsulFood> findAllByMemberFetchFood(@Param("member") MemberEntity member);
}
