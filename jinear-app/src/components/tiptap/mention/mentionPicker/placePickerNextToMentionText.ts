const GAP = 4;
const SCREEN_MARGIN = 8;

export const placePickerNextToMentionText = (picker: HTMLElement, mentionTextRect: DOMRect) => {
    const viewportHeight = window.visualViewport?.height ?? window.innerHeight;
    const topBelowText = mentionTextRect.bottom + GAP;
    const topAboveText = mentionTextRect.top - GAP - picker.offsetHeight;
    const fitsBelow = topBelowText + picker.offsetHeight + SCREEN_MARGIN <= viewportHeight;
    const top = fitsBelow || topAboveText < SCREEN_MARGIN ? topBelowText : topAboveText;
    const lastLeftOnScreen = window.innerWidth - picker.offsetWidth - SCREEN_MARGIN;
    const left = Math.max(SCREEN_MARGIN, Math.min(mentionTextRect.left, lastLeftOnScreen));
    picker.style.top = `${top}px`;
    picker.style.left = `${left}px`;
};
