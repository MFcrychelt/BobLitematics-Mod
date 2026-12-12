package me.minecavern.litematicasync;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class BlockReplaceCatalog {
    public record Entry(String id, String name, String category, int value) {}

    public static final String CATEGORY_ALL = "ALL";
    public static final String[] CATEGORY_KEYS = {"ALL", "COMMON", "RARE", "EPIC", "LEGENDARY"};
    public static final String[] CATEGORY_NAMES = {"Все", "Обычные", "Редкие", "Эпические", "Легендарные"};

    public static final List<Entry> ENTRIES = List.of(
            new Entry("craftengine:minecavern:abyss_arch", "Арка Бездны", "COMMON", 1),
            new Entry("craftengine:minecavern:abyss_bricks", "Кирпичи Бездны", "COMMON", 1),
            new Entry("craftengine:minecavern:abyss_carved", "Резной камень Бездны", "COMMON", 1),
            new Entry("craftengine:minecavern:abyss_chiseled", "Тёсаный камень Бездны", "COMMON", 1),
            new Entry("craftengine:minecavern:abyss_monolith", "Монолит Бездны", "LEGENDARY", 12),
            new Entry("craftengine:minecavern:abyss_pillar", "Столб Бездны", "COMMON", 1),
            new Entry("craftengine:minecavern:abyss_polished", "Полированный камень Бездны", "COMMON", 1),
            new Entry("craftengine:minecavern:abyss_tiles", "Плитка Бездны", "COMMON", 1),
            new Entry("craftengine:minecavern:alchemist_lamp", "Лампа алхимика", "RARE", 2),
            new Entry("craftengine:minecavern:amethyst_brick", "Аметистовый кирпич", "EPIC", 4),
            new Entry("craftengine:minecavern:basalt_bricks", "Базальтовые кирпичи", "EPIC", 4),
            new Entry("craftengine:minecavern:basalt_carved", "Резной базальт", "EPIC", 4),
            new Entry("craftengine:minecavern:basalt_chiseled", "Тёсаный базальт", "EPIC", 4),
            new Entry("craftengine:minecavern:basalt_pillar", "Базальтовый столб", "EPIC", 4),
            new Entry("craftengine:minecavern:basalt_polished", "Полированный базальт", "EPIC", 4),
            new Entry("craftengine:minecavern:basalt_tiles", "Базальтовая плитка", "EPIC", 4),
            new Entry("craftengine:minecavern:blackstone_herringbone", "Чернокаменная ёлочка", "COMMON", 1),
            new Entry("craftengine:minecavern:blackstone_layered", "Слоистый чернокамень", "COMMON", 1),
            new Entry("craftengine:minecavern:blackstone_pillar", "Столб из чернокамня", "COMMON", 1),
            new Entry("craftengine:minecavern:blackstone_tiles", "Чернокаменная плитка", "COMMON", 1),
            new Entry("craftengine:minecavern:calcite_bricks", "Кальцитовые кирпичи", "COMMON", 1),
            new Entry("craftengine:minecavern:calcite_carved", "Резной кальцит", "COMMON", 1),
            new Entry("craftengine:minecavern:calcite_pillar", "Кальцитовый столб", "COMMON", 1),
            new Entry("craftengine:minecavern:calcite_tiles", "Кальцитовая плитка", "COMMON", 1),
            new Entry("craftengine:minecavern:city_core", "Сердцевина города", "LEGENDARY", 12),
            new Entry("craftengine:minecavern:copper_riveted_plates", "Клёпаные медные пластины", "COMMON", 1),
            new Entry("craftengine:minecavern:copper_shingles", "Медная черепица", "COMMON", 1),
            new Entry("craftengine:minecavern:crystal_lantern", "Кристальный фонарь", "RARE", 2),
            new Entry("craftengine:minecavern:crystal_spire", "Кристальный шпиль", "LEGENDARY", 12),
            new Entry("craftengine:minecavern:crystal_tile", "Кристальная плитка", "EPIC", 4),
            new Entry("craftengine:minecavern:dark_oak_framed_planks", "Доски в рамке из тёмного дуба", "COMMON", 1),
            new Entry("craftengine:minecavern:dark_oak_parquet", "Паркет из тёмного дуба", "COMMON", 1),
            new Entry("craftengine:minecavern:dark_oak_timber_frame", "Фахверк из тёмного дуба", "COMMON", 1),
            new Entry("craftengine:minecavern:dark_oak_vertical_planks", "Вертикальные доски из тёмного дуба", "COMMON", 1),
            new Entry("craftengine:minecavern:deepslate_ashlar", "Обтёсанный глубинный сланец", "COMMON", 1),
            new Entry("craftengine:minecavern:deepslate_herringbone", "Ёлочка из глубинного сланца", "COMMON", 1),
            new Entry("craftengine:minecavern:deepslate_layered", "Слоистый глубинный сланец", "COMMON", 1),
            new Entry("craftengine:minecavern:deepslate_shingles", "Дранка из глубинного сланца", "COMMON", 1),
            new Entry("craftengine:minecavern:ember_lamp", "Тлеющая лампа", "RARE", 2),
            new Entry("craftengine:minecavern:ember_tile", "Тлеющая плитка", "EPIC", 4),
            new Entry("craftengine:minecavern:frost_bricks", "Морозные кирпичи", "EPIC", 4),
            new Entry("craftengine:minecavern:frost_carved", "Резной морозный камень", "EPIC", 4),
            new Entry("craftengine:minecavern:frost_chiseled", "Тёсаный морозный камень", "EPIC", 4),
            new Entry("craftengine:minecavern:frost_lamp", "Морозный фонарь", "EPIC", 4),
            new Entry("craftengine:minecavern:frost_pillar", "Столб из морозного камня", "EPIC", 4),
            new Entry("craftengine:minecavern:frost_polished", "Полированный морозный камень", "EPIC", 4),
            new Entry("craftengine:minecavern:frost_tiles", "Морозная плитка", "EPIC", 4),
            new Entry("craftengine:minecavern:gilded_arch", "Позолоченная арка", "COMMON", 1),
            new Entry("craftengine:minecavern:gilded_bricks", "Позолоченные кирпичи", "COMMON", 1),
            new Entry("craftengine:minecavern:gilded_carved", "Резной позолоченный блок", "COMMON", 1),
            new Entry("craftengine:minecavern:gilded_chiseled", "Тёсаный позолоченный блок", "COMMON", 1),
            new Entry("craftengine:minecavern:gilded_pillar", "Позолоченный столб", "COMMON", 1),
            new Entry("craftengine:minecavern:gilded_slate", "Позолоченный сланец", "COMMON", 1),
            new Entry("craftengine:minecavern:gilded_tiles", "Позолоченная плитка", "COMMON", 1),
            new Entry("craftengine:minecavern:gold_trim", "Золотая окантовка", "RARE", 2),
            new Entry("craftengine:minecavern:guild_monolith", "Монолит гильдии", "LEGENDARY", 12),
            new Entry("craftengine:minecavern:limestone_block", "Известняковый блок", "COMMON", 1),
            new Entry("craftengine:minecavern:marble_arch", "Мраморная арка", "COMMON", 1),
            new Entry("craftengine:minecavern:marble_bricks", "Мраморные кирпичи", "COMMON", 1),
            new Entry("craftengine:minecavern:marble_carved", "Резной мрамор", "COMMON", 1),
            new Entry("craftengine:minecavern:marble_chiseled", "Тёсаный мрамор", "COMMON", 1),
            new Entry("craftengine:minecavern:marble_pillar", "Мраморный столб", "COMMON", 1),
            new Entry("craftengine:minecavern:marble_polished", "Полированный мрамор", "COMMON", 1),
            new Entry("craftengine:minecavern:marble_tiles", "Мраморная плитка", "COMMON", 1),
            new Entry("craftengine:minecavern:mushroom_bricks", "Грибные кирпичи", "EPIC", 4),
            new Entry("craftengine:minecavern:mushroom_carved", "Резной грибной блок", "EPIC", 4),
            new Entry("craftengine:minecavern:mushroom_pillar", "Грибной столб", "EPIC", 4),
            new Entry("craftengine:minecavern:mushroom_tiles", "Грибная плитка", "EPIC", 4),
            new Entry("craftengine:minecavern:neon_vein", "Неоновая жила", "RARE", 2),
            new Entry("craftengine:minecavern:obsidian_brick", "Обсидиановый кирпич", "EPIC", 4),
            new Entry("craftengine:minecavern:oxidized_copper_shingles", "Окисленная медная черепица", "COMMON", 1),
            new Entry("craftengine:minecavern:oxidized_riveted_plates", "Окисленные клёпаные пластины", "COMMON", 1),
            new Entry("craftengine:minecavern:sandstone_bricks", "Песчаниковые кирпичи", "COMMON", 1),
            new Entry("craftengine:minecavern:sandstone_tiles", "Песчаниковая плитка", "COMMON", 1),
            new Entry("craftengine:minecavern:spore_block", "Споровый блок", "EPIC", 4),
            new Entry("craftengine:minecavern:spore_lamp", "Споровая лампа", "RARE", 2),
            new Entry("craftengine:minecavern:spruce_framed_planks", "Доски в рамке из ели", "COMMON", 1),
            new Entry("craftengine:minecavern:spruce_parquet", "Паркет из ели", "COMMON", 1),
            new Entry("craftengine:minecavern:spruce_shingles", "Дранка из ели", "COMMON", 1),
            new Entry("craftengine:minecavern:spruce_vertical_planks", "Вертикальные доски из ели", "COMMON", 1),
            new Entry("craftengine:minecavern:sulfide_bricks", "Сульфидные кирпичи", "EPIC", 4),
            new Entry("craftengine:minecavern:sulfide_tiles", "Сульфидная плитка", "EPIC", 4),
            new Entry("craftengine:minecavern:sulfur_block", "Серный блок", "EPIC", 4),
            new Entry("craftengine:minecavern:terracotta_herringbone", "Терракотовая ёлочка", "COMMON", 1),
            new Entry("craftengine:minecavern:terracotta_shingles", "Терракотовая черепица", "COMMON", 1),
            new Entry("craftengine:minecavern:tuff_ashlar", "Обтёсанный туф", "COMMON", 1),
            new Entry("craftengine:minecavern:tuff_framed", "Туф в рамке", "COMMON", 1),
            new Entry("craftengine:minecavern:tuff_herringbone", "Туфовая ёлочка", "COMMON", 1),
            new Entry("craftengine:minecavern:tuff_layered", "Слоистый туф", "COMMON", 1),
            new Entry("craftengine:minecavern:voidstone", "Пустотный камень", "RARE", 2)
    );

    public static List<Entry> forCategory(String category) {
        return search(category, "");
    }

    public static List<Entry> search(String category, String query) {
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        boolean all = category == null || CATEGORY_ALL.equals(category);
        List<Entry> result = new ArrayList<>();
        for (Entry e : ENTRIES) {
            if (!all && !e.category().equals(category)) {
                continue;
            }
            if (!q.isEmpty()) {
                String nameLower = e.name().toLowerCase(Locale.ROOT);
                String idLower = e.id().toLowerCase(Locale.ROOT);
                if (!nameLower.contains(q) && !idLower.contains(q)) {
                    continue;
                }
            }
            result.add(e);
        }
        return result;
    }

    public static String rarityName(String category) {
        if (category == null) return "Обычный";
        return switch (category) {
            case "RARE" -> "Редкий";
            case "EPIC" -> "Эпический";
            case "LEGENDARY" -> "Легендарный";
            default -> "Обычный";
        };
    }

    public static String rarityColorCode(String category) {
        if (category == null) return "§f";
        return switch (category) {
            case "RARE" -> "§b";
            case "EPIC" -> "§d";
            case "LEGENDARY" -> "§6";
            default -> "§f";
        };
    }
}
