package com.qiji.cps.module.cps.service.goods;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.qiji.cps.module.cps.client.dto.CpsGoodsSelectionOption;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsGoodsSquareMetaItemRespVO;
import com.qiji.cps.module.cps.controller.admin.goods.vo.CpsPlatformSearchConfigVO;
import com.qiji.cps.module.cps.dal.dataobject.goods.CpsPlatformSearchConfigDO;
import com.qiji.cps.module.cps.dal.mysql.goods.CpsPlatformSearchConfigMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 平台默认搜索与兜底配置注册表（数据库可配置项 + 代码内置标准 Preset）.
 */
@Slf4j
@Component
public class CpsGoodsSquarePlatformPresetRegistry {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final Map<String, PlatformPreset> PRESETS = buildPresets();
    private static final List<CpsGoodsSelectionOption> DATAOKE_TAOBAO_DEFAULT_CATEGORIES = List.of(
            cat("0", "全部", "cid"),
            cat("1", "女装", "cid"),
            cat("2", "母婴", "cid"),
            cat("3", "美妆", "cid"),
            cat("4", "居家日用", "cid"),
            cat("5", "鞋品", "cid"),
            cat("6", "美食", "cid"),
            cat("7", "文娱车品", "cid"),
            cat("8", "数码家电", "cid"),
            cat("9", "男装", "cid"),
            cat("10", "内衣", "cid"),
            cat("11", "箱包", "cid"),
            cat("12", "配饰", "cid"),
            cat("13", "户外运动", "cid"),
            cat("14", "家装家纺", "cid")
    );

    @Autowired(required = false)
    private CpsPlatformSearchConfigMapper platformSearchConfigMapper;

    public CpsPlatformSearchConfigDO getEnabledDbConfig(String platformCode) {
        if (platformSearchConfigMapper == null || !StringUtils.hasText(platformCode)) {
            return null;
        }
        try {
            CpsPlatformSearchConfigDO config = platformSearchConfigMapper.selectByPlatformCode(normalizePlatform(platformCode));
            if (config != null && (config.getStatus() == null || config.getStatus() == 1)) {
                return config;
            }
        } catch (Exception e) {
            log.debug("[goods-square] 读取平台默认搜索配置失败，将回退内置Preset: platformCode={}, err={}",
                    platformCode, e.getMessage());
        }
        return null;
    }

    public CpsPlatformSearchConfigVO getConfigVO(String platformCode) {
        String normalized = normalizePlatform(platformCode);
        CpsPlatformSearchConfigDO dbConfig = getEnabledDbConfig(normalized);
        PlatformPreset preset = getPreset(normalized);
        if (dbConfig == null) {
            return CpsPlatformSearchConfigVO.builder()
                    .platformCode(normalized)
                    .defaultInitialStrategy("AUTO")
                    .defaultSeedKeywords(preset.seedKeywords())
                    .defaultHotKeywords(preset.hotKeywords())
                    .defaultCategories(toMetaItems(preset.categories()))
                    .status(1)
                    .build();
        }
        List<String> seeds = parseStringList(dbConfig.getDefaultSeedKeywordsJson());
        List<String> hots = parseStringList(dbConfig.getDefaultHotKeywordsJson());
        List<CpsGoodsSquareMetaItemRespVO> cats = parseCategoryList(dbConfig.getDefaultCategoriesJson());
        return CpsPlatformSearchConfigVO.builder()
                .platformCode(normalized)
                .defaultInitialStrategy(StringUtils.hasText(dbConfig.getDefaultInitialStrategy())
                        ? dbConfig.getDefaultInitialStrategy() : "AUTO")
                .defaultThemeCode(dbConfig.getDefaultThemeCode())
                .defaultVendorChannel(dbConfig.getDefaultVendorChannel())
                .defaultSeedKeywords(seeds.isEmpty() ? preset.seedKeywords() : seeds)
                .defaultHotKeywords(hots.isEmpty() ? preset.hotKeywords() : hots)
                .defaultCategories(cats.isEmpty() ? toMetaItems(preset.categories()) : cats)
                .status(dbConfig.getStatus() == null ? 1 : dbConfig.getStatus())
                .build();
    }

