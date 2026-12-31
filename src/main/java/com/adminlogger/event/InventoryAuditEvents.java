package com.adminlogger.event;

import com.adminlogger.config.AdminLoggerConfig;
import com.adminlogger.i18n.LanguageService;
import com.adminlogger.logging.AuditService;
import com.adminlogger.util.MinecraftFormatters;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

public class InventoryAuditEvents {
    private final LanguageService languageService;
    private final AuditService auditService;

    public InventoryAuditEvents(LanguageService languageService, AuditService auditService) {
        this.languageService = languageService;
        this.auditService = auditService;
    }

    // LOWEST: mods that cancel the death run first, and the items have not been dropped yet.
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onPlayerDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof Player player && MinecraftFormatters.isServerSide(player.level())) {
            logInventory(player, "inventory.death");
        }
    }

    @SubscribeEvent
    public void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        logInventory(event.getEntity(), "inventory.logout");
    }

    private void logInventory(Player player, String languageKey) {
        if (!AdminLoggerConfig.LOG_INVENTORY.get()) {
            return;
        }

        String items = MinecraftFormatters.itemTotals(player.getInventory());
        auditService.log(
                player,
                languageService.message(
                        languageKey,
                        MinecraftFormatters.playerName(player),
                        MinecraftFormatters.entityPosition(player),
                        items.isEmpty() ? languageService.message("inventory.empty") : items
                ),
                "inventory"
        );
    }
}
