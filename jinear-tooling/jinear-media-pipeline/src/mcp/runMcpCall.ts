import {appendFile} from "node:fs/promises";
import {demoLoginOf} from "../browser/demoBrowser";
import {loadProfile, readSeedResult, runCommand} from "../pipelineEnvironment";
import {mcpCallLogFileOf, openMcpClient} from "./mcpClient";

const PROFILE_OPTION = "--profile";

const valueAfterOption = (commandArguments: string[], optionName: string) => {
    const optionIndex = commandArguments.indexOf(optionName);
    return optionIndex === -1 ? undefined : commandArguments[optionIndex + 1];
};

const withoutOption = (commandArguments: string[], optionName: string) => {
    const optionIndex = commandArguments.indexOf(optionName);
    return optionIndex === -1 ? commandArguments : [...commandArguments.slice(0, optionIndex), ...commandArguments.slice(optionIndex + 2)];
};

runCommand(async () => {
    const commandArguments = process.argv.slice(2);
    const profile = loadProfile(valueAfterOption(commandArguments, PROFILE_OPTION));
    const [toolNameOrList, toolArgumentsJson] = withoutOption(commandArguments, PROFILE_OPTION);
    if (!toolNameOrList) {
        console.error("Usage: yarn mcp-call <tool name | list> [JSON arguments] [--profile name]");
        process.exit(1);
    }
    const seedResult = await readSeedResult(profile);
    const mcpClient = await openMcpClient(profile, seedResult.apiUrl, demoLoginOf(seedResult, "owner"));
    if (toolNameOrList === "list") {
        const tools = await mcpClient.listTools();
        console.log(tools.map((tool) => `${tool.name}: ${JSON.stringify(tool.inputSchema)}`).join("\n"));
        return;
    }
    const toolArguments = toolArgumentsJson ? JSON.parse(toolArgumentsJson) as Record<string, unknown> : {};
    const result = await mcpClient.callTool(toolNameOrList, toolArguments);
    const callLogEntry = {calledAt: new Date().toISOString(), toolName: toolNameOrList, toolArguments, ...result};
    await appendFile(mcpCallLogFileOf(profile), `${JSON.stringify(callLogEntry)}\n`);
    console.log(result.isError ? `ERROR ${result.text}` : result.text);
});
