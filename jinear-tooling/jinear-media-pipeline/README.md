# jinear-media-pipeline

Makes the product screenshots, the short looping clips and the tutorial videos for
jinear-site and social media. It uses a fictional demo workspace, so no real data shows in
the output.

The output goes to `out/`, which git ignores. `yarn tour --publish` uploads the tour. Upload the other
files by hand.

## Requirements

- Node 24 and yarn
- ffmpeg on the PATH, with libx264 and libvpx-vp9 (`brew install ffmpeg` has both)
- A Jinear instance (jinear-core and jinear-app), and the login of an account with the
  instance ADMIN role

```bash
yarn install
npx playwright install chromium
```

## Commands

Each command reads `.env`. Add a profile name to read `.env.<profile>` instead, for example
`yarn seed vps` reads `.env.vps`.

| Command                 | What it does                                                          | Output                       |
|-------------------------|-----------------------------------------------------------------------|------------------------------|
| `yarn seed`             | Creates the demo company, its people and all of its content.          | `out/seed-result.<profile>.json` |
| `yarn capture`          | Takes the product screenshots.                                        | `out/site-assets/images/`    |
| `yarn clips`            | Records the short looping clips for the site.                         | `out/site-assets/videos/`    |
| `yarn appearance-clips` | Makes the square close-up clips of themes, fonts and mouse pointers.  | `out/site-assets/videos/`    |
| `yarn blog-clips`       | Records the clips of a release post, also with a phone or a second person. | `out/blog/`             |
| `yarn tutorials`        | Records and renders the tutorial videos.                              | `out/tutorials/`             |
| `yarn introduction`     | Renders the introduction video from the recordings of the tour and the tutorials. | `out/tutorials/` |
| `yarn tour`             | Records the steps of the tour that explains how Jinear is organized.  | `out/tour/`                  |
| `yarn mcp-call`         | Calls one MCP tool as the demo owner, for the MCP chat demo.          | `out/mcp-calls.<profile>.jsonl` |
| `yarn mcp-capture`      | Takes a wide and a phone screenshot of the last note that was written with `mcp-call`. | `out/site-assets/images/mcp-note*` |

`capture`, `clips`, `blog-clips`, `appearance-clips`, `tutorials` and `tour` accept `--only` with a list of names, for example
`yarn clips --only search,board-drag`. `yarn tutorials --render-only` renders the videos again
from the last recordings, without the browser. Use it after a change in `src/video/`.

A full asset run on a fresh instance:

```bash
yarn seed && yarn capture && yarn clips && yarn tutorials
```

## Configuration

Copy `.env.example` to `.env` and fill it in. Git ignores all `.env` files except the example.

- `JINEAR_API_URL` is the jinear-core URL. For a local jinear-core, it is
  `http://localhost:8085`.
- `JINEAR_APP_URL` is the jinear-app URL. For a local jinear-app, it is
  `http://localhost:5173`.
- `JINEAR_ADMIN_EMAIL` and `JINEAR_ADMIN_PASSWORD` are the login of the instance admin. The
  seed uses it to create the people, and the instance settings tutorial records its pages.
- `JINEAR_SEED_COMPANY` is the name of the demo company. Leave it empty for asset runs, and
  the seed uses Brightwave. The chat demo on the site names the Brightwave workspace. Set another name
  for each test run on the same instance, for example `Northwind`.

## Seed the demo workspace

The seed uses the same REST API as jinear-app. It creates:

- one person for each role in `src/seed/scenario.ts`, with a random password;
- the workspace, with all people as members of the workspace and of its default project;
- the projects, with their members, an icon or image, and a cover for one of them;
- the statuses, topics, boards and custom fields;
- the tasks, with comments, checklists, attachments and dates near today;
- the notebooks and notes;
- the folders and files.

The content is in `src/seed/content/demoContent.ts`. Dates are relative to the day of the
run, so the calendar always shows the current month.

At the end, the seed marks the notifications of all people as read, so the bell has no number
in the screenshots.

