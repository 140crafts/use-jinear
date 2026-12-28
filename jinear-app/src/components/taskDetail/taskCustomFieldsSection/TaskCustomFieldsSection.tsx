import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import TaskCustomFieldRow from "@/components/taskCustomFieldValueEditor/taskCustomFieldRow/TaskCustomFieldRow";
import {useWorkspaceOwnerOrAdminOrProjectAdmin} from "@/hooks/useWorkspaceOwnerOrAdminOrProjectAdmin";
import type {TaskCustomFieldValueDto} from "@/model/be/jinear-core";
import useTranslation from "@/locales/useTranslation";
import {useRetrieveCustomFieldsWorkspaceAndProjectFieldsCombinedQuery} from "@/store/api/taskCustomFieldApi";
import React from "react";
import {useTask} from "../context/TaskDetailContext";
import TaskSectionHeader from "../taskSectionHeader/TaskSectionHeader";
import styles from "./TaskCustomFieldsSection.module.css";
import TaskCustomFieldValueOfType from "./taskCustomFieldValueOfType/TaskCustomFieldValueOfType";

const TaskCustomFieldsSection: React.FC = () => {
    const {t} = useTranslation();
    const task = useTask();
    const accountCanManageFields = useWorkspaceOwnerOrAdminOrProjectAdmin({workspaceId: task.workspaceId, projectId: task.projectId});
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
    const projectCustomFieldSettingsPath = `/${task.workspace?.username}/tasks/${task.project?.username}/settings?tab=custom-fields`;

    if (fieldsOfTaskProject.length == 0) {
        return null;
    }

    return (
        <div className={styles.container}>
            <TaskSectionHeader title={t("taskCustomFieldsSectionTitle")}>
                {accountCanManageFields && (
                    <Button variant={ButtonVariants.outline} heightVariant={ButtonHeight.short} href={projectCustomFieldSettingsPath}>
                        {t("taskCustomFieldsSectionManageButton")}
                    </Button>
                )}
            </TaskSectionHeader>
            <dl className={styles.fieldList}>
                {fieldsOfTaskProject.map((taskCustomField) => (
                    <TaskCustomFieldRow key={`${task.taskId}:${taskCustomField.taskCustomFieldId}`} taskCustomField={taskCustomField}>
                        <TaskCustomFieldValueOfType
                            taskId={task.taskId}
                            projectIdOfTask={task.projectId}
                            taskCustomField={taskCustomField}
                            values={valuesByTaskCustomFieldId.get(taskCustomField.taskCustomFieldId) ?? []}
                        />
                    </TaskCustomFieldRow>
                ))}
            </dl>
        </div>
    );
};

export default TaskCustomFieldsSection;
