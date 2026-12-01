import TaskCustomFieldTypeIcon from "@/components/taskCustomFieldTypeIcon/TaskCustomFieldTypeIcon";
import type {TaskCustomFieldDto, TaskCustomFieldValueDto} from "@/model/be/jinear-core";
import React from "react";
import TaskCustomFieldCheckboxValue from "../taskCustomFieldCheckboxValue/TaskCustomFieldCheckboxValue";
import TaskCustomFieldDateValue from "../taskCustomFieldDateValue/TaskCustomFieldDateValue";
import TaskCustomFieldMemberValue from "../taskCustomFieldMemberValue/TaskCustomFieldMemberValue";
import TaskCustomFieldNumberValue from "../taskCustomFieldNumberValue/TaskCustomFieldNumberValue";
import TaskCustomFieldSelectValue from "../taskCustomFieldSelectValue/TaskCustomFieldSelectValue";
import TaskCustomFieldTextValue from "../taskCustomFieldTextValue/TaskCustomFieldTextValue";
import styles from "./TaskCustomFieldRow.module.css";

const NAME_LENGTH_THAT_MAY_NOT_FIT_IN_TWO_LINES = 50;

interface TaskCustomFieldRowProps {
    taskId: string;
    teamIdOfTask: string;
    taskCustomField: TaskCustomFieldDto;
    values: TaskCustomFieldValueDto[];
}

const TaskCustomFieldValueOfType: React.FC<TaskCustomFieldRowProps> = ({taskId, teamIdOfTask, taskCustomField, values}) => {
    switch (taskCustomField.fieldType) {
        case "TEXT":
            return <TaskCustomFieldTextValue taskId={taskId} taskCustomField={taskCustomField} values={values}/>;
        case "NUMBER":
            return <TaskCustomFieldNumberValue taskId={taskId} taskCustomField={taskCustomField} values={values}/>;
        case "CHECKBOX":
            return <TaskCustomFieldCheckboxValue taskId={taskId} taskCustomField={taskCustomField} values={values}/>;
        case "SELECT":
            return <TaskCustomFieldSelectValue taskId={taskId} teamIdOfTask={teamIdOfTask} taskCustomField={taskCustomField} values={values}/>;
        case "MEMBER":
            return <TaskCustomFieldMemberValue taskId={taskId} teamIdOfTask={teamIdOfTask} taskCustomField={taskCustomField} values={values}/>;
        case "DATE":
            return <TaskCustomFieldDateValue taskId={taskId} taskCustomField={taskCustomField} values={values}/>;
        default:
            return null;
    }
};

const TaskCustomFieldRow: React.FC<TaskCustomFieldRowProps> = ({taskId, teamIdOfTask, taskCustomField, values}) => {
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
                <TaskCustomFieldValueOfType taskId={taskId} teamIdOfTask={teamIdOfTask} taskCustomField={taskCustomField} values={values}/>
            </dd>
        </div>
    );
};

export default TaskCustomFieldRow;
