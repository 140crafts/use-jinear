import {
    useDeleteMaterialPermanentlyMutation,
    useMoveToFolderMutation,
    useRenameMaterialMutation
} from "@/api/materialOperationApi";
import type {MaterialDto, WorkspaceDto} from "@/be/jinear-core";
import {useCdFolder, useResetList} from "@/components/workspaceFilesPage/context/MaterialViewContext";
import useWidthLimit, {MOBILE_LAYOUT_BREAKPOINT} from "@/hooks/useWidthLimit";
import {useWorkspaceRoleIsAdminOrOwner} from "@/hooks/useWorkspaceRoleIsAdminOrOwner";
import useTranslation from "@/locals/useTranslation";
import {selectCurrentAccountId} from "@/slice/accountSlice";
import {
    closeBasicTextInputModal,
    closeDialogModal,
    popBasicTextInputModal,
    popDialogModal,
    popMaterialAccessModal,
    popMaterialFolderPickerModal
} from "@/slice/modalSlice";
import {useAppDispatch, useTypedSelector} from "@/store";
import {copyTextToClipboard} from "@/util/clipboard";
import {API_ROOT, HOST} from "@/util/constants";
import toast from "react-hot-toast";

export const useMaterialActions = (material: MaterialDto, workspace: WorkspaceDto) => {
    const dispatch = useAppDispatch();
    const {t} = useTranslation();
    const currentAccountId = useTypedSelector(selectCurrentAccountId);
    const isCurrAccWorkspaceAdminOrOwner = useWorkspaceRoleIsAdminOrOwner({workspaceId: material.workspaceId});
    const hasUpdatePermission = material.ownerId == currentAccountId || isCurrAccWorkspaceAdminOrOwner;
    const isMobile = useWidthLimit({limit: MOBILE_LAYOUT_BREAKPOINT});
    const cdFolder = useCdFolder();
    const resetList = useResetList();
    const [moveToFolder, {}] = useMoveToFolderMutation();
    const [renameMaterial, {}] = useRenameMaterialMutation();
    const [permanentlyDeleteMaterial, {}] = useDeleteMaterialPermanentlyMutation();

    const open = () => {
        if (material.materialType == "FOLDER") {
            cdFolder(material.materialId);
        } else if (material.materialType == "FILE") {
            window.open(`${API_ROOT}v1/material/media/${material.materialId}`, isMobile ? undefined : "_blank");
        }
    };

    const rename = (newName: string) => {
        dispatch(closeBasicTextInputModal());
        renameMaterial({body: {materialId: material.materialId, newName}, onFulfilled: resetList});
    };

    const popFolderPicker = () => {
        const onPick = (pickedMaterialId?: string) => {
            const body = {materialId: material.materialId, parentMaterialId: pickedMaterialId};
            moveToFolder({
                body,
                onFulfilled: resetList
            });
        };
        dispatch(popMaterialFolderPickerModal({
            workspaceId: material.workspaceId,
            title: t("materialFolderPickerModalMoveTitle"),
            onPick,
            visible: true
        }));
    };

    const popChangeNameModal = () => {
        dispatch(
            popBasicTextInputModal({
                visible: true,
                title: t("renameMaterialModalTitle"),
                infoText: t("renameMaterialModalText"),
                onSubmit: rename,
                initialText: material.name
            })
        );
    };

    const deletePermanently = () => {
        resetList();
        permanentlyDeleteMaterial({materialId: material.materialId});
        dispatch(closeDialogModal());
    };

    const popAreYouSureModalForPermanentlyDelete = () => {
        dispatch(
            popDialogModal({
                visible: true,
                title: t("materialPermanentlyDeleteAreYouSureTitle"),
                content: t("materialPermanentlyDeleteAreYouSureText"),
                confirmButtonLabel: t("materialPermanentlyDeleteAreYouSureConfirmLabel"),
                onConfirm: deletePermanently
            })
        );
    };

    const popAccessModal = () => {
        dispatch(popMaterialAccessModal({materialId: material.materialId, visible: true, resetList}));
    };

    const copyMediaLink = () => {
        if (material.materialType == "FILE") {
            copyTextToClipboard(`${API_ROOT}v1/material/media/${material.materialId}`);
        } else if (material.materialType == "FOLDER") {
            copyTextToClipboard(`${HOST}/${workspace.username}/files?parentMaterialId=${material.materialId}`);
        }
        toast(t("materialRowCopyLinkCopiedToast"));
    };

    return {
        hasUpdatePermission,
        open,
        copyMediaLink,
        popAccessModal,
        popChangeNameModal,
        popFolderPicker,
        popAreYouSureModalForPermanentlyDelete
    };
};
