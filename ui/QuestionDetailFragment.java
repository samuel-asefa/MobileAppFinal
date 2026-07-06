package com.example.studently.ui;

import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.format.DateUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.studently.MainActivity;
import com.example.studently.R;
import com.example.studently.data.Repository;
import com.example.studently.data.RepositoryProvider;
import com.example.studently.model.Models.FollowUp;
import com.example.studently.model.Models.HomeworkQuestion;
import com.example.studently.model.Models.ResponseAnswer;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class QuestionDetailFragment extends Fragment {

    private static final String ARG_QUESTION_ID = "arg_question_id";

    private String questionId;
    private HomeworkQuestion question;
    private Repository repository;

    private TextView textSubject, textStudentName, textTimestamp, textStatus, textTitle, textDesc, textNoAnswers;
    private ImageView imgQuestion;
    private View cardQuestionImage;
    private RecyclerView rvAnswers;
    private EditText editQuickReply;
    private ImageButton btnSendQuickReply, btnBookmark;
    private Button btnAnnotateSolve;
    private View layoutLoading;
    private ImageView detailAvatarIcon;
    private TextView detailAvatarText;
    private boolean isBookmarked = false;

    private AnswersAdapter adapter;

    public static QuestionDetailFragment newInstance(String questionId) {
        QuestionDetailFragment fragment = new QuestionDetailFragment();
        Bundle args = new Bundle();
        args.putString(ARG_QUESTION_ID, questionId);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            questionId = getArguments().getString(ARG_QUESTION_ID);
        }
        repository = RepositoryProvider.getRepository();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_question_detail, container, false);
        initViews(view);
        loadQuestionDetails();
        return view;
    }

    private void initViews(View view) {
        textSubject = view.findViewById(R.id.detail_subject_pill);
        textStudentName = view.findViewById(R.id.detail_student_name);
        textTimestamp = view.findViewById(R.id.detail_timestamp);
        textStatus = view.findViewById(R.id.detail_status_tag);
        textTitle = view.findViewById(R.id.detail_question_title);
        textDesc = view.findViewById(R.id.detail_question_desc);
        textNoAnswers = view.findViewById(R.id.text_no_answers);
        imgQuestion = view.findViewById(R.id.detail_question_image);
        cardQuestionImage = view.findViewById(R.id.card_question_image);
        rvAnswers = view.findViewById(R.id.rv_answers);
        editQuickReply = view.findViewById(R.id.input_quick_reply);
        btnSendQuickReply = view.findViewById(R.id.btn_send_quick_reply);
        btnAnnotateSolve = view.findViewById(R.id.btn_annotate_solve);
        layoutLoading = view.findViewById(R.id.layout_detail_loading);
        detailAvatarIcon = view.findViewById(R.id.detail_profile_avatar);
        detailAvatarText = view.findViewById(R.id.detail_profile_avatar_text);
        btnBookmark = view.findViewById(R.id.btn_bookmark);

        view.findViewById(R.id.btn_back).setOnClickListener(v -> getParentFragmentManager().popBackStack());
        btnSendQuickReply.setOnClickListener(v -> submitQuickReply());
        btnAnnotateSolve.setOnClickListener(v -> openAnnotationCanvas());
        btnBookmark.setOnClickListener(v -> toggleBookmark());

        rvAnswers.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new AnswersAdapter(new ArrayList<>());
        rvAnswers.setAdapter(adapter);
    }

    private void updateBookmarkIcon() {
        if (isBookmarked) {
            btnBookmark.setImageResource(android.R.drawable.btn_star_big_on);
        } else {
            btnBookmark.setImageResource(android.R.drawable.btn_star_big_off);
        }
    }

    private void toggleBookmark() {
        if (repository.getCurrentUser() == null) return;
        boolean newState = !isBookmarked;
        repository.bookmarkQuestion(question.getId(), newState, new Repository.Callback<Void>() {
            @Override
            public void onSuccess(Void result) {
                isBookmarked = newState;
                updateBookmarkIcon();
                String msg = isBookmarked ? "Question bookmarked" : "Bookmark removed";
                Toast.makeText(getContext(), msg, Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onFailure(Exception e) {
                Toast.makeText(getContext(), "Failed to update bookmark", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void loadQuestionDetails() {
        layoutLoading.setVisibility(View.VISIBLE);
        repository.getQuestionById(questionId, new Repository.Callback<HomeworkQuestion>() {
            @Override
            public void onSuccess(HomeworkQuestion result) {
                if (!isAdded()) return;
                question = result;
                populateQuestionDetails();
                loadReplies();
            }

            @Override
            public void onFailure(Exception e) {
                if (!isAdded()) return;
                layoutLoading.setVisibility(View.GONE);
                Toast.makeText(getContext(), "Error loading: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void populateQuestionDetails() {
        textSubject.setText(question.getSubject());
        textStudentName.setText(question.getStudentName());
        textTitle.setText(question.getTitle());
        textDesc.setText(question.getDescription());
        textStatus.setText(question.getStatus());

        if ("RESOLVED".equalsIgnoreCase(question.getStatus())) {
            textStatus.setBackgroundResource(R.drawable.status_resolved_bg);
        } else {
            textStatus.setBackgroundResource(R.drawable.status_open_bg);
        }

        CharSequence timeSpan = DateUtils.getRelativeTimeSpanString(question.getTimestamp(), System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS);
        textTimestamp.setText("Posted " + timeSpan);

        if (repository.getCurrentUser() != null) {
            isBookmarked = repository.getCurrentUser().getBookmarks().contains(question.getId());
            updateBookmarkIcon();
        }

        // Bind Student Avatar
        String studentName = question.getStudentName();
        String currentUserId = repository.getCurrentUser() != null ? repository.getCurrentUser().getId() : "";
        
        if (question.getStudentId().equals(currentUserId)) {
            String avatar = repository.getCurrentUser().getAvatarUrl();
            if (avatar == null || avatar.isEmpty() || avatar.equals("initial")) {
                String initial = studentName != null && !studentName.isEmpty() ?
                        studentName.substring(0, 1).toUpperCase() : "S";
                detailAvatarText.setText(initial);
                detailAvatarText.setVisibility(View.VISIBLE);
                detailAvatarIcon.setVisibility(View.GONE);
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
                    default: drawableId = 0; break;
                }
                if (drawableId != 0) {
                    detailAvatarIcon.setImageResource(drawableId);
                    detailAvatarIcon.setVisibility(View.VISIBLE);
                    detailAvatarText.setVisibility(View.GONE);
                } else {
                    String initial = studentName != null && !studentName.isEmpty() ?
                            studentName.substring(0, 1).toUpperCase() : "S";
                    detailAvatarText.setText(initial);
                    detailAvatarText.setVisibility(View.VISIBLE);
                    detailAvatarIcon.setVisibility(View.GONE);
                }
            }
        } else {
            String initial = studentName != null && !studentName.isEmpty() ?
                    studentName.substring(0, 1).toUpperCase() : "S";
            detailAvatarText.setText(initial);
            detailAvatarText.setVisibility(View.VISIBLE);
            detailAvatarIcon.setVisibility(View.GONE);
        }

        loadImageHelper(question.getImageUrl(), imgQuestion, question.getSubject());
    }

    private void loadImageHelper(String url, ImageView imageView, String subject) {
        if (url == null || url.isEmpty()) {
            imageView.setVisibility(View.GONE);
            return;
        }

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

    private void loadReplies() {
        repository.getAnswersForQuestion(questionId, new Repository.Callback<List<ResponseAnswer>>() {
            @Override
            public void onSuccess(List<ResponseAnswer> result) {
                if (!isAdded()) return;
                layoutLoading.setVisibility(View.GONE);
                if (result.isEmpty()) {
                    textNoAnswers.setVisibility(View.VISIBLE);
                    rvAnswers.setVisibility(View.GONE);
                } else {
                    textNoAnswers.setVisibility(View.GONE);
                    rvAnswers.setVisibility(View.VISIBLE);
                    adapter.updateList(result);
                }
            }

            @Override
            public void onFailure(Exception e) {
                if (!isAdded()) return;
                layoutLoading.setVisibility(View.GONE);
            }
        });
    }

    private void submitQuickReply() {
        String msg = editQuickReply.getText() != null ? editQuickReply.getText().toString().trim() : "";
        if (msg.isEmpty()) {
            Toast.makeText(getContext(), "Please type a reply", Toast.LENGTH_SHORT).show();
            return;
        }

        editQuickReply.setText("");
        layoutLoading.setVisibility(View.VISIBLE);

        repository.addAnswer(questionId, msg, null, new Repository.Callback<ResponseAnswer>() {
            @Override
            public void onSuccess(ResponseAnswer result) {
                if (!isAdded()) return;
                Toast.makeText(getContext(), "Answer posted!", Toast.LENGTH_SHORT).show();
                loadReplies();
            }

            @Override
            public void onFailure(Exception e) {
                if (!isAdded()) return;
                layoutLoading.setVisibility(View.GONE);
                Toast.makeText(getContext(), "Failed to post answer: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void openAnnotationCanvas() {
        if (question == null) return;
        if (getActivity() instanceof MainActivity) {
            AnnotationFragment fragment = AnnotationFragment.newInstance(questionId, question.getImageUrl(), question.getSubject());
            ((MainActivity) getActivity()).navigateTo(fragment, true);
        }
    }

    private void showFullscreenImageDialog(String imageUrl, String subject) {
        Dialog dialog = new Dialog(getContext(), android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_fullscreen_image);
        
        ImageView imageView = dialog.findViewById(R.id.img_fullscreen);
        loadImageHelper(imageUrl, imageView, subject);

        dialog.findViewById(R.id.btn_close_dialog).setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }

    private void openPublicProfile(String userId) {
        if (getActivity() instanceof MainActivity) {
            PublicProfileFragment fragment = PublicProfileFragment.newInstance(userId);
            ((MainActivity) getActivity()).navigateTo(fragment, true);
        }
    }

    // AnswersAdapter inside Detail Fragment
    private class AnswersAdapter extends RecyclerView.Adapter<AnswerViewHolder> {
        private final List<ResponseAnswer> answers;

        AnswersAdapter(List<ResponseAnswer> answers) {
            this.answers = answers;
        }

        void updateList(List<ResponseAnswer> newList) {
            this.answers.clear();
            this.answers.addAll(newList);
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public AnswerViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_reply, parent, false);
            return new AnswerViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull AnswerViewHolder holder, int position) {
            holder.bind(answers.get(position));
        }

        @Override
        public int getItemCount() {
            return answers.size();
        }
    }

    // AnswerViewHolder inside Detail Fragment
    private class AnswerViewHolder extends RecyclerView.ViewHolder {
        private final TextView textHelperName, textTime, textHelperRating, textMessage;
        private final View cardAnnotated;
        private final ImageView imgAnnotated;
        private final View layoutDisplayRating, layoutRate;
        private final RatingBar displayRatingBar, inputRatingBar;
        private final TextView displayRatingComment;
        private final EditText editRatingComment, editFollowUp;
        private final Button btnSubmitRating;
        private final ImageButton btnSendFollowUp;
        private final LinearLayout containerFollowUps;
        private final ImageView imgHelperAvatar;
        private final TextView textHelperAvatarText;
        // Multi-page image controls
        private final View layoutMultipageControls;
        private final ImageButton btnReplyPrevPage, btnReplyNextPage;
        private final TextView textReplyPageIndicator;

        private ResponseAnswer data;
        private List<String> imagePages = new ArrayList<>();
        private int currentImagePage = 0;

        AnswerViewHolder(@NonNull View itemView) {
            super(itemView);
            textHelperName = itemView.findViewById(R.id.reply_helper_name);
            textTime = itemView.findViewById(R.id.reply_timestamp);
            textHelperRating = itemView.findViewById(R.id.reply_helper_rating);
            textMessage = itemView.findViewById(R.id.reply_message);
            cardAnnotated = itemView.findViewById(R.id.card_annotated_image);
            imgAnnotated = itemView.findViewById(R.id.reply_annotated_image);
            imgHelperAvatar = itemView.findViewById(R.id.reply_helper_avatar);
            textHelperAvatarText = itemView.findViewById(R.id.reply_helper_avatar_text);

            layoutDisplayRating = itemView.findViewById(R.id.layout_display_rating);
            displayRatingBar = itemView.findViewById(R.id.display_rating_bar);
            displayRatingComment = itemView.findViewById(R.id.display_rating_comment);

            layoutRate = itemView.findViewById(R.id.layout_rate_answer);
            inputRatingBar = itemView.findViewById(R.id.input_rating_bar);
            editRatingComment = itemView.findViewById(R.id.input_rating_comment);
            btnSubmitRating = itemView.findViewById(R.id.btn_submit_rating);

            containerFollowUps = itemView.findViewById(R.id.container_follow_up_messages);
            editFollowUp = itemView.findViewById(R.id.input_follow_up);
            btnSendFollowUp = itemView.findViewById(R.id.btn_send_follow_up);

            layoutMultipageControls = itemView.findViewById(R.id.layout_reply_multipage_controls);
            btnReplyPrevPage = itemView.findViewById(R.id.btn_reply_prev_page);
            btnReplyNextPage = itemView.findViewById(R.id.btn_reply_next_page);
            textReplyPageIndicator = itemView.findViewById(R.id.text_reply_page_indicator);

            cardAnnotated.setOnClickListener(v -> {
                if (data != null && !imagePages.isEmpty()) {
                    showFullscreenImageDialog(imagePages.get(currentImagePage), question.getSubject());
                }
            });

            if (btnReplyPrevPage != null) {
                btnReplyPrevPage.setOnClickListener(v -> navigateImagePage(-1));
            }
            if (btnReplyNextPage != null) {
                btnReplyNextPage.setOnClickListener(v -> navigateImagePage(1));
            }

            btnSubmitRating.setOnClickListener(v -> submitFeedbackRating());
            btnSendFollowUp.setOnClickListener(v -> submitFollowUpMessage());

            textHelperName.setOnClickListener(v -> {
                if (data != null && data.getHelperId() != null) {
                    openPublicProfile(data.getHelperId());
                }
            });
        }

        void bind(ResponseAnswer ans) {
            this.data = ans;
            textHelperName.setText(ans.getHelperName());
            textMessage.setText(ans.getMessage());

            CharSequence timeSpan = DateUtils.getRelativeTimeSpanString(ans.getTimestamp(), System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS);
            textTime.setText("Answered " + timeSpan);

            // Fetch rating for tutor badge
            textHelperRating.setText("Tutor ★");

            // Bind helper avatar
            String helperName = ans.getHelperName();
            String currentUserId = repository.getCurrentUser() != null ? repository.getCurrentUser().getId() : "";
            
            if (ans.getHelperId().equals(currentUserId)) {
                String avatar = repository.getCurrentUser().getAvatarUrl();
                if (avatar == null || avatar.isEmpty() || avatar.equals("initial")) {
                    String initial = helperName != null && !helperName.isEmpty() ?
                            helperName.substring(0, 1).toUpperCase() : "S";
                    textHelperAvatarText.setText(initial);
                    textHelperAvatarText.setVisibility(View.VISIBLE);
                    imgHelperAvatar.setVisibility(View.GONE);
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
                        default: drawableId = 0; break;
                    }
                    if (drawableId != 0) {
                        imgHelperAvatar.setImageResource(drawableId);
                        imgHelperAvatar.setVisibility(View.VISIBLE);
                        textHelperAvatarText.setVisibility(View.GONE);
                    } else {
                        String initial = helperName != null && !helperName.isEmpty() ?
                                helperName.substring(0, 1).toUpperCase() : "S";
                        textHelperAvatarText.setText(initial);
                        textHelperAvatarText.setVisibility(View.VISIBLE);
                        imgHelperAvatar.setVisibility(View.GONE);
                    }
                }
            } else {
                String initial = helperName != null && !helperName.isEmpty() ?
                        helperName.substring(0, 1).toUpperCase() : "T";
                textHelperAvatarText.setText(initial);
                textHelperAvatarText.setVisibility(View.VISIBLE);
                imgHelperAvatar.setVisibility(View.GONE);
            }

            // Handle sketch image (multi-page aware)
            String rawImagePath = ans.getAnnotatedImageUrl();
            if (rawImagePath != null && !rawImagePath.isEmpty()) {
                imagePages = new ArrayList<>();
                String[] parts = rawImagePath.split(",");
                for (String part : parts) {
                    String trimmed = part.trim();
                    if (!trimmed.isEmpty()) imagePages.add(trimmed);
                }
                currentImagePage = 0;
                cardAnnotated.setVisibility(View.VISIBLE);
                loadImageHelper(imagePages.get(0), imgAnnotated, question.getSubject());

                if (imagePages.size() > 1) {
                    if (layoutMultipageControls != null) layoutMultipageControls.setVisibility(View.VISIBLE);
                    updateReplyPageIndicator();
                } else {
                    if (layoutMultipageControls != null) layoutMultipageControls.setVisibility(View.GONE);
                }
            } else {
                imagePages = new ArrayList<>();
                cardAnnotated.setVisibility(View.GONE);
                if (layoutMultipageControls != null) layoutMultipageControls.setVisibility(View.GONE);
            }

            // Ratings view config
            currentUserId = repository.getCurrentUser() != null ? repository.getCurrentUser().getId() : "";
            boolean isQuestionOwner = question != null && currentUserId.equals(question.getStudentId());

            if (ans.getRating() > 0) {
                layoutRate.setVisibility(View.GONE);
                layoutDisplayRating.setVisibility(View.VISIBLE);
                displayRatingBar.setRating(ans.getRating());
                displayRatingComment.setText(ans.getRatingComment());
            } else if (isQuestionOwner) {
                layoutRate.setVisibility(View.VISIBLE);
                layoutDisplayRating.setVisibility(View.GONE);
            } else {
                layoutRate.setVisibility(View.GONE);
                layoutDisplayRating.setVisibility(View.GONE);
            }

            // Bind follow ups programmatically
            containerFollowUps.removeAllViews();
            if (ans.getFollowUps() != null) {
                for (FollowUp f : ans.getFollowUps()) {
                    View row = LayoutInflater.from(getContext()).inflate(R.layout.item_follow_up_chat, containerFollowUps, false);
                    TextView textSender = row.findViewById(R.id.chat_sender);
                    TextView textMsg = row.findViewById(R.id.chat_message);

                    textSender.setText(f.getSenderName() + ":");
                    textMsg.setText(f.getMessage());

                    if (f.getSenderId().equals(question.getStudentId())) {
                        textSender.setTextColor(getResources().getColor(R.color.primary));
                    } else {
                        textSender.setTextColor(getResources().getColor(R.color.secondary));
                    }
                    containerFollowUps.addView(row);
                }
            }
        }

        private void navigateImagePage(int direction) {
            int target = currentImagePage + direction;
            if (target < 0 || target >= imagePages.size()) return;
            currentImagePage = target;
            loadImageHelper(imagePages.get(currentImagePage), imgAnnotated, question.getSubject());
            updateReplyPageIndicator();
        }

        private void updateReplyPageIndicator() {
            if (textReplyPageIndicator != null) {
                textReplyPageIndicator.setText((currentImagePage + 1) + " / " + imagePages.size());
            }
            if (btnReplyPrevPage != null) btnReplyPrevPage.setAlpha(currentImagePage > 0 ? 1.0f : 0.35f);
            if (btnReplyNextPage != null) btnReplyNextPage.setAlpha(currentImagePage < imagePages.size() - 1 ? 1.0f : 0.35f);
        }

        private void submitFeedbackRating() {
            float ratingValue = inputRatingBar.getRating();
            String comment = editRatingComment.getText() != null ? editRatingComment.getText().toString().trim() : "";

            if (ratingValue <= 0) {
                Toast.makeText(getContext(), "Please select stars rating", Toast.LENGTH_SHORT).show();
                return;
            }

            layoutLoading.setVisibility(View.VISIBLE);
            repository.rateAnswer(questionId, data.getId(), ratingValue, comment, new Repository.Callback<Void>() {
                @Override
                public void onSuccess(Void result) {
                    if (!isAdded()) return;
                    Toast.makeText(getContext(), "Tutor rated, post resolved!", Toast.LENGTH_SHORT).show();
                    
                    // Mark question resolved locally
                    repository.updateQuestionStatus(questionId, "RESOLVED", new Repository.Callback<Void>() {
                        @Override
                        public void onSuccess(Void result) {
                            loadQuestionDetails();
                        }
                        @Override
                        public void onFailure(Exception e) {}
                    });
                }

                @Override
                public void onFailure(Exception e) {
                    if (!isAdded()) return;
                    layoutLoading.setVisibility(View.GONE);
                    Toast.makeText(getContext(), "Error saving review: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                }
            });
        }

        private void submitFollowUpMessage() {
            String text = editFollowUp.getText() != null ? editFollowUp.getText().toString().trim() : "";
            if (text.isEmpty()) return;

            editFollowUp.setText("");
            repository.addFollowUp(questionId, data.getId(), text, new Repository.Callback<FollowUp>() {
                @Override
                public void onSuccess(FollowUp result) {
                    if (!isAdded()) return;
                    loadReplies();
                }

                @Override
                public void onFailure(Exception e) {
                    Toast.makeText(getContext(), "Error sending follow-up: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                }
            });
        }
    }
}
