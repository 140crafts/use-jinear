import MediaFileIcon from "@/components/mediaFileIcon/MediaFileIcon";
import useTranslation from "@/locales/useTranslation";
import type {MediaDto} from "@/model/be/jinear-core";
import {humanReadibleFileSize} from "@/util/FileSizeFormatter";
import {fileExtensionOf} from "@/util/mediaPreview";
import {format} from "date-fns";
import React from "react";
import {VIEWER_CONTENT_ATTRIBUTE} from "../viewerContentAttribute";
import styles from "./TaskMediaFileInfo.module.css";

interface TaskMediaFileInfoProps {
    media: MediaDto;
    children: React.ReactNode;
}

const TaskMediaFileInfo: React.FC<TaskMediaFileInfoProps> = ({media, children}) => {
    const {t} = useTranslation();
    const fileType = fileExtensionOf(media.originalName).toUpperCase() || media.contentType || t("taskMediaViewerUnknownFileType");

    return (
        <div className={styles.container} {...{[VIEWER_CONTENT_ATTRIBUTE]: true}}>
            <div className={styles.iconTile}>
                <MediaFileIcon media={media} size="2.5rem"/>
            </div>
            <h2 className={styles.fileName}>{media.originalName}</h2>
            <dl className={styles.details}>
                <dt>{t("taskMediaViewerFileType")}</dt>
                <dd>{fileType}</dd>
                <dt>{t("taskMediaViewerFileSize")}</dt>
                <dd>{humanReadibleFileSize(media.size) || "0 B"}</dd>
                {media.createdDate &&
                    <>
                        <dt>{t("taskMediaViewerFileAddedDate")}</dt>
                        <dd>{format(new Date(media.createdDate), t("dateTimeFormat"))}</dd>
                    </>}
            </dl>
            {children}
        </div>
    );
};

export default TaskMediaFileInfo;
