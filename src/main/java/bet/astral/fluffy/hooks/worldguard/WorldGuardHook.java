package bet.astral.fluffy.hooks.worldguard;

import bet.astral.fluffy.FluffyCombat;
import bet.astral.fluffy.hooks.Hook;
import bet.astral.fluffy.hooks.HookState;
import bet.astral.fluffy.hooks.worldguard.messenger.WGReceiverConverter;
import bet.astral.fluffy.hooks.worldguard.session.FluffyWGHandlers;
import bet.astral.fluffy.manager.RegionManager;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.bukkit.WorldGuardPlugin;
import lombok.Getter;
import org.bukkit.OfflinePlayer;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class WorldGuardHook implements Hook {
    private final WorldGuardPlugin worldGuardPlugin;
    @Getter
    private final WorldGuard worldGuard;
    private final Class<?> hookClass;
    private final FluffyCombat fluffy;
    private HookState hookState;

    public WorldGuardHook(@NotNull FluffyCombat fluffyCombat, @Nullable WorldGuardPlugin hook, @Nullable Class<?> clazz, @NotNull HookState state) {
        this.fluffy = fluffyCombat;
        this.hookState = state;
        this.worldGuardPlugin = hook;
        this.worldGuard = WorldGuard.getInstance();
        this.hookClass = clazz;
    }

    public void onLoad(){
        if (worldGuard != null) {
            FluffyWGFlags.register(this);

            RegionManager regionManager = new WGRegionManager(fluffy, this);
            fluffy.setRegionManager(regionManager);
        }
    }

    @Override
    public void tryFixState() {
        if (worldGuard != null){
            hookState = HookState.HOOKED;
        }
    }

    public void onEnable(){
        worldGuard.getPlatform().getSessionManager()
                .registerHandler(FluffyWGHandlers.COMBAT_ENTRY_HANDLER_FACTORY, null);

        fluffy.getMessenger().registerReceiverConverter(new WGReceiverConverter());

        if (fluffy.getRegionManager() != null) {
            fluffy.getRegionManager().onEnable();
        }
    }

    @Override
    public void onCombatBegin(Player player, OfflinePlayer player2) {

    }

    @Override
    public void onCombatEnd(Player player, OfflinePlayer player2) {

    }

    @Override
    public void onCombatUpdate(Player player, OfflinePlayer player2) {

    }

    @Override
    public void onCombatBegin(Player player, Block player2) {

    }

    @Override
    public void onCombatEnd(Player player, Block player2) {

    }

    @Override
    public void onCombatUpdate(Player player, Block player2) {

    }


    @Override
    public FluffyCombat main() {
        return fluffy;
    }

    @Override
    public WorldGuardPlugin hookPlugin() {
        return worldGuardPlugin;
    }

    @Override
    public Class<?> hookPluginClass() {
        return hookClass;
    }

    @Override
    public HookState state() {
        return hookState;
    }
}