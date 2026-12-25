import {copyFile, mkdir, readFile, rm} from "node:fs/promises";
import {join} from "node:path";
import {bundle} from "@remotion/bundler";
import {renderMedia, selectComposition} from "@remotion/renderer";
import sharp from "sharp";
import {type FullSeedResult, loadProfile, packageFile, parsePipelineArguments, readSeedResult, requireEnvironment, runCommand, selectByName} from "../pipelineEnvironment";
import {appearanceNamesOf, PRODUCT_HUNT_APPEARANCES, type ProductHuntAppearance, selectAppearances} from "../productHunt/productHuntAppearances";
import type {ClipContext} from "../record/productClips";
import {recordScene} from "../record/recordScene";
import {encodeLoopingClip} from "../record/videoEncoding";
import type {TourStepVideoProps, TutorialTimeline} from "../video/tutorialTimeline";
import {SCREEN_WIDTH} from "../video/tutorialVideoLayout";
import {withTourBrowser} from "./tourBrowser";
import {type BrokenTourStep, findBrokenTourSteps} from "./tourCheck";
import {findIncompleteClips, type IncompleteTourClip, removeStepFiles, removeTourManifest, TOUR_FOLDER, type TourManifest, tourManifestOf, writeTourManifest} from "./tourManifest";
import {TOUR_PREVIEW_FILE_NAME, writeTourPreview} from "./tourPreview";
import {publishTour, requireNewTourVersion} from "./tourPublish";
import {currentRecordingSource, masterFileOf, readRecordedCaptions, readTimeline, renderedFileOf, sceneNameOf, writeTourRecording} from "./tourRecording";
import {hideSpotlight} from "./tourSpotlight";
import {createTourStepDirector, type SpokenCaption, type TourStepDirector} from "./tourStepDirector";
import {type TourStep, tourSteps} from "./tourSteps";
import {writeStepSubtitles} from "./tourSubtitles";
import {type RecordedTourCaption, TOUR_LANGUAGES} from "./tourText";

const VIDEO_PUBLIC_FOLDER = packageFile("out/video-public");
const TOUR_RENDER_CRF = 16;
const LOOP_CROSSFADE_SECONDS = 0.6;
const POSTER_WEBP_QUALITY = 86;

const APPEARANCE_NAMES = PRODUCT_HUNT_APPEARANCES.map((appearance) => appearance.name);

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
    const recordingSource = await currentRecordingSource();
    await step.resetState?.(context);
    try {
        await context.api.markNotificationsAsRead();
        await step.open(context);
        let stepDirector: TourStepDirector | undefined;
        const scene = await recordScene(page, sceneNameOf(appearance.name, step), step.startPoint, async (performer, recording) => {
            stepDirector = createTourStepDirector(page, step, performer, recording.outputSecondsNow);
            await step.perform(context, stepDirector.director);
        });
        if (!stepDirector) {
            throw new Error(`The recording of ${step.name} did not start.`);
        }
        const timeline = stepDirector.timelineOf(scene.durationSeconds);
        await writeTourRecording(appearance.name, step, timeline, recordedCaptionsOf(timeline, stepDirector.spokenCaptions), recordingSource);
        await removeStepFiles(appearance.name, step);
    } finally {
        await hideSpotlight(page).catch(() => undefined);
        await step.resetState?.(context);
    }
};

const recordAppearance = (appUrl: string, seedResult: FullSeedResult, appearance: ProductHuntAppearance, steps: TourStep[]) =>
    withTourBrowser(appUrl, seedResult, appearance, async (context) => {
        for (const step of steps) {
            await recordStep(context, appearance, step);
        }
    });

const recordingFileNameOf = (appearance: ProductHuntAppearance, step: TourStep) => `${sceneNameOf(appearance.name, step)}.mp4`;

const copyRecordingToVideoPublicFolder = (appearance: ProductHuntAppearance, step: TourStep) =>
    copyFile(masterFileOf(appearance.name, step), join(VIDEO_PUBLIC_FOLDER, recordingFileNameOf(appearance, step)));

const writeSubtitlesOfStep = async (appearance: ProductHuntAppearance, step: TourStep) => {
    const timeline = await readTimeline(appearance.name, step);
    const appearanceFolder = join(TOUR_FOLDER, appearance.name);
    await mkdir(appearanceFolder, {recursive: true});
    await writeStepSubtitles(step, await readRecordedCaptions(appearance.name, step), appearanceFolder, timeline.durationSeconds - LOOP_CROSSFADE_SECONDS);
    console.log(`  Wrote the ${TOUR_LANGUAGES.join(" and ")} subtitles of ${step.name} in ${appearanceFolder}.`);
};

