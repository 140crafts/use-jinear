import {prefersReducedMotion} from "@/util/prefersReducedMotion";
import React, {useEffect, useRef} from "react";
import styles from "./Confetti.module.css";

interface ConfettiProps {
    onEnd: () => void;
}

interface ConfettiPiece {
    x: number;
    y: number;
    velocityX: number;
    velocityY: number;
    width: number;
    height: number;
    rotation: number;
    rotationSpeed: number;
    flipPhase: number;
    flipSpeed: number;
    color: string;
}

const COLOR_VARIABLES = ["--c-accent", "--c-accent-light-x2", "--c-link-color", "--c-SUCCESS_GREEN", "--c-ERROR_RED"];
const PIECES_PER_CORNER = 80;
const GRAVITY = 900;
const AIR_RESISTANCE = 1.4;
const FADE_START_SECONDS = 2.8;
const DURATION_SECONDS = 3.8;
const LONGEST_FRAME_SECONDS = 0.05;

const randomBetween = (min: number, max: number) => min + Math.random() * (max - min);

const createPiecesOfCorner = (corner: "left" | "right", width: number, height: number, colors: string[]): ConfettiPiece[] => {
    const inwards = corner == "left" ? 1 : -1;
    const horizontalReach = Math.max(500, Math.min(width, 1600));
    return Array.from({length: PIECES_PER_CORNER}, (_, index) => ({
        x: corner == "left" ? 0 : width,
        y: height * 0.85,
        velocityX: inwards * randomBetween(0.1, 1) * horizontalReach,
        velocityY: -randomBetween(0.9, 2) * Math.max(height, 500),
        width: randomBetween(6, 11),
        height: randomBetween(8, 16),
        rotation: randomBetween(0, Math.PI * 2),
        rotationSpeed: randomBetween(-6, 6),
        flipPhase: randomBetween(0, Math.PI * 2),
        flipSpeed: randomBetween(5, 12),
        color: colors[index % colors.length],
    }));
};

const movePiece = (piece: ConfettiPiece, seconds: number) => {
    const slowdown = Math.exp(-AIR_RESISTANCE * seconds);
    piece.velocityX *= slowdown;
    piece.velocityY = piece.velocityY * slowdown + GRAVITY * seconds;
    piece.x += piece.velocityX * seconds;
    piece.y += piece.velocityY * seconds;
    piece.rotation += piece.rotationSpeed * seconds;
    piece.flipPhase += piece.flipSpeed * seconds;
};

const drawPiece = (context: CanvasRenderingContext2D, piece: ConfettiPiece) => {
    context.save();
    context.translate(piece.x, piece.y);
    context.rotate(piece.rotation);
    context.scale(1, Math.cos(piece.flipPhase));
    context.fillStyle = piece.color;
    context.fillRect(-piece.width / 2, -piece.height / 2, piece.width, piece.height);
    context.restore();
};

const Confetti: React.FC<ConfettiProps> = ({onEnd}) => {
    const canvasRef = useRef<HTMLCanvasElement>(null);

    useEffect(() => {
        const canvas = canvasRef.current;
        const context = canvas?.getContext("2d");
        if (!canvas || !context || prefersReducedMotion()) {
            onEnd();
            return;
        }
        const {clientWidth: width, clientHeight: height} = canvas;
        canvas.width = width * window.devicePixelRatio;
        canvas.height = height * window.devicePixelRatio;
        context.scale(window.devicePixelRatio, window.devicePixelRatio);

        const canvasStyle = getComputedStyle(canvas);
        const colors = COLOR_VARIABLES.map(variable => canvasStyle.getPropertyValue(variable));
        const pieces = [
            ...createPiecesOfCorner("left", width, height, colors),
            ...createPiecesOfCorner("right", width, height, colors),
        ];

        let elapsedSeconds = 0;
        let previousTime = performance.now();
        let frameId = 0;
        const drawFrame = (time: number) => {
            const seconds = Math.min(Math.max(time - previousTime, 0) / 1000, LONGEST_FRAME_SECONDS);
            previousTime = time;
            elapsedSeconds += seconds;
            if (elapsedSeconds >= DURATION_SECONDS) {
                onEnd();
                return;
            }
            context.clearRect(0, 0, width, height);
            context.globalAlpha = Math.min(1, (DURATION_SECONDS - elapsedSeconds) / (DURATION_SECONDS - FADE_START_SECONDS));
            pieces.forEach(piece => {
                movePiece(piece, seconds);
                drawPiece(context, piece);
            });
            frameId = requestAnimationFrame(drawFrame);
        };
        frameId = requestAnimationFrame(drawFrame);
        return () => cancelAnimationFrame(frameId);
    }, [onEnd]);

    return <canvas ref={canvasRef} className={styles.canvas}/>;
};

export default Confetti;
