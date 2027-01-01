package com.dianping.cat.mybatis.data;

import java.util.Date;

import lombok.Data;
import lombok.Setter;
import lombok.experimental.Tolerate;

@Data
public class OverloadDO {
	@Setter
	private Long id;

	@Setter
	private Long reportId;

	private Integer reportType;

	private Double reportSize;

	private Date period;

	private Date createTime;

	private Date updateTime;

	@Setter
	private Long maxId;

	@Setter
	private Long count;

	private Date startTime;

	private Date endTime;

	private Integer type;

	@Tolerate
	public void setCount(Integer count) {
		this.count = count == null ? null : count.longValue();
	}

	@Tolerate
	public void setId(Integer id) {
		this.id = id == null ? null : id.longValue();
	}

	@Tolerate
	public void setMaxId(Integer maxId) {
		this.maxId = maxId == null ? null : maxId.longValue();
	}

	@Tolerate
	public void setReportId(Integer reportId) {
		this.reportId = reportId == null ? null : reportId.longValue();
	}
}
