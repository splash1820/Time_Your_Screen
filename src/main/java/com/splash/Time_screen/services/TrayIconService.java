package com.splash.Time_screen.services;

import com.splash.Time_screen.repositories.ActivitySessionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.net.URI;

@Service
public class TrayIconService {

    @Autowired
    private ActivitySessionRepository activitySessionRepository;

    private TrayIcon trayIcon;


    public void initialize(){
        System.setProperty("java.awt.headless", "false");
        if(!SystemTray.isSupported()){
            System.out.println("System tray is not supported");
            return;
        }
        SwingUtilities.invokeLater(() -> {
            try{
                SystemTray tray = SystemTray.getSystemTray();

                //Create a simple icon programmatically
                BufferedImage image = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g = image.createGraphics();
                g.setColor(Color.BLUE);
                g.fillOval(2,2,12,12);
                g.dispose();

                PopupMenu popupMenu = new PopupMenu();

                MenuItem openItem = new MenuItem("Open Dashboard");
                openItem.addActionListener(e -> openBrowser());

                MenuItem statsItem = new MenuItem("Today's Stats");
                statsItem.addActionListener(e -> showStats());

                MenuItem exitItem = new MenuItem("Exit");
                exitItem.addActionListener(e -> {
                    tray.remove(trayIcon);
                    System.exit(0);
                });

                popupMenu.add(openItem);
                popupMenu.add(statsItem);
                popupMenu.addSeparator();
                popupMenu.add(exitItem);

                trayIcon = new TrayIcon(image, "Screen Time Tracker", popupMenu);
                trayIcon.setImageAutoSize(true);
                trayIcon.addActionListener(e -> openBrowser());

                tray.add(trayIcon);
                updateTooltip();
            }catch(Exception e){
                System.err.println("Error creating system tray: "+e.getMessage());
            }
        });
    }

    public void updateTooltip(){
        if(trayIcon !=null) {
            String today = java.time.LocalDate.now().toString();
            Long totalSeconds = activitySessionRepository.getTotalScreenTimeByDate(today);
            if (totalSeconds == null) totalSeconds = 0L;

            int hours = (int) (totalSeconds / 3600);
            int minutes = (int) ((totalSeconds % 3600) / 60);

            trayIcon.setToolTip("Screen Time: " + hours + "h " + minutes + "m");
        }
    }

    private void openBrowser(){
        try {
            Desktop.getDesktop().browse(new URI("http://localhost:8080"));
        }catch (Exception e){
            System.err.println("Error browsing URL: "+e.getMessage());
        }
    }

    private void showStats(){
        if(trayIcon ==null) return;

        String today = java.time.LocalDate.now().toString();
        Long totalSeconds = activitySessionRepository.getTotalScreenTimeByDate(today);

        if (totalSeconds == null) totalSeconds = 0L;

        int hours = (int) (totalSeconds / 3600);
        int minutes = (int) ((totalSeconds % 3600) / 60);

        trayIcon.displayMessage(
                "Today's Screen Time",
                hours+"h "+minutes+"m",
                TrayIcon.MessageType.INFO
        );
    }

}
