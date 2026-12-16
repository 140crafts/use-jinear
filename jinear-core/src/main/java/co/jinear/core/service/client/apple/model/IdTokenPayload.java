package co.jinear.core.service.client.apple.model;

import com.google.gson.annotations.SerializedName;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
public class IdTokenPayload {

    private String iss;

    private String aud;

    private Long exp;

    private Long iat;

    private String sub;

    @SerializedName("at_hash")
    private String atHash;

    @SerializedName("auth_time")
    private Long authTime;

    @SerializedName("nonce_supported")
    private Boolean nonceSupported;

    @SerializedName("email_verified")
    private Boolean emailVerified;

    private String email;

}
