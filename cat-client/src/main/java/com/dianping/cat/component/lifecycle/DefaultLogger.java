package com.dianping.cat.component.lifecycle;

import com.dianping.cat.apiguardian.api.API;

import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

@API(status = API.Status.INTERNAL, since = "3.1")
public class DefaultLogger implements Logger {
	private Output output = new ConsoleOutput();

	@Setter(onMethod_ = @Override)
	private Level level = Level.INFO;

	@Override
	public void debug(String format, Object... args) {
		if (level.isDebugEnabled()) {
			if (args.length == 0) {
				output.write(Level.DEBUG, format, null);
			} else {
				output.write(Level.DEBUG, String.format(format, args), null);
			}
		}
	}

	@Override
	public void debug(Throwable cause, String format, Object... args) {
		if (level.isDebugEnabled()) {
			if (args.length == 0) {
				output.write(Level.DEBUG, format, cause);
			} else {
				output.write(Level.DEBUG, String.format(format, args), cause);
			}
		}
	}

	@Override
	public void error(String format, Object... args) {
		if (level.isErrorEnabled()) {
			if (args.length == 0) {
				output.write(Level.ERROR, format, null);
			} else {
				output.write(Level.ERROR, String.format(format, args), null);
			}
		}
	}

	@Override
	public void error(Throwable cause, String format, Object... args) {
		if (level.isErrorEnabled()) {
			if (args.length == 0) {
				output.write(Level.ERROR, format, cause);
			} else {
				output.write(Level.ERROR, String.format(format, args), cause);
			}
		}
	}

	@Override
	public Level getLevel() {
		return level;
	}

	@Override
	public void info(String format, Object... args) {
		if (level.isInfoEnabled()) {
			if (args.length == 0) {
				output.write(Level.INFO, format, null);
			} else {
				output.write(Level.INFO, String.format(format, args), null);
			}
		}
	}

	@Override
	public void info(Throwable cause, String format, Object... args) {
		if (level.isInfoEnabled()) {
			if (args.length == 0) {
				output.write(Level.INFO, format, cause);
			} else {
				output.write(Level.INFO, String.format(format, args), cause);
			}
		}
	}

	public DefaultLogger output(Output output) {
		this.output = output;
		return this;
	}

	@Override
	public void warn(String format, Object... args) {
		if (level.isWarnEnabled()) {
			if (args.length == 0) {
				output.write(Level.WARN, format, null);
			} else {
				output.write(Level.WARN, String.format(format, args), null);
			}
		}
	}

	@Override
	public void warn(Throwable cause, String format, Object... args) {
		if (level.isWarnEnabled()) {
			if (args.length == 0) {
				output.write(Level.WARN, format, cause);
			} else {
				output.write(Level.WARN, String.format(format, args), cause);
			}
		}
	}

	@Slf4j(topic = "com.dianping.cat.client")
	public static class ConsoleOutput implements Output {
		@Override
		public void write(Level level, String message, Throwable cause) {
			try {
				if (level == Level.ERROR) {
					log.error(message, cause);
				} else if (level == Level.WARN) {
					log.warn(message, cause);
				} else if (cause != null) {
					log.warn(message, cause);
				} else if (level == Level.INFO) {
					log.info(message);
				} else {
					log.debug(message);
				}
			} catch (Throwable e) {
				// Bypass the failed logging backend to avoid recursive logging.
				System.err.println("[ERROR] Failed to write CAT log: " + message);
				e.printStackTrace(System.err);
				if (cause != null) {
					cause.printStackTrace(System.err);
				}
			}
		}
	}

	public static interface Output {
		void write(Level level, String message, Throwable cause);
	}
}
