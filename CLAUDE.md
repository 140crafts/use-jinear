# Jinear: Project Context

Use this as background context. Do not implement anything from this section; it only describes the existing system. The actual task is described separately after this context block.

## Project Responsibilities

**Jinear** is a project management suite, tasks, calendar, and file storage. It is open source.
Jinear consists of several projects that work together. Projects lives within single monorepo.

### docs
- Documents and tutorials about jinear setup

### jinear-core (main backend)
- Auth (login, registration, sessions)
- Workspace & tier management (free/pro)
- Media storage (S3)
- Generic features reusable across all Jinear-based projects

### jinear-installation-scripts
- Installation script for self hosted option.
- Helps user to fill config files easyly 

### jinear-shared-libs
- Contains shared libraries that can be used across Jinear applications.
- If user wants to create an another service to live within existing stack anything might be shared goes here.
- jinear-rate-limiter: Adds rate limiting with given config. 

### jinear-app (main frontend)
- Jinear's current main frontend: a Vite + React (React 19) single-page app
  served as an installable PWA (vite-plugin-pwa / Workbox, app splash screens +
  manifest). Replaces `jinear-web`, and the PWA install also supersedes the old
  WebView mobile wrapper.
- Routing via react-router-dom; state via Redux Toolkit + redux-persist; rich
  text via TipTap; forms via react-hook-form.
- Push notifications via Firebase (FCM); product analytics via PostHog.
- Runtime env injected with `@import-meta-env` (env values resolved at container
  start, not baked at build). Deployed as a static site behind its own
  `Caddyfile` (see `jinear-app/Dockerfile`).
- Scope vs the old `jinear-web`: chat and project Pages features are intentionally
  dropped (their backing services are archived).

### jinear-site (marketing site + blog)
- Public-facing content site: marketing pages, the pricing page, and the blog
  (the blog moved here from the old `blog.jinear.co` subdomain to `/blog`).
- Next.js 14 App Router with `output: "export"` → a fully static site (real
  pre-rendered HTML per route, for SEO + AI-bot friendliness). Served behind
  its own `Caddyfile` like `jinear-app` (no SPA fallback).
- Blog is file-based (no CMS): one Markdown/MDX file per post under
  `jinear-site/content/blog/`, frontmatter parsed with `gray-matter`, rendered
  with `next-mdx-remote`. Add a file → commit → CI rebuilds.
- SEO/AI-bot infra: per-route metadata, JSON-LD (Organization / Product /
  BlogPosting), `app/sitemap.ts`, `app/robots.ts` (allows AI crawlers),
  `/llms.txt`, and `/blog/rss.xml`.
- Has its own design system, not jinear-web's: a white page, one 720px column,
  the system font stack, grey panels and hairlines instead of boxes, blue links
  with "›", and black primary buttons. Brand orange is only the dot of the
  wordmark. The tokens are in `styles/variables.css`. Every page renders inside
  `components/sitePage/SitePage.tsx` (nav, column, footer), and
  `SitePage.module.scss` holds the shared title, section, list and article
  classes. Most of `components/homepage/*` is old jinear-web code that no page
  uses; only `bareNav` and `bareFooter` are live.
- English-only for now. CTAs link to the app via `NEXT_PUBLIC_APP_URL`.
- Hosted topology: apex `jinear.co` → jinear-site, `app.jinear.co` → jinear-app.
  Self-host default is unchanged (app stays on the apex); the marketing site is
  an optional, hosted-oriented add-on.

### jinear-tooling
- Developer tools for the maintainer. Not part of the product, not built in CI and
  not deployed.
- `jinear-media-pipeline`: makes the screenshots and videos for jinear-site and
  social media from a fictional demo workspace. It seeds the demo data through the
  jinear-core REST API with an instance admin login. The output goes to `out/`
  (git-ignored), and the maintainer uploads it by hand.

## Archived / Deprecated Projects (`archive/`)

These projects have been removed from the active build and deployment. They are
kept under `archive/` for git history and future code reference only. They are
**not** built (no CI job) or run (no compose service). Do not modify or depend
on them; use them as reference when building their replacements.

