package github.jiangyang1556.filesystemadapter.task;

import github.jiangyang1556.filesystemadapter.common.constant.CommonConstants;
import github.jiangyang1556.filesystemadapter.service.OnlyOfficeService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.List;


@Component
@Slf4j
public class OnlyOfficeNodeHealthChecker {
    @Autowired
    private List<String> onlyofficeNodes;
    @Autowired
    private OnlyOfficeService onlyOfficeService;
    @Autowired
    private RestTemplate restTemplate;

    @Scheduled(fixedDelay = 30000)
    public void checkAllNodes() {
        log.info("Checking OnlyOffice nodes health...");
        onlyofficeNodes.parallelStream().forEach(node -> {
            boolean isHealth = isNodeHealthy(node);
            if (isHealth) {
                onlyOfficeService.addOnlyOfficeNode(node);
            } else {
                onlyOfficeService.removeOnlyOfficeNode(node);
            }
        });
    }

    protected boolean isNodeHealthy(String node) {
        String url = node + CommonConstants.RedisKey.HEALTH_URL_SUFFIX;
        try {
            ResponseEntity<String> response = restTemplate.exchange(
                    url, HttpMethod.GET,
                    new HttpEntity<>(new HttpHeaders()),
                    String.class);
            return response.getStatusCode().is2xxSuccessful() &&
                    "true".equalsIgnoreCase(response.getBody());
        } catch (Exception e) {
            log.warn("Node {} health check failed: {}", url, e.getMessage());
            return false;
        }
    }

}

