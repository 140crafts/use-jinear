import type {TourManifest} from "@/model/app/tour/tourManifest";
import {TOUR_MANIFEST_URL} from "@/util/constants";

const SUPPORTED_FORMAT_VERSION = 1;
const LOAD_TIMEOUT_MILLIS = 10_000;

export const fetchTourManifest = async (): Promise<TourManifest> => {
    const response = await fetch(TOUR_MANIFEST_URL, {signal: AbortSignal.timeout(LOAD_TIMEOUT_MILLIS)});
    if (!response.ok) {
        throw new Error(`The tour manifest request returned ${response.status}.`);
    }
    const manifest: TourManifest = await response.json();
    if (manifest.formatVersion != SUPPORTED_FORMAT_VERSION || !manifest.steps?.length) {
        throw new Error(`The tour manifest format ${manifest.formatVersion} is not supported.`);
    }
    return manifest;
};

export const tourFileUrlOf = (filePath: string) => new URL(filePath, TOUR_MANIFEST_URL).href;
