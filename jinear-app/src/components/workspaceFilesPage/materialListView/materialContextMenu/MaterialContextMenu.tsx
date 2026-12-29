import type {MaterialDto, WorkspaceDto} from "@/be/jinear-core";
import DropdownMenuItem from "@/components/dropdownMenu/DropdownMenuItem";
import DropdownMenuPanel, {type DropdownMenuAnchor} from "@/components/dropdownMenu/DropdownMenuPanel";
import DropdownMenuSeparator from "@/components/dropdownMenu/DropdownMenuSeparator";
import {useMaterialActions} from "@/components/workspaceFilesPage/materialListView/useMaterialActions";
import useTranslation from "@/locals/useTranslation";
import React from "react";
import {LuExternalLink, LuFolderInput, LuFolderOpen, LuLink, LuTextCursorInput, LuTrash, LuUserPlus} from "react-icons/lu";

interface MaterialContextMenuProps {
    material: MaterialDto;
    workspace: WorkspaceDto;
    anchor: DropdownMenuAnchor;
    onClose: () => void;
}

const MaterialContextMenu: React.FC<MaterialContextMenuProps> = ({material, workspace, anchor, onClose}) => {
    const {t} = useTranslation();
    const {
        hasUpdatePermission,
        open,
        copyMediaLink,
        popAccessModal,
        popChangeNameModal,
        popFolderPicker,
        popAreYouSureModalForPermanentlyDelete
    } = useMaterialActions(material, workspace);

    return (
        <DropdownMenuPanel label={material.name} anchor={anchor} onClose={onClose}>
            <DropdownMenuItem
                icon={material.materialType == "FOLDER" ? <LuFolderOpen/> : <LuExternalLink/>}
                label={t("materialContextMenuOpen")}
                onSelect={open}
            />
            <DropdownMenuItem icon={<LuLink/>} label={t("materialRowCopyLinkButtonTooltip")} onSelect={copyMediaLink}/>
            {hasUpdatePermission && (
                <>
                    <DropdownMenuSeparator/>
                    <DropdownMenuItem icon={<LuUserPlus/>} label={t("materialRowChangeAccessButtonTooltip")} onSelect={popAccessModal}/>
                    <DropdownMenuItem icon={<LuTextCursorInput/>} label={t("materialRowChangeNameButtonTooltip")} onSelect={popChangeNameModal}/>
                    <DropdownMenuItem icon={<LuFolderInput/>} label={t("materialRowMoveButtonTooltip")} onSelect={popFolderPicker}/>
                    <DropdownMenuSeparator/>
                    <DropdownMenuItem
                        icon={<LuTrash/>}
                        label={t("materialRowDeleteButtonTooltip")}
                        onSelect={popAreYouSureModalForPermanentlyDelete}
                    />
                </>
            )}
        </DropdownMenuPanel>
    );
};

export default MaterialContextMenu;
