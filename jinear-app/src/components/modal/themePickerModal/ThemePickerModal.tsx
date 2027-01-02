import Button from "@/components/button";
import SegmentedControl from "@/components/segmentedControl/SegmentedControl";
import TabContext from "@/components/tabbedPanel/context/TabContext";
import TabNavigator from "@/components/tabbedPanel/tabNavigator/TabNavigator";
import {useThemeSettings} from "@/components/themeProvider/ThemeProvider";
import useWindowSize from "@/hooks/useWindowSize";
import useTranslation, {type StringKeys} from "@/locales/useTranslation";
import {useAppDispatch, useTypedSelector} from "@/store";
import {closeThemePickerModal, selectThemePickerModalVisible} from "@/store/slice/modalSlice";
import {ALL_THEMES} from "@/theme/themeRegistry";
import type {ThemeAppearance, ThemeDefinition, ThemeOrigin} from "@/theme/themeTypes";
import cn from "classnames";
import React, {type ChangeEvent, type KeyboardEvent, useCallback, useEffect, useRef, useState} from "react";
import {IoCheckmark} from "react-icons/io5";
import Modal from "../modal/Modal";
import EasterEggOptions from "./easterEggOptions/EasterEggOptions";
import FontAndCursorOptions from "./fontAndCursorOptions/FontAndCursorOptions";
import ThemeSwatch from "./themeSwatch/ThemeSwatch";
import styles from "./ThemePickerModal.module.css";

interface ThemePickerModalProps {
}

type AppearanceFilter = "all" | ThemeAppearance;
type PickerTab = "themes" | "options" | "easterEggs";

const ORIGIN_LABEL_KEYS: Record<ThemeOrigin, StringKeys> = {
    jinear: "themePickerOriginJinear",
    vscode: "themePickerOriginVscode",
    jetbrains: "themePickerOriginJetbrains",
    popular: "themePickerOriginPopular",
};

const THEME_STEPS_BY_ARROW_KEY: Record<string, number> = {ArrowDown: 1, ArrowRight: 1, ArrowUp: -1, ArrowLeft: -1};

const themeIdInNextRow = (themeList: HTMLElement, activeThemeId: string, step: number): string | undefined => {
    const themeCards = Array.from(themeList.querySelectorAll<HTMLElement>("[data-theme-id]"));
    const activeCard = themeCards.find(themeCard => themeCard.dataset.themeId == activeThemeId);
    if (!activeCard) {
        return undefined;
    }
    const activeRect = activeCard.getBoundingClientRect();
    const activeCenter = activeRect.left + activeRect.width / 2;
    const distancesFromActiveCard = themeCards.map(themeCard => {
        const rect = themeCard.getBoundingClientRect();
        return {
            themeId: themeCard.dataset.themeId,
            rowDistance: Math.round(step > 0 ? rect.top - activeRect.bottom : activeRect.top - rect.bottom),
            columnDistance: Math.abs(rect.left + rect.width / 2 - activeCenter),
        };
    });
    const nearestCardInNextRow = distancesFromActiveCard
        .filter(candidate => candidate.rowDistance >= 0)
        .sort((first, second) => first.rowDistance - second.rowDistance || first.columnDistance - second.columnDistance)[0];
    return nearestCardInNextRow?.themeId;
};

const isTextInputWithText = (target: EventTarget) => target instanceof HTMLInputElement && target.value != "";

const filterThemes = (query: string, filter: AppearanceFilter): ThemeDefinition[] => {
    const normalizedQuery = query.trim().toLowerCase();
    return ALL_THEMES.filter(theme =>
        (filter == "all" || theme.appearance == filter) &&
        (normalizedQuery == "" || `${theme.name} ${theme.origin}`.toLowerCase().includes(normalizedQuery))
    );
};

