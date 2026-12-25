import type React from "react";
import {useCallback, useEffect, useRef, useState} from "react";
import {flushSync} from "react-dom";

const TOUCH_LONG_PRESS_DURATION_IN_MILLISECONDS = 250;
const FINGER_MOVE_TOLERANCE_BEFORE_LIFT_IN_PIXELS = 10;
const MOUSE_MOVE_DISTANCE_TO_LIFT_IN_PIXELS = 5;
const SETTLE_DURATION_IN_MILLISECONDS = 180;
const SETTLE_EASING = "cubic-bezier(0.2, 0, 0, 1)";
export const ITEM_INDEX_ATTRIBUTE = "data-pointer-drag-to-reorder-index";

interface LiftedItem {
    itemRectsAtLift: DOMRect[];
    isHorizontal: boolean;
    targetIndex: number;
    pointerMovedAfterLift: boolean;
    isSettling: boolean;
}

interface PressedItem {
    pointerId: number;
    index: number;
    itemElement: HTMLElement;
    startClientX: number;
    startClientY: number;
    touchLiftTimeoutId?: number;
    liftedItem?: LiftedItem;
}

interface ReorderInProgress {
    liftedIndex: number;
    targetIndex: number;
    isHorizontal: boolean;
    shiftDistanceOfOtherItemsInPixels: number;
}

export type PointerDragToReorderItemProps = Pick<
    React.HTMLAttributes<HTMLDivElement>,
    "style" | "onPointerDown" | "onPointerMove" | "onPointerUp" | "onPointerCancel" | "onClickCapture" | "onContextMenu" | "onDragStartCapture"
> & { [ITEM_INDEX_ATTRIBUTE]: number };

const limitBetween = (value: number, smallest: number, largest: number) => Math.min(Math.max(value, smallest), largest);

const startOfRect = (rect: DOMRect, isHorizontal: boolean) => (isHorizontal ? rect.left : rect.top);

const endOfRect = (rect: DOMRect, isHorizontal: boolean) => (isHorizontal ? rect.right : rect.bottom);

const translateAlongMainAxis = (distanceInPixels: number, isHorizontal: boolean) =>
    isHorizontal ? `translate3d(${distanceInPixels}px, 0, 0)` : `translate3d(0, ${distanceInPixels}px, 0)`;

