import {useToggle} from "@/hooks/useToggle";
import type {TaskDto} from "@/model/be/jinear-core";
import {hasWorkspaceFilePermissions} from "@/util/permissionHelper";
import useTranslation from "@/locales/useTranslation";
import React, {useMemo, useRef} from "react";
import LastTaskActivitiesList from "../lastActivitiesScreen/lastTaskActivitiesList/LastTaskActivitiesList";
import styles from "./TaskDetail.module.scss";
import TaskDetailContext from "./context/TaskDetailContext";
import TaskActionBar from "./taskActionBar/TaskActionBar";
import TaskBody from "./taskBody/TaskBody";
import TaskChecklistContainer from "./taskChecklistContainer/TaskChecklistContainer";
import TaskCustomFieldsSection from "./taskCustomFieldsSection/TaskCustomFieldsSection";
import TaskComments from "./taskComments/TaskComments";
import TaskHasUpdatesInfo from "./taskHasUpdatesInfo/TaskHasUpdatesInfo";
import TaskMediaList from "./taskMediaList/TaskMediaList";
import TaskSubtaskList from "./taskSubtaskList/TaskSubtaskList";
import TaskLinkingNoteList from "./taskLinkingNoteList/TaskLinkingNoteList";
import TaskSectionHeader from "./taskSectionHeader/TaskSectionHeader";
import DropZone from "@/components/dropZone/DropZone";
import {pushDataToUploadStatusModalQueue} from "@/slice/modalSlice";
import {useAppDispatch} from "@/store";
import {useNotifyUploadCompletedMutation, useRetrieveTaskMediaUploadUrlMutation} from "@/api/taskMediaApi";
import TaskBreadcrumb from "@/components/taskDetail/taskBreadcrumb/TaskBreadcrumb.tsx";
import TaskDetailSection from "./taskDetailSection/TaskDetailSection";
import TaskSectionNavigator from "./taskSectionNavigator/TaskSectionNavigator";
import {useTaskNeedsScrolling} from "./taskSectionNavigator/useTaskNeedsScrolling";

interface TaskDetailProps {
    task: TaskDto;
    taskFetchedAt?: number;
    withGoToTaskButton?: boolean,
    onGoToTaskButtonClick?: () => void
}

const TaskDetail: React.FC<TaskDetailProps> = ({
                                                   task,
                                                   taskFetchedAt,
                                                   withGoToTaskButton,
                                                   onGoToTaskButtonClick
                                               }) => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const taskLayoutRef = useRef<HTMLDivElement>(null);
    const sectionsContainerRef = useRef<HTMLDivElement>(null);
    const navigatorRef = useRef<HTMLElement>(null);
    const taskNeedsScrolling = useTaskNeedsScrolling(taskLayoutRef, navigatorRef);
    const [showSubTaskListEvenIfNoSubtasks, toggleShowSubTaskListEvenIfNoSubtasks] = useToggle(false);
    const context = useMemo(() => ({
        task,
        taskFetchedAt,
        showSubTaskListEvenIfNoSubtasks,
        toggleShowSubTaskListEvenIfNoSubtasks
    }), [task, taskFetchedAt, showSubTaskListEvenIfNoSubtasks, toggleShowSubTaskListEvenIfNoSubtasks]);
    const [retrieveTaskMediaUploadUrl, {isLoading: isRetrieveTaskMediaUploadUrlLoading}] = useRetrieveTaskMediaUploadUrlMutation();
    const [notifyUploadCompleted, {isLoading: isNotifyUploadCompletedLoading}] = useNotifyUploadCompletedMutation();

    const filePermissionsExists = hasWorkspaceFilePermissions(task.workspace);

    const handleAttachmentUpload = async ({files}: { files: File[] }) => {
        const presignedUploadData = [];

        for (const file of files) {
            const mediaUploadUrlRequest = {
                originalName: file.name ?? "Task-File",
                fileSize: file.size,
                contentType: file.type ?? "application/octet-stream"
            };
            const {data: presignedUrlResponse} = await retrieveTaskMediaUploadUrl({
                taskId: task.taskId,
                mediaUploadUrlRequest
            }).unwrap();

            const onCompleteNotify = () => {
                notifyUploadCompleted({taskId: task.taskId, mediaId: presignedUrlResponse.mediaId});
            };

            const uploadData = {
                relatedObjectId: presignedUrlResponse.mediaId,
                presignedUrl: presignedUrlResponse.presignedUrl,
                file,
                onComplete: onCompleteNotify
            };
            presignedUploadData.push(uploadData);
        }

        dispatch(pushDataToUploadStatusModalQueue(presignedUploadData));
    };

    return (
        <TaskDetailContext.Provider
            value={context}
        >
            <DropZone
                disabled={!filePermissionsExists}
                onDrop={handleAttachmentUpload}
                overlayText={t("materialDropToUploadText")}
                containerClassName={styles.dropZone}
            >
                <div ref={taskLayoutRef} className={styles.taskLayout}>
                    <TaskBreadcrumb
                        withGoToTaskButton={withGoToTaskButton}
                        onGoToTaskButtonClick={onGoToTaskButtonClick}
                    />
                    <TaskHasUpdatesInfo/>
                    <TaskBody className={styles.taskBody}/>
                    <TaskActionBar className={styles.taskInfo}/>
                    {taskNeedsScrolling &&
                        <TaskSectionNavigator
                            navigatorRef={navigatorRef}
                            taskLayoutRef={taskLayoutRef}
                            sectionsContainerRef={sectionsContainerRef}
                        />}
                    <div ref={sectionsContainerRef} className={styles.sections}>
                        <TaskDetailSection name="fields" label={t("taskCustomFieldsSectionTitle")}>
                            <TaskCustomFieldsSection/>
                        </TaskDetailSection>
                        <TaskDetailSection name="subtasks" label={t("taskSubtaskList")}>
                            <TaskSubtaskList/>
                        </TaskDetailSection>
                        <TaskDetailSection name="checklists" label={t("taskSectionNavigatorChecklists")}>
                            <TaskChecklistContainer/>
                        </TaskDetailSection>
                        <TaskDetailSection name="attachments" label={t("taskDetailMediaTitle")}>
                            {filePermissionsExists && (
                                <TaskMediaList handleAttachmentUpload={handleAttachmentUpload}/>
                            )}
                        </TaskDetailSection>
                        <TaskDetailSection name="notes" label={t("taskSectionNavigatorNotes")}>
                            <TaskLinkingNoteList/>
                        </TaskDetailSection>
                        <TaskDetailSection name="comments" label={t("taskCommentsTitle")}>
                            <TaskComments/>
                        </TaskDetailSection>
                        <TaskDetailSection name="activity" label={t("taskActivityListTitle")}>
                            <LastTaskActivitiesList
                                workspaceId={task.workspaceId}
                                taskId={task.taskId}
                                listTitle={t("taskActivityListTitle")}
                                listTitleComponent={<TaskSectionHeader title={t("taskActivityListTitle")}/>}
                            />
                        </TaskDetailSection>
                    </div>
                </div>
            </DropZone>
        </TaskDetailContext.Provider>
    );
};

export default TaskDetail;