    public CpsPlatformSearchConfigVO saveConfig(CpsPlatformSearchConfigVO vo) {
        if (platformSearchConfigMapper == null) {
            return vo;
        }
        String normalized = normalizePlatform(vo.getPlatformCode());
        CpsPlatformSearchConfigDO existing = platformSearchConfigMapper.selectByPlatformCode(normalized);
        String strategy = StringUtils.hasText(vo.getDefaultInitialStrategy())
                ? vo.getDefaultInitialStrategy().trim().toUpperCase(Locale.ROOT) : "AUTO";
        CpsPlatformSearchConfigDO entity = CpsPlatformSearchConfigDO.builder()
                .id(existing != null ? existing.getId() : null)
                .platformCode(normalized)
                .defaultInitialStrategy(strategy)
                .defaultThemeCode(trimOrNull(vo.getDefaultThemeCode()))
                .defaultVendorChannel(trimOrNull(vo.getDefaultVendorChannel()))
                .defaultSeedKeywordsJson(toJson(vo.getDefaultSeedKeywords()))
                .defaultHotKeywordsJson(toJson(vo.getDefaultHotKeywords()))
                .defaultCategoriesJson(toJson(vo.getDefaultCategories()))
                .status(vo.getStatus() == null ? 1 : vo.getStatus())
                .build();
        if (existing == null) {
            platformSearchConfigMapper.insert(entity);
        } else {
            platformSearchConfigMapper.updateById(entity);
        }
        return getConfigVO(normalized);
    }

    public String resolveDefaultInitialStrategy(String platformCode) {
        CpsPlatformSearchConfigDO dbConfig = getEnabledDbConfig(platformCode);
        if (dbConfig != null && StringUtils.hasText(dbConfig.getDefaultInitialStrategy())) {
            return dbConfig.getDefaultInitialStrategy().trim().toUpperCase(Locale.ROOT);
        }
        return "AUTO";
    }

    public ResolvedList<String> resolveSeedKeywords(String platformCode) {
        CpsPlatformSearchConfigDO dbConfig = getEnabledDbConfig(platformCode);
        if (dbConfig != null) {
            List<String> configured = parseStringList(dbConfig.getDefaultSeedKeywordsJson());
            if (!configured.isEmpty()) {
                return new ResolvedList<>(configured, "platform_config");
            }
        }
        return new ResolvedList<>(getPreset(platformCode).seedKeywords(), "preset");
    }

    public ResolvedList<CpsGoodsSelectionOption> resolveHotKeywords(String platformCode) {
        CpsPlatformSearchConfigDO dbConfig = getEnabledDbConfig(platformCode);
        if (dbConfig != null) {
            List<String> configured = parseStringList(dbConfig.getDefaultHotKeywordsJson());
            if (!configured.isEmpty()) {
                List<CpsGoodsSelectionOption> options = configured.stream()
                        .map(kw -> CpsGoodsSelectionOption.of(kw, kw))
                        .toList();
                return new ResolvedList<>(options, "platform_config");
            }
        }
        List<CpsGoodsSelectionOption> presetOptions = getPreset(platformCode).hotKeywords().stream()
                .map(kw -> CpsGoodsSelectionOption.of(kw, kw))
                .toList();
        return new ResolvedList<>(presetOptions, "vip".equalsIgnoreCase(platformCode) ? "vip-preset" : "preset");
    }

    public ResolvedList<CpsGoodsSelectionOption> resolveCategories(String platformCode) {
        return resolveCategories(platformCode, null);
    }

