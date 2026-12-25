import {mkdir, rm} from "node:fs/promises";
import {join} from "node:path";
import {stripVTControlCharacters} from "node:util";
import {type FullSeedResult, packageFile} from "../pipelineEnvironment";
import type {ProductHuntAppearance} from "../productHunt/productHuntAppearances";
import {createPerformer} from "../record/performer";
import type {ClipContext} from "../record/productClips";
import {withTourBrowser} from "./tourBrowser";
import {hideSpotlight} from "./tourSpotlight";
import {createTourStepDirector} from "./tourStepDirector";
import type {TourStep} from "./tourSteps";

export interface BrokenTourStep {
    appearanceName: string;
    stepName: string;
    reason: string;
    screenshotFile: string;
}

const TOUR_CHECK_FOLDER = packageFile("out/tour-check");
const CHECK_PLAYBACK_RATE = 4;
const ELEMENT_TIMEOUT_MILLIS = 10_000;
const PAGE_LOAD_TIMEOUT_MILLIS = 30_000;

const reasonOf = (error: unknown) => stripVTControlCharacters(error instanceof Error ? error.message : String(error)).trim();

const performStep = async (context: ClipContext, step: TourStep) => {
    const page = context.demo.page;
    await step.open(context);
    await page.mouse.move(step.startPoint.x, step.startPoint.y);
    const performer = createPerformer(page, CHECK_PLAYBACK_RATE, step.startPoint);
    const startedAt = performance.now();
    const outputSecondsNow = () => ((performance.now() - startedAt) / 1000) * CHECK_PLAYBACK_RATE;
    const {director} = createTourStepDirector(page, step, performer, outputSecondsNow);
    await step.perform(context, director);
};

const performStepAndResetState = async (context: ClipContext, step: TourStep, screenshotFile: string) => {
    await step.resetState?.(context);
    try {
        await performStep(context, step);
    } catch (error) {
        await context.demo.page.screenshot({path: screenshotFile});
        throw error;
    } finally {
        await step.resetState?.(context);
    }
};

const findProblemOfStep = async (context: ClipContext, appearance: ProductHuntAppearance, step: TourStep): Promise<BrokenTourStep | undefined> => {
    const screenshotFile = join(TOUR_CHECK_FOLDER, `${appearance.name}-${step.name}.png`);
    await rm(screenshotFile, {force: true});
    try {
        await performStepAndResetState(context, step, screenshotFile);
        console.log(`  OK      ${appearance.name} ${step.name}`);
        return undefined;
    } catch (error) {
        console.log(`  BROKEN  ${appearance.name} ${step.name}`);
        return {appearanceName: appearance.name, stepName: step.name, reason: reasonOf(error), screenshotFile};
    } finally {
        await hideSpotlight(context.demo.page).catch(() => undefined);
    }
};

export const findBrokenTourSteps = async (appUrl: string, seedResult: FullSeedResult, appearance: ProductHuntAppearance, steps: TourStep[]): Promise<BrokenTourStep[]> => {
    await mkdir(TOUR_CHECK_FOLDER, {recursive: true});
    return withTourBrowser(appUrl, seedResult, appearance, async (context) => {
        context.demo.page.setDefaultTimeout(ELEMENT_TIMEOUT_MILLIS);
        context.demo.page.setDefaultNavigationTimeout(PAGE_LOAD_TIMEOUT_MILLIS);
        const brokenSteps: BrokenTourStep[] = [];
        for (const step of steps) {
            const brokenStep = await findProblemOfStep(context, appearance, step);
            if (brokenStep) {
                brokenSteps.push(brokenStep);
            }
        }
        return brokenSteps;
    });
};
