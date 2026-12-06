import {join} from "node:path";
import type {DemoBrowser} from "../browser/demoBrowser";
import {demoPathsOf} from "../browser/demoPaths";
import {boxOf, DEFAULT_APPEARANCE, hideSceneLabel, type NamedChoice, openWithAppearance, showSceneLabel} from "./appearancePage";

export const NOTE_SCENE_VIEWPORT = {width: 390, height: 1100};
export const NOTE_SCENE_DEVICE_SCALE_FACTOR = 3;

const NOTE_NOTEBOOK_KEY = "product";
const NOTE_KEY = "designPrinciples";
const NOTE_TITLE_ELEMENT_ID = "noteTitle";
const TEXT_AREA_SIZE = 390;
const TEXT_AREA_LEFT = 0;
const NOTE_ZOOM = 1.35;
const TITLE_AREA_TOP_ABOVE_LABEL = 12;
const BODY_AREA_TOP_ABOVE_TEXT = 12;

export const FONT_CHOICES: NamedChoice[] = [
    {id: "inter", name: "Inter"},
    {id: "lexend", name: "Lexend"},
    {id: "atkinson-hyperlegible", name: "Atkinson Hyperlegible"},
    {id: "jetbrains-mono", name: "JetBrains Mono"},
    {id: "nunito-sans", name: "Nunito Sans"}
];

export interface NoteStills {
    titleAndText: string[];
    titleAndTextLabeled: string[];
    text: string[];
}

const textAreaFrom = (top: number) => ({x: TEXT_AREA_LEFT, y: Math.round(top), width: TEXT_AREA_SIZE, height: TEXT_AREA_SIZE});

// Hides the tags and the editor toolbar between the title and the text, and zooms the note, so the clip is a close-up of the title and the first lines.
const stageNoteCloseUp = (demo: DemoBrowser) => demo.page.evaluate(({titleElementId, zoom}) => {
    const noteHeader = document.getElementById(titleElementId)?.parentElement;
    const noteEditor = noteHeader?.parentElement;
    if (noteEditor) {
        noteEditor.style.zoom = String(zoom);
    }
    const propertyBar = noteHeader?.nextElementSibling as HTMLElement | null | undefined;
    if (propertyBar) {
        propertyBar.style.display = "none";
    }
    let editorPart = document.querySelector(".ProseMirror");
    while (editorPart && !editorPart.previousElementSibling?.querySelector("button")) {
        editorPart = editorPart.parentElement;
    }
    const toolbar = editorPart?.previousElementSibling as HTMLElement | null | undefined;
    if (toolbar) {
        toolbar.style.display = "none";
    }
}, {titleElementId: NOTE_TITLE_ELEMENT_ID, zoom: NOTE_ZOOM});

export const captureFontStills = async (demo: DemoBrowser, stillsFolder: string): Promise<NoteStills> => {
    const stills: NoteStills = {titleAndText: [], titleAndTextLabeled: [], text: []};
    const notePath = demoPathsOf(demo.seedResult).note(NOTE_NOTEBOOK_KEY, NOTE_KEY);
    for (const font of FONT_CHOICES) {
        console.log(`  Font ${font.name}.`);
        await openWithAppearance(demo, notePath, {...DEFAULT_APPEARANCE, fontId: font.id});
        const textStill = join(stillsFolder, `font-${font.id}-text.png`);
        const titleAndTextStill = join(stillsFolder, `font-${font.id}-title-and-text.png`);
        const labeledStill = join(stillsFolder, `font-${font.id}-title-and-text-labeled.png`);
        await stageNoteCloseUp(demo);
        const firstTextLine = await boxOf(demo.page.locator(".ProseMirror > *").first());
        await demo.page.screenshot({path: textStill, clip: textAreaFrom(firstTextLine.y - BODY_AREA_TOP_ABOVE_TEXT)});
        const titleLabel = await boxOf(demo.page.locator(`label[for='${NOTE_TITLE_ELEMENT_ID}']`));
        const titleArea = textAreaFrom(titleLabel.y - TITLE_AREA_TOP_ABOVE_LABEL);
        await demo.page.screenshot({path: titleAndTextStill, clip: titleArea});
        await showSceneLabel(demo.page, titleArea, font.name);
        await demo.page.screenshot({path: labeledStill, clip: titleArea});
        await hideSceneLabel(demo.page);
        stills.text.push(textStill);
        stills.titleAndText.push(titleAndTextStill);
        stills.titleAndTextLabeled.push(labeledStill);
    }
    return stills;
};
