# Upgrading Jinear

Newest release first. Each entry says whether anything has to change before you pull.

Jinear images are tagged `latest`, so an upgrade is:

```bash
cd ~/jinear
docker compose pull && docker compose up -d
```

`docker compose pull` never rewrites your `docker-compose.yaml` or your
`.config/application.properties`. Those files stay exactly as the installer wrote them, so
a new setting has to carry a default in the software. Configuration you add by hand is for
turning a new feature on, not for keeping the server running.

---

## v0.1.1690

Nothing has to change before you pull.

```bash
cd ~/jinear
docker exec jinear-db-backup /backup.sh
docker compose pull && docker compose up -d
```

**The database updates itself.** Liquibase adds the tables for custom fields. It also gives
the owner of each file shared with **Selected People With Access** an access row of their
own.

### API

If you have your own scripts that call the API, check them for these changes:

- `GET /v1/task-board/entry/from-task-board/{taskBoardId}` is removed. Use
  `POST /v1/task-board/entry/from-task-board/{taskBoardId}/filter` with the body `{}`.
- The assignee of a task must be a member of the team of the task. This is also true for
  workspace admins and owners.
- A subtask or a task relation can point only to a task that you can see.

### Rolling back

Pin the previous images of `jinear-core` and `jinear-app`:

```yaml
image: registry.gitlab.com/140crafts/use-jinear/jinear-core:v0.1.1688
```

```yaml
image: registry.gitlab.com/140crafts/use-jinear/jinear-app:v0.1.1688
```

The older version cannot read the activity rows of custom field changes. Hide them before
it starts:

```bash
cd ~/jinear
docker compose stop jinear-core
docker exec -i jinear-db sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB"' <<'SQL'
UPDATE workspace_activity SET passive_id = 'v0.1.1690-rollback'
WHERE activity_type = 'TASK_UPDATE_CUSTOM_FIELD';
SQL
docker compose up -d
```

There is no need to restore the database. The older version ignores the custom field
tables. When you update to v0.1.1690 again, show the hidden rows again:

```bash
docker exec -i jinear-db sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB"' <<'SQL'
UPDATE workspace_activity SET passive_id = NULL WHERE passive_id = 'v0.1.1690-rollback';
SQL
```

---

## v0.1.1688

### Before you pull: encrypted values are no longer read

jinear-core no longer decrypts `ENC(...)` values in `.config/application.properties`. The
installer never writes such values, so an install made with the installer has nothing to
change.

If you encrypted a value yourself, replace each `ENC(...)` with its plain value before you
pull. Otherwise jinear-core uses the encrypted text as the value, and it cannot connect to
the service that needs it. The previous version also reads plain values, so a rollback
works with the changed file.

```bash
cd ~/jinear
grep -n "ENC(" .config/application.properties
docker exec jinear-db-backup /backup.sh
docker compose pull && docker compose up -d
```

**The database updates itself.** Liquibase adds the `rich_text_version` table, which keeps
the versions of notes. It also turns on **AI Assistant Connections** in the admin panel.
Assistants still cannot connect while `MCP_ENABLED=false` in `.env`. To keep them off with
`MCP_ENABLED=true`, turn the flag off again in `/admin`.

### Settings you can delete (optional)

jinear-core starts with or without these lines:

- `jasypt.encryptor.bean` in `.config/application.properties`;
- `jasypt.encryptor.password` and `jasypt.encryptor.algorithm` under `jinear-core` in
  `docker-compose.yaml`, and `ENCRYPTOR_PASSWORD` in `.env`.

The three `server.servlet.encoding.*` lines in `.config/application.properties` have new
names. The old names still work, and the log shows a warning for them. To remove the
warning, rename them:

```properties
spring.servlet.encoding.charset=UTF-8
spring.servlet.encoding.enabled=true
spring.servlet.encoding.force=true
```

### API

If you have your own scripts that call the API: a request to a path that does not exist
now gets `404` with error code `001`, not `401`.

### Rolling back

