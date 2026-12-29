import CustomIcon from "@/components/customIcon/CustomIcon";
import type {ProjectWorkflowStatusDto} from "@/model/be/jinear-core";
import {SCALE_THAT_MAKES_LUCIDE_GLYPH_AS_LARGE_AS_IONICONS_CIRCLE_GLYPH} from "@/util/customIconScale";
import {retrieveWorkflowStateGroupIcon} from "@/util/workflowStateGroupIcon";
import React from "react";

interface WorkflowStatusIconProps {
    workflowStatus?: Pick<ProjectWorkflowStatusDto, "workflowStateGroup" | "icon" | "iconColor"> | null;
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
            scaleOfIconFromIconMap={SCALE_THAT_MAKES_LUCIDE_GLYPH_AS_LARGE_AS_IONICONS_CIRCLE_GLYPH}
            size={size}
            className={className}
        />
    );
};

export default WorkflowStatusIcon;
