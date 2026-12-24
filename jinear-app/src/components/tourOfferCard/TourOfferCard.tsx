import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import {useOpenTour} from "@/hooks/useOpenTour";
import useTranslation from "@/locales/useTranslation";
import {useUpdateTourStateMutation} from "@/store/api/accountFlagApi";
import {selectCurrentAccount} from "@/store/slice/accountSlice";
import {useTypedSelector} from "@/store";
import {tourStateOf} from "@/util/accountTourState";
import React, {useState} from "react";
import {toast} from "react-hot-toast";
import {LuX} from "react-icons/lu";
import styles from "./TourOfferCard.module.scss";

const TourOfferCard: React.FC = () => {
    const {t} = useTranslation();
    const currentAccount = useTypedSelector(selectCurrentAccount);
    const [isDismissed, setIsDismissed] = useState<boolean>(false);
    const [updateTourState] = useUpdateTourStateMutation();
    const {openTour, isTourLoading} = useOpenTour();

    const dismiss = () => {
        setIsDismissed(true);
        updateTourState({tourState: "SKIPPED"});
        toast(t("tourOfferCardDismissedToast"));
    };

    if (!currentAccount || isDismissed || tourStateOf(currentAccount) != "WAITING") {
        return null;
    }

    return (
        <aside className={styles.container} aria-labelledby="tour-offer-card-title">
            <div className={styles.header}>
                <h3 id="tour-offer-card-title">{t("tourOfferCardTitle")}</h3>
                <Button
                    className={styles.dismissButton}
                    heightVariant={ButtonHeight.short}
                    title={t("tourOfferCardDismissButton")}
                    onClick={dismiss}
                >
                    <LuX/>
                </Button>
            </div>
            <span className={styles.text}>{t("tourOfferCardText")}</span>
            <Button
                className={styles.openButton}
                heightVariant={ButtonHeight.mid}
                variant={ButtonVariants.filled}
                loading={isTourLoading}
                onClick={openTour}
            >
                {t("tourOfferCardOpenButton")}
            </Button>
        </aside>
    );
};

export default TourOfferCard;
