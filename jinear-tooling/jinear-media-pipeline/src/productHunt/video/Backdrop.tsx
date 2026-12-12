import React from "react";
import {AbsoluteFill} from "remotion";
import type {Look} from "./looks";

const NIGHT_GRID_SIZE = 64;

export const Backdrop: React.FC<{look: Look; children?: React.ReactNode; glowShift?: number}> = ({look, children, glowShift = 0}) => (
    <AbsoluteFill style={{background: look.background, overflow: "hidden"}}>
        <AbsoluteFill style={{background: look.backgroundLayer, transform: `translateX(${glowShift}px)`}}/>
        {look.name === "night" && (
            <AbsoluteFill style={{
                backgroundImage: `linear-gradient(rgba(255,255,255,0.035) 1px, transparent 1px), linear-gradient(90deg, rgba(255,255,255,0.035) 1px, transparent 1px)`,
                backgroundSize: `${NIGHT_GRID_SIZE}px ${NIGHT_GRID_SIZE}px`,
                maskImage: "radial-gradient(ellipse 70% 60% at 50% 30%, black 0%, transparent 75%)",
                WebkitMaskImage: "radial-gradient(ellipse 70% 60% at 50% 30%, black 0%, transparent 75%)"
            }}/>
        )}
        {children}
    </AbsoluteFill>
);
