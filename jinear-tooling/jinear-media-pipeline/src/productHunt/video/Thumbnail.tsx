import React from "react";
import {AbsoluteFill, Easing, interpolate, interpolateColors, spring, useCurrentFrame} from "remotion";
import {JINEAR_ORANGE, WORDMARK_FONT} from "./looks";

export type ThumbnailVariant = "wordmark" | "letter" | "letter-dark" | "wordmark-dark" | "check" | "board" | "letters" | "themes" | "studio" | "studio-letter" | "studio-glow";

export interface ThumbnailProps extends Record<string, unknown> {
    variant: ThumbnailVariant;
}

export const THUMBNAIL_SIZE = 240;
export const THUMBNAIL_FPS = 30;

export const THUMBNAIL_FRAME_COUNTS: Record<ThumbnailVariant, number> = {
    "wordmark": 1,
    "letter": 1,
    "letter-dark": 1,
    "wordmark-dark": 1,
    "check": 84,
    "board": 96,
    "letters": 90,
    "themes": 120,
    "studio": 1,
    "studio-letter": 1,
    "studio-glow": 120
};

const ORANGE_BACKGROUND = `radial-gradient(160px 160px at 30% 25%, #f88a3a 0%, rgba(248,138,58,0) 100%), ${JINEAR_ORANGE}`;
const CREAM = "#fffaf5";

const STUDIO_ICON_SHINE = "radial-gradient(120% 80% at 50% -12%, rgba(255,255,255,0.42) 0%, rgba(255,255,255,0) 58%)";
const STUDIO_ICON_BACKGROUND = `${STUDIO_ICON_SHINE}, linear-gradient(135deg, #ff9a3c 0%, #f5612a 32%, #f2416b 66%, #9b5cf6 100%)`;

const clamped = (value: number, input: number[], output: number[], easing?: (input: number) => number) =>
    interpolate(value, input, output, {extrapolateLeft: "clamp", extrapolateRight: "clamp", easing});

const Wordmark: React.FC<{color: string; size: number; dotColor?: string; letterOpacities?: number[]; letterOffsets?: number[]}> = ({color, size, dotColor, letterOpacities, letterOffsets}) => (
    <div style={{fontFamily: WORDMARK_FONT, fontSize: size, letterSpacing: "0.1em", color, display: "flex", lineHeight: 1, marginRight: "-0.1em"}}>
        {"JINEAR".split("").map((letter, letterIndex) => (
            <span key={letterIndex} style={{opacity: letterOpacities?.[letterIndex] ?? 1, transform: `translateY(${letterOffsets?.[letterIndex] ?? 0}px)`, display: "inline-block"}}>{letter}</span>
        ))}
        {dotColor && <span style={{color: dotColor}}>.</span>}
    </div>
);

const CheckThumbnail: React.FC = () => {
    const frame = useCurrentFrame();
    const boxDraw = clamped(frame, [4, 26], [0, 1], Easing.inOut(Easing.cubic));
    const checkDraw = clamped(frame, [24, 40], [0, 1], Easing.out(Easing.cubic));
    const fill = clamped(frame, [36, 46], [0, 1]);
    const pop = spring({frame: frame - 36, fps: THUMBNAIL_FPS, config: {damping: 9, stiffness: 160}, durationInFrames: 22});
    const fadeAway = clamped(frame, [72, 84], [1, 0]);
    const boxPerimeter = 4 * 108;
    const checkLength = 110;
    return (
        <AbsoluteFill style={{background: ORANGE_BACKGROUND, justifyContent: "center", alignItems: "center"}}>
            <svg width={160} height={160} viewBox="0 0 160 160" style={{opacity: fadeAway, transform: `scale(${0.92 + 0.08 * pop})`}}>
                <rect x="26" y="26" width="108" height="108" rx="28" fill={CREAM} fillOpacity={fill} stroke={CREAM} strokeWidth="10"
                    strokeDasharray={boxPerimeter} strokeDashoffset={boxPerimeter * (1 - boxDraw)}/>
                <path d="M52 82 L72 102 L110 60" fill="none" stroke={fill > 0.5 ? JINEAR_ORANGE : CREAM} strokeWidth="13" strokeLinecap="round" strokeLinejoin="round"
                    strokeDasharray={checkLength} strokeDashoffset={checkLength * (1 - checkDraw)}/>
            </svg>
        </AbsoluteFill>
    );
};

