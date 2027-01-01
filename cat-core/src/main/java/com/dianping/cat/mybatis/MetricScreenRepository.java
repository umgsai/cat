package com.dianping.cat.mybatis;

import com.dianping.cat.mybatis.data.MetricScreenDO;
import com.dianping.cat.mybatis.mapper.MetricScreenMapper;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.dao.EmptyResultDataAccessException;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component("metricScreenRepository")
public class MetricScreenRepository extends SpringBackedRepositorySupport<MetricScreenMapper> {
	private static final String MAPPER_RESOURCE = "mybatis/mapper/MetricScreenMapper.xml";

	public MetricScreenRepository() {
		super(MetricScreenMapper.class, MAPPER_RESOURCE,
				"MetricScreenRepository is using Spring managed MetricScreenMapper.");
	}

	public MetricScreenDO createLocal() {
		return new MetricScreenDO();
	}

	public int deleteByPK(MetricScreenDO proto) {
		TransactionTemplate transactionTemplate = springTransactionTemplate();

		try {
			return transactionTemplate.execute(status -> springMapper(log).deleteByPrimaryKey(proto.getId()));
		} catch (Exception e) {
			log.warn("MetricScreenRepository.deleteByPK failed.", e);
			throw new IllegalStateException("Error when executing deleteByPK for MetricScreen.", e);
		}
	}

	public int deleteByName(MetricScreenDO proto) {
		TransactionTemplate transactionTemplate = springTransactionTemplate();

		try {
			return transactionTemplate.execute(status -> springMapper(log).deleteByName(proto));
		} catch (Exception e) {
			log.warn("MetricScreenRepository.deleteByName failed.", e);
			throw new IllegalStateException("Error when executing deleteByName for MetricScreen.", e);
		}
	}

	public int deleteByNameGraph(MetricScreenDO proto) {
		TransactionTemplate transactionTemplate = springTransactionTemplate();

		try {
			return transactionTemplate.execute(status -> springMapper(log).deleteByNameGraph(proto));
		} catch (Exception e) {
			log.warn("MetricScreenRepository.deleteByNameGraph failed.", e);
			throw new IllegalStateException("Error when executing deleteByNameGraph for MetricScreen.", e);
		}
	}

	public List<MetricScreenDO> findAll() {
		MetricScreenMapper mapper = springMapper(log);
		MetricScreenDO record = new MetricScreenDO();

		try {
			return mapper.findAll(record);
		} catch (Exception e) {
			log.warn("MetricScreenRepository.findAll failed.", e);
			throw new IllegalStateException("Error when executing findAll for MetricScreen.", e);
		}
	}

	public List<MetricScreenDO> findByName(String name) {
		MetricScreenMapper mapper = springMapper(log);
		MetricScreenDO record = new MetricScreenDO();

		record.setName(name);
		try {
			return mapper.findByName(record);
		} catch (Exception e) {
			log.warn("MetricScreenRepository.findByName failed.", e);
			throw new IllegalStateException("Error when executing findByName for MetricScreen.", e);
		}
	}

	public MetricScreenDO findByPK(int id) {
		return findByPK((long) id);
	}

	public MetricScreenDO findByPK(long id) {
		MetricScreenMapper mapper = springMapper(log);

		try {
			return requireFound(mapper.findByPrimaryKey(id), "primary key", String.valueOf(id));
		} catch (EmptyResultDataAccessException e) {
			log.warn("No matching record in MetricScreenRepository.findByPK.", e);
			throw e;
		} catch (Exception e) {
			log.warn("MetricScreenRepository.findByPK failed.", e);
			throw new IllegalStateException("Error when executing findByPK for MetricScreen.", e);
		}
	}

	public MetricScreenDO findByNameGraph(String name, String graphName) {
		MetricScreenMapper mapper = springMapper(log);
		MetricScreenDO record = new MetricScreenDO();

		record.setName(name);
		record.setGraphName(graphName);
		try {
			MetricScreenDO result = mapper.findByNameGraph(record).stream().findFirst().orElse(null);

			return requireFound(result, "findByNameGraph", record.toString());
		} catch (EmptyResultDataAccessException e) {
			log.warn("No matching record in MetricScreenRepository.findByNameGraph.", e);
			throw e;
		} catch (Exception e) {
			log.warn("MetricScreenRepository.findByNameGraph failed.", e);
			throw new IllegalStateException("Error when executing findByNameGraph for MetricScreen.", e);
		}
	}

	public int insert(MetricScreenDO proto) {
		TransactionTemplate transactionTemplate = springTransactionTemplate();

		try {
			return transactionTemplate.execute(status -> springMapper(log).insert(proto));
		} catch (Exception e) {
			log.warn("MetricScreenRepository.insert failed.", e);
			throw new IllegalStateException("Error when executing insert for MetricScreen.", e);
		}
	}

	public int insertOrUpdateByNameGraph(MetricScreenDO proto) {
		TransactionTemplate transactionTemplate = springTransactionTemplate();

		try {
			return transactionTemplate.execute(status -> springMapper(log).insertOrUpdateByNameGraph(proto));
		} catch (Exception e) {
			log.warn("MetricScreenRepository.insertOrUpdateByNameGraph failed.", e);
			throw new IllegalStateException("Error when executing insertOrUpdateByNameGraph for MetricScreen.", e);
		}
	}

	public int updateByPK(MetricScreenDO proto) {
		TransactionTemplate transactionTemplate = springTransactionTemplate();

		try {
			return transactionTemplate.execute(status -> springMapper(log).updateByPrimaryKey(proto));
		} catch (Exception e) {
			log.warn("MetricScreenRepository.updateByPK failed.", e);
			throw new IllegalStateException("Error when executing updateByPK for MetricScreen.", e);
		}
	}

	private MetricScreenDO requireFound(MetricScreenDO record, String field, String value) {
		if (record == null) {
			throw new EmptyResultDataAccessException("No MetricScreen found by " + field + "(" + value + ").", 1);
		}

		return record;
	}
}
