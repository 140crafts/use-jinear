import type {Page} from "playwright";
import {NOTE_EDIT_ADDED_TEXT, NOTE_EDIT_ANCHOR_TEXT, NOTE_EDIT_NOTE_KEY, NOTE_EDIT_NOTEBOOK_KEY, type ClipContext} from "../record/productClips";

const NOTE_SAVE_WAIT_MILLIS = 10_000;
const KEY_PRESS_GAP_MILLIS = 300;
const ADDED_LINE_START = NOTE_EDIT_ADDED_TEXT.trim();

const noteEditorTextOf = (page: Page) => page.locator(".ProseMirror").last().innerText();

const anchorIsFollowedByNextSection = (noteText: string) => {
    const anchorEnd = noteText.indexOf(NOTE_EDIT_ANCHOR_TEXT) + NOTE_EDIT_ANCHOR_TEXT.length;
    return noteText.slice(anchorEnd).trimStart().startsWith("Before we submit");
};

const selectParagraphStartingWith = (page: Page, lineStart: string) => page.evaluate((text) => {
    const editor = Array.from(document.querySelectorAll(".ProseMirror")).pop() as HTMLElement;
    const paragraph = Array.from(editor.querySelectorAll("p")).find((candidate) => (candidate.textContent ?? "").startsWith(text));
    if (!paragraph) {
        return "";
    }
    editor.focus();
    const range = document.createRange();
    range.selectNodeContents(paragraph);
    const selection = window.getSelection();
    selection?.removeAllRanges();
    selection?.addRange(range);
    return selection?.toString() ?? "";
}, lineStart);

export const removeNoteEditLine = async ({demo, paths}: ClipContext) => {
    const notePath = paths.note(NOTE_EDIT_NOTEBOOK_KEY, NOTE_EDIT_NOTE_KEY);
    await demo.openApp(notePath);
    if (!(await noteEditorTextOf(demo.page)).includes(ADDED_LINE_START)) {
        return;
    }
    const selectedText = await selectParagraphStartingWith(demo.page, ADDED_LINE_START);
    if (!selectedText.startsWith(ADDED_LINE_START) || selectedText.includes("\n")) {
        throw new Error(`The cleanup selected "${selectedText}", not only the added line. Clean the note by hand.`);
    }
    for (let pressCount = 0; pressCount < 3 && !anchorIsFollowedByNextSection(await noteEditorTextOf(demo.page)); pressCount += 1) {
        await demo.page.keyboard.press("Backspace");
        await demo.page.waitForTimeout(KEY_PRESS_GAP_MILLIS);
    }
    if (!anchorIsFollowedByNextSection(await noteEditorTextOf(demo.page))) {
        throw new Error("The added line is gone, but the note does not look as seeded. Check the release plan note by hand.");
    }
    await demo.page.waitForTimeout(NOTE_SAVE_WAIT_MILLIS);
    await demo.openApp(notePath);
    if ((await noteEditorTextOf(demo.page)).includes(ADDED_LINE_START)) {
        throw new Error("The added line came back after a reload. Clean the release plan note by hand.");
    }
};
