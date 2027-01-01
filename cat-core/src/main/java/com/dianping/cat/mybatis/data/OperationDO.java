package com.dianping.cat.mybatis.data;

import java.util.Date;

import lombok.Data;
import lombok.Setter;
import lombok.experimental.Tolerate;

@Data
public class OperationDO {
	@Setter
	private Long id;

	private String user;

	private String module;

	private String operation;

	private Date operationTime;

	private String content;

	private Date createTime;

	private Date updateTime;

	public Date getTime() {
		return operationTime;
	}

	@Tolerate
	public void setId(Integer id) {
		this.id = id == null ? null : id.longValue();
	}

	public void setTime(Date time) {
		operationTime = time;
	}
}