const BOARD_COLUMN_X = [30, 92, 154];
const BOARD_CARD_SIZE = {width: 56, height: 30};

const BoardThumbnail: React.FC = () => {
    const frame = useCurrentFrame();
    const travel = clamped(frame, [18, 52], [0, 1], Easing.inOut(Easing.cubic));
    const lift = clamped(frame, [12, 18, 52, 58], [0, 1, 1, 0]);
    const done = clamped(frame, [56, 64], [0, 1]);
    const reset = clamped(frame, [84, 96], [1, 0]);
    const movingCardX = interpolate(travel, [0, 1], [BOARD_COLUMN_X[0], BOARD_COLUMN_X[2]]);
    const movingCardY = 70 - lift * 8;
    const staticCards = [
        {x: BOARD_COLUMN_X[0], y: 110}, {x: BOARD_COLUMN_X[0], y: 150},
        {x: BOARD_COLUMN_X[1], y: 70}, {x: BOARD_COLUMN_X[1], y: 110},
        {x: BOARD_COLUMN_X[2], y: 110}
    ];
    return (
        <AbsoluteFill style={{background: ORANGE_BACKGROUND}}>
            <svg width={240} height={240} viewBox="0 0 240 240">
                {BOARD_COLUMN_X.map((columnX) => <rect key={columnX} x={columnX - 4} y={40} width={BOARD_CARD_SIZE.width + 8} height={164} rx={12} fill="rgba(255,255,255,0.16)"/>)}
                {BOARD_COLUMN_X.map((columnX) => <rect key={`title-${columnX}`} x={columnX + 4} y={50} width={28} height={6} rx={3} fill="rgba(255,250,245,0.7)"/>)}
                {staticCards.map((card) => <rect key={`${card.x}-${card.y}`} x={card.x} y={card.y} width={BOARD_CARD_SIZE.width} height={BOARD_CARD_SIZE.height} rx={7} fill={CREAM} opacity={0.92}/>)}
                <g opacity={reset} transform={`translate(${movingCardX} ${movingCardY}) rotate(${lift * -4} 28 15)`}>
                    <rect width={BOARD_CARD_SIZE.width} height={BOARD_CARD_SIZE.height} rx={7} fill={CREAM} style={{filter: lift > 0 ? "drop-shadow(0 6px 8px rgba(80,25,0,0.35))" : "none"}}/>
                    <circle cx={14} cy={15} r={7} fill={done > 0 ? "#30a46c" : "none"} stroke={done > 0 ? "#30a46c" : "#c9c2ba"} strokeWidth={2} opacity={1}/>
                    <path d="M10.5 15.2 L13.2 17.8 L17.8 12.6" fill="none" stroke="#ffffff" strokeWidth={2.2} strokeLinecap="round" strokeLinejoin="round" opacity={done}/>
                    <rect x={25} y={11} width={22} height={4} rx={2} fill="#c9c2ba"/>
                    <rect x={25} y={18} width={14} height={4} rx={2} fill="#e2dcd5"/>
                </g>
            </svg>
        </AbsoluteFill>
    );
};

const LettersThumbnail: React.FC = () => {
    const frame = useCurrentFrame();
    const letterProgress = "JINEAR".split("").map((_, letterIndex) => spring({frame: frame - 6 - letterIndex * 5, fps: THUMBNAIL_FPS, config: {damping: 12, stiffness: 170}, durationInFrames: 24}));
    const dotProgress = spring({frame: frame - 44, fps: THUMBNAIL_FPS, config: {damping: 8, stiffness: 200}, durationInFrames: 20});
    const fadeAway = clamped(frame, [78, 90], [1, 0]);
    return (
        <AbsoluteFill style={{background: ORANGE_BACKGROUND, justifyContent: "center", alignItems: "center"}}>
            <div style={{opacity: fadeAway, display: "flex", alignItems: "baseline"}}>
                <Wordmark color={CREAM} size={34} letterOpacities={letterProgress} letterOffsets={letterProgress.map((progress) => (1 - progress) * -40)}/>
                <span style={{fontFamily: WORDMARK_FONT, fontSize: 34, color: "#2a1608", transform: `scale(${dotProgress})`, display: "inline-block"}}>.</span>
            </div>
        </AbsoluteFill>
    );
};

const THEME_BACKGROUNDS = [JINEAR_ORANGE, "#282a36", "#1a1b26", "#eff1f5", "#2e3440", "#fdf6e3", JINEAR_ORANGE];
const THEME_INKS = [CREAM, "#ff79c6", "#7aa2f7", "#8839ef", "#88c0d0", "#cb4b16", CREAM];

