import {persistor, useAppDispatch, useTypedSelector} from "@/store";
import {
    changeMainMenuOrder,
    DEFAULT_MAIN_MENU_ORDER,
    resetMainMenuOrder,
    selectSavedMainMenuOrder
} from "@/slice/displayPreferenceSlice";
import {useMemo} from "react";

export const useMainMenuOrder = () => {
    const dispatch = useAppDispatch();
    const savedMainMenuOrder = useTypedSelector(selectSavedMainMenuOrder);

    const mainMenuOrder = useMemo(() => {
        const knownSavedMainMenuItems = (savedMainMenuOrder ?? []).filter((mainMenuItem) => DEFAULT_MAIN_MENU_ORDER.includes(mainMenuItem));
        const savedOrderWithMissingItemsInDefaultPlace = [...knownSavedMainMenuItems];
        DEFAULT_MAIN_MENU_ORDER.forEach((mainMenuItem, defaultIndex) => {
            if (!savedOrderWithMissingItemsInDefaultPlace.includes(mainMenuItem)) {
                savedOrderWithMissingItemsInDefaultPlace.splice(defaultIndex, 0, mainMenuItem);
            }
        });
        return savedOrderWithMissingItemsInDefaultPlace;
    }, [savedMainMenuOrder]);

    const isDefaultMainMenuOrder = mainMenuOrder.every((mainMenuItem, index) => mainMenuItem == DEFAULT_MAIN_MENU_ORDER[index]);

    const moveMainMenuItem = (fromIndex: number, toIndex: number) => {
        if (fromIndex == toIndex || toIndex < 0 || toIndex >= mainMenuOrder.length) {
            return;
        }
        const changedMainMenuOrder = [...mainMenuOrder];
        const [movedMainMenuItem] = changedMainMenuOrder.splice(fromIndex, 1);
        changedMainMenuOrder.splice(toIndex, 0, movedMainMenuItem);
        dispatch(changeMainMenuOrder(changedMainMenuOrder));
        void persistor.flush();
    };

    const resetToDefaultMainMenuOrder = () => {
        dispatch(resetMainMenuOrder());
        void persistor.flush();
    };

    return {mainMenuOrder, isDefaultMainMenuOrder, moveMainMenuItem, resetToDefaultMainMenuOrder};
};
