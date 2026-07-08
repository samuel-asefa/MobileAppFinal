package com.example.studently.model;

import java.util.ArrayList;
import java.util.List;

public class Models {

    public static class User {
        private String id;
        private String username;
        private String email;
        private String avatarUrl;
        private List<String> interests = new ArrayList<>();
        private List<String> friends = new ArrayList<>();
        private List<String> bookmarks = new ArrayList<>();
        private float rating = 5.0f;
        private int answersCount = 0;
        private int studyStreak = 0;
        private long lastActiveDate = 0;

        public User() {}

        public User(String id, String username, String email, List<String> interests) {
            this.id = id;
            this.username = username;
            this.email = email;
            this.interests = interests != null ? interests : new ArrayList<>();
            this.friends = new ArrayList<>();
            this.bookmarks = new ArrayList<>();
        }

        public String getId() { return id; }
        public void setId(String id) { this.id = id; }

        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }

        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }

        public String getAvatarUrl() { return avatarUrl; }
        public void setAvatarUrl(String avatarUrl) { this.avatarUrl = avatarUrl; }

        public List<String> getInterests() { return interests; }
        public void setInterests(List<String> interests) { this.interests = interests; }

        public List<String> getFriends() { return friends; }
        public void setFriends(List<String> friends) { this.friends = friends != null ? friends : new ArrayList<>(); }

        public List<String> getBookmarks() { return bookmarks != null ? bookmarks : new ArrayList<>(); }
        public void setBookmarks(List<String> bookmarks) { this.bookmarks = bookmarks != null ? bookmarks : new ArrayList<>(); }

        public float getRating() { return rating; }
        public void setRating(float rating) { this.rating = rating; }

        public int getAnswersCount() { return answersCount; }
        public void setAnswersCount(int answersCount) { this.answersCount = answersCount; }

        public int getStudyStreak() { return studyStreak; }
        public void setStudyStreak(int studyStreak) { this.studyStreak = studyStreak; }

        public long getLastActiveDate() { return lastActiveDate; }
        public void setLastActiveDate(long lastActiveDate) { this.lastActiveDate = lastActiveDate; }
    }

    public static class ChatMessage {
        private String id;
        private String senderId;
        private String text;
        private String mediaUrl;
        private String mediaType; // "image" or "video"
        private long timestamp;

        public ChatMessage() {}

        public ChatMessage(String id, String senderId, String text, String mediaUrl, String mediaType, long timestamp) {
            this.id = id;
            this.senderId = senderId;
            this.text = text;
            this.mediaUrl = mediaUrl;
            this.mediaType = mediaType;
            this.timestamp = timestamp;
        }

        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
        
        public String getSenderId() { return senderId; }
        public void setSenderId(String senderId) { this.senderId = senderId; }
        
        public String getText() { return text; }
        public void setText(String text) { this.text = text; }

        public String getMediaUrl() { return mediaUrl; }
        public void setMediaUrl(String mediaUrl) { this.mediaUrl = mediaUrl; }

        public String getMediaType() { return mediaType; }
        public void setMediaType(String mediaType) { this.mediaType = mediaType; }
        
        public long getTimestamp() { return timestamp; }
        public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
    }

    public static class ChatRoom {
        private String id;
        private List<String> participants;
        private long lastActivity;

        public ChatRoom() {}

        public ChatRoom(String id, List<String> participants, long lastActivity) {
            this.id = id;
            this.participants = participants != null ? participants : new ArrayList<>();
            this.lastActivity = lastActivity;
        }

        public String getId() { return id; }
        public void setId(String id) { this.id = id; }

        public List<String> getParticipants() { return participants; }
        public void setParticipants(List<String> participants) { this.participants = participants != null ? participants : new ArrayList<>(); }

        public long getLastActivity() { return lastActivity; }
        public void setLastActivity(long lastActivity) { this.lastActivity = lastActivity; }
    }

    public static class HomeworkQuestion {
        private String id;
        private String studentId;
        private String studentName;
        private String title;
        private String description;
        private String subject; // e.g. "Physics", "Computer Science", "Math", "Chemistry", "Literature"
        private String imageUrl; // Image showing the homework
        private long timestamp;
        private String status; // "OPEN", "RESOLVED"

        public HomeworkQuestion() {}

        public HomeworkQuestion(String id, String studentId, String studentName, String title, String description, String subject, String imageUrl, long timestamp) {
            this.id = id;
            this.studentId = studentId;
            this.studentName = studentName;
            this.title = title;
            this.description = description;
            this.subject = subject;
            this.imageUrl = imageUrl;
            this.timestamp = timestamp;
            this.status = "OPEN";
        }

        public String getId() { return id; }
        public void setId(String id) { this.id = id; }

        public String getStudentId() { return studentId; }
        public void setStudentId(String studentId) { this.studentId = studentId; }

        public String getStudentName() { return studentName; }
        public void setStudentName(String studentName) { this.studentName = studentName; }

        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }

        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }

        public String getSubject() { return subject; }
        public void setSubject(String subject) { this.subject = subject; }

        public String getImageUrl() { return imageUrl; }
        public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

        public long getTimestamp() { return timestamp; }
        public void setTimestamp(long timestamp) { this.timestamp = timestamp; }

        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
    }

    public static class ResponseAnswer {
        private String id;
        private String questionId;
        private String helperId;
        private String helperName;
        private String message;
        private String annotatedImageUrl; // Optional drawing annotation layer
        private long timestamp;
        private float rating = 0.0f; // 0.0 means unrated
        private String ratingComment;
        private List<FollowUp> followUps = new ArrayList<>();
        private int upvotes = 0;
        private List<String> upvotedBy = new ArrayList<>();

        public ResponseAnswer() {}

        public ResponseAnswer(String id, String questionId, String helperId, String helperName, String message, String annotatedImageUrl, long timestamp) {
            this.id = id;
            this.questionId = questionId;
            this.helperId = helperId;
            this.helperName = helperName;
            this.message = message;
            this.annotatedImageUrl = annotatedImageUrl;
            this.timestamp = timestamp;
            this.followUps = new ArrayList<>();
        }

        public String getId() { return id; }
        public void setId(String id) { this.id = id; }

        public String getQuestionId() { return questionId; }
        public void setQuestionId(String questionId) { this.questionId = questionId; }

        public String getHelperId() { return helperId; }
        public void setHelperId(String helperId) { this.helperId = helperId; }

        public String getHelperName() { return helperName; }
        public void setHelperName(String helperName) { this.helperName = helperName; }

        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }

        public String getAnnotatedImageUrl() { return annotatedImageUrl; }
        public void setAnnotatedImageUrl(String annotatedImageUrl) { this.annotatedImageUrl = annotatedImageUrl; }

        public long getTimestamp() { return timestamp; }
        public void setTimestamp(long timestamp) { this.timestamp = timestamp; }

        public float getRating() { return rating; }
        public void setRating(float rating) { this.rating = rating; }

        public String getRatingComment() { return ratingComment; }
        public void setRatingComment(String ratingComment) { this.ratingComment = ratingComment; }

        public List<FollowUp> getFollowUps() { return followUps; }
        public void setFollowUps(List<FollowUp> followUps) { this.followUps = followUps; }

        public int getUpvotes() { return upvotes; }
        public void setUpvotes(int upvotes) { this.upvotes = upvotes; }

        public List<String> getUpvotedBy() { return upvotedBy != null ? upvotedBy : new ArrayList<>(); }
        public void setUpvotedBy(List<String> upvotedBy) { this.upvotedBy = upvotedBy != null ? upvotedBy : new ArrayList<>(); }
    }

    public static class FollowUp {
        private String senderId;
        private String senderName;
        private String message;
        private long timestamp;

        public FollowUp() {}

        public FollowUp(String senderId, String senderName, String message, long timestamp) {
            this.senderId = senderId;
            this.senderName = senderName;
            this.message = message;
            this.timestamp = timestamp;
        }

        public String getSenderId() { return senderId; }
        public void setSenderId(String senderId) { this.senderId = senderId; }

        public String getSenderName() { return senderName; }
        public void setSenderName(String senderName) { this.senderName = senderName; }

        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }

        public long getTimestamp() { return timestamp; }
        public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
    }

    public static class VideoTutorial {
        private String id;
        private String title;
        private String subject;
        private String url;
        private String duration;
        private String author;
        private int likes;

        public VideoTutorial(String id, String title, String subject, String url, String duration, String author, int likes) {
            this.id = id;
            this.title = title;
            this.subject = subject;
            this.url = url;
            this.duration = duration;
            this.author = author;
            this.likes = likes;
        }

        public String getId() { return id; }
        public String getTitle() { return title; }
        public String getSubject() { return subject; }
        public String getUrl() { return url; }
        public String getDuration() { return duration; }
        public String getAuthor() { return author; }
        public int getLikes() { return likes; }
        public void setLikes(int likes) { this.likes = likes; }
    }

    public static class VideoComment {
        private String id;
        private String videoId;
        private String userId;
        private String username;
        private String text;
        private long timestamp;

        public VideoComment() {}

        public VideoComment(String id, String videoId, String userId, String username, String text, long timestamp) {
            this.id = id;
            this.videoId = videoId;
            this.userId = userId;
            this.username = username;
            this.text = text;
            this.timestamp = timestamp;
        }

        public String getId() { return id; }
        public void setId(String id) { this.id = id; }

        public String getVideoId() { return videoId; }
        public void setVideoId(String videoId) { this.videoId = videoId; }

        public String getUserId() { return userId; }
        public void setUserId(String userId) { this.userId = userId; }

        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }

        public String getText() { return text; }
        public void setText(String text) { this.text = text; }

        public long getTimestamp() { return timestamp; }
        public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
    }
}
