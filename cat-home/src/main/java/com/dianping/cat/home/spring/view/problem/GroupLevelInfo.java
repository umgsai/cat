package com.dianping.cat.home.spring.view.problem;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

import com.dianping.cat.consumer.problem.model.entity.Entity;
import com.dianping.cat.consumer.problem.model.entity.JavaThread;
import com.dianping.cat.consumer.problem.model.entity.Machine;
import com.dianping.cat.consumer.problem.model.entity.ProblemReport;
import com.dianping.cat.consumer.problem.model.entity.Segment;
import com.dianping.cat.helper.SortHelper;
import com.dianping.cat.report.view.ProblemReportHelper;

public class GroupLevelInfo {
	private List<String> datas = new ArrayList<String>();

	private String date;

	private String domain;

	private Map<String, GroupStatistics> groupStatistics = new LinkedHashMap<String, GroupStatistics>();

	private String ipAddress;

	private int minutes;

	private long longDate;

	public GroupLevelInfo(String domain, String ipAddress, String date, long longDate, int lastMinute) {
		this.date = date;
		this.domain = domain;
		this.ipAddress = ipAddress;
		minutes = lastMinute;
		this.longDate = longDate;
	}

	public GroupLevelInfo display(ProblemReport report) {
		Machine machine = report.getMachines().get(ipAddress);
		if (machine == null) {
			return null;
		}
		Collection<Entity> entities = machine.getEntities().values();

		for (Entity entity : entities) {
			Map<String, JavaThread> threads = entity.getThreads();

			for (java.util.Map.Entry<String, JavaThread> entry : threads.entrySet()) {
				JavaThread thread = entry.getValue();

				String groupName = thread.getGroupName();
				GroupStatistics statistics = findOrCreateGroupStatistics(groupName, minutes);
				statistics.add(thread.getSegments(), entity.getType());
			}
		}
		long currentTimeMillis = System.currentTimeMillis();
		long currentHours = currentTimeMillis - currentTimeMillis % (60 * 60 * 1000);

		if (currentHours == longDate) {
			for (int i = minutes; i >= 0; i--) {
				datas.add(getShowDetailByMinute(i));
			}
		} else {
			for (int i = 0; i <= minutes; i++) {
				datas.add(getShowDetailByMinute(i));
			}
		}
		return this;
	}

	public GroupStatistics findOrCreateGroupStatistics(String groupName, int lastMinute) {
		minutes = lastMinute;

		GroupStatistics value = groupStatistics.get(groupName);
		if (value == null) {
			GroupStatistics result = new GroupStatistics(lastMinute);

			groupStatistics.put(groupName, result);
			return result;
		} else {
			return value;
		}
	}

	public List<String> getDatas() {
		return datas;
	}

	public List<String> getGroups() {
		return SortHelper.sortDomain(groupStatistics.keySet());
	}

	private String getDisplayHour() {
		return date.substring(8, 10);
	}

	private String getShowDetailByMinute(int minute) {
		Map<String, String> params = new LinkedHashMap<String, String>();
		String baseUrl = "/cat/mvc/r/p?op=detail";
		params.put("domain", domain);
		params.put("ip", ipAddress);
		params.put("date", date);
		params.put("minute", Integer.toString(minute));

		StringBuilder sb = new StringBuilder().append("<td>");
		String minuteStr = getDisplayHour() + ":";
		if (minute < 10) {
			minuteStr = minuteStr + "0" + Integer.toString(minute);
		} else {
			minuteStr = minuteStr + Integer.toString(minute);
		}

		sb.append(ProblemReportHelper.createLinkString(baseUrl, "minute", params, minuteStr));
		sb.append("</td>");

		for (String group : getGroups()) {
			sb.append("<td>");
			params.put("group", group);
			GroupStatistics value = groupStatistics.get(group);
			for (String temp : value.getStatistics().get(minute)) {
				String url = ProblemReportHelper.createLinkString(baseUrl, temp, params, "");
				sb.append(url);
			}
			sb.append("</td>");
		}
		return sb.toString();
	}

	public static class GroupStatistics {
		private Map<Integer, TreeSet<String>> statistics = new LinkedHashMap<Integer, TreeSet<String>>();

		public GroupStatistics(int lastMinute) {
			for (int i = 0; i <= lastMinute; i++) {
				statistics.put(i, new TreeSet<String>());
			}
		}

		public void add(Map<Integer, Segment> segments, String type) {
			for (java.util.Map.Entry<Integer, Segment> entry : segments.entrySet()) {
				findOrCreate(entry.getKey()).add(type);
			}
		}

		public TreeSet<String> findOrCreate(Integer key) {
			TreeSet<String> result = statistics.get(key);
			if (result == null) {
				result = new TreeSet<String>();
				statistics.put(key, result);
			}
			return result;
		}

		public Map<Integer, TreeSet<String>> getStatistics() {
			return statistics;
		}

		public TreeSet<String> getTag(int minutes) {
			return statistics.get(minutes);
		}
	}
}
