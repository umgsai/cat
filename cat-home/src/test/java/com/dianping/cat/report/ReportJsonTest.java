package com.dianping.cat.report;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import java.util.Set;

import org.junit.Test;

import com.dianping.cat.helper.JsonBuilder;
import com.dianping.cat.report.graph.LineChart;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

public class ReportJsonTest {
	@Test
	public void logMessageKeepsOriginalFieldNamesAndIdLimit() {
		LogMsg message = new LogMsg();
		message.setMsg("orders");
		for (int i = 0; i < 61; i++) {
			message.addId(i);
		}
		JsonObject json = JsonParser.parseString(new JsonBuilder().toJson(message)).getAsJsonObject();

		assertEquals(Set.of("MAX_ID_COUNT", "msg", "count", "ids"), json.keySet());
		assertEquals(60, json.get("MAX_ID_COUNT").getAsInt());
		assertEquals(60, json.getAsJsonArray("ids").size());
		assertEquals("orders", json.get("msg").getAsString());
	}

	@Test
	public void lineChartKeepsSeriesAndAxisKeys() {
		LineChart chart = new LineChart().setTitle("latency").setSize(2).setStep(60);
		chart.addSubTitle("p95").addValue(new double[] { 10.5, 20 });
		chart.setMinTickInterval(5);
		chart.setyEnabled(false);
		JsonObject json = JsonParser.parseString(chart.getJsonString()).getAsJsonObject();

		assertEquals("latency", json.get("title").getAsString());
		assertEquals("p95", json.getAsJsonArray("subTitles").get(0).getAsString());
		assertEquals(JsonParser.parseString("[[10.5,20]]"), json.get("values"));
		assertEquals(5, json.get("minTickInterval").getAsLong());
		assertFalse(json.get("yEnabled").getAsBoolean());
		assertFalse(json.has("dateFormat"));
	}
}
