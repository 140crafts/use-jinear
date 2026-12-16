import React from "react";
import {AbsoluteFill, Easing, interpolate, Sequence, spring, useCurrentFrame} from "remotion";
import type {PointerTrack} from "../pointerTrack";
import {Backdrop} from "./Backdrop";
import {FILM_FPS, FILM_HEIGHT, FILM_WIDTH, type FeatureScene, type FilmProps, type FilmScene, sceneStartFramesOf} from "./filmScenes";
import {JINEAR_ORANGE, LOOKS, type Look, WORDMARK_FONT} from "./looks";
import {RecordingFrame} from "./RecordingFrame";
import {ScreenFrame, toolbarHeightOf} from "./ScreenFrame";
import {type StageRectangle, StageClip, StudioStage} from "./StudioStage";
import {Chip, Eyebrow, gradientTextStyle, Headline, Wordmark} from "./Typography";
import {agentTimingsOf, ChatCard, FeaturesVisual, PricingVisual, screenFileOf, TerminalVisual, ThemeStripes} from "./Visuals";
import {AGENT_CONVERSATION} from "./agentConversation";

const clampedInterpolate = (value: number, input: number[], output: number[], easing?: (input: number) => number) =>
    interpolate(value, input, output, {extrapolateLeft: "clamp", extrapolateRight: "clamp", easing});

const EntranceSkipContext = React.createContext(false);

const useEntrance = (delayFrames: number, durationFrames = 22) => {
    const frame = useCurrentFrame();
    const skipEntrance = React.useContext(EntranceSkipContext);
    if (skipEntrance) {
        return 1;
    }
    return spring({frame: frame - delayFrames, fps: FILM_FPS, config: {damping: 200}, durationInFrames: durationFrames});
};

const riseIn = (progress: number, distance: number, look: Look): React.CSSProperties => ({
    opacity: progress,
    transform: `translateY(${(1 - progress) * distance}px)`,
    filter: look.name === "night" || look.name === "studio" ? `blur(${(1 - progress) * 10}px)` : undefined
});

const STUDIO_FILM_STAGE: StageRectangle = {left: 64, top: 204, width: FILM_WIDTH - 128, height: FILM_HEIGHT - 204 - 64};
const STUDIO_FILM_STAGE_RADIUS = 40;
const STUDIO_FILM_WINDOW_WIDTH = 1480;
const STUDIO_FILM_WINDOW_TOP = 64;

const useStageDrift = () => {
    const frame = useCurrentFrame();
    return Math.sin(frame / FILM_FPS * 0.35);
};

const StudioTitleArea: React.FC<{look: Look; eyebrow?: string; title: string; accent?: string}> = ({look, eyebrow, title, accent}) => (
    <SceneTitle look={look} eyebrow={eyebrow} title={title} accent={accent} align="center" titleSize={66}
        style={{position: "absolute", left: 0, right: 0, top: 0, height: STUDIO_FILM_STAGE.top, justifyContent: "center"}}/>
);

const SceneTitle: React.FC<{look: Look; eyebrow?: string; title: string; accent?: string; align: "center" | "left"; titleSize: number; breakAccent?: boolean; style?: React.CSSProperties}> = ({look, eyebrow, title, accent, align, titleSize, breakAccent, style}) => {
    const eyebrowProgress = useEntrance(4);
    const titleProgress = useEntrance(9);
    return (
        <div style={{display: "flex", flexDirection: "column", alignItems: align === "center" ? "center" : "flex-start", gap: titleSize * 0.28, ...style}}>
            {eyebrow && <div style={riseIn(eyebrowProgress, 18, look)}><Eyebrow look={look} size={titleSize * 0.36} text={eyebrow} align={align}/></div>}
            <div style={riseIn(titleProgress, 26, look)}>
                <Headline look={look} size={titleSize} title={title} accent={accent} align={align} breakAccent={breakAccent}/>
            </div>
        </div>
    );
};

const frameHeightOf = (width: number) => Math.round(width * 900 / 1440) + toolbarHeightOf(width);

