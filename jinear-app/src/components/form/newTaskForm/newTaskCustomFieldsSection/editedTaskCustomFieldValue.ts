import type {MemberShownInField} from "@/components/taskCustomFieldValueEditor/taskCustomFieldMemberEditor/useTaskCustomFieldMemberPicker";
import type {TaskCustomFieldOptionDto, TaskCustomFieldType, TaskCustomFieldValueRequest} from "@/model/be/jinear-core";

export interface EditedTaskCustomFieldValue {
    textOrNull?: string | null;
    numberOrNull?: number | null;
    checked?: boolean;
    pickedOptions?: TaskCustomFieldOptionDto[];
    pickedMembers?: MemberShownInField[];
    localDateOrNull?: string | null;
}

export const valueRequestOrNullWhenEmpty = (
    fieldType: TaskCustomFieldType,
    editedValue: EditedTaskCustomFieldValue | undefined
): TaskCustomFieldValueRequest | null => {
    switch (fieldType) {
        case "TEXT":
            return editedValue?.textOrNull ? {textValue: editedValue.textOrNull} : null;
        case "NUMBER":
            return editedValue?.numberOrNull != null ? {numberValue: editedValue.numberOrNull} : null;
        case "CHECKBOX":
            return editedValue?.checked ? {booleanValue: true} : null;
        case "SELECT":
            return editedValue?.pickedOptions?.length
                ? {optionIds: editedValue.pickedOptions.map((option) => option.taskCustomFieldOptionId)}
                : null;
        case "MEMBER":
            return editedValue?.pickedMembers?.length
                ? {accountIds: editedValue.pickedMembers.map((member) => member.accountId)}
                : null;
        case "DATE":
            return editedValue?.localDateOrNull ? {dateValue: editedValue.localDateOrNull} : null;
        default:
            return null;
    }
};
