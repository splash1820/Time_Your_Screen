package com.splash.Time_screen.repositories;

import com.splash.Time_screen.models.CategoryRule;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface CategoryRuleRepository extends JpaRepository<CategoryRule,Long>{
    List<CategoryRule> findByRuleType(CategoryRule.RuleType ruleType);

    Optional<CategoryRule> findByRuleTypeAndPattern(CategoryRule.RuleType ruleType, String pattern);

    List<CategoryRule> findAllByOrderByRuleTypeAsc();
}
