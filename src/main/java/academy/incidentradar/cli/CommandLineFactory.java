package academy.incidentradar.cli;

import academy.incidentradar.exception.UserInputException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import picocli.CommandLine;

public final class CommandLineFactory {

    private static final Logger LOG = LoggerFactory.getLogger(CommandLineFactory.class);

    private CommandLineFactory() {}

    public static CommandLine create() {
        return create(new IncidentRadarCommand());
    }

    public static CommandLine create(IncidentRadarCommand command) {
        return new CommandLine(command)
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
