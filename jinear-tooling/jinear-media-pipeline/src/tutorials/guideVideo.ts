import {copyFile, mkdir, rm} from "node:fs/promises";
import {join} from "node:path";
import {bundle} from "@remotion/bundler";
import {renderMedia, renderStill, selectComposition} from "@remotion/renderer";
import sharp from "sharp";
import {packageFile} from "../pipelineEnvironment";
import {recordingFolderOf} from "../record/recordScene";
import {JINEAR_ICON_FILE_NAME} from "../video/TutorialVideo";
import type {GuidePosterProps} from "../video/tutorialTimeline";

export const GUIDE_VIDEOS_FOLDER = packageFile("out/tutorials");
const VIDEO_PUBLIC_FOLDER = packageFile("out/video-public");
const JINEAR_ICON_FILE = packageFile("../../jinear-site/public/images/icon/icon-512x512.png");
const GUIDE_VIDEO_CRF = 18;
const POSTER_WEBP_QUALITY = 86;

export interface GuideVideo {
    name: string;
    title: string;
    subtitle: string;
}

export const recordingFileNameOf = (sceneName: string) => `${sceneName}.mp4`;

const copyRecordingToVideoPublicFolder = (sceneName: string) =>
    copyFile(join(recordingFolderOf(sceneName), "master.mp4"), join(VIDEO_PUBLIC_FOLDER, recordingFileNameOf(sceneName)));

export const bundleVideosWithRecordings = async (sceneNames: string[]) => {
    await mkdir(VIDEO_PUBLIC_FOLDER, {recursive: true});
    await mkdir(GUIDE_VIDEOS_FOLDER, {recursive: true});
    await copyFile(JINEAR_ICON_FILE, join(VIDEO_PUBLIC_FOLDER, JINEAR_ICON_FILE_NAME));
    await Promise.all(sceneNames.map(copyRecordingToVideoPublicFolder));
    return bundle({entryPoint: packageFile("src/video/index.ts"), publicDir: VIDEO_PUBLIC_FOLDER});
};

const renderPoster = async (serveUrl: string, {name, title, subtitle}: GuideVideo) => {
    const inputProps: GuidePosterProps = {title, subtitle};
    const composition = await selectComposition({serveUrl, id: "GuidePoster", inputProps});
    const posterPngFile = join(GUIDE_VIDEOS_FOLDER, `${name}-poster.png`);
    await renderStill({composition, serveUrl, output: posterPngFile, inputProps});
    await sharp(posterPngFile).webp({quality: POSTER_WEBP_QUALITY}).toFile(join(GUIDE_VIDEOS_FOLDER, `${name}-poster.webp`));
    await rm(posterPngFile);
};

export const renderGuideVideo = async (serveUrl: string, compositionId: string, guideVideo: GuideVideo, inputProps: Record<string, unknown>) => {
    console.log(`Rendering ${guideVideo.name}.`);
    const composition = await selectComposition({serveUrl, id: compositionId, inputProps});
    const outputLocation = join(GUIDE_VIDEOS_FOLDER, `${guideVideo.name}.mp4`);
    await renderMedia({composition, serveUrl, codec: "h264", crf: GUIDE_VIDEO_CRF, outputLocation, inputProps, imageFormat: "jpeg", jpegQuality: 92});
    await renderPoster(serveUrl, guideVideo);
    console.log(`  Wrote ${guideVideo.name}.mp4 and ${guideVideo.name}-poster.webp in ${GUIDE_VIDEOS_FOLDER}.`);
};
