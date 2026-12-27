/*
 * Copyright (c) 2011-2018, Meituan Dianping. All Rights Reserved.
 *
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements. See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License. You may obtain a copy of the License at
 *
 *    http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.dianping.cat.alarm;

import org.junit.runner.RunWith;
import org.junit.runners.Suite;
import org.junit.runners.Suite.SuiteClasses;

import com.dianping.cat.alarm.spi.AlertEntityTest;
import com.dianping.cat.alarm.spi.AlertManagerTest;
import com.dianping.cat.alarm.spi.config.AlarmConfigManagersTest;
import com.dianping.cat.alarm.spi.decorator.DecoratorManagerTest;
import com.dianping.cat.alarm.spi.receiver.ContactorTest;
import com.dianping.cat.alarm.spi.rule.DefaultDataCheckerTest;
import com.dianping.cat.alarm.spi.rule.RuleTypeTest;
import com.dianping.cat.alarm.spi.sender.SenderManagerTest;
import com.dianping.cat.alarm.spi.spliter.SpliterTest;
import com.dianping.cat.alarm.transform.AlarmXmlTransformTest;

@RunWith(Suite.class)
@SuiteClasses({

						AlertEntityTest.class,

						AlertManagerTest.class,

						RuleTypeTest.class,

						DefaultDataCheckerTest.class,

						SpliterTest.class,

						DecoratorManagerTest.class,

						SenderManagerTest.class,

						AlarmConfigManagersTest.class,

						ContactorTest.class,

						AlarmXmlTransformTest.class

})
public class AllTests {

}
