import {existsSync} from "node:fs";
import {readdir, stat, writeFile} from "node:fs/promises";
import {join, relative} from "node:path";
import {runCommand} from "../pipelineEnvironment";
import {PRODUCT_HUNT_FOLDER, PRODUCT_HUNT_GALLERY_FOLDER, PRODUCT_HUNT_THUMBNAILS_FOLDER, PRODUCT_HUNT_VIDEOS_FOLDER} from "./productHuntFolders";
import {FEATURE_ORDER_NOTE, PRODUCT_HUNT_BUNDLES} from "./productHuntBundles";
import {FILM_STORYBOARDS} from "./video/filmStoryboards";
import {SLIDES} from "./video/slides";

const LOOK_DESCRIPTIONS: Record<string, string> = {
    studio: "Studio: an Apple-like look. White page, large centred titles, a gradient phrase, the app in a window on a soft wallpaper.",
    paper: "Paper: the jinear-site look. White page, system font, grey second line.",
    cream: "Cream: the og.png look. Warm off-white, Hanken Grotesk, orange accent, mono eyebrow.",
    ember: "Ember: the tutorial thumbnail look. Brand orange background, white type.",
    night: "Night: a dark, Linear-like look. Dark app theme, glow, mono eyebrow."
};

const GALLERY_MOTION_FOLDER = join(PRODUCT_HUNT_FOLDER, "gallery-motion");
const VIDEO_POSTER_SECONDS = 9;

const relativeFile = (file: string) => relative(PRODUCT_HUNT_FOLDER, file);

const megabytesOf = async (file: string) => `${((await stat(file)).size / 1_000_000).toFixed(1)} MB`;

const escapeHtml = (text: string) => text.replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;");

const filesIn = async (folder: string, extension: string) =>
    existsSync(folder) ? (await readdir(folder)).filter((fileName) => fileName.endsWith(extension)).sort() : [];

const thumbnailSection = async () => {
    const pngNames = await filesIn(PRODUCT_HUNT_THUMBNAILS_FOLDER, ".png");
    const gifNames = await filesIn(PRODUCT_HUNT_THUMBNAILS_FOLDER, ".gif");
    const tiles = [...gifNames, ...pngNames].map((fileName) => {
        const file = join(PRODUCT_HUNT_THUMBNAILS_FOLDER, fileName);
        return `<figure class="thumb"><a href="${relativeFile(file)}"><img src="${relativeFile(file)}" width="120" height="120"></a><figcaption>${fileName}</figcaption></figure>`;
    });
    return `<section id="thumbnails"><h2>Thumbnails (240 x 240)</h2><p>The GIFs move on Product Hunt. Product Hunt shows the thumbnail small, so the single letter reads best in lists.</p><div class="row">${tiles.join("")}</div></section>`;
};

const gallerySection = async () => {
    const lookFolders = existsSync(PRODUCT_HUNT_GALLERY_FOLDER) ? (await readdir(PRODUCT_HUNT_GALLERY_FOLDER)).filter((name) => LOOK_DESCRIPTIONS[name]) : [];
    const lookBlocks = await Promise.all(Object.keys(LOOK_DESCRIPTIONS).filter((lookName) => lookFolders.includes(lookName)).map(async (lookName) => {
        const lookFolder = join(PRODUCT_HUNT_GALLERY_FOLDER, lookName);
        const images = SLIDES.filter((slide) => existsSync(join(lookFolder, `${slide.id}.png`))).map((slide) => {
            const smallFile = join(lookFolder, `${slide.id}.png`);
            const largeFile = join(lookFolder, `${slide.id}-2540x1520.png`);
            return `<figure><a href="${relativeFile(largeFile)}"><img loading="lazy" src="${relativeFile(smallFile)}"></a><figcaption>${lookName}/${slide.id}</figcaption></figure>`;
        });
        return `<h3 id="gallery-${lookName}">${escapeHtml(LOOK_DESCRIPTIONS[lookName])}</h3><div class="grid">${images.join("")}</div>`;
    }));
    return `<section id="gallery"><h2>Gallery images (1270 x 760, and 2540 x 1520 behind each click)</h2>${lookBlocks.join("")}</section>`;
};

const galleryMotionSection = async () => {
    const lookNames = Object.keys(LOOK_DESCRIPTIONS).filter((lookName) => existsSync(join(GALLERY_MOTION_FOLDER, lookName)));
    const lookBlocks = await Promise.all(lookNames.map(async (lookName) => {
        const lookFolder = join(GALLERY_MOTION_FOLDER, lookName);
        const gifNames = await filesIn(lookFolder, ".gif");
        const tiles = await Promise.all(gifNames.map(async (gifName) => {
            const gifFile = join(lookFolder, gifName);
            const videoFile = gifFile.replace(/\.gif$/, ".mp4");
            return `<figure><video src="${relativeFile(videoFile)}" autoplay muted loop playsinline></video><figcaption>${lookName}/${gifName} (GIF ${await megabytesOf(gifFile)}) <a href="${relativeFile(gifFile)}">gif</a> <a href="${relativeFile(videoFile)}">mp4</a></figcaption></figure>`;
        }));
        return `<h3>${escapeHtml(LOOK_DESCRIPTIONS[lookName])}</h3><div class="grid">${tiles.join("")}</div>`;
    }));
    return `<section id="motion"><h2>Moving gallery images (GIF for Product Hunt, MP4 for social)</h2><p>Product Hunt plays a GIF in the gallery. The preview here plays the MP4 so the page stays fast.</p>${lookBlocks.join("")}</section>`;
};

