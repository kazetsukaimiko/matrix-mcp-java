package dev.yuni.matrix;

import org.eclipse.microprofile.rest.client.annotation.RegisterProvider;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;
import org.jboss.resteasy.reactive.RestPath;
import org.jboss.resteasy.reactive.RestQuery;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

/**
 * Matrix Client-Server API v3 (subset).
 *
 * @see <a href="https://spec.matrix.org/latest/client-server-api/">CS API</a>
 */
@RegisterRestClient(configKey = "matrix")
@RegisterProvider(MatrixAuthFilter.class)
@Path("/_matrix/client/v3")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public interface MatrixClient {

    @GET
    @Path("/account/whoami")
    MatrixModels.Whoami whoami();

    @GET
    @Path("/joined_rooms")
    MatrixModels.JoinedRooms joinedRooms();

    /**
     * Join by room id ({@code !...}) or alias ({@code #...:server}).
     * Alias must be percent-encoded by the client stack.
     */
    @POST
    @Path("/join/{roomIdOrAlias}")
    MatrixModels.JoinResponse join(@RestPath("roomIdOrAlias") String roomIdOrAlias);

    @POST
    @Path("/rooms/{roomId}/leave")
    MatrixModels.EmptyResponse leave(@RestPath String roomId);

    @PUT
    @Path("/rooms/{roomId}/send/m.room.message/{txnId}")
    MatrixModels.SendResponse sendMessage(
            @RestPath String roomId,
            @RestPath String txnId,
            MatrixModels.TextMessage body);

    @GET
    @Path("/rooms/{roomId}/messages")
    MatrixModels.MessagesResponse messages(
            @RestPath String roomId,
            @RestQuery("dir") String dir,
            @RestQuery("limit") Integer limit,
            @RestQuery("from") String from);

    @GET
    @Path("/directory/room/{roomAlias}")
    MatrixModels.ResolvedRoom resolveAlias(@RestPath String roomAlias);

    @GET
    @Path("/rooms/{roomId}/state/m.room.name")
    MatrixModels.RoomName roomName(@RestPath String roomId);

    @GET
    @Path("/rooms/{roomId}/state/m.room.topic")
    MatrixModels.RoomTopic roomTopic(@RestPath String roomId);

    @GET
    @Path("/sync")
    MatrixModels.SyncResponse sync(
            @RestQuery("timeout") Integer timeoutMs,
            @RestQuery("since") String since,
            @RestQuery("filter") String filterJson);
}
