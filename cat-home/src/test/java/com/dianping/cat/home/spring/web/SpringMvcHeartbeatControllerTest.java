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
import com.dianping.cat.consumer.heartbeat.model.entity.Detail;
import com.dianping.cat.consumer.heartbeat.model.entity.Extension;
import com.dianping.cat.consumer.heartbeat.model.entity.HeartbeatReport;
import com.dianping.cat.consumer.heartbeat.model.entity.Machine;
import com.dianping.cat.consumer.heartbeat.model.entity.Period;
import com.dianping.cat.helper.JsonBuilder;
import com.dianping.cat.helper.TimeHelper;
import com.dianping.cat.home.heartbeat.entity.Metric;
import com.dianping.cat.mvc.HistoryNav;
import com.dianping.cat.mvc.UrlNav;
import com.dianping.cat.report.graph.svg.GraphBuilder;
import com.dianping.cat.report.graph.svg.GraphPayload;
import com.dianping.cat.report.page.DomainGroupConfigManager;
import com.dianping.cat.report.page.heartbeat.config.HeartbeatDisplayPolicyManager;
import com.dianping.cat.report.page.heartbeat.service.HeartbeatReportService;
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
public class SpringMvcHeartbeatControllerTest {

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

	private static class StubHeartbeatModelService implements ModelService<HeartbeatReport> {
		private boolean eligible = true;

		private HeartbeatReport report;

		private ModelRequest lastRequest;

		private int invocations;

		@Override
		public String getName() {
			return "heartbeat";
		}

		@Override
		public ModelResponse<HeartbeatReport> invoke(ModelRequest request) {
			invocations++;
			lastRequest = request;
			ModelResponse<HeartbeatReport> response = new ModelResponse<HeartbeatReport>();

			response.setModel(report);
			return response;
		}

		@Override
		public boolean isEligible(ModelRequest request) {
			return eligible;
		}
	}

	private static class StubHeartbeatReportService extends HeartbeatReportService {
		private HeartbeatReport report;

		private String lastDomain;

		private Date lastStart;

		private Date lastEnd;

		private int invocations;

		@Override
		public HeartbeatReport queryReport(String domain, Date start, Date end) {
			invocations++;
			lastDomain = domain;
			lastStart = start;
			lastEnd = end;
			return report;
		}
	}

	private static class StubDisplayPolicyManager extends HeartbeatDisplayPolicyManager {
		@Override
		public List<String> sortGroupNames(Set<String> originGroupNameSet) {
			return new ArrayList<String>(originGroupNameSet);
		}

		@Override
		public List<String> sortMetricNames(String groupName, Set<String> originMetricNames) {
			return new ArrayList<String>(originMetricNames);
		}

		@Override
		public boolean isDelta(String groupName, String metricName) {
			return false;
		}

		@Override
		public Metric queryMetric(String groupName, String metricName) {
			return null;
		}

		@Override
		public int queryUnit(String groupName, String metricName) {
			return 1;
		}
	}

	private static class StubDomainGroupConfigManager extends DomainGroupConfigManager {
		@Override
		public List<String> queryDomainGroup(String domain) {
			return Arrays.asList("default-group", "group1");
		}

