package github.jiangyang1556.filesystemadapter;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.transaction.annotation.EnableTransactionManagement;

@SpringBootApplication
@EnableTransactionManagement
@EnableScheduling
@MapperScan("github.jiangyang1556.filesystemadapter.mapper")
public class FileSystemAdapterApplication {

    public static void main(String[] args) {
        SpringApplication.run(FileSystemAdapterApplication.class, args);
    }

}
