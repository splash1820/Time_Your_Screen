package com.splash.Time_screen.repositories;

import com.splash.Time_screen.models.ActivitySession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ActivitySessionRepository extends JpaRepository<ActivitySession, Long> {
    List<ActivitySession> findByDate(String date);
    List<ActivitySession> findByDateBetween(String startDate, String endDate);

    @Query("SELECT a FROM ActivitySession a WHERE a.date = :date ORDER BY a.startTime DESC")
    List<ActivitySession> findByDateOrderByStartTimeDesc(@Param("date") String date);

    @Query("SELECT a.applicationName,SUM(a.durationSeconds) as totalTime"+
            " FROM ActivitySession a WHERE a.date =:date "+
            "GROUP BY a.applicationName ORDER BY totalTime DESC")
    List<Object[]> findAppUsageByDate(@Param("date") String date);

    @Query("SELECT COALESCE(SUM(a.durationSeconds),0) FROM ActivitySession a WHERE a.date =:date")
    Long getTotalScreenTimeByDate(@Param("date") String date);

    @Query("SELECT HOUR(a.startTime) as hour,SUM(a.durationSeconds) as total "+
            "FROM ActivitySession a WHERE a.date BETWEEN :startDate AND :endDate "+
            "GROUP BY HOUR(a.startTime) ORDER BY hour")
    List<Object[]> getUsageByHour(@Param("startDate") String startDate, @Param("endDate") String endDate);

    @Query("SELECT a.windowTitle, SUM(a.durationSeconds) as totalTime " +
            "FROM ActivitySession a WHERE a.applicationName = :appName AND a.date = :date " +
            "GROUP BY a.windowTitle ORDER BY totalTime DESC")
    List<Object[]> findWebsiteUsageByAppAndDate(@Param("appName") String appName, @Param("date") String date);
}
