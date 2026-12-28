import AdminProjectsScreen from "@/components/adminScreen/projectsScreen/AdminProjectsScreen";
import React from "react";
import styles from "./page.module.css";

const AdminProjectsPage: React.FC = () => {
    return (
        <div className={styles.container}>
            <AdminProjectsScreen/>
            <div className="spacer-h-4"/>
        </div>
    );
};

export default AdminProjectsPage;
