import {buildFontStylesheetUrl} from "@/theme/themeFonts";
import type {ThemeFont} from "@/theme/themeTypes";
import {useEffect} from "react";

const addFontStylesheet = (href: string) => {
    const link = document.createElement("link");
    link.rel = "stylesheet";
    link.href = href;
    document.head.appendChild(link);
    return link;
};

const useFontStylesheets = (fonts: ThemeFont[]) => {
    useEffect(() => {
        const fontLinks = fonts
            .map(buildFontStylesheetUrl)
            .filter((href): href is string => href != undefined)
            .map(addFontStylesheet);
        return () => fontLinks.forEach(link => link.remove());
    }, [fonts]);
};

export default useFontStylesheets;
