package com.kyonggi.diet.favoriteFood.domain;

import com.kyonggi.diet.Food.domain.KyongsulFood;
import com.kyonggi.diet.member.MemberEntity;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "favorite_kyongsul_food",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_favorite_kyongsul_member_food",
                columnNames = {"member_id", "kyongsul_food_id"}
        )
)
@Getter
@Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
public class FavoriteKyongsulFood {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private MemberEntity member;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "kyongsul_food_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private KyongsulFood kyongsulFood;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime favoritedAt;
}
