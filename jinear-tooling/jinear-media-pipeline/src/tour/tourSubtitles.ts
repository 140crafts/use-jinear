import {writeFile} from "node:fs/promises";
import {join} from "node:path";
import type {TourStep} from "./tourSteps";
import {captionTextOf, fillTourText, type RecordedTourCaption, TOUR_LANGUAGES, type TourLanguage} from "./tourText";

interface SubtitleCue {
    startSeconds: number;
    endSeconds: number;
    text: string;
}

const MILLIS_PER_SECOND = 1000;
const MILLIS_PER_MINUTE = 60 * MILLIS_PER_SECOND;
const MILLIS_PER_HOUR = 60 * MILLIS_PER_MINUTE;

const twoDigits = (value: number) => String(value).padStart(2, "0");

const webVttTimestampOf = (seconds: number) => {
    const totalMillis = Math.max(0, Math.round(seconds * MILLIS_PER_SECOND));
    const hours = Math.floor(totalMillis / MILLIS_PER_HOUR);
    const minutes = Math.floor((totalMillis % MILLIS_PER_HOUR) / MILLIS_PER_MINUTE);
    const wholeSeconds = Math.floor((totalMillis % MILLIS_PER_MINUTE) / MILLIS_PER_SECOND);
    const millis = totalMillis % MILLIS_PER_SECOND;
    return `${twoDigits(hours)}:${twoDigits(minutes)}:${twoDigits(wholeSeconds)}.${String(millis).padStart(3, "0")}`;
};

const webVttTextOf = (text: string) => text.replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;");

export const webVttOf = (cues: SubtitleCue[]) => {
    const cueBlocks = cues.map((cue, index) =>
        `${index + 1}\n${webVttTimestampOf(cue.startSeconds)} --> ${webVttTimestampOf(cue.endSeconds)}\n${webVttTextOf(cue.text)}\n`);
    return ["WEBVTT\n", ...cueBlocks].join("\n");
};

const subtitleCuesOf = (step: TourStep, captions: RecordedTourCaption[], language: TourLanguage, lastCueEndSeconds: number): SubtitleCue[] =>
    captions
        .map((caption) => ({
            startSeconds: caption.startSeconds,
            endSeconds: Math.min(caption.endSeconds, lastCueEndSeconds),
            text: fillTourText(captionTextOf(step.name, step.captions, caption.key)[language], caption.values)
        }))
        .filter((cue) => cue.endSeconds > cue.startSeconds);

export const subtitleFileNameOf = (step: TourStep, language: TourLanguage) => `${step.name}.${language}.vtt`;

export const writeStepSubtitles = async (step: TourStep, captions: RecordedTourCaption[], outputFolder: string, lastCueEndSeconds: number) => {
    for (const language of TOUR_LANGUAGES) {
        const cues = subtitleCuesOf(step, captions, language, lastCueEndSeconds);
        await writeFile(join(outputFolder, subtitleFileNameOf(step, language)), webVttOf(cues));
    }
};
