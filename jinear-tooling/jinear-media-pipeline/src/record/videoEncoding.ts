import {spawn} from "node:child_process";
import {mkdir, writeFile} from "node:fs/promises";
import {dirname, join} from "node:path";
import type {RecordedFrame} from "./screenRecorder";

export const OUTPUT_FRAMES_PER_SECOND = 30;

const MASTER_CRF = 14;
const WEB_MP4_CRF = 24;
const WEB_WEBM_CRF = 40;
const LAST_FRAME_HOLD_SECONDS = 0.1;

export const runFfmpeg = (ffmpegArguments: string[]) => new Promise<void>((resolve, reject) => {
    const ffmpeg = spawn("ffmpeg", ["-hide_banner", "-loglevel", "error", "-y", ...ffmpegArguments], {stdio: ["ignore", "inherit", "inherit"]});
    ffmpeg.on("error", (error) => reject(new Error(`ffmpeg did not start. Install ffmpeg and add it to the PATH. ${error.message}`)));
    ffmpeg.on("close", (exitCode) => exitCode === 0 ? resolve() : reject(new Error(`ffmpeg stopped with the exit code ${exitCode}.`)));
});

const concatListOf = (frames: RecordedFrame[]) => {
    const entries = frames.map((frame, index) => {
        const nextFrame = frames[index + 1];
        const durationSeconds = nextFrame ? nextFrame.outputSeconds - frame.outputSeconds : LAST_FRAME_HOLD_SECONDS;
        return `file '${frame.fileName}'\nduration ${durationSeconds.toFixed(5)}`;
    });
    const lastFrame = frames[frames.length - 1];
    return `ffconcat version 1.0\n${entries.join("\n")}\nfile '${lastFrame.fileName}'\n`;
};

export const encodeMasterVideo = async (frames: RecordedFrame[], framesFolder: string, masterFile: string) => {
    if (frames.length < 2) {
        throw new Error("The recording has fewer than two frames.");
    }
    const concatListFile = join(framesFolder, "frames.ffconcat");
    await writeFile(concatListFile, concatListOf(frames));
    await mkdir(dirname(masterFile), {recursive: true});
    await runFfmpeg([
        "-f", "concat", "-safe", "0", "-i", concatListFile,
        "-vf", `fps=${OUTPUT_FRAMES_PER_SECOND},format=yuv420p`,
        "-c:v", "libx264", "-preset", "slow", "-crf", String(MASTER_CRF), "-movflags", "+faststart",
        masterFile
    ]);
};

export const durationSecondsOf = (frames: RecordedFrame[]) => frames[frames.length - 1].outputSeconds + LAST_FRAME_HOLD_SECONDS;

const loopFilterOf = (width: number, durationSeconds: number, crossfadeSeconds: number) => {
    const fadeStartSeconds = Math.max(0, durationSeconds - crossfadeSeconds).toFixed(3);
    return `[0:v]scale=${width}:-2:flags=lanczos,format=yuv420p,split[clip][start];`
        + `[start]trim=end_frame=1,loop=loop=-1:size=1,trim=duration=${crossfadeSeconds},setpts=PTS-STARTPTS[firstFrame];`
        + `[clip][firstFrame]xfade=transition=fade:duration=${crossfadeSeconds}:offset=${fadeStartSeconds},format=yuv420p[looped]`;
};

export interface RecordedScene {
    masterFile: string;
    durationSeconds: number;
}

const SCENE_BACKGROUND_COLOR = "0xE9E9EC";

const sceneOnCanvasFilterOf = (index: number, width: number, height: number) =>
    `[${index}:v]scale=${width}:${height}:force_original_aspect_ratio=decrease:flags=lanczos,`
        + `pad=${width}:${height}:(ow-iw)/2:(oh-ih)/2:color=${SCENE_BACKGROUND_COLOR},setsar=1,fps=${OUTPUT_FRAMES_PER_SECOND},format=yuv420p[scene${index}]`;

export const joinVideoScenes = async (scenes: RecordedScene[], outputFile: string, width: number, height: number, crossfadeSeconds: number): Promise<RecordedScene> => {
    const scaledScenes = scenes.map((_, index) => sceneOnCanvasFilterOf(index, width, height));
    let joinedSeconds = scenes[0].durationSeconds;
    let joinedLabel = "[scene0]";
    const fades = scenes.slice(1).map((scene, index) => {
        const fadedLabel = `[joined${index + 1}]`;
        const fade = `${joinedLabel}[scene${index + 1}]xfade=transition=fade:duration=${crossfadeSeconds}:offset=${(joinedSeconds - crossfadeSeconds).toFixed(3)}${fadedLabel}`;
        joinedSeconds += scene.durationSeconds - crossfadeSeconds;
        joinedLabel = fadedLabel;
        return fade;
    });
    await mkdir(dirname(outputFile), {recursive: true});
    await runFfmpeg([
        ...scenes.flatMap((scene) => ["-i", scene.masterFile]),
        "-filter_complex", [...scaledScenes, ...fades].join(";"), "-map", joinedLabel, "-an",
        "-c:v", "libx264", "-preset", "slow", "-crf", String(MASTER_CRF), "-movflags", "+faststart",
        outputFile
    ]);
    return {masterFile: outputFile, durationSeconds: joinedSeconds};
};

export interface LoopingClipFiles {
    mp4File: string;
    webmFile: string;
    posterPngFile: string;
}

