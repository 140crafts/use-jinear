import GenericSelectModal, {
    type IGenericPickerModalElement
} from "@/components/modal/genericSelectModal/GenericSelectModal";
import WorkflowStatusIcon from "@/components/workflowStatusIcon/WorkflowStatusIcon";
import {queryStateAnyToStringConverter, useSetQueryState} from "@/hooks/useQueryState";
import useTranslation from "@/locales/useTranslation";
import type {ProjectWorkflowStateGroup} from "@/model/be/jinear-core";
import React from "react";
import {
    useSelectedWorkflowStateGroupsInWorkflowOrder,
    WORKFLOW_STATE_GROUPS_IN_WORKFLOW_ORDER
} from "./useSelectedWorkflowStateGroups";

interface WorkflowStateGroupFilterPickerProps {
    requestClose: () => void;
}

const WorkflowStateGroupFilterPicker: React.FC<WorkflowStateGroupFilterPickerProps> = ({requestClose}) => {
    const {t} = useTranslation();
    const setQueryState = useSetQueryState();
    const selectedWorkflowStateGroups = useSelectedWorkflowStateGroupsInWorkflowOrder();

    const toPickerElement = (group: ProjectWorkflowStateGroup): IGenericPickerModalElement => ({
        id: group,
        label: t(`workflowGroupTitle_${group}`),
        data: group,
        Icon: <WorkflowStatusIcon workflowStatus={{workflowStateGroup: group}}/>
    });

    const onPick = (pickedList: IGenericPickerModalElement[]) => {
        const pickedGroups = pickedList.map((element) => element.data as ProjectWorkflowStateGroup);
        setQueryState("workflowStateGroups", queryStateAnyToStringConverter(pickedGroups));
    };

    return (
        <GenericSelectModal
            visible={true}
            title={t("taskFilterWorkflowStateGroupPickerTitle")}
            multiple={true}
            modalData={WORKFLOW_STATE_GROUPS_IN_WORKFLOW_ORDER.map(toPickerElement)}
            initialSelectionOnMultiple={selectedWorkflowStateGroups.map(toPickerElement)}
            onPick={onPick}
            requestClose={requestClose}
        />
    );
};

export default WorkflowStateGroupFilterPicker;
