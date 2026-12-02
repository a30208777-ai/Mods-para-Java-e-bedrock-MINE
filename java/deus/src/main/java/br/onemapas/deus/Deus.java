package br.onemapas.deus;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import br.onemapas.container.OneMapasContainer;
import br.onemapas.container.api.Raca;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

/**
 * Deus: tem os poderes de TODAS as racas, sem as fraquezas. Somente operadores.
 * - Sempre voa (fada/vampiro), ve no escuro, regenera, forca, velocidade, pressa (anao).
 * - Usa os ataques de todas as racas instaladas: roubo de vida (vampiro), mordida (lobisomem),
 *   marca (elfo), machado (orc); minerio em dobro (anao); flechas fortes (elfo).
 * - Imune a queda, fogo, sol, prata, estaca e ferro.
 * - Forma Divina (Agache + F): gigante, rugido com raios (orc), aura de cura (fada).
 */
public final class Deus extends Raca {

    public Deus() {
        super("deus", "Deus", NamedTextColor.AQUA, Material.NETHER_STAR, "Forma Divina",
                "Tem os poderes de todas as racas.",
                "Voa, regenera e nao tem fraquezas.",
                "Forma Divina: gigante, rugido com raios",
                "e aura que cura os aliados.",
                "SOMENTE OPERADORES.");
    }

    @Override
    public String permissao() { return "onemapas.raca.deus"; }

    @Override
    public double escala(boolean t) { return t ? 1.6 : 1.0; }

    @Override
    public Map<Attribute, Double> atributos(boolean t) {
        if (!t) {
            return Map.of(
                    Attribute.MAX_HEALTH, 20.0,
                    Attribute.ATTACK_DAMAGE, 4.0,
                    Attribute.ARMOR, 8.0,
                    Attribute.MOVEMENT_SPEED, 0.03,
                    Attribute.FLYING_SPEED, 0.03,
                    Attribute.JUMP_STRENGTH, 0.1,
                    Attribute.BLOCK_BREAK_SPEED, 0.8,
                    Attribute.KNOCKBACK_RESISTANCE, 0.5);
        }
        return Map.ofEntries(
                Map.entry(Attribute.MAX_HEALTH, 40.0),
                Map.entry(Attribute.ATTACK_DAMAGE, 10.0),
                Map.entry(Attribute.ATTACK_KNOCKBACK, 1.0),
                Map.entry(Attribute.ARMOR, 16.0),
                Map.entry(Attribute.ARMOR_TOUGHNESS, 8.0),
                Map.entry(Attribute.KNOCKBACK_RESISTANCE, 1.0),
                Map.entry(Attribute.MOVEMENT_SPEED, 0.06),
                Map.entry(Attribute.FLYING_SPEED, 0.06),
                Map.entry(Attribute.STEP_HEIGHT, 1.0),
                Map.entry(Attribute.BLOCK_BREAK_SPEED, 1.5),
                Map.entry(Attribute.BLOCK_INTERACTION_RANGE, 2.0),
                Map.entry(Attribute.ENTITY_INTERACTION_RANGE, 2.0));
    }

    @Override
    public boolean podeVoar(boolean t) { return true; }

    /** Inimigos de todas as racas juntas. */
    @Override
    public Set<String> inimigos() {
        Set<String> todos = new HashSet<>();
        for (Raca r : outras()) todos.addAll(r.inimigos());
        todos.remove(id());
        return todos;
    }

    private static Iterable<Raca> outras() {
        return OneMapasContainer.api().racas().stream().filter(r -> !(r instanceof Deus)).toList();
    }

    @Override
    public void aoTransformar(Player p) {
        p.getWorld().strikeLightningEffect(p.getLocation());
        som(p, Sound.ENTITY_RAVAGER_ROAR, 2f, 0.6f);
        som(p, Sound.BLOCK_BEACON_ACTIVATE, 2f, 1f);
        p.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING, p.getLocation().add(0, 1, 0), 120, 0.8, 1.5, 0.8, 0.4);
        // Rugido divino: fere e empurra criaturas em volta e cai um raio em cada uma (nao atinge jogadores)
        for (Entity e : p.getNearbyEntities(8, 4, 8)) {
            if (!(e instanceof LivingEntity le) || e instanceof Player) continue;
            le.getWorld().strikeLightningEffect(le.getLocation());
            le.damage(10.0, p);
            Vector v = le.getLocation().toVector().subtract(p.getLocation().toVector());
            if (v.lengthSquared() < 0.01) v = new Vector(0, 0, 1);
            le.setVelocity(v.normalize().multiply(1.6).setY(0.6));
        }
        p.sendMessage(Component.text("O poder de todas as racas desperta em voce!", NamedTextColor.AQUA));
    }

    @Override
    public void aoDestransformar(Player p) {
        som(p, Sound.BLOCK_BEACON_DEACTIVATE, 1.5f, 1f);
    }

    @Override
    public void tick(Player p, boolean t) {
        efeito(p, PotionEffectType.NIGHT_VISION, 0);
        efeito(p, PotionEffectType.REGENERATION, t ? 2 : 1);
        efeito(p, PotionEffectType.STRENGTH, t ? 2 : 1);
        efeito(p, PotionEffectType.SPEED, 1);
        efeito(p, PotionEffectType.HASTE, 2);
        efeito(p, PotionEffectType.RESISTANCE, t ? 2 : 1);
        efeito(p, PotionEffectType.FIRE_RESISTANCE, 0);
        efeito(p, PotionEffectType.WATER_BREATHING, 0);
        efeito(p, PotionEffectType.JUMP_BOOST, 1);
        p.setFireTicks(0);
        if (p.getFoodLevel() < 20) p.setFoodLevel(20);
        if (Math.random() < 0.5) particulas(p, Particle.END_ROD, 2);
        if (t) {
            particulas(p, Particle.TOTEM_OF_UNDYING, 6);
            // aura da fada: cura aliados
            for (Entity e : p.getNearbyEntities(10, 5, 10)) {
                if (e instanceof Player aliado) {
                    aliado.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 60, 1, true, true, true));
                }
            }
        }
    }

    /** Ataques de todas as racas instaladas (roubo de vida, mordida, marca, machado...). */
    @Override
    public double danoCausado(Player p, Entity alvo, double dano, boolean t) {
        double d = dano;
        for (Raca r : outras()) {
            try { d = r.danoCausado(p, alvo, d, t); } catch (Throwable ignorado) { }
        }
        return d;
    }

    /** Minerio em dobro do anao. */
    @Override
    public void aoQuebrarBloco(Player p, BlockBreakEvent e, boolean t) {
        for (Raca r : outras()) {
            try { r.aoQuebrarBloco(p, e, t); } catch (Throwable ignorado) { }
        }
    }

    /** Flechas do elfo. */
    @Override
    public void aoAtirar(Player p, EntityShootBowEvent e, boolean t) {
        for (Raca r : outras()) {
            try { r.aoAtirar(p, e, t); } catch (Throwable ignorado) { }
        }
    }

    /** Sem fraquezas: imune a queda, fogo e lava; o resto do dano e reduzido. */
    @Override
    public double danoRecebido(Player p, EntityDamageEvent e, double dano, boolean t) {
        switch (e.getCause()) {
            case FALL, FIRE, FIRE_TICK, LAVA, HOT_FLOOR, DROWNING, STARVATION, FLY_INTO_WALL -> { return 0; }
            default -> { return dano * (t ? 0.4 : 0.7); }
        }
    }
}
