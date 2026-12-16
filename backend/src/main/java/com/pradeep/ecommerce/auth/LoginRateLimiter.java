package com.pradeep.ecommerce.auth;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

import com.pradeep.ecommerce.exception.LoginRateLimitException;
import org.springframework.stereotype.Component;

@Component
public class LoginRateLimiter {

    private static final int MAX_ATTEMPTS = 10;
    private static final long WINDOW_MILLIS = 60_000L;
    private static final int MAX_TRACKED_CLIENTS = 10_000;

    private final Map<String, AttemptWindow> attemptsByClient = new LinkedHashMap<>();

    public synchronized void checkAllowed(String clientAddress) {
        long now = System.currentTimeMillis();
        String key = clientAddress == null || clientAddress.trim().isEmpty()
                ? "unknown" : clientAddress;
        AttemptWindow window = attemptsByClient.get(key);

        if (window == null || now - window.startedAt >= WINDOW_MILLIS) {
            if (window == null) {
                makeRoom(now);
            }
            attemptsByClient.put(key, new AttemptWindow(now, 1));
            return;
        }

        if (window.attempts >= MAX_ATTEMPTS) {
            throw new LoginRateLimitException();
        }
        window.attempts++;
    }

    private void makeRoom(long now) {
        if (attemptsByClient.size() < MAX_TRACKED_CLIENTS) {
            return;
        }

        Iterator<Map.Entry<String, AttemptWindow>> iterator = attemptsByClient.entrySet().iterator();
        while (iterator.hasNext()) {
            if (now - iterator.next().getValue().startedAt >= WINDOW_MILLIS) {
                iterator.remove();
            }
        }
        if (attemptsByClient.size() >= MAX_TRACKED_CLIENTS) {
            attemptsByClient.remove(attemptsByClient.keySet().iterator().next());
        }
    }

    private static final class AttemptWindow {

        private final long startedAt;
        private int attempts;

        private AttemptWindow(long startedAt, int attempts) {
            this.startedAt = startedAt;
            this.attempts = attempts;
        }
    }
}
