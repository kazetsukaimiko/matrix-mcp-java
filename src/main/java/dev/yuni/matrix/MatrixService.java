package dev.yuni.matrix;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.jboss.logging.Logger;

import com.fasterxml.jackson.databind.JsonNode;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;

@ApplicationScoped
public class MatrixService {

    private static final Logger LOG = Logger.getLogger(MatrixService.class);
    private static final DateTimeFormatter TS = DateTimeFormatter.ISO_OFFSET_DATE_TIME.withZone(ZoneOffset.UTC);

    @Inject
    MatrixConfig config;

    @Inject
    @RestClient
    MatrixClient client;

    public String whoami() {
        ensureToken();
        var me = client.whoami();
        return "user_id=%s device_id=%s is_guest=%s configured_user_id=%s"
                .formatted(
                        me.userId(),
                        me.deviceId(),
                        me.isGuest(),
                        config.userId().orElse("(not set)"));
    }

    public String listJoinedRooms() {
        ensureToken();
        var rooms = client.joinedRooms();
        if (rooms.joinedRooms() == null || rooms.joinedRooms().isEmpty()) {
            return "No joined rooms.";
        }
        List<String> lines = new ArrayList<>();
        for (String roomId : rooms.joinedRooms()) {
            String name = safeRoomName(roomId);
            lines.add("- %s  %s".formatted(roomId, name));
        }
        return "Joined rooms (%d):\n%s".formatted(lines.size(), String.join("\n", lines));
    }

    public String resolveAlias(String alias) {
        ensureToken();
        String encoded = encodeAlias(alias);
        var resolved = client.resolveAlias(encoded);
        return "alias=%s room_id=%s servers=%s".formatted(
                alias, resolved.roomId(), resolved.servers());
    }

    public String joinRoom(String roomIdOrAlias) {
        ensureToken();
        String path = roomIdOrAlias.startsWith("#") ? encodeAlias(roomIdOrAlias) : roomIdOrAlias;
        var joined = client.join(path);
        return "Joined room_id=%s (requested=%s)".formatted(joined.roomId(), roomIdOrAlias);
    }

    public String leaveRoom(String roomId) {
        ensureToken();
        String id = requireRoom(roomId);
        client.leave(id);
        return "Left room_id=%s".formatted(id);
    }

    public String sendText(String roomId, String body) {
        ensureToken();
        String id = requireRoom(roomId);
        if (body == null || body.isBlank()) {
            throw new IllegalArgumentException("message body must not be empty");
        }
        String txn = "mcp-" + UUID.randomUUID();
        var resp = client.sendMessage(id, txn, MatrixModels.TextMessage.plain(body));
        return "Sent to %s event_id=%s\nbody: %s".formatted(id, resp.eventId(), body);
    }

    public String getMessages(String roomId, int limit) {
        ensureToken();
        String id = requireRoom(roomId);
        int n = Math.min(Math.max(limit, 1), 100);
        var resp = client.messages(id, "b", n, null);
        if (resp.chunk() == null || resp.chunk().isEmpty()) {
            return "No messages in %s (or empty chunk).".formatted(id);
        }
        // API returns reverse-chronological when dir=b; reverse for reading order
        List<MatrixModels.ClientEvent> chronological = new ArrayList<>(resp.chunk());
        java.util.Collections.reverse(chronological);
        return chronological.stream()
                .map(this::formatEvent)
                .collect(Collectors.joining("\n"));
    }

    public String roomInfo(String roomId) {
        ensureToken();
        String id = requireRoom(roomId);
        String name = safeRoomName(id);
        String topic = safeRoomTopic(id);
        return "room_id=%s\nname=%s\ntopic=%s".formatted(id, name, topic);
    }

    public String recentSync(int limitPerRoom) {
        ensureToken();
        int lim = Math.min(Math.max(limitPerRoom, 1), 50);
        // Minimal filter: timeline only, limit per room
        String filter = """
                {"room":{"timeline":{"limit":%d},"state":{"lazy_load_members":true},"ephemeral":{"limit":0},"account_data":{"limit":0}},"presence":{"limit":0},"account_data":{"limit":0}}
                """.formatted(lim).replaceAll("\\s+", "");
        var sync = client.sync(0, null, filter);
        if (sync.rooms() == null || sync.rooms().join() == null || sync.rooms().join().isEmpty()) {
            return "Sync returned no joined room timelines. next_batch=" + sync.nextBatch();
        }
        StringBuilder sb = new StringBuilder();
        sb.append("next_batch=").append(sync.nextBatch()).append('\n');
        sync.rooms().join().forEach((roomId, joined) -> {
            sb.append("\n## ").append(roomId).append(" (").append(safeRoomName(roomId)).append(")\n");
            if (joined.timeline() == null || joined.timeline().events() == null) {
                sb.append("(no timeline events)\n");
                return;
            }
            for (var ev : joined.timeline().events()) {
                sb.append(formatEvent(ev)).append('\n');
            }
        });
        return sb.toString();
    }

    // --- helpers ---

    private void ensureToken() {
        config.requireToken();
    }

    private String requireRoom(String roomId) {
        return config.resolveRoomId(roomId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "roomId is empty and matrix.default-room-id / MATRIX_DEFAULT_ROOM_ID is not set"));
    }

    /** Encode room alias for path use; leave !roomId untouched. */
    static String encodeAlias(String alias) {
        String a = alias.startsWith("#") ? alias : "#" + alias;
        // Encode everything except unreserved; keep : for server part readability via full encode
        return URLEncoder.encode(a, StandardCharsets.UTF_8).replace("+", "%20");
    }

    private String safeRoomName(String roomId) {
        try {
            var n = client.roomName(roomId);
            return n.name() != null ? n.name() : "(unnamed)";
        } catch (Exception e) {
            return "(name unavailable)";
        }
    }

    private String safeRoomTopic(String roomId) {
        try {
            var t = client.roomTopic(roomId);
            return t.topic() != null ? t.topic() : "(no topic)";
        } catch (Exception e) {
            return "(topic unavailable)";
        }
    }

    private String formatEvent(MatrixModels.ClientEvent ev) {
        String ts = ev.originServerTs() == null
                ? "?"
                : TS.format(Instant.ofEpochMilli(ev.originServerTs()));
        String body = extractBody(ev);
        return "[%s] %s (%s) %s".formatted(ts, ev.sender(), ev.type(), body);
    }

    private String extractBody(MatrixModels.ClientEvent ev) {
        JsonNode content = ev.content();
        if (content == null || content.isNull()) {
            return "";
        }
        if (content.hasNonNull("body")) {
            return content.get("body").asText();
        }
        if (content.hasNonNull("membership")) {
            return "membership=" + content.get("membership").asText()
                    + (content.hasNonNull("displayname")
                            ? " displayname=" + content.get("displayname").asText()
                            : "");
        }
        if (content.hasNonNull("name")) {
            return "name=" + content.get("name").asText();
        }
        return content.toString();
    }

    public String formatError(Exception e) {
        if (e instanceof WebApplicationException wae) {
            try (Response r = wae.getResponse()) {
                String entity = r.hasEntity() ? r.readEntity(String.class) : "";
                LOG.warnf("Matrix HTTP %s: %s", r.getStatus(), entity);
                return "Matrix API error HTTP %d: %s".formatted(r.getStatus(), entity);
            }
        }
        if (e instanceof IllegalStateException || e instanceof IllegalArgumentException) {
            return "Error: " + e.getMessage();
        }
        LOG.error("Matrix call failed", e);
        return "Error: " + e.getClass().getSimpleName() + ": " + e.getMessage();
    }
}
