import type {TaskCustomFieldDto} from "@/model/be/jinear-core";
import {useState} from "react";
import {useMembersOfFilterBar} from "../memberFilter/useMembersOfFilterBar";
import {useCustomFieldFiltersOfFilterBar} from "./useCustomFieldFiltersOfFilterBar";

export const useCustomFieldFilterPicker = () => {
    const [fieldOfOpenPicker, setFieldOfOpenPicker] = useState<TaskCustomFieldDto | null>(null);
    const {retrieveFilterOfField, setFilterOfField, removeFilterOfField} = useCustomFieldFiltersOfFilterBar();
    const {popMemberPicker} = useMembersOfFilterBar();

    const popMemberPickerOfField = ({taskCustomFieldId, name}: TaskCustomFieldDto) => {
        popMemberPicker({
            title: name,
            selectedAccountIds: retrieveFilterOfField(taskCustomFieldId)?.accountIds ?? [],
            onAccountIdsPick: (accountIds) => accountIds.length == 0 ?
                removeFilterOfField(taskCustomFieldId) :
                setFilterOfField({taskCustomFieldId, accountIds})
        });
    };

    const popPicker = (taskCustomField: TaskCustomFieldDto) => {
        if (taskCustomField.fieldType == "MEMBER") {
            popMemberPickerOfField(taskCustomField);
            return;
        }
        setFieldOfOpenPicker(taskCustomField);
    };

    const closePicker = () => setFieldOfOpenPicker(null);

    return {popPicker, fieldOfOpenPicker, closePicker};
};
