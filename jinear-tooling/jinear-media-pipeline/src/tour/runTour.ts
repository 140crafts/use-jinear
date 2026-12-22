import {copyFile, mkdir, readFile, rm, writeFile} from "node:fs/promises";
import {join} from "node:path";
import {bundle} from "@remotion/bundler";
import {renderMedia, selectComposition} from "@remotion/renderer";
import sharp from "sharp";
import {openWithAppearance} from "../appearance/appearancePage";
import {openDemoBrowser} from "../browser/demoBrowser";
import {demoPathsOf} from "../browser/demoPaths";
import {type FullSeedResult, loadProfile, packageFile, parsePipelineArguments, readSeedResult, requireEnvironment, runCommand, selectByName} from "../pipelineEnvironment";
import {appearanceNamesOf, type ProductHuntAppearance, selectAppearances} from "../productHunt/productHuntAppearances";
import {openClipApi} from "../record/clipApi";
import {addDemoCursor} from "../record/demoCursor";
import type {ClipContext} from "../record/productClips";
import {recordingFolderOf, recordScene} from "../record/recordScene";
import {encodeLoopingClip} from "../record/videoEncoding";
import {createTutorialDirector} from "../tutorials/tutorialDirector";
import type {TourStepVideoProps, TutorialTimeline} from "../video/tutorialTimeline";
import {SCREEN_WIDTH} from "../video/tutorialVideoLayout";
import {TOUR_FOLDER, writeTourPreview} from "./tourPreview";
import {hideSpotlight, showSpotlight} from "./tourSpotlight";
import {type TourDirector, type TourStep, tourSteps} from "./tourSteps";

const TOUR_VIEWPORT = {width: 1280, height: 800};

const VIDEO_PUBLIC_FOLDER = packageFile("out/video-public");
const TOUR_DEVICE_SCALE_FACTOR = 2;
const TOUR_RENDER_CRF = 16;
const LOOP_CROSSFADE_SECONDS = 0.6;
const POSTER_WEBP_QUALITY = 86;

const sceneNameOf = (appearance: ProductHuntAppearance, step: TourStep) => `tour-${appearance.name}-${step.name}`;
const timelineFileOf = (appearance: ProductHuntAppearance, step: TourStep) => join(recordingFolderOf(sceneNameOf(appearance, step)), "timeline.json");
const renderedFileOf = (appearance: ProductHuntAppearance, step: TourStep) => join(recordingFolderOf(sceneNameOf(appearance, step)), "rendered.mp4");

const recordStep = async (context: ClipContext, appearance: ProductHuntAppearance, step: TourStep) => {
    console.log(`Recording ${appearance.name} ${step.name}.`);
    const page = context.demo.page;
    await step.resetState?.(context);
    try {
        await step.open(context);
        let timelineOf: ((durationSeconds: number) => TutorialTimeline) | undefined;
        const scene = await recordScene(page, sceneNameOf(appearance, step), step.startPoint, async (performer, recording) => {
            const tutorialDirector = createTutorialDirector(performer, recording.outputSecondsNow, TOUR_VIEWPORT);
            const director: TourDirector = {
                ...tutorialDirector,
                spotlight: (target) => showSpotlight(page, target),
                clearSpotlight: () => hideSpotlight(page)
            };
            timelineOf = tutorialDirector.timelineOf;
            await step.perform(context, director);
        });
        await writeFile(timelineFileOf(appearance, step), JSON.stringify(timelineOf?.(scene.durationSeconds), null, 2));
    } finally {
        await hideSpotlight(page).catch(() => undefined);
        await step.resetState?.(context);
    }
};

const recordAppearance = async (appUrl: string, seedResult: FullSeedResult, appearance: ProductHuntAppearance, steps: TourStep[]) => {
    const demo = await openDemoBrowser(appUrl, seedResult, undefined, {viewport: TOUR_VIEWPORT, deviceScaleFactor: TOUR_DEVICE_SCALE_FACTOR});
    await addDemoCursor(demo.context);
    const paths = demoPathsOf(seedResult);
    const context: ClipContext = {demo, paths, api: await openClipApi(seedResult, demo.login), state: new Map()};
    try {
        await openWithAppearance(demo, paths.team("product"), appearance.preferences);
        for (const step of steps) {
            await recordStep(context, appearance, step);
        }
    } finally {
        await demo.close();
    }
};

const recordingFileNameOf = (appearance: ProductHuntAppearance, step: TourStep) => `${sceneNameOf(appearance, step)}.mp4`;

const copyRecordingToVideoPublicFolder = (appearance: ProductHuntAppearance, step: TourStep) =>
    copyFile(join(recordingFolderOf(sceneNameOf(appearance, step)), "master.mp4"), join(VIDEO_PUBLIC_FOLDER, recordingFileNameOf(appearance, step)));

const renderStep = async (serveUrl: string, appearance: ProductHuntAppearance, step: TourStep) => {
    console.log(`Rendering ${appearance.name} ${step.name}.`);
    const recordingFileName = recordingFileNameOf(appearance, step);
    const timeline: TutorialTimeline = JSON.parse(await readFile(timelineFileOf(appearance, step), "utf8"));
    const inputProps: TourStepVideoProps = {recordingFileName, timeline};
    const composition = await selectComposition({serveUrl, id: "TourStep", inputProps});
    const renderedFile = renderedFileOf(appearance, step);
    await renderMedia({composition, serveUrl, codec: "h264", crf: TOUR_RENDER_CRF, outputLocation: renderedFile, inputProps, imageFormat: "jpeg", jpegQuality: 92});
    const appearanceFolder = join(TOUR_FOLDER, appearance.name);
    const clipFiles = await encodeLoopingClip(renderedFile, timeline.durationSeconds, appearanceFolder, step.name, SCREEN_WIDTH, LOOP_CROSSFADE_SECONDS);
    await sharp(await readFile(clipFiles.posterPngFile)).webp({quality: POSTER_WEBP_QUALITY}).toFile(join(appearanceFolder, `${step.name}-poster.webp`));
    await rm(clipFiles.posterPngFile);
    console.log(`  Wrote ${step.name}.mp4, ${step.name}.webm and ${step.name}-poster.webp in ${appearanceFolder}.`);
};

runCommand(async () => {
    const commandArguments = process.argv.slice(2);
    const pipelineArguments = parsePipelineArguments(commandArguments);
    const renderOnly = commandArguments.includes("--render-only");
    const profile = loadProfile(pipelineArguments.profileName);
    const environment = requireEnvironment(profile, ["JINEAR_APP_URL"]);
    const seedResult = await readSeedResult(profile);
    const selectedSteps = selectByName(tourSteps, pipelineArguments.only);
    const appearances = selectAppearances(appearanceNamesOf(commandArguments));
    if (!renderOnly) {
        for (const appearance of appearances) {
            await recordAppearance(environment.JINEAR_APP_URL, seedResult, appearance, selectedSteps);
        }
    }
    await mkdir(VIDEO_PUBLIC_FOLDER, {recursive: true});
    await Promise.all(appearances.flatMap((appearance) => selectedSteps.map((step) => copyRecordingToVideoPublicFolder(appearance, step))));
    const serveUrl = await bundle({entryPoint: packageFile("src/video/index.ts"), publicDir: VIDEO_PUBLIC_FOLDER});
    for (const appearance of appearances) {
        for (const step of selectedSteps) {
            await renderStep(serveUrl, appearance, step);
        }
    }
    await writeTourPreview(tourSteps);
    console.log(`The tour clips are in ${TOUR_FOLDER}. Open ${join(TOUR_FOLDER, "index.html")} to see them in a step modal.`);
});
