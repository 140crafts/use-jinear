import React from "react";
import {STUDIO_WALLPAPER} from "./looks";

export interface StageRectangle {
    left: number;
    top: number;
    width: number;
    height: number;
}

export const frostedSurfaceStyle = (radius: number): React.CSSProperties => ({
    background: "rgba(255,255,255,0.58)",
    border: "1px solid rgba(255,255,255,0.8)",
    borderRadius: radius,
    boxShadow: "0 18px 40px -18px rgba(70,25,45,0.35), inset 0 1px 0 rgba(255,255,255,0.9)",
    backdropFilter: "blur(28px) saturate(170%)",
    WebkitBackdropFilter: "blur(28px) saturate(170%)"
});

export const StudioStage: React.FC<{rectangle: StageRectangle; radius: number; drift?: number; style?: React.CSSProperties; children?: React.ReactNode}> = ({rectangle, radius, drift = 0, style, children}) => (
    <div style={{position: "absolute", ...rectangle, borderRadius: radius, overflow: "hidden", ...style}}>
        <div style={{position: "absolute", left: -rectangle.width * 0.1, top: -rectangle.height * 0.1, width: rectangle.width * 1.2, height: rectangle.height * 1.2, background: STUDIO_WALLPAPER, transform: `translate(${drift * rectangle.width * 0.06}px, ${drift * rectangle.height * -0.04}px)`}}/>
        {children}
    </div>
);

export const StageClip: React.FC<{rectangle: StageRectangle; radius: number; children: React.ReactNode}> = ({rectangle, radius, children}) => (
    <div style={{position: "absolute", ...rectangle, borderRadius: radius, overflow: "hidden"}}>
        <div style={{position: "absolute", left: -rectangle.left, top: -rectangle.top}}>
            {children}
        </div>
    </div>
);
