package com.soramc.anime;

import com.soramc.anime.item.AnimeItemFactory;
import com.soramc.anime.model.AnimeSetType;
import com.soramc.anime.model.AnimeTag;
import org.bukkit.inventory.EquipmentSlot;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class SoraAnimeModelTest {

    @Test
    void allNineSetsHaveValidPieceCountsAndUniqueCmds() {
        assertEquals(9, AnimeSetType.values().length);
        Set<Integer> cmds = new HashSet<>();
        int totalPieces = 0;

        for (AnimeSetType set : AnimeSetType.values()) {
            if (set == AnimeSetType.BLUELOCK || set == AnimeSetType.BLUELOCK_BM || set == AnimeSetType.SAITAMA) {
                assertFalse(set.hasHelmet(), set.getId() + " must be 3-piece (no helmet)");
                assertEquals(3, set.getPieceCount());
            } else {
                assertTrue(set.hasHelmet(), set.getId() + " must be 4-piece");
                assertEquals(4, set.getPieceCount());
            }
            for (EquipmentSlot slot : set.getSlots()) {
                int cmd = set.getCustomModelData(slot);
                assertTrue(cmd >= 78011 && cmd <= 78094, "CMD out of expected range for " + set.getId());
                assertTrue(cmds.add(cmd), "Duplicate CMD detected: " + cmd);
                totalPieces++;
            }
        }
        assertEquals(33, totalPieces);
    }

    @Test
    void premiumAndFreeStatsSumExactlyForBothFourAndThreePieceSets() {
        double armor4 = AnimeItemFactory.distributeInt(32, EquipmentSlot.HEAD, true, 6, 11, 9, 6, 14, 10, 8)
                + AnimeItemFactory.distributeInt(32, EquipmentSlot.CHEST, true, 6, 11, 9, 6, 14, 10, 8)
                + AnimeItemFactory.distributeInt(32, EquipmentSlot.LEGS, true, 6, 11, 9, 6, 14, 10, 8)
                + AnimeItemFactory.distributeInt(32, EquipmentSlot.FEET, true, 6, 11, 9, 6, 14, 10, 8);
        assertEquals(32.0, armor4, 0.0001);

        double armor3 = AnimeItemFactory.distributeInt(32, EquipmentSlot.CHEST, false, 6, 11, 9, 6, 14, 10, 8)
                + AnimeItemFactory.distributeInt(32, EquipmentSlot.LEGS, false, 6, 11, 9, 6, 14, 10, 8)
                + AnimeItemFactory.distributeInt(32, EquipmentSlot.FEET, false, 6, 11, 9, 6, 14, 10, 8);
        assertEquals(32.0, armor3, 0.0001);

        double kb4 = AnimeItemFactory.distributeKb(0.30, EquipmentSlot.HEAD, true)
                + AnimeItemFactory.distributeKb(0.30, EquipmentSlot.CHEST, true)
                + AnimeItemFactory.distributeKb(0.30, EquipmentSlot.LEGS, true)
                + AnimeItemFactory.distributeKb(0.30, EquipmentSlot.FEET, true);
        assertEquals(0.30, kb4, 0.0001);

        double kb3 = AnimeItemFactory.distributeKb(0.30, EquipmentSlot.CHEST, false)
                + AnimeItemFactory.distributeKb(0.30, EquipmentSlot.LEGS, false)
                + AnimeItemFactory.distributeKb(0.30, EquipmentSlot.FEET, false);
        assertEquals(0.30, kb3, 0.0001);

        double free4 = AnimeItemFactory.distributeInt(15, EquipmentSlot.HEAD, true, 3, 5, 4, 3, 6, 5, 4)
                + AnimeItemFactory.distributeInt(15, EquipmentSlot.CHEST, true, 3, 5, 4, 3, 6, 5, 4)
                + AnimeItemFactory.distributeInt(15, EquipmentSlot.LEGS, true, 3, 5, 4, 3, 6, 5, 4)
                + AnimeItemFactory.distributeInt(15, EquipmentSlot.FEET, true, 3, 5, 4, 3, 6, 5, 4);
        assertEquals(15.0, free4, 0.0001);

        assertEquals(240, AnimeItemFactory.ironDurability(EquipmentSlot.CHEST));
    }

    @Test
    void bareHandRequirementMatchesGojoAndSaitamaOnly() {
        for (AnimeSetType set : AnimeSetType.values()) {
            boolean expected = set == AnimeSetType.GOJO
                    || set == AnimeSetType.GOJO_SHINJUKU
                    || set == AnimeSetType.SAITAMA;
            assertEquals(expected, set.isBareHandOnly(), "Bare-hand flag mismatch for " + set.getId());
        }
    }

    @Test
    void sixteenTagsCoverSlots120To135WithoutDuplicates() {
        assertEquals(16, AnimeTag.values().length);
        Set<Integer> orders = new HashSet<>();
        Set<String> ids = new HashSet<>();
        for (AnimeTag tag : AnimeTag.values()) {
            assertTrue(tag.getSlotOrder() >= 120 && tag.getSlotOrder() <= 135);
            assertTrue(orders.add(tag.getSlotOrder()));
            assertTrue(ids.add(tag.getId()));
        }
    }

    @Test
    void infinitySwordHasFourPureVietnameseModes() {
        assertEquals(4, AnimeItemFactory.SWORD_MODES.length);
        for (String mode : AnimeItemFactory.SWORD_MODES) {
            assertFalse(mode.contains("("), "No parenthetical English allowed: " + mode);
        }
    }
}
