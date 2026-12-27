package com.campus.stock.service;

import com.campus.stock.mapper.FetchTaskMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * 启动清理：上次进程被杀 / 重新部署时，fetch_task 里可能留下 RUNNING 的僵尸记录。
 * 启动时统一置为 FAILED，避免后台页面一直显示“抓取中”、按钮永久禁用。
 */
@Component
public class StartupCleanup implements InitializingBean {

    private static final Logger log = LoggerFactory.getLogger(StartupCleanup.class);

    @Autowired
    private FetchTaskMapper fetchTaskMapper;

    @Override
    public void afterPropertiesSet() {
        try {
            int n = fetchTaskMapper.failStuck("服务重启，任务中断");
            if (n > 0) {
                log.warn("启动清理：{} 条 RUNNING 任务已置为 FAILED", n);
            }
        } catch (Exception e) {
            log.error("启动清理失败", e);
        }
    }
}