    public ResolvedList<CpsGoodsSelectionOption> resolveCategories(String platformCode, String vendorCode) {
        CpsPlatformSearchConfigDO dbConfig = getEnabledDbConfig(platformCode);
        if (dbConfig != null) {
            List<CpsGoodsSquareMetaItemRespVO> configured = parseCategoryList(dbConfig.getDefaultCategoriesJson());
            if (!configured.isEmpty()) {
                List<CpsGoodsSelectionOption> options = configured.stream()
                        .map(this::fromMetaItem)
                        .toList();
                return new ResolvedList<>(options, "platform_config");
            }
        }
        String normalizedPlatform = normalizePlatform(platformCode);
        String normalizedVendor = StringUtils.hasText(vendorCode) ? vendorCode.trim().toLowerCase(Locale.ROOT) : "";
        if ("taobao".equals(normalizedPlatform) && "dataoke".equals(normalizedVendor)) {
            return new ResolvedList<>(DATAOKE_TAOBAO_DEFAULT_CATEGORIES, "preset");
        }
        return new ResolvedList<>(getPreset(normalizedPlatform).categories(),
                "vip".equalsIgnoreCase(normalizedPlatform) ? "vip-preset" : "preset");
    }

    private CpsGoodsSelectionOption fromMetaItem(CpsGoodsSquareMetaItemRespVO item) {
        List<CpsGoodsSelectionOption> children = item.getChildren() == null ? null
                : item.getChildren().stream().map(this::fromMetaItem).toList();
        return CpsGoodsSelectionOption.builder()
                .value(item.getValue())
                .label(item.getLabel())
                .tag(item.getTag())
                .imageUrl(item.getImageUrl())
                .description(item.getDescription())
                .parentId(item.getParentId())
                .level(item.getLevel())
                .queryType(item.getQueryType())
                .groupName(item.getGroupName())
                .children(children)
                .build();
    }

    public List<CpsGoodsSelectionOption> resolveActivities(String platformCode) {
        return getPreset(platformCode).activities();
    }

    public String platformDisplayName(String platformCode) {
        return switch (normalizePlatform(platformCode)) {
            case "taobao" -> "淘宝";
            case "jd" -> "京东";
            case "pdd" -> "拼多多";
            case "douyin" -> "抖音";
            case "vip" -> "唯品会";
            case "kuaishou" -> "快手";
            case "meituan" -> "美团";
            case "eleme" -> "饿了么";
            default -> platformCode == null ? "全部平台" : platformCode;
        };
    }

    public String vendorDisplayName(String vendorCode) {
        if (!StringUtils.hasText(vendorCode)) {
            return "自动路由";
        }
        return switch (vendorCode.trim().toLowerCase(Locale.ROOT)) {
            case "dataoke" -> "大淘客";
            case "haodanku" -> "好单库";
            case "official" -> "官方联盟";
            case "dingdanxia" -> "订单侠";
            case "zhetaoke" -> "折淘客";
            case "csj" -> "穿山甲";
            case "jutuike" -> "聚推客";
            default -> vendorCode;
        };
    }

    private PlatformPreset getPreset(String platformCode) {
        PlatformPreset preset = PRESETS.get(normalizePlatform(platformCode));
        return preset != null ? preset : PRESETS.get("taobao");
    }

    private String normalizePlatform(String platformCode) {
        return StringUtils.hasText(platformCode) ? platformCode.trim().toLowerCase(Locale.ROOT) : "taobao";
    }

    private String trimOrNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private List<String> parseStringList(String json) {
        if (!StringUtils.hasText(json)) {
            return Collections.emptyList();
        }
        try {
            List<String> list = OBJECT_MAPPER.readValue(json, new TypeReference<>() {});
            return list == null ? Collections.emptyList()
                    : list.stream().filter(StringUtils::hasText).map(String::trim).distinct().toList();
        } catch (Exception ignored) {
            return Collections.emptyList();
        }
    }

    private List<CpsGoodsSquareMetaItemRespVO> parseCategoryList(String json) {
        if (!StringUtils.hasText(json)) {
            return Collections.emptyList();
        }
        try {
            List<CpsGoodsSquareMetaItemRespVO> list = OBJECT_MAPPER.readValue(json, new TypeReference<>() {});
            return list == null ? Collections.emptyList() : list;
        } catch (Exception ignored) {
            return Collections.emptyList();
        }
    }

