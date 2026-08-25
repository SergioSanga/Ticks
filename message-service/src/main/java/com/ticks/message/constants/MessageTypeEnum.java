package com.ticks.message.constants;

public enum MessageTypeEnum {
    TEXT, IMAGE, FILE, AUDIO, VIDEO, SYSTEM;

    public static MessageTypeEnum fromMimeType(String mimeType) {
        if (mimeType == null) {
            return FILE;
        }
        if (mimeType.startsWith("image/")) {
            return IMAGE;
        }
        if (mimeType.startsWith("audio/")) {
            return AUDIO;
        }
        if (mimeType.startsWith("video/")) {
            return VIDEO;
        }
        return FILE;
    }
}
