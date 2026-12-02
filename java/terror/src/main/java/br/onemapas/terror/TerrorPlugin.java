package br.onemapas.terror;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import br.onemapas.container.OneMapasContainer;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Enderman;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityTargetEvent;
import org.bukkit.event.player.PlayerBedEnterEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;

/**
 * One Mapas - Terror.
 *
 * Regras de seguranca (para nunca "bugar" o jogo):
 * - NAO altera blocos, NAO tira itens, NAO causa dano, NAO expulsa ninguem.
 * - Tudo roda a cada 2 segundos, com no maximo 1 Vulto por jogador, que some em ate 12 s.
 * - Cada passo e protegido por try/catch: um erro e registrado no console e o servidor segue normal.
 * - Vultos que sobrarem (queda de energia, reinicio) sao apagados ao ligar e ao desligar o plugin.
 * - Cada jogador pode desligar para si com /terror off.
 */
public final class TerrorPlugin extends JavaPlugin implements Listener {

    private static final String TAG_VULTO = "omomc_vulto";
    private static final long VULTO_MS = 12_000L;

    private final Map<UUID, Double> medo = new HashMap<>();
    private final Map<UUID, Long> proximoEvento = new HashMap<>();
    private final Map<UUID, BossBar> barras = new HashMap<>();
    private final Map<UUID, Vulto> vultos = new HashMap<>();
    private NamespacedKey chaveDesligado;
    private boolean avisouErro;

    private record Vulto(Entity entidade, long expira, long nasceu) { }

    private static final String[] SUSSURROS = {
            "...voce nao esta sozinho...",
            "...atras de voce...",
            "...ele esta olhando...",
            "...nao apague a luz...",
            "...ouviu isso?...",
            "...a escuridao lembra do seu nome...",
            "...volte para a luz...",
            "...quantos passos ate a porta?...",
    };

    private static final String[] SONS = {
            "ambient.cave", "block.wooden_door.close", "block.wooden_door.open", "block.chest.open",
            "entity.enderman.stare", "entity.zombie.ambient", "entity.ghast.ambient", "block.gravel.step",
    };

    @Override
    public void onEnable() {
        saveDefaultConfig();
        chaveDesligado = new NamespacedKey(this, "terror_desligado");
        getServer().getPluginManager().registerEvents(this, this);
        limparVultosPerdidos();
        getServer().getScheduler().runTaskTimer(this, this::tick, 40L, 40L);       // 2 s
        getServer().getScheduler().runTaskTimer(this, this::tickVultos, 10L, 10L); // 0,5 s
        getLogger().info("One Mapas Terror ativo (intensidade " + intensidade() + ").");
    }

    @Override
    public void onDisable() {
        for (Vulto v : vultos.values()) remover(v.entidade());
        vultos.clear();
        limparVultosPerdidos();
        for (Map.Entry<UUID, BossBar> e : barras.entrySet()) {
            Player p = Bukkit.getPlayer(e.getKey());
            if (p != null) p.hideBossBar(e.getValue());
        }
        barras.clear();
    }

    // ---------------- seguranca ----------------

    private void limparVultosPerdidos() {
        for (World w : Bukkit.getWorlds()) {
            for (Entity e : w.getEntitiesByClass(Enderman.class)) {
                if (e.getScoreboardTags().contains(TAG_VULTO)) e.remove();
            }
        }
    }

    private void erro(String onde, Throwable t) {
        if (!avisouErro) {
            avisouErro = true;
            getLogger().warning("Erro ignorado em " + onde + " (o jogo continua normal): " + t);
        }
    }

    private static void remover(Entity e) {
        if (e != null && e.isValid()) e.remove();
    }

    private double intensidade() {
        if (!getConfig().getBoolean("ativado", true)) return 0;
        return Math.max(0, Math.min(3, getConfig().getDouble("intensidade", 1.0)));
    }

    private boolean desligadoPara(Player p) {
        return p.getPersistentDataContainer().has(chaveDesligado, PersistentDataType.BYTE);
    }

    /** Racas do Container sentem medo diferente. */
    private static double multRaca(Player p) {
        try {
            return OneMapasContainer.api().racaDe(p).map(r -> switch (r.id()) {
                case "deus" -> 0.0;
                case "vampiro", "lobisomem" -> 0.5;
                case "orc" -> 0.7;
                case "anao" -> 0.8;
                case "fada" -> 1.2;
                default -> 1.0;
            }).orElse(1.0);
        } catch (Throwable t) {
            return 1.0;
        }
    }

