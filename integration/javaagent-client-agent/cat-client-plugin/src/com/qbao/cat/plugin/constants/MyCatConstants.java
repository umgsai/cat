package com.qbao.cat.plugin.constants;

import java.util.Map;

import com.dianping.cat.Cat;

public class MyCatConstants {
    public static final Map<String, String> LEGACY_KEYS = Map.of(
            Cat.PropertyContext.CHILD_ID, "_catChildMessageId",
            Cat.PropertyContext.PARENT_ID, "_catParentMessageId",
            Cat.PropertyContext.ROOT_ID, "_catRootMessageId");

    public static final String TYPE_SQL = "SQL";

    public static final String E_CALL_APP = "CALL_APP";

    public static final String E_CALLEE_APP = "CALLEE_APP";


    public static final String E_CALLEE_ADDR = "CALLEE_ADDR";


    public static final String E_CLIENT_ADDR = "CLIENT_ADDR";

    public static final String TYPE_SQL_DATABASE = "TYPE_SQL_DATABASE";


}
