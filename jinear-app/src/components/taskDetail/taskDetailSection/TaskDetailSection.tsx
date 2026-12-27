import React from "react";
import styles from "./TaskDetailSection.module.css";

export const TASK_DETAIL_SECTION_NAME_ATTRIBUTE = "data-task-detail-section-name";
export const TASK_DETAIL_SECTION_LABEL_ATTRIBUTE = "data-task-detail-section-label";

interface TaskDetailSectionProps {
    name: string;
    label: string;
    children: React.ReactNode;
}

const TaskDetailSection: React.FC<TaskDetailSectionProps> = ({name, label, children}) => {
    const sectionAttributes = {
        [TASK_DETAIL_SECTION_NAME_ATTRIBUTE]: name,
        [TASK_DETAIL_SECTION_LABEL_ATTRIBUTE]: label
    };
    return (
        <div className={styles.container} {...sectionAttributes}>
            {children}
        </div>
    );
};

export default TaskDetailSection;
