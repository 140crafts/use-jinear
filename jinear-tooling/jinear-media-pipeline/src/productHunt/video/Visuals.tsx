import React from "react";
import {Easing, Img, interpolate, staticFile} from "remotion";
import {AGENT_CONVERSATION, type AgentExchange} from "./agentConversation";
import {JINEAR_ORANGE, type Look} from "./looks";
import {APP_VIEWPORT_HEIGHT, APP_VIEWPORT_WIDTH, ScreenFrame} from "./ScreenFrame";
import {frostedSurfaceStyle} from "./StudioStage";

export interface VisualProps {
    look: Look;
    width: number;
    height: number;
    seconds?: number;
}

const FULLY_REVEALED_SECONDS = 1_000;

const clamp01 = (value: number) => Math.min(1, Math.max(0, value));

const revealOf = (seconds: number, startSeconds: number, durationSeconds = 0.35) => clamp01((seconds - startSeconds) / durationSeconds);

const riseStyleOf = (reveal: number, distance: number): React.CSSProperties => ({opacity: reveal, transform: `translateY(${(1 - reveal) * distance}px)`});

export const screenFileOf = (look: Look, screenName: string) => `screens/${look.appearance}/${screenName}.png`;

const cardColorsOf = (look: Look) => look.appearance === "dark"
    ? {background: "#111214", border: "rgba(255,255,255,0.10)", ink: "#eef0f3", inkSecondary: "#8a8f98", bubble: "#1d1f23", toolBackground: "#16171a", shadow: "0 40px 90px -20px rgba(0,0,0,0.85), 0 0 0 1px rgba(0,0,0,0.5)"}
    : {background: "#ffffff", border: "#e3e3e8", ink: "#1d1d1f", inkSecondary: "#6e6e73", bubble: "#f2f2f5", toolBackground: "#f7f7f9", shadow: "0 40px 90px -24px rgba(40,20,0,0.30), 0 10px 24px -10px rgba(40,20,0,0.16)"};

const CheckGlyph: React.FC<{size: number; color: string}> = ({size, color}) => (
    <svg width={size} height={size} viewBox="0 0 16 16" style={{flexShrink: 0}}>
        <circle cx="8" cy="8" r="7" fill="none" stroke={color} strokeWidth="1.4" opacity="0.55"/>
        <path d="M4.8 8.2 L7 10.3 L11.2 5.9" fill="none" stroke={color} strokeWidth="1.6" strokeLinecap="round" strokeLinejoin="round"/>
    </svg>
);

interface ExchangeTiming {
    messageAt: number;
    toolAt: number[];
    replyAt: number;
    replyWordsPerSecond: number;
    endsAt: number;
}

const TOOL_CALL_GAP_SECONDS = 0.38;
const REPLY_WORDS_PER_SECOND = 28;

const wordCountOf = (paragraphs: string[]) => paragraphs.join(" ").split(/\s+/).length;

export const agentTimingsOf = (exchanges: AgentExchange[], startSeconds = 0.3): ExchangeTiming[] => {
    const timings: ExchangeTiming[] = [];
    let cursorSeconds = startSeconds;
    for (const exchange of exchanges) {
        const messageAt = cursorSeconds;
        const toolAt = exchange.toolCalls.map((_, toolIndex) => messageAt + 0.7 + toolIndex * TOOL_CALL_GAP_SECONDS);
        const replyAt = (toolAt[toolAt.length - 1] ?? messageAt) + 0.6;
        const endsAt = replyAt + wordCountOf(exchange.reply) / REPLY_WORDS_PER_SECOND + 0.9;
        timings.push({messageAt, toolAt, replyAt, replyWordsPerSecond: REPLY_WORDS_PER_SECOND, endsAt});
        cursorSeconds = endsAt;
    }
    return timings;
};

const shownReplyOf = (paragraphs: string[], wordCount: number) => {
    let wordsLeft = wordCount;
    return paragraphs.map((paragraph) => {
        const words = paragraph.split(/\s+/);
        const shown = words.slice(0, Math.max(0, wordsLeft)).join(" ");
        wordsLeft -= words.length;
        return shown;
    }).filter((paragraph) => paragraph.length > 0);
};

