package com.dianping.cat.message.internal;

import java.util.ArrayList;
import java.util.List;

import com.dianping.cat.message.Log;
import com.dianping.cat.message.LogSegment;

import lombok.Getter;

public class DefaultLogSegment implements LogSegment {
	@Getter
	private final List<Log> logs = new ArrayList<>();

	@Override
	public String getDomain() {
		return null;
	}

	@Override
	public String getHostName() {
		return null;
	}

	@Override
	public String getIpAddress() {
		return null;
	}
}
