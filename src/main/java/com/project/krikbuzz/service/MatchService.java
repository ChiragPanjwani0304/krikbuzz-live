package com.project.krikbuzz.service;

import com.project.krikbuzz.model.Ball;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

@Service
public class MatchService {

    public record Match(String id, String title, String status, int innings,
                        int runs, int wickets, String overs, double runRate, long lastSeq) {}
    record Info(String id, String title, String status) {}
    record Score(int innings, int runs, int wickets, int legal, long lastSeq) {}

    private final JdbcClient jdbc;

    public MatchService(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<Ball> balls(String matchId, long since) {
        return jdbc.sql("""
                select 'ball' as type, seq, cycle, innings, over_no as over, ball_no as ball,
                       batter, bowler, runs, extra_type, extra_runs, wicket, commentary
                from balls where match_id = ? and seq > ? order by seq
                """).params(matchId, since).query(Ball.class).list();
    }

    public List<Match> matches() {
        return jdbc.sql("select id, title, status from matches").query(Info.class).list()
                .stream().map(this::withScore).toList();
    }

    private Match withScore(Info m) {
        Score s = jdbc.sql("""
                select innings, sum(runs + extra_runs) as runs,
                       count(*) filter (where wicket) as wickets,
                       count(*) filter (where extra_type is null) as legal,
                       max(seq) as last_seq
                from balls where match_id = ?
                group by cycle, innings order by max(seq) desc limit 1
                """).param(m.id()).query(Score.class).optional()
                .orElse(new Score(1, 0, 0, 0, 0));
        double rate = s.legal() == 0 ? 0 : Math.round(s.runs() * 600.0 / s.legal()) / 100.0;
        return new Match(m.id(), m.title(), m.status(), s.innings(), s.runs(), s.wickets(),
                s.legal() / 6 + "." + s.legal() % 6, rate, s.lastSeq());
    }
}