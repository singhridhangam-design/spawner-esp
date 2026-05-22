package com.spawnertracker;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SpawnerEspMod implements ModInitializer {

    public static final String MOD_ID = "spawnertracker";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    // This NBT key is written onto every player-placed spawner block entity.
    // Natural dungeon/structure spawners are never tagged.
    public static final String PLAYER_PLACED_KEY = "PlayerPlaced";
    public static final String PLACED_BY_KEY     = "PlacedBy";

    @Override
    public void onInitialize() {
        LOGGER.info("[SpawnerESP] Mod loaded. No OP required.");
    }
}