Pin the previous images of `jinear-core` and `jinear-app`, then restart:

```yaml
image: registry.gitlab.com/140crafts/use-jinear/jinear-core:v0.1.1687
```

```yaml
image: registry.gitlab.com/140crafts/use-jinear/jinear-app:v0.1.1687
```

There is no need to restore the database. The older version ignores the
`rich_text_version` table. It also starts if you deleted the optional lines above.

---

## v0.1.1687

Nothing has to change before you pull.

```bash
cd ~/jinear
docker exec jinear-db-backup /backup.sh
docker compose pull && docker compose up -d
```

**The database updates itself.** Liquibase changes the texts of the confirmation mail. No
table is changed.

### If your instance sends mail

A member whose email is not confirmed now types a 6-digit code from a mail to complete a
password login. Before you pull, make sure that mail arrives: ask for a password reset mail
for your own account.

To run without mail, set this in `.env` and run `docker compose up -d`. The server then
asks no member for a code.

```bash
MAIL_HOST=smtp.example.com
```

### A setting you can delete (optional)

`fe.email-confirmation-url` in `.config/application.properties` is no longer read. The
server starts with or without the line.

### Account endpoints

If you have your own scripts that call the API, check them for these changes:

- `POST /v1/account/confirm-email` now takes `{email, password, code}`.
- `POST /v1/account/resend-confirm-email` now takes `{email, locale?}`.
- A password login for an email that is not confirmed fails with error code `16003`.

### Rolling back

Pin the previous images of `jinear-core` and `jinear-app`, then restart:

```yaml
image: registry.gitlab.com/140crafts/use-jinear/jinear-core:v0.1.1686
```

```yaml
image: registry.gitlab.com/140crafts/use-jinear/jinear-app:v0.1.1686
```

There is no need to restore the database. The confirmation mail of the older version then
shows the new title and text.

---

## v0.1.1686

AI assistants can now write notes, and search covers notes and files. Nothing has to
change before you pull.

```bash
cd ~/jinear
docker exec jinear-db-backup /backup.sh
docker compose pull && docker compose up -d
```

**The database updates itself.** Liquibase runs on boot and:

- adds two functions, `jinear_fts_fold` and `jinear_fts_prefix_query`, that every search
  uses to match Turkish letters with their plain forms (`şirket` and `sirket`);
- rebuilds the task search view with those functions;
- adds search views for notes and for files.

Existing data is not changed. Each view is built from your data when it is created, so on
a large instance the first boot after this upgrade takes a little longer than usual.

### Note links (optional)

Assistants return a link with every note. Without this setting, that link opens the home
page of your app instead of the note. To link to the note itself, add this line to
`.config/application.properties`, next to `fe.task-url`:

```properties
fe.note-url=${FE_PATH}/{workspaceName}/notebook/{notebookId}/note/{noteId}
```

`FE_PATH` is already set in your `docker-compose.yaml` by the installer. New installs get
this line from the installer.

### A new permission for assistants

Writing notes is a new permission, `notes:write`. A connection made before this release
does not have it, so an assistant on that connection can still read notes but cannot change
them. To give it, a member disconnects the assistant from their profile and connects it
again, then allows notes writing on the consent screen.

### Search endpoints

The app now has one search for tasks, notes and files. If you have your own scripts that
call the API, check them for these changes:

- `POST /v1/workspace/search` is new. Its body is `{workspaceId, query, teamIdList?, types?}`,
  where `types` takes `TASK`, `NOTE` and `MATERIAL`, and the page is given as `?page=`. It
  returns one page of each type that was asked for, or of all three when `types` is empty.
- `POST /v1/note/workspace/{workspaceId}/search` and
  `POST /v1/material/workspace/{workspaceId}/search` are removed. Use the new endpoint with
  `types: ["NOTE"]` or `types: ["MATERIAL"]`.
- `POST /v1/task/search/{workspaceId}` is unchanged.

---

## v0.1.1682

Two features land in this release, both optional and both off by default:

