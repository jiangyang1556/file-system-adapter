package github.jiangyang1556.filesystemadapter.common.constant;

/**
 * 通用常量类
 */
public class CommonConstants {
    
    /**
     * HTTP状态码
     */
    public static class StatusCode {
        public static final int SUCCESS = 200;
        public static final int BAD_REQUEST = 400;
        public static final int UNAUTHORIZED = 401;
        public static final int FORBIDDEN = 403;
        public static final int NOT_FOUND = 404;
        public static final int SERVER_ERROR = 500;
    }
    
    /**
     * 时间相关常量（毫秒）
     */
    public static class Time {
        public static final long ONE_MINUTE = 60 * 1000;
        public static final long THREE_MINUTES = 3 * ONE_MINUTE;
        public static final long FIVE_MINUTES = 5 * ONE_MINUTE;
        public static final long ONE_HOUR = 60 * ONE_MINUTE;
        public static final long ONE_DAY = 24 * ONE_HOUR;
        public static final long ONE_WEEK = 7 * ONE_DAY;
    }

    public static class RedisKey{
        // 文件存储相关
        public static final String MD5_PREFIX_KEY = "file:md5:";
        public static final String DOWNLOAD_PREFIX_KEY = "file:download:";

        // onlyoffice相关
        // 文件与onlyoffice节点的映射前缀
        public static final String FILE_NODE_KEY_PREFIX = "onlyoffice:file:node:";
        // 文件与文档key的映射前缀
        public static final String FILE_KEY_PREFIX = "onlyoffice:file:key:";
        // onlyoffice活节点key
        public static final String HEALTHY_NODES_KEY = "onlyoffice:nodes:health";
        // 探测onlyoffice节点的路径
        public static final String HEALTH_URL_SUFFIX = "/healthcheck";
        // 处于编辑状态的文档key
        public static final String EDITOR_KEY_PREFIX = "onlyoffice:editing:";
        // onlyoffice js文件获取路径
        public static final String EDITOR_URL_SUFFIX = "/web-apps/apps/api/documents/api.js";
    }
} 