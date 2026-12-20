import CustomIcon from "@/components/customIcon/CustomIcon";
import type {TaskCustomFieldDto} from "@/model/be/jinear-core";
import {retrieveTaskCustomFieldTypeIcon} from "@/util/taskCustomFieldTypeIcon";
import React from "react";

interface TaskCustomFieldIconProps {
    taskCustomField: Pick<TaskCustomFieldDto, "fieldType" | "icon" | "iconColor">;
    size: number;
}

const TaskCustomFieldIcon: React.FC<TaskCustomFieldIconProps> = ({taskCustomField, size}) => {
    const fieldTypeIcon = retrieveTaskCustomFieldTypeIcon(taskCustomField.fieldType);

    return (
        <CustomIcon
            icon={taskCustomField.icon}
            hexColorWithoutHash={taskCustomField.iconColor}
            fallbackIcon={fieldTypeIcon}
            size={size}
        />
    );
};

export default TaskCustomFieldIcon;
