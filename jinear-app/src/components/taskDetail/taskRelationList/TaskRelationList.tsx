import useTranslation from "@/locales/useTranslation";
import React from "react";
import {useTask} from "../context/TaskDetailContext";
import RelatedTaskRow from "../relatedTaskRow/RelatedTaskRow";
import {useRelatedTasksWithAllDetails} from "../relatedTaskRow/useRelatedTasksWithAllDetails";
import styles from "./TaskRelationList.module.css";

interface TaskRelationListProps {
}

const TaskRelationList: React.FC<TaskRelationListProps> = ({}) => {
    const {t} = useTranslation();
    const task = useTask();
    const relations = task.relations ?? [];
    const tasksWithAllDetails = useRelatedTasksWithAllDetails(task.workspaceId, relations.map((relation) => relation.relatedTask));

    return relations.length != 0 ? (
        <div className={styles.container}>
            <b>{t("taskRelationListTitle")}</b>
            <div>
                {relations.map(({taskRelationId, relatedTask}, index) => (
                    <RelatedTaskRow
                        key={taskRelationId}
                        relatedTask={relatedTask}
                        taskWithAllDetails={tasksWithAllDetails.get(relatedTask?.taskId ?? "")}
                        withBottomBorderLine={index != relations.length - 1}
                    />
                ))}
            </div>
        </div>
    ) : null;
};

export default TaskRelationList;
