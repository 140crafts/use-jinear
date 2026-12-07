import type {TaskCustomFieldOptionDto} from "@/model/be/jinear-core";
import {useRetrieveCustomFieldsWorkspaceAndTeamFieldsCombinedQuery} from "@/store/api/taskCustomFieldApi";
import {
    closeTaskCustomFieldOptionPickerModal,
    selectTaskCustomFieldOptionPickerModalInitiallyPickedOptionIds,
    selectTaskCustomFieldOptionPickerModalOnSubmitPickedOptions,
    selectTaskCustomFieldOptionPickerModalTaskCustomFieldId,
    selectTaskCustomFieldOptionPickerModalTeamIdOfTask,
    selectTaskCustomFieldOptionPickerModalVisible
} from "@/store/slice/modalSlice";
import {useAppDispatch, useTypedSelector} from "@/store";
import React from "react";
import Modal from "../modal/Modal";
import styles from "./TaskCustomFieldOptionPickerModal.module.css";
import TaskCustomFieldOptionPicker from "./taskCustomFieldOptionPicker/TaskCustomFieldOptionPicker";

const TaskCustomFieldOptionPickerModal: React.FC = () => {
    const dispatch = useAppDispatch();
    const visible = useTypedSelector(selectTaskCustomFieldOptionPickerModalVisible);
    const teamIdOfTask = useTypedSelector(selectTaskCustomFieldOptionPickerModalTeamIdOfTask);
    const taskCustomFieldId = useTypedSelector(selectTaskCustomFieldOptionPickerModalTaskCustomFieldId);
    const initiallyPickedOptionIds = useTypedSelector(selectTaskCustomFieldOptionPickerModalInitiallyPickedOptionIds);
    const onSubmitPickedOptions = useTypedSelector(selectTaskCustomFieldOptionPickerModalOnSubmitPickedOptions);

    const {currentData: workspaceAndTeamFieldsCombinedResponse} = useRetrieveCustomFieldsWorkspaceAndTeamFieldsCombinedQuery(
        {teamId: teamIdOfTask ?? ""},
        {skip: teamIdOfTask == null}
    );
    const taskCustomField = workspaceAndTeamFieldsCombinedResponse?.data.find(
        (workspaceOrTeamField) => workspaceOrTeamField.taskCustomFieldId == taskCustomFieldId
    );

    const close = () => {
        dispatch(closeTaskCustomFieldOptionPickerModal());
    };

    const submitPickedOptionsAndClose = (pickedOptionsInFieldOrder: TaskCustomFieldOptionDto[]) => {
        onSubmitPickedOptions?.(pickedOptionsInFieldOrder);
        close();
    };

    return (
        <Modal
            visible={visible}
            title={taskCustomField?.name}
            bodyClass={styles.container}
            hasTitleCloseButton={true}
            requestClose={close}
            height={"height-medium-or-full"}
        >
            {taskCustomField && teamIdOfTask && (
                <TaskCustomFieldOptionPicker
                    teamIdOfTask={teamIdOfTask}
                    taskCustomField={taskCustomField}
                    initiallyPickedOptionIds={initiallyPickedOptionIds ?? []}
                    submitPickedOptionsAndClose={submitPickedOptionsAndClose}
                    close={close}
                />
            )}
        </Modal>
    );
};

export default TaskCustomFieldOptionPickerModal;
