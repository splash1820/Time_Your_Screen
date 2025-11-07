package com.splash.Time_screen.services;

import com.sun.jna.platform.win32.Kernel32;
import com.sun.jna.platform.win32.User32;
import com.sun.jna.platform.win32.WinUser.LASTINPUTINFO;
import org.springframework.stereotype.Service;

@Service
public class IdleTimeDetector {

    private static final int IDLE_THRESHOLD_SECONDS = 120; //2 minutes
    public boolean isIdle(){
        return getIdleTimeSeconds() > IDLE_THRESHOLD_SECONDS;
    }

    public int getIdleTimeSeconds(){
        LASTINPUTINFO lastInfo = new LASTINPUTINFO();
        User32.INSTANCE.GetLastInputInfo(lastInfo);

        int currentTick = Kernel32.INSTANCE.GetTickCount();
        int idleMillis = currentTick - lastInfo.dwTime;

        return idleMillis/1000;
    }

}
