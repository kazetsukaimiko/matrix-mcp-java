package dev.yuni.matrix;

import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;

/**
 * Minimal Matrix Client-Server DTOs (only fields we use).
 */
public final class MatrixModels {

    private MatrixModels() {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Whoami(
            @JsonProperty("user_id") String userId,
            @JsonProperty("device_id") String deviceId,
            @JsonProperty("is_guest") Boolean isGuest) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record JoinedRooms(
            @JsonProperty("joined_rooms") List<String> joinedRooms) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record JoinResponse(
            @JsonProperty("room_id") String roomId) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record EmptyResponse() {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record SendResponse(
            @JsonProperty("event_id") String eventId) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ResolvedRoom(
            @JsonProperty("room_id") String roomId,
            List<String> servers) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record RoomName(
            String name) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record RoomTopic(
            String topic) {
    }

    /** Outbound m.room.message body. */
    public record TextMessage(
            String msgtype,
            String body) {
        public static TextMessage plain(String body) {
            return new TextMessage("m.text", body);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record MessagesResponse(
            List<ClientEvent> chunk,
            String start,
            String end) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ClientEvent(
            @JsonProperty("event_id") String eventId,
            String type,
            String sender,
            @JsonProperty("origin_server_ts") Long originServerTs,
            @JsonProperty("room_id") String roomId,
            JsonNode content,
            @JsonProperty("state_key") String stateKey) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record SyncResponse(
            @JsonProperty("next_batch") String nextBatch,
            Rooms rooms) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Rooms(
            Map<String, JoinedRoomSync> join) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record JoinedRoomSync(
            Timeline timeline,
            State state) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Timeline(
            List<ClientEvent> events,
            Boolean limited,
            @JsonProperty("prev_batch") String prevBatch) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record State(
            List<ClientEvent> events) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record MatrixError(
            String errcode,
            String error) {
    }
}
