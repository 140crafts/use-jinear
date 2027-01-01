import React from "react";
import styles from "./TaskActionBar.module.css";

import AddSubtaskButton from "./addSubtaskButton/AddSubtaskButton";
import ChangeAssigneeButton from "./changeAssigneeButton/ChangeAssigneeButton";
import ChangeCollaboratorsButton from "./changeCollaboratorsButton/ChangeCollaboratorsButton";
import ChangeTopicButton from "./changeTopicButton/ChangeTopicButton";
import ChangeWorkflowStatusButton from "./changeWorkflowStatusButton/ChangeWorkflowStatusButton";
import DuplicateTaskButton from "./duplicateTaskButton/DuplicateTaskButton";
import RemindersButton from "./remindersButton/RemindersButton";
import TaskAddChecklistButton from "./taskAddChecklistButton/TaskAddChecklistButton";
import TaskAssignedDateButton from "./taskAssignedDateButton/TaskAssignedDateButton";
import TaskBoardsButton from "./taskBoardsButton/TaskBoardsButton";
import TaskDueDateButton from "./taskDueDateButton/TaskDueDateButton";
import TaskSubscribeButton from "./taskSubscribeButton/TaskSubscribeButton";
import TaskTagNoButton from "./taskTagNoButton/TaskTagNoButton";
import {useTask} from "@/components/taskDetail/context/TaskDetailContext";

interface TaskActionBarProps {
    className?: string;
}

const TaskActionBar: React.FC<TaskActionBarProps> = ({className}) => {

    return (
        <div className={styles.container}>
            <ChangeWorkflowStatusButton className={styles.button}/>
            <ChangeTopicButton/>
            <TaskAssignedDateButton/>
            <TaskDueDateButton/>
            <ChangeAssigneeButton className={styles.button}/>
            <ChangeCollaboratorsButton className={styles.button}/>
            <RemindersButton className={styles.button}/>
            <AddSubtaskButton className={styles.button}/>
            <TaskAddChecklistButton className={styles.button}/>
            <TaskBoardsButton className={styles.button}/>
            <DuplicateTaskButton className={styles.button}/>
            <TaskSubscribeButton className={styles.button}/>
        </div>
    );
};

export default TaskActionBar;
