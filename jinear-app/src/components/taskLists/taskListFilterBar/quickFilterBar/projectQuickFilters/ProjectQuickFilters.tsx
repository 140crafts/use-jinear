import React, {useState} from "react";
import QuickFilterButtons, {type QuickFilterButtonItem} from "../quickFilterButtons/QuickFilterButtons";
import QuickFilterEditModal from "../quickFilterEditModal/QuickFilterEditModal";
import {useNameOfQuickFilter} from "../useNameOfQuickFilter";
import {useQuickFiltersOfProject} from "../useQuickFiltersOfProject";

const ProjectQuickFilters: React.FC = () => {
    const [editModalVisible, setEditModalVisible] = useState(false);
    const {quickFilters, canEditQuickFilters} = useQuickFiltersOfProject();
    const retrieveNameOfQuickFilter = useNameOfQuickFilter();
    const items: QuickFilterButtonItem[] = quickFilters
        .filter((quickFilter) => !quickFilter.isHidden)
        .map((quickFilter) => ({
            id: quickFilter.taskQuickFilterId,
            name: retrieveNameOfQuickFilter(quickFilter),
            criteria: quickFilter.criteria
        }));

    return (
        <>
            <QuickFilterButtons items={items} onEditClick={canEditQuickFilters ? () => setEditModalVisible(true) : undefined}/>
            {editModalVisible && <QuickFilterEditModal requestClose={() => setEditModalVisible(false)}/>}
        </>
    );
};

export default ProjectQuickFilters;