const FeatureSceneView: React.FC<{look: Look; scene: FeatureScene; track: PointerTrack | undefined; frameCount: number}> = ({look, scene, track, frameCount}) => {
    const frame = useCurrentFrame();
    const frameEntrance = useEntrance(0, 30);
    const drift = useStageDrift();
    if (look.name === "ember") {
        const frameWidth = 1180;
        const frameTop = (FILM_HEIGHT - frameHeightOf(frameWidth)) / 2;
        return (
            <Backdrop look={look}>
                <SceneTitle look={look} eyebrow={scene.eyebrow} title={scene.title} accent={scene.accent} align="left" titleSize={86} breakAccent={true}
                    style={{position: "absolute", left: 100, width: 560, top: 0, bottom: 0, justifyContent: "center"}}/>
                <div style={{position: "absolute", left: 680, top: frameTop, opacity: frameEntrance, transform: `translateX(${(1 - frameEntrance) * 80}px)`}}>
                    <RecordingFrame look={look} playback={scene} track={track} width={frameWidth} frameCount={frameCount}/>
                </div>
            </Backdrop>
        );
    }
    if (look.name === "night") {
        const tilt = clampedInterpolate(frame, [0, 50], [24, 0], Easing.bezier(0.2, 0.7, 0.2, 1));
        const lift = clampedInterpolate(frame, [0, 50], [140, 0], Easing.bezier(0.2, 0.7, 0.2, 1));
        const frameWidth = 1440;
        return (
            <Backdrop look={look}>
                <SceneTitle look={look} eyebrow={scene.eyebrow} title={scene.title} accent={scene.accent} align="center" titleSize={64}
                    style={{position: "absolute", left: 0, right: 0, top: 40}}/>
                <div style={{position: "absolute", left: (FILM_WIDTH - frameWidth) / 2, top: 205, opacity: frameEntrance, transform: `perspective(2600px) translateY(${lift}px) rotateX(${tilt}deg)`, transformOrigin: "50% 100%"}}>
                    <RecordingFrame look={look} playback={scene} track={track} width={frameWidth} frameCount={frameCount}/>
                </div>
            </Backdrop>
        );
    }
    if (look.name === "studio") {
        const windowLeft = (STUDIO_FILM_STAGE.width - STUDIO_FILM_WINDOW_WIDTH) / 2;
        return (
            <Backdrop look={look}>
                <StudioTitleArea look={look} eyebrow={scene.eyebrow} title={scene.title} accent={scene.accent}/>
                <StudioStage rectangle={STUDIO_FILM_STAGE} radius={STUDIO_FILM_STAGE_RADIUS} drift={drift}>
                    <div style={{position: "absolute", left: windowLeft, top: STUDIO_FILM_WINDOW_TOP, opacity: frameEntrance, transform: `translateY(${(1 - frameEntrance) * 70}px)`}}>
                        <RecordingFrame look={look} playback={scene} track={track} width={STUDIO_FILM_WINDOW_WIDTH} frameCount={frameCount} height={STUDIO_FILM_STAGE.height - STUDIO_FILM_WINDOW_TOP + 24}/>
                    </div>
                </StudioStage>
            </Backdrop>
        );
    }
    const frameWidth = 1400;
    return (
        <Backdrop look={look}>
            <SceneTitle look={look} title={scene.title} accent={scene.accent} align="center" titleSize={56}
                style={{position: "absolute", left: 0, right: 0, top: 52}}/>
            <div style={{position: "absolute", left: (FILM_WIDTH - frameWidth) / 2, top: 158, opacity: frameEntrance, transform: `translateY(${(1 - frameEntrance) * 50}px)`}}>
                <RecordingFrame look={look} playback={scene} track={track} width={frameWidth} frameCount={frameCount}/>
            </div>
        </Backdrop>
    );
};

