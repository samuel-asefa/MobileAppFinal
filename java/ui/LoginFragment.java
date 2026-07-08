package com.example.studently.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.studently.MainActivity;
import com.example.studently.R;
import com.example.studently.data.Repository;
import com.example.studently.data.RepositoryProvider;
import com.example.studently.model.Models.User;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.List;

public class LoginFragment extends Fragment {

    private boolean isLoginMode = true;

    private TextView textFormTitle, textToggleMode;
    private TextInputLayout layoutUsername, layoutEmail, layoutPassword;
    private TextInputEditText editUsername, editEmail, editPassword;
    private View layoutInterests;
    private Button btnAction;
    private View progressLoading;

    private Repository repository;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_login, container, false);
        repository = RepositoryProvider.getRepository();
        initViews(view);
        return view;
    }

    private void initViews(View view) {
        textFormTitle = view.findViewById(R.id.form_title);
        textToggleMode = view.findViewById(R.id.text_toggle_mode);
        layoutUsername = view.findViewById(R.id.input_layout_username);
        layoutEmail = view.findViewById(R.id.input_layout_email);
        layoutPassword = view.findViewById(R.id.input_layout_password);
        editUsername = view.findViewById(R.id.input_username);
        editEmail = view.findViewById(R.id.input_email);
        editPassword = view.findViewById(R.id.input_password);
        layoutInterests = view.findViewById(R.id.layout_interests);
        btnAction = view.findViewById(R.id.btn_action);
        progressLoading = view.findViewById(R.id.progress_loading);

        textToggleMode.setOnClickListener(v -> toggleMode());
        btnAction.setOnClickListener(v -> handleAuthAction());
    }

    private void toggleMode() {
        isLoginMode = !isLoginMode;
        if (isLoginMode) {
            textFormTitle.setText("Welcome Back");
            layoutUsername.setVisibility(View.GONE);
            layoutInterests.setVisibility(View.GONE);
            btnAction.setText("Login");
            textToggleMode.setText("Don't have an account? Sign Up");
        } else {
            textFormTitle.setText("Create Account");
            layoutUsername.setVisibility(View.VISIBLE);
            layoutInterests.setVisibility(View.VISIBLE);
            btnAction.setText("Sign Up");
            textToggleMode.setText("Already have an account? Login");
        }
    }

    private void handleAuthAction() {
        // Clear any previous errors
        layoutEmail.setError(null);
        layoutPassword.setError(null);
        if (layoutUsername != null) layoutUsername.setError(null);

        String email = editEmail.getText() != null ? editEmail.getText().toString().trim() : "";
        String password = editPassword.getText() != null ? editPassword.getText().toString().trim() : "";

        // Validate email
        if (email.isEmpty()) {
            layoutEmail.setError("Email is required");
            return;
        }
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            layoutEmail.setError("Please enter a valid email address");
            return;
        }

        // Validate password — Firebase requires minimum 6 characters
        if (password.isEmpty()) {
            layoutPassword.setError("Password is required");
            return;
        }
        if (password.length() < 6) {
            layoutPassword.setError("Password must be at least 6 characters");
            return;
        }

        progressLoading.setVisibility(View.VISIBLE);
        btnAction.setEnabled(false);

        if (isLoginMode) {
            repository.login(email, password, new Repository.Callback<User>() {
                @Override
                public void onSuccess(User result) {
                    onAuthSuccess(result);
                }

                @Override
                public void onFailure(Exception e) {
                    onAuthFailure(e);
                }
            });
        } else {
            String username = editUsername.getText() != null ? editUsername.getText().toString().trim() : "";
            if (username.isEmpty()) {
                Toast.makeText(getContext(), "Please choose a username", Toast.LENGTH_SHORT).show();
                progressLoading.setVisibility(View.GONE);
                btnAction.setEnabled(true);
                return;
            }

            List<String> selectedInterests = getSelectedInterests();
            repository.signUp(username, email, password, selectedInterests, new Repository.Callback<User>() {
                @Override
                public void onSuccess(User result) {
                    onAuthSuccess(result);
                }

                @Override
                public void onFailure(Exception e) {
                    onAuthFailure(e);
                }
            });
        }
    }

    private List<String> getSelectedInterests() {
        List<String> list = new ArrayList<>();
        int[] ids = {
            R.id.chip_physics, R.id.chip_math, R.id.chip_cs,
            R.id.chip_chemistry, R.id.chip_literature,
            R.id.chip_biology, R.id.chip_calculus, R.id.chip_algebra,
            R.id.chip_statistics, R.id.chip_history, R.id.chip_economics,
            R.id.chip_art, R.id.chip_music, R.id.chip_astronomy, R.id.chip_geography
        };
        String[] names = {
            "Physics", "Math", "Computer Science",
            "Chemistry", "Literature",
            "Biology", "Calculus", "Algebra",
            "Statistics", "History", "Economics",
            "Art", "Music", "Astronomy", "Geography"
        };

        for (int i = 0; i < ids.length; i++) {
            View v = getView();
            if (v == null) continue;
            Chip chip = v.findViewById(ids[i]);
            if (chip != null && chip.isChecked()) {
                list.add(names[i]);
            }
        }
        return list;
    }

    private void onAuthSuccess(User user) {
        if (!isAdded()) return;
        progressLoading.setVisibility(View.GONE);
        btnAction.setEnabled(true);
        Toast.makeText(getContext(), "Welcome, " + user.getUsername() + "!", Toast.LENGTH_SHORT).show();
        
        // Route to dashboard
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).navigateTo(new DashboardFragment(), false);
        }
    }

    private void onAuthFailure(Exception e) {
        if (!isAdded()) return;
        progressLoading.setVisibility(View.GONE);
        btnAction.setEnabled(true);
        Toast.makeText(getContext(), "Authentication Failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
    }
}
