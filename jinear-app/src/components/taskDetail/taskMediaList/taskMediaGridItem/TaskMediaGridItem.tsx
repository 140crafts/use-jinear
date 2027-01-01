import Button from "@/components/button";
import DropdownMenu from "@/components/dropdownMenu/DropdownMenu";
import DropdownMenuItem from "@/components/dropdownMenu/DropdownMenuItem";
import MediaFileIcon from "@/components/mediaFileIcon/MediaFileIcon";
import {useHasEnteredViewport} from "@/hooks/useHasEnteredViewport";
import useTranslation from "@/locales/useTranslation";
import type {MediaDto} from "@/model/be/jinear-core";
import {isMediaTooLargeForGrid, previewKindOfMedia, taskMediaDownloadUrlOf, taskMediaOpenUrlOf} from "@/util/mediaPreview";
import cn from "classnames";
import React, {useRef, useState} from "react";
import {LuDownload, LuEllipsis, LuLock, LuLockOpen, LuPlay, LuShare, LuTrash} from "react-icons/lu";
import {useTaskMediaActions} from "../useTaskMediaActions";
import styles from "./TaskMediaGridItem.module.css";

interface TaskMediaGridItemProps {
    media: MediaDto;
}

const FIRST_VISIBLE_FRAME = "#t=0.1";

const TaskMediaGridItem: React.FC<TaskMediaGridItemProps> = ({media}) => {
    const {t} = useTranslation();
    const previewRef = useRef<HTMLDivElement>(null);
    const hasEnteredViewport = useHasEnteredViewport(previewRef);
    const [hasPreviewFailed, setHasPreviewFailed] = useState(false);
    const [isVideoFrameReady, setIsVideoFrameReady] = useState(false);
    const {
        isDeleteLoading,
        isUpdateVisibilityLoading,
        openInViewer,
        popAreYouSureModalForDelete,
        toggleVisibility,
        shareFileUrl
    } = useTaskMediaActions(media);

    const isBusy = isDeleteLoading || isUpdateVisibilityLoading;
    const isPublic = media.visibility == "PUBLIC";
    const url = taskMediaOpenUrlOf(media);
    const previewKind = hasPreviewFailed || isMediaTooLargeForGrid(media) ? undefined : previewKindOfMedia(media);
    const showsImage = previewKind == "image" && hasEnteredViewport;
    const showsVideo = previewKind == "video" && hasEnteredViewport;
    const showsFileIcon = previewKind != "image" && !(showsVideo && isVideoFrameReady);

    return (
        <div className={cn(styles.container, isDeleteLoading && styles.deleting)}>
            <Button
                className={styles.fileButton}
                href={url}
                target="_blank"
                title={media.originalName}
                onClick={openInViewer}
            >
                <div ref={previewRef} className={styles.preview}>
                    {showsImage &&
                        <img
                            className={styles.thumbnail}
                            src={url}
                            alt=""
                            decoding="async"
                            draggable={false}
                            onError={() => setHasPreviewFailed(true)}
                        />}
                    {showsVideo &&
                        <video
                            className={cn(styles.thumbnail, !isVideoFrameReady && styles.hidden)}
                            src={url + FIRST_VISIBLE_FRAME}
                            muted={true}
                            playsInline={true}
                            preload="metadata"
                            tabIndex={-1}
                            onLoadedData={() => setIsVideoFrameReady(true)}
                            onError={() => setHasPreviewFailed(true)}
                        />}
                    {showsVideo && isVideoFrameReady && <div className={styles.playIcon}><LuPlay size="0.65rem"/></div>}
                    {showsFileIcon && <MediaFileIcon media={media} size="1.75rem" className={styles.fileIcon}/>}
                </div>
                <span className={cn(styles.fileName, "line-clamp-2")}>{media.originalName}</span>
            </Button>
            <div className={styles.menu}>
                <DropdownMenu
                    label={t("taskDetailMediaActions")}
                    trigger={<LuEllipsis/>}
                    triggerClassName={styles.menuButton}
                    align="right"
                >
                    <DropdownMenuItem
                        icon={<LuDownload/>}
                        label={t("taskDetailMediaDownload")}
                        onSelect={() => window.location.assign(taskMediaDownloadUrlOf(media))}
                    />
                    <DropdownMenuItem
                        icon={<LuShare/>}
                        label={t("taskDetailMediaShare")}
                        title={isPublic ? undefined : t("taskDetailMediaCannotSharePublicly")}
                        disabled={!isPublic || isBusy}
                        onSelect={shareFileUrl}
                    />
                    <DropdownMenuItem
                        icon={isPublic ? <LuLock/> : <LuLockOpen/>}
                        label={t(`taskDetailMediaToggleVisibility_${media.visibility}`)}
                        disabled={isBusy}
                        onSelect={toggleVisibility}
                    />
                    <DropdownMenuItem
                        icon={<LuTrash/>}
                        label={t("taskDetailMediaDeleteMedia")}
                        disabled={isBusy}
                        onSelect={popAreYouSureModalForDelete}
                    />
                </DropdownMenu>
            </div>
        </div>
    );
};

export default TaskMediaGridItem;
