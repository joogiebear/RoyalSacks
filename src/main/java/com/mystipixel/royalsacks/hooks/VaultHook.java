package com.mystipixel.royalsacks.hooks;

import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

/** The Vault economy that sack tiers are paid in. Main thread. */
public final class VaultHook {

    private Economy economy;

    public boolean setup() {
        if (!Bukkit.getPluginManager().isPluginEnabled("Vault")) {
            return false;
        }
        RegisteredServiceProvider<Economy> rsp = Bukkit.getServicesManager().getRegistration(Economy.class);
        announce(rsp);
        this.economy = rsp == null ? null : rsp.getProvider();
        return economy != null;
    }

    /**
     * Vault's current provider. Looked up on every call, so an economy that registers or is replaced
     * after startup is used at once; the last one found is kept if Vault briefly has none.
     */
    private Economy economy() {
        // Vault is optional here: without it, Economy.class can't even be loaded
        if (economy == null && !Bukkit.getPluginManager().isPluginEnabled("Vault")) {
            return null;
        }
        RegisteredServiceProvider<Economy> rsp = Bukkit.getServicesManager().getRegistration(Economy.class);
        announce(rsp);
        if (rsp != null && rsp.getProvider() != null) {
            economy = rsp.getProvider();
        }
        return economy;
    }

    public boolean isReady() {
        return economy() != null;
    }

    public boolean has(OfflinePlayer player, double amount) {
        return economy().has(player, amount);
    }

    public boolean withdraw(OfflinePlayer player, double amount) {
        return economy().withdrawPlayer(player, amount).transactionSuccess();
    }

    /**
     * Take money and return the economy it came from, or null if it was refused. Hand that economy to
     * {@link #refund} so a later refund goes back to the same place even if Vault's provider changed.
     */
    public Economy take(OfflinePlayer player, double amount) {
        Economy current = economy();
        return current != null && current.withdrawPlayer(player, amount).transactionSuccess() ? current : null;
    }

    /** Pay back money that {@link #take} took, to the same economy. */
    public boolean refund(Economy from, OfflinePlayer player, double amount) {
        return from.depositPlayer(player, amount).transactionSuccess();
    }

    public boolean deposit(OfflinePlayer player, double amount) {
        return economy().depositPlayer(player, amount).transactionSuccess();
    }

    public String format(double amount) {
        return economy() == null ? String.format("%,.0f", amount) : economy().format(amount);
    }

    // the economy last named in the log, so a provider is announced once and again only when it changes
    private Economy announced;

    private void announce(RegisteredServiceProvider<Economy> rsp) {
        Economy found = rsp == null ? null : rsp.getProvider();
        if (found != null && found != announced) {
            announced = found;
            JavaPlugin.getProvidingPlugin(getClass()).getLogger()
                    .info("Using Vault economy '" + found.getName() + "' from " + rsp.getPlugin().getName() + ".");
        }
    }
}