    // ---------------- ciclo principal ----------------

    private void tick() {
        double inten = intensidade();
        for (Player p : Bukkit.getOnlinePlayers()) {
            try {
                processar(p, inten);
            } catch (Throwable t) {
                erro("tick", t);
            }
        }
    }

    private void processar(Player p, double inten) {
        UUID id = p.getUniqueId();
        boolean imune = inten <= 0 || desligadoPara(p) || p.isDead()
                || p.getGameMode() == GameMode.CREATIVE || p.getGameMode() == GameMode.SPECTATOR;
        double m = medo.getOrDefault(id, 0.0);
        if (imune) {
            medo.put(id, 0.0);
            esconderBarra(p);
            return;
        }

        Block b = p.getLocation().getBlock();
        int luz = b.getLightLevel();
        boolean caverna = p.getLocation().getY() < 50 && b.getLightFromSky() == 0;
        long t = p.getWorld().getTime();
        boolean noite = p.getWorld().getEnvironment() == World.Environment.NORMAL && t >= 13000 && t <= 23000;
        boolean acompanhado = false;
        for (Player o : p.getWorld().getPlayers()) {
            if (o != p && o.getLocation().distanceSquared(p.getLocation()) < 16 * 16) { acompanhado = true; break; }
        }

        double sobe = 0;
        if (luz <= 3) sobe += 2.0;
        else if (luz <= 7) sobe += 0.6;
        if (caverna) sobe += 1.0;
        if (noite) sobe += 0.5;
        if (p.getWorld().getEnvironment() == World.Environment.NETHER) sobe += 0.4;
        double desce = 0;
        if (luz >= 10) desce += 2.5;
        if (acompanhado) desce += 1.5;

        m += sobe * inten * multRaca(p) - desce;
        m = Math.max(0, Math.min(100, m));
        medo.put(id, m);
        atualizarBarra(p, m);

        // batida do coracao com muito medo
        if (m >= 75) p.playSound(p.getLocation(), "entity.warden.heartbeat", 0.7f, 1f);

        long agora = System.currentTimeMillis();
        long prox = proximoEvento.getOrDefault(id, agora + 30_000L);
        proximoEvento.putIfAbsent(id, prox);
        if (m < 25 || agora < prox) return;
        if (ThreadLocalRandom.current().nextDouble() > m / 100.0) return;

        evento(p, m);
        long espera = (long) ((40_000L + ThreadLocalRandom.current().nextLong(50_000L)) / Math.max(0.5, inten));
        proximoEvento.put(id, agora + espera);
    }

    private void evento(Player p, double m) {
        List<Runnable> opcoes = new ArrayList<>();
        opcoes.add(() -> somAtras(p));
        opcoes.add(() -> passos(p));
        if (m >= 40) opcoes.add(() -> sussurro(p));
        if (m >= 50) opcoes.add(() -> escuridao(p));
        if (m >= 60 && getConfig().getBoolean("vulto", true) && !vultos.containsKey(p.getUniqueId())) {
            opcoes.add(() -> vulto(p));
            opcoes.add(() -> vulto(p));
        }
        opcoes.get(ThreadLocalRandom.current().nextInt(opcoes.size())).run();
    }

    // ---------------- sustos (todos so para o proprio jogador) ----------------

    private Location atras(Player p, double dist) {
        Vector dir = p.getLocation().getDirection().setY(0);
        if (dir.lengthSquared() < 0.01) dir = new Vector(0, 0, 1);
        return p.getLocation().add(dir.normalize().multiply(-dist));
    }

    private void somAtras(Player p) {
        String s = SONS[ThreadLocalRandom.current().nextInt(SONS.length)];
        p.playSound(atras(p, 4), s, 1f, 0.7f + ThreadLocalRandom.current().nextFloat() * 0.3f);
    }

    private void passos(Player p) {
        for (int i = 0; i < 4; i++) {
            final int n = i;
            getServer().getScheduler().runTaskLater(this, () -> {
                if (p.isOnline()) p.playSound(atras(p, 5 - n), "block.gravel.step", 0.8f, 0.8f);
            }, i * 8L);
        }
    }

