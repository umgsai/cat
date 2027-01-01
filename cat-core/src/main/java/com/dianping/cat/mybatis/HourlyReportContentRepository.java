package com.dianping.cat.mybatis;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import jakarta.annotation.Resource;

import org.mybatis.spring.SqlSessionTemplate;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import com.dianping.cat.mybatis.data.HourlyReportContentDO;
import com.dianping.cat.mybatis.mapper.HourlyReportContentMapper;

import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component("hourlyReportContentRepository")
public class HourlyReportContentRepository {
	private static final AtomicBoolean SPRING_MAPPER_LOGGED = new AtomicBoolean();

	@Setter
	@Resource(name = "sqlSessionTemplate")
	private SqlSessionTemplate sqlSessionTemplate;

	@Setter
	@Resource(name = "transactionTemplate")
	private TransactionTemplate transactionTemplate;

	public HourlyReportContentDO createLocal() {
		return new HourlyReportContentDO();
	}

	public int deleteByPK(HourlyReportContentDO proto) {
		TransactionTemplate transactionTemplate = springTransactionTemplate();

		try {
			return transactionTemplate.execute(status -> springMapper().deleteByPrimaryKey(proto.getReportId()));
		} catch (Exception e) {
			log.warn("HourlyReportContentRepository.deleteByPK failed.", e);
			throw new IllegalStateException("Error when executing deleteByPK for HourlyReportContent.", e);
		}
	}

	public List<HourlyReportContentDO> findOverloadReport(long startId) {
		HourlyReportContentMapper mapper = springMapper();
		HourlyReportContentDO record = new HourlyReportContentDO();

		record.setStartId(startId);
		try {
			return mapper.findOverloadReport(record);
		} catch (Exception e) {
			log.warn("HourlyReportContentRepository.findOverloadReport failed.", e);
			throw new IllegalStateException("Error when executing findOverloadReport for HourlyReportContent.", e);
		}
	}

	public HourlyReportContentDO findByPK(long keyReportId, java.util.Date period) {
		HourlyReportContentMapper mapper = springMapper();

		try {
			return requireFound(mapper.findByPrimaryKey(keyReportId), "primary key", String.valueOf(keyReportId));
		} catch (EmptyResultDataAccessException e) {
			log.warn("No matching record in HourlyReportContentRepository.findByPK.", e);
			throw e;
		} catch (Exception e) {
			log.warn("HourlyReportContentRepository.findByPK failed.", e);
			throw new IllegalStateException("Error when executing findByPK for HourlyReportContent.", e);
		}
	}

	public int insert(HourlyReportContentDO proto) {
		TransactionTemplate transactionTemplate = springTransactionTemplate();

		try {
			return transactionTemplate.execute(status -> springMapper().insert(proto));
		} catch (Exception e) {
			log.warn("HourlyReportContentRepository.insert failed.", e);
			throw new IllegalStateException("Error when executing insert for HourlyReportContent.", e);
		}
	}

	public boolean exists(long reportId) {
		return springMapper().exists(reportId);
	}

	public int updateByPK(HourlyReportContentDO proto) {
		TransactionTemplate transactionTemplate = springTransactionTemplate();

		try {
			return transactionTemplate.execute(status -> springMapper().updateByPrimaryKey(proto));
		} catch (Exception e) {
			log.warn("HourlyReportContentRepository.updateByPK failed.", e);
			throw new IllegalStateException("Error when executing updateByPK for HourlyReportContent.", e);
		}
	}

	private HourlyReportContentMapper springMapper() {
		if (sqlSessionTemplate == null) {
			throw new IllegalStateException("Spring SqlSessionTemplate is not configured for HourlyReportContentMapper.");
		}
		if (SPRING_MAPPER_LOGGED.compareAndSet(false, true)) {
			log.info("HourlyReportContentRepository is using Spring managed HourlyReportContentMapper.");
		}
		return sqlSessionTemplate.getMapper(HourlyReportContentMapper.class);
	}

	private TransactionTemplate springTransactionTemplate() {
		if (transactionTemplate == null) {
			throw new IllegalStateException("Spring TransactionTemplate is not configured for HourlyReportContentMapper.");
		}
		return transactionTemplate;
	}

	private HourlyReportContentDO requireFound(HourlyReportContentDO record, String field, String value) {
		if (record == null) {
			throw new EmptyResultDataAccessException("No HourlyReportContent found by " + field + "(" + value + ").", 1);
		}

		return record;
	}
}
