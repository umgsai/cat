package com.dianping.cat.mybatis;

import java.util.Arrays;
import java.util.Date;
import java.util.List;

import org.apache.ibatis.session.SqlSession;
import org.junit.Assert;
import org.junit.Test;

import com.dianping.cat.mybatis.data.AlertDO;
import com.dianping.cat.mybatis.data.AlterationDO;
import com.dianping.cat.mybatis.data.BaselineDO;
import com.dianping.cat.mybatis.data.BusinessConfigDO;
import com.dianping.cat.mybatis.data.ConfigDO;
import com.dianping.cat.mybatis.data.DailyReportContentDO;
import com.dianping.cat.mybatis.data.DailyReportDO;
import com.dianping.cat.mybatis.data.HostInfoDO;
import com.dianping.cat.mybatis.data.HourlyReportContentDO;
import com.dianping.cat.mybatis.data.HourlyReportDO;
import com.dianping.cat.mybatis.data.MetricGraphDO;
import com.dianping.cat.mybatis.data.MetricScreenDO;
import com.dianping.cat.mybatis.data.MonthReportDO;
import com.dianping.cat.mybatis.data.MonthlyReportContentDO;
import com.dianping.cat.mybatis.data.OverloadDO;
import com.dianping.cat.mybatis.data.ProjectDO;
import com.dianping.cat.mybatis.data.ServerAlarmRuleDO;
import com.dianping.cat.mybatis.data.TaskDO;
import com.dianping.cat.mybatis.data.TopologyGraphDO;
import com.dianping.cat.mybatis.data.UserDefineRuleDO;
import com.dianping.cat.mybatis.data.WeeklyReportContentDO;
import com.dianping.cat.mybatis.data.WeeklyReportDO;
import com.dianping.cat.mybatis.mapper.AlertMapper;
import com.dianping.cat.mybatis.mapper.AlterationMapper;
import com.dianping.cat.mybatis.mapper.BaselineMapper;
import com.dianping.cat.mybatis.mapper.BusinessConfigMapper;
import com.dianping.cat.mybatis.mapper.ConfigMapper;
import com.dianping.cat.mybatis.mapper.DailyReportContentMapper;
import com.dianping.cat.mybatis.mapper.DailyReportMapper;
import com.dianping.cat.mybatis.mapper.HostInfoMapper;
import com.dianping.cat.mybatis.mapper.HourlyReportContentMapper;
import com.dianping.cat.mybatis.mapper.HourlyReportMapper;
import com.dianping.cat.mybatis.mapper.MetricGraphMapper;
import com.dianping.cat.mybatis.mapper.MetricScreenMapper;
import com.dianping.cat.mybatis.mapper.MonthReportMapper;
import com.dianping.cat.mybatis.mapper.MonthlyReportContentMapper;
import com.dianping.cat.mybatis.mapper.OverloadMapper;
import com.dianping.cat.mybatis.mapper.ProjectMapper;
import com.dianping.cat.mybatis.mapper.ServerAlarmRuleMapper;
import com.dianping.cat.mybatis.mapper.TaskMapper;
import com.dianping.cat.mybatis.mapper.TopologyGraphMapper;
import com.dianping.cat.mybatis.mapper.UserDefineRuleMapper;
import com.dianping.cat.mybatis.mapper.WeeklyReportContentMapper;
import com.dianping.cat.mybatis.mapper.WeeklyReportMapper;

/**
 * Exercises the non-CRUD statements of the MyBatis mappers against real SQL in H2 (MySQL mode).
 */
public class MapperQuerySqlTest extends MyBatisSqlTestSupport {
	private static final long BASE_SECONDS = 1704067200L; // 2024-01-01 00:00:00 UTC

	private static Date time(int hourOffset) {
		return new Date((BASE_SECONDS + hourOffset * 3600L) * 1000L);
	}

	private static byte[] contentOfSize(int size) {
		byte[] content = new byte[size];

		Arrays.fill(content, (byte) 7);
		return content;
	}

	private static AlertDO alert(String domain, Date alertTime, String category, String type, String content) {
		AlertDO alert = new AlertDO();

		alert.setDomain(domain);
		alert.setAlertTime(alertTime);
		alert.setCategory(category);
		alert.setType(type);
		alert.setContent(content);
		alert.setMetric("m1");
		return alert;
	}

	private static AlterationDO alteration(String type, String domain, String hostname, Date changeTime) {
		AlterationDO alteration = new AlterationDO();

		alteration.setType(type);
		alteration.setTitle("title");
		alteration.setDomain(domain);
		alteration.setHostname(hostname);
		alteration.setChangeTime(changeTime);
		alteration.setContent("content");
		return alteration;
	}

	private static DailyReportDO dailyReport(String domain, String name, Date period) {
		DailyReportDO report = new DailyReportDO();

		report.setDomain(domain);
		report.setName(name);
		report.setPeriod(period);
		return report;
	}

	private static WeeklyReportDO weeklyReport(String domain, String name, Date period) {
		WeeklyReportDO report = new WeeklyReportDO();

		report.setDomain(domain);
		report.setName(name);
		report.setPeriod(period);
		return report;
	}

	private static MonthReportDO monthReport(String domain, String name, Date period) {
		MonthReportDO report = new MonthReportDO();

		report.setDomain(domain);
		report.setName(name);
		report.setPeriod(period);
		return report;
	}

