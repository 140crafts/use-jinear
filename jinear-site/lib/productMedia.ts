import { PRODUCT_MEDIA_URL } from "@/utils/constants";

export const PRODUCT_MEDIA_DISPLAY_WIDTH = 1440;
export const PRODUCT_MEDIA_DISPLAY_HEIGHT = 900;
export const PRODUCT_PHONE_MEDIA_DISPLAY_WIDTH = 390;
export const PRODUCT_PHONE_MEDIA_DISPLAY_HEIGHT = 705;
export const PRODUCT_PHONE_MEDIA_QUERY = "(max-width: 560px)";
export const PRODUCT_SQUARE_CLIP_SIZE = 960;

export type ProductImageFormat = "avif" | "webp";

const PRODUCT_IMAGE_WIDTHS = [960, 1440, 2880];
export const PRODUCT_PHONE_IMAGE_WIDTHS = [480, 780];
const PRODUCT_IMAGE_FALLBACK_WIDTH = 1440;
const PRODUCT_PHONE_IMAGE_FALLBACK_WIDTH = 780;
const PRODUCT_VIDEO_POSTER_WIDTH = 1440;

const imageVariantUrlOf = (folder: "images" | "videos", imageBaseName: string, width: number, format: ProductImageFormat) =>
  `${PRODUCT_MEDIA_URL}/${folder}/${imageBaseName}-${width}.${format}`;

export const productImageSourceSetOf = (imageName: string, format: ProductImageFormat, widths = PRODUCT_IMAGE_WIDTHS) =>
  widths.map((width) => `${imageVariantUrlOf("images", imageName, width, format)} ${width}w`).join(", ");

export const productImageFallbackUrlOf = (imageName: string) =>
  imageVariantUrlOf("images", imageName, PRODUCT_IMAGE_FALLBACK_WIDTH, "webp");

export const productPhoneImageFallbackUrlOf = (imageName: string) =>
  imageVariantUrlOf("images", imageName, PRODUCT_PHONE_IMAGE_FALLBACK_WIDTH, "webp");

export const productVideoUrlOf = (clipName: string, extension: "mp4" | "webm") => `${PRODUCT_MEDIA_URL}/videos/${clipName}.${extension}`;

export const productVideoPosterUrlOf = (clipName: string, width = PRODUCT_VIDEO_POSTER_WIDTH) =>
  imageVariantUrlOf("videos", `${clipName}-poster`, width, "webp");
