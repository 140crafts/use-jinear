import React from "react";
import {AbsoluteFill, OffthreadVideo, staticFile, useCurrentFrame} from "remotion";
import {screenCameraAt, transformOfCamera} from "./screenCamera";
import type {TourStepVideoProps} from "./tutorialTimeline";
import {SCREEN_HEIGHT, SCREEN_WIDTH, VIDEO_FRAMES_PER_SECOND} from "./tutorialVideoLayout";

export const TourStepVideo: React.FC<TourStepVideoProps> = ({recordingFileName, timeline}) => {
    const frame = useCurrentFrame();
    const camera = screenCameraAt(frame / VIDEO_FRAMES_PER_SECOND, timeline);
    return (
        <AbsoluteFill style={{background: "#000", overflow: "hidden"}}>
            <div style={{width: SCREEN_WIDTH, height: SCREEN_HEIGHT, transformOrigin: "0 0", transform: transformOfCamera(camera)}}>
                <OffthreadVideo src={staticFile(recordingFileName)} muted style={{width: SCREEN_WIDTH, height: SCREEN_HEIGHT, display: "block"}}/>
            </div>
        </AbsoluteFill>
    );
};
