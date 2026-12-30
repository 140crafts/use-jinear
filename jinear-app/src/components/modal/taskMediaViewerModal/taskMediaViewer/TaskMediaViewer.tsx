import {useRetrieveTaskMediaListQuery} from "@/api/taskMediaApi";
import Button, {ButtonVariants} from "@/components/button";
import CircularLoading from "@/components/circularLoading/CircularLoading";
import MediaFileIcon from "@/components/mediaFileIcon/MediaFileIcon";
import {useHorizontalSwipe} from "@/hooks/useHorizontalSwipe";
import useTranslation from "@/locales/useTranslation";
import {taskMediaDownloadUrlOf} from "@/util/mediaPreview";
import cn from "classnames";
import React, {useCallback, useEffect, useRef, useState} from "react";
import {LuChevronLeft, LuChevronRight, LuDownload, LuX} from "react-icons/lu";
import TaskMediaPreview from "../taskMediaPreview/TaskMediaPreview";
import styles from "./TaskMediaViewer.module.scss";

interface TaskMediaViewerProps {
    taskId: string;
    initialMediaId: string;
    close: () => void;
}

const STEP_BY_ARROW_KEY: Record<string, number> = {ArrowLeft: -1, ArrowRight: 1};

const TaskMediaViewer: React.FC<TaskMediaViewerProps> = ({taskId, initialMediaId, close}) => {
    const {t} = useTranslation();
    const viewerRef = useRef<HTMLDivElement>(null);
    const [mediaId, setMediaId] = useState(initialMediaId);
    const {currentData: mediaListResponse} = useRetrieveTaskMediaListQuery({taskId});
    const mediaList = mediaListResponse?.data;
    const mediaIndex = mediaList?.findIndex(media => media.mediaId == mediaId) ?? -1;
    const media = mediaList?.[mediaIndex];
    const previousMediaId = mediaList?.[mediaIndex - 1]?.mediaId;
    const nextMediaId = mediaList?.[mediaIndex + 1]?.mediaId;
    const hasOtherFiles = (mediaList?.length ?? 0) > 1;
    const isMediaGone = mediaList != null && media == null;

    const goToPrevious = useCallback(() => {
        if (previousMediaId) {
            setMediaId(previousMediaId);
        }
    }, [previousMediaId]);

    const goToNext = useCallback(() => {
        if (nextMediaId) {
            setMediaId(nextMediaId);
        }
    }, [nextMediaId]);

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

    return (
        <div
            ref={viewerRef}
            role="dialog"
            aria-modal={true}
            aria-label={t("taskMediaViewerTitle")}
            tabIndex={-1}
            className={styles.container}
        >
            <div className={styles.titleBar}>
                {media && <MediaFileIcon media={media} size={18} className={styles.fileIcon}/>}
                <h3 className={cn(styles.fileName, "single-line")} title={media?.originalName}>{media?.originalName}</h3>
                {media && hasOtherFiles &&
                    <span className={styles.position} aria-live="polite">{`${mediaIndex + 1} / ${mediaList?.length}`}</span>}
                {media &&
                    <Button
                        className={styles.titleBarButton}
                        href={taskMediaDownloadUrlOf(media)}
                        target="_blank"
                        title={t("taskDetailMediaDownload")}
                        aria-label={t("taskDetailMediaDownload")}
                    >
                        <LuDownload size={18}/>
                    </Button>}
                <Button
                    className={styles.titleBarButton}
                    onClick={close}
                    title={t("taskMediaViewerClose")}
                    aria-label={t("taskMediaViewerClose")}
                >
                    <LuX size={18}/>
                </Button>
            </div>
            <div className={cn(styles.body, hasOtherFiles && styles.withNavigation)} {...swipeHandlers}>
                <div className={styles.preview}>
                    {media ? <TaskMediaPreview key={media.mediaId} media={media}/> : <CircularLoading size={21}/>}
                </div>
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
                            <LuChevronLeft size={20}/>
                        </Button>
                        <Button
                            className={cn(styles.navigationButton, styles.nextButton)}
                            variant={ButtonVariants.filled}
                            disabled={!nextMediaId}
                            onClick={goToNext}
                            title={t("taskMediaViewerNext")}
                            aria-label={t("taskMediaViewerNext")}
                        >
                            <LuChevronRight size={20}/>
                        </Button>
                    </>}
            </div>
        </div>
    );
};

export default TaskMediaViewer;
