import {persistor, useAppDispatch, useTypedSelector} from "@/store";
import {changeMainMenuOrder, DEFAULT_MAIN_MENU_ORDER, type MainMenuItem, selectSavedMainMenuOrder} from "@/slice/displayPreferenceSlice";
import {useMemo} from "react";

export const useMainMenuOrder = (hiddenMainMenuItem?: MainMenuItem) => {
    const dispatch = useAppDispatch();
    const savedMainMenuOrder = useTypedSelector(selectSavedMainMenuOrder);

    const fullMainMenuOrder = useMemo(() => {
        const knownSavedMainMenuItems = (savedMainMenuOrder ?? []).filter((mainMenuItem) => DEFAULT_MAIN_MENU_ORDER.includes(mainMenuItem));
        const savedOrderWithMissingItemsInDefaultPlace = [...knownSavedMainMenuItems];
        DEFAULT_MAIN_MENU_ORDER.forEach((mainMenuItem, defaultIndex) => {
            if (!savedOrderWithMissingItemsInDefaultPlace.includes(mainMenuItem)) {
                savedOrderWithMissingItemsInDefaultPlace.splice(defaultIndex, 0, mainMenuItem);
            }
        });
        return savedOrderWithMissingItemsInDefaultPlace;
    }, [savedMainMenuOrder]);

    const mainMenuOrder = fullMainMenuOrder.filter((mainMenuItem) => mainMenuItem != hiddenMainMenuItem);

    const moveMainMenuItem = (fromIndex: number, toIndex: number) => {
        if (fromIndex == toIndex || toIndex < 0 || toIndex >= mainMenuOrder.length) {
            return;
        }
        const changedMainMenuOrder = [...mainMenuOrder];
        const [movedMainMenuItem] = changedMainMenuOrder.splice(fromIndex, 1);
        changedMainMenuOrder.splice(toIndex, 0, movedMainMenuItem);
        if (hiddenMainMenuItem) {
            changedMainMenuOrder.splice(fullMainMenuOrder.indexOf(hiddenMainMenuItem), 0, hiddenMainMenuItem);
        }
        dispatch(changeMainMenuOrder(changedMainMenuOrder));
        void persistor.flush();
    };

    return {mainMenuOrder, moveMainMenuItem};
};
