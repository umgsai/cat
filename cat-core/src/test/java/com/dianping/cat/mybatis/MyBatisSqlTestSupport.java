package com.dianping.cat.mybatis;

import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.datasource.unpooled.UnpooledDataSource;
import org.apache.ibatis.io.Resources;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.session.Configuration;
import org.apache.ibatis.session.SqlSession;
import org.apache.ibatis.session.SqlSessionFactory;
import org.apache.ibatis.session.SqlSessionFactoryBuilder;
import org.apache.ibatis.transaction.jdbc.JdbcTransactionFactory;
import org.h2.tools.RunScript;
import org.junit.Assert;
import org.junit.Before;

import lombok.extern.slf4j.Slf4j;

/**
 * Runs the real MyBatis mapper XMLs (cat-core/src/main/resources/mybatis/mapper) against an in-memory H2 database
 * in MySQL compatibility mode, using the production schema (script/CatApplication.sql).
 */
@Slf4j
public abstract class MyBatisSqlTestSupport {
	protected static final String JDBC_URL = "jdbc:h2:mem:cat_mapper_test;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";

	protected static final String MAPPER_PACKAGE = "com.dianping.cat.mybatis.mapper.";

	protected static final String DO_PACKAGE = "com.dianping.cat.mybatis.data.";

	protected static final String[] MAPPER_NAMES = { "AlertMapper", "AlertSummaryMapper", "AlterationMapper",
	      "BaselineMapper", "BusinessConfigMapper", "BusinessReportMapper", "ConfigMapper", "ConfigModificationMapper",
	      "DailyReportContentMapper", "DailyReportMapper", "HostInfoMapper", "HourlyReportContentMapper",
	      "HourlyReportMapper", "MetricGraphMapper", "MetricScreenMapper", "MonthReportMapper",
	      "MonthlyReportContentMapper", "OperationMapper", "OverloadMapper", "ProjectMapper",
	      "ServerAlarmRuleMapper", "TaskMapper", "TopologyGraphMapper", "UserDefineRuleMapper",
	      "WeeklyReportContentMapper", "WeeklyReportMapper" };

	private static final String[] TABLES = { "t_alert", "t_alert_summary", "t_alteration", "t_baseline",
	      "t_business_config", "t_business_report", "t_config", "t_config_modification", "t_daily_report_content",
	      "t_daily_report", "t_host_info", "t_hourly_report_content", "t_hourly_report", "t_metric_graph",
	      "t_metric_screen", "t_monthly_report", "t_monthly_report_content", "t_operation", "t_overload", "t_project",
	      "t_server_alarm_rule", "t_task", "t_topology_graph", "t_user_define_rule", "t_weekly_report_content",
	      "t_weekly_report" };

	private static final Object INIT_LOCK = new Object();

	private static volatile boolean initialized;

	private static volatile SqlSessionFactory sqlSessionFactory;

	@Before
	public void resetTables() throws Exception {
		try (Connection conn = DriverManager.getConnection(JDBC_URL, "sa", "")) {
			synchronized (INIT_LOCK) {
				if (!initialized) {
					initSchema(conn);
					initialized = true;
				}
			}

			try (Statement stmt = conn.createStatement()) {
				for (String table : TABLES) {
					stmt.execute("DELETE FROM " + table);
				}
			}
		}
	}

	protected SqlSession openSession() {
		return sqlSessionFactory().openSession(true);
	}

	protected static SqlSessionFactory sqlSessionFactory() {
		if (sqlSessionFactory == null) {
			synchronized (INIT_LOCK) {
				if (sqlSessionFactory == null) {
					sqlSessionFactory = createSqlSessionFactory();
				}
			}
		}

		return sqlSessionFactory;
	}

	private static SqlSessionFactory createSqlSessionFactory() {
		UnpooledDataSource dataSource = new UnpooledDataSource("org.h2.Driver", JDBC_URL, "sa", "");
		Environment environment = new Environment("test", new JdbcTransactionFactory(), dataSource);
		Configuration configuration = new Configuration(environment);

		for (String mapperName : MAPPER_NAMES) {
			String resource = "mybatis/mapper/" + mapperName + ".xml";

			try (InputStream in = Resources.getResourceAsStream(resource)) {
				XMLMapperBuilder builder = new XMLMapperBuilder(in, configuration, resource,
				      configuration.getSqlFragments());

				builder.parse();
			} catch (IOException e) {
				log.warn("MyBatisSqlTestSupport.createSqlSessionFactory failed.", e);
				throw new IllegalStateException("Unable to load mapper resource " + resource, e);
			}
		}

		return new SqlSessionFactoryBuilder().build(configuration);
	}

	private static void initSchema(Connection conn) throws Exception {
		String script = toH2Schema(readSchemaSql());

		try (StringReader reader = new StringReader(script)) {
			RunScript.execute(conn, reader);
		}
	}

	private static String readSchemaSql() throws IOException {
		Path dir = Paths.get("").toAbsolutePath();

		for (int i = 0; i < 5 && dir != null; i++) {
			Path candidate = dir.resolve("script").resolve("CatApplication.sql");

			if (Files.isRegularFile(candidate)) {
				return new String(Files.readAllBytes(candidate), StandardCharsets.UTF_8);
			}

			dir = dir.getParent();
		}

		throw new IllegalStateException("Unable to locate script/CatApplication.sql from " + Paths.get("").toAbsolutePath());
	}

