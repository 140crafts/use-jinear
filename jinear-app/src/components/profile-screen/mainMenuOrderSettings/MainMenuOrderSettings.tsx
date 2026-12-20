import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import MainMenuItemContent from "@/components/mainFeaturesSideMenu/mainMenuItemContent/MainMenuItemContent";
import {useMainMenuOrder} from "@/hooks/useMainMenuOrder";
import useTranslation from "@/locales/useTranslation";
import React from "react";
import {IoCaretDown, IoCaretUp} from "react-icons/io5";
import styles from "./MainMenuOrderSettings.module.css";

const MainMenuOrderSettings: React.FC = () => {
    const {t} = useTranslation();
    const {mainMenuOrder, isDefaultMainMenuOrder, moveMainMenuItem, resetToDefaultMainMenuOrder} = useMainMenuOrder();

    return (
        <div className={styles.container}>
            <h2>{t("mainMenuOrderSettingsTitle")}</h2>
            <span className={styles.text}>{t("mainMenuOrderSettingsText")}</span>
            <div className={styles.itemList}>
                {mainMenuOrder.map((mainMenuItem, index) => (
                    <div key={mainMenuItem} className={styles.item}>
                        <div className={styles.itemLabel}>
                            <MainMenuItemContent mainMenuItem={mainMenuItem} iconClassName={styles.itemIcon}/>
                        </div>
                        <Button
                            heightVariant={ButtonHeight.short}
                            variant={ButtonVariants.hoverFilled2}
                            disabled={index == mainMenuOrder.length - 1}
                            data-tooltip-right={t("mainMenuOrderMoveDownTooltip")}
                            onClick={() => moveMainMenuItem(index, index + 1)}
                        >
                            <IoCaretDown/>
                        </Button>
                        <Button
                            heightVariant={ButtonHeight.short}
                            variant={ButtonVariants.hoverFilled2}
                            disabled={index == 0}
                            data-tooltip-right={t("mainMenuOrderMoveUpTooltip")}
                            onClick={() => moveMainMenuItem(index, index - 1)}
                        >
                            <IoCaretUp/>
                        </Button>
                    </div>
                ))}
            </div>
            <div className={styles.contentContainer}>
                <Button variant={ButtonVariants.filled} disabled={isDefaultMainMenuOrder} onClick={resetToDefaultMainMenuOrder}>
                    {t("mainMenuOrderResetButtonLabel")}
                </Button>
            </div>
        </div>
    );
};

export default MainMenuOrderSettings;