		@Override
		public List<String> queryIpByDomainAndGroup(String domain, String group) {
			return Collections.singletonList("10.0.0.1");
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

		private final StubHeartbeatModelService modelService = new StubHeartbeatModelService();

		private final StubHeartbeatReportService reportService = new StubHeartbeatReportService();

		private final SpringMvcHeartbeatController controller = new SpringMvcHeartbeatController();

		private final SpringMvcControllerTestSupport.Dispatcher dispatcher = new SpringMvcControllerTestSupport.Dispatcher();

		private final Map<String, Object> attributes = new LinkedHashMap<String, Object>();

		Fixture(SampleConfig sampleConfig, HeartbeatReport modelReport) {
			modelService.report = modelReport;
			reportService.report = modelReport;
			SpringMvcControllerTestSupport.inject(controller, "domainGroupConfigManager",
			      new StubDomainGroupConfigManager());
			SpringMvcControllerTestSupport.inject(controller, "graphBuilder", graphBuilder);
			SpringMvcControllerTestSupport.inject(controller, "displayPolicyManager", new StubDisplayPolicyManager());
			SpringMvcControllerTestSupport.inject(controller, "hostinfoService", new StubHostinfoService());
			SpringMvcControllerTestSupport.inject(controller, "jsonBuilder", new JsonBuilder());
			SpringMvcControllerTestSupport.inject(controller, "projectService", new StubProjectService());
			SpringMvcControllerTestSupport.inject(controller, "sampleConfigManager",
			      new StubSampleConfigManager(sampleConfig));
			SpringMvcControllerTestSupport.inject(controller, "heartbeatReportService", reportService);
			SpringMvcControllerTestSupport.inject(controller, "heartbeatModelService", modelService);
		}

		Map<String, Object> model(Map<String, String> parameters) {
			HttpServletRequest request = SpringMvcControllerTestSupport.request(parameters, attributes, "/cat/mvc/r/h",
			      dispatcher);

			return controller.heartbeatModel(request);
		}

		HttpServletRequest request(Map<String, String> parameters) {
			return SpringMvcControllerTestSupport.request(parameters, attributes, "/cat/mvc/r/h", dispatcher);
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
			log.warn("SpringMvcHeartbeatControllerTest.date failed.", e);
			throw new AssertionError(e);
		}
	}

	private static long millis(String text, String pattern) {
		try {
			return new SimpleDateFormat(pattern).parse(text).getTime();
		} catch (Exception e) {
			log.warn("SpringMvcHeartbeatControllerTest.millis failed.", e);
			throw new AssertionError(e);
		}
	}

	private static Map<String, Object> json(String body) {
		return new Gson().fromJson(body, new TypeToken<Map<String, Object>>() {}.getType());
	}

	private static List<Map<String, Object>> jsonList(String body) {
		return new Gson().fromJson(body, new TypeToken<List<Map<String, Object>>>() {}.getType());
	}

	private static HeartbeatReport heartbeatReport() {
		HeartbeatReport report = new HeartbeatReport("cat");

		report.setStartTime(date("2024-01-01 05:00:00"));
		report.setEndTime(date("2024-01-01 06:00:00"));
		report.addIp("10.0.0.1");

		Machine machine = new Machine("10.0.0.1").setClasspath("/cp").setJavaVersion("17.0.8").setUserName("cat")
		      .setUserDir("/tmp/cat");
		Period p0 = new Period(0);
		Extension ext0 = p0.findOrCreateExtension("frameworkThread");

		ext0.findOrCreateDetail("ThreadCount").setValue(10.0);
		machine.addPeriod(p0);

		Period p1 = new Period(1);
		Extension ext1 = p1.findOrCreateExtension("frameworkThread");

		ext1.findOrCreateDetail("ThreadCount").setValue(10.0);
		machine.addPeriod(p1);
		report.addMachine(machine);
		return report;
	}

