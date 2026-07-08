package com.example.studently.ui;

import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.VideoView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

import com.example.studently.R;
import com.example.studently.data.Repository;
import com.example.studently.data.RepositoryProvider;
import com.example.studently.model.Models.User;
import com.example.studently.model.Models.VideoTutorial;

import java.util.ArrayList;
import java.util.List;

public class FypTabFragment extends Fragment {

    private ViewPager2 viewPager;
    private ProgressBar progressFyp;
    private VideoAdapter adapter;
    private Repository repository;
    private final List<VideoViewHolder> activeHolders = new ArrayList<>();

    private androidx.activity.result.ActivityResultLauncher<String> galleryLauncher;
    private androidx.activity.result.ActivityResultLauncher<android.content.Intent> cameraLauncher;
    private java.io.File selectedVideoFile;
    private android.widget.TextView textSelectedVideo;

    private static final String[] SUBJECTS = {
        "Physics", "Math", "Computer Science", "Chemistry", "Literature", "Biology", "History"
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_fyp_tab, container, false);
        repository = RepositoryProvider.getRepository();
        initViews(view);
        setupLaunchers();
        loadVideos();
        return view;
    }

    private void setupLaunchers() {
        galleryLauncher = registerForActivityResult(new androidx.activity.result.contract.ActivityResultContracts.GetContent(), uri -> {
            if (uri != null) {
                saveUriToFileAndUpdateUI(uri);
            }
        });

        cameraLauncher = registerForActivityResult(new androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult(), result -> {
            if (result.getResultCode() == android.app.Activity.RESULT_OK && result.getData() != null) {
                saveUriToFileAndUpdateUI(result.getData().getData());
            }
        });
    }

    private void saveUriToFileAndUpdateUI(Uri uri) {
        try {
            java.io.InputStream inputStream = requireContext().getContentResolver().openInputStream(uri);
            selectedVideoFile = new java.io.File(requireContext().getCacheDir(), "video_" + System.currentTimeMillis() + ".mp4");
            java.io.FileOutputStream out = new java.io.FileOutputStream(selectedVideoFile);
            byte[] buffer = new byte[8192];
            int read;
            while ((read = inputStream.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            out.flush();
            out.close();
            inputStream.close();

            if (textSelectedVideo != null) {
                textSelectedVideo.setText("Selected: " + selectedVideoFile.getName());
            }
        } catch (Exception e) {
            android.widget.Toast.makeText(getContext(), "Failed to read video", android.widget.Toast.LENGTH_SHORT).show();
        }
    }

    private void showUploadDialog() {
        View dialogView = LayoutInflater.from(getContext()).inflate(R.layout.dialog_upload_video, null);
        android.app.AlertDialog dialog = new android.app.AlertDialog.Builder(getContext())
                .setView(dialogView)
                .create();
        dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        android.widget.AutoCompleteTextView spinnerSubject = dialogView.findViewById(R.id.spinner_video_subject);
        com.google.android.material.textfield.TextInputEditText inputTitle = dialogView.findViewById(R.id.input_video_title);
        View btnRecord = dialogView.findViewById(R.id.btn_record_video);
        View btnGallery = dialogView.findViewById(R.id.btn_select_video);
        View btnUpload = dialogView.findViewById(R.id.btn_upload_video);
        View btnClose = dialogView.findViewById(R.id.btn_close_dialog);
        textSelectedVideo = dialogView.findViewById(R.id.text_selected_video);

        selectedVideoFile = null;

        btnClose.setOnClickListener(v -> dialog.dismiss());

        android.widget.ArrayAdapter<String> subjectAdapter = new android.widget.ArrayAdapter<>(
            requireContext(), R.layout.item_dropdown, SUBJECTS
        );
        spinnerSubject.setAdapter(subjectAdapter);
        spinnerSubject.setText(SUBJECTS[0], false);

        btnRecord.setOnClickListener(v -> {
            android.content.Intent takeVideoIntent = new android.content.Intent(android.provider.MediaStore.ACTION_VIDEO_CAPTURE);
            if (takeVideoIntent.resolveActivity(requireActivity().getPackageManager()) != null) {
                cameraLauncher.launch(takeVideoIntent);
            } else {
                android.widget.Toast.makeText(getContext(), "No camera app found", android.widget.Toast.LENGTH_SHORT).show();
            }
        });

        btnGallery.setOnClickListener(v -> galleryLauncher.launch("video/*"));

        btnUpload.setOnClickListener(v -> {
            String title = inputTitle.getText() != null ? inputTitle.getText().toString().trim() : "";
            String subject = spinnerSubject.getText().toString().trim();
            if (title.isEmpty() || selectedVideoFile == null) {
                android.widget.Toast.makeText(getContext(), "Please fill title and select video", android.widget.Toast.LENGTH_SHORT).show();
                return;
            }

            dialog.dismiss();
            progressFyp.setVisibility(View.VISIBLE);

            repository.addVideoTutorial(title, subject, selectedVideoFile.getAbsolutePath(), "00:00", new Repository.Callback<VideoTutorial>() {
                @Override
                public void onSuccess(VideoTutorial result) {
                    if (!isAdded()) return;
                    progressFyp.setVisibility(View.GONE);
                    android.widget.Toast.makeText(getContext(), "Video uploaded!", android.widget.Toast.LENGTH_SHORT).show();
                    loadVideos(); // reload
                }

                @Override
                public void onFailure(Exception e) {
                    if (!isAdded()) return;
                    progressFyp.setVisibility(View.GONE);
                    android.widget.Toast.makeText(getContext(), "Upload failed: " + e.getMessage(), android.widget.Toast.LENGTH_SHORT).show();
                }
            });
        });

        dialog.show();
    }

    private void initViews(View view) {
        viewPager = view.findViewById(R.id.view_pager_videos);
        progressFyp = view.findViewById(R.id.fyp_loading);
        View fabAddVideo = view.findViewById(R.id.fab_add_video);
        if (fabAddVideo != null) {
            fabAddVideo.setOnClickListener(v -> showUploadDialog());
        }

        viewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                super.onPageSelected(position);
                playVideoAt(position);
            }
        });
    }

    private void loadVideos() {
        progressFyp.setVisibility(View.VISIBLE);
        User user = repository.getCurrentUser();
        List<String> interests = user != null ? user.getInterests() : new ArrayList<>();

        repository.getRecommendedVideos(interests, new Repository.Callback<List<VideoTutorial>>() {
            @Override
            public void onSuccess(List<VideoTutorial> result) {
                if (!isAdded()) return;
                progressFyp.setVisibility(View.GONE);
                adapter = new VideoAdapter(result);
                viewPager.setAdapter(adapter);
                // onPageSelected doesn't fire for position 0 on first attach, trigger manually
                viewPager.post(() -> playVideoAt(0));
            }

            @Override
            public void onFailure(Exception e) {
                if (!isAdded()) return;
                progressFyp.setVisibility(View.GONE);
            }
        });
    }

    private void playVideoAt(int position) {
        for (VideoViewHolder holder : activeHolders) {
            if (holder.getBindingAdapterPosition() == position) {
                holder.play();
            } else {
                holder.pause();
            }
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        for (VideoViewHolder holder : activeHolders) {
            holder.pause();
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        // Resume playing the currently visible page
        playVideoAt(viewPager.getCurrentItem());
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        for (VideoViewHolder holder : activeHolders) {
            holder.stop();
        }
        activeHolders.clear();
    }

    // Adaptor inside FYP Fragment
    private class VideoAdapter extends RecyclerView.Adapter<VideoViewHolder> {
        private final List<VideoTutorial> list;

        VideoAdapter(List<VideoTutorial> list) {
            this.list = list;
        }

        @NonNull
        @Override
        public VideoViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_fyp_video, parent, false);
            VideoViewHolder holder = new VideoViewHolder(view);
            activeHolders.add(holder);
            return holder;
        }

        @Override
        public void onBindViewHolder(@NonNull VideoViewHolder holder, int position) {
            holder.bind(list.get(position));
        }

        @Override
        public int getItemCount() {
            return list.size();
        }

        @Override
        public void onViewRecycled(@NonNull VideoViewHolder holder) {
            super.onViewRecycled(holder);
            holder.stop();
        }
    }

    // ViewHolder inside FYP Fragment
    private class VideoViewHolder extends RecyclerView.ViewHolder {
        private final VideoView videoView;
        private final TextView tagSubject, textTitle, textAuthor, textLikesCount;
        private final ImageButton btnLike, btnComment, btnShare;
        private final ProgressBar progressBuffering, progressTimeline;
        private final View gestureOverlay;
        private final ImageView imgPlayIndicator;

        private VideoTutorial videoData;
        private boolean isPlaying = false;
        private boolean isPrepared = false;
        private boolean pendingPlay = false;
        private boolean isLiked = false;
        private final Handler progressHandler = new Handler(Looper.getMainLooper());
        private final Runnable progressRunnable = new Runnable() {
            @Override
            public void run() {
                if (videoView.isPlaying()) {
                    int duration = videoView.getDuration();
                    if (duration > 0) {
                        int pos = (videoView.getCurrentPosition() * 100) / duration;
                        progressTimeline.setProgress(pos);
                    }
                }
                progressHandler.postDelayed(this, 500);
            }
        };

        VideoViewHolder(@NonNull View itemView) {
            super(itemView);
            videoView = itemView.findViewById(R.id.video_view);
            tagSubject = itemView.findViewById(R.id.video_tag_subject);
            textTitle = itemView.findViewById(R.id.video_title);
            textAuthor = itemView.findViewById(R.id.video_author);
            textLikesCount = itemView.findViewById(R.id.text_likes_count);
            btnLike = itemView.findViewById(R.id.btn_like);
            btnComment = itemView.findViewById(R.id.btn_comment);
            btnShare = itemView.findViewById(R.id.btn_share);
            progressBuffering = itemView.findViewById(R.id.video_buffering);
            progressTimeline = itemView.findViewById(R.id.video_progress);
            gestureOverlay = itemView.findViewById(R.id.gesture_overlay);
            imgPlayIndicator = itemView.findViewById(R.id.img_play_indicator);

            gestureOverlay.setOnClickListener(v -> togglePlayState());
            btnLike.setOnClickListener(v -> toggleLike());
            btnComment.setOnClickListener(v -> showCommentsDialog(videoData));
        }

        void bind(VideoTutorial video) {
            this.videoData = video;
            tagSubject.setText(video.getSubject());
            textTitle.setText(video.getTitle());
            textAuthor.setText(video.getAuthor());
            textLikesCount.setText(String.valueOf(video.getLikes()));

            // Setup VideoView URI
            Uri uri = Uri.parse(video.getUrl());
            videoView.setVideoURI(uri);
            progressBuffering.setVisibility(View.VISIBLE);

            videoView.setOnPreparedListener(mp -> {
                isPrepared = true;
                progressBuffering.setVisibility(View.GONE);
                mp.setLooping(true);
                // Adjust scale for full-bleed crop similar to TikTok view
                float videoRatio = mp.getVideoWidth() / (float) mp.getVideoHeight();
                float screenRatio = videoView.getWidth() / (float) videoView.getHeight();
                float scale = videoRatio / screenRatio;
                if (scale >= 1f) {
                    videoView.setScaleX(scale);
                } else {
                    videoView.setScaleY(1f / scale);
                }

                // Start playing if play was requested before preparation completed
                if (pendingPlay || isPlaying) {
                    videoView.start();
                    pendingPlay = false;
                    isPlaying = true;
                    progressHandler.post(progressRunnable);
                }
            });

            videoView.setOnInfoListener((mp, what, extra) -> {
                if (what == MediaPlayer.MEDIA_INFO_BUFFERING_START) {
                    progressBuffering.setVisibility(View.VISIBLE);
                } else if (what == MediaPlayer.MEDIA_INFO_BUFFERING_END) {
                    progressBuffering.setVisibility(View.GONE);
                }
                return true;
            });
        }

        void play() {
            isPlaying = true;
            if (isPrepared) {
                videoView.start();
                progressHandler.post(progressRunnable);
            } else {
                // Video not prepared yet — flag it so onPreparedListener starts it
                pendingPlay = true;
            }
        }

        void pause() {
            isPlaying = false;
            pendingPlay = false;
            videoView.pause();
            progressHandler.removeCallbacks(progressRunnable);
        }

        void stop() {
            isPlaying = false;
            isPrepared = false;
            pendingPlay = false;
            videoView.stopPlayback();
            progressHandler.removeCallbacks(progressRunnable);
        }

        private void togglePlayState() {
            if (videoView.isPlaying()) {
                videoView.pause();
                imgPlayIndicator.setImageResource(android.R.drawable.ic_media_play);
                imgPlayIndicator.setVisibility(View.VISIBLE);
            } else {
                videoView.start();
                imgPlayIndicator.setImageResource(android.R.drawable.ic_media_pause);
                imgPlayIndicator.setVisibility(View.VISIBLE);
                // Hide after 600ms
                new Handler(Looper.getMainLooper()).postDelayed(() -> imgPlayIndicator.setVisibility(View.GONE), 600);
            }
        }

        private void toggleLike() {
            isLiked = !isLiked;
            if (isLiked) {
                btnLike.setImageResource(R.drawable.ic_heart_filled);
                btnLike.setColorFilter(android.graphics.Color.RED);
            } else {
                btnLike.setImageResource(R.drawable.ic_avatar_heart);
                btnLike.setColorFilter(android.graphics.Color.WHITE);
            }
            
            repository.likeVideo(videoData.getId(), isLiked, new Repository.Callback<Integer>() {
                @Override
                public void onSuccess(Integer result) {
                    if (itemView.getContext() == null) return;
                    requireActivity().runOnUiThread(() -> {
                        videoData.setLikes(result);
                        textLikesCount.setText(String.valueOf(result));
                    });
                }
                @Override
                public void onFailure(Exception e) {
                    requireActivity().runOnUiThread(() -> {
                        // Revert UI on failure
                        isLiked = !isLiked;
                        if (isLiked) {
                            btnLike.setImageResource(R.drawable.ic_heart_filled);
                            btnLike.setColorFilter(android.graphics.Color.RED);
                        } else {
                            btnLike.setImageResource(R.drawable.ic_avatar_heart);
                            btnLike.setColorFilter(android.graphics.Color.WHITE);
                        }
                    });
                }
            });
        }
    }

    private void showCommentsDialog(VideoTutorial video) {
        View dialogView = LayoutInflater.from(getContext()).inflate(R.layout.dialog_video_comments, null);
        com.google.android.material.bottomsheet.BottomSheetDialog dialog = new com.google.android.material.bottomsheet.BottomSheetDialog(requireContext());
        dialog.setContentView(dialogView);

        RecyclerView rvComments = dialogView.findViewById(R.id.rv_comments);
        EditText editComment = dialogView.findViewById(R.id.edit_comment);
        View btnSendComment = dialogView.findViewById(R.id.btn_send_comment);

        rvComments.setLayoutManager(new androidx.recyclerview.widget.LinearLayoutManager(getContext()));
        CommentAdapter commentAdapter = new CommentAdapter(new ArrayList<>());
        rvComments.setAdapter(commentAdapter);

        // Fetch comments
        repository.getVideoComments(video.getId(), new Repository.Callback<List<com.example.studently.model.Models.VideoComment>>() {
            @Override
            public void onSuccess(List<com.example.studently.model.Models.VideoComment> result) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> commentAdapter.setComments(result));
            }
            @Override
            public void onFailure(Exception e) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> android.widget.Toast.makeText(getContext(), "Failed to load comments", android.widget.Toast.LENGTH_SHORT).show());
            }
        });

        btnSendComment.setOnClickListener(v -> {
            String text = editComment.getText().toString().trim();
            if (text.isEmpty()) return;
            editComment.setText("");
            
            repository.addVideoComment(video.getId(), text, new Repository.Callback<com.example.studently.model.Models.VideoComment>() {
                @Override
                public void onSuccess(com.example.studently.model.Models.VideoComment result) {
                    if (!isAdded()) return;
                    requireActivity().runOnUiThread(() -> {
                        commentAdapter.addComment(result);
                        rvComments.scrollToPosition(commentAdapter.getItemCount() - 1);
                    });
                }
                @Override
                public void onFailure(Exception e) {
                    if (!isAdded()) return;
                    requireActivity().runOnUiThread(() -> android.widget.Toast.makeText(getContext(), "Failed to add comment", android.widget.Toast.LENGTH_SHORT).show());
                }
            });
        });

        dialog.show();
    }

    private class CommentAdapter extends RecyclerView.Adapter<CommentAdapter.ViewHolder> {
        private final List<com.example.studently.model.Models.VideoComment> comments;
        private final java.text.SimpleDateFormat dateFormat = new java.text.SimpleDateFormat("MMM dd, hh:mm a", java.util.Locale.getDefault());

        CommentAdapter(List<com.example.studently.model.Models.VideoComment> comments) {
            this.comments = comments;
        }

        void setComments(List<com.example.studently.model.Models.VideoComment> comments) {
            this.comments.clear();
            this.comments.addAll(comments);
            notifyDataSetChanged();
        }
        
        void addComment(com.example.studently.model.Models.VideoComment comment) {
            this.comments.add(comment);
            notifyItemInserted(this.comments.size() - 1);
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_video_comment, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            com.example.studently.model.Models.VideoComment comment = comments.get(position);
            holder.textUsername.setText(comment.getUsername());
            holder.textComment.setText(comment.getText());
            holder.textTimestamp.setText(dateFormat.format(new java.util.Date(comment.getTimestamp())));
        }

        @Override
        public int getItemCount() {
            return comments.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView textUsername, textComment, textTimestamp;
            ViewHolder(View itemView) {
                super(itemView);
                textUsername = itemView.findViewById(R.id.text_username);
                textComment = itemView.findViewById(R.id.text_comment);
                textTimestamp = itemView.findViewById(R.id.text_timestamp);
            }
        }
    }
}
