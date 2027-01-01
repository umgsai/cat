package com.dianping.cat.mybatis.data;

import java.util.Date;

import lombok.Data;
import lombok.Setter;
import lombok.experimental.Tolerate;

@Data
public class UserDefineRuleDO {
	@Setter
	private Long id;

	private String content;

	private Date createTime;

	private Date updateTime;

	@Setter
	private Long maxId;

	@Tolerate
	public void setId(Integer id) {
		this.id = id == null ? null : id.longValue();
	}

	@Tolerate
	public void setMaxId(Integer maxId) {
		this.maxId = maxId == null ? null : maxId.longValue();
	}
}