const ChatExchange: React.FC<{look: Look; exchange: AgentExchange; timing: ExchangeTiming; seconds: number; fontSize: number; compactTools: boolean}> = ({look, exchange, timing, seconds, fontSize, compactTools}) => {
    const colors = cardColorsOf(look);
    const messageReveal = revealOf(seconds, timing.messageAt);
    if (messageReveal <= 0) {
        return null;
    }
    const shownTools = exchange.toolCalls.filter((_, toolIndex) => seconds >= timing.toolAt[toolIndex]);
    const toolsRunning = seconds < timing.replyAt;
    const replyWordCount = Math.floor((seconds - timing.replyAt) * timing.replyWordsPerSecond);
    const shownReply = seconds >= timing.replyAt ? shownReplyOf(exchange.reply, replyWordCount) : [];
    const visibleTools = compactTools ? shownTools.slice(-3) : shownTools;
    return (
        <div style={{display: "flex", flexDirection: "column", gap: fontSize * 0.7}}>
            <div style={{alignSelf: "flex-end", maxWidth: "82%", background: colors.bubble, color: colors.ink, padding: `${fontSize * 0.55}px ${fontSize * 0.85}px`, borderRadius: fontSize * 0.9, fontSize, lineHeight: 1.35, ...riseStyleOf(messageReveal, fontSize)}}>
                {exchange.message}
            </div>
            {shownTools.length > 0 && (
                <div style={{background: colors.toolBackground, border: `1px solid ${colors.border}`, borderRadius: fontSize * 0.7, padding: `${fontSize * 0.5}px ${fontSize * 0.75}px`, display: "flex", flexDirection: "column", gap: fontSize * 0.32}}>
                    <div style={{display: "flex", alignItems: "center", gap: fontSize * 0.45, color: colors.inkSecondary, fontSize: fontSize * 0.82, fontWeight: 500}}>
                        <span style={{width: fontSize * 0.5, height: fontSize * 0.5, borderRadius: "50%", background: toolsRunning ? JINEAR_ORANGE : "#30a46c", boxShadow: toolsRunning ? `0 0 0 ${fontSize * 0.2}px rgba(245,110,15,0.2)` : "none"}}/>
                        {toolsRunning ? "Working in Jinear" : `Used ${exchange.toolCalls.length} Jinear tools`}
                    </div>
                    {visibleTools.map((toolCall) => (
                        <div key={`${toolCall.toolName}-${toolCall.summary}`} style={{display: "flex", alignItems: "center", gap: fontSize * 0.5, fontSize: fontSize * 0.8, color: colors.inkSecondary, whiteSpace: "nowrap", overflow: "hidden"}}>
                            <CheckGlyph size={fontSize * 0.85} color={look.appearance === "dark" ? "#4cc38a" : "#30a46c"}/>
                            <code style={{fontFamily: look.monoFont, color: colors.ink, fontSize: fontSize * 0.76}}>{toolCall.toolName}</code>
                            <span style={{overflow: "hidden", textOverflow: "ellipsis"}}>{toolCall.summary}</span>
                        </div>
                    ))}
                </div>
            )}
            {shownReply.length > 0 && (
                <div style={{color: colors.ink, fontSize, lineHeight: 1.45, display: "flex", flexDirection: "column", gap: fontSize * 0.35}}>
                    {shownReply.map((paragraph, paragraphIndex) => (
                        <div key={paragraphIndex} style={{display: "flex", gap: fontSize * 0.45}}>
                            {paragraphIndex > 0 && exchange.reply.length > 2 && <span style={{color: colors.inkSecondary}}>•</span>}
                            <span>{paragraph}</span>
                        </div>
                    ))}
                </div>
            )}
        </div>
    );
};

