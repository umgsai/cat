package com.dianping.cat.home.spring.web;

import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.Assert;
import org.junit.Test;

import com.dianping.cat.helper.JsonBuilder;
import com.dianping.cat.helper.TimeHelper;
import com.dianping.cat.report.graph.LineChart;
import com.dianping.cat.report.page.business.graph.BusinessGraphCreator;
import com.dianping.cat.service.ProjectService;
import com.dianping.cat.system.page.business.config.BusinessTagConfigManager;

public class SpringMvcBusinessReportControllerTest {

	private static class RecordingBusinessGraphCreator extends BusinessGraphCreator {
		private final Map<String, LineChart> m_charts = new LinkedHashMap<String, LineChart>();

		private String m_mode;

		private String m_name;

		private Date m_start;

		private Date m_end;

		@Override
		public Map<String, LineChart> buildGraphByDomain(Date start, Date end, String domain) {
			m_mode = "domain";
			m_name = domain;
			m_start = start;
			m_end = end;
			return m_charts;
		}

		@Override
		public Map<String, LineChart> buildGraphByTag(Date start, Date end, String tag) {
			m_mode = "tag";
			m_name = tag;
			m_start = start;
			m_end = end;
			return m_charts;
		}
	}

	private static class Fixture {
		private final RecordingBusinessGraphCreator creator = new RecordingBusinessGraphCreator();

		private final SpringMvcBusinessReportController controller = new SpringMvcBusinessReportController();

		private final SpringMvcControllerTestSupport.Dispatcher dispatcher = new SpringMvcControllerTestSupport.Dispatcher();

		private final SpringMvcControllerTestSupport.ResponseState state = new SpringMvcControllerTestSupport.ResponseState();

		private final Map<String, Object> attributes = new LinkedHashMap<String, Object>();

		Fixture() {
			Set<String> domains = new LinkedHashSet<String>(Arrays.asList("cat", "mobile"));

			SpringMvcControllerTestSupport.inject(controller, "businessGraphCreator", creator);
			SpringMvcControllerTestSupport.inject(controller, "jsonBuilder", new JsonBuilder());
			SpringMvcControllerTestSupport.inject(controller, "projectService", new ProjectService() {
				@Override
				public Set<String> findAllDomains() {
					return domains;
				}
			});
			SpringMvcControllerTestSupport.inject(controller, "businessTagConfigManager", new BusinessTagConfigManager() {
				@Override
				public Set<String> findAllTags() {
					return new LinkedHashSet<String>(Arrays.asList("tag-a", "tag-b"));
				}
			});
		}

		Map<String, Object> model(Map<String, String> parameters) {
			return controller.businessModel(SpringMvcControllerTestSupport.request(parameters, attributes,
			      "/cat/mvc/r/business", dispatcher));
		}
	}

	private static LineChart chart() {
		LineChart chart = new LineChart();

		chart.setId("cpu");
		chart.setTitle("CPU");
		chart.setHtmlTitle("CPU-HTML");
		chart.setUnit("%");
		chart.setStep(60000L);
		chart.setSize(2);
		chart.setStart(new Date(0L));
		chart.setDatas(Arrays.asList(Collections.singletonMap(Long.valueOf(1000L), Double.valueOf(0.5D))));
		chart.setSubTitles(Arrays.asList("sub1"));
		return chart;
	}

	@Test
	public void shouldBuildDomainModelWithDefaults() {
		Fixture fixture = new Fixture();
		LineChart chart = chart();

		fixture.creator.m_charts.put("cpu", chart);

		Map<String, Object> model = fixture.model(Collections.<String, String>emptyMap());

		Assert.assertEquals("domain", fixture.creator.m_mode);
		Assert.assertEquals("cat", fixture.creator.m_name);
		Assert.assertEquals(TimeHelper.ONE_HOUR * 4, fixture.creator.m_end.getTime() - fixture.creator.m_start.getTime());
		Assert.assertEquals("/cat", model.get("contextPath"));
		Assert.assertEquals("cat", model.get("name"));
		Assert.assertEquals("cat", model.get("domain"));
		Assert.assertEquals("cat", model.get("displayDomain"));
		Assert.assertEquals("domain", model.get("type"));
		Assert.assertEquals(Integer.valueOf(4), model.get("timeRange"));
		Assert.assertEquals(1, ((List<LineChart>) model.get("lineCharts")).size());
		Assert.assertSame(chart, ((List<LineChart>) model.get("lineCharts")).get(0));
		Assert.assertEquals(new LinkedHashSet<String>(Arrays.asList("cat", "mobile")), model.get("domains"));
		Assert.assertEquals(new LinkedHashSet<String>(Arrays.asList("tag-a", "tag-b")), model.get("tags"));
		Assert.assertEquals(8, ((List<?>) model.get("ranges")).size());
		Assert.assertEquals(6, ((Object[]) model.get("navs")).length);
		Assert.assertEquals("/cat/mvc/r/business", model.get("baseUri"));
		Assert.assertNotNull(model.get("startTime"));
		Assert.assertNotNull(model.get("endTime"));
	}

	@Test
	public void shouldBuildTagModelWithExplicitDatesAndStep() {
		Fixture fixture = new Fixture();

		fixture.creator.m_charts.put("cpu", chart());

		Map<String, Object> model = fixture.model(SpringMvcControllerTestSupport.params("type", "tag", "name", "my-tag",
		      "timeRange", "6", "step", "2", "endDate", "2026-06-27 10:30", "startDate", "2026-06-27 08:15"));

		Assert.assertEquals("tag", fixture.creator.m_mode);
		Assert.assertEquals("my-tag", fixture.creator.m_name);
		Assert.assertEquals("tag", model.get("type"));
		Assert.assertEquals("cat", model.get("domain"));
		Assert.assertEquals("cat", model.get("displayDomain"));
		Assert.assertEquals("my-tag", model.get("name"));
		Assert.assertEquals(Integer.valueOf(6), model.get("timeRange"));
		Assert.assertEquals("2026-06-27 10:00", model.get("startTime"));
		Assert.assertEquals("2026-06-27 12:00", model.get("endTime"));
	}

