import {openDemoBrowser} from "../browser/demoBrowser";
import {demoPathsOf} from "../browser/demoPaths";
import type {FullSeedResult} from "../pipelineEnvironment";
import {openWithAppearance} from "../appearance/appearancePage";
import type {ProductHuntAppearance} from "../productHunt/productHuntAppearances";
import {openClipApi} from "../record/clipApi";
import {addDemoCursor} from "../record/demoCursor";
import type {ClipContext} from "../record/productClips";

export const TOUR_VIEWPORT = {width: 1280, height: 800};
const TOUR_DEVICE_SCALE_FACTOR = 2;

export const withTourBrowser = async <TResult>(
    appUrl: string,
    seedResult: FullSeedResult,
    appearance: ProductHuntAppearance,
    useTourBrowser: (context: ClipContext) => Promise<TResult>
): Promise<TResult> => {
    const demo = await openDemoBrowser(appUrl, seedResult, undefined, {viewport: TOUR_VIEWPORT, deviceScaleFactor: TOUR_DEVICE_SCALE_FACTOR});
    try {
        await addDemoCursor(demo.context);
        const paths = demoPathsOf(seedResult);
        const api = await openClipApi(seedResult, demo.login);
        await openWithAppearance(demo, paths.project("product"), appearance.preferences);
        return await useTourBrowser({demo, paths, api, state: new Map()});
    } finally {
        await demo.close();
    }
};