    private void sussurro(Player p) {
        String s = SUSSURROS[ThreadLocalRandom.current().nextInt(SUSSURROS.length)];
        p.sendMessage(Component.text(s, NamedTextColor.DARK_GRAY).decorate(TextDecoration.ITALIC));
        p.playSound(atras(p, 1.5), "ambient.cave", 0.6f, 1.6f);
    }

    private void escuridao(Player p) {
        p.addPotionEffect(new PotionEffect(PotionEffectType.DARKNESS, 100, 0, false, false, false));
        p.playSound(p.getLocation(), "entity.warden.nearby_close", 0.8f, 0.8f);
    }

    private void vulto(Player p) {
        Location base = atras(p, 14 + ThreadLocalRandom.current().nextInt(5));
        Location lugar = chao(base);
        if (lugar == null) { somAtras(p); return; }
        Vector olhar = p.getEyeLocation().toVector().subtract(lugar.toVector());
        lugar.setDirection(olhar);
        Enderman e = p.getWorld().spawn(lugar, Enderman.class, en -> {
            en.addScoreboardTag(TAG_VULTO);
            en.setAI(false);
            en.setSilent(true);
            en.setInvulnerable(true);
            en.setPersistent(false);
            en.setRemoveWhenFarAway(true);
            en.setCanPickupItems(false);
            en.setGravity(false);
            en.setCollidable(false);
        });
        // so quem esta com medo ve o Vulto
        for (Player o : Bukkit.getOnlinePlayers()) if (o != p) o.hideEntity(this, e);
        long agora = System.currentTimeMillis();
        vultos.put(p.getUniqueId(), new Vulto(e, agora + VULTO_MS, agora));
        p.playSound(lugar, "entity.enderman.stare", 0.4f, 0.5f);
    }

    /** Procura chao firme com 3 blocos de ar em cima (sem mexer em nada). */
    private static Location chao(Location l) {
        World w = l.getWorld();
        int x = l.getBlockX(), z = l.getBlockZ();
        int y0 = l.getBlockY();
        for (int dy = 4; dy >= -6; dy--) {
            int y = y0 + dy;
            if (y <= w.getMinHeight() + 1 || y + 3 >= w.getMaxHeight()) continue;
            Block piso = w.getBlockAt(x, y - 1, z);
            if (piso.getType().isSolid() && w.getBlockAt(x, y, z).isPassable() && !w.getBlockAt(x, y, z).isLiquid()
                    && w.getBlockAt(x, y + 1, z).isPassable() && w.getBlockAt(x, y + 2, z).isPassable()) {
                return new Location(w, x + 0.5, y, z + 0.5);
            }
        }
        return null;
    }

