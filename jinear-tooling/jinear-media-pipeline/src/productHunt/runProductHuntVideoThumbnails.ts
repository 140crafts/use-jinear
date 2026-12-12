import {mkdir, rm} from "node:fs/promises";
import {join} from "node:path";
import {bundle} from "@remotion/bundler";
import {renderStill, selectComposition} from "@remotion/renderer";
import sharp from "sharp";
import {packageFile, runCommand} from "../pipelineEnvironment";
import {PRODUCT_HUNT_PUBLIC_FOLDER, PRODUCT_HUNT_VIDEOS_FOLDER} from "./productHuntFolders";
import {VIDEO_THUMBNAIL_WIDTH, type VideoThumbnailProps, type VideoThumbnailVariant} from "./video/VideoThumbnail";

const VIDEO_THUMBNAIL_VARIANTS: VideoThumbnailVariant[] = ["studio-own", "studio-headline"];
const VIDEO_THUMBNAIL_FOLDER = join(PRODUCT_HUNT_VIDEOS_FOLDER, "youtube-thumbnails");
const VIDEO_THUMBNAIL_RENDER_SCALE = 2;
const SMALL_PREVIEW_WIDTH = 168;

runCommand(async () => {
    const serveUrl = await bundle({entryPoint: packageFile("src/productHunt/video/index.ts"), publicDir: PRODUCT_HUNT_PUBLIC_FOLDER});
    await mkdir(VIDEO_THUMBNAIL_FOLDER, {recursive: true});
    for (const variant of VIDEO_THUMBNAIL_VARIANTS) {
        const inputProps: VideoThumbnailProps = {variant};
        const composition = await selectComposition({serveUrl, id: "VideoThumbnail", inputProps});
        const largeFile = join(VIDEO_THUMBNAIL_FOLDER, `${variant}-large.png`);
        await renderStill({composition, serveUrl, output: largeFile, inputProps, scale: VIDEO_THUMBNAIL_RENDER_SCALE});
        const thumbnailFile = join(VIDEO_THUMBNAIL_FOLDER, `${variant}.png`);
        await sharp(largeFile).resize({width: VIDEO_THUMBNAIL_WIDTH}).png({compressionLevel: 9}).toFile(thumbnailFile);
        await sharp(largeFile).resize({width: SMALL_PREVIEW_WIDTH}).png().toFile(join(VIDEO_THUMBNAIL_FOLDER, `${variant}-small-preview.png`));
        await rm(largeFile);
        console.log(`Wrote ${thumbnailFile}.`);
    }
});
