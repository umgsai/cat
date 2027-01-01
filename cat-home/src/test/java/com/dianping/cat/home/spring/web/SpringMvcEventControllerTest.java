package com.dianping.cat.home.spring.web;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.junit.Assert;
import org.junit.Test;

import com.dianping.cat.consumer.event.model.entity.EventName;
import com.dianping.cat.consumer.event.model.entity.EventReport;
import com.dianping.cat.consumer.event.model.entity.EventType;
import com.dianping.cat.consumer.event.model.entity.GraphTrend;
import com.dianping.cat.consumer.event.model.entity.Machine;
import com.dianping.cat.consumer.event.model.entity.Range;
import com.dianping.cat.helper.JsonBuilder;
import com.dianping.cat.helper.TimeHelper;
import com.dianping.cat.mvc.HistoryNav;
import com.dianping.cat.mvc.UrlNav;
import com.dianping.cat.report.graph.svg.GraphBuilder;
import com.dianping.cat.report.graph.svg.GraphPayload;
import com.dianping.cat.report.page.DomainGroupConfigManager;
import com.dianping.cat.report.page.event.DisplayTypes;
import com.dianping.cat.report.page.event.service.EventReportService;
import com.dianping.cat.report.page.event.transform.EventMergeHelper;
import com.dianping.cat.report.service.ModelRequest;
import com.dianping.cat.report.service.ModelResponse;
import com.dianping.cat.report.service.ModelService;
import com.dianping.cat.sample.entity.Domain;
import com.dianping.cat.sample.entity.SampleConfig;
import com.dianping.cat.config.sample.SampleConfigManager;
import com.dianping.cat.service.HostinfoService;
import com.dianping.cat.service.ProjectService;
import com.dianping.cat.service.ProjectService.Department;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class SpringMvcEventControllerTest {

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

	private static class StubEventModelService implements ModelService<EventReport> {
		private boolean eligible = true;

		private EventReport report;

		private ModelRequest lastRequest;

		private int invocations;

		@Override
		public String getName() {
			return "event";
		}

		@Override
		public ModelResponse<EventReport> invoke(ModelRequest request) {
			invocations++;
			lastRequest = request;
			ModelResponse<EventReport> response = new ModelResponse<EventReport>();

			response.setModel(report);
			return response;
		}

		@Override
		public boolean isEligible(ModelRequest request) {
			return eligible;
		}
	}

	private static class StubEventReportService extends EventReportService {
		private EventReport report;

		private String lastDomain;

		private Date lastStart;

		private Date lastEnd;

		private int invocations;

		@Override
		public EventReport queryReport(String domain, Date start, Date end) {
			invocations++;
			lastDomain = domain;
			lastStart = start;
			lastEnd = end;
			return report;
		}
	}

	private static class StubEventMergeHelper extends EventMergeHelper {
		private String lastIp;

		private String lastAllName;

		private int mergeAllIpsCount;

		private int mergeAllNamesCount;

		@Override
		public EventReport mergeAllIps(EventReport report, String ipAddress) {
			mergeAllIpsCount++;
			lastIp = ipAddress;
			return report;
		}

		@Override
		public EventReport mergeAllNames(EventReport report, String ipAddress, String allName) {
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

		private final StubEventModelService modelService = new StubEventModelService();

		private final StubEventReportService reportService = new StubEventReportService();

		private final StubEventMergeHelper mergeHelper = new StubEventMergeHelper();

		private final StubDomainGroupConfigManager domainGroupConfigManager = new StubDomainGroupConfigManager();

		private final SpringMvcEventController controller = new SpringMvcEventController();

		private final SpringMvcControllerTestSupport.Dispatcher dispatcher = new SpringMvcControllerTestSupport.Dispatcher();

		private final Map<String, Object> attributes = new LinkedHashMap<String, Object>();

		Fixture(SampleConfig sampleConfig, EventReport modelReport) {
			modelService.report = modelReport;
			reportService.report = modelReport;
			SpringMvcControllerTestSupport.inject(controller, "domainGroupConfigManager", domainGroupConfigManager);
			SpringMvcControllerTestSupport.inject(controller, "graphBuilder", graphBuilder);
			SpringMvcControllerTestSupport.inject(controller, "hostinfoService", new StubHostinfoService());
			SpringMvcControllerTestSupport.inject(controller, "jsonBuilder", new JsonBuilder());
			SpringMvcControllerTestSupport.inject(controller, "projectService", new StubProjectService());
			SpringMvcControllerTestSupport.inject(controller, "sampleConfigManager", new StubSampleConfigManager(sampleConfig));
			SpringMvcControllerTestSupport.inject(controller, "eventMergeHelper", mergeHelper);
			SpringMvcControllerTestSupport.inject(controller, "eventReportService", reportService);
			SpringMvcControllerTestSupport.inject(controller, "eventModelService", modelService);
		}

		Map<String, Object> model(Map<String, String> parameters) {
			HttpServletRequest request = SpringMvcControllerTestSupport.request(parameters, attributes, "/cat/mvc/r/e",
			      dispatcher);

			return controller.eventModel(request);
		}

		HttpServletRequest request(Map<String, String> parameters) {
			return SpringMvcControllerTestSupport.request(parameters, attributes, "/cat/mvc/r/e", dispatcher);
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
			log.warn("SpringMvcEventControllerTest.date failed.", e);
			throw new AssertionError(e);
		}
	}

	private static long millis(String text, String pattern) {
		try {
			return new SimpleDateFormat(pattern).parse(text).getTime();
		} catch (Exception e) {
			log.warn("SpringMvcEventControllerTest.millis failed.", e);
			throw new AssertionError(e);
		}
	}

	private static Map<String, Object> json(String body) {
		return new Gson().fromJson(body, new TypeToken<Map<String, Object>>() {}.getType());
	}

	private static List<Map<String, Object>> jsonList(String body) {
		return new Gson().fromJson(body, new TypeToken<List<Map<String, Object>>>() {}.getType());
	}

	private static Map<?, ?> rowById(List<?> rows, String id) {
		for (Object item : rows) {
			Map<?, ?> row = (Map<?, ?>) item;

			if (id.equals(row.get("id"))) {
				return row;
			}
		}
		return null;
	}

	private static EventReport reportWithData() {
		EventReport report = new EventReport("cat");

		report.setStartTime(date("2024-01-01 05:00:00"));
		report.setEndTime(date("2024-01-01 06:00:00"));
		report.addIp("10.0.0.1");

		Machine machine = new Machine("10.0.0.1");
		EventType type = new EventType("URL").setTotalCount(100).setFailCount(5).setFailPercent(5.0)
		      .setFailMessageUrl("/fail").setSuccessMessageUrl("/ok").setTps(2.5);
		EventName home = new EventName("home").setTotalCount(80).setFailCount(20).setFailPercent(25.0)
		      .setSuccessMessageUrl("/home-ok").setTps(1.5);

		home.addRange(new Range(Integer.valueOf(5)).setCount(10).setFails(2));
		home.setGraphTrend(new GraphTrend(1).setCount("1;2;3").setFails("0;1;2"));
		type.addName(home);
		type.addName(new EventName("pay").setTotalCount(20).setFailCount(1).setFailPercent(5.0)
		      .setFailMessageUrl("/pay-fail"));
		machine.addType(type);
		report.addMachine(machine);
		return report;
	}

	private static EventReport reportWithTwoIps() {
		EventReport report = new EventReport("cat");

		report.setStartTime(date("2024-01-01 05:00:00"));
		report.setEndTime(date("2024-01-01 06:00:00"));
		report.addIp("10.0.0.1").addIp("10.0.0.2");

		Machine first = new Machine("10.0.0.1");
		EventType firstType = new EventType("URL").setTotalCount(100).setFailCount(5);

		firstType.addName(new EventName("home").setTotalCount(100).setFailCount(5));
		first.addType(firstType);
		report.addMachine(first);

		Machine second = new Machine("10.0.0.2");
		EventType secondType = new EventType("URL").setTotalCount(50).setFailCount(1);

		secondType.addName(new EventName("home").setTotalCount(50).setFailCount(1));
		second.addType(secondType);
		report.addMachine(second);
		return report;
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
		Assert.assertNull(model.get("sortBy"));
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
		Assert.assertEquals("ip=10.0.0.1&domain=cat", model.get("navPrefix"));
		Assert.assertEquals(Boolean.FALSE, model.get("historyMode"));
		Assert.assertArrayEquals(HistoryNav.values(), (Object[]) model.get("historyNavs"));
		Assert.assertEquals(HistoryNav.DAY, model.get("currentNav"));
		Assert.assertEquals("", model.get("customDate"));
		Assert.assertEquals("/cat/mvc/r/e", model.get("baseUri"));
		Assert.assertEquals(Double.valueOf(0.5), model.get("sample"));
		Assert.assertSame(model, model.get("model"));
		Assert.assertNull(model.get("displayNameReport"));
		Assert.assertNull(model.get("pieChart"));

		DisplayTypes types = (DisplayTypes) model.get("displayTypeReport");

		Assert.assertNotNull(types);
		Assert.assertEquals(1, types.getResults().size());
		Assert.assertEquals("URL", types.getResults().get(0).getDetail().getId());
		Assert.assertEquals("cat", fixture.modelService.lastRequest.getDomain());
		Assert.assertEquals(millis("2024010105", "yyyyMMddHH"), fixture.modelService.lastRequest.getStartTime());
		Assert.assertEquals("10.0.0.1", fixture.modelService.lastRequest.getProperty("ip"));
		Assert.assertEquals(1, fixture.mergeHelper.mergeAllIpsCount);
		Assert.assertEquals("10.0.0.1", fixture.mergeHelper.lastIp);
	}

	@Test
	public void shouldBuildNameModelAndPieChartWhenTypeProvided() throws Exception {
		Fixture fixture = new Fixture(sampleWithCat(0.5), reportWithData());
		Map<String, Object> model = fixture.model(SpringMvcControllerTestSupport.params("domain", "cat", "ip",
		      "10.0.0.1", "date", "2024010105", "type", "URL", "sort", "total"));

		Assert.assertEquals("URL", model.get("type"));
		Assert.assertEquals("URL", model.get("encodedType"));
		Assert.assertEquals("total", model.get("sortBy"));
		Assert.assertEquals("ip=10.0.0.1&domain=cat&type=URL", model.get("navPrefix"));
		Assert.assertNull(model.get("displayTypeReport"));

		com.dianping.cat.report.page.event.DisplayNames names =
		      (com.dianping.cat.report.page.event.DisplayNames) model.get("displayNameReport");

		Assert.assertNotNull(names);
		Assert.assertEquals(3, names.getResults().size());
		Assert.assertEquals("TOTAL", names.getResults().get(0).getName());
		Assert.assertEquals("home", names.getResults().get(1).getName());
		Assert.assertEquals("pay", names.getResults().get(2).getName());

		String pieChart = (String) model.get("pieChart");

		Assert.assertNotNull(pieChart);
		Assert.assertTrue(pieChart.contains("home"));
		Assert.assertTrue(pieChart.contains("pay"));
	}

	@Test
	public void shouldWriteVueDataJson() throws Exception {
		Fixture fixture = new Fixture(sampleWithCat(0.5), reportWithData());
		SpringMvcControllerTestSupport.ResponseState state = new SpringMvcControllerTestSupport.ResponseState();
		HttpServletRequest request = fixture.request(SpringMvcControllerTestSupport.params("op", "vueData", "domain",
		      "cat", "ip", "10.0.0.1", "date", "2024010105", "type", "URL"));

		fixture.controller.event(request, fixture.response(state));

		Assert.assertEquals("utf-8", state.encoding);
		Assert.assertEquals("application/json;charset=utf-8", state.contentType);
		Map<String, Object> body = json(state.body.toString());

		Assert.assertEquals("/cat", body.get("contextPath"));
		Assert.assertEquals("cat", body.get("domain"));
		Assert.assertEquals("cat", body.get("displayDomain"));
		Assert.assertEquals("10.0.0.1", body.get("ipAddress"));
		Assert.assertEquals("day", body.get("reportType"));
		Assert.assertEquals("URL", body.get("type"));
		Assert.assertEquals("URL", body.get("encodedType"));
		Assert.assertEquals("2024010105", body.get("date"));
		Assert.assertEquals("2024-01-01 05:00:00", body.get("reportStart"));
		Assert.assertEquals("2024-01-01 06:00:00", body.get("reportEnd"));
		Assert.assertEquals(Boolean.FALSE, body.get("historyMode"));
		Assert.assertEquals(Double.valueOf(0.5), ((Number) body.get("sample")).doubleValue(), 0.0001);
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
		Assert.assertEquals(Double.valueOf(100), ((Number) totalRow.get("totalCount")).doubleValue(), 0.0001);

		Map<?, ?> homeRow = rowById(rows, "home");

		Assert.assertNotNull(homeRow);
		Assert.assertEquals(Boolean.FALSE, homeRow.get("totalRow"));
		Assert.assertEquals(Double.valueOf(80), ((Number) homeRow.get("totalCount")).doubleValue(), 0.0001);
		Assert.assertEquals(Double.valueOf(20), ((Number) homeRow.get("failCount")).doubleValue(), 0.0001);
		Assert.assertEquals(0.25, ((Number) homeRow.get("failPercent")).doubleValue(), 0.0001);
		Assert.assertEquals("/home-ok", homeRow.get("messageUrl"));
		Assert.assertEquals("home", homeRow.get("encodedName"));
		Assert.assertEquals(Double.valueOf(1.5), ((Number) homeRow.get("tps")).doubleValue(), 0.0001);
	}

	@Test
	public void shouldWriteVueGraphDataJson() throws Exception {
		Fixture fixture = new Fixture(sampleWithCat(0.5), reportWithData());
		SpringMvcControllerTestSupport.ResponseState state = new SpringMvcControllerTestSupport.ResponseState();
		HttpServletRequest request = fixture.request(SpringMvcControllerTestSupport.params("op", "vueGraphData",
		      "vueAction", "graphs", "domain", "cat", "ip", "ALL", "date", "2024010105", "type", "URL", "name", "home"));

		fixture.controller.event(request, fixture.response(state));

		Map<String, Object> body = json(state.body.toString());

		Assert.assertEquals(Boolean.FALSE, body.get("historyMode"));
		Assert.assertEquals("svg:Hits Over Time", body.get("graph1"));
		Assert.assertEquals("svg:Failures Over Time", body.get("graph2"));
		Assert.assertEquals(Arrays.asList("Hits Over Time", "Failures Over Time"), fixture.graphBuilder.titles);
		Assert.assertTrue(((String) body.get("distributionChart")).contains("10.0.0.1"));

		List<?> details = (List<?>) body.get("distributionDetails");

		Assert.assertEquals(1, details.size());
		Map<?, ?> detail = (Map<?, ?>) details.get(0);

		Assert.assertEquals("10.0.0.1", detail.get("ip"));
		Assert.assertEquals(Double.valueOf(80), ((Number) detail.get("totalCount")).doubleValue(), 0.0001);
		Assert.assertEquals(Double.valueOf(20), ((Number) detail.get("failCount")).doubleValue(), 0.0001);
		Assert.assertEquals(Double.valueOf(25), ((Number) detail.get("failPercent")).doubleValue(), 0.0001);
		Assert.assertTrue(((String) body.get("hitTrend")).contains("\"title\":\"Hits Over Time\""));
		Assert.assertTrue(((String) body.get("failureTrend")).contains("\"title\":\"Failures Over Time\""));
		Assert.assertEquals("cat", fixture.modelService.lastRequest.getDomain());
		Assert.assertEquals("URL", fixture.modelService.lastRequest.getProperty("type"));
		Assert.assertEquals("home", fixture.modelService.lastRequest.getProperty("name"));
		Assert.assertEquals("ALL", fixture.modelService.lastRequest.getProperty("ip"));
		Assert.assertEquals(0, fixture.mergeHelper.mergeAllNamesCount);
	}

	@Test
	public void shouldFilterReportByGroupForGroupAction() throws Exception {
		Fixture fixture = new Fixture(sampleWithCat(0.5), reportWithTwoIps());
		Map<String, Object> model = fixture.model(SpringMvcControllerTestSupport.params("op", "groupReport", "group",
		      "group1", "date", "2024010105"));

		EventReport report = (EventReport) model.get("report");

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

		EventReport report = (EventReport) model.get("report");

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
		      "domain", "cat", "ip", "10.0.0.1", "date", "20240101", "type", "URL", "name", "home"));

		Assert.assertEquals("historyGraph", model.get("action"));
		Assert.assertEquals(Boolean.TRUE, model.get("historyMode"));
		Assert.assertEquals("day", model.get("reportType"));
		Assert.assertEquals("20240101", model.get("date"));
		Assert.assertEquals(Long.valueOf(millis("20240101", "yyyyMMdd")), model.get("longDate"));
		Assert.assertEquals("2024-01-01 00:00:00", model.get("reportStart"));
		Assert.assertEquals("2024-01-01 23:59:59", model.get("reportEnd"));
		Assert.assertEquals("&startDate=20240101&endDate=20240102", model.get("customDate"));
		Assert.assertEquals(HistoryNav.DAY, model.get("currentNav"));
		Assert.assertEquals("/cat/mvc/r/e", model.get("baseUri"));

		Map<String, Object> hitTrend = json((String) model.get("hitTrend"));
		Map<String, Object> failureTrend = json((String) model.get("failureTrend"));

		Assert.assertEquals("home Hits (count/min)", hitTrend.get("title"));
		Assert.assertEquals("2024/01/01 00:00", hitTrend.get("start"));
		Assert.assertEquals(Double.valueOf(1440), ((Number) hitTrend.get("size")).doubleValue(), 0.0001);
		Assert.assertEquals(Double.valueOf(TimeHelper.ONE_MINUTE), ((Number) hitTrend.get("step")).doubleValue(),
		      0.0001);
		Assert.assertEquals(Collections.singletonList("2024-01-01~01-02"), hitTrend.get("subTitles"));
		Assert.assertEquals("home Error (count/min)", failureTrend.get("title"));
		Assert.assertTrue(String.valueOf(failureTrend.get("values")).contains("0.0"));
	}

	@Test
	public void shouldUseCustomHistoryDatesAndMonthNavigation() throws Exception {
		Fixture fixture = new Fixture(sampleWithCat(0.5), reportWithData());
		Map<String, Object> model = fixture.model(SpringMvcControllerTestSupport.params("op", "historyReport",
		      "reportType", "month", "date", "20240115", "startDate", "20240101", "endDate", "20240131", "type",
		      "URL", "ip", "10.0.0.1"));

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
		      "reportType", "year", "date", "20240101", "type", "URL", "ip", "10.0.0.1"));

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
		      "2024010105"), "/jsp/spring/report/event/event.jsp");
		Assert.assertNotNull(fixture.attributes.get("model"));
		assertForward(fixture, SpringMvcControllerTestSupport.params("op", "graphs", "domain", "cat", "ip",
		      "10.0.0.1", "date", "2024010105", "type", "URL"), "/jsp/spring/report/event/eventGraphs.jsp");
		assertForward(fixture, SpringMvcControllerTestSupport.params("op", "historyGraph", "domain", "cat", "ip",
		      "10.0.0.1", "date", "20240101", "type", "URL"), "/jsp/spring/report/event/eventHistoryGraphs.jsp");
	}

	private void assertForward(Fixture fixture, Map<String, String> parameters, String expectedView) throws Exception {
		SpringMvcControllerTestSupport.ResponseState state = new SpringMvcControllerTestSupport.ResponseState();
		HttpServletRequest request = fixture.request(parameters);
		HttpServletResponse response = fixture.response(state);
		int forwardsBefore = fixture.dispatcher.forwardCount;

		fixture.controller.event(request, response);

		Assert.assertEquals(expectedView, fixture.dispatcher.target);
		Assert.assertEquals(forwardsBefore + 1, fixture.dispatcher.forwardCount);
		Assert.assertSame(response, fixture.dispatcher.lastResponse);
		Assert.assertEquals(0, state.redirectCount);
	}
}
