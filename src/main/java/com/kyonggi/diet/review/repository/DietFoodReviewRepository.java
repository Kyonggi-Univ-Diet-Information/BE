package com.kyonggi.diet.review.repository;

import com.kyonggi.diet.member.MemberEntity;
import com.kyonggi.diet.review.domain.DietFoodReview;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface DietFoodReviewRepository extends JpaRepository<DietFoodReview, Long> {
    @Query("select r from DietFoodReview r where r.dietFood.id = :id")
    List<DietFoodReview> findListById(@Param("id") Long dietFoodId);

    @Query("select avg(r.rating) from DietFoodReview r where r.dietFood.id = :id")
    Double findAverageRatingByDietFoodId(@Param("id") Long id);

    @Query("select r from DietFoodReview r where r.dietFood.id = :dietFoodId")
    Page<DietFoodReview> findAllByDietFoodId(Long dietFoodId, Pageable pageable);

    @Query("select r.rating, count(r) from DietFoodReview r where r.dietFood.id = :id group by r.rating")
    List<Object[]> findRatingCountByDietFoodId(@Param("id") Long id);

    @Query("select count(r) from DietFoodReview r where r.dietFood.id = :id")
    int getDietFoodReviewCount(@Param("id") Long id);

    @Query("select count(r) from DietFoodReview r where r.dietFood.id = :id " +
           "and exists (select 1 from DietFoodReviewImage i where i.review = r)")
    int getDietFoodImageReviewCount(@Param("id") Long id);

    @Query("""
        SELECT f.id, r.id, r.rating, r.title, r.content, r.member.id
        FROM DietFoodReview r
        JOIN r.dietFood f
        ORDER BY r.createdAt DESC
    """)
    List<Object[]> find5DietFoodReviewsRecent(Pageable pageable);

    @Query("select r from DietFoodReview r where r.dietFood.id = :foodId " +
           "and exists (select 1 from DietFoodReviewImage i where i.review = r)")
    Page<DietFoodReview> findAllByDietFoodIdWithImage(@Param("foodId") Long foodId, Pageable pageable);

    @Query("select r from DietFoodReview r where r.dietFood.id = :foodId and r.id not in :excludeIds")
    Page<DietFoodReview> findAllByDietFoodIdExcluding(
            @Param("foodId") Long foodId,
            @Param("excludeIds") List<Long> excludeIds,
            Pageable pageable);

    @Query("select r from DietFoodReview r where r.dietFood.id = :foodId " +
           "and r.id not in :excludeIds " +
           "and exists (select 1 from DietFoodReviewImage i where i.review = r)")
    Page<DietFoodReview> findAllByDietFoodIdWithImageExcluding(
            @Param("foodId") Long foodId,
            @Param("excludeIds") List<Long> excludeIds,
            Pageable pageable);

    List<DietFoodReview> findAllByMember(MemberEntity member);

    Page<DietFoodReview> findAllByMember(MemberEntity member, Pageable pageable);
}
