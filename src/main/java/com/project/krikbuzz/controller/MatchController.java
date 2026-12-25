package com.project.krikbuzz.controller;

import com.project.krikbuzz.service.AuthService;
import com.project.krikbuzz.service.MatchService;
import com.project.krikbuzz.service.Simulator;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/matches")
public class MatchController {

    private final MatchService matches;
    private final Simulator simulator;
    private final AuthService auth;

    public MatchController(MatchService matches, Simulator simulator, AuthService auth) {
        this.matches = matches;
        this.simulator = simulator;
        this.auth = auth;
    }

    @GetMapping
    public List<MatchService.Match> list() {
        return matches.matches();
    }

    @GetMapping("/{id}/balls")
    public Map<String, Object> balls(@PathVariable String id,
                                     @RequestParam(defaultValue = "0") long since) {
        return Map.of("balls", matches.balls(id, since));
    }

    @PostMapping("/{id}/simulate")
    public Map<String, String> simulate(@PathVariable String id,
                                        @RequestHeader(value = "Authorization", required = false) String header) {
        auth.requireAdmin(header);
        if (id.equals("demo")) simulator.nextBall();
        return Map.of("status", "ok");
    }
}