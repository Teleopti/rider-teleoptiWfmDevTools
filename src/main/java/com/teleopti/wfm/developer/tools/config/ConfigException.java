package com.teleopti.wfm.developer.tools.config;

/** A config file that can't be read or parsed. The message is meant for the user. */
public class ConfigException extends Exception {
    public ConfigException(String message, Throwable cause) {
        super(message, cause);
    }
}
