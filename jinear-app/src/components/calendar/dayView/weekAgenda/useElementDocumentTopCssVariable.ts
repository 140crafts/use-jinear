import {type RefObject, useEffect, useLayoutEffect} from "react";

const setCssVariableToElementDocumentTop = (element: HTMLElement | null, cssVariableName: string) => {
    if (!element) {
        return;
    }
    const elementDocumentTop = `${Math.round(element.getBoundingClientRect().top + window.scrollY)}px`;
    if (element.style.getPropertyValue(cssVariableName) != elementDocumentTop) {
        element.style.setProperty(cssVariableName, elementDocumentTop);
    }
};

export const useElementDocumentTopCssVariable = (elementRef: RefObject<HTMLElement | null>, cssVariableName: string) => {
    useLayoutEffect(() => {
        setCssVariableToElementDocumentTop(elementRef.current, cssVariableName);
    });

    useEffect(() => {
        const setCssVariableOnWindowResize = () => setCssVariableToElementDocumentTop(elementRef.current, cssVariableName);
        window.addEventListener("resize", setCssVariableOnWindowResize);
        return () => window.removeEventListener("resize", setCssVariableOnWindowResize);
    }, [elementRef, cssVariableName]);
};
