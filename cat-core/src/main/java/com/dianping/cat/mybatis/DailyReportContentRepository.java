package com.dianping.cat.mybatis;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import jakarta.annotation.Resource;

import org.mybatis.spring.SqlSessionTemplate;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import com.dianping.cat.mybatis.data.DailyReportContentDO;
import com.dianping.cat.mybatis.mapper.DailyReportContentMapper;

import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component("dailyReportContentRepository")
public class DailyReportContentRepository {
	private static final AtomicBoolean SPRING_MAPPER_LOGGED = new AtomicBoolean();

	@Setter
	@Resource(name = "sqlSessionTemplate")
	private SqlSessionTemplate sqlSessionTemplate;

	@Setter
	@Resource(name = "transactionTemplate")
	private TransactionTemplate transactionTemplate;

	public DailyReportContentDO createLocal() {
		return new DailyReportContentDO();
	}

	public int deleteByPK(DailyReportContentDO proto) {
		TransactionTemplate transactionTemplate = springTransactionTemplate();

		try {
			return transactionTemplate.execute(status -> springMapper().deleteByPrimaryKey(proto.getReportId()));
		} catch (Exception e) {
			log.warn("DailyReportContentRepository.deleteByPK failed.", e);
			throw new IllegalStateException("Error when executing deleteByPK for DailyReportContent.", e);
		}
	}

	public List<DailyReportContentDO> findOverloadReport(long startId) {
		DailyReportContentMapper mapper = springMapper();
		DailyReportContentDO record = new DailyReportContentDO();

		record.setStartId(startId);
		try {
			return mapper.findOverloadReport(record);
		} catch (Exception e) {
			log.warn("DailyReportContentRepository.findOverloadReport failed.", e);
			throw new IllegalStateException("Error when executing findOverloadReport for DailyReportContent.", e);
		}
	}

	public DailyReportContentDO findByPK(long keyReportId) {
		DailyReportContentMapper mapper = springMapper();

		try {
			return requireFound(mapper.findByPrimaryKey(keyReportId), "primary key", String.valueOf(keyReportId));
		} catch (EmptyResultDataAccessException e) {
			log.warn("No matching record in DailyReportContentRepository.findByPK.", e);
			throw e;
		} catch (Exception e) {
			log.warn("DailyReportContentRepository.findByPK failed.", e);
			throw new IllegalStateException("Error when executing findByPK for DailyReportContent.", e);
		}
	}

	public int insert(DailyReportContentDO proto) {
		TransactionTemplate transactionTemplate = springTransactionTemplate();

		try {
			return transactionTemplate.execute(status -> springMapper().insert(proto));
		} catch (Exception e) {
			log.warn("DailyReportContentRepository.insert failed.", e);
			throw new IllegalStateException("Error when executing insert for DailyReportContent.", e);
		}
	}

	public int updateByPK(DailyReportContentDO proto) {
		TransactionTemplate transactionTemplate = springTransactionTemplate();

		try {
			return transactionTemplate.execute(status -> springMapper().updateByPrimaryKey(proto));
		} catch (Exception e) {
			log.warn("DailyReportContentRepository.updateByPK failed.", e);
			throw new IllegalStateException("Error when executing updateByPK for DailyReportContent.", e);
		}
	}

	private DailyReportContentMapper springMapper() {
		if (sqlSessionTemplate == null) {
			throw new IllegalStateException("Spring SqlSessionTemplate is not configured for DailyReportContentMapper.");
		}
		if (SPRING_MAPPER_LOGGED.compareAndSet(false, true)) {
			log.info("DailyReportContentRepository is using Spring managed DailyReportContentMapper.");
		}
		return sqlSessionTemplate.getMapper(DailyReportContentMapper.class);
	}

	private TransactionTemplate springTransactionTemplate() {
		if (transactionTemplate == null) {
			throw new IllegalStateException("Spring TransactionTemplate is not configured for DailyReportContentMapper.");
		}
		return transactionTemplate;
	}

	private DailyReportContentDO requireFound(DailyReportContentDO record, String field, String value) {
		if (record == null) {
			throw new EmptyResultDataAccessException("No DailyReportContent found by " + field + "(" + value + ").", 1);
		}

		return record;
	}
}