export const usePointerDragToReorder = (moveItem: (fromIndex: number, toIndex: number) => void) => {
    const pressedItemRef = useRef<PressedItem | null>(null);
    const settleTimeoutIdRef = useRef<number | undefined>(undefined);
    const clickAfterLiftIsSuppressedRef = useRef<boolean>(false);
    const [reorderInProgress, setReorderInProgress] = useState<ReorderInProgress | null>(null);

    useEffect(() => {
        return () => {
            window.clearTimeout(pressedItemRef.current?.touchLiftTimeoutId);
            window.clearTimeout(settleTimeoutIdRef.current);
        };
    }, []);

    // The browser sees only a touchmove listener that exists before the touch starts, so it is added with the list and not on lift.
    const stopScrollOfListWhileItemIsLifted = useCallback((listElement: HTMLElement | null) => {
        const preventScrollWhileItemIsLifted = (e: TouchEvent) => {
            if (pressedItemRef.current?.liftedItem && e.cancelable) {
                e.preventDefault();
            }
        };
        listElement?.addEventListener("touchmove", preventScrollWhileItemIsLifted, {passive: false});
        return () => listElement?.removeEventListener("touchmove", preventScrollWhileItemIsLifted);
    }, []);

    const forgetPressedItemThatIsNotLifted = () => {
        window.clearTimeout(pressedItemRef.current?.touchLiftTimeoutId);
        pressedItemRef.current = null;
    };

    const liftPressedItem = (pressedItem: PressedItem) => {
        const itemElements = Array.from(
            pressedItem.itemElement.parentElement?.querySelectorAll<HTMLElement>(`:scope > [${ITEM_INDEX_ATTRIBUTE}]`) ?? []
        );
        const itemRectsAtLift = itemElements.map((itemElement) => itemElement.getBoundingClientRect());
        const [firstRect, secondRect] = itemRectsAtLift;
        const isHorizontal = secondRect == null || Math.abs(secondRect.left - firstRect.left) > Math.abs(secondRect.top - firstRect.top);
        const gapBetweenItems = secondRect == null ? 0 : startOfRect(secondRect, isHorizontal) - endOfRect(firstRect, isHorizontal);
        const liftedRect = itemRectsAtLift[pressedItem.index];
        const sizeOfLiftedItem = endOfRect(liftedRect, isHorizontal) - startOfRect(liftedRect, isHorizontal);
        pressedItem.liftedItem = {itemRectsAtLift, isHorizontal, targetIndex: pressedItem.index, pointerMovedAfterLift: false, isSettling: false};
        setReorderInProgress({
            liftedIndex: pressedItem.index,
            targetIndex: pressedItem.index,
            isHorizontal,
            shiftDistanceOfOtherItemsInPixels: sizeOfLiftedItem + gapBetweenItems
        });
    };

    const moveLiftedItemWithPointer = (pressedItem: PressedItem, liftedItem: LiftedItem, clientX: number, clientY: number) => {
        const {itemRectsAtLift, isHorizontal} = liftedItem;
        const liftedRect = itemRectsAtLift[pressedItem.index];
        const firstRect = itemRectsAtLift[0];
        const lastRect = itemRectsAtLift[itemRectsAtLift.length - 1];
        const mainAxisMove = limitBetween(
            isHorizontal ? clientX - pressedItem.startClientX : clientY - pressedItem.startClientY,
            startOfRect(firstRect, isHorizontal) - startOfRect(liftedRect, isHorizontal),
            endOfRect(lastRect, isHorizontal) - endOfRect(liftedRect, isHorizontal)
        );
        pressedItem.itemElement.style.transform = translateAlongMainAxis(mainAxisMove, isHorizontal);
        liftedItem.pointerMovedAfterLift = true;

        const centerOfLiftedItem = (startOfRect(liftedRect, isHorizontal) + endOfRect(liftedRect, isHorizontal)) / 2 + mainAxisMove;
        const countOfPassedItemsAfter = itemRectsAtLift
            .filter((rect, index) => index > pressedItem.index && centerOfLiftedItem > startOfRect(rect, isHorizontal)).length;
        const countOfPassedItemsBefore = itemRectsAtLift
            .filter((rect, index) => index < pressedItem.index && centerOfLiftedItem < endOfRect(rect, isHorizontal)).length;
        const targetIndex = pressedItem.index + countOfPassedItemsAfter - countOfPassedItemsBefore;
        if (targetIndex != liftedItem.targetIndex) {
            liftedItem.targetIndex = targetIndex;
            setReorderInProgress((current) => current && {...current, targetIndex});
        }
    };

    const settleLiftedItemAtIndexThenMoveIt = (pressedItem: PressedItem, liftedItem: LiftedItem, targetIndex: number) => {
        const {itemRectsAtLift, isHorizontal} = liftedItem;
        const {index, itemElement} = pressedItem;
        const mainAxisMoveToTargetPlace = targetIndex > index
            ? endOfRect(itemRectsAtLift[targetIndex], isHorizontal) - endOfRect(itemRectsAtLift[index], isHorizontal)
            : startOfRect(itemRectsAtLift[targetIndex], isHorizontal) - startOfRect(itemRectsAtLift[index], isHorizontal);
        liftedItem.isSettling = true;
        liftedItem.targetIndex = targetIndex;
        setReorderInProgress((current) => current && {...current, targetIndex});
        itemElement.style.transition = `transform ${SETTLE_DURATION_IN_MILLISECONDS}ms ${SETTLE_EASING}`;
        itemElement.style.transform = translateAlongMainAxis(mainAxisMoveToTargetPlace, isHorizontal);
        settleTimeoutIdRef.current = window.setTimeout(() => {
            itemElement.style.transition = "";
            itemElement.style.transform = "";
            pressedItemRef.current = null;
            // One synchronous render: a paint between the two changes would show the items at shifted places in the new order.
            flushSync(() => {
                setReorderInProgress(null);
                if (targetIndex != index) {
                    moveItem(index, targetIndex);
                }
            });
        }, SETTLE_DURATION_IN_MILLISECONDS);
    };

    const retrieveShiftStyleOfItemAt = (index: number): React.CSSProperties | undefined => {
        if (!reorderInProgress || index == reorderInProgress.liftedIndex) {
            return undefined;
        }
        const {liftedIndex, targetIndex, isHorizontal, shiftDistanceOfOtherItemsInPixels} = reorderInProgress;
        const shiftsTowardStart = liftedIndex < index && index <= targetIndex;
        const shiftsTowardEnd = targetIndex <= index && index < liftedIndex;
        const shiftInPixels = shiftsTowardStart ? -shiftDistanceOfOtherItemsInPixels : shiftsTowardEnd ? shiftDistanceOfOtherItemsInPixels : 0;
        return {transform: translateAlongMainAxis(shiftInPixels, isHorizontal)};
    };

    const pointerDragPropsOfItemAt = (index: number): PointerDragToReorderItemProps => ({
        [ITEM_INDEX_ATTRIBUTE]: index,
        style: retrieveShiftStyleOfItemAt(index),
        onPointerDown: (e) => {
            clickAfterLiftIsSuppressedRef.current = false;
            if (pressedItemRef.current?.liftedItem || !e.isPrimary || e.button != 0) {
                return;
            }
            forgetPressedItemThatIsNotLifted();
            const pressedItem: PressedItem = {
                pointerId: e.pointerId,
                index,
                itemElement: e.currentTarget,
                startClientX: e.clientX,
                startClientY: e.clientY
            };
            if (e.pointerType == "touch") {
                pressedItem.touchLiftTimeoutId = window.setTimeout(() => liftPressedItem(pressedItem), TOUCH_LONG_PRESS_DURATION_IN_MILLISECONDS);
            }
            pressedItemRef.current = pressedItem;
        },
        onPointerMove: (e) => {
            const pressedItem = pressedItemRef.current;
            if (!pressedItem || pressedItem.pointerId != e.pointerId || pressedItem.liftedItem?.isSettling) {
                return;
            }
            if (pressedItem.liftedItem) {
                moveLiftedItemWithPointer(pressedItem, pressedItem.liftedItem, e.clientX, e.clientY);
                return;
            }
            const pointerMoveDistance = Math.hypot(e.clientX - pressedItem.startClientX, e.clientY - pressedItem.startClientY);
            if (e.pointerType == "touch") {
                if (pointerMoveDistance > FINGER_MOVE_TOLERANCE_BEFORE_LIFT_IN_PIXELS) {
                    forgetPressedItemThatIsNotLifted();
                }
                return;
            }
            if (e.buttons == 0) {
                forgetPressedItemThatIsNotLifted();
                return;
            }
            if (pointerMoveDistance > MOUSE_MOVE_DISTANCE_TO_LIFT_IN_PIXELS) {
                liftPressedItem(pressedItem);
                pressedItem.itemElement.setPointerCapture(e.pointerId);
            }
        },
        onPointerUp: (e) => {
            const pressedItem = pressedItemRef.current;
            if (!pressedItem || pressedItem.pointerId != e.pointerId || pressedItem.liftedItem?.isSettling) {
                return;
            }
            if (!pressedItem.liftedItem) {
                forgetPressedItemThatIsNotLifted();
                return;
            }
            clickAfterLiftIsSuppressedRef.current = pressedItem.liftedItem.pointerMovedAfterLift;
            settleLiftedItemAtIndexThenMoveIt(pressedItem, pressedItem.liftedItem, pressedItem.liftedItem.targetIndex);
        },
        onPointerCancel: (e) => {
            const pressedItem = pressedItemRef.current;
            if (!pressedItem || pressedItem.pointerId != e.pointerId || pressedItem.liftedItem?.isSettling) {
                return;
            }
            if (!pressedItem.liftedItem) {
                forgetPressedItemThatIsNotLifted();
                return;
            }
            settleLiftedItemAtIndexThenMoveIt(pressedItem, pressedItem.liftedItem, pressedItem.index);
        },
        onClickCapture: (e) => {
            if (clickAfterLiftIsSuppressedRef.current) {
                clickAfterLiftIsSuppressedRef.current = false;
                e.preventDefault();
                e.stopPropagation();
            }
        },
        onContextMenu: (e) => {
            if (pressedItemRef.current) {
                e.preventDefault();
            }
        },
        onDragStartCapture: (e) => {
            if (pressedItemRef.current) {
                e.preventDefault();
                e.stopPropagation();
            }
        }
    });

    return {liftedIndex: reorderInProgress?.liftedIndex ?? null, pointerDragPropsOfItemAt, stopScrollOfListWhileItemIsLifted};
};
