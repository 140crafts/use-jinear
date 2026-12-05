import type {TaskCustomFieldDto} from "@/model/be/jinear-core";
import useTranslation from "@/locales/useTranslation";
import {useAppDispatch} from "@/store";
import {scopeOfTaskCustomField, useRemoveCustomFieldAndItsValuesMutation} from "@/store/api/taskCustomFieldApi";
import {closeDialogModal, popDialogModal} from "@/store/slice/modalSlice";

export const usePopRemoveTaskCustomFieldDialog = () => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const [removeCustomFieldAndItsValues] = useRemoveCustomFieldAndItsValuesMutation();

    const removeFieldAndItsValues = (taskCustomField: TaskCustomFieldDto) => {
        removeCustomFieldAndItsValues({
            taskCustomFieldScope: scopeOfTaskCustomField(taskCustomField),
            taskCustomFieldId: taskCustomField.taskCustomFieldId
        });
        dispatch(closeDialogModal());
    };

    return (taskCustomField: TaskCustomFieldDto) => {
        dispatch(
            popDialogModal({
                visible: true,
                title: t("taskCustomFieldRemoveAreYouSureTitle").replace("${name}", taskCustomField.name),
                content: t("taskCustomFieldRemoveAreYouSureText"),
                confirmButtonLabel: t("taskCustomFieldRemoveAreYouSureConfirmLabel"),
                onConfirm: () => removeFieldAndItsValues(taskCustomField)
            })
        );
    };
};