	@Test
	public void shouldBuildDefaultViewModelWithHourlyReport() throws Exception {
		Fixture fixture = new Fixture(sampleWithCat(0.5), heartbeatReport());
		Map<String, Object> model = fixture.model(SpringMvcControllerTestSupport.params("domain", "cat", "ip",
		      "10.0.0.1", "date", "2024010105"));

		Assert.assertEquals("view", model.get("action"));
		Assert.assertEquals("/cat", model.get("contextPath"));
		Assert.assertEquals("cat", model.get("domain"));
		Assert.assertEquals("cat", model.get("displayDomain"));
		Assert.assertEquals("10.0.0.1", model.get("ipAddress"));
		Assert.assertEquals("10.0.0.1", model.get("realIp"));
		Assert.assertEquals("day", model.get("reportType"));
		Assert.assertEquals("frameworkThread", model.get("type"));
		Assert.assertNull(model.get("extensionType"));
		Assert.assertEquals("2024010105", model.get("date"));
		Assert.assertEquals(Long.valueOf(millis("2024010105", "yyyyMMddHH")), model.get("longDate"));
		Assert.assertSame(fixture.modelService.report, model.get("report"));
		Assert.assertEquals("2024-01-01 05:00:00", model.get("reportStart"));
		Assert.assertEquals("2024-01-01 06:00:00", model.get("reportEnd"));
		Assert.assertEquals(Collections.singletonList("10.0.0.1"), model.get("ips"));
		Assert.assertTrue(((String) model.get("ipToHostnameStr")).contains("host-10.0.0.1"));
		Assert.assertEquals(Arrays.asList("default-group", "group1"), model.get("groups"));
		Assert.assertTrue(((Map<?, ?>) model.get("domainGroups")).containsKey("dept-cat"));
		Assert.assertArrayEquals(UrlNav.values(), (Object[]) model.get("navs"));
		Assert.assertEquals("ip=10.0.0.1&domain=cat", model.get("navPrefix"));
		Assert.assertEquals(Boolean.FALSE, model.get("historyMode"));
		Assert.assertEquals(Collections.singletonList(HistoryNav.DAY), model.get("historyNavs"));
		Assert.assertEquals(HistoryNav.DAY, model.get("currentNav"));
		Assert.assertEquals("", model.get("customDate"));
		Assert.assertEquals("/cat/mvc/r/h", model.get("baseUri"));
		Assert.assertEquals(Double.valueOf(0.5), model.get("sample"));
		Assert.assertSame(model, model.get("model"));

		Map<String, String> staticInfo = (Map<String, String>) model.get("staticInfo");

		Assert.assertEquals("/cp", staticInfo.get("system.java.classpath"));
		Assert.assertEquals("17.0.8", staticInfo.get("system.java.version"));
		Assert.assertEquals("cat", staticInfo.get("system.user.name"));
		Assert.assertEquals("/tmp/cat", staticInfo.get("system.user.dir"));

		Map<String, ?> extensionGraph = (Map<String, ?>) model.get("extensionGraph");

		Assert.assertNotNull(extensionGraph);
		Assert.assertTrue(extensionGraph.containsKey("frameworkThread"));
		Assert.assertEquals(Arrays.asList("ThreadCount"), fixture.graphBuilder.titles);

		Map<String, ?> extensionChartGraph = (Map<String, ?>) model.get("extensionChartGraph");

		Assert.assertNotNull(extensionChartGraph);
		Assert.assertTrue(extensionChartGraph.containsKey("frameworkThread"));
		Assert.assertNull(model.get("extensionGroups"));
		Assert.assertEquals("cat", fixture.modelService.lastRequest.getDomain());
		Assert.assertEquals(millis("2024010105", "yyyyMMddHH"), fixture.modelService.lastRequest.getStartTime());
		Assert.assertEquals("10.0.0.1", fixture.modelService.lastRequest.getProperty("ip"));
	}

	@Test
	public void shouldResolveRealIpFromReportWhenIpIsAll() throws Exception {
		Fixture fixture = new Fixture(sampleWithCat(0.5), heartbeatReport());
		Map<String, Object> model = fixture.model(SpringMvcControllerTestSupport.params("domain", "cat", "date",
		      "2024010105"));

		Assert.assertEquals("All", model.get("ipAddress"));
		Assert.assertEquals("10.0.0.1", model.get("realIp"));
		Assert.assertEquals("ip=All&domain=cat", model.get("navPrefix"));
		Assert.assertEquals("/cp", ((Map<?, ?>) model.get("staticInfo")).get("system.java.classpath"));
	}

	@Test
	public void shouldApplyDateStepParameter() throws Exception {
		Fixture fixture = new Fixture(sampleWithCat(0.5), heartbeatReport());
		Map<String, Object> model = fixture.model(SpringMvcControllerTestSupport.params("domain", "cat", "ip",
		      "10.0.0.1", "date", "2024010105", "step", "2"));

		Assert.assertEquals("2024010107", model.get("date"));
		Assert.assertEquals(Long.valueOf(millis("2024010107", "yyyyMMddHH")), model.get("longDate"));
	}

