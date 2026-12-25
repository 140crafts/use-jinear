export type InstallPlatform = "ios" | "android" | "macSafari" | "computer";

// Safari on an iPad sends the user agent of a Mac, and only the touch points tell them apart.
const isIpadWithUserAgentOfMac = () => /Macintosh/.test(navigator.userAgent) && navigator.maxTouchPoints > 1;

export const retrieveInstallPlatform = (): InstallPlatform => {
    const userAgent = navigator.userAgent;
    if (/iPhone|iPad|iPod/.test(userAgent) || isIpadWithUserAgentOfMac()) {
        return "ios";
    }
    if (/Android/.test(userAgent)) {
        return "android";
    }
    const isSafari = /Safari\//.test(userAgent) && !/Chrome\/|Chromium\/|Edg\/|OPR\//.test(userAgent);
    return isSafari && /Macintosh/.test(userAgent) ? "macSafari" : "computer";
};
