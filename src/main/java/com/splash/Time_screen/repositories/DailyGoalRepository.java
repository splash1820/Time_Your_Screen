package com.splash.Time_screen.repositories;

import com.splash.Time_screen.models.DailyGoal;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DailyGoalRepository extends JpaRepository<DailyGoal, Long> {
}
