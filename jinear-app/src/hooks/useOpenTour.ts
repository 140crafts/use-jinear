import useTranslation from "@/locales/useTranslation";
import {popTourModal} from "@/store/slice/modalSlice";
import {useAppDispatch} from "@/store";
import Logger from "@/util/logger";
import {fetchTourManifest} from "@/util/tourManifest";
import {useState} from "react";
import {toast} from "react-hot-toast";

const logger = Logger("useOpenTour");

export const useOpenTour = (onTourOpened?: () => void) => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const [isTourLoading, setIsTourLoading] = useState<boolean>(false);

    const openTour = async () => {
        if (isTourLoading) {
            return;
        }
        setIsTourLoading(true);
        try {
            const manifest = await fetchTourManifest();
            dispatch(popTourModal({manifest}));
            onTourOpened?.();
        } catch (error) {
            logger.error({message: "The tour could not be loaded.", error});
            toast(t("tourLoadFailedToast"));
        } finally {
            setIsTourLoading(false);
        }
    };

    return {openTour, isTourLoading};
};