const KineticScene: React.FC<{look: Look; words: string[]; finale?: string}> = ({look, words, finale}) => {
    const frame = useCurrentFrame();
    const wordGapFrames = 11;
    const finaleStart = words.length * wordGapFrames + 14;
    const wordsFade = finale ? clampedInterpolate(frame, [finaleStart - 4, finaleStart + 8], [1, 0.32]) : 1;
    const size = look.name === "paper" ? 120 : 128;
    return (
        <Backdrop look={look}>
            <AbsoluteFill style={{justifyContent: "center", alignItems: "center", flexDirection: "column", gap: 24}}>
                <div style={{display: "flex", gap: size * 0.28, fontFamily: look.headlineFont, fontWeight: look.headlineWeight, letterSpacing: look.headlineTracking, fontSize: size, color: look.ink, opacity: wordsFade}}>
                    {words.map((word, wordIndex) => {
                        const progress = spring({frame: frame - wordIndex * wordGapFrames, fps: FILM_FPS, config: {damping: 200}, durationInFrames: 16});
                        return <span key={word} style={riseIn(progress, 40, look)}>{word}</span>;
                    })}
                </div>
                {finale && (() => {
                    const progress = spring({frame: frame - finaleStart, fps: FILM_FPS, config: {damping: 200}, durationInFrames: 18});
                    return (
                        <div style={{fontFamily: look.headlineFont, fontWeight: look.headlineWeight, letterSpacing: look.headlineTracking, fontSize: size, color: look.name === "ember" ? "#2a1608" : JINEAR_ORANGE, ...riseIn(progress, 40, look)}}>
                            <span style={look.name === "studio" ? gradientTextStyle : undefined}>{finale}</span>
                        </div>
                    );
                })()}
            </AbsoluteFill>
        </Backdrop>
    );
};

const LogoScene: React.FC<{look: Look; tagline: string}> = ({look, tagline}) => {
    const frame = useCurrentFrame();
    const logoProgress = useEntrance(0, 26);
    const taglineProgress = useEntrance(14);
    const letterSpacing = clampedInterpolate(frame, [0, 60], [0.32, 0.16], Easing.out(Easing.cubic));
    return (
        <Backdrop look={look}>
            <AbsoluteFill style={{justifyContent: "center", alignItems: "center", flexDirection: "column", gap: 44}}>
                {look.name === "cream" || look.name === "studio" ? (
                    <div style={riseIn(logoProgress, 30, look)}><Wordmark look={look} size={look.name === "studio" ? 124 : 110}/></div>
                ) : (
                    <div style={{fontFamily: look.name === "paper" ? look.bodyFont : WORDMARK_FONT, fontWeight: look.name === "paper" ? 600 : 400, fontSize: look.name === "paper" ? 120 : 150, letterSpacing: `${letterSpacing + (look.name === "paper" ? 0.08 : 0)}em`, color: look.ink, ...riseIn(logoProgress, 30, look)}}>
                        JINEAR<span style={{color: look.name === "ember" ? "#2a1608" : JINEAR_ORANGE}}>.</span>
                    </div>
                )}
                <div style={{fontFamily: look.bodyFont, fontSize: 40, color: look.inkSecondary, letterSpacing: "-0.01em", ...riseIn(taglineProgress, 20, look)}}>{tagline}</div>
            </AbsoluteFill>
        </Backdrop>
    );
};

const TitledScene: React.FC<{look: Look; title: string; accent?: string; children: React.ReactNode}> = ({look, title, accent, children}) => {
    const drift = useStageDrift();
    if (look.name === "studio") {
        return (
            <Backdrop look={look}>
                <StudioTitleArea look={look} title={title} accent={accent}/>
                <StudioStage rectangle={STUDIO_FILM_STAGE} radius={STUDIO_FILM_STAGE_RADIUS} drift={drift}/>
                <StageClip rectangle={STUDIO_FILM_STAGE} radius={STUDIO_FILM_STAGE_RADIUS}>{children}</StageClip>
            </Backdrop>
        );
    }
    return (
        <Backdrop look={look}>
            <SceneTitle look={look} title={title} accent={accent} align="center" titleSize={look.name === "night" ? 64 : 58} style={{position: "absolute", left: 0, right: 0, top: 56}}/>
            {children}
        </Backdrop>
    );
};

