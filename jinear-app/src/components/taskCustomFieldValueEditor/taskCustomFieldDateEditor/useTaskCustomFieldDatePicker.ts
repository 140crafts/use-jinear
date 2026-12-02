import type {TaskCustomFieldDto} from "@/model/be/jinear-core";
import {useAppDispatch} from "@/store";
import {closeDatePickerModal, popDatePickerModal} from "@/store/slice/modalSlice";
import {format, parseISO} from "date-fns";

const LOCAL_DATE_FORMAT = "yyyy-MM-dd";

interface TaskCustomFieldDatePickerArguments {
    taskCustomField: TaskCustomFieldDto;
    localDateOrNull: string | null;
    onLocalDateChange: (nextLocalDateOrNull: string | null) => void;
}

export const useTaskCustomFieldDatePicker = ({taskCustomField, localDateOrNull, onLocalDateChange}: TaskCustomFieldDatePickerArguments) => {
    const dispatch = useAppDispatch();
    // dateValue is a LocalDate ("yyyy-MM-dd"); new Date() would read it as UTC midnight and show the day before west of UTC.
    const dateInLocalTimeOrNull = localDateOrNull ? parseISO(localDateOrNull) : null;

    const popDatePicker = () => {
        const changePickedDate = (pickedDateOrNull: Date | null) => {
            dispatch(closeDatePickerModal());
            const pickedLocalDateOrNull = pickedDateOrNull ? format(pickedDateOrNull, LOCAL_DATE_FORMAT) : null;
            if (pickedLocalDateOrNull != localDateOrNull) {
                onLocalDateChange(pickedLocalDateOrNull);
            }
        };
        dispatch(popDatePickerModal({
            visible: true,
            title: taskCustomField.name,
            initialDate: dateInLocalTimeOrNull,
            unpickable: !taskCustomField.required,
            onDateChange: changePickedDate
        }));
    };

    return {dateInLocalTimeOrNull, popDatePicker};
};
