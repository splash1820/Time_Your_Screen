package com.splash.Time_screen.services;

import com.splash.Time_screen.models.DailySummary;
import com.splash.Time_screen.repositories.ActivitySessionRepository;
import com.splash.Time_screen.repositories.DailySummaryRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

@Service
public class AnalyticsService {
    @Autowired
    private ActivitySessionRepository activitySessionRepository;

    @Autowired
    private DailySummaryRepository dailySummaryRepository;

    @Scheduled(cron = "0 0 1 * * ?")
    public void generateDailySummary() {
        String yesterday = LocalDate.now().minusDays(1).toString();
        generateDailySummaryForDate(yesterday);
    }

    @Cacheable(value = "dailySummary",key = "#date")
    public void generateDailySummaryForDate(String date) {
        Long totalScreenTime = activitySessionRepository.getTotalScreenTimeByDate(date);
        if(totalScreenTime != null) totalScreenTime = 0L;

        List<Object[]> appUsage = activitySessionRepository.findAppUsageByDate(date);

        DailySummary dailySummary = new DailySummary(date,totalScreenTime);

        if(!appUsage.isEmpty()) {
            Object[] mostUsed = appUsage.get(0);
            dailySummary.setMostUsedApp((String)mostUsed[0]);
            dailySummary.setMostUsedAppTime(((Number)mostUsed[1]).longValue());
        }
        dailySummaryRepository.save(dailySummary);
    }

    public Map<String,Object> getWeeklyStats(){
        LocalDate endDate = LocalDate.now();
        LocalDate startDate = endDate.minusDays(7);

        List<DailySummary> weekData = dailySummaryRepository.findByDateBetweenOrderByDate(startDate.toString(),endDate.toString());

        return Map.of(
                "weekData",weekData,
                "totalWeekTime",weekData.stream().mapToLong(DailySummary::getTotalScreenTimeSeconds).sum(),
                "averageDailyTime",weekData.stream().mapToLong(DailySummary::getTotalScreenTimeSeconds).average().orElse(0)
        );
    }
}
