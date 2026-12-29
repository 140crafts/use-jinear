import React from "react";
import CustomFieldFilterButton from "./customFieldFilterButton/CustomFieldFilterButton";
import CustomFieldFilterPicker from "./customFieldFilterPicker/CustomFieldFilterPicker";
import {useCustomFieldFilterPicker} from "./useCustomFieldFilterPicker";
import {useCustomFieldFiltersOfFilterBar} from "./useCustomFieldFiltersOfFilterBar";

const SelectedCustomFieldFilters: React.FC = () => {
    const {filterableFields, retrieveFilterOfField, removeFilterOfField} = useCustomFieldFiltersOfFilterBar();
    const {popPicker, fieldOfOpenPicker, closePicker} = useCustomFieldFilterPicker();

    return (
        <>
            {filterableFields.map((taskCustomField) => {
                const customFieldFilter = retrieveFilterOfField(taskCustomField.taskCustomFieldId);
                return customFieldFilter && (
                    <CustomFieldFilterButton
                        key={taskCustomField.taskCustomFieldId}
                        taskCustomField={taskCustomField}
                        customFieldFilter={customFieldFilter}
                        popPicker={() => popPicker(taskCustomField)}
                        removeFilter={() => removeFilterOfField(taskCustomField.taskCustomFieldId)}
                    />
                );
            })}
            {fieldOfOpenPicker && <CustomFieldFilterPicker taskCustomField={fieldOfOpenPicker} requestClose={closePicker}/>}
        </>
    );
};

export default SelectedCustomFieldFilters;