The company name gives the workspace title, the handle (`northwind`) and the email domain
(`northwind.example`). The `.example` domain is reserved, so no mail goes out. Each person
also gets email notifications off and inbox notifications on. The seed confirms the password of
each person and marks the product tour as skipped, so no password window or tour card covers a recording. The
instance admin also gets the tour marked as skipped, because one tutorial records with that login.
The instance must run a jinear-core that has the `v1/account/flag/tour-state` endpoint.

People get `first.last` usernames, for example `maya.chen`, from the name pools in
`src/seed/namePool.ts` (100 first names, 100 last names). The company name decides which
names are picked. The same company always gets the same people, so the screenshots stay the
same. Another company gets other people.

The seed result file holds the passwords of the demo people. Do not commit it.

### Rules

- Usernames are unique on the whole instance, so the seed stops when the instance already
  has the handle or one of the people of the company. Then use another company name. The
  admin API cannot delete an account, so the names stay taken after a run.
- For asset runs, use a fresh instance with the default company.
- The seed waits between requests, so it stays under the rate limit of the instance
  (`RATE_LIMIT_AUTH_CAPACITY` per account per minute).
- To change the roles and projects, edit `src/seed/scenario.ts`. Later seed steps refer to
  people by role, not by name, so the same content works for each company.

## Screenshots

`src/capture/productShots.ts` lists the screenshots. Each one is 1440 x 900 at a device scale
factor of 2. For each name, `capture` writes the PNG and AVIF and WebP files that are 960,
1440 and 2880 pixels wide, for example `tasks-1440.avif`. A shot with the device `phone`
is 390 x 780, and its files are 480 and 780 pixels wide, for example `calendar-phone-780.avif`.

## Clips

`src/record/productClips.ts` lists the clips. A clip moves a visible cursor, records the
browser at 2x, and loops: the last frames fade into the first frame. For each name, `clips`
writes `<name>.mp4` (H.264), `<name>.webm` (VP9) and a poster image in the same sizes as the
screenshots.

The browser records in slow motion (CSS animations at 0.2 speed), and the video is assembled
at normal speed. This gives smooth 30 fps video at 2x on a normal computer. A clip puts the
workspace back as it was before and after the recording. It also marks the notifications as read
first, so the bell has no number from an earlier clip.

## Clips for a release post

`src/blog/blogClips.ts` lists the clips. A clip has one or more scenes. Each scene has its own
person and device (`computer` or `phone`), and the scenes fade into each other. For each name,
`blog-clips` writes `<name>.mp4`, `<name>.webm` and `<name>-poster.png` at 1920 x 1200.

`yarn blog-clips --check` plays each scene at normal speed and records nothing. When a scene does
not work any more, the command keeps a screenshot in `out/blog-check/`.

The `assistant-label` and `sessions` clips connect an MCP client with the name Claude. The
`assistant-label` clip creates its task and comment with this client, and cancels the task after
the recording. The `sessions` clip ends the other browser sessions of the demo owner, so do not
run it at the same time as another command that uses the owner.

## Appearance clips

`src/appearance/` makes the square clips for the "Make it yours." section of the site. Each
clip is 960 x 960 and loops. For each name, `appearance-clips` writes `<name>.mp4`,
`<name>.webm` and a poster image that is 480 and 960 pixels wide.

| Clip | What it shows |
|---|---|
| `themes` | One task card on the board in six themes, with fades between them. |
| `themes-labeled` | The same, with the theme name in a label. |
| `themes-sidebar` | The sidebar in the same six themes. The accent color shows here. |
| `fonts` | A close-up of a note title and its first lines in five fonts, with cuts. |
| `fonts-labeled` | The same, with the font name in a label. |
| `fonts-fade` | The same, with fades. |
| `fonts-text` | A close-up of the note text only, with cuts. |
| `pointer` | The mouse pointer over a task card, with a new cursor at each stop. |
| `pointer-labeled` | The same, with the cursor name in a label. |

