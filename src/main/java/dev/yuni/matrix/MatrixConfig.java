package dev.yuni.matrix;

import java.util.Optional;

import io.smallrye.config.ConfigMapping;
import io.smallrye.config.WithName;

/**
 * Matrix bot credentials and defaults.
 * <p>
 * Prefer environment variables over properties files for secrets:
 * {@code MATRIX_ACCESS_TOKEN}, {@code MATRIX_USER_ID}, {@code MATRIX_HOMESERVER_URL},
 * {@code MATRIX_DEFAULT_ROOM_ID}.
 */
@ConfigMapping(prefix = "matrix")
public interface MatrixConfig {

    @WithName("access-token")
    Optional<String> accessToken();

    @WithName("user-id")
    Optional<String> userId();

    @WithName("default-room-id")
    Optional<String> defaultRoomId();

    default String requireToken() {
        return accessToken()
                .filter(t -> !t.isBlank())
                .orElseThrow(() -> new IllegalStateException(
                        "matrix.access-token / MATRIX_ACCESS_TOKEN is not set. "
                                + "Create a bot account, copy an access token, and export it before starting matrix-mcp."));
    }

    default Optional<String> resolveRoomId(String roomIdOrEmpty) {
        if (roomIdOrEmpty != null && !roomIdOrEmpty.isBlank()) {
            return Optional.of(roomIdOrEmpty.trim());
        }
        return defaultRoomId().filter(r -> !r.isBlank());
    }
}
