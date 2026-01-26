package com.zkx.fsrsvocab.modules.settings.service;

import com.zkx.fsrsvocab.modules.settings.dto.UpdateUserSettingsReq;
import com.zkx.fsrsvocab.modules.auth.entity.UserSettings;
import com.zkx.fsrsvocab.modules.settings.dto.UserSettingsResp;
/**
 * UserSettingsService：应用基础组件。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/settings/service/UserSettingsService.java`
 */


public interface UserSettingsService {

    UserSettingsResp get(Long userId);

    UserSettingsResp update(Long userId, UpdateUserSettingsReq req);


    UserSettings getOrCreateEntity(Long userId);

}
