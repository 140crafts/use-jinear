import CircularLoading from "@/components/circularLoading/CircularLoading";
import useTranslation, {type StringKeys} from "@/locales/useTranslation";
import type {MediaDto} from "@/model/be/jinear-core";
import {isMediaTooLargeForViewer, previewKindOfMedia, taskMediaDownloadUrlOf} from "@/util/mediaPreview";
import cn from "classnames";
import React, {useState} from "react";
import TaskMediaFileInfo from "../taskMediaFileInfo/TaskMediaFileInfo";
import {VIEWER_CONTENT_ATTRIBUTE} from "../viewerContentAttribute";
import styles from "./TaskMediaPreview.module.css";

interface TaskMediaPreviewProps {
    media: MediaDto;
    hasFailed: boolean;
    onFail: () => void;
}

const TaskMediaPreview: React.FC<TaskMediaPreviewProps> = ({media, hasFailed, onFail}) => {
    const {t} = useTranslation();
    const [isLoading, setIsLoading] = useState(true);
    const previewKind = previewKindOfMedia(media);
    const url = taskMediaDownloadUrlOf(media);

    const markAsLoaded = () => setIsLoading(false);

    const reasonForNoPreview: StringKeys | undefined =
        previewKind == null ? "taskMediaViewerNoPreview"
            : isMediaTooLargeForViewer(media) ? "taskMediaViewerTooLarge"
                : hasFailed ? "taskMediaViewerFailed"
                    : undefined;

    if (reasonForNoPreview) {
        return (
            <TaskMediaFileInfo media={media}>
                <div className={styles.reasonForNoPreview}>{t(reasonForNoPreview)}</div>
            </TaskMediaFileInfo>
        );
    }

    if (previewKind == "audio") {
        return (
            <TaskMediaFileInfo media={media}>
                <audio className={styles.audio} src={url} controls={true} preload="metadata" onError={onFail}/>
            </TaskMediaFileInfo>
        );
    }

    return (
        <div className={styles.container}>
            {isLoading && <CircularLoading containerClassName={styles.loading} size={21}/>}
            {previewKind == "image" &&
                <img
                    className={cn(styles.image, isLoading && styles.hidden)}
                    {...{[VIEWER_CONTENT_ATTRIBUTE]: true}}
                    src={url}
                    alt={media.originalName}
                    onLoad={markAsLoaded}
                    onError={onFail}
                />}
            {previewKind == "video" &&
                <video
                    className={cn(styles.video, isLoading && styles.hidden)}
                    {...{[VIEWER_CONTENT_ATTRIBUTE]: true}}
                    src={url}
                    controls={true}
                    playsInline={true}
                    preload="metadata"
                    onLoadedMetadata={markAsLoaded}
                    onError={onFail}
                />}
        </div>
    );
};

export default TaskMediaPreview;
