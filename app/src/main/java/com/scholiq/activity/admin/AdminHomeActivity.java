package com.scholiq.activity.admin;

import android.content.Intent;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.scholiq.ProfileActivity;
import com.scholiq.R;
import com.scholiq.activity.admin.fee.FeeActivity;
import com.scholiq.activity.admin.salary.CreateSalaryActivity;
import com.scholiq.activity.admin.salary.ViewSalaryActivity;
import com.scholiq.activity.common.assignmentdailyactivity.AssignmentDailyActivity;
import com.scholiq.activity.common.attendance.AttendanceActivity;
import com.scholiq.activity.common.attendance.StaffAttendanceActivity;
import com.scholiq.activity.common.calendar.SchoolCalendarActivity;
import com.scholiq.activity.common.exam.create.CreateExamActivity;
import com.scholiq.activity.common.exam.view.ExamViwActivity;
import com.scholiq.activity.common.gallary.create.CreateMediaActivity;
import com.scholiq.activity.common.gallary.view.MediaStudentActivity;
import com.scholiq.activity.common.leave.ApprovedLeaveForStaffActivity;
import com.scholiq.activity.common.message.chat.ChatListActivity;
import com.scholiq.activity.common.message.conference.RoomActivity;
import com.scholiq.activity.common.message.mail.MainMailActivity;
import com.scholiq.activity.common.notificationactivity.NotificationCreation;
import com.scholiq.activity.common.notificationactivity.ViewNotification;
import com.scholiq.activity.common.pickuptransport.create.PickupAuthorizationActivity;
import com.scholiq.activity.common.pickuptransport.view.PickUpDropView;
import com.scholiq.activity.common.studyMaterial.CreateStudyMaterialActivity;
import com.scholiq.activity.common.studyMaterial.StudyMaterialStudentActivity;
import com.scholiq.activity.common.timetable.CreateTimeTableActivity;
import com.scholiq.activity.common.timetable.ViewTimeTableActivity;
import com.scholiq.activity.common.transport.TransportActivity;
import com.scholiq.activity.staff.grade.MarksUploadActivity;
import com.scholiq.activity.student.attendance.AttendanceStudentActivity;

public class AdminHomeActivity extends AppCompatActivity {

