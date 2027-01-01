package com.dianping.cat.mybatis.data;

import java.util.Date;

import lombok.Data;
import lombok.Setter;
import lombok.experimental.Tolerate;

@Data
public class ServerAlarmRuleDO {
	@Setter
	private Long id;

	private String category;

	private String endPoint;

	private String measurement;

	private String tags;

	private String content;

	private String type;

	private String creator;

	private Date createTime;

	private Date updateTime;

	@Tolerate
	public void setId(Integer id) {
		this.id = id == null ? null : id.longValue();
	}
}
