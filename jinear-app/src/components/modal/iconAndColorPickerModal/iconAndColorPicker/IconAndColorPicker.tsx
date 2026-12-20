import Button, {ButtonHeight, ButtonVariants} from "@/components/button";
import CustomIcon from "@/components/customIcon/CustomIcon";
import {ICONS_IN_ICON_MAP_ORDER} from "@/components/customIcon/iconMap";
import GradientLine from "@/components/gradientLine/GradientLine";
import useTranslation from "@/locales/useTranslation";
import type {PickedIconAndColor} from "@/model/app/store/modal/modalState";
import type {AppIconEnumType} from "@/model/be/jinear-core";
import {
    CUSTOM_COLOR_INPUT_HEX_COLOR_WITHOUT_HASH_WHEN_NO_CUSTOM_COLOR_IS_PICKED,
    CUSTOM_ICON_PRESET_HEX_COLORS_WITHOUT_HASH
} from "@/util/customIconColors";
import cn from "classnames";
import React, {type ChangeEvent, type KeyboardEvent, useState} from "react";
import type {IconType} from "react-icons/lib";
import styles from "./IconAndColorPicker.module.css";

interface IconAndColorPickerProps {
    initiallyPickedIcon: AppIconEnumType | null;
    initiallyPickedHexColorWithoutHash: string | null;
    iconShownWhenNoIconIsPicked: IconType;
    scaleOfIconsFromIconMap?: number;
    submitPickedIconAndColorAndClose: (pickedIconAndColor: PickedIconAndColor) => void;
    close: () => void;
}

const ICON_SIZE = 18;

const readableNameOfIcon = (icon: AppIconEnumType) => icon.toLowerCase().replaceAll("_", " ");

const wordsOfSearchText = (searchText: string) => searchText.toLowerCase().split(" ").filter((word) => word.length != 0);

