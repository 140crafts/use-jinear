import type {TaskCustomFieldDto, TaskCustomFieldOptionDto} from "@/model/be/jinear-core";
import {useAppDispatch} from "@/store";
import {popTaskCustomFieldOptionPickerModal} from "@/store/slice/modalSlice";

interface TaskCustomFieldOptionPickerArguments {
    teamIdOfTask: string;
    taskCustomField: TaskCustomFieldDto;
    pickedOptions: TaskCustomFieldOptionDto[];
    onPickedOptionsChange: (nextPickedOptionsInFieldOrder: TaskCustomFieldOptionDto[]) => void;
}

export const usePopTaskCustomFieldOptionPicker = ({
                                                      teamIdOfTask,
                                                      taskCustomField,
                                                      pickedOptions,
                                                      onPickedOptionsChange
                                                  }: TaskCustomFieldOptionPickerArguments) => {
    const dispatch = useAppDispatch();

    return () => {
        dispatch(popTaskCustomFieldOptionPickerModal({
            visible: true,
            teamIdOfTask,
            taskCustomFieldId: taskCustomField.taskCustomFieldId,
            initiallyPickedOptionIds: pickedOptions.map((option) => option.taskCustomFieldOptionId),
            onSubmitPickedOptions: onPickedOptionsChange
        }));
    };
};
