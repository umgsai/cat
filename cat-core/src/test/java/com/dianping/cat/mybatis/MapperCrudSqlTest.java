package com.dianping.cat.mybatis;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import org.apache.ibatis.session.SqlSession;
import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;
import org.junit.runners.Parameterized.Parameters;

/**
 * CRUD round-trip for every MyBatis mapper in cat-core: insert (generated key backfilled), findByPrimaryKey,
 * queryAll, updateByPrimaryKey and deleteByPrimaryKey against real SQL in H2 MySQL mode.
 */
@RunWith(Parameterized.class)
public class MapperCrudSqlTest extends MyBatisSqlTestSupport {
	private final String mapperName;

	private final boolean generatedId;

	private final String primaryKeyProperty;

	private final String findStatement;

	private final String updateStatement;

	private final String deleteStatement;

	public MapperCrudSqlTest(String mapperName, boolean generatedId, String pkProperty, String findStatement,
	      String updateStatement, String deleteStatement) {
		this.mapperName = mapperName;
		this.generatedId = generatedId;
		primaryKeyProperty = pkProperty;
		this.findStatement = findStatement;
		this.updateStatement = updateStatement;
		this.deleteStatement = deleteStatement;
	}

	@Parameters(name = "{0}")
	public static Collection<Object[]> data() {
		List<Object[]> rows = new ArrayList<>();
		String[] standard = { "AlertMapper", "AlertSummaryMapper", "AlterationMapper", "BaselineMapper",
		      "BusinessConfigMapper", "BusinessReportMapper", "ConfigModificationMapper", "HostInfoMapper",
		      "HourlyReportMapper", "MetricGraphMapper", "MetricScreenMapper", "MonthReportMapper", "OperationMapper",
		      "OverloadMapper", "ProjectMapper", "ServerAlarmRuleMapper", "TaskMapper", "TopologyGraphMapper",
		      "UserDefineRuleMapper", "WeeklyReportMapper" };

		for (String mapper : standard) {
			rows.add(new Object[] { mapper, true, "id", "findByPrimaryKey", "updateByPrimaryKey",
			      "deleteByPrimaryKey" });
		}

		// ConfigMapper and DailyReportMapper use findById / updateById / deleteById
		rows.add(new Object[] { "ConfigMapper", true, "id", "findById", "updateById", "deleteById" });
		rows.add(new Object[] { "DailyReportMapper", true, "id", "findById", "updateById", "deleteById" });

		// report content tables use report_id as primary key without auto increment
		String[] contents = { "DailyReportContentMapper", "HourlyReportContentMapper", "MonthlyReportContentMapper",
		      "WeeklyReportContentMapper" };

		for (String mapper : contents) {
			rows.add(new Object[] { mapper, false, "reportId", "findByPrimaryKey", "updateByPrimaryKey",
			      "deleteByPrimaryKey" });
		}

		Assert.assertEquals(MAPPER_NAMES.length, rows.size());
		return rows;
	}

	@Test
	public void testCrudRoundTrip() throws Exception {
		String namespace = MAPPER_PACKAGE + mapperName;
		Class<?> doClass = Class.forName(DO_PACKAGE + mapperName.replace("Mapper", "DO"));
		List<String> properties = persistedProperties(mapperName);
		boolean hasQueryAll = readMapperXml(mapperName).contains("id=\"queryAll\"");

		Assert.assertTrue(mapperName + " should persist its primary key " + primaryKeyProperty,
		      properties.contains(primaryKeyProperty));

		Object proto = newInstance(doClass);

		for (String property : properties) {
			if (generatedId && property.equals(primaryKeyProperty)) {
				continue; // let the database generate it
			}

			set(proto, property, sampleValue(fieldType(doClass, property), property, 0));
		}

		try (SqlSession session = openSession()) {
			// insert
			Assert.assertEquals(mapperName + " insert", 1, session.insert(namespace + ".insert", proto));

			Long pkValue = (Long) get(proto, primaryKeyProperty);

			Assert.assertNotNull(mapperName + " generated primary key", pkValue);

			// findByPrimaryKey / findById
			Object loaded = session.selectOne(namespace + "." + findStatement, pkValue);

			Assert.assertNotNull(mapperName + " " + findStatement, loaded);
			Assert.assertEquals(mapperName + " primary key", pkValue, get(loaded, primaryKeyProperty));

			for (String property : properties) {
				assertSameValue(mapperName + " select " + property, get(proto, property), get(loaded, property));
			}

			// queryAll (DailyReportMapper does not declare one)
			if (hasQueryAll) {
				List<Object> all = session.selectList(namespace + ".queryAll");

				Assert.assertEquals(mapperName + " queryAll size", 1, all.size());
				Assert.assertEquals(mapperName + " queryAll primary key", pkValue, get(all.get(0), primaryKeyProperty));
			}

			// update
			Object update = newInstance(doClass);

			set(update, primaryKeyProperty, pkValue);

			for (String property : properties) {
				if (property.equals(primaryKeyProperty)) {
					continue;
				}

				set(update, property, sampleValue(fieldType(doClass, property), property, 1));
			}

			Assert.assertEquals(mapperName + " update", 1, session.update(namespace + "." + updateStatement, update));

			Object reloaded = session.selectOne(namespace + "." + findStatement, pkValue);

			Assert.assertNotNull(mapperName + " after update", reloaded);
			Assert.assertEquals(mapperName + " updated primary key", pkValue, get(reloaded, primaryKeyProperty));

			for (String property : properties) {
				if (property.equals(primaryKeyProperty)) {
					continue;
				}

				assertSameValue(mapperName + " updated " + property, get(update, property), get(reloaded, property));
			}

			// delete
			Assert.assertEquals(mapperName + " delete", 1, session.delete(namespace + "." + deleteStatement, pkValue));
			Assert.assertNull(mapperName + " after delete", session.selectOne(namespace + "." + findStatement, pkValue));

			if (hasQueryAll) {
				Assert.assertTrue(mapperName + " queryAll after delete", session.selectList(namespace + ".queryAll").isEmpty());
			}
		}
	}
}
