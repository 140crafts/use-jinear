import WorkflowStatusIcon from "@/components/workflowStatusIcon/WorkflowStatusIcon";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import {useWorkflowStatusFilterSelection} from "./useWorkflowStatusFilterSelection";
import SelectedFilterButton from "../selectedFilterButton/SelectedFilterButton";
import styles from "./WorkflowStatusFilterButton.module.css";

interface WorkflowStatusFilterButtonProps {
}

const WorkflowStatusFilterButton: React.FC<WorkflowStatusFilterButtonProps> = ({}) => {
    const {t} = useTranslation();
    const {isEmpty, selectedWorkflowStatuses, popPicker} = useWorkflowStatusFilterSelection();

    if (isEmpty) {
        return null;
    }

    return (
        <SelectedFilterButton queryStateKey="workflowStatusIdList" popPicker={popPicker}>
            <b>
                {selectedWorkflowStatuses?.length == 1 ? (
                    <div className={styles.singleItem}>
                        <WorkflowStatusIcon workflowStatus={selectedWorkflowStatuses[0]}/>
                        {selectedWorkflowStatuses[0]?.name}
                    </div>
                ) : (
                    t("taskFilterWorkflowStatusFilterButtonSelected")?.replace("${count}", `${selectedWorkflowStatuses?.length}`)
                )}
            </b>
        </SelectedFilterButton>
    );
};

export default WorkflowStatusFilterButton;
