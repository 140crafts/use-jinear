import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import {clearHasUnreadNotification, selectTaskAdditionalData} from "@/store/slice/taskAdditionalDataSlice";
import {useAppDispatch, useTypedSelector} from "@/store";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import {IoWarning} from "react-icons/io5";
import {useTask, useTaskFetchedAt} from "../context/TaskDetailContext";
import styles from "./TaskHasUpdatesInfo.module.css";
import {api} from "@/api/api";

interface TaskHasUpdatesInfoProps {
}

const tagsOfEveryTaskDetailSection = (taskId: string) => [
    "v1/task/from-workspace/{workspaceName}/{taskTag}" as const,
    "v1/task/comment/from-task/{taskId}" as const,
    "v1/task/checklist" as const,
    "v1/workspace/activity/filter" as const,
    "v1/task-board/list/related-with-task/{taskId}" as const,
    {type: "v1/task/media/{taskId}" as const, id: taskId},
    {type: "v1/task/feed-item/from-task/req.taskId" as const, id: taskId},
    {type: "v1/task/{taskId}/subscription" as const, id: taskId},
    {type: "v1/task/{taskId}/subscription/list" as const, id: taskId},
    {type: "v1/note/linking-task/{taskId}" as const, id: taskId},
];

const TaskHasUpdatesInfo: React.FC<TaskHasUpdatesInfoProps> = ({}) => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();

    const task = useTask();
    const taskFetchedAt = useTaskFetchedAt();
    const additionalData = useTypedSelector(selectTaskAdditionalData(task.taskId));
    const lastNotificationAt = additionalData?.lastNotificationAt;
    const hasUpdates = lastNotificationAt != null && (taskFetchedAt == null || taskFetchedAt < lastNotificationAt);

    const refreshPage = () => {
        dispatch(api.util.invalidateTags(tagsOfEveryTaskDetailSection(task.taskId)));
        dispatch(clearHasUnreadNotification({taskId: task.taskId}));
    };

    const clearHasUpdatesOnTask = () => {
        dispatch(clearHasUnreadNotification({taskId: task.taskId}));
    };

    return hasUpdates ? (
        <div className={styles.container}>
            <div className={styles.infoContainer}>
                <IoWarning size={18}/>
                {t("taskHasNewUpdates")}
            </div>
            <div className={styles.actionContainer}>
                <Button className={styles.dismissButton} heightVariant={ButtonHeight.short}
                        onClick={clearHasUpdatesOnTask}>
                    {t("taskHasNewUpdatesDismiss")}
                </Button>
                <div className={"spacer-w-2"}/>
                <Button
                    className={styles.refreshButton}
                    variant={ButtonVariants.filled2}
                    heightVariant={ButtonHeight.short}
                    onClick={refreshPage}
                >
                    {t("taskHasNewUpdatesRefreshPage")}
                </Button>
            </div>
        </div>
    ) : null;
};

export default TaskHasUpdatesInfo;
