import {mkdir, writeFile} from "node:fs/promises";
import {join} from "node:path";
import {packageFile} from "../pipelineEnvironment";
import type {TourManifest} from "./tourManifest";

export const TOUR_FOLDER = packageFile("out/tour");

const PREVIEW_LABELS = {
    en: {stepCount: "{step} of {total}", skip: "Skip tour", back: "Back", next: "Next", finish: "Start using Jinear"},
    tr: {stepCount: "{step} / {total}", skip: "Turu geç", back: "Geri", next: "İleri", finish: "Jinear'ı kullanmaya başla"}
};

const scriptSafeJsonOf = (value: unknown) => JSON.stringify(value).replace(/</g, "\\u003c");

const previewHtmlOf = (manifest: TourManifest) => `<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Jinear tour preview</title>
<style>
:root{--page:#e9e8e4;--surface:#fff;--sunk:#f4f3f0;--line:#e4e2dd;--text:#1c1a16;--muted:#6b665c;--accent:#f26b1d;--on-accent:#fff}
body.dark{--page:#0d0d0f;--surface:#1b1b1f;--sunk:#141417;--line:#2c2c31;--text:#ececef;--muted:#9d9da6;--accent:#f26b1d;--on-accent:#fff}
*{box-sizing:border-box}
body{margin:0;min-height:100vh;display:flex;align-items:center;justify-content:center;background:var(--page);color:var(--text);font:14px/1.5 Inter,-apple-system,"Segoe UI",sans-serif;padding:24px}
.switches{position:fixed;top:16px;right:16px;display:flex;gap:6px}
.switches button{border:1px solid var(--line);background:var(--surface);color:var(--text);border-radius:8px;padding:6px 12px;font:inherit;cursor:pointer}
.switches button[aria-pressed=true]{border-color:var(--accent)}
.modal{width:min(920px,100%);background:var(--surface);border:1px solid var(--line);border-radius:16px;box-shadow:0 30px 80px rgba(0,0,0,.18);overflow:hidden}
.top{display:flex;align-items:center;gap:16px;padding:14px 20px;border-bottom:1px solid var(--line)}
.count{color:var(--muted);white-space:nowrap}
.progress{flex:1;display:flex;gap:4px}
.progress button{flex:1;height:6px;border:0;border-radius:3px;background:var(--line);cursor:pointer;padding:0}
.progress button.done{background:var(--accent)}
.skip{border:0;background:none;color:var(--muted);font:inherit;cursor:pointer}
.media{background:var(--sunk);aspect-ratio:16/10}
.media video{display:block;width:100%;height:100%}
.text{padding:18px 24px 4px}
.text h2{margin:0 0 6px;font-size:1.35rem}
.text p{margin:0;color:var(--muted);max-width:68ch}
.actions{display:flex;justify-content:flex-end;gap:8px;padding:16px 20px 20px}
.actions button{border:1px solid var(--line);background:var(--surface);color:var(--text);border-radius:8px;padding:8px 16px;font:inherit;cursor:pointer}
.actions .next{background:var(--accent);border-color:var(--accent);color:var(--on-accent)}
.actions button:disabled{opacity:.4;cursor:default}
</style>
</head>
<body>
<div class="switches"><button data-appearance="light">Light</button><button data-appearance="dark">Dark</button><button data-language="en">EN</button><button data-language="tr">TR</button></div>
<div class="modal" role="dialog" aria-labelledby="step-title">
<div class="top"><span class="count" id="step-count"></span><div class="progress" id="progress"></div><button class="skip" id="skip">Skip tour</button></div>
<div class="media"><video id="video" autoplay muted loop playsinline crossorigin="anonymous"></video></div>
<div class="text"><h2 id="step-title"></h2><p id="step-explanation"></p></div>
<div class="actions"><button id="back">Back</button><button class="next" id="next">Next</button></div>
</div>
<script>
const manifest = ${scriptSafeJsonOf(manifest)};
const labels = ${scriptSafeJsonOf(PREVIEW_LABELS)};
const steps = manifest.steps;
const query = new URLSearchParams(location.search);
let stepIndex = 0;
let appearance = query.get("appearance") === "dark" ? "dark" : "light";
let language = query.get("language") === "tr" ? "tr" : "en";
const video = document.getElementById("video");
const progress = document.getElementById("progress");
steps.forEach((step, index) => {
    const segment = document.createElement("button");
    segment.title = step.title.en;
    segment.addEventListener("click", () => show(index));
    progress.appendChild(segment);
});
const showSubtitlesOfLanguage = () => {
    [...video.textTracks].forEach((textTrack) => {
        const mode = textTrack.language === language ? "showing" : "disabled";
        if (textTrack.mode !== mode) textTrack.mode = mode;
    });
};
video.addEventListener("loadedmetadata", showSubtitlesOfLanguage);
video.textTracks.addEventListener("change", showSubtitlesOfLanguage);
const show = (index) => {
    stepIndex = Math.max(0, Math.min(steps.length - 1, index));
    const step = steps[stepIndex];
    const media = step.media[appearance];
    const text = labels[language];
    document.documentElement.lang = language;
    document.body.classList.toggle("dark", appearance === "dark");
    document.querySelectorAll("[data-appearance]").forEach((button) => button.setAttribute("aria-pressed", String(button.dataset.appearance === appearance)));
    document.querySelectorAll("[data-language]").forEach((button) => button.setAttribute("aria-pressed", String(button.dataset.language === language)));
    document.getElementById("step-count").textContent = text.stepCount.replace("{step}", stepIndex + 1).replace("{total}", steps.length);
    document.getElementById("step-title").textContent = step.title[language];
    document.getElementById("step-explanation").textContent = step.explanation[language];
    document.getElementById("skip").textContent = text.skip;
    document.getElementById("back").textContent = text.back;
    [...progress.children].forEach((segment, segmentIndex) => segment.classList.toggle("done", segmentIndex <= stepIndex));
    video.poster = media.poster;
    video.replaceChildren();
    [["webm", "video/webm"], ["mp4", "video/mp4"]].forEach(([format, type]) => {
        const source = document.createElement("source");
        source.src = media[format];
        source.type = type;
        video.appendChild(source);
    });
    manifest.languages.forEach((trackLanguage) => {
        const track = document.createElement("track");
        track.kind = "subtitles";
        track.srclang = trackLanguage;
        track.label = trackLanguage.toUpperCase();
        track.src = media.subtitles[trackLanguage];
        track.default = trackLanguage === language;
        video.appendChild(track);
    });
    video.load();
    showSubtitlesOfLanguage();
    video.play().catch(() => undefined);
    document.getElementById("back").disabled = stepIndex === 0;
    document.getElementById("next").textContent = stepIndex === steps.length - 1 ? text.finish : text.next;
};
document.getElementById("back").addEventListener("click", () => show(stepIndex - 1));
document.getElementById("next").addEventListener("click", () => show(stepIndex === steps.length - 1 ? 0 : stepIndex + 1));
document.getElementById("skip").addEventListener("click", () => show(steps.length - 1));
document.querySelectorAll("[data-appearance]").forEach((button) => button.addEventListener("click", () => { appearance = button.dataset.appearance; show(stepIndex); }));
document.querySelectorAll("[data-language]").forEach((button) => button.addEventListener("click", () => { language = button.dataset.language; show(stepIndex); }));
document.addEventListener("keydown", (event) => {
    if (event.key === "ArrowRight") show(stepIndex + 1);
    if (event.key === "ArrowLeft") show(stepIndex - 1);
});
show(0);
</script>
</body>
</html>
`;

export const writeTourPreview = async (manifest: TourManifest) => {
    await mkdir(TOUR_FOLDER, {recursive: true});
    await writeFile(join(TOUR_FOLDER, "index.html"), previewHtmlOf(manifest));
};
