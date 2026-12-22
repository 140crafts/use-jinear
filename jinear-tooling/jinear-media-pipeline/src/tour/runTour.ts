import {existsSync} from "node:fs";
import {copyFile, mkdir, readFile, rm, writeFile} from "node:fs/promises";
import {join} from "node:path";
import {bundle} from "@remotion/bundler";
import {renderMedia, selectComposition} from "@remotion/renderer";
import sharp from "sharp";
import {openWithAppearance} from "../appearance/appearancePage";
import {openDemoBrowser} from "../browser/demoBrowser";
import {demoPathsOf} from "../browser/demoPaths";
import {type FullSeedResult, loadProfile, packageFile, parsePipelineArguments, readSeedResult, requireEnvironment, runCommand, selectByName} from "../pipelineEnvironment";
import {appearanceNamesOf, PRODUCT_HUNT_APPEARANCES, type ProductHuntAppearance, selectAppearances} from "../productHunt/productHuntAppearances";
import {openClipApi} from "../record/clipApi";
import {addDemoCursor} from "../record/demoCursor";
import type {ClipContext} from "../record/productClips";
import {recordingFolderOf, recordScene} from "../record/recordScene";
import {encodeLoopingClip} from "../record/videoEncoding";
import {createTutorialDirector} from "../tutorials/tutorialDirector";
import type {TourStepVideoProps, TutorialTimeline} from "../video/tutorialTimeline";
import {SCREEN_WIDTH} from "../video/tutorialVideoLayout";
import {tourManifestOf, writeTourManifest} from "./tourManifest";
import {TOUR_FOLDER, writeTourPreview} from "./tourPreview";
import {hideSpotlight, showSpotlight} from "./tourSpotlight";
import {type TourDirector, type TourStep, tourSteps} from "./tourSteps";
import {writeStepSubtitles} from "./tourSubtitles";
import {captionTextOf, fillTourText, type RecordedTourCaption, TOUR_LANGUAGES, type TourCaptionValues, type TourText} from "./tourText";

const TOUR_VIEWPORT = {width: 1280, height: 800};

const VIDEO_PUBLIC_FOLDER = packageFile("out/video-public");
const TOUR_DEVICE_SCALE_FACTOR = 2;
const TOUR_RENDER_CRF = 16;
const LOOP_CROSSFADE_SECONDS = 0.6;
const POSTER_WEBP_QUALITY = 86;

const sceneNameOf = (appearance: ProductHuntAppearance, step: TourStep) => `tour-${appearance.name}-${step.name}`;
const timelineFileOf = (appearance: ProductHuntAppearance, step: TourStep) => join(recordingFolderOf(sceneNameOf(appearance, step)), "timeline.json");
const renderedFileOf = (appearance: ProductHuntAppearance, step: TourStep) => join(recordingFolderOf(sceneNameOf(appearance, step)), "rendered.mp4");
const captionsFileOf = (appearance: ProductHuntAppearance, step: TourStep) => join(recordingFolderOf(sceneNameOf(appearance, step)), "captions.json");

interface SpokenCaption {
    key: string;
    values: TourCaptionValues;
}

const filledCaptionOf = (step: TourStep, key: string, values: TourCaptionValues): TourText => {
    const captionText = captionTextOf(step.name, step.captions, key);
    return Object.fromEntries(TOUR_LANGUAGES.map((language) => [language, fillTourText(captionText[language], values)])) as TourText;
};

const recordedCaptionsOf = (timeline: TutorialTimeline, spokenCaptions: SpokenCaption[]): RecordedTourCaption[] =>
    timeline.captions.map((timedCaption, index) => ({
        startSeconds: timedCaption.startSeconds,
        endSeconds: timedCaption.endSeconds,
        key: spokenCaptions[index].key,
        values: spokenCaptions[index].values
    }));

