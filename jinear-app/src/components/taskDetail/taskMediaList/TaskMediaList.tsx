import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import CircularLoading from "@/components/circularLoading/CircularLoading";
import {
    useNotifyUploadCompletedMutation,
    useRetrieveTaskMediaListQuery,
    useRetrieveTaskMediaUploadUrlMutation
} from "@/store/api/taskMediaApi";
import Logger from "@/util/logger";
import useTranslation from "@/locales/useTranslation";
import React, {type ChangeEvent, useRef, useState} from "react";
import {useTask} from "../context/TaskDetailContext";
import styles from "./TaskMediaList.module.css";
import TaskMediaItem from "./taskMediaItem/TaskMediaItem";
import TaskMediaGridItem from "./taskMediaGridItem/TaskMediaGridItem";
import TaskMediaViewSwitch from "./taskMediaViewSwitch/TaskMediaViewSwitch";
import {readTaskAttachmentView, storeTaskAttachmentView, type TaskAttachmentView} from "@/util/taskAttachmentView";
import TaskSectionHeader from "@/components/taskDetail/taskSectionHeader/TaskSectionHeader";

interface TaskMediaListProps {
    handleAttachmentUpload: ({files}: { files: File[] }) => void;
}

const logger = Logger("TaskMediaList");
const TaskMediaList: React.FC<TaskMediaListProps> = ({handleAttachmentUpload}) => {
    const {t} = useTranslation();
    const attachmentPickerRef = useRef<HTMLInputElement>(null);
    const task = useTask();
    const [view, setView] = useState<TaskAttachmentView>(readTaskAttachmentView);
    const showsIcons = view == "icons";
    const {currentData: retrieveTaskMediaListResponse, isFetching: isMediaListFetching} = useRetrieveTaskMediaListQuery({
        taskId: task.taskId
    });

    const [retrieveTaskMediaUploadUrl, {isLoading: isRetrieveTaskMediaUploadUrlLoading}] = useRetrieveTaskMediaUploadUrlMutation();
    const [notifyUploadCompleted, {isLoading: isNotifyUploadCompletedLoading}] = useNotifyUploadCompletedMutation();
    const [isUploading, setIsUploading] = useState<boolean>(false);

    const changeView = (nextView: TaskAttachmentView) => {
        setView(nextView);
        storeTaskAttachmentView(nextView);
    };

    const pickAttachment = () => {
        if (attachmentPickerRef.current) {
            attachmentPickerRef.current.value = "";
            attachmentPickerRef.current.click();
        }
    };

    const onSelectFile = (event: ChangeEvent<HTMLInputElement>) => {
        const target = event.target as HTMLInputElement;
        if (target?.files?.length) {
            const files = Array.from(target.files);
            handleAttachmentUpload({files});
        }
    };

    return (
        <div className={styles.container}>
            <TaskSectionHeader title={t("taskDetailMediaTitle")}>
                {!!retrieveTaskMediaListResponse?.data?.length &&
                    <TaskMediaViewSwitch currentView={view} onViewChange={changeView}/>}
                <Button
                    disabled={isUploading}
                    variant={ButtonVariants.outline}
                    heightVariant={ButtonHeight.short}
                    onClick={pickAttachment}
                >
                    {t("taskDetailMediaAddMedia")}
                </Button>
            </TaskSectionHeader>
            <input
                    ref={attachmentPickerRef}
                    id={"attachment-picker"}
                    type="file"
                    accept="*/*"
                    className={styles.attachmentInput}
                    onChange={onSelectFile}
                    multiple={true}
                />
            {showsIcons && !!retrieveTaskMediaListResponse?.data?.length &&
                <div className={styles.mediaGridContainer}>
                    {retrieveTaskMediaListResponse.data.map((taskMedia) => (
                        <TaskMediaGridItem key={`task-media-icon-${task.taskId}-${taskMedia.mediaId}`} media={taskMedia}/>
                    ))}
                </div>}
            <div className={styles.mediaListContainer}>
                {retrieveTaskMediaListResponse?.data?.length == 0 &&
                    <div>{t("taskDetailMediaListEmpty")}</div>}
                {!showsIcons && retrieveTaskMediaListResponse?.data?.map?.((taskMedia) => (
                    <TaskMediaItem key={`task-media-${task.taskId}-${taskMedia.mediaId}`} media={taskMedia}/>
                ))}
                {isUploading && <TaskMediaItem key={`task-media-new-upload`} mock={true}/>}
                {isMediaListFetching && retrieveTaskMediaListResponse == null && <CircularLoading/>}
            </div>
        </div>
    );
};

export default TaskMediaList;
