package com.kyonggi.diet.review.repository;

import com.kyonggi.diet.Food.eumer.RestaurantType;
import com.kyonggi.diet.review.DTO.RecentReviewDTO;
import com.kyonggi.diet.review.keyword.KeywordLevel;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
@RequiredArgsConstructor
public class EtcReviewRepository {

    private final EntityManager em;

    private static final int PAGE_SIZE = 10;

    private static final String BASE_SQL = """
        SELECT
            f_id AS foodId,
            r_id AS reviewId,
            f_type AS restaurantType,
            member_name AS memberName,
            rating,
            title,
            content,
            created_at AS createdAt,
            salt_level AS saltLevel,
            spicy_level AS spicyLevel,
            portion_level AS portionLevel,
            value_level AS valueLevel
        FROM (
            SELECT
                kfr.kyongsul_food_id AS f_id,
                kfr.kyongsul_food_review_id AS r_id,
                'KYONGSUL' AS f_type,
                m.name AS member_name,
                kfr.rating,
                kfr.title,
                kfr.content,
                kfr.created_at,
                kfr.member_id AS member_id,
                kfr.salt_level,
                kfr.spicy_level,
                kfr.portion_level,
                kfr.value_level
            FROM kyongsul_food_review kfr
            JOIN tbl_members m ON m.member_id = kfr.member_id

            UNION ALL

            SELECT
                efr.e_square_food_id AS f_id,
                efr.e_square_food_review_id AS r_id,
                'E_SQUARE' AS f_type,
                m.name AS member_name,
                efr.rating,
                efr.title,
                efr.content,
                efr.created_at,
                efr.member_id AS member_id,
                efr.salt_level,
                efr.spicy_level,
                efr.portion_level,
                efr.value_level
            FROM esquare_food_review efr
            JOIN tbl_members m ON m.member_id = efr.member_id

            UNION ALL

            SELECT
                sfr.sally_box_food_id AS f_id,
                sfr.sally_box_food_review_id AS r_id,
                'SALLY_BOX' AS f_type,
                m.name AS member_name,
                sfr.rating,
                sfr.title,
                sfr.content,
                sfr.created_at,
                sfr.member_id AS member_id,
                sfr.salt_level,
                sfr.spicy_level,
                sfr.portion_level,
                sfr.value_level
            FROM sally_box_food_review sfr
            JOIN tbl_members m ON m.member_id = sfr.member_id
        ) AS merged
        %s
        ORDER BY created_at DESC
        LIMIT %d OFFSET %d
    """;

    public List<RecentReviewDTO> findRecentReviews(int pageNo) {
        return execute(BASE_SQL.formatted("", PAGE_SIZE, (long) pageNo * PAGE_SIZE));
    }

    public List<RecentReviewDTO> findRecentReviewsExcludeBlocked(
            List<Long> blockedMemberIds, int pageNo) {

        if (blockedMemberIds == null || blockedMemberIds.isEmpty()) {
            return findRecentReviews(pageNo);
        }

        return execute(
                BASE_SQL.formatted("WHERE member_id NOT IN (:blockedIds)", PAGE_SIZE, (long) pageNo * PAGE_SIZE),
                blockedMemberIds
        );
    }

    /* ================= 공통 메서드 ================= */

    private List<RecentReviewDTO> execute(String sql) {
        List<Object[]> results =
                em.createNativeQuery(sql).getResultList();
        return map(results);
    }

    private List<RecentReviewDTO> execute(
            String sql, List<Long> blockedIds) {

        List<Object[]> results =
                em.createNativeQuery(sql)
                        .setParameter("blockedIds", blockedIds)
                        .getResultList();
        return map(results);
    }

    private List<RecentReviewDTO> map(List<Object[]> results) {
        return results.stream()
                .map(row -> RecentReviewDTO.builder()
                        .foodId(((Number) row[0]).longValue())
                        .reviewId(((Number) row[1]).longValue())
                        .restaurantType(RestaurantType.valueOf((String) row[2]))
                        .memberName((String) row[3])
                        .rating(((Number) row[4]).doubleValue())
                        .title((String) row[5])
                        .content((String) row[6])
                        .createdAt(row[7].toString())
                        .saltLevel(row[8] != null ? KeywordLevel.valueOf((String) row[8]) : null)
                        .spicyLevel(row[9] != null ? KeywordLevel.valueOf((String) row[9]) : null)
                        .portionLevel(row[10] != null ? KeywordLevel.valueOf((String) row[10]) : null)
                        .valueLevel(row[11] != null ? KeywordLevel.valueOf((String) row[11]) : null)
                        .build()
                )
                .toList();
    }
}
