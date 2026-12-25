import React from "react";
import {Composition, continueRender, delayRender, Still} from "remotion";
import {GuidePoster} from "./GuidePoster";
import {introductionSectionsOf} from "./introductionLayout";
import {IntroductionVideo} from "./IntroductionVideo";
import {TourStepVideo} from "./TourStepVideo";
import type {GuidePosterProps, IntroductionVideoProps, TourStepVideoProps, TutorialVideoProps} from "./tutorialTimeline";
import {TutorialVideo} from "./TutorialVideo";
import {framesOf, SCREEN_HEIGHT, SCREEN_WIDTH, tutorialSectionsOf, VIDEO_FRAMES_PER_SECOND, VIDEO_HEIGHT, VIDEO_WIDTH} from "./tutorialVideoLayout";

const BRAND_FONT_STYLESHEET_URL = "https://fonts.googleapis.com/css2?family=Hanken+Grotesk:wght@500;600;800&family=Rubik+Mono+One&display=block";

const loadBrandFont = () => {
    const fontLoading = delayRender("Loading the brand font");
    const stylesheet = document.createElement("link");
    stylesheet.rel = "stylesheet";
    stylesheet.href = BRAND_FONT_STYLESHEET_URL;
    stylesheet.onload = () => {
        const fonts = ["500 40px 'Hanken Grotesk'", "600 40px 'Hanken Grotesk'", "800 40px 'Hanken Grotesk'", "40px 'Rubik Mono One'"];
        Promise.all(fonts.map((font) => document.fonts.load(font))).finally(() => continueRender(fontLoading));
    };
    stylesheet.onerror = () => continueRender(fontLoading);
    document.head.appendChild(stylesheet);
};

loadBrandFont();

const PREVIEW_PROPS: TutorialVideoProps = {
    title: "Tutorial title",
    subtitle: "Tutorial subtitle",
    recordingFileName: "preview.mp4",
    timeline: {durationSeconds: 5, viewportWidth: 1440, viewportHeight: 900, captions: [], cameraMoves: []}
};

const TOUR_STEP_PREVIEW_PROPS: TourStepVideoProps = {
    recordingFileName: "preview.mp4",
    timeline: {durationSeconds: 5, viewportWidth: 1280, viewportHeight: 800, captions: [], cameraMoves: []}
};

const INTRODUCTION_PREVIEW_PROPS: IntroductionVideoProps = {
    title: "Introduction title",
    subtitle: "Introduction subtitle",
    chapters: [{title: "Chapter title", excerpts: [{recordingFileName: "preview.mp4", timeline: PREVIEW_PROPS.timeline, startSeconds: 0, endSeconds: 5}]}]
};

const GUIDE_POSTER_PREVIEW_PROPS: GuidePosterProps = {title: "Guide title", subtitle: "Guide subtitle"};

export const Root: React.FC = () => (
    <>
        <Composition
            id="Tutorial"
            component={TutorialVideo}
            width={VIDEO_WIDTH}
            height={VIDEO_HEIGHT}
            fps={VIDEO_FRAMES_PER_SECOND}
            durationInFrames={1}
            defaultProps={PREVIEW_PROPS}
            calculateMetadata={({props}) => ({durationInFrames: tutorialSectionsOf(props.timeline).totalFrames})}
        />
        <Composition
            id="Introduction"
            component={IntroductionVideo}
            width={VIDEO_WIDTH}
            height={VIDEO_HEIGHT}
            fps={VIDEO_FRAMES_PER_SECOND}
            durationInFrames={1}
            defaultProps={INTRODUCTION_PREVIEW_PROPS}
            calculateMetadata={({props}) => ({durationInFrames: introductionSectionsOf(props.chapters).totalFrames})}
        />
        <Still id="GuidePoster" component={GuidePoster} width={VIDEO_WIDTH} height={VIDEO_HEIGHT} defaultProps={GUIDE_POSTER_PREVIEW_PROPS}/>
        <Composition
            id="TourStep"
            component={TourStepVideo}
            width={SCREEN_WIDTH}
            height={SCREEN_HEIGHT}
            fps={VIDEO_FRAMES_PER_SECOND}
            durationInFrames={1}
            defaultProps={TOUR_STEP_PREVIEW_PROPS}
            calculateMetadata={({props}) => ({durationInFrames: framesOf(props.timeline.durationSeconds)})}
        />
    </>
);
