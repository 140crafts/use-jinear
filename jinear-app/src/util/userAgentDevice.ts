interface UserAgentPattern {
    name: string;
    pattern: RegExp;
}

// Order matters: Edge, Opera and Samsung Internet also contain "Chrome", and Chrome also contains "Safari".
const BROWSERS: UserAgentPattern[] = [
    {name: "Edge", pattern: /Edg(e|A|iOS)?\//},
    {name: "Opera", pattern: /OPR\/|OPiOS\/|Opera/},
    {name: "Samsung Internet", pattern: /SamsungBrowser\//},
    {name: "Firefox", pattern: /Firefox\/|FxiOS\//},
    {name: "Chrome", pattern: /Chrome\/|CriOS\//},
    {name: "Safari", pattern: /Safari\//}
];

// Order matters: iOS contains "like Mac OS X", and Android contains "Linux".
const OPERATING_SYSTEMS: UserAgentPattern[] = [
    {name: "iPhone", pattern: /iPhone/},
    {name: "iPad", pattern: /iPad/},
    {name: "Android", pattern: /Android/},
    {name: "Windows", pattern: /Windows/},
    {name: "macOS", pattern: /Macintosh|Mac OS X/},
    {name: "ChromeOS", pattern: /CrOS/},
    {name: "Linux", pattern: /Linux/}
];

const findName = (patterns: UserAgentPattern[], userAgent: string) =>
    patterns.find(({pattern}) => pattern.test(userAgent))?.name;

export const retrieveBrowserAndOperatingSystemOfUserAgent = (userAgent?: string | null) =>
    [findName(BROWSERS, userAgent ?? ""), findName(OPERATING_SYSTEMS, userAgent ?? "")]
        .filter((name) => name != undefined)
        .join(", ");

export const isUserAgentOfMobileDevice = (userAgent?: string | null) => /iPhone|iPad|Android/.test(userAgent ?? "");
