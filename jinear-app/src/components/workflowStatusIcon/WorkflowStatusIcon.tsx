import CustomIcon from "@/components/customIcon/CustomIcon";
import type {TeamWorkflowStatusDto} from "@/model/be/jinear-core";
import {retrieveWorkflowStateGroupIcon} from "@/util/workflowStateGroupIcon";
import React from "react";

interface WorkflowStatusIconProps {
    workflowStatus?: Pick<TeamWorkflowStatusDto, "workflowStateGroup" | "icon" | "iconColor"> | null;
    size?: number;
    className?: string;
}

const WorkflowStatusIcon: React.FC<WorkflowStatusIconProps> = ({workflowStatus, size, className}) => {
    const workflowStateGroupIcon = retrieveWorkflowStateGroupIcon(workflowStatus?.workflowStateGroup);

    return (
        <CustomIcon
            icon={workflowStatus?.icon}
            hexColorWithoutHash={workflowStatus?.iconColor}
            fallbackIcon={workflowStateGroupIcon}
            size={size}
            className={className}
        />
    );
};

export default WorkflowStatusIcon;
