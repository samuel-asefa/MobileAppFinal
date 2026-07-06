package com.example.studently.data;

import android.net.Uri;

import com.example.studently.model.Models.*;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class FirebaseRepository implements Repository {

    private final FirebaseAuth auth;
    private final FirebaseFirestore firestore;
    private final FirebaseStorage storage;

    private User currentUser;

    public FirebaseRepository() {
        this.auth = FirebaseAuth.getInstance();
        this.firestore = FirebaseFirestore.getInstance();
        this.storage = FirebaseStorage.getInstance();
        
        // Cache current user details on start if authenticated
        FirebaseUser fbUser = auth.getCurrentUser();
        if (fbUser != null) {
            fetchUserDetail(fbUser.getUid(), null);
        }
    }

    private void fetchUserDetail(String uid, Callback<User> callback) {
        firestore.collection("users").document(uid).get()
            .addOnSuccessListener(documentSnapshot -> {
                if (documentSnapshot.exists()) {
                    currentUser = documentSnapshot.toObject(User.class);
                    if (callback != null) callback.onSuccess(currentUser);
                } else {
                    // Create default user profile in Firestore
                    FirebaseUser fbUser = auth.getCurrentUser();
                    String username = fbUser != null && fbUser.getEmail() != null ? 
                        fbUser.getEmail().split("@")[0] : "Student";
                    List<String> defaultInterests = new ArrayList<>();
                    currentUser = new User(uid, username, fbUser != null ? fbUser.getEmail() : "", defaultInterests);
                    
                    firestore.collection("users").document(uid).set(currentUser);
                    if (callback != null) callback.onSuccess(currentUser);
                }
            })
            .addOnFailureListener(e -> {
                if (callback != null) callback.onFailure(e);
            });
    }

    @Override
    public void login(String email, String password, Callback<User> callback) {
        auth.signInWithEmailAndPassword(email, password)
            .addOnSuccessListener(authResult -> {
                String uid = authResult.getUser().getUid();
                fetchUserDetail(uid, callback);
            })
            .addOnFailureListener(callback::onFailure);
    }

    @Override
    public void signUp(String username, String email, String password, List<String> interests, Callback<User> callback) {
        auth.createUserWithEmailAndPassword(email, password)
            .addOnSuccessListener(authResult -> {
                String uid = authResult.getUser().getUid();
                User user = new User(uid, username, email, interests);
                firestore.collection("users").document(uid).set(user)
                    .addOnSuccessListener(aVoid -> {
                        currentUser = user;
                        callback.onSuccess(user);
                    })
                    .addOnFailureListener(callback::onFailure);
            })
            .addOnFailureListener(callback::onFailure);
    }

    @Override
    public User getCurrentUser() {
        return currentUser;
    }

    @Override
    public void logout() {
        auth.signOut();
        currentUser = null;
    }

    @Override
    public void updateUserInterests(List<String> interests, Callback<Void> callback) {
        if (currentUser == null) {
            callback.onFailure(new Exception("User not authenticated"));
            return;
        }
        firestore.collection("users").document(currentUser.getId())
            .update("interests", interests)
            .addOnSuccessListener(aVoid -> {
                currentUser.setInterests(interests);
                callback.onSuccess(null);
            })
            .addOnFailureListener(callback::onFailure);
    }

    @Override
    public void updateUserAvatar(String avatarUrl, Callback<Void> callback) {
        if (currentUser == null) {
            callback.onFailure(new Exception("User not authenticated"));
            return;
        }
        firestore.collection("users").document(currentUser.getId())
            .update("avatarUrl", avatarUrl)
            .addOnSuccessListener(aVoid -> {
                currentUser.setAvatarUrl(avatarUrl);
                callback.onSuccess(null);
            })
            .addOnFailureListener(callback::onFailure);
    }

    @Override
    public void getQuestions(Callback<List<HomeworkQuestion>> callback) {
        firestore.collection("questions")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener(queryDocumentSnapshots -> {
                List<HomeworkQuestion> list = new ArrayList<>();
                for (DocumentSnapshot doc : queryDocumentSnapshots.getDocuments()) {
                    HomeworkQuestion q = doc.toObject(HomeworkQuestion.class);
                    if (q != null) {
                        q.setId(doc.getId());
                        list.add(q);
                    }
                }
                callback.onSuccess(list);
            })
            .addOnFailureListener(callback::onFailure);
    }

    @Override
    public void getQuestionsBySubject(String subject, Callback<List<HomeworkQuestion>> callback) {
        firestore.collection("questions")
            .whereEqualTo("subject", subject)
            .get()
            .addOnSuccessListener(queryDocumentSnapshots -> {
                List<HomeworkQuestion> list = new ArrayList<>();
                for (DocumentSnapshot doc : queryDocumentSnapshots.getDocuments()) {
                    HomeworkQuestion q = doc.toObject(HomeworkQuestion.class);
                    if (q != null) {
                        q.setId(doc.getId());
                        list.add(q);
                    }
                }
                // Sort client-side by timestamp DESC since composite indexes may not be created yet
                list.sort((o1, o2) -> Long.compare(o2.getTimestamp(), o1.getTimestamp()));
                callback.onSuccess(list);
            })
            .addOnFailureListener(callback::onFailure);
    }

    @Override
    public void getUserQuestions(String userId, Callback<List<HomeworkQuestion>> callback) {
        firestore.collection("questions")
            .whereEqualTo("studentId", userId)
            .get()
            .addOnSuccessListener(queryDocumentSnapshots -> {
                List<HomeworkQuestion> list = new ArrayList<>();
                for (DocumentSnapshot doc : queryDocumentSnapshots.getDocuments()) {
                    HomeworkQuestion q = doc.toObject(HomeworkQuestion.class);
                    if (q != null) {
                        q.setId(doc.getId());
                        list.add(q);
                    }
                }
                list.sort((o1, o2) -> Long.compare(o2.getTimestamp(), o1.getTimestamp()));
                callback.onSuccess(list);
            })
            .addOnFailureListener(callback::onFailure);
    }

    /**
     * Uploads an image to Firebase Storage.
     * If storage is unavailable or upload fails, gracefully returns null
     * so the question/answer can still be posted without an image.
     */
    private Task<String> uploadImage(String localPath, String folder) {
        if (localPath == null || localPath.isEmpty() || !localPath.startsWith("/")) {
            // Already a remote URL or empty — pass through as-is
            return Tasks.forResult(localPath);
        }
        
        File file = new File(localPath);
        if (!file.exists()) {
            return Tasks.forResult(null);
        }

        Uri fileUri = Uri.fromFile(file);
        String ext = localPath.toLowerCase().endsWith(".mp4") ? ".mp4" : ".jpg";
        StorageReference ref = storage.getReference()
            .child(folder)
            .child(UUID.randomUUID().toString() + ext);

        return ref.putFile(fileUri)
            .continueWithTask(task -> {
                if (!task.isSuccessful()) {
                    // Storage may not be enabled yet — return null gracefully
                    return Tasks.forResult((Uri) null);
                }
                return ref.getDownloadUrl();
            })
            .continueWith(task -> {
                Uri result = task.getResult();
                return result != null ? result.toString() : null;
            });
    }

    @Override
    public void addQuestion(String title, String description, String subject, String localImagePath, Callback<HomeworkQuestion> callback) {
        if (currentUser == null) {
            callback.onFailure(new Exception("User not authenticated"));
            return;
        }

        uploadImage(localImagePath, "questions")
            .addOnCompleteListener(uploadTask -> {
                // Use the download URL if upload succeeded, otherwise fallback to local file so image isn't lost
                String downloadUrl = (uploadTask.isSuccessful() && uploadTask.getResult() != null)
                    ? uploadTask.getResult() : localImagePath;

                String id = firestore.collection("questions").document().getId();
                HomeworkQuestion q = new HomeworkQuestion(
                    id,
                    currentUser.getId(),
                    currentUser.getUsername(),
                    title,
                    description,
                    subject,
                    downloadUrl,
                    System.currentTimeMillis()
                );
                
                firestore.collection("questions").document(id).set(q)
                    .addOnSuccessListener(aVoid -> callback.onSuccess(q))
                    .addOnFailureListener(callback::onFailure);
            });
    }

    @Override
    public void getQuestionById(String id, Callback<HomeworkQuestion> callback) {
        firestore.collection("questions").document(id).get()
            .addOnSuccessListener(doc -> {
                HomeworkQuestion q = doc.toObject(HomeworkQuestion.class);
                if (q != null) {
                    q.setId(doc.getId());
                    callback.onSuccess(q);
                } else {
                    callback.onFailure(new Exception("Question not found"));
                }
            })
            .addOnFailureListener(callback::onFailure);
    }

    @Override
    public void updateQuestionStatus(String questionId, String status, Callback<Void> callback) {
        java.util.Map<String, Object> updates = new java.util.HashMap<>();
        updates.put("status", status);
        firestore.collection("questions").document(questionId)
            .set(updates, com.google.firebase.firestore.SetOptions.merge())
            .addOnSuccessListener(aVoid -> callback.onSuccess(null))
            .addOnFailureListener(callback::onFailure);
    }

    @Override
    public void getAnswersForQuestion(String questionId, Callback<List<ResponseAnswer>> callback) {
        firestore.collection("questions").document(questionId).collection("answers")
            .orderBy("timestamp", Query.Direction.ASCENDING)
            .get()
            .addOnSuccessListener(queryDocumentSnapshots -> {
                List<ResponseAnswer> list = new ArrayList<>();
                for (DocumentSnapshot doc : queryDocumentSnapshots.getDocuments()) {
                    ResponseAnswer ans = doc.toObject(ResponseAnswer.class);
                    if (ans != null) {
                        ans.setId(doc.getId());
                        list.add(ans);
                    }
                }
                callback.onSuccess(list);
            })
            .addOnFailureListener(callback::onFailure);
    }

    @Override
    public void addAnswer(String questionId, String message, String annotatedImagePath, Callback<ResponseAnswer> callback) {
        if (currentUser == null) {
            callback.onFailure(new Exception("User not authenticated"));
            return;
        }

        uploadImage(annotatedImagePath, "answers")
            .addOnCompleteListener(uploadTask -> {
                // Use the download URL if upload succeeded, otherwise fallback to local file
                String downloadUrl = (uploadTask.isSuccessful() && uploadTask.getResult() != null)
                    ? uploadTask.getResult() : annotatedImagePath;

                String id = firestore.collection("questions").document(questionId)
                    .collection("answers").document().getId();
                ResponseAnswer ans = new ResponseAnswer(
                    id,
                    questionId,
                    currentUser.getId(),
                    currentUser.getUsername(),
                    message,
                    downloadUrl,
                    System.currentTimeMillis()
                );
                
                firestore.collection("questions").document(questionId)
                    .collection("answers").document(id).set(ans)
                    .addOnSuccessListener(aVoid -> {
                        // Increment answersCount in user's profile
                        firestore.collection("users").document(currentUser.getId())
                            .get().addOnSuccessListener(userDoc -> {
                                if (userDoc.exists()) {
                                    Long count = userDoc.getLong("answersCount");
                                    long newCount = count != null ? count + 1 : 1;
                                    firestore.collection("users").document(currentUser.getId())
                                        .update("answersCount", newCount);
                                }
                            });
                        callback.onSuccess(ans);
                    })
                    .addOnFailureListener(callback::onFailure);
            });
    }

    @Override
    public void rateAnswer(String questionId, String answerId, float rating, String comment, Callback<Void> callback) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("rating", rating);
        updates.put("ratingComment", comment);

        firestore.collection("questions").document(questionId).collection("answers").document(answerId)
            .set(updates, com.google.firebase.firestore.SetOptions.merge())
            .addOnSuccessListener(aVoid -> {
                // Update responder user rating
                firestore.collection("questions").document(questionId).collection("answers").document(answerId)
                    .get().addOnSuccessListener(doc -> {
                        String helperId = doc.getString("helperId");
                        if (helperId != null) {
                            recalculateUserRating(helperId);
                        }
                    });
                callback.onSuccess(null);
            })
            .addOnFailureListener(callback::onFailure);
    }

    private void recalculateUserRating(String userId) {
        // Simple rating aggregation query
        firestore.collectionGroup("answers").whereEqualTo("helperId", userId).get()
            .addOnSuccessListener(snapshots -> {
                double total = 0;
                int count = 0;
                for (DocumentSnapshot doc : snapshots.getDocuments()) {
                    Double r = doc.getDouble("rating");
                    if (r != null && r > 0) {
                        total += r;
                        count++;
                    }
                }
                if (count > 0) {
                    float newRating = (float) (total / count);
                    firestore.collection("users").document(userId).update("rating", newRating);
                }
            });
    }

    @Override
    public void addFollowUp(String questionId, String answerId, String message, Callback<FollowUp> callback) {
        if (currentUser == null) {
            callback.onFailure(new Exception("User not authenticated"));
            return;
        }

        FollowUp f = new FollowUp(currentUser.getId(), currentUser.getUsername(), message, System.currentTimeMillis());
        
        firestore.collection("questions").document(questionId).collection("answers").document(answerId)
            .get().addOnSuccessListener(doc -> {
                ResponseAnswer ans = doc.toObject(ResponseAnswer.class);
                if (ans != null) {
                    List<FollowUp> followUps = ans.getFollowUps();
                    if (followUps == null) followUps = new ArrayList<>();
                    followUps.add(f);
                    
                    firestore.collection("questions").document(questionId).collection("answers").document(answerId)
                        .update("followUps", followUps)
                        .addOnSuccessListener(aVoid -> callback.onSuccess(f))
                        .addOnFailureListener(callback::onFailure);
                } else {
                    callback.onFailure(new Exception("Answer not found"));
                }
            })
            .addOnFailureListener(callback::onFailure);
    }

    @Override
    public void getRecommendedVideos(List<String> interests, Callback<List<VideoTutorial>> callback) {
        // Query global static video tutorials from Firestore
        firestore.collection("videos").get()
            .addOnSuccessListener(queryDocumentSnapshots -> {
                List<VideoTutorial> allVideos = new ArrayList<>();
                for (DocumentSnapshot doc : queryDocumentSnapshots.getDocuments()) {
                    String id = doc.getId();
                    String title = doc.getString("title");
                    String subject = doc.getString("subject");
                    String url = doc.getString("url");
                    String duration = doc.getString("duration");
                    String author = doc.getString("author");
                    Long likes = doc.getLong("likes");
                    
                    if (title != null && url != null) {
                        allVideos.add(new VideoTutorial(
                            id, title, subject, url, duration, author, likes != null ? likes.intValue() : 0
                        ));
                    }
                }
                
                // Sort by interests first
                List<VideoTutorial> recommended = new ArrayList<>();
                if (interests != null && !interests.isEmpty()) {
                    for (VideoTutorial vid : allVideos) {
                        if (interests.contains(vid.getSubject())) {
                            recommended.add(vid);
                        }
                    }
                }
                
                for (VideoTutorial vid : allVideos) {
                    if (!recommended.contains(vid)) {
                        recommended.add(vid);
                    }
                }
                
                // Seed fallback videos if DB is empty
                if (recommended.isEmpty()) {
                    recommended.add(new VideoTutorial("vid_1", "Intro to Quantum Physics", "Physics", "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4", "10:53", "Dr. Helen Physics", 124));
                    recommended.add(new VideoTutorial("vid_2", "Binary Trees & Recursion", "Computer Science", "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4", "08:15", "CodeMaster Sam", 342));
                }
                callback.onSuccess(recommended);
            })
            .addOnFailureListener(e -> {
                // If query fails or offline, return default mock list
                List<VideoTutorial> list = new ArrayList<>();
                list.add(new VideoTutorial("vid_1", "Intro to Quantum Physics", "Physics", "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4", "10:53", "Dr. Helen Physics", 124));
                list.add(new VideoTutorial("vid_2", "Binary Trees & Recursion", "Computer Science", "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4", "08:15", "CodeMaster Sam", 342));
                callback.onSuccess(list);
            });
    }

    @Override
    public void addVideoTutorial(String title, String subject, String localVideoPath, String duration, Callback<VideoTutorial> callback) {
        if (currentUser == null) {
            callback.onFailure(new Exception("User not authenticated"));
            return;
        }

        uploadImage(localVideoPath, "videos")
            .addOnCompleteListener(uploadTask -> {
                String downloadUrl = (uploadTask.isSuccessful() && uploadTask.getResult() != null)
                    ? uploadTask.getResult() : localVideoPath;

                String id = firestore.collection("videos").document().getId();
                VideoTutorial vid = new VideoTutorial(
                    id, title, subject, downloadUrl, duration, currentUser.getUsername(), 0
                );
                
                firestore.collection("videos").document(id).set(vid)
                    .addOnSuccessListener(aVoid -> callback.onSuccess(vid))
                    .addOnFailureListener(callback::onFailure);
            });
    }

    @Override
    public void likeVideo(String videoId, boolean like, Callback<Integer> callback) {
        firestore.collection("videos").document(videoId).get()
            .addOnSuccessListener(doc -> {
                VideoTutorial vid = doc.toObject(VideoTutorial.class);
                if (vid != null) {
                    int likes = vid.getLikes();
                    int newLikes = like ? likes + 1 : Math.max(0, likes - 1);
                    firestore.collection("videos").document(videoId).update("likes", newLikes)
                        .addOnSuccessListener(aVoid -> callback.onSuccess(newLikes))
                        .addOnFailureListener(callback::onFailure);
                } else {
                    callback.onFailure(new Exception("Video not found"));
                }
            })
            .addOnFailureListener(callback::onFailure);
    }

    @Override
    public void addVideoComment(String videoId, String text, Callback<VideoComment> callback) {
        if (currentUser == null) { callback.onFailure(new Exception("User not authenticated")); return; }
        String id = firestore.collection("videos").document(videoId).collection("comments").document().getId();
        VideoComment vc = new VideoComment(id, videoId, currentUser.getId(), currentUser.getUsername(), text, System.currentTimeMillis());
        firestore.collection("videos").document(videoId).collection("comments").document(id).set(vc)
            .addOnSuccessListener(aVoid -> callback.onSuccess(vc))
            .addOnFailureListener(callback::onFailure);
    }

    @Override
    public void getVideoComments(String videoId, Callback<List<VideoComment>> callback) {
        firestore.collection("videos").document(videoId).collection("comments").orderBy("timestamp", Query.Direction.ASCENDING).get()
            .addOnSuccessListener(queryDocumentSnapshots -> {
                List<VideoComment> list = new ArrayList<>();
                for (DocumentSnapshot doc : queryDocumentSnapshots.getDocuments()) {
                    VideoComment vc = doc.toObject(VideoComment.class);
                    if (vc != null) {
                        vc.setId(doc.getId());
                        list.add(vc);
                    }
                }
                callback.onSuccess(list);
            })
            .addOnFailureListener(callback::onFailure);
    }

    @Override
    public void upvoteAnswer(String questionId, String answerId, Callback<Integer> callback) {
        if (currentUser == null) { callback.onFailure(new Exception("Not authenticated")); return; }
        firestore.collection("questions").document(questionId).collection("answers").document(answerId)
            .get().addOnSuccessListener(doc -> {
                ResponseAnswer ans = doc.toObject(ResponseAnswer.class);
                if (ans == null) { callback.onFailure(new Exception("Answer not found")); return; }
                List<String> upvotedBy = ans.getUpvotedBy();
                int newCount;
                if (upvotedBy.contains(currentUser.getId())) {
                    upvotedBy.remove(currentUser.getId());
                    newCount = Math.max(0, ans.getUpvotes() - 1);
                } else {
                    upvotedBy.add(currentUser.getId());
                    newCount = ans.getUpvotes() + 1;
                }
                int finalCount = newCount;
                Map<String, Object> u = new HashMap<>();
                u.put("upvotes", newCount);
                u.put("upvotedBy", upvotedBy);
                firestore.collection("questions").document(questionId).collection("answers").document(answerId)
                    .set(u, com.google.firebase.firestore.SetOptions.merge())
                    .addOnSuccessListener(v -> callback.onSuccess(finalCount))
                    .addOnFailureListener(callback::onFailure);
            }).addOnFailureListener(callback::onFailure);
    }

    @Override
    public void bookmarkQuestion(String questionId, boolean bookmark, Callback<Void> callback) {
        if (currentUser == null) { callback.onFailure(new Exception("Not authenticated")); return; }
        List<String> bookmarks = currentUser.getBookmarks();
        if (bookmark) {
            if (!bookmarks.contains(questionId)) bookmarks.add(questionId);
        } else {
            bookmarks.remove(questionId);
        }
        firestore.collection("users").document(currentUser.getId())
            .update("bookmarks", bookmarks)
            .addOnSuccessListener(v -> { currentUser.setBookmarks(bookmarks); callback.onSuccess(null); })
            .addOnFailureListener(callback::onFailure);
    }

    @Override
    public void getBookmarkedQuestions(Callback<List<HomeworkQuestion>> callback) {
        if (currentUser == null) { callback.onFailure(new Exception("Not authenticated")); return; }
        List<String> bookmarks = currentUser.getBookmarks();
        if (bookmarks.isEmpty()) { callback.onSuccess(new ArrayList<>()); return; }
        List<String> chunk = bookmarks.subList(0, Math.min(bookmarks.size(), 30));
        firestore.collection("questions").whereIn(com.google.firebase.firestore.FieldPath.documentId(), chunk).get()
            .addOnSuccessListener(snap -> {
                List<HomeworkQuestion> list = new ArrayList<>();
                for (DocumentSnapshot doc : snap.getDocuments()) {
                    HomeworkQuestion q = doc.toObject(HomeworkQuestion.class);
                    if (q != null) { q.setId(doc.getId()); list.add(q); }
                }
                callback.onSuccess(list);
            }).addOnFailureListener(callback::onFailure);
    }

    @Override
    public void updateStreak(Callback<Integer> callback) {
        if (currentUser == null) { callback.onSuccess(0); return; }
        long nowDay = System.currentTimeMillis() / (24 * 60 * 60 * 1000L);
        long lastDay = currentUser.getLastActiveDate() / (24 * 60 * 60 * 1000L);
        int streak = currentUser.getStudyStreak();
        if (nowDay == lastDay) { callback.onSuccess(streak); return; }
        else if (nowDay == lastDay + 1) streak += 1;
        else streak = 1;
        int finalStreak = streak;
        Map<String, Object> u = new HashMap<>();
        u.put("studyStreak", streak);
        u.put("lastActiveDate", System.currentTimeMillis());
        firestore.collection("users").document(currentUser.getId())
            .set(u, com.google.firebase.firestore.SetOptions.merge())
            .addOnSuccessListener(v -> { currentUser.setStudyStreak(finalStreak); callback.onSuccess(finalStreak); })
            .addOnFailureListener(e -> callback.onSuccess(finalStreak));
    }

    @Override
    public void addFriend(String currentUserId, String friendEmail, Callback<Boolean> callback) {
        if (currentUser == null) {
            callback.onFailure(new Exception("User not authenticated"));
            return;
        }
        firestore.collection("users").whereEqualTo("email", friendEmail).get()
            .addOnSuccessListener(queryDocumentSnapshots -> {
                if (queryDocumentSnapshots.isEmpty()) {
                    callback.onFailure(new Exception("User not found with email: " + friendEmail));
                    return;
                }
                DocumentSnapshot friendDoc = queryDocumentSnapshots.getDocuments().get(0);
                String friendId = friendDoc.getId();
                
                // Add friend to current user's friends list
                List<String> friends = currentUser.getFriends();
                if (!friends.contains(friendId)) {
                    friends.add(friendId);
                    firestore.collection("users").document(currentUserId).update("friends", friends);
                }
                
                // Add current user to friend's friends list
                User friendUser = friendDoc.toObject(User.class);
                if (friendUser != null) {
                    List<String> friendFriends = friendUser.getFriends();
                    if (!friendFriends.contains(currentUserId)) {
                        friendFriends.add(currentUserId);
                        firestore.collection("users").document(friendId).update("friends", friendFriends);
                    }
                }
                
                callback.onSuccess(true);
            })
            .addOnFailureListener(callback::onFailure);
    }

    @Override
    public void getFriends(String userId, Callback<List<User>> callback) {
        firestore.collection("users").document(userId).get()
            .addOnSuccessListener(documentSnapshot -> {
                User user = documentSnapshot.toObject(User.class);
                if (user != null && user.getFriends() != null && !user.getFriends().isEmpty()) {
                    firestore.collection("users").whereIn("id", user.getFriends()).get()
                        .addOnSuccessListener(queryDocumentSnapshots -> {
                            List<User> friends = new ArrayList<>();
                            for (DocumentSnapshot doc : queryDocumentSnapshots.getDocuments()) {
                                User f = doc.toObject(User.class);
                                if (f != null) {
                                    f.setId(doc.getId());
                                    friends.add(f);
                                }
                            }
                            callback.onSuccess(friends);
                        })
                        .addOnFailureListener(callback::onFailure);
                } else {
                    callback.onSuccess(new ArrayList<>());
                }
            })
            .addOnFailureListener(callback::onFailure);
    }

    @Override
    public void sendMessage(String chatId, ChatMessage msg, String localMediaPath, Callback<Void> callback) {
        if (localMediaPath != null && !localMediaPath.isEmpty()) {
            uploadImage(localMediaPath, "chat_media").addOnCompleteListener(uploadTask -> {
                if (uploadTask.isSuccessful() && uploadTask.getResult() != null) {
                    msg.setMediaUrl(uploadTask.getResult());
                } else {
                    msg.setMediaUrl(localMediaPath); // Fallback for mock/offline scenarios
                }
                saveChatMessage(chatId, msg, callback);
            });
        } else {
            saveChatMessage(chatId, msg, callback);
        }
    }

    private void saveChatMessage(String chatId, ChatMessage msg, Callback<Void> callback) {
        String id = firestore.collection("chats").document(chatId).collection("messages").document().getId();
        msg.setId(id);
        if (msg.getTimestamp() == 0) {
            msg.setTimestamp(System.currentTimeMillis());
        }
        firestore.collection("chats").document(chatId).collection("messages").document(id).set(msg)
            .addOnSuccessListener(aVoid -> callback.onSuccess(null))
            .addOnFailureListener(callback::onFailure);
    }

    @Override
    public void getMessages(String chatId, Callback<List<ChatMessage>> callback) {
        firestore.collection("chats").document(chatId).collection("messages")
            .orderBy("timestamp", Query.Direction.ASCENDING)
            .get()
            .addOnSuccessListener(queryDocumentSnapshots -> {
                List<ChatMessage> msgs = new ArrayList<>();
                for (DocumentSnapshot doc : queryDocumentSnapshots.getDocuments()) {
                    ChatMessage msg = doc.toObject(ChatMessage.class);
                    if (msg != null) {
                        msg.setId(doc.getId());
                        msgs.add(msg);
                    }
                }
                callback.onSuccess(msgs);
            })
            .addOnFailureListener(callback::onFailure);
    }

    @Override
    public void listenForMessages(String chatId, Callback<List<ChatMessage>> callback) {
        firestore.collection("chats").document(chatId).collection("messages")
            .orderBy("timestamp", Query.Direction.ASCENDING)
            .addSnapshotListener((queryDocumentSnapshots, e) -> {
                if (e != null) {
                    callback.onFailure(e);
                    return;
                }
                if (queryDocumentSnapshots != null) {
                    List<ChatMessage> msgs = new ArrayList<>();
                    for (DocumentSnapshot doc : queryDocumentSnapshots.getDocuments()) {
                        ChatMessage msg = doc.toObject(ChatMessage.class);
                        if (msg != null) {
                            msg.setId(doc.getId());
                            msgs.add(msg);
                        }
                    }
                    callback.onSuccess(msgs);
                }
            });
    }

    @Override
    public void editMessage(String chatId, String messageId, String newText, Callback<Void> callback) {
        firestore.collection("chats").document(chatId).collection("messages").document(messageId)
            .update("text", newText)
            .addOnSuccessListener(aVoid -> callback.onSuccess(null))
            .addOnFailureListener(callback::onFailure);
    }

    @Override
    public void deleteMessage(String chatId, String messageId, Callback<Void> callback) {
        firestore.collection("chats").document(chatId).collection("messages").document(messageId)
            .delete()
            .addOnSuccessListener(aVoid -> callback.onSuccess(null))
            .addOnFailureListener(callback::onFailure);
    }

    @Override
    public void getUserById(String userId, Callback<User> callback) {
        firestore.collection("users").document(userId).get()
            .addOnSuccessListener(documentSnapshot -> {
                if (documentSnapshot.exists()) {
                    User user = documentSnapshot.toObject(User.class);
                    if (user != null) {
                        user.setId(documentSnapshot.getId());
                    }
                    callback.onSuccess(user);
                } else {
                    callback.onFailure(new Exception("User not found"));
                }
            })
            .addOnFailureListener(callback::onFailure);
    }
}