	private static HourlyReportDO hourlyReport(String domain, String name, Date period, String ip) {
		HourlyReportDO report = new HourlyReportDO();

		report.setDomain(domain);
		report.setName(name);
		report.setPeriod(period);
		report.setIp(ip);
		return report;
	}

	private static MetricScreenDO metricScreen(String name, String graphName, String view, String content) {
		MetricScreenDO screen = new MetricScreenDO();

		screen.setName(name);
		screen.setGraphName(graphName);
		screen.setView(view);
		screen.setEndPoints("endpoints-" + view);
		screen.setMeasurements("measurements-" + view);
		screen.setContent(content);
		return screen;
	}

	// ---------------------------------------------------------------- AlertMapper

	@Test
	public void testAlertRangeQueries() throws Exception {
		try (SqlSession session = openSession()) {
			AlertMapper mapper = session.getMapper(AlertMapper.class);
			AlertDO a = alert("d1", time(1), "c1", "t1", "content-a");
			AlertDO b = alert("d2", time(2), "c2", "t2", "content-b");
			AlertDO c = alert("d1", time(3), "c1", "t1", "content-c");

			mapper.insert(a);
			mapper.insert(b);
			mapper.insert(c);

			AlertDO query = new AlertDO();

			query.setStartTime(time(0));
			query.setEndTime(time(4));

			// no domain filter -> all three, newest first
			List<AlertDO> all = mapper.queryAlertsByTimeDomain(query);

			Assert.assertEquals(3, all.size());
			Assert.assertEquals("content-c", all.get(0).getContent());
			Assert.assertEquals("content-b", all.get(1).getContent());
			Assert.assertEquals("content-a", all.get(2).getContent());

			// domain filter
			query.setDomain("d1");

			List<AlertDO> byDomain = mapper.queryAlertsByTimeDomain(query);

			Assert.assertEquals(2, byDomain.size());
			Assert.assertEquals("content-c", byDomain.get(0).getContent());
			Assert.assertEquals("content-a", byDomain.get(1).getContent());

			// categories in (...)
			query.setCategories(new String[] { "c1", "c2" });
			Assert.assertEquals(2, mapper.queryAlertsByTimeDomainCategories(query).size());

			// category + domain, ordered ascending
			AlertDO query2 = new AlertDO();

			query2.setStartTime(time(0));
			query2.setEndTime(time(4));
			query2.setCategory("c1");
			query2.setDomain("d1");

			List<AlertDO> categoryDomain = mapper.queryAlertsByTimeCategoryDomain(query2);

			Assert.assertEquals(2, categoryDomain.size());
			Assert.assertEquals("content-a", categoryDomain.get(0).getContent());
			Assert.assertEquals("content-c", categoryDomain.get(1).getContent());

			// category only (domain ignored)
			query2.setDomain(null);

			List<AlertDO> byCategory = mapper.queryAlertsByTimeCategory(query2);

			Assert.assertEquals(2, byCategory.size());
			Assert.assertEquals("content-a", byCategory.get(0).getContent());
			Assert.assertEquals("content-c", byCategory.get(1).getContent());
		}
	}

	// ------------------------------------------------------------ AlterationMapper

	@Test
	public void testAlterationQueries() throws Exception {
		try (SqlSession session = openSession()) {
			AlterationMapper mapper = session.getMapper(AlterationMapper.class);
			AlterationDO r1 = alteration("typeA", "d1", "h1", time(1));
			AlterationDO r2 = alteration("typeB", "d1", "h2", time(2));
			AlterationDO r3 = alteration("typeA", "d2", "h1", time(3));

			mapper.insert(r1);
			mapper.insert(r2);
			mapper.insert(r3);

			// findByTypeDruation: time range + type, newest first
			AlterationDO query = new AlterationDO();

			query.setStartTime(time(0));
			query.setEndTime(time(4));
			query.setType("typeA");

			List<AlterationDO> byType = mapper.findByTypeDruation(query);

			Assert.assertEquals(2, byType.size());
			Assert.assertEquals(r3.getId(), byType.get(0).getId());
			Assert.assertEquals(r1.getId(), byType.get(1).getId());

			// findByDtdh: time range + type + domain + hostname
			query.setDomain("d1");
			query.setHostname("h1");

			List<AlterationDO> byDtdh = mapper.findByDtdh(query);

			Assert.assertEquals(1, byDtdh.size());
			Assert.assertEquals(r1.getId(), byDtdh.get(0).getId());

			// findByDtdhTypes: type in (types), no type equality
			AlterationDO query2 = new AlterationDO();

			query2.setStartTime(time(0));
			query2.setEndTime(time(4));
			query2.setDomain("d1");
			query2.setTypes(new String[] { "typeA", "typeB" });

			List<AlterationDO> byTypes = mapper.findByDtdhTypes(query2);

			Assert.assertEquals(2, byTypes.size());
			Assert.assertEquals(r2.getId(), byTypes.get(0).getId());
			Assert.assertEquals(r1.getId(), byTypes.get(1).getId());

			// findByDomainAndTime: time range + domain
			AlterationDO query3 = new AlterationDO();

			query3.setStartTime(time(0));
			query3.setEndTime(time(4));
			query3.setDomain("d1");

			List<AlterationDO> byDomain = mapper.findByDomainAndTime(query3);

			Assert.assertEquals(2, byDomain.size());
			Assert.assertEquals(r2.getId(), byDomain.get(0).getId());
			Assert.assertEquals(r1.getId(), byDomain.get(1).getId());
		}
	}

