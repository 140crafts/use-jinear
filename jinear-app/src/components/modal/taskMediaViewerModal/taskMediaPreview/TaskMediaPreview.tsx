import CircularLoading from "@/components/circularLoading/CircularLoading";
import type {MediaDto} from "@/model/be/jinear-core";
import {isMediaTooLargeForViewer, previewKindOfMedia, taskMediaDownloadUrlOf} from "@/util/mediaPreview";
import cn from "classnames";
import React, {useState} from "react";
import TaskMediaFileInfo from "../taskMediaFileInfo/TaskMediaFileInfo";
import styles from "./TaskMediaPreview.module.css";

interface TaskMediaPreviewProps {
    media: MediaDto;
}

const TaskMediaPreview: React.FC<TaskMediaPreviewProps> = ({media}) => {
    const [isLoading, setIsLoading] = useState(true);
    const [hasFailed, setHasFailed] = useState(false);
    const previewKind = previewKindOfMedia(media);
    const url = taskMediaDownloadUrlOf(media);

    const markAsLoaded = () => setIsLoading(false);
    const markAsFailed = () => setHasFailed(true);

    if (previewKind == null || (previewKind == "pdf" && !navigator.pdfViewerEnabled)) {
        return <TaskMediaFileInfo media={media} reason="taskMediaViewerNoPreview"/>;
    }
    if (isMediaTooLargeForViewer(media)) {
        return <TaskMediaFileInfo media={media} reason="taskMediaViewerTooLarge"/>;
    }
    if (hasFailed) {
        return <TaskMediaFileInfo media={media} reason="taskMediaViewerFailed"/>;
    }

    return (
        <div className={styles.container}>
            {isLoading && <CircularLoading containerClassName={styles.loading} size={21}/>}
            {previewKind == "image" &&
                <img
                    className={cn(styles.image, isLoading && styles.hidden)}
                    src={url}
                    alt={media.originalName}
                    onLoad={markAsLoaded}
                    onError={markAsFailed}
                />}
            {previewKind == "video" &&
                <video
                    className={cn(styles.video, isLoading && styles.hidden)}
                    src={url}
                    controls={true}
                    playsInline={true}
                    preload="metadata"
                    onLoadedMetadata={markAsLoaded}
                    onError={markAsFailed}
                />}
            {previewKind == "audio" &&
                <audio
                    className={cn(styles.audio, isLoading && styles.hidden)}
                    src={url}
                    controls={true}
                    preload="metadata"
                    onLoadedMetadata={markAsLoaded}
                    onError={markAsFailed}
                />}
            {previewKind == "pdf" &&
                <iframe
                    className={styles.pdf}
                    src={url}
                    title={media.originalName}
                    onLoad={markAsLoaded}
                />}
        </div>
    );
};

export default TaskMediaPreview;
