import {mkdir} from "node:fs/promises";
import {join} from "node:path";
import {demoLoginOf, openDemoBrowser} from "../browser/demoBrowser";
import {demoPathsOf} from "../browser/demoPaths";
import {
    loadProfile,
    OUT_FOLDER,
    parsePipelineArguments,
    readSeedResult,
    requireEnvironment,
    runCommand,
    selectByName
} from "../pipelineEnvironment";
import {type ClipApi, openClipApi} from "../record/clipApi";
import {addDemoCursor, CURSOR_SVG, FINGER_SVG} from "../record/demoCursor";
import {createPerformer} from "../record/performer";
import {recordingFolderOf, recordScene} from "../record/recordScene";
import {encodeLoopingClip, joinVideoScenes, type RecordedScene} from "../record/videoEncoding";
import type {PersonRole} from "../seed/scenario";
import type {BlogClip, BlogClipContext, BlogClipScene, SceneDevice} from "./blogClip";
import {blogClips} from "./blogClips";

const CHECK_FLAG = "--check";
const CHECK_PLAYBACK_RATE = 1;
const CLIP_WIDTH = 1920;
const CLIP_HEIGHT = 1200;
const SCENE_CROSSFADE_SECONDS = 0.4;
const LOOP_CROSSFADE_SECONDS = 0.6;
const DEVICE_SCALE_FACTOR = 2;
const VIEWPORT_BY_DEVICE: Record<SceneDevice, {width: number; height: number}> = {
    computer: {width: 1184, height: 740},
    phone: {width: 390, height: 720}
};
const CURSOR_BY_DEVICE: Record<SceneDevice, string> = {computer: CURSOR_SVG, phone: FINGER_SVG};

const recordClipScene = async (context: BlogClipContext, appUrl: string, scene: BlogClipScene, sceneName: string, isCheck: boolean): Promise<RecordedScene | null> => {
    const demo = await openDemoBrowser(appUrl, context.seedResult, demoLoginOf(context.seedResult, scene.login), {
        viewport: VIEWPORT_BY_DEVICE[scene.device],
        deviceScaleFactor: DEVICE_SCALE_FACTOR
    });
    const sceneContext = {...context, demo};
    try {
        await addDemoCursor(demo.context, CURSOR_BY_DEVICE[scene.device]);
        await scene.open(sceneContext);
        if (!isCheck) {
            return await recordScene(demo.page, sceneName, scene.startPoint, (performer) => scene.perform(sceneContext, performer));
        }
        await demo.page.mouse.move(scene.startPoint.x, scene.startPoint.y);
        await scene.perform(sceneContext, createPerformer(demo.page, CHECK_PLAYBACK_RATE, scene.startPoint));
        return null;
    } catch (error) {
        const screenshotFile = join(OUT_FOLDER, "blog-check", `${sceneName}.png`);
        await demo.page.screenshot({path: screenshotFile});
        console.error(`  ${sceneName} failed. The page is in ${screenshotFile}.`);
        throw error;
    } finally {
        await demo.close();
    }
};

const recordClip = async (context: BlogClipContext, appUrl: string, clip: BlogClip, videosFolder: string, isCheck: boolean) => {
    console.log(`${isCheck ? "Checking" : "Recording"} ${clip.name}.`);
    await clip.resetState?.(context);
    try {
        await clip.prepare?.(context);
        const recordedScenes: RecordedScene[] = [];
        for (const [index, scene] of clip.scenes.entries()) {
            const recordedScene = await recordClipScene(context, appUrl, scene, `blog-${clip.name}-${index + 1}`, isCheck);
            if (recordedScene) {
                recordedScenes.push(recordedScene);
            }
        }
        if (isCheck) {
            return;
        }
        const joinedFile = join(recordingFolderOf(`blog-${clip.name}`), "joined.mp4");
        const joinedVideo = await joinVideoScenes(recordedScenes, joinedFile, CLIP_WIDTH, CLIP_HEIGHT, SCENE_CROSSFADE_SECONDS);
        await encodeLoopingClip(joinedVideo.masterFile, joinedVideo.durationSeconds, videosFolder, clip.name, CLIP_WIDTH, LOOP_CROSSFADE_SECONDS);
        console.log(`  Wrote ${clip.name}.mp4, ${clip.name}.webm and ${clip.name}-poster.png (${joinedVideo.durationSeconds.toFixed(1)} s).`);
    } finally {
        await clip.resetState?.(context);
    }
};

runCommand(async () => {
    const commandArguments = process.argv.slice(2);
    const isCheck = commandArguments.includes(CHECK_FLAG);
    const pipelineArguments = parsePipelineArguments(commandArguments);
    const profile = loadProfile(pipelineArguments.profileName);
    const environment = requireEnvironment(profile, ["JINEAR_APP_URL"]);
    const seedResult = await readSeedResult(profile);
    const selectedClips = selectByName(blogClips, pipelineArguments.only);
    const apisByRole = new Map<PersonRole, Promise<ClipApi>>();
    const apiOf = (role: PersonRole) => {
        const openedApi = apisByRole.get(role) ?? openClipApi(seedResult, demoLoginOf(seedResult, role));
        apisByRole.set(role, openedApi);
        return openedApi;
    };
    const context: BlogClipContext = {profile, seedResult, paths: demoPathsOf(seedResult), apiOf, state: new Map()};
    const videosFolder = join(OUT_FOLDER, "blog");
    await mkdir(join(OUT_FOLDER, "blog-check"), {recursive: true});
    for (const clip of selectedClips) {
        await recordClip(context, environment.JINEAR_APP_URL, clip, videosFolder, isCheck);
    }
    console.log(isCheck ? "All selected clips work." : `The clips are in ${videosFolder}.`);
});