export const encodeLoopingClip = async (masterFile: string, durationSeconds: number, outputFolder: string, name: string, width: number, crossfadeSeconds: number): Promise<LoopingClipFiles> => {
    await mkdir(outputFolder, {recursive: true});
    const filter = loopFilterOf(width, durationSeconds, crossfadeSeconds);
    const mp4File = join(outputFolder, `${name}.mp4`);
    const webmFile = join(outputFolder, `${name}.webm`);
    const posterPngFile = join(outputFolder, `${name}-poster.png`);
    await runFfmpeg([
        "-i", masterFile, "-filter_complex", filter, "-map", "[looped]", "-an",
        "-c:v", "libx264", "-preset", "slow", "-crf", String(WEB_MP4_CRF), "-profile:v", "high", "-movflags", "+faststart",
        mp4File
    ]);
    await runFfmpeg([
        "-i", masterFile, "-filter_complex", filter, "-map", "[looped]", "-an",
        "-c:v", "libvpx-vp9", "-crf", String(WEB_WEBM_CRF), "-b:v", "0", "-row-mt", "1", "-deadline", "good", "-cpu-used", "2",
        webmFile
    ]);
    await runFfmpeg(["-i", masterFile, "-frames:v", "1", posterPngFile]);
    return {mp4File, webmFile, posterPngFile};
};

export type StillTransition = {kind: "cut"} | {kind: "fade"; seconds: number};

const stillInputArgumentsOf = (stillFile: string, seconds: number) =>
    ["-loop", "1", "-framerate", String(OUTPUT_FRAMES_PER_SECOND), "-t", seconds.toFixed(3), "-i", stillFile];

const scaledStillFilterOf = (index: number, size: number) =>
    `[${index}:v]scale=${size}:${size}:flags=lanczos,setsar=1,format=yuv420p[still${index}]`;

const cutSequenceFilterOf = (stillCount: number, size: number) => {
    const scaledStills = Array.from({length: stillCount}, (_, index) => scaledStillFilterOf(index, size));
    const concatInputs = Array.from({length: stillCount}, (_, index) => `[still${index}]`).join("");
    return `${scaledStills.join(";")};${concatInputs}concat=n=${stillCount}:v=1:a=0[sequence]`;
};

// The first still comes back as the last input, so the last fade ends on the frame the loop starts with.
const fadeSequenceFilterOf = (stillCount: number, size: number, holdSeconds: number, fadeSeconds: number) => {
    const scaledStills = Array.from({length: stillCount + 1}, (_, index) => scaledStillFilterOf(index, size));
    const fades = Array.from({length: stillCount}, (_, index) => {
        const fromLabel = index === 0 ? "[still0]" : `[faded${index}]`;
        const toLabel = index === stillCount - 1 ? "[sequence]" : `[faded${index + 1}]`;
        return `${fromLabel}[still${index + 1}]xfade=transition=fade:duration=${fadeSeconds}:offset=${((index + 1) * holdSeconds).toFixed(3)}${toLabel}`;
    });
    return `${scaledStills.join(";")};${fades.join(";")}`;
};

const sequenceInputsOf = (stillFiles: string[], holdSeconds: number, transition: StillTransition) => {
    if (transition.kind === "cut") {
        return stillFiles.flatMap((stillFile) => stillInputArgumentsOf(stillFile, holdSeconds));
    }
    const fadingStillInputs = stillFiles.flatMap((stillFile) => stillInputArgumentsOf(stillFile, holdSeconds + transition.seconds));
    return [...fadingStillInputs, ...stillInputArgumentsOf(stillFiles[0], transition.seconds)];
};

export const encodeStillSequenceClip = async (stillFiles: string[], holdSeconds: number, transition: StillTransition, size: number, outputFolder: string, name: string): Promise<LoopingClipFiles> => {
    await mkdir(outputFolder, {recursive: true});
    const filter = transition.kind === "cut"
        ? cutSequenceFilterOf(stillFiles.length, size)
        : fadeSequenceFilterOf(stillFiles.length, size, holdSeconds, transition.seconds);
    const inputs = sequenceInputsOf(stillFiles, holdSeconds, transition);
    const mp4File = join(outputFolder, `${name}.mp4`);
    const webmFile = join(outputFolder, `${name}.webm`);
    const posterPngFile = join(outputFolder, `${name}-poster.png`);
    await runFfmpeg([
        ...inputs, "-filter_complex", filter, "-map", "[sequence]", "-an", "-r", String(OUTPUT_FRAMES_PER_SECOND),
        "-c:v", "libx264", "-preset", "slow", "-crf", String(WEB_MP4_CRF), "-profile:v", "high", "-pix_fmt", "yuv420p", "-movflags", "+faststart",
        mp4File
    ]);
    await runFfmpeg([
        ...inputs, "-filter_complex", filter, "-map", "[sequence]", "-an", "-r", String(OUTPUT_FRAMES_PER_SECOND),
        "-c:v", "libvpx-vp9", "-crf", String(WEB_WEBM_CRF), "-b:v", "0", "-row-mt", "1", "-deadline", "good", "-cpu-used", "2", "-pix_fmt", "yuv420p",
        webmFile
    ]);
    await runFfmpeg(["-i", stillFiles[0], "-vf", `scale=${size}:${size}:flags=lanczos`, posterPngFile]);
    return {mp4File, webmFile, posterPngFile};
};
