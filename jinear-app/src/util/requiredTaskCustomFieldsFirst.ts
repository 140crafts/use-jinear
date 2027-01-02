import type {TaskCustomFieldDto} from "@/model/be/jinear-core";

export const requiredTaskCustomFieldsFirst = (taskCustomFields: TaskCustomFieldDto[]) => [
    ...taskCustomFields.filter((taskCustomField) => taskCustomField.required),
    ...taskCustomFields.filter((taskCustomField) => !taskCustomField.required)
];
