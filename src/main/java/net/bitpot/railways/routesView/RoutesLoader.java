package net.bitpot.railways.routesView;

import com.intellij.execution.ExecutionException;
import com.intellij.execution.process.ProcessOutput;
import com.intellij.openapi.module.Module;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Retrieves routes of a Rails application.
 */
interface RoutesLoader {

    /**
     * Runs the task which prints routes and waits until it's finished. Is called in background.
     *
     * @param module Rails module.
     * @param taskName Name of the task.
     * @param environment Rails environment or null to use the default one.
     * @return Output of the task.
     * @throws ExecutionException If the task cannot be started.
     */
    @NotNull
    ProcessOutput load(@NotNull Module module, @NotNull String taskName, @Nullable String environment)
            throws ExecutionException;
}
