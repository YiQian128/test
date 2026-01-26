package com.zkx.fsrsvocab.modules.auth.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.zkx.fsrsvocab.common.api.ErrorCode;
import com.zkx.fsrsvocab.common.exception.BizException;
import com.zkx.fsrsvocab.config.security.jwt.JwtTokenProvider;
import com.zkx.fsrsvocab.config.security.jwt.JwtUserPrincipal;
import com.zkx.fsrsvocab.modules.auth.dto.AuthTokenResp;
import com.zkx.fsrsvocab.modules.auth.dto.LoginReq;
import com.zkx.fsrsvocab.modules.auth.dto.RegisterReq;
import com.zkx.fsrsvocab.modules.auth.dto.ResetPwdReq;
import com.zkx.fsrsvocab.modules.auth.dto.UserProfileResp;
import com.zkx.fsrsvocab.modules.auth.entity.SysUser;
import com.zkx.fsrsvocab.modules.auth.enums.EmailCodePurpose;
import com.zkx.fsrsvocab.modules.auth.mapper.SysUserMapper;
import com.zkx.fsrsvocab.modules.settings.service.UserSettingsService;
import com.zkx.fsrsvocab.modules.auth.service.AuthService;
import com.zkx.fsrsvocab.modules.auth.service.EmailCodeService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
/**
 * AuthServiceImpl：认证与账号相关业务（M1）。
 * <p>
 * 覆盖场景：
 * <ul>
 *   <li>注册：校验并消费邮箱验证码，创建 sys_user（BCrypt 密码），并初始化 user_settings 默认值。</li>
 *   <li>登录：支持邮箱/昵称作为 account，校验密码后签发 JWT access token。</li>
 *   <li>重置密码：校验并消费验证码（RESET_PWD），更新 password_hash。</li>
 *   <li>个人信息：根据 userId 返回基础 profile。</li>
 * </ul>
 * <p>
 * 说明：该类不做安全上下文写入，JWT 写入由 JwtAuthenticationFilter 负责。
 */


@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final SysUserMapper userMapper;
    private final UserSettingsService userSettingsService;
    private final EmailCodeService emailCodeService;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    /**
     * register：执行业务操作（auth）。
     * <p>可能写入数据库；应在事务内保证一致性。
     */


    @Override
    @Transactional
    public AuthTokenResp register(RegisterReq req) {

        emailCodeService.verifyAndConsume(req.getEmail(), EmailCodePurpose.REGISTER, req.getCode());


        Long emailCnt = userMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getEmail, req.getEmail()));
        if (emailCnt != null && emailCnt > 0) {
            throw BizException.of(ErrorCode.USER_EMAIL_EXISTS);
        }


        Long nickCnt = userMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getNickname, req.getNickname()));
        if (nickCnt != null && nickCnt > 0) {
            throw BizException.of(ErrorCode.USER_NICKNAME_EXISTS);
        }


        SysUser user = new SysUser();
        user.setEmail(req.getEmail());
        user.setNickname(req.getNickname());
        user.setPasswordHash(passwordEncoder.encode(req.getPassword()));
        user.setStatus(1);
        user.setEmailVerified(1);
        userMapper.insert(user);


        userSettingsService.getOrCreateEntity(user.getId());


        UserProfileResp profile = new UserProfileResp(user.getId(), user.getEmail(), user.getNickname());
        String token = jwtTokenProvider.generateAccessToken(
                new JwtUserPrincipal(user.getId(), user.getEmail(), user.getNickname())
        );

        return new AuthTokenResp(token, "Bearer", jwtTokenProvider.accessTokenTtlSeconds(), profile);
    }
    /**
     * login：执行业务操作（auth）。
     */


    @Override
    public AuthTokenResp login(LoginReq req) {

        SysUser user = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getNickname, req.getAccount())
                .or()
                .eq(SysUser::getEmail, req.getAccount()));

        if (user == null) {
            throw BizException.of(ErrorCode.USER_NOT_FOUND);
        }

        if (!passwordEncoder.matches(req.getPassword(), user.getPasswordHash())) {
            throw BizException.of(ErrorCode.PASSWORD_WRONG);
        }

        UserProfileResp profile = new UserProfileResp(user.getId(), user.getEmail(), user.getNickname());
        String token = jwtTokenProvider.generateAccessToken(
                new JwtUserPrincipal(user.getId(), user.getEmail(), user.getNickname())
        );

        return new AuthTokenResp(token, "Bearer", jwtTokenProvider.accessTokenTtlSeconds(), profile);
    }
    /**
     * resetPassword：执行业务操作（auth）。
     * <p>可能写入数据库；应在事务内保证一致性。
     */


    @Override
    @Transactional
    public String resetPassword(ResetPwdReq req) {

        emailCodeService.verifyAndConsume(req.getEmail(), EmailCodePurpose.RESET_PWD, req.getCode());

        SysUser user = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getEmail, req.getEmail()));

        if (user == null) {
            throw BizException.of(ErrorCode.USER_NOT_FOUND);
        }

        user.setPasswordHash(passwordEncoder.encode(req.getNewPassword()));
        userMapper.updateById(user);

        return "OK";
    }
    /**
     * me：执行业务操作（auth）。
     */


    @Override
    public UserProfileResp me(Long userId) {
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw BizException.of(ErrorCode.USER_NOT_FOUND);
        }
        return new UserProfileResp(user.getId(), user.getEmail(), user.getNickname());
    }
}
