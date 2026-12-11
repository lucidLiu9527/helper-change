package com.lhs.helperchange.service;

import com.lhs.helperchange.entity.SiteSetting;
import com.lhs.helperchange.mapper.SiteSettingMapper;
import com.mybatisflex.core.query.QueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class SiteSettingService {

    private final SiteSettingMapper siteSettingMapper;

    private static final LinkedHashMap<String, String[]> DEFAULTS = new LinkedHashMap<>() {{
        put("site_title", new String[]{"帮助文档中心", "站点标题"});
        put("site_description", new String[]{"To helpe how to use our software", "站点描述"});
        put("site_icon_svg", new String[]{"/helper/logo.svg", "SVG图标路径"});
        put("site_icon_png", new String[]{"/helper/logo.svg", "站点图标路径"});
        put("site_nav", new String[]{"[{\"text\":\"首页\",\"link\":\"/\"},{\"text\":\"文档\",\"link\":\"/guide/quick-start/introduction\"}]", "导航菜单"});
        put("site_search", new String[]{"true", "搜索功能"});
        put("site_dark_mode", new String[]{"true", "日夜主题切换"});
    }};

    public List<SiteSetting> list() {
        return siteSettingMapper.selectListByQuery(QueryWrapper.create().orderBy("id", true));
    }

    /**
     * 公开接口专用：只返回白名单内的站点展示配置。
     * 防止未来新增敏感配置（如密钥、凭证）后自动暴露给未登录用户。
     */
    public List<SiteSetting> listPublic() {
        return list().stream()
                .filter(s -> DEFAULTS.containsKey(s.getSettingKey()))
                .toList();
    }

    public SiteSetting getByKey(String key) {
        return siteSettingMapper.selectOneByQuery(
                QueryWrapper.create().where("setting_key = ?", key));
    }

    @Transactional
    public SiteSetting update(String key, String value) {
        SiteSetting setting = getByKey(key);
        if (setting == null) {
            setting = SiteSetting.builder()
                    .settingKey(key)
                    .settingValue(value)
                    .description(DEFAULTS.containsKey(key) ? DEFAULTS.get(key)[1] : key)
                    .build();
            siteSettingMapper.insert(setting);
        } else {
            setting.setSettingValue(value);
            siteSettingMapper.update(setting);
        }
        return setting;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void initDefaults() {
        for (var entry : DEFAULTS.entrySet()) {
            SiteSetting existing = getByKey(entry.getKey());
            if (existing != null) continue;

            SiteSetting setting = SiteSetting.builder()
                    .settingKey(entry.getKey())
                    .settingValue(entry.getValue()[0])
                    .description(entry.getValue()[1])
                    .build();
            siteSettingMapper.insert(setting);
            log.info("[settings] 初始化配置: {} = {}", entry.getKey(), entry.getValue()[0]);
        }
    }
}
