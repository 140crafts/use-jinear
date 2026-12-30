import type {MediaDto} from "@/model/be/jinear-core";
import {API_ROOT} from "@/util/constants";

export type MediaPreviewKind = "image" | "video" | "audio" | "pdf";

const MEGABYTE = 1024 * 1024;
const MAX_IMAGE_SIZE_IN_GRID = 5 * MEGABYTE;
const MAX_IMAGE_AND_PDF_SIZE_IN_VIEWER = 50 * MEGABYTE;
const PDF_CONTENT_TYPE = "application/pdf";
const CONTENT_TYPES_THAT_TELL_NOTHING = ["", "application/octet-stream", "binary/octet-stream"];

const PREVIEW_KIND_BY_EXTENSION: Record<string, MediaPreviewKind> = {
    png: "image",
    jpg: "image",
    jpeg: "image",
    gif: "image",
    webp: "image",
    avif: "image",
    svg: "image",
    bmp: "image",
    ico: "image",
    heic: "image",
    mp4: "video",
    m4v: "video",
    webm: "video",
    mov: "video",
    ogv: "video",
    mp3: "audio",
    m4a: "audio",
    aac: "audio",
    wav: "audio",
    ogg: "audio",
    opus: "audio",
    flac: "audio"
};

export const fileExtensionOf = (fileName?: string) => {
    const indexOfLastDot = fileName?.lastIndexOf(".") ?? -1;
    return indexOfLastDot > 0 ? fileName!.slice(indexOfLastDot + 1).toLowerCase() : "";
};

export const previewKindOfMedia = (media: MediaDto): MediaPreviewKind | undefined => {
    const contentType = media.contentType?.split(";")[0].trim().toLowerCase() ?? "";
    if (CONTENT_TYPES_THAT_TELL_NOTHING.includes(contentType)) {
        return PREVIEW_KIND_BY_EXTENSION[fileExtensionOf(media.originalName)];
    }
    if (contentType == PDF_CONTENT_TYPE) {
        return "pdf";
    }
    return (["image", "video", "audio"] as const).find(kind => contentType.startsWith(`${kind}/`));
};

export const isMediaTooLargeForViewer = (media: MediaDto) => {
    const previewKind = previewKindOfMedia(media);
    return (previewKind == "image" || previewKind == "pdf") && media.size > MAX_IMAGE_AND_PDF_SIZE_IN_VIEWER;
};

export const isMediaTooLargeForGrid = (media: MediaDto) =>
    previewKindOfMedia(media) == "image" && media.size > MAX_IMAGE_SIZE_IN_GRID;

export const taskMediaDownloadUrlOf = (media: MediaDto) =>
    `${API_ROOT}v1/task/media/${media.relatedObjectId}/download/${media.mediaId}`;
