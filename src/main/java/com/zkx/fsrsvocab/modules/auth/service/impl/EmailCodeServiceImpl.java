package com.zkx.fsrsvocab.modules.auth.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.zkx.fsrsvocab.common.api.ErrorCode;
import com.zkx.fsrsvocab.common.exception.BizException;
import com.zkx.fsrsvocab.modules.auth.entity.SysEmailCode;
import com.zkx.fsrsvocab.modules.auth.enums.EmailCodePurpose;
import com.zkx.fsrsvocab.modules.auth.mapper.SysEmailCodeMapper;
import com.zkx.fsrsvocab.modules.auth.service.EmailCodeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
/**
 * EmailCodeServiceImpl：邮箱验证码服务（M1）。
 * <p>
 * 设计要点：
 * <ul>
 *   <li>验证码与用途（EmailCodePurpose）绑定，避免“注册码用于重置密码”等串用风险。</li>
 *   <li>verifyAndConsume：验证成功后立即消费（失效），保证一次性使用。</li>
 *   <li>与数据库表 sys_email_code 对应；清理/过期策略由查询条件控制。</li>
 * </ul>
 */


@Slf4j
@Service
@RequiredArgsConstructor
public class EmailCodeServiceImpl implements EmailCodeService {

    private final SysEmailCodeMapper emailCodeMapper;

    private static final SecureRandom RANDOM = new SecureRandom();


    private static final int EXPIRE_MINUTES = 10;


    private static final int MIN_INTERVAL_SECONDS = 60;
    /**
     * sendCode：执行业务操作（auth）。
     */


    @Override
    public void sendCode(String email, EmailCodePurpose purpose, String requestIp, String requestUa) {

        LocalDateTime nowUtc = LocalDateTime.ofInstant(Instant.now(), ZoneOffset.UTC);

        SysEmailCode last = emailCodeMapper.selectOne(new LambdaQueryWrapper<SysEmailCode>()
                .eq(SysEmailCode::getEmail, email)
                .eq(SysEmailCode::getPurpose, purpose.name())
                .orderByDesc(SysEmailCode::getCreatedAt)
                .last("LIMIT 1"));

        if (last != null && last.getCreatedAt() != null) {
            LocalDateTime cutoff = nowUtc.minusSeconds(MIN_INTERVAL_SECONDS);
            if (last.getCreatedAt().isAfter(cutoff)) {
                throw BizException.of(ErrorCode.EMAIL_CODE_RATE_LIMIT);
            }
        }

        String code = String.format("%06d", RANDOM.nextInt(1_000_000));
        String salt = randomSalt(16);
        String hash = sha256Hex(code + ":" + salt);

        SysEmailCode record = new SysEmailCode();
        record.setEmail(email);
        record.setPurpose(purpose.name());
        record.setCodeHash(hash);
        record.setSalt(salt);
        record.setExpiresAt(nowUtc.plusMinutes(EXPIRE_MINUTES));
        record.setUsedAt(null);
        record.setRequestIp(requestIp);
        record.setRequestUa(requestUa);
        record.setCreatedAt(nowUtc);

        emailCodeMapper.insert(record);


        log.info("[DEV] EmailCode purpose={}, email={}, code={} (valid {}m)", purpose, email, code, EXPIRE_MINUTES);
    }
    /**
     * verifyAndConsume：执行业务操作（auth）。
     */


    @Override
    public void verifyAndConsume(String email, EmailCodePurpose purpose, String code) {
        LocalDateTime nowUtc = LocalDateTime.ofInstant(Instant.now(), ZoneOffset.UTC);

        SysEmailCode record = emailCodeMapper.selectOne(new LambdaQueryWrapper<SysEmailCode>()
                .eq(SysEmailCode::getEmail, email)
                .eq(SysEmailCode::getPurpose, purpose.name())
                .isNull(SysEmailCode::getUsedAt)
                .orderByDesc(SysEmailCode::getCreatedAt)
                .last("LIMIT 1"));

        if (record == null) {
            throw BizException.of(ErrorCode.EMAIL_CODE_INVALID);
        }
        if (record.getExpiresAt() == null || record.getExpiresAt().isBefore(nowUtc)) {
            throw BizException.of(ErrorCode.EMAIL_CODE_INVALID);
        }

        String expected = record.getCodeHash();
        String actual = sha256Hex(code + ":" + record.getSalt());
        if (!actual.equalsIgnoreCase(expected)) {
            throw BizException.of(ErrorCode.EMAIL_CODE_INVALID);
        }


        record.setUsedAt(nowUtc);
        emailCodeMapper.updateById(record);
    }

    private static String randomSalt(int len) {
        String chars = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < len; i++) {
            sb.append(chars.charAt(RANDOM.nextInt(chars.length())));
        }
        return sb.toString();
    }

    private static String sha256Hex(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