The theme and font clips are made from stills. For each theme or font, the command sets
`THEME_PREFERENCES` in the local storage of the browser, loads the page again, and takes a
screenshot of the area. The note close-up hides the tags and the editor toolbar and zooms the
note, so the first lines sit under the title. The pointer clip is recorded like the other
clips. Screenshots do not show the real mouse cursor, so an image follows the mouse and shows
the cursor that the CSS of the element under it asks for.

## Tutorials

`src/tutorials/tutorials.ts` lists the tutorials. A tutorial records the steps with captions
and zooms, and Remotion (`src/video/`) renders a 1920 x 1080 mp4 with a title card, the
recording in a frame, the captions and an end card. For each name, `tutorials` writes
`<name>.mp4` and `<name>-poster.webp`. A tutorial puts the workspace and the instance settings
back as they were.

`introduction` makes the video of the "Get started with Jinear" guide. It records nothing: it
joins the light tour recordings and parts of the tutorial recordings into chapters.
`src/tutorials/introduction.ts` lists the chapters. A part starts and ends at a caption, so after
a change to a caption text, change the text there too. Run `yarn tour` and `yarn tutorials`
first, on this computer, because the command reads `out/recordings/`.

## Tour

`src/tour/tourSteps.ts` lists the steps of the tour that explains how Jinear is organized: the
workspace, projects, a new task, the inside of a task, subtasks, topics, boards, notes, and the
calendar and files. Each step has a title and a short explanation for the step modal, the
captions in English and Turkish, and a recording in the real app with zooms and a spotlight on
the part that the caption names.

`tour` records each step at 1280 x 800 with a device scale factor of 2, in the light and the
dark Jinear Classic theme. Remotion (`src/video/TourStepVideo.tsx`) renders the recording with
its zooms, without a title card and without captions. The captions go to WebVTT subtitle files,
so the app can show them in the language of its UI. For each step and theme, `tour` writes
`<theme>/<step>.mp4`, `<theme>/<step>.webm`, `<theme>/<step>-poster.webp`,
`<theme>/<step>.en.vtt` and `<theme>/<step>.tr.vtt`. The clips are 1472 x 920 and loop.

`out/tour/manifest.json` lists the steps in order, with the title and the explanation in each
language, the relative path of each file, and the git commit and the time of each recording. It is
the input for the step modal in jinear-app. `tour` writes the manifest only when every step has all
of its files in both themes. If not, it lists the incomplete clips with the commands that make them,
and exits with 1. The clips that the run made stay in `out/tour/`. A new recording or render first
removes the old files of its step, so a clip always belongs to its last recording.

The commit is the one that is checked out in this repository, with a mark when jinear-app or the
pipeline has uncommitted changes. When you record a deployed instance, first check out the commit
that runs there.

`out/tour/index.html` shows the clips in a step modal with Back, Next and Skip, a light and dark
switch and an EN and TR switch. Browsers do not load subtitle files from `file://` pages, so serve
the folder to check it: `npx -y http-server out/tour -p 8090`, then open `http://localhost:8090`.

```bash
yarn tour --check
yarn tour --only projects,boards --appearance light
yarn tour --render-only
yarn tour --captions-only
```

`--check` performs every step in the real app without a recording, and lists the steps that do not
work any more, each with the reason and a screenshot in `out/tour-check/`. Run it after a change in
the UI of jinear-app, then correct `tourSteps.ts` and record only the steps that changed. It uses the
light theme unless `--appearance` selects another one, takes about 2 minutes on a local instance,
and exits with 1 when a step is broken. It does not change `out/tour`. It finds an element that is
gone or renamed; it does not tell that a screen only looks different.

`--appearance` selects `light`, `dark` or both. `--render-only` renders the clips again from the
last recordings, without the browser. `--captions-only` writes the subtitles, the manifest and
the preview again in a few seconds, without the browser and without a render.

### Captions

A step calls `director.caption("key", values)`, and `captions` in the step holds the text of each
key in every language. `{name}` in a text is a value that the recording finds, for example the
number of the new task. The recording keeps the key, the values and the times of each caption in
`out/recordings/tour-<theme>-<step>/captions.json`. After a change to a caption text or a title,
run `yarn tour --captions-only`: the subtitle timing stays the same. Record the step again only
when the step does other actions or shows a new caption.

