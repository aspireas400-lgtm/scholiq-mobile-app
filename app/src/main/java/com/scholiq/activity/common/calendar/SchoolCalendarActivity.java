package com.scholiq.activity.common.calendar;

import static com.scholiq.utils.SharedService.getAuthToken;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.CalendarView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.google.android.material.textview.MaterialTextView;
import com.scholiq.R;
import com.scholiq.api.ApiService;
import com.scholiq.api.RetrofitClient;
import com.scholiq.dto.CalendarHolidayEvent;
import com.scholiq.dto.HomeUser;
import com.scholiq.utils.SharedService;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;

public class SchoolCalendarActivity extends AppCompatActivity {

    private List<CalendarHolidayEvent> events;
    private EventsAdapter eventsAdapter;
    private ApiService calendarApiService;
    private MaterialTextView monthTitle;
    private CircularProgressIndicator progressIndicator;
    private SimpleDateFormat monthYearFormat;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.fragment_school_calendar_student);

        events = new ArrayList<>();
        monthYearFormat = new SimpleDateFormat("MMMM yyyy", Locale.getDefault());

        // Initialize views
        monthTitle = findViewById(R.id.month_title);
        progressIndicator = findViewById(R.id.progress_indicator);
        
        // Initialize RecyclerView
        RecyclerView recyclerView = findViewById(R.id.events_recycler_view);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        eventsAdapter = new EventsAdapter(new ArrayList<>());
        recyclerView.setAdapter(eventsAdapter);

        // Initialize CalendarView
        CalendarView calendarView = findViewById(R.id.calendar_view);

        // Initialize Retrofit and API service
        Retrofit retrofit = RetrofitClient.getClient();
        calendarApiService = retrofit.create(ApiService.class);

        // Set initial month title
        Calendar calendar = Calendar.getInstance();
        updateMonthTitle(calendar.get(Calendar.MONTH), calendar.get(Calendar.YEAR));

        // Fetch initial data
        showLoading();
        fetchCalendarEvents();

        // Handle month selection from CalendarView
        calendarView.setOnDateChangeListener(new CalendarView.OnDateChangeListener() {
            @Override
            public void onSelectedDayChange(@NonNull CalendarView view, int year, int month, int dayOfMonth) {
                showLoading();
                updateMonthTitle(month, year);
                loadEventsForSelectedMonth(month + 1, year);
            }
        });
    }

    private void showLoading() {
        progressIndicator.setVisibility(View.VISIBLE);
    }

    private void hideLoading() {
        progressIndicator.setVisibility(View.GONE);
    }

    private void updateMonthTitle(int month, int year) {
        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.MONTH, month);
        calendar.set(Calendar.YEAR, year);
        monthTitle.setText(monthYearFormat.format(calendar.getTime()));
    }

    private void fetchCalendarEvents() {
        // Get home user details
        HomeUser homeUser = SharedService.getUserDetailsFromSharedPreferences(this);
        String session = homeUser.getSession();
        Long schoolId = homeUser.getSchoolId();

        // Fetch calendar events from API
        Call<List<CalendarHolidayEvent>> call = calendarApiService.getCalendarEvents(schoolId, session, getAuthToken(this));
        call.enqueue(new Callback<List<CalendarHolidayEvent>>() {
            @Override
            public void onResponse(Call<List<CalendarHolidayEvent>> call, Response<List<CalendarHolidayEvent>> response) {
                hideLoading();
                if (response.isSuccessful() && response.body() != null) {
                    events.clear();
                    events.addAll(response.body());
                    loadEventsForCurrentMonth();
                } else {
                    Log.e("API Error", "Response code: " + response.code());
                    // TODO: Show error state
                }
            }

            @Override
            public void onFailure(Call<List<CalendarHolidayEvent>> call, Throwable t) {
                hideLoading();
                Log.e("API Failure", "Error: " + t.getMessage());
                // TODO: Show error state
            }
        });
    }

    private void loadEventsForCurrentMonth() {
        Calendar calendar = Calendar.getInstance();
        int currentMonth = calendar.get(Calendar.MONTH) + 1;
        loadEventsForSelectedMonth(currentMonth, calendar.get(Calendar.YEAR));
    }

    private void loadEventsForSelectedMonth(int selectedMonth, int year) {
        Calendar calendar = Calendar.getInstance();
        List<CalendarHolidayEvent> filteredEvents = new ArrayList<>();

        if (!events.isEmpty()) {
            for (CalendarHolidayEvent event : events) {
                if (checkForYearBetween(event, year)) {
                    if (event.getStart() != null && event.getEnd() != null) {
                        calendar.setTime(event.getStart());
                        int startMonth = calendar.get(Calendar.MONTH) + 1;

                        calendar.setTime(event.getEnd());
                        int endMonth = calendar.get(Calendar.MONTH) + 1;

                        if (selectedMonth >= startMonth && selectedMonth <= endMonth) {
                            filteredEvents.add(event);
                        }
                    } else if (event.getStart() != null) {
                        calendar.setTime(event.getStart());
                        int startMonth = calendar.get(Calendar.MONTH) + 1;
                        if (selectedMonth == startMonth) {
                            filteredEvents.add(event);
                        }
                    } else if (event.getEnd() != null) {
                        calendar.setTime(event.getEnd());
                        int endMonth = calendar.get(Calendar.MONTH) + 1;
                        if (selectedMonth == endMonth) {
                            filteredEvents.add(event);
                        }
                    }
                }
            }
        }

        hideLoading();
        eventsAdapter.updateEvents(filteredEvents);
    }

    private boolean checkForYearBetween(CalendarHolidayEvent event, int year) {
        if (event.getSession() == null) return false;
        
        String[] years = event.getSession().split("-");
        if (years.length != 2) return false;

        try {
            int startYear = Integer.parseInt(years[0].trim());
            int endYear = Integer.parseInt(years[1].trim());
            return year >= startYear && year <= endYear;
        } catch (NumberFormatException e) {
            Log.e("checkForYearBetween", "Invalid year format in session: " + event.getSession(), e);
            return false;
        }
    }
}
