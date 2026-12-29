import type {WorkspaceActivityDto} from "@/model/be/jinear-core";
import React from "react";
import styles from "./TaskRelationChangedDiffInfo.module.css";

interface TaskRelationChangedDiffInfoProps {
    activity: WorkspaceActivityDto;
}

const TaskRelationChangedDiffInfo: React.FC<TaskRelationChangedDiffInfoProps> = ({activity}) => {
    const field = activity.type == "RELATION_INITIALIZED" ? "newTaskRelationDto" : "oldTaskRelationDto";
    const relation = activity[field];
    const taskTag = relation?.task?.project?.tag ? relation?.task?.project?.tag + relation?.task?.projectTagNo : undefined;
    const relatedTaskTag = relation?.relatedTask?.project?.tag
        ? relation?.relatedTask?.project?.tag + relation?.relatedTask?.projectTagNo
        : undefined;

    return (
        <div className={styles.container}>
            <div className={styles.cell}>{taskTag}</div>
            <div className={styles.arrow}>{"<->"}</div>
            <div className={styles.cell}>{relatedTaskTag}</div>
        </div>
    );
};

export default TaskRelationChangedDiffInfo;
