import type {TaskQuickFilterDto} from "@/model/be/jinear-core";
import {retrieveOrderAfterMove} from "./orderAfterMove";

export const changeOrderOfQuickFilter = (quickFilters: TaskQuickFilterDto[], taskQuickFilterId: string, newOrder: number): TaskQuickFilterDto[] => {
    const movedQuickFilter = quickFilters.find((quickFilter) => quickFilter.taskQuickFilterId == taskQuickFilterId);
    if (!movedQuickFilter) {
        return quickFilters;
    }
    return quickFilters
        .map((quickFilter) => ({
            ...quickFilter,
            order: retrieveOrderAfterMove(quickFilter.order, movedQuickFilter.order, newOrder)
        }))
        .sort((left, right) => left.order - right.order);
};
