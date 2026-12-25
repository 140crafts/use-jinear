import React from "react";
import {AbsoluteFill, interpolate, Sequence, useCurrentFrame} from "remotion";
import {introductionSectionsOf} from "./introductionLayout";
import {OutroCard, Screen, TitleCard, useRiseIn} from "./TutorialVideo";
import type {IntroductionVideoProps} from "./tutorialTimeline";
import {BRAND} from "./tutorialVideoLayout";

const ChapterCard: React.FC<{title: string; frames: number; fadeFrames: number}> = ({title, frames, fadeFrames}) => {
    const frame = useCurrentFrame();
    const titleStyle = useRiseIn(3);
    const opacity = interpolate(frame, [0, fadeFrames, frames - fadeFrames, frames], [0, 1, 1, 0], {extrapolateLeft: "clamp", extrapolateRight: "clamp"});
    return (
        <AbsoluteFill style={{background: BRAND.background, justifyContent: "center", padding: "0 220px", opacity, fontFamily: BRAND.fontFamily}}>
            <div style={{width: 96, height: 6, borderRadius: 3, background: BRAND.accent, ...titleStyle}}/>
            <div style={{marginTop: 40, fontSize: 88, fontWeight: 800, letterSpacing: "-0.035em", lineHeight: 1.02, color: BRAND.ink, ...titleStyle}}>
                {title}
            </div>
        </AbsoluteFill>
    );
};

export const IntroductionVideo: React.FC<IntroductionVideoProps> = ({title, subtitle, chapters}) => {
    const sections = introductionSectionsOf(chapters);
    return (
        <AbsoluteFill style={{background: BRAND.background}}>
            {sections.placedChapters.map((chapter) => (
                <React.Fragment key={chapter.title}>
                    {chapter.excerpts.map(({excerpt, startFrame, frames}) => (
                        <Sequence key={startFrame} from={startFrame} durationInFrames={frames}>
                            <Screen recordingFileName={excerpt.recordingFileName} timeline={excerpt.timeline} startSeconds={excerpt.startSeconds} fadeFrames={sections.fadeFrames}/>
                        </Sequence>
                    ))}
                    <Sequence from={chapter.cardStartFrame} durationInFrames={chapter.cardFrames}>
                        <ChapterCard title={chapter.title} frames={chapter.cardFrames} fadeFrames={sections.fadeFrames}/>
                    </Sequence>
                </React.Fragment>
            ))}
            <Sequence from={0} durationInFrames={sections.introFrames + sections.fadeFrames}>
                <TitleCard title={title} subtitle={subtitle} fadeOutFromFrame={sections.introFrames} fadeFrames={sections.fadeFrames}/>
            </Sequence>
            <Sequence from={sections.outroStartFrame} durationInFrames={sections.outroFrames}>
                <OutroCard fadeFrames={sections.fadeFrames}/>
            </Sequence>
        </AbsoluteFill>
    );
};
