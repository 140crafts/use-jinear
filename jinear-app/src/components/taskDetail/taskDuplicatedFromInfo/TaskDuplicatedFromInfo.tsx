import useTranslation from "@/locales/useTranslation";
import React from "react";
import {useTask} from "../context/TaskDetailContext";
import RelatedTaskRow from "../relatedTaskRow/RelatedTaskRow";
import {useRelatedTasksWithAllDetails} from "../relatedTaskRow/useRelatedTasksWithAllDetails";
import styles from "./TaskDuplicatedFromInfo.module.css";

const TaskDuplicatedFromInfo: React.FC = () => {
    const {t} = useTranslation();
    const {workspaceId, duplicatedFromTask} = useTask();
    const tasksWithAllDetails = useRelatedTasksWithAllDetails(workspaceId, [duplicatedFromTask]);

    if (!duplicatedFromTask) {
        return null;
    }

    return (
        <div className={styles.container}>
            <b>{t("taskDetailDuplicatedFromLabel")}</b>
            <RelatedTaskRow
                relatedTask={duplicatedFromTask}
                taskWithAllDetails={tasksWithAllDetails.get(duplicatedFromTask.taskId)}
                withBottomBorderLine={false}
            />
        </div>
    );
};

export default TaskDuplicatedFromInfo;
