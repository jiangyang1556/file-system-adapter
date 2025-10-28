package github.jiangyang1556.filesystemadapter;

import github.jiangyang1556.filesystemadapter.model.entity.File;
import github.jiangyang1556.filesystemadapter.mapper.FileMapper;
import github.jiangyang1556.filesystemadapter.model.entity.FileAcl;
import github.jiangyang1556.filesystemadapter.service.FileAclService;
import github.jiangyang1556.filesystemadapter.service.OnlyOfficeService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cglib.core.Local;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.time.LocalDateTime;

@SpringBootTest
class FileSystemAdapterApplicationTests {

    @Autowired
    private OnlyOfficeService onlyOfficeService;
    @Autowired
    private FileMapper fileMapper;
    @Test
    void contextLoads() {
        File file = fileMapper.selectById(2);
        System.out.println(onlyOfficeService.getFileUrl(file));
        System.out.println(onlyOfficeService.getCallbackUrl(file));
    }

    @Test
    void test() {
        String editorConfig = onlyOfficeService.createEditorConfig(2L);
        System.out.println(editorConfig);
    }

    @Test
    void testGetMetaInfo() throws IOException {
        String downloadUrl = "http://192.168.116.94:8890/cache/files/001fd89ee0824fc5a21716de909f28f7_8781/output.docx/output.docx?md5=1vaJYtxWIHp4NpMZbBIuJw&expires=1761397726&filename=output.docx";
        URL url = new URL(downloadUrl);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("HEAD"); // 只请求头，不下载内容
        conn.connect();
        String contentLength = String.valueOf(conn.getContentLengthLong()); // 文件大小
        String contentType = conn.getContentType();
        System.out.println(contentLength);
        System.out.println(contentType);
    }
    @Autowired
    FileAclService fileAclService;

    @Test
    void testShare() {
//        FileAcl fileAcl = new FileAcl();
//        fileAcl.setFileId(1L);
//        fileAcl.setCreateTime(LocalDateTime.now());
//        fileAcl.setExpireTime(LocalDateTime.now().plusDays(1L));
//        fileAcl.setUserId(2L);
//        fileAcl.setPermissionType("EDIT");
//        fileAclService.addPermission(fileAcl);

        System.out.println(fileAclService.findFilesSharedWithUser(2L));
    }
}
