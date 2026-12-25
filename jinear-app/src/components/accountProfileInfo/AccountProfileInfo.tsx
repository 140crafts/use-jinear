import ProfilePhoto from "@/components/profilePhoto";
import ViaClientLabel from "@/components/viaClientLabel/ViaClientLabel";
import type {AccessibleMediaDto} from "@/model/be/jinear-core";
import React from "react";
import styles from "./AccountProfileInfo.module.css";

interface AccountProfileInfoProps {
    accountId: string;
    email: string;
    username: string;
    profilePicture?: AccessibleMediaDto | null;
    viaClientName?: string | null;
}

const AccountProfileInfo: React.FC<AccountProfileInfoProps> = ({accountId, email, username, profilePicture, viaClientName}) => {
    return (
        <div className={styles.container}>
            <div className={styles.infoContainer}>
                <div>
                    <span className={styles.username}>{username}</span>
                    {viaClientName && <>{" "}<ViaClientLabel clientName={viaClientName}/></>}
                </div>
                <div className={styles.email}>{email}</div>
            </div>
            <div className={styles.profilePicContainer}>
                <ProfilePhoto
                    boringAvatarKey={accountId}
                    url={profilePicture?.url}
                    wrapperClassName={styles.profilePic}
                />
            </div>
        </div>
    );
};

export default AccountProfileInfo;
