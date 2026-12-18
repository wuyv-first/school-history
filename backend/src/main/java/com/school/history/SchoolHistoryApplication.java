package com.school.history;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.transaction.annotation.EnableTransactionManagement;

/**
 * 校史 Web 网站后端启动类。
 *
 * <p>工程分层：entity / mapper / service / controller / config / common / security / utils / dto / vo</p>
 * <p>接口前缀三级划分：/api/public/** 免登录、/api/user/** 登录用户、/api/admin/** 管理角色。</p>
 */
@EnableTransactionManagement
@SpringBootApplication
public class SchoolHistoryApplication {

    public static void main(String[] args) {
        SpringApplication.run(SchoolHistoryApplication.class, args);
    }
}
