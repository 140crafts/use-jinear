import useTranslation from "@/locales/useTranslation";
import {useLogoutMutation} from "@/store/api/authApi";
import {popDialogModal, resetModals} from "@/store/slice/modalSlice";
import {selectPendingDraftsMap} from "@/store/slice/noteDraftsSlice";
import {performLogoutCleanup, useAppDispatch, useTypedSelector} from "@/store";
import Logger from "@/util/logger";

const logger = Logger("useLogoutDialog");

export const useLogoutDialog = () => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const pendingDrafts = useTypedSelector(selectPendingDraftsMap);
    const [logoutCall, {isLoading: isLogoutLoading}] = useLogoutMutation();

    const logout = async () => {
        dispatch(resetModals());
        try {
            await logoutCall().unwrap();
        } catch (error) {
            logger.error({message: "Logout call failed", error});
        }
        await performLogoutCleanup(dispatch);
    };

    const popLogoutDialog = () => {
        // Pending drafts live only in this device's IndexedDB, so logging out destroys them.
        const pendingCount = Object.keys(pendingDrafts).length;
        const warning = pendingCount == 0
            ? undefined
            : `${t("logoutAreYouSureText")}<br/><br/>${t("logoutPendingDraftsWarning").replace("${count}", `${pendingCount}`)}`;
        dispatch(
            popDialogModal({
                visible: true,
                title: t("logoutAreYouSureTitle"),
                content: t("logoutAreYouSureText"),
                htmlContent: warning,
                confirmButtonLabel: t("logoutAreYouSureConfirmLabel"),
                onConfirm: logout
            })
        );
    };

    return {popLogoutDialog, isLogoutLoading};
};