	// -------------------------------------------------------------- BaselineMapper

	@Test
	public void testBaselineFindByReportNameKeyTime() throws Exception {
		try (SqlSession session = openSession()) {
			BaselineMapper mapper = session.getMapper(BaselineMapper.class);
			BaselineDO baseline = new BaselineDO();

			baseline.setReportName("transaction");
			baseline.setIndexKey("key1");
			baseline.setReportPeriod(time(1));
			baseline.setData(new byte[] { 1, 2, 3 });
			mapper.insert(baseline);

			BaselineDO query = new BaselineDO();

			query.setReportName("transaction");
			query.setIndexKey("key1");
			query.setReportPeriod(time(1));

			List<BaselineDO> found = mapper.findByReportNameKeyTime(query);

			Assert.assertEquals(1, found.size());
			Assert.assertEquals(baseline.getId(), found.get(0).getId());

			query.setReportPeriod(time(2));
			Assert.assertTrue(mapper.findByReportNameKeyTime(query).isEmpty());
		}
	}

	// -------------------------------------------------------- BusinessConfigMapper

	@Test
	public void testBusinessConfigQueries() throws Exception {
		try (SqlSession session = openSession()) {
			BusinessConfigMapper mapper = session.getMapper(BusinessConfigMapper.class);
			BusinessConfigDO bc1 = new BusinessConfigDO();
			BusinessConfigDO bc2 = new BusinessConfigDO();
			BusinessConfigDO bc3 = new BusinessConfigDO();

			bc1.setName("n1");
			bc1.setDomain("d1");
			bc1.setContent("c1");
			bc2.setName("n1");
			bc2.setDomain("d2");
			bc2.setContent("c2");
			bc3.setName("n2");
			bc3.setDomain("d1");
			bc3.setContent("c3");
			mapper.insert(bc1);
			mapper.insert(bc2);
			mapper.insert(bc3);

			BusinessConfigDO query = new BusinessConfigDO();

			query.setName("n1");
			query.setDomain("d1");

			List<BusinessConfigDO> byNameDomain = mapper.findByNameDomain(query);

			Assert.assertEquals(1, byNameDomain.size());
			Assert.assertEquals(bc1.getId(), byNameDomain.get(0).getId());
			Assert.assertEquals(2, mapper.findByName(query).size());

			query.setContent("new-content");
			Assert.assertEquals(1, mapper.updateBaseConfigByDomain(query));
			Assert.assertEquals("new-content", mapper.findByPrimaryKey(bc1.getId()).getContent());
			Assert.assertEquals("c2", mapper.findByPrimaryKey(bc2.getId()).getContent());
		}
	}

	// ------------------------------------------- report content findOverloadReport

	@Test
	public void testDailyReportContentFindOverloadReport() throws Exception {
		try (SqlSession session = openSession()) {
			DailyReportContentMapper mapper = session.getMapper(DailyReportContentMapper.class);
			DailyReportContentDO c1 = new DailyReportContentDO();
			DailyReportContentDO c2 = new DailyReportContentDO();

			c1.setReportId(101L);
			c1.setContent(contentOfSize(1024 * 1024));
			c1.setPeriod(time(0));
			c2.setReportId(102L);
			c2.setContent(contentOfSize(3));
			c2.setPeriod(time(1));
			mapper.insert(c1);
			mapper.insert(c2);

			DailyReportContentDO query = new DailyReportContentDO();

			query.setStartId(100L);

			List<DailyReportContentDO> rows = mapper.findOverloadReport(query);

			Assert.assertEquals(2, rows.size());
			Assert.assertEquals(Long.valueOf(101L), rows.get(0).getReportId());
			Assert.assertEquals(Long.valueOf(102L), rows.get(1).getReportId());
			Assert.assertNotNull(rows.get(0).getContentLength());
			Assert.assertEquals(1.0d, rows.get(0).getContentLength(), 0.01d);
		}
	}

	@Test
	public void testHourlyReportContentFindOverloadReport() throws Exception {
		try (SqlSession session = openSession()) {
			HourlyReportContentMapper mapper = session.getMapper(HourlyReportContentMapper.class);
			HourlyReportContentDO c1 = new HourlyReportContentDO();
			HourlyReportContentDO c2 = new HourlyReportContentDO();

			c1.setReportId(101L);
			c1.setContent(contentOfSize(1024 * 1024));
			c1.setPeriod(time(0));
			c2.setReportId(102L);
			c2.setContent(contentOfSize(3));
			c2.setPeriod(time(1));
			mapper.insert(c1);
			mapper.insert(c2);

			HourlyReportContentDO query = new HourlyReportContentDO();

			query.setStartId(100L);

			List<HourlyReportContentDO> rows = mapper.findOverloadReport(query);

			Assert.assertEquals(2, rows.size());
			Assert.assertEquals(Long.valueOf(101L), rows.get(0).getReportId());
			Assert.assertEquals(Long.valueOf(102L), rows.get(1).getReportId());
			Assert.assertNotNull(rows.get(0).getContentLength());
			Assert.assertEquals(1.0d, rows.get(0).getContentLength(), 0.01d);
		}
	}

