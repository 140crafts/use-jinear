import type {DemoBrowser} from "../browser/demoBrowser";
import type {DemoPaths} from "../browser/demoPaths";

export interface ProductShot {
    name: string;
    open: (demo: DemoBrowser, paths: DemoPaths) => Promise<void>;
}

const SEARCH_QUERY = "widget";
const SEARCH_RESULTS_WAIT_MILLIS = 1_500;

const openSearchWithQuery = async (demo: DemoBrowser, paths: DemoPaths) => {
    await demo.openApp(paths.team("product"));
    await demo.page.getByText("Search", {exact: true}).first().click();
    await demo.page.keyboard.type(SEARCH_QUERY, {delay: 40});
    await demo.page.waitForTimeout(SEARCH_RESULTS_WAIT_MILLIS);
    await demo.waitForQuietPage();
};

export const productShots: ProductShot[] = [
    {name: "tasks", open: (demo, paths) => demo.openApp(paths.team("product"))},
    {name: "board", open: (demo, paths) => demo.openApp(paths.board("product", "sprint"))},
    {name: "task", open: (demo, paths) => demo.openApp(paths.task("widgets"))},
    {name: "calendar", open: (demo, paths) => demo.openApp(paths.calendar())},
    {name: "notes", open: (demo, paths) => demo.openApp(paths.note("product", "releasePlan"))},
    {name: "files", open: (demo, paths) => demo.openApp(paths.files())},
    {name: "search", open: openSearchWithQuery}
];
