package com.example.studently.data;

import android.os.Handler;
import android.os.Looper;

import com.example.studently.model.Models.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class MockRepository implements Repository {

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    
    // In-memory tables
    private static User currentUser;
    private static final List<HomeworkQuestion> questions = new ArrayList<>();
    private static final Map<String, List<ResponseAnswer>> answers = new HashMap<>();
    private static final List<VideoTutorial> videoDatabase = new ArrayList<>();
    private static final List<User> allUsers = new ArrayList<>();
    private static final Map<String, List<ChatMessage>> chatMessages = new HashMap<>();

    static {
        // Create default user
        List<String> interests = new ArrayList<>(Arrays.asList("Physics", "Computer Science"));
        currentUser = new User("user_default", "Alex_Study", "alex@studently.edu", interests);
        currentUser.setAvatarUrl("avatar_1");
        allUsers.add(currentUser);
        allUsers.add(new User("user_bob", "Bob_Smith", "bob@studently.edu", new ArrayList<>()));
        allUsers.add(new User("user_mary", "Mary_Jane", "mary@studently.edu", new ArrayList<>()));
        allUsers.add(new User("user_kate", "Kate_Lee", "kate@studently.edu", new ArrayList<>()));

        // Welcome video — always first in the feed
        videoDatabase.add(new VideoTutorial(
            "vid_0", "Welcome to Studently 👋", "Studently",
            "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4",
            "02:30", "Studently Team", 512
        ));

        // Seed Video database
        videoDatabase.add(new VideoTutorial(
            "vid_1", "Intro to Quantum Physics", "Physics",
            "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4",
            "10:53", "Dr. Helen Physics", 124
        ));
        videoDatabase.add(new VideoTutorial(
            "vid_2", "Binary Trees & Recursion", "Computer Science",
            "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4",
            "08:15", "CodeMaster Sam", 342
        ));
        videoDatabase.add(new VideoTutorial(
            "vid_3", "Calculus: Derivatives Simplified", "Math",
            "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/SubaruOutback.mp4",
            "15:20", "Professor Math", 58
        ));
        videoDatabase.add(new VideoTutorial(
            "vid_4", "Organic Chemistry Basics", "Chemistry",
            "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
            "12:45", "ChemWizard Sarah", 190
        ));
        videoDatabase.add(new VideoTutorial(
            "vid_5", "Newton's Laws of Motion", "Physics",
            "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerEscapes.mp4",
            "09:10", "PhysicsGuru", 87
        ));
        videoDatabase.add(new VideoTutorial(
            "vid_6", "Introduction to Algorithms", "Computer Science",
            "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerFun.mp4",
            "11:30", "AlgoExpert", 231
        ));

        // Seed Homework Questions
        HomeworkQuestion q1 = new HomeworkQuestion(
            "q_1", "user_bob", "Bob_Smith",
            "Newton's Second Law Friction Problem",
            "I am stuck on this incline plane friction problem. I need to calculate the acceleration down the plane. High school level physics, coefficient is 0.2.",
            "Physics",
            "mock_physics_homework",
            System.currentTimeMillis() - 3600000 * 4
        );
        
        HomeworkQuestion q2 = new HomeworkQuestion(
            "q_2", "user_mary", "Mary_Jane",
            "Recursive Fibonacci Time Complexity",
            "Why is the time complexity of the standard recursive Fibonacci O(2^n)? Can anyone draw out the recursion tree for fib(4) to make it visually clear?",
            "Computer Science",
            "mock_cs_homework",
            System.currentTimeMillis() - 3600000 * 2
        );

        HomeworkQuestion q3 = new HomeworkQuestion(
            "q_3", "user_kate", "Kate_Lee",
            "Solve the integral of sec(x) dx",
            "How do we integrate sec(x)? My teacher gave me a hint about multiplying by (sec x + tan x), but I got lost in the substitution. Help please!",
            "Math",
            "mock_math_homework",
            System.currentTimeMillis() - 1800000
        );

        questions.add(q1);
        questions.add(q2);
        questions.add(q3);

        // Seed Answers for Bob's friction problem
        ResponseAnswer ans1 = new ResponseAnswer(
            "ans_1", "q_1", "user_tutor_phys", "PhysicsGuru",
            "Here is the complete free-body diagram. You need to resolve gravity into components: force down the plane is m*g*sin(theta) and normal force is m*g*cos(theta). Friction is mu * Fn. So net force = m*g*sin(theta) - mu*m*g*cos(theta). Cancel the mass, and you get acceleration = g(sin(theta) - mu*cos(theta)). Check out my drawn diagram below!",
            "mock_annotated_physics",
            System.currentTimeMillis() - 3600000 * 3
        );
        ans1.setRating(5.0f);
        ans1.setRatingComment("Wow, this diagram made it instantly click! Thank you!");
        ans1.getFollowUps().add(new FollowUp("user_bob", "Bob_Smith", "What happens if the angle is larger?", System.currentTimeMillis() - 3600000 * 2));
        ans1.getFollowUps().add(new FollowUp("user_tutor_phys", "PhysicsGuru", "If the angle is larger, sin(theta) increases and cos(theta) decreases, so acceleration increases!", System.currentTimeMillis() - 3600000 * 2 + 1000));

        answers.put("q_1", new ArrayList<>(Arrays.asList(ans1)));

        // Seed Answers for Mary's CS problem
        ResponseAnswer ans2 = new ResponseAnswer(
            "ans_2", "q_2", "user_coder", "ByteSized",
            "Standard recursive fibonacci makes two recursive calls (fib(n-1) and fib(n-2)) for each call. This splits the execution path into two. The depth is n, so the tree has height n. Because each node spawns two children, the number of nodes at the bottom is 2^n. I've sketched the call tree for fib(4).",
            "mock_annotated_cs",
            System.currentTimeMillis() - 3600000
        );
        answers.put("q_2", new ArrayList<>(Arrays.asList(ans2)));
        answers.put("q_3", new ArrayList<>()); // No answers yet
    }

    private void runOnMainWithDelay(Runnable runnable) {
        // Simulate minor database delay
        mainHandler.postDelayed(runnable, 400);
    }

    @Override
    public void login(String email, String password, Callback<User> callback) {
        runOnMainWithDelay(() -> {
            if (email == null || email.trim().isEmpty() || password == null || password.isEmpty()) {
                callback.onFailure(new Exception("Invalid credentials"));
                return;
            }
            String username = email.contains("@") ? email.split("@")[0] : email;
            currentUser = new User("user_" + UUID.randomUUID().toString().substring(0, 6), username, email, 
                new ArrayList<>(Arrays.asList("Physics", "Math", "Computer Science")));
            currentUser.setAvatarUrl("avatar_1");
            callback.onSuccess(currentUser);
        });
    }

    @Override
    public void signUp(String username, String email, String password, List<String> interests, Callback<User> callback) {
        runOnMainWithDelay(() -> {
            currentUser = new User("user_" + UUID.randomUUID().toString().substring(0, 6), username, email, interests);
            currentUser.setAvatarUrl("avatar_1");
            callback.onSuccess(currentUser);
        });
    }

    @Override
    public User getCurrentUser() {
        return currentUser;
    }

    @Override
    public void logout() {
        currentUser = null;
    }

    @Override
    public void updateUserInterests(List<String> interests, Callback<Void> callback) {
        runOnMainWithDelay(() -> {
            if (currentUser != null) {
                currentUser.setInterests(interests);
            }
            callback.onSuccess(null);
        });
    }

    @Override
    public void updateUserAvatar(String avatarUrl, Callback<Void> callback) {
        runOnMainWithDelay(() -> {
            if (currentUser != null) {
                currentUser.setAvatarUrl(avatarUrl);
            }
            callback.onSuccess(null);
        });
    }

    @Override
    public void getQuestions(Callback<List<HomeworkQuestion>> callback) {
        runOnMainWithDelay(() -> callback.onSuccess(new ArrayList<>(questions)));
    }

    @Override
    public void getQuestionsBySubject(String subject, Callback<List<HomeworkQuestion>> callback) {
        runOnMainWithDelay(() -> {
            List<HomeworkQuestion> filtered = new ArrayList<>();
            for (HomeworkQuestion q : questions) {
                if (q.getSubject().equalsIgnoreCase(subject)) {
                    filtered.add(q);
                }
            }
            callback.onSuccess(filtered);
        });
    }

    @Override
    public void getUserQuestions(String userId, Callback<List<HomeworkQuestion>> callback) {
        runOnMainWithDelay(() -> {
            List<HomeworkQuestion> filtered = new ArrayList<>();
            for (HomeworkQuestion q : questions) {
                if (userId != null && userId.equals(q.getStudentId())) {
                    filtered.add(q);
                }
            }
            callback.onSuccess(filtered);
        });
    }

    @Override
    public void addQuestion(String title, String description, String subject, String localImagePath, Callback<HomeworkQuestion> callback) {
        runOnMainWithDelay(() -> {
            String qId = "q_" + UUID.randomUUID().toString();
            HomeworkQuestion q = new HomeworkQuestion(
                qId,
                currentUser.getId(),
                currentUser.getUsername(),
                title,
                description,
                subject,
                localImagePath,
                System.currentTimeMillis()
            );
            questions.add(0, q); // Add to top
            answers.put(qId, new ArrayList<>());
            callback.onSuccess(q);
        });
    }

    @Override
    public void getQuestionById(String id, Callback<HomeworkQuestion> callback) {
        runOnMainWithDelay(() -> {
            for (HomeworkQuestion q : questions) {
                if (q.getId().equals(id)) {
                    callback.onSuccess(q);
                    return;
                }
            }
            callback.onFailure(new Exception("Question not found"));
        });
    }

    @Override
    public void updateQuestionStatus(String questionId, String status, Callback<Void> callback) {
        runOnMainWithDelay(() -> {
            for (HomeworkQuestion q : questions) {
                if (q.getId().equals(questionId)) {
                    q.setStatus(status);
                    callback.onSuccess(null);
                    return;
                }
            }
            callback.onFailure(new Exception("Question not found"));
        });
    }

    @Override
    public void getAnswersForQuestion(String questionId, Callback<List<ResponseAnswer>> callback) {
        runOnMainWithDelay(() -> {
            List<ResponseAnswer> ansList = answers.get(questionId);
            if (ansList == null) {
                ansList = new ArrayList<>();
            }
            callback.onSuccess(new ArrayList<>(ansList));
        });
    }

    @Override
    public void addAnswer(String questionId, String message, String annotatedImagePath, Callback<ResponseAnswer> callback) {
        runOnMainWithDelay(() -> {
            String ansId = "ans_" + UUID.randomUUID().toString();
            ResponseAnswer ans = new ResponseAnswer(
                ansId,
                questionId,
                currentUser.getId(),
                currentUser.getUsername(),
                message,
                annotatedImagePath,
                System.currentTimeMillis()
            );
            List<ResponseAnswer> list = answers.get(questionId);
            if (list == null) {
                list = new ArrayList<>();
                answers.put(questionId, list);
            }
            list.add(ans);
            callback.onSuccess(ans);
        });
    }

    @Override
    public void rateAnswer(String questionId, String answerId, float rating, String comment, Callback<Void> callback) {
        runOnMainWithDelay(() -> {
            List<ResponseAnswer> list = answers.get(questionId);
            if (list != null) {
                for (ResponseAnswer ans : list) {
                    if (ans.getId().equals(answerId)) {
                        ans.setRating(rating);
                        ans.setRatingComment(comment);
                        callback.onSuccess(null);
                        return;
                    }
                }
            }
            callback.onFailure(new Exception("Answer not found"));
        });
    }

    @Override
    public void addFollowUp(String questionId, String answerId, String message, Callback<FollowUp> callback) {
        runOnMainWithDelay(() -> {
            List<ResponseAnswer> list = answers.get(questionId);
            if (list != null) {
                for (ResponseAnswer ans : list) {
                    if (ans.getId().equals(answerId)) {
                        FollowUp f = new FollowUp(currentUser.getId(), currentUser.getUsername(), message, System.currentTimeMillis());
                        ans.getFollowUps().add(f);
                        callback.onSuccess(f);
                        return;
                    }
                }
            }
            callback.onFailure(new Exception("Answer not found"));
        });
    }

    @Override
    public void getRecommendedVideos(List<String> interests, Callback<List<VideoTutorial>> callback) {
        runOnMainWithDelay(() -> {
            if (interests == null || interests.isEmpty()) {
                callback.onSuccess(new ArrayList<>(videoDatabase));
                return;
            }
            List<VideoTutorial> recommended = new ArrayList<>();
            // Prioritize matching interests
            for (VideoTutorial vid : videoDatabase) {
                if (interests.contains(vid.getSubject())) {
                    recommended.add(vid);
                }
            }
            // Add remaining videos to fill up recommendations
            for (VideoTutorial vid : videoDatabase) {
                if (!recommended.contains(vid)) {
                    recommended.add(vid);
                }
            }
            callback.onSuccess(recommended);
        });
    }

    @Override
    public void addVideoTutorial(String title, String subject, String localVideoPath, String duration, Callback<VideoTutorial> callback) {
        runOnMainWithDelay(() -> {
            String vidId = "vid_" + UUID.randomUUID().toString();
            VideoTutorial vid = new VideoTutorial(
                vidId, title, subject, localVideoPath, duration, currentUser != null ? currentUser.getUsername() : "Anonymous", 0
            );
            videoDatabase.add(1, vid); // add after welcome video
            callback.onSuccess(vid);
        });
    }

    @Override
    public void likeVideo(String videoId, boolean like, Callback<Integer> callback) {
        runOnMainWithDelay(() -> {
            for (VideoTutorial vid : videoDatabase) {
                if (vid.getId().equals(videoId)) {
                    int likes = vid.getLikes();
                    int newLikes = like ? likes + 1 : Math.max(0, likes - 1);
                    vid.setLikes(newLikes);
                    callback.onSuccess(newLikes);
                    return;
                }
            }
            callback.onFailure(new Exception("Video not found"));
        });
    }

    private static final Map<String, List<VideoComment>> mockVideoComments = new HashMap<>();

    @Override
    public void addVideoComment(String videoId, String text, Callback<VideoComment> callback) {
        runOnMainWithDelay(() -> {
            if (currentUser == null) { callback.onFailure(new Exception("Not authenticated")); return; }
            String id = "vc_" + UUID.randomUUID().toString();
            VideoComment vc = new VideoComment(id, videoId, currentUser.getId(), currentUser.getUsername(), text, System.currentTimeMillis());
            
            List<VideoComment> list = mockVideoComments.get(videoId);
            if (list == null) {
                list = new ArrayList<>();
                mockVideoComments.put(videoId, list);
            }
            list.add(vc);
            callback.onSuccess(vc);
        });
    }

    @Override
    public void getVideoComments(String videoId, Callback<List<VideoComment>> callback) {
        runOnMainWithDelay(() -> {
            List<VideoComment> list = mockVideoComments.get(videoId);
            if (list == null) list = new ArrayList<>();
            callback.onSuccess(new ArrayList<>(list));
        });
    }

    @Override
    public void addFriend(String currentUserId, String friendEmail, Callback<Boolean> callback) {
        runOnMainWithDelay(() -> {
            User friend = null;
            for (User u : allUsers) {
                if (u.getEmail().equalsIgnoreCase(friendEmail)) {
                    friend = u;
                    break;
                }
            }
            if (friend != null) {
                if (!currentUser.getFriends().contains(friend.getId())) {
                    currentUser.getFriends().add(friend.getId());
                }
                if (!friend.getFriends().contains(currentUser.getId())) {
                    friend.getFriends().add(currentUser.getId());
                }
                callback.onSuccess(true);
            } else {
                callback.onFailure(new Exception("User not found with email: " + friendEmail));
            }
        });
    }

    @Override
    public void getFriends(String userId, Callback<List<User>> callback) {
        runOnMainWithDelay(() -> {
            List<User> friends = new ArrayList<>();
            User target = null;
            for (User u : allUsers) {
                if (u.getId().equals(userId)) {
                    target = u;
                    break;
                }
            }
            if (target != null) {
                for (String fId : target.getFriends()) {
                    for (User u : allUsers) {
                        if (u.getId().equals(fId)) {
                            friends.add(u);
                            break;
                        }
                    }
                }
            }
            callback.onSuccess(friends);
        });
    }

    @Override
    public void sendMessage(String chatId, ChatMessage msg, String localMediaPath, Callback<Void> callback) {
        runOnMainWithDelay(() -> {
            List<ChatMessage> msgs = chatMessages.get(chatId);
            if (msgs == null) {
                msgs = new ArrayList<>();
                chatMessages.put(chatId, msgs);
            }
            msg.setId(UUID.randomUUID().toString());
            msg.setTimestamp(System.currentTimeMillis());
            if (localMediaPath != null && !localMediaPath.isEmpty()) {
                msg.setMediaUrl(localMediaPath); // mock storage simply uses local path
            }
            msgs.add(msg);
            callback.onSuccess(null);
        });
    }

    @Override
    public void getMessages(String chatId, Callback<List<ChatMessage>> callback) {
        runOnMainWithDelay(() -> {
            List<ChatMessage> msgs = chatMessages.get(chatId);
            if (msgs == null) {
                msgs = new ArrayList<>();
            }
            callback.onSuccess(new ArrayList<>(msgs));
        });
    }

    @Override
    public void listenForMessages(String chatId, Callback<List<ChatMessage>> callback) {
        // For mock, just return getMessages immediately. No real-time updates unless poled.
        getMessages(chatId, callback);
    }

    @Override
    public void editMessage(String chatId, String messageId, String newText, Callback<Void> callback) {
        runOnMainWithDelay(() -> {
            List<ChatMessage> msgs = chatMessages.get(chatId);
            if (msgs != null) {
                for (ChatMessage msg : msgs) {
                    if (msg.getId().equals(messageId)) {
                        msg.setText(newText);
                        callback.onSuccess(null);
                        return;
                    }
                }
            }
            callback.onFailure(new Exception("Message not found"));
        });
    }

    @Override
    public void deleteMessage(String chatId, String messageId, Callback<Void> callback) {
        runOnMainWithDelay(() -> {
            List<ChatMessage> msgs = chatMessages.get(chatId);
            if (msgs != null) {
                for (int i = 0; i < msgs.size(); i++) {
                    if (msgs.get(i).getId().equals(messageId)) {
                        msgs.remove(i);
                        callback.onSuccess(null);
                        return;
                    }
                }
            }
            callback.onFailure(new Exception("Message not found"));
        });
    }

    @Override
    public void upvoteAnswer(String questionId, String answerId, Callback<Integer> callback) {
        runOnMainWithDelay(() -> {
            List<ResponseAnswer> list = answers.get(questionId);
            if (list != null) {
                for (ResponseAnswer ans : list) {
                    if (ans.getId().equals(answerId)) {
                        List<String> upvotedBy = ans.getUpvotedBy();
                        String uid = currentUser != null ? currentUser.getId() : "";
                        if (upvotedBy.contains(uid)) {
                            upvotedBy.remove(uid);
                            ans.setUpvotes(Math.max(0, ans.getUpvotes() - 1));
                        } else {
                            upvotedBy.add(uid);
                            ans.setUpvotes(ans.getUpvotes() + 1);
                        }
                        callback.onSuccess(ans.getUpvotes());
                        return;
                    }
                }
            }
            callback.onSuccess(0);
        });
    }

    @Override
    public void bookmarkQuestion(String questionId, boolean bookmark, Callback<Void> callback) {
        runOnMainWithDelay(() -> {
            if (currentUser == null) { callback.onFailure(new Exception("Not authenticated")); return; }
            List<String> bookmarks = currentUser.getBookmarks();
            if (bookmark) {
                if (!bookmarks.contains(questionId)) bookmarks.add(questionId);
            } else {
                bookmarks.remove(questionId);
            }
            currentUser.setBookmarks(bookmarks);
            callback.onSuccess(null);
        });
    }

    @Override
    public void getBookmarkedQuestions(Callback<List<HomeworkQuestion>> callback) {
        runOnMainWithDelay(() -> {
            if (currentUser == null) { callback.onSuccess(new ArrayList<>()); return; }
            List<String> bookmarks = currentUser.getBookmarks();
            List<HomeworkQuestion> result = new ArrayList<>();
            for (HomeworkQuestion q : questions) {
                if (bookmarks.contains(q.getId())) result.add(q);
            }
            callback.onSuccess(result);
        });
    }

    @Override
    public void updateStreak(Callback<Integer> callback) {
        runOnMainWithDelay(() -> {
            if (currentUser == null) { callback.onSuccess(0); return; }
            long nowDay = System.currentTimeMillis() / (24 * 60 * 60 * 1000L);
            long lastDay = currentUser.getLastActiveDate() / (24 * 60 * 60 * 1000L);
            int streak = currentUser.getStudyStreak();
            if (nowDay == lastDay) { callback.onSuccess(streak); return; }
            streak = (nowDay == lastDay + 1) ? streak + 1 : 1;
            currentUser.setStudyStreak(streak);
            currentUser.setLastActiveDate(System.currentTimeMillis());
            callback.onSuccess(streak);
        });
    }

    @Override
    public void getUserById(String userId, Callback<User> callback) {
        runOnMainWithDelay(() -> {
            // Search through known users in mock data
            for (User u : allUsers) {
                if (u.getId().equals(userId)) {
                    callback.onSuccess(u);
                    return;
                }
            }
            // Fallback: return a placeholder if not found
            User placeholder = new User(userId, "Student", "", new java.util.ArrayList<>());
            callback.onSuccess(placeholder);
        });
    }
}
