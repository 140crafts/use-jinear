import type {MediaDto} from "@/model/be/jinear-core";
import {fileExtensionOf, type MediaPreviewKind, previewKindOfMedia} from "@/util/mediaPreview";
import React from "react";
import type {IconType} from "react-icons";
import {
    LuFile,
    LuFileArchive,
    LuFileChartColumn,
    LuFileChartPie,
    LuFileCode,
    LuFileImage,
    LuFileMusic,
    LuFileText,
    LuFileVideo2
} from "react-icons/lu";

interface MediaFileIconProps {
    media: MediaDto;
    size?: number | string;
    className?: string;
}

const ICON_BY_PREVIEW_KIND: Record<MediaPreviewKind, IconType> = {
    image: LuFileImage,
    video: LuFileVideo2,
    audio: LuFileMusic,
    pdf: LuFileText
};

const EXTENSIONS_BY_ICON: [IconType, string[]][] = [
    [LuFileText, ["pdf", "doc", "docx", "odt", "pages", "rtf", "txt", "md", "log"]],
    [LuFileChartColumn, ["xls", "xlsx", "ods", "numbers", "csv", "tsv"]],
    [LuFileChartPie, ["ppt", "pptx", "odp", "key"]],
    [LuFileArchive, ["zip", "rar", "7z", "gz", "tar", "dmg", "iso"]],
    [LuFileCode, ["json", "xml", "yml", "yaml", "html", "css", "js", "ts", "tsx", "jsx", "java", "py", "sh", "sql"]]
];

const iconOfMedia = (media: MediaDto) => {
    const previewKind = previewKindOfMedia(media);
    if (previewKind) {
        return ICON_BY_PREVIEW_KIND[previewKind];
    }
    const extension = fileExtensionOf(media.originalName);
    return EXTENSIONS_BY_ICON.find(([, extensions]) => extensions.includes(extension))?.[0] ?? LuFile;
};

const MediaFileIcon: React.FC<MediaFileIconProps> = ({media, size, className}) =>
    React.createElement(iconOfMedia(media), {size, className});

export default MediaFileIcon;
