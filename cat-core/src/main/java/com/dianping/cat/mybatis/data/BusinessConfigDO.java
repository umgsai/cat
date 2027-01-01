package com.dianping.cat.mybatis.data;

import java.util.Date;

import lombok.Data;
import lombok.Setter;
import lombok.experimental.Tolerate;

@Data
public class BusinessConfigDO {
	@Setter
	private Long id;

	private String name;

	private String domain;

	private String content;

	private Date createTime;

	private Date updateTime;

	@Tolerate
	public void setId(Integer id) {
		this.id = id == null ? null : id.longValue();
	}
}
