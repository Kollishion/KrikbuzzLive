package live.krikbuzz.match;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.sql.Timestamp;
import java.util.List;
import live.krikbuzz.common.MatchEvent;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class OutboxRelay {
    private static final String NEXT_EVENT = "SELECT o.event_id, o.match_id, o.event_kind, o.seq, o.payload FROM match_outbox o "
            + "WHERE o.sent_at IS NULL AND NOT EXISTS (SELECT 1 FROM match_outbox earlier WHERE earlier.match_id=o.match_id AND earlier.seq<o.seq AND earlier.sent_at IS NULL) "
            + "ORDER BY o.match_id, o.seq LIMIT 1 FOR UPDATE SKIP LOCKED";
    private final JdbcTemplate jdbc;
    private final ObjectMapper mapper;
    private final OutboxPublisher publisher;

    public OutboxRelay(JdbcTemplate jdbc, ObjectMapper mapper, OutboxPublisher publisher) {
        this.jdbc = jdbc; this.mapper = mapper; this.publisher = publisher;
    }

    @Transactional(timeout = 10)
    public boolean publishNext() {
        List<OutboxRow> events = jdbc.query(NEXT_EVENT, (rs, row) -> new OutboxRow(rs.getString("event_id"),
                rs.getString("match_id"), rs.getString("event_kind"), rs.getLong("seq"), rs.getString("payload")));
        if (events.isEmpty()) return false;
        OutboxRow row = events.getFirst();
        try {
            MatchEvent event = mapper.readValue(row.payload(), MatchEvent.class);
            publisher.publish(row.matchId(), event);
            jdbc.update("UPDATE match_outbox SET sent_at=?, attempts=attempts+1 WHERE match_id=? AND seq=? AND sent_at IS NULL",
                    Timestamp.from(Instant.now()), row.matchId(), row.seq());
            return true;
        } catch (Exception e) {
            throw new IllegalStateException("Outbox publish failed for " + row.eventId(), e);
        }
    }
    private record OutboxRow(String eventId, String matchId, String kind, long seq, String payload) {}
}
