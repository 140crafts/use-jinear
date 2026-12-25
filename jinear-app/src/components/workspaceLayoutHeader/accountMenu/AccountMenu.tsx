import DropdownMenu from "@/components/dropdownMenu/DropdownMenu";
import DropdownMenuItem from "@/components/dropdownMenu/DropdownMenuItem";
import DropdownMenuSeparator from "@/components/dropdownMenu/DropdownMenuSeparator";
import ProfilePhoto from "@/components/profilePhoto";
import {useLogoutDialog} from "@/hooks/useLogoutDialog";
import useTranslation from "@/locales/useTranslation";
import {selectCurrentAccount} from "@/store/slice/accountSlice";
import {
    popAccountProfileModal,
    popInstallPwaInstructionsModal,
    popThemePickerModal,
    popWhatsNewModal
} from "@/store/slice/modalSlice";
import {useAppDispatch, useTypedSelector} from "@/store";
import isPwa from "@/util/pwaHelper";
import React from "react";
import {LuCircleHelp, LuLogOut, LuMonitorDown, LuSwatchBook, LuUser} from "react-icons/lu";
import styles from "./AccountMenu.module.css";

const AccountMenu: React.FC = () => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const currentAccount = useTypedSelector(selectCurrentAccount);
    const {popLogoutDialog} = useLogoutDialog();

    const trigger = currentAccount ? (
        <ProfilePhoto
            boringAvatarKey={currentAccount.accountId}
            url={currentAccount.profilePicture?.url}
            wrapperClassName={styles.photo}
        />
    ) : <LuUser/>;

    return (
        <DropdownMenu
            label={t("accountMenuLabel")}
            trigger={trigger}
            triggerClassName={styles.trigger}
            shortcut="accountMenu"
            align="right"
        >
            <DropdownMenuItem
                icon={<LuUser/>}
                label={t("accountProfileModalTitle")}
                onSelect={() => dispatch(popAccountProfileModal())}
            />
            <DropdownMenuItem
                icon={<LuSwatchBook/>}
                label={t("themePickerOpenButtonTitle")}
                onSelect={() => dispatch(popThemePickerModal())}
            />
            <DropdownMenuItem
                icon={<LuCircleHelp/>}
                label={t("whatsNewButtonLabel")}
                shortcut="whatsNew"
                onSelect={() => dispatch(popWhatsNewModal())}
            />
            {!isPwa() && (
                <DropdownMenuItem
                    icon={<LuMonitorDown/>}
                    label={t("installModalInstallButton")}
                    onSelect={() => dispatch(popInstallPwaInstructionsModal())}
                />
            )}
            <DropdownMenuSeparator/>
            <DropdownMenuItem
                icon={<LuLogOut/>}
                label={t("sideMenuFooterLogout")}
                onSelect={popLogoutDialog}
            />
        </DropdownMenu>
    );
};

export default AccountMenu;