- **AI assistant connections (MCP)**, with an OAuth authorization server.
- **Update checks and anonymous statistics.**

### Upgrading is safe to do unattended

There is nothing to change first. Every new setting has a default, so jinear-core starts
with your existing files untouched.

```bash
cd ~/jinear
docker exec jinear-db-backup /backup.sh
docker compose pull && docker compose up -d
```

**The database updates itself.** This release adds seven tables and one instance flag row.
Liquibase applies them on boot. The change is additive: nothing existing is altered or
dropped.

If you do not want assistant connections, you are finished. The feature stays off, the tool
endpoint answers as disabled, and nothing else about your instance changes.

### Turning on AI assistant connections

Only if you want members to connect Claude or ChatGPT. Your instance must be reachable from
the internet over HTTPS with a valid certificate, because those assistants connect from
their own servers rather than from a member's browser.

#### 1. Add the properties

Open `.config/application.properties` and paste this at the end:

```properties
fe.oauth-consent-url=${OAUTH_CONSENT_URL:not-configured}

# ===============================
# = OAUTH AUTHORIZATION SERVER
# ===============================
# Issues the tokens a connected app carries, and runs the consent screen. Switched
# independently of the MCP server below, but a member needs both on to connect an
# assistant: this half authorizes, that half serves the tools.
# jinear.oauth.issuer-url must be the API origin that serves /.well-known/*.
jinear.oauth.enabled=${OAUTH_ENABLED:false}
jinear.oauth.issuer-url=${OAUTH_ISSUER_URL:not-configured}
jinear.oauth.documentation-url=${MCP_DOCUMENTATION_URL:https://jinear.co/mcp/}
jinear.oauth.access-token-validity-minutes=60
jinear.oauth.refresh-token-validity-days=30
jinear.oauth.authorization-code-validity-seconds=60
jinear.oauth.authorization-request-validity-minutes=10
jinear.oauth.dcr-enabled=${OAUTH_DCR_ENABLED:true}
jinear.oauth.cimd-allowed-hosts=${OAUTH_CIMD_ALLOWED_HOSTS:}
jinear.oauth.cimd-fetch-timeout-millis=4000
jinear.oauth.discovery-cache-minutes=5
# Signs the access tokens. Deliberately a different key from jwt.secret, so a
# connected app's token can never authenticate a browser session.
jwt.oauth.secret=${OAUTH_JWT_SECRET:}

# ===============================
# = MCP (AI assistant connections)
# ===============================
# jinear.mcp.resource-url must be exactly the address a member pastes into their
# client, path included: the specification compares the two character for character.
jinear.mcp.enabled=${MCP_ENABLED:false}
jinear.mcp.resource-url=${MCP_RESOURCE_URL:not-configured}
jinear.mcp.documentation-url=${MCP_DOCUMENTATION_URL:https://jinear.co/mcp/}
jinear.mcp.log-retention-days=${MCP_LOG_RETENTION_DAYS:30}
jinear.mcp.max-page-size=50
```

For the update check and usage report, also add:

```properties
jinear.telemetry.update-check.enabled=${TELEMETRY_UPDATE_CHECK:false}
jinear.telemetry.usage-report.enabled=${TELEMETRY_USAGE_REPORT:false}
```

#### 2. Add the environment variables

Open `docker-compose.yaml` and paste this into the `environment:` block of the
`jinear-core` service, next to the `MANAGEMENT_*` lines:

