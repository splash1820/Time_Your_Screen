package com.splash.Time_screen.models;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "activity_sessions",indexes = {
        @Index(name = "idx_date" , columnList = "date"),
        @Index(name = "idx_app_date",columnList = "application_name ,date"),
        @Index(name = "idx_category",columnList = "category")
})
public class ActivitySession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "application_name")
    private String applicationName;

    @Column(name = "window_title")
    private String windowTitle;

    @Column(name="start_time")
    private LocalDateTime startTime;

    @Column(name = "end_time")
    private LocalDateTime endTime;

    @Column(name = "duration_seconds")
    private Long durationSeconds;

    @Column(name = "date")
    private String date; //Format : YY-MM-DD

    @Enumerated(EnumType.STRING)
    @Column(name="category")
    private AppCategory category;

    public ActivitySession() {}

    public ActivitySession(String applicationName, String windowTitle, LocalDateTime startTime) {
        this.applicationName = applicationName;
        this.windowTitle = windowTitle;
        this.startTime = startTime;
        this.date = startTime.toLocalDate().toString();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getApplicationName() {
        return applicationName;
    }

    public void setApplicationName(String applicationName) {
        this.applicationName = applicationName;
    }

    public String getWindowTitle() {
        return windowTitle;
    }

    public void setWindowTitle(String windowTitle) {
        this.windowTitle = windowTitle;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalDateTime startTime) {
        this.startTime = startTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalDateTime endTime) {
        this.endTime = endTime;
    }

    public Long getDurationSeconds() {
        return durationSeconds;
    }

    public void setDurationSeconds(Long durationSeconds) {
        this.durationSeconds = durationSeconds;
    }

    public String getDate() {
        return date;
    }

    public void setDate(String date) {
        this.date = date;
    }

    public AppCategory getCategory() {return category;}
    public void setCategory(AppCategory category) {this.category = category;}
}
