import {mkdir, rm, writeFile} from "node:fs/promises";
import {join} from "node:path";
import {setTimeout as setTimeoutPromise} from "node:timers/promises";
import type {CDPSession, Page} from "playwright";

export interface RecordedFrame {
    fileName: string;
    outputSeconds: number;
}

export interface ScreenRecording {
    outputSecondsNow: () => number;
    stop: () => Promise<RecordedFrame[]>;
}

const CAPTURE_TIMEOUT_MILLIS = 700;
const FRAME_JPEG_QUALITY = 92;
const NORMAL_PLAYBACK_RATE = 1;

const frameFileNameOf = (frameIndex: number) => `frame-${String(frameIndex).padStart(6, "0")}.jpg`;

export interface ScreenArea {
    x: number;
    y: number;
    width: number;
    height: number;
}

// page.screenshot reads the scroll position first and captures after it, so fixed elements jump in frames of a page that scrolls.
const captureViewport = async (cdpSession: CDPSession) => {
    const {data} = await cdpSession.send("Page.captureScreenshot", {format: "jpeg", quality: FRAME_JPEG_QUALITY, captureBeyondViewport: false});
    return Buffer.from(data, "base64");
};

// A capture that is open while the page loads a new document never answers.
const captureViewportOrUndefined = (cdpSession: CDPSession): Promise<Buffer | undefined> => {
    const capture = captureViewport(cdpSession);
    capture.catch(() => undefined);
    return Promise.race([capture, setTimeoutPromise(CAPTURE_TIMEOUT_MILLIS, undefined)]);
};

export const startScreenRecording = async (page: Page, framesFolder: string, playbackRate: number, area?: ScreenArea): Promise<ScreenRecording> => {
    await rm(framesFolder, {recursive: true, force: true});
    await mkdir(framesFolder, {recursive: true});
    const cdpSession = await page.context().newCDPSession(page);
    await cdpSession.send("Animation.enable");
    await cdpSession.send("Animation.setPlaybackRate", {playbackRate});
    const frames: RecordedFrame[] = [];
    const pendingWrites: Promise<void>[] = [];
    const startedAt = performance.now();
    let stopRequested = false;
    const captureFrames = async () => {
        while (!stopRequested) {
            const requestedAt = performance.now();
            const jpeg = area
                ? await page.screenshot({type: "jpeg", quality: FRAME_JPEG_QUALITY, caret: "initial", animations: "allow", clip: area})
                : await captureViewportOrUndefined(cdpSession);
            if (!jpeg) {
                continue;
            }
            const capturedAt = (requestedAt + performance.now()) / 2;
            const fileName = frameFileNameOf(frames.length);
            frames.push({fileName, outputSeconds: ((capturedAt - startedAt) / 1000) * playbackRate});
            pendingWrites.push(writeFile(join(framesFolder, fileName), jpeg));
        }
    };
    const capturing = captureFrames();
    return {
        outputSecondsNow: () => ((performance.now() - startedAt) / 1000) * playbackRate,
        stop: async () => {
            stopRequested = true;
            await capturing;
            await cdpSession.send("Animation.setPlaybackRate", {playbackRate: NORMAL_PLAYBACK_RATE});
            await cdpSession.detach();
            await Promise.all(pendingWrites);
            return frames;
        }
    };
};
