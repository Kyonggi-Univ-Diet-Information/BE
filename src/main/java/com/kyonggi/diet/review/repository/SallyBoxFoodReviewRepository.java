package com.kyonggi.diet.review.repository;

import com.kyonggi.diet.member.MemberEntity;
import com.kyonggi.diet.review.domain.SallyBoxFoodReview;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SallyBoxFoodReviewRepository extends JpaRepository<SallyBoxFoodReview, Long> {
    @Query("select r from SallyBoxFoodReview r where r.sallyBoxFood.id = :id")
    List<SallyBoxFoodReview> findListById(@Param("id") Long foodId);

    @Query("select avg(r.rating) from SallyBoxFoodReview r where r.sallyBoxFood.id = :id")
    Double findAverageRatingBySallyBoxFoodId(@Param("id") Long id);

    @Query("select r.sallyBoxFood.id, avg(r.rating), count(r) from SallyBoxFoodReview r group by r.sallyBoxFood.id")
    List<Object[]> findRatingStatsGroupByFoodId();

    @Query("select r from SallyBoxFoodReview r where r.sallyBoxFood.id = :sallyBoxFoodId")
    Page<SallyBoxFoodReview> findAllBySallyBoxFoodId(Long sallyBoxFoodId, Pageable pageable);

    @Query("select r.rating, count(r) from SallyBoxFoodReview r where r.sallyBoxFood.id = :id group by r.rating")
    List<Object[]> findRatingCountBySallyBoxFoodId(@Param("id") Long id);

    @Query("select count(r) from SallyBoxFoodReview r where r.sallyBoxFood.id = :id")
    int getSallyBoxReviewCount(@Param("id") Long id);

    @Query("select count(r) from SallyBoxFoodReview r where r.sallyBoxFood.id = :id " +
           "and exists (select 1 from SallyBoxFoodReviewImage i where i.review = r)")
    int getSallyBoxImageReviewCount(@Param("id") Long id);

    @Query("select r.sallyBoxFood.id, r.sallyBoxFood.name, r.sallyBoxFood.nameEn from SallyBoxFoodReview r where r.sallyBoxFood.id = :id")
    Optional<Object[]> findNameBySallyBoxFoodId(@Param("id") Long id);

    @Query("""
                SELECT f.id, r.id, r.rating, r.title, r.content, r.member.id
                FROM SallyBoxFoodReview r
                JOIN r.sallyBoxFood f
                ORDER BY r.createdAt DESC
            """)
    List<Object[]> find5SallyBoxFoodReviewsRecent(Pageable pageable);

    @Query("""
                select r
                from SallyBoxFoodReview r
                where r.sallyBoxFood.id = :foodId
                  and (:blockedIds is null or r.member.id not in :blockedIds)
            """)
    Page<SallyBoxFoodReview> findAllExcludeBlocked(
            Long foodId,
            List<Long> blockedIds,
            Pageable pageable
    );

    @Query("select r from SallyBoxFoodReview r where r.sallyBoxFood.id = :foodId " +
           "and exists (select 1 from SallyBoxFoodReviewImage i where i.review = r)")
    Page<SallyBoxFoodReview> findAllBySallyBoxFoodIdWithImage(@Param("foodId") Long foodId, Pageable pageable);

    @Query("""
                select r
                from SallyBoxFoodReview r
                where r.sallyBoxFood.id = :foodId
                  and (:blockedIds is null or r.member.id not in :blockedIds)
                  and exists (select 1 from SallyBoxFoodReviewImage i where i.review = r)
            """)
    Page<SallyBoxFoodReview> findAllExcludeBlockedWithImage(
            @Param("foodId") Long foodId,
            @Param("blockedIds") List<Long> blockedIds,
            Pageable pageable
    );

    @Query("select r from SallyBoxFoodReview r where r.sallyBoxFood.id = :foodId and r.id not in :excludeIds")
    Page<SallyBoxFoodReview> findAllBySallyBoxFoodIdExcluding(
            @Param("foodId") Long foodId,
            @Param("excludeIds") List<Long> excludeIds,
            Pageable pageable);

    @Query("select r from SallyBoxFoodReview r where r.sallyBoxFood.id = :foodId " +
           "and r.id not in :excludeIds " +
           "and exists (select 1 from SallyBoxFoodReviewImage i where i.review = r)")
    Page<SallyBoxFoodReview> findAllBySallyBoxFoodIdWithImageExcluding(
            @Param("foodId") Long foodId,
            @Param("excludeIds") List<Long> excludeIds,
            Pageable pageable);

    @Query("""
        select r from SallyBoxFoodReview r
        where r.sallyBoxFood.id = :foodId
          and r.id not in :excludeIds
          and (:blockedIds is null or r.member.id not in :blockedIds)
    """)
    Page<SallyBoxFoodReview> findAllExcludeBlockedExcluding(
            @Param("foodId") Long foodId,
            @Param("excludeIds") List<Long> excludeIds,
            @Param("blockedIds") List<Long> blockedIds,
            Pageable pageable);

    @Query("""
        select r from SallyBoxFoodReview r
        where r.sallyBoxFood.id = :foodId
          and r.id not in :excludeIds
          and (:blockedIds is null or r.member.id not in :blockedIds)
          and exists (select 1 from SallyBoxFoodReviewImage i where i.review = r)
    """)
    Page<SallyBoxFoodReview> findAllExcludeBlockedWithImageExcluding(
            @Param("foodId") Long foodId,
            @Param("excludeIds") List<Long> excludeIds,
            @Param("blockedIds") List<Long> blockedIds,
            Pageable pageable);

    List<SallyBoxFoodReview> findAllByMember(MemberEntity member);

    Page<SallyBoxFoodReview> findAllByMember(MemberEntity member, Pageable pageable);
}
