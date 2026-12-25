package com.project.krikbuzz.controller;

import com.project.krikbuzz.service.AskService;
import com.project.krikbuzz.service.AuthService;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class AskController {

    record Request(String question) {}

    private final AskService ask;
    private final AuthService auth;

    public AskController(AskService ask, AuthService auth) {
        this.ask = ask;
        this.auth = auth;
    }

    @PostMapping("/api/matches/{id}/ask")
    public Map<String, String> ask(@PathVariable String id, @RequestBody Request r,
                                   @RequestHeader(value = "Authorization", required = false) String header) {
        auth.requireUser(header);
        if (!id.equals("demo")) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Match not found");
        }
        if (r.question() == null || r.question().isBlank() || r.question().length() > 200) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ask a question up to 200 characters");
        }
        return Map.of("answer", ask.answer(id, r.question()));
    }
}