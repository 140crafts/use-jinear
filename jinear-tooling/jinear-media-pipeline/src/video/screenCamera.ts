import {Easing} from "remotion";
import type {CameraMove, TutorialTimeline} from "./tutorialTimeline";
import {SCREEN_HEIGHT, SCREEN_WIDTH} from "./tutorialVideoLayout";

export interface ScreenCamera {
    scale: number;
    centerX: number;
    centerY: number;
}

const CAMERA_TRANSITION_SECONDS = 0.8;
const easeCamera = Easing.bezier(0.65, 0, 0.35, 1);

const WIDE_CAMERA: ScreenCamera = {scale: 1, centerX: SCREEN_WIDTH / 2, centerY: SCREEN_HEIGHT / 2};

const clamp = (value: number, minimum: number, maximum: number) => Math.min(maximum, Math.max(minimum, value));

const keptInsideScreen = (camera: ScreenCamera): ScreenCamera => {
    const halfVisibleWidth = SCREEN_WIDTH / (2 * camera.scale);
    const halfVisibleHeight = SCREEN_HEIGHT / (2 * camera.scale);
    return {
        scale: camera.scale,
        centerX: clamp(camera.centerX, halfVisibleWidth, SCREEN_WIDTH - halfVisibleWidth),
        centerY: clamp(camera.centerY, halfVisibleHeight, SCREEN_HEIGHT - halfVisibleHeight)
    };
};

const cameraOfMove = (move: CameraMove, timeline: TutorialTimeline): ScreenCamera => {
    if (!move.focus) {
        return WIDE_CAMERA;
    }
    const pixelRatio = SCREEN_WIDTH / timeline.viewportWidth;
    return keptInsideScreen({
        scale: move.scale,
        centerX: (move.focus.x + move.focus.width / 2) * pixelRatio,
        centerY: (move.focus.y + move.focus.height / 2) * pixelRatio
    });
};

const blendedCamera = (from: ScreenCamera, to: ScreenCamera, progress: number): ScreenCamera => keptInsideScreen({
    scale: from.scale + (to.scale - from.scale) * progress,
    centerX: from.centerX + (to.centerX - from.centerX) * progress,
    centerY: from.centerY + (to.centerY - from.centerY) * progress
});

const transitionProgressOf = (elapsedSeconds: number) => easeCamera(clamp(elapsedSeconds / CAMERA_TRANSITION_SECONDS, 0, 1));

export const screenCameraAt = (seconds: number, timeline: TutorialTimeline): ScreenCamera => {
    let fromCamera = WIDE_CAMERA;
    let toCamera = WIDE_CAMERA;
    let transitionStartSeconds = Number.NEGATIVE_INFINITY;
    for (const move of timeline.cameraMoves) {
        if (move.startSeconds > seconds) {
            break;
        }
        fromCamera = blendedCamera(fromCamera, toCamera, transitionProgressOf(move.startSeconds - transitionStartSeconds));
        toCamera = cameraOfMove(move, timeline);
        transitionStartSeconds = move.startSeconds;
    }
    return blendedCamera(fromCamera, toCamera, transitionProgressOf(seconds - transitionStartSeconds));
};

export const transformOfCamera = (camera: ScreenCamera) =>
    `translate(${SCREEN_WIDTH / 2 - camera.centerX * camera.scale}px, ${SCREEN_HEIGHT / 2 - camera.centerY * camera.scale}px) scale(${camera.scale})`;
