package com.dianping.cat.mybatis;

import java.util.List;

import org.springframework.stereotype.Component;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.transaction.support.TransactionTemplate;

import com.dianping.cat.mybatis.data.BusinessConfigDO;
import com.dianping.cat.mybatis.mapper.BusinessConfigMapper;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component("businessConfigRepository")
public class BusinessConfigRepository extends SpringBackedRepositorySupport<BusinessConfigMapper> {
	private static final String MAPPER_RESOURCE = "mybatis/mapper/BusinessConfigMapper.xml";

	public BusinessConfigRepository() {
		super(BusinessConfigMapper.class, MAPPER_RESOURCE,
				"BusinessConfigRepository is using Spring managed BusinessConfigMapper.");
	}

	public BusinessConfigDO createLocal() {
		return new BusinessConfigDO();
	}

	public int deleteByPK(BusinessConfigDO proto) {
		TransactionTemplate transactionTemplate = springTransactionTemplate();

		return transactionTemplate.execute(status -> springMapper(log).deleteByPrimaryKey(proto.getId()));
	}

	public List<BusinessConfigDO> findByName(String name) {
		BusinessConfigMapper mapper = springMapper(log);
		BusinessConfigDO record = new BusinessConfigDO();

		record.setName(name);
		return mapper.findByName(record);
	}

	public BusinessConfigDO findByPK(int keyId) {
		return findByPK((long) keyId);
	}

	public BusinessConfigDO findByPK(long keyId) {
		BusinessConfigMapper mapper = springMapper(log);

		return requireFound(mapper.findByPrimaryKey(keyId), "primary key", String.valueOf(keyId));
	}

	public BusinessConfigDO findByNameDomain(String name, String domain) {
		BusinessConfigMapper mapper = springMapper(log);
		BusinessConfigDO record = new BusinessConfigDO();

		record.setName(name);
		record.setDomain(domain);
		BusinessConfigDO result = mapper.findByNameDomain(record).stream().findFirst().orElse(null);

		return requireFound(result, "findByNameDomain", record.toString());
	}

	public int insert(BusinessConfigDO proto) {
		TransactionTemplate transactionTemplate = springTransactionTemplate();

		int count = transactionTemplate.execute(status -> springMapper(log).insert(proto));

		return count;
	}

	public int updateByPK(BusinessConfigDO proto) {
		TransactionTemplate transactionTemplate = springTransactionTemplate();

		return transactionTemplate.execute(status -> springMapper(log).updateByPrimaryKey(proto));
	}

	public int updateBaseConfigByDomain(BusinessConfigDO proto) {
		TransactionTemplate transactionTemplate = springTransactionTemplate();

		return transactionTemplate.execute(status -> springMapper(log).updateBaseConfigByDomain(proto));
	}

	private BusinessConfigDO requireFound(BusinessConfigDO record, String field, String value) {
		if (record == null) {
			throw new EmptyResultDataAccessException("No BusinessConfig found by " + field + "(" + value + ").", 1);
		}

		return record;
	}
}
