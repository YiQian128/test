package com.zkx.fsrsvocab.modules.study.service.impl;

import com.zkx.fsrsvocab.common.api.ErrorCode;
import com.zkx.fsrsvocab.common.exception.BizException;
import com.zkx.fsrsvocab.modules.study.dto.HeatmapPointResp;
import com.zkx.fsrsvocab.modules.study.dto.TodayStatsResp;
import com.zkx.fsrsvocab.modules.study.mapper.UserDailyStatsMapper;
import com.zkx.fsrsvocab.modules.settings.service.UserSettingsService;
import com.zkx.fsrsvocab.modules.auth.entity.UserSettings;
import com.zkx.fsrsvocab.modules.study.service.StatsService;
import com.zkx.fsrsvocab.modules.study.util.StudyTime;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
/**
 * StatsServiceImpl：study 模块的业务服务。
 * <p>
 * 负责封装业务规则、事务一致性、与 Mapper 交互，以及跨模块约束（如学习批次锁）。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/study/service/impl/StatsServiceImpl.java`
 */


@Service
@RequiredArgsConstructor
public class StatsServiceImpl implements StatsService {

    private final UserDailyStatsMapper userDailyStatsMapper;
    private final UserSettingsService userSettingsService;
    /**
     * getTodayStats：执行业务操作（study）。
     */


    @Override
    public TodayStatsResp getTodayStats(Long userId) {
        UserSettings settings = userSettingsService.getOrCreateEntity(userId);
        Instant nowI = StudyTime.nowInstantUtc();
        ZoneId userZone = StudyTime.parseUserZoneOrDefault(settings.getTimezoneId());
        int dayStartHour = StudyTime.normalizeDayStartHour(settings.getDayStartHour());
        LocalDate today = StudyTime.businessDate(nowI, userZone, dayStartHour);
        TodayStatsResp resp = userDailyStatsMapper.selectTodayStats(userId, today);
        if (resp == null) {
            resp = new TodayStatsResp();
            resp.setStatDate(today);
            resp.setNewDone(0);
            resp.setReviewDone(0);
            resp.setAgainCount(0);
            resp.setHardCount(0);
            resp.setGoodCount(0);
            resp.setEasyCount(0);
        }

        return resp;
    }
    /**
     * getHeatmap：执行业务操作（study）。
     */


    @Override
    public List<HeatmapPointResp> getHeatmap(Long userId, int days) {
        if (days <= 0 || days > 366) {

            throw BizException.of(ErrorCode.PARAM_ERROR, "days must be between 1 and 366");
        }

        UserSettings settings = userSettingsService.getOrCreateEntity(userId);
        Instant nowI = StudyTime.nowInstantUtc();
        ZoneId userZone = StudyTime.parseUserZoneOrDefault(settings.getTimezoneId());
        int dayStartHour = StudyTime.normalizeDayStartHour(settings.getDayStartHour());
        LocalDate endDate = StudyTime.businessDate(nowI, userZone, dayStartHour);
        LocalDate startDate = endDate.minusDays(days - 1L);

        List<HeatmapPointResp> rows = userDailyStatsMapper.selectHeatmapRange(userId, startDate, endDate);
        Map<LocalDate, HeatmapPointResp> map = new HashMap<>();
        if (rows != null) {
            for (HeatmapPointResp r : rows) {
                if (r == null || r.getStatDate() == null) {
                    continue;
                }

                int newDone = r.getNewDone();
                int reviewDone = r.getReviewDone();
                r.setTotalDone(newDone + reviewDone);
                map.put(r.getStatDate(), r);
            }
        }

        List<HeatmapPointResp> result = new ArrayList<>(days);
        LocalDate d = startDate;
        while (!d.isAfter(endDate)) {
            HeatmapPointResp p = map.get(d);
            if (p == null) {
                p = new HeatmapPointResp();
                p.setStatDate(d);
                p.setNewDone(0);
                p.setReviewDone(0);
                p.setTotalDone(0);
            }
            result.add(p);
            d = d.plusDays(1);
        }
        return result;
    }
}
