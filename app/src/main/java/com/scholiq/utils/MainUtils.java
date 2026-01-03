package com.scholiq.utils;

import com.scholiq.dto.TimeDetails;

import java.text.SimpleDateFormat;
import java.time.Year;
import java.util.Locale;

public class MainUtils {

    public static String generateSessionYear() {
        int currentYear = 0;
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            currentYear = Year.now().getValue();
        }
        int nextYear = currentYear + 1;
        String currentYearPart = String.valueOf(currentYear).substring(2);
        String nextYearPart = String.valueOf(nextYear).substring(2);
        return currentYearPart + "-" + nextYearPart;
    }

    public static SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy hh:mm a", Locale.getDefault());


    public static String formatTime(TimeDetails time) {
        return String.format("%02d:%02d %s",
                Integer.parseInt(time.getHours()),
                Integer.parseInt(removeAMPM(time.getMinutes())),
                time.getPeriod());
    }

    public static String removeAMPM(String time) {
        if (time.contains("AM") || time.contains("PM")) {
            time = time.replace("AM", "").replace("PM", "").trim();
        }
        return time;
    }
}
