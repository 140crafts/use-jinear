import TaskCustomFieldTypeIcon from "@/components/taskCustomFieldTypeIcon/TaskCustomFieldTypeIcon";
import type {TaskCustomFieldDto} from "@/model/be/jinear-core";
import React from "react";
import styles from "./TaskCustomFieldRow.module.css";

const NAME_LENGTH_THAT_MAY_NOT_FIT_IN_TWO_LINES = 50;

interface TaskCustomFieldRowProps {
    taskCustomField: TaskCustomFieldDto;
    children: React.ReactNode;
}

const TaskCustomFieldRow: React.FC<TaskCustomFieldRowProps> = ({taskCustomField, children}) => {
    const nameMayBeClamped = taskCustomField.name.length > NAME_LENGTH_THAT_MAY_NOT_FIT_IN_TWO_LINES;

    return (
        <div className={styles.row}>
            <dt className={styles.fieldName}>
                <span className={styles.typeIcon}>
                    <TaskCustomFieldTypeIcon fieldType={taskCustomField.fieldType} size={12}/>
                </span>
                <span className={styles.name} data-tooltip-multiline={nameMayBeClamped ? taskCustomField.name : undefined}>
                    <span className={styles.nameClampedToTwoLines}>{taskCustomField.name}</span>
                </span>
                {taskCustomField.required && (
                    <span className={styles.requiredMarker}>*</span>
                )}
            </dt>
            <dd className={styles.fieldValue}>
                {children}
            </dd>
        </div>
    );
};

export default TaskCustomFieldRow;
