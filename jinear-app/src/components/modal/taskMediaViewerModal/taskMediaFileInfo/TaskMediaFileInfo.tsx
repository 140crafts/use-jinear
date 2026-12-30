import Button, {ButtonVariants} from "@/components/button";
import MediaFileIcon from "@/components/mediaFileIcon/MediaFileIcon";
import useTranslation, {type StringKeys} from "@/locales/useTranslation";
import type {MediaDto} from "@/model/be/jinear-core";
import {humanReadibleFileSize} from "@/util/FileSizeFormatter";
import {fileExtensionOf, taskMediaDownloadUrlOf} from "@/util/mediaPreview";
import React from "react";
import {LuDownload} from "react-icons/lu";
import styles from "./TaskMediaFileInfo.module.css";

interface TaskMediaFileInfoProps {
    media: MediaDto;
    reason: StringKeys;
}

const TaskMediaFileInfo: React.FC<TaskMediaFileInfoProps> = ({media, reason}) => {
    const {t} = useTranslation();
    const fileType = fileExtensionOf(media.originalName).toUpperCase() || media.contentType || t("taskMediaViewerUnknownFileType");

    return (
        <div className={styles.container}>
            <MediaFileIcon media={media} size="4rem" className={styles.icon}/>
            <h2 className={styles.fileName}>{media.originalName}</h2>
            <dl className={styles.details}>
                <dt>{t("taskMediaViewerFileType")}</dt>
                <dd>{fileType}</dd>
                <dt>{t("taskMediaViewerFileSize")}</dt>
                <dd>{humanReadibleFileSize(media.size) || "0 B"}</dd>
            </dl>
            <div className={styles.reason}>{t(reason)}</div>
            <Button
                className={styles.downloadButton}
                variant={ButtonVariants.contrast}
                href={taskMediaDownloadUrlOf(media)}
                target="_blank"
            >
                <LuDownload/>
                {t("taskDetailMediaDownload")}
            </Button>
        </div>
    );
};

export default TaskMediaFileInfo;
