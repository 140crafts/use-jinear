import {copyFile, mkdir, writeFile} from "node:fs/promises";
import {join} from "node:path";
import {openWithAppearance} from "../appearance/appearancePage";
import {DEMO_VIEWPORT, openDemoBrowser} from "../browser/demoBrowser";
import {demoPathsOf} from "../browser/demoPaths";
import {loadProfile, parsePipelineArguments, readSeedResult, requireEnvironment, runCommand, selectByName} from "../pipelineEnvironment";
import {openClipApi} from "../record/clipApi";
import {addDemoCursor} from "../record/demoCursor";
import {type ClipContext, type ProductClip, productClips} from "../record/productClips";
import {recordScene} from "../record/recordScene";
import {removeNoteEditLine} from "./noteEditCleanup";
import {appearanceNamesOf, type ProductHuntAppearance, selectAppearances} from "./productHuntAppearances";
import {recordingsFolderOf} from "./productHuntFolders";
import {productHuntClips} from "./productHuntClips";
import {type PointerSample, type PointerTrack, trackPointer} from "./pointerTrack";

const SAFER_RESETS: Record<string, (context: ClipContext) => Promise<void>> = {
    "note-edit": removeNoteEditLine
};

const resetStateOf = (clip: ProductClip) => SAFER_RESETS[clip.name] ?? clip.resetState;

const recordClipInAppearance = async (context: ClipContext, clip: ProductClip, appearance: ProductHuntAppearance) => {
    console.log(`Recording ${appearance.name} ${clip.name}.`);
    const moves: PointerSample[] = [];
    const presses: PointerSample[] = [];
    const resetState = resetStateOf(clip);
    await resetState?.(context);
    try {
        await clip.open(context);
        const scene = await recordScene(context.demo.page, `product-hunt-${appearance.name}-${clip.name}`, clip.startPoint, async (performer, recording) => {
            const stopTracking = trackPointer(context.demo.page, recording.outputSecondsNow, moves, presses);
            try {
                await clip.perform(context, performer);
            } finally {
                stopTracking();
            }
        });
        const folder = recordingsFolderOf(appearance.name);
        await mkdir(folder, {recursive: true});
        await copyFile(scene.masterFile, join(folder, `${clip.name}.mp4`));
        const track: PointerTrack = {
            durationSeconds: scene.durationSeconds,
            viewportWidth: DEMO_VIEWPORT.width,
            viewportHeight: DEMO_VIEWPORT.height,
            moves,
            presses
        };
        await writeFile(join(folder, `${clip.name}.json`), JSON.stringify(track));
        console.log(`  Wrote ${clip.name}.mp4 (${scene.durationSeconds.toFixed(1)} s).`);
    } finally {
        await resetState?.(context);
    }
};

runCommand(async () => {
    const commandArguments = process.argv.slice(2);
    const pipelineArguments = parsePipelineArguments(commandArguments);
    const profile = loadProfile(pipelineArguments.profileName);
    const environment = requireEnvironment(profile, ["JINEAR_APP_URL"]);
    const seedResult = await readSeedResult(profile);
    const selectedClips = selectByName([...productClips, ...productHuntClips], pipelineArguments.only);
    const appearances = selectAppearances(appearanceNamesOf(commandArguments));
    console.log(`Recording ${environment.JINEAR_APP_URL} as ${seedResult.workspace.handle} from ${seedResult.apiUrl}.`);
    const demo = await openDemoBrowser(environment.JINEAR_APP_URL, seedResult);
    await addDemoCursor(demo.context);
    const paths = demoPathsOf(seedResult);
    const context: ClipContext = {demo, paths, api: await openClipApi(seedResult, demo.login), state: new Map()};
    try {
        for (const appearance of appearances) {
            await openWithAppearance(demo, paths.project("product"), appearance.preferences);
            for (const clip of selectedClips) {
                await recordClipInAppearance(context, clip, appearance);
            }
        }
    } finally {
        await demo.close();
    }
});
