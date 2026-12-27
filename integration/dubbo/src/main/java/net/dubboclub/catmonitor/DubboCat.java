package net.dubboclub.catmonitor;

import com.dianping.cat.Cat;
import com.dianping.cat.configuration.ConfigureManager;
import org.slf4j.LoggerFactory;

/**
 * Created by bieber on 2015/11/16.
 */
public class DubboCat {

    private static volatile boolean isEnable = true;

    /**
     * 禁用dubbo cat
     */
    public static void disable(){
        isEnable=false;
    }

    /**
     * 启用dubbo cat
     */
    public static void enable(){
        isEnable=true;
    }

    /**
     * 是否有效
     * @return
     */
    public static boolean isEnable(){
        if (!isEnable) {
            return false;
        }
        try {
            if (!Cat.getBootstrap().isInitialized()) {
                Cat.getBootstrap().initialize();
            }
            return Cat.getBootstrap().getComponentContext().lookup(ConfigureManager.class).isEnabled();
        } catch (Throwable e) {
            LoggerFactory.getLogger(DubboCat.class).error("[DUBBO] Cat init error.", e);
            return false;
        }
    }
}