	@Test
	public void shouldWriteVueDataJsonWithExtensionGroups() throws Exception {
		Fixture fixture = new Fixture(sampleWithCat(0.5), heartbeatReport());
		SpringMvcControllerTestSupport.ResponseState state = new SpringMvcControllerTestSupport.ResponseState();
		HttpServletRequest request = fixture.request(SpringMvcControllerTestSupport.params("op", "vueData", "domain",
		      "cat", "ip", "10.0.0.1", "date", "2024010105"));

		fixture.controller.heartbeat(request, fixture.response(state));

		Assert.assertEquals(0, fixture.dispatcher.forwardCount);
		Assert.assertEquals("utf-8", state.encoding);
		Assert.assertEquals("application/json;charset=utf-8", state.contentType);
		Map<String, Object> body = json(state.body.toString());

		Assert.assertEquals("/cat", body.get("contextPath"));
		Assert.assertEquals("cat", body.get("domain"));
		Assert.assertEquals("cat", body.get("displayDomain"));
		Assert.assertEquals("10.0.0.1", body.get("ipAddress"));
		Assert.assertEquals("10.0.0.1", body.get("realIp"));
		Assert.assertEquals("day", body.get("reportType"));
		Assert.assertEquals("frameworkThread", body.get("type"));
		Assert.assertEquals("2024010105", body.get("date"));
		Assert.assertEquals("2024-01-01 05:00:00", body.get("reportStart"));
		Assert.assertEquals("2024-01-01 06:00:00", body.get("reportEnd"));
		Assert.assertEquals(Boolean.FALSE, body.get("historyMode"));
		Assert.assertEquals(0.5, ((Number) body.get("sample")).doubleValue(), 0.0001);
		Assert.assertEquals(Collections.singletonList("10.0.0.1"), body.get("ips"));
		Assert.assertEquals("host-10.0.0.1", ((Map<?, ?>) body.get("ipToHostname")).get("10.0.0.1"));
		Assert.assertEquals(Arrays.asList("default-group", "group1"), body.get("groups"));
		Assert.assertEquals(2, ((List<?>) body.get("domainGroups")).size());

		List<?> extensionGroups = (List<?>) body.get("extensionGroups");

		Assert.assertEquals(1, extensionGroups.size());
		Map<?, ?> group = (Map<?, ?>) extensionGroups.get(0);

		Assert.assertEquals("frameworkThread", group.get("name"));
		Assert.assertEquals(Double.valueOf(1), ((Number) group.get("height")).doubleValue(), 0.0001);

		List<?> charts = (List<?>) group.get("charts");

		Assert.assertEquals(1, charts.size());
		Map<?, ?> chart = (Map<?, ?>) charts.get(0);

		Assert.assertEquals("ThreadCount", chart.get("key"));
		Assert.assertEquals("ThreadCount", chart.get("title"));
		Assert.assertEquals("", chart.get("label"));
		List<?> values = (List<?>) chart.get("values");

		Assert.assertEquals(60, values.size());
		Assert.assertEquals(10.0, ((Number) values.get(0)).doubleValue(), 0.0001);
		Assert.assertEquals(10.0, ((Number) values.get(1)).doubleValue(), 0.0001);

		List<?> svgs = (List<?>) group.get("svgs");

		Assert.assertEquals(1, svgs.size());
		Map<?, ?> svg = (Map<?, ?>) svgs.get(0);

		Assert.assertEquals("ThreadCount", svg.get("name"));
		Assert.assertEquals("svg:ThreadCount", svg.get("content"));

		List<?> staticInfo = (List<?>) body.get("staticInfo");

		Assert.assertEquals(4, staticInfo.size());
		Assert.assertEquals("/cp", staticInfoValue(staticInfo, "system.java.classpath"));
	}

	private static Object staticInfoValue(List<?> staticInfo, String name) {
		for (Object item : staticInfo) {
			Map<?, ?> entry = (Map<?, ?>) item;

			if (name.equals(entry.get("name"))) {
				return entry.get("value");
			}
		}
		return null;
	}

