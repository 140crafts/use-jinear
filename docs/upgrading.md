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

## v0.1.1692

Nothing has to change before you pull.

```bash
cd ~/jinear
docker exec jinear-db-backup /backup.sh
docker compose pull && docker compose up -d
```

### After you pull: open the app again

People can now mention each other in tasks, comments and notes. The previous version of the
app does not know mentions: when it opens a note that has a mention, it deletes the mention
from the note.

Ask your members to close every Jinear tab and the installed app, and open them again,
before they use mentions in notes.

**The database updates itself.** Liquibase adds the `mention` table, new columns and
indexes, and the texts of the mention notifications.

### Rolling back

**A rollback deletes mentions from notes.** The previous version deletes the mentions of
each note that it opens, and a later upgrade does not bring them back. The rest of the note
stays. In tasks and comments, a mention stays as plain text.

Pin the previous images of `jinear-core` and `jinear-app`:

```yaml
image: registry.gitlab.com/140crafts/use-jinear/jinear-core:v0.1.1691
```

```yaml
image: registry.gitlab.com/140crafts/use-jinear/jinear-app:v0.1.1691
```

The older version cannot read the new types of activity rows. Hide them before it starts:

```bash
cd ~/jinear
docker compose stop jinear-core
docker exec -i jinear-db sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB"' <<'SQL'
UPDATE workspace_activity SET passive_id = 'v0.1.1692-rollback'
WHERE passive_id IS NULL AND activity_type NOT IN (
    'ATTACHMENT_ADDED', 'ATTACHMENT_DELETED',
    'CHECKLIST_INITIALIZED', 'CHECKLIST_ITEM_CHECKED_STATUS_CHANGED',
    'CHECKLIST_ITEM_INITIALIZED', 'CHECKLIST_ITEM_LABEL_CHANGED',
    'CHECKLIST_ITEM_REMOVED', 'CHECKLIST_REMOVED',
    'CHECKLIST_TITLE_CHANGED', 'EDIT_TASK_DESC',
    'EDIT_TASK_TITLE', 'MEMBER_JOIN',
    'MEMBER_LEFT', 'MEMBER_REMOVED',
    'MEMBER_REQUESTED_ACCESS', 'RELATION_INITIALIZED',
    'RELATION_REMOVED', 'TASK_BOARD_ENTRY_INIT',
    'TASK_BOARD_ENTRY_ORDER_CHANGE', 'TASK_BOARD_ENTRY_REMOVED',
    'TASK_CHANGE_ASSIGNED_DATE', 'TASK_CHANGE_ASSIGNEE',
    'TASK_CHANGE_COLLABORATOR_LIST', 'TASK_CHANGE_DUE_DATE',
    'TASK_CLOSED', 'TASK_INITIALIZED',
    'TASK_MILESTONE_ASSIGNMENT_UPDATE', 'TASK_NEW_COMMENT',
    'TASK_PROJECT_ASSIGNMENT_UPDATE', 'TASK_UPDATE_CUSTOM_FIELD',
    'TASK_UPDATE_TOPIC', 'TASK_UPDATE_WORKFLOW_STATUS'
);
SQL
docker compose up -d
```

There is no need to restore the database. The older version ignores the new table and
columns. When you update to v0.1.1692 again, show the hidden rows again:

```bash
docker exec -i jinear-db sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB"' <<'SQL'
UPDATE workspace_activity SET passive_id = NULL WHERE passive_id = 'v0.1.1692-rollback';
SQL
```

---

## v0.1.1691

Most instances have nothing to do. This release writes every account email in lower case,
and for most instances that is the whole change. More happens only when two accounts have
the same email in a different letter case, for example `Ada@example.com` and
`ada@example.com`.

If your instance has a few accounts and you know that no two of them share an email, make
a backup and pull as usual:

```bash
cd ~/jinear
docker exec jinear-db-backup /backup.sh
docker compose pull && docker compose up -d
```

If your instance has many accounts, or if you are not sure, follow the steps below. They
make sure that the upgrade is safe for your accounts. The check in step 2 only reads the
database, and if it finds no shared email, the rest is the same as above.

### Before you pull: check for shared emails

You cannot roll back this release without a database backup. Make the backup in step 1,
and keep it until the new version works.

From this release, an email belongs to one account, in any letter case. On the first
start, Liquibase writes each account email and each workspace invitation email in lower
case, with no spaces at the ends. The old letter case is not kept.

When two accounts have emails that differ only in letter case, no account keeps the
email. Each account with that email gets a new email that ends with `+dup1`, `+dup2` and so on, the oldest
account first. Each account keeps its password, its workspaces and its data.

#### 1. Make a backup

```bash
cd ~/jinear
docker exec jinear-db-backup /backup.sh
ls .backups
```

The newest folder in `.backups` holds this backup. Write down its name. A rollback needs
it.

#### 2. Find the accounts that share an email

