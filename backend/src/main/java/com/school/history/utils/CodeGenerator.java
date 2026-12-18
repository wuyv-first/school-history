package com.school.history.utils;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.generator.FastAutoGenerator;
import com.baomidou.mybatisplus.generator.config.OutputFile;
import com.baomidou.mybatisplus.generator.engine.FreemarkerTemplateEngine;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * MyBatis-Plus 代码生成器。
 *
 * <p>一键生成 entity / mapper / service / serviceImpl / controller 五层代码，
 * 生成结果严格落在约定的分层目录下（com.school.history.*）。</p>
 *
 * <p><b>运行方式（IDEA 直接运行 main，或命令行）：</b></p>
 * <pre>
 *   # 生成全部表
 *   java -cp ... com.school.history.utils.CodeGenerator
 *
 *   # 只生成指定表（参数1为输出目录，其余为表名；输出目录可省略）
 *   java -cp ... com.school.history.utils.CodeGenerator src/main/java article photo
 * </pre>
 *
 * <p><b>数据库连接信息全部取自环境变量</b>（与 application.yml 同名，禁止硬编码密码）：
 * DB_HOST / DB_PORT / DB_NAME / DB_USERNAME / DB_PASSWORD。</p>
 *
 * <p><b>生成规则：</b>开启 Lombok、字段注解、逻辑删除字段 is_deleted、主键自增、
 * REST 风格 Controller、BaseResultMap 与 BaseColumnList 的 XML。</p>
 *
 * <p>注意：生成后请勿直接用于上线，务必按业务补充：参数校验注解、权限注解
 * （{@code @PreAuthorize}）、Service 层业务注释与统一返回体包装。</p>
 */
public class CodeGenerator {

    /** 根包名，与工程分层保持一致 */
    private static final String PACKAGE_PARENT = "com.school.history";

    /** 默认输出目录：Maven 标准 Java 源码目录 */
    private static final String DEFAULT_OUTPUT_DIR = "src/main/java";

    /** 逻辑删除字段名，与数据库脚本一致 */
    private static final String LOGIC_DELETE_COLUMN = "is_deleted";

    /** 作者署名，写入生成文件头部注释 */
    private static final String AUTHOR = "school-history";

    public static void main(String[] args) {
        // 参数解析：args[0] 可省略，省略时使用默认输出目录
        String outputDir = DEFAULT_OUTPUT_DIR;
        List<String> tables = Collections.emptyList();
        if (args != null && args.length > 0 && !args[0].isBlank()) {
            outputDir = args[0];
            tables = new ArrayList<>(Arrays.asList(args).subList(1, args.length));
        }

        String url = env("DB_URL", "jdbc:mysql://" + env("DB_HOST", "localhost") + ":"
                + env("DB_PORT", "3306") + "/" + env("DB_NAME", "school_history")
                + "?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai"
                + "&useSSL=false&allowPublicKeyRetrieval=true");
        String username = env("DB_USERNAME", "root");
        String password = env("DB_PASSWORD", "");

        // Mapper XML 输出目录（resources 下）
        Map<OutputFile, String> pathInfo = new HashMap<>(4);
        pathInfo.put(OutputFile.xml, "src/main/resources/mapper");

        final List<String> targetTables = tables;
        final String targetOutputDir = outputDir;
        FastAutoGenerator.create(url, username, password)
                .globalConfig(builder -> builder
                        .author(AUTHOR)
                        .outputDir(targetOutputDir)
                        .commentDate("yyyy-MM-dd")
                        // 生成完成后不自动打开输出目录
                        .disableOpenDir())
                .packageConfig(builder -> builder
                        .parent(PACKAGE_PARENT)
                        .entity("entity")
                        .mapper("mapper")
                        .service("service")
                        .serviceImpl("service.impl")
                        .controller("controller")
                        .xml("mapper")
                        .pathInfo(pathInfo))
                .strategyConfig(builder -> {
                    // 表名过滤：不传表名时生成库中全部业务表
                    if (!targetTables.isEmpty()) {
                        builder.addInclude(targetTables);
                    }
                    builder
                            // 实体：Lombok + 字段注解 + 自增主键 + 逻辑删除字段
                            .entityBuilder()
                            .enableLombok()
                            .enableTableFieldAnnotation()
                            .idType(IdType.AUTO)
                            .logicDeleteColumnName(LOGIC_DELETE_COLUMN)
                            // Mapper：生成基础 ResultMap 与列片段
                            .mapperBuilder()
                            .enableBaseResultMap()
                            .enableBaseColumnList()
                            // Service：接口名 XxxService，实现类名 XxxServiceImpl
                            .serviceBuilder()
                            .formatServiceFileName("%sService")
                            .formatServiceImplFileName("%sServiceImpl")
                            // Controller：REST 风格
                            .controllerBuilder()
                            .enableRestStyle();
                })
                .templateEngine(new FreemarkerTemplateEngine())
                .execute();

        System.out.println("======================================================");
        System.out.println("代码生成完成，输出目录：" + outputDir);
        System.out.println("生成表：" + (targetTables.isEmpty() ? "全部表" : targetTables));
        System.out.println("======================================================");
    }

    /**
     * 读取配置：优先 JVM 参数（-Dkey=value），其次环境变量，最后取默认值。
     */
    private static String env(String key, String defaultValue) {
        String value = System.getProperty(key);
        if (value == null || value.isBlank()) {
            value = System.getenv(key);
        }
        return (value == null || value.isBlank()) ? defaultValue : value;
    }
}
