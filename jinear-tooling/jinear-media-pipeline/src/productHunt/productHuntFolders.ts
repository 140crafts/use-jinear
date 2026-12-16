import {join} from "node:path";
import {packageFile} from "../pipelineEnvironment";

export const PRODUCT_HUNT_FOLDER = packageFile("out/product-hunt");
export const PRODUCT_HUNT_PUBLIC_FOLDER = join(PRODUCT_HUNT_FOLDER, "public");
export const PRODUCT_HUNT_GALLERY_FOLDER = join(PRODUCT_HUNT_FOLDER, "gallery");
export const PRODUCT_HUNT_THUMBNAILS_FOLDER = join(PRODUCT_HUNT_FOLDER, "thumbnails");
export const PRODUCT_HUNT_VIDEOS_FOLDER = join(PRODUCT_HUNT_FOLDER, "videos");

export const screensFolderOf = (appearanceName: string) => join(PRODUCT_HUNT_PUBLIC_FOLDER, "screens", appearanceName);
export const recordingsFolderOf = (appearanceName: string) => join(PRODUCT_HUNT_PUBLIC_FOLDER, "recordings", appearanceName);
export const themeStillsFolder = join(PRODUCT_HUNT_PUBLIC_FOLDER, "themes");
export const phoneScreensFolderOf = (appearanceName: string) => join(PRODUCT_HUNT_PUBLIC_FOLDER, "phone", appearanceName);