```bash
docker exec -i jinear-db sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB"' <<'SQL'
WITH active_account AS (
    SELECT account_id, email, email_confirmed, idate,
           lower(trim(email)) AS normalized_email
    FROM account
    WHERE ghost = false AND passive_id IS NULL AND trim(email) <> ''
),
shared_email AS (
    SELECT normalized_email
    FROM active_account
    GROUP BY normalized_email
    HAVING count(*) > 1
)
SELECT a.account_id,
       a.email AS email_now,
       a.normalized_email || '+dup' || row_number() OVER (
           PARTITION BY a.normalized_email ORDER BY a.idate, a.account_id) AS email_after_upgrade,
       a.idate::date AS created,
       a.email_confirmed,
       (SELECT count(*) FROM workspace_member wm
         WHERE wm.account_id = a.account_id AND wm.passive_id IS NULL) AS workspaces,
       (SELECT max(s.idate)::date FROM session_info s
         WHERE s.account_id = a.account_id) AS last_login,
       EXISTS (SELECT 1 FROM account_role r
         WHERE r.account_id = a.account_id AND r.role = 'ADMIN'
           AND r.passive_id IS NULL) AS instance_admin
FROM active_account a
JOIN shared_email USING (normalized_email)
ORDER BY a.normalized_email, a.idate, a.account_id;
SQL
```

If the result has no rows, go to step 3.

Each row is an account that gets the new email in `email_after_upgrade`. Use `created`,
`email_confirmed`, `workspaces` and `last_login` to choose the account that keeps the
email.

A row with `instance_admin` = `t` is the instance admin. Fix its email before you pull. If
you do not, the server makes a new, empty admin account for `MANAGEMENT_ADMIN_EMAIL` when it
starts, and your admin account loses the admin role. Give each other account with that
email an address that no account has:

```bash
docker exec -i jinear-db sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB"' <<'SQL'
UPDATE account SET email = 'ada+old@example.com' WHERE account_id = 'ACCOUNT_ID';
SQL
```

Each command must answer `UPDATE 1`. Then run the check again: the admin email must not be
in the result. You can fix the other emails the same way now, or in the app after the pull
(step 4).

#### 3. Pull

```bash
docker compose pull && docker compose up -d
```

#### 4. Give each email back to one account

Only if step 2 found rows. Sign in as the instance admin and open **Instance Settings >
Accounts**. For each email that ends with `+dup`, click **Change Email** on the account
that keeps it, and type the email without `+dup`. Give the other accounts their own
addresses, or let them keep the `+dup` email.

Do this soon after the upgrade. Until then, the people of these accounts sign in with the
`+dup` email and their password. A sign-in with Google, Apple or a login code with the old
email can make a new, empty account, and that account then has the email.

If the instance sends mail, the new email is not confirmed. At the next password login, the
member types a code from a mail to that address. Without mail, the email counts as
confirmed.

Change Email does not change the email of the instance admin account.
`MANAGEMENT_ADMIN_EMAIL` sets it.

#### If the admin email got `+dup`

Sign in with `MANAGEMENT_ADMIN_EMAIL` and `MANAGEMENT_ADMIN_PASSWORD`. That is a new, empty
account with the admin role. Your earlier admin account has a `+dup` email, and it keeps
its password and its workspaces. To make it the admin again, set `MANAGEMENT_ADMIN_EMAIL` in
`.env` to its `+dup` email, then run `docker compose up -d`. Its password then becomes
`MANAGEMENT_ADMIN_PASSWORD`.

### A setting you can delete (optional)

`fe.mobile-login-redirect` in `.config/application.properties` is no longer read. The
server starts with or without the line.

### API

If you have your own scripts that call the API, check them for these changes:

- `POST /v1/auth/mobile-login` and `POST /v1/auth/single-use-token` are removed.
- Account emails are stored in lower case. An email in any letter case finds the same
  account.
- `PUT /v1/admin/account/{accountId}/email` with the body `{email}` is new, for the
  instance admin. It fails with `16007` when another account has the email, and with
  `16008` for the account of `MANAGEMENT_ADMIN_EMAIL`.
- The status of a task must be a status of the team of the task. Another status fails with
  `18501`.
- To change the state or the color of a task board, an account must be a team admin, a
  workspace admin or the workspace owner.
- Only the owner of a calendar adds or removes its members:
  `POST` and `DELETE /v1/calendar/member/{calendarId}/manage/{accountId}`.

### Rolling back

A rollback restores the backup that you made before the pull, so the changes made after
the backup are lost. Do not start the previous version on the upgraded database: it
compares emails with their letter case, and a sign-in can make a second account.

Pin the previous images of `jinear-core` and `jinear-app`:

```yaml
image: registry.gitlab.com/140crafts/use-jinear/jinear-core:v0.1.1690
```

```yaml
image: registry.gitlab.com/140crafts/use-jinear/jinear-app:v0.1.1690
```

Then restore the backup. `FOLDER` is the folder of that backup in `.backups` (the folder
names start with the date and time), and `DATABASE` is the value of `POSTGRES_DB` in
`.env`. Make sure that the first command shows the file before you run the others.

```bash
cd ~/jinear
ls -l .backups/FOLDER/DATABASE.sql.gz
docker compose stop jinear-core
docker exec jinear-db sh -c 'dropdb -U "$POSTGRES_USER" --force "$POSTGRES_DB" && createdb -U "$POSTGRES_USER" "$POSTGRES_DB"'
gunzip -c .backups/FOLDER/DATABASE.sql.gz | docker exec -i jinear-db sh -c 'psql -q -U "$POSTGRES_USER" -d "$POSTGRES_DB"' > /dev/null
docker compose up -d
```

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