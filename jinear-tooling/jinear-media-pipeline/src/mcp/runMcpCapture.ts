import {readFile} from "node:fs/promises";
import {join} from "node:path";
import {openDemoBrowser} from "../browser/demoBrowser";
import {capturePageImageVariants} from "../capture/pageCapture";
import {loadProfile, parsePipelineArguments, readSeedResult, requireEnvironment, runCommand, SITE_ASSETS_FOLDER} from "../pipelineEnvironment";
import {mcpCallLogFileOf} from "./mcpClient";

const MCP_RESULT_IMAGE_NAME = "mcp-note";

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
    } finally {
        await demo.close();
    }
});
