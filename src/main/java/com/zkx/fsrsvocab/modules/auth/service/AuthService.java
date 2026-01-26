package com.zkx.fsrsvocab.modules.auth.service;

import com.zkx.fsrsvocab.modules.auth.dto.AuthTokenResp;
import com.zkx.fsrsvocab.modules.auth.dto.LoginReq;
import com.zkx.fsrsvocab.modules.auth.dto.RegisterReq;
import com.zkx.fsrsvocab.modules.auth.dto.ResetPwdReq;
import com.zkx.fsrsvocab.modules.auth.dto.UserProfileResp;
/**
 * AuthService：应用基础组件。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/auth/service/AuthService.java`
 */


public interface AuthService {

    AuthTokenResp register(RegisterReq req);

    AuthTokenResp login(LoginReq req);

    String resetPassword(ResetPwdReq req);

    UserProfileResp me(Long userId);
}
