import Button from "@/components/button";
import ProjectIcon from "@/components/projectIcon/ProjectIcon";
import type {ProjectDto} from "@/model/be/jinear-core";
import {selectProjectPickerModalOnPick} from "@/store/slice/modalSlice";
import {useTypedSelector} from "@/store";
import React from "react";
import styles from "./BasicProjectButton.module.css";

interface BasicProjectButtonProps {
    project: ProjectDto;
    close: () => void;
}

const BasicProjectButton: React.FC<BasicProjectButtonProps> = ({project, close}) => {
    const onPick = useTypedSelector(selectProjectPickerModalOnPick);

    const onClick = () => {
        onPick?.(project);
        close();
    };

    return (
        <Button onClick={onClick} className={styles.container}>
            <ProjectIcon project={project}/>
            <span className="single-line">{project.name}</span>
        </Button>
    );
};

export default BasicProjectButton;
