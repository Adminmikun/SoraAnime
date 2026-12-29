package com.soramc.anime;

import com.soramc.anime.item.AnimeItemFactory;
import com.soramc.anime.model.AnimeSetType;
import com.soramc.anime.model.BossType;
import com.soramc.anime.model.KunaiType;
import com.soramc.anime.model.MaterialType;
import com.soramc.anime.model.SkillItemType;
import org.bukkit.inventory.EquipmentSlot;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class SoraAnimeV2Test {

    @Test
    void testTenUniqueKunai() {
        assertEquals(10, KunaiType.values().length);
        Set<Integer> cmds = new HashSet<>();
        for (KunaiType k : KunaiType.values()) {
            assertTrue(cmds.add(k.getCustomModelData()), "Duplicate CMD: " + k.getId());
            assertTrue(k.getDamage() > 0);
            assertTrue(k.getCooldownTicks() > 0);
        }
    }

    @Test
    void testBossBaseHpBetween5kAnd10k() {
        assertEquals(7, BossType.values().length);
        for (BossType b : BossType.values()) {
            assertTrue(b.getDefaultBaseHp() >= 5000.0 && b.getDefaultBaseHp() <= 10000.0,
                    "Boss HP out of 5k-10k bounds: " + b.getId() + "=" + b.getDefaultBaseHp());
            assertNotNull(b.getArmorSet(), "Missing armor set for boss " + b.getId());
            assertNotNull(b.getBarColor(), "Missing bar color for boss " + b.getId());
        }
    }

    @Test
    void testArmorSetsAndUserModels() {
        assertEquals(16, AnimeSetType.values().length);
        long userCount = java.util.Arrays.stream(AnimeSetType.values()).filter(AnimeSetType::hasUserModel).count();
        assertEquals(11, userCount);
        for (AnimeSetType set : AnimeSetType.values()) {
            assertNotNull(SkillItemType.fromId(set.getPairedSkillItemId()), "Missing paired skill item for " + set.getId());
            assertNotNull(set.getEffect1Key());
            assertFalse(set.getEffect1Key().isBlank());
            assertNotNull(set.getEffect2Key());
            assertFalse(set.getEffect2Key().isBlank());

            double premSum = 0.0;
            double freeSum = 0.0;
            double kbSum = 0.0;
            for (EquipmentSlot s : set.getSlots()) {
                premSum += AnimeItemFactory.distributeInt(32.0, s, set.hasHelmet(), 6, 11, 9, 6, 14, 10, 8);
                freeSum += AnimeItemFactory.distributeInt(15.0, s, set.hasHelmet(), 3, 5, 4, 3, 6, 5, 4);
                kbSum += AnimeItemFactory.distributeKb(0.30, s, set.hasHelmet());
            }
            assertEquals(32.0, premSum, 0.01, "Premium armor sum mismatch for " + set.getId());
            assertEquals(15.0, freeSum, 0.01, "Free armor sum mismatch for " + set.getId());
            assertEquals(0.30, kbSum, 0.001, "KB sum mismatch for " + set.getId());
        }
    }

    @Test
    void testAllCustomModelDataGloballyUnique() {
        Set<Integer> allCmds = new HashSet<>();
        for (AnimeSetType set : AnimeSetType.values()) {
            for (EquipmentSlot slot : set.getSlots()) {
                int cmd = set.getCustomModelData(slot);
                assertTrue(cmd > 0, "Missing CMD for " + set.getId() + ":" + slot);
                assertTrue(allCmds.add(cmd), "Duplicate CMD " + cmd + " on " + set.getId() + ":" + slot);
            }
        }
        for (KunaiType k : KunaiType.values()) {
            assertTrue(allCmds.add(k.getCustomModelData()), "Duplicate CMD on kunai " + k.getId());
        }
        for (SkillItemType sk : SkillItemType.values()) {
            assertTrue(allCmds.add(sk.getCustomModelData()), "Duplicate CMD on skill " + sk.getId());
        }
        for (MaterialType m : MaterialType.values()) {
            assertTrue(allCmds.add(m.getCustomModelData()), "Duplicate CMD on material " + m.getId());
        }
        assertEquals(88, allCmds.size());
    }

    @Test
    void testConfigContainsAllArmorAndKunaiPriceKeys() throws Exception {
        try (InputStream in = getClass().getClassLoader().getResourceAsStream("config.yml")) {
            assertNotNull(in, "config.yml missing from classpath");
            String yaml = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            for (AnimeSetType set : AnimeSetType.values()) {
                assertTrue(yaml.contains("  " + set.getId() + ":"), "Missing prices-coin key in config.yml: " + set.getId());
            }
            for (KunaiType k : KunaiType.values()) {
                assertTrue(yaml.contains("  " + k.getId() + ":"), "Missing kunai-vault-prices key in config.yml: " + k.getId());
            }
        }
    }
}
