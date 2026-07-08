package com.example.studently.ui;

import android.app.AlertDialog;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.studently.R;
import com.example.studently.data.Repository;
import com.example.studently.data.RepositoryProvider;
import com.example.studently.model.Models.ChatMessage;
import com.example.studently.model.Models.User;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ChatFragment extends Fragment {

    private String friendId;
    private String friendName;
    private String chatId;

    private MaterialToolbar toolbar;
    private RecyclerView rvChat;
    private EditText editMessage;
    private MaterialButton btnSend;
    private ImageButton btnAttachMedia;

    private ChatAdapter adapter;
    private Repository repository;
    private User currentUser;
    
    private String selectedMediaPath = null;
    private String selectedMediaType = null;

    private final ActivityResultLauncher<String> pickMediaLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    selectedMediaPath = uri.toString();
                    String mimeType = requireContext().getContentResolver().getType(uri);
                    selectedMediaType = (mimeType != null && mimeType.startsWith("video")) ? "video" : "image";
                    Toast.makeText(getContext(), "Media selected", Toast.LENGTH_SHORT).show();
                    // Optional: show a preview thumbnail near the text box
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_chat, container, false);
        repository = RepositoryProvider.getRepository();
        currentUser = repository.getCurrentUser();

        if (getArguments() != null) {
            friendId = getArguments().getString("friendId");
            friendName = getArguments().getString("friendName");
        }

        // Generate a consistent chatId from the two user IDs
        if (currentUser != null && friendId != null) {
            List<String> ids = new ArrayList<>();
            ids.add(currentUser.getId());
            ids.add(friendId);
            Collections.sort(ids);
            chatId = ids.get(0) + "_" + ids.get(1);
        }

        initViews(view);
        loadMessages();
        return view;
    }

    private void initViews(View view) {
        toolbar = view.findViewById(R.id.chat_toolbar);
        rvChat = view.findViewById(R.id.rv_chat);
        editMessage = view.findViewById(R.id.edit_chat_message);
        btnSend = view.findViewById(R.id.btn_send);
        btnAttachMedia = view.findViewById(R.id.btn_attach_media);

        toolbar.setTitle(friendName != null ? friendName : "Chat");
        toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material);
        toolbar.setNavigationOnClickListener(v -> requireActivity().getSupportFragmentManager().popBackStack());

        LinearLayoutManager layoutManager = new LinearLayoutManager(getContext());
        layoutManager.setStackFromEnd(true);
        rvChat.setLayoutManager(layoutManager);
        
        adapter = new ChatAdapter(new ArrayList<>());
        rvChat.setAdapter(adapter);

        btnSend.setOnClickListener(v -> sendMessage());
        btnAttachMedia.setOnClickListener(v -> showAttachOptions());
    }
    
    private void showAttachOptions() {
        String[] options = {"Image", "Video"};
        new AlertDialog.Builder(requireContext())
                .setTitle("Attach Media")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        pickMediaLauncher.launch("image/*");
                    } else {
                        pickMediaLauncher.launch("video/*");
                    }
                })
                .show();
    }

    private void loadMessages() {
        if (chatId == null) return;
        repository.listenForMessages(chatId, new Repository.Callback<List<ChatMessage>>() {
            @Override
            public void onSuccess(List<ChatMessage> result) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    adapter.setMessages(result);
                    if (!result.isEmpty()) {
                        rvChat.scrollToPosition(result.size() - 1);
                    }
                });
            }

            @Override
            public void onFailure(Exception e) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> 
                    Toast.makeText(getContext(), "Failed to load messages", Toast.LENGTH_SHORT).show()
                );
            }
        });
    }

    private void sendMessage() {
        String text = editMessage.getText().toString().trim();
        if ((text.isEmpty() && selectedMediaPath == null) || currentUser == null || chatId == null) return;

        ChatMessage msg = new ChatMessage();
        msg.setSenderId(currentUser.getId());
        msg.setText(text);
        if (selectedMediaType != null) {
            msg.setMediaType(selectedMediaType);
        }

        editMessage.setText("");
        String mediaPathToSend = selectedMediaPath;
        selectedMediaPath = null;
        selectedMediaType = null;

        repository.sendMessage(chatId, msg, mediaPathToSend, new Repository.Callback<Void>() {
            @Override
            public void onSuccess(Void result) {
                // Sent successfully, real-time listener will pick it up
            }

            @Override
            public void onFailure(Exception e) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> 
                    Toast.makeText(getContext(), "Failed to send message", Toast.LENGTH_SHORT).show()
                );
            }
        });
    }
    
    private void editMessage(ChatMessage msg) {
        EditText editInput = new EditText(requireContext());
        editInput.setText(msg.getText());
        new AlertDialog.Builder(requireContext())
            .setTitle("Edit Message")
            .setView(editInput)
            .setPositiveButton("Save", (dialog, which) -> {
                String newText = editInput.getText().toString().trim();
                repository.editMessage(chatId, msg.getId(), newText, new Repository.Callback<Void>() {
                    @Override
                    public void onSuccess(Void result) {}
                    @Override
                    public void onFailure(Exception e) {
                        Toast.makeText(getContext(), "Failed to edit", Toast.LENGTH_SHORT).show();
                    }
                });
            })
            .setNegativeButton("Cancel", null)
            .show();
    }
    
    private void deleteMessage(ChatMessage msg) {
        new AlertDialog.Builder(requireContext())
            .setTitle("Delete Message")
            .setMessage("Are you sure you want to delete this message?")
            .setPositiveButton("Delete", (dialog, which) -> {
                repository.deleteMessage(chatId, msg.getId(), new Repository.Callback<Void>() {
                    @Override
                    public void onSuccess(Void result) {}
                    @Override
                    public void onFailure(Exception e) {
                        Toast.makeText(getContext(), "Failed to delete", Toast.LENGTH_SHORT).show();
                    }
                });
            })
            .setNegativeButton("Cancel", null)
            .show();
    }

    private class ChatAdapter extends RecyclerView.Adapter<ChatAdapter.ViewHolder> {
        private List<ChatMessage> messages;
        private final SimpleDateFormat dateFormat = new SimpleDateFormat("hh:mm a", Locale.getDefault());

        ChatAdapter(List<ChatMessage> messages) {
            this.messages = messages;
        }

        void setMessages(List<ChatMessage> messages) {
            this.messages = messages;
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_chat_message, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            ChatMessage msg = messages.get(position);
            
            if (msg.getText() != null && !msg.getText().isEmpty()) {
                holder.textMessage.setVisibility(View.VISIBLE);
                holder.textMessage.setText(msg.getText());
            } else {
                holder.textMessage.setVisibility(View.GONE);
            }
            
            holder.textTimestamp.setText(dateFormat.format(new Date(msg.getTimestamp())));

            // Handle Media
            if (msg.getMediaUrl() != null && !msg.getMediaUrl().isEmpty()) {
                holder.mediaContainer.setVisibility(View.VISIBLE);
                Glide.with(holder.itemView.getContext())
                        .load(msg.getMediaUrl())
                        .into(holder.imgMedia);
                
                if ("video".equals(msg.getMediaType())) {
                    holder.imgPlayIcon.setVisibility(View.VISIBLE);
                } else {
                    holder.imgPlayIcon.setVisibility(View.GONE);
                }
            } else {
                holder.mediaContainer.setVisibility(View.GONE);
            }

            // Simple styling distinction
            boolean isCurrentUser = currentUser != null && msg.getSenderId().equals(currentUser.getId());
            if (isCurrentUser) {
                holder.messageContainer.setBackgroundResource(R.drawable.rounded_input_bg);
                holder.messageContainer.setBackgroundTintList(getResources().getColorStateList(R.color.primary));
                holder.textMessage.setTextColor(getResources().getColor(R.color.white));
            } else {
                holder.messageContainer.setBackgroundResource(R.drawable.rounded_input_bg);
                holder.messageContainer.setBackgroundTintList(getResources().getColorStateList(R.color.primary_light));
                holder.textMessage.setTextColor(getResources().getColor(R.color.primary));
            }
            
            // Long click to edit/delete
            holder.messageContainer.setOnLongClickListener(v -> {
                if (isCurrentUser) {
                    new AlertDialog.Builder(holder.itemView.getContext())
                        .setItems(new String[]{"Edit", "Delete"}, (dialog, which) -> {
                            if (which == 0) editMessage(msg);
                            else deleteMessage(msg);
                        })
                        .show();
                }
                return true;
            });
        }

        @Override
        public int getItemCount() {
            return messages.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView textMessage, textTimestamp;
            View messageContainer;
            View mediaContainer;
            ImageView imgMedia;
            ImageView imgPlayIcon;

            ViewHolder(View itemView) {
                super(itemView);
                messageContainer = itemView.findViewById(R.id.message_container);
                textMessage = itemView.findViewById(R.id.text_message);
                textTimestamp = itemView.findViewById(R.id.text_timestamp);
                mediaContainer = itemView.findViewById(R.id.media_container);
                imgMedia = itemView.findViewById(R.id.img_media);
                imgPlayIcon = itemView.findViewById(R.id.img_play_icon);
            }
        }
    }
}
