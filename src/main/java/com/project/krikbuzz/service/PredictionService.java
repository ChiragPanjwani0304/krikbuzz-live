package com.project.krikbuzz.service;

import com.project.krikbuzz.model.Ball;
import java.util.List;
import org.springframework.context.event.EventListener;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PredictionService {

    public record Leader(long userId, String name, long points) {}
    record Position(int cycle, int innings, int overNo) {}
    record Over(int cycle, int innings, int overNo, int runs) {}

    private static final List<String> BUCKETS = List.of("0-5", "6-10", "11+");

    private final JdbcClient jdbc;
    private final Simulator simulator;

    public PredictionService(JdbcClient jdbc, Simulator simulator) {
        this.jdbc = jdbc;
        this.simulator = simulator;
    }

    static int points(String guess, int runs) {
        int actual = runs <= 5 ? 0 : runs <= 10 ? 1 : 2;
        int distance = Math.abs(BUCKETS.indexOf(guess) - actual);
        return distance == 0 ? 10 : distance == 1 ? 3 : 0;
    }

    public void predict(long userId, int innings, int over, String bucket) {
        if (innings < 1 || innings > 2 || over < 1 || over > 5
                || bucket == null || !BUCKETS.contains(bucket)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid prediction");
        }
        // no ball can be bowled while we check the lock and save
        synchronized (simulator) {
            Position now = jdbc.sql("""
                    select cycle, innings, over_no from balls
                    where match_id = 'demo' order by seq desc limit 1
                    """).query(Position.class).optional().orElse(new Position(1, 1, 0));

            int cycle = now.cycle();
            boolean upcoming = innings > now.innings()
                    || (innings == now.innings() && over > now.overNo());
            if (!upcoming) {
                if (now.innings() == 2 && innings == 1) cycle++;
                else throw new ResponseStatusException(HttpStatus.CONFLICT, "This over is locked");
            }
            try {
                jdbc.sql("""
                        insert into predictions (match_id, user_id, cycle, innings, over_no, bucket)
                        values ('demo', ?, ?, ?, ?, ?)
                        """).params(userId, cycle, innings, over, bucket).update();
            } catch (DuplicateKeyException e) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Already predicted this over");
            }
        }
    }

    @EventListener
    public void onBall(Ball ball) {
        boolean overDone = ball.extraType() == null && ball.ball() == 6;
        if (overDone || ball.ball() == 1) {
            int upTo = overDone ? ball.over() : ball.over() - 1;
            Thread.ofVirtual().start(() -> score(ball.cycle(), ball.innings(), upTo));
        }
    }

    private void score(int cycle, int innings, int upTo) {
        List<Over> finished = jdbc.sql("""
                select cycle, innings, over_no, sum(runs + extra_runs) as runs from balls
                where match_id = 'demo' and (cycle, innings, over_no) <= (?, ?, ?)
                  and (cycle, innings, over_no) in (select cycle, innings, over_no
                        from predictions where match_id = 'demo' and points is null)
                group by cycle, innings, over_no
                """).params(cycle, innings, upTo).query(Over.class).list();

        for (Over o : finished) {
            jdbc.sql("""
                    update predictions
                    set points = case bucket when '0-5' then ? when '6-10' then ? else ? end
                    where match_id = 'demo' and cycle = ? and innings = ? and over_no = ?
                      and points is null
                    """).params(points("0-5", o.runs()), points("6-10", o.runs()),
                            points("11+", o.runs()), o.cycle(), o.innings(), o.overNo())
                    .update();
        }
    }

    public List<Leader> leaderboard() {
        return jdbc.sql("""
                select u.id as user_id, u.name, sum(p.points) as points
                from predictions p join users u on u.id = p.user_id
                where p.match_id = 'demo' and p.points is not null
                group by u.id, u.name order by points desc, u.id limit 20
                """).query(Leader.class).list();
    }
}