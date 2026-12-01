import useTranslation from "@/locales/useTranslation";
import {useAppDispatch, useTypedSelector} from "@/store";
import {
    useRetrieveCustomFieldsWorkspaceAndTeamFieldsCombinedQuery,
    useRetrieveCustomFieldsWorkspaceFieldsOnlyQuery
} from "@/store/api/taskCustomFieldApi";
import {
    closeTaskCustomFieldEditorModal,
    selectTaskCustomFieldEditorModalTaskCustomFieldIdToEdit,
    selectTaskCustomFieldEditorModalTeamOrUndefinedForWorkspaceFields,
    selectTaskCustomFieldEditorModalVisible,
    selectTaskCustomFieldEditorModalWorkspace
} from "@/store/slice/modalSlice";
import React from "react";
import Modal from "../modal/Modal";
import styles from "./TaskCustomFieldEditorModal.module.css";
import TaskCustomFieldEditorForm from "./taskCustomFieldEditorForm/TaskCustomFieldEditorForm";

interface TaskCustomFieldEditorModalProps {
}

const TaskCustomFieldEditorModal: React.FC<TaskCustomFieldEditorModalProps> = ({}) => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const visible = useTypedSelector(selectTaskCustomFieldEditorModalVisible);
    const workspace = useTypedSelector(selectTaskCustomFieldEditorModalWorkspace);
    const team = useTypedSelector(selectTaskCustomFieldEditorModalTeamOrUndefinedForWorkspaceFields);
    const taskCustomFieldIdToEdit = useTypedSelector(selectTaskCustomFieldEditorModalTaskCustomFieldIdToEdit);
    const isEditOfExistingField = taskCustomFieldIdToEdit != null;

    const {currentData: workspaceFieldsOnlyResponse} = useRetrieveCustomFieldsWorkspaceFieldsOnlyQuery(
        {workspaceId: workspace?.workspaceId ?? ""},
        {skip: !visible || !isEditOfExistingField || workspace == null || team != null}
    );
    const {currentData: workspaceAndTeamFieldsCombinedResponse} = useRetrieveCustomFieldsWorkspaceAndTeamFieldsCombinedQuery(
        {teamId: team?.teamId ?? ""},
        {skip: !visible || !isEditOfExistingField || team == null}
    );
    const fieldsOfScope = team ? workspaceAndTeamFieldsCombinedResponse?.data : workspaceFieldsOnlyResponse?.data;
    const taskCustomFieldToEdit = fieldsOfScope?.find((taskCustomField) => taskCustomField.taskCustomFieldId == taskCustomFieldIdToEdit);
    const formIsReady = workspace != null && (!isEditOfExistingField || taskCustomFieldToEdit != null);

    const retrieveTitle = () => {
        if (isEditOfExistingField) {
            return t("taskCustomFieldEditorModalEditTitle");
        }
        return team
            ? t("taskCustomFieldEditorModalNewTeamFieldTitle").replace("${teamName}", team.name)
            : t("taskCustomFieldEditorModalNewWorkspaceFieldTitle");
    };

    const close = () => {
        dispatch(closeTaskCustomFieldEditorModal());
    };

    return (
        <Modal
            visible={visible}
            title={retrieveTitle()}
            bodyClass={styles.container}
            hasTitleCloseButton={true}
            requestClose={close}
        >
            {visible && formIsReady && (
                <TaskCustomFieldEditorForm
                    workspace={workspace}
                    teamOfNewTeamFieldOrUndefinedForWorkspaceField={team}
                    taskCustomFieldToEdit={taskCustomFieldToEdit}
                    close={close}
                />
            )}
        </Modal>
    );
};

export default TaskCustomFieldEditorModal;
