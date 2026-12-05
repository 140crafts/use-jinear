import type {TaskCustomFieldType} from "@/model/be/jinear-core";
import React from "react";
import {LuCalendar, LuCircleChevronDown, LuHash, LuSquareCheck, LuType, LuUser} from "react-icons/lu";

interface TaskCustomFieldTypeIconProps {
    fieldType: TaskCustomFieldType;
    size: number;
}

const TaskCustomFieldTypeIcon: React.FC<TaskCustomFieldTypeIconProps> = ({fieldType, size}) => {
    switch (fieldType) {
        case "NUMBER":
            return <LuHash size={size}/>;
        case "SELECT":
            return <LuCircleChevronDown size={size}/>;
        case "MEMBER":
            return <LuUser size={size}/>;
        case "DATE":
            return <LuCalendar size={size}/>;
        case "CHECKBOX":
            return <LuSquareCheck size={size}/>;
        default:
            return <LuType size={size}/>;
    }
};

export default TaskCustomFieldTypeIcon;
