package com.kyonggi.diet.favoriteFood.domain;

import com.kyonggi.diet.Food.domain.SallyBoxFood;
import com.kyonggi.diet.member.MemberEntity;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "favorite_sally_box_food",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_favorite_sally_box_member_food",
                columnNames = {"member_id", "sally_box_food_id"}
        )
)
@Getter
@Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
public class FavoriteSallyBoxFood {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private MemberEntity member;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sally_box_food_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private SallyBoxFood sallyBoxFood;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime favoritedAt;
}