	@Test
	public void shouldAlignDatesThroughEndDateAndStartDateWithStep() {
		Fixture fixture = new Fixture();

		Map<String, Object> model = fixture.model(SpringMvcControllerTestSupport.params("type", "domain", "name", "api",
		      "step", "2", "endDate", "2026-06-27 10:30", "startDate", "2026-06-27 08:15"));

		Assert.assertEquals("domain", fixture.creator.m_mode);
		Assert.assertEquals("api", fixture.creator.m_name);
		Assert.assertEquals("2026-06-27 10:00", model.get("startTime"));
		Assert.assertEquals("2026-06-27 12:00", model.get("endTime"));
	}

	@Test
	public void shouldFallbackOnInvalidParameters() {
		Fixture fixture = new Fixture();
		Map<String, Object> model = fixture.model(SpringMvcControllerTestSupport.params("type", "unknown", "name", "",
		      "timeRange", "bad", "step", "bad", "endDate", "bad", "startDate", "worse"));

		Assert.assertEquals("domain", fixture.creator.m_mode);
		Assert.assertEquals("domain", model.get("type"));
		Assert.assertEquals("cat", model.get("name"));
		Assert.assertEquals(Integer.valueOf(4), model.get("timeRange"));
	}

	@Test
	public void shouldStartFromRequestedEndWhenStartDateMissing() {
		Fixture fixture = new Fixture();
		Map<String, Object> model = fixture.model(SpringMvcControllerTestSupport.params("endDate", "2026-06-27 10:30",
		      "step", "1", "timeRange", "2"));

		Assert.assertEquals("2026-06-27 09:00", model.get("startTime"));
		Assert.assertEquals("2026-06-27 11:00", model.get("endTime"));
	}

	@Test
	public void shouldForwardJspAndExposeModelAttributes() throws Exception {
		Fixture fixture = new Fixture();

		fixture.controller.business(
		      SpringMvcControllerTestSupport.request(Collections.<String, String>emptyMap(), fixture.attributes,
		            "/cat/mvc/r/business", fixture.dispatcher),
		      SpringMvcControllerTestSupport.response(fixture.state));

		Assert.assertEquals("/jsp/spring/report/business/business.jsp", fixture.dispatcher.target);
		Assert.assertEquals(1, fixture.dispatcher.forwardCount);
		Assert.assertEquals("/cat/mvc/r/business", fixture.attributes.get("baseUri"));
		Assert.assertEquals("cat", fixture.attributes.get("name"));
		Assert.assertTrue(fixture.attributes.get("lineCharts") instanceof List);
	}

	@Test
	public void shouldWriteVueBusinessReportJson() throws Exception {
		Fixture fixture = new Fixture();
		LineChart chart = chart();

		fixture.creator.m_charts.put("cpu", chart);
		fixture.controller.business(
		      SpringMvcControllerTestSupport.request(
		            SpringMvcControllerTestSupport.params("op", "vueData", "type", "domain", "name", "cat", "timeRange",
		                  "2", "startDate", "2026-06-27 08:00", "endDate", "2026-06-27 10:00"),
		            fixture.attributes, "/cat/mvc/r/business", fixture.dispatcher),
		      SpringMvcControllerTestSupport.response(fixture.state));
		fixture.state.writer.flush();

		String body = fixture.state.body.toString();

		Assert.assertEquals(0, fixture.dispatcher.forwardCount);
		Assert.assertEquals("utf-8", fixture.state.encoding);
		Assert.assertEquals("application/json;charset=utf-8", fixture.state.contentType);
		Assert.assertTrue(body.contains("\"contextPath\":\"/cat\""));
		Assert.assertTrue(body.contains("\"domain\":\"cat\""));
		Assert.assertTrue(body.contains("\"displayDomain\":\"cat\""));
		Assert.assertTrue(body.contains("\"name\":\"cat\""));
		Assert.assertTrue(body.contains("\"type\":\"domain\""));
		Assert.assertTrue(body.contains("\"timeRange\":2"));
		Assert.assertTrue(body.contains("\"startTime\":\"2026-06-27 08:00\""));
		Assert.assertTrue(body.contains("\"endTime\":\"2026-06-27 10:00\""));
		Assert.assertTrue(body.contains("\"domains\":[\"cat\",\"mobile\"]"));
		Assert.assertTrue(body.contains("\"tags\":[\"tag-a\",\"tag-b\"]"));
		Assert.assertTrue(body.contains("\"id\":\"cpu\""));
		Assert.assertTrue(body.contains("\"title\":\"CPU\""));
		Assert.assertTrue(body.contains("\"htmlTitle\":\"CPU-HTML\""));
		Assert.assertTrue(body.contains("\"unit\":\"%\""));
		Assert.assertTrue(body.contains("\"start\":\"" + chart.getStart() + "\""));
		Assert.assertTrue(body.contains("\"datas\":[{\"1000\":0.5}]"));
		Assert.assertTrue(body.contains("\"subTitles\":[\"sub1\"]"));
		Assert.assertTrue(body.contains("\"ranges\":[{\"duration\":1,\"title\":\"1小时\"}"));
		Assert.assertTrue(body.contains("\"navs\":[{\"hours\":-168,\"title\":\"-7d\"}"));
	}
}
