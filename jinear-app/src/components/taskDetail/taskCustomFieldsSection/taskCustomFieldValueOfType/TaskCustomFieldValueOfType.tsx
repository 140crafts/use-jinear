import type {TaskCustomFieldDto, TaskCustomFieldValueDto} from "@/model/be/jinear-core";
import React from "react";
import TaskCustomFieldCheckboxValue from "../taskCustomFieldCheckboxValue/TaskCustomFieldCheckboxValue";
import TaskCustomFieldDateValue from "../taskCustomFieldDateValue/TaskCustomFieldDateValue";
import TaskCustomFieldMemberValue from "../taskCustomFieldMemberValue/TaskCustomFieldMemberValue";
import TaskCustomFieldNumberValue from "../taskCustomFieldNumberValue/TaskCustomFieldNumberValue";
import TaskCustomFieldSelectValue from "../taskCustomFieldSelectValue/TaskCustomFieldSelectValue";
import TaskCustomFieldTextValue from "../taskCustomFieldTextValue/TaskCustomFieldTextValue";

interface TaskCustomFieldValueOfTypeProps {
    taskId: string;
    projectIdOfTask: string;
    taskCustomField: TaskCustomFieldDto;
    values: TaskCustomFieldValueDto[];
}

const TaskCustomFieldValueOfType: React.FC<TaskCustomFieldValueOfTypeProps> = ({taskId, projectIdOfTask, taskCustomField, values}) => {
    switch (taskCustomField.fieldType) {
        case "TEXT":
            return <TaskCustomFieldTextValue taskId={taskId} taskCustomField={taskCustomField} values={values}/>;
        case "NUMBER":
            return <TaskCustomFieldNumberValue taskId={taskId} taskCustomField={taskCustomField} values={values}/>;
        case "CHECKBOX":
            return <TaskCustomFieldCheckboxValue taskId={taskId} taskCustomField={taskCustomField} values={values}/>;
        case "SELECT":
            return <TaskCustomFieldSelectValue taskId={taskId} projectIdOfTask={projectIdOfTask} taskCustomField={taskCustomField} values={values}/>;
        case "MEMBER":
            return <TaskCustomFieldMemberValue taskId={taskId} projectIdOfTask={projectIdOfTask} taskCustomField={taskCustomField} values={values}/>;
        case "DATE":
            return <TaskCustomFieldDateValue taskId={taskId} taskCustomField={taskCustomField} values={values}/>;
        default:
            return null;
    }
};

export default TaskCustomFieldValueOfType;
