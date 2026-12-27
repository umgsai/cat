package com.dianping.cat.message.storage;

public interface MessageDumperFactory {

	MessageDumper createMessageDumper(int hour);
}
