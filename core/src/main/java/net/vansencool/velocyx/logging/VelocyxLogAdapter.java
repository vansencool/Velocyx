package net.vansencool.velocyx.logging;

import net.vansencool.lsyaml.logger.LogAdapter;
import net.vansencool.velocyx.Velocyx;
import org.jetbrains.annotations.NotNull;

public class VelocyxLogAdapter implements LogAdapter {

    @Override
    public void debug(@NotNull String message) {
        Velocyx.LOGGER.debug(message);
    }

    @Override
    public void info(@NotNull String message) {
        Velocyx.LOGGER.info(message);
    }

    @Override
    public void warn(@NotNull String message) {
        Velocyx.LOGGER.warn(message);
    }

    @Override
    public void error(@NotNull String message) {
        Velocyx.LOGGER.error(message);
    }

    @Override
    public void error(@NotNull String message, @NotNull Throwable throwable) {
        Velocyx.LOGGER.error(message, throwable);
    }
}
