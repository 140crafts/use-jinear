import {anchorOfTrigger} from "@/components/dropdownMenu/DropdownMenuPanel";
import type {TaskActionMenuType} from "@/model/app/store/modal/modalState";
import type {TaskDto} from "@/model/be/jinear-core";
import {useAppDispatch} from "@/store";
import {popTaskActionMenu} from "@/store/slice/modalSlice";
import type React from "react";

export const useOpenTaskActionMenu = (task: TaskDto, menuType: TaskActionMenuType) => {
    const dispatch = useAppDispatch();

    return (event: React.MouseEvent<HTMLElement>) => {
        dispatch(popTaskActionMenu({visible: true, menuType, tasks: [task], anchor: anchorOfTrigger(event.currentTarget)}));
    };
};
