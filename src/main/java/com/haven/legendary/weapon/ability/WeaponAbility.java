package com.haven.legendary.weapon.ability;

import java.util.List;

public interface WeaponAbility {
    String type();

    String name();

    /** Description lines from weapons.yml (placeholders already unresolved). */
    List<String> description();

    double damage();

    double range();

    int maxTargets();

    double cooldownSeconds();

    /** @return true if the ability was executed (cooldown stays), false to refund. */
    boolean cast(AbilityContext ctx);
}
