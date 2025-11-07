
package com.splash.Time_screen.services;

import com.splash.Time_screen.models.AppCategory;
import com.splash.Time_screen.models.CategoryRule;
import com.splash.Time_screen.repositories.CategoryRuleRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class CategoryService {

    @Autowired
    private CategoryRuleRepository categoryRuleRepository;

    public AppCategory categorize(String appName, String windowTitle) {
        // Priority 1: Specific Window Title match
        Optional<CategoryRule> windowRule = categoryRuleRepository
                .findByRuleTypeAndPattern(CategoryRule.RuleType.WINDOW_TITLE, windowTitle);
        if (windowRule.isPresent()) {
            return windowRule.get().getCategory();
        }

        // Priority 2: Website match (for browsers only)
        if (isBrowser(appName)) {
            String website = extractWebsite(windowTitle);
            if (!website.isEmpty()) {
                Optional<CategoryRule> websiteRule = categoryRuleRepository
                        .findByRuleTypeAndPattern(CategoryRule.RuleType.WEBSITE, website);
                if (websiteRule.isPresent()) {
                    return websiteRule.get().getCategory();
                }
            }
        }

        // Priority 3: App name match (inherits to all windows/websites)
        Optional<CategoryRule> appRule = categoryRuleRepository
                .findByRuleTypeAndPattern(CategoryRule.RuleType.APP, appName);
        if (appRule.isPresent()) {
            return appRule.get().getCategory();
        }

        return AppCategory.NEUTRAL;
    }

    public void setCategoryRule(CategoryRule.RuleType ruleType, String pattern, AppCategory category) {
        Optional<CategoryRule> existing = categoryRuleRepository
                .findByRuleTypeAndPattern(ruleType, pattern);

        if (existing.isPresent()) {
            CategoryRule rule = existing.get();
            rule.setCategory(category);
            rule.setUpdatedAt(LocalDateTime.now());
            categoryRuleRepository.save(rule);
        } else {
            CategoryRule newRule = new CategoryRule(ruleType, pattern, category);
            categoryRuleRepository.save(newRule);
        }
    }

    public List<CategoryRule> getAllRules() {
        return categoryRuleRepository.findAllByOrderByRuleTypeAsc();
    }

    public void deleteRule(Long ruleId) {
        categoryRuleRepository.deleteById(ruleId);
    }

    private boolean isBrowser(String appName) {
        String lower = appName.toLowerCase();
        return lower.contains("chrome") || lower.contains("firefox") ||
                lower.contains("edge") || lower.contains("brave") || lower.contains("opera");
    }

    private String extractWebsite(String title) {
        if (title.contains(" - ")) {
            String[] parts = title.split(" - ");
            if (parts.length >= 2) {
                return parts[parts.length - 1].trim();
            }
        }
        return "";
    }
}