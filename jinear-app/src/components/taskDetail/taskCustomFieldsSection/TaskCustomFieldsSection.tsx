import type {TaskCustomFieldValueDto} from "@/model/be/jinear-core";
import {useRetrieveCustomFieldsWorkspaceAndProjectFieldsCombinedQuery} from "@/store/api/taskCustomFieldApi";
import {requiredTaskCustomFieldsFirst} from "@/util/requiredTaskCustomFieldsFirst";
import React from "react";
import {useTask} from "../context/TaskDetailContext";
import styles from "./TaskCustomFieldsSection.module.css";
import TaskCustomFieldValueOfType from "./taskCustomFieldValueOfType/TaskCustomFieldValueOfType";

const TaskCustomFieldsSection: React.FC = () => {
    const task = useTask();
    const {currentData: workspaceAndProjectFieldsCombinedResponse} = useRetrieveCustomFieldsWorkspaceAndProjectFieldsCombinedQuery({
        projectId: task.projectId
    });

    const fieldsOfTaskProject = workspaceAndProjectFieldsCombinedResponse?.data ?? [];
    const valuesByTaskCustomFieldId = new Map<string, TaskCustomFieldValueDto[]>(
        (task.customFieldsWithValues ?? []).map((fieldWithValues) => [
            fieldWithValues.taskCustomField.taskCustomFieldId,
            fieldWithValues.values
        ])
    );

    if (fieldsOfTaskProject.length == 0) {
        return null;
    }

    return (
        <>
            <span className={styles.separator} aria-hidden={true}>|</span>
            {requiredTaskCustomFieldsFirst(fieldsOfTaskProject).map((taskCustomField) => (
                <TaskCustomFieldValueOfType
                    key={`${task.taskId}:${taskCustomField.taskCustomFieldId}`}
                    taskId={task.taskId}
                    projectIdOfTask={task.projectId}
                    taskCustomField={taskCustomField}
                    values={valuesByTaskCustomFieldId.get(taskCustomField.taskCustomFieldId) ?? []}
                />
            ))}
        </>
    );
};

export default TaskCustomFieldsSection;