const renderStep = async (serveUrl: string, appearance: ProductHuntAppearance, step: TourStep) => {
    console.log(`Rendering ${appearance.name} ${step.name}.`);
    const recordingFileName = recordingFileNameOf(appearance, step);
    const timeline = await readTimeline(appearance.name, step);
    await removeStepFiles(appearance.name, step);
    const inputProps: TourStepVideoProps = {recordingFileName, timeline};
    const composition = await selectComposition({serveUrl, id: "TourStep", inputProps});
    const renderedFile = renderedFileOf(appearance.name, step);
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
            await writeSubtitlesOfStep(appearance, step);
        }
    }
};

const checkAppearances = async (profileName: string | undefined, appearances: ProductHuntAppearance[], steps: TourStep[]) => {
    const profile = loadProfile(profileName);
    const environment = requireEnvironment(profile, ["JINEAR_APP_URL"]);
    const seedResult = await readSeedResult(profile);
    const brokenSteps: BrokenTourStep[] = [];
    for (const appearance of appearances) {
        brokenSteps.push(...await findBrokenTourSteps(environment.JINEAR_APP_URL, seedResult, appearance, steps));
    }
    return brokenSteps;
};

const reportCheck = (brokenSteps: BrokenTourStep[]) => {
    if (brokenSteps.length === 0) {
        console.log("Every checked tour step works.");
        return;
    }
    console.error(`\nBroken tour steps: ${brokenSteps.length}.`);
    for (const {appearanceName, stepName, reason, screenshotFile} of brokenSteps) {
        console.error(`\n${stepName} (${appearanceName}): ${reason}\n  Screenshot: ${screenshotFile}`);
    }
    process.exitCode = 1;
};

const writeSubtitles = async (appearances: ProductHuntAppearance[], steps: TourStep[]) => {
    for (const appearance of appearances) {
        for (const step of steps) {
            await writeSubtitlesOfStep(appearance, step);
        }
    }
};

const repairCommandsOf = (incompleteClips: IncompleteTourClip[]) => {
    const clipsByCommandEnd = Map.groupBy(incompleteClips, ({appearanceName, recorded}) => `--appearance ${appearanceName}${recorded ? " --render-only" : ""}`);
    return [...clipsByCommandEnd].map(([commandEnd, clips]) => `yarn tour --only ${clips.map((clip) => clip.stepName).join(",")} ${commandEnd}`);
};

const requireCompleteTour = () => {
    const incompleteClips = findIncompleteClips(tourSteps, APPEARANCE_NAMES);
    if (incompleteClips.length === 0) {
        return;
    }
    console.error(`\nThe tour is not complete, so there is no manifest. Incomplete clips: ${incompleteClips.length} of ${tourSteps.length * APPEARANCE_NAMES.length}.`);
    incompleteClips.forEach(({appearanceName, stepName, recorded, missingFiles}) =>
        console.error(`  ${appearanceName} ${stepName}: ${recorded ? `no ${missingFiles.join(", ")}` : "not recorded"}`));
    console.error(`\nMake them with:\n  ${repairCommandsOf(incompleteClips).join("\n  ")}`);
    process.exit(1);
};

const writeManifestAndPreview = async (): Promise<TourManifest> => {
    await removeTourManifest();
    requireCompleteTour();
    const manifest = await tourManifestOf(tourSteps, APPEARANCE_NAMES);
    await writeTourManifest(manifest);
    await writeTourPreview(manifest);
    return manifest;
};

const publishVersion = async (version: string, dryRun: boolean) => {
    await requireNewTourVersion(version);
    requireCompleteTour();
    await writeSubtitles(PRODUCT_HUNT_APPEARANCES, tourSteps);
    const manifest = await writeManifestAndPreview();
    await publishTour(version, manifest, dryRun);
};

runCommand(async () => {
    const commandArguments = process.argv.slice(2);
    const pipelineArguments = parsePipelineArguments(commandArguments);
    const captionsOnly = commandArguments.includes("--captions-only");
    const renderOnly = captionsOnly || commandArguments.includes("--render-only");
    const selectedSteps = selectByName(tourSteps, pipelineArguments.only);
    const appearanceNames = appearanceNamesOf(commandArguments);
    const appearances = selectAppearances(appearanceNames);
    if (commandArguments.includes("--check")) {
        const checkedAppearances = appearanceNames.length === 0 ? appearances.slice(0, 1) : appearances;
        reportCheck(await checkAppearances(pipelineArguments.profileName, checkedAppearances, selectedSteps));
        return;
    }
    const publishFlagIndex = commandArguments.indexOf("--publish");
    if (publishFlagIndex >= 0) {
        await publishVersion(commandArguments[publishFlagIndex + 1] ?? "", commandArguments.includes("--dry-run"));
        return;
    }
    if (!renderOnly) {
        await recordAllAppearances(pipelineArguments.profileName, appearances, selectedSteps);
    }
    if (captionsOnly) {
        await writeSubtitles(appearances, selectedSteps);
    } else {
        await renderAllAppearances(appearances, selectedSteps);
    }
    await writeManifestAndPreview();
    console.log(`The tour clips are in ${TOUR_FOLDER}. Open ${join(TOUR_FOLDER, TOUR_PREVIEW_FILE_NAME)} to see them in a step modal.`);
});