	@Test
	public void testWeeklyReportContentFindOverloadReport() throws Exception {
		try (SqlSession session = openSession()) {
			WeeklyReportContentMapper mapper = session.getMapper(WeeklyReportContentMapper.class);
			WeeklyReportContentDO c1 = new WeeklyReportContentDO();
			WeeklyReportContentDO c2 = new WeeklyReportContentDO();

			c1.setReportId(101L);
			c1.setContent(contentOfSize(1024 * 1024));
			c1.setPeriod(time(0));
			c2.setReportId(102L);
			c2.setContent(contentOfSize(3));
			c2.setPeriod(time(1));
			mapper.insert(c1);
			mapper.insert(c2);

			WeeklyReportContentDO query = new WeeklyReportContentDO();

			query.setStartId(100L);

			List<WeeklyReportContentDO> rows = mapper.findOverloadReport(query);

			Assert.assertEquals(2, rows.size());
			Assert.assertEquals(Long.valueOf(101L), rows.get(0).getReportId());
			Assert.assertEquals(Long.valueOf(102L), rows.get(1).getReportId());
			Assert.assertNotNull(rows.get(0).getContentLength());
			Assert.assertEquals(1.0d, rows.get(0).getContentLength(), 0.01d);
		}
	}

	@Test
	public void testMonthlyReportContentFindOverloadReport() throws Exception {
		try (SqlSession session = openSession()) {
			MonthlyReportContentMapper mapper = session.getMapper(MonthlyReportContentMapper.class);
			MonthlyReportContentDO c1 = new MonthlyReportContentDO();
			MonthlyReportContentDO c2 = new MonthlyReportContentDO();

			c1.setReportId(101L);
			c1.setContent(contentOfSize(1024 * 1024));
			c1.setPeriod(time(0));
			c2.setReportId(102L);
			c2.setContent(contentOfSize(3));
			c2.setPeriod(time(1));
			mapper.insert(c1);
			mapper.insert(c2);

			MonthlyReportContentDO query = new MonthlyReportContentDO();

			query.setStartId(100L);

			List<MonthlyReportContentDO> rows = mapper.findOverloadReport(query);

			Assert.assertEquals(2, rows.size());
			Assert.assertEquals(Long.valueOf(101L), rows.get(0).getReportId());
			Assert.assertEquals(Long.valueOf(102L), rows.get(1).getReportId());
			Assert.assertNotNull(rows.get(0).getContentLength());
			Assert.assertEquals(1.0d, rows.get(0).getContentLength(), 0.01d);
		}
	}

	// ---------------------------------------------------------- DailyReportMapper

	@Test
	public void testDailyReportQueries() throws Exception {
		try (SqlSession session = openSession()) {
			DailyReportMapper mapper = session.getMapper(DailyReportMapper.class);
			DailyReportDO d1 = dailyReport("d1", "n1", time(1));
			DailyReportDO d2 = dailyReport("d1", "n1", time(2));
			DailyReportDO d3 = dailyReport("d2", "n1", time(1));

			mapper.insert(d1);
			mapper.insert(d2);
			mapper.insert(d3);

			DailyReportDO found = mapper.findByDomainNamePeriod("d1", "n1", time(1));

			Assert.assertNotNull(found);
			Assert.assertEquals(d1.getId(), found.getId());
			// binary(domain) comparison is case sensitive
			Assert.assertNull(mapper.findByDomainNamePeriod("D1", "n1", time(1)));

			List<DailyReportDO> latest = mapper.queryLatestReportsByDomainName("d1", "n1", 1);

			Assert.assertEquals(1, latest.size());
			Assert.assertEquals(d2.getId(), latest.get(0).getId());

			Assert.assertEquals(1, mapper.deleteByDomainNamePeriod("d1", "n1", time(1)));
			Assert.assertNull(mapper.findByDomainNamePeriod("d1", "n1", time(1)));
			Assert.assertNotNull(mapper.findByDomainNamePeriod("d1", "n1", time(2)));
		}
	}

	// -------------------------------------------------------------- HostInfoMapper

	@Test
	public void testHostInfoQueries() throws Exception {
		try (SqlSession session = openSession()) {
			HostInfoMapper mapper = session.getMapper(HostInfoMapper.class);
			HostInfoDO h1 = new HostInfoDO();
			HostInfoDO h2 = new HostInfoDO();

			h1.setIp("10.0.0.1");
			h1.setDomain("d1");
			h1.setHostname("host1");
			h2.setIp("10.0.0.2");
			h2.setDomain("d2");
			h2.setHostname("host2");
			mapper.insert(h1);
			mapper.insert(h2);

			HostInfoDO query = new HostInfoDO();

			query.setIp("10.0.0.1");

			List<HostInfoDO> byIp = mapper.findByIp(query);

			Assert.assertEquals(1, byIp.size());
			Assert.assertEquals(h1.getId(), byIp.get(0).getId());
			Assert.assertEquals(2, mapper.findAllIp(new HostInfoDO()).size());
		}
	}

	// ----------------------------------------------------------- HourlyReportMapper