### Publish

```bash
yarn tour --publish v1 --dry-run
yarn tour --publish v1
```

`--publish` uploads the complete tour to a new folder, `gs://jinear-b0/web-assets/tour/v1/`. It needs
the Google Cloud CLI with a login that can write to the bucket (`gcloud auth login`). It writes the
subtitles, the manifest and the preview again, uploads the files with their content types and with
public access, and then checks each file at its public URL. Run it on the computer that made the
recordings, because it reads `out/recordings/`. `--dry-run` lists the files and the commit
of each recording, and uploads nothing.

An app release points to one version, so a published version does not change: the command stops when
the folder already has files. Publish a later recording as `v2`, and change `TOUR_MANIFEST_URL` in
`jinear-app/src/util/constants.ts`. The manifest goes last, so a folder
without `manifest.json` is an upload that did not finish. Use the next version, or delete that folder
first.

A page on another domain can read `manifest.json` and the subtitle files only with CORS, and
self-hosted apps run on their own domains. So the bucket needs a rule that allows `GET` from any origin.
The command tells you when the rule is missing. An update replaces all CORS rules of the bucket, so
the file must have every rule: the first one below is for `jinear.co` and local development and also
allows `PUT`, and the second one is for the tour. Look at the current rules first, and add to the file
any rule that is not in it:

```bash
gcloud storage buckets describe gs://jinear-b0 --format="default(cors_config)"
cat > out/cors.json <<'EOF'
[
  {
    "origin": ["http://localhost:3000", "http://localhost:5173", "https://*.jinear.co", "https://jinear.co"],
    "method": ["OPTIONS", "GET", "PUT"],
    "responseHeader": ["Content-Type", "Content-Length", "Authorization", "x-goog-resumable"],
    "maxAgeSeconds": 3600
  },
  {
    "origin": ["*"],
    "method": ["GET"],
    "responseHeader": ["Content-Type", "Range"],
    "maxAgeSeconds": 3600
  }
]
EOF
gcloud storage buckets update gs://jinear-b0 --cors-file=out/cors.json
```

A step puts the workspace back as it was. The "Create a task" step adds a task, and the API cannot
delete a task, so the step moves it to Cancelled. Each run leaves one cancelled task in Product.

One step takes about 5 minutes to record and 6 minutes to render on one CPU core.

## MCP chat demo

The chat demo on jinear-site (`jinear-site/lib/mcp-demo-transcript.json`) is a real
conversation between Claude and the demo workspace. To make a new one:

1. Ask Claude Code to answer a question about the demo workspace with `yarn mcp-call`. It
   authorizes as the demo owner over OAuth on the first call, and keeps the token in
   `out/mcp-authorization.<profile>.json`. `yarn mcp-call list` shows the tools.
2. Each call goes to `out/mcp-calls.<profile>.jsonl`. Make the transcript from this log and
   from the answer of Claude. Keep the tool calls in their order.
3. If the conversation wrote a note, `yarn mcp-capture` takes the `mcp-note` screenshot of it, and
   `mcp-note-phone` for phones. The phone screenshot is 390 x 705 at a device scale factor of 2,
   with the note text under the editor toolbar, and it has only 480 and 780 pixel wide files.

## Product Hunt media

These commands make the launch media for Product Hunt in `out/product-hunt/`. Open
`out/product-hunt/index.html` to see all of it, and read `out/product-hunt/GROUPINGS.md` for the
suggested sets. Give the profile name first, for example `yarn ph-capture dev --only search`.

