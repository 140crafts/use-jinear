import {useDeleteTaskMediaMutation, useUpdateTaskMediaVisibilityMutation} from "@/api/taskMediaApi";
import useTranslation from "@/locales/useTranslation";
import type {MediaDto} from "@/model/be/jinear-core";
import {closeDialogModal, popDialogModal, popTaskMediaViewerModal} from "@/slice/modalSlice";
import {useAppDispatch} from "@/store";
import {copyTextToClipboard} from "@/util/clipboard";
import {humanReadibleFileSize} from "@/util/FileSizeFormatter";
import type React from "react";
import toast from "react-hot-toast";

export const useTaskMediaActions = (media?: MediaDto) => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const [deleteTaskMedia, {isLoading: isDeleteLoading}] = useDeleteTaskMediaMutation();
    const [updateTaskMediaVisibility, {isLoading: isUpdateVisibilityLoading}] = useUpdateTaskMediaVisibilityMutation();

    const openInViewer = (event?: React.MouseEvent<HTMLElement>) => {
        const opensInNewTab = event && (event.ctrlKey || event.metaKey || event.shiftKey);
        if (!media || opensInNewTab) {
            return;
        }
        event?.preventDefault();
        dispatch(popTaskMediaViewerModal({taskId: media.relatedObjectId, mediaId: media.mediaId, visible: true}));
    };

    const deleteMedia = () => {
        if (media) {
            deleteTaskMedia({taskId: media.relatedObjectId, mediaId: media.mediaId});
            dispatch(closeDialogModal());
        }
    };

    const popAreYouSureModalForDelete = () => {
        dispatch(
            popDialogModal({
                visible: true,
                title: t("taskDetailMediaDeleteMediaAreYouSureTitle"),
                content: t("taskDetailMediaDeleteMediaAreYouSureText"),
                confirmButtonLabel: t("taskDetailMediaDeleteMediaAreYouSureConfirmLabel"),
                onConfirm: deleteMedia
            })
        );
    };

    const toggleVisibility = () => {
        if (media) {
            const nextVisibility = media.visibility == "PRIVATE" ? "PUBLIC" : "PRIVATE";
            updateTaskMediaVisibility({
                taskId: media.relatedObjectId,
                mediaId: media.mediaId,
                mediaVisibilityType: nextVisibility
            });
        }
    };

    const shareFileUrl = async () => {
        if (media) {
            try {
                await navigator.share({
                    title: t("taskDetailMediaShareTitle"),
                    text: `${media.originalName ?? "Shared File"} (${humanReadibleFileSize(media.size)})`,
                    url: media.url
                });
            } catch {
                copyTextToClipboard(media.url);
                toast(t("taskDetailMediaToastUrlCopiedToClipboard"));
            }
        }
    };

    return {
        isDeleteLoading,
        isUpdateVisibilityLoading,
        openInViewer,
        popAreYouSureModalForDelete,
        toggleVisibility,
        shareFileUrl
    };
};
