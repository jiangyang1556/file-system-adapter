package github.jiangyang1556.filesystemadapter.controller;

import github.jiangyang1556.filesystemadapter.model.entity.OnlyOfficeCallback;
import github.jiangyang1556.filesystemadapter.service.OnlyOfficeService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

@Slf4j
@Controller
@RequestMapping("/viewer")
@Valid
public class ViewController {
    @Autowired
    private OnlyOfficeService onlyOfficeService;

    @Value("${kkfileview.online-preview.url}")
    private String kkfileviewUrl;

    /**
     * 打开编辑器页面
     */
    @GetMapping("/editor")
    public String editor(@RequestParam("fileId") Long fileId, Model model) {
        try {
            log.info("文件:{} 准备打开编辑界面", fileId);
            // 获取 onlyoffice node 的 editorURL
            String editorURL = onlyOfficeService.getEditorUrlForFile(fileId);
            log.info("editorUrl: {}", editorURL);
            // 创建编辑器 config
            String config = onlyOfficeService.createEditorConfig(fileId);
            log.info("config: {}", config);
            model.addAttribute("configJson", config);
            model.addAttribute("docserviceApiUrl", editorURL);

            return "editor";
        } catch (Exception ex) {
            return "error";
        }
    }

    /**
     * 文档状态跟踪回调
     */
    @PostMapping("/track")
    @ResponseBody
    public String track(@RequestParam Long fileId, @RequestBody OnlyOfficeCallback callback) {

        return onlyOfficeService.handleCallBackInfo(fileId, callback);
    }

    @GetMapping("/preview")
    public void preview(@RequestParam String fileUrl, HttpServletResponse response) throws IOException {
        log.info("准备预览");
        String encodeUrl = Base64.getEncoder().encodeToString(fileUrl.getBytes(StandardCharsets.UTF_8));
        String previewUrl = kkfileviewUrl + encodeUrl;
        response.sendRedirect(previewUrl);
    }
}
