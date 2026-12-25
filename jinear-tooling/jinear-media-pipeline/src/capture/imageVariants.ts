import {mkdir, writeFile} from "node:fs/promises";
import {join} from "node:path";
import sharp from "sharp";

export const IMAGE_VARIANT_WIDTHS = [960, 1440, 2880];
export const PHONE_IMAGE_VARIANT_WIDTHS = [480, 780];

const AVIF_QUALITY = 60;
const WEBP_QUALITY = 86;

const variantsOfWidth = async (sourcePng: Buffer, folder: string, name: string, width: number) => {
    const resized = sharp(sourcePng).resize({width});
    const avif = await resized.clone().avif({quality: AVIF_QUALITY, effort: 6}).toBuffer();
    const webp = await resized.clone().webp({quality: WEBP_QUALITY, effort: 6}).toBuffer();
    const avifFileName = `${name}-${width}.avif`;
    const webpFileName = `${name}-${width}.webp`;
    await writeFile(join(folder, avifFileName), avif);
    await writeFile(join(folder, webpFileName), webp);
    return [avifFileName, webpFileName];
};

export const writeImageVariants = async (sourcePng: Buffer, folder: string, name: string, widths = IMAGE_VARIANT_WIDTHS) => {
    await mkdir(folder, {recursive: true});
    const sourceFileName = `${name}.png`;
    await writeFile(join(folder, sourceFileName), sourcePng);
    const variantFileNames = await Promise.all(widths.map((width) => variantsOfWidth(sourcePng, folder, name, width)));
    return [sourceFileName, ...variantFileNames.flat()];
};