const AgentScene: React.FC<{look: Look; title: string; accent?: string; speed?: number}> = ({look, title, accent, speed = 1}) => {
    const frame = useCurrentFrame();
    const seconds = (frame / FILM_FPS) * speed;
    const timings = agentTimingsOf(AGENT_CONVERSATION, 0.6);
    const noteAt = timings[timings.length - 1].replyAt;
    const noteProgress = clampedInterpolate(seconds, [noteAt, noteAt + 0.7], [0, 1], Easing.bezier(0.2, 0.7, 0.2, 1));
    const chatProgress = useEntrance(2, 24);
    const isStudio = look.name === "studio";
    return (
        <TitledScene look={look} title={title} accent={accent}>
            <div style={{position: "absolute", left: 880, top: isStudio ? 268 : 220, opacity: noteProgress, transform: `translateX(${(1 - noteProgress) * 120}px)`}}>
                <ScreenFrame look={look} media={{kind: "image", file: screenFileOf(look, "mcp-note")}} width={900} focus={{x: 312, y: 60, width: 1110}}/>
            </div>
            <div style={{position: "absolute", left: interpolate(noteProgress, [0, 1], [610, 140]), top: isStudio ? 250 : 210, ...riseIn(chatProgress, 40, look)}}>
                <ChatCard look={look} width={700} height={isStudio ? 730 : 820} seconds={seconds} startSeconds={0.6}/>
            </div>
        </TitledScene>
    );
};

const TerminalScene: React.FC<{look: Look; title: string; accent?: string; speed?: number}> = ({look, title, accent, speed = 1}) => {
    const frame = useCurrentFrame();
    const terminalProgress = useEntrance(2, 24);
    return (
        <TitledScene look={look} title={title} accent={accent}>
            <div style={{position: "absolute", left: 260, top: look.name === "studio" ? 262 : 220, ...riseIn(terminalProgress, 40, look)}}>
                <TerminalVisual look={look} width={1400} height={look.name === "studio" ? 700 : 800} seconds={(frame / FILM_FPS) * speed - 0.3} fontScale={1.05}/>
            </div>
        </TitledScene>
    );
};

const StripesScene: React.FC<{look: Look; title: string; accent?: string}> = ({look, title, accent}) => {
    const frame = useCurrentFrame();
    const reveal = clampedInterpolate(frame, [6, 60], [0.001, 1], Easing.bezier(0.3, 0.6, 0.2, 1));
    return (
        <TitledScene look={look} title={title} accent={accent}>
            <div style={{position: "absolute", left: 260, top: look.name === "studio" ? 268 : 230}}>
                <ThemeStripes look={look} width={1400} height={0} revealShare={reveal}/>
            </div>
        </TitledScene>
    );
};

const PricingScene: React.FC<{look: Look; title: string; accent?: string}> = ({look, title, accent}) => {
    const frame = useCurrentFrame();
    return (
        <TitledScene look={look} title={title} accent={accent}>
            <div style={{position: "absolute", left: 200, top: 330}}>
                <PricingVisual look={look} width={1520} height={500} seconds={frame / FILM_FPS - 0.2}/>
            </div>
        </TitledScene>
    );
};

const FeaturesScene: React.FC<{look: Look; title: string; accent?: string}> = ({look, title, accent}) => {
    const frame = useCurrentFrame();
    return (
        <TitledScene look={look} title={title} accent={accent}>
            <div style={{position: "absolute", left: 160, top: 300}}>
                <FeaturesVisual look={look} width={1600} height={560} seconds={frame / FILM_FPS - 0.2}/>
            </div>
        </TitledScene>
    );
};

const END_CHIPS = ["Open source · AGPL-3.0", "Self-host with Docker", "Free for 2 people", "MCP for AI agents"];

