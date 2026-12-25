package com.project.krikbuzz.service;

import com.project.krikbuzz.model.Ball;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@EnableScheduling
public class Simulator {

    private final JdbcClient jdbc;
    private final ApplicationEventPublisher events;
    private final CommentaryService commentary;
    private final List<Ball> script = buildScript();

    public Simulator(JdbcClient jdbc, ApplicationEventPublisher events, CommentaryService commentary) {
        this.jdbc = jdbc;
        this.events = events;
        this.commentary = commentary;
    }

    @Scheduled(fixedRate = 2500)
    public synchronized void nextBall() {
        long last = jdbc.sql("select coalesce(max(seq), 0) from balls where match_id = 'demo'")
                .query(Long.class).single();
        Ball s = script.get((int) (last % script.size()));
        Ball b = new Ball("ball", last + 1, (int) (last / script.size()) + 1, s.innings(),
                s.over(), s.ball(), s.batter(), s.bowler(), s.runs(), s.extraType(),
                s.extraRuns(), s.wicket(), commentary.lineFor(s));

        jdbc.sql("""
                insert into balls (match_id, seq, cycle, innings, over_no, ball_no, batter,
                                   bowler, runs, extra_type, extra_runs, wicket, commentary)
                values ('demo', ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """).params(b.seq(), b.cycle(), b.innings(), b.over(), b.ball(), b.batter(),
                        b.bowler(), b.runs(), b.extraType(), b.extraRuns(), b.wicket(), b.commentary())
                .update();
        events.publishEvent(b);
        commentary.improve(b);

        if (b.seq() % 1000 == 0) {
            jdbc.sql("delete from balls where match_id = 'demo' and seq < ?")
                    .param(b.seq() - 5000).update();
        }
    }

    private static List<Ball> buildScript() {
        String[][] bat = {
                {"Arjun", "Kabir", "Rohan", "Vivaan", "Ishaan", "Aditya", "Neel", "Dev", "Yash", "Om", "Ravi"},
                {"Sam", "Liam", "Noah", "Ethan", "Lucas", "Mason", "Owen", "Jack", "Leo", "Max", "Ben"}
        };
        String[][] bowl = {
                {"Cole", "Finn", "Hugo", "Jude", "Kyle"},
                {"Zaid", "Manav", "Tarun", "Nikhil", "Sahil"}
        };
        Random random = new Random(7);
        List<Ball> balls = new ArrayList<>();
        int target = 0;
        for (int in = 0; in < 2; in++) {
            int total = 0, wickets = 0, legal = 0, striker = 0, other = 1, next = 2;
            while (legal < 30 && wickets < 10 && (in == 0 || total <= target)) {
                int r = random.nextInt(100);
                String extra = r < 4 ? "wide" : r < 6 ? "noball" : null;
                boolean wicket = r >= 6 && r < 12;
                int runs = r < 4 || wicket ? 0 : r < 45 ? 0 : r < 70 ? 1 : r < 80 ? 2 : r < 92 ? 4 : 6;
                if (extra != null && extra.equals("noball")) runs = 1;
                int extraRuns = extra == null ? 0 : 1;
                balls.add(new Ball("ball", 0, 0, in + 1, legal / 6 + 1, legal % 6 + 1,
                        bat[in][striker], bowl[in][legal / 6], runs, extra, extraRuns, wicket, null));
                total += runs + extraRuns;
                if (wicket) {
                    wickets++;
                    if (next < 11) striker = next++;
                } else if (runs % 2 == 1) {
                    int t = striker; striker = other; other = t;
                }
                if (extra == null && ++legal % 6 == 0) {
                    int t = striker; striker = other; other = t;
                }
            }
            target = total;
        }
        return balls;
    }
}