	@Test
	public void testHourlyReportQueries() throws Exception {
		try (SqlSession session = openSession()) {
			HourlyReportMapper mapper = session.getMapper(HourlyReportMapper.class);

			mapper.insert(hourlyReport("d1", "n1", time(1), "ip1"));
			mapper.insert(hourlyReport("d1", "n1", time(1), "ip2"));
			mapper.insert(hourlyReport("d2", "n1", time(1), "ip3"));
			mapper.insert(hourlyReport("d1", "n2", time(1), "ip4"));

			HourlyReportDO query = new HourlyReportDO();

			query.setDomain("d1");
			query.setName("n1");
			query.setPeriod(time(1));

			Assert.assertEquals(2, mapper.findAllByDomainNamePeriod(query).size());

			HourlyReportDO query2 = new HourlyReportDO();

			query2.setName("n1");
			query2.setPeriod(time(1));

			Assert.assertEquals(3, mapper.findAllByPeriodName(query2).size());
		}
	}

	@Test
	public void testHourlyReloadLocksOnlyTheMatchingSource() {
		try (SqlSession session = openSession()) {
			HourlyReportMapper mapper = session.getMapper(HourlyReportMapper.class);
			HourlyReportDO source = hourlyReport("orders", "transaction", time(1), "ip1");
			source.setType(1);
			Assert.assertTrue(mapper.lockSourceIds(source).isEmpty());
			mapper.insert(source);
			mapper.insert(hourlyReport("orders", "transaction", time(1), "ip2"));
			mapper.insert(hourlyReport("Orders", "transaction", time(1), "ip1"));
			mapper.insert(hourlyReport("orders", "problem", time(1), "ip1"));
			mapper.insert(hourlyReport("orders", "transaction", time(2), "ip1"));
			HourlyReportDO otherType = hourlyReport("orders", "transaction", time(1), "ip1");
			otherType.setType(9);
			mapper.insert(otherType);
			Assert.assertEquals(List.of(source.getId()), mapper.lockSourceIds(source));

			HourlyReportDO shard = hourlyReport("orders", "transaction", time(1), "ip1");
			mapper.insert(shard);
			Assert.assertEquals(List.of(source.getId(), shard.getId()), mapper.lockSourceIds(source));
		}
	}

	@Test
	public void testHourlyReloadDetectsMissingContentByReportId() {
		try (SqlSession session = openSession()) {
			HourlyReportContentMapper mapper = session.getMapper(HourlyReportContentMapper.class);
			HourlyReportContentDO content = new HourlyReportContentDO();
			content.setReportId(42L);
			content.setPeriod(time(1));
			content.setContent(new byte[] { 1 });
			Assert.assertFalse(mapper.exists(42L));
			mapper.insert(content);
			Assert.assertTrue(mapper.exists(42L));
			Assert.assertFalse(mapper.exists(43L));
		}
	}

	// ---------------------------------------------------------- MetricGraphMapper

	@Test
	public void testMetricGraphQueries() throws Exception {
		try (SqlSession session = openSession()) {
			MetricGraphMapper mapper = session.getMapper(MetricGraphMapper.class);
			MetricGraphDO g1 = new MetricGraphDO();
			MetricGraphDO g2 = new MetricGraphDO();
			MetricGraphDO g3 = new MetricGraphDO();

			g1.setGraphId(10L);
			g1.setName("g1");
			g1.setContent("c1");
			g1.setCreateTime(time(1));
			g2.setGraphId(10L);
			g2.setName("g2");
			g2.setContent("c2");
			g2.setCreateTime(time(2));
			g3.setGraphId(20L);
			g3.setName("g3");
			g3.setContent("c3");
			g3.setCreateTime(time(3));
			mapper.insert(g1);
			mapper.insert(g2);
			mapper.insert(g3);

			MetricGraphDO query = new MetricGraphDO();

			query.setGraphId(10L);
			Assert.assertEquals(2, mapper.findByGrapId(query).size());

			MetricGraphDO lastQuery = new MetricGraphDO();

			lastQuery.setNumber(2);

			List<MetricGraphDO> last = mapper.findLast(lastQuery);

			Assert.assertEquals(2, last.size());
			Assert.assertEquals(g3.getId(), last.get(0).getId());
			Assert.assertEquals(g2.getId(), last.get(1).getId());

			MetricGraphDO deleteQuery = new MetricGraphDO();

			deleteQuery.setCreateTime(time(2));
			Assert.assertEquals(1, mapper.deleteBeforeDate(deleteQuery));
			Assert.assertEquals(2, mapper.queryAll().size());
			Assert.assertNull(mapper.findByPrimaryKey(g1.getId()));
		}
	}

	// --------------------------------------------------------- MetricScreenMapper