| Command                  | What it does                                                                 | Output                               |
|--------------------------|------------------------------------------------------------------------------|--------------------------------------|
| `yarn ph-capture`        | Takes the light and dark screenshots, the theme stills and the phone shots.  | `out/product-hunt/public/`           |
| `yarn ph-recordings`     | Records the product clips and the theme clip in light and dark, with the pointer path for the camera. | `out/product-hunt/public/recordings/` |
| `yarn ph-gallery`        | Renders the 1270 x 760 gallery images in five looks: paper, studio, cream, ember and night. | `out/product-hunt/gallery/`          |
| `yarn ph-gallery-motion` | Renders moving gallery images as GIF and MP4.                                | `out/product-hunt/gallery-motion/`   |
| `yarn ph-thumbnails`     | Renders the 240 x 240 thumbnails, as PNG and as GIF.                         | `out/product-hunt/thumbnails/`       |
| `yarn ph-films`          | Renders the launch films at 1920 x 1080. `--only` selects films, `--preview 3,12` renders stills at these seconds, `--scale 2` renders 4K. | `out/product-hunt/videos/`           |
| `yarn ph-video-thumbnails` | Renders the 1280 x 720 YouTube thumbnails for the launch film, with a 168 px preview of each. | `out/product-hunt/videos/youtube-thumbnails/` |
| `yarn ph-index`          | Writes `index.html` and `GROUPINGS.md`.                                      | `out/product-hunt/`                  |

`ph-gallery` and `ph-gallery-motion` accept `--look` and `--slide`, and `ph-thumbnails` accepts
`--only`. `ph-capture` and `ph-recordings` accept `--appearance light,dark` and `--only`. The
studio look (Apple-like) is in `src/productHunt/video/StudioGallerySlide.tsx` and
`StudioStage.tsx`. The gallery slides are in
`src/productHunt/video/slides.ts`, the films in `src/productHunt/video/filmStoryboards.ts` and the
suggested sets in `src/productHunt/productHuntBundles.ts`.

A full run:

```bash
yarn ph-capture dev && yarn ph-recordings dev && yarn ph-gallery && yarn ph-gallery-motion && yarn ph-thumbnails && yarn ph-films && yarn ph-video-thumbnails && yarn ph-index
```

## Upload

The site reads the files from
`https://storage.googleapis.com/jinear-b0/web-assets/jinear-homescreen-images/v6/`, with the
`images/` and `videos/` folders of `out/site-assets/`. The site does not use the PNG files, so
the commands do not upload them.

```bash
gcloud storage rsync --recursive --exclude='.*\.png$' out/site-assets/images gs://jinear-b0/web-assets/jinear-homescreen-images/v6/images
gcloud storage rsync --recursive --exclude='.*\.png$' out/site-assets/videos gs://jinear-b0/web-assets/jinear-homescreen-images/v6/videos
gcloud storage objects update "gs://jinear-b0/web-assets/jinear-homescreen-images/v6/**" --add-acl-grant=entity=allUsers,role=READER
```

The bucket uses object ACLs, so a new file is private until the last command makes it public.
Add `--dry-run` to the rsync commands to see the file list first. gcloud sets the content type from the file
extension. Make sure that the AVIF files have `image/avif` and the WebM files `video/webm`.
When you upload new files with the same names, a browser can show the old files
until its cache expires. For a large change, use a new folder (`v7`) and change
`PRODUCT_MEDIA_URL` in `jinear-site/utils/constants.ts`.

The guide pages play the videos in `out/tutorials/` from
`https://storage.googleapis.com/jinear-b0/web-assets/guides/v2/`:

```bash
gcloud storage cp out/tutorials/*.mp4 out/tutorials/*-poster.webp gs://jinear-b0/web-assets/guides/v2/ --canned-acl=publicRead
```

For new recordings, use a new folder (`v3`) with all of the videos, and change `GUIDE_MEDIA_URL` in
`jinear-site/utils/constants.ts`. The `videoName` field of a guide in `jinear-site/content/guides/`
is the file name without the extension.

| Video | Guide |
|---|---|
| `introduction` | `get-started-with-jinear.mdx` |
| `project-workflow` | `give-each-project-its-own-workflow.mdx` |
| `custom-fields` | `add-custom-fields-to-tasks.mdx` |
| `instance-settings` | `manage-your-jinear-instance.mdx` |
