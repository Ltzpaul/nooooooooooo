package com.haven.legendary.spawner;

import org.bukkit.entity.EntityType;

/** A type plus a LONG stack count. */
public record SpawnerStack(EntityType type, long count) {}
