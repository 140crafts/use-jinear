import {existsSync, readFileSync} from "node:fs";
import {mkdir} from "node:fs/promises";
import {join} from "node:path";
import {openWithAppearance} from "../appearance/appearancePage";
import {type DemoBrowser, openDemoBrowser} from "../browser/demoBrowser";
import {type DemoPaths, demoPathsOf} from "../browser/demoPaths";
import {type ProductShot, productShots} from "../capture/productShots";
import {mcpCallLogFileOf} from "../mcp/mcpClient";
import {type FullSeedResult, loadProfile, type PipelineProfile, parsePipelineArguments, readSeedResult, requireEnvironment, runCommand, selectByName} from "../pipelineEnvironment";
import {appearanceNamesOf, type ProductHuntAppearance, selectAppearances, SHOWCASE_THEME_IDS} from "./productHuntAppearances";
import {phoneScreensFolderOf, screensFolderOf, themeStillsFolder} from "./productHuntFolders";

const HIDE_TEXT_CARET_STYLE = "* { caret-color: transparent !important; }";
const PHONE_VIEWPORT = {width: 390, height: 844};
const PHONE_DEVICE_SCALE_FACTOR = 3;
const RESTING_MOUSE_POINT = {x: 1, y: 1};

const SEARCH_QUERY = "widget";
const SEARCH_RESULTS_WAIT_MILLIS = 2_000;

const openSearchWithQuery = async (demo: DemoBrowser, paths: DemoPaths) => {
    await demo.openApp(paths.project("product"));
    await demo.page.getByText("Search", {exact: true}).first().click();
    await demo.page.waitForFunction(() => document.activeElement?.tagName === "INPUT");
    await demo.page.keyboard.type(SEARCH_QUERY, {delay: 60});
    await demo.page.waitForTimeout(SEARCH_RESULTS_WAIT_MILLIS);
    await demo.waitForQuietPage();
};

const extraShots: ProductShot[] = [
    {name: "search", open: openSearchWithQuery},
    {name: "boards", open: (demo, paths) => demo.openApp(paths.projectBoards("product"))},
    {name: "marketing", open: (demo, paths) => demo.openApp(paths.project("marketing"))},
    {name: "launch-board", open: (demo, paths) => demo.openApp(paths.board("marketing", "launch"))},
    {name: "blog-note", open: (demo, paths) => demo.openApp(paths.note("marketing", "blogDraft"))}
];

interface McpCallLogEntry {
    toolName: string;
    isError: boolean;
    text: string;
}

const appPathOfLastNoteCreatedOverMcp = (profile: PipelineProfile) => {
    const callLogFile = mcpCallLogFileOf(profile);
    if (!existsSync(callLogFile)) {
        return undefined;
    }
    const createdNotes = readFileSync(callLogFile, "utf8")
        .split("\n")
        .filter((line) => line.trim().length > 0)
        .map((line) => JSON.parse(line) as McpCallLogEntry)
        .filter((entry) => entry.toolName === "create_note" && !entry.isError);
    const lastCreatedNote = createdNotes[createdNotes.length - 1];
    if (!lastCreatedNote) {
        return undefined;
    }
    const noteUrl = new URL((JSON.parse(lastCreatedNote.text) as {edit: {url: string}}).edit.url);
    return `${noteUrl.pathname}${noteUrl.search}`;
};

const mcpNoteShotsOf = (profile: PipelineProfile): ProductShot[] => {
    const notePath = appPathOfLastNoteCreatedOverMcp(profile);
    return notePath ? [{name: "mcp-note", open: (demo) => demo.openApp(notePath)}] : [];
};

const phoneShots: ProductShot[] = [
    {name: "tasks", open: (demo, paths) => demo.openApp(paths.project("product"))},
    {name: "calendar", open: (demo, paths) => demo.openApp(paths.calendar())},
    {name: "notes", open: (demo, paths) => demo.openApp(paths.note("product", "releasePlan"))},
    {name: "task", open: (demo, paths) => demo.openApp(paths.task("widgets"))}
];

const saveScreenshot = async (demo: DemoBrowser, file: string) => {
    await demo.page.addStyleTag({content: HIDE_TEXT_CARET_STYLE});
    await demo.page.mouse.move(RESTING_MOUSE_POINT.x, RESTING_MOUSE_POINT.y);
    await demo.page.screenshot({type: "png", path: file});
    console.log(`  Wrote ${file}.`);
};

const captureShots = async (demo: DemoBrowser, paths: DemoPaths, appearance: ProductHuntAppearance, shots: ProductShot[], folder: string) => {
    await mkdir(folder, {recursive: true});
    await openWithAppearance(demo, paths.project("product"), appearance.preferences);
    for (const shot of shots) {
        console.log(`Capturing ${appearance.name} ${shot.name}.`);
        await shot.open(demo, paths);
        await saveScreenshot(demo, join(folder, `${shot.name}.png`));
    }
};

const withDemoBrowser = async (appUrl: string, seedResult: FullSeedResult, phone: boolean, work: (demo: DemoBrowser) => Promise<void>) => {
    const browserOptions = phone ? {viewport: PHONE_VIEWPORT, deviceScaleFactor: PHONE_DEVICE_SCALE_FACTOR} : {};
    const demo = await openDemoBrowser(appUrl, seedResult, undefined, browserOptions);
    try {
        await work(demo);
    } finally {
        await demo.close();
    }
};

const captureThemeStills = async (demo: DemoBrowser, paths: DemoPaths, baseAppearance: ProductHuntAppearance) => {
    await mkdir(themeStillsFolder, {recursive: true});
    for (const themeId of SHOWCASE_THEME_IDS) {
        console.log(`Capturing the theme ${themeId}.`);
        await openWithAppearance(demo, paths.project("product"), {...baseAppearance.preferences, themeId});
        await saveScreenshot(demo, join(themeStillsFolder, `${themeId}.png`));
    }
};

runCommand(async () => {
    const commandArguments = process.argv.slice(2);
    const pipelineArguments = parsePipelineArguments(commandArguments);
    const profile = loadProfile(pipelineArguments.profileName);
    const environment = requireEnvironment(profile, ["JINEAR_APP_URL"]);
    const seedResult = await readSeedResult(profile);
    const paths = demoPathsOf(seedResult);
    const appearances = selectAppearances(appearanceNamesOf(commandArguments));
    const desktopShots = selectByName([...productShots.filter((shot) => shot.name !== "search"), ...extraShots, ...mcpNoteShotsOf(profile)], pipelineArguments.only);
    const selectedPhoneShots = selectByName([...phoneShots, ...mcpNoteShotsOf(profile)], pipelineArguments.only.filter((name) => [...phoneShots, ...mcpNoteShotsOf(profile)].some((shot) => shot.name === name)));
    const skipPhone = commandArguments.includes("--no-phone");
    const skipThemes = commandArguments.includes("--no-themes");
    await withDemoBrowser(environment.JINEAR_APP_URL, seedResult, false, async (demo) => {
        for (const appearance of appearances) {
            await captureShots(demo, paths, appearance, desktopShots, screensFolderOf(appearance.name));
        }
        if (!skipThemes) {
            await captureThemeStills(demo, paths, appearances[0]);
        }
    });
    if (skipPhone) {
        return;
    }
    await withDemoBrowser(environment.JINEAR_APP_URL, seedResult, true, async (demo) => {
        for (const appearance of appearances) {
            await captureShots(demo, paths, appearance, selectedPhoneShots, phoneScreensFolderOf(appearance.name));
        }
    });
});
