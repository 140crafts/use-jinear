import {mkdir, rm} from "node:fs/promises";
import {join} from "node:path";
import {bundle} from "@remotion/bundler";
import {renderMedia, renderStill, selectComposition} from "@remotion/renderer";
import sharp from "sharp";
import {packageFile, runCommand} from "../pipelineEnvironment";
import {runFfmpeg} from "../record/videoEncoding";
import {PRODUCT_HUNT_PUBLIC_FOLDER, PRODUCT_HUNT_THUMBNAILS_FOLDER} from "./productHuntFolders";
import {THUMBNAIL_FRAME_COUNTS, THUMBNAIL_SIZE, type ThumbnailProps, type ThumbnailVariant} from "./video/Thumbnail";

const THUMBNAIL_RENDER_SCALE = 4;
const GIF_FRAMES_PER_SECOND = 25;

const GRADIENT_VARIANTS: ThumbnailVariant[] = ["studio-glow"];

const gifFilterOf = (size: number, variant: ThumbnailVariant) => GRADIENT_VARIANTS.includes(variant)
    ? `fps=20,scale=${size}:${size}:flags=lanczos,split[frames][paletteFrames];[paletteFrames]palettegen=max_colors=96:stats_mode=full[palette];[frames][palette]paletteuse=dither=bayer:bayer_scale=4`
    : `fps=${GIF_FRAMES_PER_SECOND},scale=${size}:${size}:flags=lanczos,split[frames][paletteFrames];[paletteFrames]palettegen=max_colors=128:stats_mode=full[palette];[frames][palette]paletteuse=dither=sierra2_4a`;

const optionValuesOf = (commandArguments: string[], optionName: string) => {
    const optionIndex = commandArguments.indexOf(optionName);
    const optionValue = optionIndex >= 0 ? commandArguments[optionIndex + 1] ?? "" : "";
    return optionValue.split(",").map((value) => value.trim()).filter((value) => value.length > 0);
};

runCommand(async () => {
    const serveUrl = await bundle({entryPoint: packageFile("src/productHunt/video/index.ts"), publicDir: PRODUCT_HUNT_PUBLIC_FOLDER});
    await mkdir(PRODUCT_HUNT_THUMBNAILS_FOLDER, {recursive: true});
    const onlyVariants = optionValuesOf(process.argv.slice(2), "--only");
    const variants = (Object.keys(THUMBNAIL_FRAME_COUNTS) as ThumbnailVariant[]).filter((variant) => onlyVariants.length === 0 || onlyVariants.includes(variant));
    for (const variant of variants) {
        const inputProps: ThumbnailProps = {variant};
        const composition = await selectComposition({serveUrl, id: "Thumbnail", inputProps});
        if (composition.durationInFrames === 1) {
            const largeFile = join(PRODUCT_HUNT_THUMBNAILS_FOLDER, `${variant}-large.png`);
            await renderStill({composition, serveUrl, output: largeFile, inputProps, scale: THUMBNAIL_RENDER_SCALE});
            await sharp(largeFile).resize({width: THUMBNAIL_SIZE}).png().toFile(join(PRODUCT_HUNT_THUMBNAILS_FOLDER, `${variant}.png`));
            await rm(largeFile);
            console.log(`Wrote ${variant}.png.`);
            continue;
        }
        const videoFile = join(PRODUCT_HUNT_THUMBNAILS_FOLDER, `${variant}.mp4`);
        await renderMedia({composition, serveUrl, codec: "h264", crf: 12, outputLocation: videoFile, inputProps, scale: 2});
        await runFfmpeg(["-i", videoFile, "-filter_complex", gifFilterOf(THUMBNAIL_SIZE, variant), "-loop", "0", join(PRODUCT_HUNT_THUMBNAILS_FOLDER, `${variant}.gif`)]);
        await rm(videoFile);
        console.log(`Wrote ${variant}.gif.`);
    }
});