    private LinearLayout profileButton, calendarButton, messageButton, feeButton, chat_button,
            salaryButton, attendanceButton, examTimetableButton, notification_button, btn_apply_leave,
            assignmentButton, studyMaterialButton, transportButton, timetable_button, btnMedia, video_conference_button, pickup_drop_button;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_home);
        initializeViews();
        setClickListeners();

    }

    private void initializeViews() {
        profileButton = findViewById(R.id.profile_button);
        calendarButton = findViewById(R.id.calendar_button);
        messageButton = findViewById(R.id.message_button);
        feeButton = findViewById(R.id.fee_button);
        salaryButton = findViewById(R.id.salary_button);
        examTimetableButton = findViewById(R.id.exam_timetable_button);
        assignmentButton = findViewById(R.id.assignment_button);
        studyMaterialButton = findViewById(R.id.study_material_button);
        transportButton = findViewById(R.id.transport_button);
        btnMedia = findViewById(R.id.btn_gallery);
        btn_apply_leave = findViewById(R.id.apply_leave_button);
        timetable_button = findViewById(R.id.timetable_button);
        attendanceButton = findViewById(R.id.attendance_button);
        notification_button = findViewById(R.id.notification_button);
        chat_button = findViewById(R.id.chat_button);
        video_conference_button = findViewById(R.id.video_conference_button);
        pickup_drop_button = findViewById(R.id.pickup_drop_button);
    }

    private void setClickListeners() {
        try {
            try {
                notification_button.setOnClickListener(view -> showNotification());
                if (profileButton != null)
                    profileButton.setOnClickListener(view -> navigateTo(ProfileActivity.class));
                if (calendarButton != null)
                    calendarButton.setOnClickListener(view -> navigateTo(SchoolCalendarActivity.class));
                if (messageButton != null)
                    messageButton.setOnClickListener(view -> navigateTo(MainMailActivity.class));
                if (chat_button != null)
                    chat_button.setOnClickListener(view -> navigateTo(ChatListActivity.class));
                if (video_conference_button != null)
                    video_conference_button.setOnClickListener(view -> navigateTo(RoomActivity.class));
                if (feeButton != null)
                    feeButton.setOnClickListener(view -> navigateTo(FeeActivity.class));
                if (salaryButton != null)
                    salaryButton.setOnClickListener(view -> showSalaryActivitySelectionDialog());
                if (examTimetableButton != null)
                    examTimetableButton.setOnClickListener(view -> showExamTimetableActivitySelectionDialog());
                if (assignmentButton != null)
                    assignmentButton.setOnClickListener(view -> showActivitySelectionDialog());
                if (studyMaterialButton != null)
                    studyMaterialButton.setOnClickListener(view -> showStudyMaterialOptionsDialog());
                if (transportButton != null)
                    transportButton.setOnClickListener(view -> navigateTo(TransportActivity.class));
                if (attendanceButton != null)
                    attendanceButton.setOnClickListener(view -> showAttendanceSelectionDialog());
                if (btn_apply_leave != null)
                    btn_apply_leave.setOnClickListener(view -> navigateTo(ApprovedLeaveForStaffActivity.class));
                if (pickup_drop_button != null)
                    pickup_drop_button.setOnClickListener(view -> showPickUpAuthorizationDialog());
                timetable_button.setOnClickListener(view -> showTimeTable());
                btnMedia.setOnClickListener(v -> showMediaOptionsDialog());
            } catch (Exception exp) {
                exp.printStackTrace();
            }
        } catch (Exception exp) {
            System.out.println(exp);
        }
    }


    private void showPickUpAuthorizationDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(getString(R.string.pickup_drop_title))
                .setItems(getResources().getStringArray(R.array.pickup_options), (dialog, which) -> {
                    if (which == 0) {
                       // navigateTo(PickupAuthorizationActivity.class);
                        navigateTo(PickupAuthorizationActivity.class);
                        Toast.makeText(this, getString(R.string.create_pickup), Toast.LENGTH_SHORT).show();
                    } else if (which == 1) {
                        navigateTo(PickUpDropView.class);
                        Toast.makeText(this, getString(R.string.view_pickup), Toast.LENGTH_SHORT).show();
                    }
                })
                .show();
    }

    private void showMediaOptionsDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(getString(R.string.media_dialog_title))
                .setItems(getResources().getStringArray(R.array.media_options), (dialog, which) -> {
                    if (which == 0) {
                        navigateTo(MediaStudentActivity.class);
                        Toast.makeText(this, getString(R.string.view_media_selected), Toast.LENGTH_SHORT).show();
                    } else {
                        navigateTo(CreateMediaActivity.class);
                        Toast.makeText(this, getString(R.string.create_media_selected), Toast.LENGTH_SHORT).show();
                    }
                }).show();
    }

    private void showNotification() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(getString(R.string.salary_dialog_title))
                .setItems(getResources().getStringArray(R.array.notification_options), (dialog, which) -> {
                    if (which == 0) {
                        navigateTo(NotificationCreation.class);
                        Toast.makeText(this, getString(R.string.create_notification), Toast.LENGTH_SHORT).show();
                    } else {
                        navigateTo(ViewNotification.class);
                        Toast.makeText(this, getString(R.string.view_notification), Toast.LENGTH_SHORT).show();
                    }
                }).show();
    }

    private void showSalaryActivitySelectionDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(getString(R.string.salary_dialog_title))
                .setItems(getResources().getStringArray(R.array.salary_options), (dialog, which) -> {
                    if (which == 0) {
                        navigateTo(CreateSalaryActivity.class);
                        Toast.makeText(this, getString(R.string.create_salary_selected), Toast.LENGTH_SHORT).show();
                    } else {
                        navigateTo(ViewSalaryActivity.class);
                        Toast.makeText(this, getString(R.string.view_salary_selected), Toast.LENGTH_SHORT).show();
                    }
                }).show();
    }


    private void showTimeTable() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(getString(R.string.timetable_dialog_title))
                .setItems(getResources().getStringArray(R.array.timetable_options), (dialog, which) -> {
                    if (which == 0) {
                        navigateTo(ViewTimeTableActivity.class); // Replace with the correct activity for viewing staff timetable
                        Toast.makeText(this, getString(R.string.view_staff_timetable_selected), Toast.LENGTH_SHORT).show();
                    } else {
                        navigateTo(CreateTimeTableActivity.class); // Replace with the correct activity for creating staff timetable
                        Toast.makeText(this, getString(R.string.create_staff_timetable_selected), Toast.LENGTH_SHORT).show();
                    }
                }).show();
    }


    private void showAttendanceSelectionDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(getString(R.string.attendance_dialog_title))
                .setItems(getResources().getStringArray(R.array.attendance_options), (dialog, which) -> {
                    if (which == 0) {
                        navigateTo(AttendanceStudentActivity.class);
                        Toast.makeText(this, getString(R.string.your_attendance_selected), Toast.LENGTH_SHORT).show();
                    } else if (which == 1) {
                        navigateTo(StaffAttendanceActivity.class);
                        Toast.makeText(this, getString(R.string.take_staff_attendance_selected), Toast.LENGTH_SHORT).show();
                    } else if (which == 2) {
                        navigateTo(AttendanceActivity.class);
                        Toast.makeText(this, getString(R.string.take_student_attendance_selected), Toast.LENGTH_SHORT).show();
                    }
                })
                .show();
    }

    private void showExamTimetableActivitySelectionDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(getString(R.string.exam_timetable_title))
                .setItems(getResources().getStringArray(R.array.exam_timetable_options), (dialog, which) -> {
                    if (which == 0) {
                        navigateTo(ExamViwActivity.class);
                        Toast.makeText(this, getString(R.string.view_exam_timetable_selected), Toast.LENGTH_SHORT).show();
                    } else if (which == 1) {
                        navigateTo(CreateExamActivity.class);
                        Toast.makeText(this, getString(R.string.create_exam_timetable_selected), Toast.LENGTH_SHORT).show();
                    } else {
                        navigateTo(MarksUploadActivity.class);
                        Toast.makeText(this, getString(R.string.upload_marks_selected), Toast.LENGTH_SHORT).show();
                    }
                })
                .show();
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

    private void showStudyMaterialOptionsDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(getString(R.string.study_material_options_title))
                .setItems(getResources().getStringArray(R.array.study_material_options), (dialog, which) -> {
                    if (which == 0) {
                        navigateTo(StudyMaterialStudentActivity.class);
                        Toast.makeText(this, getString(R.string.view_study_material_toast), Toast.LENGTH_SHORT).show();
                    } else {
                        navigateTo(CreateStudyMaterialActivity.class);
                        Toast.makeText(this, getString(R.string.create_study_material_toast), Toast.LENGTH_SHORT).show();
                    }
                })
                .show();
    }

    private void navigateTo(Class<?> activityClass) {
        Intent intent = new Intent(this, activityClass);
        startActivity(intent);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
    }
}