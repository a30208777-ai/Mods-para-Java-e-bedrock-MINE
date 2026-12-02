package br.onemapas.terror;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import br.onemapas.container.api.Raca;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.title.Title;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.Lidded;
import org.bukkit.block.Sign;
import org.bukkit.block.TileState;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Lightable;
import org.bukkit.block.data.Openable;
import org.bukkit.block.sign.Side;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Enderman;
import org.bukkit.entity.Player;
import org.bukkit.entity.ThrownPotion;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

/**
 * O Vulto ativo: persegue, ataca e mexe no mundo.
 *
 * Pode: andar e perseguir, atacar, se teletransportar, apagar tochas/velas/fogueiras, abrir e fechar
 * portas/alcapoes/portoes, abrir baus, quebrar blocos, deixar placas com mensagens, por teias,
 * atirar flechas e pocoes, arrancar o item da sua mao, embaralhar sua hotbar e chamar raios (so visual).
 *
 * Travas para nao travar/fechar o jogo:
 * - 1 acao a cada 2-5 s e no maximo {@code limite-acoes-mundo} mudancas no mundo por aparicao.
 * - Sem fogo, sem explosao, nao mexe em blocos inquebraveis (bedrock, portal...) nem em blocos com
 *   inventario (baus, fornalhas...), entao nenhum item e destruido: o que ele quebra ou arranca cai no chao.
 * - Tudo perto do jogador (raio de 8 blocos), so em chunks ja carregados.
 */
final class VultoAtivo {

    static final String TAG = "omomc_vulto";

    final Enderman e;
    final Player alvo;
    final long expira;
    final long nasceu;
    long proximaAcao;
    int mudancas;

    private static final String[] PLACAS = {
            "ESTOU AQUI", "OLHE PARA TRAS", "NAO DURMA", "VOCE ME VIU?", "EU VI VOCE", "FUJA", "...",
    };

    private VultoAtivo(Enderman e, Player alvo, long duracaoMs) {
        this.e = e;
        this.alvo = alvo;
        this.nasceu = System.currentTimeMillis();
        this.expira = nasceu + duracaoMs;
        this.proximaAcao = nasceu + 3000;
    }

    static VultoAtivo criar(TerrorPlugin pl, Player p, Location lugar) {
        double vida = pl.getConfig().getDouble("vulto-vida", 60);
        double dano = pl.getConfig().getDouble("vulto-dano", 6);
        Enderman en = p.getWorld().spawn(lugar, Enderman.class, x -> {
            x.addScoreboardTag(TAG);
            x.setPersistent(false);
            x.setRemoveWhenFarAway(false);
            x.setCanPickupItems(true);
            definir(x, "max_health", vida);
            definir(x, "attack_damage", dano);
            definir(x, "follow_range", 64);
            definir(x, "scale", 1.25);
            x.setHealth(Math.min(vida, x.getHealth() > 0 ? vida : 1));
        });
        en.setTarget(p);
        long dur = (long) (pl.getConfig().getDouble("vulto-duracao-segundos", 90) * 1000);
        return new VultoAtivo(en, p, Math.max(10_000L, dur));
    }

    private static void definir(Enderman x, String nome, double valor) {
        Attribute a = Raca.atributo(nome);
        if (a == null) return;
        AttributeInstance i = x.getAttribute(a);
        if (i != null) i.setBaseValue(valor);
    }

    /** Executa um passo (chamado a cada 0,5 s). Retorna false quando o Vulto deve sumir. */
    boolean passo(TerrorPlugin pl, double medoAtual) {
        long agora = System.currentTimeMillis();
        if (!alvo.isOnline() || alvo.isDead() || !e.isValid() || e.getWorld() != alvo.getWorld()) return false;
        if (agora > expira || medoAtual < 10) return false;

        if (e.getTarget() != alvo) e.setTarget(alvo);
        double dist = e.getLocation().distance(alvo.getLocation());

        // longe demais: reaparece atras de voce
        if (dist > 28) {
            Location l = TerrorPlugin.chao(TerrorPlugin.atras(alvo, 10));
            if (l != null) teleportar(l);
        }

        if (agora < proximaAcao) return true;
        proximaAcao = agora + 2000 + ThreadLocalRandom.current().nextLong(3000);
        acao(pl);
        return true;
    }

    private void teleportar(Location l) {
        e.getWorld().spawnParticle(Particle.LARGE_SMOKE, e.getLocation().add(0, 1.5, 0), 20, 0.3, 0.8, 0.3, 0.02);
        l.setDirection(alvo.getEyeLocation().toVector().subtract(l.toVector()));
        e.teleport(l);
        e.getWorld().playSound(l, "entity.enderman.teleport", 1f, 0.5f);
    }

