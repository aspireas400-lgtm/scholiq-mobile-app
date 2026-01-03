package com.scholiq.activity.staff;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.scholiq.ProfileActivity;
import com.scholiq.R;
import com.scholiq.activity.admin.salary.ViewSalaryActivity;
import com.scholiq.activity.common.assignmentdailyactivity.AssignmentDailyActivity;
import com.scholiq.activity.common.attendance.AttendanceActivity;
import com.scholiq.activity.common.calendar.SchoolCalendarActivity;
import com.scholiq.activity.common.exam.view.ExamViwActivity;
import com.scholiq.activity.common.gallary.view.MediaStudentActivity;
import com.scholiq.activity.common.leave.ApplyLeaveActivity;
import com.scholiq.activity.common.leave.ApprovedLeaveStudentActivity;
import com.scholiq.activity.common.message.chat.ChatListActivity;
import com.scholiq.activity.common.message.conference.RoomActivity;
import com.scholiq.activity.common.message.mail.MainMailActivity;
import com.scholiq.activity.common.notificationactivity.ViewNotification;
import com.scholiq.activity.common.pickuptransport.create.PickupAuthorizationActivity;
import com.scholiq.activity.common.pickuptransport.view.PickUpDropView;
import com.scholiq.activity.common.studyMaterial.CreateStudyMaterialActivity;
import com.scholiq.activity.common.studyMaterial.StudyMaterialStudentActivity;
import com.scholiq.activity.common.transport.common.create.CreateTransportLocationActivity;
import com.scholiq.activity.common.transport.common.view.ViewTransportLocationActivity;
import com.scholiq.activity.staff.grade.MarksUploadActivity;
import com.scholiq.activity.student.attendance.AttendanceStudentActivity;
import com.scholiq.activity.student.listener.RabbitMQHelper;
import com.scholiq.activity.student.timetable.TimeTableStudentActivity;
import com.scholiq.dto.HomeUser;
import com.scholiq.utils.SharedService;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class StaffHomeActivity extends AppCompatActivity {
    HomeUser homeUser;
    private ExecutorService executorService;
    private RabbitMQHelper rabbitMQHelper;
    private LinearLayout btnStaffProfile,
            btnAttendance,
            btnSalary,
            btnTimeTable,
            btnExamSchedule,
            btnMessage,
            btnStudyMaterial,
            btnMedia,
            btnSchoolCalendar,
            btnActivityMaterial,
            btnActivityMarks,
            btn_apply_leave, transport_button, notification_button, chat_button, video_conference_button, pickup_drop_button;
    String role = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.fragment_staff_home);
        checkNotificationPermission();
        homeUser = SharedService.getUserDetailsFromSharedPreferences(this);
        role = homeUser.getRole();
        if (homeUser != null) {
            TextView staffNameTextView = findViewById(R.id.staffName);
            String staffName = homeUser.getName();
            staffNameTextView.setText(staffName != null ? staffName : "No Name Available");
        }
        transport_button = findViewById(R.id.btn_transport);
        btnStaffProfile = findViewById(R.id.btn_staff_profile);
        btnAttendance = findViewById(R.id.btn_attendance);
        btnSalary = findViewById(R.id.btn_salary);
        btnTimeTable = findViewById(R.id.btn_time_table);
        btnExamSchedule = findViewById(R.id.btn_exam_schedule);
        btnMessage = findViewById(R.id.btn_message);
        btnStudyMaterial = findViewById(R.id.btn_study_material);
        btnMedia = findViewById(R.id.btn_gallery);
        btnSchoolCalendar = findViewById(R.id.btn_school_calendar);
        btnActivityMaterial = findViewById(R.id.btn_activity);
        btnActivityMarks = findViewById(R.id.btn_upload_marks);
        btn_apply_leave = findViewById(R.id.btn_apply_leave);
        notification_button = findViewById(R.id.notification_buttons);
        pickup_drop_button = findViewById(R.id.pickup_drop_button);
        chat_button = findViewById(R.id.chat_button);
        video_conference_button = findViewById(R.id.video_conference_button);
        if (role != null && !role.equalsIgnoreCase("teacher")) {
            btnActivityMarks.setVisibility(View.GONE);
            btnActivityMaterial.setVisibility(View.GONE);
        }
        btnSalary.setOnClickListener(v -> openActivity(ViewSalaryActivity.class));
        btnAttendance.setOnClickListener(v -> showAttendanceSelectionDialog());
        btnTimeTable.setOnClickListener(v -> openActivity(TimeTableStudentActivity.class));
        btnActivityMaterial.setOnClickListener(v -> showActivitySelectionDialog());
        btnMessage.setOnClickListener(v -> openActivity(MainMailActivity.class));
        btnMedia.setOnClickListener(v -> openActivity(MediaStudentActivity.class));
        btnStaffProfile.setOnClickListener(v -> openActivity(ProfileActivity.class));
        btnSchoolCalendar.setOnClickListener(v -> openActivity(SchoolCalendarActivity.class));
        btnExamSchedule.setOnClickListener(v -> openActivity(ExamViwActivity.class));
        btnStudyMaterial.setOnClickListener(v -> showStudyMaterialOptionsDialog());
        btnActivityMarks.setOnClickListener(v -> openActivity(MarksUploadActivity.class));
        btn_apply_leave.setOnClickListener(v -> showLeaveOptionsDialog());
        transport_button.setOnClickListener(v -> showTransportActivity());
        notification_button.setOnClickListener(v -> openActivity(ViewNotification.class));
        pickup_drop_button.setOnClickListener(view -> showPickUpAuthorizationDialog());

        if (chat_button != null)
            chat_button.setOnClickListener(view -> openActivity(ChatListActivity.class));
        if (video_conference_button != null)
            video_conference_button.setOnClickListener(view -> openActivity(RoomActivity.class));
    }

    private void showPickUpAuthorizationDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(getString(R.string.pickup_drop_title))
                .setItems(getResources().getStringArray(R.array.pickup_options), (dialog, which) -> {
                    if (which == 0) {
                        // navigateTo(PickupAuthorizationActivity.class);
                        openActivity(PickupAuthorizationActivity.class);
                        Toast.makeText(this, getString(R.string.create_pickup), Toast.LENGTH_SHORT).show();
                    } else if (which == 1) {
                        openActivity(PickUpDropView.class);
                        Toast.makeText(this, getString(R.string.view_pickup), Toast.LENGTH_SHORT).show();
                    }
                })
                .show();
    }

    private void showTransportActivity() {
        if (role != null && role.equalsIgnoreCase("driver")) {
            openActivity(CreateTransportLocationActivity.class);
        }else{
            openActivity(ViewTransportLocationActivity.class);
        }
    }


    private void showStudyMaterialOptionsDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(getString(R.string.study_material_options_title))
                .setItems(getResources().getStringArray(R.array.study_material_options), (dialog, which) -> {
                    if (which == 0) {
                        openActivity(StudyMaterialStudentActivity.class);
                        Toast.makeText(this, getString(R.string.view_study_material_toast), Toast.LENGTH_SHORT).show();
                    } else {
                        openActivity(CreateStudyMaterialActivity.class);
                        Toast.makeText(this, getString(R.string.create_study_material_toast), Toast.LENGTH_SHORT).show();
                    }
                })
                .show();
    }


    private void showLeaveOptionsDialog() {
        if (role != null && !role.equalsIgnoreCase("teacher")) {
            openActivity(ApplyLeaveActivity.class);
            Toast.makeText(this, getString(R.string.apply_leave_selected), Toast.LENGTH_SHORT).show();

        } else {
            AlertDialog.Builder builder = new AlertDialog.Builder(this);
            builder.setTitle(getString(R.string.leave_dialog_title))
                    .setItems(getResources().getStringArray(R.array.leave_options), (dialog, which) -> {
                        if (which == 0) {
                            openActivity(ApplyLeaveActivity.class);
                            Toast.makeText(this, getString(R.string.apply_leave_selected), Toast.LENGTH_SHORT).show();
                        } else {
                            openActivity(ApprovedLeaveStudentActivity.class);
                            Toast.makeText(this, getString(R.string.approve_leave_selected), Toast.LENGTH_SHORT).show();
                        }
                    })
                    .show();
        }
    }


    private void showActivitySelectionDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(getString(R.string.activity_options_title))
                .setItems(getResources().getStringArray(R.array.activity_options), (dialog, which) -> {
                    String selectedType = (which == 0)
                            ? getString(R.string.assignment_selected)
                            : getString(R.string.daily_activity_selected);

                    Intent intent = new Intent(this, AssignmentDailyActivity.class);
                    intent.putExtra("activityType", selectedType);
                    startActivity(intent);

                    Toast.makeText(this, selectedType, Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    private void showAttendanceSelectionDialog() {
        if (role != null && !role.equalsIgnoreCase("teacher")) {
            openActivity(AttendanceStudentActivity.class);
        } else {
            AlertDialog.Builder builder = new AlertDialog.Builder(this);
            builder.setTitle(getString(R.string.attendance_dialog_title))
                    .setItems(getResources().getStringArray(R.array.attendance_options_staff), (dialog, which) -> {
                        if (which == 0) {
                            openActivity(AttendanceStudentActivity.class);
                            Toast.makeText(this, getString(R.string.your_attendance_selected), Toast.LENGTH_SHORT).show();
                        } else if (which == 1) {
                            openActivity(AttendanceActivity.class);
                            Toast.makeText(this, getString(R.string.take_student_attendance_selected), Toast.LENGTH_SHORT).show();
                        }
                    })
                    .show();
        }
    }


    private void openActivity(Class<?> activityClass) {
        startActivity(new Intent(this, activityClass));
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (executorService != null && !executorService.isShutdown()) {
            executorService.shutdown();
        }
    }

    private void checkNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {  // Android 13 (API level 33) and above
            if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                        new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 101); // Request code 101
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
        if (requestCode == 101) {  // Check if the request code matches
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startRabbitMQListener();
            } else {
                Toast.makeText(this, "Notification permission denied", Toast.LENGTH_SHORT).show();
            }
        }
    }
}