export const ChatCard: React.FC<VisualProps & {exchanges?: AgentExchange[]; startSeconds?: number; compactTools?: boolean}> = ({look, width, height, seconds = FULLY_REVEALED_SECONDS, exchanges = AGENT_CONVERSATION, startSeconds = 0.3, compactTools = false}) => {
    const colors = cardColorsOf(look);
    const fontSize = width * 0.036;
    const timings = agentTimingsOf(exchanges, startSeconds);
    return (
        <div style={{
            width, height, background: colors.background, border: `1px solid ${colors.border}`, borderRadius: fontSize * 1.1, boxShadow: colors.shadow,
            fontFamily: look.name === "paper" || look.name === "studio" ? look.bodyFont : "'Inter', sans-serif", overflow: "hidden", display: "flex", flexDirection: "column"
        }}>
            <div style={{display: "flex", alignItems: "center", justifyContent: "space-between", padding: `${fontSize * 0.8}px ${fontSize}px`, borderBottom: `1px solid ${colors.border}`}}>
                <div style={{display: "flex", alignItems: "center", gap: fontSize * 0.5, color: colors.ink, fontWeight: 600, fontSize: fontSize * 0.95}}>
                    <div style={{width: fontSize * 1.3, height: fontSize * 1.3, borderRadius: fontSize * 0.35, background: "linear-gradient(135deg, #d97757 0%, #c15f3c 100%)"}}/>
                    Your AI assistant
                </div>
                <div style={{display: "flex", alignItems: "center", gap: fontSize * 0.35, fontSize: fontSize * 0.75, color: colors.inkSecondary, border: `1px solid ${colors.border}`, borderRadius: 999, padding: `${fontSize * 0.22}px ${fontSize * 0.6}px`}}>
                    <span style={{width: fontSize * 0.42, height: fontSize * 0.42, borderRadius: "50%", background: "#30a46c"}}/>
                    Jinear connected
                </div>
            </div>
            <div style={{flex: 1, padding: `${fontSize}px ${fontSize}px`, display: "flex", flexDirection: "column", justifyContent: "flex-end", gap: fontSize * 1.1, overflow: "hidden"}}>
                {exchanges.map((exchange, exchangeIndex) => (
                    <ChatExchange key={exchangeIndex} look={look} exchange={exchange} timing={timings[exchangeIndex]} seconds={seconds} fontSize={fontSize} compactTools={compactTools}/>
                ))}
            </div>
        </div>
    );
};

export const AgentVisual: React.FC<VisualProps & {noteScreenName?: string}> = ({look, width, height, seconds = FULLY_REVEALED_SECONDS, noteScreenName = "mcp-note"}) => {
    const timings = agentTimingsOf(AGENT_CONVERSATION);
    const noteAt = timings[timings.length - 1].replyAt;
    const noteReveal = revealOf(seconds, noteAt, 0.6);
    const noteWidth = width * 0.9;
    const chatWidth = width * 0.6;
    return (
        <div style={{position: "relative", width, height}}>
            <div style={{position: "absolute", left: 0, top: 0, ...riseStyleOf(noteReveal, height * 0.05)}}>
                <ScreenFrame look={look} media={{kind: "image", file: screenFileOf(look, noteScreenName)}} width={noteWidth} focus={{x: 312, y: 60, width: 1110}}/>
            </div>
            <div style={{position: "absolute", right: 0, bottom: 0}}>
                <ChatCard look={look} width={chatWidth} height={height} seconds={seconds} compactTools={true}/>
            </div>
        </div>
    );
};

interface TerminalLine {
    text: string;
    color?: string;
    bold?: boolean;
    typed?: boolean;
    prefix?: string;
    prefixColor?: string;
}

const TERMINAL_GREEN = "#4cc38a";
const TERMINAL_CYAN = "#5ec4d9";
const TERMINAL_GREY = "#8a8f98";

export const TERMINAL_LINES: TerminalLine[] = [
    {prefix: "~ $ ", prefixColor: TERMINAL_GREY, text: "curl -sSL https://gitlab.com/140crafts/use-jinear/-/raw/main/jinear-installation-scripts/install.sh -o install.sh", typed: true},
    {prefix: "~ $ ", prefixColor: TERMINAL_GREY, text: "chmod +x install.sh && ./install.sh", typed: true},
    {text: ""},
    {text: "Jinear Self-Hosting Installer", bold: true, color: "#ffffff"},
    {text: ""},
    {text: "Checking Prerequisites", bold: true, color: "#ffffff"},
    {prefix: "  ✓ ", prefixColor: TERMINAL_GREEN, text: "Docker installed (v27.3.1)"},
    {prefix: "  ✓ ", prefixColor: TERMINAL_GREEN, text: "Docker Compose installed (v2.29.7)"},
    {prefix: "  ✓ ", prefixColor: TERMINAL_GREEN, text: "Docker daemon is running"},
    {text: ""},
    {text: "Configuration", bold: true, color: "#ffffff"},
    {prefix: "  ", text: "Enter your main domain: tasks.brightwave.example"},
    {text: ""},
    {text: "Generating Secure Credentials", bold: true, color: "#ffffff"},
    {prefix: "  ✓ ", prefixColor: TERMINAL_GREEN, text: "Database password generated"},
    {prefix: "  ✓ ", prefixColor: TERMINAL_GREEN, text: "JWT secret generated"},
    {text: ""},
    {text: "Starting Services", bold: true, color: "#ffffff"},
    {prefix: "  ➜ ", prefixColor: TERMINAL_CYAN, text: "Pulling Docker images..."},
    {prefix: "  ✓ ", prefixColor: TERMINAL_GREEN, text: "7 containers running"},
    {text: ""},
    {text: "Installation Complete!", bold: true, color: TERMINAL_GREEN},
    {prefix: "  Application:  ", prefixColor: TERMINAL_GREY, text: "https://tasks.brightwave.example", bold: true, color: "#ffffff"},
    {prefix: "  AI assistants: ", prefixColor: TERMINAL_GREY, text: "https://api.tasks.brightwave.example/mcp", color: "#ffffff"}
];

