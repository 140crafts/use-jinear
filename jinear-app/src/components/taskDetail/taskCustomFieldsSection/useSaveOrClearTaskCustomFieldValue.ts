import type {TaskCustomFieldValueRequest} from "@/model/be/jinear-core";
import {
    useClearTaskCustomFieldValuesMutation,
    useReplaceTaskCustomFieldValuesMutation
} from "@/store/api/taskUpdateApi";

export const useSaveOrClearTaskCustomFieldValue = ({taskId, taskCustomFieldId}: {
    taskId: string;
    taskCustomFieldId: string;
}) => {
    const [replaceTaskCustomFieldValues, {isLoading: isReplaceLoading}] = useReplaceTaskCustomFieldValuesMutation();
    const [clearTaskCustomFieldValues, {isLoading: isClearLoading}] = useClearTaskCustomFieldValuesMutation();

    const saveOrClearAndReturnSuccess = async (valueRequestOrNullToClear: TaskCustomFieldValueRequest | null) => {
        const response = valueRequestOrNullToClear
            ? await replaceTaskCustomFieldValues({taskId, taskCustomFieldId, body: valueRequestOrNullToClear})
            : await clearTaskCustomFieldValues({taskId, taskCustomFieldId});
        return response.error == null;
    };

    return {saveOrClearAndReturnSuccess, isSaving: isReplaceLoading || isClearLoading};
};
