package com.haven.legendary.weapon;

/** A verified legendary item: definition + level + serial. Only created after the signature check passed. */
public record WeaponInstance(LegendaryWeapon weapon, int level, String serial) {}