const TYPED_CHARACTERS_PER_SECOND = 75;
const PRINTED_LINE_GAP_SECONDS = 0.09;

export const terminalLineTimesOf = (lines: TerminalLine[], startSeconds = 0.3) => {
    const startTimes: number[] = [];
    let cursorSeconds = startSeconds;
    for (const line of lines) {
        startTimes.push(cursorSeconds);
        cursorSeconds += line.typed ? line.text.length / TYPED_CHARACTERS_PER_SECOND + 0.35 : PRINTED_LINE_GAP_SECONDS;
    }
    return {startTimes, endsAt: cursorSeconds};
};

export const TerminalVisual: React.FC<VisualProps & {fontScale?: number}> = ({look, width, height, seconds = FULLY_REVEALED_SECONDS, fontScale = 1}) => {
    const fontSize = width * 0.0215 * fontScale;
    const {startTimes} = terminalLineTimesOf(TERMINAL_LINES);
    const shownLines = TERMINAL_LINES.map((line, lineIndex) => {
        const elapsed = seconds - startTimes[lineIndex];
        if (elapsed < 0) {
            return null;
        }
        const shownText = line.typed ? line.text.slice(0, Math.floor(elapsed * TYPED_CHARACTERS_PER_SECOND)) : line.text;
        return {...line, text: shownText};
    });
    const lastShownIndex = shownLines.reduce((lastIndex, line, lineIndex) => (line ? lineIndex : lastIndex), 0);
    const cursorVisible = Math.floor(seconds * 2) % 2 === 0;
    const lineHeight = fontSize * 1.5;
    const maxVisibleLines = Math.floor((height - fontSize * 4.2) / lineHeight);
    const scrollOffset = Math.max(0, lastShownIndex + 1 - maxVisibleLines);
    return (
        <div style={{
            width, height, borderRadius: width * 0.016, overflow: "hidden", background: "#0d0e10",
            border: look.appearance === "dark" ? "1px solid rgba(255,255,255,0.12)" : "1px solid rgba(0,0,0,0.25)",
            boxShadow: look.name === "night" ? look.frameShadow : "0 50px 100px -24px rgba(30,15,0,0.45), 0 16px 34px -12px rgba(30,15,0,0.3)",
            display: "flex", flexDirection: "column"
        }}>
            <div style={{height: fontSize * 2.2, display: "flex", alignItems: "center", gap: fontSize * 0.45, paddingLeft: fontSize * 0.9, background: "#16171a", borderBottom: "1px solid rgba(255,255,255,0.06)", position: "relative"}}>
                {["#ff5f57", "#febc2e", "#28c840"].map((dotColor) => <div key={dotColor} style={{width: fontSize * 0.62, height: fontSize * 0.62, borderRadius: "50%", background: dotColor}}/>)}
                <div style={{position: "absolute", left: 0, right: 0, textAlign: "center", color: TERMINAL_GREY, fontFamily: look.monoFont, fontSize: fontSize * 0.8}}>root@server: ~</div>
            </div>
            <div style={{flex: 1, padding: `${fontSize * 1}px ${fontSize * 1.1}px`, fontFamily: look.monoFont, fontSize, lineHeight: `${lineHeight}px`, color: "#c9ccd1", overflow: "hidden"}}>
                {shownLines.slice(scrollOffset).map((line, visibleIndex) => {
                    if (!line) {
                        return null;
                    }
                    const isLast = visibleIndex + scrollOffset === lastShownIndex;
                    return (
                        <div key={visibleIndex} style={{whiteSpace: "pre-wrap", wordBreak: "break-all", minHeight: lineHeight}}>
                            {line.prefix && <span style={{color: line.prefixColor ?? "#c9ccd1"}}>{line.prefix}</span>}
                            <span style={{color: line.color ?? "#c9ccd1", fontWeight: line.bold ? 700 : 400}}>{line.text}</span>
                            {isLast && cursorVisible && <span style={{display: "inline-block", width: fontSize * 0.6, height: fontSize * 1.1, background: "#c9ccd1", verticalAlign: "text-bottom", marginLeft: 2}}/>}
                        </div>
                    );
                })}
            </div>
        </div>
    );
};

