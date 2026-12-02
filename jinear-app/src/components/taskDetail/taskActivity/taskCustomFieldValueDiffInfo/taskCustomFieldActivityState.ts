import type {TaskCustomFieldType, WorkspaceActivityDto} from "@/model/be/jinear-core";

interface TaskCustomFieldActivityValue {
    optionIdOrAccountId?: string | null;
    label?: string | null;
}

export interface TaskCustomFieldActivityState {
    fieldName: string;
    fieldType: TaskCustomFieldType;
    values: TaskCustomFieldActivityValue[];
}

export const parseTaskCustomFieldActivityStateOrNull = (stateJson: string | null | undefined): TaskCustomFieldActivityState | null => {
    if (!stateJson) {
        return null;
    }
    try {
        const parsedState = JSON.parse(stateJson) as TaskCustomFieldActivityState;
        return Array.isArray(parsedState?.values) ? parsedState : null;
    } catch {
        return null;
    }
};

export const labelsOf = (taskCustomFieldActivityState: TaskCustomFieldActivityState) =>
    taskCustomFieldActivityState.values
        .map((value) => value.label)
        .filter((label): label is string => label != null && label.length != 0);

export const fieldNameOfCustomFieldActivityOrNull = (activity: WorkspaceActivityDto) => {
    const stateOrNull = parseTaskCustomFieldActivityStateOrNull(activity.newState) ?? parseTaskCustomFieldActivityStateOrNull(activity.oldState);
    return stateOrNull?.fieldName || null;
};