	/**
	 * H2 requires constraint names to be unique across the whole schema, while MySQL scopes them per table;
	 * ROW_FORMAT is also not understood by H2. Everything else runs as-is in H2's MySQL mode.
	 */
	static String toH2Schema(String mysqlSchema) {
		StringBuilder sb = new StringBuilder();

		for (String block : mysqlSchema.split("(?=CREATE TABLE `)")) {
			Matcher table = Pattern.compile("CREATE TABLE `([^`]+)`").matcher(block);

			if (table.find()) {
				String tableName = table.group(1);
				Matcher indexes = Pattern.compile("(UNIQUE KEY|KEY)\\s+`([^`]+)`").matcher(block);

				block = indexes.replaceAll("$1 `" + tableName + "_$2`");
				block = block.replace("ROW_FORMAT=COMPRESSED", "");
			}

			sb.append(block);
		}

		// MySQL's BINARY(x) operator is used by several mappers for case-sensitive comparison;
		// H2 has no BINARY function, so emulate it with an identity function (H2 compares case-sensitively by default).
		sb.append("\nCREATE ALIAS IF NOT EXISTS BINARY AS 'String binary(String s) { return s; }';\n");
		return sb.toString();
	}

	protected static List<String> persistedProperties(String mapperName) {
		String xml = readMapperXml(mapperName);
		Matcher setField = Pattern.compile("<sql id=\"setField\">([\\s\\S]*?)</sql>").matcher(xml);

		if (!setField.find()) {
			throw new IllegalStateException("No setField sql fragment found in " + mapperName);
		}

		Matcher property = Pattern.compile("<if test=\"(\\w+) != null\">").matcher(setField.group(1));
		List<String> properties = new ArrayList<>();

		while (property.find()) {
			properties.add(property.group(1));
		}

		return properties;
	}

	protected static String readMapperXml(String mapperName) {
		String resource = "mybatis/mapper/" + mapperName + ".xml";

		try (InputStream in = Resources.getResourceAsStream(resource)) {
			return new String(in.readAllBytes(), StandardCharsets.UTF_8);
		} catch (IOException e) {
			log.warn("MyBatisSqlTestSupport.readMapperXml failed.", e);
			throw new IllegalStateException("Unable to read resource " + resource, e);
		}
	}

	protected static Object newInstance(Class<?> type) {
		try {
			return type.getDeclaredConstructor().newInstance();
		} catch (Exception e) {
			log.warn("MyBatisSqlTestSupport.newInstance failed.", e);
			throw new IllegalStateException("Unable to instantiate " + type.getName(), e);
		}
	}

	protected static Class<?> fieldType(Class<?> type, String property) {
		return findField(type, property).getType();
	}

	protected static Object get(Object bean, String property) {
		try {
			return findField(bean.getClass(), property).get(bean);
		} catch (Exception e) {
			log.warn("MyBatisSqlTestSupport.get failed.", e);
			throw new IllegalStateException("Unable to read " + property, e);
		}
	}

	protected static void set(Object bean, String property, Object value) {
		Field field = findField(bean.getClass(), property);

		try {
			field.set(bean, value);
		} catch (Exception e) {
			log.warn("MyBatisSqlTestSupport.set failed.", e);
			throw new IllegalStateException("Unable to set " + property, e);
		}
	}

	private static Field findField(Class<?> type, String property) {
		for (Class<?> current = type; current != null; current = current.getSuperclass()) {
			try {
				Field field = current.getDeclaredField(property);

				field.setAccessible(true);
				return field;
			} catch (NoSuchFieldException e) {
				// check super class
				log.warn("MyBatisSqlTestSupport.findField failed.", e);
			}
		}

		throw new IllegalStateException("No field " + property + " in " + type.getName());
	}

	/**
	 * Produces a deterministic value for the property type; salt produces an alternative value for updates.
	 */
	protected static Object sampleValue(Class<?> type, String property, int salt) {
		int h = Math.abs((property + salt).hashCode());

		if (type == String.class) {
			return "v" + salt + "-" + property;
		} else if (type == Date.class) {
			return new Date(1704067200000L + (h % 3600) * 1000L);
		} else if (type == Integer.class || type == int.class) {
			return 1 + salt + (h % 10);
		} else if (type == Long.class || type == long.class) {
			return 1000L + salt * 100 + (h % 10);
		} else if (type == Double.class || type == double.class) {
			return 10.5d + salt + (h % 5);
		} else if (type == byte[].class) {
			return new byte[] { (byte) (salt + 1), (byte) (h % 100) };
		} else if (type == Boolean.class || type == boolean.class) {
			return Boolean.TRUE;
		}

		throw new IllegalArgumentException("Unsupported type " + type.getName() + " for property " + property);
	}

	protected static void assertSameValue(String message, Object expected, Object actual) {
		if (expected instanceof Date) {
			Assert.assertNotNull(message, actual);
			Assert.assertEquals(message, ((Date) expected).getTime(), ((Date) actual).getTime());
		} else if (expected instanceof byte[]) {
			Assert.assertNotNull(message, actual);
			Assert.assertArrayEquals(message, (byte[]) expected, (byte[]) actual);
		} else {
			Assert.assertEquals(message, expected, actual);
		}
	}
}
