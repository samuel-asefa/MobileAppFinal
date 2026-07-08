package com.example.studently;

public class FirebaseConfig {
    /**
     * Set this to true to enable real Firebase Authentication, Firestore, and Storage.
     * Set to false to run the app in simulated/mock mode immediately.
     */
    public static final boolean USE_FIREBASE = true;

    /**
     * Firebase project metadata/help instructions if keys are not configured.
     */
    public static final String MOCK_INSTRUCTION = 
        "To connect your real Firebase project:\n" +
        "1. Create a Firebase Project on console.firebase.google.com\n" +
        "2. Add an Android app with package name 'com.example.studently'\n" +
        "3. Download the google-services.json file and replace it in the 'app' directory\n" +
        "4. Enable Firebase Auth (Email/Password), Firestore, and Storage in console\n" +
        "5. In FirebaseConfig.java, change USE_FIREBASE to true.";
}
