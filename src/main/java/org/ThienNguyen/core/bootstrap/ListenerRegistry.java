package org.ThienNguyen.core.bootstrap;

import org.ThienNguyen.Main;
import org.ThienNguyen.feature.ability.AbilityBlockListener;
import org.ThienNguyen.feature.combat.CombatCacheListener;
import org.ThienNguyen.feature.combat.CombatDamageListener;
import org.ThienNguyen.feature.consumable.ConsumeManager;
import org.ThienNguyen.feature.durability.DurabilityListener;
import org.ThienNguyen.feature.effect.EffectResistanceListener;
import org.ThienNguyen.feature.evolution.EvolutionListener;
import org.ThienNguyen.feature.experience.ExperienceListener;
import org.ThienNguyen.feature.gem.GemInsertListener;
import org.ThienNguyen.feature.gem.GemRemovalListener;
import org.ThienNguyen.feature.gem.SocketDrillListener;
import org.ThienNguyen.feature.jewelry.JewelryManager;
import org.ThienNguyen.feature.loot.MobDrop;
import org.ThienNguyen.feature.passive.PotionZoneImpactListener;
import org.ThienNguyen.feature.passive.ProjectileShotDamageListener;
import org.ThienNguyen.feature.passive.editor.gui.EditorGuiListener;
import org.ThienNguyen.feature.passive.trigger.PassiveBlockBreakListener;
import org.ThienNguyen.feature.passive.trigger.PassiveCacheListener;
import org.ThienNguyen.feature.passive.trigger.PassiveDeathListener;
import org.ThienNguyen.feature.skill.CooldownReductionListener;
import org.ThienNguyen.feature.skill.SkillTriggerListener;
import org.ThienNguyen.feature.station.StationListener;
import org.ThienNguyen.feature.stats.StatsListener;
import org.ThienNguyen.feature.upgrade.UpgradeMenu;
import org.ThienNguyen.ui.GUIListener;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;

public final class ListenerRegistry {
    private final Main plugin;

    public ListenerRegistry(Main plugin) {
        this.plugin = plugin;
    }

    public void registerAll() {
        GUIListener.init(plugin);
        register(new org.ThienNguyen.ui.MenuView.Events());
        register(new PotionZoneImpactListener());
        register(new ProjectileShotDamageListener());
        register(new JewelryManager(null));
        register(new StationListener(plugin, plugin.getStationDatabase()));
        register(new EvolutionListener());
        register(new DurabilityListener());

        register(new CombatCacheListener());
        register(new StatsListener());
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            JewelryManager.loadDataToCache(player);
            CombatCacheListener.refreshCache(player);
        }

        register(new PassiveBlockBreakListener());
        register(new PassiveDeathListener());
        register(new PassiveCacheListener());
        EditorGuiListener.register(plugin);

        register(new EffectResistanceListener());
        register(new AbilityBlockListener());
        register(new org.ThienNguyen.feature.roll.Identification(plugin));
        register(new ConsumeManager());
        register(new MobDrop());
        register(new UpgradeMenu.Events());
        register(new org.ThienNguyen.feature.roll.RollMenu.Events());
        register(new SocketDrillListener());
        register(new GemRemovalListener());
        register(new org.ThienNguyen.feature.gem.SocketRemoval());
        register(new GemInsertListener());
        register(new SkillTriggerListener());
        register(new ExperienceListener());
        register(new CombatDamageListener());
        CooldownReductionListener.register();
    }

    private void register(Listener listener) {
        plugin.getServer().getPluginManager().registerEvents(listener, plugin);
    }
}
