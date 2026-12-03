import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import TaskCustomFieldRow from "@/components/taskCustomFieldValueEditor/taskCustomFieldRow/TaskCustomFieldRow";
import {useWorkspaceOwnerOrAdminOrTeamAdmin} from "@/hooks/useWorkspaceOwnerOrAdminOrTeamAdmin";
import type {TaskCustomFieldValueDto} from "@/model/be/jinear-core";
import useTranslation from "@/locales/useTranslation";
import {useRetrieveCustomFieldsWorkspaceAndTeamFieldsCombinedQuery} from "@/store/api/taskCustomFieldApi";
import React from "react";
import {useTask} from "../context/TaskDetailContext";
import TaskSectionHeader from "../taskSectionHeader/TaskSectionHeader";
import styles from "./TaskCustomFieldsSection.module.css";
import TaskCustomFieldValueOfType from "./taskCustomFieldValueOfType/TaskCustomFieldValueOfType";

const TaskCustomFieldsSection: React.FC = () => {
    const {t} = useTranslation();
    const task = useTask();
    const accountCanManageFields = useWorkspaceOwnerOrAdminOrTeamAdmin({workspaceId: task.workspaceId, teamId: task.teamId});
    const {currentData: workspaceAndTeamFieldsCombinedResponse} = useRetrieveCustomFieldsWorkspaceAndTeamFieldsCombinedQuery({
        teamId: task.teamId
    });

    const fieldsOfTaskTeam = workspaceAndTeamFieldsCombinedResponse?.data ?? [];
    const valuesByTaskCustomFieldId = new Map<string, TaskCustomFieldValueDto[]>(
        (task.customFieldsWithValues ?? []).map((fieldWithValues) => [
            fieldWithValues.taskCustomField.taskCustomFieldId,
            fieldWithValues.values
        ])
    );
    const teamCustomFieldSettingsPath = `/${task.workspace?.username}/tasks/${task.team?.username}/settings?tab=custom-fields`;

    if (fieldsOfTaskTeam.length == 0) {
        return null;
    }

    return (
        <div className={styles.container}>
            <TaskSectionHeader title={t("taskCustomFieldsSectionTitle")}>
                {accountCanManageFields && (
                    <Button variant={ButtonVariants.outline} heightVariant={ButtonHeight.short} href={teamCustomFieldSettingsPath}>
                        {t("taskCustomFieldsSectionManageButton")}
                    </Button>
                )}
            </TaskSectionHeader>
            <dl className={styles.fieldList}>
                {fieldsOfTaskTeam.map((taskCustomField) => (
                    <TaskCustomFieldRow key={`${task.taskId}:${taskCustomField.taskCustomFieldId}`} taskCustomField={taskCustomField}>
                        <TaskCustomFieldValueOfType
                            taskId={task.taskId}
                            teamIdOfTask={task.teamId}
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
