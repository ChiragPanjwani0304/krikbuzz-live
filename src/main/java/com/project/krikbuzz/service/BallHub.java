package com.project.krikbuzz.service;

import com.project.krikbuzz.model.Ball;
import java.util.*;
import java.util.concurrent.*;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.databind.ObjectMapper;

@Component
public class BallHub extends TextWebSocketHandler {

    private static class Client {
        final WebSocketSession session;
        final String matchId;
        long lastSeq;
        // one sender per client, so a slow phone never delays the others
        final ThreadPoolExecutor out = new ThreadPoolExecutor(1, 1, 0, TimeUnit.SECONDS,
                new ArrayBlockingQueue<>(10000), Thread.ofVirtual().factory());

        Client(WebSocketSession session, String matchId, long since) {
            this.session = session;
            this.matchId = matchId;
            this.lastSeq = since;
        }
    }

    private final MatchService matches;
    private final ObjectMapper json;
    private final Map<String, Client> clients = new HashMap<>();
    private final Deque<Ball> recent = new ArrayDeque<>();

    public BallHub(MatchService matches, ObjectMapper json) {
        this.matches = matches;
        this.json = json;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        var params = UriComponentsBuilder.fromUri(session.getUri()).build().getQueryParams();
        String matchId = Objects.requireNonNullElse(params.getFirst("matchId"), "demo");
        long since = Long.parseLong(Objects.requireNonNullElse(params.getFirst("since"), "0"));
        boolean demo = matchId.equals("demo");

        boolean needDatabase;
        synchronized (this) {
            needDatabase = !demo || recent.isEmpty() || since < recent.getFirst().seq() - 1;
        }
        List<Ball> older = needDatabase ? matches.balls(matchId, since) : List.of();

        // replay and registration happen together, so no ball slips in between
        synchronized (this) {
            Client client = new Client(session, matchId, since);
            older.forEach(ball -> send(client, ball));
            if (demo) recent.forEach(ball -> send(client, ball));
            clients.put(session.getId(), client);
        }
    }

    @EventListener
    public synchronized void onBall(Ball ball) {
        recent.addLast(ball);
        if (recent.size() > 600) recent.removeFirst();
        for (Client client : List.copyOf(clients.values())) {
            if (client.matchId.equals("demo")) send(client, ball);
        }
    }

    public synchronized void broadcast(String matchId, Object message) {
        String text = json.writeValueAsString(message);
        for (Client client : List.copyOf(clients.values())) {
            if (client.matchId.equals(matchId)) push(client, text);
        }
    }

    private void send(Client client, Ball ball) {
        if (ball.seq() <= client.lastSeq) return;
        client.lastSeq = ball.seq();
        push(client, json.writeValueAsString(ball));
    }

    private void push(Client client, String text) {
        try {
            client.out.execute(() -> {
                try {
                    client.session.sendMessage(new TextMessage(text));
                } catch (Exception e) {
                    close(client.session);
                }
            });
        } catch (RejectedExecutionException e) {
            Thread.ofVirtual().start(() -> close(client.session));
        }
    }

    private void close(WebSocketSession session) {
        try {
            session.close();
        } catch (Exception ignored) {
        }
    }

    @Override
    public synchronized void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        Client client = clients.remove(session.getId());
        if (client != null) client.out.shutdownNow();
    }
}