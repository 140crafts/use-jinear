import {mkdir, rm, stat} from "node:fs/promises";
import {join} from "node:path";
import {bundle} from "@remotion/bundler";
import {renderMedia, selectComposition} from "@remotion/renderer";
import {packageFile, runCommand} from "../pipelineEnvironment";
import {runFfmpeg} from "../record/videoEncoding";
import {readPointerTracks} from "./pointerTrackFiles";
import {PRODUCT_HUNT_FOLDER, PRODUCT_HUNT_PUBLIC_FOLDER} from "./productHuntFolders";
import type {GalleryMotionProps} from "./video/GallerySlide";
import type {LookName} from "./video/looks";
import {THEME_STRIPES_LOOP_SECONDS} from "./video/Visuals";
import type {RecordingPlayback} from "./video/RecordingFrame";

interface GalleryMotion {
    slideId: string;
    playback?: RecordingPlayback;
    seconds: number;
    visualStartSeconds?: number;
}

const GALLERY_MOTIONS: GalleryMotion[] = [
    {slideId: "02-boards", playback: {recording: "board-drag"}, seconds: 8.2},
    {slideId: "03-task", playback: {recording: "task-open"}, seconds: 10.5},
    {slideId: "04-calendar", playback: {recording: "calendar-drag"}, seconds: 6},
    {slideId: "05-notes", playback: {recording: "note-edit", playbackRate: 1.5}, seconds: 9},
    {slideId: "06-files", playback: {recording: "files-upload", playbackRate: 1.4}, seconds: 9},
    {slideId: "07-agents", seconds: 12, visualStartSeconds: 1.4},
    {slideId: "08-self-host", seconds: 7.5},
    {slideId: "09-themes", seconds: THEME_STRIPES_LOOP_SECONDS},
    {slideId: "10-search", playback: {recording: "search", zoom: 1}, seconds: 6}
];

const ALL_LOOK_NAMES: LookName[] = ["paper", "studio", "cream", "ember", "night"];
const GALLERY_MOTION_FOLDER = join(PRODUCT_HUNT_FOLDER, "gallery-motion");
const GIF_FRAMES_PER_SECOND = 12;
const GIF_WIDTH = 1270;

const optionValuesOf = (commandArguments: string[], optionName: string) => {
    const optionIndex = commandArguments.indexOf(optionName);
    const optionValue = optionIndex >= 0 ? commandArguments[optionIndex + 1] ?? "" : "";
    return optionValue.split(",").map((value) => value.trim()).filter((value) => value.length > 0);
};

const WALLPAPER_LOOK_NAMES: LookName[] = ["studio"];

const gifFilterOf = (lookName: LookName) => {
    const palette = WALLPAPER_LOOK_NAMES.includes(lookName) ? {colors: 256, statsMode: "full", bayerScale: 3} : {colors: 160, statsMode: "diff", bayerScale: 5};
    return `fps=${GIF_FRAMES_PER_SECOND},scale=${GIF_WIDTH}:-1:flags=lanczos,split[frames][paletteFrames];`
        + `[paletteFrames]palettegen=max_colors=${palette.colors}:stats_mode=${palette.statsMode}[palette];[frames][palette]paletteuse=dither=bayer:bayer_scale=${palette.bayerScale}:diff_mode=rectangle`;
};

const renderGalleryMotionVideo = async (serveUrl: string, inputProps: GalleryMotionProps, outputLocation: string, scale: number) => {
    const composition = await selectComposition({serveUrl, id: "GalleryMotion", inputProps});
    await renderMedia({composition, serveUrl, codec: "h264", crf: 17, outputLocation, inputProps, scale, imageFormat: "jpeg", jpegQuality: 94, concurrency: 6});
};

const writeGifWithFixedCamera = async (serveUrl: string, inputProps: GalleryMotionProps, videoFile: string, gifFile: string) => {
    if (!inputProps.playback) {
        await runFfmpeg(["-i", videoFile, "-filter_complex", gifFilterOf(inputProps.lookName), "-loop", "0", gifFile]);
        return;
    }
    const fixedCameraVideoFile = videoFile.replace(/\.mp4$/, ".fixed-camera.mp4");
    await renderGalleryMotionVideo(serveUrl, {...inputProps, playback: {...inputProps.playback, fixedCamera: true}}, fixedCameraVideoFile, 1);
    await runFfmpeg(["-i", fixedCameraVideoFile, "-filter_complex", gifFilterOf(inputProps.lookName), "-loop", "0", gifFile]);
    await rm(fixedCameraVideoFile);
};

runCommand(async () => {
    const commandArguments = process.argv.slice(2);
    const lookNames = optionValuesOf(commandArguments, "--look") as LookName[];
    const slideIds = optionValuesOf(commandArguments, "--slide");
    const gifOnly = commandArguments.includes("--gif-only");
    const selectedLookNames = lookNames.length > 0 ? lookNames : ALL_LOOK_NAMES;
    const selectedMotions = slideIds.length > 0 ? GALLERY_MOTIONS.filter((motion) => slideIds.some((slideId) => motion.slideId.includes(slideId))) : GALLERY_MOTIONS;
    const pointerTracks = await readPointerTracks();
    const serveUrl = await bundle({entryPoint: packageFile("src/productHunt/video/index.ts"), publicDir: PRODUCT_HUNT_PUBLIC_FOLDER});
    for (const lookName of selectedLookNames) {
        const lookFolder = join(GALLERY_MOTION_FOLDER, lookName);
        await mkdir(lookFolder, {recursive: true});
        for (const motion of selectedMotions) {
            const inputProps: GalleryMotionProps = {lookName, slideId: motion.slideId, playback: motion.playback, seconds: motion.seconds, visualStartSeconds: motion.visualStartSeconds, pointerTracks};
            const videoFile = join(lookFolder, `${motion.slideId}.mp4`);
            if (!gifOnly) {
                await renderGalleryMotionVideo(serveUrl, inputProps, videoFile, 2);
            }
            const gifFile = join(lookFolder, `${motion.slideId}.gif`);
            await writeGifWithFixedCamera(serveUrl, inputProps, videoFile, gifFile);
            const gifMegabytes = (await stat(gifFile)).size / 1_000_000;
            console.log(`Wrote ${videoFile} and ${gifFile} (${gifMegabytes.toFixed(1)} MB).`);
        }
    }
});