const videoSection = async () => {
    const storyboardOrderOf = (videoName: string) => FILM_STORYBOARDS.findIndex((storyboard) => videoName.startsWith(storyboard.name));
    const videoNames = (await filesIn(PRODUCT_HUNT_VIDEOS_FOLDER, ".mp4")).sort((first, second) => storyboardOrderOf(first) - storyboardOrderOf(second));
    const tiles = await Promise.all(videoNames.map(async (videoName) => {
        const videoFile = join(PRODUCT_HUNT_VIDEOS_FOLDER, videoName);
        const storyboard = FILM_STORYBOARDS.find((candidate) => videoName.startsWith(candidate.name));
        const seconds = storyboard ? storyboard.scenes.reduce((total, scene) => total + scene.seconds, 0) - storyboard.transitionSeconds * (storyboard.scenes.length - 1) : 0;
        return `<figure class="video"><video src="${relativeFile(videoFile)}#t=${VIDEO_POSTER_SECONDS}" controls preload="metadata"></video><figcaption>${videoName} (${seconds.toFixed(0)} s, ${await megabytesOf(videoFile)})</figcaption></figure>`;
    }));
    return `<section id="videos"><h2>Videos (1920 x 1080, silent)</h2><p>For the Product Hunt video slot, upload to YouTube and paste the link. Add a music track in YouTube Studio or your editor.</p><div class="grid two">${tiles.join("")}</div></section>`;
};

const bundleSection = () => {
    const bundleBlocks = PRODUCT_HUNT_BUNDLES.map((productHuntBundle) => {
        const items = productHuntBundle.items.map((item) => `<li><code>${escapeHtml(item)}</code></li>`).join("");
        return `<article class="bundle"><h3>${escapeHtml(productHuntBundle.name)}</h3><p>${escapeHtml(productHuntBundle.why)}</p><ol>${items}</ol></article>`;
    });
    const orderParagraphs = FEATURE_ORDER_NOTE.map((paragraph) => `<li>${escapeHtml(paragraph)}</li>`).join("");
    return `<section id="bundles"><h2>Suggested sets</h2><p>Each set is a thumbnail, a video and the gallery in order. The paths are relative to this folder.</p><h3>Feature order</h3><ul>${orderParagraphs}</ul>${bundleBlocks.join("")}</section>`;
};

const PAGE_STYLE = `
body { font: 15px/1.5 -apple-system, BlinkMacSystemFont, "SF Pro Text", Inter, sans-serif; margin: 0; color: #1d1d1f; background: #fafafa; }
header { padding: 32px 40px 8px; } h1 { margin: 0 0 6px; font-size: 28px; letter-spacing: -0.02em; }
nav a { margin-right: 14px; color: #0066cc; text-decoration: none; }
section { padding: 16px 40px 32px; border-top: 1px solid #e5e5e5; }
h2 { font-size: 21px; letter-spacing: -0.01em; } h3 { font-size: 16px; margin: 26px 0 10px; color: #424245; }
.grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(380px, 1fr)); gap: 16px; }
.grid.two { grid-template-columns: repeat(auto-fill, minmax(560px, 1fr)); }
figure { margin: 0; } figure img, figure video { width: 100%; display: block; border-radius: 8px; border: 1px solid #e5e5e5; background: #fff; }
figcaption { font-size: 12px; color: #6e6e73; margin-top: 6px; } figcaption a { color: #0066cc; }
.row { display: flex; flex-wrap: wrap; gap: 18px; } .thumb img { width: 120px; height: 120px; }
.bundle { background: #fff; border: 1px solid #e5e5e5; border-radius: 12px; padding: 4px 20px 12px; margin-bottom: 14px; }
.bundle ol { padding-left: 20px; } code { font-size: 12.5px; }
`;

const groupingsMarkdown = () => {
    const bundleBlocks = PRODUCT_HUNT_BUNDLES.map((productHuntBundle) => {
        const items = productHuntBundle.items.map((item, itemIndex) => `${itemIndex + 1}. \`${item}\``).join("\n");
        return `## ${productHuntBundle.name}\n\n${productHuntBundle.why}\n\n${items}\n`;
    });
    const orderLines = FEATURE_ORDER_NOTE.map((paragraph) => `- ${paragraph}`).join("\n");
    return `# Suggested Product Hunt sets\n\nEach set lists the thumbnail, the video and the gallery in upload order. Paths are relative to this folder. Open index.html to see all the files. Upload each video to YouTube and paste the link.\n\n## Feature order\n\n${orderLines}\n\n${bundleBlocks.join("\n")}`;
};

runCommand(async () => {
    await writeFile(join(PRODUCT_HUNT_FOLDER, "GROUPINGS.md"), groupingsMarkdown());
    const sections = [bundleSection(), await thumbnailSection(), await videoSection(), await galleryMotionSection(), await gallerySection()];
    const page = `<!DOCTYPE html><html lang="en"><head><meta charset="utf-8"><title>Jinear Product Hunt media</title><style>${PAGE_STYLE}</style></head><body>
<header><h1>Jinear Product Hunt media</h1><p>Made on ${new Date().toLocaleDateString("en-CA")} from the Brightwave demo workspace on the test instance. Product Hunt sizes: thumbnail 240 x 240, gallery 1270 x 760, video as a YouTube link.</p>
<nav><a href="#bundles">Sets</a><a href="#thumbnails">Thumbnails</a><a href="#videos">Videos</a><a href="#motion">Moving gallery</a><a href="#gallery">Gallery</a></nav></header>
${sections.join("\n")}
</body></html>`;
    const indexFile = join(PRODUCT_HUNT_FOLDER, "index.html");
    await writeFile(indexFile, page);
    console.log(`Wrote ${indexFile}.`);
});
