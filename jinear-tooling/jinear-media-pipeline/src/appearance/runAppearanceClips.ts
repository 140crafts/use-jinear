import {mkdir, readFile} from "node:fs/promises";
import {join} from "node:path";
import {type DemoBrowser, type DemoBrowserOptions, openDemoBrowser} from "../browser/demoBrowser";
import {writeImageVariants} from "../capture/imageVariants";
import {
    type FullSeedResult,
    loadProfile,
    packageFile,
    parsePipelineArguments,
    readSeedResult,
    requireEnvironment,
    runCommand,
    selectByName,
    SITE_ASSETS_FOLDER
} from "../pipelineEnvironment";
import {encodeLoopingClip, encodeStillSequenceClip, type LoopingClipFiles, type StillTransition} from "../record/videoEncoding";
import {type BoardStills, captureThemeStills, recordPointerScene} from "./boardScenes";
import {addMirroredPointer} from "./mirroredPointer";
import {captureFontStills, NOTE_SCENE_DEVICE_SCALE_FACTOR, NOTE_SCENE_VIEWPORT, type NoteStills} from "./noteScene";

type AppearanceScene = "themes" | "fonts" | "pointer";

interface AppearanceClip {
    name: string;
    scene: AppearanceScene;
}

interface StillSequence {
    stills: string[];
    holdSeconds: number;
    transition: StillTransition;
}

const CLIP_SIZE = 960;
const POSTER_WIDTHS = [480, 960];
const BOARD_SCENE_DEVICE_SCALE_FACTOR = 5;
const POINTER_LOOP_CROSSFADE_SECONDS = 0.3;
const THEME_HOLD_SECONDS = 1.7;
const THEME_FADE: StillTransition = {kind: "fade", seconds: 0.45};
const FONT_CUT_HOLD_SECONDS = 1.3;
const FONT_FADE_HOLD_SECONDS = 1.6;
const FONT_FADE: StillTransition = {kind: "fade", seconds: 0.3};
const CUT: StillTransition = {kind: "cut"};

const APPEARANCE_CLIPS: AppearanceClip[] = [
    {name: "themes", scene: "themes"},
    {name: "themes-labeled", scene: "themes"},
    {name: "themes-sidebar", scene: "themes"},
    {name: "fonts", scene: "fonts"},
    {name: "fonts-labeled", scene: "fonts"},
    {name: "fonts-fade", scene: "fonts"},
    {name: "fonts-text", scene: "fonts"},
    {name: "pointer", scene: "pointer"},
    {name: "pointer-labeled", scene: "pointer"}
];

const themeSequenceOf = (stills: BoardStills): Record<string, StillSequence> => ({
    "themes": {stills: stills.card, holdSeconds: THEME_HOLD_SECONDS, transition: THEME_FADE},
    "themes-labeled": {stills: stills.cardLabeled, holdSeconds: THEME_HOLD_SECONDS, transition: THEME_FADE},
    "themes-sidebar": {stills: stills.sidebar, holdSeconds: THEME_HOLD_SECONDS, transition: THEME_FADE}
});

const fontSequenceOf = (stills: NoteStills): Record<string, StillSequence> => ({
    "fonts": {stills: stills.titleAndText, holdSeconds: FONT_CUT_HOLD_SECONDS, transition: CUT},
    "fonts-labeled": {stills: stills.titleAndTextLabeled, holdSeconds: FONT_CUT_HOLD_SECONDS, transition: CUT},
    "fonts-fade": {stills: stills.titleAndText, holdSeconds: FONT_FADE_HOLD_SECONDS, transition: FONT_FADE},
    "fonts-text": {stills: stills.text, holdSeconds: FONT_CUT_HOLD_SECONDS, transition: CUT}
});

const writePoster = async (clipFiles: LoopingClipFiles, videosFolder: string, name: string) => {
    const posterFileNames = await writeImageVariants(await readFile(clipFiles.posterPngFile), videosFolder, `${name}-poster`, POSTER_WIDTHS);
    console.log(`  Wrote ${name}.mp4, ${name}.webm, ${posterFileNames.join(", ")}.`);
};