	@Test
	public void testMetricScreenQueries() throws Exception {
		try (SqlSession session = openSession()) {
			MetricScreenMapper mapper = session.getMapper(MetricScreenMapper.class);
			MetricScreenDO s1 = metricScreen("s1", "g1", "v1", "c1");
			MetricScreenDO s2 = metricScreen("s1", "g2", "v2", "c2");

			mapper.insert(s1);
			mapper.insert(s2);

			Assert.assertEquals(2, mapper.findAll(new MetricScreenDO()).size());

			MetricScreenDO query = new MetricScreenDO();

			query.setName("s1");
			query.setGraphName("g1");
			Assert.assertEquals(1, mapper.findByNameGraph(query).size());

			MetricScreenDO nameQuery = new MetricScreenDO();

			nameQuery.setName("s1");
			Assert.assertEquals(2, mapper.findByName(nameQuery).size());

			// insertOrUpdateByNameGraph: existing (name, graph_name) -> update
			MetricScreenDO existing = metricScreen("s1", "g1", "v-new", "c-new");

			existing.setId(900L);
			existing.setCreateTime(time(5));
			existing.setUpdateTime(time(5));
			mapper.insertOrUpdateByNameGraph(existing);
			Assert.assertEquals(2, mapper.queryAll().size());

			MetricScreenDO updated = mapper.findByNameGraph(query).get(0);

			Assert.assertEquals("v-new", updated.getView());
			Assert.assertEquals("c-new", updated.getContent());

			// insertOrUpdateByNameGraph: new (name, graph_name) -> insert
			MetricScreenDO inserted = metricScreen("s2", "g1", "v3", "c3");

			inserted.setId(901L);
			inserted.setCreateTime(time(5));
			inserted.setUpdateTime(time(5));
			mapper.insertOrUpdateByNameGraph(inserted);
			Assert.assertEquals(3, mapper.queryAll().size());

			query.setName("s2");
			Assert.assertEquals(1, mapper.findByNameGraph(query).size());

			// deleteByName removes all graphs of the name
			MetricScreenDO deleteByName = new MetricScreenDO();

			deleteByName.setName("s1");
			Assert.assertEquals(2, mapper.deleteByName(deleteByName));
			Assert.assertEquals(1, mapper.queryAll().size());

			// deleteByNameGraph
			MetricScreenDO deleteByNameGraph = new MetricScreenDO();

			deleteByNameGraph.setName("s2");
			deleteByNameGraph.setGraphName("g1");
			Assert.assertEquals(1, mapper.deleteByNameGraph(deleteByNameGraph));
			Assert.assertTrue(mapper.queryAll().isEmpty());
		}
	}

	// ------------------------------------------------------------- MonthReportMapper

	@Test
	public void testMonthReportQueries() throws Exception {
		try (SqlSession session = openSession()) {
			MonthReportMapper mapper = session.getMapper(MonthReportMapper.class);
			MonthReportDO m1 = monthReport("d1", "n1", time(1));
			MonthReportDO m2 = monthReport("d1", "n1", time(2));
			MonthReportDO m3 = monthReport("d2", "n1", time(1));

			mapper.insert(m1);
			mapper.insert(m2);
			mapper.insert(m3);

			MonthReportDO query = monthReport("d1", "n1", time(1));
			List<MonthReportDO> found = mapper.findReportByDomainNamePeriod(query);

			Assert.assertEquals(1, found.size());
			Assert.assertEquals(m1.getId(), found.get(0).getId());
			// binary(domain) comparison is case sensitive
			Assert.assertTrue(mapper.findReportByDomainNamePeriod(monthReport("D1", "n1", time(1))).isEmpty());

			Assert.assertEquals(1, mapper.deleteReportByDomainNamePeriod(query));
			Assert.assertTrue(mapper.findReportByDomainNamePeriod(query).isEmpty());
			Assert.assertEquals(2, mapper.queryAll().size());
		}
	}

	// -------------------------------------------------------------- OverloadMapper

	@Test
	public void testOverloadQueries() throws Exception {
		try (SqlSession session = openSession()) {
			OverloadMapper mapper = session.getMapper(OverloadMapper.class);
			OverloadDO o1 = new OverloadDO();
			OverloadDO o2 = new OverloadDO();
			OverloadDO o3 = new OverloadDO();

			o1.setReportId(10L);
			o1.setReportType(1);
			o1.setReportSize(1.5d);
			o1.setPeriod(time(1));
			o2.setReportId(20L);
			o2.setReportType(1);
			o2.setReportSize(2.5d);
			o2.setPeriod(time(2));
			o3.setReportId(30L);
			o3.setReportType(2);
			o3.setReportSize(3.5d);
			o3.setPeriod(time(3));
			mapper.insert(o1);
			mapper.insert(o2);
			mapper.insert(o3);

			// findMaxIdByType: filters on report_type = record.type
			OverloadDO typeQuery = new OverloadDO();

			typeQuery.setType(1);

			List<OverloadDO> byType = mapper.findMaxIdByType(typeQuery);

			Assert.assertEquals(1, byType.size());
			Assert.assertEquals(Long.valueOf(20L), byType.get(0).getMaxId());
			Assert.assertEquals(Long.valueOf(2L), byType.get(0).getCount());

			List<OverloadDO> count = mapper.findCount(new OverloadDO());

			Assert.assertEquals(1, count.size());
			Assert.assertEquals(Long.valueOf(30L), count.get(0).getMaxId());
			Assert.assertEquals(Long.valueOf(3L), count.get(0).getCount());

			OverloadDO durationQuery = new OverloadDO();

			durationQuery.setStartTime(time(0));
			durationQuery.setEndTime(time(4));

			List<OverloadDO> byDuration = mapper.findIdAndSizeByDuration(durationQuery);

			Assert.assertEquals(3, byDuration.size());
			Assert.assertEquals(Long.valueOf(30L), byDuration.get(0).getReportId());
			Assert.assertEquals(Long.valueOf(20L), byDuration.get(1).getReportId());
			Assert.assertEquals(Long.valueOf(10L), byDuration.get(2).getReportId());
		}
	}

