package com.splash.Time_screen.models;

import jakarta.persistence.*;

@Entity
@Table(name = "daily_summaries")
public class DailySummary {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "date",unique = true)
    private String date;

    @Column(name = "total_screen_time_seconds")
    private Long totalScreenTimeSeconds;

    @Column(name = "most_used_app")
    private String mostUsedApp;

    @Column(name = "most_used_app_time")
    private Long mostUsedAppTime;

    public DailySummary(){}

    public DailySummary(String date, Long totalScreenTimeSeconds) {
        this.date = date;
        this.totalScreenTimeSeconds = totalScreenTimeSeconds;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getDate() {
        return date;
    }

    public void setDate(String date) {
        this.date = date;
    }

    public Long getTotalScreenTimeSeconds() {
        return totalScreenTimeSeconds;
    }

    public void setTotalScreenTimeSeconds(Long totalScreenTimeSeconds) {
        this.totalScreenTimeSeconds = totalScreenTimeSeconds;
    }

    public String getMostUsedApp() {
        return mostUsedApp;
    }

    public void setMostUsedApp(String mostUsedApp) {
        this.mostUsedApp = mostUsedApp;
    }

    public Long getMostUsedAppTime() {
        return mostUsedAppTime;
    }

    public void setMostUsedAppTime(Long mostUsedAppTime) {
        this.mostUsedAppTime = mostUsedAppTime;
    }
}
