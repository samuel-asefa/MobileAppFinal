package com.example.studently.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.studently.FirebaseConfig;
import com.example.studently.MainActivity;
import com.example.studently.R;
import com.example.studently.data.Repository;
import com.example.studently.data.RepositoryProvider;
import com.example.studently.model.Models.User;
import com.example.studently.model.Models.HomeworkQuestion;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import java.util.ArrayList;
import java.util.List;

public class HomeTabFragment extends Fragment {

    private TextView textName, textSubtitle, textRating, textAnswersCount;
    private TextView statAsked, statRating, statStreak, bannerTitle, bannerDesc;
    private Button btnSaveInterests, btnLogout;
    private View avatarContainer;
    private TextView avatarText, textNoMyQuestions;
    private ImageView avatarIcon;
    private androidx.recyclerview.widget.RecyclerView rvMyQuestions;
    private MyQuestionsAdapter myQuestionsAdapter;

    private Repository repository;
    private User currentUser;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home_tab, container, false);
        repository = RepositoryProvider.getRepository();
        currentUser = repository.getCurrentUser();
        
        initViews(view);
        populateUserData();
        return view;
    }

    private void initViews(View view) {
        textName = view.findViewById(R.id.profile_name);
        textSubtitle = view.findViewById(R.id.profile_subtitle);
        textRating = view.findViewById(R.id.text_rating);
        textAnswersCount = view.findViewById(R.id.text_answers_count);
        statAsked = view.findViewById(R.id.stat_asked);
        statRating = view.findViewById(R.id.stat_rating);
        bannerTitle = view.findViewById(R.id.banner_title);
        bannerDesc = view.findViewById(R.id.banner_desc);
        btnSaveInterests = view.findViewById(R.id.btn_save_interests);
        btnLogout = view.findViewById(R.id.btn_logout);
        avatarContainer = view.findViewById(R.id.profile_avatar);
        avatarText = view.findViewById(R.id.avatar_text);
        avatarIcon = view.findViewById(R.id.avatar_icon);
        statStreak = view.findViewById(R.id.stat_streak);
        rvMyQuestions = view.findViewById(R.id.rv_my_questions);
        textNoMyQuestions = view.findViewById(R.id.text_no_my_questions);

        btnLogout.setOnClickListener(v -> handleLogout());
        btnSaveInterests.setOnClickListener(v -> savePreferences());
        avatarContainer.setOnClickListener(v -> showAvatarSelectorDialog());

        // Set up My Questions mini-list
        rvMyQuestions.setLayoutManager(new androidx.recyclerview.widget.LinearLayoutManager(getContext()));
        myQuestionsAdapter = new MyQuestionsAdapter(new ArrayList<>());
        rvMyQuestions.setAdapter(myQuestionsAdapter);

        // Theme selection setup
        view.findViewById(R.id.theme_color_blue).setOnClickListener(v -> changeTheme(com.example.studently.utils.ThemeHelper.THEME_BLUE));
        view.findViewById(R.id.theme_color_green).setOnClickListener(v -> changeTheme(com.example.studently.utils.ThemeHelper.THEME_GREEN));
        view.findViewById(R.id.theme_color_yellow).setOnClickListener(v -> changeTheme(com.example.studently.utils.ThemeHelper.THEME_YELLOW));
        view.findViewById(R.id.theme_color_orange).setOnClickListener(v -> changeTheme(com.example.studently.utils.ThemeHelper.THEME_ORANGE));
        view.findViewById(R.id.theme_color_red).setOnClickListener(v -> changeTheme(com.example.studently.utils.ThemeHelper.THEME_RED));

        // Dynamic Firebase vs Mock setup
        if (FirebaseConfig.USE_FIREBASE) {
            bannerTitle.setText("Firebase Connected");
            bannerDesc.setText("App is synchronized with real Google Cloud services.");
            bannerTitle.setTextColor(getResources().getColor(R.color.success));
        } else {
            bannerTitle.setText("Firebase Status: Sandbox Mode");
            bannerDesc.setText(FirebaseConfig.MOCK_INSTRUCTION);
            android.util.TypedValue typedValue = new android.util.TypedValue();
            if (getContext() != null && getContext().getTheme().resolveAttribute(androidx.appcompat.R.attr.colorPrimary, typedValue, true)) {
                bannerTitle.setTextColor(typedValue.data);
            } else {
                bannerTitle.setTextColor(getResources().getColor(R.color.primary));
            }
        }
        
        updateThemeSelection(view);
    }

    private void updateThemeSelection(View view) {
        if (getContext() == null) return;
        String currentTheme = com.example.studently.utils.ThemeHelper.getTheme(getContext());

        android.widget.ImageView blue = view.findViewById(R.id.theme_color_blue);
        android.widget.ImageView green = view.findViewById(R.id.theme_color_green);
        android.widget.ImageView yellow = view.findViewById(R.id.theme_color_yellow);
        android.widget.ImageView orange = view.findViewById(R.id.theme_color_orange);
        android.widget.ImageView red = view.findViewById(R.id.theme_color_red);

        android.widget.ImageView[] views = {blue, green, yellow, orange, red};
        String[] themes = {
            com.example.studently.utils.ThemeHelper.THEME_BLUE,
            com.example.studently.utils.ThemeHelper.THEME_GREEN,
            com.example.studently.utils.ThemeHelper.THEME_YELLOW,
            com.example.studently.utils.ThemeHelper.THEME_ORANGE,
            com.example.studently.utils.ThemeHelper.THEME_RED
        };

        for (int i = 0; i < views.length; i++) {
            if (views[i] != null) {
                if (themes[i].equals(currentTheme)) {
                    views[i].setScaleX(1.3f);
                    views[i].setScaleY(1.3f);
                    views[i].setAlpha(1.0f);
                } else {
                    views[i].setScaleX(0.85f);
                    views[i].setScaleY(0.85f);
                    views[i].setAlpha(0.3f);
                }
            }
        }
    }

    private void populateUserData() {
        if (currentUser == null) return;

        updateAvatarUI();
        textName.setText(currentUser.getUsername());
        textSubtitle.setText(currentUser.getEmail());
        
        String ratingText = String.format("%.1f ★", currentUser.getRating());
        textRating.setText(ratingText);
        statRating.setText(String.format("%.1f", currentUser.getRating()));
        
        textAnswersCount.setText(currentUser.getAnswersCount() + " Answers");
        // Show answers count in the stat card too (was duplicate rating)
        statRating.setText(String.valueOf(currentUser.getAnswersCount()));

        // Seed questions count for stats card — query actual questions by this user
        statAsked.setText("…");
        repository.getUserQuestions(currentUser.getId(), new Repository.Callback<List<HomeworkQuestion>>() {
            @Override
            public void onSuccess(List<HomeworkQuestion> questions) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    statAsked.setText(String.valueOf(questions.size()));
                    // Update My Questions list
                    if (questions.isEmpty()) {
                        if (textNoMyQuestions != null) textNoMyQuestions.setVisibility(View.VISIBLE);
                        if (rvMyQuestions != null) rvMyQuestions.setVisibility(View.GONE);
                    } else {
                        if (textNoMyQuestions != null) textNoMyQuestions.setVisibility(View.GONE);
                        if (rvMyQuestions != null) rvMyQuestions.setVisibility(View.VISIBLE);
                        myQuestionsAdapter.setQuestions(questions);
                    }
                });
            }
            @Override
            public void onFailure(Exception e) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> statAsked.setText("0"));
            }
        });

        // Update and display study streak
        repository.updateStreak(new Repository.Callback<Integer>() {
            @Override
            public void onSuccess(Integer streak) {
                if (!isAdded() || statStreak == null) return;
                requireActivity().runOnUiThread(() -> {
                    String label = streak == 1 ? "1 day" : streak + " days";
                    statStreak.setText(label);
                });
            }
            @Override
            public void onFailure(Exception e) {}
        });

        // Select chips matching user interests
        List<String> interests = currentUser.getInterests();
        int[] chipIds = {
            R.id.pchip_physics, R.id.pchip_math, R.id.pchip_cs,
            R.id.pchip_chemistry, R.id.pchip_literature,
            R.id.pchip_biology, R.id.pchip_calculus, R.id.pchip_algebra,
            R.id.pchip_statistics, R.id.pchip_history, R.id.pchip_economics,
            R.id.pchip_art, R.id.pchip_music, R.id.pchip_astronomy, R.id.pchip_geography
        };
        String[] subjects = {
            "Physics", "Math", "Computer Science",
            "Chemistry", "Literature",
            "Biology", "Calculus", "Algebra",
            "Statistics", "History", "Economics",
            "Art", "Music", "Astronomy", "Geography"
        };

        for (int i = 0; i < chipIds.length; i++) {
            View v = getView();
            if (v == null) continue;
            Chip chip = v.findViewById(chipIds[i]);
            if (chip != null) {
                chip.setChecked(interests.contains(subjects[i]));
            }
        }
    }

    private void savePreferences() {
        List<String> selected = new ArrayList<>();
        int[] chipIds = {
            R.id.pchip_physics, R.id.pchip_math, R.id.pchip_cs,
            R.id.pchip_chemistry, R.id.pchip_literature,
            R.id.pchip_biology, R.id.pchip_calculus, R.id.pchip_algebra,
            R.id.pchip_statistics, R.id.pchip_history, R.id.pchip_economics,
            R.id.pchip_art, R.id.pchip_music, R.id.pchip_astronomy, R.id.pchip_geography
        };
        String[] subjects = {
            "Physics", "Math", "Computer Science",
            "Chemistry", "Literature",
            "Biology", "Calculus", "Algebra",
            "Statistics", "History", "Economics",
            "Art", "Music", "Astronomy", "Geography"
        };

        for (int i = 0; i < chipIds.length; i++) {
            View v = getView();
            if (v == null) continue;
            Chip chip = v.findViewById(chipIds[i]);
            if (chip != null && chip.isChecked()) {
                selected.add(subjects[i]);
            }
        }

        repository.updateUserInterests(selected, new Repository.Callback<Void>() {
            @Override
            public void onSuccess(Void result) {
                Toast.makeText(getContext(), "Learning interests updated!", Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onFailure(Exception e) {
                Toast.makeText(getContext(), "Error updating interests: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void handleLogout() {
        repository.logout();
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).navigateTo(new LoginFragment(), false);
        }
    }

    private void changeTheme(String theme) {
        if (getContext() != null && getActivity() != null) {
            com.example.studently.utils.ThemeHelper.setTheme(getContext(), theme);
            getActivity().recreate();
        }
    }

    private void showAvatarSelectorDialog() {
        if (getContext() == null || currentUser == null) return;
        android.view.View dialogView = LayoutInflater.from(getContext()).inflate(R.layout.dialog_avatar_selector, null);
        androidx.appcompat.app.AlertDialog dialog = new androidx.appcompat.app.AlertDialog.Builder(getContext())
                .setView(dialogView)
                .create();

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
        }

        String initial = currentUser.getUsername() != null && !currentUser.getUsername().isEmpty() ?
                currentUser.getUsername().substring(0, 1).toUpperCase() : "S";
        TextView optInitialText = dialogView.findViewById(R.id.avatar_opt_initial_text);
        if (optInitialText != null) optInitialText.setText(initial);

        dialogView.findViewById(R.id.avatar_opt_initial).setOnClickListener(v -> selectAvatar("initial", dialog));
        dialogView.findViewById(R.id.avatar_opt_cap).setOnClickListener(v -> selectAvatar("cap", dialog));
        dialogView.findViewById(R.id.avatar_opt_book).setOnClickListener(v -> selectAvatar("book", dialog));
        dialogView.findViewById(R.id.avatar_opt_tech).setOnClickListener(v -> selectAvatar("tech", dialog));
        dialogView.findViewById(R.id.avatar_opt_brain).setOnClickListener(v -> selectAvatar("brain", dialog));
        dialogView.findViewById(R.id.avatar_opt_star).setOnClickListener(v -> selectAvatar("star", dialog));
        dialogView.findViewById(R.id.avatar_opt_rocket).setOnClickListener(v -> selectAvatar("rocket", dialog));
        dialogView.findViewById(R.id.avatar_opt_pencil).setOnClickListener(v -> selectAvatar("pencil", dialog));
        dialogView.findViewById(R.id.avatar_opt_globe).setOnClickListener(v -> selectAvatar("globe", dialog));
        dialogView.findViewById(R.id.avatar_opt_trophy).setOnClickListener(v -> selectAvatar("trophy", dialog));
        dialogView.findViewById(R.id.avatar_opt_science).setOnClickListener(v -> selectAvatar("science", dialog));
        dialogView.findViewById(R.id.avatar_opt_idea).setOnClickListener(v -> selectAvatar("idea", dialog));
        dialogView.findViewById(R.id.avatar_opt_heart).setOnClickListener(v -> selectAvatar("heart", dialog));
        dialogView.findViewById(R.id.avatar_opt_music).setOnClickListener(v -> selectAvatar("music", dialog));

        String active = currentUser.getAvatarUrl();
        if (active == null || active.isEmpty()) active = "initial";
        int activeId;
        switch (active) {
            case "cap": activeId = R.id.avatar_opt_cap; break;
            case "book": activeId = R.id.avatar_opt_book; break;
            case "tech": activeId = R.id.avatar_opt_tech; break;
            case "brain": activeId = R.id.avatar_opt_brain; break;
            case "star": activeId = R.id.avatar_opt_star; break;
            case "rocket": activeId = R.id.avatar_opt_rocket; break;
            case "pencil": activeId = R.id.avatar_opt_pencil; break;
            case "globe": activeId = R.id.avatar_opt_globe; break;
            case "trophy": activeId = R.id.avatar_opt_trophy; break;
            case "science": activeId = R.id.avatar_opt_science; break;
            case "idea": activeId = R.id.avatar_opt_idea; break;
            case "heart": activeId = R.id.avatar_opt_heart; break;
            case "music": activeId = R.id.avatar_opt_music; break;
            case "initial":
            default:
                activeId = R.id.avatar_opt_initial;
                break;
        }
        View activeView = dialogView.findViewById(activeId);
        if (activeView != null) {
            activeView.setScaleX(1.15f);
            activeView.setScaleY(1.15f);
        }

        dialog.show();
    }

    private void selectAvatar(String selection, androidx.appcompat.app.AlertDialog dialog) {
        dialog.dismiss();
        repository.updateUserAvatar(selection, new Repository.Callback<Void>() {
            @Override
            public void onSuccess(Void result) {
                if (currentUser != null) {
                    currentUser.setAvatarUrl(selection);
                }
                updateAvatarUI();
                Toast.makeText(getContext(), "Profile avatar updated!", Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onFailure(Exception e) {
                Toast.makeText(getContext(), "Failed to update avatar: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void updateAvatarUI() {
        if (currentUser == null || avatarText == null || avatarIcon == null) return;
        String avatar = currentUser.getAvatarUrl();
        if (avatar == null || avatar.isEmpty() || avatar.equals("initial")) {
            String initial = currentUser.getUsername() != null && !currentUser.getUsername().isEmpty() ?
                    currentUser.getUsername().substring(0, 1).toUpperCase() : "S";
            avatarText.setText(initial);
            avatarText.setVisibility(View.VISIBLE);
            avatarIcon.setVisibility(View.GONE);
        } else {
            int drawableId;
            switch (avatar) {
                case "cap": drawableId = R.drawable.ic_avatar_cap; break;
                case "book": drawableId = R.drawable.ic_avatar_book; break;
                case "tech": drawableId = R.drawable.ic_avatar_tech; break;
                case "brain": drawableId = R.drawable.ic_avatar_brain; break;
                case "star": drawableId = R.drawable.ic_avatar_star; break;
                case "rocket": drawableId = R.drawable.ic_avatar_rocket; break;
                case "pencil": drawableId = R.drawable.ic_avatar_pencil; break;
                case "globe": drawableId = R.drawable.ic_avatar_globe; break;
                case "trophy": drawableId = R.drawable.ic_avatar_trophy; break;
                case "science": drawableId = R.drawable.ic_avatar_science; break;
                case "idea": drawableId = R.drawable.ic_avatar_idea; break;
                case "heart": drawableId = R.drawable.ic_avatar_heart; break;
                case "music": drawableId = R.drawable.ic_avatar_music; break;
                default:
                    drawableId = 0;
                    break;
            }
            if (drawableId != 0) {
                avatarIcon.setImageResource(drawableId);
                avatarIcon.setVisibility(View.VISIBLE);
                avatarText.setVisibility(View.GONE);
            } else {
                String initial = currentUser.getUsername() != null && !currentUser.getUsername().isEmpty() ?
                        currentUser.getUsername().substring(0, 1).toUpperCase() : "S";
                avatarText.setText(initial);
                avatarText.setVisibility(View.VISIBLE);
                avatarIcon.setVisibility(View.GONE);
            }
        }
    }

    // ── Inner adapter for My Questions mini-list ──────────────────────────────
    private class MyQuestionsAdapter extends androidx.recyclerview.widget.RecyclerView.Adapter<MyQuestionsAdapter.VH> {
        private List<HomeworkQuestion> data;

        MyQuestionsAdapter(List<HomeworkQuestion> data) { this.data = data; }

        void setQuestions(List<HomeworkQuestion> q) { this.data = q; notifyDataSetChanged(); }

        @androidx.annotation.NonNull
        @Override
        public VH onCreateViewHolder(@androidx.annotation.NonNull android.view.ViewGroup parent, int viewType) {
            android.view.View v = android.view.LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_question, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@androidx.annotation.NonNull VH holder, int position) {
            HomeworkQuestion q = data.get(position);
            holder.title.setText(q.getTitle());
            holder.subject.setText(q.getSubject());
            holder.status.setText(q.getStatus());
            holder.description.setText(q.getDescription());
            if ("RESOLVED".equalsIgnoreCase(q.getStatus())) {
                holder.status.setBackgroundResource(R.drawable.status_resolved_bg);
            } else {
                holder.status.setBackgroundResource(R.drawable.status_open_bg);
            }
            holder.itemView.setOnClickListener(v -> {
                if (getActivity() instanceof MainActivity) {
                    QuestionDetailFragment frag = QuestionDetailFragment.newInstance(q.getId());
                    ((MainActivity) getActivity()).navigateTo(frag, true);
                }
            });
        }

        @Override public int getItemCount() { return data.size(); }

        class VH extends androidx.recyclerview.widget.RecyclerView.ViewHolder {
            TextView title, subject, status, description;
            VH(android.view.View v) {
                super(v);
                title = v.findViewById(R.id.text_question_title);
                subject = v.findViewById(R.id.text_subject_tag);
                status = v.findViewById(R.id.text_status_tag);
                description = v.findViewById(R.id.text_description_snippet);
                v.findViewById(R.id.text_student_name).setVisibility(View.GONE);
            }
        }
    }
}
