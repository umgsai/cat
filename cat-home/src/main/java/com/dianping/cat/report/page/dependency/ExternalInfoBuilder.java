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
package com.dianping.cat.report.page.dependency;

import java.util.Objects;
import jakarta.annotation.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.dianping.cat.consumer.problem.model.entity.ProblemReport;
import com.dianping.cat.home.dependency.graph.entity.TopologyGraph;
import com.dianping.cat.home.dependency.graph.entity.TopologyNode;
import com.dianping.cat.report.page.dependency.graph.GraphConstrant;
import com.dianping.cat.report.service.ModelRequest;
import com.dianping.cat.report.service.ModelResponse;
import com.dianping.cat.report.service.ModelService;

@Component
public class ExternalInfoBuilder {

	private static final Logger LOGGER = LoggerFactory.getLogger(ExternalInfoBuilder.class);

	private ModelService<ProblemReport> problemModelService;

	@Resource(name = "problemModelService")
	public void setProblemModelService(ModelService<ProblemReport> service) {
		problemModelService = service;
	}

	public void buildExceptionInfoOnGraph(long hour, TopologyGraph graph) {
		if (graph.getStatus() != GraphConstrant.OK) {
			graph.setDes(Objects.toString(graph.getDes(), "") + buildProblemInfo(graph.getId(), hour));
		}
		for (TopologyNode node : graph.getNodes().values()) {
			if (GraphConstrant.PROJECT.equals(node.getType()) && node.getStatus() != GraphConstrant.OK) {
				node.setDes(Objects.toString(node.getDes(), "") + buildProblemInfo(node.getId(), hour));
			}
		}
	}

	private String buildProblemInfo(String domain, long hour) {
		ModelRequest request = new ModelRequest(domain, hour).setProperty("date", String.valueOf(hour))
				.setProperty("type", "view");
		try {
			if (!problemModelService.isEligible(request)) {
				LOGGER.error("No eligible problem model service registered, request={}", request);
				return "";
			}
			ModelResponse<ProblemReport> response = problemModelService.invoke(request);
			ProblemReport report = response.getModel();

			if (report == null) {
				return "";
			}
			ProblemInfoVisitor visitor = new ProblemInfoVisitor();

			visitor.visitProblemReport(report);
			return visitor.buildExceptionInfo();
		} catch (RuntimeException e) {
			LOGGER.warn("Unable to load topology exception details, request={}", request, e);
			return "";
		}
	}
}