	@Test
	public void shouldBuildHistorySummaryViewModel() throws Exception {
		Fixture fixture = new Fixture(sampleWithCat(0.5), heartbeatReport());
		Map<String, Object> model = fixture.model(SpringMvcControllerTestSupport.params("op", "historyReport",
		      "domain", "cat", "ip", "10.0.0.1", "date", "20240101"));

		Assert.assertEquals("historyReport", model.get("action"));
		Assert.assertEquals("day", model.get("reportType"));
		Assert.assertEquals(Boolean.TRUE, model.get("historyMode"));
		Assert.assertEquals("20240101", model.get("date"));
		Assert.assertEquals(Long.valueOf(millis("20240101", "yyyyMMdd")), model.get("longDate"));
		Assert.assertEquals("2024-01-01 00:00:00", model.get("reportStart"));
		Assert.assertEquals("2024-01-01 23:59:59", model.get("reportEnd"));
		Assert.assertEquals("&startDate=20240101&endDate=20240102", model.get("customDate"));
		Assert.assertEquals(Collections.singletonList(HistoryNav.DAY), model.get("historyNavs"));
		Assert.assertEquals(HistoryNav.DAY, model.get("currentNav"));
		Assert.assertEquals(Arrays.asList("frameworkThread"), model.get("extensionGroups"));
		Assert.assertNull(model.get("extensionGraph"));
		Assert.assertNull(model.get("extensionChartGraph"));
		Assert.assertNotNull(model.get("staticInfo"));
		Assert.assertEquals(1, fixture.reportService.invocations);
		Assert.assertEquals("cat", fixture.reportService.lastDomain);
		Assert.assertEquals(new Date(millis("20240101", "yyyyMMdd") + 23 * TimeHelper.ONE_HOUR),
		      fixture.reportService.lastStart);
		Assert.assertEquals(new Date(millis("20240101", "yyyyMMdd") + 24 * TimeHelper.ONE_HOUR),
		      fixture.reportService.lastEnd);
	}

	@Test
	public void shouldBuildHistoryPartExtensionGraphs() throws Exception {
		Fixture fixture = new Fixture(sampleWithCat(0.5), heartbeatReport());
		Map<String, Object> model = fixture.model(SpringMvcControllerTestSupport.params("op", "historyPart",
		      "domain", "cat", "ip", "10.0.0.1", "date", "20240101", "extensionType", "frameworkThread"));

		Assert.assertEquals("historyPart", model.get("action"));
		Assert.assertEquals(Boolean.TRUE, model.get("historyMode"));
		Assert.assertEquals("frameworkThread", model.get("extensionType"));
		Assert.assertEquals(Arrays.asList("frameworkThread"), model.get("extensionGroups"));
		Assert.assertEquals(1, model.get("extensionCount"));
		Assert.assertEquals(2, fixture.reportService.invocations);
		Assert.assertEquals(new Date(millis("20240101", "yyyyMMdd")), fixture.reportService.lastStart);
		Assert.assertEquals(new Date(millis("20240102", "yyyyMMdd")), fixture.reportService.lastEnd);

		String historyGraphs = (String) model.get("extensionHistoryGraphs");

		Assert.assertNotNull(historyGraphs);

		List<Map<String, Object>> graphs = jsonList(historyGraphs);

		Assert.assertEquals(1, graphs.size());
		Map<String, Object> chart = graphs.get(0);

		Assert.assertEquals("ThreadCount", chart.get("title"));
		Assert.assertEquals("2024/01/01 00:00", chart.get("start"));
		Assert.assertEquals(1440.0, ((Number) chart.get("size")).doubleValue(), 0.0001);
		Assert.assertEquals((double) TimeHelper.ONE_MINUTE, ((Number) chart.get("step")).doubleValue(), 0.0001);
		Assert.assertEquals(Collections.singletonList("ThreadCount"), chart.get("subTitles"));
	}