const ThemesThumbnail: React.FC = () => {
    const frame = useCurrentFrame();
    const steps = THEME_BACKGROUNDS.map((_, stepIndex) => stepIndex * 20);
    const background = interpolateColors(frame, steps, THEME_BACKGROUNDS);
    const ink = interpolateColors(frame, steps, THEME_INKS);
    return (
        <AbsoluteFill style={{background, justifyContent: "center", alignItems: "center"}}>
            <Wordmark color={ink} size={34}/>
        </AbsoluteFill>
    );
};

const STUDIO_GLOW_BLOBS = [
    {color: "#ff9a3c", centerX: 28, centerY: 26, radius: 20, phase: 0},
    {color: "#f2416b", centerX: 74, centerY: 40, radius: 20, phase: 2.1},
    {color: "#9b5cf6", centerX: 52, centerY: 80, radius: 18, phase: 4.2}
];

const StudioGlowThumbnail: React.FC = () => {
    const frame = useCurrentFrame();
    const angle = (frame / THUMBNAIL_FRAME_COUNTS["studio-glow"]) * Math.PI * 2;
    const blobLayers = STUDIO_GLOW_BLOBS.map((blob) => {
        const blobX = blob.centerX + blob.radius * Math.cos(angle + blob.phase);
        const blobY = blob.centerY + blob.radius * Math.sin(angle + blob.phase);
        return `radial-gradient(75% 75% at ${blobX}% ${blobY}%, ${blob.color} 0%, rgba(255,255,255,0) 72%)`;
    });
    return (
        <AbsoluteFill style={{background: [STUDIO_ICON_SHINE, ...blobLayers, "#f5612a"].join(", "), justifyContent: "center", alignItems: "center"}}>
            <Wordmark color="#ffffff" size={34}/>
        </AbsoluteFill>
    );
};

export const Thumbnail: React.FC<ThumbnailProps> = ({variant}) => {
    switch (variant) {
        case "wordmark":
            return <AbsoluteFill style={{background: ORANGE_BACKGROUND, justifyContent: "center", alignItems: "center"}}><Wordmark color={CREAM} size={34}/></AbsoluteFill>;
        case "wordmark-dark":
            return <AbsoluteFill style={{background: "#0b0b0c", justifyContent: "center", alignItems: "center"}}><Wordmark color="#f7f8f8" size={32} dotColor={JINEAR_ORANGE}/></AbsoluteFill>;
        case "letter":
            return (
                <AbsoluteFill style={{background: ORANGE_BACKGROUND, justifyContent: "center", alignItems: "center"}}>
                    <div style={{fontFamily: WORDMARK_FONT, fontSize: 116, color: CREAM, lineHeight: 1, marginTop: 8, marginLeft: 22}}>J<span style={{color: "#2a1608", marginLeft: "-0.32em"}}>.</span></div>
                </AbsoluteFill>
            );
        case "letter-dark":
            return (
                <AbsoluteFill style={{background: "#0b0b0c", justifyContent: "center", alignItems: "center"}}>
                    <div style={{fontFamily: WORDMARK_FONT, fontSize: 116, color: "#f7f8f8", lineHeight: 1, marginTop: 8, marginLeft: 22}}>J<span style={{color: JINEAR_ORANGE, marginLeft: "-0.32em"}}>.</span></div>
                </AbsoluteFill>
            );
        case "check":
            return <CheckThumbnail/>;
        case "board":
            return <BoardThumbnail/>;
        case "letters":
            return <LettersThumbnail/>;
        case "themes":
            return <ThemesThumbnail/>;
        case "studio":
            return <AbsoluteFill style={{background: STUDIO_ICON_BACKGROUND, justifyContent: "center", alignItems: "center"}}><Wordmark color="#ffffff" size={34}/></AbsoluteFill>;
        case "studio-letter":
            return (
                <AbsoluteFill style={{background: STUDIO_ICON_BACKGROUND, justifyContent: "center", alignItems: "center"}}>
                    <div style={{fontFamily: WORDMARK_FONT, fontSize: 116, color: "#ffffff", lineHeight: 1, marginTop: 8, marginLeft: 22}}>J<span style={{marginLeft: "-0.32em"}}>.</span></div>
                </AbsoluteFill>
            );
        case "studio-glow":
            return <StudioGlowThumbnail/>;
    }
};
