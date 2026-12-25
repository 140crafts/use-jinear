import React from "react";
import {AbsoluteFill} from "remotion";
import type {GuidePosterProps} from "./tutorialTimeline";
import {BRAND} from "./tutorialVideoLayout";

const POSTER_TEXT_COLOR = "#fbfbfb";
const POSTER_BACKGROUND = "radial-gradient(ellipse 1500px 1100px at 0% 0%, #f7802b 0%, rgba(247,128,43,0) 70%), #f56e0f";

export const GuidePoster: React.FC<GuidePosterProps> = ({title, subtitle}) => (
    <AbsoluteFill style={{background: POSTER_BACKGROUND, color: POSTER_TEXT_COLOR, padding: "120px 150px 40px", fontFamily: BRAND.fontFamily}}>
        <div style={{display: "flex", justifyContent: "space-between", alignItems: "center"}}>
            <div style={{fontSize: 38, fontWeight: 600, letterSpacing: "0.22em", opacity: 0.9}}>GUIDE</div>
            <div style={{fontFamily: "'Rubik Mono One', sans-serif", fontSize: 104, lineHeight: 1, letterSpacing: "0.06em"}}>JINEAR</div>
        </div>
        <div style={{flex: 1, display: "flex", flexDirection: "column", justifyContent: "center"}}>
            <div style={{maxWidth: 1300, fontSize: 156, fontWeight: 800, letterSpacing: "-0.04em", lineHeight: 1, textWrap: "balance"}}>{title}</div>
            <div style={{marginTop: 44, maxWidth: 1380, fontSize: 54, fontWeight: 500, lineHeight: 1.3, opacity: 0.9, textWrap: "balance"}}>{subtitle}</div>
            <div style={{marginTop: 56, width: 150, height: 10, borderRadius: 5, background: POSTER_TEXT_COLOR}}/>
        </div>
    </AbsoluteFill>
);