	// --------------------------------------------------------------- ProjectMapper

	@Test
	public void testProjectQueries() throws Exception {
		try (SqlSession session = openSession()) {
			ProjectMapper mapper = session.getMapper(ProjectMapper.class);
			ProjectDO p1 = new ProjectDO();
			ProjectDO p2 = new ProjectDO();

			p1.setDomain("d1");
			p1.setCmdbDomain("cd1");
			p1.setEmail("e1");
			p1.setPhone("ph1");
			p2.setDomain("d2");
			p2.setCmdbDomain("cd1");
			p2.setEmail("e2");
			p2.setPhone("ph2");
			mapper.insert(p1);
			mapper.insert(p2);

			Assert.assertEquals(2, mapper.findAll(new ProjectDO()).size());

			ProjectDO query = new ProjectDO();

			query.setDomain("d1");

			List<ProjectDO> byDomain = mapper.findByDomain(query);

			Assert.assertEquals(1, byDomain.size());
			Assert.assertEquals(p1.getId(), byDomain.get(0).getId());
			// binary(domain) comparison is case sensitive
			query.setDomain("D1");
			Assert.assertTrue(mapper.findByDomain(query).isEmpty());

			// findByCmdbDomain matches cmdb_domain against record.domain
			query.setDomain("cd1");
			Assert.assertEquals(2, mapper.findByCmdbDomain(query).size());
		}
	}

	// -------------------------------------------------------- ServerAlarmRuleMapper

	@Test
	public void testServerAlarmRuleFindAll() throws Exception {
		try (SqlSession session = openSession()) {
			ServerAlarmRuleMapper mapper = session.getMapper(ServerAlarmRuleMapper.class);
			ServerAlarmRuleDO rule = new ServerAlarmRuleDO();

			rule.setCategory("cat1");
			rule.setEndPoint("endpoint1");
			rule.setMeasurement("m1");
			rule.setTags("tags1");
			rule.setContent("content1");
			rule.setType("avg");
			rule.setCreator("tester");
			mapper.insert(rule);

			List<ServerAlarmRuleDO> all = mapper.findAll(new ServerAlarmRuleDO());

			Assert.assertEquals(1, all.size());
			Assert.assertEquals(rule.getId(), all.get(0).getId());
		}
	}

	// ---------------------------------------------------------------- TaskMapper

	@Test
	public void testTaskStateTransitions() throws Exception {
		try (SqlSession session = openSession()) {
			TaskMapper mapper = session.getMapper(TaskMapper.class);
			TaskDO t1 = new TaskDO();

			t1.setReportName("r1");
			t1.setReportDomain("d1");
			t1.setReportPeriod(time(1));
			t1.setTaskType(1);
			t1.setStatus(1);
			t1.setConsumer("c1");
			t1.setFailureCount(0);
			mapper.insert(t1);

			TaskDO findByStatus = new TaskDO();

			findByStatus.setStatus(1);
			findByStatus.setConsumer("c1");

			Assert.assertEquals(1, mapper.findByStatusConsumer(findByStatus).size());
			findByStatus.setConsumer("c9");
			Assert.assertTrue(mapper.findByStatusConsumer(findByStatus).isEmpty());
			findByStatus.setConsumer(null);
			Assert.assertEquals(1, mapper.findByStatusConsumer(findByStatus).size());

			// 1 (todo) -> 2 (doing)
			Date startTime = time(2);
			TaskDO todoToDoing = new TaskDO();

			todoToDoing.setId(t1.getId());
			todoToDoing.setConsumer("c2");
			todoToDoing.setStartTime(startTime);
			Assert.assertEquals(1, mapper.updateTodoToDoing(todoToDoing));

			TaskDO reloaded = mapper.findByPrimaryKey(t1.getId());

			Assert.assertEquals(Integer.valueOf(2), reloaded.getStatus());
			Assert.assertEquals("c2", reloaded.getConsumer());
			Assert.assertEquals(startTime.getTime(), reloaded.getStartTime().getTime());

			// 2 (doing) -> 3 (done)
			Date endTime = time(3);
			TaskDO doingToDone = new TaskDO();

			doingToDone.setId(t1.getId());
			doingToDone.setEndTime(endTime);
			Assert.assertEquals(1, mapper.updateDoingToDone(doingToDone));

			reloaded = mapper.findByPrimaryKey(t1.getId());
			Assert.assertEquals(Integer.valueOf(3), reloaded.getStatus());
			Assert.assertEquals(endTime.getTime(), reloaded.getEndTime().getTime());

			// guard: a done task can no longer be picked up
			Assert.assertEquals(0, mapper.updateTodoToDoing(todoToDoing));

			// 2 (doing) -> 4 (failed), failure_count + 1
			TaskDO t2 = new TaskDO();

			t2.setReportName("r2");
			t2.setReportDomain("d1");
			t2.setReportPeriod(time(1));
			t2.setTaskType(1);
			t2.setStatus(2);
			t2.setConsumer("c1");
			t2.setFailureCount(0);
			mapper.insert(t2);

			Date failTime = time(4);
			TaskDO doingToFail = new TaskDO();

			doingToFail.setId(t2.getId());
			doingToFail.setEndTime(failTime);
			Assert.assertEquals(1, mapper.updateDoingToFail(doingToFail));

			reloaded = mapper.findByPrimaryKey(t2.getId());
			Assert.assertEquals(Integer.valueOf(4), reloaded.getStatus());
			Assert.assertEquals(Integer.valueOf(1), reloaded.getFailureCount());
			Assert.assertEquals(failTime.getTime(), reloaded.getEndTime().getTime());
			Assert.assertEquals(0, mapper.updateDoingToFail(doingToFail));

			// 4 (failed) -> 3 (done)
			Date doneTime = time(5);
			TaskDO failureToDone = new TaskDO();

			failureToDone.setId(t2.getId());
			failureToDone.setEndTime(doneTime);
			Assert.assertEquals(1, mapper.updateFailureToDone(failureToDone));

			reloaded = mapper.findByPrimaryKey(t2.getId());
			Assert.assertEquals(Integer.valueOf(3), reloaded.getStatus());
			Assert.assertEquals(doneTime.getTime(), reloaded.getEndTime().getTime());

			// any status -> 1 (todo)
			TaskDO statusToTodo = new TaskDO();

			statusToTodo.setId(t2.getId());
			Assert.assertEquals(1, mapper.updateStatusToTodo(statusToTodo));
			Assert.assertEquals(Integer.valueOf(1), mapper.findByPrimaryKey(t2.getId()).getStatus());
		}
	}

