import {mkdir} from "node:fs/promises";
import {join} from "node:path";
import {bundle} from "@remotion/bundler";
import {renderStill, selectComposition} from "@remotion/renderer";
import sharp from "sharp";
import {packageFile, runCommand} from "../pipelineEnvironment";
import {PRODUCT_HUNT_GALLERY_FOLDER, PRODUCT_HUNT_PUBLIC_FOLDER} from "./productHuntFolders";
import type {GallerySlideProps} from "./video/GallerySlide";
import type {LookName} from "./video/looks";
import {SLIDES} from "./video/slides";

const GALLERY_RENDER_SCALE = 2;
const ALL_LOOK_NAMES: LookName[] = ["paper", "studio", "cream", "ember", "night"];

const optionValuesOf = (commandArguments: string[], optionName: string) => {
    const optionIndex = commandArguments.indexOf(optionName);
    const optionValue = optionIndex >= 0 ? commandArguments[optionIndex + 1] ?? "" : "";
    return optionValue.split(",").map((value) => value.trim()).filter((value) => value.length > 0);
};

export const bundleProductHuntVideo = () =>
    bundle({entryPoint: packageFile("src/productHunt/video/index.ts"), publicDir: PRODUCT_HUNT_PUBLIC_FOLDER});

runCommand(async () => {
    const commandArguments = process.argv.slice(2);
    const lookNames = optionValuesOf(commandArguments, "--look") as LookName[];
    const slideIds = optionValuesOf(commandArguments, "--slide");
    const selectedLookNames = lookNames.length > 0 ? lookNames : ALL_LOOK_NAMES;
    const selectedSlides = slideIds.length > 0 ? SLIDES.filter((slide) => slideIds.some((slideId) => slide.id.includes(slideId))) : SLIDES;
    const serveUrl = await bundleProductHuntVideo();
    for (const lookName of selectedLookNames) {
        const lookFolder = join(PRODUCT_HUNT_GALLERY_FOLDER, lookName);
        await mkdir(lookFolder, {recursive: true});
        for (const slide of selectedSlides) {
            const inputProps: GallerySlideProps = {lookName, slideId: slide.id};
            const composition = await selectComposition({serveUrl, id: "GallerySlide", inputProps});
            const largeFile = join(lookFolder, `${slide.id}-2540x1520.png`);
            await renderStill({composition, serveUrl, output: largeFile, inputProps, scale: GALLERY_RENDER_SCALE, imageFormat: "png"});
            const galleryFile = join(lookFolder, `${slide.id}.png`);
            await sharp(largeFile).resize({width: 1270, height: 760}).png({compressionLevel: 9}).toFile(galleryFile);
            console.log(`Wrote ${galleryFile}.`);
        }
    }
});