    private void acao(TerrorPlugin pl) {
        boolean mundo = pl.getConfig().getBoolean("vulto-mexe-no-mundo", true)
                && mudancas < pl.getConfig().getInt("limite-acoes-mundo", 25);
        List<Runnable> op = new ArrayList<>();
        op.add(this::atirarFlecha);
        op.add(this::atirarPocao);
        op.add(this::raio);
        op.add(this::colarAtras);
        op.add(this::embaralharHotbar);
        op.add(this::arrancarItem);
        if (mundo) {
            op.add(this::apagarLuzes);
            op.add(this::apagarLuzes);
            op.add(this::portas);
            op.add(this::abrirBau);
            op.add(this::quebrarBloco);
            op.add(this::placa);
            op.add(this::teia);
        }
        op.get(ThreadLocalRandom.current().nextInt(op.size())).run();
    }

    // ---------------- acoes no jogador ----------------

    private void atirarFlecha() {
        Vector v = alvo.getEyeLocation().toVector().subtract(e.getEyeLocation().toVector()).normalize().multiply(1.6);
        Arrow a = e.launchProjectile(Arrow.class, v);
        a.setPickupStatus(Arrow.PickupStatus.DISALLOWED);
        e.getWorld().playSound(e.getLocation(), "entity.skeleton.shoot", 1f, 0.6f);
    }

    private void atirarPocao() {
        ItemStack item = new ItemStack(Material.SPLASH_POTION);
        PotionMeta meta = (PotionMeta) item.getItemMeta();
        PotionEffectType tipo = ThreadLocalRandom.current().nextBoolean() ? PotionEffectType.BLINDNESS : PotionEffectType.SLOWNESS;
        meta.addCustomEffect(new PotionEffect(tipo, 100, 0), true);
        item.setItemMeta(meta);
        Vector v = alvo.getLocation().toVector().subtract(e.getEyeLocation().toVector()).normalize().multiply(0.9).setY(0.3);
        ThrownPotion pot = e.launchProjectile(ThrownPotion.class, v);
        pot.setItem(item);
        e.getWorld().playSound(e.getLocation(), "entity.witch.throw", 1f, 0.6f);
    }

    private void raio() {
        Location l = alvo.getLocation().add(ThreadLocalRandom.current().nextInt(-6, 7), 0, ThreadLocalRandom.current().nextInt(-6, 7));
        alvo.getWorld().strikeLightningEffect(l); // so visual: nao pega fogo nem da dano
    }

    /** Aparece colado atras de voce. */
    private void colarAtras() {
        Location l = TerrorPlugin.chao(TerrorPlugin.atras(alvo, 2));
        if (l == null) return;
        teleportar(l);
        alvo.showTitle(Title.title(Component.text(""), Component.text("ATRAS DE VOCE", NamedTextColor.DARK_RED)));
    }

    private void embaralharHotbar() {
        PlayerInventory inv = alvo.getInventory();
        int a = ThreadLocalRandom.current().nextInt(9), b = ThreadLocalRandom.current().nextInt(9);
        ItemStack ia = inv.getItem(a), ib = inv.getItem(b);
        inv.setItem(a, ib);
        inv.setItem(b, ia);
        sussurro("...mexi nas suas coisas...");
    }

    /** Arranca o item da sua mao e joga no chao (o item NAO some). */
    private void arrancarItem() {
        ItemStack mao = alvo.getInventory().getItemInMainHand();
        if (mao.getType().isAir()) { atirarFlecha(); return; }
        alvo.getInventory().setItemInMainHand(null);
        alvo.getWorld().dropItemNaturally(alvo.getLocation().add(alvo.getLocation().getDirection().multiply(2)), mao);
        sussurro("...isso e meu agora...");
        alvo.playSound(alvo.getLocation(), "entity.item.pickup", 1f, 0.5f);
    }

    // ---------------- acoes no mundo ----------------

    private List<Block> perto(int raio, java.util.function.Predicate<Block> filtro) {
        List<Block> r = new ArrayList<>();
        Location c = alvo.getLocation();
        World w = c.getWorld();
        for (int x = -raio; x <= raio; x++) {
            for (int y = -3; y <= 3; y++) {
                for (int z = -raio; z <= raio; z++) {
                    int bx = c.getBlockX() + x, by = c.getBlockY() + y, bz = c.getBlockZ() + z;
                    if (by <= w.getMinHeight() || by >= w.getMaxHeight()) continue;
                    if (!w.isChunkLoaded(bx >> 4, bz >> 4)) continue;
                    Block b = w.getBlockAt(bx, by, bz);
                    if (filtro.test(b)) r.add(b);
                }
            }
        }
        return r;
    }

    private static <T> T sortear(List<T> l) {
        return l.isEmpty() ? null : l.get(ThreadLocalRandom.current().nextInt(l.size()));
    }

    private static boolean luz(Material m) {
        String n = m.name();
        return n.endsWith("TORCH") || n.endsWith("LANTERN") || n.equals("GLOWSTONE") || n.equals("SEA_LANTERN")
                || n.equals("SHROOMLIGHT") || n.equals("JACK_O_LANTERN") || n.endsWith("FROGLIGHT");
    }

