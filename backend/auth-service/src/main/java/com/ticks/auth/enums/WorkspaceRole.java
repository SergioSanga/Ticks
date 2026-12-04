package com.ticks.auth.enums;

public enum WorkspaceRole {
    OWNER,
    ADMIN,
    MEMBER,
    GUEST;

    public String getAuthority() {
        return "ROLE_" + name();
    }
}