const IconAndColorPicker: React.FC<IconAndColorPickerProps> = ({
                                                                   initiallyPickedIcon,
                                                                   initiallyPickedHexColorWithoutHash,
                                                                   iconShownWhenNoIconIsPicked,
                                                                   scaleOfIconsFromIconMap,
                                                                   submitPickedIconAndColorAndClose,
                                                                   close
                                                               }) => {
    const {t} = useTranslation();
    const [searchText, setSearchText] = useState("");
    const [pickedIcon, setPickedIcon] = useState<AppIconEnumType | null>(initiallyPickedIcon);
    const [pickedHexColorWithoutHash, setPickedHexColorWithoutHash] = useState<string | null>(initiallyPickedHexColorWithoutHash);

    const searchedWords = wordsOfSearchText(searchText);
    const iconsMatchingSearch = ICONS_IN_ICON_MAP_ORDER.filter((icon) => {
        const readableName = readableNameOfIcon(icon);
        return searchedWords.every((searchedWord) => readableName.includes(searchedWord));
    });
    const defaultIconCellIsVisible = searchedWords.length == 0;
    const pickedColorIsCustom = pickedHexColorWithoutHash != null
        && !CUSTOM_ICON_PRESET_HEX_COLORS_WITHOUT_HASH.includes(pickedHexColorWithoutHash);
    const customColorInputHexColorWithoutHash = pickedColorIsCustom
        ? pickedHexColorWithoutHash
        : CUSTOM_COLOR_INPUT_HEX_COLOR_WITHOUT_HASH_WHEN_NO_CUSTOM_COLOR_IS_PICKED;

    const submitIfChangedAndClose = () => {
        if (pickedIcon == initiallyPickedIcon && pickedHexColorWithoutHash == initiallyPickedHexColorWithoutHash) {
            close();
            return;
        }
        submitPickedIconAndColorAndClose({icon: pickedIcon, hexColorWithoutHash: pickedHexColorWithoutHash});
    };

    const onSearchInputKeyDown = (e: KeyboardEvent<HTMLInputElement>) => {
        if (e.key == "Enter" && iconsMatchingSearch.length == 1) {
            e.preventDefault();
            setPickedIcon(iconsMatchingSearch[0]);
        }
    };

    const onCustomColorInputChange = (e: ChangeEvent<HTMLInputElement>) => {
        setPickedHexColorWithoutHash(e.target.value.replace("#", "").toLowerCase());
    };

    return (
        <>
            <div className={styles.searchBar}>
                <input
                    type="text"
                    className={styles.searchInput}
                    autoFocus={true}
                    placeholder={t("iconAndColorPickerSearchPlaceholder")}
                    value={searchText}
                    onChange={(e) => setSearchText(e.target.value)}
                    onKeyDown={onSearchInputKeyDown}
                />
            </div>
            <div className={styles.line}>
                <GradientLine/>
            </div>

            <div className={styles.iconGrid}>
                {defaultIconCellIsVisible && (
                    <Button
                        className={cn(styles.iconCell, pickedIcon == null && styles.pickedIconCell)}
                        title={t("iconAndColorPickerDefaultIconTooltip")}
                        aria-label={t("iconAndColorPickerDefaultIconTooltip")}
                        aria-pressed={pickedIcon == null}
                        onClick={() => setPickedIcon(null)}
                    >
                        <CustomIcon
                            icon={null}
                            hexColorWithoutHash={pickedHexColorWithoutHash}
                            fallbackIcon={iconShownWhenNoIconIsPicked}
                            size={ICON_SIZE}
                        />
                    </Button>
                )}

                {iconsMatchingSearch.map((icon) => (
                    <Button
                        key={icon}
                        className={cn(styles.iconCell, pickedIcon == icon && styles.pickedIconCell)}
                        title={readableNameOfIcon(icon)}
                        aria-label={readableNameOfIcon(icon)}
                        aria-pressed={pickedIcon == icon}
                        onClick={() => setPickedIcon(icon)}
                    >
                        <CustomIcon
                            icon={icon}
                            hexColorWithoutHash={pickedHexColorWithoutHash}
                            fallbackIcon={iconShownWhenNoIconIsPicked}
                            scaleOfIconFromIconMap={scaleOfIconsFromIconMap}
                            size={ICON_SIZE}
                        />
                    </Button>
                ))}

                {iconsMatchingSearch.length == 0 && (
                    <div className={styles.messageContainer}>{t("iconAndColorPickerNoIconMatches")}</div>
                )}
            </div>

            <div className={styles.footer}>
                <GradientLine/>
                <div className={styles.colorRow}>
                    <Button
                        className={cn(styles.colorCell, pickedHexColorWithoutHash == null && styles.pickedColorCell)}
                        title={t("iconAndColorPickerDefaultColorTooltip")}
                        aria-label={t("iconAndColorPickerDefaultColorTooltip")}
                        aria-pressed={pickedHexColorWithoutHash == null}
                        onClick={() => setPickedHexColorWithoutHash(null)}
                    >
                        <i className={cn(styles.colorDot, styles.defaultColorDot)}/>
                    </Button>

                    {CUSTOM_ICON_PRESET_HEX_COLORS_WITHOUT_HASH.map((presetHexColorWithoutHash) => (
                        <Button
                            key={presetHexColorWithoutHash}
                            className={cn(
                                styles.colorCell,
                                pickedHexColorWithoutHash == presetHexColorWithoutHash && styles.pickedColorCell
                            )}
                            aria-label={`#${presetHexColorWithoutHash}`}
                            aria-pressed={pickedHexColorWithoutHash == presetHexColorWithoutHash}
                            onClick={() => setPickedHexColorWithoutHash(presetHexColorWithoutHash)}
                        >
                            <i className={styles.colorDot} style={{backgroundColor: `#${presetHexColorWithoutHash}`}}/>
                        </Button>
                    ))}

                    <span className={cn(styles.colorCell, pickedColorIsCustom && styles.pickedColorCell)}>
                        <input
                            type="color"
                            className={styles.customColorInput}
                            title={t("iconAndColorPickerCustomColorTooltip")}
                            aria-label={t("iconAndColorPickerCustomColorTooltip")}
                            value={`#${customColorInputHexColorWithoutHash}`}
                            onChange={onCustomColorInputChange}
                        />
                    </span>
                </div>
                <GradientLine/>
                <div className={styles.actionBar}>
                    <Button heightVariant={ButtonHeight.short} onClick={close}>
                        {t("iconAndColorPickerCancelButton")}
                    </Button>
                    <Button
                        heightVariant={ButtonHeight.short}
                        variant={ButtonVariants.contrast}
                        className={styles.doneButton}
                        onClick={submitIfChangedAndClose}
                        shortcut="pickerConfirm"
                    >
                        {t("iconAndColorPickerDoneButton")}
                    </Button>
                </div>
            </div>
        </>
    );
};

export default IconAndColorPicker;
