import type {DropdownMenuAnchor} from "@/components/dropdownMenu/DropdownMenuPanel";
import type {TaskDto} from "@/model/be/jinear-core";

export interface TaskActionMenuProps {
    tasks: TaskDto[];
    anchor: DropdownMenuAnchor;
    onClose: () => void;
}