	// -------------------------------------------------------- TopologyGraphMapper

	@Test
	public void testTopologyGraphFindByPeriod() throws Exception {
		try (SqlSession session = openSession()) {
			TopologyGraphMapper mapper = session.getMapper(TopologyGraphMapper.class);
			TopologyGraphDO g1 = new TopologyGraphDO();
			TopologyGraphDO g2 = new TopologyGraphDO();

			g1.setIp("10.0.0.1");
			g1.setPeriod(time(1));
			g1.setContent(new byte[] { 1, 2 });
			g2.setIp("10.0.0.2");
			g2.setPeriod(time(2));
			g2.setContent(new byte[] { 3, 4 });
			mapper.insert(g1);
			mapper.insert(g2);

			TopologyGraphDO query = new TopologyGraphDO();

			query.setPeriod(time(1));

			List<TopologyGraphDO> found = mapper.findByPeriod(query);

			Assert.assertEquals(1, found.size());
			Assert.assertEquals(g1.getId(), found.get(0).getId());
		}
	}

	// ------------------------------------------------------- UserDefineRuleMapper

	@Test
	public void testUserDefineRuleFindMaxId() throws Exception {
		try (SqlSession session = openSession()) {
			UserDefineRuleMapper mapper = session.getMapper(UserDefineRuleMapper.class);
			UserDefineRuleDO r1 = new UserDefineRuleDO();
			UserDefineRuleDO r2 = new UserDefineRuleDO();

			r1.setContent("rule1");
			r2.setContent("rule2");
			mapper.insert(r1);
			mapper.insert(r2);

			List<UserDefineRuleDO> max = mapper.findMaxId(new UserDefineRuleDO());

			Assert.assertEquals(1, max.size());
			Assert.assertEquals(r2.getId(), max.get(0).getMaxId());
		}
	}

	// ------------------------------------------------------------ WeeklyReportMapper

	@Test
	public void testWeeklyReportQueries() throws Exception {
		try (SqlSession session = openSession()) {
			WeeklyReportMapper mapper = session.getMapper(WeeklyReportMapper.class);
			WeeklyReportDO w1 = weeklyReport("d1", "n1", time(1));
			WeeklyReportDO w2 = weeklyReport("d1", "n1", time(2));
			WeeklyReportDO w3 = weeklyReport("d2", "n1", time(1));

			mapper.insert(w1);
			mapper.insert(w2);
			mapper.insert(w3);

			WeeklyReportDO query = weeklyReport("d1", "n1", time(1));
			List<WeeklyReportDO> found = mapper.findReportByDomainNamePeriod(query);

			Assert.assertEquals(1, found.size());
			Assert.assertEquals(w1.getId(), found.get(0).getId());
			// binary(domain) comparison is case sensitive
			Assert.assertTrue(mapper.findReportByDomainNamePeriod(weeklyReport("D1", "n1", time(1))).isEmpty());

			Assert.assertEquals(1, mapper.deleteReportByDomainNamePeriod(query));
			Assert.assertTrue(mapper.findReportByDomainNamePeriod(query).isEmpty());
			Assert.assertEquals(2, mapper.queryAll().size());
		}
	}

	// -------------------------------------------------------------- ConfigMapper

	@Test
	public void testConfigFindByName() throws Exception {
		try (SqlSession session = openSession()) {
			ConfigMapper mapper = session.getMapper(ConfigMapper.class);
			ConfigDO config = new ConfigDO();

			config.setName("key1");
			config.setContent("data");
			mapper.insert(config);

			ConfigDO found = mapper.findByName("key1");

			Assert.assertNotNull(found);
			Assert.assertEquals(config.getId(), found.getId());
			Assert.assertNull(mapper.findByName("missing"));
		}
	}
}
