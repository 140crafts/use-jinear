import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import CircularLoading from "@/components/circularLoading/CircularLoading";
import TaskCustomFieldDefinitionList
    from "@/components/taskCustomFieldSettings/taskCustomFieldDefinitionList/TaskCustomFieldDefinitionList";
import {
    usePopRemoveTaskCustomFieldDialog
} from "@/components/taskCustomFieldSettings/usePopRemoveTaskCustomFieldDialog";
import type {TaskCustomFieldDto, WorkspaceDto} from "@/model/be/jinear-core";
import useTranslation from "@/locales/useTranslation";
import {useAppDispatch} from "@/store";
import {
    useReorderWorkspaceCustomFieldsMutation,
    useRetrieveCustomFieldsWorkspaceFieldsOnlyQuery
} from "@/store/api/taskCustomFieldApi";
import {popTaskCustomFieldEditorModal} from "@/store/slice/modalSlice";
import {MAX_TASK_CUSTOM_FIELD_COUNT_OF_WORKSPACE_OR_PROJECT_SCOPE} from "@/util/taskCustomFieldTypeRules";
import React from "react";
import {LuPlus} from "react-icons/lu";
import styles from "./WorkspaceCustomFieldsTab.module.css";

interface WorkspaceCustomFieldsTabProps {
    workspace: WorkspaceDto;
}

const WorkspaceCustomFieldsTab: React.FC<WorkspaceCustomFieldsTabProps> = ({workspace}) => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const {
        currentData: workspaceCustomFieldsResponse,
        isFetching: isWorkspaceCustomFieldsFetching
    } = useRetrieveCustomFieldsWorkspaceFieldsOnlyQuery({workspaceId: workspace.workspaceId});
    const [reorderWorkspaceCustomFields] = useReorderWorkspaceCustomFieldsMutation();
    const popRemoveFieldDialog = usePopRemoveTaskCustomFieldDialog();

    const workspaceCustomFields = workspaceCustomFieldsResponse?.data;
    const workspaceCustomFieldCount = workspaceCustomFields?.length ?? 0;
    const fieldLimitReached = workspaceCustomFieldCount >= MAX_TASK_CUSTOM_FIELD_COUNT_OF_WORKSPACE_OR_PROJECT_SCOPE;
    const workspaceCustomFieldCountLabel = t("workspaceCustomFieldsTabFieldCount")
        .replace("${count}", `${workspaceCustomFieldCount}`)
        .replace("${limit}", `${MAX_TASK_CUSTOM_FIELD_COUNT_OF_WORKSPACE_OR_PROJECT_SCOPE}`);

    const submitOrderedTaskCustomFieldIds = (orderedTaskCustomFieldIds: string[]) => {
        reorderWorkspaceCustomFields({
            workspaceId: workspace.workspaceId,
            taskCustomFieldReorderRequest: {orderedTaskCustomFieldIds}
        });
    };

    const openEditorOfNewField = () => {
        dispatch(popTaskCustomFieldEditorModal({visible: true, workspace}));
    };

    const openEditorOfField = (taskCustomField: TaskCustomFieldDto) => {
        dispatch(popTaskCustomFieldEditorModal({
            visible: true,
            workspace,
            taskCustomFieldIdToEdit: taskCustomField.taskCustomFieldId
        }));
    };

    return (
        <div className={styles.container}>
            <span>{t("workspaceCustomFieldsTabDescription")}</span>
            {isWorkspaceCustomFieldsFetching && workspaceCustomFieldsResponse == null && (
                <div className={styles.loadingContainer}>
                    <CircularLoading size={21}/>
                </div>
            )}
            {workspaceCustomFields && workspaceCustomFields.length == 0 && (
                <div className={styles.emptyState}>{t("workspaceCustomFieldsTabEmpty")}</div>
            )}
            {workspaceCustomFields && workspaceCustomFields.length != 0 && (
                <TaskCustomFieldDefinitionList
                    taskCustomFields={workspaceCustomFields}
                    editingActionsOrUndefinedForReadOnlyList={{
                        submitOrderedTaskCustomFieldIds,
                        openEditorOfField,
                        removeFieldAndItsValues: popRemoveFieldDialog
                    }}
                />
            )}
            {workspaceCustomFields && (
                <div className={styles.listFooter}>
                    <Button
                        variant={ButtonVariants.contrast}
                        disabled={fieldLimitReached}
                        onClick={openEditorOfNewField}
                        heightVariant={ButtonHeight.short}
                    >
                        <LuPlus/>
                        {t("workspaceCustomFieldsTabNewFieldButton")}
                    </Button>
                    <span className={styles.fieldCount}>{workspaceCustomFieldCountLabel}</span>
                </div>
            )}
        </div>
    );
};

export default WorkspaceCustomFieldsTab;
