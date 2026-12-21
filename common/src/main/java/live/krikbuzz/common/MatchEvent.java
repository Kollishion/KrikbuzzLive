package live.krikbuzz.common;

import com.fasterxml.jackson.databind.JsonNode;

public record MatchEvent(String eventId, String matchId, String kind, long seq, JsonNode payload) {}
