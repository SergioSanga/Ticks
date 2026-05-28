package com.ticks.auth.constant;

public final class ApiRoutes {

    private ApiRoutes() {}

    // Auth
    public static final String AUTH = "/auth";
    public static final String REGISTER = "/register";
    public static final String LOGIN = "/login";
    public static final String REFRESH = "/refresh";
    public static final String LOGOUT = "/logout";

    // Users
    public static final String USERS = "/users";
    public static final String ME = "/me";
    public static final String ME_USERNAME = "/me/username";
    public static final String CHECK_USERNAME = "/check-username";

    // MFA
    public static final String MFA = AUTH + "/mfa";
    public static final String SEND_CODE = "/send-code";
    public static final String VERIFY = "/verify";
    public static final String STATUS = "/status";
    public static final String ENABLE = "/enable";
    public static final String DISABLE = "/disable";
}