const EndScene: React.FC<{look: Look; tagline: string}> = ({look, tagline}) => {
    const logoProgress = useEntrance(0, 24);
    const taglineProgress = useEntrance(10);
    const chipsProgress = useEntrance(18);
    const urlProgress = useEntrance(26);
    return (
        <Backdrop look={look}>
            <AbsoluteFill style={{justifyContent: "center", alignItems: "center", flexDirection: "column", gap: 40}}>
                <div style={riseIn(logoProgress, 30, look)}><Wordmark look={look} size={look.name === "paper" ? 84 : 110}/></div>
                <div style={{...riseIn(taglineProgress, 20, look)}}>
                    <Headline look={look} size={58} title={tagline} align="center"/>
                </div>
                <div style={{display: "flex", gap: 14, ...riseIn(chipsProgress, 16, look)}}>
                    {END_CHIPS.map((chip) => <Chip key={chip} look={look} size={24} text={chip}/>)}
                </div>
                <div style={{marginTop: 16, fontFamily: look.headlineFont, fontWeight: 600, fontSize: 44, letterSpacing: "-0.01em", color: look.name === "ember" ? "#2a1608" : JINEAR_ORANGE, ...riseIn(urlProgress, 16, look)}}>
                    <span style={look.name === "studio" ? gradientTextStyle : undefined}>jinear.co</span>
                </div>
            </AbsoluteFill>
        </Backdrop>
    );
};

const SceneView: React.FC<{look: Look; scene: FilmScene; pointerTracks: Record<string, PointerTrack>; frameCount: number}> = ({look, scene, pointerTracks, frameCount}) => {
    switch (scene.kind) {
        case "kinetic":
            return <KineticScene look={look} words={scene.words} finale={scene.finale}/>;
        case "logo":
            return <LogoScene look={look} tagline={scene.tagline}/>;
        case "feature":
            return <FeatureSceneView look={look} scene={scene} track={pointerTracks[`${look.appearance}/${scene.recording}`]} frameCount={frameCount}/>;
        case "agent":
            return <AgentScene look={look} title={scene.title} accent={scene.accent} speed={scene.speed}/>;
        case "terminal":
            return <TerminalScene look={look} title={scene.title} accent={scene.accent} speed={scene.speed}/>;
        case "stripes":
            return <StripesScene look={look} title={scene.title} accent={scene.accent}/>;
        case "pricing":
            return <PricingScene look={look} title={scene.title} accent={scene.accent}/>;
        case "features":
            return <FeaturesScene look={look} title={scene.title} accent={scene.accent}/>;
        case "end":
            return <EndScene look={look} tagline={scene.tagline}/>;
    }
};

const SceneTransition: React.FC<{look: Look; transitionFrames: number; isFirst: boolean; children: React.ReactNode}> = ({look, transitionFrames, isFirst, children}) => {
    const frame = useCurrentFrame();
    if (isFirst) {
        return <AbsoluteFill>{children}</AbsoluteFill>;
    }
    const progress = clampedInterpolate(frame, [0, transitionFrames], [0, 1], Easing.inOut(Easing.cubic));
    const scale = look.name === "night" ? 1.04 - 0.04 * progress : 1;
    return <AbsoluteFill style={{opacity: progress, transform: `scale(${scale})`}}>{children}</AbsoluteFill>;
};

export const Film: React.FC<FilmProps> = ({lookName, scenes, pointerTracks, transitionSeconds}) => {
    const look = LOOKS[lookName];
    const {startFrames, transitionFrames} = sceneStartFramesOf(scenes, transitionSeconds);
    return (
        <AbsoluteFill style={{background: look.background}}>
            {scenes.map((scene, sceneIndex) => {
                const frameCount = Math.round(scene.seconds * FILM_FPS);
                return (
                    <Sequence key={sceneIndex} from={startFrames[sceneIndex]} durationInFrames={frameCount}>
                        <SceneTransition look={look} transitionFrames={transitionFrames} isFirst={sceneIndex === 0}>
                            <EntranceSkipContext.Provider value={scene.skipEntrance ?? false}>
                                <SceneView look={look} scene={scene} pointerTracks={pointerTracks} frameCount={frameCount}/>
                            </EntranceSkipContext.Provider>
                        </SceneTransition>
                    </Sequence>
                );
            })}
        </AbsoluteFill>
    );
};

