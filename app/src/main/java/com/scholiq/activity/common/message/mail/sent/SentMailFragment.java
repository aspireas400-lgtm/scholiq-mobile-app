package com.scholiq.activity.common.message.mail.sent;

import android.os.Bundle;
import android.util.Base64;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.scholiq.R;
import com.scholiq.api.ApiService;
import com.scholiq.api.RetrofitClient;
import com.scholiq.dto.HomeUser;
import com.scholiq.dto.MessageEntity;
import com.scholiq.utils.SharedService;

import java.util.Collections;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;


public class SentMailFragment extends Fragment {
    private RecyclerView rvSentMailList;
    private SentMailAdapter adapter;
    private List<MessageEntity> sentMailList;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_sent_mail, container, false);
        rvSentMailList = view.findViewById(R.id.rvSentMailList);
        rvSentMailList.setLayoutManager(new LinearLayoutManager(getContext()));
        fetchSentMails();
        return view;
    }

    private void fetchSentMails() {
        Retrofit retrofit = RetrofitClient.getClient();
        ApiService mailService = retrofit.create(ApiService.class);
        HomeUser homeUser = SharedService.getUserDetailsFromSharedPreferences(requireContext());
        String token = SharedService.getAuthToken(requireContext());
        Call<List<MessageEntity>> call = mailService.getSentMails(homeUser.getEmail(), homeUser.getSchoolId(), homeUser.getRole(), token);
        call.enqueue(new Callback<List<MessageEntity>>() {
            @Override
            public void onResponse(Call<List<MessageEntity>> call, Response<List<MessageEntity>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<MessageEntity> sentMails = response.body();
                    Collections.sort(sentMails, (mail1, mail2) -> mail2.getCreationDateTime().compareTo(mail1.getCreationDateTime()));
                    for (MessageEntity mail : sentMails) {
                        if (mail.getAttachmentData() != null && !mail.getAttachmentData().isEmpty()) {
                            byte[] decodedAttachments = Base64.decode(mail.getAttachmentData(), Base64.DEFAULT);
                            mail.setAttachmentsData(decodedAttachments); // Set the decoded byte array
                        }
                    }
                    adapter = new SentMailAdapter(sentMails, getContext(), sentMail -> showMailDetails(sentMail));
                    rvSentMailList.setAdapter(adapter);
                    sentMailList = response.body();
                } else {
                    Toast.makeText(getContext(), "Failed to fetch mails", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<List<MessageEntity>> call, Throwable t) {
                Log.e("SentMailFragment", "Error fetching mails", t);
                Toast.makeText(getContext(), "Error fetching mails", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showMailDetails(MessageEntity sentMail) {
        Fragment mailDetailsFragment = SentMailDetailsFragment.newInstance(sentMail);
        getChildFragmentManager().beginTransaction()
                .replace(R.id.sentMailDetailsContainer, mailDetailsFragment)
                .addToBackStack(null)
                .commit();
        getView().findViewById(R.id.sentMailDetailsContainer).setVisibility(View.VISIBLE);
        rvSentMailList.setVisibility(View.GONE);
    }


    @Override
    public void onResume() {
        super.onResume();
        if (getChildFragmentManager().getBackStackEntryCount() == 0) {
            // Ensure the list is visible and the details container is hidden
            rvSentMailList.setVisibility(View.VISIBLE);
            View detailsContainer = getView().findViewById(R.id.sentMailDetailsContainer);
            if (detailsContainer != null) {
                detailsContainer.setVisibility(View.GONE);
            }
        }
    }

    public void onDetailsBackPressed() {
        rvSentMailList.setVisibility(View.VISIBLE);
        View detailsContainer = getView().findViewById(R.id.sentMailDetailsContainer);
        if (detailsContainer != null) {
            detailsContainer.setVisibility(View.GONE);
        }
    }

}