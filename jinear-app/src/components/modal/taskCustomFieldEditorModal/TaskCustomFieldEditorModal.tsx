import useTranslation from "@/locales/useTranslation";
import {useAppDispatch, useTypedSelector} from "@/store";
import {
    useRetrieveCustomFieldsWorkspaceAndProjectFieldsCombinedQuery,
    useRetrieveCustomFieldsWorkspaceFieldsOnlyQuery
} from "@/store/api/taskCustomFieldApi";
import {
    closeTaskCustomFieldEditorModal,
    selectTaskCustomFieldEditorModalTaskCustomFieldIdToEdit,
    selectTaskCustomFieldEditorModalProjectOrUndefinedForWorkspaceFields,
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
    const project = useTypedSelector(selectTaskCustomFieldEditorModalProjectOrUndefinedForWorkspaceFields);
    const taskCustomFieldIdToEdit = useTypedSelector(selectTaskCustomFieldEditorModalTaskCustomFieldIdToEdit);
    const isEditOfExistingField = taskCustomFieldIdToEdit != null;

    const {currentData: workspaceFieldsOnlyResponse} = useRetrieveCustomFieldsWorkspaceFieldsOnlyQuery(
        {workspaceId: workspace?.workspaceId ?? ""},
        {skip: !visible || !isEditOfExistingField || workspace == null || project != null}
    );
    const {currentData: workspaceAndProjectFieldsCombinedResponse} = useRetrieveCustomFieldsWorkspaceAndProjectFieldsCombinedQuery(
        {projectId: project?.projectId ?? ""},
        {skip: !visible || !isEditOfExistingField || project == null}
    );
    const fieldsOfScope = project ? workspaceAndProjectFieldsCombinedResponse?.data : workspaceFieldsOnlyResponse?.data;
    const taskCustomFieldToEdit = fieldsOfScope?.find((taskCustomField) => taskCustomField.taskCustomFieldId == taskCustomFieldIdToEdit);
    const formIsReady = workspace != null && (!isEditOfExistingField || taskCustomFieldToEdit != null);

    const retrieveTitle = () => {
        if (isEditOfExistingField) {
            return t("taskCustomFieldEditorModalEditTitle");
        }
        return project
            ? t("taskCustomFieldEditorModalNewProjectFieldTitle").replace("${projectName}", project.name)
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
                    projectOfNewProjectFieldOrUndefinedForWorkspaceField={project}
                    taskCustomFieldToEdit={taskCustomFieldToEdit}
                    close={close}
                />
            )}
        </Modal>
    );
};

export default TaskCustomFieldEditorModal;
