import type {TaskCustomFieldDto, TaskCustomFieldOptionDto} from "@/model/be/jinear-core";
import {useAppDispatch} from "@/store";
import {popTaskCustomFieldOptionPickerModal} from "@/store/slice/modalSlice";

interface TaskCustomFieldOptionPickerArguments {
    projectIdOfTask: string;
    taskCustomField: TaskCustomFieldDto;
    pickedOptions: TaskCustomFieldOptionDto[];
    onPickedOptionsChange: (nextPickedOptionsInFieldOrder: TaskCustomFieldOptionDto[]) => void;
}

export const usePopTaskCustomFieldOptionPicker = ({
                                                      projectIdOfTask,
                                                      taskCustomField,
                                                      pickedOptions,
                                                      onPickedOptionsChange
                                                  }: TaskCustomFieldOptionPickerArguments) => {
    const dispatch = useAppDispatch();

    return () => {
        dispatch(popTaskCustomFieldOptionPickerModal({
            visible: true,
            projectIdOfTask,
            taskCustomFieldId: taskCustomField.taskCustomFieldId,
            initiallyPickedOptionIds: pickedOptions.map((option) => option.taskCustomFieldOptionId),
            onSubmitPickedOptions: onPickedOptionsChange
        }));
    };
};
