package academy.incidentradar;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import picocli.CommandLine;

public final class CommandLineFactory {
    private CommandLineFactory() {}

    private static final Logger LOG = LoggerFactory.getLogger(CommandLineFactory.class);

    public static CommandLine create() {
        return new CommandLine(new IncidentRadarCommand())
                .setParameterExceptionHandler((ex, args) -> {
                    LOG.error("Ошибка аргументов: {}", ex.getMessage());
                    return 2;
                })
                .setExecutionExceptionHandler((ex, commandLine, parseResult) -> {
                    if (ex instanceof UserInputException) {
                        LOG.error("Ошибка валидации: {}", ex.getMessage());
                        return 2;
                    }
                    LOG.error("Непредвиденная системная ошибка", ex);
                    return 1;
                });
    }
}
