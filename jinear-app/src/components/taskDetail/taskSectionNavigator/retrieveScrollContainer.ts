export const retrieveScrollContainer = (element: HTMLElement): Element => {
    for (let ancestor = element.parentElement; ancestor; ancestor = ancestor.parentElement) {
        const overflowY = getComputedStyle(ancestor).overflowY;
        if (overflowY == "auto" || overflowY == "scroll") {
            return ancestor;
        }
    }
    return document.scrollingElement ?? document.documentElement;
};
