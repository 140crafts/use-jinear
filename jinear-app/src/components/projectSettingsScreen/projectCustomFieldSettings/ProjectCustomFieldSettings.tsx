import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import CircularLoading from "@/components/circularLoading/CircularLoading";
import TaskCustomFieldDefinitionList
    from "@/components/taskCustomFieldSettings/taskCustomFieldDefinitionList/TaskCustomFieldDefinitionList";
import {usePopRemoveTaskCustomFieldDialog} from "@/components/taskCustomFieldSettings/usePopRemoveTaskCustomFieldDialog";
import {useWorkspaceRoleIsAdminOrOwner} from "@/hooks/useWorkspaceRoleIsAdminOrOwner";
import type {TaskCustomFieldDto, ProjectDto, WorkspaceDto} from "@/model/be/jinear-core";
import useTranslation from "@/locales/useTranslation";
import {useAppDispatch} from "@/store";
import {
    useReorderProjectOwnCustomFieldsMutation,
    useRetrieveCustomFieldsWorkspaceAndProjectFieldsCombinedQuery
} from "@/store/api/taskCustomFieldApi";
import {popTaskCustomFieldEditorModal} from "@/store/slice/modalSlice";
import {MAX_TASK_CUSTOM_FIELD_COUNT_OF_WORKSPACE_OR_PROJECT_SCOPE} from "@/util/taskCustomFieldTypeRules";
import React from "react";
import {LuPlus} from "react-icons/lu";
import {Link} from "react-router-dom";
import styles from "./ProjectCustomFieldSettings.module.css";

interface ProjectCustomFieldSettingsProps {
    workspace: WorkspaceDto;
    project: ProjectDto;
    accountHasEditRole: boolean;
}

const ProjectCustomFieldSettings: React.FC<ProjectCustomFieldSettingsProps> = ({workspace, project, accountHasEditRole}) => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const accountIsWorkspaceAdminOrOwner = useWorkspaceRoleIsAdminOrOwner({workspaceId: workspace.workspaceId});
    const {
        currentData: workspaceAndProjectFieldsCombinedResponse,
        isFetching: isWorkspaceAndProjectFieldsCombinedFetching
    } = useRetrieveCustomFieldsWorkspaceAndProjectFieldsCombinedQuery({projectId: project.projectId});
    const [reorderProjectOwnCustomFields] = useReorderProjectOwnCustomFieldsMutation();
    const popRemoveFieldDialog = usePopRemoveTaskCustomFieldDialog();

    const workspaceAndProjectFieldsCombined = workspaceAndProjectFieldsCombinedResponse?.data;
    const workspaceFields = workspaceAndProjectFieldsCombined?.filter((taskCustomField) => taskCustomField.projectId == null) ?? [];
    const projectOwnFields = workspaceAndProjectFieldsCombined?.filter((taskCustomField) => taskCustomField.projectId != null) ?? [];
    const workspaceFieldsGroupIsVisible = workspaceFields.length != 0
        || (accountIsWorkspaceAdminOrOwner && workspaceAndProjectFieldsCombined != null);
    const workspaceCustomFieldsSettingsPath = `/${workspace.username}/settings?tab=custom-fields`;
    const fieldLimitReached = projectOwnFields.length >= MAX_TASK_CUSTOM_FIELD_COUNT_OF_WORKSPACE_OR_PROJECT_SCOPE;
    const projectOwnFieldCountLabel = t("projectCustomFieldSettingsFieldCount")
        .replace("${count}", `${projectOwnFields.length}`)
        .replace("${limit}", `${MAX_TASK_CUSTOM_FIELD_COUNT_OF_WORKSPACE_OR_PROJECT_SCOPE}`);

    const submitOrderedProjectOwnFieldIds = (orderedTaskCustomFieldIds: string[]) => {
        reorderProjectOwnCustomFields({
            workspaceId: workspace.workspaceId,
            projectId: project.projectId,
            taskCustomFieldReorderRequest: {orderedTaskCustomFieldIds}
        });
    };

    const openEditorOfNewProjectField = () => {
        dispatch(popTaskCustomFieldEditorModal({visible: true, workspace, projectOrUndefinedForWorkspaceFields: project}));
    };

    const openEditorOfProjectField = (taskCustomField: TaskCustomFieldDto) => {
        dispatch(popTaskCustomFieldEditorModal({
            visible: true,
            workspace,
            projectOrUndefinedForWorkspaceFields: project,
            taskCustomFieldIdToEdit: taskCustomField.taskCustomFieldId
        }));
    };

    return (
        <div className={styles.container}>
            <span>{t("projectCustomFieldSettingsDescription")}</span>
            {isWorkspaceAndProjectFieldsCombinedFetching && workspaceAndProjectFieldsCombinedResponse == null && (
                <div className={styles.loadingContainer}>
                    <CircularLoading size={21}/>
                </div>
            )}

            {workspaceFieldsGroupIsVisible && (
                <div className={styles.fieldGroup}>
                    <div className={styles.groupLabel}>
                        <b>{t("projectCustomFieldSettingsWorkspaceFieldsGroupLabel")}</b>
                        {workspaceFields.length != 0 && (accountIsWorkspaceAdminOrOwner ? (
                            <Link to={workspaceCustomFieldsSettingsPath}>
                                {t("projectCustomFieldSettingsWorkspaceFieldsGroupHint")}
                            </Link>
                        ) : (
                            <span className={styles.hint}>{t("projectCustomFieldSettingsWorkspaceFieldsGroupReadOnlyHint")}</span>
                        ))}
                    </div>
                    {workspaceFields.length == 0 && (
                        <div className={styles.emptyState}>
                            <span>{t("projectCustomFieldSettingsWorkspaceFieldsEmpty")}</span>
                            <Link to={workspaceCustomFieldsSettingsPath}>
                                {t("projectCustomFieldSettingsWorkspaceFieldsEmptyLink")}
                            </Link>
                        </div>
                    )}
                    {workspaceFields.length != 0 && <TaskCustomFieldDefinitionList taskCustomFields={workspaceFields}/>}
                </div>
            )}

            {workspaceAndProjectFieldsCombined && (
                <div className={styles.fieldGroup}>
                    <div className={styles.groupLabel}>
                        <b>{t("projectCustomFieldSettingsProjectOwnFieldsGroupLabel")}</b>
                    </div>
                    {projectOwnFields.length == 0 && (
                        <div className={styles.emptyState}>{t("projectCustomFieldSettingsProjectOwnFieldsEmpty")}</div>
                    )}
                    {projectOwnFields.length != 0 && (
                        <TaskCustomFieldDefinitionList
                            taskCustomFields={projectOwnFields}
                            editingActionsOrUndefinedForReadOnlyList={accountHasEditRole ? {
                                submitOrderedTaskCustomFieldIds: submitOrderedProjectOwnFieldIds,
                                openEditorOfField: openEditorOfProjectField,
                                removeFieldAndItsValues: popRemoveFieldDialog
                            } : undefined}
                        />
                    )}
                    <div className={styles.listFooter}>
                        {accountHasEditRole && project.projectState == "ACTIVE" && (
                            <Button
                                variant={ButtonVariants.contrast}
                                disabled={fieldLimitReached}
                                onClick={openEditorOfNewProjectField}
                                heightVariant={ButtonHeight.short}
                            >
                                <LuPlus/>
                                {t("projectCustomFieldSettingsNewFieldButton")}
                            </Button>
                        )}
                        <span className={styles.hint}>{projectOwnFieldCountLabel}</span>
                    </div>
                </div>
            )}
        </div>
    );
};

export default ProjectCustomFieldSettings;
