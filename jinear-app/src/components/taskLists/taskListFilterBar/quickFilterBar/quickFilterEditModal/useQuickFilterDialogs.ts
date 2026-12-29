import useTranslation from "@/locales/useTranslation";
import type {TaskQuickFilterDto} from "@/model/be/jinear-core";
import {useAppDispatch} from "@/store";
import {useRemoveQuickFilterMutation, useReplaceQuickFilterCriteriaMutation} from "@/store/api/taskQuickFilterApi";
import {closeDialogModal, popDialogModal} from "@/store/slice/modalSlice";
import {retrieveAccountCriteriaThatFollowTheUser, useCriteriaOfSelectedFilters} from "../useCriteriaOfSelectedFilters";

export const useQuickFilterDialogs = () => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const [replaceQuickFilterCriteria] = useReplaceQuickFilterCriteriaMutation();
    const [removeQuickFilter] = useRemoveQuickFilterMutation();
    const {retrieveCriteriaOfSelectedFilters} = useCriteriaOfSelectedFilters();

    const popReplaceCriteriaDialog = ({projectId, taskQuickFilterId, name, criteria}: TaskQuickFilterDto) => {
        const taskQuickFilterCriteriaRequest = retrieveCriteriaOfSelectedFilters(retrieveAccountCriteriaThatFollowTheUser(criteria));
        dispatch(popDialogModal({
            visible: true,
            title: t("quickFilterReplaceCriteriaTitle").replace("${name}", () => name ?? ""),
            content: t("quickFilterReplaceCriteriaText").replace("${name}", () => name ?? ""),
            confirmButtonLabel: t("quickFilterReplaceCriteriaConfirm"),
            onConfirm: () => {
                replaceQuickFilterCriteria({projectId, taskQuickFilterId, taskQuickFilterCriteriaRequest});
                dispatch(closeDialogModal());
            }
        }));
    };

    const popRemoveDialog = ({projectId, taskQuickFilterId, name}: TaskQuickFilterDto) => {
        dispatch(popDialogModal({
            visible: true,
            title: t("quickFilterRemoveTitle").replace("${name}", () => name ?? ""),
            content: t("quickFilterRemoveText"),
            confirmButtonLabel: t("quickFilterRemove"),
            onConfirm: () => {
                removeQuickFilter({projectId, taskQuickFilterId});
                dispatch(closeDialogModal());
            }
        }));
    };

    return {popReplaceCriteriaDialog, popRemoveDialog};
};
