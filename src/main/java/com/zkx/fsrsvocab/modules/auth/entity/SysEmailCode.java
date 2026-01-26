package com.zkx.fsrsvocab.modules.auth.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;
/**
 * SysEmailCode：数据库表 `sys_email_code` 的实体映射。
 * <p>
 * 字段结构以 Flyway 迁移脚本为准；关键状态字段（如 status/due_at）应在 Service 层更新。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/auth/entity/SysEmailCode.java`
 */


@Data
@TableName("sys_email_code")
public class SysEmailCode {

    @TableId(type = IdType.AUTO)


    /** 主键 ID */
    private Long id;


    /** 邮箱地址 */
    private String email;


    /** 业务字段 */
    private String purpose;

    @TableField("code_hash")


    /** 业务字段 */
    private String codeHash;


    /** 业务字段 */
    private String salt;

    @TableField("expires_at")


    /** 时间戳字段 */
    private LocalDateTime expiresAt;

    @TableField("used_at")


    /** 时间戳字段 */
    private LocalDateTime usedAt;

    @TableField("request_ip")


    /** 业务字段 */
    private String requestIp;

    @TableField("request_ua")


    /** 业务字段 */
    private String requestUa;

    @TableField("created_at")


    /** 创建时间 */
    private LocalDateTime createdAt;
}
