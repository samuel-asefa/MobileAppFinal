package com.example.studently.data;

import com.example.studently.FirebaseConfig;

public class RepositoryProvider {

    private static Repository instance;

    public static synchronized Repository getRepository() {
        if (instance == null) {
            if (FirebaseConfig.USE_FIREBASE) {
                instance = new FirebaseRepository();
            } else {
                instance = new MockRepository();
            }
        }
        return instance;
    }
}
