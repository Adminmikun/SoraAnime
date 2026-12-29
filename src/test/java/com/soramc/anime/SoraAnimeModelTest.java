package com.soramc.anime;

import com.soramc.anime.model.AnimeSetType;
import com.soramc.anime.model.AnimeTag;
import com.soramc.anime.model.NarutoWeaponType;
import org.bukkit.inventory.EquipmentSlot;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class SoraAnimeModelTest {

    @Test
    void allElevenArmorSetsAndSixNarutoWeaponsHaveUniqueIdsAndCmds() {
        assertEquals(11, AnimeSetType.values().length);
        assertEquals(6, NarutoWeaponType.values().length);

        Set<String> ids = new HashSet<>();
        Set<Integer> cmds = new HashSet<>();

        for (AnimeSetType set : AnimeSetType.values()) {
            assertTrue(ids.add(set.getId()), "Duplicate armor set id: " + set.getId());
            for (EquipmentSlot slot : set.getSlots()) {
                int cmd = set.getCustomModelData(slot);
                assertTrue(cmd > 0, "Missing CMD for " + set.getId() + " " + slot);
                assertTrue(cmds.add(cmd), "Duplicate CMD: " + cmd);
            }
        }
        for (NarutoWeaponType w : NarutoWeaponType.values()) {
            assertTrue(ids.add(w.getId()), "Duplicate weapon id: " + w.getId());
            assertTrue(cmds.add(w.getCustomModelData()), "Duplicate weapon CMD: " + w.getCustomModelData());
        }
        // 41 armor pieces (8 four-piece + 3 three-piece) + 6 weapons = 47 unique CMDs
        assertEquals(47, cmds.size());
    }

    @Test
    void allSixteenDeluxeTagsHaveUniqueSlots120To135() {
        assertEquals(16, AnimeTag.values().length);
        Set<Integer> slots = new HashSet<>();
        for (AnimeTag tag : AnimeTag.values()) {
            assertTrue(tag.getSlotOrder() >= 120 && tag.getSlotOrder() <= 135);
            assertTrue(slots.add(tag.getSlotOrder()));
        }
    }
}
