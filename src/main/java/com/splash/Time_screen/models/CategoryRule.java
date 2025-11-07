package com.splash.Time_screen.models;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "category_rules")
public class CategoryRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "rule_type")
    private RuleType ruleType; // WINDOW_TITLE, WEBSITE, APP

    @Column(name = "pattern")
    private String pattern; // The text to match

    @Enumerated(EnumType.STRING)
    @Column(name = "category")
    private AppCategory category;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public enum RuleType {
        WINDOW_TITLE,
        WEBSITE,
        APP
    }

    // Constructors, getters, setters
    public CategoryRule() {}

    public CategoryRule(RuleType ruleType, String pattern, AppCategory category) {
        this.ruleType = ruleType;
        this.pattern = pattern;
        this.category = category;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public RuleType getRuleType() { return ruleType; }
    public void setRuleType(RuleType ruleType) { this.ruleType = ruleType; }

    public String getPattern() { return pattern; }
    public void setPattern(String pattern) { this.pattern = pattern; }

    public AppCategory getCategory() { return category; }
    public void setCategory(AppCategory category) { this.category = category; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
