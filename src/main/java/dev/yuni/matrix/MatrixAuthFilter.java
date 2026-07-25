package dev.yuni.matrix;

import java.io.IOException;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.client.ClientRequestContext;
import jakarta.ws.rs.client.ClientRequestFilter;
import jakarta.ws.rs.ext.Provider;

/**
 * Attaches {@code Authorization: Bearer <access_token>} to every Matrix CS API call.
 */
@Provider
@ApplicationScoped
public class MatrixAuthFilter implements ClientRequestFilter {

    @Inject
    MatrixConfig config;

    @Override
    public void filter(ClientRequestContext requestContext) throws IOException {
        config.accessToken()
                .filter(t -> !t.isBlank())
                .ifPresent(token -> requestContext.getHeaders()
                        .putSingle("Authorization", "Bearer " + token));
        requestContext.getHeaders().putSingle("User-Agent", "matrix-mcp/1.0 (Quarkus MCP)");
    }
}
