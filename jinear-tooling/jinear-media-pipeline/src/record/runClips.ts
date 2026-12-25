import {readFile} from "node:fs/promises";
import {join} from "node:path";
import {openDemoBrowser} from "../browser/demoBrowser";
import {demoPathsOf} from "../browser/demoPaths";
import {writeImageVariants} from "../capture/imageVariants";
import {
    loadProfile,
    parsePipelineArguments,
    readSeedResult,
    requireEnvironment,
    runCommand,
    selectByName,
    SITE_ASSETS_FOLDER
} from "../pipelineEnvironment";
import {openClipApi} from "./clipApi";
import {addDemoCursor} from "./demoCursor";
import {type ClipContext, type ProductClip, productClips} from "./productClips";
import {recordScene} from "./recordScene";
import {encodeLoopingClip} from "./videoEncoding";

const SITE_CLIP_WIDTH = 2560;
const LOOP_CROSSFADE_SECONDS = 0.6;

const recordClip = async (context: ClipContext, clip: ProductClip, videosFolder: string) => {
    console.log(`Recording ${clip.name}.`);
    await clip.resetState?.(context);
    try {
        await context.api.markNotificationsAsRead();
        await clip.open(context);
        const scene = await recordScene(context.demo.page, clip.name, clip.startPoint, (performer) => clip.perform(context, performer));
        const clipFiles = await encodeLoopingClip(scene.masterFile, scene.durationSeconds, videosFolder, clip.name, SITE_CLIP_WIDTH, LOOP_CROSSFADE_SECONDS);
        const posterFileNames = await writeImageVariants(await readFile(clipFiles.posterPngFile), videosFolder, `${clip.name}-poster`);
        console.log(`  Wrote ${clip.name}.mp4, ${clip.name}.webm, ${posterFileNames.join(", ")}.`);
    } finally {
        await clip.resetState?.(context);
    }
};

runCommand(async () => {
    const pipelineArguments = parsePipelineArguments(process.argv.slice(2));
    const profile = loadProfile(pipelineArguments.profileName);
    const environment = requireEnvironment(profile, ["JINEAR_APP_URL"]);
    const seedResult = await readSeedResult(profile);
    const selectedClips = selectByName(productClips, pipelineArguments.only);
    const demo = await openDemoBrowser(environment.JINEAR_APP_URL, seedResult);
    await addDemoCursor(demo.context);
    const context: ClipContext = {demo, paths: demoPathsOf(seedResult), api: await openClipApi(seedResult, demo.login), state: new Map()};
    const videosFolder = join(SITE_ASSETS_FOLDER, "videos");
    try {
        for (const clip of selectedClips) {
            await recordClip(context, clip, videosFolder);
        }
    } finally {
        await demo.close();
    }
    console.log(`The clips are in ${videosFolder}.`);
});
