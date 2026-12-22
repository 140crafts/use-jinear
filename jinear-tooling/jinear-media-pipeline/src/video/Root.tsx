import React from "react";
import {Composition, continueRender, delayRender} from "remotion";
import {TourStepVideo} from "./TourStepVideo";
import type {TourStepVideoProps, TutorialVideoProps} from "./tutorialTimeline";
import {TutorialVideo} from "./TutorialVideo";
import {framesOf, SCREEN_HEIGHT, SCREEN_WIDTH, tutorialSectionsOf, VIDEO_FRAMES_PER_SECOND, VIDEO_HEIGHT, VIDEO_WIDTH} from "./tutorialVideoLayout";

const BRAND_FONT_STYLESHEET_URL = "https://fonts.googleapis.com/css2?family=Hanken+Grotesk:wght@500;600;800&display=block";

const loadBrandFont = () => {
    const fontLoading = delayRender("Loading the brand font");
    const stylesheet = document.createElement("link");
    stylesheet.rel = "stylesheet";
    stylesheet.href = BRAND_FONT_STYLESHEET_URL;
    stylesheet.onload = () => {
        const weights = ["500", "600", "800"].map((weight) => document.fonts.load(`${weight} 40px 'Hanken Grotesk'`));
        Promise.all(weights).finally(() => continueRender(fontLoading));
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
