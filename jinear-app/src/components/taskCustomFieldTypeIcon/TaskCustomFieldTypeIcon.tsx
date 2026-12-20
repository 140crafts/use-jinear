import CustomIcon from "@/components/customIcon/CustomIcon";
import type {TaskCustomFieldType} from "@/model/be/jinear-core";
import {retrieveTaskCustomFieldTypeIcon} from "@/util/taskCustomFieldTypeIcon";
import React from "react";

interface TaskCustomFieldTypeIconProps {
    fieldType: TaskCustomFieldType;
    size: number;
}

const TaskCustomFieldTypeIcon: React.FC<TaskCustomFieldTypeIconProps> = ({fieldType, size}) => {
    const fieldTypeIcon = retrieveTaskCustomFieldTypeIcon(fieldType);

    return <CustomIcon fallbackIcon={fieldTypeIcon} size={size}/>;
};

export default TaskCustomFieldTypeIcon;
