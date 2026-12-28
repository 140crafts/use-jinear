import type {Page} from "playwright";
import type {Performer, Point} from "../record/performer";
import type {BlogClipContext} from "./blogClip";

export const OPENING_HOLD_MILLIS = 700;
export const CLOSING_HOLD_MILLIS = 1_500;
export const REST_POINT: Point = {x: 960, y: 560};
export const PHONE_REST_POINT: Point = {x: 70, y: 140};

export const taskTitleOf = ({seedResult, paths}: BlogClipContext, taskKey: string) =>
    seedResult.content.tasks.find((task) => task.key === taskKey)?.title ?? paths.taskReference(taskKey);

export const projectIdOf = ({seedResult}: BlogClipContext, projectUsername: string) => {
    const project = [seedResult.companyProject, ...seedResult.projects].find((candidate) => candidate.username === projectUsername);
    if (!project) {
        throw new Error(`The seed result has no project ${projectUsername}.`);
    }
    return project.projectId;
};

const SCROLL_STEP_MILLIS = 16;
const SCROLL_MILLIS = 1_100;

export const scrollPageBy = async (page: Page, performer: Performer, pixels: number) => {
    const startScrollY = await page.evaluate(() => window.scrollY);
    const stepCount = Math.round(SCROLL_MILLIS / SCROLL_STEP_MILLIS);
    for (let step = 1; step <= stepCount; step += 1) {
        const easedProgress = (1 - Math.cos(Math.PI * step / stepCount)) / 2;
        await page.evaluate((scrollY) => window.scrollTo(0, scrollY), startScrollY + pixels * easedProgress);
        await performer.pause(SCROLL_STEP_MILLIS);
    }
};

export const scrollToBottomOf = async (page: Page, performer: Performer) => {
    const remainingPixels = await page.evaluate(() => document.documentElement.scrollHeight - window.innerHeight - window.scrollY);
    await scrollPageBy(page, performer, remainingPixels);
};

export const filterBy = async (page: Page, performer: Performer, filterName: string, optionNames: string[]) => {
    await performer.click(page.getByRole("button", {name: "Filter", exact: true}));
    await performer.click(page.getByRole("menuitem", {name: filterName, exact: true}));
    const selectButton = page.getByRole("button", {name: "Select", exact: true});
    await selectButton.waitFor({state: "visible"});
    await performer.pause(300);
    const picker = selectButton.locator("xpath=ancestor::*[.//input][1]");
    for (const optionName of optionNames) {
        await performer.click(picker.getByText(optionName, {exact: true}).first());
    }
    await performer.click(selectButton);
};
