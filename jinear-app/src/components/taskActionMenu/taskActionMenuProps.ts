import type {DropdownMenuAnchor} from "@/components/dropdownMenu/DropdownMenuPanel";
import type {TaskDto} from "@/model/be/jinear-core";

export interface TaskActionMenuProps {
    task: TaskDto;
    anchor: DropdownMenuAnchor;
    onClose: () => void;
}
