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
	private final String m_mapperName;

	private final boolean m_generatedId;

	private final String m_pkProperty;

	private final String m_findStatement;

	private final String m_updateStatement;

	private final String m_deleteStatement;

	public MapperCrudSqlTest(String mapperName, boolean generatedId, String pkProperty, String findStatement,
	      String updateStatement, String deleteStatement) {
		m_mapperName = mapperName;
		m_generatedId = generatedId;
		m_pkProperty = pkProperty;
		m_findStatement = findStatement;
		m_updateStatement = updateStatement;
		m_deleteStatement = deleteStatement;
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
		String namespace = MAPPER_PACKAGE + m_mapperName;
		Class<?> doClass = Class.forName(DO_PACKAGE + m_mapperName.replace("Mapper", "DO"));
		List<String> properties = persistedProperties(m_mapperName);
		boolean hasQueryAll = readMapperXml(m_mapperName).contains("id=\"queryAll\"");

		Assert.assertTrue(m_mapperName + " should persist its primary key " + m_pkProperty,
		      properties.contains(m_pkProperty));

		Object proto = newInstance(doClass);

		for (String property : properties) {
			if (m_generatedId && property.equals(m_pkProperty)) {
				continue; // let the database generate it
			}

			set(proto, property, sampleValue(fieldType(doClass, property), property, 0));
		}

		try (SqlSession session = openSession()) {
			// insert
			Assert.assertEquals(m_mapperName + " insert", 1, session.insert(namespace + ".insert", proto));

			Long pkValue = (Long) get(proto, m_pkProperty);

			Assert.assertNotNull(m_mapperName + " generated primary key", pkValue);

			// findByPrimaryKey / findById
			Object loaded = session.selectOne(namespace + "." + m_findStatement, pkValue);

			Assert.assertNotNull(m_mapperName + " " + m_findStatement, loaded);
			Assert.assertEquals(m_mapperName + " primary key", pkValue, get(loaded, m_pkProperty));

			for (String property : properties) {
				assertSameValue(m_mapperName + " select " + property, get(proto, property), get(loaded, property));
			}

			// queryAll (DailyReportMapper does not declare one)
			if (hasQueryAll) {
				List<Object> all = session.selectList(namespace + ".queryAll");

				Assert.assertEquals(m_mapperName + " queryAll size", 1, all.size());
				Assert.assertEquals(m_mapperName + " queryAll primary key", pkValue, get(all.get(0), m_pkProperty));
			}

			// update
			Object update = newInstance(doClass);

			set(update, m_pkProperty, pkValue);

			for (String property : properties) {
				if (property.equals(m_pkProperty)) {
					continue;
				}

				set(update, property, sampleValue(fieldType(doClass, property), property, 1));
			}

			Assert.assertEquals(m_mapperName + " update", 1, session.update(namespace + "." + m_updateStatement, update));

			Object reloaded = session.selectOne(namespace + "." + m_findStatement, pkValue);

			Assert.assertNotNull(m_mapperName + " after update", reloaded);
			Assert.assertEquals(m_mapperName + " updated primary key", pkValue, get(reloaded, m_pkProperty));

			for (String property : properties) {
				if (property.equals(m_pkProperty)) {
					continue;
				}

				assertSameValue(m_mapperName + " updated " + property, get(update, property), get(reloaded, property));
			}

			// delete
			Assert.assertEquals(m_mapperName + " delete", 1, session.delete(namespace + "." + m_deleteStatement, pkValue));
			Assert.assertNull(m_mapperName + " after delete", session.selectOne(namespace + "." + m_findStatement, pkValue));

			if (hasQueryAll) {
				Assert.assertTrue(m_mapperName + " queryAll after delete", session.selectList(namespace + ".queryAll").isEmpty());
			}
		}
	}
}
