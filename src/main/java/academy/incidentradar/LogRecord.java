package academy.incidentradar;

import java.time.OffsetDateTime;

public record LogRecord(
        String remoteAddr,
        String remoteUser,
        OffsetDateTime timeLocal,
        String requestMethod,
        String requestUri,
        String httpProtocol,
        int status,
        long bodyBytesSent,
        String httpReferer,
        String httpUserAgent) {}
