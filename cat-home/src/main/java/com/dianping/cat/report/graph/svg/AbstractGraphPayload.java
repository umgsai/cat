/*
 * Copyright (c) 2011-2018, Meituan Dianping. All Rights Reserved.
 *
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements. See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License. You may obtain a copy of the License at
 *
 *    http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.dianping.cat.report.graph.svg;

public abstract class AbstractGraphPayload implements GraphPayload {
	private String axisXLabel;

	private String axisYLabel;

	private String title;

	private double[] values;

	public AbstractGraphPayload(String title, String axisXLabel, String axisYLabel) {
		this.title = title;
		this.axisXLabel = axisXLabel;
		this.axisYLabel = axisYLabel;
	}

	@Override
	public String getAxisXLabel(int index) {
		return String.valueOf(index);
	}

	@Override
	public String getAxisXTitle() {
		return axisXLabel;
	}

	@Override
	public String getAxisYTitle() {
		return axisYLabel;
	}

	@Override
	public int getColumns() {
		return getValues().length;
	}

	@Override
	public String getDescription() {
		return null;
	}

	@Override
	public int getDisplayHeight() {
		return getHeight();
	}

	@Override
	public int getDisplayWidth() {
		return getWidth() - 50;
	}

	@Override
	public int getHeight() {
		return 250;
	}

	@Override
	public String getIdPrefix() {
		Class<?> clazz = getClass();

		if (clazz.isAnonymousClass()) {
			return "a";
		} else {
			return clazz.getSimpleName().substring(0, 1);
		}
	}

	@Override
	public int getMarginBottom() {
		return 50;
	}

	@Override
	public int getMarginLeft() {
		return 90;
	}

	@Override
	public int getMarginRight() {
		return 10;
	}

	@Override
	public int getMarginTop() {
		return 40;
	}

	@Override
	public int getOffsetX() {
		return 0;
	}

	@Override
	public int getOffsetY() {
		return 0;
	}

	@Override
	public int getRows() {
		return 5;
	}

	@Override
	public String getTitle() {
		return title;
	}

	@Override
	public final double[] getValues() {
		if (values == null) {
			values = loadValues();
		}

		return values;
	}

	@Override
	public int getWidth() {
		return 580 - 50;
	}

	@Override
	public boolean isAxisXLabelRotated() {
		return false;
	}

	@Override
	public boolean isAxisXLabelSkipped() {
		return getValues().length >= 16;
	}

	@Override
	public boolean isStandalone() {
		return true;
	}

	protected abstract double[] loadValues();
}
