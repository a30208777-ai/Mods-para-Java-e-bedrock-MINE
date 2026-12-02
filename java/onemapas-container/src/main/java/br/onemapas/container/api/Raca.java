package br.onemapas.container.api;

import java.util.List;
import java.util.Map;
import java.util.Set;

import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.Attribute;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/**
 * Base de toda raca dos mods One Mapas.
 * Cada mod de raca estende esta classe e se registra em
 * {@link br.onemapas.container.OneMapasContainer#api()}.
 * O Container cuida de: salvar a raca do jogador, transformacao (tecla F agachado ou /raca transformar),
 * atributos (tamanho, vida, velocidade...), voo, rivalidades e o menu de escolha.
 */
public abstract class Raca {

    private final String id;
    private final String nome;
    private final NamedTextColor cor;
    private final Material icone;
    private final String nomeTransformacao;
    private final List<String> descricao;

    protected Raca(String id, String nome, NamedTextColor cor, Material icone, String nomeTransformacao, String... descricao) {
        this.id = id;
        this.nome = nome;
        this.cor = cor;
        this.icone = icone;
        this.nomeTransformacao = nomeTransformacao;
        this.descricao = List.of(descricao);
    }

    public final String id() { return id; }
    public final String nome() { return nome; }
    public final NamedTextColor cor() { return cor; }
    public final Material icone() { return icone; }
    public final String nomeTransformacao() { return nomeTransformacao; }
    public final List<String> descricao() { return descricao; }

    /** Tamanho do jogador (1.0 = normal). */
    public double escala(boolean transformado) { return 1.0; }

    /**
     * Bonus somados aos atributos base, pelo nome do atributo do Minecraft
     * (ex.: "max_health" +4, "movement_speed" +0.02). Funciona do 1.21 ao 26.x.
     * Nao inclua "scale" aqui; use {@link #escala}.
     */
    public Map<String, Double> atributos(boolean transformado) { return Map.of(); }

    /** Se o jogador pode voar (sobrevivencia) nesta forma. */
    public boolean podeVoar(boolean transformado) { return false; }

    /** IDs das racas inimigas: causa mais dano nelas. */
    public Set<String> inimigos() { return Set.of(); }

    /**
     * Permissao necessaria para pegar esta raca (null = qualquer um).
     * Ex.: o Deus usa "onemapas.raca.deus" (so operadores).
     */
    public String permissao() { return null; }

    /** O jogador pode pegar/manter esta raca? */
    public final boolean permitida(Player p) {
        String perm = permissao();
        return perm == null || p.hasPermission(perm);
    }

    /** null = pode transformar; texto = motivo de nao poder. */
    public String podeTransformar(Player p) { return null; }

    /** Transformacao involuntaria (ex.: lobisomem na lua cheia). */
    public boolean transformacaoForcada(Player p) { return false; }

    /** Volta involuntaria a forma normal (ex.: lobisomem ao amanhecer). */
    public boolean destransformacaoForcada(Player p) { return false; }

    public void aoTransformar(Player p) {}
    public void aoDestransformar(Player p) {}

    /** Chamado a cada segundo para jogadores desta raca. */
    public void tick(Player p, boolean transformado) {}

    /** Dano que este jogador causa em {@code alvo}. Retorne o novo dano. */
    public double danoCausado(Player p, Entity alvo, double dano, boolean transformado) { return dano; }

    /** Dano que este jogador recebe. Retorne o novo dano. */
    public double danoRecebido(Player p, EntityDamageEvent e, double dano, boolean transformado) { return dano; }

    public void aoQuebrarBloco(Player p, BlockBreakEvent e, boolean transformado) {}

    public void aoAtirar(Player p, EntityShootBowEvent e, boolean transformado) {}

    // ---------- utilitarios para os mods ----------

    /** Aplica efeito curto e silencioso (renovado a cada tick de 1s). */
    protected static void efeito(Player p, PotionEffectType tipo, int nivel) {
        int duracao = tipo == PotionEffectType.NIGHT_VISION ? 300 : 60;
        p.addPotionEffect(new PotionEffect(tipo, duracao, nivel, true, false, true));
    }

    protected static void particulas(Player p, Particle particula, int qtd) {
        Location l = p.getLocation().add(0, p.getHeight() / 2, 0);
        p.getWorld().spawnParticle(particula, l, qtd, 0.4, p.getHeight() / 3, 0.4, 0.02);
    }

    /** Toca um som pelo nome (ex.: "entity.wolf.growl"). Som inexistente na versao do servidor e ignorado. */
    protected static void som(Player p, String som, float volume, float tom) {
        p.getWorld().playSound(p.getLocation(), som, volume, tom);
    }

    /**
     * Acha um atributo pelo nome em qualquer versao: "max_health" (1.21.3+) ou
     * "generic.max_health" / "player.block_break_speed" (1.21 a 1.21.2).
     */
    public static Attribute atributo(String nome) {
        for (String prefixo : new String[] {"", "generic.", "player."}) {
            NamespacedKey k = NamespacedKey.minecraft(prefixo + nome);
            Attribute a = Registry.ATTRIBUTE.get(k);
            if (a != null) return a;
        }
        return null;
    }

    /** Instancia do atributo no jogador (ou null). */
    protected static AttributeInstance instancia(Player p, String nome) {
        Attribute a = atributo(nome);
        return a == null ? null : p.getAttribute(a);
    }

    protected static boolean ehNoite(Player p) {
        long t = p.getWorld().getTime();
        return p.getWorld().getEnvironment() == org.bukkit.World.Environment.NORMAL && t >= 13000 && t <= 23000;
    }

    protected static boolean ehDia(Player p) {
        long t = p.getWorld().getTime();
        return p.getWorld().getEnvironment() == org.bukkit.World.Environment.NORMAL && (t < 12300 || t > 23850);
    }

    protected static boolean luaCheia(Player p) {
        return (p.getWorld().getFullTime() / 24000L) % 8L == 0L;
    }

    /** Ceu aberto sobre a cabeca do jogador. */
    protected static boolean soboCeu(Player p) {
        Block b = p.getEyeLocation().getBlock();
        return b.getLightFromSky() >= 15 && p.getWorld().getHighestBlockYAt(p.getLocation()) <= p.getEyeLocation().getY();
    }
}
