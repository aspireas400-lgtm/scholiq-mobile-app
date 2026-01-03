package com.scholiq.activity.student.attendance;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import com.scholiq.R;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class CalendarAdapter extends BaseAdapter {

    private Context context;
    private List<Date> daysList;
    private Map<Date, String> attendanceMap;
    private LayoutInflater inflater;

    public CalendarAdapter(Context context, List<Date> daysList, Map<Date, String> attendanceMap) {
        this.context = context;
        this.daysList = daysList;
        this.attendanceMap = attendanceMap;
        this.inflater = LayoutInflater.from(context);
    }

    @Override
    public int getCount() {
        return daysList.size();
    }

    @Override
    public Object getItem(int position) {
        return daysList.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        if (convertView == null) {
            convertView = inflater.inflate(R.layout.item_calendar_day, parent, false);
        }

        TextView dayTextView = convertView.findViewById(R.id.tv_day);
        TextView dayOfWeekTextView = convertView.findViewById(R.id.tv_day_of_week);
        TextView attendanceStatusTextView = convertView.findViewById(R.id.tv_attendance_status);

        Date date = daysList.get(position);

        // Format day and day of the week
        String dayString = new SimpleDateFormat("d", Locale.getDefault()).format(date);
        String dayOfWeekString = new SimpleDateFormat("EEE", Locale.getDefault()).format(date);

        dayTextView.setText(dayString);
        dayOfWeekTextView.setText(dayOfWeekString);

        // Get the attendance status for the specific day
        String status = getAttendanceStatusForDay(date);

        if (status != null) {
            attendanceStatusTextView.setText(getStatusText(status));
            setAttendanceColor(convertView, status);
        } else {
            attendanceStatusTextView.setText("-");
            convertView.setBackgroundColor(context.getResources().getColor(R.color.white));
        }

        return convertView;
    }

    // Get the attendance status by checking only the day of the month
    private String getAttendanceStatusForDay(Date currentDate) {
        Calendar currentCalendar = Calendar.getInstance();
        currentCalendar.setTime(currentDate);

        for (Date attendanceDate : attendanceMap.keySet()) {
            Calendar attendanceCalendar = Calendar.getInstance();
            attendanceCalendar.setTime(attendanceDate);

            // Compare only the day, month, and year
            if (currentCalendar.get(Calendar.YEAR) == attendanceCalendar.get(Calendar.YEAR) &&
                    currentCalendar.get(Calendar.MONTH) == attendanceCalendar.get(Calendar.MONTH) &&
                    currentCalendar.get(Calendar.DAY_OF_MONTH) == attendanceCalendar.get(Calendar.DAY_OF_MONTH)) {
                return attendanceMap.get(attendanceDate);
            }
        }

        return null;
    }

    private String getStatusText(String status) {
        switch (status) {
            case "Present": return "P";
            case "Absent": return "A";
            case "Holiday": return "H";
            case "Leave": return "L";
            case "Half Day": return "HD";
            case "Late": return "LT";
            default: return "-";
        }
    }

    private void setAttendanceColor(View view, String status) {
        int colorId;
        switch (status) {
            case "Present": colorId = R.color.green; break;
            case "Absent": colorId = R.color.red; break;
            case "Holiday": colorId = R.color.blue; break;
            case "Leave": colorId = R.color.yellow; break;
            case "Half Day": colorId = R.color.orange; break;
            case "Late": colorId = R.color.purple; break;
            default: colorId = R.color.white; break;
        }
        view.setBackgroundColor(context.getResources().getColor(colorId));
    }
}
