package com.splash.Time_screen.repositories;

import com.splash.Time_screen.models.DailySummary;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DailySummaryRepository extends JpaRepository<DailySummary, Long> {

    Optional<DailySummary> findByDate(String date);
    List<DailySummary> findByDateBetweenOrderByDate(String startDate, String EndDate);
    
    List<DailySummary> findTop30ByOrderByDateDesc();
}