    /** O Vulto some quando voce olha para ele, chega perto, ou depois de 12 s. */
    private void tickVultos() {
        long agora = System.currentTimeMillis();
        Iterator<Map.Entry<UUID, Vulto>> it = vultos.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Vulto> en = it.next();
            Vulto v = en.getValue();
            try {
                Player p = Bukkit.getPlayer(en.getKey());
                Entity e = v.entidade();
                boolean some = p == null || !p.isOnline() || e == null || !e.isValid() || agora > v.expira()
                        || e.getWorld() != p.getWorld();
                if (!some) {
                    Vector ate = e.getLocation().add(0, 2.4, 0).toVector().subtract(p.getEyeLocation().toVector());
                    double dist = ate.length();
                    double olhando = p.getEyeLocation().getDirection().normalize().dot(ate.normalize());
                    some = dist < 6 || (agora - v.nasceu() > 1000 && olhando > 0.97);
                    if (some) {
                        p.spawnParticle(Particle.LARGE_SMOKE, e.getLocation().add(0, 1.5, 0), 25, 0.3, 0.8, 0.3, 0.02);
                        p.playSound(e.getLocation(), "entity.enderman.teleport", 0.8f, 0.5f);
                        if (dist < 6) {
                            p.showTitle(Title.title(Component.text(""), Component.text("...", NamedTextColor.DARK_RED)));
                        }
                    }
                }
                if (some) {
                    remover(e);
                    it.remove();
                }
            } catch (Throwable t) {
                remover(v.entidade());
                it.remove();
                erro("vulto", t);
            }
        }
    }

    // ---------------- barra de medo ----------------

    private void atualizarBarra(Player p, double m) {
        if (!getConfig().getBoolean("mostrar-barra", true) || m < 10) {
            esconderBarra(p);
            return;
        }
        BossBar bar = barras.computeIfAbsent(p.getUniqueId(), k -> {
            BossBar b = BossBar.bossBar(Component.text("Medo", NamedTextColor.DARK_PURPLE), 0f,
                    BossBar.Color.PURPLE, BossBar.Overlay.NOTCHED_10);
            p.showBossBar(b);
            return b;
        });
        bar.progress((float) Math.max(0, Math.min(1, m / 100.0)));
        bar.color(m >= 75 ? BossBar.Color.RED : BossBar.Color.PURPLE);
    }

    private void esconderBarra(Player p) {
        BossBar b = barras.remove(p.getUniqueId());
        if (b != null) p.hideBossBar(b);
    }

    // ---------------- eventos ----------------

    @EventHandler
    public void aoSair(PlayerQuitEvent e) {
        UUID id = e.getPlayer().getUniqueId();
        Vulto v = vultos.remove(id);
        if (v != null) remover(v.entidade());
        barras.remove(id);
        medo.remove(id);
        proximoEvento.remove(id);
    }

    @EventHandler
    public void aoRenascer(PlayerRespawnEvent e) { medo.put(e.getPlayer().getUniqueId(), 0.0); }

    @EventHandler
    public void aoDeitar(PlayerBedEnterEvent e) { medo.put(e.getPlayer().getUniqueId(), 0.0); }

    /** Garantias extras: o Vulto nunca ataca nem leva dano. */
    @EventHandler(ignoreCancelled = true)
    public void vultoNaoAtaca(EntityTargetEvent e) {
        if (e.getEntity().getScoreboardTags().contains(TAG_VULTO)) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void vultoNaoApanha(EntityDamageEvent e) {
        if (e.getEntity().getScoreboardTags().contains(TAG_VULTO)) e.setCancelled(true);
    }

    // ---------------- comando ----------------

    @Override
    public boolean onCommand(@NotNull CommandSender s, @NotNull Command c, @NotNull String l, String @NotNull [] a) {
        String sub = a.length == 0 ? "status" : a[0].toLowerCase();
        if (sub.equals("intensidade")) {
            if (!s.hasPermission("onemapas.terror.admin")) { s.sendMessage(Component.text("Sem permissao.", NamedTextColor.RED)); return true; }
            if (a.length < 2) { s.sendMessage(Component.text("Intensidade atual: " + intensidade(), NamedTextColor.GRAY)); return true; }
            try {
                double v = Math.max(0, Math.min(3, Double.parseDouble(a[1].replace(',', '.'))));
                getConfig().set("intensidade", v);
                saveConfig();
                s.sendMessage(Component.text("Intensidade do terror: " + v, NamedTextColor.DARK_PURPLE));
            } catch (NumberFormatException ex) {
                s.sendMessage(Component.text("Use um numero de 0 a 3.", NamedTextColor.RED));
            }
            return true;
        }
        if (!(s instanceof Player p)) { s.sendMessage("Use: /terror intensidade <0-3>"); return true; }
        switch (sub) {
            case "off" -> {
                p.getPersistentDataContainer().set(chaveDesligado, PersistentDataType.BYTE, (byte) 1);
                Vulto v = vultos.remove(p.getUniqueId());
                if (v != null) remover(v.entidade());
                esconderBarra(p);
                p.sendMessage(Component.text("Terror desligado para voce.", NamedTextColor.GRAY));
            }
            case "on" -> {
                p.getPersistentDataContainer().remove(chaveDesligado);
                p.sendMessage(Component.text("Terror ligado... boa sorte.", NamedTextColor.DARK_PURPLE));
            }
            default -> p.sendMessage(Component.text("Terror: " + (desligadoPara(p) ? "desligado" : "ligado")
                    + " | Medo: " + Math.round(medo.getOrDefault(p.getUniqueId(), 0.0)) + "%"
                    + " | Intensidade: " + intensidade(), NamedTextColor.DARK_PURPLE));
        }
        return true;
    }
}
