package com.example.studently.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.studently.R;
import com.example.studently.data.Repository;
import com.example.studently.data.RepositoryProvider;
import com.example.studently.model.Models;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

public class PublicProfileFragment extends Fragment {

    private static final String ARG_USER_ID = "arg_user_id";

    private String userId;
    private Repository repository;

    private TextView textUsername, textEmail, textAvatar, textRating, textAnswers, textNoInterests;
    private ChipGroup chipGroupInterests;
    private ProgressBar loadingBar;
    private ImageButton btnBack;

    public static PublicProfileFragment newInstance(String userId) {
        PublicProfileFragment fragment = new PublicProfileFragment();
        Bundle args = new Bundle();
        args.putString(ARG_USER_ID, userId);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            userId = getArguments().getString(ARG_USER_ID);
        }
        repository = RepositoryProvider.getRepository();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_public_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        textUsername = view.findViewById(R.id.pub_username);
        textEmail = view.findViewById(R.id.pub_email);
        textAvatar = view.findViewById(R.id.pub_avatar_text);
        textRating = view.findViewById(R.id.pub_rating);
        textAnswers = view.findViewById(R.id.pub_answers);
        textNoInterests = view.findViewById(R.id.pub_no_interests);
        chipGroupInterests = view.findViewById(R.id.pub_chip_group_interests);
        loadingBar = view.findViewById(R.id.pub_loading);
        btnBack = view.findViewById(R.id.btn_back_profile);

        btnBack.setOnClickListener(v -> {
            if (getParentFragmentManager().getBackStackEntryCount() > 0) {
                getParentFragmentManager().popBackStack();
            }
        });

        loadProfileData();
    }

    private void loadProfileData() {
        loadingBar.setVisibility(View.VISIBLE);
        repository.getUserById(userId, new Repository.Callback<Models.User>() {
            @Override
            public void onSuccess(Models.User result) {
                if (!isAdded()) return;
                loadingBar.setVisibility(View.GONE);
                bindUser(result);
            }

            @Override
            public void onFailure(Exception e) {
                if (!isAdded()) return;
                loadingBar.setVisibility(View.GONE);
                Toast.makeText(getContext(), "Failed to load profile", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void bindUser(Models.User user) {
        textUsername.setText(user.getUsername());
        textEmail.setText(user.getEmail());
        textRating.setText(String.format("%.1f ★", user.getRating()));
        textAnswers.setText(user.getAnswersCount() + " Answers");

        if (user.getUsername() != null && !user.getUsername().isEmpty()) {
            textAvatar.setText(String.valueOf(user.getUsername().charAt(0)).toUpperCase());
        }

        chipGroupInterests.removeAllViews();
        if (user.getInterests() == null || user.getInterests().isEmpty()) {
            textNoInterests.setVisibility(View.VISIBLE);
        } else {
            textNoInterests.setVisibility(View.GONE);
            for (String interest : user.getInterests()) {
                Chip chip = new Chip(requireContext());
                chip.setText(interest);
                chip.setChipBackgroundColorResource(R.color.glass_white_20);
                chip.setTextColor(getResources().getColor(R.color.text_main, null));
                chipGroupInterests.addView(chip);
            }
        }
    }
}
