import type {TaskCustomFieldDto} from "@/model/be/jinear-core";
import React from "react";
import CheckboxCustomFieldFilterPicker from "../checkboxCustomFieldFilterPicker/CheckboxCustomFieldFilterPicker";
import DateCustomFieldFilterPicker from "../dateCustomFieldFilterPicker/DateCustomFieldFilterPicker";
import NumberCustomFieldFilterPicker from "../numberCustomFieldFilterPicker/NumberCustomFieldFilterPicker";
import SelectCustomFieldFilterPicker from "../selectCustomFieldFilterPicker/SelectCustomFieldFilterPicker";

interface CustomFieldFilterPickerProps {
    taskCustomField: TaskCustomFieldDto;
    requestClose: () => void;
}

const CustomFieldFilterPicker: React.FC<CustomFieldFilterPickerProps> = ({taskCustomField, requestClose}) => {
    switch (taskCustomField.fieldType) {
        case "SELECT":
            return <SelectCustomFieldFilterPicker taskCustomField={taskCustomField} requestClose={requestClose}/>;
        case "CHECKBOX":
            return <CheckboxCustomFieldFilterPicker taskCustomField={taskCustomField} requestClose={requestClose}/>;
        case "NUMBER":
            return <NumberCustomFieldFilterPicker taskCustomField={taskCustomField} requestClose={requestClose}/>;
        case "DATE":
            return <DateCustomFieldFilterPicker taskCustomField={taskCustomField} requestClose={requestClose}/>;
        default:
            return null;
    }
};

export default CustomFieldFilterPicker;
