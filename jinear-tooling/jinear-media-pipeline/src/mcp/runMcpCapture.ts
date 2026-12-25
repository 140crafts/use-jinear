import {readFile} from "node:fs/promises";
import {join} from "node:path";
import {openDemoBrowser} from "../browser/demoBrowser";
import {PHONE_IMAGE_VARIANT_WIDTHS} from "../capture/imageVariants";
import {capturePageImageVariants} from "../capture/pageCapture";
import {loadProfile, parsePipelineArguments, readSeedResult, requireEnvironment, runCommand, SITE_ASSETS_FOLDER} from "../pipelineEnvironment";
import {mcpCallLogFileOf} from "./mcpClient";

const MCP_RESULT_IMAGE_NAME = "mcp-note";
const MCP_RESULT_PHONE_IMAGE_NAME = "mcp-note-phone";
const PHONE_VIEWPORT = {width: 390, height: 844};
const PHONE_IMAGE_CLIP = {x: 0, y: 0, width: 390, height: 705};
const NOTE_BODY_SELECTOR = ".ProseMirror";
const NOTE_BODY_TOP_PIXELS = 200;

interface McpCallLogEntry {
    toolName: string;
    isError: boolean;
    text: string;
}

const appPathOfLastNoteCreatedOverMcp = (callLog: string) => {
    const createdNotes = callLog
        .split("\n")
        .filter((line) => line.trim().length > 0)
        .map((line) => JSON.parse(line) as McpCallLogEntry)
        .filter((entry) => entry.toolName === "create_note" && !entry.isError);
    const lastCreatedNote = createdNotes[createdNotes.length - 1];
    if (!lastCreatedNote) {
        throw new Error("The MCP call log has no create_note call. Write the note with yarn mcp-call first.");
    }
    const createNoteResult = JSON.parse(lastCreatedNote.text) as {edit: {url: string}};
    const noteUrl = new URL(createNoteResult.edit.url);
    return `${noteUrl.pathname}${noteUrl.search}`;
};

const scrollNoteBodyToTop = (noteBody: Element, noteBodyTopPixels: number) =>
    window.scrollBy(0, noteBody.getBoundingClientRect().top - noteBodyTopPixels);

runCommand(async () => {
    const pipelineArguments = parsePipelineArguments(process.argv.slice(2));
    const profile = loadProfile(pipelineArguments.profileName);
    const environment = requireEnvironment(profile, ["JINEAR_APP_URL"]);
    const seedResult = await readSeedResult(profile);
    const notePath = appPathOfLastNoteCreatedOverMcp(await readFile(mcpCallLogFileOf(profile), "utf8"));
    const imagesFolder = join(SITE_ASSETS_FOLDER, "images");
    const demo = await openDemoBrowser(environment.JINEAR_APP_URL, seedResult);
    try {
        console.log(`Capturing the note at ${notePath}.`);
        await demo.openApp(notePath);
        const fileNames = await capturePageImageVariants(demo.page, imagesFolder, MCP_RESULT_IMAGE_NAME);
        console.log(`  Wrote ${fileNames.join(", ")}.`);
        await demo.page.setViewportSize(PHONE_VIEWPORT);
        await demo.openApp(notePath);
        await demo.page.locator(NOTE_BODY_SELECTOR).first().evaluate(scrollNoteBodyToTop, NOTE_BODY_TOP_PIXELS);
        await demo.waitForQuietPage();
        const phoneFileNames = await capturePageImageVariants(demo.page, imagesFolder, MCP_RESULT_PHONE_IMAGE_NAME, {
            widths: PHONE_IMAGE_VARIANT_WIDTHS,
            clip: PHONE_IMAGE_CLIP,
        });
        console.log(`  Wrote ${phoneFileNames.join(", ")}.`);
    } finally {
        await demo.close();
    }
});
