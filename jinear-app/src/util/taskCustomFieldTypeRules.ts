import type {TaskCustomFieldType} from "@/model/be/jinear-core";

export const TASK_CUSTOM_FIELD_TYPES: TaskCustomFieldType[] = ["TEXT", "NUMBER", "SELECT", "MEMBER", "DATE", "CHECKBOX"];

export const MAX_TASK_CUSTOM_FIELD_COUNT_OF_WORKSPACE_OR_PROJECT_SCOPE = 50;

export const MAX_DECIMAL_PLACES_OF_NUMBER_FIELD = 6;

// A JavaScript number keeps only 15 digits exactly. The backend has the same limit.
export const MAX_DIGITS_OF_NUMBER_VALUE = 15;

export const MAX_OPTION_COUNT_OF_SELECT_FIELD = 200;

export const fieldTypeHasOptions = (fieldType: TaskCustomFieldType) => fieldType == "SELECT";

export const fieldTypeHasDecimalPlaces = (fieldType: TaskCustomFieldType) => fieldType == "NUMBER";

export const fieldTypeAllowsMultipleValues = (fieldType: TaskCustomFieldType) => fieldType == "SELECT" || fieldType == "MEMBER";

export const fieldTypeCanBeRequired = (fieldType: TaskCustomFieldType) => fieldType != "CHECKBOX";
