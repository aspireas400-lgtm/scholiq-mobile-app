package com.scholiq.activity.common.exam.view;

import android.os.Bundle;
import android.util.Log;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.scholiq.R;
import com.scholiq.api.ApiService;
import com.scholiq.api.RetrofitClient;
import com.scholiq.dto.HomeUser;
import com.scholiq.dto.exam.Exam;
import com.scholiq.utils.SharedService;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;

public class ExamViwActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private ExamAdapter adapter;
    private List<Exam> examList;
    private ApiService apiService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.fragment_exam_schedule_student);
        recyclerView = findViewById(R.id.recyclerViewExams);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        examList = new ArrayList<>();
        adapter = new ExamAdapter(examList, new ExamAdapter.OnItemClickListener() {
            @Override
            public void onItemClick(Exam exam) {
                openExamDetails(exam);
            }
        });
        recyclerView.setAdapter(adapter);

        Retrofit retrofit = RetrofitClient.getClient();
        apiService = retrofit.create(ApiService.class);
        fetchExamSchedule();
    }

    private void fetchExamSchedule() {
        // Get home user from session and schoolId
        HomeUser homeUser = SharedService.getUserDetailsFromSharedPreferences(this);
        String session = homeUser.getSession();
        Long schoolId = homeUser.getSchoolId();
        String token = SharedService.getAuthToken(this);

        Call<List<Exam>> call = apiService.getExamSchedule(session, schoolId, token);

        call.enqueue(new Callback<List<Exam>>() {
            @Override
            public void onResponse(Call<List<Exam>> call, Response<List<Exam>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    examList.clear();
                    List<Exam> exams = response.body();
                    Collections.sort(exams, new Comparator<Exam>() {
                        @Override
                        public int compare(Exam exam1, Exam exam2) {
                            if (exam1.getCreationDateTime() == null || exam2.getCreationDateTime() == null) {
                                return 0; // Handle null values if needed, depending on requirements
                            }
                            return exam2.getCreationDateTime().compareTo(exam1.getCreationDateTime());
                        }
                    });
                    examList.addAll(exams);
                    adapter.notifyDataSetChanged();
                } else {
                    Log.e("API Error", "Response code: " + response.code());
                }
            }

            @Override
            public void onFailure(Call<List<Exam>> call, Throwable t) {
                Log.e("API Failure", "Error: " + t.getMessage());
            }
        });
    }

    private void openExamDetails(Exam exam) {
        Bundle bundle = new Bundle();
        bundle.putString("examName", exam.getName());
        bundle.putString("examType", exam.getType());
        // You can use bundle data to start a new activity for detailed view if needed
    }
}