export const THEME_STRIP_IDS = ["jinear-classic-light", "dracula", "catppuccin-latte", "tokyo-night", "vscode-solarized-light", "nord", "jinear-classic-dark", "github-dark-dimmed"];

export const THEME_STRIPES_LOOP_SECONDS = 5;

const THEME_STRIPES_HOLD_OPEN_SECONDS = 2;
const THEME_STRIPES_CLOSE_SECONDS = 1;
const THEME_STRIPES_HOLD_CLOSED_SECONDS = 0.4;
const THEME_STRIPES_SMALLEST_REVEAL = 0.001;

export const themeStripesRevealAt = (seconds: number) => {
    const loopSeconds = seconds % THEME_STRIPES_LOOP_SECONDS;
    const closeEndSeconds = THEME_STRIPES_HOLD_OPEN_SECONDS + THEME_STRIPES_CLOSE_SECONDS;
    const openStartSeconds = closeEndSeconds + THEME_STRIPES_HOLD_CLOSED_SECONDS;
    const clampOptions = {extrapolateLeft: "clamp", extrapolateRight: "clamp"} as const;
    if (loopSeconds < openStartSeconds) {
        return interpolate(loopSeconds, [THEME_STRIPES_HOLD_OPEN_SECONDS, closeEndSeconds], [1, THEME_STRIPES_SMALLEST_REVEAL], {...clampOptions, easing: Easing.inOut(Easing.cubic)});
    }
    return interpolate(loopSeconds, [openStartSeconds, THEME_STRIPES_LOOP_SECONDS], [THEME_STRIPES_SMALLEST_REVEAL, 1], {...clampOptions, easing: Easing.bezier(0.3, 0.6, 0.2, 1)});
};

export const ThemeStripes: React.FC<VisualProps & {themeIds?: string[]; skewShare?: number; revealShare?: number}> = ({look, width, themeIds = THEME_STRIP_IDS, skewShare = 0.08, revealShare = 1}) => {
    const height = Math.round(width * APP_VIEWPORT_HEIGHT / APP_VIEWPORT_WIDTH);
    const bandWidthShare = (1 + skewShare) / themeIds.length;
    return (
        <div style={{width, height, borderRadius: width * 0.012, overflow: "hidden", position: "relative", border: look.frameBorder, boxShadow: look.frameShadow, background: look.frameBackground}}>
            {themeIds.map((themeId, themeIndex) => {
                const left = (themeIndex * bandWidthShare - skewShare) * 100 * revealShare;
                const right = themeIndex === themeIds.length - 1 ? 200 : ((themeIndex + 1) * bandWidthShare - skewShare) * 100 * revealShare;
                const skew = skewShare * 100;
                const clipPath = themeIndex === 0
                    ? "none"
                    : `polygon(${left + skew}% 0%, ${right + skew}% 0%, ${right}% 100%, ${left}% 100%)`;
                return (
                    <Img key={themeId} src={staticFile(`themes/${themeId}.png`)} style={{position: "absolute", left: 0, top: 0, width, height, clipPath}}/>
                );
            })}
        </div>
    );
};

interface PriceColumn {
    price: string;
    period?: string;
    plan: string;
    detail: string;
}

const PRICE_COLUMNS: PriceColumn[] = [
    {price: "Free", plan: "Starter", detail: "For one or two people."},
    {price: "$24.90", period: "/mo", plan: "Team", detail: "Flat, for unlimited people."},
    {price: "Free", plan: "Self-hosted", detail: "On your own server, forever."}
];