    private String toJson(Object obj) {
        if (obj == null) {
            return null;
        }
        try {
            return OBJECT_MAPPER.writeValueAsString(obj);
        } catch (Exception ignored) {
            return null;
        }
    }

    private List<CpsGoodsSquareMetaItemRespVO> toMetaItems(List<CpsGoodsSelectionOption> options) {
        return options.stream()
                .map(opt -> CpsGoodsSquareMetaItemRespVO.builder()
                        .value(opt.getValue())
                        .label(opt.getLabel())
                        .tag(opt.getTag())
                        .description(opt.getDescription())
                        .build())
                .toList();
    }

    public record ResolvedList<T>(List<T> items, String source) {}

    private record PlatformPreset(
            List<String> seedKeywords,
            List<String> hotKeywords,
            List<CpsGoodsSelectionOption> categories,
            List<CpsGoodsSelectionOption> activities) {}

    private static Map<String, PlatformPreset> buildPresets() {
        Map<String, PlatformPreset> map = new LinkedHashMap<>();
        map.put("taobao", new PlatformPreset(
                List.of("抽纸", "洗衣液", "牛奶", "防晒霜"),
                List.of("洗衣液", "抽纸", "防晒霜", "牛奶", "卫生巾", "零食大礼包", "电动牙刷", "垃圾袋"),
                List.of(
                        CpsGoodsSelectionOption.of("0", "全部"),
                        CpsGoodsSelectionOption.of("10", "居家日用"),
                        CpsGoodsSelectionOption.of("11", "美食"),
                        CpsGoodsSelectionOption.of("9", "母婴"),
                        CpsGoodsSelectionOption.of("4", "美妆"),
                        CpsGoodsSelectionOption.of("1", "女装"),
                        CpsGoodsSelectionOption.of("12", "数码家电"),
                        CpsGoodsSelectionOption.of("6", "鞋品"),
                        CpsGoodsSelectionOption.of("2", "男装"),
                        CpsGoodsSelectionOption.of("7", "箱包")),
                List.of(
                        opt("hot", "聚好券", "热", "高热度优惠券商品"),
                        opt("brand", "品牌优选", "品", "品牌与天猫优选商品"),
                        opt("flash", "限时补贴", "抢", "大额券与限时活动商品"),
                        opt("nine_nine", "9.9包邮", "惠", "高转化引流单品"))
        ));
        map.put("jd", new PlatformPreset(
                List.of("牛奶", "抽纸", "洗衣液", "蓝牙耳机"),
                List.of("抽纸", "纯牛奶", "洗衣液", "食用油", "移动电源", "蓝牙耳机", "咖啡", "猫粮"),
                List.of(
                        CpsGoodsSelectionOption.of("0", "全部"),
                        CpsGoodsSelectionOption.of("居家日用", "居家日用"),
                        CpsGoodsSelectionOption.of("食品饮料", "食品饮料"),
                        CpsGoodsSelectionOption.of("数码家电", "数码家电"),
                        CpsGoodsSelectionOption.of("美妆护肤", "美妆护肤"),
                        CpsGoodsSelectionOption.of("母婴用品", "母婴用品"),
                        CpsGoodsSelectionOption.of("生鲜", "生鲜"),
                        CpsGoodsSelectionOption.of("运动户外", "运动户外"),
                        CpsGoodsSelectionOption.of("电脑办公", "电脑办公")),
                List.of(
                        opt("1", "好券商品", "券", "京东高转化有券好物"),
                        opt("22", "实时热销榜", "榜", "京东联盟实时热销商品"),
                        opt("10", "9.9包邮", "惠", "京东低价引流爆款"))
        ));
        map.put("pdd", new PlatformPreset(
                List.of("抽纸", "洗衣液", "垃圾袋", "零食"),
                List.of("抽纸", "垃圾袋", "洗衣液", "水果", "小零食", "湿巾", "数据线", "收纳箱"),
                List.of(
                        CpsGoodsSelectionOption.of("0", "全部"),
                        CpsGoodsSelectionOption.of("10", "居家日用"),
                        CpsGoodsSelectionOption.of("11", "食品零食"),
                        CpsGoodsSelectionOption.of("1", "女装"),
                        CpsGoodsSelectionOption.of("9", "母婴"),
                        CpsGoodsSelectionOption.of("4", "美妆个护"),
                        CpsGoodsSelectionOption.of("12", "数码配件"),
                        CpsGoodsSelectionOption.of("6", "鞋包"),
                        CpsGoodsSelectionOption.of("2", "男装")),
                List.of(
                        opt("pdd_hot", "百亿热销", "热", "拼多多高销量爆款"),
                        opt("pdd_coupon", "大额券", "券", "高面额隐藏优惠券"))
        ));
        map.put("douyin", new PlatformPreset(
                List.of("零食", "护肤", "女装", "日用百货"),
                List.of("网红零食", "防晒喷雾", "连衣裙", "洁面乳", "蓝牙耳机", "懒人抹布", "防晒衣", "咖啡"),
                List.of(
                        CpsGoodsSelectionOption.of("0", "全部"),
                        CpsGoodsSelectionOption.of("美妆护肤", "美妆护肤"),
                        CpsGoodsSelectionOption.of("食品饮料", "食品饮料"),
                        CpsGoodsSelectionOption.of("服饰内衣", "服饰内衣"),
                        CpsGoodsSelectionOption.of("居家百货", "居家百货"),
                        CpsGoodsSelectionOption.of("数码家电", "数码家电"),
                        CpsGoodsSelectionOption.of("母婴宠物", "母婴宠物")),
                List.of(
                        opt("dy_hot", "抖客爆品", "爆", "抖音高转化带货爆款"),
                        opt("dy_high_comm", "高佣优选", "赚", "高佣金达人主推款"))
        ));
        map.put("vip", new PlatformPreset(
                List.of("连衣裙", "护肤套装", "运动鞋", "防晒衣"),
                List.of("连衣裙", "护肤套装", "运动鞋", "防晒衣", "面膜", "口红", "休闲裤", "T恤"),
                List.of(
                        CpsGoodsSelectionOption.of("0", "全部"),
                        CpsGoodsSelectionOption.of("女装", "女装"),
                        CpsGoodsSelectionOption.of("美妆", "美妆"),
                        CpsGoodsSelectionOption.of("鞋包", "鞋包"),
                        CpsGoodsSelectionOption.of("男装", "男装"),
                        CpsGoodsSelectionOption.of("母婴童装", "母婴童装"),
                        CpsGoodsSelectionOption.of("运动户外", "运动户外"),
                        CpsGoodsSelectionOption.of("家居家纺", "家居家纺"),
                        CpsGoodsSelectionOption.of("数码家电", "数码家电"),
                        CpsGoodsSelectionOption.of("配饰手表", "配饰手表"),
                        CpsGoodsSelectionOption.of("食品生鲜", "食品生鲜"),
                        CpsGoodsSelectionOption.of("内衣", "内衣")),
                List.of(
                        opt("sale", "唯品特卖", "热", "品牌特卖精选好货"),
                        opt("brand", "大牌精选", "精", "知名品牌折扣特卖"),
                        opt("commission", "高佣优选", "赚", "高佣金爆品推荐"),
                        opt("rank", "热销爆款", "爆", "唯品会近期热卖热销榜"))
        ));
        return Collections.unmodifiableMap(map);
    }

    private static CpsGoodsSelectionOption cat(String value, String label, String queryType) {
        return CpsGoodsSelectionOption.builder()
                .value(value)
                .label(label)
                .level(1)
                .queryType(queryType)
                .build();
    }

    private static CpsGoodsSelectionOption opt(String value, String label, String tag, String description) {
        return CpsGoodsSelectionOption.builder()
                .value(value)
                .label(label)
                .tag(tag)
                .description(description)
                .build();
    }

}
