package com.arthenica.ffmpegkit;

import o.My;

/* JADX INFO: loaded from: classes.dex */
public class Log {
    private final Level level;
    private final String message;
    private final long sessionId;

    public Log(long j, Level level, String str) {
        this.sessionId = j;
        this.level = level;
        this.message = str;
    }

    public Level getLevel() {
        return this.level;
    }

    public String getMessage() {
        return this.message;
    }

    public long getSessionId() {
        return this.sessionId;
    }

    public String toString() {
        StringBuilder sb = new StringBuilder("Log{sessionId=");
        sb.append(this.sessionId);
        sb.append(", level=");
        sb.append(this.level);
        sb.append(", message='");
        return My.u(sb, this.message, "'}");
    }
}
