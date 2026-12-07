import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import CircularLoading from "@/components/circularLoading/CircularLoading";
import TaskCustomFieldDefinitionList
    from "@/components/taskCustomFieldSettings/taskCustomFieldDefinitionList/TaskCustomFieldDefinitionList";
import {usePopRemoveTaskCustomFieldDialog} from "@/components/taskCustomFieldSettings/usePopRemoveTaskCustomFieldDialog";
import {useWorkspaceRoleIsAdminOrOwner} from "@/hooks/useWorkspaceRoleIsAdminOrOwner";
import type {TaskCustomFieldDto, TeamDto, WorkspaceDto} from "@/model/be/jinear-core";
import useTranslation from "@/locales/useTranslation";
import {useAppDispatch} from "@/store";
import {
    useReorderTeamOwnCustomFieldsMutation,
    useRetrieveCustomFieldsWorkspaceAndTeamFieldsCombinedQuery
} from "@/store/api/taskCustomFieldApi";
import {popTaskCustomFieldEditorModal} from "@/store/slice/modalSlice";
import {MAX_TASK_CUSTOM_FIELD_COUNT_OF_WORKSPACE_OR_TEAM_SCOPE} from "@/util/taskCustomFieldTypeRules";
import React from "react";
import {LuPlus} from "react-icons/lu";
import {Link} from "react-router-dom";
import styles from "./TeamCustomFieldSettings.module.css";

interface TeamCustomFieldSettingsProps {
    workspace: WorkspaceDto;
    team: TeamDto;
    accountHasEditRole: boolean;
}

const TeamCustomFieldSettings: React.FC<TeamCustomFieldSettingsProps> = ({workspace, team, accountHasEditRole}) => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const accountIsWorkspaceAdminOrOwner = useWorkspaceRoleIsAdminOrOwner({workspaceId: workspace.workspaceId});
    const {
        currentData: workspaceAndTeamFieldsCombinedResponse,
        isFetching: isWorkspaceAndTeamFieldsCombinedFetching
    } = useRetrieveCustomFieldsWorkspaceAndTeamFieldsCombinedQuery({teamId: team.teamId});
    const [reorderTeamOwnCustomFields] = useReorderTeamOwnCustomFieldsMutation();
    const popRemoveFieldDialog = usePopRemoveTaskCustomFieldDialog();

    const workspaceAndTeamFieldsCombined = workspaceAndTeamFieldsCombinedResponse?.data;
    const workspaceFields = workspaceAndTeamFieldsCombined?.filter((taskCustomField) => taskCustomField.teamId == null) ?? [];
    const teamOwnFields = workspaceAndTeamFieldsCombined?.filter((taskCustomField) => taskCustomField.teamId != null) ?? [];
    const workspaceFieldsGroupIsVisible = workspaceFields.length != 0
        || (accountIsWorkspaceAdminOrOwner && workspaceAndTeamFieldsCombined != null);
    const workspaceCustomFieldsSettingsPath = `/${workspace.username}/settings?tab=custom-fields`;
    const fieldLimitReached = teamOwnFields.length >= MAX_TASK_CUSTOM_FIELD_COUNT_OF_WORKSPACE_OR_TEAM_SCOPE;
    const teamOwnFieldCountLabel = t("teamCustomFieldSettingsFieldCount")
        .replace("${count}", `${teamOwnFields.length}`)
        .replace("${limit}", `${MAX_TASK_CUSTOM_FIELD_COUNT_OF_WORKSPACE_OR_TEAM_SCOPE}`);

    const submitOrderedTeamOwnFieldIds = (orderedTaskCustomFieldIds: string[]) => {
        reorderTeamOwnCustomFields({
            workspaceId: workspace.workspaceId,
            teamId: team.teamId,
            taskCustomFieldReorderRequest: {orderedTaskCustomFieldIds}
        });
    };

    const openEditorOfNewTeamField = () => {
        dispatch(popTaskCustomFieldEditorModal({visible: true, workspace, teamOrUndefinedForWorkspaceFields: team}));
    };

    const openEditorOfTeamField = (taskCustomField: TaskCustomFieldDto) => {
        dispatch(popTaskCustomFieldEditorModal({
            visible: true,
            workspace,
            teamOrUndefinedForWorkspaceFields: team,
            taskCustomFieldIdToEdit: taskCustomField.taskCustomFieldId
        }));
    };

    return (
        <div className={styles.container}>
            <span>{t("teamCustomFieldSettingsDescription")}</span>
            {isWorkspaceAndTeamFieldsCombinedFetching && workspaceAndTeamFieldsCombinedResponse == null && (
                <div className={styles.loadingContainer}>
                    <CircularLoading size={21}/>
                </div>
            )}

            {workspaceFieldsGroupIsVisible && (
                <div className={styles.fieldGroup}>
                    <div className={styles.groupLabel}>
                        <b>{t("teamCustomFieldSettingsWorkspaceFieldsGroupLabel")}</b>
                        {workspaceFields.length != 0 && (accountIsWorkspaceAdminOrOwner ? (
                            <Link to={workspaceCustomFieldsSettingsPath}>
                                {t("teamCustomFieldSettingsWorkspaceFieldsGroupHint")}
                            </Link>
                        ) : (
                            <span className={styles.hint}>{t("teamCustomFieldSettingsWorkspaceFieldsGroupReadOnlyHint")}</span>
                        ))}
                    </div>
                    {workspaceFields.length == 0 && (
                        <div className={styles.emptyState}>
                            <span>{t("teamCustomFieldSettingsWorkspaceFieldsEmpty")}</span>
                            <Link to={workspaceCustomFieldsSettingsPath}>
                                {t("teamCustomFieldSettingsWorkspaceFieldsEmptyLink")}
                            </Link>
                        </div>
                    )}
                    {workspaceFields.length != 0 && <TaskCustomFieldDefinitionList taskCustomFields={workspaceFields}/>}
                </div>
            )}

            {workspaceAndTeamFieldsCombined && (
                <div className={styles.fieldGroup}>
                    <div className={styles.groupLabel}>
                        <b>{t("teamCustomFieldSettingsTeamOwnFieldsGroupLabel")}</b>
                    </div>
                    {teamOwnFields.length == 0 && (
                        <div className={styles.emptyState}>{t("teamCustomFieldSettingsTeamOwnFieldsEmpty")}</div>
                    )}
                    {teamOwnFields.length != 0 && (
                        <TaskCustomFieldDefinitionList
                            taskCustomFields={teamOwnFields}
                            editingActionsOrUndefinedForReadOnlyList={accountHasEditRole ? {
                                submitOrderedTaskCustomFieldIds: submitOrderedTeamOwnFieldIds,
                                openEditorOfField: openEditorOfTeamField,
                                removeFieldAndItsValues: popRemoveFieldDialog
                            } : undefined}
                        />
                    )}
                    <div className={styles.listFooter}>
                        {accountHasEditRole && team.teamState == "ACTIVE" && (
                            <Button
                                variant={ButtonVariants.contrast}
                                disabled={fieldLimitReached}
                                onClick={openEditorOfNewTeamField}
                                heightVariant={ButtonHeight.short}
                            >
                                <LuPlus/>
                                {t("teamCustomFieldSettingsNewFieldButton")}
                            </Button>
                        )}
                        <span className={styles.hint}>{teamOwnFieldCountLabel}</span>
                    </div>
                </div>
            )}
        </div>
    );
};

export default TeamCustomFieldSettings;
