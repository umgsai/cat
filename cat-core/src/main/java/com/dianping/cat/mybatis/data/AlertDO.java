package com.dianping.cat.mybatis.data;

import java.util.Date;

import lombok.Data;
import lombok.Setter;
import lombok.experimental.Tolerate;

@Data
public class AlertDO {
	@Setter
	private Long id;

	private String domain;

	private Date alertTime;

	private String category;

	private String type;

	private String content;

	private String metric;

	private Date createTime;

	private Date updateTime;

	private Date startTime;

	private Date endTime;

	private String[] categories;

	@Tolerate
	public void setId(Integer id) {
		this.id = id == null ? null : id.longValue();
	}
}
