package com.school.history.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MyBatis-Plus 配置。
 *
 * <p>职责：</p>
 * <ol>
 *   <li>扫描 Mapper 接口（{@code com.school.history.mapper}）；</li>
 *   <li>注册分页插件，配合统一入参 pageNum / pageSize 使用；</li>
 *   <li>逻辑删除与字段自动填充分别由 application.yml 的 global-config 与
 *       {@link MyMetaObjectHandler} 完成。</li>
 * </ol>
 */
@Configuration
@MapperScan("com.school.history.mapper")
public class MybatisPlusConfig {

    /**
     * 分页插件。单页最大条数限制为 100，防止前端传入超大 pageSize 拖垮数据库。
     */
    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        PaginationInnerInterceptor paginationInterceptor = new PaginationInnerInterceptor(DbType.MYSQL);
        paginationInterceptor.setMaxLimit(100L);
        paginationInterceptor.setOverflow(false);
        interceptor.addInnerInterceptor(paginationInterceptor);
        return interceptor;
    }
}
