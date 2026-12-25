import {type DemoBrowser, DEMO_VIEWPORT} from "../browser/demoBrowser";
import type {DemoPaths} from "../browser/demoPaths";
import {IMAGE_VARIANT_WIDTHS, PHONE_IMAGE_VARIANT_WIDTHS} from "./imageVariants";

export type ShotDevice = "computer" | "phone";

export interface ProductShot {
    name: string;
    device?: ShotDevice;
    open: (demo: DemoBrowser, paths: DemoPaths) => Promise<void>;
}

export const SHOT_DEVICE_SETTINGS: Record<ShotDevice, {viewport: {width: number; height: number}; imageWidths: number[]}> = {
    computer: {viewport: DEMO_VIEWPORT, imageWidths: IMAGE_VARIANT_WIDTHS},
    phone: {viewport: {width: 390, height: 780}, imageWidths: PHONE_IMAGE_VARIANT_WIDTHS}
};

const SEARCH_QUERY = "widget";
const SEARCH_RESULTS_WAIT_MILLIS = 1_500;

const openSearchWithQuery = async (demo: DemoBrowser, paths: DemoPaths) => {
    await demo.openApp(paths.project("product"));
    await demo.page.getByText("Search", {exact: true}).first().click();
    await demo.page.keyboard.type(SEARCH_QUERY, {delay: 40});
    await demo.page.waitForTimeout(SEARCH_RESULTS_WAIT_MILLIS);
    await demo.waitForQuietPage();
};

export const productShots: ProductShot[] = [
    {name: "tasks", open: (demo, paths) => demo.openApp(paths.project("product"))},
    {name: "board", open: (demo, paths) => demo.openApp(paths.board("product", "sprint"))},
    {name: "task", open: (demo, paths) => demo.openApp(paths.task("widgets"))},
    {name: "calendar", open: (demo, paths) => demo.openApp(paths.calendar())},
    {name: "calendar-phone", device: "phone", open: (demo, paths) => demo.openApp(paths.calendar())},
    {name: "notes", open: (demo, paths) => demo.openApp(paths.note("product", "releasePlan"))},
    {name: "files", open: (demo, paths) => demo.openApp(paths.files())},
    {name: "search", open: openSearchWithQuery}
];
