package com.dianping.cat.home.spring.web;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.junit.Assert;
import org.junit.Test;

import com.dianping.cat.config.sample.SampleConfigManager;
import com.dianping.cat.consumer.transaction.model.entity.Duration;
import com.dianping.cat.consumer.transaction.model.entity.GraphTrend;
import com.dianping.cat.consumer.transaction.model.entity.Machine;
import com.dianping.cat.consumer.transaction.model.entity.Range;
import com.dianping.cat.consumer.transaction.model.entity.TransactionName;
import com.dianping.cat.consumer.transaction.model.entity.TransactionReport;
import com.dianping.cat.consumer.transaction.model.entity.TransactionType;
import com.dianping.cat.helper.JsonBuilder;
import com.dianping.cat.helper.TimeHelper;
import com.dianping.cat.mvc.HistoryNav;
import com.dianping.cat.mvc.UrlNav;
import com.dianping.cat.report.graph.svg.GraphBuilder;
import com.dianping.cat.report.graph.svg.GraphPayload;
import com.dianping.cat.report.page.DomainGroupConfigManager;
import com.dianping.cat.report.page.transaction.DisplayTypes;
import com.dianping.cat.report.page.transaction.service.TransactionReportService;
import com.dianping.cat.report.page.transaction.transform.TransactionMergeHelper;
import com.dianping.cat.report.service.ModelPeriod;
import com.dianping.cat.report.service.ModelRequest;
import com.dianping.cat.report.service.ModelResponse;
import com.dianping.cat.report.service.ModelService;
import com.dianping.cat.sample.entity.Domain;
import com.dianping.cat.sample.entity.SampleConfig;
import com.dianping.cat.service.HostinfoService;
import com.dianping.cat.service.ProjectService;
import com.dianping.cat.service.ProjectService.Department;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class SpringMvcTransactionControllerTest {

	private static class StubGraphBuilder implements GraphBuilder {
		private final List<String> titles = new ArrayList<String>();

		@Override
		public String build(GraphPayload payload) {
			titles.add(payload.getTitle());
			return "svg:" + payload.getTitle();
		}

		@Override
		public void setGraphType(int graphType) {
		}
	}

	private static class StubTransactionModelService implements ModelService<TransactionReport> {
		private boolean eligible = true;

		private TransactionReport report;

		private ModelRequest lastRequest;

		private int invocations;

		@Override
		public String getName() {
			return "transaction";
		}

		@Override
		public ModelResponse<TransactionReport> invoke(ModelRequest request) {
			invocations++;
			lastRequest = request;
			ModelResponse<TransactionReport> response = new ModelResponse<TransactionReport>();

			response.setModel(report);
			return response;
		}

		@Override
		public boolean isEligible(ModelRequest request) {
			return eligible;
		}
	}

	private static class StubTransactionReportService extends TransactionReportService {
		private TransactionReport report;

		private String lastDomain;

		private Date lastStart;

		private Date lastEnd;

		private int invocations;

		@Override
		public TransactionReport queryReport(String domain, Date start, Date end) {
			invocations++;
			lastDomain = domain;
			lastStart = start;
			lastEnd = end;
			return report;
		}
	}

	private static class StubTransactionMergeHelper extends TransactionMergeHelper {
		private String lastIp;

		private String lastAllName;

		private int mergeAllMachinesCount;

		private int mergeAllNamesCount;

		@Override
		public TransactionReport mergeAllMachines(TransactionReport report, String ipAddress) {
			mergeAllMachinesCount++;
			lastIp = ipAddress;
			return report;
		}

		@Override
		public TransactionReport mergeAllNames(TransactionReport report, String ipAddress, String allName) {
			mergeAllNamesCount++;
			lastIp = ipAddress;
			lastAllName = allName;
			return report;
		}
	}

	private static class StubDomainGroupConfigManager extends DomainGroupConfigManager {
		private final Map<String, List<String>> groupIps = new LinkedHashMap<String, List<String>>();

		StubDomainGroupConfigManager() {
			groupIps.put("default-group", Collections.singletonList("10.0.0.1"));
			groupIps.put("group1", Collections.singletonList("10.0.0.1"));
		}

		@Override
		public String queryDefaultGroup(String domain) {
			return "default-group";
		}

		@Override
		public List<String> queryDomainGroup(String domain) {
			return Arrays.asList("default-group", "group1");
		}

		@Override
		public List<String> queryIpByDomainAndGroup(String domain, String group) {
			List<String> ips = groupIps.get(group);

			return ips == null ? new ArrayList<String>() : ips;
		}
	}

	private static class StubProjectService extends ProjectService {
		@Override
		public Set<String> findAllDomains() {
			return new LinkedHashSet<String>(Arrays.asList("cat", "mobile"));
		}

		@Override
		public Map<String, Department> findDepartments(Collection<String> domains) {
			Map<String, Department> departments = new LinkedHashMap<String, Department>();
			Department cat = new Department();

			cat.findOrCreateProjectLine("line-cat").addDomain("cat");
			Department mobile = new Department();

			mobile.findOrCreateProjectLine("line-mobile").addDomain("mobile");
			departments.put("dept-cat", cat);
			departments.put("dept-mobile", mobile);
			return departments;
		}
	}

	private static class StubHostinfoService extends HostinfoService {
		@Override
		public String queryHostnameByIp(String ip) {
			return "host-" + ip;
		}
	}

	private static class StubSampleConfigManager extends SampleConfigManager {
		private final SampleConfig config;

		StubSampleConfigManager(SampleConfig config) {
			this.config = config;
		}

		@Override
		public SampleConfig getConfig() {
			return config;
		}
	}

	private static class Fixture {
		private final StubGraphBuilder graphBuilder = new StubGraphBuilder();

		private final StubTransactionModelService modelService = new StubTransactionModelService();

		private final StubTransactionReportService reportService = new StubTransactionReportService();

		private final StubTransactionMergeHelper mergeHelper = new StubTransactionMergeHelper();

		private final StubDomainGroupConfigManager domainGroupConfigManager = new StubDomainGroupConfigManager();

		private final SpringMvcTransactionController controller = new SpringMvcTransactionController();

		private final SpringMvcControllerTestSupport.Dispatcher dispatcher = new SpringMvcControllerTestSupport.Dispatcher();

		private final Map<String, Object> attributes = new LinkedHashMap<String, Object>();

		Fixture(SampleConfig sampleConfig, TransactionReport modelReport) {
			modelService.report = modelReport;
			reportService.report = modelReport;
			SpringMvcControllerTestSupport.inject(controller, "domainGroupConfigManager", domainGroupConfigManager);
			SpringMvcControllerTestSupport.inject(controller, "graphBuilder", graphBuilder);
			SpringMvcControllerTestSupport.inject(controller, "hostinfoService", new StubHostinfoService());
			SpringMvcControllerTestSupport.inject(controller, "jsonBuilder", new JsonBuilder());
			SpringMvcControllerTestSupport.inject(controller, "projectService", new StubProjectService());
			SpringMvcControllerTestSupport.inject(controller, "sampleConfigManager", new StubSampleConfigManager(
			      sampleConfig));
			SpringMvcControllerTestSupport.inject(controller, "transactionMergeHelper", mergeHelper);
			SpringMvcControllerTestSupport.inject(controller, "transactionReportService", reportService);
			SpringMvcControllerTestSupport.inject(controller, "transactionModelService", modelService);
		}

		Map<String, Object> model(Map<String, String> parameters) {
			HttpServletRequest request = SpringMvcControllerTestSupport.request(parameters, attributes, "/cat/mvc/r/t",
			      dispatcher);

			return controller.transactionModel(request);
		}

		HttpServletRequest request(Map<String, String> parameters) {
			return SpringMvcControllerTestSupport.request(parameters, attributes, "/cat/mvc/r/t", dispatcher);
		}

		HttpServletResponse response(SpringMvcControllerTestSupport.ResponseState state) {
			return SpringMvcControllerTestSupport.response(state);
		}
	}

	private static SampleConfig sampleWithCat(double sample) {
		SampleConfig config = new SampleConfig();

		config.addDomain(new Domain("cat").setSample(Double.valueOf(sample)));
		return config;
	}

	private static Date date(String text) {
		try {
			return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").parse(text);
		} catch (Exception e) {
			log.warn("SpringMvcTransactionControllerTest.date failed.", e);
			throw new AssertionError(e);
		}
	}

	private static long millis(String text, String pattern) {
		try {
			return new SimpleDateFormat(pattern).parse(text).getTime();
		} catch (Exception e) {
			log.warn("SpringMvcTransactionControllerTest.millis failed.", e);
			throw new AssertionError(e);
		}
	}

	private static Map<String, Object> json(String body) {
		return new Gson().fromJson(body, new TypeToken<Map<String, Object>>() {}.getType());
	}

	private static TransactionReport reportWithData() {
		TransactionReport report = new TransactionReport("cat");

		report.setStartTime(date("2024-01-01 05:00:00"));
		report.setEndTime(date("2024-01-01 06:00:00"));
		report.addIp("10.0.0.1");

		Machine machine = new Machine("10.0.0.1");
		TransactionType type = new TransactionType("RPC").setTotalCount(100).setFailCount(5).setFailPercent(5.0)
		      .setFailMessageUrl("/fail").setSuccessMessageUrl("/ok").setTps(2.5).setMin(1).setMax(50).setAvg(10)
		      .setLine95Value(30).setLine99Value(40).setStd(3.5);
		TransactionName home = new TransactionName("home").setTotalCount(80).setFailCount(20).setFailPercent(25.0)
		      .setSuccessMessageUrl("/home-ok").setTps(1.5).setMin(1).setMax(40).setAvg(8).setLine95Value(20)
		      .setLine99Value(30).setStd(2);

		home.addRange(new Range(5).setCount(10).setFails(2).setAvg(8.0));
		home.addDuration(new Duration(0).setCount(3));
		home.addDuration(new Duration(1).setCount(4));
		home.setGraphTrend(new GraphTrend(1).setCount("1;2;3").setFails("0;1;2").setAvg("5;6;7"));
		type.addName(home);
		type.addName(new TransactionName("pay").setTotalCount(20).setFailCount(1).setFailPercent(5.0)
		      .setFailMessageUrl("/pay-fail").setMin(1).setMax(20).setAvg(4).setLine95Value(10).setLine99Value(12)
		      .setStd(1));
		machine.addType(type);
		report.addMachine(machine);
		return report;
	}

	private static TransactionReport reportWithTwoIps() {
		TransactionReport report = new TransactionReport("cat");

		report.setStartTime(date("2024-01-01 05:00:00"));
		report.setEndTime(date("2024-01-01 06:00:00"));
		report.addIp("10.0.0.1").addIp("10.0.0.2");

		Machine first = new Machine("10.0.0.1");
		TransactionType firstType = new TransactionType("RPC").setTotalCount(100).setFailCount(5);

		firstType.addName(new TransactionName("home").setTotalCount(100).setFailCount(5));
		first.addType(firstType);
		report.addMachine(first);

		Machine second = new Machine("10.0.0.2");
		TransactionType secondType = new TransactionType("RPC").setTotalCount(50).setFailCount(1);

		secondType.addName(new TransactionName("home").setTotalCount(50).setFailCount(1));
		second.addType(secondType);
		report.addMachine(second);
		return report;
	}

	@Test
	public void shouldNavigateHoursAndClampFutureRequestsToTheCurrentHour() {
		Fixture fixture = new Fixture(new SampleConfig(), null);
		long now = System.currentTimeMillis();
		long currentHour = now - now % TimeHelper.ONE_HOUR;
		SimpleDateFormat format = new SimpleDateFormat("yyyyMMddHH");

		for (int hoursAgo = 0; hoursAgo <= 2; hoursAgo++) {
			String date = hoursAgo == 0 ? "" : format.format(new Date(currentHour - hoursAgo * TimeHelper.ONE_HOUR));

			for (int step = -2; step <= hoursAgo + 1; step++) {
				Map<String, Object> model = fixture.model(SpringMvcControllerTestSupport.params("date", date, "step",
				      String.valueOf(step)));
				int offset = Math.max(0, hoursAgo - step);
				long actual = (Long) model.get("longDate");
				ModelPeriod period = offset == 0 ? ModelPeriod.CURRENT : offset == 1 ? ModelPeriod.LAST : ModelPeriod.HISTORICAL;

				Assert.assertEquals(currentHour - offset * TimeHelper.ONE_HOUR, actual);
				Assert.assertEquals(period, ModelPeriod.getByTime(actual));
			}
		}
	}

	private void checkHistory(String period, String date, int step, String start, String end) {
		Fixture fixture = new Fixture(new SampleConfig(), null);
		Map<String, Object> model = fixture.model(SpringMvcControllerTestSupport.params("op", "history", "reportType",
		      period, "date", date, "step", String.valueOf(step)));

		Assert.assertEquals(start, model.get("date"));
		Assert.assertEquals(new Date(millis(start, "yyyyMMdd")), fixture.reportService.lastStart);
		Assert.assertEquals(new Date(millis(end, "yyyyMMdd")), fixture.reportService.lastEnd);
	}

	@Test
	public void shouldNavigateCompleteDays() {
		SimpleDateFormat format = new SimpleDateFormat("yyyyMMdd");
		long now = System.currentTimeMillis();
		String today = format.format(new Date(now));
		String yesterday = format.format(new Date(now - TimeHelper.ONE_DAY));
		String previous = format.format(new Date(now - 2 * TimeHelper.ONE_DAY));

		checkHistory("day", today, -1, yesterday, today);
		checkHistory("day", yesterday, -1, previous, yesterday);
		checkHistory("day", previous, 1, yesterday, today);
		checkHistory("day", yesterday, 1, yesterday, today);
	}

	@Test
	public void shouldNavigateSaturdayToSaturdayWeeks() {
		checkHistory("week", "2024011012", -1, "20231230", "20240106");
		checkHistory("week", "20231230", -1, "20231223", "20231230");
		checkHistory("week", "20231223", 1, "20231230", "20240106");
		checkHistory("week", "20231230", 1, "20240106", "20240113");
	}

	@Test
	public void shouldNavigateCalendarMonthsAcrossLeapDay() {
		checkHistory("month", "2024031508", -1, "20240201", "20240301");
		checkHistory("month", "20240201", -1, "20240101", "20240201");
		checkHistory("month", "20240101", 1, "20240201", "20240301");
	}

	@Test
	public void shouldBuildDefaultViewModelWithHourlyReport() throws Exception {
		Fixture fixture = new Fixture(sampleWithCat(0.5), reportWithData());
		Map<String, Object> model = fixture.model(SpringMvcControllerTestSupport.params("domain", "cat", "ip",
		      "10.0.0.1", "date", "2024010105"));

		Assert.assertEquals("view", model.get("action"));
		Assert.assertEquals("/cat", model.get("contextPath"));
		Assert.assertEquals("cat", model.get("domain"));
		Assert.assertEquals("cat", model.get("displayDomain"));
		Assert.assertEquals("10.0.0.1", model.get("ipAddress"));
		Assert.assertEquals("day", model.get("reportType"));
		Assert.assertNull(model.get("type"));
		Assert.assertEquals("", model.get("encodedType"));
		Assert.assertNull(model.get("name"));
		Assert.assertNull(model.get("queryName"));
		Assert.assertEquals("", model.get("encodedQueryName"));
		Assert.assertEquals("2024010105", model.get("date"));
		Assert.assertEquals(Long.valueOf(millis("2024010105", "yyyyMMddHH")), model.get("longDate"));
		Assert.assertSame(fixture.modelService.report, model.get("report"));
		Assert.assertEquals("2024-01-01 05:00:00", model.get("reportStart"));
		Assert.assertEquals("2024-01-01 06:00:00", model.get("reportEnd"));
		Assert.assertEquals(Collections.singletonList("10.0.0.1"), model.get("ips"));
		Assert.assertTrue(((String) model.get("ipToHostnameStr")).contains("host-10.0.0.1"));
		Assert.assertEquals(Arrays.asList("default-group", "group1"), model.get("groups"));
		Assert.assertEquals("default-group", model.get("group"));
		Assert.assertEquals(Collections.singletonList("10.0.0.1"), model.get("groupIps"));
		Assert.assertTrue(((Map<?, ?>) model.get("domainGroups")).containsKey("dept-cat"));
		Assert.assertArrayEquals(UrlNav.values(), (Object[]) model.get("navs"));
		Assert.assertEquals("ip=10.0.0.1&queryname=&domain=cat", model.get("navPrefix"));
		Assert.assertEquals(Boolean.FALSE, model.get("historyMode"));
		Assert.assertArrayEquals(HistoryNav.values(), (Object[]) model.get("historyNavs"));
		Assert.assertEquals(HistoryNav.DAY, model.get("currentNav"));
		Assert.assertEquals("", model.get("customDate"));
		Assert.assertEquals("/cat/mvc/r/t", model.get("baseUri"));
		Assert.assertEquals(Double.valueOf(0.5), model.get("sample"));
		Assert.assertSame(model, model.get("model"));
		Assert.assertNull(model.get("displayNameReport"));
		Assert.assertNull(model.get("pieChart"));

		DisplayTypes types = (DisplayTypes) model.get("displayTypeReport");

		Assert.assertNotNull(types);
		Assert.assertEquals(1, types.getResults().size());
		Assert.assertEquals("RPC", types.getResults().get(0).getDetail().getId());
		Assert.assertEquals("cat", fixture.modelService.lastRequest.getDomain());
		Assert.assertEquals(millis("2024010105", "yyyyMMddHH"), fixture.modelService.lastRequest.getStartTime());
		Assert.assertEquals("10.0.0.1", fixture.modelService.lastRequest.getProperty("ip"));
		Assert.assertEquals(1, fixture.mergeHelper.mergeAllMachinesCount);
		Assert.assertEquals("10.0.0.1", fixture.mergeHelper.lastIp);
	}

	@Test
	public void shouldFilterNamesByQueryNameAndBuildPieChart() throws Exception {
		Fixture fixture = new Fixture(sampleWithCat(0.5), reportWithData());
		Map<String, Object> model = fixture.model(SpringMvcControllerTestSupport.params("domain", "cat", "ip",
		      "10.0.0.1", "date", "2024010105", "type", "RPC", "queryname", "ho", "sort", "total"));

		Assert.assertEquals("RPC", model.get("type"));
		Assert.assertEquals("RPC", model.get("encodedType"));
		Assert.assertEquals("ho", model.get("queryName"));
		Assert.assertEquals("ho", model.get("encodedQueryName"));
		Assert.assertEquals("total", model.get("sortBy"));
		Assert.assertEquals("ip=10.0.0.1&queryname=ho&domain=cat&type=RPC", model.get("navPrefix"));
		Assert.assertNull(model.get("displayTypeReport"));

		com.dianping.cat.report.page.transaction.DisplayNames names =
		      (com.dianping.cat.report.page.transaction.DisplayNames) model.get("displayNameReport");

		Assert.assertNotNull(names);
		Assert.assertEquals(2, names.getResults().size());
		Assert.assertEquals("TOTAL", names.getResults().get(0).getName());
		Assert.assertEquals("home", names.getResults().get(1).getName());

		String pieChart = (String) model.get("pieChart");

		Assert.assertNotNull(pieChart);
		Assert.assertTrue(pieChart.contains("home"));
		Assert.assertFalse(pieChart.contains("\"title\":\"pay\""));
	}

	@Test
	public void shouldWriteVueDataJsonWithTransactionRowFields() throws Exception {
		Fixture fixture = new Fixture(sampleWithCat(0.5), reportWithData());
		SpringMvcControllerTestSupport.ResponseState state = new SpringMvcControllerTestSupport.ResponseState();
		HttpServletRequest request = fixture.request(SpringMvcControllerTestSupport.params("op", "vueData", "domain",
		      "cat", "ip", "10.0.0.1", "date", "2024010105", "type", "RPC"));

		fixture.controller.transaction(request, fixture.response(state));

		Assert.assertEquals("utf-8", state.encoding);
		Assert.assertEquals("application/json;charset=utf-8", state.contentType);
		Map<String, Object> body = json(state.body.toString());

		Assert.assertEquals("/cat", body.get("contextPath"));
		Assert.assertEquals("cat", body.get("domain"));
		Assert.assertEquals("cat", body.get("displayDomain"));
		Assert.assertEquals("10.0.0.1", body.get("ipAddress"));
		Assert.assertEquals("day", body.get("reportType"));
		Assert.assertEquals("RPC", body.get("type"));
		Assert.assertEquals("RPC", body.get("encodedType"));
		Assert.assertEquals("", body.get("encodedQueryName"));
		Assert.assertEquals("2024010105", body.get("date"));
		Assert.assertEquals("2024-01-01 05:00:00", body.get("reportStart"));
		Assert.assertEquals("2024-01-01 06:00:00", body.get("reportEnd"));
		Assert.assertEquals(Boolean.FALSE, body.get("historyMode"));
		Assert.assertEquals(0.5, ((Number) body.get("sample")).doubleValue(), 0.0001);
		Assert.assertEquals(Collections.singletonList("10.0.0.1"), body.get("ips"));
		Assert.assertEquals("host-10.0.0.1", ((Map<?, ?>) body.get("ipToHostname")).get("10.0.0.1"));
		Assert.assertEquals(Arrays.asList("default-group", "group1"), body.get("groups"));
		Assert.assertEquals("default-group", body.get("group"));
		Assert.assertEquals(Collections.singletonList("10.0.0.1"), body.get("groupIps"));
		Assert.assertEquals(2, ((List<?>) body.get("domainGroups")).size());

		List<?> rows = (List<?>) body.get("rows");

		Assert.assertEquals(3, rows.size());

		Map<?, ?> totalRow = (Map<?, ?>) rows.get(0);

		Assert.assertEquals("TOTAL", totalRow.get("id"));
		Assert.assertEquals(Boolean.TRUE, totalRow.get("totalRow"));

		Map<?, ?> homeRow = (Map<?, ?>) rows.get(1);

		Assert.assertEquals("home", homeRow.get("id"));
		Assert.assertEquals(Boolean.FALSE, homeRow.get("totalRow"));
		Assert.assertEquals(80.0, ((Number) homeRow.get("totalCount")).doubleValue(), 0.0001);
		Assert.assertEquals(20.0, ((Number) homeRow.get("failCount")).doubleValue(), 0.0001);
		Assert.assertEquals(0.25, ((Number) homeRow.get("failPercent")).doubleValue(), 0.0001);
		Assert.assertEquals("/home-ok", homeRow.get("messageUrl"));
		Assert.assertEquals("home", homeRow.get("encodedName"));
		Assert.assertEquals(1.0, ((Number) homeRow.get("min")).doubleValue(), 0.0001);
		Assert.assertEquals(40.0, ((Number) homeRow.get("max")).doubleValue(), 0.0001);
		Assert.assertEquals(8.0, ((Number) homeRow.get("avg")).doubleValue(), 0.0001);
		Assert.assertEquals(20.0, ((Number) homeRow.get("line95Value")).doubleValue(), 0.0001);
		Assert.assertEquals(30.0, ((Number) homeRow.get("line99Value")).doubleValue(), 0.0001);
		Assert.assertEquals(2.0, ((Number) homeRow.get("std")).doubleValue(), 0.0001);
		Assert.assertEquals(1.5, ((Number) homeRow.get("tps")).doubleValue(), 0.0001);

		Map<?, ?> payRow = (Map<?, ?>) rows.get(2);

		Assert.assertEquals("pay", payRow.get("id"));
		Assert.assertEquals("/pay-fail", payRow.get("messageUrl"));
	}

	@Test
	public void shouldWriteVueGraphDataJson() throws Exception {
		Fixture fixture = new Fixture(sampleWithCat(0.5), reportWithData());
		SpringMvcControllerTestSupport.ResponseState state = new SpringMvcControllerTestSupport.ResponseState();
		HttpServletRequest request = fixture.request(SpringMvcControllerTestSupport.params("op", "vueGraphData",
		      "domain", "cat", "ip", "ALL", "date", "2024010105", "type", "RPC", "name", "home"));

		fixture.controller.transaction(request, fixture.response(state));

		Map<String, Object> body = json(state.body.toString());

		Assert.assertEquals(Boolean.FALSE, body.get("historyMode"));
		Assert.assertEquals("svg:Duration Distribution", body.get("graph1"));
		Assert.assertEquals("svg:Hits Over Time", body.get("graph2"));
		Assert.assertEquals("svg:Average Duration Over Time", body.get("graph3"));
		Assert.assertEquals("svg:Failures Over Time", body.get("graph4"));
		Assert.assertEquals(Arrays.asList("Duration Distribution", "Hits Over Time", "Average Duration Over Time",
		      "Failures Over Time"), fixture.graphBuilder.titles);
		Assert.assertTrue(((String) body.get("distributionChart")).contains("10.0.0.1"));

		Map<String, Object> durationDistribution = json((String) body.get("durationDistribution"));

		Assert.assertEquals("Duration Distribution", durationDistribution.get("title"));
		Assert.assertEquals(17, ((List<?>) durationDistribution.get("categories")).size());
		Assert.assertEquals(17, ((List<?>) durationDistribution.get("values")).size());

		List<?> details = (List<?>) body.get("distributionDetails");

		Assert.assertEquals(1, details.size());
		Map<?, ?> detail = (Map<?, ?>) details.get(0);

		Assert.assertEquals("10.0.0.1", detail.get("ip"));
		Assert.assertEquals(80.0, ((Number) detail.get("totalCount")).doubleValue(), 0.0001);
		Assert.assertEquals(20.0, ((Number) detail.get("failCount")).doubleValue(), 0.0001);
		Assert.assertEquals(0.25, ((Number) detail.get("failPercent")).doubleValue(), 0.0001);
		Assert.assertEquals(8.0, ((Number) detail.get("avg")).doubleValue(), 0.0001);
		Assert.assertEquals(1.0, ((Number) detail.get("min")).doubleValue(), 0.0001);
		Assert.assertEquals(40.0, ((Number) detail.get("max")).doubleValue(), 0.0001);
		Assert.assertEquals(2.0, ((Number) detail.get("std")).doubleValue(), 0.0001);
		Assert.assertTrue(((String) body.get("hitTrend")).contains("\"title\":\"Hits Over Time\""));
		Assert.assertTrue(((String) body.get("responseTrend")).contains(
		      "\"title\":\"Average Duration Over Time\""));
		Assert.assertTrue(((String) body.get("errorTrend")).contains("\"title\":\"Failures Over Time\""));
		Assert.assertEquals("RPC", fixture.modelService.lastRequest.getProperty("type"));
		Assert.assertEquals("home", fixture.modelService.lastRequest.getProperty("name"));
		Assert.assertEquals("ALL", fixture.modelService.lastRequest.getProperty("ip"));
	}

	@Test
	public void shouldBuildGraphsModelWithDurationDistributionAndTrends() throws Exception {
		Fixture fixture = new Fixture(sampleWithCat(0.5), reportWithData());
		Map<String, Object> model = fixture.model(SpringMvcControllerTestSupport.params("op", "graphs", "domain",
		      "cat", "ip", "10.0.0.1", "date", "2024010105", "type", "RPC", "name", "home"));

		Assert.assertEquals("graphs", model.get("action"));
		Assert.assertEquals("svg:Duration Distribution", model.get("graph1"));
		Assert.assertEquals("svg:Hits Over Time", model.get("graph2"));
		Assert.assertEquals("svg:Average Duration Over Time", model.get("graph3"));
		Assert.assertEquals("svg:Failures Over Time", model.get("graph4"));
		Assert.assertNull(model.get("displayTypeReport"));
		Assert.assertNull(model.get("displayNameReport"));
		Assert.assertNull(model.get("distributionChart"));
		Assert.assertNull(model.get("distributionDetails"));

		Map<String, Object> durationDistribution = json((String) model.get("durationDistribution"));
		List<?> values = (List<?>) durationDistribution.get("values");

		Assert.assertEquals(3.0, ((Number) values.get(0)).doubleValue(), 0.0001);
		Assert.assertEquals(4.0, ((Number) values.get(1)).doubleValue(), 0.0001);
		Assert.assertEquals(0.0, ((Number) values.get(2)).doubleValue(), 0.0001);

		Map<String, Object> hitTrend = json((String) model.get("hitTrend"));
		Map<String, Object> responseTrend = json((String) model.get("responseTrend"));
		Map<String, Object> errorTrend = json((String) model.get("errorTrend"));

		Assert.assertEquals("Hits Over Time", hitTrend.get("title"));
		Assert.assertEquals("Average Duration Over Time", responseTrend.get("title"));
		Assert.assertEquals("Failures Over Time", errorTrend.get("title"));
		Assert.assertEquals(10.0, minuteValue(hitTrend, 5), 0.0001);
		Assert.assertEquals(8.0, minuteValue(responseTrend, 5), 0.0001);
		Assert.assertEquals(2.0, minuteValue(errorTrend, 5), 0.0001);
	}

	private static double minuteValue(Map<String, Object> chart, int minute) {
		List<?> values = (List<?>) chart.get("values");
		List<?> firstSeries = (List<?>) values.get(0);

		return ((Number) firstSeries.get(minute)).doubleValue();
	}

	@Test
	public void shouldFilterReportByGroupForGroupAction() throws Exception {
		Fixture fixture = new Fixture(sampleWithCat(0.5), reportWithTwoIps());
		Map<String, Object> model = fixture.model(SpringMvcControllerTestSupport.params("op", "groupReport", "group",
		      "group1", "date", "2024010105"));

		TransactionReport report = (TransactionReport) model.get("report");

		Assert.assertEquals("groupReport", model.get("action"));
		Assert.assertEquals("group1", model.get("group"));
		Assert.assertEquals(1, report.getMachines().size());
		Assert.assertNotNull(report.findMachine("10.0.0.1"));
		Assert.assertNull(report.findMachine("10.0.0.2"));
		Assert.assertEquals(Collections.singletonList("10.0.0.1"), model.get("groupIps"));
	}

	@Test
	public void shouldUseDefaultGroupWhenGroupIsMissing() throws Exception {
		Fixture fixture = new Fixture(sampleWithCat(0.5), reportWithTwoIps());
		Map<String, Object> model = fixture.model(SpringMvcControllerTestSupport.params("op", "groupReport", "date",
		      "2024010105"));

		Assert.assertEquals("default-group", model.get("group"));
		Assert.assertEquals(Collections.singletonList("10.0.0.1"), model.get("groupIps"));
	}

	@Test
	public void shouldFallbackToEmptyReportWhenNoReportAvailable() throws Exception {
		Fixture fixture = new Fixture(new SampleConfig(), null);
		Map<String, Object> model = fixture.model(SpringMvcControllerTestSupport.params("domain", "cat", "ip",
		      "10.0.0.1", "date", "2024010105"));

		TransactionReport report = (TransactionReport) model.get("report");

		Assert.assertNotNull(report);
		Assert.assertEquals("cat", report.getDomain());
		Assert.assertEquals(date("2024-01-01 05:00:00"), report.getStartTime());
		Assert.assertEquals(date("2024-01-01 06:00:00"), report.getEndTime());
		Assert.assertTrue(report.getIps().isEmpty());
		Assert.assertEquals("2024-01-01 05:00:00", model.get("reportStart"));
		Assert.assertEquals("2024-01-01 06:00:00", model.get("reportEnd"));
		Assert.assertEquals(Double.valueOf(1.0), model.get("sample"));
		Assert.assertEquals(0, ((DisplayTypes) model.get("displayTypeReport")).getResults().size());
	}

	@Test
	public void shouldUseReportServiceWhenModelServiceIsNotEligible() throws Exception {
		Fixture fixture = new Fixture(sampleWithCat(0.5), reportWithData());

		fixture.modelService.eligible = false;
		fixture.modelService.report = null;
		fixture.reportService.report = reportWithData();

		Map<String, Object> model = fixture.model(SpringMvcControllerTestSupport.params("domain", "cat", "ip",
		      "10.0.0.1", "date", "2024010105"));

		Assert.assertSame(fixture.reportService.report, model.get("report"));
		Assert.assertEquals(1, fixture.reportService.invocations);
		Assert.assertEquals("cat", fixture.reportService.lastDomain);
		Assert.assertEquals(new Date(millis("2024010105", "yyyyMMddHH")), fixture.reportService.lastStart);
		Assert.assertEquals(new Date(millis("2024010105", "yyyyMMddHH") + TimeHelper.ONE_HOUR),
		      fixture.reportService.lastEnd);
		Assert.assertEquals(0, fixture.modelService.invocations);
	}

	@Test
	public void shouldBuildHistoryGraphViewModel() throws Exception {
		Fixture fixture = new Fixture(sampleWithCat(0.5), reportWithData());
		Map<String, Object> model = fixture.model(SpringMvcControllerTestSupport.params("op", "historyGraph",
		      "domain", "cat", "ip", "10.0.0.1", "date", "20240101", "type", "RPC", "name", "home"));

		Assert.assertEquals("historyGraph", model.get("action"));
		Assert.assertEquals(Boolean.TRUE, model.get("historyMode"));
		Assert.assertEquals("day", model.get("reportType"));
		Assert.assertEquals("20240101", model.get("date"));
		Assert.assertEquals(Long.valueOf(millis("20240101", "yyyyMMdd")), model.get("longDate"));
		Assert.assertEquals("2024-01-01 00:00:00", model.get("reportStart"));
		Assert.assertEquals("2024-01-01 23:59:59", model.get("reportEnd"));
		Assert.assertEquals("&startDate=20240101&endDate=20240102", model.get("customDate"));
		Assert.assertEquals(HistoryNav.DAY, model.get("currentNav"));

		Map<String, Object> hitTrend = json((String) model.get("hitTrend"));
		Map<String, Object> responseTrend = json((String) model.get("responseTrend"));
		Map<String, Object> errorTrend = json((String) model.get("errorTrend"));

		Assert.assertEquals("home Hits (count/min)", hitTrend.get("title"));
		Assert.assertEquals("home Response Time (ms)", responseTrend.get("title"));
		Assert.assertEquals("home Error (count/min)", errorTrend.get("title"));
		Assert.assertEquals("2024/01/01 00:00", hitTrend.get("start"));
		Assert.assertEquals(1440.0, ((Number) hitTrend.get("size")).doubleValue(), 0.0001);
		Assert.assertEquals((double) TimeHelper.ONE_MINUTE, ((Number) hitTrend.get("step")).doubleValue(), 0.0001);
		Assert.assertEquals(Collections.singletonList("2024-01-01~01-02"), hitTrend.get("subTitles"));
		Assert.assertEquals(5.0, minuteValue(responseTrend, 0), 0.0001);
		Assert.assertEquals(6.0, minuteValue(responseTrend, 1), 0.0001);
	}

	@Test
	public void shouldUseCustomHistoryDatesAndMonthNavigation() throws Exception {
		Fixture fixture = new Fixture(sampleWithCat(0.5), reportWithData());
		Map<String, Object> model = fixture.model(SpringMvcControllerTestSupport.params("op", "historyReport",
		      "reportType", "month", "date", "20240115", "startDate", "20240101", "endDate", "20240131", "type",
		      "RPC", "ip", "10.0.0.1"));

		Assert.assertEquals("month", model.get("reportType"));
		Assert.assertEquals("20240101", model.get("date"));
		Assert.assertEquals(Long.valueOf(millis("20240101", "yyyyMMdd")), model.get("longDate"));
		Assert.assertEquals("2024-01-01 00:00:00", model.get("reportStart"));
		Assert.assertEquals("2024-01-30 23:59:59", model.get("reportEnd"));
		Assert.assertEquals("&startDate=20240101&endDate=20240131", model.get("customDate"));
		Assert.assertEquals(HistoryNav.MONTH, model.get("currentNav"));
		Assert.assertNotNull(model.get("displayNameReport"));
		Assert.assertEquals(new Date(millis("20240101", "yyyyMMdd")), fixture.reportService.lastStart);
		Assert.assertEquals(new Date(millis("20240131", "yyyyMMdd")), fixture.reportService.lastEnd);
	}

	@Test
	public void shouldNormalizeWeekHistoryDate() throws Exception {
		Fixture fixture = new Fixture(sampleWithCat(0.5), reportWithData());
		Map<String, Object> model = fixture.model(SpringMvcControllerTestSupport.params("op", "historyReport",
		      "reportType", "week", "date", "20240110", "ip", "10.0.0.1"));

		Assert.assertEquals("week", model.get("reportType"));
		Assert.assertEquals("20240106", model.get("date"));
		Assert.assertEquals("2024-01-06 00:00:00", model.get("reportStart"));
		Assert.assertEquals("2024-01-12 23:59:59", model.get("reportEnd"));
		Assert.assertEquals("&startDate=20240106&endDate=20240113", model.get("customDate"));
		Assert.assertEquals(HistoryNav.WEEK, model.get("currentNav"));
	}

	@Test
	public void shouldNormalizeUnknownHistoryReportTypeToDay() throws Exception {
		Fixture fixture = new Fixture(sampleWithCat(0.5), reportWithData());
		Map<String, Object> model = fixture.model(SpringMvcControllerTestSupport.params("op", "historyReport",
		      "reportType", "year", "date", "20240101", "type", "RPC", "ip", "10.0.0.1"));

		Assert.assertEquals("day", model.get("reportType"));
		Assert.assertEquals("2024-01-01 00:00:00", model.get("reportStart"));
		Assert.assertEquals("2024-01-01 23:59:59", model.get("reportEnd"));
		Assert.assertEquals("&startDate=20240101&endDate=20240102", model.get("customDate"));
		Assert.assertEquals(HistoryNav.DAY, model.get("currentNav"));
	}

	@Test
	public void shouldForwardToViewByAction() throws Exception {
		Fixture fixture = new Fixture(sampleWithCat(0.5), reportWithData());

		assertForward(fixture, SpringMvcControllerTestSupport.params("domain", "cat", "ip", "10.0.0.1", "date",
		      "2024010105"), "/jsp/spring/report/transaction/transaction.jsp");
		Assert.assertNotNull(fixture.attributes.get("model"));
		assertForward(fixture, SpringMvcControllerTestSupport.params("op", "graphs", "domain", "cat", "ip",
		      "10.0.0.1", "date", "2024010105", "type", "RPC"), "/jsp/spring/report/transaction/transactionGraphs.jsp");
		assertForward(fixture, SpringMvcControllerTestSupport.params("op", "historyGraph", "domain", "cat", "ip",
		      "10.0.0.1", "date", "20240101", "type", "RPC"),
		      "/jsp/spring/report/transaction/transactionHistoryGraphs.jsp");
	}

	private void assertForward(Fixture fixture, Map<String, String> parameters, String expectedView) throws Exception {
		SpringMvcControllerTestSupport.ResponseState state = new SpringMvcControllerTestSupport.ResponseState();
		HttpServletRequest request = fixture.request(parameters);
		HttpServletResponse response = fixture.response(state);
		int forwardsBefore = fixture.dispatcher.forwardCount;

		fixture.controller.transaction(request, response);

		Assert.assertEquals(expectedView, fixture.dispatcher.target);
		Assert.assertEquals(forwardsBefore + 1, fixture.dispatcher.forwardCount);
		Assert.assertSame(response, fixture.dispatcher.lastResponse);
		Assert.assertEquals(0, state.redirectCount);
	}
}
