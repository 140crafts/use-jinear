import {execFile} from "node:child_process";
import {existsSync} from "node:fs";
import {readFile, writeFile} from "node:fs/promises";
import {join} from "node:path";
import {promisify} from "node:util";
import {packageFile} from "../pipelineEnvironment";
import {recordingFolderOf} from "../record/recordScene";
import type {TutorialTimeline} from "../video/tutorialTimeline";
import type {TourStep} from "./tourSteps";
import type {RecordedTourCaption} from "./tourText";

export interface TourRecordingSource {
    commit: string;
    hasUncommittedChanges: boolean;
    recordedAt: string;
}

const REPOSITORY_FOLDER = packageFile("../..");
const FOLDERS_SHOWN_IN_RECORDINGS = ["jinear-app", "jinear-tooling/jinear-media-pipeline"];

const runProgram = promisify(execFile);

export const sceneNameOf = (appearanceName: string, step: TourStep) => `tour-${appearanceName}-${step.name}`;

const recordingFileOf = (appearanceName: string, step: TourStep, fileName: string) => join(recordingFolderOf(sceneNameOf(appearanceName, step)), fileName);

export const masterFileOf = (appearanceName: string, step: TourStep) => recordingFileOf(appearanceName, step, "master.mp4");
export const renderedFileOf = (appearanceName: string, step: TourStep) => recordingFileOf(appearanceName, step, "rendered.mp4");
const timelineFileOf = (appearanceName: string, step: TourStep) => recordingFileOf(appearanceName, step, "timeline.json");
const captionsFileOf = (appearanceName: string, step: TourStep) => recordingFileOf(appearanceName, step, "captions.json");
const sourceFileOf = (appearanceName: string, step: TourStep) => recordingFileOf(appearanceName, step, "source.json");

const runGit = async (gitArguments: string[]) => {
    const {stdout} = await runProgram("git", gitArguments, {cwd: REPOSITORY_FOLDER});
    return stdout.trim();
};

export const currentRecordingSource = async (): Promise<TourRecordingSource> => {
    const commit = await runGit(["rev-parse", "HEAD"]);
    const uncommittedChanges = await runGit(["status", "--porcelain", "--", ...FOLDERS_SHOWN_IN_RECORDINGS]);
    return {commit, hasUncommittedChanges: uncommittedChanges.length > 0, recordedAt: new Date().toISOString()};
};

export const writeTourRecording = async (appearanceName: string, step: TourStep, timeline: TutorialTimeline, captions: RecordedTourCaption[], source: TourRecordingSource) => {
    await writeFile(timelineFileOf(appearanceName, step), JSON.stringify(timeline, null, 2));
    await writeFile(captionsFileOf(appearanceName, step), JSON.stringify(captions, null, 2));
    await writeFile(sourceFileOf(appearanceName, step), JSON.stringify(source, null, 2));
};

const readRecordingFile = async <TContent>(appearanceName: string, step: TourStep, file: string): Promise<TContent> => {
    if (!existsSync(file)) {
        throw new Error(`There is no ${file}. Record the step again: yarn tour --only ${step.name} --appearance ${appearanceName}.`);
    }
    return JSON.parse(await readFile(file, "utf8"));
};

export const readTimeline = (appearanceName: string, step: TourStep) =>
    readRecordingFile<TutorialTimeline>(appearanceName, step, timelineFileOf(appearanceName, step));

export const readRecordedCaptions = (appearanceName: string, step: TourStep) =>
    readRecordingFile<RecordedTourCaption[]>(appearanceName, step, captionsFileOf(appearanceName, step));

export const readRecordingSource = (appearanceName: string, step: TourStep) =>
    readRecordingFile<TourRecordingSource>(appearanceName, step, sourceFileOf(appearanceName, step));

export const isRecorded = (appearanceName: string, step: TourStep) =>
    [masterFileOf, timelineFileOf, captionsFileOf, sourceFileOf].every((fileOf) => existsSync(fileOf(appearanceName, step)));
