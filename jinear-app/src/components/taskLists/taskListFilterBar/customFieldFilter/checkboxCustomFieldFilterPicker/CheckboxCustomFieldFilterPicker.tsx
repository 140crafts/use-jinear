import GenericSelectModal, {
    type IGenericPickerModalElement
} from "@/components/modal/genericSelectModal/GenericSelectModal";
import useTranslation from "@/locales/useTranslation";
import type {TaskCustomFieldDto} from "@/model/be/jinear-core";
import React from "react";
import {LuSquare, LuSquareCheck} from "react-icons/lu";
import {useCustomFieldFiltersOfFilterBar} from "../useCustomFieldFiltersOfFilterBar";

interface CheckboxCustomFieldFilterPickerProps {
    taskCustomField: TaskCustomFieldDto;
    requestClose: () => void;
}

const CheckboxCustomFieldFilterPicker: React.FC<CheckboxCustomFieldFilterPickerProps> = ({taskCustomField, requestClose}) => {
    const {t} = useTranslation();
    const {setFilterOfField} = useCustomFieldFiltersOfFilterBar();
    const {taskCustomFieldId, name} = taskCustomField;
    const pickerElements: IGenericPickerModalElement[] = [
        {id: "checked", label: t("taskCustomFieldValueChecked"), data: true, Icon: <LuSquareCheck/>},
        {id: "unchecked", label: t("taskCustomFieldValueUnchecked"), data: false, Icon: <LuSquare/>}
    ];

    const onPick = ([pickedElement]: IGenericPickerModalElement[]) => {
        setFilterOfField({taskCustomFieldId, booleanValue: pickedElement.data as boolean});
    };

    return (
        <GenericSelectModal
            visible={true}
            title={name}
            modalData={pickerElements}
            onPick={onPick}
            requestClose={requestClose}
        />
    );
};

export default CheckboxCustomFieldFilterPicker;
