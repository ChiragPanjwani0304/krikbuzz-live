package com.project.krikbuzz.service;

import com.project.krikbuzz.model.Ball;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.*;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

@Service
public class CommentaryService {

    private final LlmService llm;
    private final JdbcClient jdbc;
    private final Map<String, String> cache = new ConcurrentHashMap<>();
    private final Set<String> pending = ConcurrentHashMap.newKeySet();
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private volatile long pausedUntil;

    public CommentaryService(LlmService llm, JdbcClient jdbc) {
        this.llm = llm;
        this.jdbc = jdbc;
    }

    public String lineFor(Ball b) {
        String cached = cache.get(key(b));
        return cached != null ? cached : b.bowler() + " to " + b.batter() + ", " + outcome(b) + ".";
    }

    // runs in the background, so the live feed never waits for the AI
    public void improve(Ball b) {
        String key = key(b);
        if (cache.containsKey(key) || System.currentTimeMillis() < pausedUntil || !pending.add(key)) return;
        worker.execute(() -> {
            llm.ask("""
                    Write one lively cricket commentary line under 20 words.
                    Use only the facts given. No scores, no numerals, no invented events.
                    """, "Bowler: " + b.bowler() + ". Batter: " + b.batter() + ". Result: " + outcome(b))
                    .filter(line -> line.length() <= 160 && !line.matches("(?s).*\\d.*"))
                    .ifPresentOrElse(line -> {
                        cache.put(key, line);
                        jdbc.sql("update balls set commentary = ? where match_id = 'demo' and seq = ?")
                                .params(line, b.seq()).update();
                    }, () -> pausedUntil = System.currentTimeMillis() + 120_000);
            pending.remove(key);
        });
    }

    private String key(Ball b) {
        return b.bowler() + "|" + b.batter() + "|" + outcome(b);
    }

    private String outcome(Ball b) {
        if (b.wicket()) return "OUT";
        if ("wide".equals(b.extraType())) return "wide ball";
        if ("noball".equals(b.extraType())) return "no ball";
        return switch (b.runs()) {
            case 0 -> "dot ball";
            case 1 -> "a single";
            case 2 -> "two runs";
            case 4 -> "FOUR";
            case 6 -> "SIX";
            default -> "runs taken";
        };
    }
}