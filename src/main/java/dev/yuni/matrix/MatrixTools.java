package dev.yuni.matrix;

import io.quarkiverse.mcp.server.Tool;
import io.quarkiverse.mcp.server.ToolArg;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

/**
 * MCP tools: AI-facing frontend over the Matrix Client-Server API.
 * <p>
 * Credentials come from env ({@code MATRIX_ACCESS_TOKEN}, etc.), not from tool args,
 * so tokens never need to pass through the LLM context.
 */
@ApplicationScoped
public class MatrixTools {

    @Inject
    MatrixService matrix;

    @Tool(description = "Show the Matrix account identity this MCP server is authenticated as (whoami).")
    String matrix_whoami() {
        try {
            return matrix.whoami();
        } catch (Exception e) {
            return matrix.formatError(e);
        }
    }

    @Tool(description = "List rooms the Matrix account has joined, with room ids and names when available.")
    String matrix_list_rooms() {
        try {
            return matrix.listJoinedRooms();
        } catch (Exception e) {
            return matrix.formatError(e);
        }
    }

    @Tool(description = "Resolve a Matrix room alias (e.g. #channel:matrix.org) to a room id (!...:server).")
    String matrix_resolve_alias(
            @ToolArg(description = "Room alias including # and server, e.g. #element-web:matrix.org") String alias) {
        try {
            return matrix.resolveAlias(alias);
        } catch (Exception e) {
            return matrix.formatError(e);
        }
    }

    @Tool(description = "Join a Matrix room by room id (!xxx:server) or alias (#name:server).")
    String matrix_join(
            @ToolArg(description = "Room id or alias to join") String roomIdOrAlias) {
        try {
            return matrix.joinRoom(roomIdOrAlias);
        } catch (Exception e) {
            return matrix.formatError(e);
        }
    }

    @Tool(description = "Leave a Matrix room by room id.")
    String matrix_leave(
            @ToolArg(description = "Room id (!xxx:server). Empty uses MATRIX_DEFAULT_ROOM_ID if set.") String roomId) {
        try {
            return matrix.leaveRoom(roomId);
        } catch (Exception e) {
            return matrix.formatError(e);
        }
    }

    @Tool(description = "Send a plain-text m.room.message to a Matrix room.")
    String matrix_send(
            @ToolArg(description = "Room id (!xxx:server). Empty uses MATRIX_DEFAULT_ROOM_ID if set.") String roomId,
            @ToolArg(description = "Message body to send") String message) {
        try {
            return matrix.sendText(roomId, message);
        } catch (Exception e) {
            return matrix.formatError(e);
        }
    }

    @Tool(description = "Fetch recent message history from a room (most recent first in source; returned oldest→newest).")
    String matrix_messages(
            @ToolArg(description = "Room id (!xxx:server). Empty uses MATRIX_DEFAULT_ROOM_ID if set.") String roomId,
            @ToolArg(description = "Max events to return (1–100, default 20)") int limit) {
        try {
            int n = limit <= 0 ? 20 : limit;
            return matrix.getMessages(roomId, n);
        } catch (Exception e) {
            return matrix.formatError(e);
        }
    }

    @Tool(description = "Get room name and topic for a room id.")
    String matrix_room_info(
            @ToolArg(description = "Room id (!xxx:server). Empty uses MATRIX_DEFAULT_ROOM_ID if set.") String roomId) {
        try {
            return matrix.roomInfo(roomId);
        } catch (Exception e) {
            return matrix.formatError(e);
        }
    }

    @Tool(description = "One-shot /sync snapshot: recent timeline events across joined rooms (not a long-poll).")
    String matrix_sync_preview(
            @ToolArg(description = "Timeline limit per room (1–50, default 10)") int limitPerRoom) {
        try {
            int n = limitPerRoom <= 0 ? 10 : limitPerRoom;
            return matrix.recentSync(n);
        } catch (Exception e) {
            return matrix.formatError(e);
        }
    }
}
