package com.dianping.cat.mybatis.data;

import java.util.Date;

import lombok.Data;
import lombok.Setter;
import lombok.experimental.Tolerate;

@Data
public class MetricGraphDO {
	@Setter
	private Long id;

	private Long graphId;

	private String name;

	private String content;

	private Date createTime;

	private Date updateTime;

	private Integer number;

	@Tolerate
	public void setId(Integer id) {
		this.id = id == null ? null : id.longValue();
	}
}
