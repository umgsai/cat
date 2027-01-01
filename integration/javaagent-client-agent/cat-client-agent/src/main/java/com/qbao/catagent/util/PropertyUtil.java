package com.qbao.catagent.util;

import java.io.BufferedInputStream;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

public class PropertyUtil {
	public static Properties getProperties(String propertyFilePath) {
		Properties prop = new Properties();
		try {
			// 读取属性文件a.properties
			InputStream in = new BufferedInputStream(new FileInputStream(propertyFilePath));
			prop.load(new InputStreamReader(in, "utf-8")); /// 加载属性列表
			in.close();
			return prop;
		} catch (Exception e) {
			Logger.getLogger(PropertyUtil.class.getName()).log(Level.WARNING, "PropertyUtil.getProperties failed.", e);
			return null;
		}
	}
}
