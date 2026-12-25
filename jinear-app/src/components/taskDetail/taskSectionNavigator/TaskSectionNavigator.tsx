import TabContext from "@/components/tabbedPanel/context/TabContext";
import NavigatorButton from "@/components/tabbedPanel/tabNavigator/navigatorButton/NavigatorButton";
import type {TabViewProps} from "@/components/tabbedPanel/tabView/TabView";
import useTranslation from "@/locales/useTranslation";
import React, {type RefObject, useEffect, useRef, useState} from "react";
import {
    TASK_DETAIL_SECTION_LABEL_ATTRIBUTE,
    TASK_DETAIL_SECTION_NAME_ATTRIBUTE
} from "../taskDetailSection/TaskDetailSection";
import styles from "./TaskSectionNavigator.module.css";

const DESCRIPTION_SECTION_NAME = "description";
const SECTION_GAP_BELOW_NAVIGATOR_PX = 12;
const SCROLL_END_TOLERANCE_PX = 2;
const USER_SCROLL_INPUT_EVENTS = ["wheel", "touchstart", "keydown", "mousedown"];

interface TaskSectionNavigatorProps {
    taskLayoutRef: RefObject<HTMLDivElement | null>;
    sectionsContainerRef: RefObject<HTMLDivElement | null>;
}

const retrieveNonEmptySectionElements = (sectionsContainer: HTMLElement | null) =>
    Array.from(sectionsContainer?.querySelectorAll<HTMLElement>(`[${TASK_DETAIL_SECTION_NAME_ATTRIBUTE}]`) ?? [])
        .filter((sectionElement) => sectionElement.childElementCount > 0);

const toNavigatorItem = (sectionElement: HTMLElement): TabViewProps => ({
    name: sectionElement.getAttribute(TASK_DETAIL_SECTION_NAME_ATTRIBUTE) ?? "",
    label: sectionElement.getAttribute(TASK_DETAIL_SECTION_LABEL_ATTRIBUTE) ?? ""
});

const sameNavigatorItems = (first: TabViewProps[], second: TabViewProps[]) =>
    first.length == second.length &&
    first.every((item, index) => item.name == second[index].name && item.label == second[index].label);

const isScrolledToEnd = (scrollContainer: Element) =>
    scrollContainer.scrollTop > 0 &&
    scrollContainer.scrollTop + scrollContainer.clientHeight >= scrollContainer.scrollHeight - SCROLL_END_TOLERANCE_PX;

const retrieveSectionNameInView = (navigator: HTMLElement, sectionsContainer: HTMLElement | null, scrollContainer: Element) => {
    const sectionElements = retrieveNonEmptySectionElements(sectionsContainer);
    const lastSectionElement = sectionElements.at(-1);
    if (lastSectionElement && isScrolledToEnd(scrollContainer)) {
        return toNavigatorItem(lastSectionElement).name;
    }
    const sectionStartLine = navigator.getBoundingClientRect().bottom + SECTION_GAP_BELOW_NAVIGATOR_PX + 1;
    const sectionElementsStartedAboveLine = sectionElements.filter(
        (sectionElement) => sectionElement.getBoundingClientRect().top <= sectionStartLine
    );
    const lastStartedSectionElement = sectionElementsStartedAboveLine.at(-1);
    return lastStartedSectionElement ? toNavigatorItem(lastStartedSectionElement).name : DESCRIPTION_SECTION_NAME;
};

const retrieveScrollContainer = (element: HTMLElement): Element => {
    for (let ancestor = element.parentElement; ancestor; ancestor = ancestor.parentElement) {
        const overflowY = getComputedStyle(ancestor).overflowY;
        const scrollable = (overflowY == "auto" || overflowY == "scroll") && ancestor.scrollHeight > ancestor.clientHeight;
        if (scrollable) {
            return ancestor;
        }
    }
    return document.scrollingElement ?? document.documentElement;
};

const scrollNavigatorItemIntoView = (navigator: HTMLElement, itemIndex: number) => {
    const itemElement = navigator.children[itemIndex] as HTMLElement | undefined;
    if (!itemElement) {
        return;
    }
    const itemStartsBeforeView = itemElement.offsetLeft < navigator.scrollLeft;
    const itemEndsAfterView = itemElement.offsetLeft + itemElement.offsetWidth > navigator.scrollLeft + navigator.clientWidth;
    if (itemStartsBeforeView || itemEndsAfterView) {
        navigator.scrollTo({
            left: itemElement.offsetLeft - (navigator.clientWidth - itemElement.offsetWidth) / 2,
            behavior: "smooth"
        });
    }
};

