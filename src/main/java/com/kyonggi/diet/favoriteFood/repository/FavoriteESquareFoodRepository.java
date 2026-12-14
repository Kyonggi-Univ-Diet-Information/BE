package com.kyonggi.diet.favoriteFood.repository;

import com.kyonggi.diet.favoriteFood.domain.FavoriteESquareFood;
import com.kyonggi.diet.member.MemberEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface FavoriteESquareFoodRepository extends JpaRepository<FavoriteESquareFood, Long> {

    @Query("SELECT f FROM FavoriteESquareFood f WHERE f.member = :member AND f.eSquareFood.id = :foodId")
    Optional<FavoriteESquareFood> findByMemberAndFoodId(@Param("member") MemberEntity member,
                                                         @Param("foodId") Long foodId);

    @Query(value = "SELECT f FROM FavoriteESquareFood f JOIN FETCH f.eSquareFood WHERE f.member = :member ORDER BY f.favoritedAt DESC",
           countQuery = "SELECT COUNT(f) FROM FavoriteESquareFood f WHERE f.member = :member")
    Page<FavoriteESquareFood> findAllByMemberOrderByFavoritedAtDesc(@Param("member") MemberEntity member,
                                                                     Pageable pageable);

    @Query("SELECT f FROM FavoriteESquareFood f JOIN FETCH f.eSquareFood WHERE f.member = :member ORDER BY f.favoritedAt DESC")
    List<FavoriteESquareFood> findAllByMemberFetchFood(@Param("member") MemberEntity member);
}
