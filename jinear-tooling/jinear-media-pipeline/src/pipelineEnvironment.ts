import {existsSync} from "node:fs";
import {readFile} from "node:fs/promises";
import {fileURLToPath} from "node:url";
import type {SeededContent} from "./seed/content/seedContent";
import type {SeedResult} from "./seed/seedWorkspace";

export interface FullSeedResult extends SeedResult {
    seededAt: string;
    content: SeededContent;
}

export interface PipelineProfile {
    name: string;
    envFileName: string;
}

export interface PipelineArguments {
    profileName: string | undefined;
    only: string[];
}

const VALUE_FLAGS = ["--only", "--appearance", "--publish"];

export const parsePipelineArguments = (commandArguments: string[]): PipelineArguments => {
    const onlyFlagIndex = commandArguments.indexOf("--only");
    const onlyValue = onlyFlagIndex >= 0 ? commandArguments[onlyFlagIndex + 1] ?? "" : "";
    const flagValueIndexes = VALUE_FLAGS.map((flag) => commandArguments.indexOf(flag)).filter((flagIndex) => flagIndex >= 0).map((flagIndex) => flagIndex + 1);
    const positionalArguments = commandArguments.filter((argument, index) => !argument.startsWith("--") && !flagValueIndexes.includes(index));
    return {
        profileName: positionalArguments[0],
        only: onlyValue.split(",").map((name) => name.trim()).filter((name) => name.length > 0)
    };
};

export const selectByName = <TItem extends {name: string}>(items: TItem[], only: string[]): TItem[] => {
    const unknownNames = only.filter((name) => !items.some((item) => item.name === name));
    if (unknownNames.length > 0) {
        console.error(`Unknown names: ${unknownNames.join(", ")}. Known names: ${items.map((item) => item.name).join(", ")}.`);
        process.exit(1);
    }
    return only.length === 0 ? items : items.filter((item) => only.includes(item.name));
};

export const packageFile = (relativePath: string) => fileURLToPath(new URL(`../${relativePath}`, import.meta.url));

export const OUT_FOLDER = packageFile("out");

export const loadProfile = (profileName: string | undefined): PipelineProfile => {
    const envFileName = profileName ? `.env.${profileName}` : ".env";
    const envFile = packageFile(envFileName);
    if (!existsSync(envFile)) {
        console.error(`There is no ${envFileName}. Copy .env.example to ${envFileName} and fill it in.`);
        process.exit(1);
    }
    process.loadEnvFile(envFile);
    return {name: profileName ?? "local", envFileName};
};

export const requireEnvironment = <TName extends string>(profile: PipelineProfile, names: readonly TName[]): Record<TName, string> => {
    const missing = names.filter((name) => !process.env[name]);
    if (missing.length > 0) {
        console.error(`Set ${missing.join(", ")} in ${profile.envFileName}.`);
        process.exit(1);
    }
    return Object.fromEntries(names.map((name) => [name, process.env[name] as string])) as Record<TName, string>;
};

export const SITE_ASSETS_FOLDER = packageFile("out/site-assets");

export const seedResultFileOf = (profile: PipelineProfile) => packageFile(`out/seed-result.${profile.name}.json`);

export const readSeedResult = async (profile: PipelineProfile): Promise<FullSeedResult> => {
    const seedResultFile = seedResultFileOf(profile);
    if (!existsSync(seedResultFile)) {
        console.error(`There is no ${seedResultFile}. Run "yarn seed${profile.name === "local" ? "" : ` ${profile.name}`}" first.`);
        process.exit(1);
    }
    return JSON.parse(await readFile(seedResultFile, "utf8"));
};

export const runCommand = (command: () => Promise<void>) => {
    command().catch((error: unknown) => {
        console.error(error instanceof Error ? error.stack ?? error.message : error);
        process.exit(1);
    });
};
