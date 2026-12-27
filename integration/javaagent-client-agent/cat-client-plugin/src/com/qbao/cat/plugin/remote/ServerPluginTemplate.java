/**
 * 
 */
package com.qbao.cat.plugin.remote;

import java.util.function.Function;

import com.dianping.cat.Cat;
import com.qbao.cat.plugin.DefaultPluginTemplate;
import com.qbao.cat.plugin.constants.MyCatConstants;

/**
 * @author andersen
 *
 */
public abstract class ServerPluginTemplate<T> extends DefaultPluginTemplate{

	public abstract boolean isEnableTrace(T request);

	protected void logClientTrace(Function<String, String> readHeader) {
		Cat.PropertyContext context = new Cat.PropertyContext("Server");
		MyCatConstants.LEGACY_KEYS.forEach((key, legacyKey) -> {
			String value = readHeader.apply(key);
			context.addProperty(key, value != null ? value : readHeader.apply(legacyKey));
		});
		Cat.logRemoteCallServer(context);
	}

	protected void logClientInfo(String clientAddr, String clientDomain) {
		Cat.logEvent(MyCatConstants.E_CLIENT_ADDR,clientAddr);
		Cat.logEvent(MyCatConstants.E_CALL_APP,clientDomain);
	}
}