export const PricingVisual: React.FC<VisualProps> = ({look, width, height, seconds = FULLY_REVEALED_SECONDS}) => {
    const gap = width * 0.025;
    const columnWidth = (width - gap * 2) / 3;
    const fontSize = width * 0.022;
    const cardBackground = look.name === "night" ? "rgba(255,255,255,0.035)" : look.name === "ember" ? "rgba(255,255,255,0.14)" : "#f5f5f7";
    const cardBorder = look.name === "night" ? `1px solid ${look.hairline}` : look.name === "ember" ? "1px solid rgba(255,255,255,0.32)" : "none";
    const studioSurface = look.name === "studio" ? frostedSurfaceStyle(width * 0.022) : {};
    return (
        <div style={{width, height, display: "flex", gap, alignItems: "stretch"}}>
            {PRICE_COLUMNS.map((column, columnIndex) => {
                const reveal = revealOf(seconds, 0.2 + columnIndex * 0.18, 0.45);
                return (
                    <div key={column.plan} style={{
                        width: columnWidth, background: cardBackground, border: cardBorder, borderRadius: width * 0.018,
                        padding: `${fontSize * 1.8}px ${fontSize * 1.6}px`, display: "flex", flexDirection: "column", justifyContent: "space-between", ...studioSurface, ...riseStyleOf(reveal, fontSize * 2)
                    }}>
                        <div style={{fontFamily: look.bodyFont, fontSize: fontSize * 0.95, fontWeight: 600, color: look.inkSecondary, letterSpacing: look.name === "night" ? "0.06em" : "0", textTransform: look.name === "night" ? "uppercase" : "none"}}>
                            {column.plan}
                        </div>
                        <div>
                            <div style={{fontFamily: look.headlineFont, fontSize: fontSize * 2.9, fontWeight: look.headlineWeight, letterSpacing: look.headlineTracking, color: look.ink, lineHeight: 1, whiteSpace: "nowrap"}}>
                                {column.price}
                                {column.period && <span style={{fontSize: fontSize * 1.15, color: look.inkSecondary, fontWeight: 500, letterSpacing: 0}}>{column.period}</span>}
                            </div>
                            <div style={{marginTop: fontSize * 0.9, fontFamily: look.bodyFont, fontSize: fontSize * 1.15, color: look.inkSecondary, lineHeight: 1.35}}>
                                {column.detail}
                            </div>
                        </div>
                    </div>
                );
            })}
        </div>
    );
};

const PHONE_VIEWPORT_WIDTH = 390;
const PHONE_VIEWPORT_HEIGHT = 844;

export const PhoneFrame: React.FC<{look: Look; width: number; file: string; style?: React.CSSProperties}> = ({look, width, file, style}) => {
    const bezel = width * 0.035;
    const screenWidth = width - bezel * 2;
    const screenHeight = screenWidth * PHONE_VIEWPORT_HEIGHT / PHONE_VIEWPORT_WIDTH;
    return (
        <div style={{
            width, padding: bezel, borderRadius: width * 0.16, background: look.appearance === "dark" ? "#1b1c1f" : "#1d1d1f",
            boxShadow: look.name === "night" ? "0 0 0 1px rgba(255,255,255,0.14), 0 50px 100px -20px rgba(0,0,0,0.9)" : "0 50px 100px -24px rgba(30,15,0,0.45), 0 16px 34px -12px rgba(30,15,0,0.3)",
            ...style
        }}>
            <div style={{width: screenWidth, height: screenHeight, borderRadius: width * 0.13, overflow: "hidden", position: "relative", background: "#000"}}>
                <Img src={staticFile(file)} style={{width: screenWidth, height: screenHeight, display: "block"}}/>
            </div>
        </div>
    );
};

export const PhonesVisual: React.FC<VisualProps> = ({look, width, height}) => {
    const desktopWidth = width * 0.86;
    const phoneWidth = width * 0.3;
    return (
        <div style={{position: "relative", width, height}}>
            <div style={{position: "absolute", left: 0, top: height * 0.04}}>
                <ScreenFrame look={look} media={{kind: "image", file: screenFileOf(look, "calendar")}} width={desktopWidth}/>
            </div>
            <PhoneFrame look={look} width={phoneWidth} file={`phone/${look.appearance}/tasks.png`} style={{position: "absolute", right: phoneWidth * 0.62, bottom: -height * 0.1}}/>
            <PhoneFrame look={look} width={phoneWidth} file={`phone/${look.appearance}/notes.png`} style={{position: "absolute", right: 0, bottom: -height * 0.02}}/>
        </div>
    );
};

