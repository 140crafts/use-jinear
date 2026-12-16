import React from "react";
import {Composition, continueRender, delayRender} from "remotion";
import {GALLERY_HEIGHT, GALLERY_WIDTH, GalleryMotion, type GalleryMotionProps, GallerySlide, type GallerySlideProps} from "./GallerySlide";
import {Film} from "./Film";
import {FILM_FPS, FILM_HEIGHT, FILM_WIDTH, type FilmProps, sceneStartFramesOf} from "./filmScenes";
import {FONT_STYLESHEET_URL, LOADED_FONT_FACES} from "./looks";
import {Thumbnail, THUMBNAIL_FPS, THUMBNAIL_FRAME_COUNTS, THUMBNAIL_SIZE, type ThumbnailProps} from "./Thumbnail";
import {VIDEO_THUMBNAIL_HEIGHT, VIDEO_THUMBNAIL_WIDTH, VideoThumbnail, type VideoThumbnailProps} from "./VideoThumbnail";

const loadFonts = () => {
    const fontLoading = delayRender("Loading the fonts");
    const stylesheet = document.createElement("link");
    stylesheet.rel = "stylesheet";
    stylesheet.href = FONT_STYLESHEET_URL;
    stylesheet.onload = () => {
        Promise.all(LOADED_FONT_FACES.map((fontFace) => document.fonts.load(fontFace))).finally(() => continueRender(fontLoading));
    };
    stylesheet.onerror = () => continueRender(fontLoading);
    document.head.appendChild(stylesheet);
};

loadFonts();

const GALLERY_PREVIEW_PROPS: GallerySlideProps = {lookName: "paper", slideId: "01-hero"};

const GALLERY_MOTION_PREVIEW_PROPS: GalleryMotionProps = {lookName: "paper", slideId: "08-self-host", seconds: 4, pointerTracks: {}};

const THUMBNAIL_PREVIEW_PROPS: ThumbnailProps = {variant: "board"};

const VIDEO_THUMBNAIL_PREVIEW_PROPS: VideoThumbnailProps = {variant: "studio-own"};

const FILM_PREVIEW_PROPS: FilmProps = {lookName: "night", scenes: [{kind: "logo", tagline: "Preview", seconds: 3}], pointerTracks: {}, transitionSeconds: 0.5};

export const ProductHuntRoot: React.FC = () => (
    <>
        <Composition id="GallerySlide" component={GallerySlide} width={GALLERY_WIDTH} height={GALLERY_HEIGHT} fps={30} durationInFrames={1} defaultProps={GALLERY_PREVIEW_PROPS}/>
        <Composition
            id="GalleryMotion"
            component={GalleryMotion}
            width={GALLERY_WIDTH}
            height={GALLERY_HEIGHT}
            fps={30}
            durationInFrames={1}
            defaultProps={GALLERY_MOTION_PREVIEW_PROPS}
            calculateMetadata={({props}) => ({durationInFrames: Math.round(props.seconds * 30)})}
        />
        <Composition
            id="Film"
            component={Film}
            width={FILM_WIDTH}
            height={FILM_HEIGHT}
            fps={FILM_FPS}
            durationInFrames={1}
            defaultProps={FILM_PREVIEW_PROPS}
            calculateMetadata={({props}) => ({durationInFrames: sceneStartFramesOf(props.scenes, props.transitionSeconds).totalFrames})}
        />
        <Composition
            id="Thumbnail"
            component={Thumbnail}
            width={THUMBNAIL_SIZE}
            height={THUMBNAIL_SIZE}
            fps={THUMBNAIL_FPS}
            durationInFrames={1}
            defaultProps={THUMBNAIL_PREVIEW_PROPS}
            calculateMetadata={({props}) => ({durationInFrames: THUMBNAIL_FRAME_COUNTS[props.variant]})}
        />
        <Composition id="VideoThumbnail" component={VideoThumbnail} width={VIDEO_THUMBNAIL_WIDTH} height={VIDEO_THUMBNAIL_HEIGHT} fps={30} durationInFrames={1} defaultProps={VIDEO_THUMBNAIL_PREVIEW_PROPS}/>
    </>
);
