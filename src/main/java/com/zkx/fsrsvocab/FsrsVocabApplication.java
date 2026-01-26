package com.zkx.fsrsvocab;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
/**
 * FsrsVocabApplication：Spring Boot 应用入口。
 * <p>
 * 启动要点：
 * <ul>
 *   <li>@SpringBootApplication 开启自动配置与组件扫描。</li>
 *   <li>@MapperScan 扫描 com.zkx.fsrsvocab.modules 下的 MyBatis Mapper 接口。</li>
 * </ul>
 */


@SpringBootApplication
@MapperScan("com.zkx.fsrsvocab.modules")
public class FsrsVocabApplication {


    public static void main(String[] args) {
        SpringApplication.run(FsrsVocabApplication.class, args);
    }
}
