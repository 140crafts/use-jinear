import React from "react";
import {JINEAR_ORANGE, type Look, STUDIO_GRADIENT, WORDMARK_FONT} from "./looks";

interface TextProps {
    look: Look;
    size: number;
    align?: "left" | "center";
    style?: React.CSSProperties;
}

export const Eyebrow: React.FC<TextProps & {text: string}> = ({look, size, text, align = "left", style}) => {
    if (look.name === "night") {
        return (
            <div style={{fontFamily: look.monoFont, fontSize: size * 0.82, fontWeight: 500, letterSpacing: "0.08em", textTransform: "uppercase", color: look.accent, textAlign: align, ...style}}>
                {text}
            </div>
        );
    }
    if (look.name === "cream") {
        return (
            <div style={{fontFamily: look.monoFont, fontSize: size * 0.9, fontWeight: 500, letterSpacing: "0.1em", textTransform: "uppercase", color: look.inkTertiary, textAlign: align, ...style}}>
                {text}
            </div>
        );
    }
    if (look.name === "studio") {
        return (
            <div style={{fontFamily: look.bodyFont, fontSize: size * 1.08, fontWeight: 600, letterSpacing: "-0.005em", color: look.inkSecondary, textAlign: align, ...style}}>
                {text}
            </div>
        );
    }
    if (look.name === "ember") {
        return (
            <div style={{fontFamily: look.bodyFont, fontSize: size, fontWeight: 700, letterSpacing: "0.16em", textTransform: "uppercase", color: look.inkSecondary, textAlign: align, ...style}}>
                {text}
            </div>
        );
    }
    return (
        <div style={{fontFamily: look.bodyFont, fontSize: size, fontWeight: 600, letterSpacing: "0.01em", color: look.accent, textAlign: align, ...style}}>
            {text}
        </div>
    );
};

export const gradientTextStyle: React.CSSProperties = {
    backgroundImage: STUDIO_GRADIENT, WebkitBackgroundClip: "text", backgroundClip: "text", color: "transparent",
    WebkitBoxDecorationBreak: "clone", boxDecorationBreak: "clone"
};

const accentStyleOf = (look: Look): React.CSSProperties => {
    if (look.name === "studio") {
        return gradientTextStyle;
    }
    if (look.name === "night") {
        return {color: look.inkSecondary};
    }
    if (look.name === "ember") {
        return {color: "#2a1608"};
    }
    if (look.name === "cream") {
        return {color: look.accent};
    }
    return {color: look.inkTertiary};
};

const titleStyleOf = (look: Look): React.CSSProperties => look.name === "night"
    ? {backgroundImage: "linear-gradient(180deg, #ffffff 0%, #d9dce1 100%)", WebkitBackgroundClip: "text", backgroundClip: "text", color: "transparent"}
    : {color: look.ink};

export const Headline: React.FC<TextProps & {title: string; accent?: string; breakAccent?: boolean}> = ({look, size, title, accent, align = "left", breakAccent = false, style}) => (
    <div style={{
        fontFamily: look.headlineFont, fontSize: size, fontWeight: look.headlineWeight, letterSpacing: look.headlineTracking,
        lineHeight: 1.04, textAlign: align, textWrap: "balance", ...style
    }}>
        <span style={titleStyleOf(look)}>{title}</span>
        {accent && (breakAccent ? <br/> : " ")}
        {accent && <span style={accentStyleOf(look)}>{accent}</span>}
    </div>
);

export const Subtitle: React.FC<TextProps & {text: string}> = ({look, size, text, align = "left", style}) => (
    <div style={{fontFamily: look.bodyFont, fontSize: size, fontWeight: look.name === "ember" ? 500 : 400, lineHeight: 1.4, color: look.inkSecondary, textAlign: align, textWrap: "balance", letterSpacing: look.name === "paper" || look.name === "studio" ? "-0.01em" : "-0.005em", ...style}}>
        {text}
    </div>
);

export const Wordmark: React.FC<{look: Look; size: number; style?: React.CSSProperties}> = ({look, size, style}) => {
    if (look.name === "studio") {
        return (
            <div style={{fontFamily: look.headlineFont, fontSize: size * 1.3, fontWeight: 600, letterSpacing: "-0.02em", color: look.ink, whiteSpace: "nowrap", lineHeight: 1, ...style}}>
                Jinear<span style={{color: JINEAR_ORANGE}}>.</span>
            </div>
        );
    }
    if (look.name === "cream") {
        return (
            <div style={{fontFamily: look.headlineFont, fontSize: size * 1.35, fontWeight: 800, letterSpacing: "-0.03em", color: look.ink, whiteSpace: "nowrap", lineHeight: 1, ...style}}>
                jinear<span style={{color: JINEAR_ORANGE}}>.</span>co
            </div>
        );
    }
    if (look.name === "paper") {
        return (
            <div style={{fontFamily: look.bodyFont, fontSize: size, fontWeight: 600, letterSpacing: "0.3em", color: look.ink, whiteSpace: "nowrap", ...style}}>
                JINEAR<span style={{color: JINEAR_ORANGE}}>.</span>
            </div>
        );
    }
    return (
        <div style={{fontFamily: WORDMARK_FONT, fontSize: size, letterSpacing: "0.12em", color: look.ink, whiteSpace: "nowrap", lineHeight: 1, ...style}}>
            JINEAR{look.name === "night" && <span style={{color: JINEAR_ORANGE}}>.</span>}
        </div>
    );
};

export const Chip: React.FC<{look: Look; size: number; text: string; style?: React.CSSProperties}> = ({look, size, text, style}) => (
    <div style={{
        display: "inline-flex", alignItems: "center", padding: `${size * 0.36}px ${size * 0.8}px`, borderRadius: 999,
        background: look.chipBackground, color: look.chipInk, fontFamily: look.bodyFont, fontSize: size, fontWeight: 500,
        border: look.name === "night" ? `1px solid ${look.hairline}` : "none", whiteSpace: "nowrap", ...style
    }}>
        {text}
    </div>
);
