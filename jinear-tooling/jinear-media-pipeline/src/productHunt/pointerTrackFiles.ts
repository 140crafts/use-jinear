import {existsSync} from "node:fs";
import {readdir, readFile} from "node:fs/promises";
import {join} from "node:path";
import type {PointerTrack} from "./pointerTrack";
import {recordingsFolderOf} from "./productHuntFolders";

export const readPointerTracks = async () => {
    const pointerTracks: Record<string, PointerTrack> = {};
    for (const appearanceName of ["light", "dark"]) {
        const folder = recordingsFolderOf(appearanceName);
        if (!existsSync(folder)) {
            continue;
        }
        const trackFileNames = (await readdir(folder)).filter((fileName) => fileName.endsWith(".json"));
        for (const trackFileName of trackFileNames) {
            pointerTracks[`${appearanceName}/${trackFileName.replace(/\.json$/, "")}`] = JSON.parse(await readFile(join(folder, trackFileName), "utf8"));
        }
    }
    return pointerTracks;
};
