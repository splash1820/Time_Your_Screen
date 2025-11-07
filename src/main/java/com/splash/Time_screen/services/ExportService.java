package com.splash.Time_screen.services;

import com.splash.Time_screen.models.ActivitySession;
import com.splash.Time_screen.repositories.ActivitySessionRepository;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.StringWriter;
import java.util.List;

@Service
public class ExportService {

    @Autowired
    private ActivitySessionRepository activitySessionRepository;

    public String exportToCSV(String startDate,String endDate) throws Exception{
        List<ActivitySession> sessions = activitySessionRepository.findByDateBetween(startDate, endDate);

        StringWriter sw = new StringWriter();
        CSVPrinter csvPrinter = new CSVPrinter(sw, CSVFormat.DEFAULT.builder()
                .setHeader("date","Application","Window Title","Start Time","End Time","Duration (minutes)","Category").build());

        for (ActivitySession session : sessions) {
            csvPrinter.printRecord(
                    session.getDate(),
                    session.getApplicationName(),
                    session.getWindowTitle(),
                    session.getStartTime(),
                    session.getEndTime(),
                    session.getDurationSeconds() /60,
                    session.getCategory()
            );
        }
        csvPrinter.flush();
        return sw.toString();
    }

}
