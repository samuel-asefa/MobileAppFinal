package com.example.studently.ui;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.studently.MainActivity;
import com.example.studently.R;
import com.example.studently.data.Repository;
import com.example.studently.data.RepositoryProvider;
import com.example.studently.model.Models.User;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

public class FriendsFragment extends Fragment {

    private RecyclerView rvFriends;
    private FriendsAdapter adapter;
    private View progressLoading;
    private TextView textEmpty;
    private MaterialButton btnAddFriend;

    private Repository repository;
    private User currentUser;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_friends, container, false);
        repository = RepositoryProvider.getRepository();
        currentUser = repository.getCurrentUser();
        initViews(view);
        loadFriends();
        return view;
    }

    private void initViews(View view) {
        rvFriends = view.findViewById(R.id.rv_friends);
        progressLoading = view.findViewById(R.id.progress_loading);
        textEmpty = view.findViewById(R.id.text_empty);
        btnAddFriend = view.findViewById(R.id.btn_add_friend);

        rvFriends.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new FriendsAdapter(new ArrayList<>());
        rvFriends.setAdapter(adapter);

        btnAddFriend.setOnClickListener(v -> showAddFriendDialog());
    }

    private void loadFriends() {
        if (currentUser == null) return;
        progressLoading.setVisibility(View.VISIBLE);
        repository.getFriends(currentUser.getId(), new Repository.Callback<List<User>>() {
            @Override
            public void onSuccess(List<User> result) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    progressLoading.setVisibility(View.GONE);
                    if (result.isEmpty()) {
                        textEmpty.setVisibility(View.VISIBLE);
                        rvFriends.setVisibility(View.GONE);
                    } else {
                        textEmpty.setVisibility(View.GONE);
                        rvFriends.setVisibility(View.VISIBLE);
                        adapter.setFriends(result);
                    }
                });
            }

            @Override
            public void onFailure(Exception e) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    progressLoading.setVisibility(View.GONE);
                    Toast.makeText(getContext(), "Failed to load friends: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private void showAddFriendDialog() {
        if (getContext() == null) return;

        EditText input = new EditText(getContext());
        input.setHint("Friend's Email");

        new AlertDialog.Builder(getContext())
            .setTitle("Add Friend")
            .setView(input)
            .setPositiveButton("Add", (dialog, which) -> {
                String email = input.getText().toString().trim();
                if (!email.isEmpty()) {
                    addFriend(email);
                }
            })
            .setNegativeButton("Cancel", null)
            .show();
    }

    private void addFriend(String email) {
        if (currentUser == null) return;
        progressLoading.setVisibility(View.VISIBLE);
        repository.addFriend(currentUser.getId(), email, new Repository.Callback<Boolean>() {
            @Override
            public void onSuccess(Boolean result) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    progressLoading.setVisibility(View.GONE);
                    Toast.makeText(getContext(), "Friend added successfully!", Toast.LENGTH_SHORT).show();
                    loadFriends();
                });
            }

            @Override
            public void onFailure(Exception e) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    progressLoading.setVisibility(View.GONE);
                    Toast.makeText(getContext(), e.getMessage(), Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private void openChat(User friend) {
        if (getActivity() instanceof MainActivity) {
            ChatFragment chatFragment = new ChatFragment();
            Bundle args = new Bundle();
            args.putString("friendId", friend.getId());
            args.putString("friendName", friend.getUsername());
            chatFragment.setArguments(args);
            ((MainActivity) getActivity()).navigateTo(chatFragment, true);
        }
    }

    private class FriendsAdapter extends RecyclerView.Adapter<FriendsAdapter.ViewHolder> {
        private List<User> friends;

        FriendsAdapter(List<User> friends) {
            this.friends = friends;
        }

        void setFriends(List<User> friends) {
            this.friends = friends;
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_friend, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            User friend = friends.get(position);
            holder.textName.setText(friend.getUsername());
            holder.textEmail.setText(friend.getEmail());

            String avatar = friend.getAvatarUrl();
            if (avatar == null || avatar.isEmpty() || avatar.equals("initial")) {
                String initial = friend.getUsername() != null && !friend.getUsername().isEmpty() ?
                        friend.getUsername().substring(0, 1).toUpperCase() : "F";
                holder.avatarText.setText(initial);
                holder.avatarText.setVisibility(View.VISIBLE);
                holder.avatarIcon.setVisibility(View.GONE);
            } else {
                int drawableId = getAvatarDrawableId(avatar);
                if (drawableId != 0) {
                    holder.avatarIcon.setImageResource(drawableId);
                    holder.avatarIcon.setVisibility(View.VISIBLE);
                    holder.avatarText.setVisibility(View.GONE);
                } else {
                    holder.avatarText.setText("F");
                    holder.avatarText.setVisibility(View.VISIBLE);
                    holder.avatarIcon.setVisibility(View.GONE);
                }
            }

            holder.btnChat.setOnClickListener(v -> openChat(friend));
        }

        @Override
        public int getItemCount() {
            return friends.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView textName, textEmail, avatarText;
            ImageView avatarIcon;
            MaterialButton btnChat;

            ViewHolder(View itemView) {
                super(itemView);
                textName = itemView.findViewById(R.id.friend_name);
                textEmail = itemView.findViewById(R.id.friend_email);
                avatarText = itemView.findViewById(R.id.avatar_text);
                avatarIcon = itemView.findViewById(R.id.avatar_icon);
                btnChat = itemView.findViewById(R.id.btn_chat);
            }
        }
        
        private int getAvatarDrawableId(String avatar) {
            switch (avatar) {
                case "cap": return R.drawable.ic_avatar_cap;
                case "book": return R.drawable.ic_avatar_book;
                case "tech": return R.drawable.ic_avatar_tech;
                case "brain": return R.drawable.ic_avatar_brain;
                case "star": return R.drawable.ic_avatar_star;
                case "rocket": return R.drawable.ic_avatar_rocket;
                case "pencil": return R.drawable.ic_avatar_pencil;
                case "globe": return R.drawable.ic_avatar_globe;
                case "trophy": return R.drawable.ic_avatar_trophy;
                case "science": return R.drawable.ic_avatar_science;
                case "idea": return R.drawable.ic_avatar_idea;
                case "heart": return R.drawable.ic_avatar_heart;
                case "music": return R.drawable.ic_avatar_music;
                default: return 0;
            }
        }
    }
}
