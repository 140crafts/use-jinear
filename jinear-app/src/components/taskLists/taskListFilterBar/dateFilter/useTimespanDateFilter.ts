import {
    queryStateDateToIsoDateConverter,
    queryStateIsoDateParser,
    useQueryState,
    useSetQueryState
} from "@/hooks/useQueryState";
import {useAppDispatch} from "@/store";
import {closeDatePickerModal, popDatePickerModal} from "@/store/slice/modalSlice";

export type TimespanQueryStateKey = "timespanStart" | "timespanEnd";

export const useTimespanDateFilter = (queryStateKey: TimespanQueryStateKey) => {
    const dispatch = useAppDispatch();
    const setQueryState = useSetQueryState();
    const selectedDate = useQueryState<Date>(queryStateKey, queryStateIsoDateParser);

    const setSelectedDate = (date?: Date | null) => {
        setQueryState(queryStateKey, queryStateDateToIsoDateConverter(date));
    };

    const onDateSelect = (day: Date | null) => {
        setSelectedDate(day);
        dispatch(closeDatePickerModal());
    };

    const popPicker = () => {
        dispatch(
            popDatePickerModal({
                visible: true,
                initialDate: selectedDate ? selectedDate : new Date(),
                onDateChange: onDateSelect
            })
        );
    };

    return {selectedDate, setSelectedDate, popPicker};
};
