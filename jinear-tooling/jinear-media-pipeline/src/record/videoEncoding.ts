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
