import GenericSelectModal, {
    type IGenericPickerModalElement
} from "@/components/modal/genericSelectModal/GenericSelectModal";
import useTranslation from "@/locales/useTranslation";
import type {TaskCustomFieldDto, TaskCustomFieldOptionDto} from "@/model/be/jinear-core";
import {OPTION_COLOR_WHEN_NONE_IS_SET} from "@/util/taskCustomFieldOptionColors";
import React from "react";
import {useCustomFieldFiltersOfFilterBar} from "../useCustomFieldFiltersOfFilterBar";
import styles from "./SelectCustomFieldFilterPicker.module.css";

interface SelectCustomFieldFilterPickerProps {
    taskCustomField: TaskCustomFieldDto;
    requestClose: () => void;
}

const toPickerElement = (option: TaskCustomFieldOptionDto): IGenericPickerModalElement => ({
    id: option.taskCustomFieldOptionId,
    label: option.label,
    data: option,
    Icon: <span className={styles.colorDot} style={{backgroundColor: `#${option.color ?? OPTION_COLOR_WHEN_NONE_IS_SET}`}}/>
});

const SelectCustomFieldFilterPicker: React.FC<SelectCustomFieldFilterPickerProps> = ({taskCustomField, requestClose}) => {
    const {t} = useTranslation();
    const {retrieveFilterOfField, setFilterOfField, removeFilterOfField} = useCustomFieldFiltersOfFilterBar();
    const {taskCustomFieldId, name, activeOptions} = taskCustomField;
    const options = activeOptions ?? [];
    const selectedOptionIds = retrieveFilterOfField(taskCustomFieldId)?.optionIds ?? [];
    const selectedOptions = options.filter((option) => selectedOptionIds.includes(option.taskCustomFieldOptionId));

    const onPick = (pickedList: IGenericPickerModalElement[]) => {
        const optionIds = pickedList.map((element) => element.id);
        optionIds.length == 0 ? removeFilterOfField(taskCustomFieldId) : setFilterOfField({taskCustomFieldId, optionIds});
    };

    return (
        <GenericSelectModal
            visible={true}
            title={name}
            multiple={true}
            modalData={options.map(toPickerElement)}
            initialSelectionOnMultiple={selectedOptions.map(toPickerElement)}
            onPick={onPick}
            searchable={true}
            searchInputPlaceholder={t("taskCustomFieldOptionPickerSearchPlaceholder")}
            emptyLabel={t("taskCustomFieldOptionPickerFieldHasNoOptions")}
            requestClose={requestClose}
        />
    );
};

export default SelectCustomFieldFilterPicker;
