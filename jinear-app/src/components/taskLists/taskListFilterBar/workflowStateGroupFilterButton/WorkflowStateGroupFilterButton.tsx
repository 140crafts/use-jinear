import WorkflowStatusIcon from "@/components/workflowStatusIcon/WorkflowStatusIcon";
import useTranslation from "@/locales/useTranslation";
import React, {useState} from "react";
import {useSelectedWorkflowStateGroupsInWorkflowOrder} from "./useSelectedWorkflowStateGroups";
import SelectedFilterButton from "../selectedFilterButton/SelectedFilterButton";
import styles from "./WorkflowStateGroupFilterButton.module.css";
import WorkflowStateGroupFilterPicker from "./WorkflowStateGroupFilterPicker";

interface WorkflowStateGroupFilterButtonProps {
}

const WorkflowStateGroupFilterButton: React.FC<WorkflowStateGroupFilterButtonProps> = ({}) => {
    const {t} = useTranslation();
    const [pickerVisible, setPickerVisible] = useState(false);
    const selectedWorkflowStateGroups = useSelectedWorkflowStateGroupsInWorkflowOrder();

    if (selectedWorkflowStateGroups.length == 0) {
        return null;
    }

    return (
        <>
            <SelectedFilterButton queryStateKey="workflowStateGroups" popPicker={() => setPickerVisible(true)}>
                <b>
                    {selectedWorkflowStateGroups.length == 1 ? (
                        <div className={styles.singleItem}>
                            <WorkflowStatusIcon workflowStatus={{workflowStateGroup: selectedWorkflowStateGroups[0]}}/>
                            {t(`workflowGroupTitle_${selectedWorkflowStateGroups[0]}`)}
                        </div>
                    ) : (
                        t("taskFilterWorkflowStateGroupFilterButtonSelected").replace("${count}", `${selectedWorkflowStateGroups.length}`)
                    )}
                </b>
            </SelectedFilterButton>
            {pickerVisible && <WorkflowStateGroupFilterPicker requestClose={() => setPickerVisible(false)}/>}
        </>
    );
};

export default WorkflowStateGroupFilterButton;
