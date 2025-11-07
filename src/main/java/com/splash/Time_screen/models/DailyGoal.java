package com.splash.Time_screen.models;

import jakarta.persistence.*;

@Entity
@Table(name ="daily_goals")
public class DailyGoal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name="total_limit_seconds")
    private Long totalLimitSeconds = 28800L; // 8 hours by default

    @Column(name ="entertainment_limit_seconds")
    private Long entertainmentLimitSeconds = 7200L; //2 hours by default

    @Column(name ="productive_goal_seconds")
    private Long productiveGoalSeconds = 14400L; //4 hours by default

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getTotalLimitSeconds() {
        return totalLimitSeconds;
    }

    public void setTotalLimitSeconds(Long totalLimitSeconds) {
        this.totalLimitSeconds = totalLimitSeconds;
    }

    public Long getEntertainmentLimitSeconds() {
        return entertainmentLimitSeconds;
    }

    public void setEntertainmentLimitSeconds(Long entertainmentLimitSeconds) {
        this.entertainmentLimitSeconds = entertainmentLimitSeconds;
    }

    public Long getProductiveGoalSeconds() {
        return productiveGoalSeconds;
    }

    public void setProductiveGoalSeconds(Long productiveGoalSeconds) {
        this.productiveGoalSeconds = productiveGoalSeconds;
    }
}
