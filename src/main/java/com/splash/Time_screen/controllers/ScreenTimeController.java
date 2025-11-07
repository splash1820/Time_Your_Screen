package com.splash.Time_screen.controllers;

import com.splash.Time_screen.models.*;
import com.splash.Time_screen.repositories.ActivitySessionRepository;
import com.splash.Time_screen.repositories.DailyGoalRepository;
import com.splash.Time_screen.repositories.DailySummaryRepository;
import com.splash.Time_screen.services.AnalyticsService;
import com.splash.Time_screen.services.CategoryService;
import com.splash.Time_screen.services.ExportService;
import com.splash.Time_screen.services.WindowsScreenTimeService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/screentime")
@CrossOrigin("*")
public class ScreenTimeController {

    @Autowired
    private ActivitySessionRepository activitySessionRepository;

    @Autowired
    private DailySummaryRepository dailySummaryRepository;

    @Autowired
    private AnalyticsService analyticsService;

    @Autowired
    private DailyGoalRepository dailyGoalRepository;
    @Autowired
    private ExportService exportService;

    @Autowired
    private WindowsScreenTimeService windowsScreenTimeService;

    @Autowired
    private CategoryService categoryService;

    @GetMapping("/today")
    public List<Map<String, Object>> getTodaysSessions() {
        String today = LocalDate.now().toString();
        List<ActivitySession> sessions = activitySessionRepository.findByDateOrderByStartTimeDesc(today);

        // Aggregate sessions by application name
        Map<String, Long> appDurations = new java.util.LinkedHashMap<>();
        Map<String, LocalDateTime> appLastTime = new java.util.HashMap<>();

        for (ActivitySession session : sessions) {
            String appName = session.getApplicationName();
            Long duration = session.getDurationSeconds();

            appDurations.put(appName, appDurations.getOrDefault(appName, 0L) + duration);

            // Keep track of most recent time for each app
            if (!appLastTime.containsKey(appName) ||
                    session.getStartTime().isAfter(appLastTime.get(appName))) {
                appLastTime.put(appName, session.getStartTime());
            }
        }

        // Convert to list of maps for JSON response
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map.Entry<String, Long> entry : appDurations.entrySet()) {
            Map<String, Object> appData = new HashMap<>();
            appData.put("applicationName", entry.getKey());
            appData.put("durationSeconds", entry.getValue());
            appData.put("startTime", appLastTime.get(entry.getKey()));
            result.add(appData);
        }

        // Sort by duration (descending)
        result.sort((a, b) -> Long.compare(
                (Long) b.get("durationSeconds"),
                (Long) a.get("durationSeconds")
        ));

