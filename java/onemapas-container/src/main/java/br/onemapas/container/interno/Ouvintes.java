package br.onemapas.container.interno;

import br.onemapas.container.OneMapasContainer;
import br.onemapas.container.api.Raca;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerGameModeChangeEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;

/** Eventos do Container que ligam os mods de raca ao jogo. */
public final class Ouvintes implements Listener {

    private final OneMapasContainer pl;

    public Ouvintes(OneMapasContainer pl) { this.pl = pl; }

    @EventHandler
    public void aoEntrar(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        pl.aplicarAtributos(p);
        if (pl.racaDe(p).isEmpty() && !pl.racas().isEmpty() && pl.getConfig().getBoolean("abrir-menu-ao-entrar", true)) {
            pl.getServer().getScheduler().runTaskLater(pl, () -> {
                if (p.isOnline() && pl.racaDe(p).isEmpty()) {
                    p.sendMessage(Component.text("Bem-vindo! Escolha sua raca (One Mapas). Use /raca a qualquer momento.", NamedTextColor.GOLD));
                    MenuRacas.abrir(pl, p);
                }
            }, 40L);
        }
    }

    @EventHandler
    public void aoSair(PlayerQuitEvent e) { pl.limparCooldown(e.getPlayer().getUniqueId()); }

    @EventHandler
    public void aoRenascer(PlayerRespawnEvent e) {
        Player p = e.getPlayer();
        // ao morrer, volta a forma normal
        if (pl.transformado(p)) pl.transformar(p, false, true);
        pl.getServer().getScheduler().runTask(pl, () -> pl.aplicarAtributos(p));
    }

    @EventHandler
    public void aoTrocarMundo(PlayerChangedWorldEvent e) { pl.aplicarAtributos(e.getPlayer()); }

    @EventHandler
    public void aoTrocarModo(PlayerGameModeChangeEvent e) {
        pl.getServer().getScheduler().runTask(pl, () -> pl.aplicarAtributos(e.getPlayer()));
    }

    /** Agachado + F (trocar de mao): sem raca = abre o menu para escolher; com raca = transformar. */
    @EventHandler(ignoreCancelled = true)
    public void aoTrocarMao(PlayerSwapHandItemsEvent e) {
        Player p = e.getPlayer();
        if (!p.isSneaking()) return;
        e.setCancelled(true);
        if (pl.racaDe(p).isEmpty()) {
            MenuRacas.abrir(pl, p);
        } else {
            pl.transformar(p, !pl.transformado(p), false);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void aoCausarDano(EntityDamageByEntityEvent e) {
        Player atacante = null;
        Entity d = e.getDamager();
        if (d instanceof Player p) atacante = p;
        else if (d instanceof Projectile pr && pr.getShooter() instanceof Player p) atacante = p;
        if (atacante == null) return;
        Raca r = pl.racaDe(atacante).orElse(null);
        if (r == null) return;
        double dano = r.danoCausado(atacante, e.getEntity(), e.getDamage(), pl.transformado(atacante));
        // rivalidade entre racas (interligacao entre os mods)
        if (e.getEntity() instanceof Player vitima) {
            Raca rv = pl.racaDe(vitima).orElse(null);
            if (rv != null && r.inimigos().contains(rv.id())) {
                dano *= pl.getConfig().getDouble("multiplicador-rivalidade", 1.25);
            }
        }
        e.setDamage(Math.max(0, dano));
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void aoReceberDano(EntityDamageEvent e) {
        if (!(e.getEntity() instanceof Player p)) return;
        Raca r = pl.racaDe(p).orElse(null);
        if (r == null) return;
        double dano = r.danoRecebido(p, e, e.getDamage(), pl.transformado(p));
        if (dano <= 0) e.setCancelled(true);
        else e.setDamage(dano);
    }

    @EventHandler(ignoreCancelled = true)
    public void aoQuebrar(BlockBreakEvent e) {
        Player p = e.getPlayer();
        pl.racaDe(p).ifPresent(r -> r.aoQuebrarBloco(p, e, pl.transformado(p)));
    }

    @EventHandler(ignoreCancelled = true)
    public void aoAtirar(EntityShootBowEvent e) {
        if (!(e.getEntity() instanceof Player p)) return;
        pl.racaDe(p).ifPresent(r -> r.aoAtirar(p, e, pl.transformado(p)));
    }
}
