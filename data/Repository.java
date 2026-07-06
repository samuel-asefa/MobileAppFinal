package com.example.studently.data;

import com.example.studently.model.Models.*;

import java.util.List;

public interface Repository {

    interface Callback<T> {
        void onSuccess(T result);
        void onFailure(Exception e);
    }

    // Auth
    void login(String email, String password, Callback<User> callback);
    void signUp(String username, String email, String password, List<String> interests, Callback<User> callback);
    User getCurrentUser();
    void logout();
    void updateUserInterests(List<String> interests, Callback<Void> callback);
    void updateUserAvatar(String avatarUrl, Callback<Void> callback);
    void getUserById(String userId, Callback<User> callback);

    // Questions
    void getQuestions(Callback<List<HomeworkQuestion>> callback);
    void getQuestionsBySubject(String subject, Callback<List<HomeworkQuestion>> callback);
    void addQuestion(String title, String description, String subject, String localImagePath, Callback<HomeworkQuestion> callback);
    void getQuestionById(String id, Callback<HomeworkQuestion> callback);
    void updateQuestionStatus(String questionId, String status, Callback<Void> callback);
    void getUserQuestions(String userId, Callback<List<HomeworkQuestion>> callback);

    // Answers
    void getAnswersForQuestion(String questionId, Callback<List<ResponseAnswer>> callback);
    void addAnswer(String questionId, String message, String annotatedImagePath, Callback<ResponseAnswer> callback);
    void rateAnswer(String questionId, String answerId, float rating, String comment, Callback<Void> callback);
    void addFollowUp(String questionId, String answerId, String message, Callback<FollowUp> callback);
    void upvoteAnswer(String questionId, String answerId, Callback<Integer> callback);

    // Videos
    void getRecommendedVideos(List<String> interests, Callback<List<VideoTutorial>> callback);
    void addVideoTutorial(String title, String subject, String localVideoPath, String duration, Callback<VideoTutorial> callback);
    void likeVideo(String videoId, boolean like, Callback<Integer> callback);
    void addVideoComment(String videoId, String text, Callback<VideoComment> callback);
    void getVideoComments(String videoId, Callback<List<VideoComment>> callback);

    // Bookmarks
    void bookmarkQuestion(String questionId, boolean bookmark, Callback<Void> callback);
    void getBookmarkedQuestions(Callback<List<HomeworkQuestion>> callback);

    // Streak
    void updateStreak(Callback<Integer> callback);

    // Friends and Chat
    void addFriend(String currentUserId, String friendEmail, Callback<Boolean> callback);
    void getFriends(String userId, Callback<List<User>> callback);
    void sendMessage(String chatId, ChatMessage msg, String localMediaPath, Callback<Void> callback);
    void getMessages(String chatId, Callback<List<ChatMessage>> callback);
    void listenForMessages(String chatId, Callback<List<ChatMessage>> callback);
    void editMessage(String chatId, String messageId, String newText, Callback<Void> callback);
    void deleteMessage(String chatId, String messageId, Callback<Void> callback);
}
