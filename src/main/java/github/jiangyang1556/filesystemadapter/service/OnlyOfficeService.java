package github.jiangyang1556.filesystemadapter.service;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import github.jiangyang1556.filesystemadapter.common.constant.CommonConstants;
import github.jiangyang1556.filesystemadapter.common.enums.CallBackStatus;
import github.jiangyang1556.filesystemadapter.model.entity.File;
import github.jiangyang1556.filesystemadapter.model.entity.OnlyOfficeCallback;
import github.jiangyang1556.filesystemadapter.model.entity.User;
import github.jiangyang1556.filesystemadapter.util.MinioUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
public class OnlyOfficeService {
    @Autowired
    private MinioUtil minioUtil;
    @Autowired
    private FileService fileService;

    @Autowired
    private StringRedisTemplate redisTemplate;

    /**
     * 创建回调URL
     */
    @Value("${onlyoffice.callback.url}")
    private String callBackURL;

    public String getCallbackUrl(File file) {
        Long fileId = file.getId();
        return callBackURL + fileId;
    }


    public String getFileUrl(File file) {
        String objectName = file.getObject();
        return minioUtil.getPresignedObject(objectName);
    }

    /** 获取文件对应的OnlyOffice节点若无则随机分配并记录 */
    public String getEditorUrlForFile(Long fileId) {

        String file2Node = CommonConstants.RedisKey.FILE_NODE_KEY_PREFIX + fileId;
        String node = redisTemplate.opsForValue().get(file2Node);

        if (node != null && !node.isBlank()) {
            if(node.endsWith("/")) {
                node = node.substring(0, node.length() - 1);
            }
            return node + CommonConstants.RedisKey.EDITOR_URL_SUFFIX;
        }

        // 获取可用节点列表
        Set<String> healthyNodes = redisTemplate.opsForSet().members(CommonConstants.RedisKey.HEALTHY_NODES_KEY);
        if(healthyNodes == null || healthyNodes.isEmpty()) {
            throw new RuntimeException("无可用的onlyoffice节点,请联系管理员");
        }
        List<String> available = new ArrayList<>(healthyNodes);

        // 随机选择一个节点
        String selected = available.get(new Random().nextInt(available.size()));

        if(selected.endsWith("/")) {
            selected = selected.substring(0, selected.length() - 1);
        }

        log.info("文件: {}分配到了[{}]节点", fileId, selected);

        // 使用SETNX避免并发下重复分配
        Boolean success = redisTemplate.opsForValue()
                .setIfAbsent(file2Node, selected, 1, TimeUnit.DAYS);

        if (Boolean.TRUE.equals(success)) {
            return selected + CommonConstants.RedisKey.EDITOR_URL_SUFFIX;
        } else {
            // 并发下已被其他线程分配，直接返回Redis中记录的
            return redisTemplate.opsForValue().get(file2Node) + CommonConstants.RedisKey.EDITOR_URL_SUFFIX;
        }
    }
    /**
     * 处理 onlyoffice 回调
     * @param fileId
     * @param callback
     * @return
     */
    public String handleCallBackInfo(Long fileId, OnlyOfficeCallback callback) {
        if(callback == null) {
            throw new RuntimeException("onlyoffice回调返回为null");
        }
        
        log.info("文件: {}的状态发生变化", fileId);
        String key = callback.getKey();
        String editorRedisKey = CommonConstants.RedisKey.EDITOR_KEY_PREFIX + key;
        Integer status = callback.getStatus();

        // 处理 actions（进入或退出）
        if (callback.getActions() != null) {
            for (OnlyOfficeCallback.Action action : callback.getActions()) {
                String userId = action.getUserid();
                if (action.getType() == 1) {
                    // 用户进入编辑 支持重入
                    redisTemplate.opsForHash().increment(editorRedisKey, userId, 1);
                } else if (action.getType() == 0) {
                    // 用户退出编辑
                    Long count = redisTemplate.opsForHash().increment(editorRedisKey, userId, -1);
                    if(count <= 0) {
                        redisTemplate.opsForHash().delete(editorRedisKey, userId);
                    }
                }
            }
        }

        // 检查当前文档是否仍有用户
        Long activeUsers = redisTemplate.opsForHash().size(editorRedisKey);
        log.info("文件: {}, 文件Key: {}, 当前活跃用户数: {}, status={}", fileId, key, activeUsers, status);

        // 所有用户退出 + 状态为2或6时执行保存逻辑
        if (activeUsers == 0 && (CallBackStatus.MUST_SAVE.getCode().equals(status) || CallBackStatus.FORCE_SAVE.getCode().equals(status))) {
            log.info("文件: {}, 文件Key: {}, 所有用户退出且文件可保存，下载链接为:[{}]", fileId, key, callback.getUrl());
            // 保存文件先保存后删除key
            fileService.saveEditedFile(callback.getUrl(), fileId);

            redisTemplate.delete(editorRedisKey); // 清理 key hash

            redisTemplate.delete(CommonConstants.RedisKey.FILE_KEY_PREFIX + fileId); // 清理 file 到 key 的映射
        }
        return "{\"error\": 0}";
    }

    /**
     * 生成文档密钥
     */

