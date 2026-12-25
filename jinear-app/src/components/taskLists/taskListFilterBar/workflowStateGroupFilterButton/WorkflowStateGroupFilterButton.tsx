import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import GenericSelectModal, {
    type IGenericPickerModalElement
} from "@/components/modal/genericSelectModal/GenericSelectModal";
import {
    queryStateAnyToStringConverter,
    queryStateArrayParser,
    useQueryState,
    useSetQueryState
} from "@/hooks/useQueryState";
import type {ProjectWorkflowStateGroup} from "@/model/be/jinear-core";
import useTranslation from "@/locales/useTranslation";
import WorkflowStatusIcon from "@/components/workflowStatusIcon/WorkflowStatusIcon";
import React, {useState} from "react";
import {LuCircleEllipsis} from "react-icons/lu";
import styles from "./WorkflowStateGroupFilterButton.module.css";

interface WorkflowStateGroupFilterButtonProps {
}

const WORKFLOW_STATE_GROUPS_IN_WORKFLOW_ORDER: ProjectWorkflowStateGroup[] = ["BACKLOG", "NOT_STARTED", "STARTED", "COMPLETED", "CANCELLED"];

const WorkflowStateGroupFilterButton: React.FC<WorkflowStateGroupFilterButtonProps> = ({}) => {
    const {t} = useTranslation();
    const setQueryState = useSetQueryState();
    const [pickerVisible, setPickerVisible] = useState(false);
    const selectedWorkflowStateGroups = useQueryState<ProjectWorkflowStateGroup[]>("workflowStateGroups", queryStateArrayParser);
    const selectedWorkflowStateGroupsInWorkflowOrder = WORKFLOW_STATE_GROUPS_IN_WORKFLOW_ORDER.filter(
        (group) => selectedWorkflowStateGroups != null && selectedWorkflowStateGroups.indexOf(group) != -1
    );
    const isEmpty = selectedWorkflowStateGroupsInWorkflowOrder.length == 0;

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
        <>
            <Button
                heightVariant={ButtonHeight.short}
                variant={isEmpty ? ButtonVariants.default : ButtonVariants.filled2}
                onClick={() => setPickerVisible(true)}
            >
                {isEmpty ? (
                    <div className={styles.singleItem}>
                        <LuCircleEllipsis/>
                        {t("taskFilterWorkflowStateGroupFilterButtonEmpty")}
                    </div>
                ) : (
                    <b>
                        {selectedWorkflowStateGroupsInWorkflowOrder.length == 1 ? (
                            <div className={styles.singleItem}>
                                <WorkflowStatusIcon workflowStatus={{workflowStateGroup: selectedWorkflowStateGroupsInWorkflowOrder[0]}}/>
                                {t(`workflowGroupTitle_${selectedWorkflowStateGroupsInWorkflowOrder[0]}`)}
                            </div>
                        ) : (
                            t("taskFilterWorkflowStateGroupFilterButtonSelected").replace("${count}", `${selectedWorkflowStateGroupsInWorkflowOrder.length}`)
                        )}
                    </b>
                )}
            </Button>
            {pickerVisible && (
                <GenericSelectModal
                    visible={true}
                    title={t("taskFilterWorkflowStateGroupPickerTitle")}
                    multiple={true}
                    modalData={WORKFLOW_STATE_GROUPS_IN_WORKFLOW_ORDER.map(toPickerElement)}
                    initialSelectionOnMultiple={selectedWorkflowStateGroupsInWorkflowOrder.map(toPickerElement)}
                    onPick={onPick}
                    requestClose={() => setPickerVisible(false)}
                />
            )}
        </>
    );
};

export default WorkflowStateGroupFilterButton;