	@Test
	public void shouldUseCustomHistoryDates() throws Exception {
		Fixture fixture = new Fixture(sampleWithCat(0.5), heartbeatReport());
		Map<String, Object> model = fixture.model(SpringMvcControllerTestSupport.params("op", "historyReport",
		      "domain", "cat", "ip", "10.0.0.1", "reportType", "week", "date", "20240115", "startDate", "20240101",
		      "endDate", "20240110"));

		Assert.assertEquals("day", model.get("reportType"));
		Assert.assertEquals("2024-01-01 00:00:00", model.get("reportStart"));
		Assert.assertEquals("2024-01-09 23:59:59", model.get("reportEnd"));
		Assert.assertEquals("&startDate=20240101&endDate=20240110", model.get("customDate"));
		Assert.assertEquals(new Date(millis("20240101", "yyyyMMdd") + 23 * TimeHelper.ONE_HOUR),
		      fixture.reportService.lastStart);
		Assert.assertEquals(new Date(millis("20240101", "yyyyMMdd") + 24 * TimeHelper.ONE_HOUR),
		      fixture.reportService.lastEnd);
	}

	@Test
	public void shouldFallbackToEmptyReportWhenModelServiceIsNotEligible() throws Exception {
		Fixture fixture = new Fixture(new SampleConfig(), null);

		fixture.modelService.eligible = false;

		Map<String, Object> model = fixture.model(SpringMvcControllerTestSupport.params("domain", "cat", "date",
		      "2024010105"));

		HeartbeatReport report = (HeartbeatReport) model.get("report");

		Assert.assertNotNull(report);
		Assert.assertEquals("cat", report.getDomain());
		Assert.assertEquals(date("2024-01-01 05:00:00"), report.getStartTime());
		Assert.assertEquals(date("2024-01-01 06:00:00"), report.getEndTime());
		Assert.assertTrue(report.getIps().isEmpty());
		Assert.assertEquals("2024-01-01 05:00:00", model.get("reportStart"));
		Assert.assertEquals("2024-01-01 06:00:00", model.get("reportEnd"));
		Assert.assertEquals("All", model.get("realIp"));
		Assert.assertTrue(((Map<?, ?>) model.get("staticInfo")).isEmpty());
		Assert.assertTrue(((Map<?, ?>) model.get("extensionGraph")).isEmpty());
		Assert.assertTrue(((Map<?, ?>) model.get("extensionChartGraph")).isEmpty());
		Assert.assertEquals(Double.valueOf(1.0), model.get("sample"));
		Assert.assertEquals(0, fixture.modelService.invocations);
	}

	@Test
	public void shouldForwardToViewByAction() throws Exception {
		Fixture fixture = new Fixture(sampleWithCat(0.5), heartbeatReport());

		assertForward(fixture, SpringMvcControllerTestSupport.params("domain", "cat", "ip", "10.0.0.1", "date",
		      "2024010105"), "/jsp/spring/report/heartbeat/heartbeat.jsp");
		Assert.assertNotNull(fixture.attributes.get("model"));
		assertForward(fixture, SpringMvcControllerTestSupport.params("op", "historyReport", "domain", "cat", "ip",
		      "10.0.0.1", "date", "20240101"), "/jsp/spring/report/heartbeat/heartbeatHistory.jsp");
		assertForward(fixture, SpringMvcControllerTestSupport.params("op", "historyPart", "domain", "cat", "ip",
		      "10.0.0.1", "date", "20240101", "extensionType", "frameworkThread"),
		      "/jsp/spring/report/heartbeat/heartbeatPartHistoryGraph.jsp");
	}

	private void assertForward(Fixture fixture, Map<String, String> parameters, String expectedView) throws Exception {
		SpringMvcControllerTestSupport.ResponseState state = new SpringMvcControllerTestSupport.ResponseState();
		HttpServletRequest request = fixture.request(parameters);
		HttpServletResponse response = fixture.response(state);
		int forwardsBefore = fixture.dispatcher.forwardCount;

		fixture.controller.heartbeat(request, response);

		Assert.assertEquals(expectedView, fixture.dispatcher.target);
		Assert.assertEquals(forwardsBefore + 1, fixture.dispatcher.forwardCount);
		Assert.assertSame(response, fixture.dispatcher.lastResponse);
		Assert.assertEquals(0, state.redirectCount);
	}
}
