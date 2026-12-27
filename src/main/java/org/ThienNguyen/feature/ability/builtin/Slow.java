package org.ThienNguyen.feature.ability.builtin;

import org.ThienNguyen.feature.ability.IAbility;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public class Slow implements IAbility {
    @Override
    public String getName() {
        return "SLOWNESS";
    }
    @Override
    public void execute(Player attacker, LivingEntity target, int level, double baseDamage) {
        if (target == null || target.isDead()) return;
        target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, level * 20 * 2, level));
    }
}
