package academy.incidentradar.service;

import academy.incidentradar.model.LogRecord;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class LogParser {

    private static final Logger LOGGER = Logger.getLogger(LogParser.class.getName());

    private static final String MALFORMED_LINE_MSG = "WARN: skipped malformed log line";
    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("dd/MMM/yyyy:HH:mm:ss Z", Locale.ENGLISH);

    private static final Pattern NGINX_LOG_PATTERN = Pattern.compile(
            "^(\\S+) - (\\S+) \\[(.+?)\\] \"(\\S+) (\\S+) (\\S+)\" (\\d{3}) (\\d+) \"([^\"]*)\" \"([^\"]*)\"$");

    private static final int GROUP_REMOTE_ADDR = 1;
    private static final int GROUP_REMOTE_USER = 2;
    private static final int GROUP_TIME_LOCAL = 3;
    private static final int GROUP_METHOD = 4;
    private static final int GROUP_RESOURCE = 5;
    private static final int GROUP_PROTOCOL = 6;
    private static final int GROUP_STATUS = 7;
    private static final int GROUP_BYTES = 8;
    private static final int GROUP_REFERER = 9;
    private static final int GROUP_USER_AGENT = 10;

    public Optional<LogRecord> parseLine(String line) {
        if (line == null || line.isBlank()) {
            LOGGER.log(Level.WARNING, MALFORMED_LINE_MSG);
            return Optional.empty();
        }

        Matcher matcher = NGINX_LOG_PATTERN.matcher(line);
        if (!matcher.matches()) {
            LOGGER.log(Level.WARNING, MALFORMED_LINE_MSG);
            return Optional.empty();
        }

        try {
            String remoteAddr = matcher.group(GROUP_REMOTE_ADDR);
            String remoteUser = matcher.group(GROUP_REMOTE_USER);
            OffsetDateTime timeLocal = OffsetDateTime.parse(matcher.group(GROUP_TIME_LOCAL), DATE_FORMATTER);
            String requestMethod = matcher.group(GROUP_METHOD);
            String requestResource = matcher.group(GROUP_RESOURCE);
            String httpProtocol = matcher.group(GROUP_PROTOCOL);
            int status = Integer.parseInt(matcher.group(GROUP_STATUS));
            long bodyBytesSent = Long.parseLong(matcher.group(GROUP_BYTES));
            String httpReferer = matcher.group(GROUP_REFERER);
            String httpUserAgent = matcher.group(GROUP_USER_AGENT);

            return Optional.of(new LogRecord(
                    remoteAddr,
                    remoteUser,
                    timeLocal,
                    requestMethod,
                    requestResource,
                    httpProtocol,
                    status,
                    bodyBytesSent,
                    httpReferer,
                    httpUserAgent));
        } catch (DateTimeParseException | NumberFormatException e) {
            LOGGER.log(Level.WARNING, MALFORMED_LINE_MSG);
            return Optional.empty();
        }
    }
}
