import {mkdir, writeFile} from "node:fs/promises";
import {join} from "node:path";
import type {TourStep} from "./tourSteps";
import {subtitleFileNameOf} from "./tourSubtitles";
import {TOUR_LANGUAGES, type TourLanguage, type TourText} from "./tourText";

export const TOUR_MANIFEST_FILE_NAME = "manifest.json";
const TOUR_MANIFEST_FORMAT_VERSION = 1;

export interface TourStepMedia {
    webm: string;
    mp4: string;
    poster: string;
    subtitles: Record<TourLanguage, string>;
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

const stepMediaOf = (appearanceName: string, step: TourStep): TourStepMedia => ({
    webm: `${appearanceName}/${step.name}.webm`,
    mp4: `${appearanceName}/${step.name}.mp4`,
    poster: `${appearanceName}/${step.name}-poster.webp`,
    subtitles: Object.fromEntries(TOUR_LANGUAGES.map((language) => [language, `${appearanceName}/${subtitleFileNameOf(step, language)}`])) as Record<TourLanguage, string>
});

export const tourManifestOf = (steps: TourStep[], appearanceNames: string[]): TourManifest => ({
    formatVersion: TOUR_MANIFEST_FORMAT_VERSION,
    languages: TOUR_LANGUAGES,
    appearances: appearanceNames,
    steps: steps.map((step) => ({
        name: step.name,
        title: step.title,
        explanation: step.explanation,
        media: Object.fromEntries(appearanceNames.map((appearanceName) => [appearanceName, stepMediaOf(appearanceName, step)]))
    }))
});

export const writeTourManifest = async (tourFolder: string, manifest: TourManifest) => {
    await mkdir(tourFolder, {recursive: true});
    await writeFile(join(tourFolder, TOUR_MANIFEST_FILE_NAME), `${JSON.stringify(manifest, null, 2)}\n`);
};
