import {existsSync, statSync} from "node:fs";
import {mkdir, rm, writeFile} from "node:fs/promises";
import {join} from "node:path";
import {packageFile} from "../pipelineEnvironment";
import {isRecorded, readRecordingSource, type TourRecordingSource} from "./tourRecording";
import type {TourStep} from "./tourSteps";
import {subtitleFileNameOf} from "./tourSubtitles";
import {TOUR_LANGUAGES, type TourLanguage, type TourText} from "./tourText";

export const TOUR_FOLDER = packageFile("out/tour");
export const TOUR_MANIFEST_FILE_NAME = "manifest.json";
const TOUR_MANIFEST_FILE = join(TOUR_FOLDER, TOUR_MANIFEST_FILE_NAME);
const TOUR_MANIFEST_FORMAT_VERSION = 1;

export interface TourStepMedia {
    webm: string;
    mp4: string;
    poster: string;
    subtitles: Record<TourLanguage, string>;
    recording: TourRecordingSource;
}

export interface TourManifestStep {
    name: string;
    title: TourText;
    explanation: TourText;
    media: Record<string, TourStepMedia>;
}

export interface TourManifest {
    formatVersion: number;
    languages: readonly TourLanguage[];
    appearances: string[];
    steps: TourManifestStep[];
}

export interface IncompleteTourClip {
    appearanceName: string;
    stepName: string;
    recorded: boolean;
    missingFiles: string[];
}

type TourStepFiles = Omit<TourStepMedia, "recording">;

const stepFilesOf = (appearanceName: string, step: TourStep): TourStepFiles => ({
    webm: `${appearanceName}/${step.name}.webm`,
    mp4: `${appearanceName}/${step.name}.mp4`,
    poster: `${appearanceName}/${step.name}-poster.webp`,
    subtitles: Object.fromEntries(TOUR_LANGUAGES.map((language) => [language, `${appearanceName}/${subtitleFileNameOf(step, language)}`])) as Record<TourLanguage, string>
});

const filePathsOf = ({webm, mp4, poster, subtitles}: TourStepFiles) => [webm, mp4, poster, ...Object.values(subtitles)];

export const filePathsOfManifest = (manifest: TourManifest) =>
    manifest.steps.flatMap((step) => Object.values(step.media).flatMap(filePathsOf));

const isMissingOrEmpty = (filePath: string) => {
    const file = join(TOUR_FOLDER, filePath);
    return !existsSync(file) || statSync(file).size === 0;
};

export const removeStepFiles = async (appearanceName: string, step: TourStep) => {
    await Promise.all(filePathsOf(stepFilesOf(appearanceName, step)).map((filePath) => rm(join(TOUR_FOLDER, filePath), {force: true})));
};

export const findIncompleteClips = (steps: TourStep[], appearanceNames: string[]): IncompleteTourClip[] =>
    appearanceNames
        .flatMap((appearanceName) => steps.map((step) => ({
            appearanceName,
            stepName: step.name,
            recorded: isRecorded(appearanceName, step),
            missingFiles: filePathsOf(stepFilesOf(appearanceName, step)).filter(isMissingOrEmpty)
        })))
        .filter((clip) => !clip.recorded || clip.missingFiles.length > 0);

const stepMediaOf = async (appearanceName: string, step: TourStep): Promise<TourStepMedia> => ({
    ...stepFilesOf(appearanceName, step),
    recording: await readRecordingSource(appearanceName, step)
});

const manifestStepOf = async (step: TourStep, appearanceNames: string[]): Promise<TourManifestStep> => {
    const mediaEntries = await Promise.all(appearanceNames.map(async (appearanceName) => [appearanceName, await stepMediaOf(appearanceName, step)] as const));
    return {name: step.name, title: step.title, explanation: step.explanation, media: Object.fromEntries(mediaEntries)};
};

export const tourManifestOf = async (steps: TourStep[], appearanceNames: string[]): Promise<TourManifest> => ({
    formatVersion: TOUR_MANIFEST_FORMAT_VERSION,
    languages: TOUR_LANGUAGES,
    appearances: appearanceNames,
    steps: await Promise.all(steps.map((step) => manifestStepOf(step, appearanceNames)))
});

export const removeTourManifest = () => rm(TOUR_MANIFEST_FILE, {force: true});

export const writeTourManifest = async (manifest: TourManifest) => {
    await mkdir(TOUR_FOLDER, {recursive: true});
    await writeFile(TOUR_MANIFEST_FILE, `${JSON.stringify(manifest, null, 2)}\n`);
};
