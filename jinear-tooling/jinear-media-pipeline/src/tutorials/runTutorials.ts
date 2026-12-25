import {copyFile, mkdir, readFile, writeFile} from "node:fs/promises";
import {join} from "node:path";
import {bundle} from "@remotion/bundler";
import {renderMedia, selectComposition} from "@remotion/renderer";
import {type DemoLogin, demoLoginOf, openDemoBrowser} from "../browser/demoBrowser";
import {demoPathsOf} from "../browser/demoPaths";
import {
    type FullSeedResult,
    loadProfile,
    packageFile,
    parsePipelineArguments,
    readSeedResult,
    requireEnvironment,
    runCommand,
    selectByName
} from "../pipelineEnvironment";
import {openClipApi} from "../record/clipApi";
import {addDemoCursor} from "../record/demoCursor";
import type {ClipContext} from "../record/productClips";
import {recordingFolderOf, recordScene} from "../record/recordScene";
import type {TutorialTimeline, TutorialVideoProps} from "../video/tutorialTimeline";
import {JINEAR_ICON_FILE_NAME} from "../video/TutorialVideo";
import {createTutorialDirector} from "./tutorialDirector";
import {type Tutorial, tutorials} from "./tutorials";

const TUTORIAL_VIDEOS_FOLDER = packageFile("out/tutorials");
const VIDEO_PUBLIC_FOLDER = packageFile("out/video-public");
const JINEAR_ICON_FILE = packageFile("../../jinear-site/public/images/icon/icon-512x512.png");
const TUTORIAL_VIDEO_CRF = 18;

const sceneNameOf = (tutorial: Tutorial) => `tutorial-${tutorial.name}`;
const timelineFileOf = (tutorial: Tutorial) => join(recordingFolderOf(sceneNameOf(tutorial)), "timeline.json");

const loginOf = (tutorial: Tutorial, seedResult: FullSeedResult, adminLogin: DemoLogin) =>
    tutorial.login === "instanceAdmin" ? adminLogin : demoLoginOf(seedResult, "owner");

const recordTutorial = async (tutorial: Tutorial, appUrl: string, seedResult: FullSeedResult, adminLogin: DemoLogin) => {
    console.log(`Recording the tutorial ${tutorial.name}.`);
    const demo = await openDemoBrowser(appUrl, seedResult, loginOf(tutorial, seedResult, adminLogin));
    await addDemoCursor(demo.context);
    const context: ClipContext = {demo, paths: demoPathsOf(seedResult), api: await openClipApi(seedResult, demo.login), state: new Map()};
    try {
        await tutorial.resetState?.(context);
        if (tutorial.login !== "instanceAdmin") {
            await context.api.markNotificationsAsRead();
        }
        await tutorial.open(context);
        let timelineOf: ((durationSeconds: number) => TutorialTimeline) | undefined;
        const scene = await recordScene(demo.page, sceneNameOf(tutorial), tutorial.startPoint, async (performer, recording) => {
            const director = createTutorialDirector(performer, recording.outputSecondsNow);
            timelineOf = director.timelineOf;
            await tutorial.perform(context, director);
        });
        const timeline = timelineOf?.(scene.durationSeconds);
        await writeFile(timelineFileOf(tutorial), JSON.stringify(timeline, null, 2));
    } finally {
        await tutorial.resetState?.(context);
        await demo.close();
    }
};

const recordingFileNameOf = (tutorial: Tutorial) => `${sceneNameOf(tutorial)}.mp4`;

const copyRecordingToVideoPublicFolder = (tutorial: Tutorial) =>
    copyFile(join(recordingFolderOf(sceneNameOf(tutorial)), "master.mp4"), join(VIDEO_PUBLIC_FOLDER, recordingFileNameOf(tutorial)));

const renderTutorial = async (tutorial: Tutorial, serveUrl: string) => {
    console.log(`Rendering the tutorial ${tutorial.name}.`);
    const recordingFileName = recordingFileNameOf(tutorial);
    const timeline: TutorialTimeline = JSON.parse(await readFile(timelineFileOf(tutorial), "utf8"));
    const inputProps: TutorialVideoProps = {title: tutorial.title, subtitle: tutorial.subtitle, recordingFileName, timeline};
    const composition = await selectComposition({serveUrl, id: "Tutorial", inputProps});
    const outputLocation = join(TUTORIAL_VIDEOS_FOLDER, `${tutorial.name}.mp4`);
    await renderMedia({composition, serveUrl, codec: "h264", crf: TUTORIAL_VIDEO_CRF, outputLocation, inputProps, imageFormat: "jpeg", jpegQuality: 92});
    console.log(`  Wrote ${outputLocation}.`);
};

runCommand(async () => {
    const commandArguments = process.argv.slice(2);
    const pipelineArguments = parsePipelineArguments(commandArguments);
    const renderOnly = commandArguments.includes("--render-only");
    const profile = loadProfile(pipelineArguments.profileName);
    const environment = requireEnvironment(profile, ["JINEAR_APP_URL", "JINEAR_ADMIN_EMAIL", "JINEAR_ADMIN_PASSWORD"]);
    const seedResult = await readSeedResult(profile);
    const adminLogin: DemoLogin = {username: "instance admin", email: environment.JINEAR_ADMIN_EMAIL, password: environment.JINEAR_ADMIN_PASSWORD};
    const selectedTutorials = selectByName(tutorials, pipelineArguments.only);
    if (!renderOnly) {
        for (const tutorial of selectedTutorials) {
            await recordTutorial(tutorial, environment.JINEAR_APP_URL, seedResult, adminLogin);
        }
    }
    await mkdir(VIDEO_PUBLIC_FOLDER, {recursive: true});
    await mkdir(TUTORIAL_VIDEOS_FOLDER, {recursive: true});
    await copyFile(JINEAR_ICON_FILE, join(VIDEO_PUBLIC_FOLDER, JINEAR_ICON_FILE_NAME));
    await Promise.all(selectedTutorials.map(copyRecordingToVideoPublicFolder));
    const serveUrl = await bundle({entryPoint: packageFile("src/video/index.ts"), publicDir: VIDEO_PUBLIC_FOLDER});
    for (const tutorial of selectedTutorials) {
        await renderTutorial(tutorial, serveUrl);
    }
    console.log(`The tutorial videos are in ${TUTORIAL_VIDEOS_FOLDER}.`);
});
