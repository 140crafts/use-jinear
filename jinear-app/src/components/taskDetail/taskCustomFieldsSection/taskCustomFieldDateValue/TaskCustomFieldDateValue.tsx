import type {TaskCustomFieldDto, TaskCustomFieldValueDto} from "@/model/be/jinear-core";
import useTranslation from "@/locales/useTranslation";
import {useAppDispatch} from "@/store";
import {closeDatePickerModal, popDatePickerModal} from "@/store/slice/modalSlice";
import {format, parseISO} from "date-fns";
import React from "react";
import TaskCustomFieldValueButton from "../taskCustomFieldValueButton/TaskCustomFieldValueButton";
import {usePendingValueUntilTaskReloads} from "../usePendingValueUntilTaskReloads";
import {useSaveOrClearTaskCustomFieldValue} from "../useSaveOrClearTaskCustomFieldValue";

interface TaskCustomFieldDateValueProps {
    taskId: string;
    taskCustomField: TaskCustomFieldDto;
    values: TaskCustomFieldValueDto[];
}

const LOCAL_DATE_FORMAT = "yyyy-MM-dd";

const TaskCustomFieldDateValue: React.FC<TaskCustomFieldDateValueProps> = ({taskId, taskCustomField, values}) => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const {saveOrClearAndReturnSuccess, isSaving} = useSaveOrClearTaskCustomFieldValue({
        taskId,
        taskCustomFieldId: taskCustomField.taskCustomFieldId
    });
    const savedLocalDateOrNull = values[0]?.dateValue ?? null;
    const {shownValue: shownLocalDateOrNull, showPendingValueAndSave} = usePendingValueUntilTaskReloads({
        savedValue: savedLocalDateOrNull,
        savedValueKey: savedLocalDateOrNull ?? ""
    });
    // dateValue is a LocalDate ("yyyy-MM-dd"); new Date() would read it as UTC midnight and show the day before west of UTC.
    const shownDateInLocalTimeOrNull = shownLocalDateOrNull ? parseISO(shownLocalDateOrNull) : null;

    const popDatePicker = () => {
        const savePickedDate = (pickedDateOrNull: Date | null) => {
            dispatch(closeDatePickerModal());
            const pickedLocalDateOrNull = pickedDateOrNull ? format(pickedDateOrNull, LOCAL_DATE_FORMAT) : null;
            if (pickedLocalDateOrNull == shownLocalDateOrNull) {
                return;
            }
            showPendingValueAndSave(pickedLocalDateOrNull, () =>
                saveOrClearAndReturnSuccess(pickedLocalDateOrNull ? {dateValue: pickedLocalDateOrNull} : null)
            );
        };
        dispatch(popDatePickerModal({
            visible: true,
            title: taskCustomField.name,
            initialDate: shownDateInLocalTimeOrNull,
            unpickable: !taskCustomField.required,
            onDateChange: savePickedDate
        }));
    };

    return (
        <TaskCustomFieldValueButton shownValueIsEmpty={shownDateInLocalTimeOrNull == null} disabled={isSaving} onClick={popDatePicker}>
            {shownDateInLocalTimeOrNull && format(shownDateInLocalTimeOrNull, t("dateFormat"))}
        </TaskCustomFieldValueButton>
    );
};

export default TaskCustomFieldDateValue;