type FeatureIconName = "tasks" | "boards" | "calendar" | "notes" | "files" | "agents" | "server" | "themes";

const FeatureIcon: React.FC<{name: FeatureIconName; size: number; color: string}> = ({name, size, color}) => {
    const stroke = {fill: "none", stroke: color, strokeWidth: 1.7, strokeLinecap: "round" as const, strokeLinejoin: "round" as const};
    const paths: Record<FeatureIconName, React.ReactNode> = {
        tasks: <><rect x="3.5" y="3.5" width="17" height="17" rx="4" {...stroke}/><path d="M8 12.2 L10.8 15 L16.2 9.2" {...stroke}/></>,
        boards: <><rect x="3.5" y="3.5" width="17" height="17" rx="4" {...stroke}/><path d="M9 7.5 V14.5 M15 7.5 V11.5 M12 7.5 V16.5" {...stroke}/></>,
        calendar: <><rect x="3.5" y="5" width="17" height="15.5" rx="3.5" {...stroke}/><path d="M3.5 10 H20.5 M8 3 V7 M16 3 V7" {...stroke}/></>,
        notes: <><path d="M6.5 3.5 H14 L18.5 8 V20.5 H6.5 Z" {...stroke}/><path d="M14 3.5 V8 H18.5 M9.5 12.5 H15.5 M9.5 16 H14" {...stroke}/></>,
        files: <><path d="M3.5 7 C3.5 5.6 4.6 4.5 6 4.5 H9.5 L11.5 6.8 H18 C19.4 6.8 20.5 7.9 20.5 9.3 V17.5 C20.5 18.9 19.4 20 18 20 H6 C4.6 20 3.5 18.9 3.5 17.5 Z" {...stroke}/></>,
        agents: <><path d="M12 3 L13.8 9.2 L20 11 L13.8 12.8 L12 19 L10.2 12.8 L4 11 L10.2 9.2 Z" {...stroke}/><path d="M18.5 3.5 L19.1 5.4 L21 6 L19.1 6.6 L18.5 8.5 L17.9 6.6 L16 6 L17.9 5.4 Z" {...stroke}/></>,
        server: <><rect x="3.5" y="4" width="17" height="7" rx="2.5" {...stroke}/><rect x="3.5" y="13" width="17" height="7" rx="2.5" {...stroke}/><path d="M7.5 7.5 H7.6 M7.5 16.5 H7.6" {...stroke} strokeWidth={2.6}/></>,
        themes: <><path d="M12 3.5 C7.3 3.5 3.5 7.3 3.5 12 C3.5 16.7 7.3 20.5 12 20.5 C13.2 20.5 13.8 19.6 13.4 18.6 C13 17.5 13.7 16.4 14.9 16.4 H16.8 C18.9 16.4 20.5 14.7 20.5 12.6 C20.5 7.6 16.7 3.5 12 3.5 Z" {...stroke}/><path d="M8 11 H8.1 M11 7.6 H11.1 M15.3 8.6 H15.4" {...stroke} strokeWidth={2.6}/></>
    };
    return <svg width={size} height={size} viewBox="0 0 24 24" style={{flexShrink: 0, display: "block"}}>{paths[name]}</svg>;
};

const FEATURE_TILES: {icon: FeatureIconName; name: string; detail: string}[] = [
    {icon: "tasks", name: "Tasks", detail: "Checklists, sub tasks, reminders"},
    {icon: "boards", name: "Boards", detail: "Status and sprint boards"},
    {icon: "calendar", name: "Calendar", detail: "Drag to plan, Google sync"},
    {icon: "notes", name: "Notes", detail: "Notebooks with history"},
    {icon: "files", name: "Files", detail: "Folders and access control"},
    {icon: "agents", name: "AI agents", detail: "MCP for Claude and ChatGPT"},
    {icon: "server", name: "Self-hosted", detail: "Docker Compose, AGPL\u20113.0"},
    {icon: "themes", name: "Themes", detail: "64 themes, 9 fonts"}
];

