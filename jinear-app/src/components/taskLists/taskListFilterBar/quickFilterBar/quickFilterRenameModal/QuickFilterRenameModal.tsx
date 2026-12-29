import useTranslation from "@/locales/useTranslation";
import type {TaskQuickFilterDto} from "@/model/be/jinear-core";
import {useUpdateQuickFilterNameMutation} from "@/store/api/taskQuickFilterApi";
import React from "react";
import QuickFilterNameModal from "../quickFilterNameModal/QuickFilterNameModal";

interface QuickFilterRenameModalProps {
    quickFilter: TaskQuickFilterDto;
    requestClose: () => void;
}

const QuickFilterRenameModal: React.FC<QuickFilterRenameModalProps> = ({quickFilter, requestClose}) => {
    const {t} = useTranslation();
    const [updateQuickFilterName, {isLoading}] = useUpdateQuickFilterNameMutation();
    const {projectId, taskQuickFilterId, name} = quickFilter;

    const rename = async (newName: string) => {
        const {error} = await updateQuickFilterName({projectId, taskQuickFilterId, taskQuickFilterNameUpdateRequest: {name: newName}});
        if (!error) {
            requestClose();
        }
    };

    return (
        <QuickFilterNameModal
            title={t("quickFilterRename")}
            initialName={name ?? ""}
            isSaving={isLoading}
            onSubmit={rename}
            requestClose={requestClose}
        />
    );
};

export default QuickFilterRenameModal;