const TaskSectionNavigator: React.FC<TaskSectionNavigatorProps> = ({taskLayoutRef, sectionsContainerRef}) => {
    const {t} = useTranslation();
    const navigatorRef = useRef<HTMLElement>(null);
    const sectionNameScrolledToByClickRef = useRef<string | null>(null);
    const [sectionItems, setSectionItems] = useState<TabViewProps[]>([]);
    const [activeSectionName, setActiveSectionName] = useState<string>(DESCRIPTION_SECTION_NAME);

    const navigatorItems: TabViewProps[] = [
        {name: DESCRIPTION_SECTION_NAME, label: t("taskDetailPageDescription")},
        ...sectionItems
    ];
    const activeNavigatorItem = navigatorItems.find((item) => item.name == activeSectionName);
    const activeNavigatorItemIndex = navigatorItems.findIndex((item) => item.name == activeSectionName);

    useEffect(() => {
        const sectionsContainer = sectionsContainerRef.current;
        if (!sectionsContainer) {
            return;
        }
        const updateSectionItems = () => {
            const nonEmptySectionItems = retrieveNonEmptySectionElements(sectionsContainer).map(toNavigatorItem);
            setSectionItems((previousItems) =>
                sameNavigatorItems(previousItems, nonEmptySectionItems) ? previousItems : nonEmptySectionItems
            );
        };
        const sectionContentObserver = new MutationObserver(updateSectionItems);
        sectionsContainer.querySelectorAll(`[${TASK_DETAIL_SECTION_NAME_ATTRIBUTE}]`).forEach((sectionElement) => {
            sectionContentObserver.observe(sectionElement, {
                childList: true,
                attributes: true,
                attributeFilter: [TASK_DETAIL_SECTION_LABEL_ATTRIBUTE]
            });
        });
        updateSectionItems();
        return () => sectionContentObserver.disconnect();
    }, [sectionsContainerRef]);

    useEffect(() => {
        let pendingAnimationFrame = 0;
        const releaseSectionScrolledToByClick = () => {
            sectionNameScrolledToByClickRef.current = null;
        };
        const updateActiveSectionOnScroll = (event: Event) => {
            const navigator = navigatorRef.current;
            const scrollContainer = event.target instanceof Element ? event.target : document.scrollingElement;
            if (!navigator || !scrollContainer || scrollContainer == navigator || !scrollContainer.contains(navigator)) {
                return;
            }
            if (sectionNameScrolledToByClickRef.current) {
                return;
            }
            cancelAnimationFrame(pendingAnimationFrame);
            pendingAnimationFrame = requestAnimationFrame(() => {
                setActiveSectionName(retrieveSectionNameInView(navigator, sectionsContainerRef.current, scrollContainer));
            });
        };
        document.addEventListener("scroll", updateActiveSectionOnScroll, {capture: true, passive: true});
        USER_SCROLL_INPUT_EVENTS.forEach((eventName) =>
            window.addEventListener(eventName, releaseSectionScrolledToByClick, {capture: true, passive: true})
        );
        return () => {
            cancelAnimationFrame(pendingAnimationFrame);
            document.removeEventListener("scroll", updateActiveSectionOnScroll, {capture: true});
            USER_SCROLL_INPUT_EVENTS.forEach((eventName) =>
                window.removeEventListener(eventName, releaseSectionScrolledToByClick, {capture: true})
            );
        };
    }, [sectionsContainerRef]);

    useEffect(() => {
        if (navigatorRef.current && activeNavigatorItemIndex != -1) {
            scrollNavigatorItemIntoView(navigatorRef.current, activeNavigatorItemIndex);
        }
    }, [activeNavigatorItemIndex]);

    const scrollToSection = (sectionName: string) => {
        const navigator = navigatorRef.current;
        const targetElement = sectionName == DESCRIPTION_SECTION_NAME
            ? taskLayoutRef.current
            : retrieveNonEmptySectionElements(sectionsContainerRef.current)
                .find((sectionElement) => toNavigatorItem(sectionElement).name == sectionName);
        if (!navigator || !targetElement) {
            return;
        }
        const scrollContainer = retrieveScrollContainer(navigator);
        const scrollContainerTop = scrollContainer == document.scrollingElement ? 0 : scrollContainer.getBoundingClientRect().top;
        const navigatorStickyTop = parseFloat(getComputedStyle(navigator).top) || 0;
        const stuckNavigatorBottom = scrollContainerTop + navigatorStickyTop + navigator.offsetHeight;
        sectionNameScrolledToByClickRef.current = sectionName;
        setActiveSectionName(sectionName);
        scrollContainer.scrollBy({
            top: targetElement.getBoundingClientRect().top - stuckNavigatorBottom - SECTION_GAP_BELOW_NAVIGATOR_PX,
            behavior: "smooth"
        });
    };

    return (
        <nav ref={navigatorRef} className={styles.container} aria-label={t("taskSectionNavigatorLabel")}>
            <TabContext.Provider value={{activeTab: activeNavigatorItem, changeTab: scrollToSection}}>
                {navigatorItems.map((item) => (
                    <NavigatorButton key={item.name} name={item.name} label={item.label}/>
                ))}
            </TabContext.Provider>
        </nav>
    );
};

export default TaskSectionNavigator;
