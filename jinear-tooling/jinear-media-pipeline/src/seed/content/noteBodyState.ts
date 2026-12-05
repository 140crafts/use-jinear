import {readFileSync} from "node:fs";
import {runInThisContext} from "node:vm";
import {fileURLToPath} from "node:url";

interface NoteCrdt {
    edit: (statesJson: string, html: string | null, title: string | null) => string;
}

interface NoteCrdtEditResult {
    update: string;
}

const NOTE_CRDT_BUNDLE_FILE = fileURLToPath(
    new URL("../../../../../jinear-core/src/main/resources/note-crdt/note-crdt.bundle.js", import.meta.url)
);

let loadedNoteCrdt: NoteCrdt | null = null;

const noteCrdt = (): NoteCrdt => {
    if (!loadedNoteCrdt) {
        runInThisContext(readFileSync(NOTE_CRDT_BUNDLE_FILE, "utf8"));
        loadedNoteCrdt = (globalThis as unknown as {noteCrdt: NoteCrdt}).noteCrdt;
    }
    return loadedNoteCrdt;
};

export const noteBodyStateOf = (title: string, html: string): string => {
    const editResult: NoteCrdtEditResult = JSON.parse(noteCrdt().edit("[]", html, title));
    return editResult.update;
};
