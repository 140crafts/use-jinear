import React, {useEffect, useRef} from "react";
import styles from "./DropdownMenu.module.css";

interface DropdownMenuSearchInputProps {
    placeholder: string;
    value: string;
    onChange: (value: string) => void;
}

const DropdownMenuSearchInput: React.FC<DropdownMenuSearchInputProps> = ({placeholder, value, onChange}) => {
    const inputRef = useRef<HTMLInputElement>(null);

    useEffect(() => {
        const focusOpensOnScreenKeyboard = window.matchMedia("(hover: none)").matches;
        if (!focusOpensOnScreenKeyboard) {
            inputRef.current?.focus();
        }
    }, []);

    return (
        <div className={styles.search}>
            <input
                ref={inputRef}
                type="text"
                className={styles.searchInput}
                placeholder={placeholder}
                aria-label={placeholder}
                value={value}
                onChange={(event) => onChange(event.target.value)}
            />
        </div>
    );
};

export default DropdownMenuSearchInput;