    /** Apaga velas/fogueiras/lampadas e derruba tochas e lanternas (o item cai no chao). */
    private void apagarLuzes() {
        List<Block> l = perto(8, b -> luz(b.getType()) || (b.getBlockData() instanceof Lightable li && li.isLit()));
        int n = 0;
        for (int i = 0; i < 3 && !l.isEmpty(); i++) {
            Block b = l.remove(ThreadLocalRandom.current().nextInt(l.size()));
            BlockData d = b.getBlockData();
            if (d instanceof Lightable li) {
                li.setLit(false);
                b.setBlockData(li);
            } else {
                b.breakNaturally();
            }
            n++;
        }
        if (n == 0) { portas(); return; }
        mudancas += n;
        alvo.playSound(alvo.getLocation(), "block.fire.extinguish", 1f, 0.6f);
        sussurro("...gosto do escuro...");
    }

    private void portas() {
        List<Block> l = perto(8, b -> b.getBlockData() instanceof Openable && !b.getType().name().contains("IRON"));
        int n = 0;
        for (Block b : l) {
            if (n >= 4) break;
            Openable o = (Openable) b.getBlockData();
            o.setOpen(!o.isOpen());
            b.setBlockData(o);
            b.getWorld().playSound(b.getLocation(), o.isOpen() ? "block.wooden_door.open" : "block.wooden_door.close", 1f, 0.6f);
            n++;
        }
        if (n == 0) { atirarFlecha(); return; }
        mudancas += n;
    }

    private void abrirBau() {
        Block b = sortear(perto(8, x -> {
            String n = x.getType().name();
            return (n.endsWith("CHEST") || n.equals("BARREL") || n.endsWith("SHULKER_BOX")) && x.getState() instanceof Lidded;
        }));
        if (b == null) { raio(); return; }
        Lidded bau = (Lidded) b.getState();
        bau.open();
        b.getWorld().playSound(b.getLocation(), "block.chest.open", 1f, 0.5f);
        org.bukkit.Bukkit.getScheduler().runTaskLater(TerrorPlugin.instancia(), () -> {
            try {
                if (b.getState() instanceof Lidded ld) {
                    ld.close();
                    b.getWorld().playSound(b.getLocation(), "block.chest.close", 1f, 0.5f);
                }
            } catch (Throwable ignorado) { }
        }, 50L);
    }

    /** Quebra um bloco perto de voce (vidros e janelas primeiro). Nunca blocos com inventario ou inquebraveis. */
    private void quebrarBloco() {
        List<Block> vidros = perto(6, b -> b.getType().name().contains("GLASS"));
        Block b = sortear(vidros);
        if (b == null) {
            List<Block> cand = perto(5, x -> {
                Material m = x.getType();
                if (m.isAir() || !m.isSolid() || x.isLiquid()) return false;
                return m.getHardness() >= 0 && m.getHardness() <= 50;       // nada de bedrock, portais, obsidiana...
            });
            java.util.Collections.shuffle(cand);
            for (int i = 0; i < Math.min(10, cand.size()); i++) {
                BlockState s = cand.get(i).getState();
                if (!(s instanceof TileState)) { b = cand.get(i); break; } // nada com inventario/dados
            }
        }
        if (b == null) { raio(); return; }
        b.getWorld().playSound(b.getLocation(), "block.stone.break", 1f, 0.5f);
        b.breakNaturally();
        mudancas++;
    }

    /** Deixa uma placa com mensagem no chao perto de voce. */
    private void placa() {
        Block b = sortear(perto(5, x -> x.getType().isAir() && x.getRelative(0, -1, 0).getType().isSolid()
                && x.getLocation().distanceSquared(alvo.getLocation()) > 4));
        if (b == null) { raio(); return; }
        b.setType(Material.DARK_OAK_SIGN, false);
        if (b.getState() instanceof Sign s) {
            String msg = PLACAS[ThreadLocalRandom.current().nextInt(PLACAS.length)];
            s.getSide(Side.FRONT).line(1, Component.text(msg, NamedTextColor.DARK_RED));
            s.setWaxed(true);
            s.update(true, false);
        }
        mudancas++;
        alvo.playSound(b.getLocation(), "block.wood.place", 1f, 0.6f);
    }

    /** Uma teia nos seus pes (some sozinha em 8 s se voce nao quebrar). */
    private void teia() {
        Block b = alvo.getLocation().getBlock();
        if (!b.getType().isAir()) { raio(); return; }
        b.setType(Material.COBWEB, false);
        mudancas++;
        sussurro("...fique...");
        org.bukkit.Bukkit.getScheduler().runTaskLater(TerrorPlugin.instancia(), () -> {
            if (b.getType() == Material.COBWEB) b.setType(Material.AIR, false);
        }, 160L);
    }

    private void sussurro(String s) {
        alvo.sendMessage(Component.text(s, NamedTextColor.DARK_GRAY).decorate(TextDecoration.ITALIC));
    }
}
