package github.jiangyang1556.filesystemadapter.model.entity;

import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * @ClassName OnlyOfficeCallback
 * @Description OnlyOffice回调的封装
 * @Author jiangyang1556
 * @Date 2025/10/23 10:26
 * @Version 1.0
 **/
@Data
public class OnlyOfficeCallback {
    private String key;
    private Integer status;
    private List<String> users;
    private List<Action> actions;
    private String url;
    private String changesurl;
    private History history;
    private String lastsave;
    private boolean notmodified;

    @Data
    public static class Action {
        private Integer type;
        private String userid;
    }

    @Data
    public static class History {
        private String serverVersion;
        private List<Map<String, Object>> changes;
    }
}