const recordStep = async (context: ClipContext, appearance: ProductHuntAppearance, step: TourStep) => {
    console.log(`Recording ${appearance.name} ${step.name}.`);
    const page = context.demo.page;
    await step.resetState?.(context);
    try {
        await step.open(context);
        let timelineOf: ((durationSeconds: number) => TutorialTimeline) | undefined;
        const spokenCaptions: SpokenCaption[] = [];
        const scene = await recordScene(page, sceneNameOf(appearance, step), step.startPoint, async (performer, recording) => {
            const {caption: showEnglishCaption, timelineOf: tutorialTimelineOf, ...tutorialDirector} = createTutorialDirector(performer, recording.outputSecondsNow, TOUR_VIEWPORT);
            const director: TourDirector = {
                ...tutorialDirector,
                caption: async (key, values = {}) => {
                    await showEnglishCaption(filledCaptionOf(step, key, values).en);
                    spokenCaptions.push({key, values});
                },
                spotlight: (target) => showSpotlight(page, target),
                clearSpotlight: () => hideSpotlight(page)
            };
            timelineOf = tutorialTimelineOf;
            await step.perform(context, director);
        });
        if (!timelineOf) {
            throw new Error(`The recording of ${step.name} did not start.`);
        }
        const timeline = timelineOf(scene.durationSeconds);
        await writeFile(timelineFileOf(appearance, step), JSON.stringify(timeline, null, 2));
        await writeFile(captionsFileOf(appearance, step), JSON.stringify(recordedCaptionsOf(timeline, spokenCaptions), null, 2));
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

const readTimeline = async (appearance: ProductHuntAppearance, step: TourStep): Promise<TutorialTimeline> =>
    JSON.parse(await readFile(timelineFileOf(appearance, step), "utf8"));

const readRecordedCaptions = async (appearance: ProductHuntAppearance, step: TourStep): Promise<RecordedTourCaption[]> => {
    const captionsFile = captionsFileOf(appearance, step);
    if (!existsSync(captionsFile)) {
        throw new Error(`There is no ${captionsFile}. Record the step again: yarn tour --only ${step.name} --appearance ${appearance.name}.`);
    }
    return JSON.parse(await readFile(captionsFile, "utf8"));
};

const writeSubtitlesOfStep = async (appearance: ProductHuntAppearance, step: TourStep) => {
    const timeline = await readTimeline(appearance, step);
    const appearanceFolder = join(TOUR_FOLDER, appearance.name);
    await mkdir(appearanceFolder, {recursive: true});
    await writeStepSubtitles(step, await readRecordedCaptions(appearance, step), appearanceFolder, timeline.durationSeconds - LOOP_CROSSFADE_SECONDS);
    console.log(`  Wrote the ${TOUR_LANGUAGES.join(" and ")} subtitles of ${step.name} in ${appearanceFolder}.`);
};

const renderStep = async (serveUrl: string, appearance: ProductHuntAppearance, step: TourStep) => {
    console.log(`Rendering ${appearance.name} ${step.name}.`);
    const recordingFileName = recordingFileNameOf(appearance, step);
    const timeline = await readTimeline(appearance, step);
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

const recordAllAppearances = async (profileName: string | undefined, appearances: ProductHuntAppearance[], steps: TourStep[]) => {
    const profile = loadProfile(profileName);
    const environment = requireEnvironment(profile, ["JINEAR_APP_URL"]);
    const seedResult = await readSeedResult(profile);
    for (const appearance of appearances) {
        await recordAppearance(environment.JINEAR_APP_URL, seedResult, appearance, steps);
    }
};

const renderAllAppearances = async (appearances: ProductHuntAppearance[], steps: TourStep[]) => {
    await mkdir(VIDEO_PUBLIC_FOLDER, {recursive: true});
    await Promise.all(appearances.flatMap((appearance) => steps.map((step) => copyRecordingToVideoPublicFolder(appearance, step))));
    const serveUrl = await bundle({entryPoint: packageFile("src/video/index.ts"), publicDir: VIDEO_PUBLIC_FOLDER});
    for (const appearance of appearances) {
        for (const step of steps) {
            await renderStep(serveUrl, appearance, step);
        }
    }
};

runCommand(async () => {
    const commandArguments = process.argv.slice(2);
    const pipelineArguments = parsePipelineArguments(commandArguments);
    const captionsOnly = commandArguments.includes("--captions-only");
    const renderOnly = captionsOnly || commandArguments.includes("--render-only");
    const selectedSteps = selectByName(tourSteps, pipelineArguments.only);
    const appearances = selectAppearances(appearanceNamesOf(commandArguments));
    if (!renderOnly) {
        await recordAllAppearances(pipelineArguments.profileName, appearances, selectedSteps);
    }
    if (!captionsOnly) {
        await renderAllAppearances(appearances, selectedSteps);
    }
    for (const appearance of appearances) {
        for (const step of selectedSteps) {
            await writeSubtitlesOfStep(appearance, step);
        }
    }
    const manifest = tourManifestOf(tourSteps, PRODUCT_HUNT_APPEARANCES.map((appearance) => appearance.name));
    await writeTourManifest(TOUR_FOLDER, manifest);
    await writeTourPreview(manifest);
    console.log(`The tour clips are in ${TOUR_FOLDER}. Open ${join(TOUR_FOLDER, "index.html")} to see them in a step modal.`);
});