        return result;
    }

    @GetMapping("/date/{date}")
    public List<ActivitySession> getSessionByDate(@PathVariable String date) {
        return activitySessionRepository.findByDateOrderByStartTimeDesc(date);
    }

    @GetMapping("/summary/today")
    public Map<String,Object> getTodaysSummary() {
        String today = LocalDate.now().toString();
        Long totalScreenTime = activitySessionRepository.getTotalScreenTimeByDate(today);
        List<Object[]>  appUsage = activitySessionRepository.findAppUsageByDate(today);

        List<Map<String,Object>> appUsageMap = new ArrayList<>();
        for (Object[] row : appUsage) {
            Map<String,Object> usageMap = new HashMap<>();
            usageMap.put("appName",row[0]);
            usageMap.put("duration",row[1]);
            appUsageMap.add(usageMap);
        }

        Map<String,Object> result = new HashMap<>();
        result.put("date",today);
        result.put("totalScreenTimeSeconds",totalScreenTime!=null?totalScreenTime:0L);
        result.put("appUsage",appUsageMap);
        return result;
    }

    @GetMapping("/summary/weekly")
    public Map<String,Object> getWeeklyStats() {
        return analyticsService.getWeeklyStats();
    }

    @GetMapping("/summary/history")
    public List<DailySummary> getHistorySummaries() {
        return dailySummaryRepository.findTop30ByOrderByDateDesc();
    }

    @PostMapping("/generate-summary/{date}")
    public void generateSummary(@PathVariable String date) {
        analyticsService.generateDailySummaryForDate(date);
    }

    @GetMapping("/today/aggregated")
    public List<Map<String, Object>> getTodaysAggregatedSessions() {
        String today = LocalDate.now().toString();
        List<Object[]> appUsage = activitySessionRepository.findAppUsageByDate(today);

        List<Map<String, Object>> result = new ArrayList<>();
        for (Object[] usage : appUsage) {
            Map<String, Object> appData = new HashMap<>();
            appData.put("applicationName", usage[0]);
            appData.put("durationSeconds", ((Number) usage[1]).longValue());
            result.add(appData);
        }

        return result;
    }

    @GetMapping("/summary/productivity")
    public Map<String,Object> getProductivityStats() {
        String today = LocalDate.now().toString();
        List<ActivitySession> sessions = activitySessionRepository.findByDate(today);

        long productive = 0,neutral = 0,entertainment = 0;

        for (ActivitySession session : sessions) {
            long duration = session.getDurationSeconds() !=null?session.getDurationSeconds():0;
            AppCategory category = session.getCategory();

            if(category == AppCategory.PRODUCTIVE) productive+=duration;
            else if(category == AppCategory.ENTERTAINMENT) entertainment+=duration;
            else neutral+=duration;
        }

        long total = productive + entertainment + neutral;

        return Map.of(
                "productive",productive,
                "neutral",neutral,
                "entertainment",entertainment,
                "total",total,
                "productivityScore",total > 0 ? (int)((productive*100.0)/total) : 0
        );
    }

    @GetMapping("/goals")
    public DailyGoal getGoals(){
        return dailyGoalRepository.findAll().stream()
                .findFirst()
                .orElse(new DailyGoal());
    }

    @PostMapping("/goals")
    public DailyGoal updateGoals(@RequestBody DailyGoal goals) {
        DailyGoal existing = dailyGoalRepository.findAll().stream()
                .findFirst()
                .orElse(new DailyGoal());

        if(goals.getTotalLimitSeconds() != null) existing.setTotalLimitSeconds(goals.getTotalLimitSeconds());
        if(goals.getEntertainmentLimitSeconds() != null) existing.setEntertainmentLimitSeconds(goals.getEntertainmentLimitSeconds());
        if(goals.getProductiveGoalSeconds() != null) existing.setProductiveGoalSeconds(goals.getProductiveGoalSeconds());

        return dailyGoalRepository.save(existing);
    }

    @GetMapping("/goals/status")
    public Map<String,Object> getGoalsStatus() {
        DailyGoal goals = getGoals();
        Map<String,Object> productivity = getProductivityStats();

        long totalTime = (Long) productivity.get("total");
        long entertainment = (Long) productivity.get("entertainment");
        long productive = (Long) productivity.get("productive");

        return Map.of(
                "totalLimit",goals.getTotalLimitSeconds(),
                "totalUsed",totalTime,
                "totalRemaining",Math.max(0,goals.getTotalLimitSeconds() - totalTime),
                "totalPercentage",goals.getTotalLimitSeconds() > 0?
                        (int)((totalTime*100.0) / goals.getTotalLimitSeconds()) : 0,
                "entertainmentLimit",entertainment,
                "entertainmentRemaining",Math.max(0,goals.getEntertainmentLimitSeconds()-entertainment),
                "productiveGoal",goals.getProductiveGoalSeconds(),
                "productiveAchieved",productive,
                "productivePercentage",goals.getProductiveGoalSeconds()>0?
                        (int)((productive*100.0)/goals.getProductiveGoalSeconds()) :0
        );
    }

    @GetMapping("/summary/date/{date}")
    public Map<String, Object> getSummaryByDate(@PathVariable String date) {
        Long totalTime = activitySessionRepository.getTotalScreenTimeByDate(date);
        List<Object[]> appUsage = activitySessionRepository.findAppUsageByDate(date);

        List<Map<String, Object>> appUsageList = new ArrayList<>();
        for (Object[] usage : appUsage) {
            Map<String, Object> usageMap = new HashMap<>();
            usageMap.put("appName", usage[0]);
            usageMap.put("duration", usage[1]);
            appUsageList.add(usageMap);
        }
        return Map.of(
                "date", date,
                "totalScreenTimeSeconds", totalTime != null ? totalTime : 0L,
                "appUsage", appUsageList
        );
    }

    @GetMapping("/date/{date}/aggregated")
    public List<Map<String, Object>> getAggregatedSessionsByDate(@PathVariable String date) {
        List<Object[]> appUsage = activitySessionRepository.findAppUsageByDate(date);

        List<Map<String, Object>> result = new ArrayList<>();
        for (Object[] usage : appUsage) {
            Map<String, Object> appData = new HashMap<>();
            appData.put("applicationName", usage[0]);
            appData.put("durationSeconds", ((Number) usage[1]).longValue());
            result.add(appData);
        }

        return result;
    }

    @GetMapping("/summary/productivity/{date}")
    public Map<String, Object> getProductivityStatsByDate(@PathVariable String date) {
        List<ActivitySession> sessions = activitySessionRepository.findByDate(date);

        long productive = 0, neutral = 0, entertainment = 0;

        for (ActivitySession session : sessions) {
            long duration = session.getDurationSeconds() != null ? session.getDurationSeconds() : 0;
            AppCategory category = session.getCategory();

            if (category == AppCategory.PRODUCTIVE) productive += duration;
            else if (category == AppCategory.ENTERTAINMENT) entertainment += duration;
            else neutral += duration;
        }

        long total = productive + neutral + entertainment;

        return Map.of(
                "productive", productive,
                "neutral", neutral,
                "entertainment", entertainment,
                "total", total,
                "productivityScore", total > 0 ? (int)((productive * 100.0) / total) : 0
        );
    }

    @GetMapping("/goals/status/{date}")
    public Map<String, Object> getGoalsStatusByDate(@PathVariable String date) {
        DailyGoal goals = getGoals();
        Map<String, Object> productivity = getProductivityStatsByDate(date);

        long totalTime = (Long) productivity.get("total");
        long entertainment = (Long) productivity.get("entertainment");
        long productive = (Long) productivity.get("productive");

        return Map.of(
                "totalLimit", goals.getTotalLimitSeconds(),
                "totalUsed", totalTime,
                "totalRemaining", Math.max(0, goals.getTotalLimitSeconds() - totalTime),
                "totalPercentage", goals.getTotalLimitSeconds() > 0 ?
                        (int)((totalTime * 100.0) / goals.getTotalLimitSeconds()) : 0,

                "entertainmentLimit", goals.getEntertainmentLimitSeconds(),
                "entertainmentUsed", entertainment,
                "entertainmentRemaining", Math.max(0, goals.getEntertainmentLimitSeconds() - entertainment),

                "productiveGoal", goals.getProductiveGoalSeconds(),
                "productiveAchieved", productive,
                "productivePercentage", goals.getProductiveGoalSeconds() > 0 ?
                        (int)((productive * 100.0) / goals.getProductiveGoalSeconds()) : 0
        );
    }

    @GetMapping("/export/csv")
    public ResponseEntity<String> exportCsv(
            @RequestParam(required = false)String startDate,
            @RequestParam(required = false)String endDate
    ) {
        try{
            if(startDate==null) startDate = LocalDate.now().minusDays(30).toString();
            if(endDate==null) endDate = LocalDate.now().toString();

            String csv = exportService.exportToCSV(startDate,endDate);

            return ResponseEntity.ok()
                    .header("Content-Disposition","attachment; filename=screentime_"+startDate+"_to_"+endDate+".csv")
                    .header("Content-Type","text/csv")
                    .body(csv);
        }catch(Exception e){
            return ResponseEntity.internalServerError().body("Error exporting data: "+e.getMessage());
        }
    }

    @GetMapping("/heatmap/{date}")
    public Map<String, Object> getHeatmap(@PathVariable String date) {
        //should change this ->
        String endDate = date;
        String startDate = date;

        List<Object[]> hourlyData = activitySessionRepository.getUsageByHour(startDate, endDate);

        Map<Integer,Long> hoursMap = new HashMap<>();
        for(int i=0;i<24;i++){
            hoursMap.put(i,0L);
        }

        for(Object[] data: hourlyData){
            Integer hour = (Integer) data[0];
            Long total = ((Number) data[1]).longValue();
            hoursMap.put(hour,total/60);
        }
        return Map.of("hourlyUsage", hoursMap);
    }

    @GetMapping("/app/{appName}/websites")
    public List<Map<String, Object>> getWebsiteBreakdown(
            @PathVariable String appName,
            @RequestParam(required = false) String date) {

        if(date ==null) date = LocalDate.now().toString();

        List<Object[]> websites = activitySessionRepository.findWebsiteUsageByAppAndDate(appName,date);


        List<Map<String, Object>> websiteList = new ArrayList<>();
        for(Object[] website: websites){
            Map<String, Object> websiteData = new HashMap<>();
            websiteData.put("website", website[0]);
            websiteData.put("durationSeconds", ((Number)website[    1]).longValue());
            websiteList.add(websiteData);
        }
        System.out.println(websiteList);
        return websiteList;
    }


    @GetMapping("/category/rules")
    public List<CategoryRule> getCategoryRules() {
        return categoryService.getAllRules();
    }

    @PostMapping("/category/rule")
    public void setCategoryRule(@RequestBody Map<String, String> request) {
        CategoryRule.RuleType ruleType = CategoryRule.RuleType.valueOf(request.get("ruleType"));
        String pattern = request.get("pattern");
        AppCategory category = AppCategory.valueOf(request.get("category"));

        categoryService.setCategoryRule(ruleType, pattern, category);
    }

    @DeleteMapping("/category/rule/{id}")
    public void deleteRule(@PathVariable Long id) {
        categoryService.deleteRule(id);
    }


    @GetMapping("/category/options")
    public Map<String, Object> getCategoryOptions() {
        String today = LocalDate.now().toString();
        List<ActivitySession> sessions = activitySessionRepository.findByDate(today);
        List<CategoryRule> rules = categoryService.getAllRules();

        // Create maps for quick lookup
        Map<String, AppCategory> appRules = new HashMap<>();
        Map<String, AppCategory> websiteRules = new HashMap<>();
        Map<String, AppCategory> windowRules = new HashMap<>();

        for (CategoryRule rule : rules) {
            switch (rule.getRuleType()) {
                case APP -> appRules.put(rule.getPattern(), rule.getCategory());
                case WEBSITE -> websiteRules.put(rule.getPattern(), rule.getCategory());
                case WINDOW_TITLE -> windowRules.put(rule.getPattern(), rule.getCategory());
            }
        }

        // Collect items with their inherited categories
        Map<String, String> apps = new HashMap<>();
        Map<String, List<Map<String, Object>>> websitesByBrowser = new HashMap<>();
        Map<String, List<Map<String, Object>>> windowsByApp = new HashMap<>();

        for (ActivitySession session : sessions) {
            String app = session.getApplicationName();
            String windowTitle = session.getWindowTitle();

            // Apps
            apps.put(app, appRules.getOrDefault(app, AppCategory.NEUTRAL).name());

            //Group window titles by app
            windowsByApp.putIfAbsent(app, new ArrayList<>());
            // Window titles with inheritance info
            Map<String, Object> windowInfo = new HashMap<>();
            windowInfo.put("text", windowTitle);
            windowInfo.put("app", app);

            if (windowRules.containsKey(windowTitle)) {
                windowInfo.put("category", windowRules.get(windowTitle).name());
                windowInfo.put("inherited", false);
            } else if (windowsScreenTimeService.isBrowser(app)) {
                String website = windowsScreenTimeService.extractWebsite(windowTitle,app);
                System.out.println("extracted website: "+website);
                if (!website.isEmpty() && websiteRules.containsKey(website)) {
                    windowInfo.put("category", websiteRules.get(website).name());
                    windowInfo.put("inherited", true);
                    windowInfo.put("inheritedFrom", "website");
                } else if (appRules.containsKey(app)) {
                    windowInfo.put("category", appRules.get(app).name());
                    windowInfo.put("inherited", true);
                    windowInfo.put("inheritedFrom", "app");
                }
            } else if (appRules.containsKey(app)) {
                windowInfo.put("category", appRules.get(app).name());
                windowInfo.put("inherited", true);
                windowInfo.put("inheritedFrom", "app");
            }



            // Avoid duplicates in windowsByApp
            if (!windowsByApp.containsKey(app)) {
                windowsByApp.put(app, new ArrayList<>());
            }
            boolean exists = windowsByApp.get(app).stream()
                    .anyMatch(w -> w.get("text").equals(windowTitle));
            if (!exists) {
                windowsByApp.get(app).add(windowInfo);
            }

            // Avoid duplicates in websitesByBrowser
            if (windowsScreenTimeService.isBrowser(app)) {
                String website = windowsScreenTimeService.extractWebsite(windowTitle,app);
                if (!website.isEmpty()) {
                    if (!websitesByBrowser.containsKey(app)) {
                        websitesByBrowser.put(app, new ArrayList<>());
                    }

                    Map<String, Object> websiteInfo = new HashMap<>();
                    websiteInfo.put("text", website);
                    websiteInfo.put("app", app);

                    if (websiteRules.containsKey(website)) {
                        websiteInfo.put("category", websiteRules.get(website).name());
                        websiteInfo.put("inherited", false);
                    } else if (appRules.containsKey(app)) {
                        websiteInfo.put("category", appRules.get(app).name());
                        websiteInfo.put("inherited", true);
                        websiteInfo.put("inheritedFrom", "app");
                    } else {
                        websiteInfo.put("category", "NEUTRAL");
                        websiteInfo.put("inherited", false);
                    }

                    boolean websiteExists = websitesByBrowser.get(app).stream()
                            .anyMatch(w -> w.get("text").equals(website));
                    if (!websiteExists) {
                        websitesByBrowser.get(app).add(websiteInfo);
                    }
                }
            }
        }

        return Map.of(
                "apps", apps,
                "websites", websitesByBrowser,
                "windowTitles",windowsByApp
        );
    }
}
