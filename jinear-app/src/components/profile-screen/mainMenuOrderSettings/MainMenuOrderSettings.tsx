import Button, {ButtonVariants} from "@/components/button";
import {
    isDefaultMainMenuItemOrder,
    resolveMainMenuItemOrder
} from "@/components/mainFeaturesSideMenu/mainMenuItemOrder";
import useTranslation from "@/locales/useTranslation";
import {persistor, useAppDispatch, useTypedSelector} from "@/store";
import {resetMainMenuItemOrder, selectSavedMainMenuItemOrder} from "@/store/slice/displayPreferenceSlice";
import React from "react";
import styles from "./MainMenuOrderSettings.module.css";

const MainMenuOrderSettings: React.FC = () => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const savedMainMenuItemOrder = useTypedSelector(selectSavedMainMenuItemOrder);
    const orderIsDefault = isDefaultMainMenuItemOrder(resolveMainMenuItemOrder(savedMainMenuItemOrder));

    const resetOrder = () => {
        dispatch(resetMainMenuItemOrder());
        void persistor.flush();
    };

    return (
        <div className={styles.container}>
            <h2>{t("mainMenuOrderSettingsTitle")}</h2>
            <span className={styles.text}>{t("mainMenuOrderSettingsText")}</span>
            <div className={styles.contentContainer}>
                <Button variant={ButtonVariants.filled} disabled={orderIsDefault} onClick={resetOrder}>
                    {t("mainMenuOrderResetButtonLabel")}
                </Button>
            </div>
        </div>
    );
};

export default MainMenuOrderSettings;
