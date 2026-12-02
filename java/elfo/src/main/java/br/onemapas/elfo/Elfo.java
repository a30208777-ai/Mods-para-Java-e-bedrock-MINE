package br.onemapas.elfo;

import java.util.Map;
import java.util.Set;

import br.onemapas.container.api.Raca;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/**
 * Elfo: arqueiro agil da floresta.
 * - Forma normal: alto, agil, flechas +40% de dano, sempre criticas com arco carregado.
 * - Graca Elfica (Agache + F): invisivel, muito rapido, salta alto, flechas +100% e marcam o alvo.
 */
public final class Elfo extends Raca {

    public Elfo() {
        super("elfo", "Elfo", NamedTextColor.GREEN, Material.BOW, "Graca Elfica",
                "Alto e agil, salta mais alto.",
                "Flechas mais fortes (+40%).",
                "Graca Elfica: invisivel e veloz,",
                "flechas +100% que revelam o alvo.");
    }

    @Override
    public double escala(boolean t) { return 1.08; }

    @Override
    public Map<Attribute, Double> atributos(boolean t) {
        if (!t) return Map.of(Attribute.MOVEMENT_SPEED, 0.015, Attribute.JUMP_STRENGTH, 0.08, Attribute.ENTITY_INTERACTION_RANGE, 0.5);
        return Map.of(Attribute.MOVEMENT_SPEED, 0.05, Attribute.JUMP_STRENGTH, 0.2, Attribute.SAFE_FALL_DISTANCE, 8.0,
                Attribute.SNEAKING_SPEED, 0.3);
    }

    @Override
    public Set<String> inimigos() { return Set.of("orc"); }

    @Override
    public void aoTransformar(Player p) {
        som(p, Sound.ENTITY_ILLUSIONER_MIRROR_MOVE, 1.5f, 1.2f);
        particulas(p, Particle.HAPPY_VILLAGER, 40);
        particulas(p, Particle.CHERRY_LEAVES, 30);
    }

    @Override
    public void aoDestransformar(Player p) {
        p.removePotionEffect(PotionEffectType.INVISIBILITY);
        som(p, Sound.ENTITY_ILLUSIONER_CAST_SPELL, 1f, 1.2f);
    }

    @Override
    public void tick(Player p, boolean t) {
        if (ehNoite(p)) efeito(p, PotionEffectType.NIGHT_VISION, 0);
        if (t) {
            efeito(p, PotionEffectType.INVISIBILITY, 0);
            efeito(p, PotionEffectType.REGENERATION, 0);
            if (Math.random() < 0.4) particulas(p, Particle.CHERRY_LEAVES, 2);
        }
    }

    @Override
    public void aoAtirar(Player p, EntityShootBowEvent e, boolean t) {
        if (e.getProjectile() instanceof AbstractArrow flecha) {
            flecha.setDamage(flecha.getDamage() * (t ? 2.0 : 1.4));
            if (e.getForce() >= 0.95f) flecha.setCritical(true);
            som(p, Sound.ENTITY_ALLAY_ITEM_THROWN, 0.6f, 1.5f);
        }
    }

    @Override
    public double danoCausado(Player p, Entity alvo, double dano, boolean t) {
        if (t && alvo instanceof org.bukkit.entity.LivingEntity le) {
            le.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, 100, 0));
        }
        return dano;
    }

    @Override
    public double danoRecebido(Player p, EntityDamageEvent e, double dano, boolean t) {
        if (e.getCause() == EntityDamageEvent.DamageCause.POISON) return dano * 0.5; // resistencia natural
        return dano;
    }
}
