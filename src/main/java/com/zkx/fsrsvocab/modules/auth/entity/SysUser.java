package com.zkx.fsrsvocab.modules.auth.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;
/**
 * SysUser：数据库表 `sys_user` 的实体映射。
 * <p>
 * 字段结构以 Flyway 迁移脚本为准；关键状态字段（如 status/due_at）应在 Service 层更新。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/auth/entity/SysUser.java`
 */


@Data
@TableName("sys_user")
public class SysUser {

    @TableId(type = IdType.AUTO)


    /** 主键 ID */
    private Long id;


    /** 邮箱地址 */
    private String email;


    /** 业务字段 */
    private String nickname;

    @TableField("password_hash")


    /** 密码哈希（BCrypt） */
    private String passwordHash;


    @TableField("email_verified")


    /** 业务字段 */
    private Integer emailVerified;

    @TableField("nickname_changed_at")


    /** 时间戳字段 */
    private LocalDateTime nicknameChangedAt;


    /** 状态值（见对应枚举） */
    private Integer status;

    @TableField("created_at")


    /** 创建时间 */
    private LocalDateTime createdAt;

    @TableField("updated_at")


    /** 更新时间 */
    private LocalDateTime updatedAt;
}
