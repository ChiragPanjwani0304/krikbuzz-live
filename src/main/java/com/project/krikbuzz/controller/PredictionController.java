package com.project.krikbuzz.controller;

import com.project.krikbuzz.service.AuthService;
import com.project.krikbuzz.service.PredictionService;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/matches/{id}")
public class PredictionController {

    record Request(int innings, int over, String bucket) {}

    private final PredictionService predictions;
    private final AuthService auth;

    public PredictionController(PredictionService predictions, AuthService auth) {
        this.predictions = predictions;
        this.auth = auth;
    }

    @PostMapping("/predictions")
    public Map<String, String> predict(@PathVariable String id, @RequestBody Request r,
                                       @RequestHeader(value = "Authorization", required = false) String header) {
        long userId = auth.requireUser(header);
        checkMatch(id);
        predictions.predict(userId, r.innings(), r.over(), r.bucket());
        return Map.of("status", "ok");
    }

    @GetMapping("/leaderboard")
    public List<PredictionService.Leader> leaderboard(@PathVariable String id) {
        checkMatch(id);
        return predictions.leaderboard();
    }

    private void checkMatch(String id) {
        if (!id.equals("demo")) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Match not found");
        }
    }
}