import {useRetrieveTaskMediaListQuery} from "@/api/taskMediaApi";
import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import CircularLoading from "@/components/circularLoading/CircularLoading";
import {useHorizontalSwipe} from "@/hooks/useHorizontalSwipe";
import useTranslation from "@/locales/useTranslation";
import {humanReadibleFileSize} from "@/util/FileSizeFormatter";
import {isMediaTooLargeForViewer, previewKindOfMedia, taskMediaDownloadUrlOf} from "@/util/mediaPreview";
import cn from "classnames";
import React, {useCallback, useEffect, useRef, useState} from "react";
import {LuChevronLeft, LuChevronRight, LuDownload, LuX} from "react-icons/lu";
import TaskMediaPreview from "../taskMediaPreview/TaskMediaPreview";
import {VIEWER_CONTENT_ATTRIBUTE} from "../viewerContentAttribute";
import styles from "./TaskMediaViewer.module.scss";

interface TaskMediaViewerProps {
    taskId: string;
    initialMediaId: string;
    close: () => void;
}

const ELEMENTS_THAT_KEEP_VIEWER_OPEN = `button, a, [${VIEWER_CONTENT_ATTRIBUTE}]`;
const STEP_BY_ARROW_KEY: Record<string, number> = {ArrowLeft: -1, ArrowRight: 1};

const TaskMediaViewer: React.FC<TaskMediaViewerProps> = ({taskId, initialMediaId, close}) => {
    const {t} = useTranslation();
    const viewerRef = useRef<HTMLDivElement>(null);
    const [mediaId, setMediaId] = useState(initialMediaId);
    const [hasPreviewFailed, setHasPreviewFailed] = useState(false);
    const {currentData: mediaListResponse} = useRetrieveTaskMediaListQuery({taskId});
    const mediaList = mediaListResponse?.data;
    const mediaIndex = mediaList?.findIndex(media => media.mediaId == mediaId) ?? -1;
    const media = mediaList?.[mediaIndex];
    const previousMediaId = mediaList?.[mediaIndex - 1]?.mediaId;
    const nextMediaId = mediaList?.[mediaIndex + 1]?.mediaId;
    const hasOtherFiles = (mediaList?.length ?? 0) > 1;
    const showsCaption = media != null && !hasPreviewFailed && !isMediaTooLargeForViewer(media) &&
        ["image", "video"].includes(previewKindOfMedia(media) ?? "");
    const isMediaGone = mediaList != null && media == null;

    const showFile = useCallback((mediaIdToShow: string) => {
        setMediaId(mediaIdToShow);
        setHasPreviewFailed(false);
    }, []);

    const goToPrevious = useCallback(() => {
        if (previousMediaId) {
            showFile(previousMediaId);
        }
    }, [previousMediaId, showFile]);

    const goToNext = useCallback(() => {
        if (nextMediaId) {
            showFile(nextMediaId);
        }
    }, [nextMediaId, showFile]);

    const swipeHandlers = useHorizontalSwipe({onSwipeLeft: goToNext, onSwipeRight: goToPrevious});

    useEffect(() => {
        const elementFocusedBeforeOpening = document.activeElement as HTMLElement | null;
        viewerRef.current?.focus();
        return () => elementFocusedBeforeOpening?.focus({preventScroll: true});
    }, []);

    useEffect(() => {
        if (isMediaGone) {
            close();
        }
    }, [isMediaGone, close]);

    useEffect(() => {
        const goToFileOfArrowKey = (event: KeyboardEvent) => {
            const step = STEP_BY_ARROW_KEY[event.key];
            const hasModifier = event.altKey || event.ctrlKey || event.metaKey || event.shiftKey;
            const playerSeeksWithArrows = event.target instanceof HTMLMediaElement;
            if (!step || hasModifier || playerSeeksWithArrows) {
                return;
            }
            event.preventDefault();
            (step < 0 ? goToPrevious : goToNext)();
        };
        document.addEventListener("keydown", goToFileOfArrowKey);
        return () => document.removeEventListener("keydown", goToFileOfArrowKey);
    }, [goToPrevious, goToNext]);

    const closeOnEmptySpaceClick = (event: React.MouseEvent<HTMLElement>) => {
        if (!(event.target as HTMLElement).closest(ELEMENTS_THAT_KEEP_VIEWER_OPEN)) {
            close();
        }
    };

    return (
        <div
            ref={viewerRef}
            role="dialog"
            aria-modal={true}
            aria-label={t("taskMediaViewerTitle")}
            tabIndex={-1}
            className={styles.container}
            onClick={closeOnEmptySpaceClick}
            {...swipeHandlers}
        >
            <div className={styles.toolbar}>
                {media && hasOtherFiles &&
                    <span className={styles.position} aria-live="polite">{`${mediaIndex + 1} / ${mediaList?.length}`}</span>}
                <div className={styles.toolbarActions}>
                    {media &&
                        <Button
                            className={styles.toolbarButton}
                            variant={ButtonVariants.filled}
                            heightVariant={ButtonHeight.short2x}
                            href={taskMediaDownloadUrlOf(media)}
                            target="_blank"
                        >
                            <LuDownload className={"icon"}/>
                            {t("taskDetailMediaDownload")}
                        </Button>}
                    <Button
                        className={styles.toolbarButton}
                        variant={ButtonVariants.filled}
                        heightVariant={ButtonHeight.short2x}
                        onClick={close}
                    >
                        <LuX className={"icon"}/>
                        {t("taskMediaViewerClose")}
                    </Button>
                </div>
            </div>
            <div className={styles.preview}>
                {media ?
                    <TaskMediaPreview
                        key={media.mediaId}
                        media={media}
                        hasFailed={hasPreviewFailed}
                        onFail={() => setHasPreviewFailed(true)}
                    /> : <CircularLoading size={21}/>}
            </div>
            {showsCaption &&
                <div className={styles.caption} {...{[VIEWER_CONTENT_ATTRIBUTE]: true}}>
                    <div className={cn(styles.fileName, "single-line")} title={media.originalName}>{media.originalName}</div>
                    <div className={styles.fileSize}>{humanReadibleFileSize(media.size)}</div>
                </div>}
            {hasOtherFiles &&
                <>
                    <Button
                        className={cn(styles.navigationButton, styles.previousButton)}
                        variant={ButtonVariants.filled}
                        disabled={!previousMediaId}
                        onClick={goToPrevious}
                        title={t("taskMediaViewerPrevious")}
                        aria-label={t("taskMediaViewerPrevious")}
                    >
                        <LuChevronLeft className={"icon"}/>
                    </Button>
                    <Button
                        className={cn(styles.navigationButton, styles.nextButton)}
                        variant={ButtonVariants.filled}
                        disabled={!nextMediaId}
                        onClick={goToNext}
                        title={t("taskMediaViewerNext")}
                        aria-label={t("taskMediaViewerNext")}
                    >
                        <LuChevronRight className={"icon"}/>
                    </Button>
                </>}
        </div>
    );
};

export default TaskMediaViewer;
