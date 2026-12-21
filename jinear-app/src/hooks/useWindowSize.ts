import {useEffect, useState} from "react";

interface IWindowSizeState {
    width?: any;
    height?: any;
    isMobile?: any;
    isTablet?: any;
}

export const TABLET_MAX_WINDOW_WIDTH_IN_PIXELS = 768;

function useWindowSize(): IWindowSizeState {
    // Initialize state with undefined width/height so server and client renders match
    // Learn more here: https://joshwcomeau.com/react/the-perils-of-rehydration/
    const [windowSize, setWindowSize] = useState<IWindowSizeState>({
        width: undefined,
        height: undefined,
        isMobile: true,
        isTablet: true,
    });

    useEffect(() => {
        // only execute all the code below in client side
        if (typeof window !== "undefined") {
            // Handler to call on window resize
            const handleResize = () => {
                // Set window width/height to state
                setWindowSize({
                    width: window.innerWidth,
                    height: window.innerHeight,
                    isMobile: window.innerWidth < 425, //same as breakpoints.scss
                    isTablet: window.innerWidth <= TABLET_MAX_WINDOW_WIDTH_IN_PIXELS,
                });
            };

            // Add event listener
            window.addEventListener("resize", handleResize);

            // Call handler right away so state gets updated with initial window size
            handleResize();

            // Remove event listener on cleanup
            return () => window.removeEventListener("resize", handleResize);
        }
    }, []); // Empty array ensures that effect is only run on mount
    return windowSize;
}

export default useWindowSize;
