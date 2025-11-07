package com.splash.Time_screen.services;

import com.splash.Time_screen.models.ActivitySession;
import com.splash.Time_screen.repositories.ActivitySessionRepository;
import com.sun.jna.Native;
import com.sun.jna.platform.win32.*;
import com.sun.jna.ptr.IntByReference;
import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import com.sun.jna.platform.win32.WinDef.HWND;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;


@Service
public class WindowsScreenTimeService {
    @Autowired
    private ActivitySessionRepository activitySessionRepository;

    @Autowired
    private CategoryService categoryService;

    @Autowired
    private IdleTimeDetector idleTimeDetector;

    @Autowired
    private TrayIconService trayIconService;

    private ActivitySession currentSession;
    private String  lastActiveWindow = "";
    private String lastAppName = "";
    private boolean wasIdle = false;

    @Scheduled(fixedRate = 3000) // 3s
    public void trackActiveWindow() {
        try{
            //is in idle state?
            boolean isIdle = idleTimeDetector.isIdle();

            if(isIdle && !wasIdle){
                //Just became idle - end current session
                if(currentSession!=null){
                    endCurrentSession();
                    System.out.println("User idle - paused tracking");
                }
                wasIdle = true;
                return;
            }else if(!isIdle && wasIdle) {
                //Coming back from idle
                System.out.println("User active again - resuming tracking");
            }else if(isIdle){
                return;
            }

            WindowInfo windowInfo = getCurrentActiveWindow();

            if(windowInfo != null && windowInfo.isValid()) {
                String currentIdentifier = windowInfo.applicationName+"|"+windowInfo.windowTitle;
                String previousIdentifier = lastAppName;
                System.out.println("current identifier: "+currentIdentifier);
                System.out.println("previous identifier: "+previousIdentifier);
                if(!currentIdentifier.equals(previousIdentifier)) {
                    if (currentSession != null) {
                        endCurrentSession();
                    }

                    //start new session
                    startNewSession(windowInfo.applicationName,windowInfo.windowTitle);
                    lastAppName = currentIdentifier;
                    lastActiveWindow = windowInfo.windowTitle;
                }
            }

        } catch (Exception e) {
            System.err.println("Error while tracking active window: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private WindowInfo getCurrentActiveWindow() {
        try {
            HWND hwnd = User32.INSTANCE.GetForegroundWindow();
            if(hwnd == null) return null;

            //Get window title
            char[] windowText = new char[512];
            int titleLength = User32.INSTANCE.GetWindowText(hwnd,windowText,512);
            String windowTitle = titleLength > 0 ? Native.toString(windowText).trim() : "";
            System.out.println("window title extracted: "+windowTitle);

            //Get process id
            IntByReference pid = new IntByReference();
            User32.INSTANCE.GetWindowThreadProcessId(hwnd,pid);

            if(pid.getValue() ==0) return null;

            //Getting a process name
            String processName = getProcessName(pid.getValue());

            //Extract website from browser title
            if(isBrowser(processName)){
                String website = extractWebsite(windowTitle,processName);
//                if(!website.isEmpty()){
//                    windowTitle = website;
//                }
            }

            return new WindowInfo(processName,windowTitle);
        } catch (Exception e) {
            System.err.println("Error in getting current Active window: " + e.getMessage());
            return null;
        }
    }

    private String getProcessName(int pid) {
        try {
            WinNT.HANDLE processHandle = Kernel32.INSTANCE.OpenProcess(
                    Kernel32.PROCESS_QUERY_INFORMATION | Kernel32.PROCESS_VM_READ,
                    false,
                    pid
            );

            if(processHandle!=null){
                char[] exePathBuffer = new char[1024];
                IntByReference size = new IntByReference(exePathBuffer.length);

                if(Psapi.INSTANCE.GetModuleFileNameExW(processHandle,null,exePathBuffer,size.getValue())>0){
                    String fullPath = Native.toString(exePathBuffer);
                    Kernel32.INSTANCE.CloseHandle(processHandle);

                    //Extract just the executable name
                    String exeName = fullPath.substring(fullPath.lastIndexOf('\\')+1);

                    //remove .exe extension
                    if(exeName.toLowerCase().endsWith(".exe")){
                        exeName = exeName.substring(0,exeName.length()-4);
                    }
                    return exeName;
                }
                Kernel32.INSTANCE.CloseHandle(processHandle);
            }
        } catch (Exception e) {
            System.err.println("Error in getting process name for PID: " + pid
            + ": " + e.getMessage());
        }
        return "Unknown Application";
    }


    private void startNewSession(String appName, String windowTitle) {
        if(appName == null || appName.isEmpty()){
            appName = "Unknown";
        }
        if(windowTitle == null){
            windowTitle = "";
        }

        currentSession = new ActivitySession(appName,windowTitle, LocalDateTime.now());
        currentSession.setCategory(categoryService.categorize(appName,windowTitle));
//        System.out.println("Started tracking: "+appName+"-"+windowTitle);
    }
    private void endCurrentSession() {
        if(currentSession != null) {
            LocalDateTime endTime = LocalDateTime.now();
            currentSession.setEndTime(endTime);

            long duration = ChronoUnit.SECONDS.between(currentSession.getStartTime(), currentSession.getEndTime());
            currentSession.setDurationSeconds(duration);

            if(duration>=5){
                activitySessionRepository.save(currentSession);
                trayIconService.updateTooltip();
           //     System.out.println("Saved session: "+currentSession.getApplicationName()+"("+duration+"s)");
            }
        }
    }

    private static class WindowInfo {
        String applicationName;
        String windowTitle;

        WindowInfo(String applicationName, String windowTitle) {
            this.applicationName = applicationName;
            this.windowTitle = windowTitle;
        }
        boolean isValid() {
            return applicationName != null && !applicationName.isEmpty() && windowTitle != null && !windowTitle.isEmpty();
        }
    }

    public boolean isBrowser(String appName) {
        String lower = appName.toLowerCase();
        return lower.contains("chrome") || lower.contains("firefox") || lower.contains("safari")||lower.contains("msedge") || lower.contains("brave") || lower.contains("opera");
    }

    public String extractWebsite(String title,String appName){
        //Assuming Most browsers show:"Page Title - Website"
        if(appName.equals("msedge")){
            if(title.contains("- Search")){
                return "Search";
            }
         String[] parts = title.split(" ");
         return parts[0];
        }
        System.out.println("Title passed 1st test: "+title);
        if(title.contains(" - ") || title.contains(" — ")){
            System.out.println("Title passed 2nd test: "+title);

            String[] parts = title.split(" - | — ");

            if(parts.length >=2){
                return parts[parts.length-2].trim();
            }

        }
        return title;
    }

    @PreDestroy
    public void onShutdown() {
        if (currentSession != null) {
            endCurrentSession();
//            System.out.println("Saved final session before shutdown");
        }
    }

}