const ThemePickerModal: React.FC<ThemePickerModalProps> = ({}) => {
    const {t} = useTranslation();
    const dispatch = useAppDispatch();
    const visible = useTypedSelector(selectThemePickerModalVisible);
    const {isMobile, isTablet} = useWindowSize();
    const {preferences, selectTheme, previewTheme} = useThemeSettings();

    const listRef = useRef<HTMLDivElement | null>(null);
    const [query, setQuery] = useState<string>("");
    const [filter, setFilter] = useState<AppearanceFilter>("all");
    const [activeThemeId, setActiveThemeId] = useState<string>(preferences.themeId);
    const [tab, setTab] = useState<PickerTab>("themes");

    const themes = filterThemes(query, filter);
    const pickerTabs = [
        {name: "themes", label: t("themePickerTabThemes")},
        {name: "options", label: t("themePickerTabOptions")},
        {name: "easterEggs", label: t("themePickerTabEasterEggs")},
    ];
    const activeTheme: ThemeDefinition | undefined = themes.find(item => item.id == activeThemeId) ?? themes[0];

    const scrollToTheme = (themeId: string) =>
        listRef.current?.querySelector(`[data-theme-id="${themeId}"]`)?.scrollIntoView({block: "nearest"});

    useEffect(() => {
        if (visible) {
            setQuery("");
            setFilter("all");
            setActiveThemeId(preferences.themeId);
            setTab("themes");
        }
    }, [visible]);

    // BaseModal mounts its children a render after `visible` turns true, so scroll once the list itself mounts.
    // The callback must stay stable: a new function on every render would rerun it and scroll on each hover preview.
    const attachList = useCallback((element: HTMLDivElement | null) => {
        listRef.current = element;
        element?.querySelector("[data-current-theme]")?.scrollIntoView({block: "center"});
    }, []);

    const close = () => {
        previewTheme(null);
        dispatch(closeThemePickerModal());
    };

    const apply = (themeId: string) => {
        selectTheme(themeId);
        dispatch(closeThemePickerModal());
    };

    const highlight = (themeId: string) => {
        setActiveThemeId(themeId);
        previewTheme(themeId);
    };

    const onKeyDown = (event: KeyboardEvent<HTMLDivElement>) => {
        if (event.key == "Escape") {
            event.preventDefault();
            close();
            return;
        }
        if (tab != "themes" || !activeTheme) {
            return;
        }
        const step = THEME_STEPS_BY_ARROW_KEY[event.key];
        const movesToAnotherRow = event.key == "ArrowDown" || event.key == "ArrowUp";
        if (step != undefined && (movesToAnotherRow || !isTextInputWithText(event.target))) {
            event.preventDefault();
            const nextThemeInOrder = themes[(themes.indexOf(activeTheme) + step + themes.length) % themes.length];
            const nextThemeInRow = movesToAnotherRow && listRef.current ? themeIdInNextRow(listRef.current, activeTheme.id, step) : undefined;
            const nextThemeId = nextThemeInRow ?? nextThemeInOrder.id;
            highlight(nextThemeId);
            scrollToTheme(nextThemeId);
        } else if (event.key == "Enter") {
            event.preventDefault();
            apply(activeTheme.id);
        }
    };

    const onQueryChange = (event: ChangeEvent<HTMLInputElement>) => {
        setQuery(event.target.value);
    };

    const onFilterChange = (value: string) => {
        setFilter(value as AppearanceFilter);
    };

    const onTabChange = (value: string) => {
        previewTheme(null);
        setTab(value as PickerTab);
    };

    // Each tab has exactly one scroll area; a list that scrolls inside a scrolling modal traps touch scrolling on mobile.
    return (
        <Modal
            visible={visible}
            title={t("appearanceSettingsTitle")}
            contentContainerClass={styles.modalContent}
            bodyClass={styles.body}
            requestClose={close}
            width={isTablet ? "fullscreen" : "large"}
            hasTitleCloseButton={true}
        >
            <div className={styles.container} onKeyDown={onKeyDown}>
                <div className={styles.tabBar}>
                    <TabContext.Provider value={{activeTab: pickerTabs.find(pickerTab => pickerTab.name == tab), changeTab: onTabChange}}>
                        <TabNavigator tabs={pickerTabs}/>
                    </TabContext.Provider>
                </div>

                {tab == "themes" &&
                    <div className={styles.panel}>
                        <div className={styles.searchBar}>
                            <input
                                autoFocus={!isMobile}
                                type={"text"}
                                className={styles.searchInput}
                                placeholder={t("themePickerSearchPlaceholder")}
                                value={query}
                                onChange={onQueryChange}
                            />
                            <SegmentedControl
                                id={"theme-picker-appearance-filter"}
                                name={"theme-picker-appearance-filter"}
                                defaultIndex={["all", "light", "dark"].indexOf(filter)}
                                callback={onFilterChange}
                                segments={[
                                    {label: t("themePickerFilterAll"), value: "all"},
                                    {label: t("themePickerFilterLight"), value: "light"},
                                    {label: t("themePickerFilterDark"), value: "dark"},
                                ]}
                            />
                        </div>

                        <div className={cn(styles.scrollArea, styles.themeList)} ref={attachList} onMouseLeave={() => previewTheme(null)}>
                            {themes.map((item, index) => (
                                <React.Fragment key={item.id}>
                                    {(index == 0 || themes[index - 1].origin != item.origin) &&
                                        <div className={styles.originTitle}>{t(ORIGIN_LABEL_KEYS[item.origin])}</div>}
                                    <Button
                                        className={cn(styles.themeRow, item.id == activeTheme?.id && styles.activeThemeRow)}
                                        data-theme-id={item.id}
                                        data-current-theme={item.id == preferences.themeId || undefined}
                                        onMouseOver={() => item.id != activeTheme?.id && highlight(item.id)}
                                        onClick={() => apply(item.id)}
                                    >
                                        <ThemeSwatch theme={item} className={styles.themeSwatch}/>
                                        <span className={styles.themeName}>{item.name}</span>
                                        {item.id == preferences.themeId && <IoCheckmark size={15} className={styles.currentIcon}/>}
                                    </Button>
                                </React.Fragment>
                            ))}
                            {themes.length == 0 && <div className={styles.emptyState}>{t("themePickerEmptyState")}</div>}
                        </div>

                        {!isMobile && <span className={styles.hint}>{t("themePickerKeyboardHint")}</span>}
                    </div>}

                {tab == "options" &&
                    <div className={styles.panel}>
                        <div className={cn(styles.scrollArea, styles.options)}>
                            <FontAndCursorOptions/>
                        </div>
                    </div>}

                {tab == "easterEggs" &&
                    <div className={styles.panel}>
                        <div className={cn(styles.scrollArea, styles.options)}>
                            <EasterEggOptions/>
                        </div>
                    </div>}
            </div>
        </Modal>
    );
};

export default ThemePickerModal;
