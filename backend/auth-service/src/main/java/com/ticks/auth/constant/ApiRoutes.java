package com.ticks.auth.constant;

public final class ApiRoutes {

    private ApiRoutes() {}

    // Auth
    public static final String AUTH = "/auth";
    public static final String REGISTER = "/register";
    public static final String LOGIN = "/login";
    public static final String OAUTH2_GOOGLE = "/oauth2/google";
    public static final String REFRESH = "/refresh";
    public static final String LOGOUT = "/logout";

    // Users
    public static final String USERS = "/users";
    public static final String ME = "/me";
    public static final String ME_USERNAME = "/me/username";
    public static final String CHECK_USERNAME = "/check-username";

    public static final String ME_PASSWORD = "/me/password";
    public static final String ME_STATUS = "/me/status";

    // Password Reset
    public static final String FORGOT_PASSWORD = "/forgot-password";
    public static final String VERIFY_RESET_CODE = "/verify-reset-code";
    public static final String RESET_PASSWORD = "/reset-password";

    // MFA
    public static final String MFA = AUTH + "/mfa";
    public static final String SEND_CODE = "/send-code";
    public static final String VERIFY = "/verify";
    public static final String STATUS = "/status";
    public static final String ENABLE = "/enable";
    public static final String DISABLE = "/disable";

    // Email Verification
    public static final String VERIFY_EMAIL = "/verify-email";
    public static final String RESEND_VERIFICATION = "/resend-verification";

    // Internal
    public static final String API_INTERNAL = "/api/internal";
    public static final String USERS_BATCH = "/batch";
    public static final String USERS_BY_USERNAMES = "/by-usernames";
}
