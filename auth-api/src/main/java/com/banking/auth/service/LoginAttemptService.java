package com.banking.auth.service;

import org.springframework.stereotype.Service;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

@Service
public class LoginAttemptService {

    private final int MAX_ATTEMPT = 5;
    private final long LOCK_TIME_DURATION = TimeUnit.MINUTES.toMillis(15); // 15 minutes
    private final ConcurrentHashMap<String, Integer> attemptsCache = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Long> lockTimeCache = new ConcurrentHashMap<>();

    public void loginSucceeded(String key) {
        attemptsCache.remove(key);
        lockTimeCache.remove(key);
    }

    public void loginFailed(String key) {
        int attempts = attemptsCache.getOrDefault(key, 0);
        attempts++;
        attemptsCache.put(key, attempts);
    }

    public boolean isBlocked(String key) {
        if (attemptsCache.getOrDefault(key, 0) >= MAX_ATTEMPT) {
            Long lockTime = lockTimeCache.get(key);
            if (lockTime == null) {
                lockTime = System.currentTimeMillis();
                lockTimeCache.put(key, lockTime);
            }
            // Check if lock time has expired
            if (System.currentTimeMillis() - lockTime > LOCK_TIME_DURATION) {
                // Unblock and reset attempts
                attemptsCache.remove(key);
                lockTimeCache.remove(key);
                return false;
            }
            return true; // Still blocked
        }
        return false; // Not blocked
    }
}