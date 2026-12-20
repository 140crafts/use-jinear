import type {PickedIconAndColor} from "@/model/app/store/modal/modalState";
import useTranslation from "@/locales/useTranslation";
import {
    closeIconAndColorPickerModal,
    selectIconAndColorPickerModalIconShownWhenNoIconIsPicked,
    selectIconAndColorPickerModalInitiallyPickedHexColorWithoutHash,
    selectIconAndColorPickerModalInitiallyPickedIcon,
    selectIconAndColorPickerModalOnSubmitPickedIconAndColor,
    selectIconAndColorPickerModalScaleOfIconsFromIconMap,
    selectIconAndColorPickerModalVisible
} from "@/store/slice/modalSlice";
import {useAppDispatch, useTypedSelector} from "@/store";
import React from "react";
import Modal from "../modal/Modal";
import IconAndColorPicker from "./iconAndColorPicker/IconAndColorPicker";
import styles from "./IconAndColorPickerModal.module.css";

const IconAndColorPickerModal: React.FC = () => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const visible = useTypedSelector(selectIconAndColorPickerModalVisible);
    const initiallyPickedIcon = useTypedSelector(selectIconAndColorPickerModalInitiallyPickedIcon);
    const initiallyPickedHexColorWithoutHash = useTypedSelector(selectIconAndColorPickerModalInitiallyPickedHexColorWithoutHash);
    const iconShownWhenNoIconIsPicked = useTypedSelector(selectIconAndColorPickerModalIconShownWhenNoIconIsPicked);
    const scaleOfIconsFromIconMap = useTypedSelector(selectIconAndColorPickerModalScaleOfIconsFromIconMap);
    const onSubmitPickedIconAndColor = useTypedSelector(selectIconAndColorPickerModalOnSubmitPickedIconAndColor);

    const close = () => {
        dispatch(closeIconAndColorPickerModal());
    };

    const submitPickedIconAndColorAndClose = (pickedIconAndColor: PickedIconAndColor) => {
        onSubmitPickedIconAndColor?.(pickedIconAndColor);
        close();
    };

    return (
        <Modal
            visible={visible}
            title={t("iconAndColorPickerModalTitle")}
            bodyClass={styles.container}
            hasTitleCloseButton={true}
            requestClose={close}
            height={"height-medium-or-full"}
        >
            {visible && iconShownWhenNoIconIsPicked && (
                <IconAndColorPicker
                    initiallyPickedIcon={initiallyPickedIcon ?? null}
                    initiallyPickedHexColorWithoutHash={initiallyPickedHexColorWithoutHash?.toLowerCase() ?? null}
                    iconShownWhenNoIconIsPicked={iconShownWhenNoIconIsPicked}
                    scaleOfIconsFromIconMap={scaleOfIconsFromIconMap}
                    submitPickedIconAndColorAndClose={submitPickedIconAndColorAndClose}
                    close={close}
                />
            )}
        </Modal>
    );
};

export default IconAndColorPickerModal;
