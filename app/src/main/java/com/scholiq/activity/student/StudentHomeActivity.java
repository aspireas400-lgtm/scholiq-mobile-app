package com.scholiq.activity.student;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.scholiq.R;
import com.scholiq.activity.common.calendar.SchoolCalendarActivity;
import com.scholiq.activity.common.exam.view.ExamViwActivity;
import com.scholiq.activity.common.gallary.view.MediaStudentActivity;
import com.scholiq.activity.common.leave.ApplyLeaveActivity;
import com.scholiq.activity.common.message.chat.ChatListActivity;
import com.scholiq.activity.common.message.conference.RoomActivity;
import com.scholiq.activity.common.message.mail.MainMailActivity;
import com.scholiq.activity.common.notificationactivity.ViewNotification;
import com.scholiq.activity.common.pickuptransport.create.PickUpDropActivity;
import com.scholiq.activity.common.pickuptransport.view.PickUpDropView;
import com.scholiq.activity.common.studyMaterial.StudyMaterialStudentActivity;
import com.scholiq.activity.common.syllabus.ViewSyllabusActivity;
import com.scholiq.activity.common.transport.common.view.ViewTransportLocationActivity;
import com.scholiq.activity.student.attendance.AttendanceStudentActivity;
import com.scholiq.activity.student.dailyActivity.MainDailyActivity;
import com.scholiq.activity.student.fee.FeesStudentActivity;
import com.scholiq.activity.student.listener.RabbitMQHelper;
import com.scholiq.activity.student.profile.StudentProfileActivity;
import com.scholiq.activity.student.timetable.TimeTableStudentActivity;
import com.scholiq.dto.HomeUser;
import com.scholiq.utils.SharedService;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class StudentHomeActivity extends AppCompatActivity {
    private LinearLayout btnStudentProfile,
            btnAttendance,
            btnTimeTable,
            btnExamSchedule,
            btnMedia,
            btnSchoolCalendar,
            btnMessage,
            btnStudyMaterial,
            btnActivityMaterial,
            btn_apply_leave, transport_button, notification_button, syllabusButton, feeButton,chat_button,video_conference_button,pickup_drop_button;
    private ExecutorService executorService;
    private RabbitMQHelper rabbitMQHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.fragment_student_home);
        HomeUser homeUser = SharedService.getUserDetailsFromSharedPreferences(this);
        TextView studentNameTextView = findViewById(R.id.studentName);
        if (homeUser != null) {
            String studentName = homeUser.getName();
            studentNameTextView.setText(studentName != null ? studentName : "No Name Available");
        }
        setupButtons();
        checkNotificationPermission();
    }

    private void setupButtons() {
        feeButton = findViewById(R.id.fee_button);
        syllabusButton = findViewById(R.id.syllabus_button);
        transport_button = findViewById(R.id.transport_button);
        btnStudentProfile = findViewById(R.id.btn_student_profile);
        btnAttendance = findViewById(R.id.btnAttendance);
        btnTimeTable = findViewById(R.id.btn_time_table);
        btnExamSchedule = findViewById(R.id.btn_exam_schedule);
        btnMedia = findViewById(R.id.btn_media);
        btnSchoolCalendar = findViewById(R.id.btn_school_calendar);
        btnMessage = findViewById(R.id.btn_message);
        btnStudyMaterial = findViewById(R.id.btn_study_material);
        btnActivityMaterial = findViewById(R.id.btn_activity);
        btn_apply_leave = findViewById(R.id.btn_apply_leave);
        notification_button = findViewById(R.id.notification_button);
        pickup_drop_button= findViewById(R.id.pickup_drop_button);
        chat_button = findViewById(R.id.chat_button);
        video_conference_button = findViewById(R.id.video_conference_button);

        syllabusButton.setOnClickListener(v -> openActivity(ViewSyllabusActivity.class));
        btnStudentProfile.setOnClickListener(v -> openActivity(StudentProfileActivity.class));
        btnAttendance.setOnClickListener(v -> openActivity(AttendanceStudentActivity.class));
        feeButton.setOnClickListener(v -> openActivity(FeesStudentActivity.class));
        btnTimeTable.setOnClickListener(v -> openActivity(TimeTableStudentActivity.class));
        btnExamSchedule.setOnClickListener(v -> openActivity(ExamViwActivity.class));
        btnActivityMaterial.setOnClickListener(v -> showActivitySelectionDialog());
        btnMedia.setOnClickListener(v -> openActivity(MediaStudentActivity.class));
        btnSchoolCalendar.setOnClickListener(v -> openActivity(SchoolCalendarActivity.class));
        btnMessage.setOnClickListener(v -> openActivity(MainMailActivity.class));
        btnStudyMaterial.setOnClickListener(v -> openActivity(StudyMaterialStudentActivity.class));
        btn_apply_leave.setOnClickListener(v -> openActivity(ApplyLeaveActivity.class));
        transport_button.setOnClickListener(v -> openActivity(ViewTransportLocationActivity.class));
        notification_button.setOnClickListener(v -> openActivity(ViewNotification.class));
        if (chat_button != null)
            chat_button.setOnClickListener(view -> openActivity(ChatListActivity.class));
        if (video_conference_button != null)
            video_conference_button.setOnClickListener(view -> openActivity(RoomActivity.class));
        if (pickup_drop_button != null)
            pickup_drop_button.setOnClickListener(view -> showPickUpAuthorizationDialog());
    }



    private void showPickUpAuthorizationDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(getString(R.string.pickup_drop_title))
                .setItems(getResources().getStringArray(R.array.pickup_options), (dialog, which) -> {
                    if (which == 0) {
                        // navigateTo(PickupAuthorizationActivity.class);
                        openActivity(PickUpDropActivity.class);
                        Toast.makeText(this, getString(R.string.create_pickup), Toast.LENGTH_SHORT).show();
                    } else if (which == 1) {
                        openActivity(PickUpDropView.class);
                        Toast.makeText(this, getString(R.string.view_pickup), Toast.LENGTH_SHORT).show();
                    }
                })
                .show();
    }

    private void openActivity(Class<?> cls) {
        Intent intent = new Intent(this, cls);
        startActivity(intent);
    }


    private void showActivitySelectionDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(getString(R.string.activity_options_title))
                .setItems(getResources().getStringArray(R.array.activity_options), (dialog, which) -> {
                    String selectedType = (which == 0)
                            ? getString(R.string.assignment_selected)
                            : getString(R.string.daily_activity_selected);

                    Intent intent = new Intent(this, MainDailyActivity.class);
                    intent.putExtra("activityType", selectedType);
                    startActivity(intent);

                    Toast.makeText(this, selectedType, Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (executorService != null && !executorService.isShutdown()) {
            executorService.shutdown();
        }
    }

    private void checkNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                        new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 101);
            } else {
                startRabbitMQListener();
            }
        } else {
            startRabbitMQListener();
        }
    }

    private void startRabbitMQListener() {
        executorService = Executors.newSingleThreadExecutor();
        rabbitMQHelper = new RabbitMQHelper(this);
        executorService.execute(() -> rabbitMQHelper.listenForMessages());
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 101) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startRabbitMQListener();
            } else {
                Toast.makeText(this, "Notification permission denied", Toast.LENGTH_SHORT).show();
            }
        }
    }
}
