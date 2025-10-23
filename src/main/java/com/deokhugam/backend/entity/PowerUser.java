package com.deokhugam.backend.entity;

import com.deokhugam.backend.entity.base.BaseEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.LocalDate;

@Getter
@Entity // 엔티티
@Table(name = "power_user")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@SuperBuilder
public class PowerUser extends BaseEntity {

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, foreignKey = @ForeignKey(name = "fk_power_user"))
    @OnDelete(action = OnDeleteAction.CASCADE)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Period period;

    @Column(name = "period_date", nullable = false)
    private LocalDate periodDate;

    @Column(nullable = false)
    private Long rank;

    @Column(nullable = false, precision = 18, scale = 6)
    private Double score;

    @Column(name = "review_score_sum", nullable = false, precision = 18, scale = 6)
    private Double reviewScoreSum;

    @Column(name = "like_count", nullable = false)
    private Long likeCount;

    @Column(name = "comment_count", nullable = false)
    private Long commentCount;

}
