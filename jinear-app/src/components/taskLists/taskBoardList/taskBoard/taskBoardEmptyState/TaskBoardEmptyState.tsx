import Button, {ButtonVariants} from "@/components/button";
import useTranslation from "@/locals/useTranslation";
import React from "react";
import styles from "./TaskBoardEmptyState.module.css";

interface TaskBoardEmptyStateProps {
    filterIsEmpty: boolean;
    onCreateTaskClick?: () => void;
}

const TaskBoardEmptyState: React.FC<TaskBoardEmptyStateProps> = ({filterIsEmpty, onCreateTaskClick}) => {
    const {t} = useTranslation();

    if (!filterIsEmpty) {
        return <div className={styles.container}>{t("taskBoardNoTasksMatchFilterLabel")}</div>;
    }

    return (
        <div className={styles.container}>
            {t("taskBoardNoTasksYetLabel")}
            {onCreateTaskClick &&
                <Button variant={ButtonVariants.link} className={styles.createTaskButton} onClick={onCreateTaskClick}>
                    {t("taskBoardNoTasksYetCreateTaskButton")}
                </Button>}
        </div>
    );
};

export default TaskBoardEmptyState;
