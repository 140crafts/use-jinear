import type {Page} from "playwright";
import {writeImageVariants} from "./imageVariants";

const HIDE_TEXT_CARET_STYLE = "* { caret-color: transparent !important; }";

export const capturePageImageVariants = async (page: Page, imagesFolder: string, imageName: string) => {
    await page.addStyleTag({content: HIDE_TEXT_CARET_STYLE});
    const png = await page.screenshot({type: "png"});
    return writeImageVariants(png, imagesFolder, imageName);
};
