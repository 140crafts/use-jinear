import type {Page, PageScreenshotOptions} from "playwright";
import {writeImageVariants} from "./imageVariants";

const HIDE_TEXT_CARET_STYLE = "* { caret-color: transparent !important; }";

interface PageCaptureOptions {
    widths?: number[];
    clip?: PageScreenshotOptions["clip"];
}

export const capturePageImageVariants = async (page: Page, imagesFolder: string, imageName: string, {widths, clip}: PageCaptureOptions = {}) => {
    await page.addStyleTag({content: HIDE_TEXT_CARET_STYLE});
    const png = await page.screenshot({type: "png", clip});
    return writeImageVariants(png, imagesFolder, imageName, widths);
};
