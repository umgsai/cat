package com.dianping.cat.mybatis;

import com.dianping.cat.mybatis.data.AlertSummaryDO;
import com.dianping.cat.mybatis.mapper.AlertSummaryMapper;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.dao.EmptyResultDataAccessException;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component("alertSummaryRepository")
public class AlertSummaryRepository extends SpringBackedRepositorySupport<AlertSummaryMapper> {
	private static final String MAPPER_RESOURCE = "mybatis/mapper/AlertSummaryMapper.xml";

	public AlertSummaryRepository() {
		super(AlertSummaryMapper.class, MAPPER_RESOURCE,
				"AlertSummaryRepository is using Spring managed AlertSummaryMapper.");
	}

	public AlertSummaryDO createLocal() {
		return new AlertSummaryDO();
	}

	public int deleteByPK(AlertSummaryDO proto) {
		TransactionTemplate transactionTemplate = springTransactionTemplate();

		try {
			return transactionTemplate.execute(status -> springMapper(log).deleteByPrimaryKey(proto.getId()));
		} catch (Exception e) {
			log.warn("AlertSummaryRepository.deleteByPK failed.", e);
			throw new IllegalStateException("Error when executing deleteByPK for AlertSummary.", e);
		}
	}

	public AlertSummaryDO findByPK(int id) {
		return findByPK((long) id);
	}

	public AlertSummaryDO findByPK(long id) {
		AlertSummaryMapper mapper = springMapper(log);

		try {
			return requireFound(mapper.findByPrimaryKey(id), "primary key", String.valueOf(id));
		} catch (EmptyResultDataAccessException e) {
			log.warn("No matching record in AlertSummaryRepository.findByPK.", e);
			throw e;
		} catch (Exception e) {
			log.warn("AlertSummaryRepository.findByPK failed.", e);
			throw new IllegalStateException("Error when executing findByPK for AlertSummary.", e);
		}
	}

	public int insert(AlertSummaryDO proto) {
		TransactionTemplate transactionTemplate = springTransactionTemplate();

		try {
			return transactionTemplate.execute(status -> springMapper(log).insert(proto));
		} catch (Exception e) {
			log.warn("AlertSummaryRepository.insert failed.", e);
			throw new IllegalStateException("Error when executing insert for AlertSummary.", e);
		}
	}

	public int updateByPK(AlertSummaryDO proto) {
		TransactionTemplate transactionTemplate = springTransactionTemplate();

		try {
			return transactionTemplate.execute(status -> springMapper(log).updateByPrimaryKey(proto));
		} catch (Exception e) {
			log.warn("AlertSummaryRepository.updateByPK failed.", e);
			throw new IllegalStateException("Error when executing updateByPK for AlertSummary.", e);
		}
	}

	private AlertSummaryDO requireFound(AlertSummaryDO record, String field, String value) {
		if (record == null) {
			throw new EmptyResultDataAccessException("No AlertSummary found by " + field + "(" + value + ").", 1);
		}

		return record;
	}
}
