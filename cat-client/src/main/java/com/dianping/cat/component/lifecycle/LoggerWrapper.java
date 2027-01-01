package com.dianping.cat.component.lifecycle;

import lombok.Setter;

public class LoggerWrapper implements Logger {
	@Setter
	private Logger logger;

	public LoggerWrapper(Logger logger) {
		this.logger = logger;
	}

	@Override
	public void debug(String format, Object... args) {
		logger.debug(format, args);
	}

	@Override
	public void debug(Throwable cause, String format, Object... args) {
		logger.debug(cause, format, args);
	}

	@Override
	public void error(String format, Object... args) {
		logger.error(format, args);
	}

	@Override
	public void error(Throwable cause, String format, Object... args) {
		logger.error(cause, format, args);
	}

	@Override
	public Level getLevel() {
		return logger.getLevel();
	}

	@Override
	public void info(String format, Object... args) {
		logger.info(format, args);
	}

	@Override
	public void info(Throwable cause, String format, Object... args) {
		logger.info(cause, format, args);
	}

	@Override
	public void setLevel(Level level) {
		logger.setLevel(level);
	}

	@Override
	public void warn(String format, Object... args) {
		logger.warn(format, args);
	}

	@Override
	public void warn(Throwable cause, String format, Object... args) {
		logger.warn(cause, format, args);
	}
}