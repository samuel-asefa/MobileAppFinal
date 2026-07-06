package com.example.studently.ui;

import android.os.Bundle;
import android.text.format.DateUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;

import com.example.studently.MainActivity;
import com.example.studently.R;
import com.example.studently.data.Repository;
import com.example.studently.data.RepositoryProvider;
import com.example.studently.model.Models.HomeworkQuestion;
import com.google.android.material.chip.ChipGroup;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.widget.ImageView;
import com.bumptech.glide.Glide;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class HelpTabFragment extends Fragment {

    private ChipGroup chipGroupSubjects;
    private RecyclerView rvQuestions;
    private ProgressBar progressLoading;
    private TextView textEmptyState;
    private SwipeRefreshLayout swipeRefresh;
    private EditText editSearch;

    private Repository repository;
    private QuestionsAdapter adapter;
    private String currentSubjectFilter = null; // null means "All"
    private List<HomeworkQuestion> fullQuestionList = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_help_tab, container, false);
        repository = RepositoryProvider.getRepository();
        initViews(view);
        loadQuestions();
        return view;
    }

    private void initViews(View view) {
        chipGroupSubjects = view.findViewById(R.id.chip_group_subjects);
        rvQuestions = view.findViewById(R.id.rv_questions);
        progressLoading = view.findViewById(R.id.questions_loading);
        textEmptyState = view.findViewById(R.id.text_empty_state);
        swipeRefresh = view.findViewById(R.id.swipe_refresh);
        editSearch = view.findViewById(R.id.edit_search);

        rvQuestions.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new QuestionsAdapter(new ArrayList<>());
        rvQuestions.setAdapter(adapter);

        swipeRefresh.setOnRefreshListener(this::loadQuestions);

        editSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterListBySearch(s.toString());
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        chipGroupSubjects.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            int checkedId = checkedIds.get(0);
            
            if (checkedId == R.id.chip_all) {
                currentSubjectFilter = null;
            } else if (checkedId == R.id.chip_help_physics) {
                currentSubjectFilter = "Physics";
            } else if (checkedId == R.id.chip_help_math) {
                currentSubjectFilter = "Math";
            } else if (checkedId == R.id.chip_help_cs) {
                currentSubjectFilter = "Computer Science";
            } else if (checkedId == R.id.chip_help_chemistry) {
                currentSubjectFilter = "Chemistry";
            } else if (checkedId == R.id.chip_help_literature) {
                currentSubjectFilter = "Literature";
            }
            loadQuestions();
        });
    }

    private void loadQuestions() {
        if (!swipeRefresh.isRefreshing()) {
            progressLoading.setVisibility(View.VISIBLE);
        }
        textEmptyState.setVisibility(View.GONE);
        rvQuestions.setVisibility(View.GONE);

        Repository.Callback<List<HomeworkQuestion>> callback = new Repository.Callback<List<HomeworkQuestion>>() {
            @Override
            public void onSuccess(List<HomeworkQuestion> result) {
                if (!isAdded()) return;
                progressLoading.setVisibility(View.GONE);
                swipeRefresh.setRefreshing(false);
                fullQuestionList.clear();
                fullQuestionList.addAll(result);
                filterListBySearch(editSearch.getText().toString());
            }

            @Override
            public void onFailure(Exception e) {
                if (!isAdded()) return;
                progressLoading.setVisibility(View.GONE);
                swipeRefresh.setRefreshing(false);
                Toast.makeText(getContext(), "Error loading board: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        };

        if (currentSubjectFilter == null) {
            repository.getQuestions(callback);
        } else {
            repository.getQuestionsBySubject(currentSubjectFilter, callback);
        }
    }

    private void filterListBySearch(String query) {
        if (query == null) query = "";
        String lowerQuery = query.toLowerCase().trim();
        List<HomeworkQuestion> filtered = new ArrayList<>();
        for (HomeworkQuestion q : fullQuestionList) {
            if (q.getTitle().toLowerCase().contains(lowerQuery) || 
                q.getDescription().toLowerCase().contains(lowerQuery)) {
                filtered.add(q);
            }
        }
        if (filtered.isEmpty()) {
            textEmptyState.setVisibility(View.VISIBLE);
            rvQuestions.setVisibility(View.GONE);
        } else {
            textEmptyState.setVisibility(View.GONE);
            rvQuestions.setVisibility(View.VISIBLE);
            adapter.updateList(filtered);
        }
    }

    private void loadImageHelper(String url, ImageView imageView, View cardContainer) {
        if (url == null || url.isEmpty()) {
            cardContainer.setVisibility(View.GONE);
            return;
        }

        cardContainer.setVisibility(View.VISIBLE);

        // Handle local caches
        if (url.startsWith("/")) {
            File file = new File(url);
            if (file.exists()) {
                Glide.with(this).load(file).into(imageView);
                return;
            }
        }

        // Handle pre-seeded mock image codes
        if (url.startsWith("mock_")) {
            imageView.setScaleType(ImageView.ScaleType.FIT_CENTER);
            int gradColorStart = Color.parseColor("#312E81");
            int gradColorEnd = Color.parseColor("#1E1B4B");
            
            if ("mock_physics_homework".equals(url)) {
                imageView.setImageResource(android.R.drawable.ic_menu_compass);
                gradColorStart = Color.parseColor("#1E3A8A");
            } else if ("mock_cs_homework".equals(url)) {
                imageView.setImageResource(android.R.drawable.ic_menu_slideshow);
                gradColorStart = Color.parseColor("#065F46");
            } else if ("mock_math_homework".equals(url)) {
                imageView.setImageResource(android.R.drawable.ic_menu_add);
                gradColorStart = Color.parseColor("#854D0E");
            } else if ("mock_annotated_physics".equals(url)) {
                imageView.setImageResource(android.R.drawable.ic_menu_edit);
                gradColorStart = Color.parseColor("#991B1B");
            } else if ("mock_annotated_cs".equals(url)) {
                imageView.setImageResource(android.R.drawable.ic_menu_gallery);
                gradColorStart = Color.parseColor("#581C87");
            }

            GradientDrawable gd = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[] {gradColorStart, gradColorEnd}
            );
            imageView.setBackground(gd);
        } else {
            // Load normal URL
            Glide.with(this)
                .load(url)
                .placeholder(android.R.drawable.ic_menu_gallery)
                .error(android.R.drawable.ic_menu_report_image)
                .into(imageView);
        }
    }

    // RecyclerView Adaptor inside Help Tab
    private class QuestionsAdapter extends RecyclerView.Adapter<QuestionViewHolder> {
        private final List<HomeworkQuestion> list;

        QuestionsAdapter(List<HomeworkQuestion> list) {
            this.list = list;
        }

        void updateList(List<HomeworkQuestion> newList) {
            this.list.clear();
            this.list.addAll(newList);
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public QuestionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_question, parent, false);
            return new QuestionViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull QuestionViewHolder holder, int position) {
            holder.bind(list.get(position));
        }

        @Override
        public int getItemCount() {
            return list.size();
        }
    }

    // ViewHolder inside Help Tab
    private class QuestionViewHolder extends RecyclerView.ViewHolder {
        private final TextView tagSubject, tagStatus, textTitle, textStudentInfo, textSnippet, textRepliesCount;
        private final View cardThumbnail;
        private final ImageView imgThumbnail;
        private HomeworkQuestion data;

        QuestionViewHolder(@NonNull View itemView) {
            super(itemView);
            tagSubject = itemView.findViewById(R.id.text_subject_tag);
            tagStatus = itemView.findViewById(R.id.text_status_tag);
            textTitle = itemView.findViewById(R.id.text_question_title);
            textStudentInfo = itemView.findViewById(R.id.text_student_name);
            textSnippet = itemView.findViewById(R.id.text_description_snippet);
            textRepliesCount = itemView.findViewById(R.id.text_replies_count);
            cardThumbnail = itemView.findViewById(R.id.card_question_thumbnail);
            imgThumbnail = itemView.findViewById(R.id.img_question_thumbnail);

            itemView.setOnClickListener(v -> {
                if (data != null && getActivity() instanceof MainActivity) {
                    QuestionDetailFragment fragment = QuestionDetailFragment.newInstance(data.getId());
                    ((MainActivity) getActivity()).navigateTo(fragment, true);
                }
            });
        }

        void bind(HomeworkQuestion q) {
            this.data = q;
            tagSubject.setText(q.getSubject());
            tagStatus.setText(q.getStatus());
            
            if ("RESOLVED".equalsIgnoreCase(q.getStatus())) {
                tagStatus.setBackgroundResource(R.drawable.status_resolved_bg);
            } else {
                tagStatus.setBackgroundResource(R.drawable.status_open_bg);
            }

            textTitle.setText(q.getTitle());
            textSnippet.setText(q.getDescription());

            // Build relative time span
            CharSequence timeSpan = DateUtils.getRelativeTimeSpanString(q.getTimestamp(), System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS);
            textStudentInfo.setText("Asked by " + q.getStudentName() + " • " + timeSpan);

            loadImageHelper(q.getImageUrl(), imgThumbnail, cardThumbnail);

            // Fetch answers count dynamically
            textRepliesCount.setText("Loading replies...");
            repository.getAnswersForQuestion(q.getId(), new Repository.Callback<List<com.example.studently.model.Models.ResponseAnswer>>() {
                @Override
                public void onSuccess(List<com.example.studently.model.Models.ResponseAnswer> result) {
                    textRepliesCount.setText(result.size() + (result.size() == 1 ? " Answer" : " Answers"));
                }

                @Override
                public void onFailure(Exception e) {
                    textRepliesCount.setText("0 Answers");
                }
            });
        }
    }
}
