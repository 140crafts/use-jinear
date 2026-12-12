import {mkdir} from "node:fs/promises";
import {join} from "node:path";
import {bundle} from "@remotion/bundler";
import {renderMedia, renderStill, selectComposition} from "@remotion/renderer";
import {packageFile, runCommand} from "../pipelineEnvironment";
import {readPointerTracks} from "./pointerTrackFiles";
import {PRODUCT_HUNT_PUBLIC_FOLDER, PRODUCT_HUNT_VIDEOS_FOLDER} from "./productHuntFolders";
import type {FilmProps} from "./video/filmScenes";
import {FILM_STORYBOARDS} from "./video/filmStoryboards";

const FILM_CRF = 16;
const PREVIEW_FOLDER = join(PRODUCT_HUNT_VIDEOS_FOLDER, "previews");

const optionValuesOf = (commandArguments: string[], optionName: string) => {
    const optionIndex = commandArguments.indexOf(optionName);
    const optionValue = optionIndex >= 0 ? commandArguments[optionIndex + 1] ?? "" : "";
    return optionValue.split(",").map((value) => value.trim()).filter((value) => value.length > 0);
};

runCommand(async () => {
    const commandArguments = process.argv.slice(2);
    const filmNames = optionValuesOf(commandArguments, "--only");
    const previewSeconds = optionValuesOf(commandArguments, "--preview").map(Number);
    const renderScale = Number(optionValuesOf(commandArguments, "--scale")[0] ?? "1");
    const selectedStoryboards = filmNames.length > 0 ? FILM_STORYBOARDS.filter((storyboard) => filmNames.includes(storyboard.name)) : FILM_STORYBOARDS;
    const pointerTracks = await readPointerTracks();
    const serveUrl = await bundle({entryPoint: packageFile("src/productHunt/video/index.ts"), publicDir: PRODUCT_HUNT_PUBLIC_FOLDER});
    await mkdir(PRODUCT_HUNT_VIDEOS_FOLDER, {recursive: true});
    await mkdir(PREVIEW_FOLDER, {recursive: true});
    for (const storyboard of selectedStoryboards) {
        const inputProps: FilmProps = {lookName: storyboard.lookName, scenes: storyboard.scenes, pointerTracks, transitionSeconds: storyboard.transitionSeconds};
        const composition = await selectComposition({serveUrl, id: "Film", inputProps});
        if (previewSeconds.length > 0) {
            for (const seconds of previewSeconds) {
                const output = join(PREVIEW_FOLDER, `${storyboard.name}-${seconds.toFixed(1)}s.png`);
                await renderStill({composition, serveUrl, output, inputProps, frame: Math.min(composition.durationInFrames - 1, Math.round(seconds * composition.fps))});
                console.log(`Wrote ${output}.`);
            }
            continue;
        }
        const suffix = renderScale === 1 ? "" : `-${Math.round(composition.height * renderScale)}p`;
        const outputLocation = join(PRODUCT_HUNT_VIDEOS_FOLDER, `${storyboard.name}${suffix}.mp4`);
        console.log(`Rendering ${storyboard.name} (${(composition.durationInFrames / composition.fps).toFixed(1)} s).`);
        await renderMedia({
            composition, serveUrl, codec: "h264", crf: FILM_CRF, outputLocation, inputProps, scale: renderScale,
            imageFormat: "jpeg", jpegQuality: 94, concurrency: 6
        });
        console.log(`Wrote ${outputLocation}.`);
    }
});
