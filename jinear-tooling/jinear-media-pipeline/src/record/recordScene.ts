import {rm} from "node:fs/promises";
import {join} from "node:path";
import type {Page} from "playwright";
import {packageFile} from "../pipelineEnvironment";
import {createPerformer, type Performer, type Point} from "./performer";
import {type ScreenArea, type ScreenRecording, startScreenRecording} from "./screenRecorder";
import {durationSecondsOf, encodeMasterVideo} from "./videoEncoding";

export const RECORDING_PLAYBACK_RATE = 0.2;

export interface RecordedScene {
    masterFile: string;
    durationSeconds: number;
}

export const recordingFolderOf = (sceneName: string) => packageFile(`out/recordings/${sceneName}`);

export const recordScene = async (
    page: Page,
    sceneName: string,
    startPoint: Point,
    perform: (performer: Performer, recording: ScreenRecording) => Promise<void>,
    area?: ScreenArea
): Promise<RecordedScene> => {
    await page.mouse.move(startPoint.x, startPoint.y);
    const performer = createPerformer(page, RECORDING_PLAYBACK_RATE, startPoint);
    const recordingFolder = recordingFolderOf(sceneName);
    const framesFolder = join(recordingFolder, "frames");
    const recording = await startScreenRecording(page, framesFolder, RECORDING_PLAYBACK_RATE, area);
    let performed = false;
    try {
        await perform(performer, recording);
        performed = true;
    } finally {
        const frames = await recording.stop();
        if (performed) {
            const durationSeconds = durationSecondsOf(frames);
            console.log(`  ${frames.length} frames for ${durationSeconds.toFixed(1)} s of video (${(frames.length / durationSeconds).toFixed(0)} per second). Encoding.`);
            const masterFile = join(recordingFolder, "master.mp4");
            await encodeMasterVideo(frames, framesFolder, masterFile);
            await rm(framesFolder, {recursive: true, force: true});
            return {masterFile, durationSeconds};
        }
    }
    throw new Error(`The recording of ${sceneName} did not finish.`);
};