const encodeSequences = async (sequences: Record<string, StillSequence>, clips: AppearanceClip[], videosFolder: string) => {
    for (const clip of clips) {
        const sequence = sequences[clip.name];
        const clipFiles = await encodeStillSequenceClip(sequence.stills, sequence.holdSeconds, sequence.transition, CLIP_SIZE, videosFolder, clip.name);
        await writePoster(clipFiles, videosFolder, clip.name);
    }
};

const withDemoBrowser = async (appUrl: string, seedResult: FullSeedResult, options: DemoBrowserOptions, work: (demo: DemoBrowser) => Promise<void>) => {
    const demo = await openDemoBrowser(appUrl, seedResult, undefined, options);
    try {
        await work(demo);
    } finally {
        await demo.close();
    }
};

const makeThemeClips = (appUrl: string, seedResult: FullSeedResult, clips: AppearanceClip[], stillsFolder: string, videosFolder: string) =>
    withDemoBrowser(appUrl, seedResult, {deviceScaleFactor: BOARD_SCENE_DEVICE_SCALE_FACTOR}, async (demo) => {
        const stills = await captureThemeStills(demo, stillsFolder);
        await encodeSequences(themeSequenceOf(stills), clips, videosFolder);
    });

const makeFontClips = (appUrl: string, seedResult: FullSeedResult, clips: AppearanceClip[], stillsFolder: string, videosFolder: string) =>
    withDemoBrowser(appUrl, seedResult, {viewport: NOTE_SCENE_VIEWPORT, deviceScaleFactor: NOTE_SCENE_DEVICE_SCALE_FACTOR}, async (demo) => {
        const stills = await captureFontStills(demo, stillsFolder);
        await encodeSequences(fontSequenceOf(stills), clips, videosFolder);
    });

const makePointerClips = (appUrl: string, seedResult: FullSeedResult, clips: AppearanceClip[], videosFolder: string) =>
    withDemoBrowser(appUrl, seedResult, {deviceScaleFactor: BOARD_SCENE_DEVICE_SCALE_FACTOR}, async (demo) => {
        await addMirroredPointer(demo.context);
        for (const clip of clips) {
            console.log(`  Recording ${clip.name}.`);
            const scene = await recordPointerScene(demo, clip.name, clip.name.endsWith("-labeled"));
            const clipFiles = await encodeLoopingClip(scene.masterFile, scene.durationSeconds, videosFolder, clip.name, CLIP_SIZE, POINTER_LOOP_CROSSFADE_SECONDS);
            await writePoster(clipFiles, videosFolder, clip.name);
        }
    });

const clipsOfScene = (clips: AppearanceClip[], scene: AppearanceScene) => clips.filter((clip) => clip.scene === scene);

runCommand(async () => {
    const pipelineArguments = parsePipelineArguments(process.argv.slice(2));
    const profile = loadProfile(pipelineArguments.profileName);
    const environment = requireEnvironment(profile, ["JINEAR_APP_URL"]);
    const seedResult = await readSeedResult(profile);
    const selectedClips = selectByName(APPEARANCE_CLIPS, pipelineArguments.only);
    const videosFolder = join(SITE_ASSETS_FOLDER, "videos");
    const stillsFolder = packageFile("out/recordings/appearance-stills");
    await mkdir(stillsFolder, {recursive: true});
    const themeClips = clipsOfScene(selectedClips, "themes");
    const fontClips = clipsOfScene(selectedClips, "fonts");
    const pointerClips = clipsOfScene(selectedClips, "pointer");
    if (themeClips.length > 0) {
        console.log("Taking the theme stills.");
        await makeThemeClips(environment.JINEAR_APP_URL, seedResult, themeClips, stillsFolder, videosFolder);
    }
    if (fontClips.length > 0) {
        console.log("Taking the font stills.");
        await makeFontClips(environment.JINEAR_APP_URL, seedResult, fontClips, stillsFolder, videosFolder);
    }
    if (pointerClips.length > 0) {
        console.log("Recording the pointer clips.");
        await makePointerClips(environment.JINEAR_APP_URL, seedResult, pointerClips, videosFolder);
    }
    console.log(`The clips are in ${videosFolder}.`);
});
