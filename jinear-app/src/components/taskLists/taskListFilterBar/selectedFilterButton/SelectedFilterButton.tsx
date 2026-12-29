import {useSetQueryState} from "@/hooks/useQueryState";
import React from "react";
import RemovableFilterButton from "../removableFilterButton/RemovableFilterButton";

interface SelectedFilterButtonProps {
    queryStateKey: string;
    popPicker: () => void;
    children: React.ReactNode;
}

const SelectedFilterButton: React.FC<SelectedFilterButtonProps> = ({queryStateKey, popPicker, children}) => {
    const setQueryState = useSetQueryState();

    return (
        <RemovableFilterButton popPicker={popPicker} removeFilter={() => setQueryState(queryStateKey, undefined)}>
            {children}
        </RemovableFilterButton>
    );
};

export default SelectedFilterButton;
