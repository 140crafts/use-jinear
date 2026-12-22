import {mkdir, writeFile} from "node:fs/promises";
import {join} from "node:path";
import {packageFile} from "../pipelineEnvironment";
import type {TourStep} from "./tourSteps";

export const TOUR_FOLDER = packageFile("out/tour");

interface PreviewStep {
    name: string;
    title: string;
    explanation: string;
}

const scriptSafeJsonOf = (value: unknown) => JSON.stringify(value).replace(/</g, "\\u003c");

const previewHtmlOf = (steps: PreviewStep[]) => `<!doctype html>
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
.appearance{position:fixed;top:16px;right:16px;display:flex;gap:6px}
.appearance button{border:1px solid var(--line);background:var(--surface);color:var(--text);border-radius:8px;padding:6px 12px;font:inherit;cursor:pointer}
.appearance button[aria-pressed=true]{border-color:var(--accent)}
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
<div class="appearance"><button data-appearance="light">Light</button><button data-appearance="dark">Dark</button></div>
<div class="modal" role="dialog" aria-labelledby="step-title">
<div class="top"><span class="count" id="step-count"></span><div class="progress" id="progress"></div><button class="skip" id="skip">Skip tour</button></div>
<div class="media"><video id="video" autoplay muted loop playsinline></video></div>
<div class="text"><h2 id="step-title"></h2><p id="step-explanation"></p></div>
<div class="actions"><button id="back">Back</button><button class="next" id="next">Next</button></div>
</div>
<script>
const steps = ${scriptSafeJsonOf(steps)};
let stepIndex = 0;
let appearance = new URLSearchParams(location.search).get("appearance") === "dark" ? "dark" : "light";
const video = document.getElementById("video");
const progress = document.getElementById("progress");
steps.forEach((step, index) => {
    const segment = document.createElement("button");
    segment.title = step.title;
    segment.addEventListener("click", () => show(index));
    progress.appendChild(segment);
});
const show = (index) => {
    stepIndex = Math.max(0, Math.min(steps.length - 1, index));
    const step = steps[stepIndex];
    document.body.classList.toggle("dark", appearance === "dark");
    document.querySelectorAll("[data-appearance]").forEach((button) => button.setAttribute("aria-pressed", String(button.dataset.appearance === appearance)));
    document.getElementById("step-count").textContent = (stepIndex + 1) + " of " + steps.length;
    document.getElementById("step-title").textContent = step.title;
    document.getElementById("step-explanation").textContent = step.explanation;
    [...progress.children].forEach((segment, segmentIndex) => segment.classList.toggle("done", segmentIndex <= stepIndex));
    video.poster = appearance + "/" + step.name + "-poster.webp";
    video.innerHTML = '<source src="' + appearance + "/" + step.name + '.webm" type="video/webm"><source src="' + appearance + "/" + step.name + '.mp4" type="video/mp4">';
    video.load();
    video.play().catch(() => undefined);
    document.getElementById("back").disabled = stepIndex === 0;
    document.getElementById("next").textContent = stepIndex === steps.length - 1 ? "Start using Jinear" : "Next";
};
document.getElementById("back").addEventListener("click", () => show(stepIndex - 1));
document.getElementById("next").addEventListener("click", () => show(stepIndex === steps.length - 1 ? 0 : stepIndex + 1));
document.getElementById("skip").addEventListener("click", () => show(steps.length - 1));
document.querySelectorAll("[data-appearance]").forEach((button) => button.addEventListener("click", () => { appearance = button.dataset.appearance; show(stepIndex); }));
document.addEventListener("keydown", (event) => {
    if (event.key === "ArrowRight") show(stepIndex + 1);
    if (event.key === "ArrowLeft") show(stepIndex - 1);
});
show(0);
</script>
</body>
</html>
`;

export const writeTourPreview = async (steps: TourStep[]) => {
    await mkdir(TOUR_FOLDER, {recursive: true});
    const previewSteps: PreviewStep[] = steps.map(({name, title, explanation}) => ({name, title, explanation}));
    await writeFile(join(TOUR_FOLDER, "index.html"), previewHtmlOf(previewSteps));
};
