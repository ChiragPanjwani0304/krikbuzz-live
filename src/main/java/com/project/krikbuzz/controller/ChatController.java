package com.project.krikbuzz.controller;

import com.project.krikbuzz.service.AuthService;
import com.project.krikbuzz.service.ChatService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/matches/{id}/chat")
public class ChatController {

    record Request(String text) {}

    private final ChatService chat;
    private final AuthService auth;

    public ChatController(ChatService chat, AuthService auth) {
        this.chat = chat;
        this.auth = auth;
    }

    @GetMapping
    public List<ChatService.Message> recent(@PathVariable String id) {
        return chat.recent(id);
    }

    @PostMapping
    public ChatService.Message post(@PathVariable String id, @RequestBody Request r,
                                    @RequestHeader(value = "Authorization", required = false) String header) {
        long userId = auth.requireUser(header);
        if (!id.equals("demo")) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Match not found");
        }
        return chat.post(id, userId, r.text());
    }
}