### archive/jinear-caddy-custom
- caddy with module: dns.providers.cloudflare; handled traffic, rerouting, ssl certificates.
- Removed because chat and project Pages were removed, so the gateway now runs
  stock `caddy` (the cloudflare DNS module / on-demand TLS existed only to serve
  Pages' custom project domains).

### archive/jinear-message-service
- Removed with the chat feature.
- Previously: handled websockets for real time messaging. Account ids are rooms;
  jinear-core stored messages then called this service's internal endpoint to
  deliver them to the receiving account's room.

### archive/jinear-pages
- Removed with the project Pages feature.
- Previously: each project got a public/restricted project feed (like a project's
  twitter profile, also usable for blogs).

### archive/jinear-webview-mobile
- Jinear's WebView mobile wrapper. Used app ↔ web postMessage patterns.

### archive/jinear-web
- The original Next.js (React) frontend.
- Replaced by `jinear-app` (Vite + React 19 PWA, the main frontend) and
  `jinear-site` (marketing site + blog). Prefer `jinear-app` for new app work and
  `jinear-site` for new marketing/blog content; use this folder as reference only.

## Tech Stack

| Layer                       | Tech                                                  |
|-----------------------------|-------------------------------------------------------|
| Backend services            | Java, Spring Boot                                     |
| jinear-app (main frontend)  | Vite + React 19 (PWA), react-router, Redux Toolkit    |
| jinear-site (marketing/blog)| Next.js 14 static export (`output: export`) + MDX     |
| Gateway                     | Caddy                                                 |
| Storage                     | Google Cloud Storage or MinIO                         |
| Payments                    | Paddle (web)                                          |
| Push notifications          | Firebase (FCM)                                         |
| Product analytics           | PostHog                                                |

## Dev Configuration

- jinear-core uses `application-dev.properties` (per-project dev config)
- On prod, properties files are provided externally

## Writing Style

- No em-dashes (—) or en-dashes (–) in anything we write: marketing copy, blog
  posts, code comments, docs, commit messages. ASCII punctuation only.
- Replace by grammatical role, never by blanket comma substitution (that produces
  comma splices):
  - trailing afterthought -> comma
  - explanatory clause or definition -> colon
  - two independent clauses -> semicolon or a full stop
  - parenthetical aside -> parentheses, rewriting both halves together
- Do not touch: third-party code (TipTap's `/^(?:---|—-)$/` input-rule regex is a
  functional em-dash), and box-drawing characters (─ ├ └, U+2500 family) used in
  install.sh terminal output and README tree diagrams. Target U+2014/U+2013
  specifically, never "dash-like characters".
- When reporting to user use ASD-STE100 Simplified Technical English.

## Constraints

- Prefer adding to existing services over creating new ones; avoid adding new infrastructure dependencies; don't introduce new libraries for problems already solved by the current stack.
- Any new property, docker compose change etc. should also be added to installation-scripts, docs and if necessary README.md.
- After a change to the TipTap editor extensions in jinear-app, run `yarn build:note-crdt` and commit `note-crdt.bundle.js`. An old bundle deletes nodes it does not know when an agent edits a note.

## Working Together (hard rule)

Build a large feature together with the maintainer, one part at a time, as in pair
programming. Never build the whole feature alone in one session.

Why: one large result is too hard to review. When the direction changes halfway, much
of the work becomes partly wrong, and mistakes hide in it.

A feature is large when it touches more than one layer or project (database, API, MCP,
jinear-app), or when the result cannot be reviewed in one short sitting. A small fix or
a change in one layer is not large.

For a large feature:

1. Before you write code, propose a split into small parts. Each part is one reviewable
   step, for example "tables and entities", "definition endpoints", "value endpoints",
   "MCP tools". Agree on the split and on the first part.
2. Build only the agreed part. Then stop and report what changed, what you decided on
   your own, and the open questions. Make the part small enough that the maintainer can
   read all of it.
3. Wait for the review and for an explicit go-ahead before the next part. Do not start
   the next part on your own judgment, even when the next step looks obvious.
4. When the direction changes, update the split first, then change the code.

This applies also when the request says "proceed with the feature" or "do the backend
part". Answer with the split and build only the first part.

## Coding Style

CODING_STYLE.md holds the house coding rules. Read it before writing code, and follow it.

## How To Use This Context

Pair this file with a task-specific prompt structured like PROMPT_TEMPLATE.md
