# matrix-mcp-java

Quarkus [MCP server](https://quarkus.io/blog/mcp-server/) that fronts the
[Matrix Client-Server API](https://spec.matrix.org/latest/client-server-api/).  
Use it so an AI host (Grok, Claude Desktop, Cursor, etc.) can join rooms, read
history, and send messages **without** controlling Element Desktop.

**Repo:** [kazetsukaimiko/matrix-mcp-java](https://github.com/kazetsukaimiko/matrix-mcp-java)

Based on the [Quarkus MCP server guide](https://quarkus.io/blog/mcp-server/) and
[`quarkus-mcp-server-stdio`](https://docs.quarkiverse.io/quarkus-mcp-server/dev/).

## Tools

| Tool | Purpose |
|------|---------|
| `matrix_whoami` | Authenticated user / device |
| `matrix_list_rooms` | Joined rooms |
| `matrix_resolve_alias` | `#alias:server` → `!roomId:server` |
| `matrix_join` | Join by id or alias |
| `matrix_leave` | Leave room |
| `matrix_send` | Send plain text |
| `matrix_messages` | Recent room history |
| `matrix_room_info` | Name + topic |
| `matrix_sync_preview` | One-shot multi-room timeline snapshot |

Credentials are **config/env only** — never tool arguments — so tokens stay out
of the LLM context.

## Setup

### 1. Bot account + token

1. Create a dedicated Matrix user (recommended) on your homeserver.
2. Log in once (Element is fine).
3. Copy an **Access Token**  
   Element → *All settings* → *Help & About* → *Access Token*.
4. Store it privately (not in git):

```bash
mkdir -p ~/.config/matrix-mcp
chmod 700 ~/.config/matrix-mcp
cat > ~/.config/matrix-mcp/env <<'EOF'
export MATRIX_HOMESERVER_URL=https://matrix.org
export MATRIX_USER_ID=@your-bot:matrix.org
export MATRIX_ACCESS_TOKEN=syt_...
# optional default room for empty roomId args:
# export MATRIX_DEFAULT_ROOM_ID='!xxxx:matrix.org'
EOF
chmod 600 ~/.config/matrix-mcp/env
```

### 2. Build

```bash
cd ~/workspace/matrix-mcp
./mvnw -DskipTests package
```

Runner jar: `target/matrix-mcp-1.0.0-SNAPSHOT-runner.jar`

### 3. Wire into Grok / MCP host (stdio)

Example Grok MCP entry (adjust paths):

```json
{
  "mcpServers": {
    "matrix": {
      "command": "bash",
      "args": [
        "-lc",
        "source ~/.config/matrix-mcp/env && exec java -jar /home/luna/workspace/matrix-mcp/target/matrix-mcp-1.0.0-SNAPSHOT-runner.jar"
      ]
    }
  }
}
```

Or with env block if your host supports it:

```json
{
  "mcpServers": {
    "matrix": {
      "command": "java",
      "args": ["-jar", "/home/luna/workspace/matrix-mcp/target/matrix-mcp-1.0.0-SNAPSHOT-runner.jar"],
      "env": {
        "MATRIX_HOMESERVER_URL": "https://matrix.org",
        "MATRIX_USER_ID": "@your-bot:matrix.org",
        "MATRIX_ACCESS_TOKEN": "syt_..."
      }
    }
  }
}
```

Logs (stdio is reserved for MCP): `~/.local/state/matrix-mcp/matrix-mcp.log`

### 4. Dev mode

```bash
source ~/.config/matrix-mcp/env
./mvnw quarkus:dev
```

## Security notes

- Prefer a **bot account**, not your personal Element token.
- Token file mode `600`; never commit tokens.
- Sending messages is a real side effect — approve tool calls in the MCP host.
- E2EE rooms: this server speaks the **CS API only** and does **not** implement
  Olm/Megolm. Encrypted room contents will not decrypt.

## Not included (possible later)

- Encrypted rooms (matrix-rust-sdk / specialist crypto)
- Media upload / download
- Reactions, threads, edits
- Long-poll sync as a background resource stream
- HTTP/SSE MCP transport (`quarkus-mcp-server-http`) for remote hosts

## License

Apache-2.0 (same spirit as Quarkus samples).
