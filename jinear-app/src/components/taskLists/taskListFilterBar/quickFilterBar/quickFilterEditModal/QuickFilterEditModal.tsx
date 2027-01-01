import Modal from "@/components/modal/modal/Modal";
import {usePointerDragToReorder} from "@/hooks/usePointerDragToReorder";
import useTranslation from "@/locales/useTranslation";
import type {TaskQuickFilterDto} from "@/model/be/jinear-core";
import {useChangeQuickFilterOrderMutation} from "@/store/api/taskQuickFilterApi";
import {changeOrderOfQuickFilter} from "@/util/taskQuickFilterOrder";
import cn from "classnames";
import React, {useState} from "react";
import QuickFilterRenameModal from "../quickFilterRenameModal/QuickFilterRenameModal";
import {useQuickFiltersOfProject} from "../useQuickFiltersOfProject";
import styles from "./QuickFilterEditModal.module.css";
import QuickFilterEditRow from "./quickFilterEditRow/QuickFilterEditRow";
import {useQuickFilterDialogs} from "./useQuickFilterDialogs";

interface QuickFilterEditModalProps {
    requestClose: () => void;
}

const QuickFilterEditModal: React.FC<QuickFilterEditModalProps> = ({requestClose}) => {
    const {t} = useTranslation();
    const {quickFilters} = useQuickFiltersOfProject();
    const {popReplaceCriteriaDialog, popRemoveDialog} = useQuickFilterDialogs();
    const [renamedQuickFilter, setRenamedQuickFilter] = useState<TaskQuickFilterDto | null>(null);
    const [changeQuickFilterOrder] = useChangeQuickFilterOrderMutation();

    // The cache notifies this component one frame after the drop. Without this list, the filter jumps back for that frame.
    const [quickFiltersWhileSaving, setQuickFiltersWhileSaving] = useState<TaskQuickFilterDto[] | null>(null);
    const shownQuickFilters = quickFiltersWhileSaving ?? quickFilters;

    const moveQuickFilter = async (fromIndex: number, toIndex: number) => {
        const {projectId, taskQuickFilterId} = shownQuickFilters[fromIndex];
        const {order: newOrder} = shownQuickFilters[toIndex];
        setQuickFiltersWhileSaving(changeOrderOfQuickFilter(shownQuickFilters, taskQuickFilterId, newOrder));
        await changeQuickFilterOrder({projectId, taskQuickFilterId, newOrder});
        setQuickFiltersWhileSaving(null);
    };

    const {liftedIndex, pointerDragPropsOfItemAt, stopScrollOfListWhileItemIsLifted} = usePointerDragToReorder(moveQuickFilter);

    return (
        <>
            <Modal
                visible={true}
                title={t("quickFilterEditTitle")}
                bodyClass={styles.container}
                hasTitleCloseButton={true}
                requestClose={requestClose}
            >
                <span className={styles.info}>{t("quickFilterEditInfo")}</span>
                <div ref={stopScrollOfListWhileItemIsLifted} className={styles.list}>
                    {shownQuickFilters.map((quickFilter, index) => (
                        <div
                            key={quickFilter.taskQuickFilterId}
                            className={cn(styles.item, {
                                [styles.lifted]: liftedIndex === index,
                                [styles.makingRoomForLiftedItem]: liftedIndex !== null && liftedIndex !== index
                            })}
                            {...pointerDragPropsOfItemAt(index)}
                        >
                            <QuickFilterEditRow
                                quickFilter={quickFilter}
                                onRename={() => setRenamedQuickFilter(quickFilter)}
                                onReplaceCriteria={() => popReplaceCriteriaDialog(quickFilter)}
                                onRemove={() => popRemoveDialog(quickFilter)}
                            />
                        </div>
                    ))}
                </div>
            </Modal>
            {renamedQuickFilter && (
                <QuickFilterRenameModal quickFilter={renamedQuickFilter} requestClose={() => setRenamedQuickFilter(null)}/>
            )}
        </>
    );
};

export default QuickFilterEditModal;
