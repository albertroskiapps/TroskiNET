package com.albertroskiapps.troskinet.model;

public final class SshCommandResult {

    private final String command;
    private final String stdout;
    private final String stderr;
    private final int exitStatus;

    public SshCommandResult(String command, String stdout, String stderr, int exitStatus) {
        this.command = command;
        this.stdout = stdout == null ? "" : stdout;
        this.stderr = stderr == null ? "" : stderr;
        this.exitStatus = exitStatus;
    }

    public String getCommand() {
        return command;
    }

    public String getStdout() {
        return stdout;
    }

    public String getStderr() {
        return stderr;
    }

    public int getExitStatus() {
        return exitStatus;
    }

    public boolean isSuccessful() {
        return exitStatus == 0;
    }

    public boolean hasStdout() {
        return !stdout.isBlank();
    }

    public boolean hasStderr() {
        return !stderr.isBlank();
    }

    @Override
    public String toString() {
        return "SshCommandResult{" +
                "command='" + command + '\'' +
                ", exitStatus=" + exitStatus +
                '}';
    }
}