export const FeaturesVisual: React.FC<VisualProps> = ({look, width, height, seconds = FULLY_REVEALED_SECONDS}) => {
    const columns = 4;
    const gap = width * 0.018;
    const tileWidth = (width - gap * (columns - 1)) / columns;
    const tileHeight = (height - gap) / 2;
    const fontSize = width * 0.02;
    const tileBackground = look.name === "night" ? "rgba(255,255,255,0.035)" : look.name === "ember" ? "rgba(255,255,255,0.14)" : "#f5f5f7";
    const tileBorder = look.name === "night" ? `1px solid ${look.hairline}` : look.name === "ember" ? "1px solid rgba(255,255,255,0.3)" : "none";
    const iconColor = look.name === "ember" ? "#ffffff" : look.name === "night" ? JINEAR_ORANGE : look.accent;
    const studioSurface = look.name === "studio" ? frostedSurfaceStyle(width * 0.018) : {};
    return (
        <div style={{width, height, display: "flex", flexWrap: "wrap", gap}}>
            {FEATURE_TILES.map((tile, tileIndex) => {
                const reveal = revealOf(seconds, 0.15 + tileIndex * 0.08, 0.4);
                return (
                    <div key={tile.name} style={{
                        width: tileWidth, height: tileHeight, background: tileBackground, border: tileBorder, borderRadius: width * 0.014,
                        padding: fontSize * 1.2, boxSizing: "border-box", display: "flex", flexDirection: "column", justifyContent: "space-between", ...studioSurface, ...riseStyleOf(reveal, fontSize)
                    }}>
                        <FeatureIcon name={tile.icon} size={fontSize * 2} color={iconColor}/>
                        <div>
                            <div style={{fontFamily: look.headlineFont, fontWeight: look.name === "paper" || look.name === "studio" ? 600 : look.headlineWeight, fontSize: fontSize * 1.35, color: look.ink, letterSpacing: "-0.015em"}}>{tile.name}</div>
                            <div style={{marginTop: fontSize * 0.25, fontFamily: look.bodyFont, fontSize: fontSize * 0.88, color: look.inkSecondary, lineHeight: 1.3}}>{tile.detail}</div>
                        </div>
                    </div>
                );
            })}
        </div>
    );
};

export const fadeBetween = (frame: number, range: [number, number], values: [number, number]) =>
    interpolate(frame, range, values, {extrapolateLeft: "clamp", extrapolateRight: "clamp"});

export const CollageVisual: React.FC<VisualProps> = ({look, width}) => {
    const sideWidth = width * 0.62;
    const frontWidth = width * 0.78;
    return (
        <div style={{position: "relative", width, height: width * 0.6}}>
            <div style={{position: "absolute", left: 0, top: width * 0.03, transform: "rotate(-3deg)", transformOrigin: "100% 100%", opacity: 0.98}}>
                <ScreenFrame look={look} media={{kind: "image", file: screenFileOf(look, "calendar")}} width={sideWidth}/>
            </div>
            <div style={{position: "absolute", right: 0, top: width * 0.03, transform: "rotate(3deg)", transformOrigin: "0% 100%", opacity: 0.98}}>
                <ScreenFrame look={look} media={{kind: "image", file: screenFileOf(look, "notes")}} width={sideWidth}/>
            </div>
            <div style={{position: "absolute", left: (width - frontWidth) / 2, top: width * 0.075}}>
                <ScreenFrame look={look} media={{kind: "image", file: screenFileOf(look, "tasks")}} width={frontWidth}/>
            </div>
        </div>
    );
};

export const LightDarkVisual: React.FC<VisualProps & {revealShare?: number}> = ({look, width, revealShare = 1}) => {
    const height = Math.round(width * APP_VIEWPORT_HEIGHT / APP_VIEWPORT_WIDTH);
    const splitPercent = 50 * revealShare + (1 - revealShare) * 100;
    return (
        <div style={{width, height, borderRadius: width * 0.012, overflow: "hidden", position: "relative", border: look.frameBorder, boxShadow: look.frameShadow}}>
            <Img src={staticFile("themes/jinear-classic-light.png")} style={{position: "absolute", left: 0, top: 0, width, height}}/>
            <Img src={staticFile("themes/jinear-classic-dark.png")} style={{position: "absolute", left: 0, top: 0, width, height, clipPath: `polygon(${splitPercent + 6}% 0%, 100% 0%, 100% 100%, ${splitPercent - 6}% 100%)`}}/>
        </div>
    );
};
