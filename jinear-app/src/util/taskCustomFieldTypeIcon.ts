import type {TaskCustomFieldType} from "@/model/be/jinear-core";
import type {IconType} from "react-icons/lib";
import {LuCalendar, LuCircleChevronDown, LuHash, LuSquareCheck, LuType, LuUser} from "react-icons/lu";

const TASK_CUSTOM_FIELD_TYPE_ICON_MAP: Record<TaskCustomFieldType, IconType> = {
    TEXT: LuType,
    NUMBER: LuHash,
    SELECT: LuCircleChevronDown,
    MEMBER: LuUser,
    DATE: LuCalendar,
    CHECKBOX: LuSquareCheck,
};

export const retrieveTaskCustomFieldTypeIcon = (fieldType: TaskCustomFieldType): IconType => {
    return TASK_CUSTOM_FIELD_TYPE_ICON_MAP[fieldType] ?? LuType;
};