    private String generateDocumentKey(File file) {
        Long fileId = file.getId();
        String redisKey = CommonConstants.RedisKey.FILE_KEY_PREFIX + fileId;

        // 1. 先尝试获取已有 key
        String fileKey = redisTemplate.opsForValue().get(redisKey);
        if (fileKey != null) {
            return fileKey;
        }

        // 2. 生成新 key
        String newKey = UUID.randomUUID().toString().replace("-", "");

        // 3. 尝试原子写入
        Boolean success = redisTemplate.opsForValue()
                .setIfAbsent(redisKey, newKey, 1, TimeUnit.DAYS);

        // 4. 如果当前线程写入成功
        if (Boolean.TRUE.equals(success)) {
            return newKey;
        } else {
            return redisTemplate.opsForValue().get(redisKey);
        }
    }

    public void removeOnlyOfficeNode(String node) {
        redisTemplate.opsForSet().remove(CommonConstants.RedisKey.HEALTHY_NODES_KEY, node);
    }

    public void addOnlyOfficeNode(String node) {
        redisTemplate.opsForSet().add(CommonConstants.RedisKey.HEALTHY_NODES_KEY, node);
    }

    /**
     * 创建编辑器配置
     */
    public String createEditorConfig(Long fileId) {
        // 从上下文中获取用户信息
        User user = (User) SecurityContextHolder.getContext().getAuthentication().getPrincipal();

        // 获取文件名
        File file = fileService.getById(fileId);
        String fileName = file.getOriginFileName();
        HashMap<String, Object> config = new HashMap<>();
        
        // 文档配置
        HashMap<String, Object> document = new HashMap<>();
        document.put("title", fileName);
        document.put("url", getFileUrl(file));
        document.put("key", generateDocumentKey(file));
        document.put("fileType", getFileExtension(file));
        document.put("permissions", createPermissions());
        
        // 添加文档信息
        document.put("info", createDocumentInfo(file));
        
        // 编辑器配置
        HashMap<String, Object> editorConfig = new HashMap<>();
        editorConfig.put("mode", "edit");
        editorConfig.put("lang", "zh-CN");
        editorConfig.put("user", createOnlyOfficeUser(user));
        editorConfig.put("callbackUrl", getCallbackUrl(file));
        editorConfig.put("customization", createCustomization());
        editorConfig.put("coEditing", createCoEditing());
        
        // 设置编辑器类型
        editorConfig.put("editorType", "desktop");
        
        config.put("document", document);
        config.put("editorConfig", editorConfig);

        Gson gson = new GsonBuilder()
                .disableHtmlEscaping()
                .create();
        return gson.toJson(config);
    }

    
    /**
     * 获取文件扩展名
     */
    private String getFileExtension(File file) {
        String fileName = file.getOriginFileName();
        if (fileName.toLowerCase().endsWith(".docx")) {
            return "docx";
        } else if (fileName.toLowerCase().endsWith(".doc")) {
            return "doc";
        } else if (fileName.toLowerCase().endsWith(".xlsx")) {
            return "xlsx";
        }else if (fileName.toLowerCase().endsWith(".xls")) {
            return "xls";
        } else if (fileName.toLowerCase().endsWith(".pptx")) {
            return "pptx";
        }
        return "docx"; // 默认为docx
    }
    
    /**
     * 创建权限配置
     */
    private HashMap<String, Object> createPermissions() {
        HashMap<String, Object> permissions = new HashMap<>();
        permissions.put("edit", true);
        permissions.put("comment", true);
        permissions.put("download", true);
        permissions.put("print", true);
        permissions.put("review", true);
        return permissions;
    }
    
    /**
     * 创建OnlyOffice用户对象
     */
    private HashMap<String, Object> createOnlyOfficeUser(User user) {
        HashMap<String, Object> onlyOfficeUser = new HashMap<>();
        onlyOfficeUser.put("id", user.getId());
        onlyOfficeUser.put("name", user.getUsername());
        return onlyOfficeUser;
    }
    
    /**
     * 创建协作编辑配置
     */
    private HashMap<String, Object> createCoEditing() {
        HashMap<String, Object> coEditing = new HashMap<>();
        coEditing.put("mode", "fast");
        coEditing.put("change", true);
        return coEditing;
    }
    
    /**
     * 创建自定义配置
     */
    private HashMap<String, Object> createCustomization() {
        HashMap<String, Object> customization = new HashMap<>();
        customization.put("autosave", true);
        customization.put("comments", true);
        customization.put("help", true);
        
        HashMap<String, Object> goback = new HashMap<>();
        goback.put("url", "/");
        customization.put("goback", goback);
        
        HashMap<String, Object> close = new HashMap<>();
        customization.put("close", close);
        
        return customization;
    }
    
    /**
     * 创建文档信息
     */
    private HashMap<String, Object> createDocumentInfo(File file) {
        HashMap<String, Object> info = new HashMap<>();
        info.put("owner", "系统");
        info.put("favorite", false);

        try {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("EEE MMM dd yyyy", Locale.US);
            info.put("uploaded", file.getUpdateTime().format(formatter));
        } catch (Exception e) {
            info.put("uploaded", "未知");
        }

        return info;
    }

}