```yaml
      # OAuth authorization server - issues the tokens a connected app carries.
      # The URLs are derived here rather than asked for, because they have to agree:
      # the issuer is the API origin that serves /.well-known, and the consent screen
      # is on the app.
      OAUTH_ENABLED: ${OAUTH_ENABLED:-false}
      OAUTH_ISSUER_URL: ${EXTERNAL_SCHEME:-https}://${API_DOMAIN}${PUBLIC_PORT_SUFFIX:-}
      OAUTH_CONSENT_URL: ${EXTERNAL_SCHEME:-https}://${DOMAIN}${PUBLIC_PORT_SUFFIX:-}/oauth/consent?request_id={requestId}
      OAUTH_JWT_SECRET: ${OAUTH_JWT_SECRET:-}
      OAUTH_DCR_ENABLED: ${OAUTH_DCR_ENABLED:-true}
      OAUTH_CIMD_ALLOWED_HOSTS: ${OAUTH_CIMD_ALLOWED_HOSTS:-}
      # MCP server (optional) - lets members connect Claude or ChatGPT.
      # MCP_RESOURCE_URL is exactly what a member pastes into their client.
      MCP_ENABLED: ${MCP_ENABLED:-false}
      MCP_RESOURCE_URL: ${EXTERNAL_SCHEME:-https}://${API_DOMAIN}${PUBLIC_PORT_SUFFIX:-}/mcp
      MCP_LOG_RETENTION_DAYS: ${MCP_LOG_RETENTION_DAYS:-30}
      # Updates and anonymous statistics (optional, see telemetry.md).
      TELEMETRY_UPDATE_CHECK: ${TELEMETRY_UPDATE_CHECK:-false}
      TELEMETRY_USAGE_REPORT: ${TELEMETRY_USAGE_REPORT:-false}
      DO_NOT_TRACK: ${DO_NOT_TRACK:-}
```

The three URLs are built from `DOMAIN` and `API_DOMAIN`, which are already in your `.env`.
They have to agree with each other, which is why they are derived rather than typed. Change
those two values and all three follow.

#### 3. Add the values to .env

```bash
cd ~/jinear
nano .env
```

```bash
# AI assistant connections
MCP_ENABLED=true
MCP_LOG_RETENTION_DAYS=30
OAUTH_ENABLED=true
OAUTH_JWT_SECRET=
OAUTH_DCR_ENABLED=true
OAUTH_CIMD_ALLOWED_HOSTS=

# Updates and anonymous statistics
TELEMETRY_UPDATE_CHECK=false
TELEMETRY_USAGE_REPORT=false
DO_NOT_TRACK=
```

**`OAUTH_JWT_SECRET` can stay empty.** When it is not set, the server derives its signing
key from `JWT_SECRET`, which you already have, and writes a line in the log saying so. The
derived key is a digest, not `JWT_SECRET` itself, so the two key spaces stay separate: a
token minted for an assistant still cannot authenticate a browser session.

Set it explicitly if you would rather control or rotate that key yourself:

```bash
openssl rand -base64 64 | tr -dc 'a-zA-Z0-9' | head -c 64
```

Changing it later is not disruptive. Access tokens last an hour and stop validating, but
refresh tokens live in the database and are unaffected, so connected assistants get a new
access token on their next refresh without anyone reconnecting.

#### 4. Restart, then turn it on for members

```bash
docker compose up -d
```

Then sign in as the instance admin, open `/admin`, and make sure **AI Assistant Connections**
is on under instance flags. It is on by default from v0.1.1688. Both that flag and the two
`.env` switches must be on.

Members then find their server address in their own profile, under **AI Assistants**, with
a copy button.

### If assistant connections do not appear

**Everything reports off.** The server treats "switched on but not configured" as off, on
purpose, rather than half running. If `OAUTH_ENABLED` or `MCP_ENABLED` is `true` but the
matching URL is missing, the feature stays off and members see nothing. Check that
`.config/application.properties` has `jinear.oauth.issuer-url` and
`jinear.mcp.resource-url`, and that both resolve to real addresses rather than
`not-configured`.

**A member's client cannot reach the server.** Check that
`https://api.your-domain.com/.well-known/oauth-protected-resource/mcp` answers in a
browser. Two paths must reach jinear-core on the API domain: `/mcp` and `/.well-known/*`.

### Rolling back

Pin the previous image and restart:

```yaml
image: registry.gitlab.com/140crafts/use-jinear/jinear-core:v0.1.1681
```

The new tables are additive, so the older version ignores them. There is no need to restore
the database to roll back the image.